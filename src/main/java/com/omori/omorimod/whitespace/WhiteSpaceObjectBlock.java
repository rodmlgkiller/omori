package com.omori.omorimod.whitespace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * One of WHITE SPACE's things (see WhiteSpaceObject). Its block entity's renderer draws the OMORI sprite; using it
 * shows OMORI's line for it (MEWO meows). The WHITE DOOR also places its invisible top half.
 */
public class WhiteSpaceObjectBlock extends Block implements EntityBlock {

    private static final int MEOWS = 6;

    private final WhiteSpaceObject object;

    public WhiteSpaceObjectBlock(WhiteSpaceObject object, Properties properties) {
        super(properties);
        this.object = object;
    }

    public WhiteSpaceObject object() {
        return object;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return object.shape();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return object.solid() ? object.shape() : Shapes.empty();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WhiteSpaceObjectBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            String key = "whitespace." + OmoriMod.MOD_ID + "." + object.id();
            if (object == WhiteSpaceObject.MEWO) {
                key += "." + level.getRandom().nextInt(MEOWS);
                level.playSound(null, pos, ModSounds.WHITE_SPACE_MEOW.value(), SoundSource.NEUTRAL, 1, 1);
            }
            player.displayClientMessage(Component.translatable(key), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // ---------------------------------------------------------------- the WHITE DOOR's top half

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (object == WhiteSpaceObject.WHITE_DOOR && !context.getLevel().getBlockState(context.getClickedPos().above()).canBeReplaced(context)) {
            return null;
        }
        return super.getStateForPlacement(context);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (object == WhiteSpaceObject.WHITE_DOOR) {
            level.setBlock(pos.above(), WhiteSpaceBlocks.WHITE_DOOR_TOP.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (object == WhiteSpaceObject.WHITE_DOOR && direction == Direction.UP && !neighbor.is(WhiteSpaceBlocks.WHITE_DOOR_TOP.get())) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }
}
