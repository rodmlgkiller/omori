package com.omori.omorimod.whitespace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only there so a renderer can draw WHITE SPACE's floor drawings (see FloorDrawingBlock). */
public class FloorDrawingBlockEntity extends BlockEntity {

    public FloorDrawingBlockEntity(BlockPos pos, BlockState state) {
        super(WhiteSpaceBlocks.FLOOR_DRAWING_ENTITY.get(), pos, state);
    }
}
