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

Places inside a sequence's (`Bs.INSIDES`: the CHURCH OF SOMETHING, map 456, inside SNOWY HILL's church) are made the
same way (Hs: in `BLACK_SPACE`, its back wall a `STAND` backdrop) and written by `Bs.java` to
`assets/omori/blackspace/insides.json` (their events, no key, no RED HANDS); the mod lets the ways between a sequence
and its inside through (headspace/Headspace: walked into, facing them, when their tiles can't be stepped on).

## Flat cliff faces (`Unface.java`)

The purple cliff faces OMORI draws on the ground (water's banks, drops the mod has no height for) lie flat in 3D: a
drop that isn't one. `Unface.java` paints them out of the ground pictures: along water, the water's own tile repeated
up to the grass's blades (its light and dark edge lines with it); elsewhere the map's plain grass tile. It only touches
the tiles drawn flat as they are (not raised cliffs, stairs, ladders, rocks, raised tops, nor the map's grass and wall
tiles), so it can be run again on any ground, hand-painted ones too (it was run on 97, 99, 100, 102, 103, 104, 105):

    java -cp gson-2.10.jar Unface.java <omori/src/main/resources/assets/omori> [--out dir] [--debug dir] <mapIds...>

`--out` writes the results elsewhere instead of over the grounds; `--debug` writes each map's painted pixels (blue:
water, green: grass, red: faces it couldn't place).
