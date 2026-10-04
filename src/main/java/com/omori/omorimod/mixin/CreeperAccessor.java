package com.omori.omorimod.mixin;

import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** LUCKY SLICE interrupts a creeper's fuse: its swell goes back to 0 (see skill.Interruptions). */
@Mixin(Creeper.class)
public interface CreeperAccessor {

    @Accessor("swell")
    void omori$setSwell(int swell);

    @Accessor("oldSwell")
    void omori$setOldSwell(int oldSwell);
}
