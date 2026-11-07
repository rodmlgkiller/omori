package com.omori.omorimod.headspace;

import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.UUID;

/**
 * PYREFLY FOREST deletes "Mari?". Past its web (map 152's way on north, and every map of it after: ForestSegments'
 * PYREFLY, the LOST FOREST too) she is taken out of the world by a glitch stronger than any of hers
 * (client/glitch/MariDeletion: torn, her colours apart, her pixels growing and falling away, then she goes out like an
 * old screen): "Mari left the game". She is back only once her OMORI is out of PYREFLY FOREST and away from its way in
 * (MariStory.comeBack: "Mari joined the game"; the first time, "What just happened?").
 * <p>
 * The first time it happens with OMORI there, its camera turns to her and she says "OMORI, I don't fe-", cut off by it
 * (beat "mari_deleted:&lt;her id&gt;", client/WhiteSpaceSceneScreen); after that it just happens, each time OMORI goes in
 * with her.
 */
public final class MariPyrefly {

    /** How long her deletion takes (ticks), from its start to her gone. */
    public static final int EFFECT_TICKS = 60;
    /** When (of those) she goes out like an old screen (its sound). */
    private static final int COLLAPSE_TICK = 43;
    /** Her last words' beat: this, then her entity's id (the client turns the camera to her). */
    public static final String BEAT = "mari_deleted:";
    /** How near OMORI she must be, following it, to go in with it (and be deleted with it there). */
    private static final double NEAR = 48;
    /** How far OMORI must be from PYREFLY FOREST's way in (map 152, blocks) before she comes back. */
    static final double AWAY = 12;
    /** Her last words' scene holds her still at most this long (ticks), then lets her go. */
    private static final int HOLD_MOST = 30 * 20;
    /** How near (blocks) the players who see her deleted are: their screens erroring, their cameras shaking. */
    private static final double SEEN = 32;

    private MariPyrefly() {
    }

    // ---------------------------------------------------------------- where

    /** Map 152's tiles past its web (its way on, north to 153): found once, from the tile just past the web. */
    @Nullable
    private static boolean[] pastWeb;

    /** Whether (x, y), tiles of map {@code id}, is in PYREFLY FOREST past its web. */
    public static boolean inside(int id, float x, float y) {
        if (id < 0 || ForestSegments.of(id) != ForestSegments.Segment.PYREFLY) {
            return false;
        }
        if (id != Headspace.WEB_MAP) {
            return true;
        }
        int tx = Mth.floor(x), ty = Mth.floor(y);
        if (ty == Headspace.WEB_Y) {
            // (The web's own row: its blocks across its tiles' south halves; their north halves are past it.)
            return y - ty < 0.5F && Math.abs(tx - Headspace.WEB_X) <= 1;
        }
        HsMap map = Headspace.map(id);
        boolean[] past = pastWeb(map);
        return ty >= 0 && ty < Headspace.WEB_Y && tx >= 0 && tx < map.width && past[ty * map.width + tx];
    }

