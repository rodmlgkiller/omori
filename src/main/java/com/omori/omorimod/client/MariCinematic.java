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
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * MARI at the playground (see headspace/MariStory): OMORI walks its way by itself (the same whatever it did, round what
 * is in the way, to where it always stops: MariStory.wayToStop) while its eyes turn to the picnic, where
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
    /** Her picture fading in (ticks) once OMORI stops; not before MIN_WALK (its eyes turning to it meanwhile). */
    private static final int FADE_IN = 45, MIN_WALK = 50;
    /** OMORI walking its way: blocks a tick (as fast as it walks); its eyes on it this far ahead (blocks). */
    private static final double PACE = 0.2158, LOOK_AHEAD = 3;

    /** Ticks since it started, or -1. */
    private static int tick = -1;
    /** Its screen now. */
    @Nullable
    private static Watching watching;
    /** This time's steps (ticks from its start): her picture coming (OMORI stopped), "Mari joined", breaking up, gone, over. */
    private static int appear, joined, breaks, gone, end;
    /** OMORI's way (world x, z pairs: where it was first, where it stops last), how far along each point is (blocks). */
    private static double[] way = new double[2], along = new double[1];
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
        MariCinematicPayload.clientHandler = payload -> start(new Vec3(payload.x(), payload.y(), payload.z()), payload.way());
    }

    private MariCinematic() {
    }

    /** For tests (and its speed). */
    public static float speed = 1;

    static void start(Vec3 where, List<Double> wayXZ) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        at = where;
        int points = Math.max(1, wayXZ.size() / 2);
        way = new double[2 * points];
        along = new double[points];
        for (int i = 0; i < points; i++) {
            // (From where it really is: a moment on from where the server saw it.)
            way[2 * i] = i == 0 || wayXZ.size() < 2 ? mc.player.getX() : wayXZ.get(2 * i);
            way[2 * i + 1] = i == 0 || wayXZ.size() < 2 ? mc.player.getZ() : wayXZ.get(2 * i + 1);
            along[i] = i == 0 ? 0 : along[i - 1] + Math.hypot(way[2 * i] - way[2 * i - 2], way[2 * i + 1] - way[2 * i - 1]);
        }
        appear = Math.max(MIN_WALK, Mth.ceil(along[points - 1] / PACE));
        joined = appear + 30;
        breaks = appear + 50;
        gone = breaks + 100;
        end = gone + 35;
        tick = 0;
        frame = -1;
        yaw0 = mc.player.getYRot();
        pitch0 = mc.player.getXRot();
        watching = new Watching();
        mc.setScreen(watching);
    }

    /** Whether it plays (the music is off while the picture breaks). */
    public static boolean silent() {
        return tick >= breaks && tick < end;
    }

    public static boolean running() {
        return tick >= 0;
    }

    /** For tests: where OMORI's way ends (world x, z), or null if none plays. */
    @Nullable
    public static double[] stopForTests() {
        return running() ? wayAt(Double.MAX_VALUE) : null;
    }

    /** Her picture's place (blocks, the world's), while it shows; else null. */
    @Nullable
    public static Vec3 picture() {
        return tick >= appear && tick < gone ? at : null;
    }

    /** How far along its way OMORI has walked by tick t (blocks). */
    private static double walked(float t) {
        return Math.min(along[along.length - 1], Math.max(0, t) * PACE);
    }

    /** Where OMORI is s blocks along its way (world x, z): at its end past that. */
    private static double[] wayAt(double s) {
        int n = along.length;
        for (int i = 1; i < n; i++) {
            if (s <= along[i] || i == n - 1) {
                double k = along[i] > along[i - 1] ? Mth.clamp((s - along[i - 1]) / (along[i] - along[i - 1]), 0, 1) : 1;
                return new double[]{Mth.lerp(k, way[2 * i - 2], way[2 * i]), Mth.lerp(k, way[2 * i - 1], way[2 * i + 1])};
            }
        }
        return new double[]{way[0], way[1]};
    }

    /** Which way its way's last stretch goes (degrees), or {@code otherwise} if it has none. */
    private static float lastHeading(float otherwise) {
        int n = along.length;
        double dx = n < 2 ? 0 : way[2 * n - 2] - way[2 * n - 4], dz = n < 2 ? 0 : way[2 * n - 1] - way[2 * n - 3];
        return dx * dx + dz * dz > 1e-4 ? yaw(dx, dz) : otherwise;
    }

    private static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /**
     * The picture, drawn at (x, y, z) of the pose (its feet), turned to the camera at cameraYaw (radians, atan2 of the
     * camera from it).
     */
    static void drawPicture(MultiBufferSource buffers, PoseStack pose, float x, float y, float z, float toCamera) {
        float alpha = Mth.clamp((tick - appear) / (float) FADE_IN, 0, 1);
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
        if (tick == appear) {
            // (Stopped at its way's end, even if something was in the way.)
            double[] stop = wayAt(Double.MAX_VALUE);
            if (Math.hypot(stop[0] - player.getX(), stop[1] - player.getZ()) > 0.5) {
                player.setPos(stop[0], player.getY(), stop[1]);
            }
        }
        if (tick == joined) {
            // Only in its own chat.
            mc.gui.getChat().addMessage(Component.translatable("multiplayer.player.joined", "Mari").withStyle(ChatFormatting.YELLOW));
        }
        if (tick == breaks) {
            mc.getMusicManager().stopPlaying();
            sound(ModSounds.MARI_DISTORT.get(), 1);
            sound(ModSounds.MARI_STATIC.get(), 1);
            CameraShake.shake((long) ((gone - breaks) * 50 / speed), 70, 2.5F, false);
        }
        if (tick >= breaks && tick < gone) {
            // Breaking up: another picture every tick or two, pushed and stretched; her own now and then.
            float k = (tick - breaks) / (float) (gone - breaks);
            if (RANDOM.nextInt(2) == 0) {
                frame = RANDOM.nextFloat() < 0.35F - 0.25F * k ? -1 : RANDOM.nextInt(GLITCH_FRAMES);
                jitter = (RANDOM.nextFloat() - 0.5F) * 0.5F * (0.3F + k);
                stretch = 1 + (RANDOM.nextFloat() - 0.5F) * 0.4F * k;
            }
            if (RANDOM.nextInt(4) == 0) {
                sound(ModSounds.MARI_GLITCH.get(), 0.6F + RANDOM.nextFloat() * 0.9F);
            }
            if (tick == breaks + 50) {
                sound(ModSounds.MARI_STATIC.get(), 0.8F);
            }
        }
        if (tick == gone) {
            sound(ModSounds.MARI_TV_OFF.get(), 1);
            PacketDistributor.sendToServer(new WhiteSpaceActionPayload(WhiteSpaceActionPayload.Action.MARI_APPEARS));
            frame = -1;
            jitter = 0;
            stretch = 1;
        }
        if (tick >= end) {
            stop();
        }
    }

    private static void sound(net.minecraft.sounds.SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.9F));
    }

    /** How much colour is left: draining while the picture breaks, back after. */
    private static float saturation() {
        if (tick < breaks) return 1;
        if (tick < gone) return 1 - (tick - breaks) / (float) (gone - breaks);
        return Mth.clamp((tick - gone - 10) / 25F, 0, 1);
    }

    static void stop() {
        Minecraft mc = Minecraft.getInstance();
        tick = -1;
        at = null;
        if (mc.screen instanceof Watching) {
            mc.setScreen(null);
        }
    }

    /**
     * While it plays, OMORI's steps are the cinematic's (the player's keys do nothing): along its way as fast as it
     * walks, then still at its end. Its motion each tick just what takes it to its way's next step, so it walks there
     * (stepping, its view bobbing) and nowhere else.
     */
    @SubscribeEvent
    public static void onMovementInput(net.neoforged.neoforge.client.event.MovementInputUpdateEvent event) {
        if (!running()) {
            return;
        }
        net.minecraft.client.player.Input input = event.getInput();
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        net.minecraft.world.entity.player.Player player = event.getEntity();
        double[] to = wayAt(walked(tick));
        player.setSprinting(false);
        player.setDeltaMovement(to[0] - player.getX(), player.getDeltaMovement().y, to[1] - player.getZ());
    }

    /** Its eyes, frame by frame: on where it walks (a little ahead along its way), turning slowly to her picture as it stops. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!running() || at == null || player == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        // (As drawn: OMORI between where it was a tick ago and where it is now.)
        float t = Math.max(0, tick - 1 + partial);
        Vec3 to = at.add(0, HEIGHT * 0.6, 0).subtract(player.getEyePosition(partial));
        float pictureYaw = yaw(to.x, to.z), picturePitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        double s = walked(t);
        double[] here = wayAt(s), ahead = wayAt(s + LOOK_AHEAD);
        float heading = Math.hypot(ahead[0] - here[0], ahead[1] - here[1]) > 0.1 ? yaw(ahead[0] - here[0], ahead[1] - here[1])
                : lastHeading(pictureYaw);
        float k = ease((t - 20) / (appear + 10F)), settle = ease(t / 15);
        float wantYaw = heading + Mth.wrapDegrees(pictureYaw - heading) * k, wantPitch = Mth.lerp(k, 0, picturePitch);
        float yaw = yaw0 + Mth.wrapDegrees(wantYaw - yaw0) * settle, pitch = Mth.lerp(settle, pitch0, wantPitch);
        player.setYRot(yaw);
        player.yRotO = yaw;
        player.setXRot(pitch);
        player.xRotO = pitch;
        player.setYHeadRot(yaw);
        player.yHeadRotO = yaw;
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
            // (Closed some other way: it still ends, she still appears. Not an older one's, replaced by this one.)
            if (watching == this && tick >= 0 && tick < gone) {
                PacketDistributor.sendToServer(new WhiteSpaceActionPayload(WhiteSpaceActionPayload.Action.MARI_APPEARS));
                tick = -1;
                at = null;
            }
        }
    }
}
