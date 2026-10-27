package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyEntity;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.network.FoggyPierPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * The FOGGY BRIDGE's pier (map 326, OMORI's VAST FOREST PIER) with "Mari?". OMORI comes through its door of smoke with
 * her following: once the door is out of its sight, the door and the walkway to it are gone, as if there had never been
 * one (the sea there, moving). Walking about the pier's maze, round and round, she says something now and then (her lines
 * in turn, beats "pier.0" to "pier.5"; OMORI can't move while she does): worried about their friends; then KEL's HECTOR,
 * out of her pocket for OMORI (into its IMPORTANT things); last, she can see something: the way back is there again, and
 * the walkway on north to the pier's end (never there before), towards the platform past it. At its end the dark figure
 * on the platform (OMORI's $basil_shadow, map 326's event 5) turns, looks at OMORI and fades away; KEY R is behind OMORI.
 * <p>
 * Each player's own (the world's record of them, synced to its client: FoggyPierPayload): the walkways missing for one are
 * there for another (their blocks' collision is per player, HsBlock PIER; the client draws its own: client/FoggyPierClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class FoggyPier {

    public static final int MAP = 326;

    /** The pier's walkways that come and go (tiles: one column, rows y0 to y1). */
    public enum Piece {
        /** On north from the maze towards the platform past it, to the pier's end. */
        REACH(17, 16, 18),
        /** South to the door of smoke, the way back to the EAST FOREST BRIDGE (its door at its end). */
        WAY(17, 36, 39);

        public final int x, y0, y1;
        @Nullable
        private int[][] patch;

        Piece(int x, int y0, int y1) {
            this.x = x;
            this.y0 = y0;
            this.y1 = y1;
        }

        public boolean has(int tx, int ty) {
            return tx == x && ty >= y0 && ty <= y1;
        }

        /** The piece at a tile, or null. */
        @Nullable
        public static Piece at(int tx, int ty) {
            for (Piece p : values()) {
                if (p.has(tx, ty)) return p;
            }
            return null;
        }

        /**
         * The ground drawn without it: tiles of the map's ground copied over its own and round it (from x, y to x, y): the
         * sea where it was (the forest's water, moving), the walkway it went off from going straight on.
         */
        public int[][] patch() {
            if (patch == null) {
                patch = copies();
            }
            return patch;
        }

        private int[][] copies() {
            java.util.List<int[]> copies = new java.util.ArrayList<>();
            // (The way back's first row has the maze's walkway's edge in it: as the walkway's next to it.)
            int sea = this == REACH ? 16 : 37;
            for (int y = this == REACH ? y0 : y0 + 1; y <= y1; y++) {
                for (int dx = -1; dx <= 1; dx++) copies.add(new int[]{13, sea, x + dx, y});
            }
            for (int dx = -1; dx <= 1; dx++) {
                if (this == REACH) {
                    copies.add(new int[]{15, 19, x + dx, 19});
                } else {
                    copies.add(new int[]{15, 36, x + dx, 36});
                    copies.add(new int[]{15, 35, x + dx, 35});
                }
            }
            return copies.toArray(int[][]::new);
        }
    }

    /** How far a player has come. */
    public enum Stage {
        /** Nothing yet (the walkway north isn't there). */
        NONE,
        /** Come through the door with "Mari?": the door still there until OMORI loses sight of it. */
        ARRIVED,
        /** The way back gone: walking with her, her lines. */
        LOST,
        /** Both walkways there; the dark figure on the platform. */
        FOUND,
        /** The figure gone, KEY R given. */
        DONE;

        public boolean hides(Piece piece) {
            return piece == Piece.REACH ? ordinal() < FOUND.ordinal() : this == LOST;
        }
    }

    /** Her lines in turn (beats "pier.0" to "pier.5"); the one that gives HECTOR, the last (the walkways back). */
    public static final int LINES = 6, HECTOR_LINE = 4;
    /** How far OMORI walks (blocks) after the way back is gone before her first line, and between the others. */
    public static final double FIRST_WALK = 12, WALK = 26;
    /** The dark figure: its tile (OMORI's event 5), and how near (tiles each way) OMORI comes for it (its Activation Square). */
    public static final int FIGURE_X = 17, FIGURE_Y = 11, FIGURE_NEAR = 5;
    /** "Mari?" gone from the pier this long (ticks) while the way back is gone: it is there again (nobody stays shut in). */
    private static final int MARI_GONE_TICKS = 200;
    /** KEY R, where it lies behind OMORI (blocks). */
    private static final double KEY_BEHIND = 1.2;
    public static final char KEY = 'R';

    /** Each player's walk since her last line (blocks), where it was the last tick, how long she has been gone (ticks). */
    private static final Map<UUID, Double> WALKED = new HashMap<>();
    private static final Map<UUID, Vec3> LAST = new HashMap<>();
    private static final Map<UUID, Integer> MARI_GONE = new HashMap<>();

    /** Set by the client (client/FoggyPierClient): how far an entity's player has come, as the client knows it. */
    public static Function<Entity, Stage> clientStage = entity -> Stage.NONE;

    private FoggyPier() {
    }

    // ---------------------------------------------------------------- the world's record

    private record Progress(Stage stage, int said) {
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_foggy_pier");
    }

    private static Progress progress(MinecraftServer server, UUID player) {
        return data(server).players.getOrDefault(player, new Progress(Stage.NONE, 0));
    }

    public static Stage stage(ServerPlayer player) {
        return progress(player.server, player.getUUID()).stage();
    }

    /** How many of her lines a player has heard. */
    public static int said(ServerPlayer player) {
        return progress(player.server, player.getUUID()).said();
    }

    private static void put(ServerPlayer player, Stage stage, int said) {
        Data d = data(player.server);
        d.players.put(player.getUUID(), new Progress(stage, said));
        d.setDirty();
        sync(player);
    }

    /** Puts a player at a stage (/mari pier, tests): before it, her lines all to come; after, all heard. */
    public static void set(ServerPlayer player, Stage stage) {
        put(player, stage, stage.ordinal() >= Stage.FOUND.ordinal() ? LINES : 0);
        WALKED.remove(player.getUUID());
        MARI_GONE.remove(player.getUUID());
    }

    static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new FoggyPierPayload(stage(player).ordinal()));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        WALKED.remove(id);
        LAST.remove(id);
        MARI_GONE.remove(id);
    }

    // ---------------------------------------------------------------- the walkways

    /** How far an entity's player has come (a player's own; "Mari?"'s, her OMORI's (followed or waited for); else nothing yet). */
    private static Stage stageOf(@Nullable Entity entity) {
        if (entity == null) {
            return Stage.NONE;
        }
        if (entity.level().isClientSide()) {
            return clientStage.apply(entity);
        }
        UUID player = entity instanceof Player ? entity.getUUID() : entity instanceof MariEntity mari ? mari.tiedTo() : null;
        return player == null || entity.getServer() == null ? Stage.NONE : progress(entity.getServer(), player).stage();
    }

    /** Laid out with the pier (Headspace.ensureMap): over the walkways that come and go, blocks whose walls are per player. */
    static void place(Map<BlockPos, BlockState> blocks, HsWorld.Placement at, HsMap map) {
        for (Piece piece : Piece.values()) {
            for (int ty = piece.y0; ty <= piece.y1; ty++) {
                for (int dx = 0; dx < 2; dx++) {
                    for (int dz = 0; dz < 2; dz++) {
                        for (int y = 1; y <= Headspace.WALL_HEIGHT; y++) {
                            blocks.put(new BlockPos(at.blockX(piece.x) + dx, 2 * map.level(piece.x, ty) + y, at.blockZ(ty) + dz),
                                    HeadspaceBlocks.PIER.get().defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    /** A walkway's block, for whoever walks into it: a wall where the walkway isn't there for them (HsBlock PIER). */
    static VoxelShape wall(CollisionContext context, BlockPos pos) {
        Entity entity = context instanceof EntityCollisionContext e ? e.getEntity() : null;
        HsWorld.Placement at = HsWorld.placement(MAP);
        Piece piece = Piece.at(Math.floorDiv(pos.getX() - at.blockX(0), 2), Math.floorDiv(pos.getZ() - at.blockZ(0), 2));
        return piece != null && stageOf(entity).hides(piece) ? Shapes.block() : Shapes.empty();
    }

    // ---------------------------------------------------------------- the story

    /**
     * OMORI through the bridge's door of smoke onto the pier, "Mari?" coming along (Headspace.take): the first time, the
     * door is to go once OMORI loses sight of it (the client tells: {@link #unseen}).
     */
    static void arrived(ServerPlayer player) {
        if (stage(player) == Stage.NONE) {
            put(player, Stage.ARRIVED, 0);
        }
    }

    /** "Mari?" on the pier with that player's OMORI (loaded, there, not TOAST), or null. */
    @Nullable
    private static MariEntity mariHere(ServerPlayer player) {
        MariEntity mari = MariStory.find(player.server);
        return mari != null && mari.level() == player.level() && !mari.isToast() && !mari.vanished() && player.getUUID().equals(mari.owner())
                && Headspace.mapAt(mari.getX(), mari.getY(), mari.getZ()) == MAP ? mari : null;
    }

    /** Whether an entity stands on (or over) a piece's tiles. */
    private static boolean on(Entity entity, Piece piece) {
        float tx = Headspace.tileX(MAP, entity.getX()), ty = Headspace.tileY(MAP, entity.getZ());
        float half = entity.getBbWidth() / 4 + 0.1F;
        return tx + half > piece.x && tx - half < piece.x + 1 && ty + half > piece.y0 && ty - half < piece.y1 + 1;
    }

    /**
     * The client: the door of smoke and its walkway out of OMORI's sight now. Gone, if OMORI came with "Mari?" and neither
     * stands on it: the way back isn't there any more (for them).
     */
    public static void unseen(ServerPlayer player) {
        if (stage(player) != Stage.ARRIVED || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MAP || on(player, Piece.WAY)) {
            return;
        }
        MariEntity mari = mariHere(player);
        if (mari == null || on(mari, Piece.WAY) || mari.distanceTo(player) > 16) {
            return;
        }
        put(player, Stage.LOST, 0);
        WALKED.put(player.getUUID(), 0D);
        LAST.put(player.getUUID(), player.position());
    }

    /** Each tick of a player in the Vast Forest (Headspace): her lines as OMORI walks, the figure at the pier's end. */
    static void tick(ServerPlayer player, int id, float x, float y) {
        if (id != MAP || player.isSpectator()) {
            return;
        }
        UUID uuid = player.getUUID();
        Progress p = progress(player.server, uuid);
        if (p.stage() == Stage.LOST) {
            Vec3 now = player.position(), last = LAST.put(uuid, now);
            MariEntity mari = mariHere(player);
            if (mari == null) {
                // Gone (or TOAST) with the way back gone: it is there again, all from the start some other time.
                if (MARI_GONE.merge(uuid, 1, Integer::sum) > MARI_GONE_TICKS) {
                    set(player, Stage.NONE);
                }
                return;
            }
            MARI_GONE.remove(uuid);
            if (ForestStory.busy(player) || last == null || mari.distanceTo(player) > 16) {
                return;
            }
            // (Walked: its steps on the pier, not a jump elsewhere.)
            double step = Math.min(1, Math.hypot(now.x - last.x, now.z - last.z));
            double walked = WALKED.merge(uuid, step, Double::sum);
            if (walked >= (p.said() == 0 ? FIRST_WALK : WALK) && p.said() < LINES) {
                WALKED.put(uuid, 0D);
                line(player, p.said());
            }
        } else if (p.stage() == Stage.FOUND && !ForestStory.busy(player) && Mth.floor(x) == FIGURE_X
                && Mth.floor(y) <= FIGURE_Y + FIGURE_NEAR && Piece.REACH.has(Mth.floor(x), Mth.floor(y))) {
            // At the pier's end: the dark figure on the platform.
            ForestStory.beat(player, "pier_figure");
        }
    }

    /** Her line n (its beat): HECTOR given with his; with the last, the walkways there again. */
    private static void line(ServerPlayer player, int n) {
        if (n == HECTOR_LINE && PocketUtil.get(player).count(PocketItem.HECTOR) <= 0) {
            PocketUtil.add(player, PocketItem.HECTOR, 1);
        }
        if (n == LINES - 1) {
            put(player, Stage.FOUND, progress(player.server, player.getUUID()).said());
        }
        ForestStory.beat(player, "pier." + n);
    }

    /** A beat of the pier's over (ForestStory.finished): whether it was one. */
    static boolean finished(ServerPlayer player, String beat) {
        if (beat.startsWith("pier.")) {
            int n = Integer.parseInt(beat.substring("pier.".length()));
            Progress p = progress(player.server, player.getUUID());
            put(player, p.stage(), Math.max(p.said(), n + 1));
            return true;
        }
        if (beat.equals("pier_figure")) {
            put(player, Stage.DONE, LINES);
            keyBehind(player);
            return true;
        }
        return false;
    }

    /** KEY R lying just behind OMORI (if it hasn't one), something stirring there as it comes. */
    private static void keyBehind(ServerPlayer player) {
        if (Hangman.get(player).has(KEY)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        KeyEntity key = ModEntities.KEY.get().create(level);
        if (key == null) {
            return;
        }
        Vec3 back = Vec3.directionFromRotation(0, player.getYRot()).scale(-KEY_BEHIND);
        key.setLetter(KEY);
        key.moveTo(player.getX() + back.x, player.getY(), player.getZ() + back.z, player.getYRot(), 0);
        level.addFreshEntity(key);
        level.playSound(null, key.getX(), key.getY() + 0.5, key.getZ(), ModSounds.MIRROR_GHOST.get(), SoundSource.NEUTRAL, 0.8F, 1.2F);
    }

    /** Away from the pier with the way back gone (or about to go): from the start some other time. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) {
            return;
        }
        Stage stage = stage(player);
        if ((stage == Stage.ARRIVED || stage == Stage.LOST)
                && (!Headspace.isIn(player.level()) || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MAP)) {
            set(player, Stage.NONE);
        }
    }

    /** The world's: each player's stage and how many of her lines it heard. */
    static final class Data extends SavedData {
        final Map<UUID, Progress> players = new HashMap<>();

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            for (Tag t : tag.getList("Players", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) t;
                Stage[] all = Stage.values();
                d.players.put(c.getUUID("Id"), new Progress(all[Mth.clamp(c.getInt("Stage"), 0, all.length - 1)], c.getInt("Said")));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            players.forEach((id, p) -> {
                CompoundTag c = new CompoundTag();
                c.putUUID("Id", id);
                c.putInt("Stage", p.stage().ordinal());
                c.putInt("Said", p.said());
                list.add(c);
            });
            tag.put("Players", list);
            return tag;
        }
    }
}
