# AndroidX Graphics Path 1.0.1 with native debug symbols

This module replaces Google's already-stripped `androidx.graphics:graphics-path:1.0.1`
AAR so Google Play receives real native crash symbols. It preserves the original
implementation and public/JNI API; it does not remove path support on older devices.

The Kotlin and C++ sources and upstream CMake file are unmodified, from the release
revision linked by Google's [1.0.1 release notes](https://developer.android.com/jetpack/androidx/releases/graphics#graphics-path-1.0.1):

`8a05a22af450d589ef911d772a001a49dcb05b71`

[Original source](https://android.googlesource.com/platform/frameworks/support/+/8a05a22af450d589ef911d772a001a49dcb05b71/graphics/graphics-path/)

`upstream-files.json` records verified upstream Git blob IDs and SHA-256 hashes.
Copyright and license notices are preserved in each file; see `LICENSE.txt`.

The local build uses NDK 28.2.13676358 and CMake 3.22.1, targeting Afaq's minimum
API 24 on all four Android ABIs. Install these SDK components before building.
The original 16 KB page alignment and compiler options are retained, with `-g`
added. The intermediate AAR keeps symbols; the app's release build strips the
runtime `.so` files and packages the corresponding full symbols in its AAB.

Do not add `keepDebugSymbols` to the app module: that would stop extraction.
When updating Compose or graphics-path, update this pinned module deliberately
and rerun native path tests and symbol/build-ID verification.
