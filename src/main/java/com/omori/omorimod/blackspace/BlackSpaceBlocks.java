package com.omori.omorimod.blackspace;

import com.omori.omorimod.OmoriMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** BLACK SPACE's floor: WHITE SPACE's, black (drawn without any shading, see its model). */
public final class BlackSpaceBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);

    public static final DeferredBlock<Block> FLOOR = BLOCKS.registerSimpleBlock("black_space_floor",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5F, 6).sound(SoundType.STONE));

    private BlackSpaceBlocks() {
    }
}
