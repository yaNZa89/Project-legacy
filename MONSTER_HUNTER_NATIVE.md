# Monster Hunter Native Android 4.4 (API 19)

This branch starts a **clean native Android rebuild**. It does not embed or launch PocketDoJa, FreeJ2ME, or another emulator.

## Target
- Android 4.4 KitKat, minimum API 19
- Java / Android Canvas renderer, portrait logical framebuffer 240x320
- Physical keypad input only; no touch controls
- D-pad: movement / menu navigation
- Center / Enter: confirm or contextual action
- Left softkey / Menu: menu
- Right softkey / Back: back
- Numeric keys 1-9 reserved for item/action shortcuts

## Current state
The first engine harness is in place: launcher activity, fixed-resolution rendering, keypad event routing, title screen, and a temporary field used to verify movement and input. Temporary shapes are **not** original game graphics and this is not yet a playable Monster Hunter port.

## Required source material
The Monster Hunter DoJa game archive and its companion JAM/SP resources are not currently present in this repository or the accessible file library. They are required to inspect the original assets, maps, scripts, item data, animation frames, and gameplay rules. The next implementation stage is to import and analyze those resources, then replace the temporary field with the actual game systems.

## Build
Use the repository's existing Android Gradle setup and run:
`gradle assembleDebug`

Minimum SDK remains 19. Keep dependencies compatible with Android 4.4 and Java 7/8-era Android APIs.
