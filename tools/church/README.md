# The CHURCH OF SOMETHING in 3D (maps 455 and 456)

BLACK SPACE's last sequence, SNOWY HILL (OMORI's map 455) with the church on its top, and the church's inside (map 456),
built as 3D models out of OMORI's own flat tiles. Nothing is drawn by hand: every face of the models is a piece of the
maps' own pictures (github.com/Escartem/OmoriSource), put where the picture says it is.

## How a flat map is read into 3D

OMORI draws a map in one oblique view: the ground seen from above, and whatever faces south seen from its front, on the
same grid of 32 px tiles. So a floor at depth z and height h is drawn at row z - h, and a wall standing at depth z0 from
height h0 to h1 at rows z0 - h1 .. z0 - h0. Each tile therefore has a 3D role (ground at a height, a face, a thing's top
or front), and a right model, looked at in that same view, gives back the map's picture: `coverage()` in both generators
draws that and counts what of the picture is used (the check that nothing was left out or put twice). The mod's scale:
two blocks a tile, 16 px a block.

- `Outside.java` (455): a snow tile is ground at its terrace's height (0, 10, 18, 26, 36, 68 blocks); a flight of steps
  climbs two blocks a row of tiles; the rock under a terrace's snowy rim is its sheer face, standing where the terrace
  ends (its top goes on over the rows where the face is drawn); the pines and the picnic basket are left to the mod as
  things (they turn to whoever looks). `ChurchOut.java` is the church itself, from its drawing (layer "GROUND- III"): its
  front an elevation, its roofs rows of slabs, its belfry in square faces and its spire a finely stepped square pyramid; its sides and back, which OMORI
  never draws, made of the same boards.

  OMORI draws each cliff as a round tower: its end columns a row further back, its foot curving up at both ends with
  see-through corners over the lower terrace's snow, and the snow shaded as an edge wherever the 2D has something else
  beside it. The model's cliff is a sheer flat face and its top a flat floor, so two things of that art are drawn anew
  (`snowEdges()`, `faceStrip()`; the map's pixels changed are kept in `altered`): every quarter of a snow tile has the
  edge the model's floor really has there (none where it goes on or meets a wall's foot, one where it ends), and a
  face's column has its own rock where the 2D shows the snow under it, its foot's curve drawn over that rock.
- `Inside.java` (456): the nave's floor where it is drawn; the platform as high as its drawn front (10 blocks), with its
  20-step stair sunk between two cheeks; the back wall one elevation over it (windows, columns, chandeliers), with the
  runner OMORI climbs up it as a ladder; pews, pots and pillars as boxes with their drawn fronts and tops; OMORI's own
  light (its dark layers and glows) baked into the pictures.
