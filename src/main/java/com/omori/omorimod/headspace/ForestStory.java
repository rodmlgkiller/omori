package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.StoryPayload;
import com.omori.omorimod.recycle.RecycleMachine;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Vast Forest's story so far (the world's): "Mari?" met (her first words, OMORI asked to come along: it can't say
 * no); at the playground's way into the crossroads, the glitches where the forest isn't (her worry); come back, the
 * RECYCLING MACHINE glitches into being by the hopscotch; used, what it says (and the LOST DATA in the mirror); the
 * mirror gives it; recycled, a BREAD ("underwhelming"); then a grass block, a tesseract, floats by the egg on the
 * ground: a way out to the Overworld's spawn, one way, through a glitched loading screen; there, the first time, what
 * "Mari?" says. Its beats are played by the client (StoryPayload: its lines, its cinematics; client/ForestStoryClient),
 * which tells the server when one is over (StoryActionPayload).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ForestStory {

    /** How far it has come. */
    public enum Stage { START, MET, WARNED, MACHINE, HINTED, GIVEN, RECYCLED, PORTAL, VISITED }

    /** The way into the crossroads (the playground's tiles): OMORI near the glitches there. */
    private static final float WARN_X0 = 19, WARN_X1 = 27, WARN_Y = 41.5F;
    /**
     * Coming back into the playground: past this mark (the user's: tile 23.6, 36.8) on the way to its middle, nearer its
     * middle than the mark is, the RECYCLING MACHINE glitches into being.
     */
    private static final float BACK_X = 23.595F, BACK_Y = 36.795F, MIDDLE_X = 21, MIDDLE_Y = 23;
    /** The way out: by the egg on the ground (the user's spot, the playground's tiles), its middle 1.5 blocks up (a block, floating); half its size. */
    public static final float PORTAL_X = 19.035F, PORTAL_Y = 35.96F, PORTAL_UP = 1.5F, PORTAL_HALF = 0.5F;
    /** How near "Mari?" must be (following OMORI) to say anything. */
    private static final double MARI_NEAR = 16;

    /** Each player's beat being played (said by the client when over). */
    private static final Map<UUID, String> PLAYING = new java.util.HashMap<>();
    /** Things to do a little later (the server's tick). */
    private record Later(int when, Runnable what) {
    }

    private static final List<Later> LATER = new ArrayList<>();
    /** Players on their way out (the loading screen up), not to be sent twice. */
    private static final Set<UUID> LEAVING = new HashSet<>();
    /** Those of them choosing where to come out (their world entrances, as offered; "Mari?" with them). */
    private record Choosing(List<com.omori.omorimod.tvgirl.EntranceFlag> flags, boolean withMari) {
    }

    private static final Map<UUID, Choosing> CHOOSING = new java.util.HashMap<>();
    /** Whether each player was nearer the playground's middle than the mark, the last tick (null: not seen yet). */
    private static final Map<UUID, Boolean> INSIDE = new java.util.HashMap<>();

    private ForestStory() {
    }

    // ---------------------------------------------------------------- the world's

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_forest_story");
    }

    public static Stage stage(MinecraftServer server) {
        return data(server).stage;
    }

    /** On to that stage (never back but by reset): everyone told, the playground laid out again. */
    public static void advance(MinecraftServer server, Stage to) {
        Data d = data(server);
        if (to.ordinal() <= d.stage.ordinal()) return;
        d.stage = to;
        d.setDirty();
        sync(server);
    }

    /** From the start again (/forest story reset, tests): no machine, no portal, "Mari?" to be met. */
    public static void reset(MinecraftServer server, Stage to) {
        Data d = data(server);
        d.stage = to;
        d.setDirty();
        PLAYING.clear();
        LATER.clear();
        LEAVING.clear();
        CHOOSING.clear();
        Headspace.relayOut();
        sync(server);
    }

    private static StoryPayload payload(MinecraftServer server, String beat) {
        return new StoryPayload(beat, data(server).stage.ordinal(), MariStory.appeared(server));
    }

    /** Everyone told how far it has come (and whether "Mari?" has appeared). */
    static void sync(MinecraftServer server) {
        PacketDistributor.sendToAllPlayers(payload(server, ""));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, payload(player.server, ""));
        }
    }

    /** Whether the RECYCLING MACHINE is there (it glitched into being). */
    public static boolean machineThere(MinecraftServer server) {
        return stage(server).ordinal() >= Stage.MACHINE.ordinal();
    }

    /** Whether the way out is there. */
    public static boolean portalThere(MinecraftServer server) {
        return stage(server).ordinal() >= Stage.PORTAL.ordinal();
    }

    // ---------------------------------------------------------------- where

    private static Vec3 tile(float tx, float ty, float up) {
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        HsMap map = Headspace.map(Headspace.PLAYGROUND);
        return new Vec3(at.blockX(0) + 2 * tx, at.y() + 1 + 2 * map.level((int) tx, (int) ty) + up, at.blockZ(0) + 2 * ty);
    }

    /** The way out's middle. */
    public static Vec3 portal() {
        return tile(PORTAL_X, PORTAL_Y, PORTAL_UP);
    }

    /** Its block (drawing it): the one at its middle. */
    public static BlockPos portalPos() {
        return BlockPos.containing(portal());
    }

    /** Laid out with the playground (Headspace): the way out's block, once it is there. */
    public static void place(Map<BlockPos, BlockState> blocks, MinecraftServer server) {
        if (portalThere(server)) {
            blocks.put(portalPos().below(HsWorld.placement(Headspace.PLAYGROUND).y()), HeadspaceBlocks.PORTAL.get().defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- beats

    /** A beat played for the player (its lines, its cinematic: the client's). */
    public static void beat(ServerPlayer player, String beat) {
        PLAYING.put(player.getUUID(), beat);
        PacketDistributor.sendToPlayer(player, payload(player.server, beat));
    }

    /** Something seen by the player, no beat of its own ("fx:" + what: client/ForestStoryClient). */
    public static void fx(ServerPlayer player, String what) {
        PacketDistributor.sendToPlayer(player, payload(player.server, "fx:" + what));
    }

    /** The client says a beat is over. */
    public static void finished(ServerPlayer player, String beat) {
        if (!beat.equals(PLAYING.get(player.getUUID()))) return;
        PLAYING.remove(player.getUUID());
        MinecraftServer server = player.server;
        switch (beat) {
            case "meet" -> {
                // She comes along (OMORI said yes, whatever it pressed).
                MariEntity mari = MariStory.find(server);
                if (mari != null && !mari.isToast()) {
                    MariPicnic.cancel(mari);
                    mari.setOwner(player.getUUID());
                }
                advance(server, Stage.MET);
            }
            case "underwhelming" -> showPortal(player);
            default -> {
                // (The way up to OTHERWORLD's; the FOGGY BRIDGE's pier's; PYREFLY FOREST deleting "Mari?"; MARI's shop's.)
                // (...THE ABYSS's red sphere's.)
                if (!LadderStory.finished(player, beat) && !FoggyPier.finished(player, beat) && !MariPyrefly.finished(player, beat)
                        && !DaddyLongLegs.finished(player, beat) && !com.omori.omorimod.deepwell.DeepWellDaddy.finished(player, beat)
                        && !com.omori.omorimod.abyss.RedOrb.finished(player, beat) && !Stranger.finished(player, beat)
                        && !BasilHole.finished(player, beat) && !ChurchStranger.finished(player, beat) && !ByYourSide.finished(player, beat)) {
                    MariShop.finished(player, beat);
                }
            }
        }
    }

    /** The beat played for the player now, or null. */
    @Nullable
    public static String playing(ServerPlayer player) {
        return PLAYING.get(player.getUUID());
    }

    /** For tests: the beat taken to be played for the player now (null: none), nothing of it sent to its client. */
    public static void playingForTests(ServerPlayer player, @Nullable String beat) {
        if (beat == null) {
            PLAYING.remove(player.getUUID());
        } else {
            PLAYING.put(player.getUUID(), beat);
        }
    }

    /** "Mari?" following that player, near it (to say something). */
    @Nullable
    private static MariEntity mariWith(ServerPlayer player) {
        MariEntity mari = MariStory.find(player.server);
        return mari != null && !mari.isToast() && player.getUUID().equals(mari.owner()) && mari.level() == player.level()
                && mari.distanceTo(player) < MARI_NEAR ? mari : null;
    }

    /** Talked to: the first time after she appeared, her first words (instead of what she can do). Whether it was. */
    static boolean meet(ServerPlayer player, MariEntity mari) {
        if (stage(player.server) != Stage.START || mari.isToast() || PLAYING.containsKey(player.getUUID())) {
            return false;
        }
        mari.getNavigation().stop();
        beat(player, "meet");
        return true;
    }

    /** Each tick of a player in the Vast Forest (Headspace). */
    static void tick(ServerPlayer player, int id, float x, float y) {
        if (player.isSpectator() || id != Headspace.PLAYGROUND || PLAYING.containsKey(player.getUUID())) {
            return;
        }
        MinecraftServer server = player.server;
        Stage stage = stage(server);
        // (Past the mark: from further out than it, to nearer the middle.)
        boolean inside = Math.hypot(x - MIDDLE_X, y - MIDDLE_Y) < Math.hypot(BACK_X - MIDDLE_X, BACK_Y - MIDDLE_Y);
        boolean wasOutside = Boolean.FALSE.equals(INSIDE.put(player.getUUID(), inside));
        if (stage == Stage.MET && y >= WARN_Y && x >= WARN_X0 && x <= WARN_X1 && mariWith(player) != null) {
            // Up to the glitches where the crossroads should be: she is worried.
            advance(server, Stage.WARNED);
            beat(player, "warn");
        } else if (stage == Stage.WARNED && inside && wasOutside) {
            // Back past the mark: the RECYCLING MACHINE glitches into being.
            advance(server, Stage.MACHINE);
            RecycleMachine.install(player.serverLevel());
            beat(player, "machine");
        } else if (stage == Stage.RECYCLED && LATER.isEmpty()) {
            // Nobody was by when it gave its BREAD: the way out comes for the first one back.
            showPortal(player);
        } else if (portalThere(server) && !LEAVING.contains(player.getUUID())
                && new AABB(portal(), portal()).inflate(PORTAL_HALF + 0.2).intersects(player.getBoundingBox())) {
            leave(player);
        }
    }

    /**
     * The RECYCLING MACHINE used: before its first request is done, what "Mari?" makes of it (the
     * first time: the LOST DATA shows in the mirror); else null.
     */
    @Nullable
    public static net.minecraft.network.chat.Component machineLine(ServerPlayer player) {
        Stage stage = stage(player.server);
        if (stage.ordinal() < Stage.MACHINE.ordinal() || stage.ordinal() >= Stage.RECYCLED.ordinal()) {
            return null;
        }
        advance(player.server, Stage.HINTED);
        return net.minecraft.network.chat.Component.translatable("headspace." + OmoriMod.MOD_ID + ".story.machine_hint");
    }

    /** FOREST PLAYGROUND's mirror used: with the LOST DATA in it, it glitches and gives it. Whether it did. */
    public static boolean mirror(ServerPlayer player) {
        if (stage(player.server) != Stage.HINTED) {
            return false;
        }
        advance(player.server, Stage.GIVEN);
        ServerLevel level = player.serverLevel();
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        Vec3 mirror = new Vec3(at.blockX(Headspace.MIRROR_X) + 1, at.y() + 1, at.blockZ(Headspace.MIRROR_Y) + 1);
        Vec3 toward = player.position().subtract(mirror).multiply(1, 0, 1).normalize();
        Vec3 drop = mirror.add(toward.scale(1.2)).add(0, 0.5, 0);
        level.playSound(null, mirror.x, mirror.y + 1, mirror.z, ModSounds.MARI_GLITCH.get(), SoundSource.BLOCKS, 1, 1.3F);
        level.playSound(null, mirror.x, mirror.y + 1, mirror.z, ModSounds.MARI_STATIC.get(), SoundSource.BLOCKS, 0.7F, 1);
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(mirror) < 32 * 32) PacketDistributor.sendToPlayer(p, payload(player.server, "fx:mirror"));
        }
        later(player.server, 16, () -> {
            // Out of the mirror (its specks bursting out towards OMORI), straight into OMORI's inventory: "Got LOST DATA!"
            level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1, 0.17F, 0.3F), 1.3F),
                    drop.x, drop.y, drop.z, 14, 0.3, 0.3, 0.3, 0);
            level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.17F, 0.96F, 1), 1.3F),
                    drop.x, drop.y, drop.z, 14, 0.3, 0.3, 0.3, 0);
            com.omori.omorimod.item.KeptItems.giveLostData(player, 1, true);
        });
        // ("Mari?"'s words once "Got LOST DATA!" has gone.)
        later(player.server, 70, () -> {
            if (player.isAlive() && mariWith(player) != null && !PLAYING.containsKey(player.getUUID())) {
                beat(player, "mirror");
            }
        });
        return true;
    }

    /** The RECYCLING MACHINE gave its first request's BREAD: 2 s later, "Mari?" isn't impressed; then the way out. */
    public static void recycled(ServerLevel level, Vec3 at) {
        MinecraftServer server = level.getServer();
        if (stage(server).ordinal() >= Stage.RECYCLED.ordinal()) {
            return;
        }
        advance(server, Stage.RECYCLED);
        later(server, 40, () -> {
            ServerPlayer nearest = null;
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(at) < 24 * 24 && (nearest == null || p.distanceToSqr(at) < nearest.distanceToSqr(at))) nearest = p;
            }
            if (nearest == null) {
                return;
            }
            if (mariWith(nearest) != null) {
                beat(nearest, "underwhelming");
            } else {
                showPortal(nearest);
            }
        });
    }

    /** How long (ticks) the CROPS take to come back, glitching, until they hold. */
    public static final int RESTORE_TICKS = 140;

    /** Where the playground goes on into the CROPS (its way south, a little past it): where the camera looks. */
    public static Vec3 cropsSeam() {
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        return new Vec3(at.blockX(0) + 2 * 23.5, at.y() + 2.5, at.blockZ(0) + 2 * 47);
    }

    /** The RECYCLING MACHINE gave its second request's KEY F: the CROPS come back (see {@link #restore}). */
    public static void restoreCrops(ServerLevel level, Vec3 at) {
        restore(level, ForestSegments.Segment.CROPS, at);
    }

    /**
     * A request of the RECYCLING MACHINE done: a segment comes back (ForestSegments; its GLITCH RIFTS with it), glitching
     * into being with its noise until it holds, everyone in the forest seeing it; whoever was nearest watching (a camera
     * of its own on it: client beat "restore:&lt;segment&gt;", the crops' own).
     */
    public static void restore(ServerLevel level, ForestSegments.Segment segment, Vec3 at) {
        MinecraftServer server = level.getServer();
        if (ForestSegments.unlocked(server).contains(segment)) {
            return;
        }
        later(server, 30, () -> {
            ForestSegments.set(server, segment, true);
            // (What its cinematic looks at there to be seen, with nobody near it yet.)
            int[] seen = segment == ForestSegments.Segment.PYREFLY ? new int[]{Headspace.WEB_MAP, 153} : segment.maps;
            for (int id : seen) {
                Headspace.ensure(level, id);
            }
            Vec3 seam = seam(segment);
            level.playSound(null, seam.x, seam.y, seam.z, ModSounds.MARI_DISTORT.get(), SoundSource.BLOCKS, 2, 0.8F);
            level.playSound(null, seam.x, seam.y, seam.z, ModSounds.MARI_STATIC.get(), SoundSource.BLOCKS, 2, 0.9F);
            ServerPlayer nearest = null;
            for (ServerPlayer p : level.players()) {
                PacketDistributor.sendToPlayer(p, payload(server, "fx:restore:" + segment.id()));
                if (p.distanceToSqr(at) < 40 * 40 && (nearest == null || p.distanceToSqr(at) < nearest.distanceToSqr(at))) nearest = p;
            }
            // (NORTH COAST, too far off the machine to be seen from it: its camera when someone first comes to it,
            // deepwell/DeepWell.firstSight.)
            if (nearest != null && !PLAYING.containsKey(nearest.getUUID()) && segment != ForestSegments.Segment.BEACH) {
                beat(nearest, segment == ForestSegments.Segment.CROPS ? "crops" : "restore:" + segment.id());
            }
        });
    }

    /**
     * The middle of a segment's maps (at their ground): what its cinematic looks at; null: the playground's. PYREFLY
     * FOREST's, spread far and wide: its way in (past the stump, the web on it).
     */
    public static Vec3 middle(@Nullable ForestSegments.Segment segment) {
        double x0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE, y = 0;
        for (int id : segment == null ? new int[]{Headspace.PLAYGROUND} : segment == ForestSegments.Segment.PYREFLY ? new int[]{Headspace.WEB_MAP} : segment.maps) {
            HsWorld.Placement at = HsWorld.placement(id);
            HsMap map = Headspace.map(id);
            x0 = Math.min(x0, at.blockX(0));
            z0 = Math.min(z0, at.blockZ(0));
            x1 = Math.max(x1, at.blockX(map.width));
            z1 = Math.max(z1, at.blockZ(map.height));
            y = at.y();
        }
        return new Vec3((x0 + x1) / 2, y + 1, (z0 + z1) / 2);
    }

    /** Where a segment's coming back is heard: the crops' by the playground's way south; the others' from their middle. */
    public static Vec3 seam(ForestSegments.Segment segment) {
        return segment == ForestSegments.Segment.CROPS ? cropsSeam() : middle(segment).add(0, 1.5, 0);
    }

    /** The way out comes (a cinematic for whoever made it come). */
    private static void showPortal(ServerPlayer player) {
        if (portalThere(player.server)) {
            return;
        }
        advance(player.server, Stage.PORTAL);
        ServerLevel level = player.server.getLevel(Headspace.LEVEL);
        if (level != null) {
            level.setBlock(portalPos(), HeadspaceBlocks.PORTAL.get().defaultBlockState(), 3);
            if (level.getBlockEntity(portalPos()) instanceof ForestPortalBlockEntity portal) {
                portal.setAppeared(level.getGameTime());
            }
            // All at once: torn, loud (the glitches go on while it comes: client/ForestStoryClient).
            Vec3 at = portal();
            level.playSound(null, at.x, at.y, at.z, ModSounds.MARI_DISTORT.get(), SoundSource.BLOCKS, 1.5F, 0.8F);
            level.playSound(null, at.x, at.y, at.z, ModSounds.MARI_STATIC.get(), SoundSource.BLOCKS, 1.5F, 1);
            level.playSound(null, at.x, at.y, at.z, ModSounds.MARI_GLITCH.get(), SoundSource.BLOCKS, 1.5F, 0.7F);
        }
        beat(player, "portal");
    }

    /**
     * Into the way out: a glitched loading screen, then the Overworld's spawn; "Mari?" there after, the first time. With
     * world entrances set down (TV GIRL'S REMOTE EXECUTOR: tvgirl/EntranceFlags), the loading screen is held still while
     * the player chooses where to come out instead (EntranceOfferPayload, EntranceChoicePayload: {@link #entranceChosen}).
     */
    private static void leave(ServerPlayer player) {
        LEAVING.add(player.getUUID());
        MinecraftServer server = player.server;
        PacketDistributor.sendToPlayer(player, payload(server, "fx:loading"));
        boolean withMari = mariWith(player) != null;
        List<com.omori.omorimod.tvgirl.EntranceFlag> flags = com.omori.omorimod.tvgirl.RemoteExecutor.data(player).flags();
        if (!flags.isEmpty()) {
            CHOOSING.put(player.getUUID(), new Choosing(flags, withMari));
            later(server, 30, () -> {
                if (!player.hasDisconnected() && CHOOSING.containsKey(player.getUUID())) {
                    PacketDistributor.sendToPlayer(player, new com.omori.omorimod.network.EntranceOfferPayload(flags));
                }
            });
            return;
        }
        later(server, 40, () -> arrive(player, null, withMari));
    }

    /** Where the player chose to come out of the way out: one of its flags as offered ({@code index}), or the world's spawn (-1). */
    public static void entranceChosen(ServerPlayer player, int index) {
        Choosing choosing = CHOOSING.remove(player.getUUID());
        if (choosing == null) {
            return;
        }
        com.omori.omorimod.tvgirl.EntranceFlag flag = index >= 0 && index < choosing.flags().size() ? choosing.flags().get(index) : null;
        later(player.server, 20, () -> arrive(player, flag, choosing.withMari()));
    }

    /** Out of the way out: at that flag, or (none, or its place gone) the Overworld's spawn. */
    private static void arrive(ServerPlayer player, @javax.annotation.Nullable com.omori.omorimod.tvgirl.EntranceFlag flag, boolean withMari) {
        LEAVING.remove(player.getUUID());
        if (!player.isAlive() || player.hasDisconnected()) {
            return;
        }
        MinecraftServer server = player.server;
        ServerLevel overworld = server.overworld();
        if (flag == null || !com.omori.omorimod.tvgirl.EntranceFlags.teleport(player, flag)) {
            BlockPos spawn = overworld.getSharedSpawnPos();
            overworld.getChunk(spawn.getX() >> 4, spawn.getZ() >> 4);
            int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
            player.teleportTo(overworld, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, player.getYRot(), 0);
        }
        if (withMari && stage(server) == Stage.PORTAL) {
            // (She catches up a moment later, MariStory: then she speaks.)
            later(server, 70, () -> {
                if (player.isAlive() && !player.hasDisconnected() && player.level() == overworld && stage(server) == Stage.PORTAL) {
                    advance(server, Stage.VISITED);
                    beat(player, "overworld");
                }
            });
        }
    }

    /** For tests: whether the player is choosing where to come out of the way out. */
    public static boolean choosingForTests(ServerPlayer player) {
        return CHOOSING.containsKey(player.getUUID());
    }

    private static void later(MinecraftServer server, int ticks, Runnable what) {
        LATER.add(new Later(server.getTickCount() + ticks, what));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        int now = event.getServer().getTickCount();
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Later> it = LATER.iterator(); it.hasNext(); ) {
            Later l = it.next();
            if (now >= l.when()) {
                due.add(l.what());
                it.remove();
            }
        }
        due.forEach(Runnable::run);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PLAYING.remove(event.getEntity().getUUID());
        LEAVING.remove(event.getEntity().getUUID());
        CHOOSING.remove(event.getEntity().getUUID());
        INSIDE.remove(event.getEntity().getUUID());
    }

    /** For tests: the beat the player is in, or null. */
    /** Whether a beat is being played for the player now. */
    public static boolean busy(ServerPlayer player) {
        return PLAYING.containsKey(player.getUUID());
    }

    @Nullable
    public static String playingForTests(ServerPlayer player) {
        return PLAYING.get(player.getUUID());
    }

    /** The world's: how far the story has come. */
    static final class Data extends SavedData {
        Stage stage = Stage.START;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            int s = tag.getInt("Stage");
            d.stage = Stage.values()[Math.max(0, Math.min(s, Stage.values().length - 1))];
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("Stage", stage.ordinal());
            return tag;
        }
    }
}
