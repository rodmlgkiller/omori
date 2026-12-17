package com.omori.omorimod.rift;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The water of the sea's GLITCH RIFTS (SeaRift): a fluid of their own that looks as HEADSPACE's beach's water
 * (client/SeaWaterClient, tools/deepwell/SeaWater.java) and is, in everything else, Minecraft's water: its fluid type is
 * water's, it is among the waters (data/minecraft/tags/fluid/water.json) and it flows as it does, being one of its
 * classes. Swum and drowned in, sailed, fished in, putting fires out, making stone of lava, taken in buckets and bottles (as plain
 * water: nothing of a rift is kept once it is gone).
 */
public final class SeaWater {

    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, OmoriMod.MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OmoriMod.MOD_ID);

    public static final DeferredHolder<Fluid, Source> SOURCE = FLUIDS.register("headspace_sea", Source::new);
    public static final DeferredHolder<Fluid, Flowing> FLOWING = FLUIDS.register("flowing_headspace_sea", Flowing::new);
    public static final DeferredBlock<LiquidBlock> BLOCK = BLOCKS.register("headspace_sea",
            () -> new LiquidBlock(SOURCE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)));

    private SeaWater() {
    }

    /** Whether that is this water (still or flowing). */
    public static boolean is(FluidState state) {
        return same(state.getType());
    }

    private static boolean same(Fluid fluid) {
        return fluid instanceof Source || fluid instanceof Flowing;
    }

    private static BlockState block(int legacyLevel) {
        return BLOCK.get().defaultBlockState().setValue(LiquidBlock.LEVEL, legacyLevel);
    }

    public static class Source extends WaterFluid.Source {
        @Override
        public Fluid getFlowing() {
            return FLOWING.get();
        }

        @Override
        public Fluid getSource() {
            return SOURCE.get();
        }

        @Override
        public boolean isSame(Fluid fluid) {
            return same(fluid);
        }

        @Override
        public BlockState createLegacyBlock(FluidState state) {
            return block(getLegacyLevel(state));
        }

        @Override
        public FluidType getFluidType() {
            return NeoForgeMod.WATER_TYPE.value();
        }
    }

    public static class Flowing extends WaterFluid.Flowing {
        @Override
        public Fluid getFlowing() {
            return FLOWING.get();
        }

        @Override
        public Fluid getSource() {
            return SOURCE.get();
        }

        @Override
        public boolean isSame(Fluid fluid) {
            return same(fluid);
        }

        @Override
        public BlockState createLegacyBlock(FluidState state) {
            return block(getLegacyLevel(state));
        }

        @Override
        public FluidType getFluidType() {
            return NeoForgeMod.WATER_TYPE.value();
        }
    }
}