- `BasilMound.java` (96, the Vast Forest's PATH TO BASIL: the mound before the OLD SHOE, tiles 8..13 x 63..67 only;
  2026-12-12): a terrace of TerrainTiles' grass with its lilac face (one tile tall: two blocks), shaped as a U round a
  way in two tiles wide; the pink steps (drawn two rows tall, as a one-tile rise is in OMORI's view) climb up the face's
  row to the terrace's height, as the engine's own steps do (four of half a block); up there, between the trunks of
  the two trees on the terrace's arms, OMORI draws only dark: the way in under the trees' tops, two tiles deep, dark
  as drawn (its floor, walls, back and roof), with OMORI's own transfer to the OLD SHOE at its first tile. What OMORI
  never draws, the mound's bulk behind that face, is a hill of blocks of varied sizes (`HILL`: each block column's
  height in halves, from the terrace's two blocks at the front and the outer sides to six and a half over the way in;
  the user's "puedes usar cubos mas pequeños con tamaños variados para crear la estructura"), drawn as the mod draws the
  forest's own raised ground beside it, the front included: each face the mod's cliff picture (`textures/headspace/
  cliff.png`: a face two blocks tall the whole of it, as a ledge's; a lower one its lower rows, the lilac and its dark
  foot, as the mod's stairs' sides; a taller one its grass lip once, its lilac going on, its foot at the bottom; never
  stretched), each top the map's own plain grass tile. Nothing of OMORI's drawing of the terrace's edges is on the
  model: the user's "has usado texturas de bordes de la piedra que no debes usar ya que estas no encajan con la vista 3d,
  usa las que tienen el resto de bloques de tierra del vast forest" (2026-12-13, on a first version that laid OMORI's
  rim quarters on the outer tops and its face tile on the front). The hill is a slope of steps of half a block and a
  block, never more between two columns that touch (the user's "escalonada y desescalonada no ser tan cubica y con
  cortes tan bruscos de altura"): up from the clearing's ground north of OMORI's terrace (three rows of tiles more,
  60..62, the model's too), over the crest behind the way in, down to the mouth (the roof over the way in stepping down
  to it) and the sides of the steps. Either side of the way in the hill stands as high as the room's roof: the way in
  is a tunnel, covered on its sides (the user's "debe estar la entrada cubierta por los lados como una cueva real",
  2026-12-13); its first block from the steps is lit (the hill's lilac on its sides and over it), OMORI's dark begins a
  block inside ("la parte oscura de la entrada debe estar hundida un poco adentro de la cueva"). The trees stay the mod's things, standing up the
  hill where their feet are (`"raised"` per tile); the two that flank the way in stand on columns over the room's
  ceiling, so that their pictures, turned to whoever looks, cannot reach into the room (the user's "hay un arbol
  sobrepuesto en la pared"); the one OMORI stands on the way in's west edge is moved a tile west: see REVISION.
  The rest of the map stays the tile engine's: the model covers those tiles only (`"builtArea"` in
  `headspace/96.json`, `HsMap.builtAt`; the engine draws nothing there and the model's solids, the hill, the roof and
  walls of the way in, are `hs_built` blocks over the tiles' own ground). It rewrites the tiles' cells, levels and
  kinds inside the area (and the row south of it back at the ground), keeps everything else.
  The path before it goes on under the hill (`path()`): OMORI's row of it, repeated north (2026-12-26).
- `BasilCave.java` (97, the OLD SHOE's clearing, the whole map; 2026-12-12): the map's tiles, trees and flowers stay
  the engine's, dimmed (`"tint": 0.7`: OMORI's shade of black at alpha 0x4D over the whole map, its "ABOVE ALL - II"
  layer); the model adds the cave round them, the user's "se debe entender como una cueva": a dome of the mod's earth
  picture, stepped a block at a time from 5 blocks at the map's sides to 17 over the clearing, a block thick, walled
  down to the ground round the map's edge, all solid; where OMORI's columns of light end (general_use 227), a square
  shaft of light two blocks wide from the ground up through a hole in the dome, see-through and as bright as drawn
  whatever the tint (`glow`), its picture OMORI's column's own alpha turned into light; where OMORI thins its shade on
  the ground (257, 484, 256), the ground's own picture again a hair over it, at the brightness the shade lets through;
  the way out (the path's last tiles, OMORI's transfer south) a dark opening in the south wall, the path darkening
  into it. The shoe stays the mod's own picture among the json's things, where OMORI draws it, but fixed facing south
  (style 1, `HsMap.Thing.fixed`) instead of turned to whoever looks (the user's "que el zapato ya no siga la camara del
  jugador", then "el zapato dejalo como antes solo que no siga la camara"); its tiles keep OMORI's collision but its
  door's tile, open (one walks onto OMORI's transfer tile). (A second round had built it as a body of slices with its
  door in a niche, used by right-click too: undone at the user's word; `"doors"` in a map not built as a whole stays in
  the engine.) Everything else of the json is kept, but for the tree at (417, 994), the clearing's south edge's, taken
  out at the user's word (2026-12-13), and the shoe's picture in the things atlas is cleaned to its one connected
  drawing (`keepLargest`: a flower of the ground cut with it by the flat generator hung in the air by the shoe's top).
- `BasilPlants.java` (97): the plants OMORI lays in the clearing's ground layers that the hand-painted ground
  (`textures/headspace/97.png`) still showed flat (the flat generator read none of the layer "GROUND- III": its flowers
  and tufts, the two plant pots and the jars at the shoe's foot) made things of the map (style 14, standing and turning
  as the rest; OMORI's own tiles as their pictures, one a tile, in a band under the things atlas; FlatDecor's `split`
  later cut each such picture into its tufts and flowers, tools/headspace/README), and every standing
  plant painted out of the ground picture (a pixel exactly as the thing's has it, given the nearest colour that stays).
  Run once on the committed files: `java -cp "cls;gson.jar" BasilPlants <omoriFiles> <assets>`.
- `BasilStages.java` (96, 97 and 98 as they get later in OMORI's story; 2026-12-16): other looks of those maps, each its
  own files ("97_s1", "97_s2", "98_s1", "98_s2", "96_s1", "96_s2"), from the mod's own pictures recoloured colour by colour by what
  OMORI's later maps (357, 358, 431, 434) have at the same places, and each thing's picture changed for the same tile of
  the dead forest's tilesets. Run it again after any change to those three maps. The mod: `headspace/BasilStage`.
- `BasilHouse.java` (98, BASIL's house: the OLD SHOE's inside, its one room, tiles 5..15 x 3..13; 2026-12-13): the floor
  where OMORI draws it, its two lower corners' black masks read as notches of half a block; the north wall a face four
  blocks tall (its two drawn rows of paper) at the foot of those rows, a tile further south at the room's two upper
  corners; the walls OMORI never draws the same paper with its skirting wherever the floor ends, following its outline
  at half blocks; the ceiling the floor's boards; the furniture against the north wall as deep as its drawn feet say,
  boxes and square slices with the drawn fronts and tops and the things' own colours on the sides (bookshelf, stove
  with its hood, pipe and fire, the wall shelves with their pots, dresser and globe, bed, desk on its legs with its
  cloth and sprout, chair with its back, the hanging pot on its strings); the window and the garland flat on the wall;
  the plants on the floor the map's things (style 14); the doorway south of the mat with a dark passage behind it.
  The stove's fire is the map's own moving tiles alive on the model (quads with a `moving` kind, below). What stops a
  player there is the model's own solids: the walls, each piece of furniture at its drawn size, each plant's pot
  (inside a built area the engine lays no wall over a shut tile beside walkable ground, `Headspace.trunksOnly`, and
  things of style 14 are walked through); the door's tile (10, 13) is opened in the json, so that one walks onto
  OMORI's transfer tile (a way with no `face` fires only standing on its tile). The second round (the user's review,
  2026-12-13): the stove's hood in the body's proportion and its pipe one size; the lamp a flat picture with its
  pixels' thickness, fixed; the bed as long as drawn on the floor, its headboard in slices (stepped corners); the
  candle on the desk cut whole by colour and the cloth made whole under it; the chair's back two posts and two slats;
  the hanging pot's strings behind the leaves' plane. The plants turn again: `HsMap.Thing.fixed` had been left
  `style >= 1` by the mound's rounds (every decor thing of every map stood facing south); `!decor()` is back in it.
  The third round (the user's review of the second, 2026-12-13): the chair as the first round's, its back one panel
  the seat's depth in the seat's own picture, the seat ending where the panel begins (no face in another's plane); the
  lamp cut alone (the dresser's top under its foot had been cut with it); the candle on the desk a thing of the map of
  a new style, 16 (`HsMap.Thing.thin`: decor a pixel thick, turning to whoever looks), standing on the desk's top by
  the map's `"raised"` (its tile raised 9 px for things), and the cloth under it made whole by mirroring (across the
  diamond's middle column, else its middle row, else a pixel as far from the middle, else its inner pink); OMORI's
  "BASIL_SOMETHING" event (trigger 0, talked to) no longer a way to map 148, whose sealed tile was the user's "colision
  fantasma" north of the desk (`Hs.transfers` keeps only pages with trigger 1 or 2, tools/headspace/README).
  The fourth round (2026-12-13, the user's review of the third): the floor's things one a pot, a candle or a jar
  (`pieces`: a tile's drawing cut into its four-connected pieces, what hangs within 3 px over a piece and inside its
  width joined to it (a sprout over its pot, a flame over its candle), eight-connected, bits under 8 px left out:
  OMORI's sparkles on the ground round the pots; 15 pictures -> 31 things; the fifth round, 2026-12-14: the desk's
  candle a thing of style 14 like them, no longer the pixel-thick 16), each standing where its own foot is drawn
  but moved a pixel at a time away from a wall
  until the circle its picture turns in (w/2 + 1 px) is all over the floor (`addPlant`, four moved); the desk's candle
  the floor candles' own picture (`floorCandle`: the first piece with a white flame at its top, no wider than 12 px),
  still a pixel thick (style 16); the chair's back legs back under the seat (four legs) and its back a panel over the
  seat only, 14 px tall, one solid pink of the desk's (g2 420,300), the seat going on under it to its east side.
  The fifth round (2026-12-14): the seat square, 11 x 11 px on four legs, its middle on the desk's (DESK_Z); the back
  over its east 4 px, 14 px tall, each face the seat's picture with its rim in the chair's darkest purple (`rim`,
  `darkest`); the desk's candle a thing of style 14 like the floor's.
  Stage 2 (the house overgrown): OMORI draws brambles only on the floor's sides and bottom of its flat map; its own
  strips of them go on along the side walls and the south wall (`overgrown`, 2026-12-26), and the json's `"hole"` lists
  where the floor is gone, in blocks (headspace/BasilHole asks there whether to jump); down from its edge the floor's
  boards on end, darker and darker (`pitSides`).
- `Recital.java` (381, the RECITAL STAGE, where STRANGER is fought; 2026-12-27, its hall walked since 2026-12-31): the
  stage's boards a tile (two blocks) over the hall, OMORI's four rows of them and as deep again twice over behind; its
  curtain, OMORI's drawing whole, standing on the stage's front edge; three steps of the stage's own boards down from the
  middle of it, as wide as the carpet; the carpet where OMORI draws it (from row 17; before that its picture is black);
  the 882 chairs, one where OMORI has one, of BASIL's chair's design in OMORI's greys, darkened as OMORI's dark lies over
  their row, in the way as they are built (`mesh.wall`: seat and back). The floor between them is black in OMORI's picture
  and nothing in the model (dark red in `recital_tops.png`). The stage's front is open in the json: who may go down is the
  mod's, a block that is shut or open to each (`stairs/HallGateBlock`). Without its last argument it writes only the views
  and the floors from above.
- `Kit.java`: what all use (pictures, the Tiled map with its tilesets, the mesh of textured quads and its atlas, the
  offline camera). `Data.java`: the map as the mod's tile engine reads it (455, 456).
- To read a map before building: `MapRender.java` (the map as OMORI draws it, each layer alone, a grid with the tiles'
  numbers and the events; or what every layer lays on given tiles) and `Legend.java` (the distinct tiles of a layer and
  the layer as a grid of them: the list to sort into roles).
- To check a model before any game run: `Look.java` (the offline camera, by hand), `Tops.java` (its floors from
  straight above) and `Diff.java` (the tiles in which two pictures differ: a change's before and after).

`coverage()` cannot see everything: it looks at the model as OMORI looks at its map, and there what OMORI shades for
that view only is right. The marks the art leaves on a floor that goes on (the round cliffs' edges, above) only show
from other places: from above (`Tops`), from low and from the sides (`Look`, then in the game).

- `BasilMound`'s hill since 2026-12-22 (the user's "es demasiado cuadrada podrias redondearla mas"): a dome of columns half
  a block wide on an oval foot (`dome()`), the roof over the way in stepping down with it (`ROOF_TOPS`); the way in's sides
  flush with the hill's first columns, so that nothing of the inside is seen between them. The tree the user pointed at
  (thing at 385, 1698 of map 96) is left out there; `BasilStages` follows.
- `ShoeGrass.java` (97 and its later looks): the OLD SHOE's sole drawn again where the grass before it was cut with it.
- `Recut.java` (BLACK SPACE's flat maps 445, 448, 454, 458, 459, 460, 463, 464, 505, 506, 508; 2026-12-22): every kind of
  thing is a stamp (a rectangle of a tileset's tiles, as OMORI's mappers laid it), so that each tree, fence, pole, flower
  or body stands by itself on its own foot, with the ground of OMORI's other layers whole under it; and
  `headspace/<id>_moving.json` / `.png`: which tiles of the ground move, from the tilesets' own animations. It replaces
  `tools/headspace/Watermelon.java` for 458. Fences are style 19 (rails and pales as drawn, thick), bodies
  on their side style 21 (turned to the camera, a pixel thick). Its base is the map as Hs left it (commit e9a229fd): never its own output.
  For 451 it only takes the floor and the tools out of the table's picture; the tools lie on it (style 20).
- `Hedges.java` (463, segment 14; 2026-12-22): the wood round the path as a model over the flat map (no `builtArea`): each
  tile of wood beside the path a mass with OMORI's trunks and leaves on every side, lower towards the river; the stump, its
  picture 4 px thick, solid as drawn; and what happens there otherwise than OMORI's (`story`: where the key is, no raft), written into
  `blackspace/sequences.json`. After Recut 463.
- `Seams.java` (2026-12-23): how many pairs of a model's faces are in one place with other pictures (z-fighting), printed
  before 460, 462 and 463 are written. 463's must be 0; 460's and 462's are inside things (ladders' joints, feet on floors).
- `Tower.java` (460, segment 12; 2026-12-23; run by TreeHouse): the scaffolding under the decks, the water under
  everything, the decks' undersides and edge, the ladders.
- `TreeHouse.java` (460's tree house and 462, its inside; 2026-12-22): outside a model on the top deck (`"builtArea"`
  22, 10 to 23, 10), whose front is OMORI's drawing and whose sides, back and roof are made of its boards and tiles;
  inside a room of OMORI's own tiles, its things boxes with their drawn tops and fronts, and what each says when used
  (`blackspace/insides.json`).

## Running them

They need a folder with OMORI's files as in the repo (`maps/map455.json`, `maps/map456.json`, `maps/map96.json`,
`maps/map97.json`, the tilesets' `maps/*.json` and `img/tilesets/*.png` those maps name, and the maps' events
`data/Map455.json`, `data/Map456.json`), and gson. The mound and the cave read the mod's own pictures too (the cliff and
earth pictures, the maps' grass tiles and things), so they are run from the repository's root:

    javac -cp gson.jar -d cls tools/church/*.java
    java -cp "cls;gson.jar" Outside <omoriFiles> <outDir>                 # offline views and coverage only
    java -cp "cls;gson.jar" Outside <omoriFiles> <outDir> src/main/resources/assets/omori
    java -cp "cls;gson.jar" Inside  <omoriFiles> <outDir> src/main/resources/assets/omori
    java -cp "cls;gson.jar" BasilMound <omoriFiles> <outDir> [src/main/resources/assets/omori]        # views and coverage, with the mod's trees stood to look at
    java -cp "cls;gson.jar" BasilMound <omoriFiles> <outDir> src/main/resources/assets/omori write   # the mod's data
    java -cp "cls;gson.jar" BasilCave <omoriFiles> <outDir> [src/main/resources/assets/omori] [write]  # the same for map 97
    java -cp "cls;gson.jar" BasilHouse <omoriFiles> <outDir> [src/main/resources/assets/omori] [write] # the same for map 98
    java -cp "cls;gson.jar" BasilStages <omoriFiles> <outDir> [src/main/resources/assets/omori]        # 96, 97 and 98 as they get later (always writes; after the three above)
    java tools/church/ShoeGrass.java src/main/resources/assets/omori/textures/headspace                # after BasilStages
    java -cp "cls;gson.jar" Recut <omoriFiles> src/main/resources/assets/omori <map>                   # from the map's data as Hs leaves it
    java -cp "cls;gson.jar" TreeHouse <omoriFiles> <outDir> [src/main/resources/assets/omori] [write]  # after Recut for 460
    java -cp "cls;gson.jar" Hedges <omoriFiles> src/main/resources/assets/omori [views.png]             # after Recut for 463
    java -cp "cls;gson.jar" Recital <omoriFiles of 381> <omoriFiles of 98> <outDir> [src/main/resources/assets/omori]   # with BASIL's house's files, for its chair
    java -cp "cls;gson.jar" Look <inside|outside|basil|cave|house> <omoriFiles> <out.png> <bright> <columns> (x y z yaw pitch fov)...
    java -cp "cls;gson.jar" Tops <inside|outside|basil|cave|house> <omoriFiles> <out.png>
    java -cp "cls;gson.jar" MapRender <omoriFiles> <mapId> <outDir> [x,y ...]
    java -cp "cls;gson.jar" Legend <omoriFiles> <mapId> <layer> <out.png> [x0 y0 x1 y1]
    java tools/church/Diff.java <a.png> <b.png>

`Look.java` draws the model from chosen places with the offline camera, to look a change over before any game run
(blocks; x east, z south, y up; yaw 180 looks north, 90 west, 270 east; a pitch over 0 looks down; the outside's top
terrace at 68, the inside's nave floor at 0; `bright` multiplies the colours, 1 as they are). A tile (x, y) of the
outside is at blocks (2x, 2y); a place inside a pine or a wall shows nothing: move it.

`Outside` prints its terraces as a grid of tiles (each row after five characters of row number: a digit or letter the
terrace, `^` steps, `:` a top gone on over its face's rows), how many snow tiles it drew anew (`-Dedges=true` lists
them, quarter by quarter), and with its coverage three counts: the pixels of OMORI's picture that are not on the model
(34,492: plain rock, the cliffs being drawn a row longer than their stairs make them high), those the model draws
otherwise on purpose (28,278), and the black on no face of it (the dark round the hill). In the coverage picture: green
on the model once, yellow more than once, red not at all, blue drawn otherwise on purpose.

To see what a change did, compile the generators of the commit before into another folder (`git show
HEAD:tools/church/<file>` for each) and draw both with the same `Tops` / `Look` arguments.

With the third argument they write, for each map:

- `headspace/<id>.json`: the tiles the engine walks by (where one walks, what is solid, heights, steps, the sides
  nobody crosses), the things, and `"built": true`, `"raised"` (tiles whose ground something built raises or lowers, in
  sixteenths of a block: the stoop before the doors), `"onWall"` (456: the back wall's cells, tiles OMORI treats as
  ground that are really up the wall), `"doors"` (`[[x, y, blocks]]`: how tall the doors drawn at a way's first tile
  are over what one stands on before them; they are used, gone through, anywhere up them), `"shifts"` and `"later"`
  (below). The file's `transfers` and `bgm` are kept from the one already there.
- `headspace/<id>_built.bin`: the model. Big-endian: int `0x4F424D31`; ints atlas width, atlas height, quads; each
  quad 4 x (x, y, z, u, v) floats + a float shade + a byte (0 drawn as it is; 1 a light, `glow`; 2 and up drawn with
  the map's moving tiles' kind byte - 2, `moving`: its u, v then pixels of that kind's tile, 0 to 32, not the atlas's);
  int standing (none) x (4 ints, 3 floats); then floors, walls and ladders, each an int count x 6 floats (a box). Blocks
  from the map's north-west corner; y over the map's own height, its lowest ground's top at 1; u, v in the atlas's pixels.
- `textures/headspace/<id>_built.png` (the model's atlas) and `<id>_things.png`.

`tools/headspace/Hs.java` and `Bs.java` still know these two maps (as flat ones): if they are run again for 455 or 456,
run these generators after them.

## What OMORI's own events add (`Data.events`)

The mod's list of a map's events (`blackspace/*.json`, made by `Bs.java`) keeps each event's tile, drawing and texts,
not where OMORI draws it off that tile nor when in its story it is there. For these two maps the generators read that
from `data/Map<id>.json` into `headspace/<id>.json`:

- `"shifts": [[x, y, px east, px down the screen], ...]`: an event's note `<Sprite Offset: x, y>` (or `<Sprite Offset
  X: n>`, `<Sprite Offset Y: n>`). SOMETHING hangs 64 px below its tile, the red light over it 121; the FLOWER CROWN
  lies 16 px east of its tile, before the middle of the two doors. (Besides: a character whose sheet's name does not
  begin with "!" is drawn 6 px over its tile's foot, as RPG Maker does.)
- `"later": [[x, y], ...]`: events that are not there when OMORI first comes and are nothing to it then (their first
  page waits for a variable of the story's and shows no text): the RED HANDS that come to be steps up the wall, BASIL
  inside SOMETHING, the light at the top. They are not drawn (the mod has the first visit only). What the first visit's
  own scene brings (the STRANGER on the stair, a self switch) and what is used (the crown) stay.

## In the mod

`headspace/HsBuilt` reads the model; `client/HeadspaceAnchorRenderer.build` draws it instead of the tiles' ground (or
over it, where a map keeps its tiles: the cave); `Headspace.ensureMap` lays its boxes out as `hs_built` blocks (shaped
as built: `Headspace.builtShape`) and its ladders as ladder blocks; `HsMap.raised` / `onWall` / `shift` / `later` put
what stands or is used on such tiles where it is (BLACK SPACE's events: `BlackSpace.talk`, `BlackSpaceClient.drawEvents`;
the mod's own things too: the mound's trees stand up its hill). A way's doors are used as well as walked into: the
blocks used there stand `HsMap.usedTall` high, and `BlackSpace.talk` sends whoever uses them through
(`Headspace.useWay`: the same way, the screen going black first); in a map not built as a whole, a door listed in
`"doors"` makes the model's blocks on its tile such a door (`HsMap.door`, `Headspace.doorAt`: the OLD SHOE's). A map's
`"tint"` dims everything of it but the model's `glow` quads (the glow byte of each quad in the model's file:
see-through, untinted, drawn after everything else, `HeadspaceAnchorRenderer.drawLate`: the cave's beams and pools).
The flowers and tufts a map lays over its ground (`HsMap.Thing.decor`) turn to whoever looks, as the rest of its things
(crossed and fixed for a day, undone on the user's word). A model's `moving` quads are drawn with the map's moving
tiles' texture (`HeadspaceAnchorRenderer.movingModelQuads`, `HeadspaceWater.uv`): BASIL's stove's fire. The tests are
the sections `bs_sequence_19`, `bs19_views` and `bs_church` (the church), `basil_mound`, `basil_cave` and `basil_house`.

## Where it is not OMORI's picture, and why

- What OMORI never draws is made up from what it does draw: the church's sides, back and depth; the platform's sides;
  the inside's side walls (only pilasters are drawn).
- A terrace's (and the platform's) top goes on over the rows where OMORI draws its face, and is walked on there; the
  sides it ends at are shut as OMORI's are.
- The snow's edges are where the model's floor ends, not where OMORI's flat picture has something else beside the
  snow: 39 tiles of 455 are drawn anew from OMORI's own edge tiles, quarter by quarter (the slivers beside the cliffs'
  end columns, the bands along the walls' feet and at the head of the alcove at the hill's foot gone; a nook's bit
  added at the hill's two top corners, where two edges meet).
- A cliff's foot has no see-through corners: where OMORI shows the lower terrace's snow under a face (outside its
  foot's curve, under its end columns) the model draws that column's own rock, and the foot's curve, tufts and streaks
  over it (28 tiles). The rest of each face is OMORI's picture.
- A cliff's end drawn a row further back is one flat face with the rest (the cliff under the second terrace, at its
  west end): the column beside it, which OMORI draws as the front's own end (rim turning down, rock dark at its side
  over black), is the middle of a face (`inner()`, `plainOf()`), and the dark OMORI lets that end sink into (the
  see-through shading of `general_use`) is not laid on a face: it stands on snow, plain rock to its foot.
- The stoop before the church's doors is a block high with three quarter steps (the drawing's steps, in blocks).
- The drawing lays the porch's roof over the front wall and gives it an outline and a 3 px shadow east of it: on the
  model the wall behind is boards, and that shadow is kept where the 3D porch's side meets the wall.
- The stone figures (before the church, at the hill's foot, at the stair's foot inside) are solids of square slices
  with OMORI's picture on their front only: their sides, back and top are that picture's own stone, row by row, with
  nothing of what is drawn on it (`ChurchOut.lathe`, `faced`); or each would have four faces. Their slices are two
  rows of the picture high, outside as inside: with four a figure's neck and feet are lost in a block.
- The church's doors are open: walked into or used (right-clicked, anywhere on the two leaves as drawn: three blocks
  over the stoop), they lead inside. OMORI's own event there says "The door is locked." until the FLOWER CROWN is
  taken; here that is said only if the way is shut.
- What OMORI puts on the back wall's tiles (SOMETHING) is drawn flat on the wall, where OMORI draws it; SOMETHING is
  used from the ladder's top. The red light over it is not drawn (the user's): `later` holds its tile too. What
  comes there later in OMORI's story is not drawn (above).
- The FLOWER CROWN, which in OMORI is in the way until taken, is walked through (a block could not go with it).
- The picnic basket of 455 is drawn, and does nothing (in OMORI it is where one saves).
