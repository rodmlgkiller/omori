package com.omori.omorimod.client.twoside;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How TWOSIDE's mirrors break (the user, 2026-12-24: "arregla la manera en la que se rompen los espejos"): one used cracks,
 * its glass sliding out of its frame (OMORI's own six drawings of it, bs_mirror.png's, that its game never got to), then goes
 * to pieces: square shards of glass and of its frame thrown about, bouncing, lying there a while; OMORI's heap of glass left
 * where it stood. OMORI? beaten (twoside/MirrorFight) goes to pieces the same way, of what it looked like.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BrokenMirrors {

    /** Each of its drawings (ms); all of them: MirrorFight.CRACKS. */
    private static final int FRAME_MS = MirrorFight.CRACKS * 50 / 6;
    private static final int[][] CRACKING = {{405, 236}, {450, 236}, {495, 236}, {405, 295}, {450, 295}, {495, 295}};
    /** How long the shards are there (ms), the last of it going down to nothing. */
    private static final int LAST = 5200, GOES = 900;
    private static final int[] GLASS = {0xF4F7FA, 0xD5DBE2, 0xB4BCC6, 0x8E96A2, 0xFFFFFF}, FRAME = {0x2A2A2E, 0x4C4C52, 0x8A8A90};

    /** One piece: from where, how it goes (blocks a second), how big, its colour, how it turns. */
    private record Shard(Vec3 from, Vec3 goes, float w, float h, float d, int rgb, float spin, float tilt, float turn) {
    }

    private record Burst(Vec3 at, long since, List<Shard> shards) {
    }

    private static final List<Burst> BURSTS = new ArrayList<>();
    /** The mirrors gone to pieces already, by when they were used. */
    private static final Map<String, Long> BROKEN = new HashMap<>();

    private BrokenMirrors() {
    }

    /** What that event of that map, used then, is drawn as now: cracking; null: as it is after. */
    @Nullable
    public static BlackSpaceSequence.Sprite cracking(int map, BlackSpaceSequence.Event event, long usedAt, Vec3 at) {
        if (map != MirrorFight.MAP || usedAt <= 0 || event.sprite() == null || !event.sprite().sheet().equals("bs_mirror")) {
            return null;
        }
        int frame = (int) ((Util.getMillis() - usedAt) / FRAME_MS);
        if (frame < CRACKING.length) {
            BlackSpaceSequence.Sprite is = event.sprite();
            return new BlackSpaceSequence.Sprite(is.sheet(), is.sw(), is.sh(), is.fw(), is.fh(), CRACKING, frame, false);
        }
        String key = event.key(map);
        if (!Long.valueOf(usedAt).equals(BROKEN.put(key, usedAt)) && frame < CRACKING.length + 6) {
            glass(at);
        }
        return null;
    }

    private static void sound(Vec3 at, String id, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id)), SoundSource.BLOCKS, volume, pitch,
                RandomSource.create(), at.x, at.y + 1, at.z));
    }

    /** A mirror: its glass (1.2 blocks wide, 2.4 high), its frame round it. */
    private static void glass(Vec3 at) {
        RandomSource random = RandomSource.create();
        Vec3 to = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(at).multiply(1, 0, 1).normalize(), side = new Vec3(to.z, 0, -to.x);
        List<Shard> shards = new ArrayList<>();
        for (int i = 0; i < 90; i++) {
            boolean frame = i % 4 == 0;
            double x = frame && random.nextBoolean() ? (random.nextBoolean() ? 0.8 : -0.8) : random.nextDouble() * 1.3 - 0.65, y = 0.3 + random.nextDouble() * 2.6;
            shards.add(shard(random, side.scale(x).add(0, y, 0), side.scale(x * 1.6).add(to.scale(0.6 + random.nextDouble() * 2.6)),
                    (frame ? FRAME : GLASS)[random.nextInt(frame ? 3 : 5)], frame ? 0.8F : 1));
        }
        BURSTS.add(new Burst(at, Util.getMillis(), shards));
        sound(at, "blackspace.se.se_glass_break", 0.9F, 1.5F);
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
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || BURSTS.isEmpty()) {
            return;
        }
        long now = Util.getMillis();
        BURSTS.removeIf(b -> now - b.since > LAST);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(Cubes.type());
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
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
        BROKEN.clear();
    }
}
