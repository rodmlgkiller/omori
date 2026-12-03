package com.omori.omoritest;

import com.omori.omorimod.battle.DefeatConfig;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.battle.PlotArmor;
import com.omori.omorimod.client.CameraFix;
import com.omori.omorimod.client.DefeatClient;
import com.omori.omorimod.client.DefeatScreen;
import com.omori.omorimod.client.WhiteSpaceIntroScreen;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): a defeated
 * OMORI's two ways back to WHITE SPACE, taken on the ground by its WHITE DOOR's red hand and fallen into the void onto
 * its door, each gone through for real and filmed a picture a tick: as its own player sees it, and from cameras of the
 * test's own beside it.
 */
final class EscapeTests {

    private EscapeTests() {
    }

    /** Where a film's camera is this frame: {its eye, what it looks at}; null: wherever the game has it. */
    interface View {
        @Nullable
        Vec3[] at(DefeatClient.Sequence s, float partialTick);
    }

    /** The film being made: its view; null: none. */
    @Nullable
    static View escapeView;
    @Nullable
    static Marker escapeCamera;
    static boolean escapeListens;
    /** Ticks until the test kills its player (thrown up first, killed once it is off its feet); under none: not. */
    static int killIn = -1;

    /** The film's camera, placed each frame before the world is drawn (after the defeat's own has been). */
    static void placeEscapeCamera(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        DefeatClient.Sequence s = DefeatClient.of(mc.player);
        Vec3[] view = escapeView == null || s == null ? null : escapeView.at(s, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (view == null) {
            if (escapeCamera != null && mc.getCameraEntity() == escapeCamera) {
                CameraFix.cameraOn(mc.player);
            }
            return;
        }
        if (escapeCamera == null || escapeCamera.level() != mc.level) {
            escapeCamera = new Marker(EntityType.MARKER, mc.level);
        }
        Vec3 to = view[1].subtract(view[0]);
        escapeCamera.moveTo(view[0].x, view[0].y, view[0].z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
        escapeCamera.setOldPosAndRot();
        if (mc.getCameraEntity() != escapeCamera) {
            CameraFix.cameraOn(escapeCamera);
        }
    }

    /** In the first two ticks of the defeat being filmed: how wide its walk was drawn at the most, how far apart its legs (radians), in how many pictures. */
    static float walkDrawn, legsApart;
    static int earlyPictures;

    /**
     * What the game drew of a defeated OMORI's legs in its first two ticks, before its own motion has all of it: whatever
     * is hurt has its walk made as wide as a walk goes, all at once, and its legs were flung apart by that.
     */
    static void earlyLegs(net.neoforged.neoforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || event.getEntity() != mc.player) {
            return;
        }
        DefeatClient.Sequence s = DefeatClient.of(mc.player);
        if (s == null || mc.level.getGameTime() - s.start() + event.getPartialTick() >= 2) {
            return;
        }
        earlyPictures++;
        walkDrawn = Math.max(walkDrawn, mc.player.walkAnimation.speed(event.getPartialTick()));
        if (event.getRenderer().getModel() instanceof net.minecraft.client.model.HumanoidModel<?> model) {
            legsApart = Math.max(legsApart, Math.abs(model.rightLeg.xRot - model.leftLeg.xRot));
        }
    }

    /** The way from where it fell to its door, level; and its left side then (the side its door's red hand takes it by). */
    static Vec3[] ways(DefeatClient.Sequence s) {
        Vec3 dir = s.door().subtract(s.origin()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1e-4) {
            float yaw = s.doorYaw() * Mth.DEG_TO_RAD;
            dir = new Vec3(Mth.sin(yaw), 0, -Mth.cos(yaw));
        }
        dir = dir.normalize();
        return new Vec3[]{dir, new Vec3(dir.z, 0, -dir.x)};
    }

    /**
     * Taken on the ground, seen from its left (the side of the hand it is taken by), from its right, from before it, from
     * before it and to its left (three quarters), and from far enough to see its door too.
     */
    static View groundView(String name) {
        return (s, partial) -> {
            Vec3[] w = ways(s);
            Vec3 dir = w[0], left = w[1], at = s.origin();
            return switch (name) {
                case "left" -> new Vec3[]{at.add(left.scale(3.0)).add(dir.scale(0.4)).add(0, 0.9, 0), at.add(dir.scale(0.4)).add(0, 0.75, 0)};
                case "right" -> new Vec3[]{at.add(left.scale(-3.0)).add(dir.scale(0.4)).add(0, 0.9, 0), at.add(dir.scale(0.4)).add(0, 0.75, 0)};
                case "front" -> new Vec3[]{at.add(dir.scale(2.9)).add(left.scale(0.9)).add(0, 1.0, 0), at.add(0, 0.75, 0)};
                case "quarter" -> new Vec3[]{at.add(dir.scale(2.3)).add(left.scale(2.3)).add(0, 1.3, 0), at.add(dir.scale(0.3)).add(0, 0.7, 0)};
                // (Its door, as it goes in at it: from before it and to its left; and from behind it: nothing of it out of its back.)
                case "entry" -> new Vec3[]{s.door().add(dir.scale(-2.7)).add(left.scale(2.3)).add(0, 1.3, 0), s.door().add(dir.scale(-0.7)).add(0, 0.9, 0)};
                case "behind" -> new Vec3[]{s.door().add(dir.scale(2.6)).add(left.scale(2.0)).add(0, 1.5, 0), s.door().add(0, 0.9, 0)};
                default -> {
                    Vec3 middle = at.add(s.door()).scale(0.5);
                    yield new Vec3[]{middle.add(left.scale(6.5)).add(0, 1.4, 0), middle.add(0, 1.0, 0)};
                }
            };
        };
    }

    /** Falling into the void, seen from beside it all the way down (as fast as it falls), level with it; or from over its door, waiting for it. */
    static View fallView(String name) {
        return (s, partial) -> {
            Minecraft mc = Minecraft.getInstance();
            float yaw = s.doorYaw() * Mth.DEG_TO_RAD;
            Vec3 facing = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), side = new Vec3(facing.z, 0, -facing.x);
            Vec3 at = mc.player.getPosition(partial), door = s.door();
            if (name.equals("door")) {
                return new Vec3[]{door.add(side.scale(4.6)).add(facing.scale(-1.2)).add(0, 3.2, 0), door.add(0, 1.2, 0)};
            }
            Vec3 body = new Vec3(at.x, Math.max(at.y, door.y - 2.5), at.z);
            if (name.equals("front")) {
                return new Vec3[]{body.add(facing.scale(3.6)).add(side.scale(0.8)).add(0, 1.4, 0), body.add(0, 1.1, 0)};
            }
            return new Vec3[]{body.add(side.scale(4.4)).add(facing.scale(-0.6)).add(0, 1.3, 0), body.add(0, 1.0, 0)};
        };
    }

