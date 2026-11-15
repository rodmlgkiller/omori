package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.KnifeKind;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * LACERATION's cut as it is seen (followup/AngryFollowUps; the user's: "el efecto visual del ataque sera un slash con
 * bordes ligeramente serrados delante de omori al hacer el corte"): a crescent as wide as what it cuts through, its edges
 * toothed (textures/effect/laceration.png, tools/AngryArt: six pictures of it, drawn from its left end to its right, then
 * thinning and breaking up), lying in the world before who cuts at the height of its arm (its front edge tipped up a
 * little, towards who makes it: more than a line in its own eyes), and gone forward through
 * the four blocks before it as its pictures go by. In its knife's colour (white; the RED KNIFE's: red).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LacerationSlash {

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/effect/laceration.png");
    /** Its pictures: how many, one under the other; how big each is in the world (blocks: across, and from its back to its front). */
    static final int FRAMES = 6;
    private static final float WIDE = 5, DEEP = 2.5F;
    /** When each of its pictures begins (ms), and when it is gone. */
    private static final long[] FRAME_AT = {0, 40, 80, 140, 200, 260};
    private static final long ENDS = 330;
    /** How high over its feet it lies; how far before it its middle is as it comes, and by its end (blocks); how much it grows meanwhile. */
    private static final float HIGH = 1.15F, FROM = 1.15F, TO = 3.1F, GROWS = 0.12F;
    /** How far its front edge is tipped up (degrees). */
    private static final float BANKED = 17;

    private record Slash(Vec3 at, float yaw, long start, int tint) {
    }

    private static final List<Slash> ACTIVE = new ArrayList<>();
    /** For tests: how many have been shown so far, and how many were drawn in the last frame that had any. */
    private static int shown, drawn;

    private LacerationSlash() {
    }

    /** That one's LACERATION cuts now, the way it faces ({@code yaw}: degrees; NaN: as it looks). */
    static void show(LivingEntity by, float yaw) {
        KnifeKind knife = KnifeKind.of(KnifeDisplay.shown(by, InteractionHand.MAIN_HAND, by.getMainHandItem()));
        ACTIVE.add(new Slash(by.position().add(0, HIGH * by.getBbHeight() / 1.8, 0), Float.isNaN(yaw) ? by.getYRot() : yaw, Util.getMillis(),
                knife == null ? 0xFFFFFFFF : knife.slashTint()));
        shown++;
    }

    /** For tests: {how many have been shown so far, how many were drawn in the last frame that had any}. */
    public static int[] shownForTests() {
        return new int[]{shown, drawn};
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (ACTIVE.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        long now = Util.getMillis();
        ACTIVE.removeIf(slash -> now - slash.start >= ENDS);
        if (ACTIVE.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.text(TEXTURE));
        PoseStack pose = event.getPoseStack();
        drawn = 0;
        for (Slash slash : ACTIVE) {
            long since = now - slash.start;
            int frame = 0;
            while (frame + 1 < FRAMES && since >= FRAME_AT[frame + 1]) {
                frame++;
            }
            float through = since / (float) ENDS, grown = 1 + GROWS * through;
            pose.pushPose();
            pose.translate(slash.at.x - camera.x, slash.at.y - camera.y, slash.at.z - camera.z);
            // (Its own way: before it is +z, its left is +x. A little higher on its left, where its cut begins.)
            pose.mulPose(Axis.YP.rotationDegrees(-slash.yaw));
            float middle = FROM + (TO - FROM) * (float) Math.sqrt(through), half = WIDE / 2 * grown, back = -DEEP / 2 * grown, front = DEEP / 2 * grown;
            // (About its own middle: its front edge up, banked towards who makes it: seen from its own eyes, a little over
            // it, as more than a line.)
            pose.translate(0, 0, middle);
            pose.mulPose(Axis.ZP.rotationDegrees(5));
            pose.mulPose(Axis.XP.rotationDegrees(-BANKED));
            Matrix4f m = pose.last().pose();
            float v0 = (float) frame / FRAMES, v1 = (float) (frame + 1) / FRAMES;
            int light = SpriteSink.FULL_BRIGHT, colour = slash.tint | 0xFF000000;
            // (The picture's left is its left, its top is its front. Seen from over it and from under it.)
            out.addVertex(m, half, 0, front).setColor(colour).setUv(0, v0).setLight(light);
            out.addVertex(m, half, 0, back).setColor(colour).setUv(0, v1).setLight(light);
            out.addVertex(m, -half, 0, back).setColor(colour).setUv(1, v1).setLight(light);
            out.addVertex(m, -half, 0, front).setColor(colour).setUv(1, v0).setLight(light);
            out.addVertex(m, -half, 0, front).setColor(colour).setUv(1, v0).setLight(light);
            out.addVertex(m, -half, 0, back).setColor(colour).setUv(1, v1).setLight(light);
            out.addVertex(m, half, 0, back).setColor(colour).setUv(0, v1).setLight(light);
            out.addVertex(m, half, 0, front).setColor(colour).setUv(0, v0).setLight(light);
            pose.popPose();
            drawn++;
        }
        buffers.endBatch(RenderType.text(TEXTURE));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }
}
