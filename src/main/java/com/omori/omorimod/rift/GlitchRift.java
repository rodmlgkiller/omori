package com.omori.omorimod.rift;

import com.omori.omorimod.headspace.ForestSegments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A GLITCH RIFT: a piece of a restored part of the Vast Forest (its segment's map) torn into the Overworld, glitched.
 * Its shape is the tiles of {@code mask} in the map's tiles x0, y0 to x0 + w - 1, y0 + h - 1 (irregular, new each
 * time); tile (x0, y0)'s corner lies at block originX, originZ, the map's floor (its y 0) at floorY. First MARKED
 * (outlined, glitching), then OPEN (the Overworld's blocks there swapped for the forest's, {@code saved} holding them),
 * then CLOSING (glitching away, the Overworld put back). One of the BEACH's is no piece of a map but of sea (SeaRift): its
 * tiles its own (x0, y0 are 0), floorY its water's top.
 */
public final class GlitchRift {

    public enum Phase { MARKED, OPEN, CLOSING }

    public final int id;
    public final ForestSegments.Segment segment;
    public final int map, x0, y0, w, h;
    public final boolean[] mask;
    public final int originX, floorY, originZ;
    /** The highest ground there was over it (the outline stands up to it). */
    public final int top;
    public final long seed;
    public Phase phase = Phase.MARKED;
    /** Game time its phase began, it came, it goes at the latest, someone was last near it. */
    public long since, born, until, lastNear;
    /** Where its glitches came last (game time). */
    public long lastSpawn;
    /** The Overworld's blocks it took (its own put there instead), by position: put back as it closes. */
    final Map<Long, BlockState> saved = new LinkedHashMap<>();

    public GlitchRift(int id, ForestSegments.Segment segment, int map, int x0, int y0, int w, int h, boolean[] mask,
                      int originX, int floorY, int originZ, int top, long seed) {
        this.id = id;
        this.segment = segment;
        this.map = map;
        this.x0 = x0;
        this.y0 = y0;
        this.w = w;
        this.h = h;
        this.mask = mask;
        this.originX = originX;
        this.floorY = floorY;
        this.originZ = originZ;
        this.top = top;
        this.seed = seed;
    }

    /** Whether it is a piece of sea (SeaRift), not of a map. */
    public boolean isSea() {
        return SeaRift.of(segment);
    }

    @Nullable
    private SeaFloor seaFloor;

    /** A piece of sea's floor (worked out once). */
    public SeaFloor seaFloor(LevelHeightAccessor level) {
        if (seaFloor == null) {
            seaFloor = new SeaFloor(mask, w, h, seed, floorY - level.getMinBuildHeight());
        }
        return seaFloor;
    }

    /** Whether map tile (tx, ty) is part of it. */
    public boolean owns(int tx, int ty) {
        int i = tx - x0, j = ty - y0;
        return i >= 0 && j >= 0 && i < w && j < h && mask[j * w + i];
    }

    /** The block x, z of map tile (tx, ty)'s corner. */
    public int blockX(int tx) {
        return originX + 2 * (tx - x0);
    }

    public int blockZ(int ty) {
        return originZ + 2 * (ty - y0);
    }

    /** Its middle (block x, z). */
    public double centreX() {
        return originX + w;
    }

    public double centreZ() {
        return originZ + h;
    }

    /** Whether block column x, z is in it. */
    public boolean covers(int x, int z) {
        return owns(x0 + Math.floorDiv(x - originX, 2), y0 + Math.floorDiv(z - originZ, 2));
    }

    public double distanceTo(double x, double z) {
        return Math.hypot(x - centreX(), z - centreZ());
    }

    /** How many of the Overworld's blocks it holds (to be put back). */
    public int taken() {
        return saved.size();
    }

    /** How many tiles it has. */
    public int size() {
        int n = 0;
        for (boolean b : mask) if (b) n++;
        return n;
    }

    // ---------------------------------------------------------------- kept with the world

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Id", id);
        tag.putString("Segment", segment.id());
        tag.putIntArray("Rect", new int[]{map, x0, y0, w, h, originX, floorY, originZ, top});
        byte[] bits = new byte[mask.length];
        for (int i = 0; i < mask.length; i++) bits[i] = (byte) (mask[i] ? 1 : 0);
        tag.putByteArray("Mask", bits);
        tag.putLong("Seed", seed);
        tag.putString("Phase", phase.name());
        tag.putLongArray("Times", new long[]{since, born, until, lastNear, lastSpawn});
        // The blocks it took: each different one once (Palette), then which one at each position.
        List<BlockState> palette = new ArrayList<>();
        Map<BlockState, Integer> index = new HashMap<>();
        long[] positions = new long[saved.size()];
        int[] states = new int[saved.size()];
        int i = 0;
        for (Map.Entry<Long, BlockState> e : saved.entrySet()) {
            positions[i] = e.getKey();
            states[i++] = index.computeIfAbsent(e.getValue(), s -> {
                palette.add(s);
                return palette.size() - 1;
            });
        }
        ListTag list = new ListTag();
        for (BlockState s : palette) list.add(NbtUtils.writeBlockState(s));
        tag.put("Palette", list);
        tag.putLongArray("Positions", positions);
        tag.putIntArray("States", states);
        return tag;
    }

    static GlitchRift load(CompoundTag tag, HolderLookup.Provider registries) {
        int[] r = tag.getIntArray("Rect");
        byte[] bits = tag.getByteArray("Mask");
        boolean[] mask = new boolean[bits.length];
        for (int i = 0; i < bits.length; i++) mask[i] = bits[i] != 0;
        ForestSegments.Segment segment = ForestSegments.Segment.byId(tag.getString("Segment"));
        GlitchRift rift = new GlitchRift(tag.getInt("Id"), segment == null ? ForestSegments.Segment.CROPS : segment, r[0], r[1], r[2], r[3], r[4],
                mask, r[5], r[6], r[7], r[8], tag.getLong("Seed"));
        try {
            rift.phase = Phase.valueOf(tag.getString("Phase"));
        } catch (IllegalArgumentException e) {
            rift.phase = Phase.OPEN;
        }
        long[] t = tag.getLongArray("Times");
        if (t.length >= 5) {
            rift.since = t[0];
            rift.born = t[1];
            rift.until = t[2];
            rift.lastNear = t[3];
            rift.lastSpawn = t[4];
        }
        var blocks = registries.lookupOrThrow(Registries.BLOCK);
        ListTag list = tag.getList("Palette", Tag.TAG_COMPOUND);
        List<BlockState> palette = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) palette.add(NbtUtils.readBlockState(blocks, list.getCompound(i)));
        long[] positions = tag.getLongArray("Positions");
        int[] states = tag.getIntArray("States");
        for (int i = 0; i < positions.length && i < states.length; i++) {
            rift.saved.put(positions[i], palette.get(states[i]));
        }
        return rift;
    }

    /** Its shape packed for the client (a bit a tile). */
    public long[] maskBits() {
        long[] bits = new long[(mask.length + 63) / 64];
        for (int i = 0; i < mask.length; i++) if (mask[i]) bits[i / 64] |= 1L << (i % 64);
        return bits;
    }

    public static boolean[] unpack(long[] bits, int size) {
        boolean[] mask = new boolean[size];
        for (int i = 0; i < size; i++) mask[i] = i / 64 < bits.length && (bits[i / 64] >>> (i % 64) & 1) != 0;
        return mask;
    }

    public BlockPos centre() {
        return BlockPos.containing(centreX(), floorY + 1, centreZ());
    }
}
