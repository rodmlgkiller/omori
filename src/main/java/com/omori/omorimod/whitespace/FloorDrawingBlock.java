package com.omori.omorimod.whitespace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * A WHITE SPACE floor block (it looks like the others) under where OMORI wakes up, whose block entity draws what OMORI
 * has on the floor there: the black rectangle around OMORI's spot ([SF]WS_Floor) and the LIGHTBULB's shadow.
 */
public class FloorDrawingBlock extends Block implements EntityBlock {

    public FloorDrawingBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FloorDrawingBlockEntity(pos, state);
    }
}
