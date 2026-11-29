# Monster Hunter DoJa archive: first reverse-engineering notes

These findings come from the original `mhi_9.jar` and `mhi_9.sp` imported into this branch. They describe the original application; they are not yet a native implementation of its gameplay.

## Application structure

- `main.class` extends `com.nttdocomo.ui.IApplication`. Its `start()` creates the main canvas class `b` and installs it as the current DoJa display.
- `b.class` extends `Canvas` and implements `Runnable`. It is the main application/game loop. It allocates a 240x320 logical screen, uses DoJa `Graphics3D`, and owns 54 image slots, 54 media-image slots, 63 sound slots, and two audio presenters.
- `b.run()` has a five-state loop (states 0 through 4) that performs startup, resource loading, and game/menu processing. `processEvent(int,int)` records key-down/key-up events in an eight-entry input history and a bitmask.
- `d.class` is a 3D object wrapper: it contains DoJa 3D `Figure`, `Texture[]`, and `ActionTable` members plus transforms and animation/state fields.
- `a.class` is a byte-array decoder/index helper used by the game code. Its constructor builds offsets and decoded integer/byte arrays from a packed byte stream.
- `c.class` is a compact shared state/data helper. Its exact field semantics still need to be mapped from call sites before porting.

The original game uses DoJa 3D rendering and animation, not only a 2D sprite canvas. A native replacement therefore needs a model/mesh and animation path as well as a 240x320 UI renderer.

## Original bundled resources

The outer JAR has 17 entries: five classes and twelve data files. Several data files contain an inner ZIP stream after a small binary header. The CI inspection script now extracts those inner entries.

| Outer resource | Embedded entry found | Initial interpretation |
|---|---|---|
| `idata.dat` | GIF data is present in the binary stream | Image table; original loader allocates 54 image slots and reads length-prefixed image records |
| `tdata.dat` | `t_hue.bmp` | Texture/palette support data |
| `map.dat` | `battle23.map` | Map/terrain data |
| `hitdata.dat` | `hit_24.mqo.mco` | Collision/model-related data |
| `mons.dat` | `ganchieneset05.mon` | Monster/model data |
| `sozai.dat` | `kazansozai.soz` | Material/asset data |
| `sset.dat` | `kazanset03.sset` | Scene/set data |
| `syokibugu` | `pc1_gard_00.mbac`, `gard_00.bmp`, `arm_000.bmp`, `m_pc1.mtra` | Player Figure geometry, texture bitmaps, and animation |
| `mhi_9.sp` | `m_pc1.mtra` | Companion SP package; same player model entry found |

The original `idata.dat` begins with a count of 54 and contains 54 concatenated GIF records. Their boundaries were parsed from the GIF block structure (not by naïvely splitting at signatures), and all 54 images have now been decoded by the native Android catalog. See `MONSTER_HUNTER_IMAGE_INDEX.md` for dimensions and visual identification. The original code also treats image index 19 specially as a paletted image. The native title screen now draws original image 0 (logo); the field test draws image 2 (village illustration), image 5 (wooden HUD panel), and image 22 (map graphic). The `battle23.map` resource has a 20×20 grid with exactly 21 bytes per cell (8,402 total bytes including the two dimension bytes); `MonsterHunterMapData` now validates and exposes those raw records without assigning undocumented meanings to individual fields.

## Indexed resource banks and the main SP resource

The original `b.a(int,int)` method has two distinct paths:

- A **negative first argument** selects `enemy.dat` (`-1`) or `pal.dat` (`-2`). The second argument is a segment index. The bank starts with a one-byte segment count, followed by little-endian 16-bit segment lengths and concatenated raw segment data. This matches the original method's bytecode and the exact file sizes: 131 segments in `enemy.dat` and 18 in `pal.dat`.
- A **nonnegative first argument** reads a range from the main `syokibugu` resource area. It reads a small index table, computes the selected packed block's offset and length, and returns those bytes. Only this path constructs `JarInflater` and extracts a named entry from the returned archive bytes.

This corrects the earlier interpretation: `JarInflater` is **not** applied to the negative-index enemy/palette segments. Those are passed directly to the relevant native DoJa constructors (for example, texture data). The current `MonsterHunterIndexedBank` parser handles only the negative-index bank format; the main `syokibugu` block index and ZIP extraction still need their own native implementation.

