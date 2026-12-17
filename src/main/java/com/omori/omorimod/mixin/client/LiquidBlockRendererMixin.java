package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.client.SeaWaterClient;
import com.omori.omorimod.rift.SeaWater;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The sea's rifts' water (rift/SeaWater) drawn with its own pictures and colour (client/SeaWaterClient): it is water to the
 * game (water's fluid type), which would draw it as such.
 */
@Mixin(LiquidBlockRenderer.class)
public abstract class LiquidBlockRendererMixin {

    @WrapOperation(method = "tesselate", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/textures/FluidSpriteCache;getFluidSprites(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)[Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private TextureAtlasSprite[] omori$seaSprites(BlockAndTintGetter level, BlockPos pos, FluidState fluid, Operation<TextureAtlasSprite[]> original) {
        return SeaWater.is(fluid) ? SeaWaterClient.sprites(pos) : original.call(level, pos, fluid);
    }

    @WrapOperation(method = "tesselate", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/extensions/common/IClientFluidTypeExtensions;getTintColor(Lnet/minecraft/world/level/material/FluidState;Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int omori$seaTint(IClientFluidTypeExtensions type, FluidState fluid, BlockAndTintGetter level, BlockPos pos, Operation<Integer> original) {
        return SeaWater.is(fluid) ? SeaWaterClient.TINT : original.call(type, fluid, level, pos);
    }
}
