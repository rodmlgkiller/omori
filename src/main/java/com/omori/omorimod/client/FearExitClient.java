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
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * An OMORI out of the black door over it, back from a fear it beat (fear/FearExit), as all see it (client/FearExitMotion):
 * the door is a portal. Nothing of it is there at first; then it comes out through the doorway, feet first and faster and
 * faster (what of it is still past the doorway not drawn: client/CutBuffers), falls on and breaks its fall on the ground.
 * For its own player: black inside the door, then the ground seen from it, its eyes dip as it lands, and it can do
 * nothing till it is up.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearExitClient {

    /** Never longer than this without touching anything (ticks). */
    private static final int LONGEST = 200;
    /** Coming out through the doorway (ticks), and how long its own eyes take to clear of the black there. */
    private static final int EMERGE = 12, CLEARS = 7;
    /** How far its eyes dip landing (blocks). */
    private static final float DIP = 0.75F;

    private static final class Out {
        final int hold;
        final float yaw;
        /** The doorway's height in the world. */
        final double door;
        int age;
        /** When it touched the ground (its age then), or -1 still on the way. */
        int landed = -1;

        Out(int hold, double door, float yaw) {
            this.hold = hold;
            this.door = door;
            this.yaw = yaw;
        }

        /** How far over where it is it is drawn: still past the doorway at first, down to nothing as it comes out. */
        float rise(Entity entity, float partial) {
            float s = Mth.clamp((age + partial - hold) / EMERGE, 0, 1);
            return landed >= 0 ? 0 : (float) Math.max(0, door + 0.1 - entity.getPosition(partial).y) * (1 - s * s);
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
        OUT.put(payload.entityId(), new Out(payload.hold(), payload.door(), entity instanceof LivingEntity living ? living.getYRot() : 0));
        if (entity != null && entity == mc.player) {
            entity.setXRot(60);
        }
    }

    static boolean acting(Entity entity) {
        return !OUT.isEmpty() && OUT.containsKey(entity.getId()) && entity.level().isClientSide;
    }

    /** Where that one's doorway is while it may still be partly past it (nothing drawn above there), or null. */
    @Nullable
    static Vec3 portal(Entity entity) {
        Out out = OUT.isEmpty() || !acting(entity) ? null : OUT.get(entity.getId());
        return out == null || out.landed >= 0 || out.age > out.hold + EMERGE + 2 ? null : new Vec3(entity.getX(), out.door, entity.getZ());
    }

    /** Whether most of it is still inside its door (no name over it, no shadow under it). */
    static boolean inside(Entity entity) {
        Out out = OUT.isEmpty() || !acting(entity) ? null : OUT.get(entity.getId());
        return out != null && out.landed < 0 && out.age < out.hold + EMERGE - 2;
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
        pose.translate(v[FollowUpMotion.ROOT_X] * w, v[FollowUpMotion.ROOT_Y] * w - FollowUpMotion.drop(v) * w + out.rise(entity, event.getPartialTick()),
                v[FollowUpMotion.ROOT_Z] * w);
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
            if (out.age == out.hold) {
                came(mc, entity, out);
            }
            if (entity == mc.player && out.age < out.hold + EMERGE - 1) {
                // (Where it is, while it comes through the doorway.)
                entity.setDeltaMovement(Vec3.ZERO);
            } else if (entity == mc.player && out.age == out.hold + EMERGE - 1) {
                // (Out: on down as fast as it came through.)
                entity.setDeltaMovement(0, -2 * Math.max(0, out.door + 0.1 - entity.getY()) / EMERGE, 0);
            }
            if (out.age > out.hold + EMERGE && out.landed < 0) {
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
            // Down at the ground out of the door, and as it falls and lands; ahead again as it gets up.
            float to = mine.landed >= 0 ? mine.age - mine.landed > 16 ? 0 : 42 : mine.age < mine.hold + EMERGE ? 60 : 40;
            me.setXRot(Mth.lerp(0.18F, me.getXRot(), to));
        }
    }

    /** Out through the doorway: heard, the black of it stirred. */
    private static void came(Minecraft mc, Entity entity, Out out) {
        mc.level.playLocalSound(entity.getX(), out.door, entity.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1, 0.5F, false);
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI * 2 / 16, r = 0.3 + 0.2 * mc.level.random.nextDouble();
            mc.level.addParticle(ParticleTypes.SMOKE, entity.getX() + Math.cos(a) * r, out.door - 0.08, entity.getZ() + Math.sin(a) * r,
                    Math.cos(a) * 0.015, -0.02, Math.sin(a) * 0.015);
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

    /** Its own eyes: kept under the doorway as it comes through it; dipping as it breaks its fall. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!own(mc) || mc.getCameraEntity() != mc.player) {
            return;
        }
        Out out = OUT.get(mc.player.getId());
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float eye;
        if (out.landed >= 0) {
            eye = mc.player.getEyeHeight() - DIP * FearExitMotion.dip(out.age - out.landed + partial);
        } else if (out.age < out.hold + EMERGE) {
            eye = (float) Math.min(mc.player.getEyeHeight() + out.rise(mc.player, partial), out.door - 0.3 - mc.player.getPosition(partial).y);
        } else {
            return;
        }
        com.omori.omorimod.mixin.client.CameraAccessor camera = (com.omori.omorimod.mixin.client.CameraAccessor) mc.gameRenderer.getMainCamera();
        camera.omori$setEyeHeight(eye);
        camera.omori$setEyeHeightOld(eye);
    }

    /** Inside the door all is black to its own eyes; it clears as it comes out (drawn by FearBlackout's layer). */
    static float black(float partial) {
        Minecraft mc = Minecraft.getInstance();
        Out out = own(mc) && mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson() ? OUT.get(mc.player.getId()) : null;
        return out == null || out.landed >= 0 ? 0 : 1 - Mth.clamp((out.age + partial - out.hold) / CLEARS, 0, 1);
    }

    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (inside(event.getEntity())) {
            event.setCanRender(TriState.FALSE);
        }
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

    /** What that one does: -1 nothing, 0 inside the door, 1 coming out of it and falling, 2 breaking its fall. */
    public static int outForTests(Entity entity) {
        Out out = OUT.get(entity.getId());
        return out == null ? -1 : out.landed >= 0 ? 2 : out.age < out.hold ? 0 : 1;
    }

    public static int landingsForTests() {
        return landings;
    }
}
