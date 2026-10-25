package com.omori.omorimod.melon;

import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * WATERMELONS set down in the Vast Forest, each on its tile (laid out with its map: Headspace), until someone smashes it:
 * then gone (the world's) until its part of the forest comes anew (unlocked again after it was locked: ForestSegments,
 * back).
 */
public final class ForestMelons {

    /** One: its name, its map and tile (and which of its 4 blocks), which melon. */
    public record Spot(String id, int map, int tx, int ty, int dx, int dz, Supplier<? extends Block> block) {
    }

    public static final List<Spot> SPOTS = List.of(
            // By the lemonade stand at the train station (the user's spot): a CHARM WATERMELON of the first stage.
            new Spot("train_lemonade", 105, 5, 30, 1, 0, () -> WatermelonBlocks.CHARM_WATERMELONS.get(0).get()));

    private ForestMelons() {
    }

    /** Where it stands (on its tile's ground). */
    public static BlockPos pos(Spot spot) {
        HsMap map = Headspace.map(spot.map());
        HsWorld.Placement at = HsWorld.placement(spot.map());
        return new BlockPos(at.blockX(spot.tx()) + spot.dx(), at.y() + 1 + 2 * map.level(spot.tx(), spot.ty()), at.blockZ(spot.ty()) + spot.dz());
    }

    /** Laid out with its map: those of it not smashed yet. */
    public static void place(Map<BlockPos, BlockState> blocks, MinecraftServer server, int map) {
        Set<String> smashed = data(server).smashed;
        for (Spot spot : SPOTS) {
            if (spot.map() == map && !smashed.contains(spot.id())) {
                BlockPos at = pos(spot);
                // (Laid out from the ground's 0: a map in the sky, its own y higher.)
                blocks.put(at.below(HsWorld.placement(map).y()), spot.block().get().defaultBlockState());
            }
        }
    }

    /** One of them smashed (WatermelonBlock): never back. */
    public static void smashed(Level level, BlockPos pos) {
        if (level.isClientSide() || !Headspace.isIn(level)) {
            return;
        }
        Data data = data(level.getServer());
        for (Spot spot : SPOTS) {
            if (pos(spot).equals(pos) && data.smashed.add(spot.id())) {
                data.setDirty();
            }
        }
    }

    /** Their maps there anew (ForestSegments): those of them smashed back (set down as they are laid out). */
    public static void back(MinecraftServer server, int[] maps) {
        Data data = data(server);
        for (Spot spot : SPOTS) {
            if (java.util.Arrays.stream(maps).anyMatch(m -> m == spot.map()) && data.smashed.remove(spot.id())) {
                data.setDirty();
            }
        }
    }

    /** All back where they were (tests). */
    public static void resetForTests(MinecraftServer server) {
        data(server).smashed.clear();
        data(server).setDirty();
        Headspace.relayOut();
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_forest_melons");
    }

    static final class Data extends SavedData {
        final Set<String> smashed = new HashSet<>();

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            ListTag list = tag.getList("Smashed", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) d.smashed.add(list.getString(i));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            for (String s : smashed) list.add(StringTag.valueOf(s));
            tag.put("Smashed", list);
            return tag;
        }
    }
}
