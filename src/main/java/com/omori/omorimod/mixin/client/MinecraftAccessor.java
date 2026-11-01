package com.omori.omorimod.mixin.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The game's own picture swapped for another a moment (client/TvFeed: the level drawn from TV GIRL's cameras into a
 * picture of its own, whatever binds the game's on the way binding that one).
 */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {

    @Mutable
    @Accessor("mainRenderTarget")
    void omori$setMainRenderTarget(RenderTarget target);
}
