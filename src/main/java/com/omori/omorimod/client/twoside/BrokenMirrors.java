package com.omori.omorimod.client.twoside;

import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.blackspace.BlackSpace;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.twoside.MirrorFight;
import com.omori.omorimod.twoside.MirrorOmori;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * How TWOSIDE's mirrors break (the user, 2026-12-24): each just breaks, square bits of its glass and its frame left lying evenly
 * where it stood (in place of OMORI's drawing of them, meant to be seen from above). The last: OMORI's own six drawings of an OMORI
 * coming out of it (bs_mirror.png's, that its game never got to), the last of them stopped a second; then it is torn, and all of
 * the screen with it, and OMORI? is there in its place. OMORI? beaten (twoside/MirrorFight) goes to pieces: shards of it thrown
 * about, bouncing, lying there a while.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BrokenMirrors {

    /** OMORI coming out of the last: each of its drawings (ms); when it is torn from, when OMORI? is there, when that is over. */
    private static final int FRAME_MS = MirrorFight.COMES_OUT * 50 / 6;
    private static final int TORN_FROM = (MirrorFight.COMES_OUT + MirrorFight.STOPS) * 50, THERE = TORN_FROM + MirrorFight.TEARS * 50, OVER = THERE + 650;
    private static final int[][] COMING = {{405, 236}, {450, 236}, {495, 236}, {405, 295}, {450, 295}, {495, 295}};
    /** How long the shards are there (ms), the last of it going down to nothing. */
    private static final int LAST = 5200, GOES = 900;
    private static final int[] GLASS = {0xF4F7FA, 0xD5DBE2, 0xB4BCC6, 0x8E96A2, 0xFFFFFF}, FRAME = {0x2A2A2E, 0x4C4C52, 0x8A8A90};

    /** One piece: from where, how it goes (blocks a second), how big, its colour, how it turns. */
    private record Shard(Vec3 from, Vec3 goes, float w, float h, float d, int rgb, float spin, float tilt, float turn) {
    }

    private record Burst(Vec3 at, long since, List<Shard> shards) {
    }

    private static final List<Burst> BURSTS = new ArrayList<>();
    /** The last mirror (its tile; -1: none), since when it is broken; whether its glitch has been heard. */
    private static int lastX = -1, lastY;
    private static long lastSince;
    private static boolean heard;

    static {
        MirrorFight.brokenHere = com.omori.omorimod.client.BlackSpaceClient::used;
    }

    private BrokenMirrors() {
    }

    /** The last of them, on that tile, broken: OMORI? comes out of it. */
    public static void comes(int x, int y) {
        lastX = x;
        lastY = y;
        lastSince = Util.getMillis();
        heard = false;
    }

    private static boolean last(BlackSpaceSequence.Event event) {
        return event.x() == lastX && event.y() == lastY;
    }

    /** What that mirror, broken, is drawn as now; null: nothing of it stands there. */
    @Nullable
    public static BlackSpaceSequence.Sprite coming(BlackSpaceSequence.Event event) {
        long t = Util.getMillis() - lastSince;
        // (Till OMORI? is there for this client too.)
        if (!last(event) || t > THERE + 700 || t > THERE - 100 && mirrorThere()) {
            return null;
        }
        BlackSpaceSequence.Sprite is = event.sprite();
        return new BlackSpaceSequence.Sprite(is.sheet(), is.sw(), is.sh(), is.fw(), is.fh(), COMING, (int) Math.min(COMING.length - 1, t / FRAME_MS), false);
    }

    /** How torn all is now: 0 to 1 as OMORI? takes its place, and down again. */
    private static float glitch() {
        long t = lastX < 0 ? -1 : Util.getMillis() - lastSince;
        return t < TORN_FROM || t > OVER ? 0 : t < THERE ? 0.35F + 0.65F * (t - TORN_FROM) / (THERE - TORN_FROM) : 1 - (t - THERE) / (float) (OVER - THERE);
    }

    public static float torn(BlackSpaceSequence.Event event) {
        return last(event) ? glitch() : 0;
    }

    /** That frame in strips, each slid its own way, its red and its blue off it. */
    public static void tear(VertexConsumer out, PoseStack pose, ResourceLocation texture, BlackSpaceSequence.Sprite of, int[] uv, float torn) {
        RandomSource random = RandomSource.create(Util.getMillis() / 45);
        random.nextInt();
        for (int y = 0; y < of.fh(); y += 4) {
            int high = Math.min(4, of.fh() - y);
            float slid = random.nextFloat() < 0.35F + 0.5F * torn ? (random.nextFloat() - 0.5F) * 44 * torn : 0, off = 1.5F + 5 * torn * random.nextFloat();
            for (int i = 0; i < 3; i++) {
                pose.pushPose();
                pose.translate(slid + (i - 1) * off, of.fh() - y - high, i == 1 ? 0 : -2.2F);
                com.omori.omorimod.client.CutOutSprites.draw(out, pose, texture, of.sw(), of.sh(), uv[0], uv[1] + y, of.fw(), high, 2,
                        i == 1 ? 0xFFFFFFFF : i == 0 ? 0xFFFF2848 : 0xFF28E8FF);
                pose.popPose();
            }
        }
    }

    private static final int[] TORN = {0xFFFFFF, 0x08080C, 0xFF2040, 0x30F0FF, 0xE8E8EE, 0x3A3A44};

    /** Bars of nothing in particular through where the mirror was and OMORI? is. */
    private static void bars(VertexConsumer out, PoseStack pose, Vec3 camera, float torn) {
        Vec3 at = BlackSpace.tileCentre(MirrorFight.MAP, new int[]{lastX, lastY}), to = camera.subtract(at);
        RandomSource random = RandomSource.create(Util.getMillis() / 40 * 31);
        random.nextInt();
        pose.pushPose();
        pose.translate(-to.x, -to.y, -to.z);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(to.x, to.z)));
        for (int i = 0; i < 42 * torn; i++) {
            float w = 0.15F + random.nextFloat() * random.nextFloat() * 1.9F, h = 0.03F + random.nextFloat() * 0.16F, x = (random.nextFloat() - 0.5F) * 2.6F, y = random.nextFloat() * 3.3F;
            float z = 0.3F + random.nextFloat() * 0.35F;
            Cubes.box(out, pose, x - w / 2, y, z, x + w / 2, y + h, z + 0.04F, TORN[random.nextInt(TORN.length)]);
        }
        pose.popPose();
    }

    /** ...and through the screen, with what a TV without a picture shows. */
    @SubscribeEvent
    public static void onRenderGui(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
        float torn = glitch();
        if (torn <= 0) {
            return;
        }
        var graphics = event.getGuiGraphics();
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        RandomSource random = RandomSource.create(Util.getMillis() / 45 * 17);
        random.nextInt();
        com.omori.omorimod.client.TvStreamClient.drawStatic(graphics, w, h, torn * (random.nextFloat() < 0.3F ? 0.85F : 0.32F));
        for (int i = 0; i < 26 * torn; i++) {
            int y = random.nextInt(h), high = 1 + random.nextInt(random.nextInt(5) == 0 ? h / 9 : 5), x = random.nextInt(w) - w / 4, wide = w / 8 + random.nextInt(w);
            int alpha = high > 8 ? 70 : 150 + random.nextInt(90);
            graphics.fill(x, y, x + wide, y + high, alpha << 24 | TORN[random.nextInt(TORN.length)]);
        }
    }

    private static void sound(Vec3 at, String id, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id)), SoundSource.BLOCKS, volume, pitch,
                RandomSource.create(), at.x, at.y + 1, at.z));
    }

    /**
     * What a broken one leaves: its glass and some of its frame, square bits of it lying flat, as many in one part of it as in any
     * other, always the same ones for the same mirror.
     */
    private static void left(VertexConsumer out, PoseStack pose, Vec3 at, int seed) {
        RandomSource random = RandomSource.create(seed * 341873128712L);
        random.nextInt();
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        for (int gx = -3; gx <= 3; gx++) {
            for (int gz = -3; gz <= 3; gz++) {
                float x = (gx + (random.nextFloat() - 0.5F) * 0.7F) * 0.29F, z = (gz + (random.nextFloat() - 0.5F) * 0.7F) * 0.29F;
                float w = 0.05F + random.nextFloat() * 0.075F, d = 0.05F + random.nextFloat() * 0.075F, turn = random.nextInt(4) * 22.5F;
                boolean frame = random.nextInt(6) == 0;
                int rgb = frame ? FRAME[random.nextInt(3)] : GLASS[random.nextInt(GLASS.length)];
                if (gx * gx + gz * gz > 10) {
                    continue;
                }
                pose.pushPose();
                pose.translate(x, 0.004F, z);
                pose.mulPose(Axis.YP.rotationDegrees(turn));
                Cubes.box(out, pose, -w, 0, -d, w, frame ? 0.07F : 0.035F, d, rgb);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private static Shard shard(RandomSource random, Vec3 from, Vec3 goes, int rgb, float size) {
        return new Shard(from, goes.add(random.nextGaussian() * 0.7, 0.8 + random.nextDouble() * 2.8, random.nextGaussian() * 0.7),
                (0.06F + random.nextFloat() * 0.2F) * size, (0.06F + random.nextFloat() * 0.24F) * size, 0.03F, rgb,
                random.nextFloat() * 900 - 450, random.nextFloat() * 700 - 350, random.nextFloat() * 360);
    }

    /** OMORI?, there: in pieces of what it was, black and white and grey. */
    public static void shattered(Vec3 at) {
        RandomSource random = RandomSource.create();
        List<Shard> shards = new ArrayList<>();
        for (int i = 0; i < 230; i++) {
            double y = random.nextDouble() * 1.85, x = random.nextDouble() - 0.5, z = random.nextDouble() - 0.5;
            boolean arm = y > 0.7 && y < 1.4 && Math.abs(x) > 0.3;
            boolean black = y > 1.6 || y > 1.35 && z < 0 || y > 0.45 && y < 1.35 && !arm || y < 0.12;
            Vec3 from = new Vec3(x * (arm ? 0.9 : 0.55), y, z * 0.45);
            shards.add(shard(random, from, from.multiply(5, 0, 5).add(random.nextGaussian(), 0, random.nextGaussian()),
                    i % 5 == 0 ? GLASS[random.nextInt(5)] : black ? 0x2E2E33 : 0xD6D8DC, 1.05F));
        }
        BURSTS.add(new Burst(at, Util.getMillis(), shards));
    }

    /** For tests. */
    public static int bursts() {
        return BURSTS.size();
    }

    /** Whether OMORI? stands there still, for this client. */
    public static boolean mirrorThere() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (Player player : mc.level.players()) {
                if (MirrorOmori.is(player)) {
                    return true;
                }
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean there = mc.player != null && Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) == MirrorFight.MAP;
        if (!there && BURSTS.isEmpty()) {
            return;
        }
        long now = Util.getMillis();
        BURSTS.removeIf(b -> now - b.since > LAST);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(Cubes.type());
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        if (there) {
            for (BlackSpaceSequence.Event mirror : BlackSpaceSequence.onMap(MirrorFight.MAP).events()) {
                if (mirror.after() != null && !last(mirror) && com.omori.omorimod.client.BlackSpaceClient.used(mirror.key(MirrorFight.MAP))) {
                    left(out, pose, BlackSpace.tileCentre(MirrorFight.MAP, new int[]{mirror.x(), mirror.y()}).subtract(camera), mirror.x() * 31 + mirror.y());
                }
            }
            float torn = glitch();
            if (torn > 0) {
                bars(out, pose, camera, torn);
                if (!heard) {
                    heard = true;
                    Vec3 at = BlackSpace.tileCentre(MirrorFight.MAP, new int[]{lastX, lastY});
                    sound(at, "mari.distort", 1.6F, 0.8F);
                    sound(at, "mari.static", 1.6F, 0.9F);
                    sound(at, "blackspace.se.se_bs_glitchyoop", 1.6F, 0.6F);
                    com.omori.omorimod.client.CameraShake.shake(OVER - TORN_FROM, 55, 3.2F, true);
                }
            }
        }
        for (Burst burst : BURSTS) {
            float t = (now - burst.since) / 1000F, left = Mth.clamp((LAST - (now - burst.since)) / (float) GOES, 0, 1);
            for (Shard shard : burst.shards) {
                draw(out, pose, shard, burst.at.subtract(camera), t, left);
            }
        }
        buffers.endBatch(Cubes.type());
    }

    private static final float FALLS = 13, BOUNCE = 0.3F;

    /** Thrown, down, up again a little, down: and it lies there. */
    private static void draw(VertexConsumer out, PoseStack pose, Shard shard, Vec3 at, float t, float left) {
        double up = shard.goes.y, y = shard.from.y;
        float lands = (float) ((up + Math.sqrt(up * up + 2 * FALLS * y)) / FALLS), again = (float) (2 * BOUNCE * (FALLS * lands - up) / FALLS);
        float along, high, moves = t;
        if (t < lands) {
            high = (float) (y + up * t - FALLS * t * t / 2);
            along = t;
        } else if (t < lands + again) {
            float s = t - lands;
            high = (float) (BOUNCE * (FALLS * lands - up) * s - FALLS * s * s / 2);
            along = lands + s * 0.5F;
        } else {
            high = 0;
            along = lands + again * 0.5F;
            moves = lands + again;
        }
        boolean lies = t >= lands + again;
        pose.pushPose();
        pose.translate(at.x + shard.from.x + shard.goes.x * along, at.y + Math.max(0, high) + 0.03, at.z + shard.from.z + shard.goes.z * along);
        pose.mulPose(Axis.YP.rotationDegrees(shard.turn + shard.spin * moves));
        pose.mulPose(Axis.XP.rotationDegrees(lies ? 90 : shard.tilt * moves));
        float w = shard.w / 2 * left, h = shard.h / 2 * left, d = shard.d / 2;
        Cubes.box(out, pose, -w, -h, -d, w, h, d, shard.rgb);
        pose.popPose();
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        BURSTS.clear();
        lastX = -1;
    }
}
