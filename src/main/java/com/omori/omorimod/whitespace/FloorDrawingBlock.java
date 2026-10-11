package com.omori.omorimod.whitespace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import javax.annotation.Nullable;

/**
 * A WHITE SPACE floor block (it looks like the others) under where OMORI wakes up, whose block entity draws what OMORI
 * has on the floor there: the black rectangle around OMORI's spot ([SF]WS_Floor) and the LIGHTBULB's shadow. In BLACK
 * SPACE ({@link #BLACK}) it is black, as its floor.
 */
public class FloorDrawingBlock extends Block implements EntityBlock {

    public static final BooleanProperty BLACK = BooleanProperty.create("black");

    public FloorDrawingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BLACK, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BLACK);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FloorDrawingBlockEntity(pos, state);
    }
}
