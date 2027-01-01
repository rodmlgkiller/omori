package com.omori.omorimod.blackspace;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import com.omori.omorimod.network.BlackSpaceStatePayload;
import com.omori.omorimod.network.DialoguePayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stairs.HandStairs;
import com.omori.omorimod.whitespace.FloorDrawingBlock;
import com.omori.omorimod.whitespace.ReturnPoint;
import com.omori.omorimod.whitespace.Scene;
import com.omori.omorimod.whitespace.WhiteDoorTopBlock;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceBlocks;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlock;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlockEntity;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * OMORI's BLACK SPACE (OmoriSource map 264, BLACKSPACE ENTRANCE): WHITE SPACE's room with its colours turned round
 * (a black floor under a black sky, its things drawn inverted: client/BlackSpaceClient), no LIGHTBULB (its string
 * still hangs there), and round it the black doors of BLACK SPACE. A BLACK KEY lies in the room; with one held a door
 * opens (CE 217) and leads to the next of the sequences (BlackSpaceSequence, maps of the Vast Forest's dimension, black
 * all round), where the door closes behind (CE 218). Each sequence has its BLACK KEY somewhere (CE 230); holding it,
 * the RED HANDS there take OMORI back to the room (CE 219). Each door goes once; the door to SNOWY HILL (where the
 * CHURCH OF SOMETHING is) is there once the BLACK KEY of every sequence before it has been found (the user,
 * 2026-12-26). A sequence left without its key is what the next door leads to. WHITE SPACE's own LAPTOP (its static) is the way back; omori players who have finished the HANGMAN come
 * in through WHITE SPACE's LAPTOP (map 87's event 3, page 6). One tile is {@link #TILE} blocks, as in WHITE SPACE.
 * <p>
 * STRANGER beaten, all of its doors are there again, each to a sequence of its own, and one more to the RECITAL STAGE; the
 * KEY of its hall (stairs/HandStairs) opens them all, and is never used up ({@link #everyDoor}).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class BlackSpace {

    public static final ResourceKey<Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "black_space"));
    /**
     * Where its sequences are laid (as the Vast Forest's maps are in theirs: headspace/Headspace, HsWorld): a dimension
     * of their own, black, where "Mari?" doesn't follow.
     */
    public static final ResourceKey<Level> SEQUENCES =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "black_space_sequences"));

    /** OMORI's spot (map 264, tile 30, 29), facing down; the floor is the layer below y 1. */
    public static final Vec3 SPAWN = new Vec3(0.5, 1, 0.5);
    public static final float SPAWN_YAW = 0;
    public static final int TILE = WhiteSpace.TILE;

    /** OMORI's room in BLACK SPACE, relative to its spot (map 264's events), all facing the spot. */
    public static final Map<WhiteSpaceObject, WhiteSpace.Placement> ROOM = Map.of(
            WhiteSpaceObject.LAPTOP, new WhiteSpace.Placement(tile(-2, 1, -1), Direction.SOUTH),
            WhiteSpaceObject.SKETCHBOOK, new WhiteSpace.Placement(tile(-2, 1, 1), Direction.NORTH),
            WhiteSpaceObject.TISSUE_BOX, new WhiteSpace.Placement(tile(1, 1, 1), Direction.NORTH),
            WhiteSpaceObject.BLACK_KEY, new WhiteSpace.Placement(tile(-1, 1, 0), Direction.SOUTH));
    /** The way back to WHITE SPACE (event 1, page 1): WHITE SPACE's LAPTOP, in its own colours (USED). */
    public static final BlockPos WAY_BACK = tile(1, 1, -1);
    /** The LIGHTBULB's place (event 5): only its string hangs there (FloorDrawingRenderer). */
    public static final BlockPos STRING = new BlockPos(0, 5, -4);
    /** The doors (map 264's "Teleport" events, CE 217), relative to OMORI's spot. */
    private static final int[][] DOOR_TILES = {{7, -18}, {-8, -14}, {9, -8}, {5, -5}, {5, -13}, {-6, -7}, {10, 2}, {-10, -1},
            {6, 9}, {-15, 5}, {-7, 8}, {-13, -9}, {14, -9}, {-14, -16}, {16, -2}, {15, -16}, {-17, -2}, {18, 8}};
    public static final List<BlockPos> DOORS = java.util.Arrays.stream(DOOR_TILES).map(t -> tile(t[0], 1, t[1])).toList();
    /** The door to SNOWY HILL (event 40, where WHITE SPACE's door is), there once every BLACK KEY before it is found. */
    public static final BlockPos SNOWY_HILL = tile(-2, 1, -4);
    public static final int SNOWY_HILL_DOOR = DOOR_TILES.length;
    /**
     * The door to the RECITAL STAGE (the user, 2026-12-31: "al volver al blackspace estaran todas las puertas que llevan a
     * cada 1 de los segmentos, pero habra 1 nueva que llevara al escenario"): as far to OMORI's right as SNOWY HILL's is to
     * its left; there with all the others ({@link #everyDoor}), and never locked.
     */
    public static final BlockPos STAGE = tile(2, 1, -4);
    public static final int STAGE_DOOR = SNOWY_HILL_DOOR + 1;
    /** The last sequence (SNOWY HILL), where every door leads after all the others. */
    public static final int LAST = BlackSpaceSequence.ALL.size() - 1;

    /** A door opens this long after its key is used (CE 217: 20 + 80 frames), and is gone through this long after. */
    private static final int OPENS_AFTER = 30, THROUGH_AFTER = 70;
    /** How near (tiles) a BLACK KEY is picked up, and the RED HANDS take OMORI. */
    private static final float KEY_REACH = 0.9F, HANDS_REACH = 0.8F;
    /** How near (tiles) one bumps into what stands in the way and does something when touched. */
    private static final float TOUCH_REACH = 1.0F;

    /** The client's own player's (BlackSpaceStatePayload). */
    public static volatile BlackSpaceProgress clientProgress = BlackSpaceProgress.NEW;

    /** Who is going through which door, since when (game time); its sequence, -1: the RECITAL STAGE; {@code kept}: nothing used up. */
    private record Entering(BlockPos door, int doorIndex, int sequence, long since, boolean kept) {
    }

    private static final Map<UUID, Entering> ENTERING = new HashMap<>();
    /** Who just came into a sequence: when what is said there at once is said (game time), and which sequence. */
    private static final Map<UUID, long[]> AUTORUN = new HashMap<>();
    /** After the door has closed behind (CE 218: 45 frames, then closing). */
    private static final int AUTORUN_AFTER = 40;
    /** The touched event each player stands on ("map:x,y"). */
    private static final Map<UUID, String> TOUCHED = new HashMap<>();
    /** OMORI's variables counting what events have said to each player (BlackSpaceSequence.Event.counter -> said). */
    private static final Map<UUID, Map<Integer, Integer>> COUNTERS = new HashMap<>();
    /** The events each player has used that changed (their self switch A on: BlackSpaceSequence.Event.key). */
    private static final Map<UUID, Set<String>> SWITCHED = new HashMap<>();
    /** Omori players on their way in from WHITE SPACE's LAPTOP (until their screen says it is time). */
    private static final Set<UUID> COMING = new HashSet<>();
    /** Those asked at that LAPTOP whether to face STRANGER; and those who said YES (until their screen says it is time). */
    private static final Set<UUID> ASKED = new HashSet<>(), FACING = new HashSet<>();
    /** What that question's answer is to (DialoguePayload.Ask.answerTo). */
    private static final String FACE_STRANGER = "laptop:stranger";

    private BlackSpace() {
    }

    private static BlockPos tile(int x, int y, int z) {
        return new BlockPos(x * TILE, y, z * TILE);
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** In one of its sequences. */
    public static boolean inSequences(Level level) {
        return level.dimension() == SEQUENCES;
    }

    /** In its room or one of its sequences. */
    public static boolean anywhere(Level level) {
        return isIn(level) || inSequences(level);
    }

    /** Whether a map of the Vast Forest's dimension is one of BLACK SPACE's sequences. */
    public static boolean isSequence(int map) {
        // (Or one a sequence's ride goes along: RAFT STUMP. Or the RECITAL STAGE, black all round as they are.)
        return BlackSpaceSequence.onMap(map) != null || BlackSpaceSequence.riddenOn(map) != null
                || map == com.omori.omorimod.headspace.Headspace.RECITAL_STAGE;
    }

    // ---------------------------------------------------------------- what each player has

    public static BlackSpaceProgress progress(Player player) {
        return player instanceof ServerPlayer ? player.getData(ModAttachments.BLACK_SPACE_PROGRESS) : clientProgress;
    }

    private static void set(ServerPlayer player, BlackSpaceProgress progress) {
        player.setData(ModAttachments.BLACK_SPACE_PROGRESS, progress);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new BlackSpaceStatePayload(progress(player)));
    }

    /** Starts the player's way through BLACK SPACE over (/blackspace reset). */
    public static void reset(ServerPlayer player) {
        set(player, BlackSpaceProgress.NEW);
        player.setData(ModAttachments.LAPTOP_WAY_SEEN, false);
        ENTERING.remove(player.getUUID());
        COUNTERS.remove(player.getUUID());
        SWITCHED.remove(player.getUUID());
        FOLLOWING.remove(player.getUUID());
        REPEATING.remove(player.getUUID());
        MEWO_YES.remove(player.getUUID());
        BUTLER_TALKS.remove(player.getUUID());
        LATER.remove(player.getUUID());
        SPIDER.remove(player.getUUID());
        RIDING.remove(player.getUUID());
        com.omori.omorimod.friends.FriendsFight.forget(player);
        DroppedKeys.forget(player);
        // (The CHURCH OF SOMETHING and STRANGER's fight again too: the user's "que [...] reset reinicie tambien la zona".)
        com.omori.omorimod.headspace.ChurchStranger.reset(player);
        com.omori.omorimod.stranger.StrangerFight.restartFor(player);
    }

    /** The door at {@code pos} (0 to 17, {@link #SNOWY_HILL_DOOR}, {@link #STAGE_DOOR}), or -1. */
    public static int doorIndex(BlockPos pos) {
        return pos.equals(SNOWY_HILL) ? SNOWY_HILL_DOOR : pos.equals(STAGE) ? STAGE_DOOR : DOORS.indexOf(pos);
    }

    /** Where that door is (the other way round: {@link #doorIndex}). */
    public static BlockPos doorAt(int door) {
        return door == SNOWY_HILL_DOOR ? SNOWY_HILL : door == STAGE_DOOR ? STAGE : DOORS.get(door);
    }

    /**
     * Whether all of the room's doors are there for that player, each to its own sequence (the first to the first...), and
     * the RECITAL STAGE's with them: STRANGER beaten (or the KEY of its hall had some other way).
     */
    public static boolean everyDoor(Player player) {
        HandStairs.State has = HandStairs.has(player);
        return has.beaten() || has.key();
    }

    /** Whether the RED HANDS come for that player in that sequence: they only do for one with a key, its own or that of every door. */
    public static boolean handsCome(Player player, BlackSpaceSequence sequence) {
        return progress(player).keyFound(sequence.index()) || HandStairs.has(player).key();
    }

    /**
     * The room's BLACK KEY is there for a player who never took it; and again for one with none who can't go on (came
     * out of a sequence without its key: the RED HANDS only come for one holding a key).
     */
    public static boolean roomKeyShown(BlackSpaceProgress progress) {
        return !progress.hasKey() && (!progress.roomKeyTaken()
                || progress.next() > 0 && (missed(progress) >= 0 || !progress.keyFound(progress.next() - 1)));
    }

    /** The first sequence before SNOWY HILL gone past without its BLACK KEY, or -1. */
    public static int missed(BlackSpaceProgress progress) {
        for (int i = 0; i < Math.min(progress.next(), LAST); i++) {
            if (!progress.keyFound(i)) {
                return i;
            }
        }
        return -1;
    }

    /** Whether the BLACK KEY of every sequence before SNOWY HILL was found: its door is there. */
    public static boolean allKeys(BlackSpaceProgress progress) {
        return (progress.keysFound() & (1 << LAST) - 1) == (1 << LAST) - 1;
    }

    /** The sequence one of the room's doors leads to: one left without its key first, else the next. */
    public static int behindDoor(BlackSpaceProgress progress) {
        int missed = missed(progress);
        return missed >= 0 ? missed : Math.min(progress.next(), LAST);
    }

    /** Whether one of the room's doors is gone: gone through; all there again once all are and a key is still missing. */
    public static boolean doorGone(BlackSpaceProgress progress, int door) {
        return progress.doorUsed(door) && !(progress.usedDoors() == (1 << DOORS.size()) - 1 && missed(progress) >= 0);
    }

    /**
     * Whether a thing of BLACK SPACE's room isn't there for this player (each has its own way through): a door it went
     * through, the doors to SNOWY HILL and to the RECITAL STAGE before their time, the BLACK KEY once taken (or with no use
     * for it any more).
     */
    public static boolean hiddenFor(@Nullable Player player, BlockPos pos, WhiteSpaceObject object) {
        if (player == null) {
            return false;
        }
        if (object == WhiteSpaceObject.MEWO && WhiteSpace.isIn(player.level())) {
            // (MEWO, cut open in CAT DISSECTION: not in WHITE SPACE any more for that OMORI; the user, 2026-12-22.)
            return JuiceUtil.isOmori(player) && progress(player).mewoCut();
        }
        if (!isIn(player.level())) {
            return false;
        }
        BlackSpaceProgress progress = progress(player);
        if (object == WhiteSpaceObject.WHITE_DOOR) {
            int door = doorIndex(pos);
            return !everyDoor(player) && (door == STAGE_DOOR || (door == SNOWY_HILL_DOOR ? !allKeys(progress) : door >= 0 && doorGone(progress, door)));
        }
        return object == WhiteSpaceObject.BLACK_KEY && (!roomKeyShown(progress) || HandStairs.has(player).key());
    }

    // ---------------------------------------------------------------- dying in a sequence

    /** The door last gone through, and the sequence it led to (the player's persistent data). */
    private static final String DOOR_TAG = "omori_black_space_door", DOOR_SEQUENCE_TAG = "omori_black_space_sequence";

    /**
     * Dead in a sequence (an OMORI defeated or STABbed, anyone else killed): it doesn't count as gone through (the
     * user, 2026-12-26: "que morir dentro de un segmento no lo cuente como completado, que esa puerta no desaparezca y
     * el jugador deba repetirlo"). Its door is there again, the BLACK KEY that opened it held again, its own BLACK KEY
     * not found (even if picked up there), and what was done there forgotten. (Whoever has the KEY to every door has been
     * through them all: nothing of that is undone, only what was done there this time forgotten.)
     */
    public static void died(ServerPlayer player) {
        if (!inSequences(player.level())) {
            return;
        }
        int map = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(map) != null ? BlackSpaceSequence.onMap(map) : BlackSpaceSequence.riddenOn(map);
        if (sequence == null) {
            return;
        }
        int i = sequence.index();
        if (HandStairs.has(player).key()) {
            forgetSequence(player, i);
            return;
        }
        BlackSpaceProgress progress = progress(player);
        int doors = progress.usedDoors();
        if (player.getPersistentData().contains(DOOR_TAG) && player.getPersistentData().getInt(DOOR_SEQUENCE_TAG) == i) {
            doors &= ~(1 << player.getPersistentData().getInt(DOOR_TAG));
        }
        forgetSequence(player, i);
        set(player, new BlackSpaceProgress(progress.roomKeyTaken(), i < progress.next() || progress.hasKey(),
                progress.next() == i + 1 ? i : progress.next(), doors, progress.keysFound() & ~(1 << i), progress.mewoCut()));
    }

    /** What that player used, was told and was about to happen to it in that sequence (and the places inside it). */
    private static void forgetSequence(ServerPlayer player, int index) {
        UUID id = player.getUUID();
        java.util.stream.Stream.concat(BlackSpaceSequence.ALL.stream(), BlackSpaceSequence.INSIDES.stream())
                .filter(s -> s.index() == index).forEach(s -> {
            for (int map : s.ride() == null ? new int[]{s.map()} : new int[]{s.map(), s.ride().map()}) {
                for (Set<String> keys : List.of(SWITCHED.getOrDefault(id, new HashSet<>()), CAME_NEAR.getOrDefault(id, new HashSet<>()))) {
                    keys.removeIf(k -> k.startsWith(map + ":"));
                }
                DroppedKeys.forget(player, map);
            }
            Map<Integer, Integer> counted = COUNTERS.get(id);
            if (counted != null) {
                s.events().forEach(e -> counted.remove(e.counter()));
            }
            if (s.map() == com.omori.omorimod.friends.FriendsFight.MAP) {
                com.omori.omorimod.friends.FriendsFight.forget(player);
            }
        });
        if (FOLLOWING.remove(id) != null) {
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.STAY, Vec3.ZERO));
        }
        ENTERING.remove(id);
        AUTORUN.remove(id);
        TOUCHED.remove(id);
        REPEATING.remove(id);
        MEWO_YES.remove(id);
        BUTLER_TALKS.remove(id);
        LATER.remove(id);
        SPIDER.remove(id);
        RIDING.remove(id);
    }

    /** Whoever isn't an OMORI dies for real there: the same (an OMORI's defeat: battle/OmoriDefeat). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !JuiceUtil.isOmori(player)) {
            died(player);
        }
    }

    // ---------------------------------------------------------------- the room

    /** Puts the room back together where anything of it is missing. */
    public static void ensureRoom(ServerLevel level) {
        BlockState drawing = WhiteSpaceBlocks.FLOOR_DRAWING.get().defaultBlockState().setValue(FloorDrawingBlock.BLACK, true);
        if (!level.getBlockState(WhiteSpace.FLOOR_DRAWING).equals(drawing)) {
            level.setBlock(WhiteSpace.FLOOR_DRAWING, drawing, Block.UPDATE_ALL);
        }
        ROOM.forEach((object, placement) -> place(level, placement.pos(), object, placement.facing(), false));
        place(level, WAY_BACK, WhiteSpaceObject.LAPTOP, Direction.SOUTH, true);
        for (BlockPos door : DOORS) {
            place(level, door, WhiteSpaceObject.WHITE_DOOR, facingSpot(door), false);
        }
        place(level, SNOWY_HILL, WhiteSpaceObject.WHITE_DOOR, Direction.SOUTH, false);
        place(level, STAGE, WhiteSpaceObject.WHITE_DOOR, Direction.SOUTH, false);
    }

    /** Facing OMORI's spot, the nearest of the four ways. */
    private static Direction facingSpot(BlockPos pos) {
        int dx = -pos.getX(), dz = -pos.getZ();
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    private static void place(ServerLevel level, BlockPos pos, WhiteSpaceObject object, Direction facing, boolean used) {
        BlockState state = WhiteSpaceBlocks.object(object).defaultBlockState().setValue(WhiteSpaceObjectBlock.FACING, facing)
                .setValue(WhiteSpaceObjectBlock.USED, used);
        if (object == WhiteSpaceObject.WHITE_DOOR && !level.getBlockState(pos.above()).equals(WhiteDoorTopBlock.facing(facing))) {
            // The top first: a door without it would remove itself.
            level.setBlock(pos.above(), WhiteDoorTopBlock.facing(facing), Block.UPDATE_CLIENTS);
        }
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
        }
    }

    // ---------------------------------------------------------------- coming and going

    /** To BLACK SPACE, OMORI's spot. Remembers where the player was, unless it comes from OMORI's places. */
    public static void send(ServerPlayer player) {
        send(player, SPAWN_YAW);
    }

    private static void send(ServerPlayer player, float yaw) {
        ServerLevel level = player.server.getLevel(LEVEL);
        if (level == null) {
            return;
        }
        rememberWayBack(player);
        ensureRoom(level);
        player.resetFallDistance();
        player.teleportTo(level, SPAWN.x, SPAWN.y, SPAWN.z, yaw, 0);
    }

    /** Where the player is kept, to go back there ({@link #leave}), unless it is one of OMORI's places already. */
    public static void rememberWayBack(ServerPlayer player) {
        Level from = player.level();
        if (!isIn(from) && !inSequences(from) && !WhiteSpace.isIn(from) && !NeighborsRoom.isIn(from) && !Headspace.isIn(from)) {
            player.setData(ModAttachments.BLACK_SPACE_RETURN, new ReturnPoint(from.dimension(),
                    player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
        }
    }

    /**
     * Out of it into OMORI's other places (up the RED HANDS' staircase, to the playground): from there the way home is WHITE
     * SPACE's, so where the player was before is kept as that one's, if it has none of its own.
     */
    public static void wayBackByWhiteSpace(ServerPlayer player) {
        ReturnPoint back = player.getData(ModAttachments.BLACK_SPACE_RETURN);
        if (back.known() && !player.getData(ModAttachments.WHITE_SPACE_RETURN).known()) {
            player.setData(ModAttachments.WHITE_SPACE_RETURN, back);
        }
        player.setData(ModAttachments.BLACK_SPACE_RETURN, ReturnPoint.NONE);
    }

    /** Back where the player was before BLACK SPACE; from OMORI's places, WHITE SPACE (where its LAPTOP leads). */
    public static void leave(ServerPlayer player) {
        ReturnPoint back = player.getData(ModAttachments.BLACK_SPACE_RETURN);
        ServerLevel level = back.known() ? player.server.getLevel(back.dimension()) : null;
        player.setData(ModAttachments.BLACK_SPACE_RETURN, ReturnPoint.NONE);
        if (level == null) {
            WhiteSpace.send(player);
        } else {
            player.teleportTo(level, back.x(), back.y(), back.z(), back.yRot(), back.xRot());
        }
    }

    /**
     * WHITE SPACE's LAPTOP used by an omori player who has finished the HANGMAN (its word: WELCOME TO BLACK SPACE): its
     * screen shows the way (client/BlackSpaceEntryScreen), then {@link #comeIn}. One who has been in STRANGER's fight and not
     * finished it is asked first (the user, 2026-12-31: "una vez el jugador haya entrado en la pelea de stranger y hasta que
     * la termine [...] saldra la opcion de "Do you want to face STRANGER?" si le da a YES ira al inicio de la pelea si le da a
     * NO entrara al blackspace de normal"): see {@link #answered}.
     */
    public static boolean enterFromWhiteSpace(ServerPlayer player) {
        if (!JuiceUtil.isOmori(player)) {
            return false;
        }
        if (com.omori.omorimod.headspace.ChurchStranger.unfinished(player)) {
            ASKED.add(player.getUUID());
            PacketDistributor.sendToPlayer(player, new DialoguePayload(List.of(), Optional.of(new DialoguePayload.Ask(
                    new DialoguePayload.Line("", "blackspace." + OmoriMod.MOD_ID + ".face_stranger"),
                    List.of("whitespace." + OmoriMod.MOD_ID + ".yes", "whitespace." + OmoriMod.MOD_ID + ".no"), List.of(1), List.of(), FACE_STRANGER))));
            return true;
        }
        return wayIn(player);
    }

    /** The LAPTOP's own way into BLACK SPACE, there once the HANGMAN is done. */
    private static boolean wayIn(ServerPlayer player) {
        if (Hangman.state(Hangman.get(player)) != Hangman.State.COMPLETE) {
            return false;
        }
        COMING.add(player.getUUID());
        PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.ENTRY, new Vec3(cameBefore(player) ? 1 : 0, 0, 0)));
        return true;
    }

    /**
     * Whether that player has come in by the LAPTOP before: what it shows can be skipped from then on (the user, 2027-01-01:
     * "añade tambien un boton para skipear la animacion de entrar al blackspace por el portatil despues de la primera vez").
     * Nor did those who came in before this was kept see it for the first time: what they have done in BLACK SPACE says so.
     */
    private static boolean cameBefore(ServerPlayer player) {
        return player.getData(ModAttachments.LAPTOP_WAY_SEEN) || !progress(player).equals(BlackSpaceProgress.NEW);
    }

    /** Whether to face STRANGER, answered at that LAPTOP: YES, its screen glitches first (client/FaceStrangerScreen); NO, as ever. */
    private static void toFace(ServerPlayer player, boolean yes) {
        if (!ASKED.remove(player.getUUID()) || !WhiteSpace.isIn(player.level()) || !JuiceUtil.isOmori(player)) {
            return;
        }
        if (yes && com.omori.omorimod.headspace.ChurchStranger.unfinished(player)) {
            FACING.add(player.getUUID());
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.FACE_STRANGER, Vec3.ZERO));
        } else if (!wayIn(player)) {
            // (The HANGMAN not done: what that LAPTOP shows till then.)
            WhiteSpaceStory.play(player, Scene.LAPTOP);
        }
    }

    /** Its screen all black: on the RECITAL STAGE, where STRANGER's fight begins. */
    public static void faceStranger(ServerPlayer player) {
        if (FACING.remove(player.getUUID()) && WhiteSpace.isIn(player.level()) && com.omori.omorimod.headspace.ChurchStranger.unfinished(player)) {
            com.omori.omorimod.headspace.ChurchStranger.arrive(player);
        }
    }

    /** The way in shown: into BLACK SPACE, facing up (as map 87's event leaves OMORI). */
    public static void comeIn(ServerPlayer player) {
        if (COMING.remove(player.getUUID()) && WhiteSpace.isIn(player.level())) {
            player.setData(ModAttachments.LAPTOP_WAY_SEEN, true);
            send(player, 180);
        }
    }

    /** Back to OMORI's spot from a sequence (the RED HANDS: the screen white), or after falling off one. */
    public static void backToRoom(ServerPlayer player, boolean hands) {
        send(player);
        if (hands) {
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.WHITE_FLASH, Vec3.ZERO));
        }
    }

    // ---------------------------------------------------------------- using the room's things

    /** One of the room's things used (WhiteSpaceObjectBlock, in BLACK SPACE). */
    public static void use(ServerPlayer player, WhiteSpaceObject object, BlockPos pos, BlockState state) {
        if (hiddenFor(player, pos, object)) {
            return;
        }
        switch (object) {
            case WHITE_DOOR -> door(player, pos);
            case BLACK_KEY -> {
                BlackSpaceProgress progress = progress(player);
                if (roomKeyShown(progress)) {
                    set(player, progress.withKey());
                    keySound(player);
                }
            }
            case LAPTOP -> {
                if (state.getValue(WhiteSpaceObjectBlock.USED)) {
                    // WHITE SPACE's: "Nothing but static." (event 1, page 0) - and back there (page 1).
                    player.level().playSound(null, pos, ModSounds.WHITE_SPACE_LAPTOP.value(), SoundSource.BLOCKS, 0.55F, 1);
                    OmoriMessages.show(player, Component.translatable("blackspace." + OmoriMod.MOD_ID + ".static"));
                    WhiteSpace.send(player);
                } else {
                    WhiteSpaceStory.play(player, Scene.LAPTOP);
                }
            }
            case SKETCHBOOK -> WhiteSpaceStory.play(player, Scene.SKETCHBOOK);
            default -> OmoriMessages.show(player, Component.translatable("whitespace." + OmoriMod.MOD_ID + "." + object.id()));
        }
    }

    /**
     * CE 217: locked without a BLACK KEY; with one, it is used up, the door opens and leads to the next sequence. With all of
     * them there ({@link #everyDoor}) each leads to its own; the KEY of the RECITAL STAGE's hall opens them, and stays with
     * its player. The one to that stage was never locked.
     */
    private static void door(ServerPlayer player, BlockPos pos) {
        int door = doorIndex(pos);
        if (door < 0 || ENTERING.containsKey(player.getUUID())) {
            return;
        }
        long now = player.level().getGameTime();
        if (door == STAGE_DOOR) {
            enter(player, new Entering(pos, door, -1, now - OPENS_AFTER + 1, true));
            return;
        }
        BlackSpaceProgress progress = progress(player);
        boolean every = HandStairs.has(player).key();
        int sequence = everyDoor(player) ? ownSequence(door) : door == SNOWY_HILL_DOOR ? LAST : behindDoor(progress);
        if (!every && !progress.hasKey() || !Headspace.known(BlackSpaceSequence.ALL.get(sequence).map())) {
            heard(player, ModSounds.BLACK_SPACE_LOCKED);
            OmoriMessages.show(player, Component.translatable("blackspace." + OmoriMod.MOD_ID + ".locked"));
            return;
        }
        heard(player, ModSounds.BLACK_SPACE_UNLOCK);
        if (every) {
            enter(player, new Entering(pos, door, sequence, now, true));
            return;
        }
        // The key used up; the door is gone for it once gone through (kept, to give it back should it die there).
        player.getPersistentData().putInt(DOOR_TAG, door);
        player.getPersistentData().putInt(DOOR_SEQUENCE_TAG, sequence);
        set(player, new BlackSpaceProgress(progress.roomKeyTaken(), false, Math.max(progress.next(), sequence + 1), progress.usedDoors(), progress.keysFound(), progress.mewoCut()));
        enter(player, new Entering(pos, door, sequence, now, false));
    }

    /** The sequence a door leads to with all of them there (the stage's: none). */
    private static int ownSequence(int door) {
        return door == SNOWY_HILL_DOOR ? LAST : door;
    }

    /** With all of the doors there, the map of the zone that one leads to (its photo: client/DoorPhotos). */
    public static int mapBehind(int door) {
        return door == STAGE_DOOR ? Headspace.RECITAL_STAGE : BlackSpaceSequence.ALL.get(ownSequence(door)).map();
    }

    /** The door opening before that player; with all of them there, its skip button over it meanwhile (client/BlackDoorScene). */
    private static void enter(ServerPlayer player, Entering entering) {
        ENTERING.put(player.getUUID(), entering);
        if (everyDoor(player)) {
            WhiteSpaceStory.play(player, Scene.BLACK_DOOR);
        }
    }

    /** That skipped: through it at once, the door opened and closed behind (as the WHITE DOOR's). */
    public static void skipDoor(ServerPlayer player) {
        Entering entering = ENTERING.get(player.getUUID());
        if (entering == null || !isIn(player.level())) {
            return;
        }
        if (player.level().getGameTime() - entering.since < OPENS_AFTER) {
            doorEvent(player.serverLevel(), entering.door, WhiteSpaceObjectBlockEntity.OPEN);
        }
        through(player, entering);
    }

    /** The door opening, then OMORI through it into its sequence (the door closing behind, in the room). */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long[] autorun = AUTORUN.get(player.getUUID());
        if (autorun != null && player.level().getGameTime() >= autorun[0]) {
            // Come into a sequence: what is said there at once (its autorun events: BASIL's shadow...).
            AUTORUN.remove(player.getUUID());
            BlackSpaceSequence sequence = BlackSpaceSequence.ALL.get((int) autorun[1]);
            if (inSequences(player.level()) && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == sequence.map()) {
                say(player, sequence.events().stream().filter(e -> e.trigger() == 3).flatMap(e -> e.lines().stream()).toList());
            }
        }
        Entering entering = ENTERING.get(player.getUUID());
        if (entering == null) {
            return;
        }
        if (!isIn(player.level())) {
            ENTERING.remove(player.getUUID());
            return;
        }
        long since = player.level().getGameTime() - entering.since;
        if (since == OPENS_AFTER) {
            doorEvent(player.serverLevel(), entering.door, WhiteSpaceObjectBlockEntity.OPEN);
        } else if (since >= THROUGH_AFTER) {
            through(player, entering);
        }
    }

    /** Through the door into where it leads; it closes behind. */
    private static void through(ServerPlayer player, Entering entering) {
        ENTERING.remove(player.getUUID());
        ServerLevel room = player.serverLevel();
        if (entering.doorIndex != SNOWY_HILL_DOOR && !entering.kept) {
            BlackSpaceProgress progress = progress(player);
            set(player, new BlackSpaceProgress(progress.roomKeyTaken(), progress.hasKey(), progress.next(),
                    progress.usedDoors() | 1 << entering.doorIndex, progress.keysFound(), progress.mewoCut()));
        }
        if (entering.sequence < 0) {
            com.omori.omorimod.headspace.ChurchStranger.byDoor(player);
        } else {
            if (entering.kept && entering.sequence != LAST) {
                // (Been there before: what is said and used there, as the first time. SNOWY HILL's church stays open.)
                forgetSequence(player, entering.sequence);
            }
            goTo(player, BlackSpaceSequence.ALL.get(entering.sequence));
        }
        doorEvent(room, entering.door, WhiteSpaceObjectBlockEntity.CLOSE);
    }

    private static void doorEvent(ServerLevel level, BlockPos pos, int event) {
        if (level.getBlockState(pos).getBlock() instanceof WhiteSpaceObjectBlock block) {
            level.blockEvent(pos, block, event, 0);
        }
    }

    /** Into a sequence, where OMORI comes in; its door closes behind (only that player sees it). */
    public static void goTo(ServerPlayer player, BlackSpaceSequence sequence) {
        if (!Headspace.known(sequence.map())) {
            return;
        }
        Headspace.go(player, sequence.map(), sequence.x(), sequence.y(), sequence.dir());
        ARRIVED_ON_HANDS.add(player.getUUID());
        if (sequence.events().stream().anyMatch(e -> e.trigger() == 3 && e.talks())) {
            AUTORUN.put(player.getUUID(), new long[]{player.level().getGameTime() + AUTORUN_AFTER, sequence.index()});
        }
        if (sequence.door() != null) {
            HsWorld.Placement at = HsWorld.placement(sequence.map());
            int tx = sequence.door()[0], ty = sequence.door()[1];
            Vec3 door = new Vec3(at.blockX(tx) + 1, at.y() + 1 + 2 * Headspace.map(sequence.map()).level(tx, ty), at.blockZ(ty) + 1);
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.CLOSING_DOOR, door));
        }
        // What it used there before: so already (after forgetting what it knew of the map: (map, -1, -1)).
        PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.WAS_SWITCHED,
                new Vec3(sequence.map(), -1, -1)));
        if (sequence.map() == com.omori.omorimod.friends.FriendsFight.MAP) {
            com.omori.omorimod.friends.FriendsFight.tell(player);
        }
        DroppedKeys.tell(player, sequence.map());
        MEWO_YES.remove(player.getUUID());
        SPIDER.remove(player.getUUID());
        RIDING.remove(player.getUUID());
        if (sequence.spider() != null) {
            SPIDER.put(player.getUUID(), new long[SPIDER_STATE]);
        }
        // (The screen as dark as the darkest of its mirrors broken: TWOSIDE.)
        int[] darkest = null;
        for (BlackSpaceSequence.Event event : sequence.events()) {
            // (MEWO cut open stays so: for good.)
            if (!event.stares().isEmpty() && progress(player).mewoCut()) {
                SWITCHED.computeIfAbsent(player.getUUID(), u -> new HashSet<>()).add(event.key(sequence.map()));
            }
            if (event.after() != null && switched(player, sequence.map(), event)) {
                int stage = stage(SWITCHED.get(player.getUUID()), sequence.map(), event);
                for (int s = 1; s <= stage; s++) {
                    PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.WAS_SWITCHED,
                            new Vec3(sequence.map(), event.x(), event.y() + (s > 1 ? BlackSpaceSequence.STAGE_STEP * s : 0))));
                }
            }
            if (event.tintStays() && event.tint() != null && switched(player, sequence.map(), event)
                    && (darkest == null || event.tint()[0] < darkest[0])) {
                darkest = event.tint();
            }
            if (event.withKey() != null && SWITCHED.computeIfAbsent(player.getUUID(), u -> new HashSet<>())
                    .contains(event.key(sequence.map(), BlackSpaceSequence.KEYED_STAGE))) {
                PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.WAS_SWITCHED,
                        new Vec3(sequence.map(), event.x(), event.y() + BlackSpaceSequence.STAGE_STEP * BlackSpaceSequence.KEYED_STAGE)));
            }
        }
        if (darkest != null) {
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.DARKEN,
                    new Vec3(darkest[0], darkest[1], darkest[2])));
        }
    }

    // ---------------------------------------------------------------- in a sequence

    /**
     * Headspace's tick on a sequence's map (tile x, y): its BLACK KEY picked up there (CE 230), and once one is held, the
     * RED HANDS touched take OMORI back to the room (CE 219). Whether the player was taken away.
     */
    public static boolean sequenceTick(ServerPlayer player, int map, float x, float y) {
        if (player instanceof com.omori.omorimod.twoside.MirrorOmori || player instanceof com.omori.omorimod.headspace.StrangerPlayer) {
            // (Nothing there is for that one.)
            return true;
        }
        if (com.omori.omorimod.battle.OmoriDefeat.active(player) && inSequences(player.level())) {
            // (Being taken: nothing there is for it any more, no key picked up again.)
            return true;
        }
        // What was to happen by now (on a ride's map too: back to the room at its end).
        List<Later> due = LATER.get(player.getUUID());
        Level was = player.level();
        if (due != null) {
            long now = player.level().getGameTime();
            for (Later l : List.copyOf(due)) {
                if (now >= l.at()) {
                    due.remove(l);
                    l.action().run();
                }
            }
        }
        if (player.level() != was) {
            // (Taken elsewhere by one of them: nothing more of this map now.)
            return true;
        }
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(map);
        if (sequence == null || player.isSpectator() || !inSequences(player.level())) {
            // (Not one of BLACK SPACE's sequences: the Vast Forest goes on as ever, its ways, "Mari?", its fears.)
            return false;
        }
        repeat(player, sequence, x);
        spiderTick(player, sequence);
        // Stepped on what does something when touched (once, until stepped off); bumped into, if it stands in the way.
        int tx = Mth.floor(x), ty = Mth.floor(y);
        BlackSpaceSequence.Event touched = null;
        for (BlackSpaceSequence.Event event : sequence.events()) {
            if ((event.trigger() == 1 || event.trigger() == 2) && event.talks()
                    && (event.covers(tx, ty) || com.omori.omorimod.blackspace.BlackSpace.speaksUp(map, event)
                            && near(x, y, new int[]{event.x(), event.y()}, SPEAKS_UP) || event.solid() && near(x, y, new int[]{event.x(), event.y()}, TOUCH_REACH))
                    && stillThere(player, sequence, event)) {
                touched = event;
            }
        }
        String on = touched == null ? null : touched.key(sequence.map());
        if (!java.util.Objects.equals(on, TOUCHED.get(player.getUUID()))) {
            if (on == null) {
                TOUCHED.remove(player.getUUID());
            } else {
                TOUCHED.put(player.getUUID(), on);
                act(player, sequence, touched);
            }
        }
        // Come up to what is met so (the FLOWER CROWN): asked about once, and again only after going away from it.
        com.omori.omorimod.headspace.HsMap tiles = Headspace.map(map);
        for (BlackSpaceSequence.Event event : tiles.built ? sequence.events() : List.<BlackSpaceSequence.Event>of()) {
            if (!metByComingNear(tiles, event) || !stillThere(player, sequence, event)) {
                continue;
            }
            float[] shift = tiles.shift(event.x(), event.y());
            double far = Math.hypot(x - (event.x() + 0.5 + (shift == null ? 0 : shift[0] / 2)), y - (event.y() + 0.5 + (shift == null ? 0 : shift[1] / 2)));
            Set<String> came = CAME_NEAR.computeIfAbsent(player.getUUID(), u -> new HashSet<>());
            if (far > GONE_AWAY) {
                came.remove(event.key(sequence.map()));
            } else if (far < COME_NEAR && came.add(event.key(sequence.map()))) {
                act(player, sequence, event);
            }
        }
        BlackSpaceProgress progress = progress(player);
        if (keyThere(progress, sequence) && !sequence.keyGiven() && near(x, y, sequence.key(), KEY_REACH)
                || DroppedKeys.takes(player, sequence.map())) {
            keyHad(player, sequence);
            keySound(player);
            return false;
        }
        // (Only with this sequence's key, and not where OMORI stands on coming in until it has stepped off them: some
        // come where OMORI came in.)
        boolean onHands = false;
        for (int[] hand : sequence.hands()) {
            onHands |= near(x, y, hand, HANDS_REACH);
        }
        if (!onHands) {
            ARRIVED_ON_HANDS.remove(player.getUUID());
        } else if (handsCome(player, sequence) && !ARRIVED_ON_HANDS.contains(player.getUUID())) {
            backToRoom(player, true);
            return true;
        }
        return false;
    }

    /** SUBCONSCIOUS SPILL's cloud (client/CloudGuide): says "Follow the cloud!" to whoever comes near, not only bumped into. */
    private static boolean speaksUp(int map, BlackSpaceSequence.Event event) {
        return map == 445 && event.name().equals("raincloud");
    }

    private static final float SPEAKS_UP = 2.6F;

    /**
     * Whether that event of a built map is met by coming up to it, not used: what is asked about and gone once taken
     * (SNOWY HILL's FLOWER CROWN, before the middle of the church's doors: the blocks it was used by stood in the way
     * of the doors behind it; the user's, 2026-12-10: "haz que la corona de flores se interactue sola al acercarte a ella").
     */
    public static boolean metByComingNear(com.omori.omorimod.headspace.HsMap map, BlackSpaceSequence.Event event) {
        return map.built && event.trigger() == 0 && event.talks() && event.goesOnceUsed() && event.ask() != null;
    }

    /**
     * What keeps a sequence's way into the place inside it shut for that player, or null: SNOWY HILL's FLOWER CROWN, not
     * taken yet (OMORI's church doors are "locked" till then; the user, 2026-12-20: "al intentar entrar si no esta
     * recogida la corona de flores solo salga el mensaje de coger la corona de flores").
     */
    @Nullable
    private static BlackSpaceSequence.Event shutBy(Player player, int map, com.omori.omorimod.headspace.HsMap.Transfer way) {
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(map);
        com.omori.omorimod.headspace.HsMap tiles = Headspace.map(map);
        if (sequence == null || tiles == null || !tiles.built || !BlackSpaceSequence.linked(map, way.map())) {
            return null;
        }
        for (BlackSpaceSequence.Event event : sequence.events()) {
            if (metByComingNear(tiles, event) && !switched(player, map, event)) {
                return event;
            }
        }
        return null;
    }

    /** For tests: that event of that map used up by that player (the FLOWER CROWN taken), as a YES does. */
    public static void switchForTests(ServerPlayer player, int map, String name) {
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(map);
        sequence.events().stream().filter(e -> e.name().equals(name)).findFirst().ifPresent(event -> {
            SWITCHED.computeIfAbsent(player.getUUID(), u -> new HashSet<>()).add(event.key(map));
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.SWITCHED,
                    new Vec3(map, event.x(), event.y())));
        });
    }

    /** Whether that way is shut for that player till something is taken (shutBy). */
    public static boolean wayShut(Player player, int map, com.omori.omorimod.headspace.HsMap.Transfer way) {
        return shutBy(player, map, way) != null;
    }

    /**
     * A shut way walked into ({@code used} false) or used (right-clicked): only what shuts it asked about (the FLOWER
     * CROWN's "Do you want to pick up the FLOWER CROWN?"). Walked into, once, and again only after going away from it,
     * as when it is come up to (one question for both).
     */
    public static void knock(ServerPlayer player, int map, com.omori.omorimod.headspace.HsMap.Transfer way, boolean used) {
        BlackSpaceSequence.Event event = shutBy(player, map, way);
        if (event == null) {
            return;
        }
        if (CAME_NEAR.computeIfAbsent(player.getUUID(), u -> new HashSet<>()).add(event.key(map)) || used) {
            act(player, BlackSpaceSequence.onMap(map), event);
        }
    }

    /** Who has come up to what (an event's key) and not gone away from it since: it is not asked about again until then. */
    private static final Map<UUID, Set<String>> CAME_NEAR = new HashMap<>();
    /** How near such a thing is come to (tiles), and how far gone away from. */
    private static final double COME_NEAR = 0.95, GONE_AWAY = 1.8;

    /**
     * A picnic rested at (SNOWY HILL's basket; the user's: "haz que el picnic que hay en blanco y negro cure y recupere
     * juice como el de la pelea contra abbi"): HEART and JUICE whole again, its sound, its words (abyss/AbyssFigure.rest's).
     */
    private static void rest(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        if (JuiceUtil.isOmori(player)) {
            JuiceUtil.setCurrentAndSync(player, JuiceUtil.get(player).max());
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PICNIC.get(), SoundSource.PLAYERS, 1, 0.8F);
        OmoriMessages.show(player, Component.translatable("abyss." + OmoriMod.MOD_ID + ".picnic"));
    }

    /** Something in a sequence used (headspace/HsBlock TALK, on its tile): what it says. */
    public static void talk(ServerPlayer player, BlockPos pos) {
        int map = Headspace.mapAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(map);
        if (sequence == null) {
            return;
        }
        int tx = Mth.floor(Headspace.tileX(map, pos.getX() + 0.5)), ty = Mth.floor(Headspace.tileY(map, pos.getZ() + 0.5));
        com.omori.omorimod.headspace.HsMap tiles = Headspace.map(map);
        HsWorld.Placement at = HsWorld.placement(map);
        for (int[] rest : tiles.rests) {
            if (rest[0] == tx && rest[1] == ty) {
                rest(player);
                return;
            }
        }
        BlackSpaceSequence.Event event = null;
        // What is up a wall (the CHURCH OF SOMETHING's far one, SOMETHING on it): which of its tiles, by how high the block is.
        int row = tiles.wallRow(pos.getY() - at.y() - 1);
        if (row >= 0 && pos.getZ() == at.blockZ(0) + tiles.wallZ()) {
            event = sequence.talkerAt(tx, row);
        }
        if (event == null && tiles.built && Headspace.useWay(player, map, tx, ty)) {
            // A built map's doors used (SNOWY HILL's church's): gone through, as when walked into. (OMORI's own event there
            // says they are locked till the FLOWER CROWN is taken; here they are open: said only were their way shut.)
            return;
        }
        if (event == null && (Headspace.asDrawn(map) || player.level().getBlockState(pos).is(com.omori.omorimod.headspace.HeadspaceBlocks.FRAME.get()))
                && !player.level().getBlockState(pos).is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK.get())) {
            // (What stands there itself, used wherever it is drawn.)
            event = Headspace.thingEvent(pos);
        } else if (event == null) {
            event = sequence.talkerAt(tx, ty);
        }
        if (event == null && tiles.built) {
            // (A door as wide as its way in: its other tiles are its first one's.)
            for (com.omori.omorimod.headspace.HsMap.Transfer t : tiles.transfers) {
                if (event == null && t.y0() == t.y1() && ty == t.y0() && tx >= t.x0() && tx <= t.x1()) {
                    event = sequence.talkerAt(t.x0(), t.y0());
                }
            }
            // (What OMORI draws off its tile is used where it is drawn: the FLOWER CROWN, before the middle of the doors.)
            for (int dx = -1; dx <= 1 && event == null; dx++) {
                for (int dy = -1; dy <= 1 && event == null; dy++) {
                    float[] shift = tiles.shift(tx + dx, ty + dy);
                    if (shift == null || tiles.onWall(tx + dx, ty + dy)) {
                        continue;
                    }
                    int x0 = at.blockX(tx + dx) + Math.round(shift[0]), z0 = at.blockZ(ty + dy) + Math.round(shift[1]);
                    if (pos.getX() >= x0 && pos.getX() < x0 + 2 && pos.getZ() >= z0 && pos.getZ() < z0 + 2) {
                        event = sequence.talkerAt(tx + dx, ty + dy);
                    }
                }
            }
        }
        if (event != null) {
            act(player, sequence, event);
        }
    }

    /** For tests: the event on that tile used, wherever {@code player} is there. */
    public static void useForTests(ServerPlayer player, int map, int tx, int ty) {
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(map);
        sequence.events().stream().filter(e -> e.x() == tx && e.y() == ty).findFirst().ifPresent(e -> act(player, sequence, e));
    }

    /**
     * An event used or stepped on: its sound, what it says; one that changes once used (its self switch A) does so
     * then, for that player (its drawing for it too, maybe the screen tinted), and says what it says after from then on.
     */
    private static void act(ServerPlayer player, BlackSpaceSequence sequence, BlackSpaceSequence.Event event) {
        if (!event.later().isEmpty()) {
            butler(player, sequence, event);
            return;
        }
        if (!event.stares().isEmpty()) {
            mewo(player, sequence, event);
            return;
        }
        if (sequence.spider() != null && (event.name().equals("omoriWeb") || event.name().equals("Block"))) {
            spider(player, sequence, event);
            return;
        }
        if (sequence.map() == com.omori.omorimod.headspace.ChurchStranger.MAP && event.name().equals("Something") && HandStairs.has(player).beaten()) {
            // (Not BASIL in it any more: STRANGER, client/stranger/HungStranger.)
            com.omori.omorimod.headspace.StrangerHung.talk(player);
            return;
        }
        if (event.needs() != null && !along(player, event.needs())) {
            // (Nothing without who has to be along: the ELEVATOR without BASIL.)
            return;
        }
        if (keyed(player, sequence, event)) {
            // As it is with the BLACK KEY picked up: gone, or used once (then fading away: FISH OUT OF WATER's MARI).
            if (stillThere(player, sequence, event)) {
                play(player, event.withKey().sound());
                say(player, event.withKey().lines());
                SWITCHED.computeIfAbsent(player.getUUID(), u -> new HashSet<>()).add(event.key(sequence.map(), BlackSpaceSequence.KEYED_STAGE));
                PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.SWITCHED,
                        new Vec3(sequence.map(), event.x(), event.y() + BlackSpaceSequence.STAGE_STEP * BlackSpaceSequence.KEYED_STAGE)));
            }
            return;
        }
        Set<String> switched = SWITCHED.computeIfAbsent(player.getUUID(), u -> new HashSet<>());
        if (event.goesOnceUsed() && switched.contains(event.key(sequence.map()))) {
            // (Gone from there: nothing left to use.)
            return;
        }
        if (event.scene() != null) {
            if (progress(player).keyFound(sequence.index())) {
                // (All over there: PLAYGROUND's three beaten.)
                return;
            }
            // Played out as a scene there (BlackSpaceScene: what is said in it too); who went along with OMORI is in it,
            // and not along any more (PLAYGROUND's BASIL).
            switched.add(event.key(sequence.map()));
            FOLLOWING.remove(player.getUUID());
            if (sequence.map() == com.omori.omorimod.friends.FriendsFight.MAP) {
                com.omori.omorimod.friends.FriendsFight.sceneStarted(player);
            }
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.SCENE,
                    new Vec3(sequence.map(), event.x(), event.y())));
            return;
        }
        int stage = stage(switched, sequence.map(), event);
        BlackSpaceSequence.After now = stage == 0 ? null : event.after().stage(stage);
        boolean after = now != null;
        play(player, after ? now.sound() : event.sound());
        if (!after && event.name().equals("omoriWeb")) {
            // (SPIDER's web cut: OMORI's knife.)
            player.playNotifySound(ModSounds.SKILL_STAB.value(), SoundSource.PLAYERS, 0.9F, 1);
        }
        List<String[]> lines = after ? now.lines() : event.lines();
        // (Once used like this, on to what it is next; one counting up, only once it has counted up to so many.)
        boolean onward = after && now.next() != null;
        if (after && now.until() > 0) {
            Map<Integer, Integer> counted = COUNTERS.computeIfAbsent(player.getUUID(), u -> new HashMap<>());
            int said = counted.getOrDefault(now.counter(), 0);
            if (said >= now.until()) {
                lines = now.reached();
            } else {
                counted.put(now.counter(), said + 1);
                onward = false;
            }
        }
        if (event.counter() != 0 && !after) {
            // One line each time, in turn (the last one again after that), counted for all who count by the same.
            Map<Integer, Integer> counted = COUNTERS.computeIfAbsent(player.getUUID(), u -> new HashMap<>());
            int said = counted.getOrDefault(event.counter(), 0);
            lines = java.util.Collections.singletonList(lines.get(Math.min(said, lines.size() - 1)));
            counted.put(event.counter(), said + 1);
        }
        boolean asksFirst = !after && event.ask() != null && event.after() != null && !event.exit();
        if (event.exit() && !after && event.ask() != null || asksFirst) {
            // (Asked whether to go, or to take it: the answer comes back to it, see answered.)
            say(player, lines, event.ask(), event.key(sequence.map()));
        } else {
            say(player, lines, after ? now.ask() : event.ask());
        }
        if (onward) {
            switched.add(event.key(sequence.map(), stage + 1));
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.SWITCHED,
                    new Vec3(sequence.map(), event.x(), event.y() + BlackSpaceSequence.STAGE_STEP * (stage + 1))));
        }
        if (event.after() != null && !after && !asksFirst) {
            switched.add(event.key(sequence.map()));
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.SWITCHED,
                    new Vec3(sequence.map(), event.x(), event.y())));
            if (event.tint() != null) {
                PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(event.tintStays()
                        ? BlackSpaceEffectPayload.Effect.DARKEN : BlackSpaceEffectPayload.Effect.TINT,
                        new Vec3(event.tint()[0], event.tint()[1], event.tint()[2])));
            }
        }
        if (event.after() != null && !after && sequence.map() == com.omori.omorimod.twoside.MirrorFight.MAP) {
            // The last of TWOSIDE's mirrors leaves OMORI? behind it (the user, 2026-12-24).
            com.omori.omorimod.twoside.MirrorFight.broke(player, event.x(), event.y());
        }
        if (event.after() != null && !after && event.name().equals(sequence.keyIn()) && keyIn(player, sequence) == null
                && !progress(player).keyFound(sequence.index())) {
            if (sequence.map() == com.omori.omorimod.melon.boss.MelonFight.MAP) {
                // The last of WATERMELON's melons is a mimic (the user, 2026-12-24), that leaves the BLACK KEY when beaten.
                com.omori.omorimod.melon.boss.MelonFight.begin(player, event.x(), event.y());
            } else {
                // The BLACK KEY was in the last of them left: once broken open, "You got a KEY."
                later(player, 15, () -> {
                    set(player, progress(player).withKeyFound(sequence.index()));
                    keySound(player);
                    say(player, List.<String[]>of(KEY_LINE));
                });
            }
        }
        if (event.follows() > 0) {
            // It goes along with OMORI from now on (the screen black a moment), saying its lines again every so often.
            switched.add(event.key(sequence.map()));
            FOLLOWING.put(player.getUUID(), new Following(sequence.map(), event, player.level().getGameTime() + event.follows() / 3 + READING));
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(event.quiet() ? BlackSpaceEffectPayload.Effect.FOLLOW_ALONG
                    : BlackSpaceEffectPayload.Effect.FOLLOW, new Vec3(sequence.map(), event.x(), event.y())));
        }
        if (sequence.keyGiven() && sequence.key() != null && event.x() == sequence.key()[0] && event.y() == sequence.key()[1]
                && !progress(player).keyFound(sequence.index())) {
            // Who gives the BLACK KEY there, once talked to (BASIL at the top of his tower): "You got a KEY."
            later(player, 15, () -> {
                set(player, progress(player).withKeyFound(sequence.index()));
                keySound(player);
                say(player, List.<String[]>of(KEY_LINE));
            });
        }
        if (event.leaves() && FOLLOWING.remove(player.getUUID()) != null) {
            // Who went along is left there (PLAYGROUND's BASIL, by his friends).
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.STAY, Vec3.ZERO));
        }
        if (event.exit() && event.ask() == null && progress(player).keyFound(sequence.index())) {
            // The way back from there, once read (the ELEVATOR: "Maybe it can take us back home!").
            later(player, EXIT_AFTER, () -> {
                if (player.isAlive() && inSequences(player.level())) {
                    backToRoom(player, false);
                }
            });
        }
    }

    /** An event's sound (OMORI's Play SE), if it has one. */
    private static void play(ServerPlayer player, @Nullable BlackSpaceSequence.Sound sound) {
        if (sound != null) {
            player.playNotifySound(SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                    "blackspace.se." + sound.name())), SoundSource.PLAYERS, sound.volume() / 100F, sound.pitch() / 100F);
        }
    }

    /** Whether that event is as it is with the BLACK KEY there picked up, for that player. */
    private static boolean keyed(Player player, BlackSpaceSequence sequence, BlackSpaceSequence.Event event) {
        return event.withKey() != null && progress(player).keyFound(sequence.index());
    }

    /** Whether that event is still there to use or step on, for that player (not gone once used, or with the key). */
    private static boolean stillThere(Player player, BlackSpaceSequence sequence, BlackSpaceSequence.Event event) {
        if (keyed(player, sequence, event)) {
            Set<String> switched = SWITCHED.get(player.getUUID());
            return (event.withKey().sprite() != null || !event.withKey().lines().isEmpty())
                    && (switched == null || !switched.contains(event.key(sequence.map(), BlackSpaceSequence.KEYED_STAGE)));
        }
        return !(event.after() != null && event.after().sprite() == null && switched(player, sequence.map(), event));
    }

    /** How long the ELEVATOR waits before taking OMORI back (ticks: its line read). */
    private static final int EXIT_AFTER = 100;

    /** For tests: whether anything goes along with that player now. */
    public static boolean accompanied(Player player) {
        return FOLLOWING.containsKey(player.getUUID());
    }

    /** Whether that one (an event's name) goes along with the player now. */
    private static boolean along(ServerPlayer player, String name) {
        Following following = FOLLOWING.get(player.getUUID());
        return following != null && following.event().name().equals(name);
    }

    // ---------------------------------------------------------------- CAT DISSECTION

    /** The closed room where OMORI's way out is to STAB itself (its BUTLER says so). */
    public static final int CAT_DISSECTION = 451;
    /** How many times each player has said yes to cutting MEWO open, this time there (OMORI's variable 1000). */
    private static final Map<UUID, Integer> MEWO_YES = new HashMap<>();
    /** How many times each player has talked to the BUTLER since MEWO was cut open (his self switches A, B, C). */
    private static final Map<UUID, Integer> BUTLER_TALKS = new HashMap<>();

    /** Players who have not yet stepped off where they came into a sequence (RED HANDS there wait till they do). */
    private static final Set<UUID> ARRIVED_ON_HANDS = new HashSet<>();

    /** Something done a little later (game time). */
    private record Later(long at, Runnable action) {
    }

    private static final Map<UUID, List<Later>> LATER = new HashMap<>();

    private static void later(ServerPlayer player, int ticks, Runnable action) {
        LATER.computeIfAbsent(player.getUUID(), u -> new java.util.ArrayList<>()).add(new Later(player.level().getGameTime() + ticks, action));
    }

    /**
     * The BUTLER (event 2): "MEWO has been very, very bad." and the BLACK KEY ("You got a KEY.", CE 230); then that
     * again; once MEWO is cut open, "Waiting for something to happen?" twice, the way out ("If you want a way out... There
     * always is one... but..."), then "Waiting..." on.
     */
    private static void butler(ServerPlayer player, BlackSpaceSequence sequence, BlackSpaceSequence.Event event) {
        BlackSpaceProgress progress = progress(player);
        List<List<String[]>> later = event.later();
        if (sequence.keyGiven() && !progress.keyFound(sequence.index())) {
            say(player, event.lines());
            set(player, progress.withKeyFound(sequence.index()));
            keySound(player);
        } else if (!progress.mewoCut()) {
            say(player, later.get(0));
        } else {
            int talks = BUTLER_TALKS.merge(player.getUUID(), 1, Integer::sum) - 1;
            say(player, later.get(Math.min(1 + talks, later.size() - 1)));
        }
    }

    /**
     * MEWO on the table (event 3): how she stares (more and more afraid each time), "Do you want to cut open MEWO?";
     * each yes asks again, the seventh cuts her open (GEN_stab), for good: "You cut open MEWO."
     */
    private static void mewo(ServerPlayer player, BlackSpaceSequence sequence, BlackSpaceSequence.Event event) {
        if (progress(player).mewoCut()) {
            say(player, event.after() != null ? event.after().lines() : List.of());
            return;
        }
        int yes = MEWO_YES.getOrDefault(player.getUUID(), 0);
        String[] stare = event.stares().get(Math.min(yes, event.stares().size() - 1));
        BlackSpaceSequence.Ask asked = event.ask();
        String[] question = event.question() != null ? event.question() : stare;
        PacketDistributor.sendToPlayer(player, new DialoguePayload(List.of(line(stare)), Optional.of(new DialoguePayload.Ask(line(question),
                asked != null ? asked.choices() : List.of(), List.of(1), List.of(), event.key(sequence.map())))));
    }

    /**
     * A way out ridden first (RAFT's raft down RAFT STUMP's river: BlackSpaceScene plays it), OMORI watching from the
     * river's south bank as OMORI's screen shows it, down it twice (BASIL along, then beheaded); then its arrival, the
     * raft coming in to the landing of the sequence's own map, OMORI left standing there (or, with no arrival, back to
     * the room). Each part once its player has seen it all (RideOverPayload: it starts only once the map is in and
     * nothing is said, and waits on what is said in it), or, should that never come, well after it should have.
     */
    private static void ride(ServerPlayer player, BlackSpaceSequence sequence) {
        BlackSpaceSequence.Ride ride = sequence.ride();
        FOLLOWING.remove(player.getUUID());
        RIDING.put(player.getUUID(), new int[]{sequence.index(), 0});
        Headspace.go(player, ride.map(), ride.watch()[0], ride.watch()[1], 8);
        PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.RIDE, new Vec3(sequence.map(), 0, 0)));
        later(player, ride.ends() / 3 + RIDE_LATEST, () -> rideOver(player, 0));
    }

    /** Who is on a ride: which sequence's, and how far (0 the ride, 1 its arrival). */
    private static final Map<UUID, int[]> RIDING = new HashMap<>();
    /** A ride's end at the latest (ticks after the raft should be at the river's far end): its player never said. */
    private static final int RIDE_LATEST = 120 * 20, ARRIVAL_LATEST = 60 * 20;
    /** Its screen black so long (ticks) after the ride, before the room. */
    private static final int RIDE_AFTER = 10;

    /**
     * The ride going down its river again (RideBackPayload): OMORI back to where it is watched from first, under its
     * camera (on its own, the client would have him jump there: not taken as moving).
     */
    public static void rideBack(ServerPlayer player) {
        int[] riding = RIDING.get(player.getUUID());
        if (riding == null || riding[1] != 0 || !player.isAlive() || !inSequences(player.level())) {
            return;
        }
        BlackSpaceSequence.Ride ride = BlackSpaceSequence.ALL.get(riding[0]).ride();
        if (Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == ride.map()) {
            Headspace.go(player, ride.map(), ride.watch()[0], ride.watch()[1], 8);
        }
    }

    /** This part of the ride played to its end (RideOverPayload): on to the next. */
    public static void rideOver(ServerPlayer player) {
        int[] riding = RIDING.get(player.getUUID());
        if (riding != null) {
            rideOver(player, riding[1]);
        }
    }

    /** That part of the ride over (or no longer waited for): on to its arrival, or back to the room; once. */
    private static void rideOver(ServerPlayer player, int part) {
        int[] riding = RIDING.get(player.getUUID());
        if (riding == null || riding[1] != part || !player.isAlive() || !inSequences(player.level())) {
            return;
        }
        BlackSpaceSequence sequence = BlackSpaceSequence.ALL.get(riding[0]);
        BlackSpaceSequence.Ride ride = sequence.ride();
        if (part == 0 && ride.arrival() != null && ride.landing() != null) {
            // On to the landing, the raft coming in.
            riding[1] = 1;
            Headspace.go(player, ride.arrival().map(), ride.landing()[0], ride.landing()[1], ride.landing()[2]);
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.RIDE, new Vec3(sequence.map(), 1, 0)));
            later(player, ARRIVAL_LATEST, () -> rideOver(player, 1));
            return;
        }
        RIDING.remove(player.getUUID());
        if (ride.arrival() == null) {
            later(player, RIDE_AFTER, () -> {
                if (player.isAlive() && inSequences(player.level())) {
                    backToRoom(player, false);
                }
            });
        }
        // (Else OMORI is on the landing: his to walk on from there.)
    }

    /** For tests: whether the player is on a ride still. */
    public static boolean riding(ServerPlayer player) {
        return RIDING.containsKey(player.getUUID());
    }

    /** For tests: the ride of that sequence, now (as the raft's yes does). */
    public static void rideNow(ServerPlayer player, int sequenceIndex) {
        ride(player, BlackSpaceSequence.ALL.get(sequenceIndex));
    }

    /** A question the server answers (DialogueChoicePayload): MEWO's. */
    public static void answered(ServerPlayer player, String eventKey, int choice) {
        if (eventKey.equals(FACE_STRANGER)) {
            toFace(player, choice == 0);
            return;
        }
        int map;
        try {
            map = Integer.parseInt(eventKey.substring(0, eventKey.indexOf(':')));
        } catch (RuntimeException e) {
            return;
        }
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(map);
        BlackSpaceSequence.Event event = sequence == null ? null
                : sequence.events().stream().filter(e -> e.key(map).equals(eventKey)).findFirst().orElse(null);
        if (event != null && event.exit() && event.ask() != null) {
            // Yes, to go (RAFT's raft): away, back to the room, once the key is held.
            if (choice == 0 && progress(player).keyFound(sequence.index())) {
                later(player, 30, () -> {
                    if (player.isAlive() && inSequences(player.level())) {
                        if (sequence.ride() != null) {
                            ride(player, sequence);
                        } else {
                            backToRoom(player, false);
                        }
                    }
                });
            }
            return;
        }
        if (event != null && event.stares().isEmpty() && event.ask() != null && event.after() != null) {
            // Answered taking it (SNOWY HILL's FLOWER CROWN): what it is after, from then on.
            if (!event.ask().ends().contains(choice)) {
                SWITCHED.computeIfAbsent(player.getUUID(), u -> new HashSet<>()).add(eventKey);
                PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.SWITCHED,
                        new Vec3(map, event.x(), event.y())));
            }
            return;
        }
        if (event == null || event.stares().isEmpty() || progress(player).mewoCut() || choice != 0) {
            return;
        }
        int yes = MEWO_YES.merge(player.getUUID(), 1, Integer::sum);
        if (yes < event.stares().size()) {
            mewo(player, sequence, event);
            return;
        }
        // The seventh: (60 frames) GEN_stab, her drawing cut open, (180 frames) "You cut open MEWO." For good.
        MEWO_YES.remove(player.getUUID());
        set(player, progress(player).withMewoCut());
        later(player, 24, () -> player.playNotifySound(ModSounds.DEFEAT_SELF_STAB.value(), SoundSource.PLAYERS, 0.9F, 1));
        later(player, 28, () -> {
            SWITCHED.computeIfAbsent(player.getUUID(), u -> new HashSet<>()).add(eventKey);
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.SWITCHED,
                    new Vec3(map, event.x(), event.y())));
        });
        later(player, 88, () -> say(player, event.after() != null ? event.after().lines() : List.of()));
    }

    // ---------------------------------------------------------------- SPIDER

    /**
     * Where each player is in SPIDER's scene: {stage (0 BASIL in the web, 1 along, 2 left behind, 3 eaten), chatter said,
     * next (game time), spiders on him, their places passed (bits), what he says left behind said}.
     */
    private static final Map<UUID, long[]> SPIDER = new HashMap<>();
    private static final int SPIDER_STATE = 6;
    /** BASIL's chatter: the first after 600 frames, then every 15 seconds and the time to read it. */
    private static final int CHATTER_FIRST = 200, CHATTER_EVERY = 360;
    /** What he says next not before so long after one more spider comes onto him (OMORI's 200 frames). */
    private static final int AFTER_SPIDER = 67;
    /** Left behind: each time he says something so long after the last (looking round, OMORI backing away). */
    private static final int LEFT_EVERY = 60;
    /** "Umm... OMORI? Aren't you forgetting someone?" */
    private static final String[] FORGETTING = {"blackspace.omori.speaker.basil", "blackspace.omori.black_space_rev.message_269"};

    /**
     * SPIDER's web (event 3), used: cut (OMORI's knife), gone; BASIL out of it, "Phew... ... Lead the way, OMORI!", along
     * with OMORI from then on. Its blocks (event 21...), while he is still in the web: "Umm... OMORI? Aren't you forgetting
     * someone?", OMORI back a step.
     */
    private static void spider(ServerPlayer player, BlackSpaceSequence sequence, BlackSpaceSequence.Event event) {
        long[] at = SPIDER.computeIfAbsent(player.getUUID(), u -> new long[SPIDER_STATE]);
        if (event.name().equals("Block")) {
            if (at[0] == 0) {
                say(player, List.<String[]>of(FORGETTING));
                // (OMORI's "Move Up": a tile north.)
                player.connection.teleport(player.getX(), player.getY(), player.getZ() - 2, player.getYRot(), player.getXRot());
            }
            return;
        }
        if (at[0] != 0) {
            return;
        }
        player.playNotifySound(ModSounds.SKILL_STAB.value(), SoundSource.PLAYERS, 0.9F, 1);
        Set<String> switched = SWITCHED.computeIfAbsent(player.getUUID(), u -> new HashSet<>());
        switched.add(event.key(sequence.map()));
        PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.SWITCHED,
                new Vec3(sequence.map(), event.x(), event.y())));
        say(player, sequence.spider().freed());
        sequence.events().stream().filter(e -> e.name().equals("Basil")).findFirst().ifPresent(basil -> {
            switched.add(basil.key(sequence.map()));
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.FOLLOW_ALONG,
                    new Vec3(sequence.map(), basil.x(), basil.y())));
        });
        at[0] = 1;
        at[1] = 0;
        at[2] = player.level().getGameTime() + CHATTER_FIRST;
    }

    /**
     * BASIL along with OMORI: one more spider onto him at each of their places OMORI comes within 2 tiles of (OMORI's
     * Activation Square); his chatter in turn, after the first two each once one more is on him. All of them on him: he
     * stops there, left behind, saying what he says a little at a time; then they eat him (BlackSpaceClient).
     */
    private static void spiderTick(ServerPlayer player, BlackSpaceSequence sequence) {
        long[] at = SPIDER.get(player.getUUID());
        BlackSpaceSequence.Spider spider = sequence.spider();
        if (at == null || spider == null || at[0] != 1 && at[0] != 2) {
            return;
        }
        long now = player.level().getGameTime();
        if (at[0] == 1) {
            double tx = Headspace.tileX(sequence.map(), player.getX()), ty = Headspace.tileY(sequence.map(), player.getZ());
            for (int i = 0; i < spider.steps().size(); i++) {
                BlackSpaceSequence.SpiderStep step = spider.steps().get(i);
                if ((at[4] & 1L << i) != 0 || Math.max(Math.abs(tx - step.x() - 0.5), Math.abs(ty - step.y() - 0.5)) > 2) {
                    continue;
                }
                at[4] |= 1L << i;
                at[3]++;
                at[2] = Math.max(at[2], now + AFTER_SPIDER);
                PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.SPIDERS,
                        new Vec3(at[3], i, 0)));
            }
        }
        if (now < at[2]) {
            return;
        }
        List<List<String[]>> chatter = spider.chatter();
        if (at[0] == 1 && at[1] < chatter.size()) {
            // ("There's so many spiders here all of a sudden...": from the third, one more spider each.)
            if (at[1] >= 2 && at[3] < at[1] - 1) {
                return;
            }
            say(player, chatter.get((int) at[1]++));
            at[2] = now + CHATTER_EVERY;
            return;
        }
        if (at[0] == 1) {
            if (at[3] < spider.steps().size()) {
                return;
            }
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.STAY, Vec3.ZERO));
            at[0] = 2;
            at[5] = 0;
        }
        if (at[5] < spider.left().size()) {
            say(player, spider.left().get((int) at[5]++));
            at[2] = now + LEFT_EVERY;
        } else {
            // (Once what he said is over: see BlackSpaceClient.)
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.EATEN, Vec3.ZERO));
            at[0] = 3;
        }
    }

    /** For tests: BASIL's next words now. */
    public static void hurrySpider(Player player) {
        long[] at = SPIDER.get(player.getUUID());
        if (at != null) {
            at[2] = 0;
        }
    }

    /** For tests: where the player is in SPIDER's scene (stage), or -1. */
    public static int spiderStage(Player player) {
        long[] at = SPIDER.get(player.getUUID());
        return at == null ? -1 : (int) at[0];
    }

    /** For tests: how many spiders are on BASIL (SPIDER's scene), or -1. */
    public static int spidersOn(Player player) {
        long[] at = SPIDER.get(player.getUUID());
        return at == null ? -1 : (int) at[3];
    }

    /** "You got a KEY." */
    private static final String[] KEY_LINE = {"", "blackspace.omori.dw_map_of_truth.message_53"};

    /** One of what the BLACK KEY is in there (WATERMELON's melons: the last broken) that player has not broken yet, or null. */
    @Nullable
    public static String keyIn(Player player, BlackSpaceSequence sequence) {
        Set<String> switched = SWITCHED.getOrDefault(player.getUUID(), Set.of());
        return sequence.events().stream().filter(e -> e.name().equals(sequence.keyIn())).map(e -> e.key(sequence.map()))
                .filter(k -> !switched.contains(k)).findFirst().orElse(null);
    }

    /** Whether a player is where STAB is its way out (CAT DISSECTION): there at any time, back to BLACK SPACE's room. */
    public static boolean stabWayOut(Player player) {
        return inSequences(player.level()) && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == CAT_DISSECTION;
    }

    /** STABbed itself there: back in BLACK SPACE's room (where it gets up), its BLACK KEY with it. */
    public static void stabbedOut(ServerPlayer player) {
        MEWO_YES.remove(player.getUUID());
        backToRoom(player, false);
    }

    /** What goes along with a player in a sequence (on that map), and when it next says its lines (game time). */
    private record Following(int map, BlackSpaceSequence.Event event, long next) {
    }

    private static final Map<UUID, Following> FOLLOWING = new HashMap<>();
    /** When each player next hears what is said again and again where it is ("map:x,y" -> game time). */
    private static final Map<UUID, Map<String, Long>> REPEATING = new HashMap<>();
    /** Time given to read a line before the next wait starts (ticks). */
    private static final int READING = 60;

    /**
     * What is said again and again on a sequence's map (its parallel events: the line for how far OMORI has gone), and
     * by what goes along with OMORI; neither once OMORI is elsewhere.
     */
    private static void repeat(ServerPlayer player, BlackSpaceSequence sequence, float x) {
        long now = player.level().getGameTime();
        Following following = FOLLOWING.get(player.getUUID());
        if (following != null && following.map() != sequence.map()) {
            FOLLOWING.remove(player.getUUID());
        } else if (following != null && now >= following.next() && !following.event().quiet()) {
            say(player, following.event().lines());
            FOLLOWING.put(player.getUUID(), new Following(following.map(), following.event(), now + following.event().follows() / 3 + READING));
        }
        Map<String, Long> next = REPEATING.computeIfAbsent(player.getUUID(), u -> new HashMap<>());
        String map = sequence.map() + ":";
        next.keySet().removeIf(k -> !k.startsWith(map));
        for (BlackSpaceSequence.Event event : sequence.events()) {
            if (event.trigger() != 4 || event.every() <= 0 || event.lines().isEmpty()) {
                continue;
            }
            long at = next.computeIfAbsent(event.key(sequence.map()), k -> now + event.every() / 3);
            if (now < at) {
                continue;
            }
            int stage = 0;
            for (int column : event.stages()) {
                if (x >= column) {
                    stage++;
                }
            }
            List<String[]> lines = event.counter() != 0
                    ? java.util.Collections.singletonList(event.lines().get(Math.min(stage, event.lines().size() - 1))) : event.lines();
            say(player, lines);
            next.put(event.key(sequence.map()), now + event.every() / 3 + READING);
        }
    }

    /** Whether that event has been used by that player (it is what it is after). */
    public static boolean switched(Player player, int map, BlackSpaceSequence.Event event) {
        Set<String> switched = SWITCHED.get(player.getUUID());
        return switched != null && switched.contains(event.key(map));
    }

    /** Which stage of what it is after that event is at for that player (0: not used yet; 1: its after; 2: its next...). */
    public static int stage(Player player, int map, BlackSpaceSequence.Event event) {
        return stage(SWITCHED.get(player.getUUID()), map, event);
    }

    /** Whether all there is to use there that is something else after has been used by that player (TWOSIDE's mirrors broken). */
    public static boolean allSwitched(Player player, BlackSpaceSequence sequence) {
        return sequence.events().stream().filter(e -> e.after() != null).allMatch(e -> switched(player, sequence.map(), e));
    }

    private static int stage(@Nullable Set<String> switched, int map, BlackSpaceSequence.Event event) {
        if (switched == null || event.after() == null || !switched.contains(event.key(map))) {
            return 0;
        }
        int stage = 1;
        while (switched.contains(event.key(map, stage + 1))) {
            stage++;
        }
        return stage;
    }

    private static void say(ServerPlayer player, List<String[]> lines) {
        say(player, lines, null);
    }

    private static void say(ServerPlayer player, List<String[]> lines, @Nullable BlackSpaceSequence.Ask ask) {
        say(player, lines, ask, null);
    }

    /** Lines said to the player, one after the other (its message box waits for it), then maybe a question (its answer sent back for that event, if any). */
    private static void say(ServerPlayer player, List<String[]> lines, @Nullable BlackSpaceSequence.Ask ask, @Nullable String answerTo) {
        if (!lines.isEmpty() || ask != null) {
            Optional<DialoguePayload.Ask> asked = Optional.ofNullable(ask).map(a -> answerTo == null
                    ? new DialoguePayload.Ask(line(a.question()), a.choices(), a.ends(), a.replies().stream().map(BlackSpace::line).toList())
                    : new DialoguePayload.Ask(line(a.question()), a.choices(), a.ends(), a.replies().stream().map(BlackSpace::line).toList(), answerTo));
            PacketDistributor.sendToPlayer(player, new DialoguePayload(lines.stream().map(BlackSpace::line).toList(), asked));
        }
    }

    private static DialoguePayload.Line line(String[] line) {
        return new DialoguePayload.Line(line[0], line[1]);
    }

    /** Whether that player has seen the sequence's scene (PLAYGROUND's). */
    public static boolean sceneSeen(ServerPlayer player, BlackSpaceSequence sequence) {
        Set<String> switched = SWITCHED.getOrDefault(player.getUUID(), Set.of());
        return sequence.events().stream().anyMatch(e -> e.scene() != null && switched.contains(e.key(sequence.map())));
    }

    /** For tests: its scene counted as seen by that player. */
    public static void seeScene(ServerPlayer player, BlackSpaceSequence sequence) {
        sequence.events().stream().filter(e -> e.scene() != null).forEach(e ->
                SWITCHED.computeIfAbsent(player.getUUID(), u -> new HashSet<>()).add(e.key(sequence.map())));
    }

    /** The sequence's BLACK KEY that player's from now on. */
    public static void keyHad(ServerPlayer player, BlackSpaceSequence sequence) {
        set(player, progress(player).withKeyFound(sequence.index()));
    }

    /** Whether the sequence's BLACK KEY is still there for that player. */
    public static boolean keyThere(BlackSpaceProgress progress, BlackSpaceSequence sequence) {
        return sequence.key() != null && !progress.keyFound(sequence.index());
    }

    private static boolean near(float x, float y, int[] tile, float reach) {
        float dx = x - (tile[0] + 0.5F), dy = y - (tile[1] + 0.5F);
        return dx * dx + dy * dy < reach * reach;
    }

    /** A KEY not one of its sequences' (the RECITAL STAGE's hall's, stairs/HandStairs): had as theirs are, its sound and its words, then {@code also}. */
    public static void gotKey(ServerPlayer player, String also) {
        keySound(player);
        say(player, List.of(KEY_LINE, new String[]{"", also}));
    }

    /** SE_key_drop (pitch 80), as CE 230. */
    private static void keySound(ServerPlayer player) {
        player.playNotifySound(ModSounds.BLACK_SPACE_KEY.value(), SoundSource.PLAYERS, 0.9F, 0.8F);
    }

    /** Only that player hears it (each has its own way through). */
    private static void heard(ServerPlayer player, Holder<SoundEvent> sound) {
        player.playNotifySound(sound.value(), SoundSource.BLOCKS, 0.9F, 1);
    }

    // ---------------------------------------------------------------- events

    /** However a player gets there: the room is there, everyone is NEUTRAL again (as in WHITE SPACE). */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
            if (event.getTo() == LEVEL) {
                ensureRoom(player.serverLevel());
                EmotionUtil.setAndSync(player, Emotion.NEUTRAL);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
            if (isIn(player.level())) {
                ensureRoom(player.serverLevel());
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ENTERING.remove(event.getEntity().getUUID());
        COMING.remove(event.getEntity().getUUID());
        ASKED.remove(event.getEntity().getUUID());
        FACING.remove(event.getEntity().getUUID());
        AUTORUN.remove(event.getEntity().getUUID());
        TOUCHED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().getLevel(LEVEL);
        if (level != null) {
            ensureRoom(level);
        }
    }

    /** For tests: whether the player is on its way through a door. */
    public static boolean entering(ServerPlayer player) {
        return ENTERING.containsKey(player.getUUID());
    }

    /** For tests: the tile middle of a sequence's spot (key, hand) in blocks. */
    public static Vec3 tileCentre(int map, int[] tile) {
        HsWorld.Placement at = HsWorld.placement(map);
        return new Vec3(at.blockX(tile[0]) + 1, at.y() + 1 + 2 * Headspace.map(map).level(tile[0], tile[1]), at.blockZ(tile[1]) + 1);
    }
}
