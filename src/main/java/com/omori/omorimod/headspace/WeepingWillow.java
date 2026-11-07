package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * WEEPING WILLOW, "the goddess of the lake" (a quest of OMORI's never put in it: $DW_VF_weeping_willow): in PYREFLY
 * FOREST's first map (153), a sparkle in front of the pond the falls come down into. The first OMORI to come up to it
 * sees her rise out of the water, so glitched there is no knowing her (client/WeepingWillowClient), say what can't be
 * read, and sink back (beat "willow", client/WhiteSpaceSceneScreen); the sparkle is gone then, for good (the world's).
 * Everyone near sees her too ("fx:willow").
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class WeepingWillow {

    public static final int MAP = 153;
    /** Its sparkle (tiles: in front of the pond, on its south shore); the pond's middle, where she rises. */
    public static final float SPARKLE_X = 12.5F, SPARKLE_Y = 14.5F, POND_X = 12.5F, POND_Y = 11.2F;
    public static final String BEAT = "willow";
    /** How near the sparkle (blocks, across) OMORI comes for her to rise. */
    private static final double NEAR = 2.4;

    private WeepingWillow() {
    }

    private static Vec3 at(float tx, float ty) {
        HsWorld.Placement at = HsWorld.placement(MAP);
        return new Vec3(at.blockX(0) + 2 * tx, at.y() + 1 + 2 * Headspace.map(MAP).level((int) tx, (int) ty), at.blockZ(0) + 2 * ty);
    }

    /** Where its sparkle is (on the ground). */
    public static Vec3 sparkle() {
        return at(SPARKLE_X, SPARKLE_Y);
    }

    /** The pond's middle, on its water. */
    public static Vec3 pond() {
        return at(POND_X, POND_Y);
    }

    /** Each tick of a player in the Vast Forest (Headspace): an OMORI come up to the sparkle, the first time. */
    static void tick(ServerPlayer player, int id, float x, float y) {
        if (id != MAP || player.isSpectator() || !JuiceUtil.isOmori(player) || ForestStory.busy(player)) {
            return;
        }
        Vec3 s = sparkle();
        if (Math.hypot(player.getX() - s.x, player.getZ() - s.z) > NEAR || Math.abs(player.getY() - s.y) > 2) {
            return;
        }
        Data data = data(player.server);
        if (data.seen) {
            return;
        }
        data.seen = true;
        data.setDirty();
        ServerLevel level = player.serverLevel();
        Vec3 pond = pond();
        // (Everyone near sees her rise; whoever came up to it, from its eyes, what she says.)
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(pond) < 64 * 64) {
                ForestStory.fx(p, "willow");
            }
        }
        for (ServerPlayer p : player.server.getPlayerList().getPlayers()) {
            ForestStory.fx(p, "willow_seen");
        }
        ForestStory.beat(player, BEAT);
    }

    /** Whether she has risen (the sparkle gone), as each player comes in. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ForestStory.fx(player, data(player.server).seen ? "willow_seen" : "willow_unseen");
        }
    }

    /** For tests: whether she has risen; to rise again (the sparkle back). */
    public static boolean seenForTests(MinecraftServer server) {
        return data(server).seen;
    }

    public static void resetForTests(MinecraftServer server) {
        Data data = data(server);
        data.seen = false;
        data.setDirty();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ForestStory.fx(p, "willow_unseen");
        }
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_weeping_willow");
    }

    /** Whether she has risen (the world's). */
    static final class Data extends SavedData {
        boolean seen;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.seen = tag.getBoolean("Seen");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("Seen", seen);
            return tag;
        }
    }
}
