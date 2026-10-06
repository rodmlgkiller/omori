package com.omori.omorimod.neighbors;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.message.OmoriMessages;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The CAT HOLE (map 88, event 18): not a drawing on the floor but a cat-shaped window in it, through which the space
 * under the room shows. Four floor blocks, {@link #QUADRANT} 0 to 3 (top left, top right, bottom left, bottom right of
 * the tile), each only its top face with the cat cut out of it; it can be walked on.
 */
public class WindowBlock extends Block {

    public static final IntegerProperty QUADRANT = IntegerProperty.create("quadrant", 0, 3);

    public WindowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(QUADRANT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(QUADRANT);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            OmoriMessages.show(serverPlayer, Component.translatable("neighbors." + OmoriMod.MOD_ID + ".cat_hole"));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
