package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ChasePayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stalker.ChaseBlocks;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import java.util.HashSet;
import java.util.Set;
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
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/**
 * SOMETHING's chase as its OMORI lives it (stalker/SomethingChase): it turns back to the portrait, SOMETHING takes shape,
 * RUN!; any way it moves it runs, wildly; SOMETHING at its back, eyes on the walls, black hands on the floor and out of
 * the walls, the bulbs bursting, the music racing; at the end a black door; caught, SOMETHING in its face, and black.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SomethingChaseClient {

    public static final ResourceLocation LAYER = OmoriSprites.rl("something_chase"), TOP_LAYER = OmoriSprites.rl("something_screamer");
    public static final Music MUSIC = new Music(ModSounds.SOMETHING_CHASE_MUSIC, 0, 0, true);
    private static final ResourceLocation PORTRAIT = OmoriSprites.rl("textures/chase/portrait.png"),
            STAND = OmoriSprites.rl("textures/chase/stand.png"), CORD = OmoriSprites.rl("textures/chase/cord.png"),
            WALL_EYES = OmoriSprites.rl("textures/chase/wall_eyes.png"), EYE = OmoriSprites.rl("textures/chase/eye.png"),
            EYES = OmoriSprites.rl("textures/chase/eyes.png"), BORDER = OmoriSprites.rl("textures/chase/border_eyes.png"),
            FACE = OmoriSprites.rl("textures/chase/face.png"), ARM = OmoriSprites.rl("textures/chase/arm.png"),
            MIST = OmoriSprites.rl("textures/chase/mist.png"),
            WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png"),
            DARK = OmoriSprites.rl("textures/block/chase_dark.png");
    private static final int ARM_W = 96, ARM_H = 345, FACE_W = 472, FACE_H = 1490, FACE_EYE_X = 235, FACE_EYE_Y = 370;
    private static final float SOMETHING_TALL = 4.6F;
    /**
     * The run, key pose by key pose, as the user's tutorial has it (youtu.be/t1Hy26jIO3c: a cycle of 12 frames, a step every
     * 6, the second the first's mirror): the contact (leg straight out ahead), down, push off, up. A leg from its own
     * contact on: share of the cycle, hip (forward: negative), knee bent.
     */
    private static final float[][] LEG = {{0, -0.35F, 0.09F}, {2 / 12F, -0.17F, 0.96F}, {3 / 12F, 0.65F, 0.09F}, {5 / 12F, 0.87F, 1.05F},
            {6 / 12F, 0.75F, 1.40F}, {8 / 12F, 0.52F, 2.27F}, {9 / 12F, -0.87F, 1.75F}, {11 / 12F, -0.70F, 0.44F}};
    /** The arm of the same side, against its leg: share of the cycle, shoulder (forward: negative), elbow (forward: negative). */
    private static final float[][] ARM_SWING = {{0, 1.66F, -1.48F}, {2 / 12F, 0.52F, -1.57F}, {3 / 12F, -0.26F, -0.79F},
            {5 / 12F, -0.44F, -1.22F}, {6 / 12F, 0.09F, -1.92F}, {8 / 12F, 0.52F, -1.57F}, {9 / 12F, 0.44F, -0.52F},
            {11 / 12F, 1.66F, -1.13F}};
    /** The body over one step (the cycle holds two): share of the step, how far it leans, how far down it is (pixels). */
    private static final float[][] TRUNK = {{0, 0.70F, 0}, {2 / 6F, 0.74F, 2.0F}, {3 / 6F, 0.58F, 0.5F}, {5 / 6F, 0.70F, -2.0F}};

    /** A black hand shooting out of a wall beside OMORI: which side, where, since when. */
    private record WallHand(int side, double y, double z, int since) {
    }

    private static final List<WallHand> WALL_HANDS = new ArrayList<>();
    /** The bulbs already burst (their z); SOMETHING's last surge, the lights' next and last blink. */
    private static final Set<Integer> BURST = new HashSet<>();
    private static int lunged = -100, blinked = -100;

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
    /** The arms out, by their z: where from, the lanes they take (bits), since when. */
    private static final Map<Integer, int[]> ARMS = new HashMap<>();
    /** Arms that are not there (a scare): z, lane, since when. */
    private static final List<int[]> PHANTOMS = new ArrayList<>();
    /** A board of the broken wood flying, or lying: where and how turned (and a tick ago), its speeds, which piece, how long. */
    private static final class Board {
        double x, y, z, wasX, wasY, wasZ, vx, vy, vz;
        float yaw, pitch, roll, wasYaw, wasPitch, wasRoll, turnYaw, turnPitch, turnRoll, size;
        int part;
        boolean still;
    }

    private static final List<Board> BOARDS = new ArrayList<>();
    /** The broken wood, from OMORI's drawings of SWEETHEART's stage broken through (tools/something/WoodBreak). */
    private static final ResourceLocation WOOD_HOLE = OmoriSprites.rl("textures/chase/wood_hole.png"),
            WOOD_PLANKS = OmoriSprites.rl("textures/chase/wood_planks.png");
    private static final int PLANK_W = 57, PLANK_H = 13;
    /** The last scare, when, and whether what is ahead moved under it. */
    private static int scare, scaredAt = -1000;
    private static boolean moved;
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
                stumbled = lunged = blinked = -100;
                scaredAt = -1000;
                ARMS.clear();
                PHANTOMS.clear();
                BOARDS.clear();
                SomethingChaseFigure.reset();
                WALL_HANDS.clear();
                BURST.clear();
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
            case ChasePayload.LUNGE -> {
                lunged = t;
                play("abyss.se_evil9", 1.5F, 1);
                play("something.se.ba_something_engulf", 0.6F, 1);
                CameraShake.shake(800, 85, 2.2F, true);
            }
            case ChasePayload.BURST -> {
                int[] d = payload.obstacles();
                ARMS.put(d[0], new int[]{d[1], d[2], t});
                // (Heard giving before it is through.)
                play("something.se.ba_grab", 0.5F, 0.5F);
            }
            case ChasePayload.SCARE -> scared(payload.obstacles());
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

    private static void scared(int[] data) {
        scare = data[0];
        moved = data[1] == 1;
        scaredAt = t;
        if (moved) {
            obstacles = java.util.Arrays.copyOfRange(data, 2, data.length);
            play("something.se.ba_attack_something_omori", 0.5F, 1);
            CameraShake.shake(500, 90, 2.0F, true);
        }
        switch (scare) {
            case ChaseLayout.BLINK -> {
                blinked = t;
                play("something.se.ba_something_engulf", 1.7F, 0.5F);
            }
            case ChaseLayout.FACE -> play("something.se.ba_something_bite", 1.4F, 0.7F);
            case ChaseLayout.FLIP -> play("abyss.se_evil9", 0.7F, 1);
            case ChaseLayout.INVERT -> play("something.se.ba_attack_something_omori", 1.5F, 1);
            case ChaseLayout.WARP -> play("something.se.ba_something_engulf", 0.6F, 0.9F);
            default -> {
                LocalPlayer me = Minecraft.getInstance().player;
                for (int i = 0; i < 3; i++) {
                    PHANTOMS.add(new int[]{(int) me.getZ() + 8 + i * 5, Math.floorMod((int) me.getZ() + i * 7, ChaseLayout.LANES), t});
                }
                play("something.se.ba_grab", 1.3F, 0.8F);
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

    /** For tests: the arms out (z, where from, lanes taken, since when), the last scare (which, when, moved), the arms not there. */
    public static List<int[]> armsForTests() {
        return ARMS.entrySet().stream().map(a -> new int[]{a.getKey(), a.getValue()[0], a.getValue()[1], a.getValue()[2]}).toList();
    }

    public static int[] scareForTests() {
        return new int[]{scare, scaredAt, moved ? 1 : 0};
    }

    public static int boardsForTests() {
        return BOARDS.size();
    }

    public static int phantomsForTests() {
        return PHANTOMS.size();
    }

    public static double[] swingForTests() {
        return SomethingChaseFigure.swingForTests();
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
        stride += Math.min(going, 0.5F) * 1.75F;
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
            havoc(mc, me, gap);
            armsTick(mc, me);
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

    /** What it wrecks and wakes as it comes: the bulbs burst, the floor torn up, hands out of the walls, the lights blinking. */
    private static void havoc(Minecraft mc, LocalPlayer me, double gap) {
        var random = mc.level.random;
        double middle = ChaseLayout.middle(originX), floor = ChaseLayout.FLOOR;
        for (int z = 22; z < something + 1; z += 26) {
            if (z > something - 8 && BURST.add(z)) {
                double x = middle + ((z / 26) % 3 - 1) * 1.7;
                mc.level.playLocalSound(x, floor + 4, z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F, false);
                for (int i = 0; i < 24; i++) {
                    mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WHITE_STAINED_GLASS.defaultBlockState()),
                            x, floor + 4.2, z + 0.5, random.nextGaussian() * 0.2, random.nextGaussian() * 0.2, random.nextGaussian() * 0.2);
                }
            }
        }
        for (int i = 0; i < 5; i++) {
            mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ChaseBlocks.FLOOR.get().defaultBlockState()),
                    middle + (random.nextDouble() - 0.5) * 5.6, floor + 0.1, something + random.nextDouble() * 1.5,
                    (random.nextDouble() - 0.5) * 0.3, 0.3 + random.nextDouble() * 0.5, 0.2 + random.nextDouble() * 0.5);
        }
        WALL_HANDS.removeIf(hand -> t - hand.since > 14);
        if (gap < 11 && random.nextFloat() < 0.14F) {
            WALL_HANDS.add(new WallHand(random.nextBoolean() ? 1 : -1, floor + 0.7 + random.nextDouble() * 2.6,
                    me.getZ() + 1 + random.nextDouble() * 7, t));
            if (random.nextFloat() < 0.4F) {
                play("something.se.ba_grab", 0.7F + random.nextFloat() * 0.5F, 0.35F);
            }
        }
    }

    /** The arms as they come: dust where one is giving, then what it breaks flying. */
    private static void armsTick(Minecraft mc, LocalPlayer me) {
        var random = mc.level.random;
        ARMS.keySet().removeIf(z -> z < me.getZ() - 20);
        PHANTOMS.removeIf(p -> t - p[2] > 60 || p[0] < me.getZ());
        BOARDS.removeIf(b -> b.z < me.getZ() - 20);
        for (Map.Entry<Integer, int[]> entry : ARMS.entrySet()) {
            int z = entry.getKey(), source = entry.getValue()[0], mask = entry.getValue()[1], since = t - entry.getValue()[2];
            if (since != ChaseLayout.WARNS) {
                continue;
            }
            Vec3 at = hole(z, source, mask);
            snap(at, source, random);
            // (The stage broken through, as OMORI sounds it: at half its speed.)
            mc.level.playLocalSound(at.x, at.y, at.z, SomethingArt.event("something.se.gen_just_smash"), SoundSource.HOSTILE, 1.6F,
                    0.5F, false);
            CameraShake.shake(400, 90, 1.8F, true);
        }
        for (Board b : BOARDS) {
            fly(b);
        }
    }

    /** Which way out of the surface an arm comes through. */
    private static Vec3 out(Vec3 at, int source) {
        return switch (source) {
            case ChaseLayout.FROM_FLOOR -> new Vec3(0, 1, 0);
            case ChaseLayout.FROM_CEILING -> new Vec3(0, -1, 0);
            default -> new Vec3(at.x < originX + ChaseLayout.WIDTH / 2.0 ? 1 : -1, 0, 0);
        };
    }

    /** The boards snapped off where an arm bursts through. */
    private static void snap(Vec3 at, int source, net.minecraft.util.RandomSource random) {
        Vec3 way = out(at, source);
        boolean wall = way.x != 0;
        for (int i = 0; i < (source == ChaseLayout.SWEEP ? 7 : 12); i++) {
            Board b = new Board();
            b.x = at.x + way.x * 0.2 + (wall ? 0 : (random.nextDouble() - 0.5) * 1.4);
            b.y = at.y + way.y * 0.2 + (wall ? (random.nextDouble() - 0.5) * (source == ChaseLayout.SWEEP ? 0.6 : 1.8) : 0);
            b.z = at.z + (random.nextDouble() - 0.5) * 1.6;
            double force = 0.14 + random.nextDouble() * 0.24;
            b.vx = way.x * force + random.nextGaussian() * 0.07;
            b.vy = way.y * force + random.nextGaussian() * 0.07 + (source == ChaseLayout.FROM_CEILING ? 0 : 0.1);
            // (Some of it toward whoever comes.)
            b.vz = random.nextGaussian() * 0.08 - 0.05;
            b.yaw = random.nextFloat() * 360;
            b.pitch = random.nextFloat() * 360;
            b.roll = random.nextFloat() * 360;
            b.turnYaw = (float) random.nextGaussian() * 22;
            b.turnPitch = (float) random.nextGaussian() * 28;
            b.turnRoll = (float) random.nextGaussian() * 22;
            b.part = i < 3 ? 0 : 1 + i % 2;
            b.size = 1.0F + random.nextFloat() * 0.6F;
            b.wasX = b.x;
            b.wasY = b.y;
            b.wasZ = b.z;
            b.wasYaw = b.yaw;
            b.wasPitch = b.pitch;
            b.wasRoll = b.roll;
            BOARDS.add(b);
        }
    }

    /** A tick of a board's fall: off the walls, a hop on the floor, then lying flat there. */
    private static void fly(Board b) {
        b.wasX = b.x;
        b.wasY = b.y;
        b.wasZ = b.z;
        b.wasYaw = b.yaw;
        b.wasPitch = b.pitch;
        b.wasRoll = b.roll;
        if (b.still) {
            return;
        }
        b.vy -= 0.045;
        b.x += b.vx;
        b.y += b.vy;
        b.z += b.vz;
        b.yaw += b.turnYaw;
        b.pitch += b.turnPitch;
        b.roll += b.turnRoll;
        double left = originX + 0.2, right = originX + ChaseLayout.WIDTH - 0.2;
        if (b.x < left || b.x > right) {
            b.x = Mth.clamp(b.x, left, right);
            b.vx *= -0.35;
        }
        if (b.y > ChaseLayout.FLOOR + ChaseLayout.HEIGHT - 0.1) {
            b.y = ChaseLayout.FLOOR + ChaseLayout.HEIGHT - 0.1;
            b.vy = Math.min(0, b.vy);
        }
        double floor = ChaseLayout.FLOOR + 0.07;
        if (b.y < floor) {
            b.y = floor;
            if (b.vy < -0.15) {
                b.vy *= -0.32;
                b.vx *= 0.6;
                b.vz *= 0.6;
                b.turnYaw *= 0.5F;
                b.turnPitch *= 0.5F;
                b.turnRoll *= 0.5F;
            } else {
                b.still = true;
                b.pitch = b.wasPitch = 90;
                b.roll = b.wasRoll = 0;
            }
        }
    }

    /** Where the arm at {@code z} comes through. */
    private static Vec3 hole(int z, int source, int mask) {
        int lane = mask == 4 ? 2 : mask == 2 ? 1 : 0;
        double middle = originX + lane * ChaseLayout.LANE + 1;
        return switch (source) {
            case ChaseLayout.FROM_LEFT -> new Vec3(originX + 0.03, ChaseLayout.FLOOR + 1.5, z + 0.5);
            case ChaseLayout.FROM_RIGHT -> new Vec3(originX + ChaseLayout.WIDTH - 0.03, ChaseLayout.FLOOR + 1.5, z + 0.5);
            case ChaseLayout.FROM_FLOOR -> new Vec3(middle, ChaseLayout.FLOOR + 0.03, z + 0.5);
            case ChaseLayout.FROM_CEILING -> new Vec3(middle, ChaseLayout.FLOOR + ChaseLayout.HEIGHT - 0.03, z + 0.5);
            default -> new Vec3(originX + (Math.floorMod(z, 2) == 0 ? 0.03 : ChaseLayout.WIDTH - 0.03), ChaseLayout.FLOOR + 0.5, z + 0.5);
        };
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
        // (And a scare of the world stretching and pulling back.)
        float since = t + (float) event.getPartialTick() - scaredAt;
        if (running() && scare == ChaseLayout.WARP && since >= 0 && since < 50) {
            event.setFOV(event.getFOV() * (1 + 0.3 * Mth.sin(since / 3.4F) * (1 - since / 50)));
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

    /** A leg at {@code u} of its stride: hip and knee, smoothly through {@link #LEG}. */
    private static float[] curve(float[][] keys, float u) {
        u = u - Mth.floor(u);
        int n = keys.length, i = n - 1;
        while (i > 0 && keys[i][0] > u) {
            i--;
        }
        float[] out = new float[2];
        float t0 = keys[i][0], t1 = i + 1 < n ? keys[i + 1][0] : 1;
        float span = t1 - t0, k = (u - t0) / span;
        for (int c = 0; c < 2; c++) {
            float p0 = keys[i][c + 1], p1 = keys[(i + 1) % n][c + 1];
            // (Each key's slope: from the one before it to the one after, around the cycle.)
            float m0 = (p1 - keys[(i + n - 1) % n][c + 1]) / (t1 - (keys[(i + n - 1) % n][0] - (i == 0 ? 1 : 0)));
            float m1 = (keys[(i + 2) % n][c + 1] - p0) / ((i + 2 < n ? keys[i + 2][0] : keys[(i + 2) % n][0] + 1) - t0);
            float k2 = k * k, k3 = k2 * k;
            out[c] = (2 * k3 - 3 * k2 + 1) * p0 + (k3 - 2 * k2 + k) * span * m0 + (-2 * k3 + 3 * k2) * p1 + (k3 - k2) * span * m1;
        }
        return out;
    }

    /**
     * Running for its life, by the tutorial's poses (LEG, ARM_SWING, TRUNK): leant well into it, the straight leg striking,
     * giving low, pushing off, the other folded through and reaching, the arms bent and swinging wide against them, the
     * shoulders turning; now and then a look back over its shoulder. Stumbling, pitched forward; jumping, a leap. Drawn bending
     * (BentLimbs): right knee, left knee, right elbow, left elbow, arms drawn.
     */
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        float partial = ageInTicks - entity.tickCount, u = Mth.lerp(partial, strideWas, stride) / Mth.TWO_PI;
        float[] right = curve(LEG, u), left = curve(LEG, u + 0.5F);
        float rHip = right[0], lHip = left[0], rKnee = right[1], lKnee = left[1];
        float[] rSwing = curve(ARM_SWING, u), lSwing = curve(ARM_SWING, u + 0.5F);
        float rArm = rSwing[0], lArm = lSwing[0], rElbow = rSwing[1], lElbow = lSwing[1];
        float[] trunk = curve(TRUNK, 2 * u);
        float lean = trunk[0], lift = trunk[1], twist = -0.2F * Mth.cos(u * Mth.TWO_PI), out = 0.14F;
        if (!entity.onGround()) {
            rHip = -1.3F;
            rKnee = 1.6F;
            lHip = 0.8F;
            lKnee = 1.4F;
            rArm = 0.8F;
            lArm = -1.7F;
            rElbow = -1.2F;
            lElbow = -0.7F;
            twist = 0;
            lift = 0;
            out = 0.4F;
        }
        float stumble = Mth.clamp(1 - (t + partial - stumbled) / ChaseLayout.STUMBLE_TICKS, 0, 1);
        if (stumble > 0) {
            float k = Math.min(1, stumble * 1.6F);
            lean = Mth.lerp(k, lean, 1.05F);
            rArm = Mth.lerp(k, rArm, -2.1F + 0.3F * Mth.sin(ageInTicks * 1.3F));
            lArm = Mth.lerp(k, lArm, -1.7F - 0.3F * Mth.sin(ageInTicks * 1.3F));
            rElbow = Mth.lerp(k, rElbow, -0.35F);
            lElbow = Mth.lerp(k, lElbow, -0.6F);
            rKnee = Mth.lerp(k, rKnee, 1.5F);
            out = Mth.lerp(k, out, 0.45F);
        }
        // (The chest leans about the neck: it comes down to keep its hips on its legs, which go back under them.)
        float down = 12 * (1 - Mth.cos(lean)) + 0.3F, back = 10 * Mth.sin(lean);
        model.body.xRot = lean;
        model.body.yRot = twist;
        model.body.y = down + lift;
        model.head.y = down + 0.5F + lift;
        model.head.zRot = 0.07F * Mth.sin(u * Mth.TWO_PI);
        // (A look back at it, one shoulder then the other.)
        float since = ageInTicks % 64;
        if (since < 14 && stumble <= 0) {
            float look = Mth.sin(Mth.PI * since / 14);
            model.head.yRot = Mth.lerp(look, model.head.yRot, (int) (ageInTicks / 64) % 2 == 0 ? 2.25F : -2.25F);
            model.head.zRot += 0.2F * look * ((int) (ageInTicks / 64) % 2 == 0 ? 1 : -1);
        }
        model.rightArm.y = model.leftArm.y = down + 2 * Mth.cos(lean) + lift;
        model.rightArm.x = -Mth.cos(twist) * 5;
        model.rightArm.z = Mth.sin(twist) * 5 + 2 * Mth.sin(lean);
        model.leftArm.x = Mth.cos(twist) * 5;
        model.leftArm.z = -Mth.sin(twist) * 5 + 2 * Mth.sin(lean);
        model.rightLeg.z = model.leftLeg.z = back;
        model.rightLeg.y = model.leftLeg.y = 11.5F + lift;
        model.rightLeg.xRot = rHip;
        model.leftLeg.xRot = lHip;
        model.rightArm.xRot = rArm;
        model.leftArm.xRot = lArm;
        model.rightArm.yRot = model.leftArm.yRot = 0;
        model.rightArm.zRot = out;
        model.leftArm.zRot = -out;
        model.hat.copyFrom(model.head);
        model.rightLeg.visible = model.leftLeg.visible = model.rightArm.visible = model.leftArm.visible = false;
        if (model instanceof PlayerModel<?> player) {
            player.rightPants.visible = player.leftPants.visible = player.rightSleeve.visible = player.leftSleeve.visible = false;
            player.jacket.copyFrom(player.body);
        }
        return new float[]{rKnee, lKnee, rElbow, lElbow, 1};
    }

    /** Before its own eyes, the world jolts with its strides. */
    @SubscribeEvent
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!running()) {
            return;
        }
        float phase = Mth.lerp((float) event.getPartialTick(), strideWas, stride), much = Mth.clamp(going / 0.3F, 0, 1);
        float since = t + (float) event.getPartialTick() - scaredAt, turned = 0;
        if (scare == ChaseLayout.FLIP && since >= 0 && since < 40) {
            // (Over on its head, held a moment, and back.)
            turned = 180 * smooth(since / 9) * (1 - smooth((since - 31) / 9));
        } else if (scare == ChaseLayout.WARP && since >= 0 && since < 50) {
            turned = 24 * Mth.sin(since / 4.5F) * (1 - since / 50);
        }
        event.setRoll(event.getRoll() + 2.0F * Mth.sin(phase) * much + turned);
        event.setPitch(event.getPitch() + 1.4F * Mth.abs(Mth.sin(phase)) * much);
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
            // (With the run seen from outside: its right fist furthest forward as that arm is.)
            float s = Mth.sin(phase - 1.25F) * side * much;
            float[] v = new float[AngryOwnEyes.CHANNELS];
            // (Its fist: out to its side, pumping up and ahead, down and back; stumbling, thrown out before it.)
            v[AngryOwnEyes.RIGHT] = stumbling ? 0.34F : 0.52F - 0.12F * s;
            v[AngryOwnEyes.UP] = stumbling ? -0.24F : -0.46F + 0.3F * s + 0.04F * Mth.abs(Mth.cos(phase)) * much;
            v[AngryOwnEyes.AHEAD] = stumbling ? 0.95F : 0.76F + 0.3F * s;
            v[AngryOwnEyes.YAW] = (float) Math.toRadians(stumbling ? -4 : -20);
            v[AngryOwnEyes.PITCH] = (float) Math.toRadians(stumbling ? 8 : 40 + 36 * s);
            v[AngryOwnEyes.ELBOW] = stumbling ? 0.2F : 1.1F - 0.55F * s;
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
        for (int z = 22; z < camera.z + 60; z += 26) {
            if (z > camera.z - 60 && !BURST.contains(z)) {
                double x = middle + ((z / 26) % 3 - 1) * 1.7;
                float sway = 4 * Mth.sin(now / 700F + z);
                bulb(pose, buffers, camera, new Vec3(x, top, z + 0.5), 48, sway);
            }
        }
        buffers.endBatch(RenderType.entityTranslucent(PORTRAIT));
        holes(pose, buffers, camera, now);
        hands(pose, buffers, camera, now);
        wallHands(pose, buffers, camera, partial);
        arms(pose, buffers, camera, partial, now);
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

    /** Hands shooting out of the walls beside OMORI and back. */
    private static void wallHands(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, float partial) {
        if (WALL_HANDS.isEmpty()) {
            return;
        }
        RenderType type = RenderType.entityTranslucent(ARM);
        for (WallHand hand : WALL_HANDS) {
            float k = Mth.clamp((t + partial - hand.since) / 14, 0, 1);
            float long_ = 2.3F * Mth.sin(Mth.PI * Math.min(1, k * 1.15F));
            if (long_ < 0.05F) {
                continue;
            }
            pose.pushPose();
            pose.translate((hand.side < 0 ? originX : originX + ChaseLayout.WIDTH) - camera.x, hand.y - camera.y, hand.z - camera.z);
            pose.mulPose(Axis.ZP.rotationDegrees(hand.side < 0 ? -90 + 12 * Mth.sin(hand.since) : 90 + 12 * Mth.sin(hand.since)));
            float half = 0.5F;
            SomethingArt.quad(buffers.getBuffer(type), pose, -half, 0, half, long_, 0, 0, 1, 1, -1);
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    /**
     * The arms bursting out: the cracks where one gives, then it through them, cut out with its thickness, writhing; and
     * those that are not there, thin, gone before they are reached.
     */
    private static void arms(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, float partial, long now) {
        LocalPlayer me = Minecraft.getInstance().player;
        for (Map.Entry<Integer, int[]> entry : ARMS.entrySet()) {
            int z = entry.getKey(), source = entry.getValue()[0], mask = entry.getValue()[1];
            float since = t + partial - entry.getValue()[2], k = (since - ChaseLayout.WARNS) / 4;
            broken(pose, buffers, camera, z, source, mask, since);
            // (Out fast, past its length and back; drawn in again once gone by.)
            float out = k <= 0 ? 0 : k >= 1 ? 1 : 1 + 2.7F * (k - 1) * (k - 1) * (k - 1) + 1.7F * (k - 1) * (k - 1);
            out *= 1 - Mth.clamp((float) (me.getZ() - z - 2.5) / 4, 0, 1);
            if (out <= 0.02F) {
                continue;
            }
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(ARM));
            Vec3 at = hole(z, source, mask);
            switch (source) {
                case ChaseLayout.FROM_LEFT, ChaseLayout.FROM_RIGHT -> {
                    int way = source == ChaseLayout.FROM_LEFT ? -1 : 1;
                    for (int i = 0; i < 3; i++) {
                        float turn = way * 90 + 6 * Mth.sin(now / 90F + z + i * 2.1F);
                        arm(pose, consumer, camera, at.x + way * 0.25, ChaseLayout.FLOOR + 0.55 + i * 0.85, at.z + (i - 1) * 0.22, turn,
                                out * (4.3 - (i == 1 ? 0 : 0.35)), 1.75, -1);
                    }
                }
                case ChaseLayout.FROM_FLOOR -> {
                    for (int i = 0; i < 3; i++) {
                        float turn = (i - 1) * 16 + 7 * Mth.sin(now / 85F + z + i * 2);
                        arm(pose, consumer, camera, at.x + (i - 1) * 0.45, ChaseLayout.FLOOR - 0.3, at.z + (i == 1 ? -0.25 : 0.15), turn,
                                out * (i == 1 ? 3.2 : 2.7), 1.6, -1);
                    }
                }
                case ChaseLayout.FROM_CEILING -> {
                    for (int i = 0; i < 2; i++) {
                        float turn = 180 + (i == 0 ? -5 : 5) + 6 * Mth.sin(now / 90F + z + i * 2);
                        arm(pose, consumer, camera, at.x + (i - 0.5) * 0.8, at.y + 0.3, at.z + i * 0.2, turn, out * (7.0 - i * 0.4), 2.1, -1);
                    }
                }
                default -> {
                    int way = at.x < originX + 1 ? -1 : 1;
                    for (int i = 0; i < 2; i++) {
                        float turn = way * 90 + 2 * Mth.sin(now / 70F + z + i);
                        arm(pose, consumer, camera, at.x + way * 0.25, ChaseLayout.FLOOR + 0.3 + i * 0.25, at.z + i * 0.2, turn,
                                out * (6.3 - i * 0.6), 1.2, -1);
                    }
                }
            }
            buffers.endBatch(RenderType.entityCutoutNoCull(ARM));
        }
        boards(pose, buffers, camera, partial);
        for (int[] phantom : PHANTOMS) {
            float near = Mth.clamp((float) (phantom[0] - me.getZ() - 2) / 4, 0, 1);
            int color = Math.round(190 * near * Mth.clamp((t + partial - phantom[2]) / 5, 0, 1)) << 24 | 0xFFFFFF;
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(ARM));
            for (int i = 0; i < 3; i++) {
                arm(pose, consumer, camera, originX + phantom[1] * ChaseLayout.LANE + 0.45 + i * 0.55, ChaseLayout.FLOOR - 0.3,
                        phantom[0] + 0.5 + (i == 1 ? -0.3 : 0.1), (i - 1) * 16 + 8 * Mth.sin(now / 100F + i * 2), i == 1 ? 3.2 : 2.7, 1.1, color);
            }
            buffers.endBatch(RenderType.entityTranslucent(ARM));
        }
    }

    /** One arm from ({@code x}, {@code y}, {@code z}), turned {@code turn} degrees from upright in the plane across the corridor. */
    private static void arm(PoseStack pose, VertexConsumer out, Vec3 camera, double x, double y, double z, float turn, double long_,
                            double wide, int color) {
        pose.pushPose();
        pose.translate(x - camera.x, y - camera.y, z - camera.z);
        pose.mulPose(Axis.ZP.rotationDegrees(turn));
        pose.scale((float) wide / ARM_W, (float) long_ / ARM_H, (float) wide / ARM_W);
        CutOutSprites.draw(out, pose, ARM, ARM_W, ARM_H, 0, 0, ARM_W, ARM_H, 14, color);
        pose.popPose();
    }

    /**
     * The wood broken where an arm comes through, as OMORI breaks SWEETHEART's stage: its splintered hole, opening while
     * it gives and wide at once as it bursts, and the boards' snapped ends standing out round its edge.
     */
    private static void broken(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, int z, int source, int mask,
                               float since) {
        Vec3 at = hole(z, source, mask), way = out(at, source);
        boolean wall = way.x != 0, low = source == ChaseLayout.SWEEP;
        float burst = (since - ChaseLayout.WARNS) / 4;
        float open = burst < 0 ? 0.22F + 0.3F * Math.max(0, since) / ChaseLayout.WARNS
                : burst < 1 ? Mth.lerp(burst, 0.75F, 1.15F) : Math.max(1, 1.15F - (burst - 1) * 0.15F);
        float across = (low ? 3.0F : wall ? 4.4F : 3.4F) * open, tall = (low ? 1.5F : wall ? 3.3F : 2.6F) * open;
        pose.pushPose();
        // (On a wall, never down through the floor.)
        pose.translate(at.x + way.x * 0.02 - camera.x, (wall ? Math.max(low ? 0 : at.y, ChaseLayout.FLOOR + 0.02 + tall / 2)
                : at.y + way.y * 0.02) - camera.y, at.z - camera.z);
        // (Its own flat: x and y along the surface, z out of it.)
        pose.mulPose(wall ? Axis.YP.rotationDegrees(way.x > 0 ? 90 : -90) : Axis.XP.rotationDegrees(way.y > 0 ? -90 : 90));
        RenderType hole = RenderType.entityCutoutNoCull(WOOD_HOLE);
        SomethingArt.quad(buffers.getBuffer(hole), pose, -across / 2, -tall / 2, across / 2, tall / 2, 0, 0, 1, 1, -1);
        buffers.endBatch(hole);
        RenderType planks = RenderType.entityCutoutNoCull(WOOD_PLANKS);
        VertexConsumer out = buffers.getBuffer(planks);
        float stand = burst < 0 ? 0.25F * Math.max(0, since) / ChaseLayout.WARNS : Mth.clamp(burst * 1.4F, 0.25F, 1);
        for (int i = 0; i < 5; i++) {
            int seed = (int) ((z * 31L + i * 17 + 5) * 2654435761L >>> 8);
            float round = i * Mth.TWO_PI / 5 + Math.floorMod(seed, 90) / 100F;
            float size = (low ? 0.7F : 0.95F) + Math.floorMod(seed >>> 7, 6) * 0.1F;
            pose.pushPose();
            pose.translate(Mth.cos(round) * across * 0.34F, Mth.sin(round) * tall * 0.34F, 0.01F);
            // (Each torn from the rim: its straight end there, its teeth toward the middle, bent out with the arm.)
            pose.mulPose(Axis.ZP.rotation(round + Mth.PI + (Math.floorMod(seed >>> 3, 9) - 4) * 0.07F));
            pose.mulPose(Axis.YP.rotationDegrees(-stand * (45 + Math.floorMod(seed >>> 11, 35))));
            pose.scale(size / PLANK_W, size / PLANK_W, size / PLANK_W);
            pose.translate(PLANK_W / 2F, -PLANK_H / 2F, 0);
            CutOutSprites.draw(out, pose, WOOD_PLANKS, PLANK_W, PLANK_H * 3, 0, PLANK_H, PLANK_W, PLANK_H, 5, -1);
            pose.popPose();
        }
        buffers.endBatch(planks);
        pose.popPose();
    }

    /** The boards snapped off, falling and lying. */
    private static void boards(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, float partial) {
        if (BOARDS.isEmpty()) {
            return;
        }
        RenderType type = RenderType.entityCutoutNoCull(WOOD_PLANKS);
        VertexConsumer out = buffers.getBuffer(type);
        for (Board b : BOARDS) {
            pose.pushPose();
            pose.translate(Mth.lerp(partial, b.wasX, b.x) - camera.x, Mth.lerp(partial, b.wasY, b.y) - camera.y,
                    Mth.lerp(partial, b.wasZ, b.z) - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, b.wasYaw, b.yaw)));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, b.wasPitch, b.pitch)));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, b.wasRoll, b.roll)));
            pose.scale(b.size / PLANK_W, b.size / PLANK_W, b.size / PLANK_W);
            pose.translate(0, -PLANK_H / 2F, 0);
            CutOutSprites.draw(out, pose, WOOD_PLANKS, PLANK_W, PLANK_H * 3, 0, b.part * PLANK_H, PLANK_W, PLANK_H, 5, -1);
            pose.popPose();
        }
        buffers.endBatch(type);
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
            // Eyes opening on the walls about it.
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
        int column, row;
        if (forming) {
            int i = Mth.clamp((int) (since * SomethingArt.FORMING.length / (ChaseLayout.FORMED - ChaseLayout.FORMS)), 0, SomethingArt.FORMING.length - 1);
            column = SomethingArt.FORMING[i][0];
            row = SomethingArt.FORMING[i][1];
        } else {
            column = runs ? SomethingArt.walking(now) : 1;
            row = 0;
        }
        LocalPlayer me = Minecraft.getInstance().player;
        float surge = Mth.clamp(1 - (t + partial - lunged) / ChaseLayout.LUNGE_TICKS, 0, 1);
        double x = middle, lift = 0.04 * Math.sin(now / 400.0);
        if (runs) {
            // (Swaying wide, always drifting after its prey; floating up and down.)
            x = Mth.clamp(Mth.lerp(0.6, middle + 1.4 * Math.sin(now / 700.0), me.getPosition(partial).x), originX + 1.2, originX + 4.8);
            lift = 0.25 + 0.22 * Math.sin(now / 430.0);
        }
        SomethingChaseFigure.draw(pose, buffers, camera, new Vec3(x, floor + 0.05 + lift, s), speed * 20, !forming && outcome == 0,
                column, row, SOMETHING_TALL, behind && runs ? 0.45F : 1, surge);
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
        if (t >= ChaseLayout.RUNS) {
            frenzy(graphics, w, h, now, ms);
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

    /** The rush of running, its surges, and the lights blinking out (its eye in the dark). */
    private static void frenzy(GuiGraphics graphics, int w, int h, float now, long ms) {
        if (going > 0.15F) {
            // Streaks rushing past the edges.
            java.util.Random random = new java.util.Random(ms / 70);
            float far = (float) Math.hypot(w, h) / 2;
            for (int i = 0; i < 34; i++) {
                float turn = random.nextFloat() * Mth.TWO_PI, from = far * (0.6F + 0.3F * random.nextFloat());
                graphics.pose().pushPose();
                graphics.pose().translate(w / 2F, h / 2F, 0);
                graphics.pose().mulPose(Axis.ZP.rotation(turn));
                graphics.fill(Math.round(from), 0, Math.round(far * 1.1F), 1 + random.nextInt(2), (30 + random.nextInt(45)) << 24 | 0xFFFFFF);
                graphics.pose().popPose();
            }
        }
        float since = now - scaredAt;
        if (since >= 0 && since < 14) {
            scareOver(graphics, w, h, since, ms);
        }
        float surge = now - lunged;
        if (surge >= 0 && surge < 2) {
            graphics.fill(0, 0, w, h, 0x70FFFFFF);
        }
        float blink = now - blinked;
        if (blink >= 0 && blink < 1.6F || blink >= 3 && blink < 5) {
            graphics.fill(0, 0, w, h, 0xE6000000);
            if (blink >= 3) {
                float cover = Math.max(w / 640F, h / 480F);
                RenderSystem.enableBlend();
                graphics.setColor(1, 1, 1, 0.45F);
                graphics.pose().pushPose();
                graphics.pose().translate(w / 2F, h / 2F, 0);
                graphics.pose().scale(cover, cover, 1);
                graphics.blit(EYE, -320, -240, 0, 0, 640, 480, 640, 480);
                graphics.pose().popPose();
                graphics.setColor(1, 1, 1, 1);
            }
        }
    }

    /** A scare over the screen: the picture torn in bands; its face; the colours inside out; the dark that moves things. */
    private static void scareOver(GuiGraphics graphics, int w, int h, float since, long ms) {
        if (since < 6) {
            java.util.Random random = new java.util.Random(ms / 55);
            for (int i = 0; i < 14; i++) {
                int y = random.nextInt(h), high = 1 + random.nextInt(h / 30 + 1), shift = random.nextInt(w / 2) - w / 4;
                graphics.fill(shift, y, shift + w, y + high, (50 + random.nextInt(90)) << 24 | (random.nextBoolean() ? 0xFFFFFF : 0));
            }
        }
        if (scare == ChaseLayout.FACE && since < 8) {
            RenderSystem.enableBlend();
            graphics.setColor(1, 1, 1, 0.85F);
            graphics.pose().pushPose();
            graphics.pose().translate(w / 2F + w * 0.012F * Mth.sin(ms / 17F), h / 2F + h * 0.015F * Mth.cos(ms / 13F), 0);
            float size = h / (float) FACE_H * (2.6F + since * 0.3F);
            graphics.pose().scale(size, size, 1);
            graphics.blit(FACE, -FACE_EYE_X, -FACE_EYE_Y, 0, 0, FACE_W, FACE_H, FACE_W, FACE_H);
            graphics.pose().popPose();
            graphics.setColor(1, 1, 1, 1);
        }
        // (Twice, well apart: never a flicker.)
        if (scare == ChaseLayout.INVERT && (since < 4 || since >= 10 && since < 14)) {
            invert(graphics, w, h);
        }
        if (moved && since < 5) {
            graphics.fill(0, 0, w, h, 0xF4000000);
        }
    }

    /** Every colour on the screen turned inside out. */
    private static void invert(GuiGraphics graphics, int w, int h) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ZERO);
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f at = graphics.pose().last().pose();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        out.addVertex(at, 0, h, 0).setColor(-1);
        out.addVertex(at, w, h, 0).setColor(-1);
        out.addVertex(at, w, 0, 0).setColor(-1);
        out.addVertex(at, 0, 0, 0).setColor(-1);
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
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

    /** For tests: the bulbs burst so far, its surges' last tick. */

    public static double originForTests() {
        return originX;
    }

    public static int stumbledForTests() {
        return stumbled;
    }

    public static int burstForTests() {
        return BURST.size();
    }

    public static int lungedForTests() {
        return lunged;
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
