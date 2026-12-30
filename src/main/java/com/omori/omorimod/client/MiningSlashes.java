package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * OMORI digging with its knife: its basic attack's slashes (SlashEffects' drawing, 4 frames of 80 ms) cut into the face
 * of the block it digs, one after another as it goes (each turned its own way, somewhere on the face), with the knife's
 * sound; one last as it breaks. What is white in them is red with the RED KNIFE (KnifeKind#slashTint).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class MiningSlashes {

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/effect/slash.png");
    private static final int FRAME_W = 174, FRAME_H = 294, FRAMES = 4;
    private static final long FRAME_MS = 80;
    /** A slash every so many ticks while digging; how tall it is (blocks). */
    private static final int EVERY = 5;
    private static final float HEIGHT = 0.95F;

    /** A slash on a block's face: where (its middle, just out of the face), which face, how turned, since when, what its white is. */
    private record Slash(Vec3 at, Direction face, float roll, long start, int tint) {
        int frame(long now) {
            long frame = (now - start) / FRAME_MS;
            return frame < FRAMES ? (int) frame : -1;
        }
    }

    private static final List<Slash> ACTIVE = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static int ticks;
    private static BlockPos digging;
    /** For tests: how many slashes so far, and what the last one's white was drawn as. */
    public static int count;
    public static int lastTint = 0xFFFFFFFF;

    private MiningSlashes() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        ACTIVE.removeIf(slash -> slash.frame(now) < 0);
        if (mc.player == null || mc.level == null || mc.gameMode == null || mc.isPaused() || !OmoriUnmask.looksOmori(mc.player)) {
            digging = null;
            return;
        }
        // (Digging: the game says so, or the attack is held on a block. Vanilla doesn't say so digging a block where the
        // last one broke: gravel falling into its place.)
        boolean held = mc.options.keyAttack.isDown() && mc.screen == null && !mc.gameMode.getPlayerMode().isBlockPlacingRestricted()
                && !WhiteSpaceClient.inOmoriPlace();
        boolean digs = (mc.gameMode.isDestroying() || held) && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && !mc.level.getBlockState(hit.getBlockPos()).isAir();
        if (!digs) {
            if (digging != null && mc.level.getBlockState(digging).isAir()) {
                // (It broke: one last.)
                slash(mc, digging, lastFace, now);
            }
            digging = null;
            return;
        }
        BlockHitResult hit = (BlockHitResult) mc.hitResult;
        if (!hit.getBlockPos().equals(digging)) {
            digging = hit.getBlockPos();
            ticks = 0;
        }
        lastFace = hit.getDirection();
        if (ticks++ % EVERY == 0) {
            slash(mc, digging, lastFace, now);
        }
    }

    private static Direction lastFace = Direction.UP;

    private static void slash(Minecraft mc, BlockPos pos, Direction face, long now) {
        // Somewhere on the face, a little out of it.
        double u = (RANDOM.nextDouble() - 0.5) * 0.35, v = (RANDOM.nextDouble() - 0.5) * 0.35;
        Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
        Vec3 across = Math.abs(normal.y) > 0.5 ? new Vec3(1, 0, 0) : new Vec3(-normal.z, 0, normal.x);
        Vec3 up = normal.cross(across);
        Vec3 at = Vec3.atCenterOf(pos).add(normal.scale(0.52)).add(across.scale(u)).add(up.scale(v));
        lastTint = KnifeRules.kind(mc.player).slashTint();
        ACTIVE.add(new Slash(at, face, RANDOM.nextFloat() * 360, now, lastTint));
        count++;
        mc.level.playLocalSound(at.x, at.y, at.z, ModSounds.KNIFE_HIT.get(), SoundSource.PLAYERS, 0.6F, 0.85F + RANDOM.nextFloat() * 0.35F, false);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        long now = Util.getMillis();
        for (Slash slash : ACTIVE) {
            int frame = slash.frame(now);
            if (frame < 0) continue;
            pose.pushPose();
            pose.translate(slash.at.x - camera.x, slash.at.y - camera.y, slash.at.z - camera.z);
            // Lying on the face, facing out of it, turned its way.
            pose.mulPose(slash.face.getRotation());
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.ZP.rotationDegrees(slash.roll));
            float h = HEIGHT / 2, w = h * FRAME_W / FRAME_H;
            float v0 = (float) frame / FRAMES, v1 = (float) (frame + 1) / FRAMES;
            Matrix4f m = pose.last().pose();
            vertex(c, pose, m, -w, h, 0, v0, slash.tint);
            vertex(c, pose, m, -w, -h, 0, v1, slash.tint);
            vertex(c, pose, m, w, -h, 1, v1, slash.tint);
            vertex(c, pose, m, w, h, 1, v0, slash.tint);
            // (And from behind.)
            vertex(c, pose, m, w, h, 1, v0, slash.tint);
            vertex(c, pose, m, w, -h, 1, v1, slash.tint);
            vertex(c, pose, m, -w, -h, 0, v1, slash.tint);
            vertex(c, pose, m, -w, h, 0, v0, slash.tint);
            pose.popPose();
        }
        buffers.endBatch(RenderType.entityTranslucent(TEXTURE));
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int tint) {
        c.addVertex(m, x, y, 0).setColor(tint).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 0, 1);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        digging = null;
    }
}
