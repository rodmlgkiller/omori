package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.StrangerDuelClient;
import com.omori.omorimod.client.something.BasilSomethingRound;
import com.omori.omorimod.foe.book.Pace;
import com.omori.omorimod.stranger.StrangerDuel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * In STRANGER's second phase, after a parry of its shears, the tendril of BASIL's SOMETHING that comes at the same target
 * (the user, 2026-12-29: "vendra acompañada de un segundo parry a un ataque que hara el something de basil con un
 * tentaculo"): out of its flank and up over its head, held there trembling, then whipped down at its target; knocked
 * back if parried, through and past its target if not; drawn back in. And (the user, 2026-12-30: "something cubrira
 * parcialmente a stranger con los tentaculos") its shelter as STRANGER is down on its hands and knees, its JUICE
 * spent: tendrils up over it and down to the floor all round, partly covering it, until it gets up.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LashRenderer {

    /** How high STRANGER's hips are over its feet (blocks), where the SOMETHING is. */
    private static final double HIPS = 0.74;
    /** Blocks a pixel of its drawing is, as round STRANGER (BasilSomethingRound.SCALE model pixels, a player's). */
    private static final float PIXEL = BasilSomethingRound.SCALE * 0.9375F / 16;
    /** Its thickness at its root (its drawing's pixels); how far it goes at most (blocks); ticks after its blow. */
    private static final float THICK = 17;
    private static final double REACH = 5.5;
    private static final float AFTER = 10;

    private static final class Lash {
        final int target;
        final float start;
        /** Ticks to its blow: as it comes, and as it is seen coming now (foe/book/Pace). */
        final int windUp, seen;
        /** When it was knocked back (client time; -1: not). */
        float turned = -1;

        Lash(int target, float start, int windUp, int seen) {
            this.target = target;
            this.start = start;
            this.windUp = windUp;
            this.seen = seen;
        }

        /** How far into it one is, that long after its start. */
        float age(float since) {
            return Pace.age(since, windUp, seen);
        }
    }

    private static final Map<Integer, Lash> LASHES = new HashMap<>();

    /** Its shelter over one: since when (client time), and since when drawn back (-1: not). */
    private static final class Shelter {
        final float start;
        float end = -1;

        Shelter(float start) {
            this.start = start;
        }
    }

    private static final Map<Integer, Shelter> SHELTERS = new HashMap<>();
    /**
     * Its arches: the root by the hips, two points of the way, the tip on the floor (forward, up, right: blocks from the
     * hips of STRANGER on its hands and knees, facing forward, its head ahead of it).
     */
    private static final double[][][] ARCHES = {
            // (Over its shoulders, down to the floor before each hand, and over its head, ahead; its flanks have the
            // tendrils of the creature round its hips already.)
            {{-0.3, 0.15, 0.15}, {0.0, 0.9, 0.45}, {0.7, 0.9, 0.62}, {1.15, -0.4, 0.7}},
            {{-0.3, 0.15, -0.15}, {-0.1, 0.95, -0.5}, {0.6, 0.95, -0.68}, {1.05, -0.4, -0.8}},
            {{-0.3, 0.2, 0.0}, {0.0, 1.15, 0.08}, {0.95, 1.1, -0.05}, {1.5, -0.4, -0.22}}};
    /**
     * ...and as they are laid in its last stand, where its head is to be seen (the user, 2026-12-30: "que los tentaculos
     * de something se queden de manera que no tapen la cabeza de stranger para que el jugador la pueda ver en la
     * cinematica"): none of them over its head or its shoulders, nor before it. Out over each flank and down to the
     * floor beside its hips, and over its back, down behind it.
     */
    private static final double[][][] LAST_ARCHES = {
            {{-0.3, 0.15, 0.15}, {-0.25, 1.0, 0.65}, {-0.1, 0.85, 1.3}, {0.0, -0.4, 1.65}},
            {{-0.3, 0.15, -0.15}, {-0.3, 1.05, -0.7}, {-0.2, 0.9, -1.35}, {-0.1, -0.4, -1.75}},
            {{-0.3, 0.2, 0.0}, {-0.8, 1.15, 0.1}, {-1.4, 0.95, -0.05}, {-1.8, -0.4, -0.2}}};
    /** How much they are laid as in its last stand (0: over it as ever, 1: clear of its head). */
    private static float archLast;

    /** Blocks its hips are over the floor, on its hands and knees; thickness at the root of an arch; ticks out, in. */
    private static final double LOW = 0.37;
    private static final float ARCH_THICK = 9, ARCH_OUT = 14, ARCH_IN = 10;
    /**
     * In its last stand: each arch's bow aside from before STRANGER's head for whoever looks (blocks: to the right of
     * their sight or, under 0, to its left) and how far it is drawn in (0 to 1); across what sight; when they were told.
     */
    private static final float[] ARCH_ASIDE = new float[ARCHES.length], ARCH_DRAWN_IN = new float[ARCHES.length];
    private static Vec3 archSide = new Vec3(1, 0, 0);
    private static float archesTold = Float.NaN;
    /** For tests: of the arches drawn last, how many were before its head, how many bowed aside or drawn in for it. */
    private static int archesBefore, archesParted;

    /** For tests: how many arches were drawn last, and when. */
    private static int drawnArches;
    private static long archesAt;
    /** For tests: how far out it was drawn last (0: not). */
    private static float drawnReach;
    private static long drawnAt;

    private LashRenderer() {
    }

    /** It comes now from that STRANGER at that target: its blow {@code seen} ticks on, where as it comes it is {@code windUp}. */
    public static void start(int stranger, int target, int windUp, int seen) {
        LASHES.put(stranger, new Lash(target, StrangerDuelClient.time(0), windUp, seen));
    }

    /** Parried: knocked back off its way. */
    public static void turned(int stranger) {
        Lash lash = LASHES.get(stranger);
        if (lash != null && lash.turned < 0) {
            lash.turned = StrangerDuelClient.time(0);
        }
    }

    /** Broken off (that STRANGER stopped, or clashing). */
    public static void clear(int stranger) {
        LASHES.remove(stranger);
        SHELTERS.remove(stranger);
    }

    /** Its tendrils up over that STRANGER now, down on its hands and knees. */
    public static void shelter(int stranger) {
        SHELTERS.put(stranger, new Shelter(StrangerDuelClient.time(0)));
        // (They come out as they are to stand; none bowed yet.)
        archLast = last(stranger) ? 1 : 0;
        java.util.Arrays.fill(ARCH_ASIDE, 0);
        java.util.Arrays.fill(ARCH_DRAWN_IN, 0);
        archesTold = Float.NaN;
    }

    /** Whether that STRANGER is at its last stand. */
    private static boolean last(int stranger) {
        return com.omori.omorimod.client.LastStandClient.attackAt() >= 0 && com.omori.omorimod.client.LastStandClient.stranger() == stranger;
    }

    /** ...drawn back: it is getting up. */
    public static void unshelter(int stranger) {
        Shelter shelter = SHELTERS.get(stranger);
        if (shelter != null && shelter.end < 0) {
            shelter.end = StrangerDuelClient.time(0);
        }
    }

    /** For tests: how many arches of its shelter were drawn just now. */
    public static int archesForTests() {
        return net.minecraft.Util.getMillis() - archesAt < 250 ? drawnArches : 0;
    }

    /** For tests: of the arches of its shelter drawn just now, how many are before its head, how many bowed aside or drawn in for it. */
    public static int[] archesPartedForTests() {
        return net.minecraft.Util.getMillis() - archesAt < 250 ? new int[]{archesBefore, archesParted} : new int[]{0, 0};
    }

    public static float reachForTests() {
        return net.minecraft.Util.getMillis() - drawnAt < 250 ? drawnReach : 0;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        LASHES.clear();
        SHELTERS.clear();
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || LASHES.isEmpty() && SHELTERS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            LASHES.clear();
            SHELTERS.clear();
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float now = StrangerDuelClient.time(partial);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        for (Iterator<Map.Entry<Integer, Lash>> it = LASHES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Lash> one = it.next();
            Lash lash = one.getValue();
            Entity stranger = mc.level.getEntity(one.getKey()), target = mc.level.getEntity(lash.target);
            float t = lash.age(now - lash.start);
            // (Its blow; knocked back, it meets OMORI's knife two ticks after the right click, however early.)
            float blow = lash.windUp + StrangerDuel.LATE, turned = lash.turned < 0 ? -1 : lash.age(lash.turned - lash.start);
            if (turned >= 0 && lash.seen != lash.windUp) {
                // (From there on as ever.)
                t = now < lash.turned ? t : turned + now - lash.turned;
            }
            float contact = turned < 0 ? blow : turned + 2;
            if (stranger == null || target == null || t > contact + AFTER) {
                it.remove();
                continue;
            }
            Vec3 hips = stranger.getPosition(partial).add(0, HIPS, 0);
            Vec3 aim = target.getPosition(partial).add(0, target.getBbHeight() * 0.62, 0);
            float reach = reach(t, blow, turned, contact);
            if (reach <= 0) {
                continue;
            }
            float[][] way = way(t, blow, turned, aim.subtract(hips), stranger);
            pose.pushPose();
            pose.translate(hips.x - camera.x, hips.y - camera.y, hips.z - camera.z);
            pose.scale(PIXEL, PIXEL, PIXEL);
            BasilSomethingRound.lash(buffers, pose, now, way, THICK, reach);
            pose.popPose();
            drawnReach = reach;
            drawnAt = net.minecraft.Util.getMillis();
        }
        for (Iterator<Map.Entry<Integer, Shelter>> it = SHELTERS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Shelter> one = it.next();
            Shelter shelter = one.getValue();
            Entity stranger = mc.level.getEntity(one.getKey());
            if (stranger == null || shelter.end >= 0 && now - shelter.end > ARCH_IN) {
                it.remove();
                continue;
            }
            arches(buffers, pose, camera, stranger, partial, now, shelter);
        }
        buffers.endBatch(com.omori.omorimod.client.Cubes.type());
    }

    /** Its shelter's arches over {@code stranger}, growing out one after another, swaying; drawn back after. */
    private static void arches(MultiBufferSource buffers, PoseStack pose, Vec3 camera, Entity stranger, float partial, float now,
                               Shelter shelter) {
        Vec3 hips = stranger.getPosition(partial).add(0, LOW, 0);
        float yaw = stranger instanceof net.minecraft.world.entity.LivingEntity living
                ? Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot) : stranger.getYRot();
        Vec3 f = Vec3.directionFromRotation(0, yaw), u = new Vec3(0, 1, 0), r = f.cross(u);
        float back = shelter.end < 0 ? 1 : 1 - ease((now - shelter.end) / ARCH_IN);
        int drawn = 0, before = 0, parted = 0;
        // In its last stand none of them before its head, for whoever looks: they are laid away from it (LAST_ARCHES),
        // and one that would still cross between their eyes and it is bowed aside by as little as clears it, getting
        // there in a few ticks; one that no bow clears is drawn in. (Not for one who looks along its body from behind:
        // that hides its head.)
        boolean last = last(stranger.getId());
        Vec3 head = last ? StrangerDuelClient.headSeen() : null;
        float gone = Float.isNaN(archesTold) || now < archesTold ? 3 : Math.min(3, now - archesTold), thick = ARCH_THICK * PIXEL;
        archesTold = now;
        archLast = Mth.clamp(archLast + (last ? 0.1F : -0.1F) * gone, 0, 1);
        float laid = ease(archLast);
        boolean parting = false;
        if (head != null && !LastStandRenderer.hidden(camera, head, hips)) {
            Vec3 flat = head.subtract(camera).multiply(1, 0, 1);
            if (flat.lengthSqr() > 0.04) {
                archSide = new Vec3(-flat.z, 0, flat.x).normalize();
                parting = true;
            }
        }
        Vec3[] heads = head == null ? new Vec3[0] : new Vec3[]{head};
        pose.pushPose();
        pose.translate(hips.x - camera.x, hips.y - camera.y, hips.z - camera.z);
        pose.scale(PIXEL, PIXEL, PIXEL);
        for (int i = 0; i < ARCHES.length; i++) {
            float reach = ease((now - shelter.start - i * 1.3F) / ARCH_OUT) * back;
            if (reach <= 0) {
                continue;
            }
            Vec3[] way = new Vec3[ARCHES[i].length];
            for (int k = 0; k < way.length; k++) {
                double[] over = ARCHES[i][k], away = LAST_ARCHES[i][k];
                // (Its middle swaying, breathing; its root and its tip where they are.)
                double sway = k == 1 || k == 2 ? 0.05 : 0;
                way[k] = at(f, u, r, Mth.lerp(laid, over[0], away[0]) + sway * Math.sin(now * 0.09 + i * 2.1 + k),
                        Mth.lerp(laid, over[1], away[1]) + sway * Math.sin(now * 0.13 + i * 1.3 + k * 2),
                        Mth.lerp(laid, over[2], away[2]) + sway * Math.sin(now * 0.11 + i * 0.7 + k));
            }
            float to = 0;
            boolean in = false;
            if (parting && LastStandRenderer.clearOf(way, hips, thick, 1, camera, heads, LastStandRenderer.CLEAR, LastStandRenderer.NEAR, false) < 0) {
                float own = ARCH_ASIDE[i] != 0 ? Math.signum(ARCH_ASIDE[i])
                        : way[way.length - 1].add(hips).subtract(camera).dot(archSide) < 0 ? -1 : 1, best = Float.NaN;
                for (int turn = 0; turn < 2; turn++) {
                    float sign = turn == 0 ? own : -own;
                    for (float far = 0.1F; far <= 1.65F; far += 0.1F) {
                        if (LastStandRenderer.clearOf(bent(way, sign * far), hips, thick, 1, camera, heads, LastStandRenderer.CLEAR,
                                LastStandRenderer.NEAR, false) >= 0) {
                            if (Float.isNaN(best) || far < Math.abs(best) - 0.5F) {
                                best = sign * far;
                            }
                            break;
                        }
                    }
                }
                in = Float.isNaN(best);
                to = in ? ARCH_ASIDE[i] : best;
            }
            ARCH_ASIDE[i] += (to - ARCH_ASIDE[i]) * (1 - (float) Math.pow(0.6, gone));
            if (Math.abs(to - ARCH_ASIDE[i]) < 0.01F) {
                ARCH_ASIDE[i] = to;
            }
            ARCH_DRAWN_IN[i] = Mth.clamp(ARCH_DRAWN_IN[i] + (in ? 0.14F : -0.07F) * gone, 0, 1);
            way = bent(way, ARCH_ASIDE[i]);
            reach *= 1 - ease(ARCH_DRAWN_IN[i]);
            if (Math.abs(ARCH_ASIDE[i]) > 0.03F || ARCH_DRAWN_IN[i] > 0.05F) {
                parted++;
            }
            if (reach <= 0.02F) {
                continue;
            }
            if (parting && LastStandRenderer.clearOf(way, hips, thick, reach, camera, heads, LastStandRenderer.HEAD, LastStandRenderer.NEAR_HEAD,
                    false) < 0) {
                before++;
            }
            float[][] pixels = new float[way.length][];
            for (int k = 0; k < way.length; k++) {
                pixels[k] = pixels(way[k]);
            }
            BasilSomethingRound.lash(buffers, pose, now + i * 9, pixels, ARCH_THICK, reach);
            drawn++;
        }
        pose.popPose();
        drawnArches = drawn;
        archesBefore = before;
        archesParted = parted;
        archesAt = net.minecraft.Util.getMillis();
    }

    /** An arch's way bowed {@code by} blocks across that sight: not at its root, half of it at its first turn, all from there on. */
    private static Vec3[] bent(Vec3[] way, float by) {
        Vec3[] out = way.clone();
        for (int k = 1; k < out.length; k++) {
            out[k] = way[k].add(archSide.scale(k == 1 ? 0.5 * by : by));
        }
        return out;
    }

    /** How long it takes to rear up over STRANGER's head, {@code blow} ticks before its blow. */
    private static float up(float blow) {
        return Math.min(6, blow * 0.45F);
    }

    /** How much of it is out: growing out as it rears (all of it as it meets a parry), drawn back in after. */
    private static float reach(float t, float blow, float turned, float contact) {
        float up = up(blow), out = ease(t / up);
        if (turned >= 0 && t >= turned) {
            out = Mth.lerp(ease((t - turned) / 2), ease(turned / up), 1);
        }
        return out * (1 - ease((t - contact - 3) / (AFTER - 3)));
    }

    /**
     * Its way now, from its flank out to its tip (the drawing's pixels, on the world's axes): {@code to} its target from
     * the hips. Its shapes: coming out and up over STRANGER's head, coiled back, whipped down at the target ({@code blow}
     * ticks on), through and past it and home; parried ({@code turned} ticks in; -1: not), from where it is down onto
     * the knife, knocked off it and home.
     */
    private static float[][] way(float t, float blow, float turned, Vec3 to, Entity stranger) {
        Vec3 flat = to.multiply(1, 0, 1);
        double far = Math.min(REACH, flat.length());
        Vec3 f = flat.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, stranger.getYRot()) : flat.normalize();
        // (The side its right is on: its shears are in its left.)
        Vec3 r = f.cross(new Vec3(0, 1, 0)), u = new Vec3(0, 1, 0);
        Vec3 tip = f.scale(far).add(0, to.y, 0);
        // (Knocked back a little short of its target, where OMORI's knife meets it.)
        Vec3 knife = f.scale(Math.max(0.3, far - 0.7)).add(0, to.y, 0);
        Vec3[] home = {at(f, u, r, -0.2, 0.4, 0.4), at(f, u, r, -0.3, 0.6, 0.45), at(f, u, r, -0.15, 0.7, 0.3)};
        Vec3[] rear = {at(f, u, r, -0.65, 0.85, 0.55), at(f, u, r, -0.55, 1.85, 0.75), at(f, u, r, 0.15, 2.25, 0.5)};
        Vec3[] coil = {at(f, u, r, -0.75, 0.8, 0.6), at(f, u, r, -0.85, 1.7, 0.85), at(f, u, r, -0.45, 2.15, 0.7)};
        Vec3[] hit = {at(f, u, r, far * 0.28, 1.15, 0.45), at(f, u, r, far * 0.68, 0.95, 0.2), tip};
        Vec3[] meet = {hit[0], hit[1], knife};
        Vec3[] knocked = {at(f, u, r, far * 0.2, 1.2, 0.55), at(f, u, r, far * 0.5, 1.8, 0.7), knife.add(at(f, u, r, -1.3, 1.4, 0.9))};
        Vec3[] past = {at(f, u, r, far * 0.3, 0.9, 0.4), at(f, u, r, far * 0.72, 0.45, 0.1), tip.add(at(f, u, r, 0.45, -0.6, -0.2))};
        Vec3[] shape;
        if (turned >= 0 && t >= turned) {
            float k = t - turned;
            if (k < 2) {
                shape = blend(coming(Math.min(turned, blow), blow, home, rear, coil, hit, r, u), meet, ease(k / 2));
            } else if (k < 5) {
                float off = (k - 2) / 3;
                shape = blend(meet, knocked, 1 - (1 - off) * (1 - off));
            } else {
                shape = blend(knocked, home, ease((k - 5) / (AFTER - 3)));
            }
        } else if (t < blow) {
            shape = coming(t, blow, home, rear, coil, hit, r, u);
        } else if (t < blow + 3) {
            float k = (t - blow) / 3;
            shape = blend(hit, past, 1 - (1 - k) * (1 - k));
        } else {
            shape = blend(past, home, ease((t - blow - 3) / (AFTER - 3)));
        }
        float[][] way = new float[4][];
        way[0] = pixels(at(f, u, r, -0.15, 0.1, 0.25));
        for (int i = 0; i < 3; i++) {
            way[i + 1] = pixels(shape[i]);
        }
        return way;
    }

    /** On its way to its blow at {@code blow}: up over STRANGER's head, coiled back trembling, then whipped down. */
    private static Vec3[] coming(float t, float blow, Vec3[] home, Vec3[] rear, Vec3[] coil, Vec3[] hit, Vec3 r, Vec3 u) {
        float up = up(blow), whip = blow - Math.min(5, blow * 0.35F);
        if (t < up) {
            return blend(home, rear, 1 - (1 - t / up) * (1 - t / up));
        }
        if (t < whip) {
            Vec3[] shape = blend(rear, coil, ease((t - up) / Math.max(1, whip - up)));
            // (Trembling as it winds back.)
            double shake = 0.05 * ease((t - up) / 3);
            shape[2] = shape[2].add(r.scale(shake * Math.sin(t * 2.7))).add(u.scale(shake * Math.sin(t * 3.3 + 1)));
            return shape;
        }
        float k = (float) Math.pow(Mth.clamp((t - whip) / (blow - whip), 0, 1), 2.2);
        Vec3[] shape = blend(coil, hit, k);
        // (Over the top, not straight through.)
        shape[2] = shape[2].add(0, 0.7 * Math.sin(Math.PI * k), 0);
        return shape;
    }

    private static Vec3 at(Vec3 f, Vec3 u, Vec3 r, double forward, double up, double right) {
        return f.scale(forward).add(u.scale(up)).add(r.scale(right));
    }

    private static Vec3[] blend(Vec3[] a, Vec3[] b, float k) {
        Vec3[] out = new Vec3[a.length];
        for (int i = 0; i < a.length; i++) {
            out[i] = a[i].lerp(b[i], k);
        }
        return out;
    }

    private static float[] pixels(Vec3 v) {
        return new float[]{(float) (v.x / PIXEL), (float) (v.y / PIXEL), (float) (v.z / PIXEL)};
    }

    private static float ease(float k) {
        float t = Mth.clamp(k, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
