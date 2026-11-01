package com.omori.omorimod.tvgirl;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * A world entrance's flag (TV GIRL'S REMOTE EXECUTOR: tvgirl/EntranceFlags), Minesweeper's (its model:
 * tools/EntranceFlag): walked through, never broken (its strength is bedrock's, explosions and pistons can't, creative
 * players can't either: EntranceFlags.onBreak; water doesn't flow into it), taken away only by whoever set it down. Its
 * name over it (EntranceFlagBlockEntity).
 */
public class EntranceFlagBlock extends Block implements EntityBlock, LiquidBlockContainer {

    private static final VoxelShape SHAPE = Shapes.or(box(3, 0, 3, 13, 3, 13), box(7, 3, 7, 9, 15.5, 9), box(2.5, 9, 7, 7.5, 15.5, 9));

    public EntranceFlagBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EntranceFlagBlockEntity(pos, state);
    }

    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }
}
