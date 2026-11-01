package com.omori.omorimod.mixin.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * What the level is drawn with, for drawing it a second time from another camera (client/TvFeed: TV GIRL's monitors): a
 * frustum of its own kept (then the sections seen aren't worked out again for it), the sections it draws, where the
 * camera was (those worked out again once it moves), and Fabulous's targets, set aside meanwhile.
 */
@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {

    @Accessor("capturedFrustum")
    Frustum omori$capturedFrustum();

    @Accessor("capturedFrustum")
    void omori$setCapturedFrustum(Frustum frustum);

    @Accessor("frustumPos")
    Vector3d omori$frustumPos();

    @Accessor("visibleSections")
    ObjectArrayList<SectionRenderDispatcher.RenderSection> omori$visibleSections();

    @Accessor("viewArea")
    ViewArea omori$viewArea();

    @Accessor("prevCamX")
    double omori$prevCamX();

    @Accessor("prevCamX")
    void omori$setPrevCamX(double x);

    @Accessor("prevCamY")
    double omori$prevCamY();

    @Accessor("prevCamY")
    void omori$setPrevCamY(double y);

    @Accessor("prevCamZ")
    double omori$prevCamZ();

    @Accessor("prevCamZ")
    void omori$setPrevCamZ(double z);

    @Accessor("xTransparentOld")
    double omori$xTransparentOld();

    @Accessor("xTransparentOld")
    void omori$setXTransparentOld(double x);

    @Accessor("yTransparentOld")
    double omori$yTransparentOld();

    @Accessor("yTransparentOld")
    void omori$setYTransparentOld(double y);

    @Accessor("zTransparentOld")
    double omori$zTransparentOld();

    @Accessor("zTransparentOld")
    void omori$setZTransparentOld(double z);

    @Accessor("transparencyChain")
    PostChain omori$transparencyChain();

    @Accessor("transparencyChain")
    void omori$setTransparencyChain(PostChain chain);

    @Accessor("translucentTarget")
    RenderTarget omori$translucentTarget();

    @Accessor("translucentTarget")
    void omori$setTranslucentTarget(RenderTarget target);

    @Accessor("itemEntityTarget")
    RenderTarget omori$itemEntityTarget();

    @Accessor("itemEntityTarget")
    void omori$setItemEntityTarget(RenderTarget target);

    @Accessor("particlesTarget")
    RenderTarget omori$particlesTarget();

    @Accessor("particlesTarget")
    void omori$setParticlesTarget(RenderTarget target);

    @Accessor("weatherTarget")
    RenderTarget omori$weatherTarget();

    @Accessor("weatherTarget")
    void omori$setWeatherTarget(RenderTarget target);

    @Accessor("cloudsTarget")
    RenderTarget omori$cloudsTarget();

    @Accessor("cloudsTarget")
    void omori$setCloudsTarget(RenderTarget target);
}
