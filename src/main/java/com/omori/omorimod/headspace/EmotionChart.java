package com.omori.omorimod.headspace;

import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * The EMOTION CHART, HERO's drawing of how the EMOTIONS go, lying on the way down to BASIL's crops (map 95, PATH TO BASIL
 * I, just past the crossroads: whoever goes to them passes by it). In OMORI it is HERO who gives it in this same place,
 * after the crops' HAPPY SPROUT MOLE; here he isn't with OMORI. Each OMORI finds its own there, as KITE KID's kite (seen,
 * pointed at and taken by each one for itself: client/EmotionChartClient). Taken, it goes in its POCKET's IMPORTANT things,
 * and whether to look at it at once is asked, as in OMORI (ForestStory beat "emotion_chart"); used from there, it is
 * looked at whenever OMORI wants (client/EmotionChartScreen).
 */
public final class EmotionChart {

    /** PATH TO BASIL I: the middle of the path from the crossroads to the crops, clear of its grass. */
    public static final int MAP = 95;
    private static final int TX = 25, TY = 13;
    /** Its beat of the story (ForestScenes). */
    public static final String BEAT = "emotion_chart";
    /** Lying flat there (as drawn): pointed at (and taken) by an OMORI that hasn't taken it. */
    private static final VoxelShape LYING = Block.box(0, 0, 0, 16, 2, 16);

    private EmotionChart() {
    }

    /** Where it lies (in the world). */
    public static BlockPos spot() {
        HsWorld.Placement at = HsWorld.placement(MAP);
        return new BlockPos(at.blockX(TX) + 1, at.y() + 1 + 2 * Headspace.map(MAP).level(TX, TY), at.blockZ(TY) + 1);
    }

    /** Its block in the map's (Headspace.ensureMap: as the map's other blocks, without its height). */
    static void place(Map<BlockPos, BlockState> blocks, HsWorld.Placement at, HsMap map) {
        blocks.put(new BlockPos(at.blockX(TX) + 1, 1 + 2 * map.level(TX, TY), at.blockZ(TY) + 1),
                HeadspaceBlocks.EMOTION_CHART.get().defaultBlockState());
    }

    /** Whether a player has it (in its IMPORTANT things). */
    public static boolean has(Player player) {
        return PocketUtil.get(player).count(PocketItem.EMOTION_CHART) > 0;
    }

    /** Whether it lies there for that player: an OMORI that hasn't taken it yet. */
    public static boolean there(Player player) {
        return JuiceUtil.isOmori(player) && !has(player);
    }

    /** Its block's shape for whoever asks (HsBlock): only an OMORI that hasn't taken it can point at it. */
    static VoxelShape shape(CollisionContext context) {
        return context instanceof EntityCollisionContext e && e.getEntity() instanceof Player player && there(player) ? LYING : Shapes.empty();
    }

    /** Taken: "You got an EMOTION CHART.", and whether to look at it now. */
    static void take(ServerPlayer player) {
        if (!there(player) || ForestStory.busy(player)) {
            return;
        }
        PocketUtil.add(player, PocketItem.EMOTION_CHART, 1);
        ForestStory.beat(player, BEAT);
    }
}
