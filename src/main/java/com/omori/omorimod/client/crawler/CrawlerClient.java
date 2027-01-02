package com.omori.omorimod.client.crawler;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.client.CameraShake;
import com.omori.omorimod.client.CinematicScreen;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.client.ForestStoryClient;
import com.omori.omorimod.crawler.CrawlerFight;
import com.omori.omorimod.crawler.CrawlerSegment;
import com.omori.omorimod.crawler.KingCrawler;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * KING CRAWLER on the screen of whoever is there: its key at the far end of INCUBATION CHAMBER; how it comes and eats it,
 * watched; its blows marked on the ground, red; the bodies on the ground, gone as it eats them, and new ones coming up.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class CrawlerClient {

    private static int watched = -1, age;
    private static Vec3 at = Vec3.ZERO, toOmori = Vec3.ZERO, aside = Vec3.ZERO, look = Vec3.ZERO;
    @Nullable
    private static KingCrawler king;
    /** Client ticks; each body eaten: as of when. */
    private static int now;
    private static final Map<Integer, Integer> EATEN = new HashMap<>();
    private static final Map<HsMap.Thing, Integer> BODIES = new IdentityHashMap<>();

    private CrawlerClient() {
    }

    public static boolean playing() {
        return watched >= 0;
    }

    public static void told(Vec3 what) {
        if (Minecraft.getInstance().player != null) {
            watched = (int) what.x;
            age = -1;
        }
    }

    /** (Which, how long ago, how long it is gone: kept as if it were gone for as long as it comes.) */
    public static void eaten(Vec3 what) {
        EATEN.put((int) what.x, now - (int) what.y + (int) what.z - CrawlerFight.BODY_BACK);
    }

    public static boolean fightNear() {
        return king != null && king.fights();
    }

    /** Whether it is about: coming, fought or going. */
    public static boolean there() {
        return king != null;
    }

    /** Whether nothing is shown over it: any piece of its body, or it as it comes. */
    public static boolean bare(Entity entity) {
        return entity instanceof CrawlerSegment || entity instanceof KingCrawler k && k.act() == KingCrawler.Act.COME;
    }

    /** Where its key lies still, not eaten, or null. */
    @Nullable
    public static Vec3 key() {
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(CrawlerFight.MAP);
        boolean there = sequence != null && !BlackSpace.clientProgress.keyFound(sequence.index())
                && (king == null || king.act() == KingCrawler.Act.COME && king.actAge(0) < KingCrawler.SWALLOWS);
        return there ? CrawlerFight.keyAt() : null;
    }

    /** How far under where it lies that thing of its map is (blocks): 0 as most are; NaN: not there at all. */
    public static float sunk(HsMap.Thing thing) {
        if (EATEN.isEmpty() || !CrawlerFight.isBody(thing)) {
            return 0;
        }
        if (!BODIES.containsKey(thing)) {
            BODIES.clear();
            int n = 0;
            for (HsMap.Thing one : Headspace.map(CrawlerFight.MAP).things) {
                if (CrawlerFight.isBody(one)) {
                    BODIES.put(one, n++);
                }
            }
        }
        Integer since = EATEN.get(BODIES.getOrDefault(thing, -1));
        if (since == null) {
            return 0;
        }
        float ago = now - since + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false) - CrawlerFight.BODY_BACK;
        return ago < 0 ? Float.NaN : ago >= CrawlerFight.BODY_RISES ? 0 : -0.8F * (1 - ago / CrawlerFight.BODY_RISES);
    }

    // ---------------------------------------------------------------- watched

    private static Vec3 shot(double near, double side, double up) {
        return at.add(toOmori.scale(near)).add(aside.scale(side)).add(0, up, 0);
    }

    private static void move(Vec3 to, Vec3 lookTo, int ticks) {
        Vec3 from = ForestStoryClient.cameraNow();
        ForestStoryClient.cinematic(from == null ? to : from, null, to, look, lookTo, ticks * 50L);
        look = lookTo;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        king = null;
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (!mc.isPaused()) {
            now++;
            EATEN.values().removeIf(since -> now - since > CrawlerFight.BODY_BACK + CrawlerFight.BODY_RISES);
        }
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof KingCrawler one) {
                king = one;
                shakes(one, mc.player);
            }
        }
        if (watched >= 0 && !mc.isPaused()) {
            watch(mc, mc.player);
        }
    }

    private static void shakes(KingCrawler one, LocalPlayer player) {
        float age = one.actAge(0), far = (float) one.position().distanceTo(player.position()), near = Mth.clamp(1.7F - far * 0.07F, 0.2F, 1.7F);
        switch (one.act()) {
            case COME -> {
                if (age == 4) {
                    CameraShake.shake((KingCrawler.BURSTS - 4) * 50L, 60, 0.35F, false);
                } else if (age == KingCrawler.BURSTS) {
                    CameraShake.shake(600, 45, 1.5F, true);
                } else if (age == KingCrawler.SWALLOWS) {
                    CameraShake.shake(400, 45, 1.2F, true);
                } else if (age == KingCrawler.ROARS) {
                    CameraShake.shake(1700, 45, 1.6F, true);
                } else if (age == KingCrawler.COME - 3) {
                    CameraShake.shake(350, 45, 1.4F, true);
                }
            }
            case BURROW -> {
                if (one.reaches(KingCrawler.ERUPTED)) {
                    CameraShake.shake(450, 45, near, true);
                }
            }
            case STUNNED -> {
                if (age == 1) {
                    CameraShake.shake(450, 45, near, true);
                }
            }
            case SHAKE -> {
                if (age == 1) {
                    CameraShake.shake(KingCrawler.SHAKES * 50L, 55, near * 0.5F, true);
                }
            }
            default -> {
            }
        }
    }

    private static void watch(Minecraft mc, LocalPlayer player) {
        if (!player.isAlive() || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != CrawlerFight.MAP || age > KingCrawler.COME + 10) {
            stop();
            return;
        }
        if (age < 0) {
            if (mc.level.getEntity(watched) instanceof KingCrawler && mc.screen == null) {
                at = CrawlerFight.keyAt();
                toOmori = player.position().subtract(at).multiply(1, 0, 1);
                toOmori = toOmori.lengthSqr() < 0.01 ? new Vec3(-1, 0, 0) : toOmori.normalize();
                aside = new Vec3(-toOmori.z, 0, toOmori.x);
                age = 0;
                mc.setScreen(new CinematicScreen());
                Vec3 eye = player.getEyePosition();
                look = at.add(0, 0.9, 0);
                ForestStoryClient.cinematic(eye, null, shot(3.6, 1.2, 1.3), eye.add(player.getLookAngle().scale(4)), look, 16 * 50L);
            }
            return;
        }
        age++;
        if (age == 17) {
            move(shot(2.8, 0.9, 1.1), at.add(0, 0.8, 0), KingCrawler.BURSTS - 19);
        } else if (age == KingCrawler.BURSTS - 1) {
            // It bursts out behind it: back, and up as it goes up.
            move(shot(6.2, 3.4, 1.6), at.add(0, 2.6, 0).add(toOmori.scale(-2.6)), 9);
        } else if (age == KingCrawler.UP) {
            // Down on the key, seen from its side.
            move(shot(2.6, 6, 1.5), at.add(0, 2, 0).add(toOmori.scale(-1.4)), 11);
        } else if (age == KingCrawler.SWALLOWS + 1) {
            move(shot(4.8, 3, 1.5), at.add(0, 1.5, 0), 9);
        } else if (age == KingCrawler.REARS) {
            move(shot(9, 1.4, 1.8), at.add(0, 5.4, 0), KingCrawler.REARED - KingCrawler.REARS);
        } else if (age == KingCrawler.ROARS - 5) {
            move(shot(6.6, -0.8, 5.4), at.add(0, 6.4, 0).add(toOmori.scale(0.8)), 12);
        } else if (age == KingCrawler.COMES_DOWN - 2) {
            move(shot(13, 5, 5), at.add(0, 2.2, 0).add(toOmori.scale(3)), 12);
        } else if (age == KingCrawler.COME - 6) {
            move(player.getEyePosition(), at.add(0, 1.6, 0), 12);
        } else if (age >= KingCrawler.COME + 7) {
            // (OMORI looking at it.)
            Vec3 to = at.add(0, 1.6, 0).subtract(player.getEyePosition());
            player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
            player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
            stop();
        }
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (watched >= 0) {
            event.setCanceled(true);
        }
    }

    private static void stop() {
        watched = -1;
        ForestStoryClient.endCinematic();
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CinematicScreen) {
            mc.setScreen(null);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        if (watched >= 0) {
            stop();
        }
        EATEN.clear();
        king = null;
    }

    // ---------------------------------------------------------------- on the ground

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || king == null || king.isDeadOrDying() || king.mark().lengthSqr() < 1) {
            return;
        }
        float age = king.actAge(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        boolean charge = king.act() == KingCrawler.Act.CHARGE && age < KingCrawler.CHARGES + 6, erupts = king.act() == KingCrawler.Act.BURROW
                && age > KingCrawler.DOWN && age < KingCrawler.ERUPTS + 4, coils = king.act() == KingCrawler.Act.COIL;
        if (!charge && !erupts && !coils) {
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition(), on = king.mark();
        VertexConsumer out = buffers.getBuffer(Cubes.seeThrough());
        pose.pushPose();
        pose.translate(on.x - camera.x, on.y + 0.06 - camera.y, on.z - camera.z);
        if (charge) {
            Vec3 way = king.markTo().subtract(on);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(way.x, way.z)));
            lane(out, pose, (float) KingCrawler.LANE, (float) way.horizontalDistance(), age / KingCrawler.CHARGES, age > KingCrawler.CHARGES * 0.65F);
        } else if (erupts) {
            Cubes.mark(out, pose, (float) KingCrawler.ERUPT_HALF, (age - KingCrawler.DOWN) / (KingCrawler.ERUPTS - KingCrawler.DOWN), age >= KingCrawler.SETS);
        } else {
            Cubes.mark(out, pose, 2.2F, age / 84F, age > 66);
        }
        pose.popPose();
        buffers.endBatch();
    }

    /** From (0, 0) along +z: faint, filling up along it; its edges bright; arrows along it. */
    private static void lane(VertexConsumer out, PoseStack pose, float half, float far, float full, boolean set) {
        Cubes.ground(out, pose, -half, 0, half, far, 0, set ? 0x78FF1E32 : 0x46FF1E32);
        Cubes.ground(out, pose, -half, 0, half, far * Math.min(1, full), 0.004F, 0x64FF1428);
        int bright = set ? 0xF0FFC0C8 : 0x90FF8C98;
        Cubes.ground(out, pose, -half, 0, -half + 0.12F, far, 0.008F, bright);
        Cubes.ground(out, pose, half - 0.12F, 0, half, far, 0.008F, bright);
        for (float z = 1.5F; z < far - 1; z += 3) {
            for (int i = 0; i < 4; i++) {
                float w = 0.8F - i * 0.2F;
                Cubes.ground(out, pose, -w, z + i * 0.2F, w, z + i * 0.2F + 0.2F, 0.008F, bright);
            }
        }
    }
}
