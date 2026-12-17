package com.omori.omorimod.client.glitch;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.OrbBurst;
import com.omori.omorimod.client.RedOrbRenderer;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What happens round OMORI while THE ABYSS's red sphere is drawn into it (client/AbyssScenes; the user's, 2026-12-17: "que
 * omori este mas bien inmutado por el estar absorbiendo la esfera con effectos de glitch ocurriendo a su alrededor"): it
 * stands there, unmoved (client/FollowUpMotion.absorb), and everything about it goes wrong, more and more as the pieces go
 * in, worst as the last of them does, then in fits, and over at once:
 * <ul>
 *     <li>the mod's glitch curtains (GLITCH RIFTS', textures/headspace/glitch_trace.png) standing up out of the floor round
 *     it, low before it: it is always seen;</li>
 *     <li>the air torn: bars and squares of red, cyan, magenta, white and black, some of Minecraft's missing texture,
 *     jumping about it on a grid of pixels, none over it;</li>
 *     <li>the floor the same, under its feet and round them;</li>
 *     <li>itself where it is not: red and cyan, torn in slices, off to its sides and back, for a moment at a time.</li>
 * </ul>
 * Where each thing is, is a matter of the moment alone (a new one every {@link #MOMENT_MS}).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class AbsorbGlitch {

    /** How long it goes on after the last of the sphere is in (ms, at its scene's pace). */
    public static final int AFTER_MS = 1150;
    private static final int MOMENT_MS = 55, CURTAINS = 15, BARS = 46, PATCHES = 26, FRAMES = 16;
    private static final int[] COLORS = {0xFFFF2344, 0xFF22EEFF, 0xFFFF2344, 0xFF22EEFF, 0xFFFF22DC, 0xFFFFFFFF, 0xFF08080C, 0xFF08080C};
    private static final ResourceLocation TRACE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/glitch_trace.png");
    private static final RenderType CURTAIN = RenderType.entityTranslucent(TRACE);
    private static final Vector3f UP = new Vector3f(0, 1, 0);

    private static final CutConsumer CUT = new CutConsumer();
    private static final Seen SEEN = new Seen();

    /** For tests: how bad it is now (0 to 1); how many things of it were drawn in the last frame; how many of its ghosts in all. */
    public static float forceForTests;
    public static int drawnForTests, ghostsForTests;

    private AbsorbGlitch() {
    }

    /** How bad it is that long (ms) after the sphere began to be absorbed (0: not at all; 1: as bad as it gets). */
    public static float force(float ms) {
        float burst = OrbBurst.CHARGE_MS, first = burst + OrbBurst.HANG_MS + OrbBurst.TAKES_MIN * 0.5F, last = OrbBurst.TOTAL_MS;
        if (ms < 0 || ms >= last + AFTER_MS) {
            return 0;
        }
        if (ms < burst) {
            // (A flicker, before anything has happened to it.)
            return 0.22F * ms / burst;
        }
        if (ms < first) {
            return 0.3F + 0.45F * (float) Math.exp(-(ms - burst) / 90);
        }
        if (ms < last) {
            float t = (ms - first) / (last - first);
            return 0.34F + 0.6F * t * t * (3 - 2 * t);
        }
        float over = (ms - last) / AFTER_MS;
        if (over < 0.2F) {
            return 1;
        }
        // In fits, each shorter and less: 0.2-0.48, 0.58-0.76, 0.88-1.
        return over < 0.48F ? 0.75F : over < 0.58F ? 0.06F : over < 0.76F ? 0.5F : over < 0.88F ? 0.03F : 0.3F;
    }

    private static float h(long seed) {
        seed = (seed ^ seed >>> 33) * 0xFF51AFD7ED558CCDL;
        seed = (seed ^ seed >>> 33) * 0xC4CEB9FE1A85EC53L;
        return (float) ((seed ^ seed >>> 33) >>> 40) / (1 << 24);
    }

    private static float h(long moment, int thing, int what) {
        return h(moment * 1_000_003L + thing * 8191L + what * 131L + 298);
    }

    /** Heard too: now and then, oftener the worse it is. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        float force = force(RedOrbRenderer.since());
        if (force <= 0 || mc.player == null || mc.isPaused()) {
            return;
        }
        var random = mc.player.getRandom();
        if (random.nextFloat() < force * 0.45F) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_GLITCH.get(), 0.5F + random.nextFloat() * 1.1F, 0.25F + 0.45F * force));
        }
        if (random.nextFloat() < force * 0.1F) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_STATIC.get(), 0.8F + random.nextFloat() * 0.6F, 0.35F * force));
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        float ms = RedOrbRenderer.since(), force = force(ms);
        forceForTests = force;
        drawnForTests = 0;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Camera camera = event.getCamera();
        if (force <= 0 || player == null || camera.getEntity() == player && !camera.isDetached()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 at = player.getPosition(partial).subtract(camera.getPosition());
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        long moment = (long) (ms / MOMENT_MS);
        // (Towards whoever looks, along the floor, and to the right as they see it.)
        Vector3f near = new Vector3f((float) -at.x, 0, (float) -at.z);
        if (near.lengthSquared() < 1e-4F) {
            near.set(0, 0, 1);
        }
        near.normalize();
        Vector3f right = new Vector3f(near.z, 0, -near.x);
        ghosts(player, partial, pose, buffers, moment, force, near, right);
        floor(pose, buffers, moment, force);
        curtains(pose, buffers, moment, force, near);
        bars(pose, buffers, moment, force, near, right);
        pose.popPose();
    }

    // ---------------------------------------------------------------- the curtains, the floor, the air

    private static void curtains(PoseStack pose, MultiBufferSource.BufferSource buffers, long moment, float force, Vector3f near) {
        VertexConsumer c = buffers.getBuffer(CURTAIN);
        for (int k = 0; k < CURTAINS; k++) {
            // (Each stays where it is for a few moments, its picture changing at each.)
            long stay = (moment + k * 5L) / 3;
            if (h(stay, k, 1) > 0.15F + 0.85F * force || h(moment, k, 2) < 0.12F) {
                continue;
            }
            float round = (k + h(stay, k, 3)) / CURTAINS * Mth.TWO_PI, far = 0.75F + 1.5F * h(stay, k, 4) * (0.5F + 0.5F * force);
            float x = Mth.cos(round) * far, z = Mth.sin(round) * far, before = (x * near.x + z * near.z) / far;
            float wide = 0.45F + 0.8F * h(stay, k, 5), tall = (0.7F + 1.9F * h(stay, k, 6)) * (0.45F + 0.55F * force);
            if (before > 0.1F) {
                // (Before it: no higher than its shins.)
                tall = Math.min(tall, 0.45F);
            }
            float turned = round + Mth.HALF_PI + (h(stay, k, 7) - 0.5F) * 1.2F, dx = Mth.cos(turned) * wide / 2, dz = Mth.sin(turned) * wide / 2;
            int frame = (int) (h(moment, k, 8) * FRAMES) % FRAMES;
            // (A piece of the picture, as big as its own pixels are: 32 to 2 blocks.)
            float u0 = h(stay, k, 9) * 0.5F, u1 = u0 + Math.min(0.5F, wide / 2), v1 = (frame + 1F) / FRAMES, v0 = v1 - Math.min(1, tall / 2.6F) / FRAMES;
            int color = (int) (255 * (0.6F + 0.4F * force)) << 24 | 0xFFFFFF;
            put(c, pose, x - dx, tall, z - dz, color, u0, v0);
            put(c, pose, x - dx, 0.01F, z - dz, color, u0, v1);
            put(c, pose, x + dx, 0.01F, z + dz, color, u1, v1);
            put(c, pose, x + dx, tall, z + dz, color, u1, v0);
            drawnForTests++;
        }
        buffers.endBatch(CURTAIN);
    }

    /** Patches lying on the floor round its feet: squares on the floor's own pixels. */
    private static void floor(PoseStack pose, MultiBufferSource.BufferSource buffers, long moment, float force) {
        RenderType plain = RenderType.debugQuads();
        VertexConsumer c = buffers.getBuffer(plain);
        Matrix4f m = pose.last().pose();
        for (int k = 0; k < PATCHES; k++) {
            long stay = (moment + k * 3L) / 2;
            if (h(stay, k + 100, 1) > force) {
                continue;
            }
            float round = h(stay, k + 100, 2) * Mth.TWO_PI, far = (0.2F + 1.9F * h(stay, k + 100, 3)) * (0.6F + 0.4F * force);
            boolean along = h(stay, k + 100, 4) < 0.5F;
            float a = pixels(0.12F + 0.8F * h(stay, k + 100, 5)), b = pixels(0.06F + 0.16F * h(stay, k + 100, 6));
            float x = pixels(Mth.cos(round) * far), z = pixels(Mth.sin(round) * far), w = along ? a : b, d = along ? b : a, y = 0.045F + k * 0.0008F;
            int color = COLORS[(int) (h(stay, k + 100, 7) * COLORS.length) % COLORS.length];
            c.addVertex(m, x, y, z).setColor(color);
            c.addVertex(m, x, y, z + d).setColor(color);
            c.addVertex(m, x + w, y, z + d).setColor(color);
            c.addVertex(m, x + w, y, z).setColor(color);
            drawnForTests++;
        }
        buffers.endBatch(plain);
    }

    /** The air torn: bars and squares, upright, facing whoever looks; none of them over OMORI. */
    private static void bars(PoseStack pose, MultiBufferSource.BufferSource buffers, long moment, float force, Vector3f near, Vector3f right) {
        RenderType missing = RenderType.entityCutoutNoCull(MissingTextureAtlasSprite.getLocation()), plain = RenderType.debugQuads();
        Matrix4f m = pose.last().pose();
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer c = buffers.getBuffer(pass == 0 ? plain : missing);
            for (int k = 0; k < BARS; k++) {
                long stay = (moment + k * 7L) / (1 + k % 3);
                if (h(stay, k + 200, 1) > force * 0.85F || (k % 9 == 0) != (pass == 1)) {
                    continue;
                }
                float high = pixels(0.1F + 2.3F * h(stay, k + 200, 2)), aside = (h(stay, k + 200, 3) * 2 - 1) * (0.7F + 1.25F * force);
                float deep = (h(stay, k + 200, 4) * 2 - 1) * 1.2F;
                float w, t;
                if (pass == 1) {
                    w = t = pixels(0.14F + 0.16F * h(stay, k + 200, 5));
                } else {
                    // (Most of them long and thin, some squares.)
                    boolean square = h(stay, k + 200, 6) < 0.3F;
                    w = pixels(square ? 0.07F + 0.12F * h(stay, k + 200, 5) : 0.15F + 0.75F * h(stay, k + 200, 5));
                    t = square ? w : pixels(0.03F + 0.1F * h(stay, k + 200, 7));
                }
                if (deep > -0.25F && Math.abs(aside) < 0.36F + w / 2) {
                    // (Over it: to one side of it instead.)
                    aside = Math.copySign(0.36F + w / 2 + 0.3F * h(stay, k + 200, 8), aside);
                }
                aside = pixels(aside);
                float x = near.x * deep + right.x * aside, z = near.z * deep + right.z * aside, rx = right.x * w / 2, rz = right.z * w / 2;
                if (pass == 1) {
                    put(c, pose, x - rx, high + t, z - rz, -1, 0, 0);
                    put(c, pose, x - rx, high, z - rz, -1, 0, 1);
                    put(c, pose, x + rx, high, z + rz, -1, 1, 1);
                    put(c, pose, x + rx, high + t, z + rz, -1, 1, 0);
                } else {
                    int color = COLORS[(int) (h(stay, k + 200, 9) * COLORS.length) % COLORS.length];
                    c.addVertex(m, x - rx, high + t, z - rz).setColor(color);
                    c.addVertex(m, x - rx, high, z - rz).setColor(color);
                    c.addVertex(m, x + rx, high, z + rz).setColor(color);
                    c.addVertex(m, x + rx, high + t, z + rz).setColor(color);
                }
                drawnForTests++;
            }
            buffers.endBatch(pass == 0 ? plain : missing);
        }
    }

    /** On a grid of Minecraft's own pixels (at least one). */
    private static float pixels(float x) {
        int n = Math.round(x * 16);
        return (n == 0 ? 1 : n) / 16F;
    }

    private static void put(VertexConsumer c, PoseStack pose, float x, float y, float z, int color, float u, float v) {
        c.addVertex(pose.last().pose(), x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0, 1, 0);
    }

    // ---------------------------------------------------------------- itself, where it is not

    /** Red to one side and cyan to the other, behind it, torn: for a moment or two at a time. */
    private static void ghosts(LocalPlayer player, float partial, PoseStack pose, MultiBufferSource.BufferSource buffers, long moment, float force,
                               Vector3f near, Vector3f right) {
        long stay = moment / 2;
        if (h(stay, 300, 1) > force * 0.8F) {
            return;
        }
        SEEN.clear();
        @SuppressWarnings("unchecked")
        EntityRenderer<AbstractClientPlayer> renderer = (EntityRenderer<AbstractClientPlayer>) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer((AbstractClientPlayer) player);
        renderer.render(player, player.getViewYRot(partial), partial, pose, SEEN, LightTexture.FULL_BRIGHT);
        CUT.begin(pose.last().pose());
        CUT.bands(UP, new float[0], 0, -1);
        CUT.spread(0);
        CUT.light(LightTexture.FULL_BRIGHT);
        int ghosts = force > 0.8F ? 4 : 2;
        for (int g = 0; g < ghosts; g++) {
            boolean red = g % 2 == 0;
            float off = (0.07F + (0.12F + 0.5F * (g / 2)) * force * (0.4F + h(stay, 310 + g, 1))) * (red ? -1 : 1), back = 0.12F + 0.16F * g;
            CUT.shift(right.x * off - near.x * back, 0, right.z * off - near.z * back);
            CUT.tint(red ? 1 : 0.1F, red ? 0.14F : 0.95F, red ? 0.26F : 1, 1);
            CUT.drop(g < 2 ? 0 : 0.25F, (int) moment * 31 + g);
            CUT.tears(slices(moment, g, force, right));
            for (Map.Entry<RenderType, Recorder> e : SEEN.types.entrySet()) {
                if (e.getValue().count == 0) {
                    continue;
                }
                CUT.to(buffers.getBuffer(e.getKey()));
                e.getValue().replay(CUT);
                CUT.finish();
                buffers.endBatch(e.getKey());
            }
            ghostsForTests++;
            drawnForTests++;
        }
        CUT.shift(0, 0, 0);
        CUT.tint(1, 1, 1, 1);
        CUT.drop(0, 0);
        CUT.light(-1);
    }

    /** Slices of it slid sideways as whoever looks sees it: from its feet up, one after the other, some left where they are. */
    private static float[][] slices(long moment, int ghost, float force, Vector3f right) {
        float[][] out = new float[6][];
        int n = 0;
        float y = 0;
        for (int k = 0; k < 24 && y < 2 && n < out.length; k++) {
            float tall = 0.08F + 0.3F * h(moment, 320 + ghost * 30 + k, 1);
            if (h(moment, 320 + ghost * 30 + k, 2) < 0.5F) {
                float slid = (h(moment, 320 + ghost * 30 + k, 3) * 2 - 1) * 0.55F * force;
                out[n++] = new float[]{y, y + tall, right.x * slid, right.z * slid};
            }
            y += tall;
        }
        return Arrays.copyOf(out, n);
    }

    /** What a thing is drawn with, kept (only what has an entity's vertices): to be drawn again, otherwise. */
    private static final class Seen implements MultiBufferSource {
        private final Map<RenderType, Recorder> types = new LinkedHashMap<>();
        private final Recorder nowhere = new Recorder();

        void clear() {
            types.clear();
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            if (type.format() != DefaultVertexFormat.NEW_ENTITY || type.mode() != VertexFormat.Mode.QUADS) {
                nowhere.count = 0;
                return nowhere;
            }
            return types.computeIfAbsent(type, t -> new Recorder());
        }
    }

    private static final class Recorder implements VertexConsumer {
        private static final int SIZE = 12;
        private float[] v = new float[SIZE * 1024];
        private int count;

        void replay(VertexConsumer out) {
            for (int i = 0; i + 3 < count; i += 4) {
                for (int k = i * SIZE; k < (i + 4) * SIZE; k += SIZE) {
                    out.addVertex(v[k], v[k + 1], v[k + 2]).setColor((int) v[k + 3], (int) v[k + 4], (int) v[k + 5], (int) v[k + 6]).setUv(v[k + 7], v[k + 8])
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(v[k + 9], v[k + 10], v[k + 11]);
                }
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if ((count + 1) * SIZE > v.length) {
                v = Arrays.copyOf(v, v.length * 2);
            }
            int k = count++ * SIZE;
            v[k] = x;
            v[k + 1] = y;
            v[k + 2] = z;
            v[k + 3] = v[k + 4] = v[k + 5] = v[k + 6] = 255;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return set(3, r, g, b, a);
        }

        @Override
        public VertexConsumer setUv(float u, float w) {
            return set(7, u, w);
        }

        @Override
        public VertexConsumer setUv1(int u, int w) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int w) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return set(9, x, y, z);
        }

        private VertexConsumer set(int from, float... values) {
            System.arraycopy(values, 0, v, (count - 1) * SIZE + from, values.length);
            return this;
        }
    }
}
