package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.Music;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/**
 * The fears' arenas on the client (fear/FearArena): no sky, the dark all round deep blue as OMORI's hallucinations; each
 * arena its fear's music (OMORI's boss_fear_heights / spiders / drowning, as in the Vast Forest's fears); in the
 * fear of drowning's well, the water closing in and darker the deeper one is, nearly black at its bottom.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearArenaClient {

    private static final Music HEIGHTS = new Music(ModSounds.FEAR_HEIGHTS_MUSIC, 0, 0, true);
    private static final Music SPIDERS = new Music(ModSounds.FEAR_SPIDERS_MUSIC, 0, 0, true);
    private static final Music DROWNING = new Music(ModSounds.FEAR_DROWNING_MUSIC, 0, 0, true);
    /** The dark's deep blue (the hallucinations' night). */
    private static final Vec3 NIGHT = new Vec3(0x05 / 255.0, 0x08 / 255.0, 0x30 / 255.0);

    private FearArenaClient() {
    }

    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(FearArena.LEVEL.location(), new DimensionSpecialEffects(Float.NaN, false, DimensionSpecialEffects.SkyType.NONE,
                false, false) {
            @Override
            public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
                return NIGHT;
            }

            @Override
            public boolean isFoggyAt(int x, int z) {
                return true;
            }
        });
    }

    private static boolean inArena() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && FearArena.isIn(mc.level) && mc.player != null;
    }

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        if (!inArena()) {
            return;
        }
        event.setMusic(switch (FearArena.Arena.at(Minecraft.getInstance().player.getX())) {
            case HEIGHTS -> HEIGHTS;
            case SPIDERS -> SPIDERS;
            case DROWNING -> DROWNING;
        });
    }

    /** How much of the well's depth is above the camera (0 at the water's top, 1 at the bottom). */
    private static float depth(double y) {
        return Mth.clamp((float) ((141 - y) / (141 - 50)), 0, 1);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!inArena()) {
            return;
        }
        Vec3 at = event.getCamera().getPosition();
        if (event.getType() == FogType.WATER && FearArena.Arena.at(at.x) == FearArena.Arena.DROWNING) {
            // Deeper, the water closes in: 40 blocks seen at the top, 10 at the bottom.
            float far = Mth.lerp(depth(at.y), 40, 10);
            event.setNearPlaneDistance(-2);
            event.setFarPlaneDistance(far);
            event.setCanceled(true);
        } else if (event.getType() == FogType.NONE && event.getMode() == FogRenderer.FogMode.FOG_TERRAIN) {
            // The dark all round, far off.
            event.setNearPlaneDistance(event.getFarPlaneDistance() * 0.4F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!inArena()) {
            return;
        }
        Vec3 at = event.getCamera().getPosition();
        if (event.getCamera().getFluidInCamera() == FogType.WATER && FearArena.Arena.at(at.x) == FearArena.Arena.DROWNING) {
            float d = depth(at.y), keep = 1 - d * 0.75F;
            event.setRed(0.06F * keep);
            event.setGreen(0.15F * keep);
            event.setBlue(0.55F * keep);
        } else if (event.getCamera().getFluidInCamera() == FogType.NONE) {
            event.setRed((float) NIGHT.x);
            event.setGreen((float) NIGHT.y);
            event.setBlue((float) NIGHT.z);
        }
    }

    /** Whether the fear of heights' dark is drawn round the player now (in its arena). */
    public static boolean heightsDark() {
        return inArena() && FearArena.Arena.at(Minecraft.getInstance().player.getX()) == FearArena.Arena.HEIGHTS;
    }

    /**
     * The fear of heights' dark, over and under OMORI: layers of it, thicker and thicker away from the player, nothing
     * seen 5 blocks under its feet nor 5 over its head (the whole arena wide). Then SOMETHING IN THE DARK, over it.
     */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        if (heightsDark()) {
            VertexConsumer out = buffers.getBuffer(FearRenderTypes.DARK);
            Matrix4f m = event.getPoseStack().last().pose();
            double feet = mc.player.getPosition(partial).y, head = feet + mc.player.getBbHeight();
            int cx = FearArena.Arena.HEIGHTS.x;
            float x0 = (float) (cx - 13 - cam.x), x1 = (float) (cx + 14 - cam.x), z0 = (float) (-10 - cam.z), z1 = (float) (65 - cam.z);
            for (int k = 1; k <= DARK_LAYERS; k++) {
                // (Each layer lets through what is left over: after k of them, 1 - k / n of what is behind.)
                float alpha = 1F / (DARK_LAYERS + 1 - k), d = DARK_FROM + (DARK_AT - DARK_FROM) * k / DARK_LAYERS;
                layer(out, m, x0, x1, z0, z1, (float) (feet - d - cam.y), alpha);
                layer(out, m, x0, x1, z0, z1, (float) (head + d - cam.y), alpha);
            }
            buffers.endBatch(FearRenderTypes.DARK);
        }
        // (Anywhere: SOMETHING IN THE DARK's own dark, then it over it.)
        InTheDarkOverlay.draw(cam, event.getModelViewMatrix(), event.getProjectionMatrix(), partial);
        com.omori.omorimod.client.something.SomethingRenderer.drawOverTheDark(event.getPoseStack(), buffers, cam, partial);
    }

    /** The dark: how far from the player it starts, where nothing is seen any more, in how many layers. */
    private static final float DARK_FROM = 0.6F, DARK_AT = 5;
    private static final int DARK_LAYERS = 18;

    private static void layer(VertexConsumer out, Matrix4f m, float x0, float x1, float z0, float z1, float y, float alpha) {
        float r = 0x01 / 255F, g = 0x02 / 255F, b = 0x0C / 255F;
        out.addVertex(m, x0, y, z0).setColor(r, g, b, alpha);
        out.addVertex(m, x1, y, z0).setColor(r, g, b, alpha);
        out.addVertex(m, x1, y, z1).setColor(r, g, b, alpha);
        out.addVertex(m, x0, y, z1).setColor(r, g, b, alpha);
    }
}
