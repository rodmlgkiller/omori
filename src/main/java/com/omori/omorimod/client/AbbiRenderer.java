package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbyssEntities;
import com.omori.omorimod.abyss.AbyssLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * ABBI (abyss/AbbiEntity) as OMORI draws her fought (its battler, !battle_abbi: tools/abyss/AbyssOriginals), lying across
 * her lair from wall to wall (the user's: a wall herself, a little into each of its walls), facing west towards whoever
 * comes down her ladder, never turned to who looks; her four frames going round: neutral; a moment hurt when hit; her
 * emotion's own row (ANGRY, her ATTACK ORDER: its red outline; SAD: blue; HAPPY: yellow); beaten, her defeated row. Unseen
 * while she sleeps (the dark of her lair: client/AbyssClient); waking, she comes out of it; her ATTACK's shudder first;
 * not forgiven, she sinks away to nothing. Her ERUPT: her TENTACLES bursting up all along its row (all but its gap), each
 * turned to who looks, and back down.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class AbbiRenderer extends EntityRenderer<AbbiEntity> {

    static final ResourceLocation SHEET = OmoriSprites.rl("textures/entity/abyss/abbi.png");
    /** Her sheet: its cells (pixels), how many frames across and rows down (neutral, hurt, defeated, sad, angry, happy). */
    private static final int CELL_W = 365, CELL_H = 208, FRAMES = 4, ROWS = 6;
    /** How wide she lies (blocks: her lair's fourteen and a little into each wall), how far into the ground her picture's foot goes. */
    public static final float WIDE = 14.6F, SUNK = 0.4F;
    /** How tall the TENTACLES of her ERUPT stand (blocks). */
    private static final float ROW_TALL = 5.5F;

    public AbbiRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AbyssEntities.ABBI.get(), AbbiRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(AbbiEntity abbi) {
        return SHEET;
    }

    @Override
    public boolean shouldRender(AbbiEntity abbi, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return abbi.state() != AbbiEntity.State.ASLEEP && abbi.distanceToSqr(x, y, z) < 128 * 128;
    }

    @Override
    public void render(AbbiEntity abbi, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        AbbiEntity.State state = abbi.state();
        float stateT = abbi.stateTicks() + partialTick;
        float alpha = switch (state) {
            case ASLEEP -> 0;
            case WAKING -> Mth.clamp(stateT / AbbiEntity.WAKE, 0, 1);
            case DYING -> 1 - Mth.clamp(stateT / AbbiEntity.DIE, 0, 1);
            default -> 1;
        };
        if (alpha <= 0.01F) {
            return;
        }
        int row = state == AbbiEntity.State.BEATEN || state == AbbiEntity.State.DYING ? 2 : abbi.hurtTime > 0 ? 1 : emotionRow(abbi);
        int frame = (int) (net.minecraft.Util.getMillis() / 170 % FRAMES);
        float tall = WIDE * CELL_H / CELL_W;
        // (Her ATTACK's shudder; not forgiven, sinking.)
        float shudder = abbi.act() == AbbiEntity.Act.ATTACK && abbi.actTicks() < AbbiEntity.TELL
                ? Mth.sin((abbi.tickCount + partialTick) * 2.6F) * 0.12F : 0;
        float sink = state == AbbiEntity.State.DYING ? tall * 0.6F * Mth.clamp(stateT / AbbiEntity.DIE, 0, 1) : 0;
        pose.pushPose();
        // Across her lair, facing west: the picture's own plane, whoever looks from wherever.
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.translate(shudder, -SUNK - sink, 0);
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES, v0 = row / (float) ROWS, v1 = (row + 1) / (float) ROWS;
        sprite(buffers.getBuffer(RenderType.entityTranslucent(SHEET)), pose, -WIDE / 2, 0, WIDE / 2, tall, u0, v0, u1, v1, (int) (255 * alpha));
        pose.popPose();
        if (abbi.act() == AbbiEntity.Act.ERUPT) {
            float t = abbi.actTicks() + partialTick;
            eruption(abbi, abbi.aim(), t - AbbiEntity.ERUPT_TELL, partialTick, pose, buffers);
            Vec3 second = abbi.secondRow();
            if (second != null) {
                eruption(abbi, second, t - AbbiEntity.ERUPT_TELL - AbbiEntity.ERUPT_AGAIN, partialTick, pose, buffers);
            }
        }
        super.render(abbi, yaw, partialTick, pose, buffers, light);
    }

    /**
     * Her TENTACLES up along a row of her ERUPT (its x, the floor, its gap's z), {@code since} ticks after they burst (not
     * yet, or over: none): up at once, there a moment, back down; one every two blocks from wall to wall, none in its gap.
     */
    private static void eruption(AbbiEntity abbi, Vec3 row, float since, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (since < 0 || since > AbbiEntity.ERUPT_UP) {
            return;
        }
        float up = since < 3 ? since / 3 : since > AbbiEntity.ERUPT_UP - 8 ? (AbbiEntity.ERUPT_UP - since) / 8 : 1;
        float wide = ROW_TALL * AbbiTentacleRenderer.CELL_W / AbbiTentacleRenderer.CELL_H;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = abbi.getPosition(partialTick);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(AbbiTentacleRenderer.SHEET));
        int emotion = emotionRow(abbi);
        for (double z = AbyssLayout.LAIR_Z0 + 1; z < AbyssLayout.LAIR_Z1 + 1; z += 2) {
            if (Math.abs(z - row.z) <= AbbiEntity.ERUPT_GAP / 2) {
                continue;
            }
            int frame = (int) ((net.minecraft.Util.getMillis() / 110 + (long) z) % AbbiTentacleRenderer.FRAMES);
            float u0 = frame / (float) AbbiTentacleRenderer.FRAMES, u1 = (frame + 1) / (float) AbbiTentacleRenderer.FRAMES;
            float v0 = emotion / (float) AbbiTentacleRenderer.ROWS, v1 = (emotion + 1) / (float) AbbiTentacleRenderer.ROWS;
            pose.pushPose();
            pose.translate(row.x - at.x, row.y - at.y - (1 - up) * ROW_TALL, z - at.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - row.x, camera.z - z)));
            sprite(out, pose, -wide / 2, 0, wide / 2, ROW_TALL, u0, v0, u1, v1, 255);
            pose.popPose();
        }
    }

    /**
     * The row of OMORI's battler that one's emotion is drawn with (its own outline for it: blue SAD, red ANGRY, yellow HAPPY;
     * so no aura of the mod's round it: client/EmotionAuras).
     */
    static int emotionRow(net.minecraft.world.entity.LivingEntity entity) {
        return switch (com.omori.omorimod.emotion.EmotionUtil.get(entity).family()) {
            case SAD -> 3;
            case ANGRY -> 4;
            case HAPPY -> 5;
            default -> 0;
        };
    }

    /** A picture from (x0, y0) to (x1, y1) in the pose's XY plane (facing +z), full bright whichever way it faces, so see-through. */
    static void sprite(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int alpha) {
        PoseStack.Pose last = pose.last();
        out.addVertex(last, x0, y1, 0).setColor(255, 255, 255, alpha).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
        out.addVertex(last, x0, y0, 0).setColor(255, 255, 255, alpha).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
        out.addVertex(last, x1, y0, 0).setColor(255, 255, 255, alpha).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
        out.addVertex(last, x1, y1, 0).setColor(255, 255, 255, alpha).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
    }

    @Override
    protected boolean shouldShowName(AbbiEntity abbi) {
        return false;
    }
}
