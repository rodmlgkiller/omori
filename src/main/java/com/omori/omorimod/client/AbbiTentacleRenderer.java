package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbbiTentacle;
import com.omori.omorimod.abyss.AbyssEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * One of ABBI's TENTACLES (abyss/AbbiTentacle) as OMORI draws it fought (its battler, !battle_abbi_tentacle:
 * tools/abyss/AbyssOriginals), standing up out of the ground, its four frames going round: neutral; a moment hurt when
 * hit; its emotion's own row (ANGRY: its red outline; SAD: blue; HAPPY: yellow); beaten, its defeated row (white),
 * sinking away. It comes up out of the ground. Each kind its own way:
 * <ul>
 * <li>one that fights beside her: turned to whoever looks; before each of its attacks it rears back (the moment to step
 * away), then lunges;</li>
 * <li>a guard: two of them crossed in front of the part of her body they guard, facing as she does (never turned);</li>
 * <li>the one that grabs: turned to whoever looks, rearing back before it grabs; holding someone, bent over it,
 * writhing.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class AbbiTentacleRenderer extends LivingEntityRenderer<AbbiTentacle, EntityModel<AbbiTentacle>> {

    static final ResourceLocation SHEET = OmoriSprites.rl("textures/entity/abyss/tentacle.png");
    /** Its sheet: its cells (pixels), how many frames across and rows down (neutral, hurt, defeated, sad, angry, happy). */
    static final int CELL_W = 84, CELL_H = 242, FRAMES = 4, ROWS = 6;
    /** How tall it stands (blocks); a guard's two; the one that grabs. */
    public static final float TALL = 7, GUARD_TALL = 7.6F, GRABBER_TALL = 5.8F;
    /** How far a guard's two lean across each other (degrees), how far apart their feet are (of half the part they guard). */
    private static final float GUARD_LEAN = 17, GUARD_APART = 0.42F;

    public AbbiTentacleRenderer(EntityRendererProvider.Context context) {
        // (A living one's renderer with no model: its picture is drawn by hand, the living's events still sent, so its
        // HEART bar is drawn over it: client/EntityOverlays.)
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(AbbiTentacle entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AbyssEntities.TENTACLE.get(), AbbiTentacleRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(AbbiTentacle tentacle) {
        return SHEET;
    }

    @Override
    public boolean shouldRender(AbbiTentacle tentacle, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return tentacle.distanceToSqr(x, y, z) < 96 * 96;
    }

    @Override
    public void render(AbbiTentacle tentacle, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(tentacle, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        AbbiTentacle.Role role = tentacle.role();
        float tall = role == AbbiTentacle.Role.GUARD ? GUARD_TALL : role == AbbiTentacle.Role.GRABBER ? GRABBER_TALL : TALL;
        float wide = tall * CELL_W / CELL_H;
        boolean dying = tentacle.deathTime > 0 || !tentacle.isAlive();
        float dead = dying ? Mth.clamp((tentacle.deathTime + partialTick) / 20F, 0, 1) : 0;
        // Coming up out of the ground; beaten, sinking back into it (what is under the floor, unseen).
        float rise = Mth.clamp((tentacle.tickCount + partialTick) / tentacle.riseTicks(), 0, 1);
        float lift = -(1 - rise * rise * (3 - 2 * rise)) * tall - dead * tall * 0.8F;
        int row = dying ? 2 : tentacle.hurtTime > 0 ? 1 : AbbiRenderer.emotionRow(tentacle);
        boolean holding = tentacle.holding() && !dying;
        int frame = (int) ((net.minecraft.Util.getMillis() / (holding ? 80 : 190) + tentacle.slot()) % FRAMES);
        // Rearing back before it strikes; lunging as it does. Holding someone: bent over it, writhing.
        float lean = 0, grow = 1;
        if (holding) {
            lean = 20 + 5 * Mth.sin((tentacle.tickCount + partialTick) * 0.9F);
        } else if (tentacle.act() != AbbiTentacle.Act.IDLE && !dying) {
            float t = tentacle.actTicks() + partialTick;
            if (t < AbbiTentacle.TELL) {
                float k = t / AbbiTentacle.TELL;
                lean = -14 * k;
                grow = 1 + 0.08F * k;
            } else if (t < AbbiTentacle.TELL + 6) {
                float k = 1 - (t - AbbiTentacle.TELL) / 6;
                lean = 10 * k;
            }
        }
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES, v0 = row / (float) ROWS, v1 = (row + 1) / (float) ROWS;
        int alpha = (int) (255 * (1 - dead));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(SHEET));
        pose.pushPose();
        if (role == AbbiTentacle.Role.GUARD) {
            // Two of them crossed in front of the part of her they guard, facing as she does (west).
            double[] across = AbbiEntity.partAcross(tentacle.slot());
            float apart = (float) (across[1] - across[0]) / 2 * GUARD_APART;
            pose.mulPose(Axis.YP.rotationDegrees(-90));
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(side * apart, lift, side * 0.04F);
                pose.mulPose(Axis.ZP.rotationDegrees(side * GUARD_LEAN));
                AbbiRenderer.sprite(out, pose, -wide / 2, 0, wide / 2, tall, side < 0 ? u0 : u1, v0, side < 0 ? u1 : u0, v1, alpha);
                pose.popPose();
            }
        } else {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 at = tentacle.getPosition(partialTick);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
            pose.translate(0, lift, 0);
            pose.mulPose(Axis.XP.rotationDegrees(lean));
            pose.scale(grow, grow, grow);
            AbbiRenderer.sprite(out, pose, -wide / 2, 0, wide / 2, tall, u0, v0, u1, v1, alpha);
        }
        pose.popPose();
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(tentacle, this, partialTick, pose, buffers, light));
    }

    @Override
    protected boolean shouldShowName(AbbiTentacle tentacle) {
        return false;
    }
}
