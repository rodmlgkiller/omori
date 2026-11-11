package com.omori.omorimod.whitespace;

import com.omori.omorimod.blackspace.BlackSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * One of WHITE SPACE's things (see WhiteSpaceObject), facing the way it was placed (towards whoever placed it). Its
 * block entity's renderer draws the OMORI picture; using it is OMORI's story there (WhiteSpaceStory: lines in OMORI's
 * message box, the knife). The WHITE DOOR also places its invisible top half.
 */
public class WhiteSpaceObjectBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Used up (NEIGHBOR'S ROOM's toaster: TOAST made). */
    public static final BooleanProperty USED = BooleanProperty.create("used");

    private final WhiteSpaceObject object;

    public WhiteSpaceObjectBlock(WhiteSpaceObject object, Properties properties) {
        super(properties);
        this.object = object;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(USED, false));
    }

    public WhiteSpaceObject object() {
        return object;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, USED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /** What is left of one of ABBI's TENTACLES for whoever it has given to: its puddle, flat on the ground, walked over. */
    private static final VoxelShape EMPTY_PUDDLE = Block.box(0, 0, 0, 16, 0.5, 16);

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (emptyPuddle(context, pos)) {
            return EMPTY_PUDDLE;
        }
        return hiddenFrom(context, pos, object) ? Shapes.empty() : object.shape(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (emptyPuddle(context, pos)) {
            return Shapes.empty();
        }
        return object.solid() && !hiddenFrom(context, pos, object) ? object.shape(state.getValue(FACING)) : Shapes.empty();
    }

    /** One of ABBI's pools whose TENTACLE is not there for that player (abyss/AbbiPools: each has its own). */
    private boolean emptyPuddle(CollisionContext context, BlockPos pos) {
        return object == WhiteSpaceObject.NR_TENTACLE && com.omori.omorimod.abyss.AbbiPools.emptyFor(context, pos);
    }

    /** Not there for that player (BLACK SPACE: each has its own way through, see BlackSpace.hiddenFor). */
    static boolean hiddenFrom(CollisionContext context, BlockPos pos, WhiteSpaceObject object) {
        return context instanceof EntityCollisionContext entity && entity.getEntity() instanceof Player player
                && BlackSpace.hiddenFor(player, pos, object);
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

    /** The door opening and closing (block events, so everyone near sees it). */
    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        return level.getBlockEntity(pos) instanceof WhiteSpaceObjectBlockEntity entity && entity.triggerEvent(id, param);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (BlackSpace.isIn(level)) {
                BlackSpace.use(serverPlayer, object, pos, state);
            } else {
                WhiteSpaceStory.use(serverPlayer, object, pos);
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
