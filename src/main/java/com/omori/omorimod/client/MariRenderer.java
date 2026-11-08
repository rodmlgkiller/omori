package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.headspace.MariEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

import java.io.InputStream;

/**
 * "Mari?": a slim player's model in her skin, what she is about to throw in her hand, posed in her picnic's fights by
 * MariPoses. TOAST: OMORI's toast of a party member out of battle ($Toasted) in 3D, floating up and down over its
 * shadow, both turned to the camera.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class MariRenderer extends MobRenderer<MariEntity, PlayerModel<MariEntity>> {

    private static final ResourceLocation SKIN = OmoriSprites.rl("textures/entity/mari.png");
    private static final ResourceLocation TOAST = OmoriSprites.rl("textures/entity/mari_toast.png");
    private static final ResourceLocation SHADOW = OmoriSprites.rl("textures/entity/mari_toast_shadow.png");
    private static final ResourceLocation SOMETHING = OmoriSprites.rl("textures/entity/mari_something.png");
    /** The toast's 32 x 32 drawing: this many blocks across (OMORI: 32 px a tile, 2 blocks here would be too big). */
    private static final float SIZE = 1.1F, DEPTH = 2 / 32F * SIZE;
    private static boolean[] mask;

    public MariRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
        // What she is about to throw in her hand; her knees and elbows bending, kneeling by her basket (MariPoses).
        addLayer(new net.minecraft.client.renderer.entity.layers.ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        addLayer(BentLimbs.layer(this, true));
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.MARI.get(), MariRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(MariEntity entity) {
        return SKIN;
    }

    @Override
    public void render(MariEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = entity.isToast() ? 0 : 0.5F;
        float deletion = entity.deletion(partialTick);
        if (deletion >= 0) {
            // Deleted by PYREFLY FOREST (headspace/MariPyrefly).
            renderDeleted(entity, deletion, partialTick, pose, buffers, light);
            return;
        }
        if (entity.something() > 0) {
            // A glitch's moment: SOMETHING standing where she is (its battle drawing, 73 x 233), turned to the camera.
            something(entity, partialTick, pose, buffers);
            afterOwnDrawing(entity, partialTick, pose, buffers, light);
            return;
        }
        if (entity.vanished()) {
            // Faded away while OMORI fights (MariFade): nothing of her.
            return;
        }
        if (!entity.isToast()) {
            // (On one knee by her basket: all of her lower.)
            pose.pushPose();
            pose.translate(0, -MariPoses.drop(entity, partialTick), 0);
            super.render(entity, yaw, partialTick, pose, buffers, light);
            pose.popPose();
            return;
        }
        float time = entity.tickCount + partialTick;
        // Turned to the camera, the toast and its shadow alike (the shadow lying along the toast's width under it).
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = entity.getPosition(partialTick);
        float facing = (float) Math.atan2(camera.x - at.x, camera.z - at.z);
        // Its shadow on the ground.
        pose.pushPose();
        pose.translate(0, 0.02, 0);
        pose.mulPose(Axis.YP.rotation(facing));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        flat(buffers.getBuffer(RenderType.entityTranslucent(SHADOW)), pose, -SIZE / 2, -SIZE / 8, SIZE / 2, SIZE / 8, 0, 0, 0, 1, 1, light);
        pose.popPose();
        // The toast, bobbing (OMORI's: up and down a few pixels), facing the camera.
        pose.pushPose();
        pose.translate(0, 0.35 + 0.08 * Mth.sin(time * 0.15F), 0);
        pose.mulPose(Axis.YP.rotation(facing));
        toast(buffers.getBuffer(RenderType.entityCutoutNoCull(TOAST)), pose, light);
        pose.popPose();
        if (shouldShowName(entity)) {
            pose.pushPose();
            pose.translate(0, -0.9, 0);
            renderNameTag(entity, entity.getDisplayName(), pose, buffers, light, partialTick);
            pose.popPose();
        }
        afterOwnDrawing(entity, partialTick, pose, buffers, light);
    }

    /** SOMETHING standing where she is (its battle drawing, 73 x 233), turned to the camera. */
    private static void something(MariEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = entity.getPosition(partialTick);
        float high = 2.4F, half = high * 73 / 233 / 2;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        upright(buffers.getBuffer(RenderType.entityTranslucent(SOMETHING)), pose, -half, 0, half, high, 0, 0, 0, 1, 1, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /**
     * Being deleted ({@code t}, 0 to 1: client/glitch/MariDeletion): her model as it was when it began (still, her
     * moves stopped), or TOAST, torn apart and gone; her name glitching over her until she goes out.
     */
    private void renderDeleted(MariEntity entity, float t, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = 0;
        if (com.omori.omorimod.client.glitch.MariDeletion.something(t)) {
            something(entity, partialTick, pose, buffers);
        } else if (entity.isToast()) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 at = entity.getPosition(partialTick);
            float facing = (float) Math.atan2(camera.x - at.x, camera.z - at.z);
            com.omori.omorimod.client.glitch.MariDeletion.render(entity.getId(), t, facing, SIZE + 0.35F, TOAST, 32, (p, out, l, overlay) -> {
                p.translate(0, 0.35, 0);
                toast(out, p, l);
            }, pose, buffers, light);
        } else {
            PlayerModel<MariEntity> model = getModel();
            float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot) - bodyYaw;
            float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
            // (Her moves stopped where they were when it began.)
            float age = entity.tickCount - (entity.level().getGameTime() - entity.deleting());
            model.attackTime = 0;
            model.riding = false;
            model.young = false;
            model.crouching = false;
            model.prepareMobModel(entity, 0, 0, 0);
            model.setupAnim(entity, 0, 0, age, headYaw, pitch);
            com.omori.omorimod.client.glitch.MariDeletion.render(entity.getId(), t, (180 - bodyYaw) * Mth.DEG_TO_RAD, 1.8F, SKIN, 64, (p, out, l, overlay) -> {
                // (As LivingEntityRenderer turns and places a model.)
                p.scale(-1, -1, 1);
                p.translate(0, -1.501F, 0);
                model.renderToBuffer(p, out, l, overlay, -1);
            }, pose, buffers, light);
        }
        Component name = com.omori.omorimod.client.glitch.MariDeletion.name(MariEntity.NAME, t);
        if (name != null && shouldShowName(entity)) {
            if (entity.isToast()) {
                pose.pushPose();
                pose.translate(0, -0.9, 0);
                renderNameTag(entity, name, pose, buffers, light, partialTick);
                pose.popPose();
            } else {
                renderNameTag(entity, name, pose, buffers, light, partialTick);
            }
        }
    }

    /**
     * Drawn her own way (TOAST, SOMETHING), not by the model's renderer: still what is drawn on a living entity after
     * it (the red hand picking her for a skill or a reviving snack, skill animations), as the model's renderer would.
     */
    private void afterOwnDrawing(MariEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                new net.neoforged.neoforge.client.event.RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    /** The toast's drawing front and back, and its pixels' edges between (a slice two pixels thick). */
    private static void toast(VertexConsumer c, PoseStack pose, int light) {
        boolean[] m = mask();
        float px = SIZE / 32, front = DEPTH / 2, back = -DEPTH / 2;
        // (Its drawing from the cell's top: y 32 - row.)
        upright(c, pose, -SIZE / 2, 0, SIZE / 2, SIZE, front, 0, 0, 1, 1, light);
        upright(c, pose, SIZE / 2, 0, -SIZE / 2, SIZE, back, 1, 0, 0, 1, light);
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            if (!m[y * 32 + x]) continue;
            float x0 = -SIZE / 2 + x * px, x1 = x0 + px, y1 = SIZE - y * px, y0 = y1 - px;
            float u = (x + 0.5F) / 32, v = (y + 0.5F) / 32;
            if (y == 0 || !m[(y - 1) * 32 + x]) side(c, pose, x0, y1, back, x1, y1, front, u, v, light);
            if (y == 31 || !m[(y + 1) * 32 + x]) side(c, pose, x0, y0, front, x1, y0, back, u, v, light);
            if (x == 0 || !m[y * 32 + x - 1]) sideX(c, pose, x0, y0, y1, back, front, u, v, light);
            if (x == 31 || !m[y * 32 + x + 1]) sideX(c, pose, x1, y0, y1, front, back, u, v, light);
        }
    }

    private static boolean[] mask() {
        if (mask == null) {
            mask = new boolean[32 * 32];
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(TOAST); NativeImage image = NativeImage.read(in)) {
                for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) mask[y * 32 + x] = (image.getPixelRGBA(x, y) >>> 24) >= 128;
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().warn("Couldn't read {}", TOAST, e);
            }
        }
        return mask;
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float z, float u, float v, int light) {
        c.addVertex(m, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 1, 0);
    }

    private static void upright(VertexConsumer c, PoseStack pose, float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1, float v1, int light) {
        Matrix4f m = pose.last().pose();
        vertex(c, pose, m, x0, y1, z, u0, v0, light);
        vertex(c, pose, m, x0, y0, z, u0, v1, light);
        vertex(c, pose, m, x1, y0, z, u1, v1, light);
        vertex(c, pose, m, x1, y1, z, u1, v0, light);
    }

    /** A pixel's top or bottom edge: from (x0, y, z0) to (x1, y, z1), one colour. */
    private static void side(VertexConsumer c, PoseStack pose, float x0, float y, float z0, float x1, float y2, float z1, float u, float v, int light) {
        Matrix4f m = pose.last().pose();
        vertex(c, pose, m, x0, y, z0, u, v, light);
        vertex(c, pose, m, x0, y, z1, u, v, light);
        vertex(c, pose, m, x1, y2, z1, u, v, light);
        vertex(c, pose, m, x1, y2, z0, u, v, light);
    }

    /** A pixel's left or right edge at x, y0..y1, from z0 to z1. */
    private static void sideX(VertexConsumer c, PoseStack pose, float x, float y0, float y1, float z0, float z1, float u, float v, int light) {
        Matrix4f m = pose.last().pose();
        vertex(c, pose, m, x, y1, z0, u, v, light);
        vertex(c, pose, m, x, y0, z0, u, v, light);
        vertex(c, pose, m, x, y0, z1, u, v, light);
        vertex(c, pose, m, x, y1, z1, u, v, light);
    }

    private static void flat(VertexConsumer c, PoseStack pose, float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1, float v1, int light) {
        Matrix4f m = pose.last().pose();
        vertex(c, pose, m, x0, y0, z, u0, v1, light);
        vertex(c, pose, m, x1, y0, z, u1, v1, light);
        vertex(c, pose, m, x1, y1, z, u1, v0, light);
        vertex(c, pose, m, x0, y1, z, u0, v0, light);
    }
}
