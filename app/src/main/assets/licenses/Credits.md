# Credits and source provenance

This repository is a native Android adaptation of existing community work for the AYN Thor. Its aim is to retain the Windows HD-2D remaster's original design and gameplay, adding compatibility with the handheld's ARM64 platform and dual-screen layout. We are grateful to the developers who made this possible.

## Direct upstream projects

| Project | Attribution and source |
| --- | --- |
| The original game | Nintendo, *The Legend of Zelda: A Link to the Past* (SNES). All original game intellectual property remains with its respective rights holders. |
| Zelda3 | [snesrev/zelda3](https://github.com/snesrev/zelda3), reverse-engineered native game engine; inherited license names snesrev (2022) and elzo_d (2021). |
| Zelda3 Android | [Waterdish/zelda3-android](https://github.com/Waterdish/zelda3-android), original Android port. |
| Dual-screen Android | [samyost1/zelda3-android](https://github.com/samyost1/zelda3-android/tree/4c9aeb8d5568af134230662bd9c05912e151967a), branch `dual-screen` at commit `4c9aeb8d5568af134230662bd9c05912e151967a`. This supplies the Android base, game setup, platform integration and companion display. Its upstream README credits Claude Code and opencode for assistance on the dual-screen mod. |
| HD-2D remaster | [promptnpray/zelda-a-link-to-the-past-3d-remaster](https://github.com/promptnpray/zelda-a-link-to-the-past-3d-remaster/tree/f568ee6e2657519d42d7e8d40b223e7bf1d5f34d), pinned at `f568ee6e2657519d42d7e8d40b223e7bf1d5f34d`. This supplies the remaster renderer, scene systems and corresponding engine changes. It is the reference for our parity tests. |

Exact upstream source revisions are recorded above and the remaster revision is recorded in [UPSTREAM-COMMIT.txt](app/jni/src/hd2d/UPSTREAM-COMMIT.txt). The original Android documentation remains available at the pinned Android source. The screenshots in the README are captures of this port running on physical Thor hardware.

## Work specific to this adaptation

The Thor adaptation is maintained by OoC with AI-assisted development. The contributions in this branch are Android ARM64 build/toolchain integration, reconciliation of the two upstream engine variants, GLES 3.2 equivalents for the original graphics pipeline, isolated app identity, Android runtime integration and repeatable parity testing. The existing HD-2D renderer and existing second-screen UI remain credited to their upstream authors. We do not claim authorship of the original game, original remaster or original Android port.

## Other community projects and documentation precedents

We reviewed how other native ports introduce their source lineage, state device-specific support, require user-provided game files and distinguish tested features from work in progress:

- [Zelda 64: Recompiled](https://github.com/Zelda64Recomp/Zelda64Recomp): an example of explaining native recompilation, compatibility and original-game requirements. Its implementation and technical approach differ from ours.
- [A Link to the Past 3DS](https://github.com/EstebanPdN/zelda-alttp-3ds): a related community dual-screen adaptation, useful as a documentation example for hardware-specific input/display support and source credits.
- [Original Zelda3](https://github.com/snesrev/zelda3) and its [Android dual-screen descendant](https://github.com/samyost1/zelda3-android): direct foundations for this project, not merely inspiration.

The first two are documentation references, not dependencies, code imports, collaborators or endorsements. In technical terms, this repository adapts a reverse-engineered native port and HD-2D renderer; it is not a new static recompilation tool or an emulator.

## License notices

- [Inherited engine MIT notice](app/jni/src/LICENSE.txt)
- [Pinned remaster's MIT notice](app/jni/src/hd2d/UPSTREAM-LICENSE.txt)
- [SDL credits](app/jni/SDL2/CREDITS.txt) and [SDL license](app/jni/SDL2/LICENSE.txt)
- [SDL_mixer license](app/jni/SDL2_mixer/LICENSE.txt)
- [Bundled Opus license](app/jni/src/third_party/opus-1.3.1-stripped/COPYING)

Preserve all original copyright and license notices when redistributing eligible source or binaries. Do not interpret any source-code license as a license to distribute original game data. No affiliation with or endorsement by Nintendo, AYN or the listed community projects is implied.

## ROM-only installation support

Version 2.0.2 adapts the existing MIT-licensed extraction tools from the pinned HD-2D remaster / Zelda3 source (the assets directory): the resource extraction and compilation modules, resource-format tables, and ROM reader. OoC's Android bridge uses the user's own local input, avoids image dependencies by reading the original ROM-format sprite/font data directly, and cleans the temporary workspace. No original ROM, pre-extracted game data, soundtrack, or extraction patch is included.

- [Chaquopy 17.2.0](https://github.com/chaquo/chaquopy): Python SDK for Android (MIT).
- [CPython 3.10](https://www.python.org/): Python runtime (Python Software Foundation and other inherited licenses).
- [PyYAML 6.0.3](https://github.com/yaml/pyyaml) and [LibYAML](https://github.com/yaml/libyaml): YAML parser/emitter (MIT).

Dependency license notices are included in the app at app/src/main/assets/licenses, alongside the original engine and renderer notices. All game files are generated locally from the player's own supplied input.
