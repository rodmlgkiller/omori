package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.client.LastStandClient;
import com.omori.omorimod.stranger.StrangerLastStand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static com.omori.omorimod.client.stranger.LastStandDraw.argb;
import static com.omori.omorimod.client.stranger.LastStandDraw.around;
import static com.omori.omorimod.client.stranger.LastStandDraw.ease;
import static com.omori.omorimod.client.stranger.LastStandDraw.hash;
import static com.omori.omorimod.client.stranger.LastStandDraw.quad;

/**
 * What STRANGER's last stand shows in the world (client/LastStandClient has its times): the red rings of its reach on the
 * boards; its SOMETHING's tendrils whipping the air all round it ({@link LastStandWhips}); in the third ring, tendrils
 * left stuck in the floor, the walls and the ceiling, the dark cracked where each went in, and rubble falling; in its
 * cutscene, those in the ceiling shaking, the ceiling cracking and breaking as glass ({@link LastStandFracture}), and the
 * red beyond it lighting the whole room: all of what is seen made red alike, no beam of it (the user, 2026-12-30: "que la
 * luz roja ilumine toda la habitacion sin mostrar un degradado de luz entrando").
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LastStandRenderer {

    /** Tendrils it leaves stuck, by the third ring's end; where one is stuck. */
    private static final int STUCK = 30;
    private static final int FLOOR = 0, WALL = 1, CEILING = 2, OTHER = 3;

    private LastStandRenderer() {
    }

    // ---------------------------------------------------------------- what is thrown about

    private static final class Chunk {
        Vec3 at, was, speed;
        float spin, turn, size;
        int colour, age, landed = -1;
    }

    private static final List<Chunk> CHUNKS = new ArrayList<>();

    /**
     * One of them: where it is stuck and the way that place faces; the tick of the attack it comes out at; the two places
     * it goes by on its way there (blocks from its root); how thick; its own number; what it is stuck in.
     */
    private record Stuck(Vec3 at, Vec3 normal, float from, Vec3 first, Vec3 second, float thick, int seed, int where) {
    }

    private static final List<Stuck> STUCKS = new ArrayList<>();
    private static long stuckFor = -1;
    /** Those of them that would hide the break from whoever looks at it as it breaks; the cutscene they were told for. */
    private static final java.util.BitSet HIDING = new java.util.BitSet();
    private static long hidingFor = -1;
    private static int thudded = -99;
    /**
     * Each one's bow aside from before STRANGER's head, for whoever looks from here (blocks, to the right of their sight
     * or, under 0, to its left), and how far it has let go and drawn back in (0 to 1); as they were a tick ago.
     */
    private static final float[] ASIDE = new float[STUCK], ASIDE_WAS = new float[STUCK], BACK = new float[STUCK], BACK_WAS = new float[STUCK];
    /**
     * Round the middle of its head, what is kept clear of them (blocks: its head and a little more); its head alone; how
     * near the eyes of whoever looks one of them may come (they would see nothing but its inside); and how near its head
     * any comes at all, whoever looks (and its head alone again).
     */
    static final double CLEAR = 0.6, HEAD = 0.45, EYES = 0.45, NEAR = 0.5, NEAR_HEAD = 0.38;
    /** How far ahead of its head they part as it turns or lifts it (ticks); where its head was a tick ago. */
    private static final double AHEAD = 2.5;
    @javax.annotation.Nullable
    private static Vec3 headWas;

    /** For tests: what was drawn last: its rings, its whips, those stuck; how far the ceiling is cracked, and open (0 to 1). */
    private static int ringsDrawn, whipsDrawn, stuckDrawn, coveringDrawn, asideDrawn, haulDrawn;
    private static float crackedDrawn, openDrawn;
    private static long drawnAt;

    /**
     * For tests: rings, whips, tendrils stuck, how far cracked, how far open, pieces of the ceiling in the air; of those
     * stuck, how many are before STRANGER's head from here and how many are bowed aside or drawn back for it; the leaves
     * seen beyond the break, and those come out of it; of the tendrils of the SOMETHING round its hips, how many are
     * before its head and how many bowed aside or drawn in for it (-1: not drawn); the same of the arches it holds
     * over STRANGER (LashRenderer).
     */
    public static float[] drawnForTests() {
        int[] own = com.omori.omorimod.client.something.BasilSomethingRound.partedForTests(), arches = LashRenderer.archesPartedForTests();
        return net.minecraft.Util.getMillis() - drawnAt < 250
                ? new float[]{ringsDrawn, whipsDrawn, stuckDrawn, crackedDrawn, openDrawn, LastStandFracture.shards(), coveringDrawn, asideDrawn,
                LastStandFracture.leavesBeyond(), LastStandFracture.leavesOut(), own[0], own[1], arches[0], arches[1]} : new float[14];
    }

    public static int chunksForTests() {
        return CHUNKS.size();
    }

    /** For tests: how many of the tendrils that haul it to its place were drawn last (LastStandHaul). */
    public static int haulForTests() {
        return net.minecraft.Util.getMillis() - drawnAt < 250 ? haulDrawn : 0;
    }

    public static void clear() {
        CHUNKS.clear();
        STUCKS.clear();
        HIDING.clear();
        headWas = null;
        stuckFor = hidingFor = -1;
        thudded = -99;
        java.util.Arrays.fill(ASIDE, 0);
        java.util.Arrays.fill(ASIDE_WAS, 0);
        java.util.Arrays.fill(BACK, 0);
        java.util.Arrays.fill(BACK_WAS, 0);
        LastStandWhips.clear();
        LastStandFracture.clear();
    }

    /** The server says one of its tendrils has struck that one. */
    public static void struck(int entity, long at) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            LastStandWhips.struck(level, entity, at);
        }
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
        LastStandWhips.tick(level, a);
        part(mc, level, a);
        if (a >= StrangerLastStand.THIRD && a < StrangerLastStand.ENDS) {
            Vec3 min = LastStandClient.min(), max = LastStandClient.max();
            for (int i = 0; i < 3; i++) {
                level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.GRAVEL.defaultBlockState()),
                        Mth.lerp(level.random.nextDouble(), min.x, max.x), max.y - level.random.nextDouble() * 2,
                        Mth.lerp(level.random.nextDouble(), min.z, max.z), 0, 0, 0);
            }
        }
        float t = LastStandClient.cutAge(0);
        if (t >= 0) {
            stickOut(level);
            List<Vec3> roots = new ArrayList<>();
            for (Stuck s : STUCKS) {
                if (s.where == CEILING) {
                    roots.add(s.at);
                }
            }
            LastStandFracture.tick(level, t, roots);
        }
    }

    /** A piece of the ceiling knocked loose there. */
    static void rubbleAt(ClientLevel level, Vec3 at) {
        Chunk c = new Chunk();
        c.at = c.was = at;
        c.speed = new Vec3((level.random.nextDouble() - 0.5) * 0.12, -0.08, (level.random.nextDouble() - 0.5) * 0.12);
        c.size = 0.16F + level.random.nextFloat() * level.random.nextFloat() * 0.5F;
        c.turn = level.random.nextFloat() * 360;
        c.spin = (level.random.nextFloat() - 0.5F) * 24;
        int kind = level.random.nextInt(5);
        c.colour = kind == 0 ? 0x6B4A2E : kind == 1 ? 0x221C1F : kind == 2 ? 0x4A4448 : 0x6E686C;
        CHUNKS.add(c);
    }

    private static void tickChunks(ClientLevel level, float a) {
        Vec3 min = LastStandClient.min(), max = LastStandClient.max();
        if (a >= StrangerLastStand.THIRD && a < StrangerLastStand.ENDS + 6) {
            int many = 1 + (a > StrangerLastStand.THIRD + 40 ? 1 : 0) + (level.random.nextInt(2) == 0 ? 1 : 0);
            for (int i = 0; i < many; i++) {
                rubbleAt(level, new Vec3(Mth.lerp(level.random.nextDouble(), min.x, max.x), max.y - level.random.nextDouble(),
                        Mth.lerp(level.random.nextDouble(), min.z, max.z)));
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
                if (c.size > 0.4F && (int) a - thudded >= 3) {
                    thudded = (int) a;
                    level.playLocalSound(c.at.x, c.at.y, c.at.z, TheAbyss.sound("something.se.gen_just_smash"), SoundSource.HOSTILE, 0.5F, 1.2F, false);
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
        boolean solids = stage == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES, sheers = stage == RenderLevelStageEvent.Stage.AFTER_PARTICLES;
        if (!solids && !sheers && stage != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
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
        // (Once its cutscene has begun, what must keep its own colours under its light is drawn after that light.)
        boolean lit = t >= 0;
        if (solids) {
            PoseStack pose = event.getPoseStack();
            whipsDrawn = a >= 0 ? LastStandWhips.draw(buffers, pose, camera, a) : 0;
            haulDrawn = a >= 0 ? LastStandHaul.draw(mc.level, buffers, pose, camera, partial) : 0;
            if (!lit) {
                stuckDrawn = a >= 0 ? stuck(mc.level, buffers, pose, camera, a, t, partial) : 0;
                rubble(buffers, pose, camera, partial);
                crackedDrawn = openDrawn = 0;
            }
            buffers.endBatch(Cubes.type());
            drawnAt = net.minecraft.Util.getMillis();
            return;
        }
        if (sheers) {
            VertexConsumer out = buffers.getBuffer(LastStandDraw.sheer());
            LastStandDraw.eye = camera;
            PoseStack.Pose at = event.getPoseStack().last();
            ringsDrawn = a >= 0 ? rings(out, at, a) : 0;
            if (a >= 0) {
                cracks(out, at, a);
                LastStandWhips.sweeps(out, at, a);
            }
            buffers.endBatch(LastStandDraw.sheer());
            return;
        }
        if (!lit) {
            return;
        }
        // After the level, before the hand: its light over all of it, then what is dark or bright of its own.
        float light = LastStandClient.light(partial), burst = LastStandClient.burst(partial);
        if (light > 0.003F || burst > 0.003F) {
            redden(light, burst);
        }
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        PoseStack pose = new PoseStack();
        stuckDrawn = stuck(mc.level, buffers, pose, camera, a, t, partial);
        rubble(buffers, pose, camera, partial);
        buffers.endBatch(Cubes.type());
        LastStandDraw.eye = camera;
        float[] broken = LastStandFracture.draw(buffers, pose.last(), t, partial);
        crackedDrawn = broken[0];
        openDrawn = broken[1];
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /**
     * The red beyond the ceiling on everything in the room: all that has been drawn of the level made red (its greens and
     * blues taken down, its reds up, a little red on what is black), and the dark beyond everything, the room's own walls
     * and ceiling, lit a deep red: the same all over the screen. {@code burst}: the white of the ceiling breaking, for a
     * moment.
     */
    private static void redden(float light, float burst) {
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, 1, 1, 0, -1000, 1000), VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.getModelViewStack().pushMatrix().identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        // (Times...)
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        cover(1, 1 - LIGHT_CUT_GREEN * light, 1 - LIGHT_CUT_BLUE * light, 0);
        // (...its red again by so much...)
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        cover(LIGHT_RED * light, 0, 0, 0);
        // (...and plus: a little on everything; more where nothing at all was drawn, the dark itself.)
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        cover(LIGHT_LIFT_ALL * light + 0.55F * burst, 0.004F * light + 0.36F * burst, 0.01F * light + 0.38F * burst, 0);
        RenderSystem.enableDepthTest();
        cover((LIGHT_LIFT - LIGHT_LIFT_ALL) * light, 0.01F * light, 0.024F * light, BEYOND);
        RenderSystem.disableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }

    /**
     * Its light at its fullest: how much of what is green and blue it takes, how much it adds to the red; and the red it
     * puts on the dark beyond everything, and on everything else.
     */
    public static final float LIGHT_CUT_GREEN = 0.74F, LIGHT_CUT_BLUE = 0.78F, LIGHT_RED = 0.5F, LIGHT_LIFT = 0.3F, LIGHT_LIFT_ALL = 0.07F;
    /** As far off as anything can be drawn (of the screen's own depth: -1000 to 1000). */
    private static final float BEYOND = -999.9F;

    /** All of the screen that colour, as the blending says; at that depth. */
    private static void cover(float red, float green, float blue, float depth) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f still = new Matrix4f();
        float r = Mth.clamp(red, 0, 1), g = Mth.clamp(green, 0, 1), b = Mth.clamp(blue, 0, 1);
        out.addVertex(still, 0, 1, depth).setColor(r, g, b, 1);
        out.addVertex(still, 1, 1, depth).setColor(r, g, b, 1);
        out.addVertex(still, 1, 0, depth).setColor(r, g, b, 1);
        out.addVertex(still, 0, 0, depth).setColor(r, g, b, 1);
        BufferUploader.drawWithShader(out.buildOrThrow());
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
            // (None before its attack's clock goes: fallen, it is hauled to its place first.)
            if (a <= appear[ring]) {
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

    // ---------------------------------------------------------------- those it leaves stuck

    /**
     * Where each goes in, once (floor, walls, ceiling: the room's, or the first block on the way). Those of the ceiling
     * round the place over it where it will break.
     */
    private static void stickOut(ClientLevel level) {
        long seed = LastStandClient.attackAt();
        if (stuckFor == seed) {
            return;
        }
        stuckFor = seed;
        STUCKS.clear();
        Vec3 center = LastStandClient.center(), min = LastStandClient.min(), max = LastStandClient.max(), over = LastStandClient.crack();
        Vec3 hips = center.add(0, 0.6, 0);
        for (int i = 0; i < STUCK; i++) {
            // (Of every three: one in the ceiling, one in a wall, one in the floor; two of the floor's in walls instead.)
            int where = i % 3 == 0 ? CEILING : i % 3 == 1 || i == 5 || i == 23 ? WALL : FLOOR;
            float h1 = hash(seed, i, 11), h2 = hash(seed, i, 12), h3 = hash(seed, i, 13);
            Vec3 at, normal;
            if (where == FLOOR) {
                double angle = i * 2.4 + h1, far = 2.8 + h2 * 10;
                at = around(center, far, angle, min.y);
                at = new Vec3(Mth.clamp(at.x, min.x + 0.5, max.x - 0.5), min.y, Mth.clamp(at.z, min.z + 0.5, max.z - 0.5));
                normal = new Vec3(0, 1, 0);
            } else if (where == WALL) {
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
                double angle = (i / 3) * 2.4 + h1 * 0.9, far = 2.5 + 2.3 * h2;
                at = around(over, far, angle, max.y);
                at = new Vec3(Mth.clamp(at.x, min.x + 0.4, max.x - 0.4), max.y, Mth.clamp(at.z, min.z + 0.4, max.z - 0.4));
                normal = new Vec3(0, -1, 0);
            }
            Vec3 way = at.subtract(hips).normalize();
            BlockHitResult hit = level.clip(new ClipContext(hips.add(way.scale(1.4)), at.add(way.scale(0.3)), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() == HitResult.Type.BLOCK && !hit.isInside()) {
                at = hit.getLocation();
                normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                where = OTHER;
            }
            // Its way there: up out of STRANGER's back first, all of them together as a trunk over its hips, and only from
            // high over it out and down to where it is stuck: none lies low about its body, nor before its head.
            Vec3 tip = at.subtract(normal.scale(0.35)).subtract(root());
            double far = Math.hypot(tip.x, tip.z);
            Vec3 out = far < 1e-3 ? new Vec3(1, 0, 0) : new Vec3(tip.x / far, 0, tip.z / far), across = new Vec3(-out.z, 0, out.x);
            double sway = h3 - 0.5;
            Vec3 first, second;
            if (where == CEILING || normal.y < -0.5) {
                first = tip.scale(0.3).add(across.scale(sway * 1.5));
                second = tip.scale(0.68).add(across.scale(sway * 1.0));
            } else {
                double rise = 2.1 + 1.3 * h2, high = where == FLOOR || normal.y > 0.5 ? 1.5 + 0.9 * hash(seed, i, 15)
                        : Math.max(0, tip.y) * 0.62 + rise * 0.38 + 0.6;
                first = out.scale(Math.min(0.16 * far, 0.7)).add(across.scale(sway * 0.7)).add(0, rise, 0);
                second = out.scale(0.62 * far).add(across.scale(sway * 2.2)).add(0, high, 0);
            }
            float from = StrangerLastStand.THIRD + 6 + (hash(seed, i, 14) * 0.4F + 0.6F * i / STUCK) * (StrangerLastStand.ENDS - StrangerLastStand.THIRD - 16);
            STUCKS.add(new Stuck(at, normal, from, first, second, 0.24F + h3 * 0.16F, i * 13 + 5, where));
        }
    }

    /**
     * Where they all come out of: its SOMETHING's back, behind STRANGER's hips as it is drawn (its head, bowed forward on
     * its knees, is then well before them all); over its hips, if that has not been drawn.
     */
    private static Vec3 root() {
        Vec3 hips = LastStandClient.center().add(0, LastStandWhips.HIPS, 0), back = com.omori.omorimod.client.StrangerDuelClient.backSeen();
        return back != null && back.distanceToSqr(hips) < 2.25 ? back : hips;
    }

    /** One's way from its root (blocks from it), bowed aside by {@code bow}. */
    private static Vec3[] way(Stuck s, Vec3 root, Vec3 bow) {
        return new Vec3[]{Vec3.ZERO, s.first.add(bow.scale(0.6)), s.second.add(bow), s.at.subtract(s.normal.scale(0.35)).subtract(root)};
    }

    // ---------------------------------------------------------------- none of them before its head

    /** Where the middle of STRANGER's head will be once it lifts it and turns to whoever looks from {@code eye}. */
    private static Vec3 lifted(Vec3 eye) {
        Vec3 center = LastStandClient.center(), toward = eye.subtract(center).multiply(1, 0, 1);
        toward = toward.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : toward.normalize();
        return center.add(toward.scale(0.62)).add(0, 1.0, 0);
    }

    /**
     * Whether STRANGER's own body hides its head from those eyes: they look along it from behind, within 30 degrees of
     * its line from its head to its hips. Nothing has to part for them.
     */
    static boolean hidden(Vec3 eye, Vec3 head, Vec3 hips) {
        Vec3 toEye = eye.subtract(head), toHips = hips.subtract(head);
        double far = toEye.length() * toHips.length();
        return far > 1e-6 && toEye.dot(toHips) / far > com.omori.omorimod.client.something.BasilSomethingRound.BEHIND;
    }

    /** Across the sight from {@code eye} to STRANGER, level, to its right (null: right over or under it). */
    @javax.annotation.Nullable
    private static Vec3 aside(Vec3 eye) {
        Vec3 flat = LastStandClient.center().subtract(eye).multiply(1, 0, 1);
        return flat.lengthSqr() < 0.04 ? null : new Vec3(-flat.z, 0, flat.x).normalize();
    }

    /**
     * How clear of those heads one of them is, going that way, for whoever looks from {@code eye} (blocks, as at the head;
     * under 0: some of it is before a head, or closer beside it than {@code round}): each piece of it that is nearer than
     * the head, as wide as it is and as far as it writhes. Not its first pieces, at STRANGER's own back. Nor does any
     * of it come nearer a head than {@code near}, whoever looks. With {@code eyes}, also how clear it is of those eyes
     * themselves (under 0: they would be within it, or all but).
     */
    static double clearOf(Vec3[] way, Vec3 root, float thick, float reach, Vec3 eye, Vec3[] heads, double round, double near,
                                  boolean eyes) {
        Vec3[] points = new Vec3[13];
        for (int k = 0; k <= 12; k++) {
            points[k] = root.add(LastStandDraw.spline(way, k / 12F)).subtract(eye);
        }
        double least = 9;
        for (int k = 2; eyes && k < 12; k++) {
            for (int j = 0; j <= 4; j++) {
                double f = j / 4.0, u = (k + f) / 12;
                least = Math.min(least, points[k].lerp(points[k + 1], f).length() - thick * (1 - 0.78 * u) / 2 - 0.2 * u * u - EYES);
            }
        }
        for (Vec3 head : heads) {
            Vec3 sight = head.subtract(eye);
            double far = sight.length();
            if (far < 1) {
                continue;
            }
            for (int k = 1; k < 12; k++) {
                for (int j = 0; j <= 4; j++) {
                    double f = j / 4.0, u = (k + f) / 12;
                    if (u > reach) {
                        break;
                    }
                    least = Math.min(least, points[k].lerp(points[k + 1], f).distanceTo(sight) - thick * (1 - 0.78 * u) / 2 - 0.2 * u * u - near);
                }
            }
            sight = sight.scale(1 / far);
            for (int k = 2; k < 12; k++) {
                for (int j = 0; j <= 4; j++) {
                    double f = j / 4.0, u = (k + f) / 12;
                    if (u > reach) {
                        break;
                    }
                    Vec3 p = points[k].lerp(points[k + 1], f);
                    double along = p.dot(sight);
                    if (along < 0.15 || along > far - 0.15) {
                        continue;
                    }
                    double off = p.subtract(sight.scale(along)).length(), half = thick * (1 - 0.78 * u) / 2 + 0.05 + 0.2 * u * u;
                    least = Math.min(least, (off - half) * far / along - round);
                }
            }
        }
        return least;
    }

    /**
     * None of them before STRANGER's head (the user, 2026-12-30: "que los tentaculos de something se queden de manera que
     * no tapen la cabeza de stranger para que el jugador la pueda ver en la cinematica"). They rise from its back and come
     * down far from it ({@link #stickOut}); and each tick, for whoever looks from here, one that still crosses between
     * their eyes and its head (or would go through their eyes themselves) is bowed aside, as little as clears it, and one
     * that cannot be (its end itself is in the way) lets go and is drawn back in. So does, at once, one that its head comes
     * behind as it turns to whom it speaks to, or that would pass before it to bow to its other side: it is out again on
     * that side.
     */
    private static void part(Minecraft mc, ClientLevel level, float a) {
        if (a < StrangerLastStand.THIRD) {
            headWas = null;
            return;
        }
        stickOut(level);
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition(), root = root(), side = aside(eye);
        Vec3 seen = com.omori.omorimod.client.StrangerDuelClient.headSeen();
        // (Its head now and where it is going; those, and as it will be once lifted to them.)
        Vec3[] now = seen == null ? new Vec3[0] : headWas == null ? new Vec3[]{seen}
                : new Vec3[]{seen, seen.add(seen.subtract(headWas).scale(AHEAD))};
        Vec3[] heads = java.util.Arrays.copyOf(now, now.length + 1);
        heads[now.length] = lifted(eye);
        headWas = seen;
        for (int i = 0; i < STUCKS.size() && i < STUCK; i++) {
            Stuck s = STUCKS.get(i);
            ASIDE_WAS[i] = ASIDE[i];
            BACK_WAS[i] = BACK[i];
            float aside = 0;
            boolean back = false, before = false;
            if (side != null && clearOf(way(s, root, Vec3.ZERO), root, s.thick, 1, eye, heads, CLEAR, NEAR, true) < 0) {
                aside = bowed(s, root, eye, heads, side, ASIDE[i]);
                back = Float.isNaN(aside);
                aside = back ? ASIDE[i] : aside;
            }
            if (BACK[i] >= 0.95F) {
                // (Drawn in: it comes out again where it is to be.)
                ASIDE[i] = aside;
            } else if (side != null) {
                if (crosses(s, root, eye, now, side, ASIDE[i], aside)) {
                    before = true;
                    aside = ASIDE[i];
                } else {
                    before = clearOf(way(s, root, side.scale(ASIDE[i])), root, s.thick, 1, eye, now, HEAD, NEAR_HEAD, false) < 0;
                }
            }
            ASIDE[i] = Math.abs(aside - ASIDE[i]) < 0.03F ? aside : ASIDE[i] + (aside - ASIDE[i]) * 0.4F;
            BACK[i] = Mth.clamp(BACK[i] + (before ? 0.34F : back ? 0.14F : -0.07F), 0, 1);
        }
    }

    /** Whether one of them, clear of those heads bowed {@code from}, would pass before one to be bowed {@code to}. */
    private static boolean crosses(Stuck s, Vec3 root, Vec3 eye, Vec3[] heads, Vec3 side, float from, float to) {
        int steps = Mth.ceil(Math.abs(to - from) / 0.2F);
        boolean clear = steps > 1 && clearOf(way(s, root, side.scale(from)), root, s.thick, 1, eye, heads, HEAD, NEAR_HEAD, false) >= 0;
        for (int i = 1; i < steps; i++) {
            boolean was = clear;
            clear = clearOf(way(s, root, side.scale(Mth.lerp(i / (float) steps, from, to))), root, s.thick, 1, eye, heads, HEAD, NEAR_HEAD,
                    false) >= 0;
            if (was && !clear) {
                return true;
            }
        }
        return false;
    }

    /**
     * How far aside one of them has to bow to be clear of those heads: on the side it is bowed to already, unless the other
     * takes much less; NaN: no bow of it clears them.
     */
    private static float bowed(Stuck s, Vec3 root, Vec3 eye, Vec3[] heads, Vec3 side, float now) {
        Vec3 tip = s.at.subtract(root);
        double most = Math.min(3.4, 0.8 + 0.3 * Math.hypot(tip.x, tip.z));
        float best = Float.NaN;
        for (int turn = 0; turn < 2; turn++) {
            float sign = (now < 0 ? -1 : 1) * (turn == 0 ? 1 : -1);
            for (float far = 0.2F; far <= most; far += 0.2F) {
                if (clearOf(way(s, root, side.scale(sign * far)), root, s.thick, 1, eye, heads, CLEAR, NEAR, true) >= 0) {
                    if (Float.isNaN(best) || far < Math.abs(best) - (Math.abs(now) > 0.15F ? 0.8F : 0)) {
                        best = sign * far;
                    }
                    break;
                }
            }
        }
        return best;
    }

    /** How hard those in the ceiling shake at that tick of the cutscene (0 to 1): more and more until it breaks, then less. */
    private static float stirred(float t) {
        return t < 0 ? 0 : ease((t - StrangerLastStand.STIR) / (StrangerLastStand.SHATTER - StrangerLastStand.STIR))
                * (1 - 0.85F * ease((t - StrangerLastStand.SHATTER - 8) / 44F));
    }

    /** A jerk of them as the ceiling cracks further (1 as it does, gone in 3 ticks). */
    private static float jerked(float t) {
        float most = 0;
        for (int at : StrangerLastStand.CRACKING) {
            float since = t - at;
            if (since >= 0 && since < 3) {
                most = Math.max(most, 1 - since / 3);
            }
        }
        return most;
    }

    /**
     * Which of them, seen from there, lie across the break (looked up at from the boards, those that go into the ceiling
     * on the near side of it do, all the way up): told once, as it breaks. They are thrown off with what falls, so that
     * the break is seen.
     */
    private static void hiding(Vec3 eye, Vec3 root) {
        long key = LastStandClient.cutAt();
        if (hidingFor == key) {
            return;
        }
        hidingFor = key;
        HIDING.clear();
        Vec3 side = aside(eye);
        for (int i = 0; i < STUCKS.size(); i++) {
            Stuck s = STUCKS.get(i);
            Vec3[] way = way(s, root, side == null || i >= STUCK ? Vec3.ZERO : side.scale(ASIDE[i]));
            for (int k = 3; k <= 10 && !HIDING.get(i); k++) {
                Vec3 point = root.add(LastStandDraw.spline(way, k / 10F));
                // (From their feet as from their knees: they kneel under it.)
                if (LastStandFracture.before(eye, point) || LastStandFracture.before(eye.add(0, -1, 0), point)) {
                    HIDING.set(i);
                }
            }
        }
    }

    private static int stuck(ClientLevel level, MultiBufferSource buffers, PoseStack pose, Vec3 camera, float a, float t, float partial) {
        coveringDrawn = asideDrawn = 0;
        if (a < StrangerLastStand.THIRD) {
            return 0;
        }
        stickOut(level);
        int drawn = 0;
        Vec3 root = root(), side = aside(camera), seen = com.omori.omorimod.client.StrangerDuelClient.headSeen();
        Vec3[] heads = {seen == null ? lifted(camera) : seen};
        Vec3 min = LastStandClient.min(), max = LastStandClient.max();
        float stir = stirred(t), jerk = jerked(t);
        // (Their own writhing faster as they shake: the time gone by of it, slowing as they still.)
        float until = StrangerLastStand.SHATTER + 8, shaken = t < StrangerLastStand.STIR ? 0 : Math.min(t, until) - StrangerLastStand.STIR;
        if (t > until) {
            float x = Math.min(44, t - until);
            shaken += x - x * x / 88;
        }
        if (t >= StrangerLastStand.SHATTER) {
            hiding(camera, root);
        }
        for (int i = 0; i < STUCKS.size(); i++) {
            Stuck s = STUCKS.get(i);
            float reach = ease((a - s.from) / 5);
            if (reach <= 0) {
                continue;
            }
            // (Bowed aside from before its head, for whoever looks from here; let go and drawn back in, if that cannot be.)
            float bow = i < STUCK ? Mth.lerp(partial, ASIDE_WAS[i], ASIDE[i]) : 0, back = i < STUCK ? ease(Mth.lerp(partial, BACK_WAS[i], BACK[i])) : 0;
            Vec3[] way = way(s, root, side == null ? Vec3.ZERO : side.scale(bow));
            Vec3 tip = way[3], first = way[1], second = way[2];
            reach *= 1 - back;
            if (reach <= 0.02F) {
                continue;
            }
            if (Math.abs(bow) > 0.05F || back > 0.05F) {
                asideDrawn++;
            }
            float time = a * 0.3F + s.seed * 5;
            if (s.where == CEILING && t >= 0) {
                // In the ceiling: shaking, harder and harder (the user: "comienzen a agitarse"), tugging at it as it cracks.
                Vec3 across = tip.cross(new Vec3(0, 1, 0));
                across = across.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : across.normalize();
                Vec3 toward = tip.multiply(1, 0, 1);
                toward = toward.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : toward.normalize();
                double w1 = t * 1.9 + s.seed, w2 = t * 2.6 + s.seed * 1.7;
                first = first.add(across.scale(Math.sin(w1) * 0.85 * stir)).add(toward.scale(Math.cos(w2) * 0.4 * stir))
                        .add(0, -0.3 * jerk, 0);
                second = second.add(across.scale(Math.sin(w1 + 1.9) * 0.6 * stir)).add(toward.scale(Math.sin(w2 + 0.8) * 0.45 * stir))
                        .add(0, -(0.25 + 0.3 * Math.abs(Math.sin(w2))) * stir - 0.45 * jerk, 0);
                time += shaken * 1.3F;
            }
            // (What it held to gone, or thrown off as it goes: loose, and drawn back in.)
            if (t >= StrangerLastStand.SHATTER && (s.where == CEILING && LastStandFracture.inside(s.at) || HIDING.get(i))) {
                reach *= 1 - ease((t - StrangerLastStand.SHATTER - s.seed % 5) / 9F);
                if (reach <= 0.02F) {
                    continue;
                }
            }
            Vec3[] drawn3 = {Vec3.ZERO, first, second, tip};
            if (clearOf(drawn3, root, s.thick, reach, camera, heads, HEAD, NEAR_HEAD, false) < 0) {
                coveringDrawn++;
            }
            LastStandDraw.tendril(buffers, pose, camera, root, time, drawn3, s.thick, reach, min.y - 3, max.y + 3, 12, 5);
            drawn++;
        }
        return drawn;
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
                LastStandDraw.line(out, pose, c, mid, n, 0.045, argb(0.75F, 0x8C7690));
                LastStandDraw.line(out, pose, mid, end, n, 0.028, argb(0.55F, 0x8C7690));
            }
        }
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
}
