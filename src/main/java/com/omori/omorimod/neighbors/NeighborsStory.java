package com.omori.omorimod.neighbors;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.WhiteSpaceActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlock;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlockEntity;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Using NEIGHBOR'S ROOM's things (map 88's events, texts in 02_map_neighborsroom): most just say what they are; the
 * toaster makes TOAST (event 13: "Would you like to make toast?"); SNAKE gives OMORI its allowance once a day
 * (event 35: 50 CLAMS, "Going out, OMORI?"); the door up the stairs goes out to the Vast Forest's stump; WHITE SPACE's
 * door at the bottom of the room goes back there, or lets OMORI look into its keyhole (event 6).
 */
public final class NeighborsStory {

    private static final String KEY = "neighbors." + OmoriMod.MOD_ID + ".";
    /** SNAKE's allowance (variable 1001). */
    public static final int ALLOWANCE = 50;
    /** The toaster's drawings: 8, 8 frames each (see the renderer); the toaster's TOAST is there once they are done. */
    public static final int TOAST_EVENT = WhiteSpaceObjectBlockEntity.ANIMATE;

    private NeighborsStory() {
    }

    public static void use(ServerPlayer player, WhiteSpaceObject object, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        switch (object) {
            case NR_TOASTER -> {
                if (level.getBlockState(pos).getValue(WhiteSpaceObjectBlock.USED)) {
                    say(player, "toast_made");
                } else {
                    WhiteSpaceStory.play(player, Scene.TOASTER);
                }
            }
            case NR_SNAKE -> allowance(player);
            case NR_PHOTO -> say(player, "photo");
            case NR_TV -> say(player, "tv");
            case NR_HEAD -> say(player, "head");
            case NR_PRESENT -> say(player, "present");
            case NR_BLENDER -> say(player, "blender");
            case NR_BEAN -> say(player, "bean");
            case NR_BASEBALL -> say(player, "baseball");
            // (One of ABBI's pools, here and in the Vast Forest: what it says, what it brings once she is forgiven.)
            case NR_TENTACLE -> com.omori.omorimod.abyss.AbbiPools.use(player, pos);
            case NR_TOP_DOOR -> {
                level.playSound(null, pos, ModSounds.NEIGHBORS_DOOR_UNLOCK.value(), SoundSource.BLOCKS, 1, 1);
                Headspace.enterFromNeighbors(player);
            }
            // (Looked through its keyhole less than 5 minutes ago: locked, both ways.)
            case NR_EXIT_DOOR -> WhiteSpaceStory.play(player, Scene.EXIT_DOOR, !keyholeLocked(player));
            default -> {
            }
        }
    }

    private static void say(ServerPlayer player, String line) {
        OmoriMessages.show(player, Component.translatable(KEY + line));
    }

    /** SNAKE: OMORI's allowance once a (Minecraft) day, then "Waiting for something to happen?". */
    private static void allowance(ServerPlayer player) {
        Component snake = Component.translatable(KEY + "snake.name");
        long day = player.server.overworld().getDayTime() / 24000L;
        if (player.getData(ModAttachments.ALLOWANCE_DAY) == day) {
            OmoriMessages.show(player, snake, Component.translatable(KEY + "snake.waiting"));
            return;
        }
        player.setData(ModAttachments.ALLOWANCE_DAY, day);
        ClamsUtil.add(player, ALLOWANCE);
        ModSounds.playAt(player, ModSounds.ITEM_GET);
        OmoriMessages.show(player, snake, Component.translatable(KEY + "snake.allowance")
                .append("\n").append(Component.translatable(KEY + "got_clams", ALLOWANCE)));
    }

    /**
     * YES to making toast, to going back to WHITE SPACE, or to looking into the keyhole: SOMETHING the first time
     * (event 6, page 5), then the door is locked.
     */
    public static void act(ServerPlayer player, WhiteSpaceActionPayload.Action action) {
        if (!NeighborsRoom.isIn(player.level())) {
            return;
        }
        if (action == WhiteSpaceActionPayload.Action.TOAST && WhiteSpaceStory.endScene(player, Scene.TOASTER)) {
            toast(player);
        } else if (action == WhiteSpaceActionPayload.Action.BACK_TO_WHITE_SPACE && WhiteSpaceStory.endScene(player, Scene.EXIT_DOOR)) {
            if (keyholeLocked(player)) {
                WhiteSpaceStory.play(player, Scene.LOCKED);
            } else {
                NeighborsRoom.backToWhiteSpace(player);
            }
        } else if (action == WhiteSpaceActionPayload.Action.KEYHOLE && WhiteSpaceStory.endScene(player, Scene.EXIT_DOOR)) {
            if (keyholeLocked(player)) {
                WhiteSpaceStory.play(player, Scene.LOCKED);
            } else {
                player.getPersistentData().putLong(KEYHOLE_TIME, player.serverLevel().getGameTime());
                WhiteSpaceStory.play(player, Scene.KEYHOLE);
            }
        }
    }

    /** When the player last looked through the keyhole (the game's time, persistent data). */
    private static final String KEYHOLE_TIME = "omori_keyhole_time";
    /** For 5 minutes after: the keyhole and the way back to WHITE SPACE locked. */
    private static final long KEYHOLE_LOCK = 5 * 60 * 20;

    public static boolean keyholeLocked(ServerPlayer player) {
        if (!player.getPersistentData().contains(KEYHOLE_TIME)) {
            return false;
        }
        long since = player.serverLevel().getGameTime() - player.getPersistentData().getLong(KEYHOLE_TIME);
        return since >= 0 && since < KEYHOLE_LOCK;
    }

    /** For tests: the keyhole open again. */
    public static void unlockKeyhole(ServerPlayer player) {
        player.getPersistentData().remove(KEYHOLE_TIME);
    }

    /** The toaster pops (SE_Toaster, everyone near sees its drawings) and keeps its TOAST. */
    private static void toast(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (NeighborsRoom.Placement thing : NeighborsRoom.THINGS) {
            if (thing.object() != WhiteSpaceObject.NR_TOASTER) {
                continue;
            }
            BlockState state = level.getBlockState(thing.pos());
            if (!(state.getBlock() instanceof WhiteSpaceObjectBlock block) || state.getValue(WhiteSpaceObjectBlock.USED)) {
                continue;
            }
            level.setBlock(thing.pos(), state.setValue(WhiteSpaceObjectBlock.USED, true), Block.UPDATE_ALL);
            level.blockEvent(thing.pos(), block, TOAST_EVENT, 0);
            level.playSound(null, thing.pos(), ModSounds.NEIGHBORS_TOASTER.value(), SoundSource.BLOCKS, 1, 1);
        }
    }

    /** For tests and the renderer: whether the toaster's drawings were started (see WhiteSpaceObjectBlockEntity). */
    public static boolean toasting(WhiteSpaceObjectBlockEntity entity) {
        return entity.doorEvent() == TOAST_EVENT;
    }
}
