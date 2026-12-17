package com.omori.omorimod.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.deepwell.DeepWell;
import com.omori.omorimod.deepwell.DeepWellTerrain;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The DEEP WELL on the client (deepwell/DeepWell): the sea all round, as OMORI's DEEP WELL looks: its view all round
 * (OMORI's view_deepwell: purple waters over pale mountains and a drowned city) behind a fog of its colours, lighter up
 * near the top, darker down in the trenches; light playing on the floor (OMORI's DW_Underwater_Anim); bubbles rising
 * from the floor, from OMORI now and then, and in a column by the sunken ship (which carries whoever swims into it up to
 * the top); its things (DeepWellDecor); its music (OMORI's dw_depths, "Sinking": client/NowPlaying shows its name).
 * <p>
 * Swimming (the player's own, as its movement is its client's): it moves as out of the water; held, jump swims up, crouch
 * swims down (Minecraft's own jump only pushes off the bottom: DeepWell's attributes). The screen comes back from the
 * sea's blue as OMORI comes down into it, and flashes as it comes out.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class DeepWellClient {

    static final ResourceLocation VIEW = OmoriSprites.rl("textures/deepwell/view.png"), CAUSTICS = OmoriSprites.rl("textures/deepwell/caustics.png"),
            BUBBLE = OmoriSprites.rl("textures/deepwell/bubble.png");
    private static final Music MUSIC = new Music(ModSounds.DEEP_WELL_MUSIC, 20, 200, true);
    /** Swimming: how much faster up or down each tick held, at most how fast. */
    private static final double STROKE = 0.03, UP_MOST = 0.22, DOWN_MOST = 0.34;
    /** As fast as anything sinks by itself here (its weight's own: GRAVITY x 0.04 against the air's drag). */
    private static final double SINK_MOST = 0.16;
    /** The bubbles by the ship carry up this fast. */
    private static final double CARRIED = 0.7;
    /** The sea's colour: up near the top, about the floor, down in the trenches (OMORI's view's horizon and depths). */
    private static final float[] SHALLOW = {0.62F, 0.65F, 0.98F}, MIDDLE = {0.47F, 0.46F, 0.90F}, DEEP = {0.22F, 0.13F, 0.58F};

    private static long cameIn = -1, cameOut = -1;

    private DeepWellClient() {
    }

    static boolean in() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && DeepWell.isIn(mc.level);
    }

    /** How deep (0 at the top .. 1 at a trench's bottom) a height is. */
    static float depth(double y) {
        return Mth.clamp((float) ((DeepWellTerrain.SURFACE - y) / (DeepWellTerrain.SURFACE - 20.0)), 0, 1);
    }

    /** The sea's colour at that depth. */
    static float[] sea(float depth) {
        float[] a, b;
        float t;
        if (depth < 0.7F) {
            a = SHALLOW;
            b = MIDDLE;
            t = depth / 0.7F;
        } else {
            a = MIDDLE;
            b = DEEP;
            t = (depth - 0.7F) / 0.3F;
        }
        return new float[]{Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2])};
    }

    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(DeepWell.LEVEL.location(), new DimensionSpecialEffects(Float.NaN, false, DimensionSpecialEffects.SkyType.NONE,
                false, false) {
            @Override
            public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
                float[] c = sea(0.6F);
                return new Vec3(c[0], c[1], c[2]);
            }

            @Override
            public boolean isFoggyAt(int x, int z) {
                return false;
            }
        });
    }

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        if (in()) {
            event.setMusic(MUSIC);
        }
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!in() || event.getType() != FogType.NONE) {
            return;
        }
        float deep = depth(event.getCamera().getPosition().y);
        float far = Math.min(event.getFarPlaneDistance(), Mth.lerp(deep, 96, 40));
        event.setNearPlaneDistance(event.getMode() == FogRenderer.FogMode.FOG_SKY ? 0 : 3);
        event.setFarPlaneDistance(far);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!in()) {
            return;
        }
        float[] c = sea(depth(event.getCamera().getPosition().y));
        event.setRed(c[0]);
        event.setGreen(c[1]);
        event.setBlue(c[2]);
    }

    // ---------------------------------------------------------------- swimming

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) {
            return;
        }
        if (!in()) {
            BUBBLES.clear();
            return;
        }
        if (!player.isPassenger() && !player.getAbilities().flying && !player.isSpectator()) {
            Vec3 dm = player.getDeltaMovement();
            double y = dm.y;
            if (mc.options.keyJump.isDown() && !player.onGround()) {
                y = Math.min(y + STROKE, Math.max(y, UP_MOST));
            }
            if (mc.options.keyShift.isDown() && !player.onGround()) {
                y = Math.max(y - STROKE, Math.min(y, -DOWN_MOST));
            } else if (y < -SINK_MOST) {
                // Never sinking faster than the sea lets it (coming down into it before its weight here has caught up).
                y = Math.min(y + STROKE * 2, -SINK_MOST);
            }
            double bx = player.getX() - DeepWell.BUBBLES_X, bz = player.getZ() - DeepWell.BUBBLES_Z;
            if (bx * bx + bz * bz < DeepWell.BUBBLES_R * DeepWell.BUBBLES_R) {
                y = Math.max(y, CARRIED);
            }
            if (y != dm.y) {
                player.setDeltaMovement(dm.x, y, dm.z);
            }
        }
        bubbles(mc, player);
    }

    // ---------------------------------------------------------------- bubbles

    /** A bubble: where, how big, how fast it rises, its own moment, how old (ticks), how old it gets. */
    private static final class Bubble {
        double x, y, z;
        float size, rise, phase;
        int age, life;
    }

    private static final List<Bubble> BUBBLES = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private static void bubble(double x, double y, double z, float size, float rise, int life) {
        if (BUBBLES.size() > 900) {
            return;
        }
        Bubble b = new Bubble();
        b.x = x;
        b.y = y;
        b.z = z;
        b.size = size;
        b.rise = rise;
        b.phase = RANDOM.nextFloat() * 10;
        b.life = life;
        BUBBLES.add(b);
    }

    private static void bubbles(Minecraft mc, LocalPlayer player) {
        // From the floor round the player, from the player now and then, and the column by the ship.
        for (int i = 0; i < 3; i++) {
            double x = player.getX() + (RANDOM.nextDouble() - 0.5) * 40, z = player.getZ() + (RANDOM.nextDouble() - 0.5) * 40;
            bubble(x, DeepWellTerrain.top(Mth.floor(x), Mth.floor(z)) + 1.1, z, 0.12F + RANDOM.nextFloat() * 0.18F, 0.04F + RANDOM.nextFloat() * 0.05F, 200);
        }
        if (player.tickCount % 50 == 0) {
            Vec3 eye = player.getEyePosition().add(player.getLookAngle().scale(0.35));
            for (int i = 0; i < 3; i++) {
                bubble(eye.x, eye.y - 0.1 * i, eye.z, 0.08F + RANDOM.nextFloat() * 0.06F, 0.06F + RANDOM.nextFloat() * 0.03F, 70);
            }
        }
        double cx = DeepWell.BUBBLES_X, cz = DeepWell.BUBBLES_Z;
        if (player.distanceToSqr(cx, player.getY(), cz) < 90 * 90) {
            double floor = DeepWellTerrain.top(Mth.floor(cx), Mth.floor(cz)) + 1;
            for (int i = 0; i < 5; i++) {
                double a = RANDOM.nextDouble() * Math.PI * 2, r = RANDOM.nextDouble() * DeepWell.BUBBLES_R;
                bubble(cx + Math.cos(a) * r, floor + RANDOM.nextDouble() * 2, cz + Math.sin(a) * r, 0.15F + RANDOM.nextFloat() * 0.25F,
                        0.35F + RANDOM.nextFloat() * 0.25F, 320);
            }
        }
        for (int i = BUBBLES.size() - 1; i >= 0; i--) {
            Bubble b = BUBBLES.get(i);
            b.age++;
            b.y += b.rise;
            b.x += Math.sin(b.age * 0.2 + b.phase) * 0.01;
            if (b.age > b.life || b.y > DeepWellTerrain.SURFACE) {
                BUBBLES.remove(i);
            }
        }
    }

    /** For tests: how many bubbles are rising now. */
    public static int bubblesForTests() {
        return BUBBLES.size();
    }

    // ---------------------------------------------------------------- drawn

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!in()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            view(new Matrix4f(event.getModelViewMatrix()), buffers, cam);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            DeepWellDecor.draw(event.getPoseStack().last().pose(), buffers, cam, partial);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            Matrix4f pose = event.getPoseStack().last().pose();
            // (What of its things is see-through: jellyfish, glitches' colours; its holes and their smoke.)
            DeepWellDecor.drawLater(pose, buffers);
            DeepWellHoles.draw(pose, buffers, cam, partial);
            if (!lightsHiddenForTests) {
                caustics(pose, buffers, cam, partial);
                drawBubbles(pose, buffers, cam, event.getCamera().getYRot(), event.getCamera().getXRot(), partial);
            }
        }
    }

    /** For tests: how many holes' smoke was drawn last frame. */
    public static int smokeForTests() {
        return DeepWellHoles.drawnForTests();
    }

    // ---------------------------------------------------------------- its ground darker the deeper

    /**
     * Its ground's colour by how deep it is (its blocks' models tinted: models/block/deep_well_rock and _sand): as it is
     * down to a little under the floor's height, darker and darker below that, the trenches' bottoms nearly black (their
     * rock darker than their sand). Down there only: in a GLITCH RIFT of the sea (rift/SeaRift), as they are.
     */
    public static int groundTint(int y, boolean rock) {
        float t = Mth.clamp((DeepWellTerrain.FLOOR - 2 - y) / 28F, 0, 1);
        t = t * t * (3 - 2 * t);
        float keep = 1 - t * (rock ? 0.74F : 0.66F);
        int r = (int) (255 * Math.pow(keep, 1.15)), g = (int) (255 * Math.pow(keep, 1.1)), b = (int) (255 * keep);
        return r << 16 | g << 8 | b;
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Colours {
        private Colours() {
        }

        @SubscribeEvent
        public static void registerBlockColours(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) {
            event.register((state, level, pos, tint) -> pos == null || !in() ? 0xFFFFFF : groundTint(pos.getY(), true),
                    com.omori.omorimod.deepwell.DeepWellBlocks.ROCK.get());
            event.register((state, level, pos, tint) -> pos == null || !in() ? 0xFFFFFF : groundTint(pos.getY(), false),
                    com.omori.omorimod.deepwell.DeepWellBlocks.SAND.get(), com.omori.omorimod.deepwell.DeepWellBlocks.HOLE.get());
        }
    }

    /** For tests: no light on the floor, no bubbles drawn. */
    public static boolean lightsHiddenForTests;

    /**
     * OMORI's view all round (three times round, as its own picture has it): a band round the camera, its horizon (the
     * picture's pale middle) at the camera's height, tinted darker the deeper the camera is.
     */
    private static void view(Matrix4f m, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        if (viewType == null) {
            viewType = DeepWellRenderTypes.view(VIEW);
        }
        VertexConsumer out = buffers.getBuffer(viewType);
        // (Its picture from 150 over the camera to 170 under it; its bands over and under that, the lids closing it.)
        float perPixel = (150 + 170) / (VIEW_TALL - 2 * VIEW_BAND), top = 150 + VIEW_BAND * perPixel, bottom = -170 - VIEW_BAND * perPixel;
        float r = 160, keep = 1 - depth(cam.y) * 0.55F;
        float[] tint = sea(depth(cam.y));
        float red = Mth.lerp(0.25F, keep, tint[0]), green = Mth.lerp(0.25F, keep, tint[1]), blue = Mth.lerp(0.25F, keep, tint[2]);
        int n = 48;
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            float x0 = (float) (Math.sin(a0) * r), z0 = (float) (-Math.cos(a0) * r), x1 = (float) (Math.sin(a1) * r), z1 = (float) (-Math.cos(a1) * r);
            float u0 = 3F * i / n, u1 = 3F * (i + 1) / n;
            out.addVertex(m, x0, top, z0).setUv(u0, 0).setColor(red, green, blue, 1);
            out.addVertex(m, x0, bottom, z0).setUv(u0, 1).setColor(red, green, blue, 1);
            out.addVertex(m, x1, bottom, z1).setUv(u1, 1).setColor(red, green, blue, 1);
            out.addVertex(m, x1, top, z1).setUv(u1, 0).setColor(red, green, blue, 1);
        }
        buffers.endBatch(viewType);
        VertexConsumer lids = buffers.getBuffer(DeepWellRenderTypes.LID);
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            float x0 = (float) (Math.sin(a0) * r), z0 = (float) (-Math.cos(a0) * r), x1 = (float) (Math.sin(a1) * r), z1 = (float) (-Math.cos(a1) * r);
            for (int k = 0; k < 2; k++) {
                float y = k == 0 ? top : bottom;
                int c = k == 0 ? TOP : BOTTOM;
                float cr = (c >> 16 & 255) / 255F * red, cg = (c >> 8 & 255) / 255F * green, cb = (c & 255) / 255F * blue;
                lids.addVertex(m, 0, y, 0).setColor(cr, cg, cb, 1);
                lids.addVertex(m, 0, y, 0).setColor(cr, cg, cb, 1);
                lids.addVertex(m, x1, y, z1).setColor(cr, cg, cb, 1);
                lids.addVertex(m, x0, y, z0).setColor(cr, cg, cb, 1);
            }
        }
        buffers.endBatch(DeepWellRenderTypes.LID);
    }

    @Nullable
    private static RenderType viewType;
    /** The view's picture (tools/deepwell/DeepWellPictures): its bands over and under it, its whole height (pixels). */
    private static final float VIEW_BAND = 160, VIEW_TALL = 1724;
    /** The colours its bands fade into all round: the lids' over and under it. */
    private static final int TOP = 0x6842DD, BOTTOM = 0x411393;

    /** The light playing on the floor round the camera: OMORI's frames of it, 4 blocks each, fading out away from it. */
    private static void caustics(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        Minecraft mc = Minecraft.getInstance();
        RenderType type = RenderType.eyes(CAUSTICS);
        VertexConsumer out = buffers.getBuffer(type);
        int frame = (int) (net.minecraft.Util.getMillis() / 130 % 6), col = frame % 3, row = frame / 3;
        int cx = Mth.floor(cam.x), cz = Mth.floor(cam.z), reach = 18;
        float strength = 0.55F * (1 - depth(cam.y) * 0.6F);
        for (int x = cx - reach; x <= cx + reach; x++) {
            for (int z = cz - reach; z <= cz + reach; z++) {
                double d2 = (x + 0.5 - cam.x) * (x + 0.5 - cam.x) + (z + 0.5 - cam.z) * (z + 0.5 - cam.z);
                if (d2 > reach * reach) {
                    continue;
                }
                float y = DeepWellTerrain.top(x, z) + 1.015F;
                if (Math.abs(y - cam.y) > 40) {
                    continue;
                }
                float a = strength * (1 - (float) Math.sqrt(d2) / reach);
                int c = (int) (255 * a);
                float u0 = (Math.floorMod(x, 4) / 4F + col) / 3F, u1 = u0 + 1 / 12F, v0 = (Math.floorMod(z, 4) / 4F + row) / 2F, v1 = v0 + 1 / 8F;
                float px = (float) (x - cam.x), py = (float) (y - cam.y), pz = (float) (z - cam.z);
                light(out, pose, px, py, pz, u0, v0, c);
                light(out, pose, px, py, pz + 1, u0, v1, c);
                light(out, pose, px + 1, py, pz + 1, u1, v1, c);
                light(out, pose, px + 1, py, pz, u1, v0, c);
            }
        }
        buffers.endBatch(type);
    }

    private static void light(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v, int c) {
        out.addVertex(pose, x, y, z).setColor(c, c, c, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0, 1, 0);
    }

    /** The bubbles, facing the camera. */
    private static void drawBubbles(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float yaw, float pitch, float partial) {
        if (BUBBLES.isEmpty()) {
            return;
        }
        RenderType type = RenderType.entityTranslucent(BUBBLE);
        VertexConsumer out = buffers.getBuffer(type);
        float yr = yaw * Mth.DEG_TO_RAD, pr = pitch * Mth.DEG_TO_RAD;
        // The camera's right and up (its right crossed with the way it looks).
        float rx = -Mth.cos(yr), rz = -Mth.sin(yr);
        float ux = -Mth.sin(yr) * Mth.sin(pr), uy = Mth.cos(pr), uz = Mth.cos(yr) * Mth.sin(pr);
        for (Bubble b : BUBBLES) {
            float px = (float) (b.x - cam.x), py = (float) (b.y + b.rise * partial - cam.y), pz = (float) (b.z - cam.z);
            if (px * px + py * py + pz * pz > 48 * 48) continue;
            float s = b.size / 2;
            bubbleVertex(out, pose, px - rx * s + ux * s, py + uy * s, pz - rz * s + uz * s, 0, 0);
            bubbleVertex(out, pose, px - rx * s - ux * s, py - uy * s, pz - rz * s - uz * s, 0, 1);
            bubbleVertex(out, pose, px + rx * s - ux * s, py - uy * s, pz + rz * s - uz * s, 1, 1);
            bubbleVertex(out, pose, px + rx * s + ux * s, py + uy * s, pz + rz * s + uz * s, 1, 0);
        }
        buffers.endBatch(type);
    }

    private static void bubbleVertex(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v) {
        out.addVertex(pose, x, y, z).setColor(255, 255, 255, 220).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    // ---------------------------------------------------------------- in and out

    /** Come down into the sea (ForestStoryClient: "fx:deep_well_in"): the screen comes back from its blue, a burst of bubbles. */
    public static void cameIn() {
        cameIn = net.minecraft.Util.getMillis();
        DeepWellDive.arrived();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            for (int i = 0; i < 40; i++) {
                bubble(player.getX() + RANDOM.nextGaussian() * 0.8, player.getY() + RANDOM.nextDouble() * 2, player.getZ() + RANDOM.nextGaussian() * 0.8,
                        0.1F + RANDOM.nextFloat() * 0.25F, 0.05F + RANDOM.nextFloat() * 0.1F, 60);
            }
        }
    }

    /** Come out at the top (ForestStoryClient: "fx:deep_well_out"): the screen flashes pale and clears. */
    public static void cameOut() {
        cameOut = net.minecraft.Util.getMillis();
    }

    private static final long IN_MS = 1600, OUT_MS = 900;

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        long now = net.minecraft.Util.getMillis();
        var g = event.getGuiGraphics();
        if (cameIn >= 0 && now - cameIn < IN_MS) {
            float a = 1 - (now - cameIn) / (float) IN_MS;
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (a * a * 255) << 24 | 0x2A2EA8);
        }
        if (cameOut >= 0 && now - cameOut < OUT_MS) {
            float a = 1 - (now - cameOut) / (float) OUT_MS;
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (a * 200) << 24 | 0xC8D4FF);
        }
    }
}
