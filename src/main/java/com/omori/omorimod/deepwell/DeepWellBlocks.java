package com.omori.omorimod.deepwell;

import com.mojang.serialization.MapCodec;
import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The DEEP WELL's ground (DeepWellGenerator): its sand (OMORI's DEEP WELL floor's light blue, a few pebbles) and its rock
 * (its cliffs' blues, their purple lines); nobody breaks them (WhiteSpaceRules), no items. And its generator.
 */
public final class DeepWellBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, OmoriMod.MOD_ID);

    private DeepWellBlocks() {
    }

    private static BlockBehaviour.Properties seabed(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1, 3_600_000).noLootTable().sound(sound)
                .pushReaction(PushReaction.BLOCK);
    }

    public static final DeferredBlock<Block> SAND = BLOCKS.register("deep_well_sand", () -> new Block(seabed(MapColor.COLOR_LIGHT_BLUE, SoundType.SAND)));
    public static final DeferredBlock<Block> ROCK = BLOCKS.register("deep_well_rock", () -> new Block(seabed(MapColor.COLOR_BLUE, SoundType.STONE)));

    public static final DeferredHolder<MapCodec<? extends ChunkGenerator>, MapCodec<DeepWellGenerator>> GENERATOR =
            CHUNK_GENERATORS.register("deep_well", () -> DeepWellGenerator.CODEC);
}
