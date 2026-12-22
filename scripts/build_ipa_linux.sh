#!/bin/bash
# Build Husk.ipa on Linux: the app's own program is compiled here, and everything around it comes from the published release.
#
# Usage: ./scripts/build_ipa_linux.sh [out.ipa]
#
# Swift's Linux toolchain has clang and lld, which make iOS binaries, but not Xcode's asset catalog and Metal compilers. The
# release's compiled icons, shader library, extensions and frameworks are reused, so this refuses when their sources changed.
# Needs: SWIFT_BIN (a Swift toolchain's usr/bin), IOS_SDK (an iPhoneOS SDK folder), LD64 (an ld64.lld that links for
# iOS; the toolchain's does not), LDID, HUSK_JDK, cargo with the
# aarch64-apple-ios target, python3, zip and unzip. The SDK is Apple's and is neither in this repository nor uploaded by CI.
set -euo pipefail

HUSK_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$HUSK_ROOT"
OUT="${1:-$HUSK_ROOT/build/Husk.ipa}"
: "${SWIFT_BIN:?}" "${IOS_SDK:?}" "${LDID:?}" "${LD64:?}" "${HUSK_JDK:?}"
MIN_IOS=15.5
TARGET=arm64-apple-ios$MIN_IOS
JOBS="$(nproc)"

# the pins of the release and of R8
eval "$(sed -n '/^RELEASE=/,/^R8_URL=/p' scripts/stage_prebuilt.sh)"
INPUTS+=(src/app/HuskJITHelper src/app/HuskDownloadsWidget src/app/Shared src/app/Frameworks src/app/project.yml
         src/app/Husk/Assets.xcassets src/app/Husk/Shaders.metal src/app/Husk/Resources src/app/Husk/ja.lproj
         src/app/Husk/zh-Hans.lproj)
if ! git diff --quiet "$COMMIT" -- "${INPUTS[@]}"; then
    echo "error: these changed since release $RELEASE, and Linux cannot rebuild them:" >&2
    git diff --name-only "$COMMIT" -- "${INPUTS[@]}" >&2
    exit 1
fi

W="$HUSK_ROOT/build/linux"
rm -rf "$W"; mkdir -p "$W/obj" "$W/swift" "$W/log" "$W/modules" third_party/sources
get() {  # get <url> <file> <sha256>
    [ -s "$2" ] || { curl -fsSL --retry 3 -o "$2.part" "$1"; mv "$2.part" "$2"; }
    echo "$3  $2" | sha256sum -c -
}
get "$URL" "third_party/sources/Husk-$RELEASE.ipa" "$SHA256"
get "$R8_URL" "third_party/sources/r8-$R8.jar" "$R8_SHA256"
unzip -q "third_party/sources/Husk-$RELEASE.ipa" -d "$W/ipa"
APP="$W/ipa/Payload/Husk.app"
cp "$APP/Husk" "$W/release-Husk"

# --- in the background: the Java framework, the pairing library ---
HUSK_D8="$PWD/third_party/sources/r8-$R8.jar" bash src/java-framework/build.sh "$W/dex/husk-framework.dex" > "$W/log/java.log" 2>&1 &
JAVA_PID=$!
( cd src/rppairing-ios
  export SDKROOT="$IOS_SDK" IPHONEOS_DEPLOYMENT_TARGET=$MIN_IOS CARGO_TARGET_DIR="$W/cargo"
  export CC_aarch64_apple_ios="$SWIFT_BIN/clang" AR_aarch64_apple_ios="${LLVM_AR:-$SWIFT_BIN/llvm-ar}"
  cargo build --release --locked --target aarch64-apple-ios ) > "$W/log/rust.log" 2>&1 &
RUST_PID=$!

# --- C and Objective-C: every error in every file, not only the first ---
INC=(-I src/app/Husk -I src/app/Shared -I src/translation-layer -I src/translation-layer-next)
CFLAGS=(-target "$TARGET" -isysroot "$IOS_SDK" -Os -std=gnu11 -fmodules "-fmodules-cache-path=$W/modules" -fobjc-weak
        -fno-common -DNS_BLOCK_ASSERTIONS=1 -w "${INC[@]}")
