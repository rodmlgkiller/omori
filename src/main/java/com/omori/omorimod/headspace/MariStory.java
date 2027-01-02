package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.MariCinematicPayload;
import com.omori.omorimod.network.ShakePayload;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * MARI at the playground's picnic. The first OMORI coming in by the way from the stump walks on by itself, the same way
 * whatever it did (round what is in the way, to where it always stops: {@link #wayToStop}), its eyes turned to the
 * picnic, where MARI's picture is; "Mari joined the game"; the picture breaks up into the others' for 5 s
 * (errors, no music, the camera shaking, the colours going): then "Mari?" stands there (client/MariCinematic, then
 * {@link #act} MARI_APPEARS). Talked to, she can follow an OMORI (one of the party) or wait for it; TOAST, a picnic
 * brings her back.
 * <p>
 * There is one "Mari?" in the world (Data.mariId): any other copy of her loading is left out. She comes and goes with
 * a glitch (its sound, its specks, the camera shaking): back as TOAST when taken out (/kill); to a picnic OMORI comes
 * to when she waits for it far away; gone while her OMORI is away, and next to it 5 s after it is back.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class MariStory {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".mari.";
    /** Where MARI sits in OMORI (map 92, event 6 "MARI": tile 14, 16). */
    private static final int PICNIC_X = 14, PICNIC_Y = 16;
    /** The way in from the stump (tiles), where it starts. */
    private static final int WAY_X0 = 17, WAY_X1 = 26, WAY_Y0 = 8, WAY_Y1 = 13;
    /** Where OMORI stops to watch her picture (tile): in plain sight of the picnic, about 7 blocks from it. */
    private static final int STOP_X = 17, STOP_Y = 14;
    /** Half of OMORI's width, in tiles: how far from what is in the way its way keeps. */
    private static final double HALF_WIDTH = 0.2;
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
                act(player, SceneActionPayload.Action.MARI_APPEARS);
            }
            return;
        }
        if (player.tickCount % 10 == 0) {
            comeToPicnic(player);
        }
        // Into PYREFLY FOREST with her: she is deleted.
        MariPyrefly.tick(player, id, x, y);
        if (id != Headspace.PLAYGROUND || player.isSpectator() || !JuiceUtil.isOmori(player) || data(player.server).appeared
                || x < WAY_X0 || x > WAY_X1 + 1 || y < WAY_Y0 || y > WAY_Y1 + 1) {
            return;
        }
        WATCHING.put(player.getUUID(), player.level().getGameTime());
        Vec3 p = picnic();
        PacketDistributor.sendToPlayer(player, new MariCinematicPayload(p.x, p.y, p.z, wayToStop(x, y)));
    }

    /**
     * OMORI's way from (x, y) (tiles) to where it stops (STOP_X, STOP_Y): the fewest tiles it can walk (one level, not
     * solid, its edges not crossed, no corner cut), straightened wherever it can walk straight on; world x, z pairs,
     * (x, y) first and the stop's middle last.
     */
    public static List<Double> wayToStop(float x, float y) {
        HsMap map = Headspace.map(Headspace.PLAYGROUND);
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        List<double[]> points = new ArrayList<>();
        points.add(new double[]{x, y});
        for (int[] tile : tilesTo(map, (int) Math.floor(x), (int) Math.floor(y), STOP_X, STOP_Y)) {
            points.add(new double[]{tile[0] + 0.5, tile[1] + 0.5});
        }
        // (No way found: straight there.)
        if (points.size() == 1) {
            points.add(new double[]{STOP_X + 0.5, STOP_Y + 0.5});
        }
        List<Double> way = new ArrayList<>();
        int from = 0;
        while (true) {
            way.add(at.blockX(0) + 2 * points.get(from)[0]);
            way.add(at.blockZ(0) + 2 * points.get(from)[1]);
            if (from == points.size() - 1) {
                return way;
            }
            int to = points.size() - 1;
            while (to > from + 1 && !walkable(map, points.get(from), points.get(to))) {
                to--;
            }
            from = to;
        }
    }

    /** The tiles after (x0, y0) on the shortest way to (x1, y1) (8 ways, no corner cut), the last (x1, y1); none if none. */
    private static List<int[]> tilesTo(HsMap map, int x0, int y0, int x1, int y1) {
        int w = map.width, h = map.height;
        if (x0 < 0 || y0 < 0 || x0 >= w || y0 >= h || x1 < 0 || y1 < 0 || x1 >= w || y1 >= h) {
            return List.of();
        }
        int level = map.level(x1, y1);
        int[] cameFrom = new int[w * h];
        java.util.Arrays.fill(cameFrom, -1);
        java.util.ArrayDeque<Integer> open = new java.util.ArrayDeque<>();
        cameFrom[y0 * w + x0] = y0 * w + x0;
        open.add(y0 * w + x0);
        while (!open.isEmpty() && cameFrom[y1 * w + x1] < 0) {
            int c = open.poll(), cx = c % w, cy = c / w;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = cx + dx, ny = cy + dy;
                    if ((dx != 0 || dy != 0) && cross(map, level, cx, cy, nx, ny)
                            && (dx == 0 || dy == 0 || cross(map, level, cx, cy, nx, cy) && cross(map, level, cx, cy, cx, ny))
                            && cameFrom[ny * w + nx] < 0) {
                        cameFrom[ny * w + nx] = c;
                        open.add(ny * w + nx);
                    }
                }
            }
        }
        List<int[]> tiles = new ArrayList<>();
        if (cameFrom[y1 * w + x1] < 0) {
            return tiles;
        }
        for (int c = y1 * w + x1; c != y0 * w + x0; c = cameFrom[c]) {
            tiles.add(0, new int[]{c % w, c / w});
        }
        return tiles;
    }

    /** Whether OMORI can walk from tile (x, y) on to its neighbour (nx, ny): on the map, that level, not solid, no edge between. */
    private static boolean cross(HsMap map, int level, int x, int y, int nx, int ny) {
        if (nx < 0 || ny < 0 || nx >= map.width || ny >= map.height || map.solid(nx, ny) || map.level(nx, ny) != level) {
            return false;
        }
        for (int[] edge : map.edges) {
            // (Sides: 1 up, 2 right, 4 down, 8 left.)
            if (edge[0] == x && edge[1] == y && (edge[2] & side(nx - x, ny - y)) != 0
                    || edge[0] == nx && edge[1] == ny && (edge[2] & side(x - nx, y - ny)) != 0) {
                return false;
            }
        }
        return true;
    }

    /** The sides of a tile going (dx, dy) out of it crosses. */
    private static int side(int dx, int dy) {
        return (dy < 0 ? 1 : 0) | (dx > 0 ? 2 : 0) | (dy > 0 ? 4 : 0) | (dx < 0 ? 8 : 0);
    }

    /** Whether OMORI can walk straight from a to b (tiles): everything under it on the way walkable, on a's level. */
    private static boolean walkable(HsMap map, double[] a, double[] b) {
        int level = map.level((int) Math.floor(a[0]), (int) Math.floor(a[1]));
        double length = Math.hypot(b[0] - a[0], b[1] - a[1]);
        int steps = Math.max(1, (int) Math.ceil(length / 0.1));
        for (int i = 0; i <= steps; i++) {
            double px = Mth.lerp(i / (double) steps, a[0], b[0]), py = Mth.lerp(i / (double) steps, a[1], b[1]);
            for (int corner = 0; corner < 4; corner++) {
                int tx = (int) Math.floor(px + ((corner & 1) == 0 ? -HALF_WIDTH : HALF_WIDTH));
                int ty = (int) Math.floor(py + ((corner & 2) == 0 ? -HALF_WIDTH : HALF_WIDTH));
                if (map.solid(tx, ty) || map.level(tx, ty) != level) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A new "Mari?" at (at), the world's one from now on. */
    private static MariEntity spawn(ServerLevel level, Vec3 at, float yaw) {
        // (Never where she never goes, whatever asks: the user, 2026-12-26.)
        if (noMari(level.dimension())) {
            return null;
        }
        MariEntity mari = ModEntities.MARI.get().create(level);
        if (mari == null) {
            return null;
        }
        mari.moveTo(at.x, at.y, at.z, yaw, 0);
        mari.setYHeadRot(yaw);
        mari.setYBodyRot(yaw);
        Data data = data(level.getServer());
        data.mariId = mari.getUUID();
        data.away = false;
        data.setDirty();
        level.addFreshEntity(mari);
        return mari;
    }

    private static float yawTo(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    /** What came of the cinematic, or of talking to her. */
    public static void act(ServerPlayer player, SceneActionPayload.Action action) {
        switch (action) {
            case MARI_APPEARS -> {
                if (WATCHING.remove(player.getUUID()) == null) {
                    return;
                }
                Data data = data(player.server);
                if (data.appeared) {
                    return;
                }
                Vec3 p = picnic();
                spawn(player.serverLevel(), p, yawTo(p, player.position()));
                data.appeared = true;
                data.setDirty();
                ForestStory.sync(player.server);
            }
            case MARI_FOLLOW -> {
                MariEntity mari = talkedTo(player, Scene.MARI_TALK, Scene.MARI_SORRY, Scene.MARI_TALK_PICNIC);
                if (mari != null) {
                    // (At her picnic: it is put away.)
                    MariPicnic.cancel(mari);
                    mari.setOwner(player.getUUID());
                }
            }
            case MARI_STAY -> {
                MariEntity mari = talkedTo(player, Scene.MARI_TALK_FOLLOWING);
                if (mari != null) {
                    mari.setOwner(null);
                    mari.setWaitingFor(player.getUUID());
                    mari.getNavigation().stop();
                }
            }
            case MARI_PICNIC -> {
                MariEntity mari = talkedTo(player, Scene.MARI_TALK, Scene.MARI_SORRY, Scene.MARI_TALK_FOLLOWING);
                if (mari != null) {
                    MariPicnic.start(player, mari);
                }
            }
            case MARI_DELETE -> MariPyrefly.fromScene(player);
            case MARI_TALK_END -> {
                UUID id = TALKING.remove(player.getUUID());
                for (Scene talk : new Scene[]{Scene.MARI_BUSY, Scene.MARI_TALK, Scene.MARI_TALK_FOLLOWING, Scene.MARI_TALK_PICNIC, Scene.MARI_SORRY}) {
                    WhiteSpaceStory.endScene(player, talk);
                }
                if (id != null && player.serverLevel().getEntity(id) instanceof MariEntity mari) {
                    MariPicnic.talkOver(mari);
                }
            }
            default -> {
            }
        }
    }

    /** The "Mari?" the player talked to, if the talk was one of those scenes (it is over then). */
    @Nullable
    private static MariEntity talkedTo(ServerPlayer player, Scene... scenes) {
        UUID id = TALKING.get(player.getUUID());
        if (id == null) {
            return null;
        }
        boolean was = false;
        for (Scene scene : scenes) {
            was |= WhiteSpaceStory.endScene(player, scene);
        }
        if (!was) {
            return null;
        }
        TALKING.remove(player.getUUID());
        Entity e = player.serverLevel().getEntity(id);
        return e instanceof MariEntity mari && !mari.isToast() ? mari : null;
    }

    /**
     * Talked to: what she can do (have a picnic, wait or follow, talk, give advice); TOAST, nothing; setting up a picnic,
     * "don't rush me" (looking at OMORI until the talk is over).
     */
    static void talk(ServerPlayer player, MariEntity mari) {
        TALKING.put(player.getUUID(), mari.getUUID());
        if (!JuiceUtil.isOmori(player) && !mari.isToast()) {
            // Only OMORI is answered.
            OmoriMessages.show(player, Component.translatable(KEY + "stares"));
            return;
        }
        if (MariShop.talk(player, mari)) {
            // At her lemonade stand: her lemonade.
            TALKING.remove(player.getUUID());
            return;
        }
        if (ForestStory.meet(player, mari)) {
            // The first time: her first words (ForestStory), instead.
            TALKING.remove(player.getUUID());
            return;
        }
        Data data = data(player.server);
        Scene scene;
        if (mari.isToast()) {
            scene = Scene.MARI_TOAST;
        } else if (MariPicnic.busy(mari, player)) {
            scene = Scene.MARI_BUSY;
        } else if (MariPicnic.stage(mari) == MariPicnic.Stage.COMPLETE) {
            MariPicnic.listen(mari, player);
            scene = Scene.MARI_TALK_PICNIC;
        } else if (player.getUUID().equals(mari.owner())) {
            scene = Scene.MARI_TALK_FOLLOWING;
        } else if (data.sorry && player.getUUID().equals(mari.waitingFor())) {
            // Come to the picnic instead of waiting: she says sorry first.
            scene = Scene.MARI_SORRY;
            data.sorry = false;
            data.setDirty();
        } else {
            scene = Scene.MARI_TALK;
        }
        // (Her ADVICE, if she is asked for it: for where the story is now.)
        PacketDistributor.sendToPlayer(player, new com.omori.omorimod.network.MariAdvicePayload(MariAdvice.of(player), MariShop.stage(player.server) == MariShop.Stage.OPEN));
        WhiteSpaceStory.play(player, scene);
    }

    /** A picnic eaten: a "Mari?" of that player (or nobody's) who is TOAST is back, next to them. Whether one was. */
    public static boolean revive(ServerPlayer player) {
        boolean any = false;
        for (MariEntity mari : player.serverLevel().getEntities(ModEntities.MARI.get(), m -> m.isToast() && m.deleting() < 0)) {
            if (mari.tiedTo() == null || player.getUUID().equals(mari.tiedTo())) {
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

    // ---------------------------------------------------------------- the world's "Mari?"

    static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_mari");
    }

    /** Whether "Mari?" has appeared (her cinematic over). */
    public static boolean appeared(MinecraftServer server) {
        return data(server).appeared;
    }

    /** Whether "Mari?" has appeared; which one is her; whose she is, where she was last; whether she is away. */
    static final class Data extends SavedData {
        boolean appeared;
        @Nullable
        UUID mariId, tiedTo;
        /** She waits for tiedTo (not following). */
        boolean waiting;
        /** Come to a picnic on her own: she says sorry when talked to. */
        boolean sorry;
        /** Gone while her OMORI is away; TOAST then. Whether she is TOAST now (last seen). */
        boolean away, awayToast, toast;
        /**
         * Away because PYREFLY FOREST deleted her (MariPyrefly): back once her OMORI is out of it; whether her last
         * words there were said (the first time); whether, back the first time, she asked what just happened.
         */
        boolean deleted, deletionSeen, backSaid;
        @Nullable
        ResourceKey<Level> lastLevel;
        Vec3 lastPos = Vec3.ZERO;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.deleted = tag.getBoolean("Deleted");
            d.deletionSeen = tag.getBoolean("DeletionSeen");
            d.backSaid = tag.getBoolean("BackSaid");
            d.appeared = tag.getBoolean("Appeared");
            d.mariId = tag.hasUUID("Mari") ? tag.getUUID("Mari") : null;
            d.tiedTo = tag.hasUUID("TiedTo") ? tag.getUUID("TiedTo") : null;
            d.waiting = tag.getBoolean("Waiting");
            d.sorry = tag.getBoolean("Sorry");
            d.away = tag.getBoolean("Away");
            d.awayToast = tag.getBoolean("AwayToast");
            d.toast = tag.getBoolean("Toast");
            if (tag.contains("LastLevel")) {
                d.lastLevel = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, ResourceLocation.parse(tag.getString("LastLevel")));
                d.lastPos = new Vec3(tag.getDouble("LastX"), tag.getDouble("LastY"), tag.getDouble("LastZ"));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("Appeared", appeared);
            if (mariId != null) tag.putUUID("Mari", mariId);
            if (tiedTo != null) tag.putUUID("TiedTo", tiedTo);
            tag.putBoolean("Waiting", waiting);
            tag.putBoolean("Sorry", sorry);
            tag.putBoolean("Away", away);
            tag.putBoolean("AwayToast", awayToast);
            tag.putBoolean("Toast", toast);
            tag.putBoolean("Deleted", deleted);
            tag.putBoolean("DeletionSeen", deletionSeen);
            tag.putBoolean("BackSaid", backSaid);
            if (lastLevel != null) {
                tag.putString("LastLevel", lastLevel.location().toString());
                tag.putDouble("LastX", lastPos.x);
                tag.putDouble("LastY", lastPos.y);
                tag.putDouble("LastZ", lastPos.z);
            }
            return tag;
        }
    }

    /** Whose she is changed (following, waiting). */
    static void tied(MariEntity mari) {
        if (!(mari.level() instanceof ServerLevel level)) {
            return;
        }
        Data data = data(level.getServer());
        if (!mari.getUUID().equals(data.mariId)) {
            return;
        }
        data.tiedTo = mari.tiedTo();
        data.waiting = mari.owner() == null && mari.waitingFor() != null;
        data.setDirty();
    }

    /** Where she is (now and then). */
    static void track(MariEntity mari) {
        if (!(mari.level() instanceof ServerLevel level)) {
            return;
        }
        Data data = data(level.getServer());
        if (mari.getUUID().equals(data.mariId)) {
            data.lastLevel = level.dimension();
            data.lastPos = mari.position();
            data.toast = mari.isToast();
            data.setDirty();
        }
    }

    /**
     * Only the world's "Mari?" comes in (an older copy of her, loaded with its chunk, doesn't); none while she is away,
     * nor before she has appeared (after /mari reset an older copy of her, kept where nothing was loaded then, was taken
     * for the world's one as its place came back: hers again, catching up with her OMORI, the reset undone).
     */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof MariEntity mari) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Data data = data(level.getServer());
        if (noMari(level.dimension())) {
            // (A copy of her kept there from before: she never comes in there.)
            event.setCanceled(true);
        } else if (data.mariId == null && !data.away && data.appeared) {
            data.mariId = mari.getUUID();
            data.tiedTo = mari.tiedTo();
            data.setDirty();
        } else if (data.away || !mari.getUUID().equals(data.mariId)) {
            event.setCanceled(true);
        }
    }

    /**
     * A "Mari?" that isn't the world's one, or any while she is away: gone at once, without a word or a glitch. (A copy of
     * her left where nothing ticked, not to be found there then, and a new one put by OMORI: the old one, there again
     * when its place is, never came in again to be left out by {@link #onJoin}.) Not one being deleted (MariPyrefly):
     * she goes herself. Whether she was.
     */
    static boolean stray(MariEntity mari) {
        if (!(mari.level() instanceof ServerLevel level) || mari.deleting() >= 0 || mari.isRemoved()) {
            return false;
        }
        Data data = data(level.getServer());
        if (data.away || data.mariId != null && !data.mariId.equals(mari.getUUID())) {
            mari.forget();
            return true;
        }
        return false;
    }

    /** Every "Mari?" there is (seen, ticking or not) that is a stray: gone (see {@link #stray}). */
    private static void strays(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (MariEntity mari : level.getEntities(ModEntities.MARI.get(), m -> true)) {
                stray(mari);
            }
        }
    }

    /**
     * For tests: a copy of "Mari?" next to the player behind the story's back, as a copy of her left where nothing ticked
     * comes back unseen (in, though not the world's one).
     */
    public static MariEntity copyForTests(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        MariEntity copy = ModEntities.MARI.get().create(level);
        if (copy == null) {
            return null;
        }
        Vec3 at = safeSpot(level, player.position().add(-1.5, 0, 0));
        copy.moveTo(at.x, at.y, at.z, 0, 0);
        Data data = data(player.server);
        UUID was = data.mariId;
        boolean away = data.away;
        data.mariId = copy.getUUID();
        data.away = false;
        level.addFreshEntity(copy);
        data.mariId = was;
        data.away = away;
        return copy;
    }

    /** For tests: how many "Mari?" the server has (seen, ticking or not). */
    public static int countForTests(MinecraftServer server) {
        int n = 0;
        for (ServerLevel level : server.getAllLevels()) {
            n += level.getEntities(ModEntities.MARI.get(), m -> !m.isRemoved()).size();
        }
        return n;
    }

    /** The world's "Mari?", if she is loaded somewhere. */
    @Nullable
    private static MariEntity loaded(MinecraftServer server) {
        UUID id = data(server).mariId;
        if (id == null) {
            return null;
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof MariEntity mari) {
                return mari;
            }
        }
        return null;
    }

    /** Her glitch: its sound, its specks (cyan, magenta, purple, white), the camera shaking for those near. */
    /**
     * Her glitch where she appears: one time in ten she is seen as SOMETHING for 3 ticks (SOMETHING's sound).
     */
    static void glitch(ServerLevel level, Vec3 at, @Nullable MariEntity appearing) {
        glitch(level, at);
        if (appearing != null && level.getRandom().nextFloat() < 0.1F) {
            appearing.setSomething(3);
            level.playSound(null, at.x, at.y, at.z, ModSounds.MARI_SOMETHING.get(), SoundSource.NEUTRAL, 1, 1);
        }
    }

    static void glitch(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, ModSounds.MARI_GLITCH.get(), SoundSource.NEUTRAL, 1, 0.8F);
        level.playSound(null, at.x, at.y, at.z, ModSounds.MARI_STATIC.get(), SoundSource.NEUTRAL, 0.6F, 1);
        int[] colours = {0x54E8FF, 0xFF3CC8, 0x6C0EFF, 0xFFFFFF};
        for (int c : colours) {
            Vector3f rgb = new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
            level.sendParticles(new DustParticleOptions(rgb, 1.6F), at.x, at.y + 1, at.z, 18, 0.35, 0.8, 0.35, 0);
        }
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(at) < 24 * 24) {
                PacketDistributor.sendToPlayer(p, new ShakePayload());
            }
        }
    }

    /** The world's "Mari?" if she is loaded (for /mari). */
    @Nullable
    public static MariEntity find(MinecraftServer server) {
        return loaded(server);
    }

    /** "Mari?" there (as after her cinematic), following the player, next to it (/mari summon, tests). */
    public static MariEntity summonFor(ServerPlayer player) {
        if (noMari(player.level().dimension())) {
            return null;
        }
        reset(player);
        Data data = data(player.server);
        data.appeared = true;
        Vec3 at = safeSpot(player.serverLevel(), player.position().add(1.5, 0, 0));
        MariEntity mari = spawn(player.serverLevel(), at, yawTo(at, player.position()));
        mari.setOwner(player.getUUID());
        ForestStory.sync(player.server);
        return mari;
    }

    /** She can appear again: any "Mari?" gone for good, her cinematic to come (/mari reset, tests). */
    public static void reset(ServerPlayer player) {
        for (ServerLevel level : player.server.getAllLevels()) {
            for (MariEntity mari : level.getEntities(ModEntities.MARI.get(), e -> true)) {
                mari.forget();
            }
        }
        LATER.clear();
        COMING_BACK.clear();
        Data data = data(player.server);
        data.appeared = false;
        data.mariId = null;
        data.tiedTo = null;
        data.waiting = data.sorry = data.away = data.awayToast = false;
        data.deleted = data.deletionSeen = data.backSaid = false;
        data.setDirty();
        WATCHING.remove(player.getUUID());
        ForestStory.sync(player.server);
    }

    // ---------------------------------------------------------------- comings and goings

    /** Something to do a little later (the server's tick count). */
    private record Later(int when, Runnable what) {
    }

    private static final List<Later> LATER = new ArrayList<>();

    static void later(MinecraftServer server, int ticks, Runnable what) {
        LATER.add(new Later(server.getTickCount() + ticks, what));
    }

    /** What each player's list was last told about its "Mari?" (present, TOAST). */
    private static final Map<UUID, Integer> TOLD = new HashMap<>();

    /**
     * Each OMORI's player list shows its "Mari?" (following it, waiting for it, at her picnic for it; not away), and while
     * she is nobody's yet (just appeared), every OMORI's list: told when that changes.
     */
    private static void tellLists(MinecraftServer server) {
        Data data = data(server);
        MariEntity mari = loaded(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean ours = player.getUUID().equals(data.tiedTo) || data.tiedTo == null && data.mariId != null;
            boolean present = !data.away && ours && JuiceUtil.isOmori(player);
            boolean toast = present && mari != null && mari.isToast();
            int state = (present ? 1 : 0) | (toast ? 2 : 0);
            Integer before = TOLD.put(player.getUUID(), state);
            if (before == null || before != state) {
                PacketDistributor.sendToPlayer(player, new com.omori.omorimod.network.MariTabPayload(present, toast));
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 10 == 0) {
            tellLists(event.getServer());
            event.getServer().getPlayerList().getPlayers().forEach(MariStory::leftOutsideTheHouse);
            catchUpUnloaded(event.getServer());
        }
        if (event.getServer().getTickCount() % 20 == 5) {
            strays(event.getServer());
        }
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

    /**
     * A free place for her round {@code around}: ground under it, room for her (a player's size); searched a few blocks
     * round, else {@code around} itself.
     */
    static Vec3 safeSpot(ServerLevel level, Vec3 around) {
        net.minecraft.core.BlockPos base = net.minecraft.core.BlockPos.containing(around);
        for (int r = 0; r <= 3; r++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        for (int sy : new int[]{dy, -dy}) {
                            net.minecraft.core.BlockPos p = base.offset(dx, sy, dz);
                            net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(p.getX() + 0.2, p.getY(), p.getZ() + 0.2,
                                    p.getX() + 0.8, p.getY() + 1.8, p.getZ() + 0.8);
                            if (level.getBlockState(p.below()).isSolid() && level.noCollision(box)) {
                                return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                            }
                        }
                    }
                }
            }
        }
        return around;
    }

    /** Whether a place is no place for her (out of the world, or below the Vast Forest's maps). */
    private static boolean lost(ServerLevel level, Vec3 at) {
        return at.y < level.getMinBuildHeight() || Headspace.isIn(level) && at.y < -16;
    }

    /**
     * Where she should be when she can't be where she is: next to her OMORI (if it is on; up KITE KID's island before it
     * has beaten him, at its ladder's foot), else at the picnic.
     */
    private static void placeOf(MinecraftServer server, @Nullable UUID tiedTo, java.util.function.BiConsumer<ServerLevel, Vec3> then) {
        ServerPlayer omori = tiedTo == null ? null : server.getPlayerList().getPlayer(tiedTo);
        if (omori != null && !lost(omori.serverLevel(), omori.position())) {
            Vec3 wait = LadderStory.islandWaitingSpot(omori);
            then.accept(omori.serverLevel(), wait != null ? wait : safeSpot(omori.serverLevel(), omori.position()));
            return;
        }
        ServerLevel forest = server.getLevel(Headspace.LEVEL);
        if (forest != null) {
            then.accept(forest, safeSpot(forest, picnic()));
        }
    }

    /** How near OMORI she must be, following it, to come along through a way to another map. */
    private static final double COME_ALONG = 32;

    /**
     * Her OMORI through a way to another map (a bridge's door of smoke, any of the Vast Forest's ways): following it and
     * near it, she comes along as OMORI's party does, the same "Mari?" just behind it there, the screen still black (no
     * glitch: she was never left behind). Whether she does.
     */
    public static boolean comeAlong(ServerPlayer player, ServerLevel fromLevel, Vec3 from) {
        if (leftOutsideTheHouse(player)) {
            return false;
        }
        MariEntity mari = loaded(player.server);
        if (mari == null || mari.level() != fromLevel || !player.getUUID().equals(mari.owner()) || mari.vanished() || mari.isPassenger()
                || mari.deleting() >= 0 || mari.held()
                || mari.picnic.stage() != MariPicnic.Stage.NONE || mari.position().distanceToSqr(from) > COME_ALONG * COME_ALONG) {
            return false;
        }
        mari.getNavigation().stop();
        // Where she is kept going (not unloaded with OMORI gone) until the place it went to is there: a few ticks, the
        // screen still black.
        fromLevel.getChunkSource().addRegionTicket(COMING_ALONG, mari.chunkPosition(), 2, mari.getId());
        comeAlongThere(player, mari, COME_ALONG_TRIES);
        return true;
    }

    private static final int COME_ALONG_TRIES = 20;
    private static final net.minecraft.server.level.TicketType<Integer> COMING_ALONG =
            net.minecraft.server.level.TicketType.create("omori_mari_coming_along", Integer::compareTo, 2 * COME_ALONG_TRIES + 20);

    private static void comeAlongThere(ServerPlayer player, MariEntity mari, int tries) {
        later(player.server, 2, () -> {
            if (!mari.isAlive() || mari.level() != player.level() || !player.getUUID().equals(mari.owner()) || player.hasDisconnected()) {
                return;
            }
            Vec3 behind = player.position().subtract(Vec3.directionFromRotation(0, player.getYRot()).scale(1.5));
            if (!player.serverLevel().isPositionEntityTicking(net.minecraft.core.BlockPos.containing(behind))) {
                if (tries > 0) comeAlongThere(player, mari, tries - 1);
                return;
            }
            Vec3 at = safeSpot(player.serverLevel(), behind);
            float yaw = yawTo(at, player.position());
            mari.getNavigation().stop();
            mari.moveTo(at.x, at.y, at.z, yaw, 0);
            mari.setYHeadRot(yaw);
            mari.setYBodyRot(yaw);
            mari.resetFallDistance();
        });
    }

    /** Fallen out of the world (or off a map): gone with her glitch, and there again, where she should be. */
    static void rescue(MariEntity mari) {
        if (!(mari.level() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        Data data = data(server);
        boolean ours = mari.getUUID().equals(data.mariId);
        UUID tied = mari.tiedTo(), owner = mari.owner(), waiting = mari.waitingFor();
        boolean toast = mari.isToast();
        float health = mari.getHealth();
        mari.forget();
        if (!ours) {
            return;
        }
        placeOf(server, tied, (to, at) -> {
            MariEntity back = spawn(to, at, mari.getYRot());
            if (back != null) {
                back.setOwner(owner);
                if (owner == null) back.setWaitingFor(waiting);
                back.setToast(toast);
                back.setHealth(Math.max(1, health));
                glitch(to, at, back);
            }
        });
    }

    /**
     * Following OMORI but left behind where nothing ticks (OMORI teleported far, its old place unloaded): there again,
     * next to it (up KITE KID's island before it has beaten him, at its ladder's foot), with her glitch. (Her copy left
     * behind won't come back: she is a new one now.)
     */
    private static void catchUpUnloaded(MinecraftServer server) {
        Data data = data(server);
        if (data.away || data.waiting || data.tiedTo == null || data.mariId == null || !LATER.isEmpty()) {
            return;
        }
        ServerPlayer omori = server.getPlayerList().getPlayer(data.tiedTo);
        if (omori == null || omori.isSpectator() || Stranger.inHouse(omori) || lost(omori.serverLevel(), omori.position())) {
            return;
        }
        MariEntity old = loaded(server);
        if (noMari(omori.level().dimension())) {
            // Left behind (not to be found as it went there, onChangedDimension): she does not catch up into it, she is
            // back at the picnic, waiting for it.
            if (old == null || old.deleting() < 0) {
                leftForThePicnic(omori, old);
            }
            return;
        }
        if (old != null) {
            if (old.deleting() >= 0) {
                // (Being deleted: she goes herself.)
                return;
            }
            // Loaded but standing still (nothing ticks there), far from OMORI: left behind too.
            boolean ticking = ((ServerLevel) old.level()).isPositionEntityTicking(old.blockPosition());
            if (ticking || old.level() == omori.level() && old.distanceToSqr(omori) < 32 * 32) {
                return;
            }
        }
        Vec3 wait = LadderStory.islandWaitingSpot(omori);
        if (wait != null && (old == null ? !omori.serverLevel().isPositionEntityTicking(net.minecraft.core.BlockPos.containing(wait))
                : old.level() == omori.level() && old.position().distanceToSqr(wait) < 4 * 4)) {
            // (At the ladder's foot already; or nothing awake down there, where she may be: looked for again once there is.)
            return;
        }
        if (old != null) {
            old.forget();
        }
        Vec3 at = wait != null ? wait : safeSpot(omori.serverLevel(), omori.position());
        MariEntity mari = spawn(omori.serverLevel(), at, yawTo(at, omori.position()));
        if (mari != null) {
            mari.setOwner(omori.getUUID());
            if (data.toast) {
                mari.setToast(true);
                mari.setHealth(1);
            }
            glitch(omori.serverLevel(), at, mari);
        }
    }

    /** Killed or discarded: a second later, there again, TOAST, with her glitch (still whose she was). */
    static void backAsToast(MariEntity mari) {
        if (!(mari.level() instanceof ServerLevel level)) {
            return;
        }
        Data data = data(level.getServer());
        if (!mari.getUUID().equals(data.mariId)) {
            return;
        }
        Vec3 where = mari.position();
        UUID owner = mari.tiedTo();
        float yaw = mari.getYRot();
        later(level.getServer(), 20, () -> {
            // (Killed out of the world: back where she should be, not where she fell.)
            ServerLevel[] in = {level};
            Vec3[] spot = {where};
            if (lost(level, where)) {
                placeOf(level.getServer(), owner, (to, at) -> {
                    in[0] = to;
                    spot[0] = at;
                });
            }
            Vec3 at = spot[0];
            MariEntity back = spawn(in[0], at, yaw);
            if (back != null) {
                back.setOwner(owner);
                back.setToast(true);
                back.setHealth(1);
                glitch(level, at, back);
            }
        });
    }

    /**
     * Waiting for OMORI more than 50 blocks away while it comes up to a picnic: she is there, with her glitch (and says
     * sorry for not waiting when talked to). Not KITE KID's island's before it has beaten him.
     */
    private static void comeToPicnic(ServerPlayer player) {
        Data data = data(player.server);
        if (!data.waiting || data.away || !player.getUUID().equals(data.tiedTo) || !Headspace.isIn(player.level())) {
            return;
        }
        Vec3 near = null;
        for (int[] p : Headspace.PICNICS) {
            // (Not PYREFLY FOREST's: it would delete her, MariPyrefly.)
            if (!Headspace.picnicOpen(player, p[0]) || ForestSegments.of(p[0]) == ForestSegments.Segment.PYREFLY) {
                continue;
            }
            HsWorld.Placement at = HsWorld.placement(p[0]);
            HsMap map = Headspace.map(p[0]);
            Vec3 sparkle = new Vec3(at.blockX(p[3]) + 1.5, at.y() + 1 + 2 * map.level(p[3], p[4]), at.blockZ(p[4]) + 1.5);
            if (sparkle.distanceToSqr(player.position()) < 6 * 6) {
                near = sparkle;
            }
        }
        if (near == null) {
            return;
        }
        // More than 50 blocks from OMORI (where she is if she is loaded, else where she was last).
        MariEntity old = loaded(player.server);
        boolean far = old != null ? old.level() != player.level() || old.distanceToSqr(player) > 50 * 50
                : data.lastLevel == null || data.lastLevel != player.level().dimension() || data.lastPos.distanceToSqr(player.position()) > 50 * 50;
        if (!far) {
            return;
        }
        if (old != null) {
            glitch((ServerLevel) old.level(), old.position());
            old.forget();
        }
        Vec3 to = safeSpot(player.serverLevel(), near.add(1.2, 0, 0));
        MariEntity mari = spawn(player.serverLevel(), to, yawTo(to, player.position()));
        if (mari != null) {
            mari.setWaitingFor(player.getUUID());
            glitch(player.serverLevel(), to, mari);
            data.sorry = true;
            data.setDirty();
        }
    }

    /** Her OMORI leaves the game: she goes with her glitch, until it is back. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        TOLD.remove(player.getUUID());
        COMING_BACK.remove(player.getUUID());
        Data data = data(player.server);
        if (!player.getUUID().equals(data.tiedTo) || data.away) {
            return;
        }
        MariEntity mari = loaded(player.server);
        data.awayToast = mari != null && mari.isToast();
        if (mari != null) {
            // (Being deleted by PYREFLY FOREST: deleted, back once OMORI is out of it. Held for her last words, never
            // said: said the next time.)
            if (mari.deleting() >= 0) {
                data.deleted = true;
            } else if (mari.held()) {
                data.deletionSeen = false;
            }
            glitch((ServerLevel) mari.level(), mari.position());
            mari.forget();
        }
        data.away = true;
        data.mariId = null;
        data.setDirty();
    }

    /** Each OMORI back in the game: its own coming back of "Mari?" (a newer one replaces it). */
    private static final Map<UUID, Object> COMING_BACK = new HashMap<>();

    /**
     * Her OMORI back: 5 s later she is next to it, with her glitch, and says hello. Not while it is in WHITE SPACE (she
     * never goes there): only 5 s after it is out of it.
     */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Data data = data(player.server);
        if (!data.away || !player.getUUID().equals(data.tiedTo)) {
            return;
        }
        Object token = new Object();
        COMING_BACK.put(player.getUUID(), token);
        comeBackWhenOut(player.server, player.getUUID(), token);
    }

    /** Deleted by PYREFLY FOREST (MariPyrefly): she comes back to that OMORI once it is out of it and away. */
    static void awaitReturn(MinecraftServer server, UUID id) {
        Object token = new Object();
        COMING_BACK.put(id, token);
        comeBackWhenOut(server, id, token);
    }

    /** Whether she can't come back to that OMORI where it is now: WHITE SPACE and the like; PYREFLY FOREST, deleted by it. */
    private static boolean notYet(Data data, ServerPlayer back) {
        return noMari(back.level().dimension()) || data.deleted && MariPyrefly.near(back);
    }

    /**
     * Once its OMORI is out of WHITE SPACE (checked every second), she comes back 5 s later. Deleted by PYREFLY FOREST,
     * once it is out of PYREFLY FOREST and away from its way in.
     */
    private static void comeBackWhenOut(MinecraftServer server, UUID id, Object token) {
        ServerPlayer back = server.getPlayerList().getPlayer(id);
        Data data = data(server);
        if (back == null || COMING_BACK.get(id) != token || !data.away) {
            return;
        }
        if (notYet(data, back)) {
            later(server, 20, () -> comeBackWhenOut(server, id, token));
            return;
        }
        later(server, 100, () -> comeBack(server, id, token));
    }

    private static void comeBack(MinecraftServer server, UUID id, Object token) {
        Data data = data(server);
        ServerPlayer back = server.getPlayerList().getPlayer(id);
        if (back == null || COMING_BACK.get(id) != token || !data.away) {
            return;
        }
        if (notYet(data, back)) {
            // Back in WHITE SPACE (or PYREFLY FOREST) meanwhile: once it is out again.
            comeBackWhenOut(server, id, token);
            return;
        }
        COMING_BACK.remove(id);
        boolean deleted = data.deleted;
        Vec3 look = back.getLookAngle();
        // (Up KITE KID's island, before it has beaten him: back at its ladder's foot.)
        Vec3 wait = LadderStory.islandWaitingSpot(back);
        Vec3 at = wait != null ? wait : safeSpot(back.serverLevel(), back.position().add(look.x * 2, 0, look.z * 2));
        MariEntity mari = spawn(back.serverLevel(), at, yawTo(at, back.position()));
        if (mari != null) {
            data.deleted = false;
            data.setDirty();
            mari.setOwner(id);
            if (data.awayToast) {
                mari.setToast(true);
                mari.setHealth(1);
            }
            glitch(back.serverLevel(), at, mari);
            // As when she first appeared (MariCinematic): "Mari joined the game", to her OMORI.
            back.sendSystemMessage(Component.translatable("multiplayer.player.joined", "Mari").withStyle(net.minecraft.ChatFormatting.YELLOW));
            // (TOAST says nothing. Back from PYREFLY FOREST's deletion: the first time, what just happened?; then nothing.)
            if (mari.isToast()) {
                return;
            }
            if (!deleted) {
                OmoriMessages.show(back, Component.literal("MARI?"), Component.translatable(KEY + "welcome." + back.getRandom().nextInt(3)));
            } else if (!data.backSaid) {
                data.backSaid = true;
                data.setDirty();
                OmoriMessages.show(back, Component.literal("MARI?"), Component.translatable(KEY + "what_happened"));
            }
        }
    }

    // ---------------------------------------------------------------- OMORI hitting her

    private static final Map<UUID, Long> SNAPPED = new HashMap<>();
    private static final int ANGRY_LINES = 4;

    /** An OMORI swinging at her: nothing happens (no slash, no hit); she snaps at it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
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

    /** An OMORI hit by someone (not itself): "Mari?" waiting for it, if she sees it, comes along (MariFade#seenHit). */
    @SubscribeEvent
    public static void onOmoriHit(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && JuiceUtil.isOmori(player)
                && event.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker && attacker != player) {
            MariFade.seenHit(player);
        }
    }

    /** Her OMORI stabs itself (STAB): with her glitch she is back at her picnic at once, without a word, waiting for it. */
    public static void backToPicnic(ServerPlayer player) {
        ServerLevel forest = player.server.getLevel(Headspace.LEVEL);
        for (MariEntity mari : player.serverLevel().getEntities(ModEntities.MARI.get(), m -> player.getUUID().equals(m.owner()) && m.deleting() < 0)) {
            mari.letGo();
            glitch((ServerLevel) mari.level(), mari.position(), mari);
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            if (forest != null) {
                send(mari, forest, picnic());
            }
        }
    }

    // ---------------------------------------------------------------- along with OMORI

    /**
     * OMORI goes to another dimension: she goes along (TOAST too), beside it, except where she never goes (see
     * {@link #noMari}): then she goes back to the picnic, waiting for it; only as it goes into WHITE SPACE does she say she
     * will wait there (TOAST says nothing).
     */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel from = player.server.getLevel(event.getFrom());
        if (from == null) {
            return;
        }
        for (MariEntity mari : from.getEntities(ModEntities.MARI.get(), m -> player.getUUID().equals(m.owner()) && m.deleting() < 0)) {
            mari.letGo();
            if (noMari(event.getTo())) {
                if (!mari.isToast() && event.getTo() == com.omori.omorimod.whitespace.WhiteSpace.LEVEL) {
                    OmoriMessages.show(player, Component.literal("MARI?"), Component.translatable(KEY + "waits"));
                }
                waitAtThePicnic(player, mari);
            } else {
                // Beside OMORI (a little behind it), not where it stands: its camera would be in her head.
                Vec3 look = player.getLookAngle();
                send(mari, player.serverLevel(), safeSpot(player.serverLevel(), player.position().add(-look.x * 1.5, 0, -look.z * 1.5)));
            }
        }
    }

    /**
     * "Mari?" at her picnic, there for that OMORI, whatever had become of her (left anywhere, away, TOAST, deleted): well
     * again and waiting for it there, as whenever it is where she does not go. Without a word or a glitch: it sees nothing
     * but white meanwhile (headspace/ByYourSide). Null if she can't be made.
     */
    @Nullable
    static MariEntity atPicnicFor(ServerPlayer player, ServerLevel forest) {
        COMING_BACK.remove(player.getUUID());
        MariEntity mari = loaded(player.server);
        if (mari != null && mari.deleting() >= 0) {
            mari.forget();
            mari = null;
        }
        if (mari == null) {
            // (One of her kept where nothing is loaded is not the world's any more from now on: onJoin, stray.)
            mari = spawn(forest, picnic(), 0);
            if (mari == null) {
                return null;
            }
        }
        MariPicnic.cancel(mari);
        mari.letGo();
        // (At her lemonade stand, left without one: MariShop.)
        mari.setNoAi(false);
        mari.setInvisible(false);
        mari.setVanished(false);
        if (mari.isToast()) {
            mari.revive();
        }
        mari.setOwner(null);
        mari.setWaitingFor(player.getUUID());
        Data data = data(player.server);
        boolean appeared = data.appeared;
        data.appeared = true;
        data.away = data.awayToast = data.toast = data.deleted = data.sorry = false;
        // (Not to be found yet where nothing was loaded: known to be there all the same, comeToPicnic.)
        data.lastLevel = forest.dimension();
        data.lastPos = picnic();
        data.setDirty();
        if (!appeared) {
            ForestStory.sync(player.server);
        }
        return mari;
    }

    /** Her OMORI where she never goes, and she left behind (perhaps where nothing is loaded): a new one of her at the picnic. */
    private static void leftForThePicnic(ServerPlayer player, @Nullable MariEntity old) {
        ServerLevel forest = player.server.getLevel(Headspace.LEVEL);
        if (forest == null) {
            return;
        }
        if (old != null) {
            old.letGo();
            waitAtThePicnic(player, old);
            return;
        }
        boolean toast = data(player.server).toast;
        MariEntity mari = spawn(forest, picnic(), 0);
        if (mari != null) {
            mari.setWaitingFor(player.getUUID());
            if (toast) {
                mari.setToast(true);
                mari.setHealth(1);
            }
        }
    }

    /** Left where she never goes: back to the picnic, waiting for that OMORI. */
    private static void waitAtThePicnic(ServerPlayer player, MariEntity mari) {
        mari.setOwner(null);
        mari.setWaitingFor(player.getUUID());
        ServerLevel forest = player.server.getLevel(Headspace.LEVEL);
        if (forest != null) {
            send(mari, forest, picnic());
        }
    }

    /**
     * BASIL's house: she does not go in after OMORI. As it goes into WHITE SPACE, back to the picnic to wait for it, but
     * without a word (the user, 2026-12-26). Whether it is in there.
     */
    private static boolean leftOutsideTheHouse(ServerPlayer player) {
        if (player.isSpectator() || !Stranger.inHouse(player)) {
            return false;
        }
        MariEntity mari = loaded(player.server);
        if (mari != null && player.getUUID().equals(mari.owner()) && mari.deleting() < 0) {
            mari.letGo();
            waitAtThePicnic(player, mari);
        }
        return true;
    }

    /**
     * Where "Mari?" never goes along: WHITE SPACE, BLACK SPACE (its room and its sequences), RED SPACE, the fears' arenas,
     * THE ABYSS (OMORI down one of the DEEP WELL's holes: without a word she is back at the picnic, waiting; nor does she
     * come back to an OMORI that joins the game down there, till it is out).
     * (Into the DEEP WELL she does: she jumps into the sea after OMORI and swims after it down there, MariEntity.)
     */
    private static boolean noMari(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> level) {
        return level == com.omori.omorimod.whitespace.WhiteSpace.LEVEL || level == com.omori.omorimod.blackspace.BlackSpace.LEVEL
                || level == com.omori.omorimod.blackspace.BlackSpace.SEQUENCES || level == com.omori.omorimod.redspace.RedSpace.LEVEL
                || level == com.omori.omorimod.fear.FearArena.LEVEL || level == com.omori.omorimod.abyss.TheAbyss.LEVEL
                || level == com.omori.omorimod.stalker.SomethingChase.LEVEL;
    }

    private static void send(MariEntity mari, ServerLevel to, Vec3 at) {
        if (mari.level() == to) {
            mari.moveTo(at.x, at.y, at.z, mari.getYRot(), 0);
            mari.getNavigation().stop();
            return;
        }
        mari.changeDimension(new DimensionTransition(to, at, Vec3.ZERO, mari.getYRot(), 0, DimensionTransition.DO_NOTHING));
    }
}
