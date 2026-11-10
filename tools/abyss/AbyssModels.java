import java.io.File;
import java.io.FileWriter;

/**
 * THE ABYSS's rock's models (abyss/AbyssBlocks.Rock): OMORI's spikes are 32 pixels a tile, two blocks a tile here, so each
 * block shows a quarter of the picture on each face, by whether its x, y and z are odd, the picture going on from block to
 * block along every wall, floor and roof: blockstates/abyss_rock.json and models/block/abyss_rock_(x)(y)(z).json (0 even,
 * 1 odd).
 * java AbyssModels.java ASSETS_DIR(src/main/resources/assets/omori)
 */
public class AbyssModels {

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        StringBuilder states = new StringBuilder("{\n  \"variants\": {\n");
        for (int n = 0; n < 8; n++) {
            int x = n & 1, y = n >> 1 & 1, z = n >> 2 & 1;
            String name = "abyss_rock_" + x + y + z;
            states.append("    \"odd_x=").append(x == 1).append(",odd_y=").append(y == 1).append(",odd_z=").append(z == 1).append("\": {\"model\": \"omori:block/")
                    .append(name).append("\"}").append(n < 7 ? ",\n" : "\n");
            // Each face's half of the picture across and down (in sixteenths: 0 to 8, or 8 to 16), as Minecraft lays a
            // picture on that face: north from east to west, south from west to east, west from north to south, east from
            // south to north; up from west to east and north to south, down from west to east and south to north.
            int v = y == 1 ? 0 : 8;
            String model = "{\n  \"parent\": \"minecraft:block/block\",\n  \"textures\": {\n    \"particle\": \"omori:block/abyss_rock\",\n"
                    + "    \"all\": \"omori:block/abyss_rock\"\n  },\n  \"elements\": [\n    {\n      \"from\": [0, 0, 0],\n      \"to\": [16, 16, 16],\n"
                    + "      \"faces\": {\n"
                    + face("down", x * 8, (1 - z) * 8) + ",\n"
                    + face("up", x * 8, z * 8) + ",\n"
                    + face("north", (1 - x) * 8, v) + ",\n"
                    + face("south", x * 8, v) + ",\n"
                    + face("west", z * 8, v) + ",\n"
                    + face("east", (1 - z) * 8, v) + "\n"
                    + "      }\n    }\n  ]\n}\n";
            try (FileWriter w = new FileWriter(new File(assets, "models/block/" + name + ".json"))) {
                w.write(model);
            }
        }
        states.append("  }\n}\n");
        try (FileWriter w = new FileWriter(new File(assets, "blockstates/abyss_rock.json"))) {
            w.write(states.toString());
        }
        System.out.println("abyss_rock: 8 models");
    }

    static String face(String side, int u, int v) {
        return "        \"" + side + "\": {\"uv\": [" + u + ", " + v + ", " + (u + 8) + ", " + (v + 8) + "], \"texture\": \"#all\", \"cullface\": \"" + side + "\"}";
    }
}
