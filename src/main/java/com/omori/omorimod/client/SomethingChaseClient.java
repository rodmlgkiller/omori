package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ChasePayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stalker.ChaseLayout;
import com.omori.omorimod.stalker.SomethingChase;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * SOMETHING's chase as its OMORI lives it (stalker/SomethingChase): it turns back to the portrait, SOMETHING takes shape,
 * RUN!; any way it moves it runs, wildly; SOMETHING at its back with the dark and its tendrils and eyes, black hands on
 * the floor, the music racing; at the end a black door; caught, SOMETHING in its face, and black.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SomethingChaseClient {

    public static final ResourceLocation LAYER = OmoriSprites.rl("something_chase"), TOP_LAYER = OmoriSprites.rl("something_screamer");
    public static final Music MUSIC = new Music(ModSounds.SOMETHING_CHASE_MUSIC, 0, 0, true);
    private static final ResourceLocation PORTRAIT = OmoriSprites.rl("textures/chase/portrait.png"),
            STAND = OmoriSprites.rl("textures/chase/stand.png"), CORD = OmoriSprites.rl("textures/chase/cord.png"),
            TENDRILS = OmoriSprites.rl("textures/chase/tendrils.png"), WALL_EYES = OmoriSprites.rl("textures/chase/wall_eyes.png"),
            EYES = OmoriSprites.rl("textures/chase/eyes.png"), BORDER = OmoriSprites.rl("textures/chase/border_eyes.png"),
            FACE = OmoriSprites.rl("textures/chase/face.png"), ARM = OmoriSprites.rl("textures/chase/arm.png"),
            HALO = OmoriSprites.rl("textures/chase/halo.png"), MIST = OmoriSprites.rl("textures/chase/mist.png"),
            WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png"),
            DARK = OmoriSprites.rl("textures/block/chase_dark.png");
    private static final int ARM_W = 96, ARM_H = 345, FACE_W = 472, FACE_H = 1490, FACE_EYE_X = 235, FACE_EYE_Y = 370;
    private static final float SOMETHING_TALL = 4.6F;

    private static boolean active;
    /** Ticks since it began; when it was caught or escaped (-1: not), which. */
    private static int t, endsAt = -1, outcome;
    private static int originX, endZ;
    private static double something, somethingWas;
    private static float speed;
    private static int[] obstacles = new int[0];
    private static int stumbled = -100;
    /** How far into its stride (radians), and how fast it goes now (blocks a tick). */
    private static float stride, strideWas, going;
    private static float fov = 1;
    /** Black over the screen after it (ticks left of it). */
    private static int after;
    /** The end door opening, since (ticks; -1: not). */
    private static int doorSince = -1;
    /** Ticks in which a loading screen is its own: black, as it goes there and comes back. */
    private static int loading;
    private static int blacked;
    /** How far it has been heard from the corridor. */
    private static int heardAt;
    @Nullable
    private static SomethingArt.Loop heart, hum;

    private SomethingChaseClient() {
    }

    /** (Sets the payload's handler.) */
    public static void init0() {
        ChasePayload.clientHandler = SomethingChaseClient::told;
    }

    private static void told(ChasePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        switch (payload.phase()) {
            case ChasePayload.BEGIN -> {
                active = true;
                t = 0;
                endsAt = -1;
                outcome = 0;
                originX = payload.originX();
                endZ = 0;
                something = somethingWas = payload.something();
                speed = 0;
                obstacles = payload.obstacles();
                stumbled = -100;
                stride = strideWas = going = 0;
                after = 0;
                doorSince = -1;
                heardAt = 40;
                loading = 60;
                mc.getMusicManager().stopPlaying();
            }
            case ChasePayload.RUN -> {
                if (active) {
                    something = payload.something();
                    speed = payload.speed();
                    if (payload.endZ() > 0 && endZ == 0) {
                        endZ = payload.endZ();
                    }
                }
            }
            case ChasePayload.STUMBLE -> {
                stumbled = t;
                play("something.se.ba_grab", 1, 1);
                CameraShake.shake(700, 70, 2.6F, true);
            }
            case ChasePayload.CAUGHT, ChasePayload.ESCAPED -> {
                outcome = payload.phase();
                endsAt = t;
                loading = 120;
                speed = 0;
                mc.getMusicManager().stopPlaying(MUSIC);
                if (outcome == ChasePayload.CAUGHT) {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.WHITE_SPACE_CHASE_CUT.get(), 1, 1));
                }
            }
            default -> {
                if (active && outcome == ChasePayload.CAUGHT) {
                    after = 24;
                }
                end();
            }
        }
    }

    private static void end() {
        if (active) {
            Minecraft.getInstance().getMusicManager().stopPlaying(MUSIC);
        }
        active = false;
        endsAt = -1;
        outcome = 0;
        obstacles = new int[0];
        endZ = 0;
    }

    private static void play(String sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SomethingArt.event(sound), pitch, volume));
    }

    // ---------------------------------------------------------------- for tests

    public static boolean active() {
        return active;
    }

    public static int ticks() {
        return t;
    }

    public static boolean screaming() {
        return active && outcome == ChasePayload.CAUGHT;
    }

    public static double something() {
        return something;
    }

    public static int endZ() {
        return endZ;
    }

    private static boolean inCorridor() {
        Minecraft mc = Minecraft.getInstance();
        return active && mc.level != null && mc.player != null && SomethingChase.isIn(mc.level);
    }

    /** Running for it now (not the intro, nor how it ends). */
    private static boolean running() {
        return inCorridor() && t >= ChaseLayout.RUNS && outcome == 0;
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        if (after > 0) {
            after--;
        }
        if (loading > 0) {
            loading--;
        }
        if (!active) {
            return;
        }
        if (mc.level == null || mc.player == null || t > 20 && !SomethingChase.isIn(mc.level)) {
            end();
            return;
        }
        t++;
        LocalPlayer me = mc.player;
        somethingWas = something;
        something += speed;
        strideWas = stride;
        going = (float) Math.hypot(me.getX() - me.xo, me.getZ() - me.zo);
        stride += Math.min(going, 0.5F) * 1.7F;
        if (t == ChaseLayout.FORMS) {
            play("abyss.se_evil9", 1, 1);
            CameraShake.shake(1300, 90, 1.2F, true);
        }
        if (t == ChaseLayout.SAYS_RUN) {
            play("something.se.ba_something_engulf", 1, 1);
            CameraShake.shake(600, 60, 2, true);
        }
        if (outcome == ChasePayload.CAUGHT && t - endsAt == 4) {
            play("something.se.ba_something_bite", 0.7F, 1);
        }
        if (running()) {
            double gap = me.getZ() - something;
            // What it passes by is heard (map 213's black letters).
            if (me.getZ() > heardAt) {
                heardAt = (int) me.getZ() + 44;
                play("something.se.ba_attack_something_omori", 0.9F + mc.level.random.nextFloat() * 0.2F, 0.55F);
            }
            if (gap < 10 && t % 11 == 0) {
                CameraShake.shake(450, 80, (float) (0.25 + (10 - gap) * 0.13), true);
            }
            if (heart == null || heart.isStopped()) {
                heart = new SomethingArt.Loop(ModSounds.LOW_HEALTH_HEARTBEAT.get(),
                        () -> running() ? Mth.clamp(1.1F - (float) (Minecraft.getInstance().player.getZ() - something) / 20, 0.25F, 1) : 0,
                        () -> 1.25F);
                mc.getSoundManager().play(heart);
            }
            if (hum == null || hum.isStopped()) {
                hum = new SomethingArt.Loop(SomethingArt.event("something.amb_kettle"),
                        () -> running() ? Mth.clamp(1 - (float) (Minecraft.getInstance().player.getZ() - something) / 24, 0.1F, 0.8F) : 0,
                        () -> 1F);
                mc.getSoundManager().play(hum);
            }
            if (endZ > 0 && doorSince < 0 && me.getZ() > endZ - 18) {
                doorSince = t;
                play("something.se.ba_stat_up2", 0.6F, 0.7F);
            }
        }
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (loading > 0 && event.getScreen() instanceof ReceivingLevelScreen) {
            GuiGraphics graphics = event.getGuiGraphics();
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 400);
            graphics.fill(0, 0, event.getScreen().width, event.getScreen().height, 0xFF000000);
            graphics.pose().popPose();
            blacked++;
        }
    }

    /** It is being taken there (SomethingStalkerClient): the loading screen on the way is black from the first. */
    static void coming() {
        loading = 120;
    }

    /** For tests: frames of a loading screen drawn black. */
    public static int blackedForTests() {
        return blacked;
    }

    // ---------------------------------------------------------------- moved: any way it moves, it runs

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!active || mc.player == null || event.getEntity() != mc.player) {
            return;
        }
        var input = event.getInput();
        LocalPlayer me = mc.player;
        float forward = (input.up ? 1 : 0) - (input.down ? 1 : 0), left = (input.left ? 1 : 0) - (input.right ? 1 : 0);
        input.forwardImpulse = input.leftImpulse = 0;
        input.shiftKeyDown = false;
        me.getAbilities().flying = false;
        me.setSprinting(false);
        Vec3 motion = me.getDeltaMovement();
        if (!running()) {
            input.jumping = false;
            input.up = input.down = input.left = input.right = false;
            me.setDeltaMovement(0, Math.min(0, motion.y), 0);
            return;
        }
        double x = 0, z = 0;
        if (forward != 0 || left != 0) {
            float yaw = me.getYRot() * Mth.DEG_TO_RAD;
            x = -Mth.sin(yaw) * forward + Mth.cos(yaw) * left;
            z = Mth.cos(yaw) * forward + Mth.sin(yaw) * left;
            double long_ = Math.hypot(x, z), run = ChaseLayout.RUN * (t - stumbled < ChaseLayout.STUMBLE_TICKS ? ChaseLayout.STUMBLING : 1);
            x *= run / long_;
            z *= run / long_;
        }
        me.setDeltaMovement(x, motion.y, z);
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (inCorridor()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- its eyes

    /** In the intro it turns back to the portrait, sees SOMETHING take shape, and turns to run. */
    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!inCorridor() || t >= ChaseLayout.TURNS_ON + ChaseLayout.TURN_TICKS) {
            return;
        }
        float now = t + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float back = smooth((now - ChaseLayout.TURNS_BACK) / ChaseLayout.TURN_TICKS),
                on = smooth((now - ChaseLayout.TURNS_ON) / ChaseLayout.TURN_TICKS);
        float yaw = 180 * back + 180 * on, pitch = -13 * back * (1 - on);
        mc.player.setYRot(yaw);
        mc.player.yRotO = yaw;
        mc.player.yHeadRot = mc.player.yHeadRotO = yaw;
        mc.player.yBodyRot = mc.player.yBodyRotO = yaw;
        mc.player.setXRot(pitch);
        mc.player.xRotO = pitch;
    }

    private static float smooth(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        float to = running() && going > 0.1F ? (t - stumbled < ChaseLayout.STUMBLE_TICKS ? 0.93F : 1.17F) : 1;
        fov += (to - fov) * 0.04F;
        if (Math.abs(fov - 1) > 0.002F) {
            event.setFOV(event.getFOV() * fov);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFog(ViewportEvent.RenderFog event) {
        if (inCorridor()) {
            event.setNearPlaneDistance(10);
            event.setFarPlaneDistance(endZ > 0 ? 70 : 46);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSelectMusic(SelectMusicEvent event) {
        if (inCorridor()) {
            // (Nothing till RUN!; nothing once over.)
            event.setMusic(t >= ChaseLayout.SAYS_RUN && outcome == 0 ? MUSIC : null);
        }
    }

    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(SomethingChase.LEVEL.location(), new DimensionSpecialEffects(Float.NaN, false, DimensionSpecialEffects.SkyType.NONE,
                false, false) {
            @Override
            public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
                return Vec3.ZERO;
            }

            @Override
            public boolean isFoggyAt(int x, int z) {
                return false;
            }
        });
    }

    // ---------------------------------------------------------------- its run

    /** Whether {@code entity} is this client's OMORI running for it. */
    static boolean running(Entity entity) {
        return entity == Minecraft.getInstance().player && running() && going > 0.05F;
    }

    /**
     * Running for its life: leant right forward, long strides with the knees right up behind, its arms flung out behind it,
     * flailing. Drawn bending (BentLimbs): right knee, left knee, right elbow, left elbow, arms drawn.
     */
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        float partial = ageInTicks - entity.tickCount, phase = Mth.lerp(partial, strideWas, stride);
        float s = Mth.sin(phase), c = Mth.cos(phase);
        model.body.xRot = 0.46F;
        model.body.y = 1.8F;
        model.head.y = 2.1F;
        model.head.zRot = 0.06F * s;
        model.rightArm.y = model.leftArm.y = 3.6F;
        model.rightLeg.z = model.leftLeg.z = 3.0F;
        model.rightLeg.y = model.leftLeg.y = 11.6F;
        model.rightLeg.xRot = -0.3F + 1.15F * s;
        model.leftLeg.xRot = -0.3F - 1.15F * s;
        model.rightArm.xRot = 0.95F - 0.6F * s;
        model.leftArm.xRot = 0.95F + 0.6F * s;
        model.rightArm.yRot = model.leftArm.yRot = 0;
        model.rightArm.zRot = 0.34F + 0.16F * Mth.sin(phase * 2);
        model.leftArm.zRot = -0.34F + 0.16F * Mth.sin(phase * 2 + 1.3F);
        model.hat.copyFrom(model.head);
        model.rightLeg.visible = model.leftLeg.visible = model.rightArm.visible = model.leftArm.visible = false;
        if (model instanceof PlayerModel<?> player) {
            player.rightPants.visible = player.leftPants.visible = player.rightSleeve.visible = player.leftSleeve.visible = false;
            player.jacket.copyFrom(player.body);
        }
        return new float[]{0.3F + 1.6F * Math.max(0, -c), 0.3F + 1.6F * Math.max(0, c),
                -0.35F - 0.5F * Math.max(0, s), -0.35F - 0.5F * Math.max(0, -s), 1};
    }

    /** Before its own eyes: its two arms pumping wildly; stumbling, thrown out before it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        if (!inCorridor() || outcome != 0) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || t < ChaseLayout.RUNS) {
            return;
        }
        LocalPlayer me = Minecraft.getInstance().player;
        float phase = Mth.lerp(event.getPartialTick(), strideWas, stride), much = Mth.clamp(going / 0.3F, 0, 1);
        boolean stumbling = t - stumbled < ChaseLayout.STUMBLE_TICKS;
        PoseStack pose = event.getPoseStack();
        for (int side = 1; side >= -1; side -= 2) {
            float s = Mth.sin(phase) * side * much;
            float[] v = new float[AngryOwnEyes.CHANNELS];
            // (Its fist: out to its side, pumping up and ahead, down and back; stumbling, thrown out before it.)
            v[AngryOwnEyes.RIGHT] = stumbling ? 0.34F : 0.56F - 0.08F * s;
            v[AngryOwnEyes.UP] = stumbling ? -0.24F : -0.55F + 0.2F * s + 0.03F * Mth.abs(Mth.cos(phase)) * much;
            v[AngryOwnEyes.AHEAD] = stumbling ? 0.95F : 0.8F + 0.14F * s;
            v[AngryOwnEyes.YAW] = (float) Math.toRadians(stumbling ? -4 : -18);
            v[AngryOwnEyes.PITCH] = (float) Math.toRadians(stumbling ? 8 : 38 + 24 * s);
            v[AngryOwnEyes.ELBOW] = stumbling ? 0.2F : 1.0F + 0.45F * s;
            Matrix4f at = AngryOwnEyes.arm(v);
            pose.pushPose();
            if (side > 0) {
                pose.mulPose(at);
                BentLimbs.ownArm(pose, event.getMultiBufferSource(), event.getPackedLight(), me, v[AngryOwnEyes.ELBOW]);
            } else {
                pose.mulPose(new Matrix4f().scaling(-1, 1, 1).mul(at).scale(-1, 1, 1));
                BentLimbs.ownLeftArm(pose, event.getMultiBufferSource(), event.getPackedLight(), me, v[AngryOwnEyes.ELBOW]);
            }
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- the corridor's things, and SOMETHING

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || !inCorridor()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long now = Util.getMillis();
        double middle = ChaseLayout.middle(originX), floor = ChaseLayout.FLOOR, top = floor + ChaseLayout.HEIGHT;
        double s = Mth.lerp(partial, somethingWas, something);

        // The portrait and the music stand under it, at the corridor's start.
        flat(pose, buffers, camera, PORTRAIT, new Vec3(middle, floor + 1.4, 0.03), 0, -1.8F, 0, 1.8F, 3.42F, 0, 0, 1, 1);
        flat(pose, buffers, camera, STAND, new Vec3(middle, floor, 0.75), 0, -1, 0, 1, 2, 0, 0, 1, 1);
        // OMORI's hanging cords: over the portrait, and here and there down the corridor, swaying.
        bulb(pose, buffers, camera, new Vec3(middle, top, 0.6), Math.round((float) (ChaseLayout.HEIGHT - 4.75) * 16), 0);
        for (int z = 22; z < ChaseLayout.LENGTH; z += 26) {
            if (Math.abs(z - camera.z) < 60) {
                double x = middle + ((z / 26) % 3 - 1) * 1.7;
                float sway = 4 * Mth.sin(now / 700F + z);
                bulb(pose, buffers, camera, new Vec3(x, top, z + 0.5), 48, sway);
            }
        }
        buffers.endBatch(RenderType.entityTranslucent(PORTRAIT));
        holes(pose, buffers, camera, now);
        hands(pose, buffers, camera, now);
        if (endZ > 0) {
            pose.pushPose();
            pose.translate(middle - camera.x, floor - camera.y, endZ - 0.04 - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(1.7F, 1.7F, 1.7F);
            float open = doorSince < 0 ? 0 : WhiteSpaceObjectRenderer.doorAngle(true, t - doorSince + partial);
            WhiteSpaceObjectRenderer.drawWhiteDoor(pose, buffers, open, 1, true);
            pose.popPose();
        }
        buffers.endBatch();
        if (t >= ChaseLayout.FORMS) {
            something(pose, buffers, camera, s, partial, now);
        }
    }

    /**
     * A flat picture in the world at {@code at}, facing +z turned {@code yaw}: from ({@code x0}, {@code y0}) to
     * ({@code x1}, {@code y1}) round there.
     */
    /**
     * The lower {@code long_} pixels of OMORI's hanging cord and its bulb, hung from {@code top}: cut out with its
     * thickness, swaying ({@code sway} degrees), turned to whoever looks.
     */
    private static void bulb(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 top, int long_, float sway) {
        pose.pushPose();
        pose.translate(top.x - camera.x, top.y - camera.y, top.z - camera.z);
        pose.mulPose(Axis.ZP.rotationDegrees(sway));
        pose.translate(0, -long_ / 16F, 0);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(camera.x - top.x, camera.z - top.z)));
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        CutOutSprites.draw(buffers.getBuffer(RenderType.entityCutoutNoCull(CORD)), pose, CORD, 32, 128, 0, 128 - long_, 32, long_, 2, -1);
        pose.popPose();
    }

    private static void flat(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, ResourceLocation texture, Vec3 at, float yaw,
                             float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        RenderType type = RenderType.entityTranslucent(texture);
        SomethingArt.quad(buffers.getBuffer(type), pose, x0, y0, x1, y1, u0, v0, u1, v1, -1);
        buffers.endBatch(type);
        pose.popPose();
    }

    /** The torn, pale edges of its holes: black on black, they were not seen until underfoot. */
    private static void holes(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, long now) {
        RenderType type = RenderType.entityTranslucent(WHITE);
        for (int i = 0; i + 2 < obstacles.length; i += 3) {
            int z = obstacles[i + 1];
            if (obstacles[i] != ChaseLayout.PIT || Math.abs(z - camera.z) > 56 || endZ > 0 && z + 2 >= endZ - 12) {
                continue;
            }
            VertexConsumer out = buffers.getBuffer(type);
            for (int part = 0; part < ChaseLayout.WIDTH * 4; part++) {
                for (int edge = 0; edge < 2; edge++) {
                    // (Ragged: each quarter of a block its own depth.)
                    float deep = 0.0625F * (3 + Math.floorMod((part * 31 + z * 7 + edge * 13) * 2654435761L >>> 8, 5));
                    pose.pushPose();
                    pose.translate(originX + part * 0.25 - camera.x, ChaseLayout.FLOOR + 0.008 - camera.y,
                            (edge == 0 ? z - deep : z + 2) - camera.z);
                    pose.mulPose(Axis.XP.rotationDegrees(90));
                    SomethingArt.quad(out, pose, 0, 0, 0.25F, deep, 0, 0, 1, 1, 0xFFEDEDED);
                    pose.popPose();
                }
            }
        }
        buffers.endBatch(type);
        // (And a pale breath out of each, seen from far.)
        RenderType breath = RenderType.entityTranslucent(MIST);
        for (int i = 0; i + 2 < obstacles.length; i += 3) {
            int z = obstacles[i + 1];
            if (obstacles[i] != ChaseLayout.PIT || Math.abs(z - camera.z) > 56 || endZ > 0 && z + 2 >= endZ - 12) {
                continue;
            }
            for (int edge = 0; edge < 2; edge++) {
                float high = 0.7F + 0.12F * Mth.sin(now / 230F + z + edge * 2);
                pose.pushPose();
                pose.translate(originX - camera.x, ChaseLayout.FLOOR - camera.y, z + edge * 2 - camera.z);
                SomethingArt.quad(buffers.getBuffer(breath), pose, 0, -0.9F, ChaseLayout.WIDTH, high, 0, 0, 1, 1, 0x80FFFFFF);
                pose.popPose();
            }
        }
        buffers.endBatch(breath);
    }

    /** The black hands that reach up out of the floor in two of its lanes, over their dark. */
    private static void hands(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, long now) {
        for (int i = 0; i + 2 < obstacles.length; i += 3) {
            int kind = obstacles[i], z = obstacles[i + 1], free = obstacles[i + 2];
            if (kind != ChaseLayout.HANDS || Math.abs(z - camera.z) > 56 || endZ > 0 && z + 2 >= endZ - 12) {
                continue;
            }
            for (int lane = 0; lane < ChaseLayout.LANES; lane++) {
                if (lane == free) {
                    continue;
                }
                double left = originX + lane * ChaseLayout.LANE;
                RenderType shade = RenderType.entityTranslucent(DARK);
                pose.pushPose();
                pose.translate(left - camera.x, ChaseLayout.FLOOR + 0.012 - camera.y, z - 0.1 - camera.z);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                SomethingArt.quad(buffers.getBuffer(shade), pose, 0.05F, 0, 1.95F, ChaseLayout.HANDS_DEEP + 0.2F, 0, 0, 1, 1, 0xD0FFFFFF);
                pose.popPose();
                buffers.endBatch(shade);
                VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(ARM));
                for (int hand = 0; hand < 4; hand++) {
                    double x = left + 0.5 + (hand % 2) * 0.95 + (hand / 2) * 0.1, at = z + 0.4 + (hand / 2) * 1.15;
                    float seed = z * 3.1F + lane * 1.7F + hand * 2.3F;
                    float tall = 1.75F + 0.4F * Mth.sin(now / 260F + seed), half = tall * ARM_W / ARM_H / 2 * 1.5F;
                    pose.pushPose();
                    SomethingArt.facing(pose, camera, new Vec3(x, ChaseLayout.FLOOR - 0.1, at));
                    pose.mulPose(Axis.ZP.rotationDegrees(14 * Mth.sin(now / 340F + seed * 2)));
                    boolean mirrored = hand % 2 == 1;
                    SomethingArt.quad(out, pose, -half, 0, half, tall, mirrored ? 1 : 0, 0, mirrored ? 0 : 1, 1, -1);
                    pose.popPose();
                }
                buffers.endBatch(RenderType.entityTranslucent(ARM));
            }
        }
    }

    /** SOMETHING: taking shape where the portrait was looked at, then after OMORI with the dark behind it. */
    private static void something(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, double s, float partial, long now) {
        double middle = ChaseLayout.middle(originX), floor = ChaseLayout.FLOOR;
        float since = t + partial - ChaseLayout.FORMS;
        boolean forming = t < ChaseLayout.FORMED, runs = t >= ChaseLayout.RUNS;
        // (Behind it, in third person: it does not stand in the way.)
        boolean behind = camera.z < s + 0.2;
        if (runs && !behind) {
            // The corridor behind it eaten by the dark: thicker and thicker into it.
            RenderType thin = RenderType.entityTranslucent(DARK);
            for (int i = 0; i < 3; i++) {
                flat(pose, buffers, camera, DARK, new Vec3(middle, floor, s - 1.4 + i * 0.45), 0, -3, -0.02F, 3,
                        ChaseLayout.HEIGHT + 0.02F, 0, 0, 1, 1);
            }
            buffers.endBatch(thin);
            // And eyes opening on the walls about it.
            RenderType eyes = RenderType.entityTranslucent(WALL_EYES);
            for (int part = 0; part < 3; part++) {
                int alpha = (int) (255 * (0.95F - part * 0.3F) * (0.8F + 0.2F * Mth.sin(now / 170F + part * 2)));
                double from = s - 0.5 + part * 3;
                for (int wall = 0; wall < 2; wall++) {
                    pose.pushPose();
                    pose.translate(originX + (wall == 0 ? 0.02 : ChaseLayout.WIDTH - 0.02) - camera.x, floor - camera.y, from - camera.z);
                    pose.mulPose(Axis.YP.rotationDegrees(90));
                    float u = (part * 2 + wall) % 4 * 0.25F;
                    SomethingArt.quad(buffers.getBuffer(eyes), pose, -3, 0, 0, ChaseLayout.HEIGHT, u, 0, u + 0.3F, 1, alpha << 24 | 0xFFFFFF);
                    pose.popPose();
                }
            }
            buffers.endBatch(eyes);
        }
        if (!behind) {
            // A pale light at its back, coming as it takes shape: what its black is seen against.
            float lit = Mth.clamp(since / (ChaseLayout.FORMED - ChaseLayout.FORMS), 0, 1);
            int alpha = (int) (255 * lit * (0.44F + 0.05F * Mth.sin(now / 90F) + 0.03F * Mth.sin(now / 37F)));
            RenderType light = RenderType.entityTranslucent(HALO);
            pose.pushPose();
            pose.translate(middle - camera.x, floor - camera.y, s - 0.4 - camera.z);
            SomethingArt.quad(buffers.getBuffer(light), pose, -3, 0, 3, ChaseLayout.HEIGHT, 0, 0, 1, 1, alpha << 24 | 0xD8D8D8);
            pose.popPose();
            buffers.endBatch(light);
        }
        if (runs && !behind) {
            // Its tendrils reaching along the walls with it (over the light).
            for (int layer = 0; layer < 2; layer++) {
                int frame = (int) ((now / 95 + layer) % 3);
                flat(pose, buffers, camera, TENDRILS, new Vec3(middle, floor, s + 0.25 + layer * 0.9), 0, -3, 0, 3, ChaseLayout.HEIGHT,
                        frame / 5F, 0, (frame + 1) / 5F, 0.5F);
            }
        }
        int column, row;
        if (forming) {
            int i = Mth.clamp((int) (since * SomethingArt.FORMING.length / (ChaseLayout.FORMED - ChaseLayout.FORMS)), 0, SomethingArt.FORMING.length - 1);
            column = SomethingArt.FORMING[i][0];
            row = SomethingArt.FORMING[i][1];
        } else {
            column = runs ? SomethingArt.walking(now) : 1;
            row = 0;
        }
        RenderType type = RenderType.entityTranslucent(SomethingArt.SHEET);
        pose.pushPose();
        double bob = runs ? 0.14 * Math.abs(Math.sin(now / 130.0)) : 0.04 * Math.sin(now / 400.0);
        SomethingArt.facing(pose, camera, new Vec3(middle + (runs ? 0.25 * Math.sin(now / 310.0) : 0), floor + 0.05 + bob, s));
        SomethingArt.figure(buffers.getBuffer(type), pose, column, row, SOMETHING_TALL, behind && runs ? 0.45F : 1);
        buffers.endBatch(type);
        pose.popPose();
    }

    // ---------------------------------------------------------------- on the screen

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER, SomethingChaseClient::render);
        event.registerAboveAll(TOP_LAYER, SomethingChaseClient::renderTop);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (!inCorridor() || outcome != 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float now = t + delta.getGameTimeDeltaPartialTick(false);
        long ms = Util.getMillis();
        if (t >= ChaseLayout.RUNS) {
            // SOMETHING near: the dark and its eyes in at the edges.
            float near = Mth.clamp((float) ((14 - (mc.player.getZ() - something)) / 11), 0, 1);
            float stumble = t - stumbled < ChaseLayout.STUMBLE_TICKS ? 1 - (now - stumbled) / ChaseLayout.STUMBLE_TICKS : 0;
            float much = Math.max(near, stumble * 0.8F);
            if (much > 0.01F) {
                graphics.fill(0, 0, w, h, Math.round(much * 0.28F * 255) << 24);
                float scale = Mth.lerp(much, 1.7F, 1.08F) * Math.max(w / 640F, h / 526F) * (1 + 0.025F * Mth.sin(ms / 90F));
                RenderSystem.enableBlend();
                graphics.pose().pushPose();
                graphics.pose().translate(w / 2F, h / 2F, 0);
                graphics.pose().scale(scale, scale, 1);
                graphics.setColor(1, 1, 1, much);
                graphics.blit(BORDER, -320, -263, 0, 0, 640, 526, 640, 526);
                graphics.pose().popPose();
                graphics.setColor(1, 1, 1, 1);
            }
        }
        // The intro's black bands, gone as it runs.
        float bands = smooth(now / 8F) * (1 - smooth((now - ChaseLayout.RUNS + 4) / 8F));
        if (bands > 0) {
            int high = Math.round(h * 0.12F * bands);
            graphics.fill(0, 0, w, high, 0xFF000000);
            graphics.fill(0, h - high, w, h, 0xFF000000);
        }
        if (t >= ChaseLayout.SAYS_RUN && now < ChaseLayout.RUNS + 24) {
            run(graphics, mc.font, w, h, now - ChaseLayout.SAYS_RUN, ms);
        }
    }

    /** RUN!: big, red, slammed onto the screen and shaking. */
    private static void run(GuiGraphics graphics, Font font, int w, int h, float since, long ms) {
        Component text = Component.translatable("something.omori.run").withStyle(Style.EMPTY.withFont(OmoriFont.MENU_ID));
        float slam = Mth.clamp(since / 4, 0, 1), fade = 1 - Mth.clamp((since - 38) / 8, 0, 1);
        int alpha = Math.round(255 * fade);
        if (alpha < 8) {
            return;
        }
        float size = Mth.lerp(slam * slam, 3.2F, 1) * h * 0.26F / font.lineHeight;
        float shake = h * 0.008F;
        graphics.pose().pushPose();
        graphics.pose().translate(w / 2F + shake * Mth.sin(ms / 13F), h * 0.4F + shake * Mth.cos(ms / 11F), 0);
        graphics.pose().scale(size, size, 1);
        int x = -font.width(text) / 2, y = -font.lineHeight / 2;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    graphics.drawString(font, text, x + dx, y + dy, alpha << 24, false);
                }
            }
        }
        graphics.drawString(font, text, x, y, alpha << 24 | 0xE01818, false);
        graphics.pose().popPose();
    }

    /** Caught: SOMETHING's face, coming at its own, and black. Escaping: black. */
    private static void renderTop(GuiGraphics graphics, DeltaTracker delta) {
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float partial = delta.getGameTimeDeltaPartialTick(false);
        if (after > 0) {
            graphics.fill(0, 0, w, h, Math.round(255 * Mth.clamp((after - partial) / 20F, 0, 1)) << 24);
        }
        if (!active || outcome == 0) {
            return;
        }
        float c = t - endsAt + partial;
        long ms = Util.getMillis();
        if (outcome == ChasePayload.ESCAPED) {
            graphics.fill(0, 0, w, h, Math.round(255 * Mth.clamp(c / (SomethingChase.COMES_OUT - 6), 0, 1)) << 24);
            return;
        }
        if (c < 2) {
            graphics.fill(0, 0, w, h, 0xFFFFFFFF);
            return;
        }
        graphics.fill(0, 0, w, h, 0xFF000000);
        if (c < 34) {
            if ((int) c >= 13 && (int) c < 15 || (int) c >= 22 && (int) c < 24) {
                // All its eyes at once.
                float cover = Math.max(w / 640F, h / 480F);
                graphics.pose().pushPose();
                graphics.pose().translate(w / 2F, h / 2F, 0);
                graphics.pose().scale(cover, cover, 1);
                graphics.blit(EYES, -320, -240, 0, 0, 640, 480, 640, 480);
                graphics.pose().popPose();
                return;
            }
            float k = Mth.clamp((c - 2) / 30F, 0, 1);
            float scale = h / (float) FACE_H * Mth.lerp(k * k * k, 2.3F, 11F);
            float shake = h * (0.01F + 0.035F * k);
            RenderSystem.enableBlend();
            graphics.pose().pushPose();
            graphics.pose().translate(w / 2F + shake * Mth.sin(ms / 9F), h / 2F + shake * Mth.cos(ms / 7F), 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.blit(FACE, -FACE_EYE_X, -FACE_EYE_Y, 0, 0, FACE_W, FACE_H, FACE_W, FACE_H);
            graphics.pose().popPose();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        end();
        after = 0;
        fov = 1;
    }

    /** For tests: the obstacles it was told of, as kind, z, free lane. */
    public static List<int[]> obstaclesForTests() {
        List<int[]> all = new ArrayList<>();
        for (int i = 0; i + 2 < obstacles.length; i += 3) {
            all.add(new int[]{obstacles[i], obstacles[i + 1], obstacles[i + 2]});
        }
        return all;
    }
}