    /**
     * The way on past the web: its walkable tiles reached from the one just past it, never back over the web's row; and
     * the forest's tiles next to them (walked through, but at their trunks: Headspace.trunksOnly).
     */
    private static boolean[] pastWeb(HsMap map) {
        boolean[] past = pastWeb;
        if (past != null && past.length == map.width * map.height) {
            return past;
        }
        int w = map.width;
        boolean[] reached = new boolean[w * map.height];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        open.add(new int[]{Headspace.WEB_X, Headspace.WEB_Y - 1});
        reached[(Headspace.WEB_Y - 1) * w + Headspace.WEB_X] = true;
        while (!open.isEmpty()) {
            int[] c = open.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = c[0] + d[0], ny = c[1] + d[1];
                if (nx < 0 || ny < 0 || nx >= w || ny >= Headspace.WEB_Y || reached[ny * w + nx]) {
                    continue;
                }
                char cell = map.cell(nx, ny);
                if (cell == '.' || cell == ',') {
                    reached[ny * w + nx] = true;
                    open.add(new int[]{nx, ny});
                }
            }
        }
        past = reached.clone();
        for (int y = 0; y < Headspace.WEB_Y; y++) {
            for (int x = 0; x < w; x++) {
                if (!reached[y * w + x]) {
                    continue;
                }
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx >= 0 && ny >= 0 && nx < w && ny < Headspace.WEB_Y && map.cell(nx, ny) == '#') {
                            past[ny * w + nx] = true;
                        }
                    }
                }
            }
        }
        pastWeb = past;
        return past;
    }

    /** Whether that place (the Vast Forest's) is in PYREFLY FOREST past its web. */
    public static boolean inside(ServerLevel level, Vec3 at) {
        if (level.dimension() != Headspace.LEVEL) {
            return false;
        }
        int id = Headspace.mapAt(at.x, at.y, at.z);
        // (Its tracks' glitched bridge north of map 160 too: on none of its maps.)
        return id >= 0 ? inside(id, Headspace.tileX(id, at.x), Headspace.tileY(id, at.z)) : GlitchBridge.near(at);
    }

    /**
     * Whether OMORI is still in PYREFLY FOREST (any of it, its way in too) or near its way in: "Mari?", deleted by it,
     * doesn't come back yet.
     */
    static boolean near(ServerPlayer player) {
        if (player.level().dimension() != Headspace.LEVEL) {
            return false;
        }
        int id = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
        if (id >= 0 && ForestSegments.of(id) == ForestSegments.Segment.PYREFLY || id < 0 && GlitchBridge.near(player.position())) {
            return true;
        }
        HsWorld.Placement at = HsWorld.placement(Headspace.WEB_MAP);
        HsMap map = Headspace.map(Headspace.WEB_MAP);
        double dx = Math.max(0, Math.max(at.blockX(0) - player.getX(), player.getX() - at.blockX(map.width)));
        double dz = Math.max(0, Math.max(at.blockZ(0) - player.getZ(), player.getZ() - at.blockZ(map.height)));
        return dx * dx + dz * dz < AWAY * AWAY;
    }

    // ---------------------------------------------------------------- when

    /** Each tick of a player in the Vast Forest (MariStory): its "Mari?", following it in past the web, is deleted. */
    static void tick(ServerPlayer player, int id, float x, float y) {
        if (player.isSpectator() || !inside(id, x, y)) {
            return;
        }
        MariEntity mari = MariStory.find(player.server);
        if (mari == null || !player.getUUID().equals(mari.owner()) || mari.level() != player.level()
                || mari.distanceToSqr(player) > NEAR * NEAR || mari.picnic.stage() != MariPicnic.Stage.NONE) {
            return;
        }
        trigger(mari, player);
    }

    /** Each few ticks of hers: there herself (gone ahead, brought there, waiting there from before), deleted. */
    static void tick(MariEntity mari) {
        if (mari.tickCount % 5 != 0 || !(mari.level() instanceof ServerLevel level) || !inside(level, mari.position())) {
            return;
        }
        UUID owner = mari.owner();
        trigger(mari, owner == null ? null : level.getServer().getPlayerList().getPlayer(owner));
    }

    /** Her deletion, as it comes: the first time with her OMORI there (not TOAST), her last words first; else at once. */
    private static void trigger(MariEntity mari, @Nullable ServerPlayer omori) {
        if (mari.deleting() >= 0 || mari.held() || !(mari.level() instanceof ServerLevel level)) {
            return;
        }
        MariStory.Data data = MariStory.data(level.getServer());
        if (omori != null && !data.deletionSeen && !mari.isToast() && JuiceUtil.isOmori(omori) && !omori.isSpectator()
                && omori.level() == mari.level() && omori.distanceToSqr(mari) < NEAR * NEAR) {
            if (ForestStory.busy(omori)) {
                // (Another scene of OMORI's first: she waits.)
                mari.getNavigation().stop();
                return;
            }
            data.deletionSeen = true;
            data.setDirty();
            mari.hold(HOLD_MOST);
            ForestStory.beat(omori, BEAT + mari.getId());
            return;
        }
        start(mari);
    }

    /** The scene says (her line cut off): now. */
    public static void fromScene(ServerPlayer player) {
        String beat = ForestStory.playing(player);
        if (beat != null && beat.startsWith(BEAT)) {
            startIfHeld(player);
        }
    }

    /** Her last words' scene over (ForestStory.finished): if it never got to it, now. Whether it was that scene. */
    static boolean finished(ServerPlayer player, String beat) {
        if (!beat.startsWith(BEAT)) {
            return false;
        }
        startIfHeld(player);
        return true;
    }

    private static void startIfHeld(ServerPlayer player) {
        MariEntity mari = MariStory.find(player.server);
        if (mari != null && mari.held() && mari.deleting() < 0 && player.getUUID().equals(mari.owner())) {
            start(mari);
        }
    }

    // ---------------------------------------------------------------- how

    /**
     * Deleted: still where she is, everyone near hearing it (her glitch, deep, the static, distorted), their screens
     * erroring and their cameras shaking; she goes out like an old screen; then she is gone ({@link #gone}).
     */
    static void start(MariEntity mari) {
        if (!(mari.level() instanceof ServerLevel level) || mari.deleting() >= 0) {
            return;
        }
        MinecraftServer server = level.getServer();
        mari.startDeletion(level.getGameTime());
        Vec3 at = mari.position();
        level.playSound(null, at.x, at.y + 1, at.z, ModSounds.MARI_GLITCH.get(), SoundSource.NEUTRAL, 1.4F, 0.55F);
        level.playSound(null, at.x, at.y + 1, at.z, ModSounds.MARI_DISTORT.get(), SoundSource.NEUTRAL, 1.2F, 0.7F);
        level.playSound(null, at.x, at.y + 1, at.z, ModSounds.MARI_STATIC.get(), SoundSource.NEUTRAL, 1, 0.8F);
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(at) < SEEN * SEEN) {
                ForestStory.fx(p, "mari_deleted");
            }
        }
        UUID id = mari.getUUID(), owner = mari.tiedTo();
        boolean toast = mari.isToast();
        MariStory.later(server, COLLAPSE_TICK, () -> {
            Vec3 now = mari.isRemoved() ? at : mari.position();
            level.playSound(null, now.x, now.y + 1, now.z, ModSounds.MARI_TV_OFF.get(), SoundSource.NEUTRAL, 1.3F, 0.75F);
            level.playSound(null, now.x, now.y + 1, now.z, ModSounds.MARI_GLITCH.get(), SoundSource.NEUTRAL, 1, 1.6F);
        });
        MariStory.later(server, EFFECT_TICKS + 1, () -> gone(level, mari, id, owner, toast, at));
    }

    /**
     * Gone (her entity too, if it hasn't gone itself): away from the world as when her OMORI leaves the game, but
     * deleted: "Mari left the game"; back once it is out of PYREFLY FOREST and away from it.
     */
    private static void gone(ServerLevel level, MariEntity mari, UUID id, @Nullable UUID owner, boolean toast, Vec3 at) {
        MinecraftServer server = level.getServer();
        MariStory.Data data = MariStory.data(server);
        if (!id.equals(data.mariId)) {
            // (Gone another way meanwhile: her OMORI left the game, a reset.)
            if (!mari.isRemoved()) {
                mari.forget();
            }
            return;
        }
        if (!mari.isRemoved()) {
            mari.forget();
        }
        // What is left of her: a few specks of her glitch, falling.
        int[] colours = {0x54E8FF, 0xFF3CC8, 0xFFFFFF};
        for (int c : colours) {
            level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f((c >> 16 & 255) / 255F,
                    (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.2F), at.x, at.y + 0.9, at.z, 10, 0.5, 0.15, 0.5, 0);
        }
        data.awayToast = toast;
        data.away = true;
        data.deleted = true;
        data.mariId = null;
        data.waiting = false;
        data.tiedTo = owner;
        data.setDirty();
        ServerPlayer omori = owner == null ? null : server.getPlayerList().getPlayer(owner);
        if (omori != null) {
            omori.sendSystemMessage(Component.translatable("multiplayer.player.left", "Mari").withStyle(ChatFormatting.YELLOW));
            MariStory.awaitReturn(server, owner);
        }
    }

    // ---------------------------------------------------------------- tests

    /** For tests: whether she is deleted now (away until OMORI is out), and whether her last words were said. */
    public static boolean deletedForTests(MinecraftServer server) {
        return MariStory.data(server).deleted;
    }

    public static boolean lastWordsSaidForTests(MinecraftServer server) {
        return MariStory.data(server).deletionSeen;
    }

    /** For tests: whether "What just happened?" was said. */
    public static boolean backSaidForTests(MinecraftServer server) {
        return MariStory.data(server).backSaid;
    }
}
