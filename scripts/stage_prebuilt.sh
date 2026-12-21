#!/bin/bash
# Stage what the app needs under build/ from a published Husk release, so an app-only change can be built without two hours of
# QEMU and ANGLE, and with the parts a clean checkout cannot make at all: libcore and Android's system files come from a Lineage
# image, and the PS4 layer from source trees that are not in this repository. Husk's own Java framework is compiled here instead.
#
# Usage: ./scripts/stage_prebuilt.sh      (macOS with Xcode, python3, and a JDK in HUSK_JDK or JAVA_HOME; then
#        build_rppairing_ios.sh and package_ipa.sh)
#
# The release's binaries stand for this checkout only while the sources they were made from are the same. That is checked
# first. When it fails, build from source (ci_build.sh) or move the pins below to a release made after the change.
set -euo pipefail

RELEASE=3.4
COMMIT=acfd7bcb6d1d2f6655a24e43d1d6f87cf142667a      # what that release was built from
SHA256=3907f099d91411c24d703d825276102d2ba213c628cd6701fb977c25fe398fab
URL="https://github.com/Leviidev/Husk/releases/download/$RELEASE/Husk.ipa"
# the sources of what is taken from it
INPUTS=(src/ios-jit patches scripts/sources.sh scripts/build_ios.sh scripts/build_angle_ios.sh
        scripts/build_gpu_ios.sh scripts/build_moltenvk_ios.sh scripts/build_ps4_ios.sh scripts/build_java_runtime.sh
        scripts/build_android_system.sh scripts/integrate_husk.sh scripts/fetch_phase0_guest.sh)

R8=8.5.35      # the dex compiler (src/java-framework/build.sh needs 8.5 or later)
R8_SHA256=4733945987ee0a840fafc34080b135259e01678412e07212b23f706334290294
R8_URL="https://dl.google.com/android/maven2/com/android/tools/r8/$R8/r8-$R8.jar"

HUSK_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$HUSK_ROOT"

git cat-file -e "$COMMIT^{commit}" 2>/dev/null || { echo "error: $COMMIT is not in this clone (needs full history)" >&2; exit 1; }
if ! git diff --quiet "$COMMIT" -- "${INPUTS[@]}"; then
    echo "error: these changed since release $RELEASE, so its binaries are not this checkout's:" >&2
    git diff --name-only "$COMMIT" -- "${INPUTS[@]}" >&2
    exit 1
fi

IPA="$HUSK_ROOT/third_party/sources/Husk-$RELEASE.ipa"
mkdir -p "$(dirname "$IPA")"
if [ ! -s "$IPA" ]; then
    echo "[get ] Husk $RELEASE"
    curl -fL --retry 3 --retry-delay 5 -o "$IPA.part" "$URL"
    mv "$IPA.part" "$IPA"
fi
echo "$SHA256  $IPA" | shasum -a 256 -c -

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
unzip -q "$IPA" -d "$WORK"
APP="$WORK/Payload/Husk.app"
LIB="$HUSK_ROOT/build/ios-arm64/lib"
SYSROOT="$HUSK_ROOT/build/ios-arm64/sysroot/lib"
BIOS="$HUSK_ROOT/third_party/build/qemu-10.0.12-utm/pc-bios"
GUEST="$HUSK_ROOT/guests/phase0"
mkdir -p "$LIB" "$SYSROOT" "$BIOS" "$GUEST" build/java-runtime build/android-system

cp "$APP/Frameworks/libqemu-aarch64-softmmu.dylib" "$APP/Frameworks/libhuskps4.dylib" "$LIB/"
cp "$APP/Frameworks/libANGLE-shared.dylib" "$SYSROOT/"
rm -rf "$LIB/MoltenVK.xcframework"
xcodebuild -create-xcframework -framework "$APP/Frameworks/MoltenVK.framework" -output "$LIB/MoltenVK.xcframework"
cp "$APP/vmlinuz-virt" "$APP/initramfs-virt" "$GUEST/"
cp "$APP"/pc-bios/*.rom "$BIOS/"
bzip2 -c "$APP/edk2-aarch64-code.fd" > "$BIOS/edk2-aarch64-code.fd.bz2"      # the app target unpacks it
rsync -a --delete "$APP/java-runtime/" build/java-runtime/
rsync -a --delete "$APP/android-system/" build/android-system/

R8_JAR="$HUSK_ROOT/third_party/sources/r8-$R8.jar"
if [ ! -s "$R8_JAR" ]; then
    echo "[get ] R8 $R8"
    curl -fL --retry 3 --retry-delay 5 -o "$R8_JAR.part" "$R8_URL"
    mv "$R8_JAR.part" "$R8_JAR"
fi
echo "$R8_SHA256  $R8_JAR" | shasum -a 256 -c -
HUSK_JDK="${HUSK_JDK:-${JAVA_HOME:?set HUSK_JDK or JAVA_HOME to a JDK}}" HUSK_D8="$R8_JAR" \
    bash src/java-framework/build.sh "$HUSK_ROOT/build/java-runtime/husk-framework.dex"
echo "==> staged Husk $RELEASE's binaries and this checkout's Java framework in build/"
