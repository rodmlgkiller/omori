package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.client.LastStandClient;
import com.omori.omorimod.client.something.BasilSomethingRound;
import com.omori.omorimod.stranger.StrangerLastStand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * What STRANGER's last stand shows in the world (client/LastStandClient has its times): the red rings of its reach on the
 * boards; its SOMETHING's tendrils whipping out all round as each wave of its lashes lands; in the third, tendrils left
 * stuck in the floor, the walls and the ceiling, the dark cracked where each went in, and rubble falling; in its cutscene,
 * tendrils up to the ceiling tearing a crack open onto a red void, and its light down on whoever is there.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LastStandRenderer {

    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/white.png");
    /** Blocks a pixel of the SOMETHING's drawing is, as round STRANGER. */
    private static final float PIXEL = BasilSomethingRound.SCALE * 0.9375F / 16;
    /** Its tendrils' colours here (a little lighter than round it: against the dark of the void they would be lost). */
    private static final int LIMB = 0x17121C, LIMB_DARK = 0x0D0A11, LIMB_TIP = 0x2E2032;
    /** How high its hips are over the boards, down on its hands. */
    private static final double HIPS = 0.45;
    /** Tendrils in each wave of each ring. */
    private static final int[] LASHES = {6, 9, 14};
    /** Tendrils it leaves stuck, by the third ring's end. */
    private static final int STUCK = 30;

    private LastStandRenderer() {
    }

    // ---------------------------------------------------------------- what is thrown about

    private static final class Chunk {
        Vec3 at, was, speed;
        float spin, turn, size;
        int colour, age, landed = -1;
    }

    private static final List<Chunk> CHUNKS = new ArrayList<>();

    private record Stuck(Vec3 at, Vec3 normal, float from, Vec3 bend, float thick, int seed) {
    }

    private static final List<Stuck> STUCKS = new ArrayList<>();
    private static long stuckFor = -1;

    /** For tests: how many of each were drawn last (rings, lashes, stuck), and the crack's width, the beam's length. */
    private static int ringsDrawn, lashesDrawn, stuckDrawn;
    private static float crackDrawn, beamDrawn;
    private static long drawnAt;
    /** The camera, as the glow is drawn: taken off each point before it is a float (far from the world's middle). */
    private static Vec3 eye = Vec3.ZERO;

    public static float[] drawnForTests() {
        return net.minecraft.Util.getMillis() - drawnAt < 250 ? new float[]{ringsDrawn, lashesDrawn, stuckDrawn, crackDrawn, beamDrawn}
                : new float[5];
    }

    public static int chunksForTests() {
        return CHUNKS.size();
    }

    public static void clear() {
        CHUNKS.clear();
        STUCKS.clear();
        stuckFor = -1;
    }

    private static float hash(long seed, int a, int b) {
        long h = seed * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL + b * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 40) / (float) (1 << 24);
    }

    // ---------------------------------------------------------------- each tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) {
            return;
        }
        float a = LastStandClient.attackAge(0);
        tickChunks(level, a);
        if (a < 0) {
            return;
        }
        blows(level, (int) a);
        if (a >= StrangerLastStand.THIRD && a < StrangerLastStand.ENDS) {
            Vec3 min = LastStandClient.min(), max = LastStandClient.max();
            for (int i = 0; i < 3; i++) {
                level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.GRAVEL.defaultBlockState()),
                        Mth.lerp(level.random.nextDouble(), min.x, max.x), max.y - level.random.nextDouble() * 2,
                        Mth.lerp(level.random.nextDouble(), min.z, max.z), 0, 0, 0);
            }
        }
        float t = LastStandClient.cutAge(0);
        if (t >= StrangerLastStand.LIGHT + 6 && t < StrangerLastStand.FADE) {
            for (int id : LastStandClient.players()) {
                Entity entity = level.getEntity(id);
                if (entity != null) {
                    // (Round them, not before their eyes.)
                    double angle = level.random.nextDouble() * Math.PI * 2, far = 1.3 + level.random.nextDouble() * 1.3;
                    level.addParticle(new DustParticleOptions(new Vector3f(1, 0.08F, 0.08F), 0.5F),
                            entity.getX() + Math.cos(angle) * far, entity.getY() + level.random.nextDouble() * 1.2,
                            entity.getZ() + Math.sin(angle) * far, 0, 0.03, 0);
                }
            }
        }
    }

    /** As each wave lands: the boards' splinters and ink where its tendrils strike. */
    private static void blows(ClientLevel level, int a) {
        int ring = StrangerLastStand.lashing(a);
        if (ring < 0 || (a - StrangerLastStand.from(ring) - StrangerLastStand.LANDS) % StrangerLastStand.EVERY[ring] != 0
                || a < StrangerLastStand.from(ring) + StrangerLastStand.LANDS) {
            return;
        }
        for (int i = 0; i < LASHES[ring]; i++) {
            Vec3 tip = tip(ring, a, i);
            for (int k = 0; k < 5 + ring * 2; k++) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()),
                        tip.x + (level.random.nextDouble() - 0.5) * 0.4, tip.y + 0.1, tip.z + (level.random.nextDouble() - 0.5) * 0.4,
                        (level.random.nextDouble() - 0.5) * 0.3, 0.2 + level.random.nextDouble() * 0.25,
                        (level.random.nextDouble() - 0.5) * 0.3);
            }
            level.addParticle(ParticleTypes.SQUID_INK, tip.x, tip.y + 0.05, tip.z, 0, 0.02, 0);
        }
    }

    private static void tickChunks(ClientLevel level, float a) {
        Vec3 min = LastStandClient.min(), max = LastStandClient.max();
        if (a >= StrangerLastStand.THIRD && a < StrangerLastStand.ENDS + 6) {
            int many = 1 + (a > StrangerLastStand.THIRD + 40 ? 1 : 0) + (level.random.nextInt(2) == 0 ? 1 : 0);
            for (int i = 0; i < many; i++) {
                Chunk c = new Chunk();
                c.at = c.was = new Vec3(Mth.lerp(level.random.nextDouble(), min.x, max.x), max.y - level.random.nextDouble(),
                        Mth.lerp(level.random.nextDouble(), min.z, max.z));
                c.speed = new Vec3((level.random.nextDouble() - 0.5) * 0.04, -0.05, (level.random.nextDouble() - 0.5) * 0.04);
                c.size = 0.16F + level.random.nextFloat() * level.random.nextFloat() * 0.5F;
                c.turn = level.random.nextFloat() * 360;
                c.spin = (level.random.nextFloat() - 0.5F) * 24;
                int kind = level.random.nextInt(5);
                c.colour = kind == 0 ? 0x6B4A2E : kind == 1 ? 0x221C1F : kind == 2 ? 0x4A4448 : 0x6E686C;
                CHUNKS.add(c);
            }
        }
        for (Iterator<Chunk> it = CHUNKS.iterator(); it.hasNext(); ) {
            Chunk c = it.next();
            c.age++;
            c.was = c.at;
            if (c.landed >= 0) {
                if (++c.landed > 26 || a < 0) {
                    it.remove();
                }
                continue;
            }
            c.speed = c.speed.add(0, -0.045, 0).scale(0.985);
            c.at = c.at.add(c.speed);
            c.turn += c.spin;
            double floor = min.y + c.size / 2;
            if (c.at.y <= floor) {
                c.at = new Vec3(c.at.x, floor, c.at.z);
                c.was = c.at;
                c.landed = 0;
                for (int k = 0; k < 4; k++) {
                    level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAVEL.defaultBlockState()), c.at.x, floor, c.at.z,
                            (level.random.nextDouble() - 0.5) * 0.25, 0.15, (level.random.nextDouble() - 0.5) * 0.25);
                }
                if (c.size > 0.4F) {
                    level.playLocalSound(c.at.x, c.at.y, c.at.z, com.omori.omorimod.abyss.TheAbyss.sound("something.se.gen_just_smash"),
                            net.minecraft.sounds.SoundSource.HOSTILE, 0.5F, 1.2F, false);
                }
            }
            if (c.age > 200) {
                it.remove();
            }
        }
    }

    // ---------------------------------------------------------------- drawn

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES && stage != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float a = LastStandClient.attackAge(partial), t = LastStandClient.cutAge(partial);
        if (mc.level == null || a < 0 && CHUNKS.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        if (stage == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            lashesDrawn = a >= 0 ? lashes(buffers, pose, camera, a) : 0;
            stuckDrawn = a >= 0 ? stuck(mc.level, buffers, pose, camera, a) : 0;
            if (t >= 0) {
                tearing(buffers, pose, camera, t);
            }
            rubble(buffers, pose, camera, partial);
            buffers.endBatch(Cubes.type());
            drawnAt = net.minecraft.Util.getMillis();
            return;
        }
        RenderType glow = RenderType.entityTranslucentEmissive(WHITE);
        VertexConsumer out = buffers.getBuffer(glow);
        eye = camera;
        PoseStack.Pose at = pose.last();
        ringsDrawn = a >= 0 ? rings(out, at, a) : 0;
        if (a >= 0) {
            cracks(out, at, a);
        }
        crackDrawn = t >= 0 ? crack(out, at, t) : 0;
        beamDrawn = t >= 0 ? beam(mc.level, out, at, t, partial) : 0;
        buffers.endBatch(glow);
    }

    // ---------------------------------------------------------------- its rings

    private static int rings(VertexConsumer out, PoseStack.Pose pose, float a) {
        float gone = ease((a - StrangerLastStand.ENDS) / 20F);
        if (gone >= 1) {
            return 0;
        }
        Vec3 center = LastStandClient.center();
        int lashing = StrangerLastStand.lashing(a), shown = 0;
        float[] appear = {0, StrangerLastStand.RING_TWO, StrangerLastStand.RING_THREE};
        for (int ring = 0; ring < 3; ring++) {
            if (a < appear[ring]) {
                continue;
            }
            shown++;
            float grow = ease((a - appear[ring]) / 9F);
            double r = StrangerLastStand.radius(ring) * grow, y = center.y + 0.018 + ring * 0.004;
            boolean active = ring == lashing;
            float beat = 0.75F + 0.25F * Mth.sin(a * (active ? 1.1F : 0.6F) + ring);
            float alpha = (active ? 0.95F : 0.6F) * beat * (1 - gone);
            int rim = argb(alpha, 0xE80C18), inner = argb(alpha * 0.12F, 0xE80C18);
            // (The outermost shown faintly filled.)
            boolean outermost = ring == 2 || a < appear[ring + 1];
            int parts = 40 + ring * 24;
            for (int i = 0; i < parts; i++) {
                double a0 = Math.PI * 2 * i / parts, a1 = Math.PI * 2 * (i + 1) / parts;
                Vec3 o0 = around(center, r, a0, y), o1 = around(center, r, a1, y);
                Vec3 i0 = around(center, Math.max(0, r - 0.2), a0, y), i1 = around(center, Math.max(0, r - 0.2), a1, y);
                quad(out, pose, i0, rim, o0, rim, o1, rim, i1, rim);
                if (outermost) {
                    Vec3 mid = new Vec3(center.x, y, center.z);
                    quad(out, pose, mid, 0x00E80C18, i0, inner, i1, inner, mid, 0x00E80C18);
                }
            }
        }
        return shown;
    }

    private static Vec3 around(Vec3 center, double r, double angle, double y) {
        return new Vec3(center.x + Math.cos(angle) * r, y, center.z + Math.sin(angle) * r);
    }

    // ---------------------------------------------------------------- its lashes

    /** Where that tendril of that wave of that ring strikes. */
    private static Vec3 tip(int ring, int wave, int i) {
        long seed = LastStandClient.attackAt();
        Vec3 center = LastStandClient.center(), min = LastStandClient.min(), max = LastStandClient.max();
        float h1 = hash(seed, wave * 31 + i, 1), h2 = hash(seed, wave * 31 + i, 2);
        double angle = (i + 0.7 * (h1 - 0.5)) / LASHES[ring] * Math.PI * 2 + wave * 0.61;
        double far = StrangerLastStand.radius(ring) * (0.55 + 0.45 * h2);
        Vec3 at = around(center, far, angle, center.y + 0.14);
        double x = Mth.clamp(at.x, min.x - 0.3, max.x + 0.3), z = Mth.clamp(at.z, min.z - 0.3, max.z + 0.3);
        // (Past the room's edge: up against it, into the dark.)
        return x == at.x && z == at.z ? at : new Vec3(x, center.y + 0.6 + 3 * h1, z);
    }

    private static int lashes(MultiBufferSource buffers, PoseStack pose, Vec3 camera, float a) {
        int drawn = 0;
        Vec3 root = LastStandClient.center().add(0, HIPS, 0);
        for (int ring = 0; ring < 3; ring++) {
            int start = StrangerLastStand.from(ring), end = ring == 2 ? StrangerLastStand.ENDS : StrangerLastStand.from(ring + 1);
            for (int wave = start + StrangerLastStand.LANDS; wave < end; wave += StrangerLastStand.EVERY[ring]) {
                float begins = Math.max(start, wave - 9), s = a - begins, lands = wave - begins;
                if (s < 0 || a > wave + 10) {
                    continue;
                }
                for (int i = 0; i < LASHES[ring]; i++) {
                    drawn += lash(buffers, pose, camera, root, tip(ring, wave, i), ring, s, lands, a, wave * 7 + i);
                }
            }
        }
        return drawn;
    }

    /** One tendril: out and up over it, then down on its mark, lying there a moment, drawn back. */
    private static int lash(MultiBufferSource buffers, PoseStack pose, Vec3 camera, Vec3 root, Vec3 tip, int ring, float s, float lands,
                            float a, int seed) {
        Vec3 flat = tip.subtract(root).multiply(1, 0, 1);
        double far = flat.length();
        Vec3 f = far < 1e-4 ? new Vec3(1, 0, 0) : flat.scale(1 / far), up = new Vec3(0, 1, 0);
        double high = 2.2 + ring * 1.3 + 0.9 * hash(seed, 3, 0);
        Vec3[] reared = {f.scale(far * 0.12).add(up.scale(high * 0.55)), f.scale(far * 0.3).add(up.scale(high)),
                f.scale(far * 0.52).add(up.scale(high * 0.95))};
        Vec3[] down = {f.scale(far * 0.3).add(up.scale(0.9 + ring * 0.45)), f.scale(far * 0.66).add(up.scale(0.55 + ring * 0.3)),
                tip.subtract(root)};
        float windUp = Math.max(1, lands - 3), reach;
        Vec3[] shape;
        if (s < windUp) {
            reach = ease(s / windUp);
            shape = reared;
        } else if (s < lands) {
            float k = (s - windUp) / (lands - windUp);
            k *= k;
            shape = new Vec3[3];
            for (int i = 0; i < 3; i++) {
                shape[i] = reared[i].lerp(down[i], k);
            }
            shape[1] = shape[1].add(0, 0.8 * Math.sin(Math.PI * k), 0);
            reach = 1;
        } else {
            shape = down;
            reach = s < lands + 3 ? 1 : 1 - ease((s - lands - 3) / 7);
        }
        if (reach <= 0.02F) {
            return 0;
        }
        float[][] way = {{0, 0, 0}, pixels(shape[0]), pixels(shape[1]), pixels(shape[2])};
        tendril(buffers, pose, camera, root, a + seed * 3, way, 0.3F + 0.09F * ring, reach);
        return 1;
    }

    private static void tendril(MultiBufferSource buffers, PoseStack pose, Vec3 camera, Vec3 root, float time, float[][] way, float thick,
                                float reach) {
        pose.pushPose();
        pose.translate(root.x - camera.x, root.y - camera.y, root.z - camera.z);
        pose.scale(PIXEL, PIXEL, PIXEL);
        BasilSomethingRound.lash(buffers, pose, time, way, thick / PIXEL, reach, LIMB, LIMB_DARK, LIMB_TIP, true);
        pose.popPose();
    }

    private static float[] pixels(Vec3 v) {
        return new float[]{(float) (v.x / PIXEL), (float) (v.y / PIXEL), (float) (v.z / PIXEL)};
    }

    // ---------------------------------------------------------------- those it leaves stuck

    /** Where each goes in, once (floor, walls, ceiling: the room's, or the first block on the way). */
    private static void stickOut(ClientLevel level) {
        long seed = LastStandClient.attackAt();
        if (stuckFor == seed) {
            return;
        }
        stuckFor = seed;
        STUCKS.clear();
        Vec3 center = LastStandClient.center(), min = LastStandClient.min(), max = LastStandClient.max();
        Vec3 hips = center.add(0, 0.6, 0);
        for (int i = 0; i < STUCK; i++) {
            // (In turn a wall, the floor, a wall, the ceiling...)
            int where = i % 4 == 1 ? 0 : i % 4 == 3 ? 2 : 1;
            float h1 = hash(seed, i, 11), h2 = hash(seed, i, 12), h3 = hash(seed, i, 13);
            Vec3 at, normal;
            if (where == 0) {
                double angle = i * 2.4 + h1, far = 2.8 + h2 * 10;
                at = around(center, far, angle, min.y);
                at = new Vec3(Mth.clamp(at.x, min.x + 0.5, max.x - 0.5), min.y, Mth.clamp(at.z, min.z + 0.5, max.z - 0.5));
                normal = new Vec3(0, 1, 0);
            } else if (where == 1) {
                int side = (i / 2) % 4;
                double along = 0.08 + 0.84 * h1, high = 0.8 + h2 * (max.y - min.y - 1.6);
                if (side < 2) {
                    at = new Vec3(side == 0 ? min.x : max.x, min.y + high, Mth.lerp(along, min.z, max.z));
                    normal = new Vec3(side == 0 ? 1 : -1, 0, 0);
                } else {
                    at = new Vec3(Mth.lerp(along, min.x, max.x), min.y + high, side == 2 ? min.z : max.z);
                    normal = new Vec3(0, 0, side == 2 ? 1 : -1);
                }
            } else {
                at = new Vec3(Mth.lerp(h1, min.x + 1, max.x - 1), max.y, Mth.lerp(h2, min.z + 1, max.z - 1));
                normal = new Vec3(0, -1, 0);
            }
            Vec3 way = at.subtract(hips).normalize();
            BlockHitResult hit = level.clip(new ClipContext(hips.add(way.scale(1.4)), at.add(way.scale(0.3)), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() == HitResult.Type.BLOCK && !hit.isInside()) {
                at = hit.getLocation();
                normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            }
            Vec3 across = at.subtract(hips).cross(new Vec3(0, 1, 0));
            across = across.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : across.normalize();
            Vec3 bend = across.scale((h3 - 0.5) * 2.6).add(0, where == 2 ? 0 : 0.5 + h2 * 1.8, 0);
            float from = StrangerLastStand.THIRD + 6 + (hash(seed, i, 14) * 0.4F + 0.6F * i / STUCK) * (StrangerLastStand.ENDS - StrangerLastStand.THIRD - 16);
            STUCKS.add(new Stuck(at, normal, from, bend, 0.24F + h3 * 0.16F, i * 13 + 5));
        }
    }

    private static int stuck(ClientLevel level, MultiBufferSource buffers, PoseStack pose, Vec3 camera, float a) {
        if (a < StrangerLastStand.THIRD) {
            return 0;
        }
        stickOut(level);
        int drawn = 0;
        Vec3 root = LastStandClient.center().add(0, HIPS, 0);
        // (Those between OMORI's eyes and the crack draw back as it is torn open.)
        float t = LastStandClient.cutAge(a % 1);
        Vec3 eye = t >= 0 ? viewer() : null;
        float back = ease((t - (StrangerLastStand.TEAR - 16)) / 14F);
        for (Stuck s : STUCKS) {
            float reach = ease((a - s.from) / 5);
            if (reach <= 0) {
                continue;
            }
            Vec3 tip = s.at.subtract(s.normal.scale(0.35)).subtract(root);
            Vec3 first = tip.scale(0.3).add(s.bend), second = tip.scale(0.68).add(s.bend.scale(0.55));
            if (eye != null && inTheWay(eye, root, first.add(root), second.add(root), tip.add(root))) {
                reach *= 1 - back;
                if (reach <= 0.02F) {
                    continue;
                }
            }
            float[][] way = {{0, 0, 0}, pixels(first), pixels(second), pixels(tip)};
            // (Pulsing slowly where they went in, not thrashing.)
            tendril(buffers, pose, camera, root, a * 0.3F + s.seed * 5, way, s.thick, reach);
            drawn++;
        }
        return drawn;
    }

    /** The eyes of this client's player as its cutscene is shown to it, or null. */
    @Nullable
    private static Vec3 viewer() {
        Entity me = Minecraft.getInstance().player;
        for (int id : LastStandClient.players()) {
            if (me != null && id == me.getId()) {
                return me.getEyePosition();
            }
        }
        return null;
    }

    /** Whether the way through those points is between those eyes and the crack (a cone widening toward it). */
    private static boolean inTheWay(Vec3 eye, Vec3... points) {
        Vec3 line = LastStandClient.crack().subtract(eye);
        double length = Math.max(1e-4, line.lengthSqr());
        for (int i = 0; i + 1 < points.length; i++) {
            for (int k = 0; k <= 6; k++) {
                Vec3 p = points[i].lerp(points[i + 1], k / 6.0);
                double u = p.subtract(eye).dot(line) / length;
                if (u > 0.05 && u < 1.15 && p.distanceTo(eye.add(line.scale(u))) < 0.6 + 2.2 * u) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The dark cracked where each went in. */
    private static void cracks(VertexConsumer out, PoseStack.Pose pose, float a) {
        long seed = LastStandClient.attackAt();
        for (Stuck s : STUCKS) {
            float grow = ease((a - s.from - 3) / 6);
            if (grow <= 0) {
                continue;
            }
            Vec3 n = s.normal, u = Math.abs(n.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0).cross(n).normalize(), v = n.cross(u).normalize();
            Vec3 c = s.at.add(n.scale(0.03));
            for (int k = 0; k < 7; k++) {
                double angle = (k + hash(seed, s.seed * 8 + k, 21)) / 7 * Math.PI * 2, far = (0.45 + hash(seed, s.seed * 8 + k, 22) * 0.8) * grow;
                double turn = (hash(seed, s.seed * 8 + k, 23) - 0.5) * 0.9;
                Vec3 mid = c.add(u.scale(Math.cos(angle) * far * 0.5)).add(v.scale(Math.sin(angle) * far * 0.5));
                Vec3 end = c.add(u.scale(Math.cos(angle + turn) * far)).add(v.scale(Math.sin(angle + turn) * far));
                line(out, pose, c, mid, n, 0.045, argb(0.75F, 0x8C7690));
                line(out, pose, mid, end, n, 0.028, argb(0.55F, 0x8C7690));
            }
        }
    }

    /** A thin strip from {@code a} to {@code b} on the face looking {@code n}. */
    private static void line(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 n, double half, int colour) {
        Vec3 side = b.subtract(a).cross(n);
        if (side.lengthSqr() < 1e-8) {
            return;
        }
        side = side.normalize().scale(half);
        quad(out, pose, a.add(side), colour, b.add(side.scale(0.4)), colour, b.subtract(side.scale(0.4)), colour, a.subtract(side), colour);
    }

    // ---------------------------------------------------------------- rubble

    private static void rubble(MultiBufferSource buffers, PoseStack pose, Vec3 camera, float partial) {
        if (CHUNKS.isEmpty()) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(Cubes.type());
        for (Chunk c : CHUNKS) {
            Vec3 at = c.was.lerp(c.at, partial);
            float size = c.size * (c.landed < 0 ? 1 : 1 - ease((c.landed - 18) / 8F)) / 2;
            if (size <= 0.005F) {
                continue;
            }
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            float turn = c.landed < 0 ? c.turn + c.spin * partial : c.turn;
            pose.mulPose(Axis.YP.rotationDegrees(turn));
            if (c.landed < 0) {
                pose.mulPose(Axis.XP.rotationDegrees(turn * 0.7F));
            }
            Cubes.box(out, pose, -size, -size, -size, size, size * 0.8F, size, c.colour);
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- the crack in the ceiling

    /** How far open it is torn (0 to 1), in three tugs. */
    private static float open(float t) {
        float k = (t - StrangerLastStand.TEAR) / (StrangerLastStand.TORN - StrangerLastStand.TEAR);
        return 0.28F * ease(k / 0.2F) + 0.34F * ease((k - 0.36F) / 0.2F) + 0.38F * ease((k - 0.72F) / 0.28F);
    }

    /** The crack's half length and half width, torn whole (blocks). */
    private static final double LONG = 3.8, WIDE = 1.7;
    private static final int EDGES = 16;

    /** Toward STRANGER from the crack; along the crack (across that). */
    private static Vec3 toward() {
        Vec3 d = LastStandClient.center().subtract(LastStandClient.crack()).multiply(1, 0, 1);
        return d.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : d.normalize();
    }

    /** The point of its edge on that side (-1, 1), {@code s} of the way along (-1 to 1), at that tick. */
    private static Vec3 edge(int side, float s, float t) {
        long seed = LastStandClient.attackAt();
        Vec3 d = toward(), along = d.cross(new Vec3(0, 1, 0)), crack = LastStandClient.crack();
        float hair = ease((t - (StrangerLastStand.TEAR - 9)) / 9F), open = open(t);
        int i = Math.round((s + 1) / 2 * EDGES);
        double taper = Math.pow(Math.max(0, 1 - s * s), 0.55);
        double wide = WIDE * open * taper * (0.85 + 0.45 * hash(seed, i, 40 + side))
                + 0.035 * taper + (hash(seed, i, 50 + side) - 0.5) * (0.12 + 0.3 * open) * Math.pow(Math.max(0, 1 - s * s), 0.3);
        double wander = (hash(seed, i, 60) - 0.5) * 0.5 * Math.pow(Math.max(0, 1 - s * s), 0.3);
        return crack.add(along.scale(s * LONG * hair)).add(d.scale(wander + side * Math.max(0, wide))).add(0, -0.02, 0);
    }

    private static float crack(VertexConsumer out, PoseStack.Pose pose, float t) {
        if (t < StrangerLastStand.TEAR - 9) {
            return 0;
        }
        long seed = LastStandClient.attackAt();
        float open = open(t);
        Vec3 d = toward(), along = d.cross(new Vec3(0, 1, 0)), crack = LastStandClient.crack();
        float beat = 0.9F + 0.1F * Mth.sin(t * 0.7F);
        int deep = argb(1, 0x9C000E), bright = argb(1, 0xFF2A22), halo = argb(0.55F * open * beat, 0xFF0A18), none = 0x00FF0A18;
        for (int i = 0; i < EDGES; i++) {
            float s0 = -1 + 2F * i / EDGES, s1 = -1 + 2F * (i + 1) / EDGES;
            Vec3 a0 = edge(-1, s0, t), a1 = edge(-1, s1, t), b0 = edge(1, s0, t), b1 = edge(1, s1, t);
            Vec3 m0 = a0.lerp(b0, 0.5), m1 = a1.lerp(b1, 0.5);
            // (The void: bright down its middle.)
            quad(out, pose, a0, deep, a1, deep, m1, bright, m0, bright);
            quad(out, pose, m0, bright, m1, bright, b1, deep, b0, deep);
            // (Its glow round it.)
            for (int side = -1; side <= 1; side += 2) {
                Vec3 e0 = side < 0 ? a0 : b0, e1 = side < 0 ? a1 : b1;
                Vec3 o0 = e0.add(d.scale(side * 1.3 * open)).add(along.scale(s0 * 0.7 * open)).add(0, -0.03, 0);
                Vec3 o1 = e1.add(d.scale(side * 1.3 * open)).add(along.scale(s1 * 0.7 * open)).add(0, -0.03, 0);
                quad(out, pose, e0, halo, e1, halo, o1, none, o0, none);
                // (Its torn rim.)
                Vec3 r0 = e0.add(d.scale(side * 0.09)).add(0, -0.035, 0), r1 = e1.add(d.scale(side * 0.09)).add(0, -0.035, 0);
                quad(out, pose, e0.add(0, -0.035, 0), argb(1, 0x1A0004), e1.add(0, -0.035, 0), argb(1, 0x1A0004), r1, argb(1, 0x050000),
                        r0, argb(1, 0x050000));
                // (Pieces of the ceiling hanging off it.)
                if (hash(seed, i, 70 + side) < 0.45F) {
                    Vec3 hang = e0.lerp(e1, 0.5).add(0, -0.15 - 0.55 * hash(seed, i, 72 + side) * open, 0)
                            .add(d.scale(-side * 0.12 * open));
                    quad(out, pose, e0, argb(1, 0x12000A), e1, argb(1, 0x12000A), hang, argb(1, 0x040002), hang, argb(1, 0x040002));
                }
            }
        }
        // (What moves in the void.)
        for (int k = 0; k < 9; k++) {
            double x = (hash(seed, k, 80) - 0.5) * LONG * 1.2 + 0.35 * Math.sin(t * 0.09 + k * 2);
            double z = (hash(seed, k, 81) - 0.5) * WIDE * open * 1.1 + 0.15 * Math.sin(t * 0.13 + k);
            double taper = Math.max(0, 1 - (x / LONG) * (x / LONG));
            if (Math.abs(z) > WIDE * open * taper * 0.75) {
                continue;
            }
            Vec3 c = crack.add(along.scale(x)).add(d.scale(z)).add(0, -0.03, 0);
            double turn = t * 0.05 + k, rx = 0.25 + 0.3 * hash(seed, k, 82), rz = rx * 0.45;
            Vec3 p = along.scale(Math.cos(turn) * rx).add(d.scale(Math.sin(turn) * rx));
            Vec3 q = along.scale(-Math.sin(turn) * rz).add(d.scale(Math.cos(turn) * rz));
            int colour = k % 3 == 0 ? argb(0.55F * open, 0xFFA090) : argb(0.75F * open, 0x5E0008);
            quad(out, pose, c.add(p), colour, c.add(q), colour, c.subtract(p), colour, c.subtract(q), colour);
        }
        return (float) (2 * WIDE * open);
    }

    /**
     * The tendrils that tear it open, up from STRANGER: three hooked over its near edge from below, two over its far edge
     * round its ends (so none crosses the void as OMORI looks up at it).
     */
    private static void tearing(MultiBufferSource buffers, PoseStack pose, Vec3 camera, float t) {
        if (t < StrangerLastStand.RISE_TENDRILS) {
            return;
        }
        Vec3 center = LastStandClient.center(), d = toward(), along = d.cross(new Vec3(0, 1, 0));
        // (A tug as it gives: all of them drawing back at once.)
        double tug = t > StrangerLastStand.TEAR && t < StrangerLastStand.TORN
                ? 0.25 * Math.max(0, Mth.sin((t - StrangerLastStand.TEAR) * 0.75F)) : 0;
        // (Its edge: near (1) or far (-1) from STRANGER, and how far along it.)
        float[][] hooks = {{1, -0.62F}, {1, 0.05F}, {1, 0.66F}, {-1, -0.8F}, {-1, 0.8F}};
        for (int k = 0; k < hooks.length; k++) {
            int side = (int) hooks[k][0];
            float s = hooks[k][1];
            float reach = ease((t - StrangerLastStand.RISE_TENDRILS - k * 1.4F) / 20F);
            if (reach <= 0) {
                continue;
            }
            Vec3 root = center.add(0, 0.55, 0).add(along.scale(s * 0.5)).add(d.scale(side * 0.2));
            Vec3 hook = edge(side, s, t);
            Vec3[] points;
            if (side > 0) {
                points = new Vec3[]{root, root.add(0, 3.6, 0).add(d.scale(0.7)).add(along.scale(s * 1.2)),
                        hook.add(0, -2.2, 0).add(d.scale(1.1 + tug)).add(along.scale(s * 0.6)), hook.add(0, 0.2, 0).add(d.scale(-0.25))};
            } else {
                double end = Math.signum(s);
                Vec3 round = LastStandClient.crack().add(along.scale(end * (LONG + 1.4)));
                points = new Vec3[]{root, root.add(0, 4, 0).add(along.scale(end * (LONG + 0.6))),
                        round.add(0, -0.6, 0).add(d.scale(-1.2 - tug)), hook.add(0, 0.2, 0).add(d.scale(0.25))};
            }
            float[][] way = new float[4][];
            for (int i = 0; i < 4; i++) {
                way[i] = pixels(points[i].subtract(root));
            }
            tendril(buffers, pose, camera, root, t * 0.45F + k * 9, way, 0.28F, reach);
        }
    }

    // ---------------------------------------------------------------- its light

    private static float beam(ClientLevel level, VertexConsumer out, PoseStack.Pose pose, float t, float partial) {
        if (t < StrangerLastStand.LIGHT) {
            return 0;
        }
        float down = ease((t - StrangerLastStand.LIGHT) / 12F), gone = ease((t - StrangerLastStand.FADE) / 18F);
        if (gone >= 1) {
            return 0;
        }
        Vec3 top = LastStandClient.crack().add(0, -0.06, 0);
        float beat = (0.92F + 0.08F * Mth.sin(t * 1.3F)) * (1 - gone);
        for (int id : LastStandClient.players()) {
            Entity entity = level.getEntity(id);
            if (entity == null) {
                continue;
            }
            Vec3 foot = entity.getPosition(partial), end = top.lerp(foot.add(0, 0.02, 0), down);
            double wide = 0.55 + 0.95 * down;
            cone(out, pose, top, 0.55, end, wide, argb(0.3F * beat, 0xFF1620), argb(0.17F * beat, 0xFF1620));
            cone(out, pose, top, 0.3, end, wide * 0.55, argb(0.34F * beat, 0xFF4438), argb(0.2F * beat, 0xFF2A26));
            if (down >= 1) {
                Vec3 mid = foot.add(0, 0.025, 0);
                int in = argb(0.5F * beat, 0xFF2420), edge = 0x00FF1010;
                for (int i = 0; i < 32; i++) {
                    double a0 = Math.PI * 2 * i / 32, a1 = Math.PI * 2 * (i + 1) / 32;
                    quad(out, pose, mid, in, around(mid, 1.7, a0, mid.y), edge, around(mid, 1.7, a1, mid.y), edge, mid, in);
                }
            }
        }
        return down;
    }

    /** A see-through cone of light from a circle round {@code top} to one round {@code end}. */
    private static void cone(VertexConsumer out, PoseStack.Pose pose, Vec3 top, double rTop, Vec3 end, double rEnd, int cTop, int cEnd) {
        int parts = 28;
        for (int i = 0; i < parts; i++) {
            double a0 = Math.PI * 2 * i / parts, a1 = Math.PI * 2 * (i + 1) / parts;
            quad(out, pose, around(top, rTop, a0, top.y), cTop, around(top, rTop, a1, top.y), cTop,
                    around(end, rEnd, a1, end.y), cEnd, around(end, rEnd, a0, end.y), cEnd);
        }
    }

    // ---------------------------------------------------------------- drawing

    private static int argb(float alpha, int rgb) {
        return Mth.clamp((int) (alpha * 255), 0, 255) << 24 | rgb;
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc, Vec3 d, int cd) {
        vertex(out, pose, a, ca, 0, 0);
        vertex(out, pose, b, cb, 1, 0);
        vertex(out, pose, c, cc, 1, 1);
        vertex(out, pose, d, cd, 0, 1);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 at, int colour, float u, float v) {
        out.addVertex(pose, (float) (at.x - eye.x), (float) (at.y - eye.y), (float) (at.z - eye.z)).setColor(colour).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    private static float ease(float k) {
        float t = Mth.clamp(k, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
