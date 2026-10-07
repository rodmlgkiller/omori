package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Part of a tree's trunk (or another thing's foot) that stops players: a box in quarters of the block (from X0, Z0 to
 * X1, Z1), instead of the whole tile OMORI makes solid.
 */
public class HsTrunkBlock extends HsBlock {

    public static final IntegerProperty X0 = IntegerProperty.create("x0", 0, 3), X1 = IntegerProperty.create("x1", 1, 4),
            Z0 = IntegerProperty.create("z0", 0, 3), Z1 = IntegerProperty.create("z1", 1, 4);

    public HsTrunkBlock(Properties properties) {
        super(properties, false);
        registerDefaultState(stateDefinition.any().setValue(X0, 0).setValue(X1, 4).setValue(Z0, 0).setValue(Z1, 4));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(X0, X1, Z0, Z1);
    }

    /** The box from (x0, z0) to (x1, z1), in quarters. */
    public BlockState box(int x0, int z0, int x1, int z1) {
        return defaultBlockState().setValue(X0, x0).setValue(X1, Math.max(x0 + 1, x1)).setValue(Z0, z0).setValue(Z1, Math.max(z0 + 1, z1));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // Every state has a shape (the game asks them all): one with its ends the wrong way round is taken as
        // the box between them.
        int x0 = Math.min(state.getValue(X0), state.getValue(X1)), x1 = Math.max(state.getValue(X0), state.getValue(X1));
        int z0 = Math.min(state.getValue(Z0), state.getValue(Z1)), z1 = Math.max(state.getValue(Z0), state.getValue(Z1));
        return Block.box(x0 * 4, 0, z0 * 4, Math.max(x0 + 1, x1) * 4, 16, Math.max(z0 + 1, z1) * 4);
    }
}
