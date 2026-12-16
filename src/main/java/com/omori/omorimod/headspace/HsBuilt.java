package com.omori.omorimod.headspace;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A map built as a model (tools/church: the CHURCH OF SOMETHING, SNOWY HILL outside and its inside), or part of one (the
 * mound before the OLD SHOE in map 96: HsMap.builtAt): its look, and what of it is solid or climbed that its tiles
 * cannot say (a stoop, a ladder up a wall, the mound's roof and walls), read from
 * assets/omori/headspace/&lt;id&gt;_built.bin; its pictures are assets/omori/textures/headspace/&lt;id&gt;_built.png.
 * <p>
 * Blocks: x east and z south from the map's tile (0, 0)'s corner, y up from the map's own height (HsWorld.Placement.y):
 * its lowest ground's top at 1, as every map's.
 */
public final class HsBuilt {

    /** Floats a quad: its four corners (x, y, z, then u, v in the pictures' pixels), and how lit it is (1 as drawn). */
    public static final int QUAD = 21;
    private static final int MAGIC = 0x4F424D31;

    public final int atlasWidth, atlasHeight;
    public final float[] quads;
    /**
     * Its lights, the same floats a quad: see-through (their pictures' alpha), as bright as drawn whatever the map's
     * tint (HsMap.tint), drawn after everything else (the OLD SHOE's cave's beams and the pools of light under them).
     */
    public final float[] glow;
    /**
     * Its faces drawn with the map's moving tiles' pictures (HeadspaceWater: the fire in BASIL's stove, map 98), the same
     * floats a quad but their u, v pixels of the kind's tile (0 to 32); each one's kind in movingKinds.
     */
    public final float[] moving;
    public final int[] movingKinds;
    /** What nobody goes through: (x0, y0, z0, x1, y1, z1) each. */
    public final List<float[]> solids = new ArrayList<>();
    /** What is climbed (HsLadderBlock: from its south side): the same. */
    public final List<float[]> ladders = new ArrayList<>();

    private static final Map<String, Optional<HsBuilt>> ALL = new ConcurrentHashMap<>();

    /** The map's model, or null if it has none (its look is its tiles' picture). */
    public static HsBuilt of(int id) {
        return of(Integer.toString(id));
    }

    /** The same by its files' name (HsMap.key: a later look of a map has its own, BasilStage). */
    public static HsBuilt of(String key) {
        return ALL.computeIfAbsent(key, HsBuilt::load).orElse(null);
    }

    private static Optional<HsBuilt> load(String key) {
        String path = "/assets/omori/headspace/" + key + "_built.bin";
        try (InputStream raw = HsBuilt.class.getResourceAsStream(path)) {
            if (raw == null) {
                return Optional.empty();
            }
            return Optional.of(new HsBuilt(new DataInputStream(new java.io.BufferedInputStream(raw)), path));
        } catch (IOException e) {
            throw new IllegalStateException("Can't read " + path, e);
        }
    }

    private HsBuilt(DataInputStream in, String path) throws IOException {
        if (in.readInt() != MAGIC) {
            throw new IllegalStateException(path + " is not a built map");
        }
        atlasWidth = in.readInt();
        atlasHeight = in.readInt();
        int count = in.readInt();
        float[] all = new float[count * QUAD];
        // (Each quad's byte: 0 drawn as it is, 1 a light, 2 and up drawn with the map's moving tiles' kind (the byte less 2).)
        int[] how = new int[count];
        int lights = 0, alive = 0;
        for (int q = 0; q < count; q++) {
            for (int k = 0; k < QUAD; k++) {
                all[q * QUAD + k] = in.readFloat();
            }
            how[q] = in.readByte() & 255;
            lights += how[q] == 1 ? 1 : 0;
            alive += how[q] >= 2 ? 1 : 0;
        }
        quads = new float[(count - lights - alive) * QUAD];
        glow = new float[lights * QUAD];
        moving = new float[alive * QUAD];
        movingKinds = new int[alive];
        for (int q = 0, a = 0, b = 0, c = 0; q < count; q++) {
            if (how[q] == 1) {
                System.arraycopy(all, q * QUAD, glow, b, QUAD);
                b += QUAD;
            } else if (how[q] >= 2) {
                System.arraycopy(all, q * QUAD, moving, c * QUAD, QUAD);
                movingKinds[c++] = how[q] - 2;
            } else {
                System.arraycopy(all, q * QUAD, quads, a, QUAD);
                a += QUAD;
            }
        }
        // (What stands turned to whoever looks: the map's own things do that; none here.)
        for (int n = in.readInt(); n > 0; n--) {
            in.skipBytes(4 * 4 + 3 * 4);
        }
        // Its floors, its walls: both solid. Then its ladders.
        for (int kind = 0; kind < 3; kind++) {
            for (int n = in.readInt(); n > 0; n--) {
                float[] box = new float[6];
                for (int k = 0; k < 6; k++) {
                    box[k] = in.readFloat();
                }
                (kind == 2 ? ladders : solids).add(box);
            }
        }
    }

    /** How high its highest solid or ladder goes (blocks over the map's own height), or 0. */
    public float top() {
        float top = 0;
        for (float[] b : solids) {
            top = Math.max(top, b[4]);
        }
        for (float[] b : ladders) {
            top = Math.max(top, b[4]);
        }
        return top;
    }
}
