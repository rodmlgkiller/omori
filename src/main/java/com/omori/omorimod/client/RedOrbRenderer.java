package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.RedOrb;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.network.FollowUpStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * THE ABYSS's red sphere (abyss/RedOrb), drawn for whoever has not absorbed it: a smooth ball (the user's: "esta si que
 * no tiene que seguir el estilo de minecraft"), its skin OMORI's FACES OF OMORI sphere's manner all the way round it
 * (tools/abyss/RedOrbArt: a black web, the cells between its strands glowing red), turning slowly, breathing, its cells
 * flickering; brighter where it faces whoever looks (a ball, not a disc); its red glow round it and on the floor under
 * it (added to what is behind: seen in the dark); black roots out of it into the rock round it.
 * <p>
 * Absorbed ({@link #absorb}, its scene's: client/WhiteSpaceSceneScreen; the user's: "el orbe mejor haz que explote en
 * particulas y estas sean absorvidas por omori"; where each piece is at each moment: client/OrbBurst): it gathers itself
 * (swelling, then drawn in small, shaking, turning faster, brighter); it bursts: a flash, a shell of its light thrown off
 * it, its skin in shards (its own faces, flying apart, tumbling: red outside, dark inside), its inside in motes of light
 * with their tails, its roots in black bits; they hang a moment about where it was; then they are drawn into OMORI's
 * chest in a whirl, the nearest first, faster and faster, smaller and brighter as they come, a glow growing where they
 * go in; the last of them in: a red flash there.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RedOrbRenderer {

    private static final ResourceLocation SKIN = OmoriSprites.rl("textures/entity/abyss/red_orb.png");
    private static final ResourceLocation HALO = OmoriSprites.rl("textures/entity/abyss/red_orb_halo.png");
    private static final ResourceLocation ROOT = OmoriSprites.rl("textures/entity/abyss/red_orb_root.png");
    /** The ball's faces: so many round it, so many from its top to its bottom (client/OrbBurst's, whose shards they become). */
    private static final int AROUND = OrbBurst.AROUND, DOWN = OrbBurst.DOWN;
    private static final float[][][] UNIT = OrbBurst.UNIT;
    /**
     * How long it takes to be absorbed (ms, at a scene's own pace: gathering itself, bursting, the last of its pieces gone
     * into OMORI), and how long the flash after lasts.
     */
    public static final long ABSORB_MS = OrbBurst.TOTAL_MS, FLASH_MS = 700;
    /** Its red (its glow's). */
    private static final int RED = 235, GREEN = 20, BLUE = 16;
    /** Bursting: how long its flash lasts, and the shell of light thrown off it (ms); how far back a mote's tail goes (ms). */
    private static final float BURST_FLASH_MS = 280, SHELL_MS = 240, TAIL_MS = 38;

    /** Its being absorbed: since when (Freeze's clock), -1: not; where to (its OMORI's chest); its pieces; how far round it had turned. */
    private static long absorbStart = -1;
    private static Vec3 absorbInto = Vec3.ZERO;
    @Nullable
    private static OrbBurst burst;
    private static float spinStart;
    private static int lastStage;
    /** For tests: how many of its faces were drawn last frame, whole (0: not), and how far absorbed it was (0 to 1; -1: not). */
    public static int drawnForTests;
    public static float absorbedForTests = -1;
    /** For tests: how many of its pieces were drawn last frame (0: not burst, or all gone), and how much of it had gone into OMORI (0 to 1; -1: not burst). */
    public static int piecesForTests;
    public static float arrivedForTests = -1;

    private RedOrbRenderer() {
    }

    /** Its scene's: from now on it gathers itself, bursts, and its pieces are drawn into {@code into} (OMORI's chest). */
    public static void absorb(Vec3 into) {
        absorbStart = Freeze.now();
        absorbInto = into;
        spinStart = (absorbStart % 3_600_000L) / 1000F * 0.16F;
        Vec3 middle = RedOrb.middle();
        ClientLevel level = Minecraft.getInstance().level;
        // (Its pieces are thrown no further than the rock round it lets them.)
        OrbBurst.Rock rock = level == null ? null : (from, way, far) -> {
            Vec3 a = middle.add(from.x, from.y, from.z), b = a.add(way.x * far, way.y * far, way.z * far);
            BlockHitResult hit = level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            return hit.getType() == HitResult.Type.MISS ? far : (float) hit.getLocation().distanceTo(a);
        };
        burst = new OrbBurst(RedOrb.RADIUS, spinStart + 0.16F * OrbBurst.CHARGE_MS / 1000F + OrbBurst.SPIN_UP,
                new Vector3f((float) (into.x - middle.x), (float) (into.y - middle.y), (float) (into.z - middle.z)), rock);
    }

    /** How long it has been being absorbed (ms, at its scene's pace; -1: it is not). */
    private static float since() {
        return absorbStart < 0 ? -1 : (Freeze.now() - absorbStart) * WhiteSpaceSceneScreen.speed;
    }

    /** How far absorbed it is (0 to 1; -1: not being absorbed). */
    public static float absorbed() {
        return absorbStart < 0 ? -1 : Mth.clamp(since() / ABSORB_MS, 0, 1);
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
        piecesForTests = 0;
        arrivedForTests = -1;
        absorbedForTests = absorbed();
        if (mc.level == null || !TheAbyss.isIn(mc.level)) {
            return;
        }
        int stage = FollowUpStatePayload.knownStage();
        if (stage == FollowUps.NONE && lastStage != FollowUps.NONE) {
            // (There again: as never absorbed.)
            absorbStart = -1;
            burst = null;
        }
        lastStage = stage;
        Vec3 cam = event.getCamera().getPosition(), middle = RedOrb.middle();
        if (Math.abs(cam.y - middle.y) > 14 || cam.distanceToSqr(middle) > 90 * 90) {
            return;
        }
        float since = since(), sinceGone = since < 0 ? -1 : since - ABSORB_MS;
        boolean flash = sinceGone >= 0 && sinceGone < FLASH_MS;
        if (!flash && (stage != FollowUps.NONE || since >= ABSORB_MS)) {
            return;
        }
        float time = (Freeze.now() % 3_600_000L) / 1000F;
        Matrix4f pose = event.getPoseStack().last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float cx = (float) (middle.x - cam.x), cy = (float) (middle.y - cam.y), cz = (float) (middle.z - cam.z);
        Vector3f into = new Vector3f((float) (absorbInto.x - middle.x), (float) (absorbInto.y - middle.y), (float) (absorbInto.z - middle.z));
        Vector3f right = new Vector3f(event.getCamera().getLeftVector()).negate(), up = new Vector3f(event.getCamera().getUpVector());
        if (flash) {
            // Where the last of it went in: a red flash, wide at once (a wider, fainter one round it), white-hot in its
            // middle, then gone.
            float f = sinceGone / FLASH_MS, size = 0.9F + 2.6F * f, bright = (float) Math.pow(1 - f, 1.4);
            Vector3f at = towardsCamera(new Vector3f(into).add(cx, cy, cz), 0.35F);
            VertexConsumer out = buffers.getBuffer(RenderType.eyes(HALO));
            billboard(out, pose, at.x, at.y, at.z, right, up, size * 1.9F, bright * 0.55F, RED, GREEN, BLUE);
            billboard(out, pose, at.x, at.y, at.z, right, up, size, bright, RED, GREEN, BLUE);
            billboard(out, pose, at.x, at.y, at.z, right, up, size, bright, 255, 60, 40);
            billboard(out, pose, at.x, at.y, at.z, right, up, size * 0.5F, bright, 255, 190, 150);
            buffers.endBatch(RenderType.eyes(HALO));
            return;
        }
        if (burst != null && since >= OrbBurst.CHARGE_MS) {
            pieces(buffers, pose, burst, since - OrbBurst.CHARGE_MS, time, cx, cy, cz, (float) (RedOrb.FLOOR.y + 1.04 - cam.y), right, up);
            return;
        }
        // Whole. (Being absorbed: gathering itself for its bursting.)
        float c = since < 0 ? 0 : Math.min(1, since / OrbBurst.CHARGE_MS);
        float radius = RedOrb.RADIUS * (1 + 0.02F * Mth.sin(time * 1.3F) * (1 - c)) * OrbBurst.chargeSize(c);
        float spin = since < 0 ? time * 0.16F : spinStart + 0.16F * since / 1000F + OrbBurst.chargeSpin(c);
        if (since >= 0) {
            Vector3f shake = OrbBurst.chargeShake(since, new Vector3f());
            cx += shake.x;
            cy += shake.y;
            cz += shake.z;
        }

        roots(buffers, pose, cx, cy, cz);
        // Its skin (each point of it where the ball has it now), lit from the camera; then its cells' glow over it.
        Vector3f[][] at = new Vector3f[DOWN + 1][AROUND + 1];
        float[][] lit = new float[DOWN + 1][AROUND + 1];
        Vector3f toCam = new Vector3f(-cx, -cy, -cz).normalize();
        float cos = Mth.cos(spin), sin = Mth.sin(spin);
        for (int j = 0; j <= DOWN; j++) {
            for (int i = 0; i <= AROUND; i++) {
                float[] u = UNIT[j][i];
                Vector3f n = new Vector3f(u[0] * cos - u[2] * sin, u[1], u[0] * sin + u[2] * cos);
                float flicker = 0.9F + 0.1F * Mth.sin(time * 2.1F + 5 * u[0] + 3 * u[1] + 4 * u[2]);
                lit[j][i] = Math.min(1.25F, (0.56F + 0.44F * Math.max(0, n.dot(toCam))) * flicker + 0.45F * c * c);
                at[j][i] = n.mul(radius).add(cx, cy, cz);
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
        float pulse = 0.55F + 0.2F * Mth.sin(time * 1.7F) + 1.3F * c * c;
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

        // Its glow: round it, and on the floor under it (both more as it gathers itself).
        out = buffers.getBuffer(RenderType.eyes(HALO));
        float breath = 0.82F + 0.18F * Mth.sin(time * 1.3F);
        billboard(out, pose, cx, cy, cz, right, up, RedOrb.RADIUS * (3.1F + 1.1F * c), breath * 0.75F + 0.45F * c, RED, GREEN, BLUE);
        floorGlow(out, pose, cx, (float) (RedOrb.FLOOR.y + 1.04 - cam.y), cz, 4.6F + 1.2F * c, 0.5F * breath + 0.3F * c);
        buffers.endBatch(RenderType.eyes(HALO));
    }

    /**
     * Burst ({@code ms} ago): its flash and the shell of light thrown off it; its shards, its motes, its roots' bits, each
     * where it is now; the glow where they go into OMORI.
     */
    private static void pieces(MultiBufferSource.BufferSource buffers, Matrix4f pose, OrbBurst burst, float ms, float time, float cx, float cy, float cz,
            float floor, Vector3f right, Vector3f up) {
        float small = burst.radius * OrbBurst.SQUEEZE;
        Vector3f middle = new Vector3f(), before = new Vector3f(), cloud = new Vector3f();
        Quaternionf turn = new Quaternionf();
        int drawn = 0, glowing = 0;

        // Its roots' bits: black, turning.
        RenderType rootType = RenderType.entityCutoutNoCull(ROOT);
        VertexConsumer out = buffers.getBuffer(rootType);
        for (OrbBurst.Piece p : burst.pieces) {
            if (p.kind != OrbBurst.ROOT || OrbBurst.gone(p, ms)) {
                continue;
            }
            float e = OrbBurst.drawn(p, ms), half = p.size * (1 - 0.7F * e), angle = p.tumble * ms / 1000F;
            burst.at(p, ms, middle).add(cx, cy, cz);
            Vector3f a = new Vector3f(right).mul(Mth.cos(angle) * half).add(new Vector3f(up).mul(Mth.sin(angle) * half));
            Vector3f b = new Vector3f(up).mul(Mth.cos(angle) * half).sub(new Vector3f(right).mul(Mth.sin(angle) * half));
            rootBit(out, pose, middle.x - a.x - b.x, middle.y - a.y - b.y, middle.z - a.z - b.z, 0, 1);
            rootBit(out, pose, middle.x + a.x - b.x, middle.y + a.y - b.y, middle.z + a.z - b.z, 1, 1);
            rootBit(out, pose, middle.x + a.x + b.x, middle.y + a.y + b.y, middle.z + a.z + b.z, 1, 0);
            rootBit(out, pose, middle.x - a.x + b.x, middle.y - a.y + b.y, middle.z - a.z + b.z, 0, 0);
            drawn++;
        }
        buffers.endBatch(rootType);

        // Its shards: its own faces, each block of them where it is now, tumbling, smaller as it goes into OMORI; red
        // outside (lit from the camera, brighter as they go in), dark inside. Then their cells' glow over their outsides.
        for (int pass = 0; pass < 2; pass++) {
            RenderType type = pass == 0 ? RenderType.text(SKIN) : RenderType.eyes(SKIN);
            out = buffers.getBuffer(type);
            for (OrbBurst.Piece p : burst.pieces) {
                if (p.kind != OrbBurst.SHARD || OrbBurst.gone(p, ms)) {
                    continue;
                }
                float e = OrbBurst.drawn(p, ms), size = 1 - 0.82F * (float) Math.pow(e, 1.5);
                burst.at(p, ms, middle).add(cx, cy, cz);
                turn.rotationAxis(p.tumble * ms / 1000F * (1 + 1.5F * e), p.axis.x, p.axis.y, p.axis.z);
                Vector3f toCam = new Vector3f(middle).negate().normalize();
                int wide = p.i1 - p.i0, tall = p.j1 - p.j0;
                Vector3f[][] at = new Vector3f[tall + 1][wide + 1];
                float[][] lit = new float[tall + 1][wide + 1];
                float flicker = 0.88F + 0.12F * Mth.sin(time * 6 + p.heat * 40);
                for (int b = 0; b <= tall; b++) {
                    for (int a = 0; a <= wide; a++) {
                        float[] u = UNIT[p.j0 + b][p.i0 + a];
                        Vector3f unit = burst.turned(new Vector3f(u[0], u[1], u[2])), n = turn.transform(new Vector3f(unit));
                        lit[b][a] = (0.56F + 0.44F * Math.max(0, n.dot(toCam))) * flicker + 0.45F * e;
                        at[b][a] = turn.transform(unit.mul(small).sub(p.from).mul(size)).add(middle);
                        if (pass == 1) {
                            at[b][a].add(n.mul(0.02F * size));
                        }
                    }
                }
                for (int b = 0; b < tall; b++) {
                    for (int a = 0; a < wide; a++) {
                        int i = p.i0 + a, j = p.j0 + b;
                        if (pass == 0) {
                            skin(out, pose, at[b][a], lit[b][a], i, j);
                            skin(out, pose, at[b][a + 1], lit[b][a + 1], i + 1, j);
                            skin(out, pose, at[b + 1][a + 1], lit[b + 1][a + 1], i + 1, j + 1);
                            skin(out, pose, at[b + 1][a], lit[b + 1][a], i, j + 1);
                            // (Its other side: what is seen of it from inside.)
                            float dark = 0.2F + 0.2F * e;
                            skin(out, pose, at[b + 1][a], dark, i, j + 1);
                            skin(out, pose, at[b + 1][a + 1], dark, i + 1, j + 1);
                            skin(out, pose, at[b][a + 1], dark, i + 1, j);
                            skin(out, pose, at[b][a], dark, i, j);
                        } else {
                            float hot = 1.15F + 1.0F * e;
                            glowPoint(out, pose, at[b][a], hot * lit[b][a], i, j);
                            glowPoint(out, pose, at[b][a + 1], hot * lit[b][a + 1], i + 1, j);
                            glowPoint(out, pose, at[b + 1][a + 1], hot * lit[b + 1][a + 1], i + 1, j + 1);
                            glowPoint(out, pose, at[b + 1][a], hot * lit[b + 1][a], i, j + 1);
                        }
                    }
                }
                if (pass == 0) {
                    drawn++;
                    glowing++;
                    cloud.add(middle);
                }
            }
            if (pass == 1 && ms < SHELL_MS) {
                // The shell of light thrown off it as it bursts: its own web, wider and wider, fainter and fainter.
                float f = ms / SHELL_MS, wide = small * (1 + 2.4F * (float) Math.pow(f, 0.6)), bright = 0.85F * (float) Math.pow(1 - f, 1.6);
                for (int j = 0; j < DOWN; j++) {
                    for (int i = 0; i < AROUND; i++) {
                        for (int[] corner : new int[][]{{j, i}, {j, i + 1}, {j + 1, i + 1}, {j + 1, i}}) {
                            float[] u = UNIT[corner[0]][corner[1]];
                            Vector3f unit = burst.turned(new Vector3f(u[0], u[1], u[2])).mul(wide).add(cx, cy, cz);
                            glowPoint(out, pose, unit, bright / 0.6F, corner[1], corner[0]);
                        }
                    }
                }
            }
            buffers.endBatch(type);
        }

        out = buffers.getBuffer(RenderType.eyes(HALO));
        // What is left of its own glow, round where it was and on the floor under it; its flash as it bursts.
        float left = 1 - Mth.clamp(ms / 250F, 0, 1);
        if (left > 0) {
            billboard(out, pose, cx, cy, cz, right, up, RedOrb.RADIUS * 4.2F, 1.2F * left, RED, GREEN, BLUE);
            floorGlow(out, pose, cx, floor, cz, 5.8F, 0.8F * left);
        }
        if (ms < BURST_FLASH_MS) {
            float f = ms / BURST_FLASH_MS, bright = 1.5F * (1 - f) * (1 - f);
            billboard(out, pose, cx, cy, cz, right, up, RedOrb.RADIUS * (2.2F + 5.5F * f), bright, 255, 120, 80);
            billboard(out, pose, cx, cy, cz, right, up, RedOrb.RADIUS * (1.2F + 2.4F * f), bright, 255, 225, 200);
        }
        // Its motes: each a point of light and the tail it leaves, from red to white-hot; smaller as they go into OMORI.
        for (OrbBurst.Piece p : burst.pieces) {
            if (p.kind != OrbBurst.MOTE || OrbBurst.gone(p, ms)) {
                continue;
            }
            float e = OrbBurst.drawn(p, ms), half = p.size * (1 - 0.7F * e) * (0.85F + 0.15F * Mth.sin(time * 11 + p.phase));
            float heat = Math.min(1, p.heat + 0.35F * e), bright = 0.8F + 0.2F * Mth.sin(time * 8 + p.phase * 3);
            int r = 255, g = (int) (16 + 150 * heat * heat), b = (int) (12 + 115 * heat * heat * heat);
            burst.at(p, ms, middle).add(cx, cy, cz);
            burst.at(p, ms - TAIL_MS, before).add(cx, cy, cz);
            billboard(out, pose, middle.x, middle.y, middle.z, right, up, half * 2.6F, bright, r, g, b);
            tail(out, pose, before, middle, half * 2.6F, bright * 0.85F, r, g, b);
            drawn++;
            glowing++;
            cloud.add(middle);
        }
        // Its own red glow still, about the middle of what is left of it and on the floor under that: going with them, less and less.
        if (glowing > 0) {
            float much = (float) glowing / shining(burst), in = Mth.clamp(ms / 200F, 0, 1);
            cloud.div(glowing);
            billboard(out, pose, cloud.x, cloud.y, cloud.z, right, up, 1.3F + 2.4F * Mth.sqrt(much), 0.5F * in * (float) Math.pow(much, 0.7), RED, GREEN, BLUE);
            floorGlow(out, pose, cloud.x, floor, cloud.z, 2.6F + 2.6F * much, 0.42F * in * much);
        }
        // Where they go in: a glow at OMORI's chest, the bigger and brighter the more of it is in.
        float arrived = burst.arrived(ms);
        if (arrived > 0 || ms > OrbBurst.HANG_MS) {
            Vector3f at = towardsCamera(new Vector3f(burst.into).add(cx, cy, cz), 0.35F);
            float beat = 0.9F + 0.1F * Mth.sin(time * 23);
            billboard(out, pose, at.x, at.y, at.z, right, up, 0.3F + 0.85F * Mth.sqrt(arrived), (0.1F + 0.75F * arrived) * beat, RED, GREEN, BLUE);
            billboard(out, pose, at.x, at.y, at.z, right, up, 0.12F + 0.4F * arrived, arrived * beat, 255, 170, 130);
        }
        buffers.endBatch(RenderType.eyes(HALO));
        piecesForTests = drawn;
        arrivedForTests = arrived;
    }

    /** How many of its pieces have light of their own (its shards and its motes; not its roots' bits). */
    private static int shining(OrbBurst burst) {
        int n = 0;
        for (OrbBurst.Piece p : burst.pieces) {
            n += p.kind == OrbBurst.ROOT ? 0 : 1;
        }
        return Math.max(1, n);
    }

    /** That place (from the camera), a little nearer the camera: what is drawn there lies over what stands there. */
    private static Vector3f towardsCamera(Vector3f at, float by) {
        float far = at.length();
        return far < by + 0.1F ? at : at.mul((far - by) / far);
    }

    private static void skin(VertexConsumer out, Matrix4f pose, Vector3f p, float lit, int i, int j) {
        int c = (int) (255 * Mth.clamp(lit, 0, 1));
        out.addVertex(pose, p.x, p.y, p.z).setColor(c, c, c, 255).setUv((float) i / AROUND, (float) j / DOWN).setLight(LightTexture.FULL_BRIGHT);
    }

    /** (A little out from its skin, so the glow lies over it.) */
    private static void glow(VertexConsumer out, Matrix4f pose, Vector3f p, float cx, float cy, float cz, float bright, int i, int j) {
        glowPoint(out, pose, new Vector3f(cx + (p.x - cx) * 1.012F, cy + (p.y - cy) * 1.012F, cz + (p.z - cz) * 1.012F), bright, i, j);
    }

    /** A point of its skin's own light (added to what is behind it), so bright. */
    private static void glowPoint(VertexConsumer out, Matrix4f pose, Vector3f p, float bright, int i, int j) {
        int c = (int) (255 * Mth.clamp(bright * 0.6F, 0, 1));
        out.addVertex(pose, p.x, p.y, p.z).setColor(c, c, c, 255).setUv((float) i / AROUND, (float) j / DOWN).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** A point of the round glow's picture in that colour, so bright (added to what is behind it). */
    private static void lightPoint(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v, float bright, int r, int g, int b) {
        float k = Mth.clamp(bright, 0, 1);
        out.addVertex(pose, x, y, z).setColor((int) (r * k), (int) (g * k), (int) (b * k), 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** The round glow's picture facing the camera, its middle there, so big (half its side) and so bright; seen from either side. */
    private static void billboard(VertexConsumer out, Matrix4f pose, float x, float y, float z, Vector3f right, Vector3f up, float half, float bright,
            int r, int g, int b) {
        if (bright <= 0.004F || half <= 0) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            float rx = right.x * half * side, ry = right.y * half * side, rz = right.z * half * side;
            float ux = up.x * half, uy = up.y * half, uz = up.z * half;
            lightPoint(out, pose, x - rx - ux, y - ry - uy, z - rz - uz, 0, 1, bright, r, g, b);
            lightPoint(out, pose, x + rx - ux, y + ry - uy, z + rz - uz, 1, 1, bright, r, g, b);
            lightPoint(out, pose, x + rx + ux, y + ry + uy, z + rz + uz, 1, 0, bright, r, g, b);
            lightPoint(out, pose, x - rx + ux, y - ry + uy, z - rz + uz, 0, 0, bright, r, g, b);
        }
    }

    /**
     * A mote's tail: the glow's picture's half, drawn out from where the mote was to where it is (nothing where it was,
     * brightest where it is), as wide as the mote, facing the camera; seen from either side.
     */
    private static void tail(VertexConsumer out, Matrix4f pose, Vector3f from, Vector3f to, float half, float bright, int r, int g, int b) {
        Vector3f along = new Vector3f(to).sub(from);
        if (along.lengthSquared() < half * half * 0.25F) {
            return;
        }
        Vector3f across = new Vector3f(along).cross(to);
        if (across.lengthSquared() < 1e-8F) {
            // (Coming straight at the camera: nothing of it to see from the side.)
            return;
        }
        across.normalize().mul(half);
        for (int side = -1; side <= 1; side += 2) {
            float ax = across.x * side, ay = across.y * side, az = across.z * side;
            lightPoint(out, pose, from.x - ax, from.y - ay, from.z - az, 0, 0, bright, r, g, b);
            lightPoint(out, pose, to.x - ax, to.y - ay, to.z - az, 0.5F, 0, bright, r, g, b);
            lightPoint(out, pose, to.x + ax, to.y + ay, to.z + az, 0.5F, 1, bright, r, g, b);
            lightPoint(out, pose, from.x + ax, from.y + ay, from.z + az, 0, 1, bright, r, g, b);
        }
    }

    /** Its red glow on the floor under it: so wide (half its side), so bright; seen from either side. */
    private static void floorGlow(VertexConsumer out, Matrix4f pose, float cx, float floor, float cz, float wide, float bright) {
        if (wide <= 0.05F || bright <= 0.004F) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            lightPoint(out, pose, cx - wide, floor, cz - wide * side, 0, 0, bright, RED, GREEN, BLUE);
            lightPoint(out, pose, cx - wide, floor, cz + wide * side, 0, 1, bright, RED, GREEN, BLUE);
            lightPoint(out, pose, cx + wide, floor, cz + wide * side, 1, 1, bright, RED, GREEN, BLUE);
            lightPoint(out, pose, cx + wide, floor, cz - wide * side, 1, 0, bright, RED, GREEN, BLUE);
        }
    }

    /** Its roots: each a tube bending from its skin out to its end in the rock, thinner the further out. */
    private static void roots(MultiBufferSource.BufferSource buffers, Matrix4f pose, float cx, float cy, float cz) {
        RenderType type = RenderType.entityCutoutNoCull(ROOT);
        VertexConsumer out = buffers.getBuffer(type);
        int along = 12, sides = 6;
        for (OrbBurst.Root root : OrbBurst.ROOTS) {
            Vector3f[] middle = new Vector3f[along + 1];
            for (int s = 0; s <= along; s++) {
                middle[s] = root.at((float) s / along, RedOrb.RADIUS, new Vector3f());
            }
            for (int s = 0; s < along; s++) {
                float t0 = (float) s / along, t1 = (float) (s + 1) / along;
                Vector3f way = new Vector3f(middle[s + 1]).sub(middle[s]).normalize();
                Vector3f a = Math.abs(way.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
                Vector3f u = new Vector3f(way).cross(a).normalize(), v = new Vector3f(way).cross(u).normalize();
                float r0 = root.thick() * (1 - 0.8F * t0), r1 = root.thick() * (1 - 0.8F * t1);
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

    private static void rootBit(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v) {
        out.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0, 1, 0);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        absorbStart = -1;
        burst = null;
        lastStage = 0;
        FollowUpStatePayload.forget();
    }
}
