package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tile side that can't be crossed (OMORI's arrowImpassable collision tiles: cliffs, edges): thin invisible walls on
 * the block's sides that are set, a block and a half high.
 */
public class HsEdgeBlock extends Block {

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH, EAST = BlockStateProperties.EAST,
            SOUTH = BlockStateProperties.SOUTH, WEST = BlockStateProperties.WEST;
    private static final VoxelShape N = Block.box(0, 0, 0, 16, 24, 2), E = Block.box(14, 0, 0, 16, 24, 16),
            S = Block.box(0, 0, 14, 16, 24, 16), W = Block.box(0, 0, 0, 2, 24, 16);

    public HsEdgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST);
    }

    /** The sides as OMORI's mask: 1 up (north), 2 right (east), 4 down (south), 8 left (west). */
    public BlockState withSides(int mask) {
        return defaultBlockState().setValue(NORTH, (mask & 1) != 0).setValue(EAST, (mask & 2) != 0)
                .setValue(SOUTH, (mask & 4) != 0).setValue(WEST, (mask & 8) != 0);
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
        VoxelShape shape = Shapes.empty();
        if (state.getValue(NORTH)) shape = Shapes.or(shape, N);
        if (state.getValue(EAST)) shape = Shapes.or(shape, E);
        if (state.getValue(SOUTH)) shape = Shapes.or(shape, S);
        if (state.getValue(WEST)) shape = Shapes.or(shape, W);
        return shape;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
