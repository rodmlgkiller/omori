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
