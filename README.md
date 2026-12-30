# Link to the Past 2D-HD for Android

**Dual-screen Android handhelds · AYN Thor Pro · Native ARM64 / OpenGL ES 3.2**

An unofficial Android adaptation of the community HD-2D remaster of *The Legend of Zelda: A Link to the Past*, designed specifically for **dual-screen Android gaming handhelds like the AYN Thor**. The goal is to preserve the desktop remaster's dramatic 3D environments and original pixel-art gameplay while taking advantage of a dedicated second screen, rather than merely making the Windows project run on Android. Maintained by **OoC**.

<p align="center">
  <img src="docs/screenshots/thor-overworld-rain.png" alt="HD-2D overworld running on an AYN Thor" width="900"/>
</p>
<p align="center"><em>Actual in-game capture from the physical AYN Thor Pro's upper display.</em></p>

[Dual-screen design](#built-for-dual-screen-android-handhelds) · [Features](#features) · [Screenshots](#screenshots) · [Requirements](#requirements) · [Build](#build) · [Performance](#performance) · [Credits](#credits)

> **Development status:** The native ARM64 port runs on a physical AYN Thor Pro. Automated game-state and scene comparisons have passed. Full interactive acceptance, long-session thermal behavior, and compatibility with other Android devices are still being tested. This repository distributes source code, not a prepackaged game.

## Built for dual-screen Android handhelds

The AYN Thor Pro is the primary development and validation target. Its physical displays serve distinct roles:

- **Upper screen (1920 × 1080):** full-screen HD-2D gameplay, retaining the desktop renderer's lighting, shadows, camera and visual effects.
- **Lower screen:** a dedicated companion interface with a live map, gear and inventory tabs, and touch controls. The companion UI originates from the upstream dual-screen Android port.

This layout keeps the main play area focused on the game, with the companion interface on a separate display. Both displays and the companion tabs have been exercised on physical Thor hardware. Other dual-screen Android devices are potential targets, not confirmed compatible; display routing, GPU support, input and layouts may differ. Single-screen devices are not the primary design target.

## Features

- **Original HD-2D renderer:** textured 3D terrain, dynamic shadows and lighting, classic pixel-art characters, weather, visual effects, and configurable camera and sharpness.
- **Native ARM64 Android:** an OpenGL ES 3.2 adaptation of the desktop renderer, rather than a streamed or emulated Windows application.
- **Dual-screen AYN Thor layout:** full-screen gameplay on the upper display with a live map, gear, inventory, and touch controls on the lower display, inherited from the community dual-screen port.
- **Performance-oriented rendering:** native compiler optimizations and conservative geometry rejection skip work that cannot affect the image. Full-quality settings and the original effects remain available.
- **Separate game storage:** independent application identity, configuration and saves so the development build can coexist with other ports.
- **Original game required:** the app uses locally supplied, compatible game data; no ROM or original soundtrack is included.

## Screenshots

All screenshots below are actual captures made during physical Thor testing, not mockups.

### Upper display and companion map

| HD-2D gameplay | Live map |
| :---: | :---: |
| <img src="docs/screenshots/thor-hd2d-gameplay.png" width="640" alt="Overworld gameplay with HD-2D lighting"/> | <img src="docs/screenshots/thor-companion-map.png" width="420" alt="Live companion map with player position and status"/> |

### Gear and inventory

| Gear | Items |
| :---: | :---: |
| <img src="docs/screenshots/thor-companion-gear.png" width="500" alt="Companion gear screen"/> | <img src="docs/screenshots/thor-companion-items.png" width="500" alt="Companion items screen"/> |

The lower display tabs were exercised on actual Thor hardware. The companion interface originates in the existing dual-screen Android project.

### Interior scenes

<p align="center">
  <img src="docs/screenshots/thor-castle-scene.png" alt="Castle interior with layered pixel-art characters and 3D scenery" width="900"/>
</p>

## Requirements

- A compatible **ARM64 Android device** supporting OpenGL ES 3.2, floating-point color attachments and float blending. The tested AYN Thor Pro meets these requirements.
- Your own legally obtained, compatible original USA game file and the compatible, locally supplied asset-extraction input described below.
- A locally built Android APK and a supported controller. The companion interface also supports touch.
- Java 21, Android SDK 35 and Android NDK 27.2.12479018 for source builds (Gradle wrapper 8.9 / Android Gradle Plugin 8.5.2).

Dual-screen Android handhelds are the intended audience. The AYN Thor Pro is the verified hardware target; other devices have not yet been independently validated. No rooting, firmware modification or system performance changes are required.

## Build

Clone this repository normally. Install the Android development toolchain listed above and set the SDK location through Android Studio or your local environment.

This is a **source-only** distribution. Game data and extraction inputs are deliberately not included. Before building for gameplay, place your own authorized, compatible local extraction patch at:

```
app/src/main/assets/zelda3_assets.bps
```

This file is ignored by Git. The ROM remains a separate local input selected by the app on first launch. If the extraction input is absent, the source still compiles for synthetic renderer tests, but the ROM setup cannot complete.

From the project root:

```powershell
.\gradlew.bat :app:assembleDebug
```

On macOS or Linux use `./gradlew :app:assembleDebug`. Output is under `app/build/outputs/apk/debug/`.

1. Install the locally built APK on your intended device.
2. Open the app, select **Select ROM**, and choose your own compatible original game file.
3. The setup screen derives the necessary compatible assets locally. Future launches use the app's own storage.

Application ID: `com.ooc.zelda3hd2d`. Configuration is stored in the app-specific external files directory. Do not overwrite another port's files or saves.

For developers, an isolated x86_64 emulator variant is available using `-PthorEmulator`. It does not bypass the production GLES 3.2 requirements. ARM64 defaults to the tested native compiler optimization; `-PthorNativeUnoptimized` is a diagnostic comparison option. See [development notes](porting/README.md).

## Performance

OoC worked to improve frame pacing without silently scaling the image or disabling visual effects. These figures are actual **render-capacity** measurements on the physical Thor Pro, from fixed 120-frame benchmark runs. They are not a promise of displayed frame rates across the entire game.

| Benchmark | Initial Android port | Optimized port |
| --- | ---: | ---: |
| Demanding forest, native 1920 × 1080, 100% sharpness | 22 FPS | **44 FPS** |
| Forest at matched 960 × 720 | 29 FPS | **79 FPS** (uncapped render capacity) |
| Forest walking at matched 960 × 720 | 28 FPS | **79 FPS** (uncapped render capacity) |
| Indoor scene, native 1920 × 1080, 100% sharpness | 47 FPS | **50 FPS** |

### Native resolution and optional settings

| AYN Thor Pro forest benchmark (1920 × 1080 output) | Mean frame time | Approx. render capacity |
| --- | ---: | ---: |
| 100% sharpness (default) | 22.77 ms | 44 FPS |
| 75% sharpness | 16.33 ms | 61 FPS |
| 50% sharpness | 12.32 ms | 81 FPS |

The lower-sharpness measurements are single benchmark runs; the 100% figure is from repeated runs. The output resolution remains native, but reduced internal sharpness trades spatial detail for performance. The original **100% sharpness remains the default**. A 60 FPS target requires a frame time of approximately 16.7 ms; the actual presented FPS also depends on synchronization, system overhead and the display.

### Known slowdowns and remaining optimization work

- **Dense outdoor environments:** the demanding forest scene is the most expensive of the native-resolution sustained cases measured so far. The optimized build averages 22.77 ms (about 44 FPS of rendering capacity), nearly twice the initial 22 FPS. Terrain and shadow geometry were significant measured costs; conservative visibility rejection helps without changing the sampled rendered images.
- **Indoor scenes:** a representative native-resolution interior averages 19.93 ms (about 50 FPS). This is a measured scene, not a claim that every interior runs at that rate.
- **Mirror / world transitions:** a representative 960 × 720 test recorded a single frame of approximately 245 ms during a mirror transition, roughly a quarter-second hitch. That is an isolated frame-time spike, not sustained 4 FPS gameplay. The exact cause remains under investigation.
- **Further profiling:** scene-transition work, temporary framebuffer traffic and rendering overhead are potential optimization targets. Longer gameplay sessions, sustained temperatures, real-world frame pacing and additional areas still need validation.

OoC's priority is to improve the native experience without compromising the original visual presentation or silently disabling effects. A locked 60 FPS across the entire game is not yet a verified claim.

### Validation

- 13 gameplay chapter replays, 46,800 simulation frames, matched meaningful serialized game state against the Windows reference (one known unused-padding-only difference).
- 13/13 original software-rendered frame comparisons were pixel-identical.
- 23/23 representative HD-2D scene and effect cases matched expected runtime outcomes with zero GL errors.
- All 36 sampled comparison images were byte-for-byte identical between the latest lossless optimization and the preceding physical Thor build.
- The physical companion display was exercised with map, gear and items tabs.

The Windows and Android HD-2D renders exhibit minor GPU floating-point differences, not universal pixel identity. The test suite does not establish complete gameplay coverage or sustained 60 FPS. See [test details and limitations](porting/THOR_DEVICE_TEST.md).

## Credits

This is a derivative native port, not a new recreation by OoC. The project would not exist without the work of these developers and communities:

| Project | Contribution |
| --- | --- |
| [Nintendo](https://www.nintendo.com/) | The original *The Legend of Zelda: A Link to the Past* game and its intellectual property. |
| [snesrev/zelda3](https://github.com/snesrev/zelda3) | Native reverse-engineered Zelda3 engine and asset-extraction foundation. |
| [Waterdish/zelda3-android](https://github.com/Waterdish/zelda3-android) | Native Android port and SDL integration. |
| [samyost1/zelda3-android](https://github.com/samyost1/zelda3-android/tree/4c9aeb8d5568af134230662bd9c05912e151967a) | Android dual-screen foundation, companion UI, ROM setup and platform integration. |
| [promptnpray/zelda-a-link-to-the-past-3d-remaster](https://github.com/promptnpray/zelda-a-link-to-the-past-3d-remaster/tree/f568ee6e2657519d42d7e8d40b223e7bf1d5f34d) | The actual HD-2D remaster renderer, corresponding engine changes, 3D presentation and visual effects. |
| [SDL](https://www.libsdl.org/), [SDL_mixer](https://github.com/libsdl-org/SDL_mixer), and [Opus](https://opus-codec.org/) | Cross-platform runtime and audio dependencies. |

OoC's work is Android ARM64 integration, compatibility adaptations between the existing projects, GLES 3.2 graphics equivalents, handheld performance optimization and validation. Thanks to all original contributors. [Complete credits and license notices](CREDITS.md) include pinned upstream references and the other community projects that inspired the documentation.

## License and disclaimer

The inherited MIT notices for the engine and HD-2D renderer are preserved, as are the licenses of SDL, SDL_mixer, Opus and other included dependencies. Original credits and license notices remain with their respective components.

This is an unofficial fan-developed project, not affiliated with or endorsed by Nintendo or AYN. The project does not distribute ROMs, extracted game data, original soundtracks, or game-save fixtures. Software licenses do not grant rights to original game content, art or music. All trademarks and underlying game intellectual property belong to their respective owners.
