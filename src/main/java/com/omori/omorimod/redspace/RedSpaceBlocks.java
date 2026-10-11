package com.omori.omorimod.redspace;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** RED SPACE's floor: there to stand on, never seen (what is under it shows through), never broken. */
public final class RedSpaceBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);

    public static final DeferredBlock<Block> FLOOR = BLOCKS.register("red_space_floor", () -> new Block(BlockBehaviour.Properties.of()
            .strength(-1, 3600000).noLootTable().noOcclusion().isViewBlocking(RedSpaceBlocks::never).isSuffocating(RedSpaceBlocks::never)
            .isValidSpawn((state, level, pos, type) -> false).sound(SoundType.GLASS).pushReaction(PushReaction.BLOCK)) {
        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }
    });

    private RedSpaceBlocks() {
    }

    private static boolean never(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }
}
