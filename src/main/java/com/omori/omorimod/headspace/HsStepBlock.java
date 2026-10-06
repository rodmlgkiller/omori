package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Half a stair of OMORI's stairs (they go up north): its south half half a block high, its north half whole. */
public class HsStepBlock extends HsBlock {

    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 8, 16, 8, 16), Block.box(0, 0, 0, 16, 16, 8));

    public HsStepBlock(Properties properties) {
        super(properties, false);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
