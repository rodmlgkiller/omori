package com.omori.omorimod.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import java.util.Set;

/**
 * OMORI's fog (TDS Map Fog's "fog1": img/overlays/fog.png, white, at 200 of 255, drifting a pixel a frame) where OMORI
 * makes it: over the EAST FOREST BRIDGE (map 101: made going onto it from either coast, taken away going back to them)
 * and the pier past it (326: still there). Its mist drifting over the screen, under the HUD; the world white further off
 * (what OMORI's screen wouldn't show), the sky behind it too (NeighborsRoomEffects). Come there at once (through a door of
 * smoke, as the bridges are gone onto; a teleport, the game opened there), all of it from the first frame: there is no
 * moment in which the place is seen without it (the user's, 2026-12-17). Walked into or out of, coming and going in a second.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ForestFog {

    /** The maps it is over. */
    public static final Set<Integer> MAPS = Set.of(101, 326);
    private static final ResourceLocation MIST = OmoriSprites.rl("textures/headspace/fog.png");
    /** Its picture (as big as OMORI's screen), drawn as big as the screen. */
    private static final int MIST_W = 640, MIST_H = 480;
    /** How much of its own opacity it is drawn with: OMORI's 200 of 255, a little less (the world seen further in 3D). */
    private static final float MIST_ALPHA = 0.6F;
    /** How fast it drifts (screens a second: a pixel a frame of OMORI's 640, at 60 frames a second). */
    private static final float DRIFT = 60F / MIST_W;
    /** The world white from so near to so far (blocks): half as far seen as it was (the user's). */
    public static final float NEAR = 1, FAR = 15;
    /** OMORI's fog's white, a touch of the forest's lilac. */
    private static final float RED = 0.95F, GREEN = 0.94F, BLUE = 0.98F;
    /** Its colour (red, green, blue): the world's further off, the sky's behind it (NeighborsRoomEffects). */
    static final float[] COLOR = {RED, GREEN, BLUE};
    /** How much of it there is (0..1), and when that was worked out (ms). */
    private static float amount;
    private static long last;
    /** Where it was worked out from (the camera, its dimension): further off now than one walks in a frame, come there at once. */
    @javax.annotation.Nullable
    private static Vec3 lastAt;
    @javax.annotation.Nullable
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> lastLevel;
    private static final double AT_ONCE = 8;
    /** How far the world was last seen through it (blocks; for tests). */
    public static float farSeen;

    private ForestFog() {
    }

    private static boolean in() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Headspace.LEVEL) {
            return false;
        }
        Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
        return MAPS.contains(Headspace.mapAt(at.x, at.y, at.z));
    }

    /**
     * How much of it there is now: more each moment in it (all of it in a second), less out of it; come there at once, all
     * of it or none from then.
     */
    public static float amount() {
        long now = Util.getMillis();
        float step = Mth.clamp((now - last) / 1000F, 0, 1);
        last = now;
        Minecraft mc = Minecraft.getInstance();
        Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
        if (lastAt == null || lastLevel != (mc.level == null ? null : mc.level.dimension()) || at.distanceToSqr(lastAt) > AT_ONCE * AT_ONCE) {
            step = 1;
        }
        lastAt = at;
        lastLevel = mc.level == null ? null : mc.level.dimension();
        amount = Mth.clamp(amount + (in() ? step : -step), 0, 1);
        return amount;
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        float a = amount();
        if (a <= 0 || event.getType() != FogType.NONE || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        event.setNearPlaneDistance(Mth.lerp(a, event.getNearPlaneDistance(), NEAR));
        event.setFarPlaneDistance(Mth.lerp(a, event.getFarPlaneDistance(), FAR));
        farSeen = event.getFarPlaneDistance();
        // (How far, every way alike: the forest's pictures' fog is by their distance from the camera, HeadspaceShaders.)
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float a = amount();
        if (a <= 0 || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        event.setRed(Mth.lerp(a, event.getRed(), RED));
        event.setGreen(Mth.lerp(a, event.getGreen(), GREEN));
        event.setBlue(Mth.lerp(a, event.getBlue(), BLUE));
    }

    /** Its mist over the screen, under the HUD: OMORI's picture as big as the screen, drifting, over and over. */
    @SubscribeEvent
    public static void onGuiRender(RenderGuiEvent.Pre event) {
        float a = amount();
        if (a <= 0) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        int dx = Math.round(Util.getMillis() / 1000F * DRIFT % 1 * w);
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, a * MIST_ALPHA);
        g.blit(MIST, dx - w, 0, w, h, 0, 0, MIST_W, MIST_H, MIST_W, MIST_H);
        g.blit(MIST, dx, 0, w, h, 0, 0, MIST_W, MIST_H, MIST_W, MIST_H);
        g.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }
}
