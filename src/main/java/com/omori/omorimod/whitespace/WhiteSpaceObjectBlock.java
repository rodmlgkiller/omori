package com.omori.omorimod.whitespace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * One of WHITE SPACE's things (see WhiteSpaceObject), facing the way it was placed (towards whoever placed it). Its
 * block entity's renderer draws the OMORI picture; using it shows OMORI's line for it in OMORI's message box (MEWO
 * meows, with its name). The WHITE DOOR also places its invisible top half.
 */
public class WhiteSpaceObjectBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final int MEOWS = 6;

    private final WhiteSpaceObject object;

    public WhiteSpaceObjectBlock(WhiteSpaceObject object, Properties properties) {
        super(properties);
        this.object = object;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    public WhiteSpaceObject object() {
        return object;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return object.shape(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return object.solid() ? object.shape(state.getValue(FACING)) : Shapes.empty();
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WhiteSpaceObjectBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            String key = "whitespace." + OmoriMod.MOD_ID + "." + object.id();
            if (object == WhiteSpaceObject.MEWO) {
                level.playSound(null, pos, ModSounds.WHITE_SPACE_MEOW.value(), SoundSource.NEUTRAL, 1, 1);
                OmoriMessages.show(serverPlayer, getName(), Component.translatable(key + "." + level.getRandom().nextInt(MEOWS)));
            } else {
                OmoriMessages.show(serverPlayer, Component.translatable(key));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // ---------------------------------------------------------------- placing; the WHITE DOOR's top half

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (object == WhiteSpaceObject.WHITE_DOOR && !context.getLevel().getBlockState(context.getClickedPos().above()).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (object == WhiteSpaceObject.WHITE_DOOR) {
            level.setBlock(pos.above(), WhiteDoorTopBlock.facing(state.getValue(FACING)), Block.UPDATE_ALL);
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
