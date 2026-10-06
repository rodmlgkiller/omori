package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** A floor block that draws its part of the map (16 x 16 tiles from it, see HeadspaceAnchorRenderer). */
public class HsAnchorBlock extends HsBlock implements EntityBlock {

    public HsAnchorBlock(Properties properties) {
        super(properties, false);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HsAnchorBlockEntity(pos, state);
    }
}
