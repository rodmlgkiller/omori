package com.omori.omorimod.mixin.client;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The camera's eye height, eased towards its entity's each tick: set at once when the camera changes entity (CameraFix). */
@Mixin(Camera.class)
public interface CameraAccessor {

    @Accessor("eyeHeight")
    void omori$setEyeHeight(float height);

    /** Its entity until the next frame (Camera.tick eases the eye height towards that one's). */
    @Accessor("entity")
    void omori$setEntity(net.minecraft.world.entity.Entity entity);

    @Accessor("eyeHeightOld")
    void omori$setEyeHeightOld(float height);
}
