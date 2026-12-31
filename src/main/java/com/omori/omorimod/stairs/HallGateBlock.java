package com.omori.omorimod.stairs;

import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * A way of the RECITAL STAGE's shut to whoever it is not open to yet, each for themself (stairs/HandStairs): a thin
 * invisible wall across it; for all that is not a player (what is thrown, what fights there), a wall for good.
 */
public class HallGateBlock extends Block {

    public enum Way implements StringRepresentable {
        /** Down off the stage's front, between its drapes (its wall on the stage's edge, its north side): STRANGER beaten. */
        STAGE,
        /** The rest of the stage's front, its curtain: to no one. */
        DRAPES,
        /** Up the staircase at the hall's end (its wall at the hall's edge, its south side): with the KEY. */
        STAIRS;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Way> WAY = EnumProperty.create("way", Way.class);
    private static final VoxelShape NORTH = Block.box(0, 0, 0, 16, 16, 2), SOUTH = Block.box(0, 0, 14, 16, 16, 16);

    public HallGateBlock(Properties properties) {
        super(properties.dynamicShape());
        registerDefaultState(stateDefinition.any().setValue(WAY, Way.DRAPES));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WAY);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Way way = state.getValue(WAY);
        if (context instanceof EntityCollisionContext who && who.getEntity() instanceof Player player && HandStairs.open(player, way)) {
            return Shapes.empty();
        }
        return way == Way.STAIRS ? SOUTH : NORTH;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }
}
