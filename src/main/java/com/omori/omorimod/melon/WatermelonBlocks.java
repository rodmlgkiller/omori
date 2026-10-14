package com.omori.omorimod.melon;

import com.omori.omorimod.OmoriMod;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** OMORI's WATERMELONS (WatermelonBlock): the green one (SNACKS, TOYS) and the blue one (CHARMS). */
public final class WatermelonBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);

    private static BlockBehaviour.Properties melon(MapColor color) {
        // (Smashed in a moment; nothing drops but what it holds; not pushed about.)
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.3F).sound(SoundType.WOOD).noOcclusion()
                .noLootTable().pushReaction(PushReaction.BLOCK);
    }

    public static final DeferredBlock<WatermelonBlock> WATERMELON = BLOCKS.register("watermelon",
            () -> new WatermelonBlock(melon(MapColor.COLOR_LIGHT_GREEN), WatermelonBlock.Kind.ITEMS));
    public static final DeferredBlock<WatermelonBlock> CHARM_WATERMELON = BLOCKS.register("charm_watermelon",
            () -> new WatermelonBlock(melon(MapColor.COLOR_LIGHT_BLUE), WatermelonBlock.Kind.CHARMS));

    private WatermelonBlocks() {
    }
}
