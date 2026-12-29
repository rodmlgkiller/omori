package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.BleedingMarkers;
import com.omori.omorimod.client.EmotionAuras;
import com.omori.omorimod.client.EntityOverlays;
import com.omori.omorimod.client.FearEffects;
import com.omori.omorimod.client.JuiceExhaustionMarkers;
import com.omori.omorimod.client.JuiceLeakMarkers;
import com.omori.omorimod.client.ObservedMarkers;
import com.omori.omorimod.client.OverheadLines;
import com.omori.omorimod.client.SkillAnimations;
import com.omori.omorimod.client.SkillTargeting;
import com.omori.omorimod.client.SlashEffects;
import com.omori.omorimod.client.VulnerableMarkers;
import com.omori.omorimod.network.StrangerCocoonPayload;
import com.omori.omorimod.stranger.StrangerCocoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * STRANGER's cocoon of vines (stranger/StrangerCocoon; the user, 2026-12-29): strands of its vines, blocks with their
 * thorns flat, winding up from roots spread on the boards and closing over its head, dark inside; a shake and splinters
 * at each hit, reddening and swelling as its JUICE runs out; past it, shaking and flashing in a red ring, then burst in
 * pieces. STRANGER is not drawn inside it. Dry ones in its second phase.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class CocoonRenderer {

    private static final ResourceLocation VINE = texture("wilted_vine"), THORN = texture("wilted_thorn"), WHITE = texture("white"),
            DRY_VINE = texture("dry_vine"), DRY_THORN = texture("dry_thorn");
    /** Its strands, the points along each; ticks to grow, to draw back, for its pieces to fly. */
    private static final int STRANDS = 16, POINTS = 14, GROWS = 7, OPENS = 10, FLIES = 22;
    /** Blocks: how tall, how wide at its widest (wider in its second phase, round BASIL's SOMETHING). */
    private static final double HEIGHT = 2.35, WIDE = 0.8, DRY_WIDE = 1.05;
    private static final double TWIST = Math.toRadians(31), GRAVITY = 0.03;
    private static final int DARK = 0xFF3A2C26;
    /** STRANGER's renderer while it is not drawn this frame, for what goes over it. */
    private static LivingEntityRenderer<?, ?> unseen;
    /** What was last drawn over it while it was not (for tests). */
    private static EntityOverlays.Over over = EntityOverlays.Over.NOTHING;

    /** One strand: its points (from STRANGER's feet, at width 1), how thick, how it is turned, its thorns. */
    private record Strand(List<Vec3> points, double half, double turned, List<Thorn> thorns) {
    }

    /** A thorn on a strand: at {@code at} along it (0 to 1), out {@code angle} round it, {@code size} long. */
    private record Thorn(double at, double angle, double size) {
    }

    /** A piece of it burst: from its middle, along {@code arm} each way, at {@code speed}, turning about {@code axis}. */
    private record Piece(Vec3 middle, Vec3 arm, double half, Vec3 speed, Vec3 axis, double turns) {
    }

    private static final class Cocoon {
        final int entity;
        final boolean dry;
        final long from;
        final List<Strand> strands;
        final List<Piece> pieces = new ArrayList<>();
        long open = -1, lit = -1, burst = -1, hit = -100;
        int fuse;
        float strain;
        Vec3 at;

        Cocoon(int entity, boolean dry, long from, Vec3 at) {
            this.entity = entity;
            this.dry = dry;
            this.from = from;
            this.at = at;
            this.strands = strands(entity, dry);
        }
    }

    @Nullable
    private static Cocoon cocoon;
    private static long ticks;
    /** For tests: how many times it has been seen to cover itself, and to burst. */
    private static int closed, burst;

    static {
        StrangerCocoonPayload.clientHandler = CocoonRenderer::receive;
    }

    private CocoonRenderer() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/" + name + ".png");
    }

    private static void receive(StrangerCocoonPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity stranger = mc.level.getEntity(payload.stranger());
        if (payload.what() == StrangerCocoonPayload.CLOSE) {
            cocoon = new Cocoon(payload.stranger(), payload.dry(), payload.value() == 1 ? ticks - GROWS : ticks,
                    stranger == null ? Vec3.ZERO : stranger.position());
            closed++;
            over = EntityOverlays.Over.NOTHING;
            return;
        }
        if (cocoon == null || cocoon.entity != payload.stranger()) {
            return;
        }
        switch (payload.what()) {
            case StrangerCocoonPayload.HIT -> {
                cocoon.hit = ticks;
                cocoon.strain += (1 - cocoon.strain) * Mth.clamp(payload.value() / 100F, 0, 1);
                splinters(mc, cocoon, 10);
            }
            case StrangerCocoonPayload.LIGHT -> {
                cocoon.lit = ticks;
                cocoon.fuse = payload.value();
                cocoon.strain = 1;
                splinters(mc, cocoon, 14);
            }
            case StrangerCocoonPayload.OPEN -> {
                if (payload.value() == 1) {
                    cocoon = null;
                } else {
                    cocoon.open = ticks;
                }
            }
            case StrangerCocoonPayload.BURST -> {
                cocoon.burst = ticks;
                shatter(cocoon);
                splinters(mc, cocoon, 30);
                burst++;
            }
            default -> {
            }
        }
    }

    /** Bits of its twigs off its sides. */
    private static void splinters(Minecraft mc, Cocoon it, int many) {
        RandomSource random = mc.level.random;
        BlockParticleOption bits = new BlockParticleOption(ParticleTypes.BLOCK,
                (it.dry ? Blocks.DEAD_BUSH : Blocks.MANGROVE_ROOTS).defaultBlockState());
        double wide = it.dry ? DRY_WIDE : WIDE;
        for (int i = 0; i < many; i++) {
            double a = random.nextDouble() * Math.PI * 2, u = 0.1 + random.nextDouble() * 0.75, r = profile(u) * wide;
            mc.level.addParticle(bits, it.at.x + Math.cos(a) * r, it.at.y + u * HEIGHT, it.at.z + Math.sin(a) * r,
                    Math.cos(a) * 1.5, random.nextDouble() * 1.2, Math.sin(a) * 1.5);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            cocoon = null;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        ticks++;
        if (cocoon == null) {
            return;
        }
        Entity stranger = mc.level.getEntity(cocoon.entity);
        if (stranger != null && cocoon.burst < 0) {
            cocoon.at = stranger.position();
        }
        if (cocoon.open >= 0 && ticks - cocoon.open >= OPENS || cocoon.burst >= 0 && ticks - cocoon.burst >= FLIES) {
            cocoon = null;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        cocoon = null;
    }

    /**
     * STRANGER itself is inside it: not drawn (until the vines drawing back are under its middle). All that is drawn over
     * it still is, once its vines are ({@link #drawnOver}).
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (cocoon != null && event.getEntity().getId() == cocoon.entity && hides(cocoon, event.getPartialTick())) {
            event.setCanceled(true);
            unseen = event.getRenderer();
        }
    }

    /**
     * What goes over it once it is drawn, which it was not: a skill's or a fear's animation and the knife's cuts (before the
     * vines: {@link #reachOver}), OBSERVE's eye, the hand that picks it, its marks, lines and aura, its bars and the numbers
     * of what it takes. Drawn after the vines, so that they show behind what is see-through of it. (Each called as the game
     * would have; the event itself not sent: others undo there what they did before it was drawn.)
     */
    private static <T extends LivingEntity, M extends EntityModel<T>> void drawnOver(LivingEntity entity, LivingEntityRenderer<T, M> renderer,
            float partial, PoseStack pose, MultiBufferSource buffers) {
        int light = Minecraft.getInstance().getEntityRenderDispatcher().getPackedLightCoords(entity, partial);
        RenderLivingEvent.Post<T, M> post = new RenderLivingEvent.Post<>(entity, renderer, partial, pose, buffers, light);
        EmotionAuras.onRenderLiving(post);
        SkillAnimations.onRenderLiving(post);
        FearEffects.onRenderLiving(post);
        SlashEffects.onRenderLiving(post);
        ObservedMarkers.onRenderLiving(post);
        SkillTargeting.onRenderLiving(post);
        VulnerableMarkers.onRenderLiving(post);
        BleedingMarkers.onRenderLiving(post);
        JuiceLeakMarkers.onRenderLiving(post);
        JuiceExhaustionMarkers.onRenderLiving(post);
        OverheadLines.onRenderLiving(post);
        over = EntityOverlays.draw(entity, pose, buffers, partial);
    }

    /**
     * How far before {@code entity}'s middle what is drawn on its body has to be to be seen, past the vines wrapped round
     * it and their thorns (0: not wrapped).
     */
    public static float reachOver(Entity entity) {
        return wraps(entity) ? (float) ((cocoon.dry ? DRY_WIDE : WIDE) * 1.3 + 0.2) : 0;
    }

    /** How high over {@code entity}'s feet the vines wrapped round it go (0: not wrapped). */
    public static float topOver(Entity entity) {
        return wraps(entity) ? (float) (HEIGHT * grown(cocoon, 0) + 0.1) : 0;
    }

    /**
     * How far out from {@code entity}'s middle the vines closed round it go: from the moment they come up until they begin
     * to draw back (or burst), and it cannot be moved meanwhile (0: none closed round it).
     */
    public static double closedRound(Entity entity) {
        return cocoon != null && entity.getId() == cocoon.entity && cocoon.burst < 0 && cocoon.open < 0 ? cocoon.dry ? DRY_WIDE : WIDE : 0;
    }

    private static boolean wraps(Entity entity) {
        return cocoon != null && entity.getId() == cocoon.entity && cocoon.burst < 0 && grown(cocoon, 0) > 0.1F;
    }

    private static boolean hides(Cocoon it, float partial) {
        return it.burst < 0 && grown(it, partial) > 0.55F;
    }

    /** How far its strands have come up (0: not at all; 1: whole). */
    private static float grown(Cocoon it, float partial) {
        float up = Mth.clamp((ticks - it.from + partial) / GROWS, 0, 1);
        if (it.open >= 0) {
            up *= 1 - Mth.clamp((ticks - it.open + partial) / OPENS, 0, 1);
        }
        return up;
    }

    // ---------------------------------------------------------------- drawing

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        // (After the block entities, as its vines: the stage's boards are drawn by one.)
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || cocoon == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Cocoon it = cocoon;
        Entity stranger = mc.level.getEntity(it.entity);
        Vec3 at = stranger != null && it.burst < 0 ? stranger.getPosition(partial) : it.at;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        poseStack.pushPose();
        poseStack.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        PoseStack.Pose pose = poseStack.last();
        int light = LightTexture.FULL_BRIGHT;
        RenderType wood = RenderType.entityCutoutNoCull(it.dry ? DRY_VINE : VINE);
        RenderType prick = RenderType.entityCutoutNoCull(it.dry ? DRY_THORN : THORN);

        if (it.burst >= 0) {
            float t = ticks - it.burst + partial;
            VertexConsumer out = buffers.getBuffer(wood);
            for (Piece piece : it.pieces) {
                piece(out, pose, piece, t, light);
            }
            buffers.endBatch(wood);
        } else {
            float age = ticks - it.from + partial, up = grown(it, partial);
            float lit = it.lit < 0 ? 0 : Mth.clamp((ticks - it.lit + partial) / Math.max(1, it.fuse), 0, 1);
            float jolt = Math.max(0, 1 - (ticks - it.hit + partial) / 7F);
            // (Shaking as it is struck, and ever more as its JUICE runs out and as it is about to burst.)
            double shake = 0.05 * jolt + (it.lit < 0 ? 0.012 * Math.max(0, it.strain - 0.5F) * 2 : 0.025 + 0.05 * lit);
            Vec3 moved = new Vec3(Math.sin(age * 4.9) * shake, 0, Math.cos(age * 6.1) * shake);
            double swell = 1 + 0.05 * it.strain + 0.14 * lit + 0.05 * jolt;
            double wide = (it.dry ? DRY_WIDE : WIDE) * swell;
            int colour = lit > 0 && (int) (age * (1 + lit)) % 4 < 2 ? 0xFFFF5A48 : tint(it.strain);

            poseStack.pushPose();
            poseStack.translate(moved.x, moved.y, moved.z);
            PoseStack.Pose shaken = poseStack.last();
            VertexConsumer out = buffers.getBuffer(wood);
            core(out, shaken, up, wide, lit > 0 ? mix(DARK, 0xFF9A3428, lit) : DARK, light);
            for (Strand strand : it.strands) {
                strand(out, shaken, strand, up, wide, colour, light);
            }
            buffers.endBatch(wood);
            VertexConsumer thorns = buffers.getBuffer(prick);
            for (Strand strand : it.strands) {
                thorns(thorns, shaken, strand, up, wide, colour, light);
            }
            buffers.endBatch(prick);
            poseStack.popPose();

            if (it.lit >= 0) {
                VertexConsumer ring = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                ring(ring, pose, lit, age);
                buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));
            }
        }
        // (STRANGER, not drawn this frame: what goes over it, now.)
        if (unseen != null && stranger instanceof LivingEntity living) {
            drawnOver(living, unseen, partial, poseStack, buffers);
            buffers.endLastBatch();
        }
        unseen = null;
        poseStack.popPose();
    }

    /** Its colour as its JUICE runs out: reddened. */
    private static int tint(float strain) {
        return mix(0xFFFFFFFF, 0xFFFF9A84, Mth.clamp(strain, 0, 1));
    }

    private static int mix(int a, int b, float x) {
        return FastColor.ARGB32.color(255, (int) Mth.lerp(x, FastColor.ARGB32.red(a), FastColor.ARGB32.red(b)),
                (int) Mth.lerp(x, FastColor.ARGB32.green(a), FastColor.ARGB32.green(b)),
                (int) Mth.lerp(x, FastColor.ARGB32.blue(a), FastColor.ARGB32.blue(b)));
    }

    /** Dark inside it: square slices, as wide as it is at their height (no seeing through between its strands). */
    private static void core(VertexConsumer out, PoseStack.Pose pose, float up, double wide, int colour, int light) {
        double slice = 0.2;
        for (double y = 0; y < HEIGHT * Math.min(0.94, up) - 1e-4; y += slice) {
            double top = Math.min(y + slice, HEIGHT * up), u = (y + top) / 2 / HEIGHT, half = profile(u) * wide * 0.62;
            Shapes.box(out, pose, -half, y, -half, half, top, half, colour, light);
        }
    }

    /** A strand up to as far as it has grown, thinner toward its end. */
    private static void strand(VertexConsumer out, PoseStack.Pose pose, Strand strand, float up, double wide, int colour, int light) {
        List<Vec3> points = strand.points;
        int last = points.size() - 1;
        double reach = up * last;
        for (int k = 0; k < last && k < reach; k++) {
            Vec3 a = scaled(points.get(k), wide), b = scaled(points.get(k + 1), wide);
            if (reach < k + 1) {
                b = a.lerp(b, reach - k);
            }
            // (A little longer, so that no gap shows at the joints.)
            Vec3 way = b.subtract(a);
            if (way.lengthSqr() > 1e-6) {
                b = b.add(way.normalize().scale(0.05));
            }
            double thick = strand.half * (1 - 0.4 * k / last) * (reach < k + 2 && up < 1 ? 0.6 : 1);
            Shapes.beam(out, pose, a, b, thick, strand.turned + k * TWIST, colour, light);
        }
    }

    private static void thorns(VertexConsumer out, PoseStack.Pose pose, Strand strand, float up, double wide, int colour, int light) {
        List<Vec3> points = strand.points;
        int last = points.size() - 1;
        for (Thorn thorn : strand.thorns) {
            double k = thorn.at * last;
            if (k > up * last - 0.3) {
                continue;
            }
            int i = Math.min(last - 1, (int) k);
            Vec3 a = scaled(points.get(i), wide), b = scaled(points.get(i + 1), wide);
            Vec3 way = b.subtract(a).normalize();
            Vec3[] across = Shapes.across(way, 0);
            Vec3 side = across[0].scale(Math.cos(thorn.angle)).add(across[1].scale(Math.sin(thorn.angle)));
            Vec3 foot = a.lerp(b, k - i).add(side.scale(strand.half * 0.8));
            double size = thorn.size;
            Vec3 base = way.scale(size * 0.42), tip = side.scale(size).subtract(way.scale(size * 0.38));
            Shapes.sprite(out, pose, foot.subtract(base).add(tip), foot.add(base).add(tip), foot.add(base), foot.subtract(base),
                    new float[]{0, 0, 1, 0, 1, 1, 0, 1}, colour, light);
        }
    }

    /** A point of a strand, {@code wide} times as far out as at width 1. */
    private static Vec3 scaled(Vec3 point, double wide) {
        return new Vec3(point.x * wide, point.y, point.z * wide);
    }

    /** Where its burst will reach: a ragged red ring on the boards, beating faster as it is about to. */
    private static void ring(VertexConsumer out, PoseStack.Pose pose, float lit, float age) {
        int colour = (int) (age * (1 + 2 * lit)) % 5 < 3 ? 0xE0FF1E2A : 0x80C81420;
        double r = StrangerCocoon.BLAST;
        int pieces = 26;
        for (int i = 0; i < pieces; i++) {
            if (i % 2 == 1 && lit < 0.6F) {
                continue;
            }
            double a = i * Math.PI * 2 / pieces, b = (i + 0.8) * Math.PI * 2 / pieces;
            Shapes.beam(out, pose, new Vec3(Math.cos(a) * r, 0.02, Math.sin(a) * r), new Vec3(Math.cos(b) * r, 0.02, Math.sin(b) * r),
                    0.02 + 0.02 * lit, 0, colour, LightTexture.FULL_BRIGHT);
        }
    }

    /** Burst: its strands cut in pieces, thrown out and up, turning, falling to the boards. */
    private static void shatter(Cocoon it) {
        RandomSource random = RandomSource.create(it.entity * 31L + ticks);
        double wide = it.dry ? DRY_WIDE : WIDE;
        it.pieces.clear();
        for (Strand strand : it.strands) {
            for (int k = 0; k + 1 < strand.points.size(); k += 2) {
                Vec3 a = scaled(strand.points.get(k), wide), b = scaled(strand.points.get(k + 1), wide);
                Vec3 middle = a.lerp(b, 0.5);
                Vec3 out = new Vec3(middle.x, 0, middle.z);
                out = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
                Vec3 speed = out.scale(0.14 + random.nextDouble() * 0.22).add(0, 0.04 + random.nextDouble() * 0.24, 0);
                Vec3 axis = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).normalize();
                it.pieces.add(new Piece(middle, b.subtract(a).scale(0.5), strand.half, speed, axis, 0.25 + random.nextDouble() * 0.45));
            }
        }
    }

    private static void piece(VertexConsumer out, PoseStack.Pose pose, Piece piece, float t, int light) {
        double fade = Mth.clamp((FLIES - t) / 8.0, 0, 1);
        if (fade <= 0) {
            return;
        }
        Vec3 middle = piece.middle.add(piece.speed.scale(t)).add(0, -GRAVITY * t * t / 2, 0);
        if (middle.y < 0.05) {
            middle = new Vec3(middle.x, 0.05, middle.z);
        }
        // (Turned about its axis as it goes: Rodrigues.)
        double a = piece.turns * t, cos = Math.cos(a), sin = Math.sin(a);
        Vec3 v = piece.arm, k = piece.axis;
        Vec3 arm = v.scale(cos).add(k.cross(v).scale(sin)).add(k.scale(k.dot(v) * (1 - cos)));
        Shapes.beam(out, pose, middle.subtract(arm), middle.add(arm), piece.half * fade, a, 0xFFFFFFFF, light);
    }

    // ---------------------------------------------------------------- its shape

    /** How wide it is at {@code u} of its height (0: the boards; 1: its top), of its widest: an egg closed over. */
    private static double profile(double u) {
        double p = Math.sqrt(Math.max(0, 1 - Math.pow((u - 0.42) / 0.62, 2)));
        if (u > 0.82) {
            double k = (u - 0.82) / 0.18;
            p *= 1 - 0.75 * k * k;
        }
        return p;
    }

    /** Its strands: from roots spread on the boards, winding up round it one way and the other, to its top. */
    private static List<Strand> strands(int seed, boolean dry) {
        RandomSource random = RandomSource.create(seed * 7919L + (dry ? 1 : 0));
        List<Strand> all = new ArrayList<>();
        for (int i = 0; i < STRANDS; i++) {
            double start = i * Math.PI * 2 / STRANDS + (random.nextDouble() - 0.5) * 0.25;
            int way = i % 2 == 0 ? 1 : -1;
            double turns = 0.3 + random.nextDouble() * 0.35, out = 1 + (random.nextDouble() - 0.5) * 0.16,
                    top = 0.88 + random.nextDouble() * 0.12, root = 1.35 + random.nextDouble() * 0.35;
            List<Vec3> points = new ArrayList<>();
            // (Its root along the boards, into its foot.)
            double a = start - way * 0.55, b = start - way * 0.22;
            points.add(new Vec3(Math.cos(a) * root, 0.03, Math.sin(a) * root));
            points.add(new Vec3(Math.cos(b) * (root + profile(0)) / 2, 0.06, Math.sin(b) * (root + profile(0)) / 2));
            for (int k = 0; k <= POINTS; k++) {
                double u = top * k / POINTS, angle = start + way * turns * Math.PI * 2 * u + 0.12 * Math.sin(9 * u + i),
                        r = profile(u) * out;
                points.add(new Vec3(Math.cos(angle) * r, 0.05 + HEIGHT * u, Math.sin(angle) * r));
            }
            double half = 0.05 + random.nextDouble() * 0.035;
            List<Thorn> thorns = new ArrayList<>();
            for (double at = 0.12 + random.nextDouble() * 0.1; at < 0.92; at += 0.11 + random.nextDouble() * (dry ? 0.07 : 0.11)) {
                thorns.add(new Thorn(at, random.nextDouble() * Math.PI * 2, (dry ? 0.19 : 0.15) + random.nextDouble() * 0.13));
            }
            all.add(new Strand(points, half, random.nextDouble() * Math.PI, thorns));
        }
        return all;
    }

    // ---------------------------------------------------------------- for tests

    /** Whether it is being drawn. */
    public static boolean shownForTests() {
        return cocoon != null && cocoon.burst < 0;
    }

    /** Whether it is hiding {@code stranger} now. */
    public static boolean hidesForTests(Entity stranger) {
        return cocoon != null && cocoon.entity == stranger.getId() && hides(cocoon, 0);
    }

    /** What was drawn over STRANGER, the last time it was not drawn itself. */
    public static EntityOverlays.Over overForTests() {
        return over;
    }

    public static int closedForTests() {
        return closed;
    }

    public static int burstForTests() {
        return burst;
    }
}
