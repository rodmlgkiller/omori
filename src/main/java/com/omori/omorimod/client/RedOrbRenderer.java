package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.RedOrb;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.network.FollowUpStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * THE ABYSS's red sphere (abyss/RedOrb), drawn for whoever has not absorbed it: a smooth ball (the user's: "esta si que
 * no tiene que seguir el estilo de minecraft"), its skin OMORI's FACES OF OMORI sphere's manner all the way round it
 * (tools/abyss/RedOrbArt: a black web, the cells between its strands glowing red), turning slowly, breathing, its cells
 * flickering; brighter where it faces whoever looks (a ball, not a disc); its red glow round it and on the floor under
 * it (added to what is behind: seen in the dark); black roots out of it into the rock round it.
 * <p>
 * Absorbed ({@link #absorb}, its scene's: client/WhiteSpaceSceneScreen): all of it is drawn into its OMORI, quickly, the
 * side of it facing OMORI first (a funnel of its skin, twisting, down to nothing at OMORI's chest), sparks of it flying
 * in ahead, its roots letting go, its glow going with it; a red flash where it went in.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RedOrbRenderer {

    private static final ResourceLocation SKIN = OmoriSprites.rl("textures/entity/abyss/red_orb.png");
    private static final ResourceLocation HALO = OmoriSprites.rl("textures/entity/abyss/red_orb_halo.png");
    private static final ResourceLocation ROOT = OmoriSprites.rl("textures/entity/abyss/red_orb_root.png");
    /** The ball's faces: so many round it, so many from its top to its bottom. */
    private static final int AROUND = 48, DOWN = 24;
    private static final float[][][] UNIT = new float[DOWN + 1][AROUND + 1][3];
    /** How long it takes to be absorbed (ms, at a scene's own pace), and how long the flash after lasts. */
    public static final long ABSORB_MS = 2000, FLASH_MS = 700;
    /** Its red (its glow's, its sparks'). */
    private static final int RED = 235, GREEN = 20, BLUE = 16;
    private static final int SPARKS = 56;
    /** A root: from its skin (a point of the unit ball), bending by a point, to its end in the rock (both from its middle, blocks); how thick. */
    private record Root(Vector3f from, Vector3f via, Vector3f to, float thick) {
    }

    private static final List<Root> ROOTS = new ArrayList<>();
    /** Each spark: where on the ball it leaves from, how far out it swings, when (of the absorbing, 0 to 1), how big. */
    private static final float[][] SPARK = new float[SPARKS][6];

    static {
        for (int j = 0; j <= DOWN; j++) {
            double polar = Math.PI * j / DOWN;
            for (int i = 0; i <= AROUND; i++) {
                double around = 2 * Math.PI * i / AROUND;
                UNIT[j][i] = new float[]{(float) (Math.cos(around) * Math.sin(polar)), (float) Math.cos(polar), (float) (Math.sin(around) * Math.sin(polar))};
            }
        }
        Random random = new Random(298);
        // Its roots: out and up or down into the rock round it (never straight west, where one comes up to it from).
        for (int k = 0; k < 11; k++) {
            double around = k * 2 * Math.PI / 11 + (random.nextDouble() - 0.5) * 0.4, rise = (random.nextDouble() - 0.35) * 1.5;
            Vector3f way = new Vector3f((float) Math.cos(around), (float) rise, (float) Math.sin(around)).normalize();
            float far = 2.6F + random.nextFloat() * 1.8F;
            Vector3f to = new Vector3f(way).mul(far).add(0, way.y > 0 ? 0.9F : -0.9F, 0);
            Vector3f via = new Vector3f(way).mul(far * 0.5F).add((random.nextFloat() - 0.5F) * 0.9F, (random.nextFloat() - 0.5F) * 0.9F - 0.25F,
                    (random.nextFloat() - 0.5F) * 0.9F);
            ROOTS.add(new Root(way, via, to, 0.11F + random.nextFloat() * 0.07F));
        }
        for (int k = 0; k < SPARKS; k++) {
            double around = random.nextDouble() * 2 * Math.PI, y = random.nextDouble() * 2 - 1, r = Math.sqrt(1 - y * y);
            SPARK[k] = new float[]{(float) (Math.cos(around) * r), (float) y, (float) (Math.sin(around) * r), 1.3F + random.nextFloat() * 1.2F,
                    random.nextFloat() * 0.72F, 0.07F + random.nextFloat() * 0.09F};
        }
    }

    /** Its being absorbed: since when (Freeze's clock), -1: not; where to (its OMORI's chest). */
    private static long absorbStart = -1;
    private static Vec3 absorbInto = Vec3.ZERO;
    private static int lastStage;
    /** For tests: how many of its faces were drawn last frame (0: not drawn), and how far absorbed it was (0 to 1; -1: not). */
    public static int drawnForTests;
    public static float absorbedForTests = -1;

    private RedOrbRenderer() {
    }

    /** Its scene's: drawn into {@code into} (OMORI's chest) from now on. */
    public static void absorb(Vec3 into) {
        absorbStart = Freeze.now();
        absorbInto = into;
    }

    /** How far absorbed it is (0 to 1, eased; -1: not being absorbed). */
    public static float absorbed() {
        if (absorbStart < 0) {
            return -1;
        }
        return Mth.clamp((Freeze.now() - absorbStart) * WhiteSpaceSceneScreen.speed / ABSORB_MS, 0, 1);
    }

    /** Whether it hangs there for this client's player (not absorbed, nor all drawn in already in its scene). */
    public static boolean there() {
        return FollowUpStatePayload.knownStage() == FollowUps.NONE && absorbed() < 1;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        drawnForTests = 0;
        absorbedForTests = absorbed();
        if (mc.level == null || !TheAbyss.isIn(mc.level)) {
            return;
        }
        int stage = FollowUpStatePayload.knownStage();
        if (stage == FollowUps.NONE && lastStage != FollowUps.NONE) {
            // (There again: as never absorbed.)
            absorbStart = -1;
        }
        lastStage = stage;
        Vec3 cam = event.getCamera().getPosition(), middle = RedOrb.middle();
        if (Math.abs(cam.y - middle.y) > 14 || cam.distanceToSqr(middle) > 90 * 90) {
            return;
        }
        float took = absorbed();
        long sinceGone = absorbStart < 0 ? -1 : (long) ((Freeze.now() - absorbStart) * WhiteSpaceSceneScreen.speed) - ABSORB_MS;
        boolean flash = sinceGone >= 0 && sinceGone < FLASH_MS;
        if (stage != FollowUps.NONE && !flash || stage == FollowUps.NONE && took >= 1 && !flash) {
            return;
        }
        float time = (Freeze.now() % 3_600_000L) / 1000F;
        Matrix4f pose = event.getPoseStack().last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float cx = (float) (middle.x - cam.x), cy = (float) (middle.y - cam.y), cz = (float) (middle.z - cam.z);
        Vector3f into = new Vector3f((float) (absorbInto.x - middle.x), (float) (absorbInto.y - middle.y), (float) (absorbInto.z - middle.z));
        Vector3f right = new Vector3f(event.getCamera().getLeftVector()).negate(), up = new Vector3f(event.getCamera().getUpVector());
        if (flash) {
            // Where it went in: a red flash, wide at once, then gone.
            float f = sinceGone / (float) FLASH_MS, size = 0.8F + 2.6F * f, bright = (1 - f) * (1 - f);
            VertexConsumer out = buffers.getBuffer(RenderType.eyes(HALO));
            billboard(out, pose, cx + into.x, cy + into.y, cz + into.z, right, up, size, bright);
            buffers.endBatch(RenderType.eyes(HALO));
            return;
        }
        float a = Math.max(0, took), ease = a * a * (3 - 2 * a);
        float radius = RedOrb.RADIUS * (1 + 0.02F * Mth.sin(time * 1.3F)) * (1 - 0.25F * ease);
        float spin = time * 0.16F + ease * 2.4F;

        roots(buffers, pose, cx, cy, cz, ease, spin);
        // Its skin (each point of it where the ball has it now), lit from the camera; then its cells' glow over it.
        Vector3f[][] at = new Vector3f[DOWN + 1][AROUND + 1];
        float[][] lit = new float[DOWN + 1][AROUND + 1];
        Vector3f toCam = new Vector3f(-cx, -cy, -cz).normalize(), pull = into.lengthSquared() < 1e-4F ? new Vector3f(1, 0, 0) : new Vector3f(into).normalize();
        float cos = Mth.cos(spin), sin = Mth.sin(spin);
        for (int j = 0; j <= DOWN; j++) {
            for (int i = 0; i <= AROUND; i++) {
                float[] u = UNIT[j][i];
                Vector3f n = new Vector3f(u[0] * cos - u[2] * sin, u[1], u[0] * sin + u[2] * cos);
                float flicker = 0.9F + 0.1F * Mth.sin(time * 2.1F + 5 * u[0] + 3 * u[1] + 4 * u[2]);
                lit[j][i] = (0.56F + 0.44F * Math.max(0, n.dot(toCam))) * flicker;
                Vector3f p = new Vector3f(n).mul(radius);
                if (a > 0) {
                    // Drawn in: what of it faces OMORI first, down a twisting funnel to nothing at its chest.
                    float facing = (n.dot(pull) + 1) / 2, w = Mth.clamp(a * 1.9F - (1 - facing) * 0.9F, 0, 1);
                    w = w * w * (3 - 2 * w);
                    // (Still a body on its way: thickest halfway, wound about the way it goes.)
                    Vector3f round = new Vector3f(n).mul(radius * (0.16F * (1 - w) + 0.3F * Mth.sin(w * Mth.PI))).rotateAxis(w * 2.6F, pull.x, pull.y, pull.z);
                    p.lerp(new Vector3f(into).add(round), w);
                    lit[j][i] = Math.min(1.25F, lit[j][i] + 0.5F * w);
                }
                at[j][i] = p.add(cx, cy, cz);
            }
        }
        VertexConsumer out = buffers.getBuffer(RenderType.text(SKIN));
        for (int j = 0; j < DOWN; j++) {
            for (int i = 0; i < AROUND; i++) {
                skin(out, pose, at[j][i], lit[j][i], i, j);
                skin(out, pose, at[j][i + 1], lit[j][i + 1], i + 1, j);
                skin(out, pose, at[j + 1][i + 1], lit[j + 1][i + 1], i + 1, j + 1);
                skin(out, pose, at[j + 1][i], lit[j + 1][i], i, j + 1);
                drawnForTests++;
            }
        }
        buffers.endBatch(RenderType.text(SKIN));
        float pulse = 0.55F + 0.2F * Mth.sin(time * 1.7F) + 0.6F * ease;
        out = buffers.getBuffer(RenderType.eyes(SKIN));
        for (int j = 0; j < DOWN; j++) {
            for (int i = 0; i < AROUND; i++) {
                glow(out, pose, at[j][i], cx, cy, cz, pulse * lit[j][i], i, j);
                glow(out, pose, at[j][i + 1], cx, cy, cz, pulse * lit[j][i + 1], i + 1, j);
                glow(out, pose, at[j + 1][i + 1], cx, cy, cz, pulse * lit[j + 1][i + 1], i + 1, j + 1);
                glow(out, pose, at[j + 1][i], cx, cy, cz, pulse * lit[j + 1][i], i, j + 1);
            }
        }
        buffers.endBatch(RenderType.eyes(SKIN));

        // Its glow: round it (going with it into OMORI), and on the floor under it.
        out = buffers.getBuffer(RenderType.eyes(HALO));
        float breath = 0.82F + 0.18F * Mth.sin(time * 1.3F), left = 1 - ease;
        billboard(out, pose, cx + into.x * ease, cy + into.y * ease, cz + into.z * ease, right, up, RedOrb.RADIUS * (3.1F - 1.9F * ease), breath * (0.75F + 0.5F * ease));
        float floor = (float) (RedOrb.FLOOR.y + 1.04 - cam.y), wide = 4.6F * left;
        if (wide > 0.05F) {
            float k = 0.5F * breath * left;
            for (int side = -1; side <= 1; side += 2) {
                lightPoint(out, pose, cx - wide, floor, cz - wide * side, 0, 0, k);
                lightPoint(out, pose, cx - wide, floor, cz + wide * side, 0, 1, k);
                lightPoint(out, pose, cx + wide, floor, cz + wide * side, 1, 1, k);
                lightPoint(out, pose, cx + wide, floor, cz - wide * side, 1, 0, k);
            }
        }
        // Sparks of it flying into OMORI ahead of the rest.
        if (a > 0) {
            for (float[] s : SPARK) {
                float t = (a * 1.25F - s[4]) / 0.38F;
                if (t <= 0 || t >= 1) {
                    continue;
                }
                Vector3f from = new Vector3f(s[0], s[1], s[2]).mul(RedOrb.RADIUS), by = new Vector3f(s[0], s[1], s[2]).mul(RedOrb.RADIUS * s[3]).add(0, 0.5F, 0);
                Vector3f p = new Vector3f(from).lerp(by, t).lerp(new Vector3f(by).lerp(into, t), t);
                billboard(out, pose, cx + p.x, cy + p.y, cz + p.z, right, up, s[5] * (1.4F - t), 0.9F);
            }
        }
        buffers.endBatch(RenderType.eyes(HALO));
    }

    private static void skin(VertexConsumer out, Matrix4f pose, Vector3f p, float lit, int i, int j) {
        int c = (int) (255 * Mth.clamp(lit, 0, 1));
        out.addVertex(pose, p.x, p.y, p.z).setColor(c, c, c, 255).setUv((float) i / AROUND, (float) j / DOWN).setLight(LightTexture.FULL_BRIGHT);
    }

    /** (A little out from its skin, so the glow lies over it.) */
    private static void glow(VertexConsumer out, Matrix4f pose, Vector3f p, float cx, float cy, float cz, float bright, int i, int j) {
        int c = (int) (255 * Mth.clamp(bright * 0.6F, 0, 1));
        out.addVertex(pose, cx + (p.x - cx) * 1.012F, cy + (p.y - cy) * 1.012F, cz + (p.z - cz) * 1.012F).setColor(c, c, c, 255)
                .setUv((float) i / AROUND, (float) j / DOWN).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** A point of the red glow's picture, so bright (added to what is behind it). */
    private static void lightPoint(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v, float bright) {
        float k = Mth.clamp(bright, 0, 1);
        out.addVertex(pose, x, y, z).setColor((int) (RED * k), (int) (GREEN * k), (int) (BLUE * k), 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** The red glow's picture facing the camera, its middle there, so big (half its side) and so bright; seen from either side. */
    private static void billboard(VertexConsumer out, Matrix4f pose, float x, float y, float z, Vector3f right, Vector3f up, float half, float bright) {
        for (int side = -1; side <= 1; side += 2) {
            float rx = right.x * half * side, ry = right.y * half * side, rz = right.z * half * side;
            float ux = up.x * half, uy = up.y * half, uz = up.z * half;
            lightPoint(out, pose, x - rx - ux, y - ry - uy, z - rz - uz, 0, 1, bright);
            lightPoint(out, pose, x + rx - ux, y + ry - uy, z + rz - uz, 1, 1, bright);
            lightPoint(out, pose, x + rx + ux, y + ry + uy, z + rz + uz, 1, 0, bright);
            lightPoint(out, pose, x - rx + ux, y - ry + uy, z - rz + uz, 0, 0, bright);
        }
    }

    /**
     * Its roots: each a tube bending from its skin out to its end in the rock, thinner the further out. Absorbed: let
     * go at the ball first, thinning, what is left of them hanging from the rock.
     */
    private static void roots(MultiBufferSource.BufferSource buffers, Matrix4f pose, float cx, float cy, float cz, float gone, float spin) {
        if (gone >= 0.98F) {
            return;
        }
        RenderType type = RenderType.entityCutoutNoCull(ROOT);
        VertexConsumer out = buffers.getBuffer(type);
        int along = 12, sides = 6;
        for (Root root : ROOTS) {
            Vector3f from = new Vector3f(root.from).mul(RedOrb.RADIUS * 0.92F);
            Vector3f[] middle = new Vector3f[along + 1];
            for (int s = 0; s <= along; s++) {
                float t = (float) s / along;
                middle[s] = new Vector3f(from).lerp(root.via, t).lerp(new Vector3f(root.via).lerp(root.to, t), t);
            }
            float start = Math.min(1, gone * 1.7F);
            for (int s = 0; s < along; s++) {
                float t0 = (float) s / along, t1 = (float) (s + 1) / along;
                if (t1 <= start) {
                    continue;
                }
                Vector3f way = new Vector3f(middle[s + 1]).sub(middle[s]).normalize();
                Vector3f a = Math.abs(way.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
                Vector3f u = new Vector3f(way).cross(a).normalize(), v = new Vector3f(way).cross(u).normalize();
                float r0 = root.thick * (1 - 0.8F * t0) * (1 - gone), r1 = root.thick * (1 - 0.8F * t1) * (1 - gone);
                for (int k = 0; k < sides; k++) {
                    float a0 = Mth.TWO_PI * k / sides, a1 = Mth.TWO_PI * (k + 1) / sides;
                    Vector3f n0 = new Vector3f(u).mul(Mth.cos(a0)).add(new Vector3f(v).mul(Mth.sin(a0)));
                    Vector3f n1 = new Vector3f(u).mul(Mth.cos(a1)).add(new Vector3f(v).mul(Mth.sin(a1)));
                    rootPoint(out, pose, cx, cy, cz, middle[s], n0, r0, 0, 0);
                    rootPoint(out, pose, cx, cy, cz, middle[s + 1], n0, r1, 0, 1);
                    rootPoint(out, pose, cx, cy, cz, middle[s + 1], n1, r1, 1, 1);
                    rootPoint(out, pose, cx, cy, cz, middle[s], n1, r0, 1, 0);
                }
            }
        }
        buffers.endBatch(type);
    }

    private static void rootPoint(VertexConsumer out, Matrix4f pose, float cx, float cy, float cz, Vector3f middle, Vector3f n, float r, float u, float v) {
        out.addVertex(pose, cx + middle.x + n.x * r, cy + middle.y + n.y * r, cz + middle.z + n.z * r).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(n.x, n.y, n.z);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        absorbStart = -1;
        lastStage = 0;
        FollowUpStatePayload.forget();
    }
}
