package com.omori.omorimod.deepwell;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsFear;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The DEEP WELL: the sea under NORTH COAST, as OMORI's DEEP WELL (its things, its foes, its music), a huge one. OMORI gets
 * there by going into the sea off the beach or the end of its pier once it is no longer afraid of drowning (with "Mari?",
 * on the pier: headspace/LadderStory, beat "drowning"): it hops in with a splash, "Mari?" after it if she is following it
 * (she comes along, swimming after it down there: headspace/MariEntity). It comes down slowly onto the sand round the
 * sunken ship (deepwell's middle) and swims about it as it walks out of the water (the client: client/DeepWellClient's
 * strokes): every way it likes, sinking slowly, its jumps pushing off the bottom; no falling hurts. Swum up to the top (or
 * carried up by the bubbles by the ship), it is back at the end of the pier. Its paintings' doors are only painted ones
 * (DeepWellSites); DADDY LONGLEGS has something to say down there (DeepWellDaddy).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class DeepWell {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "deep_well"));
    /** NORTH COAST (OmoriSource's map 90): the beach, its pier out over the sea. */
    public static final int BEACH_MAP = 90;
    /** NORTH COAST's pier (tiles): its walkway's x from..to, its far end's y (out over the sea), where its sand begins. */
    public static final float PIER_X0 = 8.8F, PIER_X1 = 10.2F, PIER_END = 6.9F, SHORE = 12.2F;
    /** Where it comes back out (tiles): at the end of the pier, facing the beach. */
    public static final float PIER_OUT_X = 9.5F, PIER_OUT_Y = 7.6F;

    /** Where OMORI comes down (blocks): over the sand south of the sunken ship, this far over the floor, facing it. */
    public static final double ARRIVE_X = 0.5, ARRIVE_Z = 16.5, ARRIVE_ABOVE = 14;
    /** Swum up this close to the sea's top (blocks): out of it. */
    public static final int SURFACE_BELOW = 2;
    /** The bubbles carrying up to the top by the ship (blocks: their middle, how far round). */
    public static final double BUBBLES_X = 13.5, BUBBLES_Z = 2.5, BUBBLES_R = 1.6;

    /** In the sea: gravity (Minecraft's x 0.04: sinking slowly), jumps (x 0.25: pushing off the bottom), falls (none hurt). */
    private static final ResourceLocation SEA = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "deep_well_sea");
    public static final double SINKING = -0.96, PUSH_OFF = -0.75;

    private DeepWell() {
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Whether a place on NORTH COAST (tiles) is the sea: off the beach, and not the pier's walkway. */
    public static boolean inSea(float x, float y) {
        if (y >= SHORE) {
            return false;
        }
        return !(x >= PIER_X0 && x < PIER_X1 && y >= PIER_END);
    }

    /** Where OMORI comes down into the DEEP WELL. */
    public static Vec3 arrival() {
        int x = (int) Math.floor(ARRIVE_X), z = (int) Math.floor(ARRIVE_Z);
        return new Vec3(ARRIVE_X, DeepWellTerrain.top(x, z) + 1 + ARRIVE_ABOVE, ARRIVE_Z);
    }

    /** Where the pier starts, on the beach (its first row of sand: the row before it is the sea's, lower). */
    public static Vec3 shore() {
        HsWorld.Placement at = HsWorld.placement(BEACH_MAP);
        int sand = (int) Math.ceil(SHORE);
        return new Vec3(at.blockX(0) + 2 * PIER_OUT_X, at.y() + 1 + 2 * Headspace.map(BEACH_MAP).level((int) PIER_OUT_X, sand),
                at.blockZ(0) + 2 * (sand + 0.5));
    }

    /** Over NORTH COAST's own sea, along the pier: at a row of its map's (tiles), that high over the beach. */
    public static Vec3 overSea(double row, double up) {
        HsWorld.Placement at = HsWorld.placement(BEACH_MAP);
        return new Vec3(at.blockX(0) + 2 * PIER_OUT_X, shore().y + up, at.blockZ(0) + 2 * row);
    }

    /** Where it comes back out at the beach: the end of the pier. */
    public static Vec3 pierEnd() {
        HsWorld.Placement at = HsWorld.placement(BEACH_MAP);
        return new Vec3(at.blockX(0) + 2 * PIER_OUT_X, at.y() + 1 + 2 * Headspace.map(BEACH_MAP).level((int) PIER_OUT_X, (int) PIER_OUT_Y),
                at.blockZ(0) + 2 * PIER_OUT_Y);
    }

    // ---------------------------------------------------------------- swimming

    /** In the sea: sinking slowly, pushing off the bottom, no fall hurting; out of it, as ever. */
    static void sea(LivingEntity entity, boolean in) {
        set(entity.getAttribute(Attributes.GRAVITY), in, SINKING);
        set(entity.getAttribute(Attributes.JUMP_STRENGTH), in, PUSH_OFF);
        set(entity.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), in, -1);
    }

    private static void set(AttributeInstance attribute, boolean in, double amount) {
        if (attribute == null) {
            return;
        }
        boolean has = attribute.hasModifier(SEA);
        if (in && !has) {
            attribute.addTransientModifier(new AttributeModifier(SEA, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!in && has) {
            attribute.removeModifier(SEA);
        }
    }

    /**
     * Knocked back in the sea, only so far: its water holds back (its weight here so slight, a knock as hard as on land
     * would throw anyone ten blocks up and far off).
     */
    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (isIn(event.getEntity().level())) {
            event.setStrength(event.getStrength() * KNOCKED);
        }
    }

    /** How much of a knock the sea lets through. */
    public static final float KNOCKED = 0.3F;

    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        DIVING.remove(event.getEntity().getUUID());
        TOLD.remove(event.getEntity().getUUID());
    }

    /** Whatever comes into the DEEP WELL swims it (players: each tick, onPlayerTick). */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity living && !(living instanceof Player)) {
            sea(living, isIn(event.getLevel()));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean in = isIn(player.level());
        sea(player, in);
        if (in) {
            DIVING.remove(player.getUUID());
            // (Swimming isn't flying: nobody is kicked for it.)
            ((com.omori.omorimod.mixin.ServerGamePacketListenerAccessor) player.connection).omori$setAboveGroundTickCount(0);
            if (player.getY() >= DeepWellTerrain.SURFACE - SURFACE_BELOW && !player.isSpectator()) {
                surface(player);
                return;
            }
            if (player.tickCount % 5 == 0 && !player.isSpectator()) {
                paintedDoors(player);
            }
            DeepWellDaddy.tick(player);
            return;
        }
        Dive diving = DIVING.get(player.getUUID());
        if (diving != null) {
            diving(player, diving);
            return;
        }
        if (!Headspace.isIn(player.level()) || player.isSpectator() || player.tickCount % 2 != 0 || ForestStory.playing(player) != null
                || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != BEACH_MAP) {
            return;
        }
        if (firstSight(player)) {
            return;
        }
        // Into the sea off NORTH COAST, no longer afraid of drowning: in it goes (a hop, a splash), down into the DEEP WELL.
        if (!player.isPassenger() && Headspace.overcome(player, HsFear.Kind.DROWNING)
                && inSea(Headspace.tileX(BEACH_MAP, player.getX()), Headspace.tileY(BEACH_MAP, player.getZ()))) {
            startDive(player);
        }
    }

    // ---------------------------------------------------------------- in it goes

    /**
     * Going in: OMORI hops forward off where it stands into the water, falls in with a splash (Minecraft's own, and the
     * water's: drawn on the sea, its drops flying) and sinks under it, "Mari?" (following it) jumping in after it; the screen
     * goes the sea's blue, and they are down in the DEEP WELL (client/DeepWellDive draws it all: "fx:dive:...").
     */
    public static final int DIVE_TICKS = 34, SPLASH_AT = 12, MARI_AFTER = 9;

    /** A dive: when it began (game time), where it splashes in; "Mari?" with it, where she does (or null). */
    record Dive(long start, Vec3 splash, @javax.annotation.Nullable Vec3 mariSplash) {
    }

    private static final java.util.Map<UUID, Dive> DIVING = new java.util.HashMap<>();

    /** Whether that player is going in now. */
    public static boolean diving(ServerPlayer player) {
        return DIVING.containsKey(player.getUUID());
    }

    static void startDive(ServerPlayer player) {
        Vec3 ahead = player.getDeltaMovement().multiply(1, 0, 1);
        if (ahead.lengthSqr() < 1e-4) {
            ahead = Vec3.directionFromRotation(0, player.getYRot());
        }
        ahead = ahead.normalize();
        Vec3 splash = player.position().add(ahead.scale(1.3));
        com.omori.omorimod.headspace.MariEntity mari = com.omori.omorimod.headspace.MariStory.find(player.server);
        Vec3 mariSplash = null;
        int mariId = -1;
        if (mari != null && player.getUUID().equals(mari.owner()) && mari.level() == player.level() && mari.distanceToSqr(player) < 24 * 24
                && !mari.isToast()) {
            mariSplash = splash.add(new Vec3(-ahead.z, 0, ahead.x).scale(1.6)).add(ahead.scale(0.4));
            mariId = mari.getId();
        }
        DIVING.put(player.getUUID(), new Dive(player.level().getGameTime(), splash, mariSplash));
        String fx = "dive:" + player.getId() + ":" + mariId + ":" + fmt(splash.x) + ":" + fmt(splash.y) + ":" + fmt(splash.z)
                + (mariSplash == null ? "" : ":" + fmt(mariSplash.x) + ":" + fmt(mariSplash.z));
        for (ServerPlayer p : player.serverLevel().players()) {
            if (p == player || p.distanceToSqr(player) < 64 * 64) {
                ForestStory.fx(p, fx);
            }
        }
    }

    private static String fmt(double v) {
        return String.format(java.util.Locale.ROOT, "%.3f", v);
    }

    private static void diving(ServerPlayer player, Dive dive) {
        long t = player.level().getGameTime() - dive.start;
        ServerLevel level = player.serverLevel();
        // (Still where it went in from, meanwhile: its client draws it going in.)
        player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
        if (t == SPLASH_AT) {
            splash(level, dive.splash);
        }
        if (dive.mariSplash != null && t == SPLASH_AT + MARI_AFTER) {
            splash(level, dive.mariSplash);
        }
        if (t >= DIVE_TICKS || !Headspace.isIn(player.level())) {
            DIVING.remove(player.getUUID());
            if (Headspace.isIn(player.level())) {
                dive(player);
            }
        }
    }

    /** Something falls into the sea there: Minecraft's splash, the water's drops. */
    private static void splash(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1, 1);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, at.x, at.y + 0.3, at.z, 70, 0.55, 0.15, 0.55, 0.35);
    }

    // ---------------------------------------------------------------- its paintings' doors

    /** Who was last told about a painted door (game time), so as not to be told again while still at it. */
    private static final java.util.Map<UUID, Long> TOLD = new java.util.HashMap<>();

    /** Up against a painting's door (DeepWellSites), trying to go in: it is only painted. */
    static void paintedDoors(ServerPlayer player) {
        boolean at = false;
        for (DeepWellSites.Painting painting : DeepWellSites.paintingsNear(player.getX(), player.getZ())) {
            if (Math.abs(painting.x() - player.getX()) < 40 && Math.abs(painting.z() - player.getZ()) < 40
                    && DeepWellSites.atDoor(painting, player.getX(), player.getY(), player.getZ())) {
                at = true;
                break;
            }
        }
        if (!at) {
            return;
        }
        // (Told again only once away from any door a while: not over and over while still at it.)
        long now = player.level().getGameTime();
        Long last = TOLD.put(player.getUUID(), now);
        if (last == null || now - last > TOLD_AGAIN) {
            com.omori.omorimod.message.OmoriMessages.show(player,
                    net.minecraft.network.chat.Component.translatable("deepwell." + OmoriMod.MOD_ID + ".painting"));
        }
    }

    /** Away from the painted doors this long (ticks): told again at the next one. */
    private static final int TOLD_AGAIN = 40;

    /**
     * NORTH COAST back (the RECYCLING MACHINE's request), seen the first time a player comes to it: there it glitches into
     * being, a camera of its own over its sea looking back at its beach (the restore's: too far off the machine to be seen
     * from there). True if that's now.
     */
    static boolean firstSight(ServerPlayer player) {
        if (!com.omori.omorimod.headspace.ForestSegments.open(player.server, BEACH_MAP)) {
            return false;
        }
        Data data = data(player.server);
        if (!data.sawCoast.add(player.getUUID())) {
            return false;
        }
        data.setDirty();
        ForestStory.fx(player, "restore:" + com.omori.omorimod.headspace.ForestSegments.Segment.BEACH.id());
        ForestStory.beat(player, "restore:" + com.omori.omorimod.headspace.ForestSegments.Segment.BEACH.id());
        return true;
    }

    /** For tests: as if that player had (or hadn't) seen NORTH COAST come back. */
    public static void sawCoastForTests(ServerPlayer player, boolean saw) {
        Data data = data(player.server);
        if (saw ? data.sawCoast.add(player.getUUID()) : data.sawCoast.remove(player.getUUID())) {
            data.setDirty();
        }
    }

    /** Into the sea (gone in: startDive), down into the DEEP WELL, coming down onto its sand by the sunken ship. */
    public static void dive(ServerPlayer player) {
        ServerLevel sea = player.server.getLevel(LEVEL);
        if (sea == null) {
            return;
        }
        Vec3 at = arrival();
        sea.getChunk((int) Math.floor(at.x) >> 4, (int) Math.floor(at.z) >> 4);
        player.fallDistance = 0;
        // (Light in the sea already as it comes in: its client told so as soon as it can be.)
        sea(player, true);
        player.changeDimension(new DimensionTransition(sea, at, Vec3.ZERO, 180, 15, DimensionTransition.DO_NOTHING));
        Data data = data(player.server);
        if (data.visited.add(player.getUUID())) {
            data.setDirty();
        }
        ForestStory.fx(player, "deep_well_in");
    }

    /** Out of the top of the sea: at the end of NORTH COAST's pier, a splash, facing the beach. */
    public static void surface(ServerPlayer player) {
        ServerLevel forest = player.server.getLevel(Headspace.LEVEL);
        if (forest == null) {
            return;
        }
        Vec3 at = pierEnd();
        forest.getChunk((int) Math.floor(at.x) >> 4, (int) Math.floor(at.z) >> 4);
        player.fallDistance = 0;
        player.changeDimension(new DimensionTransition(forest, at, Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
        forest.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 1, 1);
        ForestStory.fx(player, "deep_well_out");
    }

    // ---------------------------------------------------------------- who has been down

    /** Whether that player has been down into the DEEP WELL. */
    public static boolean visited(ServerPlayer player) {
        return data(player.server).visited.contains(player.getUUID());
    }

    /** For tests: as if nobody had been down. */
    public static void resetForTests(MinecraftServer server) {
        Data data = data(server);
        data.visited.clear();
        data.setDirty();
    }

    static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_deep_well");
    }

    /** Who has been down; who has seen NORTH COAST come back. */
    static final class Data extends SavedData {
        final Set<UUID> visited = new HashSet<>(), sawCoast = new HashSet<>();

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            for (Tag t : tag.getList("Visited", Tag.TAG_INT_ARRAY)) {
                d.visited.add(NbtUtils.loadUUID(t));
            }
            for (Tag t : tag.getList("SawCoast", Tag.TAG_INT_ARRAY)) {
                d.sawCoast.add(NbtUtils.loadUUID(t));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.put("Visited", uuids(visited));
            tag.put("SawCoast", uuids(sawCoast));
            return tag;
        }

        private static ListTag uuids(Set<UUID> ids) {
            ListTag list = new ListTag();
            for (UUID id : ids) {
                list.add(NbtUtils.createUUID(id));
            }
            return list;
        }
    }
}
