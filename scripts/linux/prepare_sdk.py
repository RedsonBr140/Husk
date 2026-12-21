#!/usr/bin/env python3
"""prepare_sdk.py <iPhoneOS.sdk>: make an SDK usable by Swift's Linux toolchain, in place.

Its Swift interfaces are arm64e's only, so arm64 gets copies. From iOS 27 SwiftUI also declares @State as a macro, whose
implementation is a Mac plugin of Xcode's; without those declarations @State is the property wrapper it was before.

UIKit's Swift functions were in libswiftUIKit until iOS 17, which UIKit.tbd says in symbols lld does not follow; they are listed
in libswiftUIKit.tbd instead, so that the app loads them from there as an Xcode build for iOS 15 does."""
import pathlib, re, sys

sdk = pathlib.Path(sys.argv[1])
made = macros = 0
for src in sdk.rglob("arm64e-apple-ios.swiftinterface"):
    text = src.read_text(encoding="utf-8")
    text = text.replace("-target arm64e-apple-ios", "-target arm64-apple-ios")
    text = re.sub(r" -target-arch-variant \S+", "", text)
    if src.parent.name == "SwiftUICore.swiftmodule":
        text, macros = re.subn(r"^@attached[^\n]* public macro State(?:<Value>)?\([^\n]*#externalMacro\(\n[^\n]*\n\)\n", "", text, flags=re.M)
    dst = src.with_name("arm64-apple-ios.swiftinterface")
    if not dst.exists() or src.parent.name == "SwiftUICore.swiftmodule":
        dst.write_text(text, encoding="utf-8")
        made += 1
print(f"{made} interfaces for arm64, {macros} @State macros removed")

uikit = (sdk / "System/Library/Frameworks/UIKit.framework/UIKit.tbd").read_text(encoding="utf-8")
moved = sorted(set(re.findall(r"'\$ld\$previous\$/usr/lib/swift/libswiftUIKit\.dylib\$[^$]*\$2\$12\.2\$17\.0\$([^']+)\
    sys.exit("no Swift interfaces found in the SDK")
", uikit)))
overlay = sdk / "usr/lib/swift/libswiftUIKit.tbd"
text = overlay.read_text(encoding="utf-8")
if moved and "\nexports:" not in text:
    head, end, tail = text.rpartition("\n...")
    names = ",\n                       ".join(f"'{m}'" for m in moved)
    overlay.write_text(f"{head}\nexports:\n  - targets:         [ arm64-ios ]\n    symbols:         [ {names} ]{end}{tail}", encoding="utf-8")
print(f"{len(moved)} symbols listed in libswiftUIKit")

if not made:
    sys.exit("no Swift interfaces found in the SDK")
