package com.omori.omorimod.recycle;

import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** The RECYCLING MACHINE's block that draws it (the rest of where it stands: HsBlock RECYCLE, solid, used the same). */
public class RecycleMachineBlock extends HsBlock implements EntityBlock {

    public RecycleMachineBlock(Properties properties) {
        super(properties, Kind.RECYCLE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RecycleMachineBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() && type == HeadspaceBlocks.RECYCLE_MACHINE_ENTITY.get()
                ? (l, pos, s, machine) -> RecycleMachineBlockEntity.clientTicker.accept(l, (RecycleMachineBlockEntity) machine) : null;
    }
}