The extracted `syokibugu` resource is 51,836 bytes and begins with a three-byte prefix followed by **four concatenated ZIP streams**. Their local-header records were independently decompressed and verified: `pc1_gard_00.mbac` (13,179 bytes), `gard_00.bmp` (16,738 bytes), `arm_000.bmp` (2,222 bytes), and `m_pc1.mtra` (42,019 bytes). The native asset catalog now scans and extracts each ZIP stream rather than stopping after the first one.

## 3D model and animation loading path

The player animation resource `m_pc1.mtra` is 42,019 bytes, starts with the `MT` signature, and declares format version 5 in its first little-endian 16-bit version field. The companion Figure geometry is now identified as `pc1_gard_00.mbac` (13,179 bytes), starts with `MB`, and declares MBAC version 5. Its header reports vertex format 2, normal format 2, polygon format 3, bone format 1, 589 vertices, 439 T3 polygons, 295 T4 polygons, and 47 bones. The exact `m_pc1.mtra` file is also embedded in `mhi_9.sp`.

**Important format distinction:** MTRA is an animation/ActionTable resource, not the polygon mesh format used by `Figure`. MascotCapsule uses MBAC for Figure geometry and MTRA for ActionTable animation. The public reverse-engineering notes for MBAC describe packed vertices, normals, polygons, bones, and a 20-byte encrypted trailer; the MTRA notes identify per-bone animation tracks with fixed-point keyframe transforms. The original DoJa bytecode confirms that wrapper `d` constructs `Figure` and `ActionTable` separately from two resource-bank lookups (`b.a(index, bank)`).

For this Monster Hunter build:
- `MonsterHunterMbacResource` validates the player Figure's MBAC v5 header and reports 589 vertices, 439 triangles, 295 quads, and 47 bones. It does not decode the mesh streams yet.
- `MonsterHunterMtraResource` validates and retains the original `MT`/version-5 animation resource as native data. It does not claim to decode animation frames yet.\n- `MonsterHunterIndexedBank` validates and retains the 131 enemy-bank and 18 palette-bank raw segments. These are separate from the main `syokibugu` ZIP blocks.
- The corresponding Figure geometry bytes have **not** yet been identified conclusively. The original `Figure` bytes are fetched through the game's indexed resource-bank routine; the next reverse-engineering task is to map those bank indices back to the geometry payload and identify whether the game uses MBAC data or a game-specific packed primitive stream.
- `Figure.setTexture`, `Figure.setPosture`, and `Graphics3D.renderFigure` are the original rendering path. The native port must replace all three behaviors with its own mesh, skeleton, animation, texture, and camera implementation.

Useful format references:
- MBAC geometry description: https://github.com/j2me-preservation/MascotCapsule/blob/master/Format_Descriptions/MBAC.md
- MTRA overview and fixed-point animation notes: https://minexew.github.io/2018/12/29/mascotcapsule.html

## Network and save dependencies

The original code contains URL construction and network/save flows, including:
- `sreg/imh_sreg.php?uid=NULLGWDOCOMO&app=...`
- `quest/`
- `&ty=load` and `&ty=save&iq=...`
- connection, registration, membership, and user-data messages

The app also writes to DoJa `scratchpad:///0;pos=...` storage. The native port must replace this with Android local persistence and decide how to handle server-dependent registration/quest/save operations. No assumption is being made that the historical server still works.

## Native implementation status

- Original JAR/JAM/SP files are bundled in the Android app assets.
- `MonsterHunterAssetCatalog` reads the JAR as data, extracts inner ZIP-style resources, parses `idata.dat`, and decodes all 54 original GIF images to Android `Bitmap` objects. It does not load or execute any DoJa classes.
- CI successfully builds the API 19 debug APK and uploads the disassembly/resource-analysis artifact.
- The visible field and hunter marker remain a temporary input/render harness. Original images, 3D models, map geometry, combat, quests, and persistence have not yet been ported.

## Next reverse-engineering tasks

1. Reproduce the `idata.dat` image table and decode all 54 images.
2. Decode MBAC v5 vertex/normal bitstreams, polygon indices/UVs, bone matrices, and the 20-byte trailer; then parse MTRA animation tracks and bind them to the 47-bone Figure.
3. Map the five original game-loop states and key-code semantics.
4. Port player movement, camera, collision, and animation before implementing combat and quest flows.
5. Replace DoJa scratchpad and remote-service dependencies with explicit Android-native equivalents.
