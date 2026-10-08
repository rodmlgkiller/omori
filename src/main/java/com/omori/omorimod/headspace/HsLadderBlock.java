package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A ladder standing up to a map in the sky (HsWorld.SKY): climbed like Minecraft's, from its south side (its rungs
 * against its north side). Its picture is the map's (Hs.java TALL).
 */
public class HsLadderBlock extends HsBlock {

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 1);

    public HsLadderBlock(Properties properties) {
        super(properties, false);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return true;
    }
}
