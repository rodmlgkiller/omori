package com.omori.omorimod.client;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SomethingPosePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * An OMORI's body through SOMETHING's game, for all who see it (client/GazeMotion): down on the floor with its arms over
 * its eyes while it plays; broken out of that, and hauled off into the dark, when it loses; up again when it wins. The
 * dark that takes it (to the chase) covers it as the other fears' does (WorldFearClient). And for its own player: its
 * eyes come down, it sees its own arms come across them, and it can do nothing till it is up.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SomethingPoseClient {

    /** Never longer than this without word (ticks). */
    private static final int LONGEST = 150 * 20;

    private static final class Posed {
        final int pose, ticks;
        int age;
        /** Its body's way as it began: it does not turn with its player's eyes. */
        final float yaw;

        Posed(int pose, int ticks, float yaw) {
            this.pose = pose;
            this.ticks = ticks;
            this.yaw = yaw;
        }
    }

    private static final Map<Integer, Posed> POSED = new HashMap<>();
    private static final Set<Integer> MOVED = new HashSet<>();
    private static int ownArmsDrawn;

    private SomethingPoseClient() {
    }

    /** (The payload's handler: client/SomethingStalkerClient sets it.) */
    static void told(SomethingPosePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        Posed was = POSED.get(payload.entityId());
        if (payload.pose() == SomethingPosePayload.END || payload.pose() == SomethingPosePayload.UP && was == null) {
            POSED.remove(payload.entityId());
            return;
        }
        Entity entity = mc.level == null ? null : mc.level.getEntity(payload.entityId());
        float yaw = was != null ? was.yaw : entity instanceof LivingEntity living ? living.yBodyRot : 0;
        POSED.put(payload.entityId(), new Posed(payload.pose(), payload.ticks(), yaw));
        if (entity != null) {
            // (The rustle of it going down, coming up, being torn out of it.)
            float pitch = payload.pose() == SomethingPosePayload.BROKEN ? 0.6F : 0.75F;
            mc.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), entity.getSoundSource(), 1, pitch, false);
        }
    }

    // ---------------------------------------------------------------- what others ask

    /** Whether its body is this class's to pose. */
    static boolean acting(Entity entity) {
        Posed p = POSED.isEmpty() ? null : POSED.get(entity.getId());
        return p != null && p.pose != SomethingPosePayload.TAKEN;
    }

    /** Whether it has nothing in its hands (its knife put away). */
    static boolean emptyHanded(Entity entity) {
        return entity.level().isClientSide && acting(entity);
    }

    /** How covered in the dark that takes it (0 to 1). */
    public static float covered(Entity entity) {
        Posed p = POSED.isEmpty() ? null : POSED.get(entity.getId());
        if (p == null) {
            return 0;
        }
        float k = switch (p.pose) {
            case SomethingPosePayload.BROKEN -> (p.age - 14) / 26F;
            case SomethingPosePayload.TAKEN -> p.age / Math.max(1, p.ticks * 0.8F);
            default -> 0;
        };
        k = Mth.clamp(k, 0, 1);
        return k * (2 - k);
    }

    private static boolean own(Minecraft mc) {
        return mc.player != null && acting(mc.player);
    }

    // ---------------------------------------------------------------- the pose

    /** That one's pose now, into {@code v}; how much of it shows. */
    private static float sample(Posed p, float partial, float[] v) {
        float t = p.age + partial;
        switch (p.pose) {
            case SomethingPosePayload.COVERS -> {
                GazeMotion.covering(t, v);
                return FollowUpMotion.ease(t / 2);
            }
            case SomethingPosePayload.BROKEN -> {
                GazeMotion.broken(t, v);
                return 1;
            }
            case SomethingPosePayload.UP -> {
                // (Its eyes still covered till its game's picture is gone.)
                if (t < p.ticks) {
                    GazeMotion.covering(GazeMotion.COVERED + t, v);
                    return 1;
                }
                return GazeMotion.rising(t - p.ticks, v);
            }
            default -> {
                return 0;
            }
        }
    }

    /** HumanoidModelMixin, by way of client/DefeatClient.pose. */
    @Nullable
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        Posed p = POSED.get(entity.getId());
        if (p == null || ageInTicks == 0) {
            return null;
        }
        float[] v = new float[FollowUpMotion.CHANNELS];
        float w = sample(p, ageInTicks - entity.tickCount, v);
        if (w <= 0.001F) {
            return null;
        }
        // (Its head goes where the motion has it, wherever its player was looking.)
        model.head.xRot *= 1 - w;
        model.head.yRot *= 1 - w;
        return FollowUpClient.posed(model, v, w, w);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Posed p = POSED.isEmpty() ? null : POSED.get(entity.getId());
        if (p == null || !(entity instanceof Player)) {
            return;
        }
        float[] v = new float[FollowUpMotion.CHANNELS];
        float w = sample(p, event.getPartialTick(), v);
        if (w <= 0.001F) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        MOVED.add(entity.getId());
        float yaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(v[FollowUpMotion.ROOT_X] * w, v[FollowUpMotion.ROOT_Y] * w - FollowUpMotion.drop(v) * w, v[FollowUpMotion.ROOT_Z] * w);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (MOVED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (POSED.isEmpty()) {
            return;
        }
        if (mc.level == null) {
            POSED.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        for (var it = POSED.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Posed p = entry.getValue();
            p.age++;
            Entity entity = mc.level.getEntity(entry.getKey());
            if (p.age > LONGEST || p.pose == SomethingPosePayload.UP && p.age > p.ticks + GazeMotion.UP || entity != null && !entity.isAlive()
                    || entity == mc.player && SomethingChaseClient.active()) {
                it.remove();
                continue;
            }
            if (entity instanceof LivingEntity living && p.pose != SomethingPosePayload.TAKEN) {
                living.setYBodyRot(p.yaw);
                living.yBodyRotO = p.yaw;
                living.walkAnimation.setSpeed(0);
            }
            if (entity != null) {
                WorldFearClient.darkAbout(mc, entity);
            }
        }
        LocalPlayer me = mc.player;
        Posed mine = me == null ? null : POSED.get(me.getId());
        if (mine != null && mine.pose == SomethingPosePayload.COVERS && mine.age <= GazeMotion.COVERED) {
            // (Its head bows a little as it goes down.)
            me.setXRot(Mth.lerp(0.2F, me.getXRot(), 9));
        }
    }

    // ---------------------------------------------------------------- its own player

    /** Its eyes come down as it sits, back up as it gets up (as client/SitClient lowers them). */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!own(mc) || mc.getCameraEntity() != mc.player) {
            return;
        }
        Posed p = POSED.get(mc.player.getId());
        float t = p.age + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float down = switch (p.pose) {
            case SomethingPosePayload.COVERS -> GazeMotion.down(t);
            case SomethingPosePayload.UP -> 1 - FollowUpMotion.ease((t - p.ticks - 8) / (GazeMotion.UP - 9));
            default -> 1;
        };
        float eye = mc.player.getEyeHeight() - GazeMotion.EYES_DOWN * down;
        com.omori.omorimod.mixin.client.CameraAccessor camera = (com.omori.omorimod.mixin.client.CameraAccessor) mc.gameRenderer.getMainCamera();
        camera.omori$setEyeHeight(eye);
        camera.omori$setEyeHeightOld(eye);
    }

    /** Its own arms before its eyes, in place of the hands the game holds out. */
    /** Where an arm is, the left one the right one's mirror image. */
    private static void mirrored(PoseStack pose, Matrix4f at, boolean left) {
        pose.mulPose(left ? new Matrix4f().scaling(-1, 1, 1).mul(at).scale(-1, 1, 1) : at);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!own(mc)) {
            return;
        }
        event.setCanceled(true);
        Posed p = POSED.get(mc.player.getId());
        // (Not over what another camera sees.)
        if (event.getHand() != InteractionHand.MAIN_HAND || mc.getCameraEntity() != mc.player) {
            return;
        }
        float t = p.age + event.getPartialTick();
        float take, away = 0;
        if (p.pose == SomethingPosePayload.COVERS) {
            take = Math.min(t, GazeMotion.COVERED);
        } else if (p.pose == SomethingPosePayload.UP) {
            // (Down the way they came, faster.)
            take = GazeMotion.COVERED - Math.max(0, t - p.ticks) * 2.6F;
        } else {
            take = GazeMotion.COVERED;
            away = FollowUpMotion.ease(t / 6);
        }
        if (take <= 0) {
            return;
        }
        // (Never quite still, once there.)
        float held = FollowUpMotion.ease((t - GazeMotion.COVERED) / 6);
        PoseStack pose = event.getPoseStack();
        float[] v = new float[AngryOwnEyes.CHANNELS];
        MultiBufferSource buffers = event.getMultiBufferSource();
        // The left one behind, then the right one over it whole (they cross: else they would run into each other).
        for (int side = 0; side < 2; side++) {
            boolean left = side == 0;
            (left ? GazeMotion.OWN_LEFT : GazeMotion.OWN_RIGHT).sample(take, v);
            pose.pushPose();
            pose.translate((left ? -1 : 1) * 0.35F * away, -0.3F * away + held * 0.006F * Mth.sin(t * (left ? 1.9F : 1.7F)), 0);
            pose.pushPose();
            mirrored(pose, AngryOwnEyes.arm(v), left);
            if (left) {
                BentLimbs.ownLeftArm(pose, buffers, event.getPackedLight(), mc.player, v[AngryOwnEyes.ELBOW]);
            } else {
                BentLimbs.ownArm(pose, buffers, event.getPackedLight(), mc.player, v[AngryOwnEyes.ELBOW]);
            }
            BentLimbs.ownArmInk(pose, buffers, mc.player, v[AngryOwnEyes.ELBOW], left);
            pose.popPose();
            pose.pushPose();
            mirrored(pose, AngryOwnEyes.forearm(v), left);
            BentLimbs.ownWristInk(pose, buffers, mc.player, left);
            pose.popPose();
            pose.popPose();
            if (buffers instanceof MultiBufferSource.BufferSource batch) {
                batch.endBatch();
                if (left) {
                    RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
                }
            }
        }
        ownArmsDrawn++;
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (acting(event.getEntity())) {
            var input = event.getInput();
            input.forwardImpulse = input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (own(Minecraft.getInstance())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    /** No crosshair over its arms. */
    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.CROSSHAIR) && own(Minecraft.getInstance())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        POSED.clear();
        MOVED.clear();
    }

    // ---------------------------------------------------------------- for tests

    /** What that one does (a SomethingPosePayload constant; -1: nothing) and for how many ticks. */
    public static int[] posedForTests(Entity entity) {
        Posed p = POSED.get(entity.getId());
        return p == null ? new int[] {-1, 0} : new int[] {p.pose, p.age};
    }

    public static int ownArmsForTests() {
        return ownArmsDrawn;
    }
}
