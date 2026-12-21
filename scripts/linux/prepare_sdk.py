#!/usr/bin/env python3
"""prepare_sdk.py <iPhoneOS.sdk>: make an SDK usable by Swift's Linux toolchain, in place.

Its Swift interfaces are arm64e's only, so arm64 gets copies. From iOS 27 SwiftUI also declares @State as a macro, whose
implementation is a Mac plugin of Xcode's; without those declarations @State is the property wrapper it was before."""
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
if not made:
    sys.exit("no Swift interfaces found in the SDK")
