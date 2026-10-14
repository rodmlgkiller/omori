package com.omori.omorimod.hangman;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * The HANGMAN KEY S lying at the world's spawn from its start: placed once per world (the first time it is started
 * with this mod), on the ground there; then it is like any other KEY (each omori player picks it up once).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SpawnKey {

    public static final char LETTER = 'S';

    private SpawnKey() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        place(event.getServer());
    }

    /** Puts it there, unless it already was once. */
    static void place(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        Data data = overworld.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_spawn_key");
        if (data.placed) {
            return;
        }
        BlockPos spawn = overworld.getSharedSpawnPos();
        overworld.getChunk(spawn.getX() >> 4, spawn.getZ() >> 4);
        int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
        KeyEntity key = ModEntities.KEY.get().create(overworld);
        if (key == null) {
            return;
        }
        key.setLetter(LETTER);
        key.moveTo(spawn.getX() + 0.5, y, spawn.getZ() + 0.5, 0, 0);
        overworld.addFreshEntity(key);
        data.placed = true;
        data.setDirty();
    }

    /** The world's: whether the KEY was put at its spawn. */
    static final class Data extends SavedData {
        boolean placed;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.placed = tag.getBoolean("Placed");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("Placed", placed);
            return tag;
        }
    }
}
