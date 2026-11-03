package com.omori.omorimod.mixin.client;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import javax.annotation.Nullable;

/** The music playing now (client/GlitchFoci: put out of tune a moment). */
@Mixin(MusicManager.class)
public interface MusicManagerAccessor {

    @Nullable
    @Accessor("currentMusic")
    SoundInstance omori$currentMusic();
}
