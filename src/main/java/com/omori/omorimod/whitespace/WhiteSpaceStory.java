package com.omori.omorimod.whitespace;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.neighbors.NeighborsStory;
import com.omori.omorimod.network.KnifeFallPayload;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.network.ScenePayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * OMORI's start in WHITE SPACE (OmoriSource map 87): looking at the LAPTOP (logging off), MEWO, the TISSUE BOX and the
 * SKETCHBOOK (looking inside) until, after the fourth, the SHINY KNIFE falls somewhere ("Something fell nearby."); the
 * omori player has to find it (without it, it has no knife there, and the WHITE DOOR can't be opened). Each player has
 * its own story (WhiteSpaceProgress); only omori players live it. The door, the LAPTOP, the SKETCHBOOK and the LIGHTBULB
 * are OMORI's scenes, played on the client (ScenePayload), which says what came of them
 * (SceneActionPayload).
 */
public final class WhiteSpaceStory {

    private static final String KEY = "whitespace." + OmoriMod.MOD_ID + ".";
    /** The things that count (map 87's events that add to variable 101). */
    private static final Set<WhiteSpaceObject> TO_LOOK_AT = EnumSet.of(WhiteSpaceObject.LAPTOP, WhiteSpaceObject.MEWO,
            WhiteSpaceObject.TISSUE_BOX, WhiteSpaceObject.SKETCHBOOK);
    /** MEWO's lines, one after the other (messages 4, 404, 405, 406, 407). */
    private static final int MEOWS = 5;
    /**
     * Where the knife falls: OMORI picks a random tile of its region 15, or (25, 40) when MEWO was the fourth. Here: a
     * random spot this far from the middle, or that tile (in the room's layout) after MEWO; never where the player is
     * looking.
     */
    private static final int KNIFE_MIN_DISTANCE = 16, KNIFE_MAX_DISTANCE = 48;
    private static final BlockPos KNIFE_AFTER_MEWO = new BlockPos((25 - 28) * WhiteSpace.TILE, 1, (40 - 27) * WhiteSpace.TILE);
    /** Out of sight: further than this from where the player looks (more than any field of view's half). */
    private static final double OUT_OF_VIEW_DEGREES = 100;

    /** The scene each player is in. */
    private static final Map<UUID, Scene> IN_SCENE = new HashMap<>();
    /** Whose knife is falling after MEWO. */
    private static final Set<UUID> AFTER_MEWO = new HashSet<>();
    /** Who opened the door and is going through it. */
    private static final Set<UUID> OPENED_DOOR = new HashSet<>();

    private WhiteSpaceStory() {
    }

    public static WhiteSpaceProgress progress(ServerPlayer player) {
        return player.getData(ModAttachments.WHITE_SPACE_PROGRESS);
    }

    /** An omori player in WHITE SPACE who hasn't found its knife yet: it has none there. */
    public static boolean withoutKnife(ServerPlayer player) {
        return WhiteSpace.isIn(player.level()) && JuiceUtil.isOmori(player) && !progress(player).knifeFound();
    }

    /** Using one of WHITE SPACE's things (NEIGHBOR'S ROOM's: NeighborsStory). */
    public static void use(ServerPlayer player, WhiteSpaceObject object, BlockPos pos) {
        if (object.place() == WhiteSpaceObject.Place.NEIGHBORS_ROOM) {
            NeighborsStory.use(player, object, pos);
            return;
        }
        if (com.omori.omorimod.blackspace.BlackSpace.hiddenFor(player, pos, object)) {
            // (MEWO, cut open: not there for them.)
            return;
        }
        ServerLevel level = player.serverLevel();
        WhiteSpaceProgress progress = progress(player);
        // The HANGMAN done (WELCOME TO BLACK SPACE): the LAPTOP leads there (map 87's event 3, page 6).
        if (object == WhiteSpaceObject.LAPTOP && WhiteSpace.isIn(level) && com.omori.omorimod.blackspace.BlackSpace.enterFromWhiteSpace(player)) {
            return;
        }
        Scene scene = Scene.of(object);
        if (scene != null) {
            play(player, scene);
            return;
        }
        switch (object) {
            case MEWO -> {
                level.playSound(null, pos, ModSounds.WHITE_SPACE_MEOW.value(), SoundSource.NEUTRAL, 0.9F, 1);
                OmoriMessages.show(player, level.getBlockState(pos).getBlock().getName(),
                        Component.translatable(KEY + "mewo." + progress.meows() % MEOWS));
                player.setData(ModAttachments.WHITE_SPACE_PROGRESS, progress.withNextMeow());
            }
            case KNIFE -> {
                if (JuiceUtil.isOmori(player) && !progress.knifeFound()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    ModSounds.playAt(player, ModSounds.ITEM_GET);
                    OmoriMessages.show(player, Component.translatable(KEY + "got_knife"));
                    player.setData(ModAttachments.WHITE_SPACE_PROGRESS, progress.withKnifeFound());
                } else {
                    OmoriMessages.show(player, Component.translatable(KEY + "knife"));
                }
            }
            default -> OmoriMessages.show(player, Component.translatable(KEY + object.id()));
        }
        lookedAt(player, object);
    }

    /** Plays a scene on the player's screen; what comes of it is only taken for that scene (see {@link #act}). */
    public static void play(ServerPlayer player, Scene scene) {
        IN_SCENE.put(player.getUUID(), scene);
        PacketDistributor.sendToPlayer(player, new ScenePayload(scene, !withoutKnife(player), skippable(player, scene)));
    }

    /** A scene with its own "can open" (NEIGHBOR'S ROOM's door: whether its keyhole can be looked into this time). */
    public static void play(ServerPlayer player, Scene scene, boolean canOpen) {
        IN_SCENE.put(player.getUUID(), scene);
        PacketDistributor.sendToPlayer(player, new ScenePayload(scene, canOpen, skippable(player, scene)));
    }

    /** Whether the player is in that scene; it is over for it then. */
    public static boolean endScene(ServerPlayer player, Scene scene) {
        return IN_SCENE.remove(player.getUUID(), scene);
    }

    /** What came of a scene, or of the knife falling. */
    public static void act(ServerPlayer player, SceneActionPayload.Action action) {
        if (action == SceneActionPayload.Action.MARI_APPEARS || action == SceneActionPayload.Action.MARI_FOLLOW
                || action == SceneActionPayload.Action.MARI_STAY || action == SceneActionPayload.Action.MARI_PICNIC
                || action == SceneActionPayload.Action.MARI_TALK_END || action == SceneActionPayload.Action.MARI_DELETE) {
            com.omori.omorimod.headspace.MariStory.act(player, action);
            return;
        }
        if (action == SceneActionPayload.Action.DADDY_LEAVE_BRIDGE || action == SceneActionPayload.Action.DADDY_LEAVE) {
            com.omori.omorimod.headspace.DaddyLongLegs.act(player, action);
            return;
        }
        if (action == SceneActionPayload.Action.DADDY_DEEP_WELL_LEAVE) {
            com.omori.omorimod.deepwell.DeepWellDaddy.act(player, action);
            return;
        }
        if (action == SceneActionPayload.Action.ABYSS_LEAVE || action == SceneActionPayload.Action.ABBI_FORGIVE
                || action == SceneActionPayload.Action.ABBI_KILL) {
            com.omori.omorimod.abyss.TheAbyss.act(player, action);
            return;
        }
        if (action == SceneActionPayload.Action.MARI_LEMONADE_SHOW || action == SceneActionPayload.Action.MARI_LEMONADE_BACK
                || action == SceneActionPayload.Action.MARI_MAILBOX_TAKE) {
            com.omori.omorimod.headspace.MariShop.act(player, action);
            return;
        }
        if (action == SceneActionPayload.Action.FEAR_OVERCOME || action == SceneActionPayload.Action.LADDER_OBSERVE
                || action == SceneActionPayload.Action.LADDER_FALLEN || action == SceneActionPayload.Action.LADDER_COOKIES
                || action == SceneActionPayload.Action.TV_CORD_TAKE || action == SceneActionPayload.Action.TV_CORD_PLUG) {
            com.omori.omorimod.headspace.LadderStory.act(player, action);
            return;
        }
        if (action == SceneActionPayload.Action.BLACK_SPACE_ENTER) {
            com.omori.omorimod.blackspace.BlackSpace.comeIn(player);
            return;
        }
        if (action == SceneActionPayload.Action.BLACK_DOOR_SKIP) {
            if (endScene(player, Scene.BLACK_DOOR)) {
                com.omori.omorimod.blackspace.BlackSpace.skipDoor(player);
            }
            return;
        }
        if (action == SceneActionPayload.Action.FACE_STRANGER) {
            com.omori.omorimod.blackspace.BlackSpace.faceStranger(player);
            return;
        }
        if (action == SceneActionPayload.Action.INTRO_DONE) {
            WhiteSpace.arrived(player);
            com.omori.omorimod.battle.OmoriDefeat.introDone(player);
            return;
        }
        if (action == SceneActionPayload.Action.STRANGER_FURIOUS) {
            com.omori.omorimod.headspace.Stranger.furious(player);
            return;
        }
        if (action == SceneActionPayload.Action.BASIL_FALLEN) {
            com.omori.omorimod.headspace.BasilHole.fallen(player);
            return;
        }
        if (action == SceneActionPayload.Action.CHURCH_FURIOUS) {
            com.omori.omorimod.headspace.ChurchStranger.furious(player);
            return;
        }
        if (action == SceneActionPayload.Action.CHURCH_BODY) {
            com.omori.omorimod.headspace.ChurchStranger.body(player);
            return;
        }
        if (action == SceneActionPayload.Action.CHURCH_STAGE) {
            com.omori.omorimod.headspace.ChurchStranger.toStage(player);
            return;
        }
        if (action == SceneActionPayload.Action.STRANGER_TALK) {
            com.omori.omorimod.headspace.StrangerHung.talk(player);
            return;
        }
        if (action == SceneActionPayload.Action.STRANGER_KEY) {
            com.omori.omorimod.headspace.StrangerHung.fallen(player);
            return;
        }
        if (action == SceneActionPayload.Action.PICNIC_EAT) {
            com.omori.omorimod.headspace.Headspace.picnicEaten(player);
            return;
        }
        if (action == SceneActionPayload.Action.BY_YOUR_SIDE_EAT) {
            com.omori.omorimod.headspace.ByYourSide.eaten(player);
            return;
        }
        if (action == SceneActionPayload.Action.TOAST || action == SceneActionPayload.Action.BACK_TO_WHITE_SPACE
                || action == SceneActionPayload.Action.KEYHOLE) {
            NeighborsStory.act(player, action);
            return;
        }
        if (!WhiteSpace.isIn(player.level())) {
            return;
        }
        switch (action) {
            case LOOKED -> {
                Scene scene = IN_SCENE.remove(player.getUUID());
                if (scene == Scene.LAPTOP) {
                    lookedAt(player, WhiteSpaceObject.LAPTOP);
                } else if (scene == Scene.SKETCHBOOK) {
                    lookedAt(player, WhiteSpaceObject.SKETCHBOOK);
                }
            }
            case OPEN_DOOR -> {
                if (IN_SCENE.get(player.getUUID()) == Scene.WHITE_DOOR && !withoutKnife(player)) {
                    IN_SCENE.remove(player.getUUID());
                    OPENED_DOOR.add(player.getUUID());
                    door(player.serverLevel(), WhiteSpaceObjectBlockEntity.OPEN);
                }
            }
            case WALK_IN -> {
                if (OPENED_DOOR.remove(player.getUUID())) {
                    // Through it: NEIGHBOR'S ROOM, as in OMORI (map 88).
                    ServerLevel level = player.serverLevel();
                    NeighborsRoom.arrive(player);
                    player.setData(ModAttachments.WHITE_SPACE_PROGRESS, progress(player).withLeftByDoor());
                    door(level, WhiteSpaceObjectBlockEntity.CLOSE);
                }
            }
            case KNIFE_LANDS -> {
                if (knifeToFall(player)) {
                    dropKnife(player, AFTER_MEWO.remove(player.getUUID()));
                    player.setData(ModAttachments.WHITE_SPACE_PROGRESS, progress(player).withKnifeFallen());
                }
            }
        }
    }

    /**
     * The WHITE DOOR's scene can be skipped once this player has gone out by it (the user, 2026-12-26). A world from before
     * that was noted: anything only met beyond the door says it has (its keyhole, a KEY, STRANGER). BLACK SPACE's doors:
     * whenever they play one (BlackSpace.enter).
     */
    private static boolean skippable(ServerPlayer player, Scene scene) {
        return scene == Scene.BLACK_DOOR || scene == Scene.WHITE_DOOR && (progress(player).leftByDoor() || player.getData(ModAttachments.KEYHOLE_SEEN)
                || !com.omori.omorimod.hangman.Hangman.get(player).letters().isEmpty()
                || com.omori.omorimod.headspace.Stranger.state(player) != com.omori.omorimod.headspace.Stranger.UNMET);
    }

    /** One more thing looked at; after the fourth, the knife's scene starts (it lands when its sound is heard). */
    private static void lookedAt(ServerPlayer player, WhiteSpaceObject object) {
        WhiteSpaceProgress progress = progress(player);
        if (!JuiceUtil.isOmori(player) || !TO_LOOK_AT.contains(object) || progress.hasLookedAt(object)) {
            return;
        }
        player.setData(ModAttachments.WHITE_SPACE_PROGRESS, progress.withLookedAt(object));
        if (knifeToFall(player)) {
            if (object == WhiteSpaceObject.MEWO) {
                AFTER_MEWO.add(player.getUUID());
            }
            PacketDistributor.sendToPlayer(player, KnifeFallPayload.INSTANCE);
        }
    }

    /** All four things looked at, and the knife isn't on the floor yet. */
    private static boolean knifeToFall(ServerPlayer player) {
        WhiteSpaceProgress progress = progress(player);
        return JuiceUtil.isOmori(player) && progress.lookedCount() >= WhiteSpaceProgress.THINGS_TO_LOOK_AT
                && !progress.knifeFallen() && !progress.knifeFound();
    }

    /** The WHITE DOOR opens or closes (everyone near sees it). */
    private static void door(ServerLevel level, int event) {
        BlockPos pos = WhiteSpace.ROOM.get(WhiteSpaceObject.WHITE_DOOR).pos();
        if (level.getBlockState(pos).getBlock() instanceof WhiteSpaceObjectBlock block) {
            level.blockEvent(pos, block, event, 0);
        }
    }

    /** A player who opened the door and didn't go through it (left the game, died...): it closes. */
    public static void forget(ServerPlayer player) {
        IN_SCENE.remove(player.getUUID());
        if (OPENED_DOOR.remove(player.getUUID())) {
            ServerLevel level = player.server.getLevel(WhiteSpace.LEVEL);
            if (level != null) {
                door(level, WhiteSpaceObjectBlockEntity.CLOSE);
            }
        }
    }

    /** Back in WHITE SPACE (or in the game) before the knife landed: it falls again. No scene is left open. */
    public static void resume(ServerPlayer player) {
        IN_SCENE.remove(player.getUUID());
        if (WhiteSpace.isIn(player.level()) && knifeToFall(player)) {
            PacketDistributor.sendToPlayer(player, KnifeFallPayload.INSTANCE);
        }
    }

    /** Puts the knife on the floor somewhere around the room, out of the player's sight. */
    private static void dropKnife(ServerPlayer player, boolean afterMewo) {
        ServerLevel level = player.serverLevel();
        RandomSource random = level.getRandom();
        BlockPos pos = afterMewo && outOfView(player, KNIFE_AFTER_MEWO) ? KNIFE_AFTER_MEWO : null;
        for (int tries = 0; pos == null && tries < 100; tries++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double distance = Mth.nextDouble(random, KNIFE_MIN_DISTANCE, KNIFE_MAX_DISTANCE);
            BlockPos candidate = BlockPos.containing(Math.cos(angle) * distance, 1, Math.sin(angle) * distance);
            if (level.getBlockState(candidate).isAir() && outOfView(player, candidate)) {
                pos = candidate;
            }
        }
        if (pos == null) {
            // Right behind the player.
            Vec3 behind = player.position().subtract(Vec3.directionFromRotation(0, player.getYRot()).scale(KNIFE_MIN_DISTANCE));
            pos = BlockPos.containing(behind.x, 1, behind.z);
        }
        BlockState knife = WhiteSpaceBlocks.object(WhiteSpaceObject.KNIFE).defaultBlockState()
                .setValue(WhiteSpaceObjectBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
        level.setBlock(pos, knife, Block.UPDATE_ALL);
    }

    /** Whether the spot is out of the player's sight: well to its side or behind it (seen from above). */
    public static boolean outOfView(ServerPlayer player, BlockPos pos) {
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 to = Vec3.atBottomCenterOf(pos).subtract(player.position()).multiply(1, 0, 1);
        return to.lengthSqr() > 4 && look.dot(to.normalize()) < Math.cos(Math.toRadians(OUT_OF_VIEW_DEGREES));
    }

    /** Starts the player's story over (/whitespace reset): the first arrival, the four things, the knife. */
    public static void reset(ServerPlayer player) {
        player.setData(ModAttachments.WHITE_SPACE_PROGRESS, WhiteSpaceProgress.NEW);
        player.setData(ModAttachments.KEYHOLE_SEEN, false);
        NeighborsStory.unlock(player);
        AFTER_MEWO.remove(player.getUUID());
        IN_SCENE.remove(player.getUUID());
    }
}
