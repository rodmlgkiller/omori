package com.omori.omoritest;

import com.omori.omorimod.client.ForestFog;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod) of the user's report of 2026-12-17: the station by the playground (its bollards,
 * its timetable, its bench), the signpost's arm to BASIL's house, and OMORI's fog there from the first frame on coming
 * to the foggy bridges.
 */
final class StationTests {

    /** A frame drawn: when (ms), the map the camera is in, how much fog, how far is seen. */
    private record Frame(long at, int map, float fog, float far) {
    }

    private static final List<Frame> FRAMES = new ArrayList<>();
    private static boolean listening, recording;
    private static int shots;
    private static String shotName;

    private StationTests() {
    }

    private static void record(String name) {
        FRAMES.clear();
        shots = 0;
        shotName = name;
        recording = true;
        if (listening) return;
        listening = true;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!recording || mc.level == null || mc.player == null) return;
            Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
            int map = Headspace.mapAt(eye.x, eye.y, eye.z);
            float fog = ForestFog.amount();
            boolean first = ForestFog.MAPS.contains(map) && (FRAMES.isEmpty() || FRAMES.get(FRAMES.size() - 1).map != map);
            FRAMES.add(new Frame(System.currentTimeMillis(), map, fog, ForestFog.farSeen));
            if (first) shots = 1;
            // (The first frames there, every other one.)
            if (shots > 0 && shots <= 24) {
                if (shots % 4 == 1) screenshot("omoritest_bridge_fog_" + shotName + "_" + (shots / 4) + ".png");
                shots++;
            }
        });
    }

    /** Every frame drawn in a place, from the first: all the fog there. */
    private static void whole(String name, int map) {
        step(30, () -> {
            recording = false;
            long first = -1;
            int in = 0, thin = 0;
            float least = 1, furthest = 0;
            long clear = 0;
            for (Frame f : FRAMES) {
                if (f.map != map) continue;
                if (first < 0) first = f.at;
                in++;
                least = Math.min(least, f.fog);
                furthest = Math.max(furthest, f.far);
                if (f.fog < 1) {
                    thin++;
                    clear = f.at - first;
                }
            }
            LOGGER.info("[OMORITEST] {}: {} frames drawn there, {} of them without all its fog (the last {} ms in); least fog {}, furthest seen {}",
                    name, in, thin, clear, least, furthest);
            check(name + ": the fog whole from the first frame there", in > 0 && thin == 0 && furthest < ForestFog.FAR + 0.01F);
        });
    }

    static void sectionsBridgeFog(Minecraft mc) {
        section("bridge_fog");
        HsWorld.Placement coast = HsWorld.placement(104), bridge = HsWorld.placement(101), pier = HsWorld.placement(326);
        commands(1, "gamerule sendCommandFeedback false", "difficulty peaceful", "class @s omori", "gamemode survival", "time set noon",
                "vastforest unlock all", "mari reset", forestTp(104, 20.5F, 11.5F, coast.y() + 1, -90, 5));
        step(seenAfter(104, 20, 11) + 60, () -> {
            LOGGER.info("[OMORITEST] the coast and the bridge side by side: {}", HsWorld.seam(104, 101));
            check("on the coast: no fog", ForestFog.amount() <= 0);
        });
        // Walked onto, from the coast.
        step(1, () -> record("walk"));
        commands(1, forestTp(104, 25.5F, 11.5F, coast.y() + 1, -90, 5));
        step(10, () -> mc.options.keyUp.setDown(true));
        until(200, "(onto the bridge)", () -> Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) == 101);
        step(10, () -> mc.options.keyUp.setDown(false));
        whole("onto the bridge from the coast", 101);
        // From far away, at once (its dimension there already).
        commands(40, forestTp(95, 40F, 12F, HsWorld.placement(95).y() + 1, 0, 0));
        step(60, () -> record("pier"));
        commands(1, forestTp(326, 17.5F, 37.5F, pier.y() + 1, 180, 5));
        whole("to the pier from far away", 326);
        // From another dimension.
        commands(60, "execute in minecraft:overworld run tp @s 100 -60 100 0 0");
        step(40, () -> record("dimension"));
        commands(1, forestTp(101, 70.5F, 11.5F, bridge.y() + 1, -90, 5));
        whole("to the bridge from another dimension", 101);
        // Through its door of smoke to the pier.
        step(1, () -> record("door"));
        serverCheck(1, "(into its way north)", player -> {
            player.teleportTo(player.serverLevel(), bridge.blockX(73) + 1, bridge.y() + 1, bridge.blockZ(0) + 1, 180, 10);
            return true;
        });
        until(100, "(on the pier)", () -> Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) == 326);
        whole("through the door of smoke to the pier", 326);
        commands(20, forestTp(95, 40F, 12F, HsWorld.placement(95).y() + 1, 0, 0));
        step(60, () -> check("away from them: no fog", ForestFog.amount() <= 0));
        commands(1, "gamerule sendCommandFeedback true");
    }

    /** The station's middle at its feet (map 95's style 6 thing), and the signpost's. */
    private static Vec3 thing(java.util.function.Predicate<com.omori.omorimod.headspace.HsMap.Thing> which) {
        HsWorld.Placement at = HsWorld.placement(95);
        for (var t : Headspace.map(95).things) {
            if (which.test(t)) return new Vec3(at.blockX(0) + (t.left() + t.w() / 2.0) / 16, at.y() + 1, at.blockZ(0) + t.planeZ() / 16.0);
        }
        throw new IllegalStateException();
    }

    private static void view(String name, Vec3 of, double dx, double dy, double dz, double tx, double ty, double tz) {
        step(1, () -> cameraAt(of.add(dx, dy, dz), of.add(tx, ty, tz)));
        step(14, () -> screenshot("omoritest_station_" + name + ".png"));
    }

    private static boolean free(net.minecraft.server.level.ServerPlayer player, Vec3 at) {
        return player.level().noCollision(player.getType().getDimensions().makeBoundingBox(at).deflate(0.001));
    }

    static void sectionsStation(Minecraft mc) {
        section("station");
        Vec3 stop = thing(com.omori.omorimod.headspace.HsMap.Thing::stop), sign = thing(com.omori.omorimod.headspace.HsMap.Thing::sign);
        Vec3 bench = stop.add(com.omori.omorimod.headspace.StopParts.x(87.5F), 0.35, com.omori.omorimod.headspace.StopParts.z(61));
        Vec3 table = stop.add(com.omori.omorimod.headspace.StopParts.x(103.5F), 0.35, com.omori.omorimod.headspace.StopParts.z(104.5F));
        Vec3 bollard = stop.add(com.omori.omorimod.headspace.StopParts.x(21), 0.35, com.omori.omorimod.headspace.StopParts.z(106));
        commands(1, "gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "difficulty peaceful", "class @s omori", "gamemode survival",
                "effect clear @s", "time set noon", "vastforest unlock all", "mari reset",
                String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 180 10", stop.x, stop.y, stop.z + 4));
        commands(seenAfter(95, 39, 10) + 20, "kill @e[type=!player,distance=..60]");
        step(40, () -> mc.options.hideGui = true);
        view("front", stop, 0.5, 4.2, 5.5, 0.3, 0.6, -2.2);
        view("low", stop, -1.5, 1.2, 2.5, 0.5, 0.9, -3);
        view("west", stop, -5.5, 2.2, 0.5, 0.5, 0.8, -2.6);
        view("east", stop, 5.5, 2.6, 0.3, 0.5, 0.6, -3);
        view("above", stop, 0, 8, -0.6, 0, 0, -2.2);
        view("behind", stop, 4.6, 2.9, -4.4, 1.5, 0.8, -1.5);
        view("bench", bench, 0.6, 1.5, 2.6, 0, 0.3, 0);
        view("bench_side", bench, 2.6, 0.7, 1.4, 0, 0.25, 0);
        view("timetable", table, 0.3, 1.9, 2.2, 0, 1.6, 0);
        view("timetable_back", table, -1.4, 2.1, -2.2, 0, 1.5, 0);
        view("bollard", bollard, -0.9, 1.1, 1.2, 0, 0.3, 0);
        view("sign_front", sign, 1.8, 2.6, 2.6, 0, 1.9, 0.2);
        view("sign_west", sign, -3, 2, 0.8, 0, 1.8, 0.4);
        view("sign_east", sign, 3, 2, 0.6, 0, 1.8, 0.4);
        view("sign_users", sign, 2.2, 5, 2.6, 0, 1.2, 0);
        view("sign_south", sign, 0.4, 1.9, 3.4, 0, 1.9, 0);
        step(1, () -> cameraAt(null, null));

        // What is walked into: each thing where it is drawn, the platform between them free.
        serverCheck(1, "walked on: the platform between them; into: the bench, the timetable, both bollards, the wall", player -> {
            Vec3 p = stop.add(0, 0.36, 0);
            boolean free = free(player, p.add(0, 0, -2)) && free(player, p.add(0, 0, -3.6)) && free(player, p.add(-2.8, 0, -3)) && free(player, p.add(1.8, 0, -3.6));
            Vec3 other = stop.add(com.omori.omorimod.headspace.StopParts.x(73), 0.36, com.omori.omorimod.headspace.StopParts.z(106));
            boolean solid = !free(player, bench.add(0, 0.01, 0)) && !free(player, bench.add(-1.5, 0.01, 0)) && !free(player, bench.add(1.5, 0.01, 0))
                    && !free(player, table.add(0, 0.01, 0)) && !free(player, bollard.add(0, 0.01, 0)) && !free(player, other) && !free(player, p.add(0, 0, -5.2));
            LOGGER.info("[OMORITEST] station: free {} {} {} {}, solid {}", free(player, p.add(0, 0, -2)), free(player, p.add(0, 0, -3.6)), free(player, p.add(-2.8, 0, -3)), free(player, p.add(1.8, 0, -3.6)), solid);
            return free && solid;
        });
        commands(5, String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f 180 10", stop.x - 0.9, stop.y, stop.z + 1.5));
        step(5, () -> mc.options.keyUp.setDown(true));
        step(25, () -> mc.options.keyUp.setDown(false));
        step(1, () -> {
            LOGGER.info("[OMORITEST] station: walked to {} from its middle", mc.player.position().subtract(stop));
            check("walked up onto the platform, up to its wall", mc.player.getY() - stop.y > 0.3 && mc.player.getY() - stop.y < 0.4 && mc.player.getZ() - stop.z < -4 && mc.player.getZ() - stop.z > -5);
        });
        // The bench, used from the platform: sat on, where it was used; up again.
        for (double along : new double[]{0.9, -1.2}) {
            commands(5, String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f", bench.x + along, bench.y + 0.01, bench.z + 1.6));
            step(5, () -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, bench.add(along, 0.55, 0.1)));
            step(3, () -> {
                check("the bench looked at", mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && Headspace.stopSeat(hit.getLocation()) != null);
                mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) mc.hitResult);
            });
            serverUntil(20, "sat on the bench where it was used, over its seat", player -> player.getVehicle() != null
                    && Math.abs(player.getX() - bench.x - along) < 0.1 && Math.abs(player.getZ() - bench.z) < 0.1);
            if (along > 0) {
                step(10, () -> LOGGER.info("[OMORITEST] station: sat at {} over the platform", mc.player.position().subtract(bench)));
                view("sat", bench, -0.3, 1.3, 3, 0.9, 0.7, 0);
                view("sat_side", bench, 2.9, 0.75, 0.3, 0.9, 0.6, 0.2);
                step(1, () -> {
                    cameraAt(null, null);
                    check("...its legs out before it", Math.abs(net.minecraft.util.Mth.wrapDegrees(mc.player.yBodyRot)) < 1);
                });
            }
            step(2, () -> mc.options.keyShift.setDown(true));
            serverUntil(20, "...up again", player -> player.getVehicle() == null);
            step(2, () -> mc.options.keyShift.setDown(false));
        }
        // One of the playground's, the same.
        HsWorld.Placement at = HsWorld.placement(92);
        com.omori.omorimod.headspace.HsMap.Thing t = Headspace.map(92).things.stream().filter(com.omori.omorimod.headspace.HsMap.Thing::bench).findFirst().orElseThrow();
        Vec3 other = new Vec3(at.blockX(0) + (t.left() + t.w() / 2.0) / 16, at.y() + 1 + 2 * Headspace.map(92).level((t.left() + t.w() / 2) / 32, t.planeZ() / 32), at.blockZ(0) + t.planeZ() / 16.0);
        commands(1, String.format(java.util.Locale.ROOT, "tp @s %.2f %.2f %.2f 180 30", other.x, other.y, other.z + 1));
        step(seenAfter(92, t.left() / 32, t.planeZ() / 32) + 40, () -> { });
        serverCheck(5, "a bench of the playground's sat on", player -> {
            net.minecraft.core.BlockPos seat = net.minecraft.core.BlockPos.containing(other.add(0, 0.2, -0.4));
            if (!player.level().getBlockState(seat).is(com.omori.omorimod.headspace.HeadspaceBlocks.BENCH.get())) return false;
            Headspace.sit(player, seat);
            return player.isPassenger();
        });
        step(20, () -> { });
        view("sat_playground", other, -1.2, 1.3, 2.6, 0, 0.7, 0);
        view("sat_playground_side", other, 2.8, 0.75, -0.1, 0, 0.6, -0.2);
        step(1, () -> cameraAt(null, null));
        commands(1, "gamemode creative", "gamerule sendCommandFeedback true");
        step(1, () -> mc.options.hideGui = false);
    }
}
