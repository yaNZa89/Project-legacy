# Monster Hunter Native Android 4.4 (API 19)

This branch is a **clean native Android rebuild**. It does not embed or launch PocketDoJa, FreeJ2ME, or another emulator.

## Target
- Android 4.4 KitKat, minimum API 19
- Java / Android Canvas renderer, portrait logical framebuffer 240x320
- Physical keypad input only; no touch controls
- D-pad: movement / menu navigation
- Center / Enter: confirm or contextual action
- Left softkey / Menu: menu
- Right softkey / Back: back
- Numeric keys 1-9 reserved for item/action shortcuts

## Original source resources imported
The original files are bundled in `app/src/main/assets/monsterhunter/`:
- `mhi_9.jar` — original DoJa 5.0 application archive (854,515 bytes)
- `mhi_9.jam` — application metadata (337 bytes)
- `mhi_9.sp` — companion SP resource (56,320 bytes)

The JAR inventory contains 17 entries: five application classes (`main.class`, `a.class` through `d.class`) and twelve game-data resources (`enemy.dat`, `exceldata.dat`, `hitdata.dat`, `idata.dat`, `map.dat`, `mons.dat`, `pal.dat`, `SH903i.dat`, `sozai.dat`, `sset.dat`, `syokibugu`, `tdata.dat`). Initial class roles, bundled data entries, image-table behavior, and server/save dependencies are documented in `MONSTER_HUNTER_REVERSE_ENGINEERING.md`.

## Current state
The launcher activity, fixed-resolution renderer, physical-key routing, title screen, temporary field harness, and a native `MonsterHunterAssetCatalog` are in place. The catalog reads the original JAR and extracts nested ZIP-style resource entries as byte arrays without loading or executing DoJa classes. The temporary field shapes are **not** original game graphics, and this is not yet a playable Monster Hunter port. The native resource catalog now decodes all 54 original GIFs at startup. The title screen uses the original logo, and the field test uses the original village illustration, HUD panel, and map graphic. The proprietary 3D model and animation formats, actual map geometry, combat, and quest systems are not yet integrated.

## Reverse-engineering notes
See `MONSTER_HUNTER_REVERSE_ENGINEERING.md` for the current class map, embedded resource inventory, 54-image extraction, and original network/save dependencies. `MONSTER_HUNTER_IMAGE_INDEX.md` lists all decoded image indices and dimensions.

## Archive analysis
`tools/inspect-monsterhunter-jar.sh` inventories the original JAR, disassembles its classes with `javap`, and probes the binary resources. The Android API 19 GitHub Actions workflow uploads this analysis as the `monsterhunter-doja-analysis` artifact alongside the debug APK.

## Build
Run `gradle assembleDebug`. Minimum SDK remains 19; keep Android 4.4 compatibility and avoid emulator runtimes.
