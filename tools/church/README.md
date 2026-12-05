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
  front an elevation, its roofs rows of slabs, its belfry and spire in square slices; its sides and back, which OMORI
  never draws, made of the same boards.
- `Inside.java` (456): the nave's floor where it is drawn; the platform as high as its drawn front (10 blocks), with its
  20-step stair sunk between two cheeks; the back wall one elevation over it (windows, columns, chandeliers), with the
  runner OMORI climbs up it as a ladder; pews, pots and pillars as boxes with their drawn fronts and tops; OMORI's own
  light (its dark layers and glows) baked into the pictures.
- `Kit.java`: what both use (pictures, the Tiled map with its tilesets, the mesh of textured quads and its atlas, the
  offline camera). `Data.java`: the map as the mod's tile engine reads it. `Look.java`: the offline camera, by hand.

## Running them

They need a folder with OMORI's files as in the repo (`maps/map455.json`, `maps/map456.json`, the tilesets' `maps/*.json`
and `img/tilesets/*.png` those maps name, and the maps' events `data/Map455.json`, `data/Map456.json`), and gson:

    javac -cp gson.jar -d cls tools/church/*.java
    java -cp "cls;gson.jar" Outside <omoriFiles> <outDir>                 # offline views and coverage only
    java -cp "cls;gson.jar" Outside <omoriFiles> <outDir> src/main/resources/assets/omori
    java -cp "cls;gson.jar" Inside  <omoriFiles> <outDir> src/main/resources/assets/omori
    java -cp "cls;gson.jar" Look <inside|outside> <omoriFiles> <out.png> <bright> <columns> (x y z yaw pitch fov)...

`Look.java` draws the model from chosen places with the offline camera, to look a change over before any game run
(blocks; x east, z south, y up; the outside's top terrace at 68, the inside's nave floor at 0; `bright` multiplies the
colours, 1 as they are).

With the third argument they write, for each map:

- `headspace/<id>.json`: the tiles the engine walks by (where one walks, what is solid, heights, steps, the sides
  nobody crosses), the things, and `"built": true`, `"raised"` (tiles whose ground something built raises or lowers, in
  sixteenths of a block: the stoop before the doors), `"onWall"` (456: the back wall's cells, tiles OMORI treats as
  ground that are really up the wall), `"shifts"` and `"later"` (below). The file's `transfers` and `bgm` are kept
  from the one already there.
- `headspace/<id>_built.bin`: the model. Big-endian: int `0x4F424D31`; ints atlas width, atlas height, quads; each
  quad 4 x (x, y, z, u, v) floats + a float shade + a byte; int standing (none) x (4 ints, 3 floats); then floors, walls
  and ladders, each an int count x 6 floats (a box). Blocks from the map's north-west corner; y over the map's own
  height, its lowest ground's top at 1; u, v in the atlas's pixels.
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

`headspace/HsBuilt` reads the model; `client/HeadspaceAnchorRenderer.build` draws it instead of the tiles' ground;
`Headspace.ensureMap` lays its boxes out as `hs_built` blocks (shaped as built: `Headspace.builtShape`) and its ladders
as ladder blocks; `HsMap.raised` / `onWall` / `shift` / `later` put what stands or is used on such tiles where it is
(BLACK SPACE's events: `BlackSpace.talk`, `BlackSpaceClient.drawEvents`). The tests are the sections
`bs_sequence_19`, `bs19_views` and `bs_church`.

## Where it is not OMORI's picture, and why

- What OMORI never draws is made up from what it does draw: the church's sides, back and depth; the platform's sides;
  the inside's side walls (only pilasters are drawn).
- A terrace's (and the platform's) top goes on over the rows where OMORI draws its face, and is walked on there; the
  sides it ends at are shut as OMORI's are.
- The stoop before the church's doors is a block high with three quarter steps (the drawing's steps, in blocks).
- The drawing lays the porch's roof over the front wall and gives it an outline and a 3 px shadow east of it: on the
  model the wall behind is boards, and that shadow is kept where the 3D porch's side meets the wall.
- The stone figures (before the church, at the hill's foot, at the stair's foot inside) are solids of square slices
  with OMORI's picture on their front only: their sides, back and top are that picture's own stone, row by row, with
  nothing of what is drawn on it (`ChurchOut.lathe`, `faced`); or each would have four faces.
- What OMORI puts on the back wall's tiles (SOMETHING, the red light over it) is drawn flat on the wall, where OMORI
  draws it; SOMETHING is used from the ladder's top. What comes there later in OMORI's story is not drawn (above).
- The FLOWER CROWN, which in OMORI is in the way until taken, is walked through (a block could not go with it).
- The picnic basket of 455 is drawn, and does nothing (in OMORI it is where one saves).
