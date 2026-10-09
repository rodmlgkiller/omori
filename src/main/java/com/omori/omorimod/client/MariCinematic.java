package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.MariCinematicPayload;
import com.omori.omorimod.network.WhiteSpaceActionPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * MARI at the playground (see headspace/MariStory): OMORI walks on by itself while its eyes turn to the picnic, where
 * MARI's picture stands; "Mari joined the game" in its chat only; the picture breaks up for 5 s into the others' (the
 * other glitched drawings, her body with the party's faces, their sprites, SOMETHING) with OMORI's glitch sounds, the
 * music stopped, the camera shaking and the colours draining; then it is gone, and "Mari?" stands there.
 * The picture is drawn by HeadspaceAnchorRenderer (the picnic's part of the map).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class MariCinematic {

    private static final ResourceLocation PICTURE = OmoriSprites.rl("textures/mari/picture.png");
    private static final ResourceLocation GLITCH = OmoriSprites.rl("textures/mari/glitch.png");
    private static final int GLITCH_FRAMES = 21;
    private static final ResourceLocation DESATURATE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "shaders/post/mari_desaturate.json");
    /** The picture: 180 x 360, this tall (blocks). */
    private static final float HEIGHT = 2.7F, WIDTH = HEIGHT / 2;
    /** Its steps (ticks). */
    private static final int WALK = 70, FADE_IN = 45, JOINED = 100, BREAK = 120, GONE = BREAK + 100, END = GONE + 35;

    /** Whether OMORI walks on by itself now (MovementInputUpdateEvent). */
    private static boolean walking;

    /** Ticks since it started, or -1. */
    private static int tick = -1;
    @Nullable
    private static Vec3 at;
    private static float yaw0, pitch0;
    private static final Random RANDOM = new Random();
    /** The glitch frame shown (-1: her picture), how far it is pushed aside. */
    private static int frame = -1;
    private static float jitter, stretch = 1;
    @Nullable
    private static PostChain desaturate;
    private static int chainW, chainH;

    static {
        MariCinematicPayload.clientHandler = payload -> start(new Vec3(payload.x(), payload.y(), payload.z()));
    }

    private MariCinematic() {
    }

    /** For tests (and its speed). */
    public static float speed = 1;

    static void start(Vec3 where) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        at = where;
        tick = 0;
        frame = -1;
        yaw0 = mc.player.getYRot();
        pitch0 = mc.player.getXRot();
        mc.setScreen(new Watching());
    }

    /** Whether it plays (the music is off while the picture breaks). */
    public static boolean silent() {
        return tick >= BREAK && tick < END;
    }

    public static boolean running() {
        return tick >= 0;
    }

    /** Her picture's place (blocks, the world's), while it shows; else null. */
    @Nullable
    public static Vec3 picture() {
        return tick >= WALK && tick < GONE ? at : null;
    }

    /**
     * The picture, drawn at (x, y, z) of the pose (its feet), turned to the camera at cameraYaw (radians, atan2 of the
     * camera from it).
     */
    static void drawPicture(MultiBufferSource buffers, PoseStack pose, float x, float y, float z, float toCamera) {
        float alpha = Mth.clamp((tick - WALK) / (float) FADE_IN, 0, 1);
        ResourceLocation texture = frame < 0 ? PICTURE : GLITCH;
        float u0 = frame < 0 ? 0 : frame / (float) GLITCH_FRAMES, u1 = frame < 0 ? 1 : (frame + 1) / (float) GLITCH_FRAMES;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(com.mojang.math.Axis.YP.rotation(toCamera));
        Matrix4f m = pose.last().pose();
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(texture));
        float w = WIDTH * stretch / 2, dx = jitter;
        int color = Math.round(alpha * 255) << 24 | 0xFFFFFF;
        vertex(c, pose, m, dx - w, HEIGHT, u0, 0, color);
        vertex(c, pose, m, dx - w, 0, u0, 1, color);
        vertex(c, pose, m, dx + w, 0, u1, 1, color);
        vertex(c, pose, m, dx + w, HEIGHT, u1, 0, color);
        pose.popPose();
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int color) {
        c.addVertex(m, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 0, 1);
    }

    /** Each client tick while it plays (the screen's). */
    private static void step() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || at == null) {
            stop();
            return;
        }
        // Walking on, its eyes turning slowly to her picture.
        Vec3 eye = player.getEyePosition();
        Vec3 to = at.add(0, HEIGHT * 0.6, 0).subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        // (Walking in first, past the way's ledges; turning after.)
        float t = Mth.clamp((tick - 20) / 80F, 0, 1), ease = t * t * (3 - 2 * t);
        player.setYRot(yaw0 + Mth.wrapDegrees(yaw - yaw0) * ease);
        player.setXRot(Mth.lerp(ease, pitch0, pitch));
        player.setYHeadRot(player.getYRot());
        walking = tick < WALK && Math.hypot(to.x, to.z) > 7;
        if (tick == JOINED) {
            // Only in its own chat.
            mc.gui.getChat().addMessage(Component.translatable("multiplayer.player.joined", "Mari").withStyle(ChatFormatting.YELLOW));
        }
        if (tick == BREAK) {
            mc.getMusicManager().stopPlaying();
            sound(ModSounds.MARI_DISTORT.get(), 1);
            sound(ModSounds.MARI_STATIC.get(), 1);
            CameraShake.shake((long) ((GONE - BREAK) * 50 / speed), 70, 2.5F, false);
        }
        if (tick >= BREAK && tick < GONE) {
            // Breaking up: another picture every tick or two, pushed and stretched; her own now and then.
            float k = (tick - BREAK) / (float) (GONE - BREAK);
            if (RANDOM.nextInt(2) == 0) {
                frame = RANDOM.nextFloat() < 0.35F - 0.25F * k ? -1 : RANDOM.nextInt(GLITCH_FRAMES);
                jitter = (RANDOM.nextFloat() - 0.5F) * 0.5F * (0.3F + k);
                stretch = 1 + (RANDOM.nextFloat() - 0.5F) * 0.4F * k;
            }
            if (RANDOM.nextInt(4) == 0) {
                sound(ModSounds.MARI_GLITCH.get(), 0.6F + RANDOM.nextFloat() * 0.9F);
            }
            if (tick == BREAK + 50) {
                sound(ModSounds.MARI_STATIC.get(), 0.8F);
            }
        }
        if (tick == GONE) {
            sound(ModSounds.MARI_TV_OFF.get(), 1);
            PacketDistributor.sendToServer(new WhiteSpaceActionPayload(WhiteSpaceActionPayload.Action.MARI_APPEARS));
            frame = -1;
            jitter = 0;
            stretch = 1;
        }
        if (tick >= END) {
            stop();
        }
    }

    private static void sound(net.minecraft.sounds.SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.9F));
    }

    /** How much colour is left: draining while the picture breaks, back after. */
    private static float saturation() {
        if (tick < BREAK) return 1;
        if (tick < GONE) return 1 - (tick - BREAK) / (float) (GONE - BREAK);
        return Mth.clamp((tick - GONE - 10) / 25F, 0, 1);
    }

    static void stop() {
        Minecraft mc = Minecraft.getInstance();
        walking = false;
        tick = -1;
        at = null;
        if (mc.screen instanceof Watching) {
            mc.setScreen(null);
        }
    }

    /** While it plays, OMORI's steps are the cinematic's: on, or still (the player's keys do nothing). */
    @SubscribeEvent
    public static void onMovementInput(net.neoforged.neoforge.client.event.MovementInputUpdateEvent event) {
        if (!running()) {
            return;
        }
        net.minecraft.client.player.Input input = event.getInput();
        input.forwardImpulse = walking ? 1 : 0;
        input.leftImpulse = 0;
        input.up = walking;
        input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
    }

    /** The colours drained (OMORI's screen going grey), over the world, under the HUD. */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        float s = running() ? saturation() : 1;
        if (s >= 0.999F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        try {
            if (desaturate == null) {
                desaturate = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), DESATURATE);
                chainW = chainH = -1;
            }
            int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
            if (w != chainW || h != chainH) {
                desaturate.resize(w, h);
                chainW = w;
                chainH = h;
            }
            desaturate.setUniform("Saturation", s);
            desaturate.process(event.getPartialTick().getGameTimeDeltaTicks());
            mc.getMainRenderTarget().bindWrite(false);
        } catch (Exception e) {
            LogUtils.getLogger().warn("MARI's desaturation", e);
            desaturate = null;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
        if (desaturate != null) {
            desaturate.close();
            desaturate = null;
        }
    }

    /** While it plays: nothing to do but watch (no pause, nothing over the world). */
    public static final class Watching extends Screen {
        private float partial;

        Watching() {
            super(Component.literal("Mari"));
        }

        @Override
        public void tick() {
            // (Faster in tests.)
            partial += speed;
            while (partial >= 1 && tick >= 0) {
                partial -= 1;
                step();
                if (tick >= 0) tick++;
            }
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public boolean shouldCloseOnEsc() {
            return false;
        }

        @Override
        public void removed() {
            // (Closed some other way: it still ends, she still appears.)
            if (tick >= 0 && tick < GONE) {
                PacketDistributor.sendToServer(new WhiteSpaceActionPayload(WhiteSpaceActionPayload.Action.MARI_APPEARS));
                tick = -1;
                at = null;
            }
        }
    }
}
