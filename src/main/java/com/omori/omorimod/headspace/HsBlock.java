package com.omori.omorimod.headspace;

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

/**
 * The Vast Forest's invisible blocks (the maps' art is drawn by HeadspaceAnchor's renderer): its floor, the forest
 * and things nobody walks through, the mirror (looked at and used) and the signpost (read).
 */
public class HsBlock extends Block {

    private final boolean mirror, sign;
    /** A signpost's post: looked at and read, walked round. */
    private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10);

    public HsBlock(Properties properties, boolean mirror) {
        this(properties, mirror, false);
    }

    public HsBlock(Properties properties, boolean mirror, boolean sign) {
        super(properties);
        this.mirror = mirror;
        this.sign = sign;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return mirror ? Shapes.block() : sign ? POST : Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return sign ? POST : Shapes.block();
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
        if (!mirror && !sign) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (sign) {
                Headspace.readSign(serverPlayer);
            } else {
                Headspace.useMirror(serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
