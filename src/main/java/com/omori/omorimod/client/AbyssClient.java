package com.omori.omorimod.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbyssBlocks;
import com.omori.omorimod.abyss.AbyssLayout;
import com.omori.omorimod.abyss.AbyssStatePayload;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyData;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/**
 * THE ABYSS on the client (abyss/TheAbyss): no sky, only dark; its fog black and closer the deeper the floor (as OMORI's
 * screen darkens floor after floor), a little darkness over the screen too; always seen through OMORI's own eyes (a
 * dungeon walked in the first person: the camera kept so, a cinematic aside); its music (OMORI's own for it isn't in the
 * mod yet: "Drone"; her lair "Waiting For..."; ABBI fought, "Thalassophobia"; she gone, silence); its waterfalls falling
 * past its floors out of the dark into the dark (textures/abyss/waterfall.png); the KEYS OMORI has floating along its
 * ENTRANCE (gone with ABBI); its name coming up as OMORI arrives; its blocks' tints, deeper darker.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class AbyssClient {

    static final ResourceLocation WATERFALL = OmoriSprites.rl("textures/abyss/waterfall.png");
    private static final Music FLOORS = new Music(ModSounds.HEADSPACE_MUSIC.get("bs_drone"), 20, 100, true);
    private static final Music LAIR = new Music(ModSounds.HEADSPACE_MUSIC.get("bs_waiting_for"), 20, 100, true);
    private static final Music ABBI = new Music(ModSounds.FEAR_DROWNING_MUSIC, 0, 0, true);
    /** How far one sees on each floor (blocks), top down; and how dark the screen is made there. */
    private static final float[] FAR = {44, 46, 40, 34, 30, 27, 64}, DARK = {0, 0, 0.04F, 0.08F, 0.12F, 0.16F, 0};
    /** ABBI'S LAIR's fog: its static's grey (her, her tentacles: black against it, as OMORI draws her lair). */
    private static final float LAIR_FOG = 0.2F;

    private static long arrived = -1;
    private static CameraType before;

    private AbyssClient() {
    }

    static boolean in() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && TheAbyss.isIn(mc.level);
    }

    private static AbyssLayout.Floor floor() {
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        return AbyssLayout.Floor.at(cam.y);
    }

    /** OMORI just came down (fx "abyss_in"): its name comes up. */
    static void arrived() {
        arrived = net.minecraft.Util.getMillis();
    }

    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(TheAbyss.LEVEL.location(), new DimensionSpecialEffects(Float.NaN, false, DimensionSpecialEffects.SkyType.NONE,
                false, false) {
            @Override
            public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
                return Vec3.ZERO;
            }

            @Override
            public boolean isFoggyAt(int x, int z) {
                return false;
            }
        });
    }

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        if (!in()) {
            return;
        }
        if (floor() != AbyssLayout.Floor.FINAL) {
            event.setMusic(FLOORS);
        } else if (AbyssStatePayload.abbiGone()) {
            event.setMusic(null);
        } else {
            event.setMusic(fighting() ? ABBI : LAIR);
        }
    }

    /** Whether ABBI is fighting near this client (her music). */
    static boolean fighting() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return false;
        }
        for (AbbiEntity abbi : mc.level.getEntitiesOfClass(AbbiEntity.class, mc.player.getBoundingBox().inflate(64))) {
            if (abbi.fighting()) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!in() || event.getType() != FogType.NONE) {
            return;
        }
        float far = Math.min(event.getFarPlaneDistance(), FAR[floor().ordinal()]);
        event.setNearPlaneDistance(event.getMode() == FogRenderer.FogMode.FOG_SKY ? 0 : far * 0.25F);
        event.setFarPlaneDistance(far);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!in()) {
            return;
        }
        float grey = floor() == AbyssLayout.Floor.FINAL ? LAIR_FOG : 0;
        event.setRed(grey);
        event.setGreen(grey);
        event.setBlue(grey);
    }

    // ---------------------------------------------------------------- first person; its waterfalls' sound

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!in() || mc.player == null) {
            if (before != null) {
                mc.options.setCameraType(before);
                before = null;
            }
            return;
        }
        if (before == null) {
            before = mc.options.getCameraType();
        }
        if (mc.options.getCameraType() != CameraType.FIRST_PERSON && !CameraFix.cinematic()) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        // Its waterfalls heard near them.
        if (mc.player.tickCount % 40 == 0) {
            for (AbyssLayout.Waterfall w : AbyssLayout.WATERFALLS) {
                double dx = w.x() - mc.player.getX(), dz = w.z() - mc.player.getZ();
                if (dx * dx + dz * dz < 18 * 18 && Math.abs(w.floor().y - mc.player.getY()) < 20) {
                    mc.level.playLocalSound(w.x(), mc.player.getY(), w.z(), SoundEvents.WATER_AMBIENT, SoundSource.AMBIENT, 0.5F, 0.7F, false);
                    break;
                }
            }
        }
    }

    // ---------------------------------------------------------------- drawn

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!in() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Matrix4f pose = event.getPoseStack().last().pose();
        waterfalls(pose, buffers, cam, partial);
        keys(pose, buffers, cam, partial);
    }

    /** Its waterfalls: a column each, turned to the camera, its stripes falling, fading out above and below. */
    private static void waterfalls(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        Minecraft mc = Minecraft.getInstance();
        float time = (mc.level.getGameTime() % 24000L + partial) / 20F;
        VertexConsumer out = buffers.getBuffer(DeepWellRenderTypes.waterfall(WATERFALL));
        for (AbyssLayout.Waterfall w : AbyssLayout.WATERFALLS) {
            double cx = w.x() - cam.x, cz = w.z() - cam.z, far = Math.sqrt(cx * cx + cz * cz);
            if (far > 70) {
                continue;
            }
            float ax = far < 1e-3 ? 1 : (float) (-cz / far), az = far < 1e-3 ? 0 : (float) (cx / far);
            float half = w.wide() / 2;
            double top = w.floor().y + 26, bottom = w.floor().y - 34;
            for (double y0 = bottom; y0 < top; y0 += 6) {
                double y1 = Math.min(top, y0 + 6);
                float t0 = (float) ((y0 - bottom) / (top - bottom)), t1 = (float) ((y1 - bottom) / (top - bottom));
                int a0 = (int) (255 * fade(t0)), a1 = (int) (255 * fade(t1));
                float v0 = (float) (y0 / 4) + time * 1.6F, v1 = (float) (y1 / 4) + time * 1.6F;
                float yy0 = (float) (y0 - cam.y), yy1 = (float) (y1 - cam.y);
                vertex(out, pose, (float) cx - ax * half, yy1, (float) cz - az * half, 0, -v1, a1);
                vertex(out, pose, (float) cx - ax * half, yy0, (float) cz - az * half, 0, -v0, a0);
                vertex(out, pose, (float) cx + ax * half, yy0, (float) cz + az * half, 1, -v0, a0);
                vertex(out, pose, (float) cx + ax * half, yy1, (float) cz + az * half, 1, -v1, a1);
            }
        }
        buffers.endBatch(DeepWellRenderTypes.waterfall(WATERFALL));
    }

    private static float fade(float t) {
        return t < 0.25F ? t / 0.25F : t > 0.75F ? (1 - t) / 0.25F : 1;
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v, int alpha) {
        out.addVertex(pose, x, y, z).setColor(255, 255, 255, Mth.clamp(alpha, 0, 255)).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** The KEYS OMORI has, floating along the ENTRANCE's corridor on both sides (none any more once ABBI is gone). */
    private static void keys(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || AbyssStatePayload.abbiGone() || Math.abs(cam.y - AbyssLayout.Floor.ENTRANCE.y) > 30) {
            return;
        }
        KeyData keys = Hangman.get(mc.player);
        if (keys.letters().isEmpty()) {
            return;
        }
        float time = (mc.level.getGameTime() % 24000L + partial) / 20F;
        RenderType type = RenderType.entityCutoutNoCull(KeySprites.MAP);
        VertexConsumer out = buffers.getBuffer(type);
        int n = keys.letters().size();
        int frame = KeySprites.steppingFrame(net.minecraft.Util.getMillis());
        for (int i = 0; i < n; i++) {
            char letter = keys.letters().get(i).charAt(0);
            double x = -23 + i * (32.0 / Math.max(1, Math.max(n, 12))), z = i % 2 == 0 ? -33.2 : -25.8;
            double y = AbyssLayout.Floor.ENTRANCE.y + 2.2 + Math.sin(time * 1.3 + i * 0.9) * 0.25;
            double dx = x - cam.x, dy = y - cam.y, dz = z - cam.z;
            double far = Math.sqrt(dx * dx + dz * dz);
            float ax = far < 1e-3 ? 1 : (float) (-dz / far), az = far < 1e-3 ? 0 : (float) (dx / far);
            int[] uv = KeySprites.mapFrame(letter, frame);
            float u0 = uv[0] / (float) KeySprites.MAP_W, u1 = (uv[0] + KeySprites.SIZE) / (float) KeySprites.MAP_W;
            float v0 = uv[1] / (float) KeySprites.MAP_H, v1 = (uv[1] + KeySprites.SIZE) / (float) KeySprites.MAP_H;
            float h = 0.5F;
            out.addVertex(pose, (float) dx - ax * h, (float) dy + 2 * h, (float) dz - az * h).setColor(255, 255, 255, 255).setUv(u0, v0)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            out.addVertex(pose, (float) dx - ax * h, (float) dy, (float) dz - az * h).setColor(255, 255, 255, 255).setUv(u0, v1)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            out.addVertex(pose, (float) dx + ax * h, (float) dy, (float) dz + az * h).setColor(255, 255, 255, 255).setUv(u1, v1)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            out.addVertex(pose, (float) dx + ax * h, (float) dy + 2 * h, (float) dz + az * h).setColor(255, 255, 255, 255).setUv(u1, v0)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        }
        buffers.endBatch(type);
    }

    // ---------------------------------------------------------------- over the screen

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void registerLayers(RegisterGuiLayersEvent event) {
            event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "abyss_dark"), (graphics, delta) -> {
                if (!in()) {
                    return;
                }
                Minecraft mc = Minecraft.getInstance();
                int w = graphics.guiWidth(), h = graphics.guiHeight();
                float dark = DARK[floor().ordinal()];
                if (dark > 0) {
                    // (Darker round the edges.)
                    for (int ring = 0; ring < 6; ring++) {
                        int inset = ring * Math.min(w, h) / 14;
                        int alpha = (int) (255 * dark * (0.35F + ring * 0.0F) / 2);
                        graphics.fill(0, 0, w, inset, alpha << 24);
                        graphics.fill(0, h - inset, w, h, alpha << 24);
                        graphics.fill(0, inset, inset, h - inset, alpha << 24);
                        graphics.fill(w - inset, inset, w, h - inset, alpha << 24);
                    }
                    graphics.fill(0, 0, w, h, (int) (255 * dark) << 24);
                }
                // Its name as OMORI arrives: up, held, gone.
                if (arrived >= 0) {
                    float t = (net.minecraft.Util.getMillis() - arrived) / 1000F;
                    if (t > 5.5F) {
                        arrived = -1;
                    } else {
                        float a = t < 1.2F ? 0 : t < 2 ? (t - 1.2F) / 0.8F : t < 4.5F ? 1 : (5.5F - t);
                        if (a > 0.02F) {
                            Component name = OmoriMenuScreen.text(Component.translatable("abyss." + OmoriMod.MOD_ID + ".name"));
                            graphics.pose().pushPose();
                            float scale = 3;
                            graphics.pose().translate(w / 2F, h / 3F, 0);
                            graphics.pose().scale(scale, scale, 1);
                            int tw = mc.font.width(name);
                            graphics.drawString(mc.font, name, -tw / 2, -4, ((int) (a * 255) << 24) | 0xFFFFFF, false);
                            graphics.pose().popPose();
                        }
                    }
                }
            });
        }

        @SubscribeEvent
        public static void registerBlockColours(RegisterColorHandlersEvent.Block event) {
            event.register((state, level, pos, tint) -> {
                if (pos == null) {
                    return 0xFFFFFF;
                }
                AbyssLayout.Floor floor = AbyssLayout.Floor.at(pos.getY());
                return floor.tint;
            }, AbyssBlocks.FLOOR.get());
            event.register((state, level, pos, tint) -> {
                if (pos == null) {
                    return 0xFFFFFF;
                }
                AbyssLayout.Floor floor = AbyssLayout.Floor.at(pos.getY());
                // (Its rock, under its floor: as deep, darker; the deepest a little lighter, or nothing would show.)
                int c = floor.tint;
                float k = floor.ordinal() <= 1 ? 0.75F : 1.1F;
                int r = Math.min(255, (int) ((c >> 16 & 255) * k + 30)), g = Math.min(255, (int) ((c >> 8 & 255) * k + 24)),
                        b = Math.min(255, (int) ((c & 255) * k + 40));
                return r << 16 | g << 8 | b;
            }, AbyssBlocks.ROCK.get(), AbyssBlocks.WHIRLPOOL.get());
        }
    }
}
