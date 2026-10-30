package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.Kite;
import com.omori.omorimod.network.KitePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * KITE KID's kite (headspace/Kite) as seen. Held up by an OMORI falling from high up: its left arm raised (the model's,
 * HumanoidModelMixin), the kite over its hand by its string, flapping and swaying, opening as the arm goes up and folding
 * away as it comes down; in first person, half the arm up at the view's left, only the kite's string going up from its
 * hand out of sight. Lying flat in PINWHEEL FOREST, trembling (afraid of something), for an OMORI that hasn't taken it:
 * each one sees its own.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class KiteClient {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/kite/kite.png");
    /** Its picture: 3 drawings side by side (66 x 82: OMORI's $npc_kite), its string ending at their lower right corner. */
    private static final int FRAMES = 3;
    /** How big it is drawn (blocks: as wide as its drawing, as tall). */
    private static final float WIDE = 1.0F, TALL = WIDE * 82 / 66;
    /** Its drawing's rows; from STRING down, only its string (the kite over it). */
    private static final float ROWS = 82, STRING = 27;
    /** The field of view the first person's hands are drawn with (GameRenderer: never the player's own setting). */
    private static final double HAND_FOV = 70;
    /** How much bigger it is drawn held up (seen from outside). */
    private static final float HELD_SIZE = 1.6F;
    /** Held up (seen from outside): its string turned this much nearer straight up (degrees), the kite over OMORI's head. */
    private static final float HELD_TILT = 16;
    /** How much bigger it is drawn lying there (to be seen from a way off). */
    private static final float LYING = 1.25F;
    /** How long it takes to come out, and to be put away (ticks). */
    private static final float OPENING = 6, FOLDING = 4;
    /** Who holds it up (entity id): since when (game time), and since when it is being put away (or NONE). */
    private static final Map<Integer, long[]> HELD = new HashMap<>();
    private static final long NONE = Long.MIN_VALUE;
    /** For tests: when it was last drawn held up (third person, first person) and lying there (ms). */
    public static long drawnHeld, drawnInHand, drawnLying;

    static {
        KitePayload.clientHandler = KiteClient::handle;
    }

    private KiteClient() {
    }

    private static void handle(KitePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        long[] held = HELD.computeIfAbsent(payload.entity(), id -> new long[]{now, NONE});
        if (payload.out()) {
            held[0] = now;
            held[1] = NONE;
        } else if (held[1] == NONE) {
            held[1] = now;
        }
    }

    /** How far out it is for that entity now: 0 put away, 1 open. */
    public static float out(Entity entity, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        long[] held = HELD.get(entity.getId());
        if (held == null || mc.level == null) {
            return 0;
        }
        float now = mc.level.getGameTime() + partialTick;
        float opened = Mth.clamp((now - held[0]) / OPENING, 0, 1);
        if (held[1] == NONE) {
            return opened;
        }
        float left = 1 - (now - held[1]) / FOLDING;
        if (left <= 0) {
            HELD.remove(entity.getId());
            return 0;
        }
        return Math.min(opened, left);
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            HELD.clear();
        }
    }

    // ---------------------------------------------------------------- held up

    /** Its left arm up while it holds it (the model just posed: HumanoidModelMixin). */
    public static void pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        if (!(entity instanceof Player)) {
            return;
        }
        float out = out(entity, ageInTicks - entity.tickCount);
        if (out <= 0) {
            return;
        }
        float e = ease(out), sway = Mth.sin(ageInTicks * 0.15F) * 0.06F;
        model.leftArm.xRot = Mth.lerp(e, model.leftArm.xRot, -Mth.PI + 0.12F + sway);
        model.leftArm.yRot = Mth.lerp(e, model.leftArm.yRot, 0);
        model.leftArm.zRot = Mth.lerp(e, model.leftArm.zRot, 0.08F);
    }

    private static void drawKite(PoseStack pose, MultiBufferSource buffers, int light, float ageInTicks, float out, boolean mirrored) {
        drawKite(pose, buffers, light, ageInTicks, out, mirrored, 0);
    }

    /**
     * The kite with its string's end at the pose's origin, going up (+y) from it; {@code mirrored}: its drawing turned
     * about (the kite to the right of its string, +x). Opened {@code out} (0..1), flapping, turned a little in the wind.
     * Of its drawing, from {@code fromRow} down (STRING: its string alone).
     */
    private static void drawKite(PoseStack pose, MultiBufferSource buffers, int light, float ageInTicks, float out, boolean mirrored, float fromRow) {
        float e = ease(out);
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(ageInTicks * 0.11F) * 7 * (mirrored ? -1 : 1)));
        pose.scale(e, e, e);
        int frame = (int) (ageInTicks / 4) % FRAMES;
        float u0 = (float) frame / FRAMES, u1 = (float) (frame + 1) / FRAMES, v0 = fromRow / ROWS, top = TALL * (1 - v0);
        // (Its string's end, the drawing's lower right, at the origin: the kite up to its left; mirrored, to its right.)
        float x0 = mirrored ? WIDE : -WIDE;
        VertexConsumer out2 = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose at = pose.last();
        vertex(out2, at, x0, top, u0, v0, light);
        vertex(out2, at, x0, 0, u0, 1, light);
        vertex(out2, at, 0, 0, u1, 1, light);
        vertex(out2, at, 0, top, u1, v0, light);
        pose.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose at, float x, float y, float u, float v, int light) {
        out.addVertex(at, x, y, 0).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0, 0, 1);
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Layers {

        private Layers() {
        }

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new Held(renderer));
                }
            }
        }
    }

    /** Over a player's raised left hand (third person, and others'). */
    private static final class Held extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        Held(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float out = out(player, partialTick);
            if (out <= 0 || player.isInvisible()) {
                return;
            }
            pose.pushPose();
            getParentModel().leftArm.translateAndRotate(pose);
            // Its hand: the arm's end (12 pixels down it, from 2 over its shoulder), its middle; the kite big over it,
            // over OMORI's head: its string up from the hand inwards, steeper than drawn (HELD_TILT).
            pose.translate(1 / 16F, 10 / 16F, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-HELD_TILT));
            pose.scale(HELD_SIZE, HELD_SIZE, HELD_SIZE);
            drawKite(pose, buffers, light, ageInTicks, out, false);
            pose.popPose();
            drawnHeld = net.minecraft.Util.getMillis();
        }
    }

    /** First person: the left arm up from the view's lower left (instead of what is in that hand), the kite over it. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        InteractionHand left = player.getMainArm() == HumanoidArm.LEFT ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        float out = out(player, event.getPartialTick());
        if (event.getHand() != left || out <= 0) {
            return;
        }
        event.setCanceled(true);
        float e = ease(out), age = player.tickCount + event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        pose.pushPose();
        // Half an arm raised at the view's left: its shoulder out past that edge (and over OMORI's HEART and JUICE, in the
        // corner), the forearm and hand up in sight; coming up from under as it opens. (Where that edge is: how wide the
        // view is, a block in front, as the hands are drawn: always at HAND_FOV, whatever the player's FOV.)
        float edge = (float) Math.tan(Math.toRadians(HAND_FOV) / 2) * mc.getWindow().getWidth() / mc.getWindow().getHeight();
        pose.translate(-edge - 0.15F, -0.35F - 0.6F * (1 - e) + Mth.sin(age * 0.15F) * 0.012F, -1);
        pose.mulPose(Axis.ZP.rotationDegrees(-25));
        if (mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            PlayerModel<AbstractClientPlayer> model = renderer.getModel();
            ResourceLocation skin = player.getSkin().texture();
            arm(model.leftArm, pose, buffers.getBuffer(RenderType.entitySolid(skin)), light);
            if (player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE)) {
                arm(model.leftSleeve, pose, buffers.getBuffer(RenderType.entityTranslucent(skin)), light);
            }
        }
        // Its hand: the arm's end (here up), its middle; from it only the kite's string, up out of sight (the kite over it).
        pose.translate(1 / 16F, 10 / 16F, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(18));
        pose.scale(1.6F, 1.6F, 1.6F);
        drawKite(pose, buffers, light, age, out, true, STRING);
        pose.popPose();
        drawnInHand = net.minecraft.Util.getMillis();
    }

    /** One part of the arm drawn from the pose's origin, unturned (its hand's end up), as it was left after. */
    private static void arm(ModelPart part, PoseStack pose, VertexConsumer out, int light) {
        PartPose was = part.storePose();
        part.setPos(0, 0, 0);
        part.setRotation(0, 0, 0);
        part.render(pose, out, light, OverlayTexture.NO_OVERLAY);
        part.loadPose(was);
    }

    // ---------------------------------------------------------------- lying there

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.player == null || mc.level == null
                || mc.level.dimension() != Headspace.levelOf(Kite.MAP) || !Kite.there(mc.player) || !ForestSegments.open(mc.level, Kite.MAP)) {
            return;
        }
        BlockPos spot = Kite.spot();
        Vec3 camera = event.getCamera().getPosition();
        if (camera.distanceToSqr(Vec3.atCenterOf(spot)) > 96 * 96) {
            return;
        }
        float age = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // Afraid of something: trembling where it lies. Fallen flat on the ground: the kite over its block, its string
        // trailing off to the south, bigger here (to be seen from a way off).
        pose.translate(spot.getX() + 0.5 - camera.x + Mth.sin(age * 2.7F) * 0.012F, spot.getY() + 0.04 - camera.y,
                spot.getZ() + 0.5 - camera.z + Mth.cos(age * 3.3F) * 0.012F);
        pose.mulPose(Axis.YP.rotationDegrees(15));
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.scale(LYING, LYING, LYING);
        // (The kite's middle, half its rows over STRING down from the top, over the block's.)
        pose.translate(-WIDE / 2, -TALL * (1 - STRING / ROWS / 2), 0);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        int light = LevelRenderer.getLightColor(mc.level, spot);
        drawKite(pose, buffers, light, 0, 1, true);
        buffers.endBatch(RenderType.entityCutoutNoCull(TEXTURE));
        pose.popPose();
        drawnLying = net.minecraft.Util.getMillis();
    }
}
