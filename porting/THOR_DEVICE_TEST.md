# AYN Thor Pro validation

These measurements were collected on actual ARM64 Thor hardware. The goal is faithful rendering and gameplay, not merely launching the app. No ROM, original game/audio data, reference replay saves or test screenshots beyond the documented gallery are distributed in source.

## Compatibility and parity

- GLES 3.2, floating-point color buffer and float blending support verified.
- All 29 physical-device shader programs linked; visibility, indexed blending, float MRT and blit tests passed.
- 13 chapter replays, 46,800 simulation frames. Meaningful serialized state matched Windows: 12 exactly, one verified unused-padding-only difference.
- All 13 original software-rendered frame captures matched Windows exactly.
- 23 representative HD-2D scene and effect cases completed with matching runtime state and zero GL errors. Windows versus Android HD-2D images exhibit small floating-point differences.
- For the retained conservative geometry optimizations, all 36 PPU and HD-2D image hashes matched the preceding physical-device build.
- The companion screen displayed live map, gear and inventory; tab switching was exercised on the real lower screen.
- Full interactive input acceptance, audio listening, saves, sleep/resume and long-session thermal behavior remain to be evaluated.

## Measured frame times

The fixed benchmark cases below were repeated twice per compared build with 120 frames per run. Use them as render capacity, not guaranteed presented FPS.

| Scenario | Initial build | Reveal culling + O2 | Viewport culling |
| --- | ---: | ---: | ---: |
| Forest, native 100% sharpness | 44.67 ms | 27.46 ms | 22.77 ms |
| Forest, 960 × 720 | 35.03 ms | 17.91 ms | 12.62 ms |
| Walking forest, 960 × 720 | 35.22 ms | 18.01 ms | 12.69 ms |
| Indoor chapter 02, native 100% | 21.07 ms | 19.91 ms | 19.93 ms |

The latest outdoor/shadow viewport optimization keeps whole-triangle batches that can affect the actual camera or light view, preserves geometry order, and leaves the original shader logic intact. Special position-overriding vertices use the original processing. Native compiler optimization uses -O2 without fast-math. All repeated matched-condition capture hashes stayed identical.

Optional forest benchmarks at native output (single runs): 75% Sharpness, 16.33 ms; 50%, 12.32 ms. Lowering Sharpness changes internal resolution. The default remains 100%. An earlier representative mirror transition produced a brief quarter-second frame spike; sustained minimum FPS across all game sequences is not yet established.

## Reproducing tests

Use the intended physical serial and exact model in the documented parity runner. Supply your own compatible local test inputs, the Windows reference build and matching game data; the source repository does not distribute these. Match resolution, camera, settings, fixed scene timing and simulation state. Treat framebuffer errors, runtime discrepancies and changed comparison imagery as regressions requiring investigation. Keep the original user data and all other apps/device settings untouched.

See [development notes](README.md) and [project credits](../CREDITS.md).
