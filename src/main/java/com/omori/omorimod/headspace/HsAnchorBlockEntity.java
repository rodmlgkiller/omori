package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Where a part of a map is drawn from: which map and part come from its position (Headspace.mapAt). */
public class HsAnchorBlockEntity extends BlockEntity {

    public HsAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(HeadspaceBlocks.ANCHOR_ENTITY.get(), pos, state);
    }
}
