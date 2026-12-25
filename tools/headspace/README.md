# Vast Forest maps generator

Builds `src/main/resources/assets/omori/headspace/<id>.json` and `textures/headspace/<id>_{low,full,canopy,things}.png`
from OmoriSource (github.com/Escartem/OmoriSource) Tiled maps.

Needs a work dir with `map<id>.json` (project/maps), `D<NNN>.json` (project/data/MapNNN.json) and `../tree.json`
(the repo's file list, for case-insensitive names); tilesets and their images are downloaded into it.

    javac -cp gson-2.10.jar -d cls Tiled.java Hs.java
    java -cp "gson-2.10.jar;cls" Hs <workDir> <omori/src/main/resources> <debugDir> 89 90 92 117 152 ... 354

Grass and flowers (`Hs.DECOR`: tiles of DW_VastForest and DW_Pyrefly) are left out of the ground pictures and written as
things of style 14 (standing and turning like the trees, walked through). Hand-painted grounds (`Hs.USER_GROUND`) are never written; the mod
paints those grounds' flat grass and flowers out when it loads them (client/HeadspaceGrounds).

BLACK SPACE's sequences (`Hs.BLACK_SPACE`) are generated the same way (flat, black wherever nothing is drawn), and
`Bs.java` writes `assets/omori/blackspace/sequences.json` (their order, arrival, door, key, red hands) from their events:

    java -cp gson-2.10.jar Bs.java <workDir> <omori/src/main/resources>

The pier past the EAST FOREST BRIDGE (map 326, VAST FOREST PIER: OMORI's foggy maze of piers, its way back to the
bridge and its music from `D326.json`) is generated the same way; where its trees and lamps stand in the sea the
generator fills the ground with flat colour (water under what is solid), so those tiles were drawn again as OMORI's
floor with `Repaint.java` (the tiles whose ground differed from OMORI's floor: 57 of them). Its sea is DW_VastForest's
water, moving in the mod by itself. Then `Piers.java` draws all its walkways as seen from above (OMORI draws the
east-west ones from the side: their planks' thickness and posts under them) and leaves only the sea under what stands
in it and on the open sea:

    java -cp gson-2.10.jar Piers.java <omori/src/main/resources/assets/omori> 326

Places inside a sequence's (`Bs.INSIDES`: the CHURCH OF SOMETHING, map 456, inside SNOWY HILL's church) are made the
same way (Hs: in `BLACK_SPACE`, its back wall a `STAND` backdrop) and written by `Bs.java` to
`assets/omori/blackspace/insides.json` (their events, no key, no RED HANDS); the mod lets the ways between a sequence
and its inside through (headspace/Headspace: walked into, facing them, when their tiles can't be stepped on).

SNOWY HILL (455) and the CHURCH OF SOMETHING's inside (456) are no longer drawn from what this generator writes for
them: they are built as 3D models by `tools/church` (see its README), which rewrites their `headspace/<id>.json` and
`_things.png` and keeps only the `transfers` and `bgm` written here. If `Hs` is run again for either, run those
generators after it (and its flat ground pictures `textures/headspace/455.png` / `456.png` are not used: delete them).

## Flat cliff faces (`Unface.java`)

The purple cliff faces OMORI draws on the ground (water's banks, drops the mod has no height for) lie flat in 3D: a
drop that isn't one. `Unface.java` paints them out of the ground pictures: along water, the water's own tile repeated
up to the grass's blades (its light and dark edge lines with it); elsewhere the map's plain grass tile. Raised ground's
rounded corners on tiles lowered to the ground (see-through beyond their dark line, where the ground goes on square in
3D) are filled with the grass too. It only touches the tiles drawn flat as they are (not raised cliffs, stairs, ladders,
rocks, raised tops, nor the map's grass tile, or its wall tile on sheer maps), so it can be run again on any ground,
hand-painted ones too (it was run on 97, 99, 100, 102, 103, 104, 105):

    java -cp gson-2.10.jar Unface.java <omori/src/main/resources/assets/omori> [--out dir] [--debug dir] <mapIds...>

`--out` writes the results elsewhere instead of over the grounds; `--debug` writes each map's painted pixels (blue:
water, green: grass, red: faces it couldn't place, magenta: corners filled).

## Moving tiles (`Moving.java`)

OMORI animates some of its tiles (the Vast Forest's water, the NORTH COAST's sea and its waves on the shore, PYREFLY
FOREST's water, falls and glowing buds...). `Moving.java` writes, for each map, the stacks of tiles there that move
(each layer's frames, as its Tiled tilesets animate them) and their pictures (`headspace/<id>_moving.json`,
`textures/headspace/<id>_moving.png`), only where the map's ground still shows them as drawn; the mod draws them moving
under the ground there (client/HeadspaceWater). DW_VastForest's water (its tile 38) the mod finds itself, in any ground,
hand-painted ones too. Run it again on a map whose ground is generated or painted anew:

    javac -cp gson-2.10.jar -d cls Tiled.java Hs.java Moving.java
    java -cp "gson-2.10.jar;cls" Moving <workDir> <omori/src/main/resources/assets/omori> <mapIds...>

`Repaint.java` draws some of a map's ground tiles again as OMORI's floor is there without the tiles `Moving.HIDDEN`
leaves out of that map (NORTH COAST: the grass its trees' canopy hid at its edges, those trees' pieces, the wave piece
by its pier), or copies another of its tiles (`x,y=sx,sy`); run `Moving.java` on the map after it:

    java -cp "gson-2.10.jar;cls" Repaint <workDir> <omori/src/main/resources/assets/omori> 90 1,13 2,13 ... 19,16=18,16

`Moving.MIRRORED` draws some tiles as another tile of the map mirrored left to right (its layers flipped, the sea under
them as it is), moving as it does: NORTH COAST's shore round its pier has its left side as its right (what was under
OMORI's wave piece there never moved). Repaint those tiles too (`Repaint ... 90 7,12 7,13`), then run `Moving.java`.

## Rock piles (`Piles.java`)

NORTH COAST's rocky sides are one pile of rocks (55 x 47 pixels) drawn over and over; some came out of Hs in the tiles'
pieces (and the ones at the map's sides only their half on the map), each standing on its own, showing where it was cut.
`Piles.java` stands each of those piles whole instead, where OMORI draws it (past the map's side for the halves), as the
pile drawing already in the things atlas, the pieces left out (run after Hs on map 90):

    java -cp gson-2.10.jar Piles.java <omori/src/main/resources/assets/omori> 90

## Sand patches (`SandEdges.java`)

NORTH COAST's pink sand patches are drawn on the tile grid's corners (each 32 px grid point sand or grass, each tile by
its four corners, the sand's edge and its blades along the tile's middle lines). Where OMORI's trees hid them their
ground came out cut (straight or canopy-shaped edges without blades, the canopy's pink touches left on the grass).
`SandEdges.java` reads each corner off the ground and draws every tile that isn't as its corners' own (the commonest
drawing of those corners on the map that is as its corners are) as that drawing: the cut edges close with their blades,
the stray marks go. Hand-painted ground: run on its picture as it is (rows from 17 down: the beach, not its shore):

    java SandEdges.java <omori/src/main/resources/assets/omori> 90 17

## Pier ladder (`PierLadder.java`)

The ladder down into the sea at NORTH COAST's pier's end is one of the layers of the sea's tile north of the pier, so it
lay flat on the water. `PierLadder.java` takes it out (that tile moves as the sea round it, its ground the sea's first
frame), puts its picture in the things atlas and stands it there as a thing of its own (`HsMap.Thing.pierLadder`, style
18), which the renderer builds at the pier's end going down into the sea (run after Hs and Moving on map 90):

    java -cp gson-2.10.jar PierLadder.java <omori/src/main/resources/assets/omori> 90 9 6

## PYREFLY FOREST's grounds (`Clearings.java`, `Remnants.java`, `Plateaus.java`)

PYREFLY FOREST (152-163, 349-354) paints its floor dark and its clearings teal, their edges organic (a band of a colour
between them, blades of it into the dark); under its trees the floor goes on in plain tiles, so where Hs stood the
trees up the ground showed squares. `Clearings.java` finds the cuts (8 px or more in a straight line where dark meets
teal, nothing between): a piece whose edges are mostly cuts takes the colour round it (its marks with it); near the
cuts left, the edge is smoothed (a square window's majority) and gets the band and its blades; slivers of trunks (marks
2 px wide, 10 or more tall) go. Run on 153-163 and 349-354 (152 is hand-painted otherwise), which are in `USER_GROUND`
since:

    java Clearings.java <omori/src/main/resources/assets/omori> [--debug dir] 153 154 155 ...

Their rails mended where a tree took a piece (a straight piece of the same rails copied; `Repaint` copies need no
OMORI map): `Repaint <any dir> <res> 156 3,7=4,7`, `158 8,4=9,4`, `160 15,10=15,11`.

`Remnants.java` paints out what is left of a tree on the ground in the boxes given (every pixel not PYREFLY's ground
takes the nearest ground pixel's colour): map 162's five canopy bottoms at its paths' ends:

    java Remnants.java <res> 162 287,159,374,190 671,159,758,190 94,255,182,286 767,383,854,414 158,447,246,478

`Plateaus.java` writes the heights OMORI draws as faces where Hs left the ground flat, from `pyrefly_plateaus.txt`
(levels by rows, kinds 'f' and 'r' by tiles, and `sides`: the map's own face drawn on its raised ground's sides instead
of the playground's cliff, `HsMap.sidesX`): 154's and 156's plateaus (156's with its stairs):

    java -cp gson-2.10.jar Plateaus.java <res> pyrefly_plateaus.txt

`Sink.java` sinks a map's water a block below its ground (`"sunk"`, `HsMap.sunken`): the renderer draws its water
there and stands its banks round it (`"banks"`: a 32 x 16 face in the things atlas; under a bridge, ground with water
moving under it, `"bridges"`: the bridge's side). OMORI's banks' faces lie among the water tiles' moving layers: on
each water tile only the layers that move or are water stay (its ground drawn again from them), and the faces given
(16 rows of a moving cell from the row given) go into the atlas. 158's river (its north bank's face, cell 13 from row
11; its bridge's side, cell 24):

    java -cp gson-2.10.jar Sink.java <res> 158 13:11 24:0

`Foci.java` places PYREFLY FOREST's glitch foci (`"foci"`: middle and reach, map pixels; `client/GlitchFoci`): where its
cliffs still lie flat (ground tiles with no height a sixteenth or more of a face's purple, by blocks of 6 x 6 tiles)
and a few anywhere on walked ground (one per 300 tiles, seeded by the map's id), away from the ways out. There the
forest glitches as by a part that isn't there yet: a knot of glitch curtains, the ground torn, what stands near
jumping and ghosting (`ForestGlitchTraces.near`), its music skipping and out of tune a moment (a little anywhere in
PYREFLY FOREST):

    java -cp gson-2.10.jar Foci.java <res> 152 153 154 155 156 157 158 159 160 161 162 163 349 350 351 352 353 354

## Pinwheels (`Pinwheels.java`)

Hs draws each pinwheel whole (its head, DW_VastForest's pole under it down to the ground, at the very column OMORI
draws it): its grass foot only where it stands on grass (in the water, on a path, the pole goes on down to the ground),
what's left of its foot on the ground taken off, and its head's other drawings (DW_VastForestPINWHEEL's animation:
three, a fifth of a second each) after everything else in the things atlas; a thing that moves has, after its 9 numbers,
how long each drawing shows (ms) and where the others are (u, v, ...), and the mod shows them in turn. Maps 99, 100, 102
and 103 can't be made again whole (their grounds and heights are the user's): `Pinwheels.java` makes them aside and
carries over only their pinwheels (each drawn again where it is in the atlas, its other drawings where the atlas is
free) and takes what's left of their feet off their grounds; nothing else of them changes:

    javac -cp gson-2.10.jar -d cls Tiled.java Hs.java Pinwheels.java
    java -cp "gson-2.10.jar;cls" Pinwheels <workDir> <omori/src/main/resources/assets/omori> 99 100 102 103

## Heights changed in game (the LEVEL WAND)

`omori:level_wand` (creative, or op): on the Vast Forest, right click raises (or lowers, sets, makes a cliff's face of,
stairs of, restores) the tile looked at, or a 3 x 3 / 5 x 5 brush of them (sneak + scroll: mode; alt + scroll: brush;
sneak + right click: picks a tile's height for SET). The map is laid out and drawn again at once. Every change is kept
in `omori_level_edits.json` in the game's folder (`run/` in development), per map: tile `"x,y"` -> `level`, `kind` and
what they were (`wasLevel`, `wasKind`); they are put back on the maps whenever they load. `/leveledits` lists them,
`/leveledits clear [map]` undoes them.

To make them the maps' own, `BakeLevels.java` writes each tile's `level` and `kind` into `headspace/<id>.json`
(`levels` and `kinds`, row `y`, column `x`; nothing else of the files changes) and empties the file (`--keep`: not):

    java -cp gson-2.10.jar BakeLevels.java <run/omori_level_edits.json> <omori/src/main/resources/assets/omori>

then run `Unface.java` on those maps (a cliff lowered to the ground shows its face flat, a raised corner its edge). A
game running meanwhile reads the emptied file again (its maps already as they are now); its grounds' pictures are the
new ones once it is started again.

## BLACK SPACE's sequences gone over (2026-12-10)

- `NoBlack.java`: a sequence's ground without the black round what is drawn on it (the black that hangs together from
  the picture's edges made see-through), so its place floats in its parallax. Run on CAT DISSECTION (451). Run it again
  after `Hs` for that map:

      java tools/headspace/NoBlack.java <omori/src/main/resources/assets/omori> 451

- `NoBasils.java` (2026-12-22): BASIL and STRANGER out of `blackspace/sequences.json` and `insides.json`, as the user
  asked; run it after `Bs.java`, which writes them back. Since 2026-12-23 it does PLAYGROUND (464) too: its scene without a
  word and seen out of OMORI's own eyes ("eyes"), KEL's balls down to the ground ("fall"), no HERO by the bridge, no key
  (the last of KEL?, AUBREY? and HERO? drops it: `friends/FriendsFight`); and MEAT ROOM (509) without its key (one of its
  faceless ones drops it: `faceless/MeatRoom`).
- `FacelessArt.java` (2026-12-23): MEAT ROOM's faceless ones half out of a hole (`bs_faceless.png`: OMORI's own faceless swimmers,
  `bs_mannequins_2`, the water's lines off; BASIL, whom it has not, out of KEL's arms and his mannequin's head), running
  (`bs_faceless_run.png`: the mannequins' walking, leaning and off the floor between steps, till OMORI's running sheets are had) and
  diving (`bs_faceless_dive.png`: the same laid flat); and the holes of the room's floor (`509_holes.json`).

      java tools/headspace/FacelessArt.java <omori/src/main/resources/assets/omori>

- `Watermelon.java` (since 2026-12-22 `tools/church/Recut.java` does it, its tufts one by one): WATERMELON (458) cut again: every tree OMORI's own stamp, by itself, its inside black; its tufts
  standing; nothing drawn on its ground; its clouds kept. It rewrites `headspace/458.json`'s things and
  `458_things.png` / `458.png`. Run it after `Hs` for that map (it needs `maps/map458.json`, `maps/BS_BasilDeathTrap.json`
  and that tileset's picture in the work dir):

      java -cp gson.jar tools/headspace/Watermelon.java <workDir> <omori/src/main/resources/assets/omori>

## Grass and flowers lying flat in the grounds, and clumps of them (`FlatDecor.java`)

The grounds painted by hand (`Hs.USER_GROUND`) are never written again, so whatever `Hs` learnt to stand up after they
were painted lay flat in them, and the mod paints out of a ground only what stands on it already
(client/HeadspaceGrounds.erase: a thing's picture where the ground shows it pixel for pixel). And some pictures held
several things (DW_VastForest's tile of three flowers, 6,20; two flowers whose leaves or heads touch; the clearing's
three tufts and three jars): stood up as one picture, the lowest touched the ground and the others hung in the air
(the user, 2026-12-13: "se estan tomando 3 flores como 1 solo sprite y se esta representando con 1 floor en el suelo y
las otras 2 flotando en el aire cuando deberian estar las 3 tocando el suelo como sprites/modelos individuales").

`FlatDecor.cut` cuts a picture into its objects. First the known flowers, each WHOLE: the kinds of flower are learnt
from the DECOR tiles (`learn`: a tile's part no wider than 12 px with one head is one kind, its picture kept), and a
kind's picture is placed wherever every pixel of its head (its white lights too) is drawn exactly so and at least one
of its leaves; the object is the kind's picture entire, so a flower whose leaf another flower was drawn over gets its
leaf back (the first cut had given two pixels of the yellow flower's leaf to the blue one drawn over it, and the user
saw it: "la flor amarilla tiene una parte mal recortada en algunos patrones", 2026-12-13). Then the rest: a head of no
known kind (its own colours, four-connected, white with it) with the leaves reached from it through the leaf colours
(touching leaves to the nearest foot); a tuft's blades (teal) standing together within 2 px, as `Hs` cuts a tile;
anything else (a pot, a jar) by four-connection alone; specks under 4 px join what is within 2 px, else are left out.
The colours that tell leaves (`LEAF`) and blades (`TEAL`) and the kinds are the VAST FOREST's: PYREFLY FOREST's
flowers would not be cut right.

Three jobs, all on the mod's data (the ground files are never touched):

- `split ids...`: every style-14 thing of those maps whose picture cuts into two or more objects is replaced by one
  thing an object, each standing where its own foot is drawn (its sub-picture put in the map's things atlas unless it
  is there). Run on 2026-12-13 for the VAST FOREST's maps 89, 90, 92, 95, 96, 97, 99, 100, 101, 102, 103, 104, 105 and
  117: 326 things split into 840 (the 25x18 three flowers into 3, the 19x17 / 19x18 / 20x20 pairs into 2, the
  clearing's 30x28 three tufts into 3, 26x22 into 3, 24x26 and 32x24 into 2, the three jars into 3).
- `write ids...`: what still lies flat in those maps' grounds is stood up. Every known picture (each DECOR tile's parts
  and every style-14 picture of every map, each cut into its objects) is looked for in the ground at every offset,
  pixel for pixel, biggest first and never twice over the same pixels, after the things standing there already have
  been painted out as the mod paints them out at load (the first run, 92f9ea5, scanned the raw ground file, where the
  standing things' pixels remain, and stood 433 pictures up over things that stood there already: undone). A thing of
  style 14 is added for each match (its picture at the bottom of the map's things atlas unless the map has it; the
  atlas grown to the next power of two when full); the mod's loader paints the flat copy out (`HeadspaceGrounds.erased(id)`
  says how many pixels, for the tests). Run on 2026-12-13 for 92, 95, 96, 99, 100, 102, 103, 104, 105 and 117 after
  the split: 36 flat ones stood up (99: 9, 102: 3, 104: 9, 105: 10, 117: 5), nothing it knows left flat. Not run on
  PYREFLY FOREST's maps (152..163, 349..354: their tufts and flowers lie flat too, and DW_Pyrefly's pictures are needed
  to find them all) nor on BLACK SPACE's (what lies flat there lies flat on purpose, `Hs.FLAT_AREAS`).
- Neither: every map with things is only looked at (a sheet per map with flat ones in `outDir`, boxed in their ground,
  and `report.txt`).

    javac -cp gson-2.10.jar -d cls FlatDecor.java
    java -cp "gson-2.10.jar;cls" FlatDecor <omori/src/main/resources/assets/omori> <DW_VastForest.png or -> <outDir> [split|write] [mapIds...]

`Hs.transfers` takes an event's transfer for a way one walks into only on a page with trigger 1 (player touch) or 2
(event touch): a page talked to (trigger 0: "daddy", map 96's "Mari" at the picnic, map 98's "BASIL_SOMETHING") or run
as the map starts (3, 4: "INITIALIZE") is OMORI's story, not a door. Each such way to a map the mod doesn't have had
been sealed by the engine with unseen walls (the middle of the blanket, 2026-12-13; three blocks north of BASIL's
desk, the same day: "hay una colision fantasma"). Map 92's "SHAWN" (to 490) was dropped by hand on the same reading.

## The station by the playground (`StopCut.java`)

Map 95's style 6 thing is one picture in OMORI. `StopCut` cuts its bollards, its timetable and its bench out into pieces of
their own (row 1250 of `95_things.png`, free room) and carries the platform and the wall on where they were;
`headspace/StopParts` says where each stands. Run it after `Hs.java` has written map 95 again (done already: it does nothing):

    java StopCut.java <omori/src/main/resources/assets/omori/textures/headspace/95_things.png>

## MEAT ROOM's faceless ones, without the game (`CordonSim.java`)

How `faceless/Cordon` (who goes straight for OMORI, who shuts its ways) does against an OMORI that only runs: hits a minute, all of them
after it against as they are. For trying its numbers before a run of the game:

    javac -d cls src/main/java/com/omori/omorimod/faceless/Cordon.java tools/headspace/CordonSim.java
    java -cp cls CordonSim [how many] [OMORI's blocks a second]

## NEIGHBORHOOD's houses

`Houses.java` cut each house of map 505 from the shadow drawn with it (the shadow lies on the ground, the house stands and is solid as
drawn, on its walls' foot), set its door's step apart, before it, and opened the tiles under them. Run once; the map says `"housed": true` and it does nothing to one that does.

    java -cp gson.jar tools/headspace/Houses.java <omori/src/main/resources/assets/omori>

## The TRAIN STATION's fences (`PicketCut.java`)

Map 105's picket fences are drawn as BASIL's crops' (the user, 2026-12-25). After `Hs.java` has made map 105 again:

    java tools/headspace/PicketCut.java src/main/resources/assets/omori
