package com.omori.omorimod.neighbors;

import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Invisible blocks of NEIGHBOR'S ROOM: what keeps players from falling off it (not even targeted), and the parts
 * of its big things (the door at the top of the stairs, the table) that the things' own blocks don't cover: they
 * stop players and, used, are the thing.
 */
public class RoomPartBlock extends Block {

    @Nullable
    private final WhiteSpaceObject object;
    private final VoxelShape shape;
    private final boolean targeted;

    /** @param object what using it uses (null: nothing); @param targeted whether it can be looked at and used */
    public RoomPartBlock(Properties properties, @Nullable WhiteSpaceObject object, VoxelShape shape, boolean targeted) {
        super(properties);
        this.object = object;
        this.shape = shape;
        this.targeted = targeted;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return targeted ? shape : Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (object == null) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            WhiteSpaceStory.use(serverPlayer, object, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
