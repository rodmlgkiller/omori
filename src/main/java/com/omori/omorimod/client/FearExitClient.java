package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.FearExitPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * An OMORI out of the black door over it, back from a fear it beat (fear/FearExit), as all see it (client/FearExitMotion):
 * held in the doorway, falling, breaking its fall on the ground. For its own player: it looks up into the door and down
 * as it falls, its eyes dip as it lands, and it can do nothing till it is up.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearExitClient {

    /** Never longer than this without touching anything (ticks). */
    private static final int LONGEST = 200;
    /** How far its eyes dip landing (blocks). */
    private static final float DIP = 0.75F;

    private static final class Out {
        final int hold;
        final float yaw;
        int age;
        /** When it touched the ground (its age then), or -1 still on the way. */
        int landed = -1;

        Out(int hold, float yaw) {
            this.hold = hold;
            this.yaw = yaw;
        }
    }

    private static final Map<Integer, Out> OUT = new HashMap<>();
    private static final Set<Integer> MOVED = new HashSet<>();
    private static int landings;

    private FearExitClient() {
    }

    /** (The payload's handler: client/SomethingStalkerClient sets it.) */
    static void told(FearExitPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level == null ? null : mc.level.getEntity(payload.entityId());
        OUT.put(payload.entityId(), new Out(payload.hold(), entity instanceof LivingEntity living ? living.getYRot() : 0));
    }

    static boolean acting(Entity entity) {
        return !OUT.isEmpty() && OUT.containsKey(entity.getId()) && entity.level().isClientSide;
    }

    private static boolean own(Minecraft mc) {
        return mc.player != null && acting(mc.player);
    }

    /** That one's pose now, into {@code v}; how much of it shows. */
    private static float sample(Out out, float partial, float[] v) {
        float t = out.age + partial;
        if (out.landed >= 0) {
            return FearExitMotion.landing(t - out.landed, v);
        }
        if (t < out.hold) {
            FearExitMotion.held(t, v);
        } else {
            FearExitMotion.falling(t - out.hold, v);
        }
        return 1;
    }

    /** HumanoidModelMixin, by way of client/DefeatClient.pose. */
    @Nullable
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        Out out = OUT.get(entity.getId());
        if (out == null || ageInTicks == 0) {
            return null;
        }
        float[] v = new float[FollowUpMotion.CHANNELS];
        float w = sample(out, ageInTicks - entity.tickCount, v);
        if (w <= 0.001F) {
            return null;
        }
        model.head.xRot *= 1 - w;
        model.head.yRot *= 1 - w;
        return FollowUpClient.posed(model, v, w, w);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Out out = OUT.isEmpty() ? null : OUT.get(entity.getId());
        if (out == null || !(entity instanceof Player)) {
            return;
        }
        float[] v = new float[FollowUpMotion.CHANNELS];
        float w = sample(out, event.getPartialTick(), v);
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

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (OUT.isEmpty()) {
            return;
        }
        if (mc.level == null) {
            OUT.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        for (var it = OUT.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Out out = entry.getValue();
            out.age++;
            Entity entity = mc.level.getEntity(entry.getKey());
            if (out.age > LONGEST || entity != null && !entity.isAlive()
                    || out.landed >= 0 && out.age - out.landed >= FearExitMotion.LAND) {
                it.remove();
                continue;
            }
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }
            living.setYBodyRot(out.yaw);
            living.yBodyRotO = out.yaw;
            living.walkAnimation.setSpeed(0);
            if (entity == mc.player && out.age <= out.hold) {
                // (Held in the doorway.)
                entity.setDeltaMovement(Vec3.ZERO);
            }
            if (out.age > out.hold + 2 && out.landed < 0) {
                if (entity.isInWater()) {
                    // (Splashed down: it swims.)
                    it.remove();
                } else if (entity.onGround()) {
                    out.landed = out.age;
                    landed(mc, entity);
                }
            }
        }
        LocalPlayer me = mc.player;
        Out mine = me == null ? null : OUT.get(me.getId());
        if (mine != null) {
            // Up into the door at first; down to the ground as it falls and lands; ahead again as it gets up.
            float to = mine.landed >= 0 ? mine.age - mine.landed > 16 ? 0 : 42 : mine.age < mine.hold - 8 ? -40 : 35;
            me.setXRot(Mth.lerp(0.18F, me.getXRot(), to));
        }
    }

    /** It touched the ground: heard, and a little of the ground thrown up. */
    private static void landed(Minecraft mc, Entity entity) {
        landings++;
        mc.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_SMALL_FALL, SoundSource.PLAYERS, 1, 0.8F, false);
        mc.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1, 0.7F, false);
        BlockState ground = mc.level.getBlockState(entity.getOnPos());
        if (ground.isAir()) {
            return;
        }
        for (int i = 0; i < 22; i++) {
            double a = i * Math.PI * 2 / 22, r = 0.35 + 0.25 * mc.level.random.nextDouble();
            mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), entity.getX() + Math.cos(a) * r, entity.getY() + 0.08,
                    entity.getZ() + Math.sin(a) * r, Math.cos(a) * 1.5, 1, Math.sin(a) * 1.5);
        }
    }

    /** Its eyes dip as it breaks its fall. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!own(mc) || mc.getCameraEntity() != mc.player) {
            return;
        }
        Out out = OUT.get(mc.player.getId());
        if (out.landed < 0) {
            return;
        }
        float t = out.age - out.landed + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float eye = mc.player.getEyeHeight() - DIP * FearExitMotion.dip(t);
        com.omori.omorimod.mixin.client.CameraAccessor camera = (com.omori.omorimod.mixin.client.CameraAccessor) mc.gameRenderer.getMainCamera();
        camera.omori$setEyeHeight(eye);
        camera.omori$setEyeHeightOld(eye);
    }

    /** Its hands are not held out while it falls. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (own(Minecraft.getInstance())) {
            event.setCanceled(true);
        }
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

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        OUT.clear();
        MOVED.clear();
    }

    // ---------------------------------------------------------------- for tests

    /** What that one does: -1 nothing, 0 held in the doorway, 1 falling, 2 breaking its fall. */
    public static int outForTests(Entity entity) {
        Out out = OUT.get(entity.getId());
        return out == null ? -1 : out.landed >= 0 ? 2 : out.age < out.hold ? 0 : 1;
    }

    public static int landingsForTests() {
        return landings;
    }
}
