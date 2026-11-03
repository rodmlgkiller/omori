package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.item.LostDataItem;
import com.omori.omorimod.mixin.client.MusicManagerAccessor;
import com.omori.omorimod.mixin.client.SoundEngineAccessor;
import com.omori.omorimod.mixin.client.SoundManagerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * PYREFLY FOREST's glitch foci (HsMap.foci, tools/headspace/Foci.java): where its heights didn't come through (its cliffs
 * still lying flat), and a few places anywhere, it glitches as it does where it goes on into what isn't there yet
 * (ForestGlitchTraces), once "Mari?" has appeared: a knot of its glitch curtains flickering and turning at each, the
 * ground torn round it, specks coming off it, and what stands near jumping aside, stretched, flickering, ghosting red
 * and cyan (ForestGlitchTraces.near). Its music glitches too: now and then it skips and goes out of tune a moment, more
 * often and more the nearer a focus is, a little anywhere in PYREFLY FOREST.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class GlitchFoci {

    /** A focus in the world: its map, its middle, its ground's height there, how far it reaches (blocks). */
    public record Focus(int map, double x, double z, double y, double reach) {
    }

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/headspace/glitch_trace.png");
    private static final int FRAMES = 16;
    /** How far from the camera foci are drawn and torn, how near specks come off them, how far their music is heard. */
    private static final double DRAWN = 96, TORN = 48, SPECKS = 20, HEARD = 24;
    /** How much the music glitches anywhere in PYREFLY FOREST (near no focus). */
    private static final float ANYWHERE = 0.12F;

    private static List<Focus> foci = List.of();
    private static Set<ForestSegments.Segment> fociFor;
    /** How glitched each block round the foci is (0 to 1; its x, z packed). */
    private static Map<Long, Float> weights = Map.of();

    private GlitchFoci() {
    }

    /** The foci of the forest that is there (worked out again when that changes). */
    public static List<Focus> foci() {
        Set<ForestSegments.Segment> open = ForestSegments.clientUnlocked();
        if (open != fociFor) {
            fociFor = open;
            List<Focus> list = new ArrayList<>();
            for (int id : Headspace.MAPS) {
                if (Headspace.levelOf(id) != Headspace.LEVEL) continue;
                ForestSegments.Segment segment = ForestSegments.of(id);
                if (segment != null && !open.contains(segment)) continue;
                HsMap map = Headspace.map(id);
                HsWorld.Placement at = HsWorld.placement(id);
                for (int[] f : map.foci) {
                    int tx = Mth.clamp(f[0] / 32, 0, map.width - 1), ty = Mth.clamp(f[1] / 32, 0, map.height - 1);
                    list.add(new Focus(id, at.blockX(0) + f[0] / 16.0, at.blockZ(0) + f[1] / 16.0, at.y() + 1 + 2 * map.level(tx, ty), f[2] / 16.0));
                }
            }
            foci = list;
            weights = spread(list);
        }
        return foci;
    }

    private static Map<Long, Float> spread(List<Focus> list) {
        Map<Long, Float> out = new HashMap<>();
        for (Focus f : list) {
            int reach = (int) Math.ceil(f.reach);
            for (int x = Mth.floor(f.x) - reach; x <= f.x + reach; x++) {
                for (int z = Mth.floor(f.z) - reach; z <= f.z + reach; z++) {
                    double d = Math.hypot(x + 0.5 - f.x, z + 0.5 - f.z);
                    if (d < f.reach) out.merge(net.minecraft.world.level.ChunkPos.asLong(x, z), (float) (1 - d / f.reach), Math::max);
                }
            }
        }
        return out;
    }

    /** How glitched what stands at (x, z) is by the foci (0 to 1: fully at a focus's middle, nothing at its reach). */
    public static float weight(double x, double z) {
        foci();
        Float w = weights.get(net.minecraft.world.level.ChunkPos.asLong(Mth.floor(x), Mth.floor(z)));
        return w == null ? 0 : w;
    }

    private static boolean on(Minecraft mc) {
        return mc.level != null && mc.player != null && mc.level.dimension() == Headspace.LEVEL && ForestStoryClient.mariAppeared();
    }

    // ---------------------------------------------------------------- drawn

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !on(mc) || foci().isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Matrix4f m = pose.last().pose();
        long now = net.minecraft.Util.getMillis();
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        for (Focus f : foci) {
            double dx = f.x - camera.x, dz = f.z - camera.z;
            if (dx * dx + dz * dz > DRAWN * DRAWN) continue;
            long base = (long) (f.x * 73856093) ^ (long) (f.z * 19349663);
            // Its knot: curtains of glitches standing about its middle, each turned, sized and placed anew now and then,
            // flickering through their frames, out a moment now and then.
            for (int k = 0; k < 7; k++) {
                long seed = base * 31 + k * 7919L;
                long slot = now / (210 + k * 45);
                if (ForestGlitchTraces.roll(seed + slot * 7 + 1) < 0.2F) continue;
                double ox = (ForestGlitchTraces.roll(seed + slot * 3) - 0.5) * 3, oz = (ForestGlitchTraces.roll(seed + slot * 5) - 0.5) * 3;
                double yaw = ForestGlitchTraces.roll(seed + slot * 11) * Math.PI;
                float half = 0.6F + ForestGlitchTraces.roll(seed + slot * 13) * 1.2F, high = 1.5F + ForestGlitchTraces.roll(seed + slot * 17) * 3;
                int frame = (int) Math.floorMod(now / 70 + seed, FRAMES);
                float v0 = frame / (float) FRAMES, v1 = (frame + 1) / (float) FRAMES;
                float x0 = (float) (f.x + ox - Math.cos(yaw) * half), z0 = (float) (f.z + oz - Math.sin(yaw) * half);
                float x1 = (float) (f.x + ox + Math.cos(yaw) * half), z1 = (float) (f.z + oz + Math.sin(yaw) * half);
                float y0 = (float) f.y - 0.02F, y1 = (float) f.y + high;
                int alpha = 160 + (int) (ForestGlitchTraces.roll(seed + slot) * 95);
                curtain(c, pose, m, x0, z0, x1, z1, y0, y1, v0, v1, alpha);
                curtain(c, pose, m, x1, z1, x0, z0, y0, y1, v0, v1, alpha);
            }
        }
        buffers.endBatch(RenderType.entityTranslucent(TEXTURE));
        // The ground round each: torn patches of it, shifted, some red or cyan.
        for (Focus f : foci) {
            double dx = f.x - camera.x, dz = f.z - camera.z;
            if (dx * dx + dz * dz > TORN * TORN) continue;
            tears(pose, buffers, m, f, now);
        }
        buffers.endBatch();
        pose.popPose();
    }

    private static void tears(PoseStack pose, MultiBufferSource.BufferSource buffers, Matrix4f m, Focus f, long now) {
        HsMap map = Headspace.map(f.map);
        HsWorld.Placement at = HsWorld.placement(f.map);
        float tw = map.width * 32F, th = map.height * 32F;
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                "textures/headspace/" + f.map + ".png")));
        long base = (long) (f.x * 73856093) ^ (long) (f.z * 19349663) ^ 0x5DEECE66DL;
        for (int k = 0; k < 9; k++) {
            long seed = base * 31 + k * 7919L + now / (70 + k * 23);
            if (ForestGlitchTraces.roll(seed) > 0.6F) continue;
            // Somewhere within most of its reach, nearer its middle more often.
            double r = f.reach * 0.85 * Math.sqrt(ForestGlitchTraces.roll(seed + 1)), a = ForestGlitchTraces.roll(seed + 2) * Math.PI * 2;
            float w = 0.3F + ForestGlitchTraces.roll(seed + 3) * 1.6F, h = 0.12F + ForestGlitchTraces.roll(seed + 4) * 0.6F;
            boolean alongX = ForestGlitchTraces.roll(seed + 7) < 0.5F;
            float x0 = (float) (f.x + Math.cos(a) * r), z0 = (float) (f.z + Math.sin(a) * r);
            float x1 = x0 + (alongX ? w : h), z1 = z0 + (alongX ? h : w);
            float shift = (ForestGlitchTraces.roll(seed + 5) - 0.5F) * 24;
            float y = (float) f.y + 0.016F + k * 0.002F;
            float u0 = ((x0 - at.blockX(0)) * 16 + (alongX ? shift : 0)) / tw, u1 = u0 + (x1 - x0) * 16 / tw;
            float v0 = ((z0 - at.blockZ(0)) * 16 + (alongX ? 0 : shift)) / th, v1 = v0 + (z1 - z0) * 16 / th;
            float tint = ForestGlitchTraces.roll(seed + 6);
            int color = tint < 0.25F ? 0xFFFF6A80 : tint < 0.5F ? 0xFF6AF8FF : tint < 0.6F ? 0xFF404040 : 0xFFFFFFFF;
            flat(c, pose, m, x0, z0, x1, z1, y, u0, v0, u1, v1, color);
        }
    }

    private static void curtain(VertexConsumer c, PoseStack pose, Matrix4f m, float x0, float z0, float x1, float z1, float y0, float y1,
                                float v0, float v1, int alpha) {
        int color = alpha << 24 | 0xFFFFFF;
        c.addVertex(m, x0, y1, z0).setColor(color).setUv(0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x0, y0, z0).setColor(color).setUv(0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y0, z1).setColor(color).setUv(1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y1, z1).setColor(color).setUv(1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    private static void flat(VertexConsumer c, PoseStack pose, Matrix4f m, float x0, float z0, float x1, float z1, float y,
                             float u0, float v0, float u1, float v1, int color) {
        c.addVertex(m, x0, y, z0).setColor(color).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x0, y, z1).setColor(color).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y, z1).setColor(color).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y, z0).setColor(color).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    // ---------------------------------------------------------------- specks and the music

    /** The music's glitch now: ticks left of it, how loud it is meanwhile, its pitch meanwhile. */
    private static int glitchTicks;
    private static float glitchVolume = 1, glitchPitch = 1;
    /** For tests: how many times the music has glitched; the pitch it was last put to. */
    private static int glitches;
    private static float lastPitch = 1;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        if (!on(mc)) {
            settle(mc);
            return;
        }
        Vec3 p = mc.player.position();
        float near = 0;
        for (Focus f : foci()) {
            double d = Math.hypot(f.x - p.x, f.z - p.z);
            if (d < SPECKS && mc.level.random.nextFloat() < 0.18F) {
                LostDataItem.specks(mc.level, new Vec3(f.x + (mc.level.random.nextFloat() - 0.5) * 2.6, f.y + mc.level.random.nextFloat() * 3,
                        f.z + (mc.level.random.nextFloat() - 0.5) * 2.6), 0.15, 1);
            }
            if (d < HEARD) near = Math.max(near, (float) (1 - d / HEARD));
        }
        boolean pyrefly = ForestSegments.of(Headspace.mapAt(p.x, p.y, p.z)) == ForestSegments.Segment.PYREFLY;
        float strength = Math.max(near, pyrefly ? ANYWHERE : 0);
        if (glitchTicks > 0) {
            if (--glitchTicks == 0) {
                settle(mc);
            }
            return;
        }
        if (strength <= 0 || mc.level.random.nextFloat() >= strength * 0.03F) {
            return;
        }
        // A glitch: a skip (quieter a moment), out of tune (higher or lower), or both; deeper the nearer.
        float roll = mc.level.random.nextFloat();
        glitchTicks = 3 + mc.level.random.nextInt(3 + (int) (7 * strength));
        glitchVolume = roll < 0.65F ? 0.15F + 0.25F * (1 - strength) : 1;
        float off = (0.05F + mc.level.random.nextFloat() * 0.17F) * (0.4F + 0.6F * strength);
        glitchPitch = roll > 0.35F ? 1 + (mc.level.random.nextBoolean() ? off : -off) : 1;
        glitches++;
        apply(mc);
    }

    /** The music back as it was. */
    private static void settle(Minecraft mc) {
        if (glitchVolume == 1 && glitchPitch == 1) {
            return;
        }
        glitchVolume = 1;
        glitchPitch = 1;
        glitchTicks = 0;
        apply(mc);
    }

    private static void apply(Minecraft mc) {
        mc.getSoundManager().updateSourceVolume(SoundSource.MUSIC, mc.options.getSoundSourceVolume(SoundSource.MUSIC));
        SoundInstance music = ((MusicManagerAccessor) mc.getMusicManager()).omori$currentMusic();
        if (music == null) {
            return;
        }
        ChannelAccess.ChannelHandle channel = ((SoundEngineAccessor) ((SoundManagerAccessor) mc.getSoundManager()).omori$soundEngine())
                .omori$channels().get(music);
        if (channel != null) {
            float pitch = glitchPitch;
            channel.execute(ch -> ch.setPitch(pitch));
            lastPitch = pitch;
            if (pitch != 1) {
                detuned++;
            }
        }
    }

    /** For tests: how many times the music playing has been put out of tune. */
    private static int detuned;

    public static int detunedForTests() {
        return detuned;
    }

    /** For tests: whether some music is playing now (the one a glitch would put out of tune). */
    public static boolean musicForTests() {
        Minecraft mc = Minecraft.getInstance();
        SoundInstance music = ((MusicManagerAccessor) mc.getMusicManager()).omori$currentMusic();
        return music != null && ((SoundEngineAccessor) ((SoundManagerAccessor) mc.getSoundManager()).omori$soundEngine()).omori$channels().containsKey(music);
    }

    /** SoundEngineMixin: the music quieter a moment while it skips. */
    public static float volume(SoundInstance sound, float volume) {
        return sound.getSource() == SoundSource.MUSIC && glitchVolume < 1 ? volume * glitchVolume : volume;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        glitchTicks = 0;
        glitchVolume = 1;
        glitchPitch = 1;
    }

    /** For tests: how many times the music has glitched so far; the pitch it was last put to. */
    public static int glitchesForTests() {
        return glitches;
    }

    public static float lastPitchForTests() {
        return lastPitch;
    }
}
