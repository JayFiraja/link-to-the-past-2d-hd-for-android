# Development and build notes

This source snapshot combines the pinned dual-screen Android port and HD-2D remaster. See [upstream credits](../CREDITS.md) for provenance. The app uses a distinct package, `com.ooc.zelda3hd2d`.

## Android builds

- ARM64: `gradlew.bat :app:assembleDebug` (or `./gradlew` on Unix).
- x86_64 isolated emulator: add `-PthorEmulator`; package ends in `.emulator`.
- Java 21, SDK 35, NDK 27.2.12479018 and Gradle 8.9 / AGP 8.5.2.
- ARM64 uses -O2 without fast-math; opt out with `-PthorNativeUnoptimized`.

Source compiles without the local game inputs. To use ROM setup, supply the compatible local asset-extraction patch at `app/src/main/assets/zelda3_assets.bps` when building, and supply your own original compatible game file in the app. Neither that input nor the original game data, audio or saves belongs in source control.

## Test workflow

- Offline shader validation: `porting/validate_shaders.ps1` with Khronos glslang.
- Synthetic GLES test: in an explicitly identified device or emulator, install the appropriate debug build and launch `GlesTestActivity` via ADB. Read `HD2D_GLES_TEST`. The emulator's GLES 3.1 subset cannot substitute for production GLES 3.2.
- Real-hardware test: select the exact intended device serial and model; install only this package. Verify production GPU capabilities, then run the parity suite using `porting/run_android_parity.ps1`. The reference replay fixtures and game data are intentionally excluded from this source snapshot; developers must provide their own compatible, authorized local test inputs before interpreting results.
- Compare the pinned Windows reference and Android output under equivalent scene, camera, timing and settings. Keep game speed distinct from displayed FPS. An exact sampled image match is not proof of all-game equivalence.
- Verify controls, two displays, settings, lifecycle, save/load and long-session frame pacing separately. Never change another app or device configuration.

See [physical-device validation](THOR_DEVICE_TEST.md) for measured benchmark coverage and current limitations.
