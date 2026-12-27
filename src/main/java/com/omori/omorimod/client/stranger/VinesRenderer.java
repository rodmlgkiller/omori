package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.WiltedVinesPayload;
import com.omori.omorimod.stranger.WiltedVines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * STRANGER's vines (stranger/WiltedVines) drawn from the same times as they do their harm: a red thread blinking from
 * where one will come out to where it goes, then the vine shooting along it, blocks of dry bark turned a little one on
 * the next, thorns (flat sprites) out of its sides, a pointed end; drawn back into where it came from.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class VinesRenderer {

    private static final ResourceLocation VINE = texture("wilted_vine"), THORN = texture("wilted_thorn"), WHITE = texture("white");
    /** Half the vine's width; how long a block of it is; how much each is turned on the last. */
    private static final double HALF = 0.11, PIECE = 0.45, TWIST = Math.toRadians(31);
    private static final int RED = 0xFFFF1E2A, BARK = 0xFFFFFFFF, KNOT = 0xFF8A807C;

    private record Shown(WiltedVines.Vine vine, long start) {
    }

    private static final List<Shown> SHOWN = new ArrayList<>();
    private static long ticks;

    static {
        WiltedVinesPayload.clientHandler = payload -> {
            if (payload.vines().isEmpty()) {
                SHOWN.clear();
            } else {
                payload.vines().forEach(vine -> SHOWN.add(new Shown(vine, ticks)));
            }
        };
    }

    private VinesRenderer() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/" + name + ".png");
    }

    /** For tests: how many vines there are to draw, and how many of them are still only marked. */
    public static int shownForTests() {
        return SHOWN.size();
    }

    public static int markedForTests() {
        return (int) SHOWN.stream().filter(s -> ticks - s.start - s.vine.delay() < WiltedVines.TELEGRAPH).count();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SHOWN.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        ticks++;
        SHOWN.removeIf(s -> ticks - s.start - s.vine.delay() >= WiltedVines.LIFE);
        for (Shown s : SHOWN) {
            if (ticks - s.start - s.vine.delay() == WiltedVines.TELEGRAPH) {
                Vec3 from = s.vine.from(), way = s.vine.to().subtract(from).normalize().scale(0.25);
                for (int i = 0; i < 4; i++) {
                    mc.level.addParticle(ParticleTypes.SMOKE, from.x, from.y, from.z, way.x * (i + 1) * 0.3, way.y * (i + 1) * 0.3, way.z * (i + 1) * 0.3);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWN.clear();
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        // (After the block entities: the stage's boards are drawn by one, and would cover the see-through threads.)
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || SHOWN.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        PoseStack.Pose pose = poseStack.last();
        int light = LightTexture.FULL_BRIGHT;

        VertexConsumer threads = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        for (Shown s : SHOWN) {
            float age = ticks - s.start + partial - s.vine.delay();
            if (age < 0 || age >= WiltedVines.TELEGRAPH) {
                continue;
            }
            // Blinking, faster just before it comes.
            int beat = age > WiltedVines.TELEGRAPH - 5 ? 2 : 4;
            if ((int) age % beat < beat / 2) {
                // (Thinner where it goes by close to the eyes, so it never fills the screen.)
                double thin = Mth.clamp(away(camera, s.vine.from(), s.vine.to()) / 2, 0.1, 1);
                Shapes.beam(threads, pose, s.vine.from(), s.vine.to(), 0.02 * thin, 0, RED, light);
                Vec3 aim = s.vine.to();
                Shapes.beam(threads, pose, aim.add(0, -0.05 * thin, 0), aim.add(0, 0.05 * thin, 0), 0.05 * thin, 0, RED, light);
            }
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));

        VertexConsumer bark = buffers.getBuffer(RenderType.entityCutoutNoCull(VINE));
        List<Vec3[]> out = new ArrayList<>();
        for (Shown s : SHOWN) {
            float age = ticks - s.start + partial - s.vine.delay();
            Vec3 end = s.vine.end(age);
            if (end != null) {
                out.add(new Vec3[]{s.vine.from(), end});
            }
        }
        for (Vec3[] vine : out) {
            draw(bark, pose, vine[0], vine[1], light);
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(VINE));

        VertexConsumer thorns = buffers.getBuffer(RenderType.entityCutoutNoCull(THORN));
        for (Vec3[] vine : out) {
            thorns(thorns, pose, vine[0], vine[1], light);
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(THORN));
        poseStack.popPose();
    }

    /** How far {@code at} is from the line from {@code from} to {@code to}. */
    private static double away(Vec3 at, Vec3 from, Vec3 to) {
        Vec3 along = to.subtract(from);
        double t = Mth.clamp(at.subtract(from).dot(along) / Math.max(1e-6, along.lengthSqr()), 0, 1);
        return at.distanceTo(from.add(along.scale(t)));
    }

    private static void draw(VertexConsumer bark, PoseStack.Pose pose, Vec3 from, Vec3 end, int light) {
        Vec3 along = end.subtract(from);
        double length = along.length();
        if (length < 0.05) {
            return;
        }
        Vec3 way = along.scale(1 / length);
        // The knot it comes out of.
        Shapes.beam(bark, pose, from.subtract(way.scale(0.12)), from.add(way.scale(0.14)), HALF * 1.6, 0.4, KNOT, light);
        // Blocks of it, up to where its point begins.
        double point = Math.min(length, 0.45);
        int i = 0;
        for (double at = 0; at < length - point - 1e-3; at += PIECE, i++) {
            double next = Math.min(length - point, at + PIECE);
            Shapes.beam(bark, pose, from.add(way.scale(at)), from.add(way.scale(next + 0.03)), HALF * (i % 2 == 0 ? 1 : 0.88), i * TWIST, BARK, light);
        }
        // Its point.
        Vec3 base = from.add(way.scale(length - point));
        Shapes.beam(bark, pose, base, base.add(way.scale(point * 0.45)), HALF * 0.78, i * TWIST, BARK, light);
        Shapes.beam(bark, pose, base.add(way.scale(point * 0.45)), base.add(way.scale(point * 0.75)), HALF * 0.46, i * TWIST + 0.5, BARK, light);
        Shapes.beam(bark, pose, base.add(way.scale(point * 0.75)), end, HALF * 0.18, i * TWIST + 1, BARK, light);
    }

    /** Thorns out of its sides, hooked back towards where it came from. */
    private static void thorns(VertexConsumer out, PoseStack.Pose pose, Vec3 from, Vec3 end, int light) {
        Vec3 along = end.subtract(from);
        double length = along.length();
        if (length < 0.4) {
            return;
        }
        Vec3 way = along.scale(1 / length);
        Vec3[] across = Shapes.across(way, 0);
        int i = 0;
        for (double at = 0.25; at < length - 0.35; at += PIECE * 0.62, i++) {
            double angle = i * 2.1;
            Vec3 out1 = across[0].scale(Math.cos(angle)).add(across[1].scale(Math.sin(angle)));
            Vec3 foot = from.add(way.scale(at)).add(out1.scale(HALF * 0.8));
            Vec3 base = way.scale(0.1);
            Vec3 tip = out1.scale(0.24).subtract(way.scale(0.09));
            Shapes.face(out, pose, foot.subtract(base).add(tip), foot.add(base).add(tip), foot.add(base), foot.subtract(base),
                    new float[]{0, 0, 1, 0, 1, 1, 0, 1}, 0xFFFFFFFF, light);
        }
    }
}
