package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.StalkFearPayload;
import com.omori.omorimod.network.StalkerPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * SOMETHING watching, as an OMORI sees and hears it (stalker/SomethingStalker): its figure far off, taking shape and
 * coming apart with its sound; growing afraid, OMORI's dark and eyes closing in round the screen, its heart and
 * SOMETHING's hum louder, the rest quieter (SoundMuffle); and at its fullest, SOMETHING coming at it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SomethingStalkerClient {

    public static final ResourceLocation LAYER = OmoriSprites.rl("something_fear"), SCARE_LAYER = OmoriSprites.rl("something_first_look");
    private static final ResourceLocation EYES = OmoriSprites.rl("textures/chase/border_eyes.png"),
            EYE = OmoriSprites.rl("textures/chase/eye.png"), FACE = OmoriSprites.rl("textures/chase/face.png");
    /** The first time it is looked at: its face over the screen (ms), then OMORI's eyes held on it (ms). */
    private static final long SCARE_MS = 420, FOCUS_MS = 1500;
    private static final int FACE_W = 472, FACE_H = 1490, FACE_EYE_X = 235, FACE_EYE_Y = 370;
    private static final int EYES_W = 640, EYES_H = 526, EYE_W = 640, EYE_H = 480;
    /** Taking shape, coming apart (ms); how long a figure not told of again stays. */
    private static final long FORM_MS = 520, VANISH_MS = 420, FORGOTTEN_MS = 6000;
    /** Taking: it takes shape, then comes at OMORI from twice as far (ms). */
    private static final long LUNGE_AT = 450, LUNGE_MS = 800;
    /** What is still heard as it is. */
    private static final Set<String> OWN = Set.of("defeat.something", "neighbors.something_disappears", "defeat.heartbeat_loop",
            "something.amb_kettle", "abyss.se_evil9", "something.se.ba_something_engulf");

    /** One SOMETHING seen: the OMORI it watches, where, how tall, what it does since when. */
    private static final class Figure {
        Vec3 at;
        float tall;
        int mode;
        long since, told;
    }

    private static final Map<Integer, Figure> FIGURES = new HashMap<>();
    private static float told, fear;
    /** At its fullest since when (-1: not). */
    private static long full = -1;
    /** An eye flashed over the screen since when. */
    private static long flash = -1;
    @Nullable
    private static SomethingArt.Loop heart, hum;
    /** Whether OMORI has looked at it this time round (till then, not a sound of it). */
    private static boolean met;
    /** Since when it screams at OMORI for that first look (-1: not). */
    private static long scare = -1;
    private static boolean voiced;
    private static float zoom = 1;
    private static int screamedFrames;

    private SomethingStalkerClient() {
    }

    /** (Sets the payloads' handlers.) */
    public static void init0() {
        StalkerPayload.clientHandler = SomethingStalkerClient::told;
        com.omori.omorimod.network.GazePayload.clientHandler = GazeScreen::told;
        com.omori.omorimod.network.SomethingPosePayload.clientHandler = SomethingPoseClient::told;
        com.omori.omorimod.network.FearExitPayload.clientHandler = FearExitClient::told;
        StalkFearPayload.clientHandler = payload -> {
            told = payload.fear();
            if (payload.full()) {
                full = Util.getMillis();
                SomethingChaseClient.coming();
            } else if (told <= 0) {
                full = -1;
            }
        };
    }

    private static void told(StalkerPayload payload) {
        long now = Util.getMillis();
        Vec3 at = new Vec3(payload.x(), payload.y(), payload.z());
        Figure figure = FIGURES.get(payload.owner());
        Minecraft mc = Minecraft.getInstance();
        boolean own = mc.player != null && payload.owner() == mc.player.getId();
        if (own) {
            met = payload.met();
        }
        switch (payload.mode()) {
            case StalkerPayload.SEEN -> {
                if (own) {
                    scare = now;
                    voiced = false;
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.WHITE_SPACE_CHASE_CUT.get(), 1.25F, 1));
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SomethingArt.event("something.se.ba_something_bite"), 1.5F, 1));
                    CameraShake.shake(600, 70, 2.4F, true);
                }
            }
            case StalkerPayload.APPEAR, StalkerPayload.LUNGE -> {
                Figure f = new Figure();
                f.at = at;
                f.tall = payload.height();
                f.mode = payload.mode();
                f.since = f.told = now;
                FIGURES.put(payload.owner(), f);
                if (payload.mode() == StalkerPayload.APPEAR) {
                    if (payload.met()) {
                        heard(ModSounds.DEFEAT_SOMETHING.get(), at, 3.5F, 1);
                    }
                } else {
                    heard(SomethingArt.event("something.se.ba_something_engulf"), at, 1.2F, 0.8F);
                }
            }
            case StalkerPayload.THERE -> {
                if (figure == null || figure.mode == StalkerPayload.VANISH) {
                    figure = new Figure();
                    figure.since = now - FORM_MS;
                    figure.mode = StalkerPayload.APPEAR;
                    FIGURES.put(payload.owner(), figure);
                }
                figure.at = at;
                figure.tall = payload.height();
                figure.told = now;
            }
            case StalkerPayload.VANISH -> {
                if (figure != null && figure.mode != StalkerPayload.VANISH) {
                    figure.mode = StalkerPayload.VANISH;
                    figure.since = figure.told = now;
                    if (payload.met()) {
                        heard(ModSounds.NEIGHBORS_SOMETHING_DISAPPEARS.get(), figure.at, 3, 1);
                    }
                }
            }
            default -> FIGURES.remove(payload.owner());
        }
    }

    /** Heard from where it is, however far. */
    private static void heard(SoundEvent sound, Vec3 at, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            mc.level.playLocalSound(at.x, at.y + 1.5, at.z, sound, SoundSource.HOSTILE, volume, pitch, false);
        }
    }

    // ---------------------------------------------------------------- for tests

    /** How afraid the local OMORI is shown to be. */
    public static float fear() {
        return fear;
    }

    /** Where the figure that watches the entity {@code owner} is, or null (none, or coming apart). */
    @Nullable
    public static Vec3 figure(int owner) {
        Figure figure = FIGURES.get(owner);
        return figure == null || figure.mode == StalkerPayload.VANISH ? null : figure.at;
    }

    public static boolean taken() {
        return full >= 0;
    }

    /** Whether it has been looked at, and so is heard. */
    public static float fearForTests() {
        return fear;
    }

    public static boolean metForTests() {
        return met;
    }

    /** Whether OMORI's eyes are held on it after that first look. */
    public static boolean focusing() {
        return scare >= 0 && Util.getMillis() - scare < SCARE_MS + FOCUS_MS;
    }

    /** Frames of its face over the screen at a first look. */
    public static int screamedForTests() {
        return screamedFrames;
    }

    /** For tests: whether its heart or hum sound now. */
    public static boolean soundingForTests() {
        var sounds = Minecraft.getInstance().getSoundManager();
        return heart != null && sounds.isActive(heart) || hum != null && sounds.isActive(hum);
    }

    // ---------------------------------------------------------------- heard

    /** SoundMuffle: how much of {@code sound} is heard. */
    static float heard(SoundInstance sound) {
        if (fear <= 0 || !met || sound.getSource() == SoundSource.MASTER
                || sound.getLocation().getNamespace().equals(OmoriMod.MOD_ID) && OWN.contains(sound.getLocation().getPath())) {
            return 1;
        }
        float k = Mth.clamp(fear / 0.8F, 0, 1);
        return Mth.lerp(k * (2 - k), 1, sound.getSource() == SoundSource.MUSIC ? 0.25F : 0.1F);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        if (mc.level == null || mc.player == null) {
            FIGURES.clear();
            told = fear = 0;
            full = scare = -1;
            met = false;
            return;
        }
        if (SomethingChaseClient.active()) {
            // (In its corridor: what it saw of it out there is over.)
            FIGURES.clear();
            told = fear = 0;
            full = scare = -1;
            met = false;
            return;
        }
        if (scare >= 0 && !voiced && now - scare >= SCARE_MS) {
            voiced = true;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SomethingArt.event("abyss.se_evil9"), 0.8F, 1));
        }
        if (scare >= 0 && now - scare > SCARE_MS + FOCUS_MS) {
            scare = -1;
        }
        FIGURES.values().removeIf(f -> f.mode == StalkerPayload.VANISH ? now - f.since > VANISH_MS : now - f.told > FORGOTTEN_MS);
        if (full >= 0 && now - full > 6000) {
            full = -1;
        }
        // (And at the edge of the hole in BASIL's house: BasilHoleClient.)
        float lure = BasilHoleClient.fear(), toward = Math.max(told, lure);
        fear += (toward - fear) * 0.1F;
        if (Math.abs(toward - fear) < 0.003F) {
            fear = toward;
        }
        boolean heard = met || lure > 0;
        if (heard && fear > 0.03F && (heart == null || heart.isStopped() || !mc.getSoundManager().isActive(heart))) {
            heart = new SomethingArt.Loop(ModSounds.LOW_HEALTH_HEARTBEAT.get(), () -> (met || BasilHoleClient.fear() > 0) && fear > 0.03F ? Math.min(1, 0.15F + fear) : 0,
                    () -> 0.85F + 0.45F * fear);
            mc.getSoundManager().play(heart);
        }
        if (heard && fear > 0.25F && (hum == null || hum.isStopped() || !mc.getSoundManager().isActive(hum))) {
            hum = new SomethingArt.Loop(SomethingArt.event("something.amb_kettle"), () -> (met || BasilHoleClient.fear() > 0) && fear > 0.25F ? (fear - 0.25F) * 1.1F : 0,
                    () -> 0.8F + 0.3F * fear);
            mc.getSoundManager().play(hum);
        }
        // Past most of the way, now and then an eye, all of the screen, gone at once.
        if (fear > 0.7F && full < 0 && flash < 0 && mc.level.random.nextFloat() < (fear - 0.7F) * 0.06F) {
            flash = now;
            if (met) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SomethingArt.event("something.se.ba_something_engulf"), 1.8F, 0.25F));
            }
        }
        if (flash >= 0 && now - flash > 140) {
            flash = -1;
        }
    }

    // ---------------------------------------------------------------- taken

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (full >= 0 || focusing()) {
            var input = event.getInput();
            input.forwardImpulse = input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (full >= 0 || focusing()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    /** Its eyes held on it, they are also drawn closer. */
    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        zoom += ((focusing() ? 0.32F : 1) - zoom) * 0.1F;
        if (Math.abs(zoom - 1) > 0.002F) {
            event.setFOV(event.getFOV() * zoom);
        }
    }

    /** Taken, or looking at it for the first time, its eyes go to SOMETHING's. */
    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        Figure figure = full < 0 && !focusing() || mc.player == null ? null : FIGURES.get(mc.player.getId());
        if (figure == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 to = where(figure, mc, Util.getMillis()).add(0, figure.tall * 0.72, 0).subtract(mc.player.getEyePosition(partial));
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        float k = Math.min(1, event.getPartialTick().getRealtimeDeltaTicks() * 0.35F);
        mc.player.setYRot(mc.player.getYRot() + Mth.wrapDegrees(yaw - mc.player.getYRot()) * k);
        mc.player.setXRot(mc.player.getXRot() + (Mth.clamp(pitch, -60, 60) - mc.player.getXRot()) * k);
        mc.player.yRotO = mc.player.getYRot();
        mc.player.xRotO = mc.player.getXRot();
    }

    /** Where it is drawn: coming at its OMORI, from twice as far. */
    private static Vec3 where(Figure figure, Minecraft mc, long now) {
        if (figure.mode != StalkerPayload.LUNGE || mc.player == null) {
            return figure.at;
        }
        float k = Mth.clamp((now - figure.since - LUNGE_AT) / (float) LUNGE_MS, 0, 1);
        Vec3 away = figure.at.subtract(mc.player.position()).multiply(1, 0, 1);
        // (In: first as far again, then on it.)
        return figure.at.add(away.scale(1 - 1.6 * k * k * k));
    }

    // ---------------------------------------------------------------- seen

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || FIGURES.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        long now = Util.getMillis();
        RenderType type = RenderType.entityTranslucent(SomethingArt.SHEET);
        for (Figure figure : FIGURES.values()) {
            long t = now - figure.since;
            boolean going = figure.mode == StalkerPayload.VANISH;
            int column, row;
            if (going || t < FORM_MS) {
                int i = Mth.clamp((int) ((going ? VANISH_MS - t : t) * SomethingArt.FORMING.length / (going ? VANISH_MS : FORM_MS)),
                        0, SomethingArt.FORMING.length - 1);
                column = SomethingArt.FORMING[i][0];
                row = SomethingArt.FORMING[i][1];
            } else {
                column = figure.mode == StalkerPayload.LUNGE ? SomethingArt.walking(now * 2) : 1;
                row = 0;
            }
            float tall = figure.tall, shake = 0.012F;
            if (figure.mode == StalkerPayload.LUNGE) {
                float k = Mth.clamp((t - LUNGE_AT) / (float) LUNGE_MS, 0, 1);
                tall *= 1 + 0.35F * k;
                shake = 0.02F + 0.08F * k;
            }
            VertexConsumer out = buffers.getBuffer(type);
            pose.pushPose();
            SomethingArt.facing(pose, camera, where(figure, mc, now));
            // (Never quite still.)
            pose.translate(Mth.sin(now * 0.09F) * shake, 0.03F + 0.03F * Mth.sin(now / 430F), 0);
            SomethingArt.figure(out, pose, column, row, tall, 1);
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER, SomethingStalkerClient::render);
        event.registerAboveAll(SCARE_LAYER, SomethingStalkerClient::renderScare);
    }

    /** The scream of the first look: a flash, its face rushing at OMORI, gone. */
    private static void renderScare(GuiGraphics graphics, DeltaTracker delta) {
        long since = scare < 0 ? -1 : Util.getMillis() - scare;
        if (since < 0 || since >= SCARE_MS) {
            return;
        }
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        screamedFrames++;
        if (since < 50) {
            graphics.fill(0, 0, w, h, 0xFFFFFFFF);
            return;
        }
        graphics.fill(0, 0, w, h, 0xFF000000);
        float k = since / (float) SCARE_MS, scale = h / (float) FACE_H * Mth.lerp(k * k, 3.0F, 6.5F), shake = h * 0.03F;
        graphics.pose().pushPose();
        graphics.pose().translate(w / 2F + shake * Mth.sin(since / 9F), h / 2F + shake * Mth.cos(since / 7F), 0);
        graphics.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        graphics.blit(FACE, -FACE_EYE_X, -FACE_EYE_Y, 0, 0, FACE_W, FACE_H, FACE_W, FACE_H);
        graphics.pose().popPose();
    }

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (fear <= 0.005F) {
            return;
        }
        long now = Util.getMillis();
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float dx = 0, dy = 0;
        if (full >= 0 || fear > 0.85F) {
            float hard = (full >= 0 ? 0.022F : (fear - 0.85F) * 0.06F) * h;
            dx = hard * (Mth.sin(now / 11F) + 0.6F * Mth.sin(now / 7.3F));
            dy = hard * (Mth.cos(now / 9.1F) + 0.5F * Mth.sin(now / 5.7F));
        }
        graphics.fill(0, 0, w, h, Math.round(fear * (0.45F + 0.3F * fear) * 255) << 24);
        // OMORI's eyes in the dark, closing in, turning a little.
        float scale = Mth.lerp(fear, 1.75F, 1.02F) * Math.max(w / (float) EYES_W, h / (float) EYES_H);
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(w / 2F + dx, h / 2F + dy, 0);
        graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(3.5F * Mth.sin(now / 2100F)));
        graphics.pose().scale(scale, scale, 1);
        graphics.setColor(1, 1, 1, Math.min(1, fear * 1.15F));
        graphics.blit(EYES, -EYES_W / 2, -EYES_H / 2, 0, 0, EYES_W, EYES_H, EYES_W, EYES_H);
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
        if (flash >= 0) {
            graphics.setColor(1, 1, 1, 0.6F);
            float cover = Math.max(w / (float) EYE_W, h / (float) EYE_H);
            graphics.pose().pushPose();
            graphics.pose().translate(w / 2F, h / 2F, 0);
            graphics.pose().scale(cover, cover, 1);
            graphics.blit(EYE, -EYE_W / 2, -EYE_H / 2, 0, 0, EYE_W, EYE_H, EYE_W, EYE_H);
            graphics.pose().popPose();
            graphics.setColor(1, 1, 1, 1);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        FIGURES.clear();
        told = fear = 0;
        full = flash = scare = -1;
        met = false;
        zoom = 1;
    }
}
