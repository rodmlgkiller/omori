package com.omori.omorimod.whitespace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only there so a renderer can draw the block's OMORI sprite (see WhiteSpaceObjectBlock). */
public class WhiteSpaceObjectBlockEntity extends BlockEntity {

    public WhiteSpaceObjectBlockEntity(BlockPos pos, BlockState state) {
        super(WhiteSpaceBlocks.OBJECT_ENTITY.get(), pos, state);
    }

    public WhiteSpaceObject object() {
        return getBlockState().getBlock() instanceof WhiteSpaceObjectBlock block ? block.object() : WhiteSpaceObject.LAPTOP;
    }
}
