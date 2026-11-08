package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.deepwell.DeepWell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Going into the sea off NORTH COAST (deepwell/DeepWell.startDive: "fx:dive:..."), as this client sees it: OMORI hops
 * forward off where it stands and falls into the water, sinking under it ("Mari?", following it, after it); where each
 * goes in, a splash: a crown of water going up and coming down (textures/deepwell/splash.png), rings spreading on the sea
 * (ripple.png), its drops flying (Minecraft's splash, heard from the server). The one going in sees it from a little behind
 * and over itself (a camera of its own), then the screen goes the sea's blue, and it is down in the DEEP WELL
 * (DeepWellClient.cameIn brings the screen back from that blue). Meanwhile it doesn't move.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class DeepWellDive {

    static final ResourceLocation SPLASH = OmoriSprites.rl("textures/deepwell/splash.png"), RIPPLE = OmoriSprites.rl("textures/deepwell/ripple.png");
    /** Its frames: the splash's (48 x 48, 6 of them, 100 ms each), the ripples' (64 x 64, 4, 200 ms each). */
    private static final int SPLASH_FRAMES = 6, SPLASH_MS = 100, RIPPLE_FRAMES = 4, RIPPLE_MS = 200;
    private static final float PIXEL = 1 / 16F;
    /** Hopping in from (ticks into it), how high the hop goes (blocks). */
    private static final int HOP_FROM = 4;
    private static final float HOP_UP = 0.9F;
    /** The sea's blue the screen goes (DeepWellClient.cameIn's). */
    private static final int BLUE = 0x2A2EA8;

    /** Someone going in: who, when (this client's game time), from where, where it splashes; "Mari?" with it (or not). */
    private record Diver(int entity, long start, Vec3 from, Vec3 splash, int mari, @Nullable Vec3 mariFrom, @Nullable Vec3 mariSplash) {
    }

    /** A splash going on: where, since when (ms). */
    private record Splash(Vec3 at, long start) {
    }

    private static final List<Diver> DIVERS = new ArrayList<>();
    private static final List<Splash> SPLASHES = new ArrayList<>();
    /** This client's own going in (the camera, the blue, no moving), or null. */
    @Nullable
    private static Diver mine;

    private DeepWellDive() {
    }

    /** "fx:dive:&lt;entity&gt;:&lt;mari or -1&gt;:x:y:z[:mari x:mari z]". */
    static void start(String fx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        String[] p = fx.split(":");
        int id = Integer.parseInt(p[2]), mariId = Integer.parseInt(p[3]);
        Vec3 splash = new Vec3(Double.parseDouble(p[4]), Double.parseDouble(p[5]), Double.parseDouble(p[6]));
        Vec3 mariSplash = p.length > 8 ? new Vec3(Double.parseDouble(p[7]), splash.y, Double.parseDouble(p[8])) : null;
        Entity who = mc.level.getEntity(id), mari = mariId >= 0 ? mc.level.getEntity(mariId) : null;
        Diver diver = new Diver(id, mc.level.getGameTime(), who == null ? splash : who.position(), splash, mari == null ? -1 : mariId,
                mari == null ? null : mari.position(), mari == null ? null : mariSplash);
        DIVERS.removeIf(d -> d.entity == id);
        DIVERS.add(diver);
        if (mc.player != null && id == mc.player.getId()) {
            mine = diver;
            // Seen from a little behind and over it, looking at where it goes in.
            Vec3 ahead = splash.subtract(diver.from).multiply(1, 0, 1);
            ahead = ahead.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : ahead.normalize();
            Vec3 eye = mc.player.getEyePosition();
            Vec3 camFrom = eye.subtract(ahead.scale(4.2)).add(0, 1.9, 0), camTo = eye.subtract(ahead.scale(3.4)).add(0, 2.4, 0);
            ForestStoryClient.cinematic(camFrom, null, camTo, eye.add(ahead.scale(0.8)), splash.add(0, -0.6, 0), DeepWell.DIVE_TICKS * 50L);
        }
    }

    /** Where someone going in is drawn now ({@code t}: ticks into it): hopping in, then under the water, deeper and deeper. */
    private static Vec3 path(Vec3 from, Vec3 splash, float t, int splashAt) {
        int hopFrom = splashAt - (DeepWell.SPLASH_AT - HOP_FROM);
        if (t < hopFrom) {
            // (Getting ready: a little dip.)
            return from.add(0, -0.12 * Math.sin(Math.PI * t / hopFrom), 0);
        }
        if (t < splashAt) {
            float s = (t - hopFrom) / (splashAt - hopFrom);
            return from.lerp(splash, s).add(0, HOP_UP * Math.sin(Math.PI * s) - 0.3 * s * s, 0);
        }
        float under = t - splashAt;
        return splash.add(0, -0.3 - 0.22 * under - 0.012 * under * under, 0);
    }

    /** Drawn where it is going in (its body, wherever it really stands meanwhile). */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (DIVERS.isEmpty()) {
            return;
        }
        Entity e = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick();
        for (Diver d : DIVERS) {
            Vec3 at;
            float t = mc.level == null ? 0 : mc.level.getGameTime() - d.start + partial;
            if (e.getId() == d.entity) {
                at = path(d.from, d.splash, t, DeepWell.SPLASH_AT);
            } else if (e.getId() == d.mari && d.mariFrom != null && d.mariSplash != null) {
                at = path(d.mariFrom, d.mariSplash, t, DeepWell.SPLASH_AT + DeepWell.MARI_AFTER);
            } else {
                continue;
            }
            Vec3 drawn = e.getPosition(partial);
            event.getPoseStack().translate(at.x - drawn.x, at.y - drawn.y, at.z - drawn.z);
            return;
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || DIVERS.isEmpty() && SPLASHES.isEmpty()) {
            return;
        }
        long now = mc.level.getGameTime();
        for (int i = DIVERS.size() - 1; i >= 0; i--) {
            Diver d = DIVERS.get(i);
            long t = now - d.start;
            if (t == DeepWell.SPLASH_AT) {
                splash(mc, d.splash);
            }
            if (d.mariSplash != null && t == DeepWell.SPLASH_AT + DeepWell.MARI_AFTER) {
                splash(mc, d.mariSplash);
            }
            if (d == mine && t >= DeepWell.DIVE_TICKS - 1 && ForestStoryClient.cinematicForTests()) {
                // (Back in its head just before it is down there: the screen all blue by then.)
                ForestStoryClient.endCinematic();
            }
            if (t > DeepWell.DIVE_TICKS + 40 || t < 0) {
                DIVERS.remove(i);
                if (d == mine) {
                    mine = null;
                }
            }
        }
        SPLASHES.removeIf(s -> net.minecraft.Util.getMillis() - s.start > Math.max(SPLASH_FRAMES * SPLASH_MS, RIPPLE_FRAMES * RIPPLE_MS));
    }

    /** Something falls into the sea there: its crown of water, its rings, its drops. */
    private static void splash(Minecraft mc, Vec3 at) {
        SPLASHES.add(new Splash(at, net.minecraft.Util.getMillis()));
        if (mc.level == null) {
            return;
        }
        var random = mc.level.getRandom();
        for (int i = 0; i < 40; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * 0.9;
            mc.level.addParticle(ParticleTypes.SPLASH, at.x + Math.cos(a) * r, at.y + 0.15, at.z + Math.sin(a) * r,
                    Math.cos(a) * 0.15, 0.25 + random.nextDouble() * 0.3, Math.sin(a) * 0.15);
        }
        for (int i = 0; i < 12; i++) {
            mc.level.addParticle(ParticleTypes.FALLING_WATER, at.x + random.nextGaussian() * 0.6, at.y + 1.2 + random.nextDouble() * 1.5,
                    at.z + random.nextGaussian() * 0.6, 0, 0, 0);
        }
    }

    /** Its splashes: a crown of water turned to the camera (round its upright), rings lying on the sea. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || SPLASHES.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        long now = net.minecraft.Util.getMillis();
        RenderType rings = RenderType.entityTranslucent(RIPPLE);
        VertexConsumer out = buffers.getBuffer(rings);
        for (Splash s : SPLASHES) {
            int frame = (int) ((now - s.start) / RIPPLE_MS);
            if (frame >= RIPPLE_FRAMES) continue;
            float u0 = frame / (float) RIPPLE_FRAMES, u1 = (frame + 1) / (float) RIPPLE_FRAMES, r = 64 * PIXEL / 2;
            float x = (float) (s.at.x - cam.x), y = (float) (s.at.y + 0.03 - cam.y), z = (float) (s.at.z - cam.z);
            vertex(out, pose, x - r, y, z - r, u0, 0);
            vertex(out, pose, x - r, y, z + r, u0, 1);
            vertex(out, pose, x + r, y, z + r, u1, 1);
            vertex(out, pose, x + r, y, z - r, u1, 0);
        }
        buffers.endBatch(rings);
        RenderType crown = RenderType.entityCutoutNoCull(SPLASH);
        out = buffers.getBuffer(crown);
        for (Splash s : SPLASHES) {
            int frame = (int) ((now - s.start) / SPLASH_MS);
            if (frame >= SPLASH_FRAMES) continue;
            float u0 = frame / (float) SPLASH_FRAMES, u1 = (frame + 1) / (float) SPLASH_FRAMES, w = 48 * PIXEL * 1.2F;
            double dx = s.at.x - cam.x, dz = s.at.z - cam.z, len = Math.sqrt(dx * dx + dz * dz);
            float ax = len < 1e-4 ? 1 : (float) (-dz / len), az = len < 1e-4 ? 0 : (float) (dx / len);
            float x = (float) dx, y = (float) (s.at.y - 0.25 - cam.y), z = (float) dz, hx = ax * w / 2, hz = az * w / 2;
            vertex(out, pose, x - hx, y + w, z - hz, u0, 0);
            vertex(out, pose, x - hx, y, z - hz, u0, 1);
            vertex(out, pose, x + hx, y, z + hz, u1, 1);
            vertex(out, pose, x + hx, y + w, z + hz, u1, 0);
        }
        buffers.endBatch(crown);
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v) {
        out.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** Going in, it doesn't move (its body is drawn going in meanwhile). */
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (mine == null) {
            return;
        }
        var input = event.getInput();
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    /** The screen going the sea's blue as it sinks under it. */
    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mine == null || mc.level == null) {
            return;
        }
        float t = mc.level.getGameTime() - mine.start + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float from = DeepWell.SPLASH_AT + 6, to = DeepWell.DIVE_TICKS - 2;
        float a = Mth.clamp((t - from) / (to - from), 0, 1);
        if (a > 0) {
            var g = event.getGuiGraphics();
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (a * 255) << 24 | BLUE);
        }
    }

    /** For tests: whether this client is going in now; how many splashes are going on. */
    public static boolean divingForTests() {
        return mine != null;
    }

    public static int splashesForTests() {
        return SPLASHES.size();
    }

    /** Down there now (DeepWellClient.cameIn): whatever was left of its going in, over. */
    static void arrived() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (mine != null && player != null) {
            DIVERS.remove(mine);
        }
        mine = null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        DIVERS.clear();
        SPLASHES.clear();
        mine = null;
    }
}
