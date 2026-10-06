package com.omori.omorimod.whitespace;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.KnifeFallPayload;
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
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.EnumSet;
import java.util.Set;

/**
 * OMORI's start in WHITE SPACE (OmoriSource map 87): looking at the LAPTOP, MEWO, the TISSUE BOX and the SKETCHBOOK
 * (the first time each, variable 101) until, after the fourth, the SHINY KNIFE falls somewhere ("Something fell
 * nearby."); the omori player has to find it (without it, it has no knife there, and the WHITE DOOR says "You can't
 * leave without a weapon."). Each player has its own story (WhiteSpaceProgress); only omori players live it.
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
     * random spot this far from the middle, or that tile (in the room's layout) after MEWO.
     */
    private static final int KNIFE_MIN_DISTANCE = 16, KNIFE_MAX_DISTANCE = 48;
    private static final BlockPos KNIFE_AFTER_MEWO = new BlockPos((25 - 28) * WhiteSpace.TILE, 1, (40 - 27) * WhiteSpace.TILE);

    private WhiteSpaceStory() {
    }

    public static WhiteSpaceProgress progress(ServerPlayer player) {
        return player.getData(ModAttachments.WHITE_SPACE_PROGRESS);
    }

    /** An omori player in WHITE SPACE who hasn't found its knife yet: it has none there. */
    public static boolean withoutKnife(ServerPlayer player) {
        return WhiteSpace.isIn(player.level()) && JuiceUtil.isOmori(player) && !progress(player).knifeFound();
    }

    /** Using one of WHITE SPACE's things. */
    public static void use(ServerPlayer player, WhiteSpaceObject object, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        boolean omori = JuiceUtil.isOmori(player);
        WhiteSpaceProgress progress = progress(player);
        switch (object) {
            case MEWO -> {
                level.playSound(null, pos, ModSounds.WHITE_SPACE_MEOW.value(), SoundSource.NEUTRAL, 0.9F, 1);
                OmoriMessages.show(player, level.getBlockState(pos).getBlock().getName(),
                        Component.translatable(KEY + "mewo." + progress.meows() % MEOWS));
                progress = progress.withNextMeow();
            }
            case WHITE_DOOR -> OmoriMessages.show(player, Component.translatable(KEY
                    + (omori && !progress.knifeFound() ? "no_weapon" : "white_door")));
            case KNIFE -> {
                if (omori && !progress.knifeFound()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    ModSounds.playAt(player, ModSounds.ITEM_GET);
                    OmoriMessages.show(player, Component.translatable(KEY + "got_knife"));
                    progress = progress.withKnifeFound();
                } else {
                    OmoriMessages.show(player, Component.translatable(KEY + "knife"));
                }
            }
            default -> OmoriMessages.show(player, Component.translatable(KEY + object.id()));
        }
        if (omori && TO_LOOK_AT.contains(object) && !progress.hasLookedAt(object)) {
            progress = progress.withLookedAt(object);
            if (progress.lookedCount() >= WhiteSpaceProgress.THINGS_TO_LOOK_AT && !progress.knifeFallen() && !progress.knifeFound()) {
                progress = progress.withKnifeFallen();
                dropKnife(level, object == WhiteSpaceObject.MEWO);
                PacketDistributor.sendToPlayer(player, KnifeFallPayload.INSTANCE);
            }
        }
        player.setData(ModAttachments.WHITE_SPACE_PROGRESS, progress);
    }

    /** Puts the knife on the floor somewhere around the room. */
    private static void dropKnife(ServerLevel level, boolean afterMewo) {
        RandomSource random = level.getRandom();
        BlockPos pos = KNIFE_AFTER_MEWO;
        for (int tries = 0; !afterMewo && tries < 20; tries++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double distance = Mth.nextDouble(random, KNIFE_MIN_DISTANCE, KNIFE_MAX_DISTANCE);
            pos = BlockPos.containing(Math.cos(angle) * distance, 1, Math.sin(angle) * distance);
            if (level.getBlockState(pos).isAir()) {
                break;
            }
        }
        BlockState knife = WhiteSpaceBlocks.object(WhiteSpaceObject.KNIFE).defaultBlockState()
                .setValue(WhiteSpaceObjectBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
        level.setBlock(pos, knife, Block.UPDATE_ALL);
    }

    /** Starts the player's story over (/whitespace reset): the first arrival, the four things, the knife. */
    public static void reset(ServerPlayer player) {
        player.setData(ModAttachments.WHITE_SPACE_PROGRESS, WhiteSpaceProgress.NEW);
    }
}
