package com.omori.omorimod.whitespace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The invisible top half of the WHITE DOOR (drawn whole by the bottom half), facing the same way: solid, and clicking
 * it is clicking the door.
 */
public class WhiteDoorTopBlock extends Block {

    public WhiteDoorTopBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WhiteSpaceObjectBlock.FACING, Direction.SOUTH));
    }

    public static BlockState facing(Direction facing) {
        return WhiteSpaceBlocks.WHITE_DOOR_TOP.get().defaultBlockState().setValue(WhiteSpaceObjectBlock.FACING, facing);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WhiteSpaceObjectBlock.FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return WhiteSpaceObjectBlock.hiddenFrom(context, pos.below(), WhiteSpaceObject.WHITE_DOOR) ? Shapes.empty()
                : WhiteSpaceObject.WHITE_DOOR.shape(state.getValue(WhiteSpaceObjectBlock.FACING));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(WhiteSpaceObjectBlock.FACING, rotation.rotate(state.getValue(WhiteSpaceObjectBlock.FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(WhiteSpaceObjectBlock.FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockState below = level.getBlockState(pos.below());
        return below.getBlock() instanceof WhiteSpaceObjectBlock door
                ? door.useWithoutItem(below, level, pos.below(), player, hit) : InteractionResult.PASS;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !neighbor.is(WhiteSpaceBlocks.object(WhiteSpaceObject.WHITE_DOOR))) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }
}
