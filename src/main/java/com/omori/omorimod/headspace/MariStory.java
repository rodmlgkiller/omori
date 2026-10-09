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
@net.neoforged.fml.common.EventBusSubscriber(modid = OmoriMod.MOD_ID)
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

    /** A picnic eaten: "Mari?" following that player well again, her JUICE full. */
    static void healFollowing(ServerPlayer player) {
        for (MariEntity mari : player.serverLevel().getEntities(ModEntities.MARI.get(), m -> player.getUUID().equals(m.owner()) && !m.isToast())) {
            mari.setHealth(mari.getMaxHealth());
            mari.fullJuice();
        }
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

    /** For tests: she can appear again (any "Mari?" gone for good first). */
    public static void reset(ServerPlayer player) {
        for (ServerLevel level : player.server.getAllLevels()) {
            for (MariEntity mari : level.getEntities(ModEntities.MARI.get(), e -> true)) {
                mari.forget();
            }
        }
        BACK.clear();
        Data data = data(player);
        data.appeared = false;
        data.setDirty();
        WATCHING.remove(player.getUUID());
    }

    // ---------------------------------------------------------------- taken out, back as TOAST

    /** Where she comes back, and when (the server's tick count). */
    private record Back(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> level, Vec3 at, @Nullable UUID owner,
                        float yaw, int when) {
    }

    private static final java.util.List<Back> BACK = new java.util.ArrayList<>();

    /** Killed or discarded: a second later, there again, TOAST, with a shake and a glitch. */
    static void backAsToast(MariEntity mari) {
        if (mari.level() instanceof ServerLevel level) {
            BACK.add(new Back(level.dimension(), mari.position(), mari.owner(), mari.getYRot(), level.getServer().getTickCount() + 20));
        }
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (BACK.isEmpty()) {
            return;
        }
        int now = event.getServer().getTickCount();
        for (java.util.Iterator<Back> it = BACK.iterator(); it.hasNext(); ) {
            Back b = it.next();
            if (now < b.when()) continue;
            it.remove();
            ServerLevel level = event.getServer().getLevel(b.level());
            MariEntity mari = level == null ? null : ModEntities.MARI.get().create(level);
            if (mari == null) continue;
            mari.moveTo(b.at().x, b.at().y, b.at().z, b.yaw(), 0);
            mari.setOwner(b.owner());
            mari.setToast(true);
            mari.setHealth(1);
            level.addFreshEntity(mari);
            level.playSound(null, b.at().x, b.at().y, b.at().z, com.omori.omorimod.sound.ModSounds.MARI_GLITCH.get(),
                    net.minecraft.sounds.SoundSource.NEUTRAL, 1, 0.8F);
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(b.at()) < 24 * 24) {
                    PacketDistributor.sendToPlayer(p, new com.omori.omorimod.network.ShakePayload());
                }
            }
        }
    }

    // ---------------------------------------------------------------- OMORI hitting her

    private static final Map<UUID, Long> SNAPPED = new HashMap<>();
    private static final int ANGRY_LINES = 4;

    /** An OMORI swinging at her: nothing happens (no slash, no hit); she snaps at it. */
    @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onAttack(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
        if (event.getTarget() instanceof MariEntity mari && JuiceUtil.isOmori(event.getEntity())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer player && !mari.isToast()) {
                long now = player.level().getGameTime();
                Long last = SNAPPED.get(player.getUUID());
                if (last == null || now - last > 40) {
                    SNAPPED.put(player.getUUID(), now);
                    mari.getLookControl().setLookAt(player, 60, 60);
                    OmoriMessages.show(player, Component.literal("MARI?"),
                            Component.translatable(KEY + "angry." + player.getRandom().nextInt(ANGRY_LINES)));
                }
            }
        }
    }

    // ---------------------------------------------------------------- along with OMORI

    /**
     * OMORI goes to another dimension: she goes along (TOAST too), except into WHITE SPACE: then she says she will
     * wait at the picnic, and goes back there (not following any more).
     */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onChangedDimension(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel from = player.server.getLevel(event.getFrom());
        if (from == null) {
            return;
        }
        for (MariEntity mari : from.getEntities(ModEntities.MARI.get(), m -> player.getUUID().equals(m.owner()))) {
            if (event.getTo() == com.omori.omorimod.whitespace.WhiteSpace.LEVEL) {
                OmoriMessages.show(player, Component.literal("MARI?"), Component.translatable(KEY + "waits"));
                mari.setOwner(null);
                ServerLevel forest = player.server.getLevel(Headspace.LEVEL);
                if (forest != null) {
                    Vec3 p = picnic();
                    send(mari, forest, p);
                }
            } else {
                send(mari, player.serverLevel(), player.position());
            }
        }
    }

    private static void send(MariEntity mari, ServerLevel to, Vec3 at) {
        if (mari.level() == to) {
            mari.moveTo(at.x, at.y, at.z, mari.getYRot(), 0);
            mari.getNavigation().stop();
            return;
        }
        mari.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(to, at, Vec3.ZERO, mari.getYRot(), 0,
                net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
    }
}