    /**
     * One defeat gone through for real, a picture every tick of it named {@code name} and its tick, from its first to its
     * last (however long it takes to begin: at most {@code most} ticks in all): begun by {@code begin} (a step of the
     * test's), seen through {@code view} without its dark over it (null: as its own player sees it), until it is in WHITE
     * SPACE; then out of WHITE SPACE again.
     */
    static void film(Minecraft mc, String name, @Nullable View view, int most, Runnable begin) {
        film(mc, name, view, view == null, most, begin);
    }

    /** The same; {@code dark}: with its dark over it or without. */
    static void film(Minecraft mc, String name, @Nullable View view, boolean dark, int most, Runnable begin) {
        step(10, () -> {
            escapeView = view;
            DefeatScreen.noDarkForTests = !dark;
            noChat = true;
            mc.gui.getChat().clearMessages(false);
            walkDrawn = 0;
            legsApart = 0;
            earlyPictures = 0;
        });
        step(5, begin);
        long[] last = {-1};
        boolean[] seen = {false};
        // (Falling: the tick its feet are under its doorway, when the server had told it would be in, and when its own
        // client reckoned it would.)
        float[] fell = {-1, -1, -1};
        until(most, "escape, " + name + ": taken, and filmed to its end", () -> {
            DefeatClient.Sequence s = mc.player == null ? null : DefeatClient.of(mc.player);
            if (s == null || mc.level == null) {
                return seen[0];
            }
            seen[0] = true;
            long t = mc.level.getGameTime() - s.start();
            if (s.fall() && fell[0] < 0 && mc.player.getY() <= s.door().y + 0.05) {
                fell[0] = t;
                fell[1] = s.fallIn();
                fell[2] = DefeatClient.fallsIn(mc.player, s);
            }
            if (t != last[0]) {
                last[0] = t;
                screenshot(String.format("omoritest_esc_%s_%03d.png", name, t));
            }
            return false;
        });
        serverUntil(200, "escape, " + name + ": in WHITE SPACE", player -> WhiteSpace.isIn(player.level()) && !OmoriDefeat.active(player));
        step(1, () -> {
            escapeView = null;
            DefeatScreen.noDarkForTests = false;
            if (earlyPictures > 0) {
                // Struck down or falling, it stood still in all of these: no walk is drawn of it, however the game throws
                // a hurt thing's legs about (it was drawn 1.5 wide: one leg out before it and one behind, for a tick).
                LOGGER.info("[OMORITEST] {}: in its first two ticks ({} pictures of it), its walk drawn {} wide at the most, its legs {} rad apart",
                        name, earlyPictures, String.format("%.3f", walkDrawn), String.format("%.3f", legsApart));
                check("escape, " + name + ": taken standing still, its legs are not flung apart as a hurt thing's are (its walk drawn "
                        + String.format("%.2f", walkDrawn) + " wide at the most)", walkDrawn <= 0.05F);
            }
            if (fell[1] >= 0) {
                // Its door comes where it will be when the server says: it falls into it then, give or take what the two
                // clocks differ (it came, now and then, where something falling twice as fast would be, and OMORI got
                // there six ticks late, in the dark). And its own client knows when to the tick.
                LOGGER.info("[OMORITEST] {}: under its doorway at tick {} (told {}, reckoned here {})", name, (int) fell[0], (int) fell[1],
                        String.format("%.2f", fell[2]));
                check("escape, " + name + ": it falls into its door when its door was told it would (at " + (int) fell[0] + ", told "
                        + (int) fell[1] + ")", Math.abs(fell[0] - fell[1]) <= 2);
                check("escape, " + name + ": its own client reckons when to the tick (" + String.format("%.2f", fell[2]) + ")",
                        fell[2] >= fell[0] - 0.01F && fell[2] <= fell[0] + 1.01F);
            }
        });
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) {
                intro.skip();
            }
        });
        serverCheck(40, "(out of WHITE SPACE again)", player -> {
            WhiteSpace.leave(player);
            return true;
        });
        commands(20, "kill @e[type=omori:white_door]", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0",
                "kill @e[type=item,distance=..30]");
        step(20, () -> noChat = false);
    }

    static void sectionsEscape(Minecraft mc) {
        Runnable killed = () -> command("kill @s");
        // Into the void from standing still just under the world (slow as it is taken), or after a long fall through a hole
        // in it (as fast as anything falls).
        Runnable slow = () -> command("execute in minecraft:overworld run tp @s 1000.5 -66 1000.5 0 30");
        Runnable fast = () -> command("execute in minecraft:overworld run tp @s 1010.5 -10 1000.5 0 30");

        section("escape.setup");
        // (Without KITE KID's kite, which holds up an OMORI falling from high: with it only where a section says so. Nor
        // "Mari?": she fades away as it is taken, in the pictures' way.)
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "time set noon", "weather clear",
                "mari reset", "pocket @s take kite 9",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "kill @e[type=item,distance=..30]",
                "kill @e[type=experience_orb,distance=..30]", "item replace entity @s weapon.mainhand with omori:shiny_knife",
                // (A way down into the void, away from where it stands.)
                "execute in minecraft:overworld run fill 1010 -64 1000 1010 -61 1000 air");
        serverCheck(20, "(config: nothing lost, its door open 8 s)", player -> {
            DefeatConfig.setForTests(600, "0", "0", 8);
            DefeatConfig.setRecoveryForTests(50, 50);
            PlotArmor.restore(player);
            return true;
        });
        step(1, () -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            if (!escapeListens) {
                escapeListens = true;
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(EscapeTests::placeEscapeCamera);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderLivingEvent.Post.class,
                        EscapeTests::earlyLegs);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> {
                    if (killIn >= 0 && killIn-- == 0) {
                        command("kill @s");
                    }
                });
            }
        });

        section("escape.own");
        // As its own player sees them: its defeat's own camera, the dark coming over it.
        film(mc, "own_ground", null, 140, killed);
        film(mc, "own_fall", null, 200, slow);
        film(mc, "own_fast", null, 260, fast);

        section("escape.staging");
        // Its own camera's ways of showing it taken on the ground, for the user to pick from (DefeatScreen.stagingForTests):
        // as it is (a), its shot of the two of them from nearer (b), and that from behind its left shoulder from the first,
        // its door seen coming (c). Without the dark over them, to be told apart.
        step(1, () -> mc.options.hideGui = true);
        for (int staging = 0; staging < 3; staging++) {
            int k = staging;
            step(1, () -> DefeatScreen.stagingForTests = k);
            film(mc, "stage" + "abc".charAt(k) + "_ground", null, false, 140, killed);
        }
        step(1, () -> {
            DefeatScreen.stagingForTests = 0;
            mc.options.hideGui = false;
        });

        section("escape.ground");
        // Taken on the ground, from the test's cameras: its left, its right, before it, three quarters, and far enough to
        // see its door.
        step(1, () -> mc.options.hideGui = true);
        for (String view : new String[]{"left", "right", "front", "quarter", "wide", "entry", "behind"}) {
            film(mc, "ground_" + view, groundView(view), 140, killed);
        }
        step(1, () -> mc.options.hideGui = false);

        section("escape.air");
        // Struck off its feet (thrown up, killed a moment later, in the air): it comes down to the ground first, knocked
        // back, and only there do its legs give way; all the rest as ever, by when its door and the red hand come.
        Runnable thrown = () -> {
            command("execute in minecraft:overworld run tp @s 1000.5 -54.5 1000.5 0 0");
            killIn = 4;
        };
        step(1, () -> mc.options.hideGui = true);
        film(mc, "air_left", groundView("left"), 160, thrown);
        film(mc, "air_wide", groundView("wide"), 160, thrown);
        step(1, () -> mc.options.hideGui = false);

        section("escape.fall");
        // Falling into the void, from beside it all the way down, from before it, and from over its door.
        step(1, () -> mc.options.hideGui = true);
        film(mc, "fall_side", fallView("side"), 200, slow);
        film(mc, "fall_front", fallView("front"), 200, slow);
        film(mc, "fall_door", fallView("door"), 200, slow);
        film(mc, "fast_side", fallView("side"), 260, fast);
        film(mc, "fast_door", fallView("door"), 260, fast);
        step(1, () -> mc.options.hideGui = false);

        section("escape.kite");
        // With KITE KID's kite (it opens over the void and holds OMORI up): folded away as its door comes, and it falls
        // free into it all the same: it gets to its door, and by when its door was told it would.
        commands(1, "pocket @s take kite 9", "pocket @s give kite");
        film(mc, "own_kite", null, 400, slow);
        step(1, () -> mc.options.hideGui = true);
        boolean[] reached = {false};
        double[] nearest = {Double.MAX_VALUE};
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> {
            DefeatClient.Sequence s = mc.player == null ? null : DefeatClient.of(mc.player);
            if (s != null && s.fall() && mc.level != null) {
                long t = mc.level.getGameTime() - s.start();
                nearest[0] = Math.min(nearest[0], Math.abs(mc.player.getY() - s.door().y));
                // (Through its doorway about when the server said it would be: a couple of ticks either way.)
                reached[0] |= mc.player.getY() <= s.door().y + 0.5 && Math.abs(t - s.fallIn()) <= 3;
            }
        }));
        film(mc, "kite_side", fallView("side"), 400, slow);
        film(mc, "kite_door", fallView("door"), 400, slow);
        step(1, () -> {
            LOGGER.info("[OMORITEST] with its kite: nearest its door {}", String.format("%.2f", nearest[0]));
            check("escape, with its kite: folded away, it falls free into its door, when its door was told", reached[0]);
        });
        serverCheck(1, "...its kite folded away", player -> !com.omori.omorimod.headspace.Kite.out(player));
        step(1, () -> mc.options.hideGui = false);

        section("escape.end");
        commands(1, "execute in minecraft:overworld run fill 1010 -64 1000 1010 -64 1000 bedrock",
                "execute in minecraft:overworld run fill 1010 -63 1000 1010 -62 1000 dirt",
                "execute in minecraft:overworld run setblock 1010 -61 1000 grass_block", "pocket @s take kite 9", "pocket @s give kite");
        serverCheck(1, "(defaults back)", player -> {
            DefeatConfig.setForTests(20, "10%", "25%", 20);
            PlotArmor.restore(player);
            return true;
        });
    }
}
