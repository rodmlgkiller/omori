package com.omori.omorimod.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * The camera's eye height, eased towards its entity's each tick: set at once when the camera changes entity (CameraFix).
 * Where it is, the way it looks and whose it is, set a moment (client/TvFeed: the level drawn from TV GIRL's cameras).
 */
@Mixin(Camera.class)
public interface CameraAccessor {

    @Accessor("eyeHeight")
    void omori$setEyeHeight(float height);

    /** Its entity until the next frame (Camera.tick eases the eye height towards that one's). */
    @Accessor("entity")
    void omori$setEntity(net.minecraft.world.entity.Entity entity);

    @Accessor("eyeHeightOld")
    void omori$setEyeHeightOld(float height);

    @Accessor("detached")
    void omori$setDetached(boolean detached);

    @Invoker("setPosition")
    void omori$setPosition(Vec3 at);

    @Invoker("setRotation")
    void omori$setRotation(float yaw, float pitch, float roll);
}
