# Original Monster Hunter image index

The 54 GIF records below are stored sequentially in the original `idata.dat` stream. They were extracted by parsing each GIF block rather than splitting at the next signature, so embedded GIF data is preserved exactly.

| Index | Dimensions | Visual contents (observed) |
|---:|---:|---|
| 0 | 210×147 | Monster Hunter i title logo |
| 1 | 14×16 | Copyright mark |
| 2 | 240×224 | Village overview illustration |
| 3 | 160×80 | Character portrait strip |
| 4 | 80×16 | Narrow terrain/texture strip |
| 5 | 240×84 | Wooden UI panel with crest |
| 6 | 30×30 | Diamond selection marker |
| 7 | 144×47 | Framed menu/control panel |
| 8 | 16×16 | Red X marker |
| 9 | 21×42 | Small effect/ornament |
| 10 | 19×24 | Small icon |
| 11 | 16×19 | Red directional marker |
| 12 | 142×100 | Text menu labels |
| 13 | 28×27 | Circular crest |
| 14 | 20×18 | Small UI icon |
| 15 | 82×28 | Quest clear/fail/retire labels |
| 16 | 130×54 | Small colorful UI glyphs |
| 17 | 116×53 | Decorative/action glyphs |
| 18 | 61×24 | Item/character graphic |
| 19 | 256×16 | Long green decorative strip |
| 20 | 108×24 | Small item graphic |
| 21 | 8×16 | Small marker |
| 22 | 115×130 | Blue numbered map graphic |
| 23 | 57×90 | Building illustration |
| 24 | 24×18 | Grass/ground tile |
| 25 | 12×12 | Small white icon |
| 26 | 160×100 | Blue map panel |
| 27 | 16×8 | Tiny map marker |
| 28 | 80×16 | Blue map fragment |
| 29 | 60×12 | Ground/rock strip |
| 30 | 1×1 | Transparent/solid pixel |
| 31 | 160×100 | Map/terrain panel |
| 32 | 160×100 | Map/terrain panel |
| 33 | 80×16 | Lava/rock texture strip |
| 34 | 80×16 | Dark terrain texture strip |
| 35 | 80×16 | CAPCOM logo |
| 36 | 80×16 | Purple status/effect icon |
| 37 | 80×16 | Yellow status/effect icon |
| 38 | 80×16 | Green status/effect icon |
| 39 | 200×37 | CAPCOM logo |
| 40–50 | 24×24 each | Small item/status icons |
| 51 | 48×48 | Round icon |
| 52 | 200×110 | In-game HUD/screen graphic |
| 53 | 148×13 | Narrow text/texture strip |

## Native renderer integration

- Index 0 is drawn on the title screen.
- Index 2 supplies the village artwork on the field test screen.
- Index 5 supplies the field HUD panel.
- Index 22 is drawn as the map overlay.

The native catalog decodes all 54 GIFs to Android `Bitmap` objects from the original JAR at startup. The player character is still a temporary marker; the original 3D `.mtra` model and animation format remain under investigation. Visual descriptions above are identification notes from the extracted images, not claims about undocumented game logic.