export SWIFT_BIN W
compile() {
    local src="$1"; shift
    local name; name="$(echo "${src#src/}" | tr / _)"
    local arc=(); [[ "$src" == *.m ]] && arc=(-fobjc-arc)
    "$SWIFT_BIN/clang" "$@" "${arc[@]}" -c "$src" -o "$W/obj/$name.o" 2> "$W/log/$name.txt" || echo "$name" >> "$W/log/failed"
}
export -f compile
echo "==> C and Objective-C"
find src/app/Husk src/translation-layer src/translation-layer-next scripts/linux \( -name '*.c' -o -name '*.m' \) -not -path '*/Resources/*' -print0 |
    xargs -0 -P "$JOBS" -I{} bash -c 'compile "$@"' _ {} "${CFLAGS[@]}"

echo "==> Swift"
mapfile -t SWIFT < <(find src/app/Husk src/app/Shared -name '*.swift' -not -path '*/Resources/*' | sort)
SWIFT+=(src/app/HuskJITHelper/HuskJITMessages.swift)
XCC=(); for a in "${INC[@]}"; do [ "$a" = -I ] || XCC+=(-Xcc "-I$HUSK_ROOT/$a"); done
SHIMS="$(dirname "$SWIFT_BIN")/lib/swift/shims"      # the compiler does not look here itself for iOS; the interfaces it builds need -I
SRC=(); for f in "${SWIFT[@]}"; do SRC+=("$HUSK_ROOT/$f"); done
# no compatibility libraries: they are Xcode's, and only patch the Swift runtimes of iOS 15 and older
( cd "$W/swift" && "$SWIFT_BIN/swiftc" -c -wmo -num-threads "$JOBS" -O -swift-version 5 -parse-as-library -module-name Husk \
    -target "$TARGET" -sdk "$IOS_SDK" -module-cache-path "$W/modules" -runtime-compatibility-version none \
    -import-objc-header "$HUSK_ROOT/src/app/Husk/HuskBridge.h" -I "$SHIMS" -Xcc -isystem -Xcc "$SHIMS" "${XCC[@]}" "${SRC[@]}" ) > "$W/log/swift.txt" 2>&1 || echo swift >> "$W/log/failed"

wait "$JAVA_PID" || { echo java >> "$W/log/failed"; tail -30 "$W/log/java.log"; }
wait "$RUST_PID" || { echo rust >> "$W/log/failed"; tail -30 "$W/log/rust.log"; }
if [ -s "$W/log/failed" ]; then
    echo "==> did not compile:"; cat "$W/log/failed"
    grep -ahE "^(/|<|error)[^|]*error:" "$W"/log/*.txt | awk '!seen[$0]++' | head -60
    exit 1
fi

echo "==> linking"
FW=(); for f in AudioToolbox CoreText CoreGraphics ImageIO WebKit VideoToolbox CoreMedia CoreVideo Accelerate Security; do FW+=(-framework "$f"); done
"$SWIFT_BIN/clang" -target "$TARGET" -isysroot "$IOS_SDK" -fuse-ld=lld --ld-path="$LD64" -fobjc-arc -o "$W/Husk" "$W"/obj/*.o "$W"/swift/*.o \
    -L"$IOS_SDK/usr/lib/swift" -L"$IOS_SDK/System/Cryptexes/OS/usr/lib/swift" -F"$IOS_SDK/System/Cryptexes/OS/System/Library/Frameworks" \
    "$W/cargo/aarch64-apple-ios/release/libhusk_rppairing.a" \
    "$APP/Frameworks/libqemu-aarch64-softmmu.dylib" "$APP/Frameworks/libFilePickerFix.dylib" \
    -lswiftUIKit -lz -lresolv -lsqlite3 -lobjc "${FW[@]}" -Wl,-dead_strip -Wl,-rpath,/usr/lib/swift -Wl,-rpath,@executable_path/Frameworks

echo "==> libraries loaded, release (<) against this build (>)"
libs() { "$SWIFT_BIN/llvm-objdump" --macho --dylibs-used "$1" 2>/dev/null | sed -n 's/^\t\([^ ]*\) .*/\1/p' | sort; }
diff <(libs "$W/release-Husk") <(libs "$W/Husk") || true

echo "==> packaging"
cp "$W/Husk" "$APP/Husk"; chmod 755 "$APP/Husk"
cp "$W"/dex/*.dex "$APP/java-runtime/"
DIRTY=""; git diff --quiet || DIRTY=-dirty
BRANCH="${GITHUB_REF_NAME:-$(git rev-parse --abbrev-ref HEAD)}"
python3 - src/app/Husk/Info.plist "$APP/Info.plist" "$(git rev-parse --short HEAD)$DIRTY-linux" "$BRANCH" <<'PY'
import datetime, plistlib, sys
src, dst, commit, branch = sys.argv[1:]
new, old = plistlib.load(open(src, "rb")), plistlib.load(open(dst, "rb"))
def fill(v):        # values with build settings in them are the release's, already filled in
    if isinstance(v, str): return "$(" in v
    if isinstance(v, dict): return any(map(fill, v.values()))
    return isinstance(v, list) and any(map(fill, v))
for k, v in new.items():
    if not fill(v): old[k] = v
    elif k not in old: sys.exit(f"Info.plist: {k} needs Xcode's settings")
old["HuskBuildCommit"] = commit
old["HuskBuildBranch"] = branch     # DebugMode: debug logging on by default in builds from any branch but main
old["HuskBuildDate"] = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
plistlib.dump(old, open(dst, "wb"), fmt=plistlib.FMT_BINARY)
PY
"$LDID" "-S$HUSK_ROOT/src/app/Husk/Husk.entitlements" -Icom.husk.app "$APP/Husk"
"$LDID" -e "$APP/Husk" | grep -q dynamic-codesigning || { echo "entitlements did not embed" >&2; exit 1; }
mkdir -p "$(dirname "$OUT")"; rm -f "$OUT"
( cd "$W/ipa" && zip -qry "$OUT" Payload )
echo "==> $OUT ($(du -h "$OUT" | cut -f1))"
