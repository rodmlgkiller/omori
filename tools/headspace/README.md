# Vast Forest maps generator

Builds `src/main/resources/assets/omori/headspace/<id>.json` and `textures/headspace/<id>_{low,full,canopy,things}.png`
from OmoriSource (github.com/Escartem/OmoriSource) Tiled maps.

Needs a work dir with `map<id>.json` (project/maps), `D<NNN>.json` (project/data/MapNNN.json) and `../tree.json`
(the repo's file list, for case-insensitive names); tilesets and their images are downloaded into it.

    javac -cp gson-2.10.jar -d cls Tiled.java Hs.java
    java -cp "gson-2.10.jar;cls" Hs <workDir> <omori/src/main/resources> <debugDir> 89 90 92 117 152 ... 354
