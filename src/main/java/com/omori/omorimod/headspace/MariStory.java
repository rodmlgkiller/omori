package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.MariCinematicPayload;
import com.omori.omorimod.network.WhiteSpaceActionPayload;
import com.omori.omorimod.whitespace.Scene;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * MARI at the playground's picnic. The first OMORI coming in by the way from the stump walks on by itself, its eyes
 * turned to the picnic, where MARI's picture is; "Mari joined the game"; the picture breaks up into the others' for 5 s
 * (errors, no music, the camera shaking, the colours going): then "Mari?" stands there (client/MariCinematic, then
 * {@link #act} MARI_APPEARS). Talked to, she can follow an OMORI (one of the party); TOAST, a picnic brings her back.
 */
public final class MariStory {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".mari.";
    /** Where MARI sits in OMORI (map 92, event 6 "MARI": tile 14, 16). */
    private static final int PICNIC_X = 14, PICNIC_Y = 16;
    /** The way in from the stump (tiles), where it starts. */
    private static final int WAY_X0 = 17, WAY_X1 = 26, WAY_Y0 = 8, WAY_Y1 = 13;
    /** Waiting for the cinematic's end (game time it started), or she appears anyway after 40 s. */
    private static final Map<UUID, Long> WATCHING = new HashMap<>();
    /** Who talks to which "Mari?". */
    private static final Map<UUID, UUID> TALKING = new HashMap<>();

    private MariStory() {
    }

    /** Where she stands: MARI's tile at the picnic. */
    public static Vec3 picnic() {
        HsMap map = Headspace.map(Headspace.PLAYGROUND);
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        return new Vec3(at.blockX(PICNIC_X) + 1, at.y() + 1 + 2 * map.level(PICNIC_X, PICNIC_Y), at.blockZ(PICNIC_Y) + 1);
    }

    /** Each tick of a player in the Vast Forest. */
    static void tick(ServerPlayer player, int id, float x, float y) {
        Long since = WATCHING.get(player.getUUID());
        if (since != null) {
            if (player.level().getGameTime() - since > 800) {
                act(player, WhiteSpaceActionPayload.Action.MARI_APPEARS);
            }
            return;
        }
        if (id != Headspace.PLAYGROUND || player.isSpectator() || !JuiceUtil.isOmori(player) || data(player).appeared
                || x < WAY_X0 || x > WAY_X1 + 1 || y < WAY_Y0 || y > WAY_Y1 + 1) {
            return;
        }
        WATCHING.put(player.getUUID(), player.level().getGameTime());
        Vec3 p = picnic();
        PacketDistributor.sendToPlayer(player, new MariCinematicPayload(p.x, p.y, p.z));
    }

    /** What came of the cinematic, or of talking to her. */
    public static void act(ServerPlayer player, WhiteSpaceActionPayload.Action action) {
        switch (action) {
            case MARI_APPEARS -> {
                if (WATCHING.remove(player.getUUID()) == null) {
                    return;
                }
                Data data = data(player);
                if (data.appeared) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                MariEntity mari = ModEntities.MARI.get().create(level);
                if (mari == null) {
                    return;
                }
                Vec3 p = picnic();
                Vec3 to = player.position().subtract(p);
                float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
                mari.moveTo(p.x, p.y, p.z, yaw, 0);
                mari.setYHeadRot(yaw);
                mari.setYBodyRot(yaw);
                level.addFreshEntity(mari);
                data.appeared = true;
                data.setDirty();
            }
            case MARI_FOLLOW -> {
                MariEntity mari = talkedTo(player, Scene.MARI_TALK);
                if (mari != null) {
                    mari.setOwner(player.getUUID());
                }
            }
            case MARI_STAY -> {
                MariEntity mari = talkedTo(player, Scene.MARI_TALK_FOLLOWING);
                if (mari != null) {
                    mari.setOwner(null);
                    mari.getNavigation().stop();
                }
            }
            default -> {
            }
        }
    }

    @Nullable
    private static MariEntity talkedTo(ServerPlayer player, Scene scene) {
        UUID id = TALKING.remove(player.getUUID());
        if (id == null || !WhiteSpaceStory.endScene(player, scene)) {
            return null;
        }
        Entity e = player.serverLevel().getEntity(id);
        return e instanceof MariEntity mari && !mari.isToast() ? mari : null;
    }

    /** Talked to: a few words, and whether she follows (or stays). TOAST, she says nothing. */
    static void talk(ServerPlayer player, MariEntity mari) {
        TALKING.put(player.getUUID(), mari.getUUID());
        Scene scene = mari.isToast() ? Scene.MARI_TOAST : player.getUUID().equals(mari.owner()) ? Scene.MARI_TALK_FOLLOWING : Scene.MARI_TALK;
        if (!JuiceUtil.isOmori(player) && !mari.isToast()) {
            // Only OMORI is answered.
            OmoriMessages.show(player, Component.translatable(KEY + "stares"));
            return;
        }
        WhiteSpaceStory.play(player, scene);
    }

    /** A picnic eaten: a "Mari?" of that player (or nobody's) who is TOAST is back, next to them. Whether one was. */
    public static boolean revive(ServerPlayer player) {
        boolean any = false;
        for (Entity e : player.serverLevel().getAllEntities()) {
            if (e instanceof MariEntity mari && mari.isToast() && (mari.owner() == null || player.getUUID().equals(mari.owner()))) {
                mari.revive();
                if (mari.distanceToSqr(player) > 12 * 12) {
                    mari.moveTo(player.getX() + 1, player.getY(), player.getZ() + 1, mari.getYRot(), 0);
                }
                any = true;
            }
        }
        return any;
    }

    /** The world's: whether she has appeared. */
    private static Data data(ServerPlayer player) {
        return player.server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_mari");
    }

    /** Whether "Mari?" has appeared in this world (once). */
    static final class Data extends SavedData {
        boolean appeared;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.appeared = tag.getBoolean("Appeared");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("Appeared", appeared);
            return tag;
        }
    }

    /** For tests: she can appear again. */
    public static void reset(ServerPlayer player) {
        Data data = data(player);
        data.appeared = false;
        data.setDirty();
        WATCHING.remove(player.getUUID());
    }
}
