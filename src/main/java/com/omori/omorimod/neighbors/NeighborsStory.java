package com.omori.omorimod.neighbors;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.SceneActionPayload;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Using NEIGHBOR'S ROOM's things (map 88's events, texts in 02_map_neighborsroom): most just say what they are; the
 * toaster makes TOAST (event 13: "Would you like to make toast?"); SNAKE gives OMORI its allowance once a day
 * (event 35: 50 CLAMS, "Going out, OMORI?"); the door up the stairs goes out to the Vast Forest's stump; WHITE SPACE's
 * door at the bottom of the room goes back there, or, one time in five, lets OMORI look into its keyhole (event 6):
 * locked then for a while.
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
            // (No door's sound; walked into, it takes one through too: NeighborsRoom.)
            case NR_TOP_DOOR -> Headspace.enterFromNeighbors(player);
            case NR_EXIT_DOOR -> exitDoor(player);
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

    /** YES to making toast, to going back to WHITE SPACE, or looking into the keyhole: SOMETHING (event 6, page 5). */
    public static void act(ServerPlayer player, SceneActionPayload.Action action) {
        if (!NeighborsRoom.isIn(player.level())) {
            return;
        }
        if (action == SceneActionPayload.Action.TOAST && WhiteSpaceStory.endScene(player, Scene.TOASTER)) {
            toast(player);
        } else if (action == SceneActionPayload.Action.BACK_TO_WHITE_SPACE && WhiteSpaceStory.endScene(player, Scene.EXIT_DOOR)) {
            NeighborsRoom.backToWhiteSpace(player);
        } else if (action == SceneActionPayload.Action.KEYHOLE && KEYHOLE_OFFERED.contains(player.getUUID())
                && WhiteSpaceStory.endScene(player, Scene.EXIT_DOOR)) {
            KEYHOLE_OFFERED.remove(player.getUUID());
            player.setData(ModAttachments.KEYHOLE_TIME, player.serverLevel().getGameTime());
            WhiteSpaceStory.play(player, Scene.KEYHOLE);
        }
    }

    // ---------------------------------------------------------------- WHITE SPACE's door, and its keyhole

    /**
     * How often using the door offers a look into its keyhole (the user, 2027-01-01: "la opcion de mirar a traves de la ranura de la
     * puerta aparecera solo el 20% de las veces que se interactue con ella"); the other times, only the way back.
     */
    public static final float KEYHOLE_CHANCE = 0.2F;
    /**
     * For this long after looking: locked, both ways (the user, 2026-10-10: "desabilitar la opcion de volver a hacerlo por 5
     * minutos y no deberia dejar entrar al white space por ese tiempo").
     */
    public static final long KEYHOLE_LOCK = 5 * 60 * 20;

    /** Who was offered the keyhole by their last use of the door. */
    private static final Set<UUID> KEYHOLE_OFFERED = new HashSet<>();
    /** For tests: whether the next uses offer it; null: now and then, as ever. */
    @Nullable
    public static Boolean keyholeForTests;

    /**
     * WHITE SPACE's door used: what to do, its keyhole one of the choices now and then. Looked through not long ago, nothing is asked: it
     * sounds locked, and says so (the user, 2027-01-01: "una vez presionada hara que cualquier interaccion con la puerta directamente haga el
     * sonido de que esta cerrada acompañado de su mensaje").
     */
    private static void exitDoor(ServerPlayer player) {
        if (keyholeLocked(player)) {
            player.playNotifySound(ModSounds.NEIGHBORS_LOCKED_DOOR.value(), SoundSource.BLOCKS, 0.9F, 1);
            say(player, "locked");
            return;
        }
        boolean keyhole = keyholeShows(player.getRandom());
        if (keyhole) {
            KEYHOLE_OFFERED.add(player.getUUID());
        } else {
            KEYHOLE_OFFERED.remove(player.getUUID());
        }
        WhiteSpaceStory.play(player, Scene.EXIT_DOOR, keyhole);
    }

    /** Whether the keyhole is one of the choices this time. */
    public static boolean keyholeShows(RandomSource random) {
        return keyholeForTests != null ? keyholeForTests : random.nextFloat() < KEYHOLE_CHANCE;
    }

    public static boolean keyholeLocked(ServerPlayer player) {
        long looked = player.getData(ModAttachments.KEYHOLE_TIME), since = player.serverLevel().getGameTime() - looked;
        return looked >= 0 && since >= 0 && since < KEYHOLE_LOCK;
    }

    /** The door open again (its story started over: WhiteSpaceStory.reset). */
    public static void unlock(ServerPlayer player) {
        player.removeData(ModAttachments.KEYHOLE_TIME);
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
