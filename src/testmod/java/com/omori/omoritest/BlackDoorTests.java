package com.omori.omoritest;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceProgress;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.client.BlackSpaceClient;
import com.omori.omorimod.client.DoorBulb;
import com.omori.omorimod.client.DoorPhotos;
import com.omori.omorimod.client.HeadspaceAnchorRenderer;
import com.omori.omorimod.client.HeadspaceClient;
import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.StrangerHung;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.neighbors.NeighborsStory;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stairs.HandStairsStory;
import com.omori.omorimod.stranger.StrangerFight;
import com.omori.omorimod.whitespace.Scene;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Arrays;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections of three things the user asked for (2027-01-01): BLACK SPACE's doors once STRANGER is beaten, each with a
 * photo of the zone it leads to, as big from afar as from near; the light bulb over the one to STRANGER's church, until it has
 * been talked to; their skip button, WHITE SPACE's door's; that door seen from NEIGHBOR'S ROOM: its keyhole one time in five,
 * then locked at once.
 */
final class BlackDoorTests {

    private static final BlackSpaceProgress ALL_DONE = new BlackSpaceProgress(true, false, 18, (1 << 18) - 1, (1 << 19) - 1, false);

    private BlackDoorTests() {
    }

    static void sections(Minecraft mc) {
        section("bs_doors.setup");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "emotion @s neutral", "keys @s reset",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "blackspace @s reset");
        step(1, () -> {
            StrangerFight.holdForTests = true;
            SceneScreen.speed = 1;
        });
        section("bs_doors.look");
        look(mc);
        section("bs_doors.bulb");
        bulb(mc);
        section("bs_doors.skip");
        skip(mc);
        section("bs_doors.keyhole");
        keyhole(mc);
        section("bs_doors.end");
        step(1, () -> {
            StrangerFight.holdForTests = false;
            SceneScreen.speed = 1;
            NeighborsStory.keyholeForTests = null;
            mc.setScreen(null);
            mc.options.hideGui = false;
        });
        commands(1, "blackspace @s reset", "keys @s reset", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        // Only when asked for: it takes the photos themselves (see tools/DoorPhotos), three minutes of it.
        section("door_photos");
        if (SECTIONS.contains("door_photos")) {
            photos(mc);
        }
    }

    /** STRANGER met, beaten, the KEY of its hall had: as said; every sequence gone through. */
    private static void state(ServerPlayer player, boolean beaten, boolean key) {
        player.setData(ModAttachments.CHURCH_STRANGER, true);
        player.setData(ModAttachments.STRANGER_BEATEN, beaten);
        player.setData(ModAttachments.BLACK_SPACE_PROGRESS, ALL_DONE);
        if (key) {
            HandStairsStory.give(player);
        } else {
            HandStairsStory.reset(player);
        }
        BlackSpace.sync(player);
    }

    private static int map(ServerPlayer player) {
        return BlackSpace.inSequences(player.level()) ? Headspace.mapAt(player.getX(), player.getY(), player.getZ()) : -1;
    }

    // ---------------------------------------------------------------- their photos

    /** In the room, {@code back} blocks before a door (where it faces), looking at the middle of it, turned {@code off} degrees. */
    private static void before(ServerPlayer player, int door, double back, float off) {
        Vec3 foot = Vec3.atBottomCenterOf(BlackSpace.doorAt(door));
        var facing = player.level().getBlockState(BlackSpace.doorAt(door)).getValue(com.omori.omorimod.whitespace.WhiteSpaceObjectBlock.FACING);
        Vec3 at = foot.add(facing.getStepX() * back, 0, facing.getStepZ() * back);
        float pitch = (float) Math.toDegrees(Math.atan2(player.getEyeHeight() - 1, back));
        player.connection.teleport(at.x, 1, at.z, facing.toYRot() + 180 + off, pitch);
    }

    /** Degrees between where the player looks and the middle of a door. */
    private static double off(Minecraft mc, int door) {
        Vec3 to = Vec3.atBottomCenterOf(BlackSpace.doorAt(door)).add(0, 1, 0).subtract(mc.player.getEyePosition());
        return Math.toDegrees(Math.acos(Mth.clamp(to.normalize().dot(mc.player.getViewVector(1)), -1, 1)));
    }

    private static boolean up(int door) {
        return DoorPhotos.drawnForTests() == door && DoorPhotos.thereForTests() == 1;
    }

    private static void look(Minecraft mc) {
        int[] seen = {0};
        float[][] size = {null};
        serverCheck(1, "(in the room, every sequence done, STRANGER to beat still)", player -> {
            state(player, false, false);
            BlackSpace.send(player);
            return true;
        });
        serverCheck(30, "(before SNOWY HILL's door)", player -> {
            before(player, BlackSpace.SNOWY_HILL_DOOR, 5, 0);
            return BlackSpace.isIn(player.level());
        });
        step(20, () -> {
            mc.gui.getChat().clearMessages(false);
            check("STRANGER not beaten: no photo over a door", DoorPhotos.drawnForTests() == -1);
            screenshot("omoritest_door_look_00_before.png");
        });
        serverCheck(1, "(beaten, with the KEY)", player -> {
            state(player, true, true);
            return true;
        });
        boolean[] soft = {false};
        for (int i = 0; i < 12; i++) {
            step(1, () -> soft[0] |= DoorPhotos.thereForTests() > 0.05F && DoorPhotos.thereForTests() < 0.95F);
        }
        until(20, "beaten: looked at, its photo there", () -> up(BlackSpace.SNOWY_HILL_DOOR));
        step(1, () -> {
            check("...come little by little", soft[0]);
            size[0] = DoorPhotos.placeForTests();
            screenshot("omoritest_door_look_01_snowy_hill.png");
        });
        // The same door from near and from afar: as big. (One with no other between: the nearer would be the one looked at.)
        for (double far : new double[]{1.6, 3, 6, 12, 20, 30, 42, 55}) {
            serverCheck(1, "(door 6 from " + far + " blocks)", player -> {
                before(player, 6, far, 0);
                return true;
            });
            until(40, "...its photo", () -> up(6));
            step(3, () -> {
                float[] at = DoorPhotos.placeForTests();
                LOGGER.info("[OMORITEST] from {} blocks: {}", far, Arrays.toString(at));
                check("...as big as from anywhere, over the door, whole on the screen", at[2] == size[0][2] && at[3] == size[0][3]
                        && Math.abs(at[0] + at[2] * mc.getWindow().getHeight() / (double) mc.getWindow().getWidth() / 2 - 0.5) < 0.01
                        && at[0] > 0 && at[1] > 0 && at[1] + at[3] < (far < 2 ? 0.5 : 0.495));
                screenshot("omoritest_door_look_02_from_" + (int) far + ".png");
            });
        }
        serverCheck(1, "(the nearest of them 75 blocks away)", player -> {
            player.connection.teleport(0.5, 1, 95, 180, 2);
            return true;
        });
        step(20, () -> check("further than they are drawn: none", DoorPhotos.drawnForTests() == -1));
        // Each of them with its own zone's.
        for (int i = 0; i <= BlackSpace.STAGE_DOOR; i++) {
            int door = i, leads = i == BlackSpace.STAGE_DOOR ? Headspace.RECITAL_STAGE
                    : BlackSpaceSequence.ALL.get(i == BlackSpace.SNOWY_HILL_DOOR ? BlackSpaceSequence.ALL.size() - 1 : i).map();
            serverCheck(1, "(before door " + i + ")", player -> {
                before(player, door, 4, 0);
                return true;
            });
            until(40, "door " + i + ": its photo", () -> up(door));
            step(1, () -> {
                check("...of map " + leads + ", and there is one", DoorPhotos.photo(door).getPath().endsWith("/" + leads + ".png")
                        && mc.getResourceManager().getResource(DoorPhotos.photo(door)).isPresent());
                screenshot(String.format("omoritest_door_look_03_%02d.png", door));
            });
        }
        // All round from OMORI's spot: whichever is nearest the middle of the view, and one alone.
        for (int i = 0; i < 24; i++) {
            float yaw = i * 15;
            serverCheck(1, "(turned " + yaw + ")", player -> {
                player.connection.teleport(0.5, 1, 0.5, yaw, 2);
                return true;
            });
            step(14, () -> {
                int nearest = -1;
                for (int d = 0; d <= BlackSpace.STAGE_DOOR; d++) {
                    nearest = nearest < 0 || off(mc, d) < off(mc, nearest) ? d : nearest;
                }
                int drawn = DoorPhotos.drawnForTests();
                double least = off(mc, nearest);
                boolean right = drawn < 0 ? least > 11.5 : least < 17 && off(mc, drawn) < least + 2;
                seen[0] += drawn >= 0 ? 1 : 0;
                LOGGER.info("[OMORITEST] turned {}: photo of {}, nearest {} at {} degrees", yaw, drawn, nearest, String.format("%.1f", least));
                check("the photo of the door nearest the middle of the view, or none near it", right);
            });
            if (i % 6 == 0) {
                step(0, () -> screenshot("omoritest_door_look_04_turned_" + (int) yaw + ".png"));
            }
        }
        step(1, () -> check("...at most of the turns one", seen[0] >= 10));
        // Away from them, up and down.
        for (float pitch : new float[]{-60, 60}) {
            serverCheck(1, "(looking " + (pitch < 0 ? "up)" : "down)"), player -> {
                player.connection.teleport(0.5, 1, 0.5, 180, pitch);
                return true;
            });
            step(14, () -> check("...none", DoorPhotos.drawnForTests() == -1));
        }
        // Not with a screen open; over its door wherever that is on the screen.
        serverCheck(1, "(before door 16)", player -> {
            before(player, 16, 8, 0);
            return true;
        });
        until(40, "door 16's photo", () -> up(16));
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("")));
        step(1, () -> check("a screen open: on its way out", DoorPhotos.thereForTests() < 1));
        step(8, () -> check("...gone", DoorPhotos.drawnForTests() == -1));
        step(1, () -> mc.setScreen(null));
        until(20, "...closed: back", () -> up(16));
        serverCheck(1, "(a little to its side)", player -> {
            before(player, 16, 8, -9);
            return true;
        });
        step(12, () -> {
            check("9 degrees to its side: still its photo, still over it", up(16) && DoorPhotos.placeForTests()[0] > 0.46);
            screenshot("omoritest_door_look_05_side.png");
        });
        serverCheck(1, "(well to its side)", player -> {
            before(player, 16, 8, -40);
            return true;
        });
        step(12, () -> check("40 degrees: no longer its", DoorPhotos.drawnForTests() == -1));
    }

    // ---------------------------------------------------------------- the light bulb over the one to the church

    /** On OMORI's spot, facing up the room as the LAPTOP leaves it, turned {@code off} degrees from there. */
    private static void spot(String what, float off) {
        serverCheck(1, what, player -> {
            player.connection.teleport(0.5, 1, 0.5, 180 + off, 2);
            return true;
        });
    }

    /** The bulb on its door's photo: on its corner, all of it on the screen. */
    private static boolean cornered(Minecraft mc) {
        float[] photo = DoorPhotos.placeForTests(), bulb = DoorBulb.placeForTests();
        float high = mc.getWindow().getHeight(), scale = photo[3] * high / 317, left = photo[0] * mc.getWindow().getWidth() + bulb[0] * scale, top = photo[1] * high + bulb[1] * scale;
        float right = left + bulb[2] * scale, foot = top + bulb[3] * scale;
        LOGGER.info("[OMORITEST] the bulb on the photo: {} to {} across, {} to {} down, of {} x {}", left, right, top, foot, mc.getWindow().getWidth(), high);
        return left > photo[0] * mc.getWindow().getWidth() && top >= 0 && right <= mc.getWindow().getWidth() && foot < (photo[1] + photo[3] / 2) * high;
    }

    private static void bulb(Minecraft mc) {
        int door = BlackSpace.SNOWY_HILL_DOOR;
        serverCheck(1, "(in the room, every sequence done, STRANGER to beat still)", player -> {
            state(player, false, false);
            StrangerHung.reset(player);
            BlackSpace.send(player);
            return true;
        });
        step(20, () -> { });
        spot("(on OMORI's spot, as the LAPTOP leaves it)", 0);
        step(20, () -> {
            check("STRANGER not beaten: no bulb over the door to its church", !DoorBulb.shown() && !DoorBulb.overDoorForTests());
            screenshot("omoritest_door_bulb_00_before.png");
        });
        serverCheck(1, "(beaten, its KEY not had yet)", player -> {
            state(player, true, false);
            return StrangerHung.waits(player);
        });
        until(40, "beaten: TV GIRL's bulb over the door to its church", DoorBulb::overDoorForTests);
        step(10, () -> {
            check("...over the door, not on a photo (none looked towards)", !DoorBulb.onPhotoForTests() && DoorPhotos.drawnForTests() != door);
            screenshot("omoritest_door_bulb_01_from_the_spot.png");
        });
        // Looked towards: its photo over it, the bulb on that one's corner.
        for (double far : new double[]{1.6, 4, 9, 24}) {
            serverCheck(1, "(that door from " + far + " blocks)", player -> {
                before(player, door, far, 0);
                return true;
            });
            until(40, "...its photo", () -> up(door));
            step(8, () -> {
                check("...the bulb on its corner, whole on the screen, no longer over the door", DoorBulb.onPhotoForTests() && !DoorBulb.overDoorForTests() && cornered(mc));
                screenshot("omoritest_door_bulb_02_from_" + (int) far + ".png");
            });
            serverCheck(1, "(a little away from it)", player -> {
                before(player, door, far, 20 + (float) Math.toDegrees(Math.atan(0.325 / far)));
                return true;
            });
            until(40, "...over the door again, its photo gone", () -> DoorBulb.overDoorForTests() && !DoorBulb.onPhotoForTests());
            step(6, () -> screenshot("omoritest_door_bulb_03_beside_" + (int) far + ".png"));
        }
        serverCheck(1, "(before door 6)", player -> {
            before(player, 6, 4, 0);
            return true;
        });
        until(40, "another door's photo", () -> up(6));
        step(8, () -> {
            check("...no bulb on it", !DoorBulb.onPhotoForTests());
            screenshot("omoritest_door_bulb_04_another.png");
        });
        // Nobody else's business: only OMORI is talked to.
        commands(1, "class @s none");
        spot("(no longer OMORI)", 0);
        until(40, "not OMORI: none", () -> !DoorBulb.shown() && !DoorBulb.overDoorForTests());
        commands(1, "class @s omori");
        until(40, "OMORI again: there", DoorBulb::overDoorForTests);
        // Talked to: gone for good.
        serverCheck(1, "(STRANGER has said all it had to say)", player -> {
            player.setData(ModAttachments.STRANGER_TOLD, true);
            return !StrangerHung.waits(player);
        });
        until(40, "talked to: no bulb any more", () -> !DoorBulb.shown() && !DoorBulb.overDoorForTests());
        step(5, () -> screenshot("omoritest_door_bulb_05_told.png"));
        serverCheck(1, "(before its door)", player -> {
            before(player, door, 4, 0);
            return true;
        });
        until(40, "...its photo", () -> up(door));
        step(8, () -> {
            check("...without it too", !DoorBulb.onPhotoForTests() && !DoorBulb.overDoorForTests());
            screenshot("omoritest_door_bulb_06_told_photo.png");
        });
        serverCheck(1, "(as it was)", player -> {
            StrangerHung.reset(player);
            return true;
        });
    }

    // ---------------------------------------------------------------- their skip button

    private static boolean use(ServerPlayer player, int door) {
        BlackSpace.use(player, WhiteSpaceObject.WHITE_DOOR, BlackSpace.doorAt(door), player.level().getBlockState(BlackSpace.doorAt(door)));
        return BlackSpace.entering(player);
    }

    private static boolean opening() {
        return scene() != null && scene().scene() == Scene.BLACK_DOOR;
    }

    private static void skip(Minecraft mc) {
        long[] since = {0};
        // Before STRANGER is beaten: as ever, nothing over the screen.
        serverCheck(1, "(in the room with a BLACK KEY, STRANGER to beat still)", player -> {
            state(player, false, false);
            player.setData(ModAttachments.BLACK_SPACE_PROGRESS, new BlackSpaceProgress(true, true, 3, 0b111, 0b111, false));
            BlackSpace.send(player);
            BlackSpace.sync(player);
            return true;
        });
        serverCheck(30, "STRANGER not beaten: a door opened with a BLACK KEY", player -> {
            before(player, 6, 2.5, 0);
            return use(player, 6);
        });
        for (int i = 0; i < 3; i++) {
            step(18, () -> check("...no skip button, nothing over the screen", mc.screen == null && BlackSpaceClient.inBlackSpace()));
        }
        serverUntil(60, "...into the next sequence", player -> map(player) == BlackSpaceSequence.ALL.get(3).map());
        // Beaten: the button, clicked where it is.
        step(40, () -> {
            mc.setScreen(null);
            BlackSpaceClient.hush();
        });
        back(mc);
        serverCheck(20, "beaten: a door opened with the KEY", player -> {
            before(player, 7, 2.5, 0);
            since[0] = player.level().getGameTime();
            return use(player, 7);
        });
        step(3, () -> check("...the WHITE DOOR's skip button, at the bottom right", opening() && scene().skippableNow()));
        step(21, () -> {
            check("...the door not opened yet, the button to be seen", opening() && BlackSpaceClient.inBlackSpace());
            screenshot("omoritest_door_skip_01_button.png");
        });
        step(1, () -> {
            check("...nothing elsewhere", scene().mouseClicked(mc.screen.width / 2.0, mc.screen.height / 2.0, 0) && opening() && scene().skippableNow());
            scene().mouseClicked(mc.screen.width - 8 - 15, mc.screen.height - 8 - 10, 0);
        });
        serverUntil(12, "...clicked: through it at once", player -> map(player) == BlackSpaceSequence.ALL.get(7).map() && !BlackSpace.entering(player)
                && player.level().getGameTime() - since[0] < 45);
        serverCheck(5, "...the KEY kept, nothing else changed", player -> HandStairsStory.has(player).key() && BlackSpace.progress(player).equals(ALL_DONE));
        step(60, () -> {
            check("...and the scene gone", !opening());
            screenshot("omoritest_door_skip_02_through.png");
            mc.setScreen(null);
            BlackSpaceClient.hush();
        });
        // Not clicked: as long as it ever took, the door seen opening.
        back(mc);
        serverCheck(20, "not skipped", player -> {
            before(player, 9, 3, 0);
            since[0] = player.level().getGameTime();
            return use(player, 9);
        });
        step(52, () -> {
            check("...the door open before OMORI, the button over it still", opening() && scene().skippableNow());
            screenshot("omoritest_door_skip_03_opens.png");
        });
        serverUntil(60, "...through as it ever did", player -> map(player) == BlackSpaceSequence.ALL.get(9).map() && player.level().getGameTime() - since[0] >= 68);
        step(60, () -> {
            check("...and the scene gone", !opening());
            mc.setScreen(null);
            BlackSpaceClient.hush();
        });
        // SNOWY HILL's and the stage's, skipped at once (the door not open yet).
        back(mc);
        serverCheck(20, "SNOWY HILL's door", player -> {
            before(player, BlackSpace.SNOWY_HILL_DOOR, 2.5, 0);
            return use(player, BlackSpace.SNOWY_HILL_DOOR);
        });
        step(3, () -> scene().skip());
        serverUntil(12, "...skipped: there at once", player -> map(player) == BlackSpaceSequence.ALL.get(BlackSpace.LAST).map());
        step(60, () -> mc.setScreen(null));
        back(mc);
        serverCheck(20, "the stage's door", player -> {
            before(player, BlackSpace.STAGE_DOOR, 2.5, 0);
            return use(player, BlackSpace.STAGE_DOOR);
        });
        step(3, () -> check("...its button", opening() && scene().skippableNow()));
        step(1, () -> scene().skip());
        serverUntil(12, "...skipped: on the RECITAL STAGE", player -> map(player) == Headspace.RECITAL_STAGE);
        step(40, () -> check("...and the scene gone", !opening()));
        // (Its word alone, no door opening: nothing.)
        back(mc);
        step(20, () -> PacketDistributor.sendToServer(new SceneActionPayload(SceneActionPayload.Action.BLACK_DOOR_SKIP)));
        serverCheck(10, "skipped with no door opening: nothing", player -> BlackSpace.isIn(player.level()));
    }

    /** In the room again, STRANGER beaten, the KEY had. */
    private static void back(Minecraft mc) {
        serverCheck(1, "(back in the room, with the KEY)", player -> {
            state(player, true, true);
            BlackSpace.send(player);
            return true;
        });
        step(25, () -> mc.setScreen(null));
    }

    // ---------------------------------------------------------------- WHITE SPACE's door from NEIGHBOR'S ROOM

    private static void keyhole(Minecraft mc) {
        int[] many = {0, 0, 0};
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 1.0 1 11.0 0 0");
        serverCheck(40, "one time in five the keyhole", player -> {
            NeighborsStory.unlock(player);
            NeighborsStory.keyholeForTests = null;
            RandomSource random = RandomSource.create();
            for (int i = 0; i < 10_000; i++) {
                many[0] += NeighborsStory.keyholeShows(random) ? 1 : 0;
            }
            LOGGER.info("[OMORITEST] the keyhole {} times in 10000", many[0]);
            return Math.abs(many[0] - 2000) < 200 && NeighborsRoom.isIn(player.level());
        });
        step(1, () -> {
            SceneScreen.speed = 10;
            NeoForge.EVENT_BUS.addListener((PlaySoundEvent event) -> {
                if (event.getSound() != null && event.getSound().getLocation().equals(ModSounds.NEIGHBORS_LOCKED_DOOR.value().getLocation())) {
                    many[2]++;
                }
            });
        });
        for (int i = 0; i < 40; i++) {
            useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
            until(20, "(asked)", () -> scene() != null && scene().scene() == Scene.EXIT_DOOR && !scene().choices().isEmpty());
            step(0, () -> {
                many[1] += scene().choices().size() == 3 ? 1 : 0;
                if (scene().choices().size() != 2 && scene().choices().size() != 3) {
                    check("the door: two or three choices", false);
                }
                mc.setScreen(null);
            });
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] the keyhole {} times of 40 uses", many[1]);
            check("the door used 40 times: the keyhole some of them, far from most", many[1] >= 1 && many[1] <= 20);
        });
        // Without it: back, or nothing.
        step(1, () -> {
            NeighborsStory.keyholeForTests = false;
            SceneScreen.speed = 4;
        });
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(20, () -> {
            check("without the keyhole: back, or nothing", scene() != null && scene().choices().size() == 2);
            screenshot("omoritest_door_keyhole_01_without.png");
            PacketDistributor.sendToServer(new SceneActionPayload(SceneActionPayload.Action.KEYHOLE));
        });
        serverCheck(5, "...not to be looked into then", player -> !NeighborsStory.keyholeLocked(player));
        step(1, () -> scene().choose(1));
        step(15, () -> check("DO NOTHING: nothing", mc.screen == null));
        // With it.
        step(1, () -> NeighborsStory.keyholeForTests = true);
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(20, () -> {
            check("with the keyhole: back, the keyhole, nothing", scene() != null && scene().choices().size() == 3);
            screenshot("omoritest_door_keyhole_02_with.png");
        });
        step(1, () -> {
            SceneScreen.speed = 1;
            scene().choose(1);
        });
        step(25, () -> {
            check("LOOK INTO THE KEYHOLE: straight to SOMETHING behind the door", scene() != null && scene().scene() == Scene.KEYHOLE && scene().showsPicture());
            screenshot("omoritest_door_keyhole_03_something.png");
        });
        until(200, "...then the room again", () -> mc.screen == null);
        // From then on: the sound and the line at once, nothing asked, both ways.
        for (int i = 0; i < 5; i++) {
            int n = i;
            step(8, () -> many[2] = 0);
            useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
            until(6, "looked into: used, locked at once: no question, its line...", () -> mc.screen == null && lineIs("neighbors.omori.locked"));
            step(2, () -> {
                check("...and its sound, once", many[2] == 1 && mc.screen == null);
            });
            if (n == 0) {
                step(24, () -> screenshot("omoritest_door_keyhole_04_locked.png"));
            }
            if (i == 2) {
                // Kept through death and out of the game.
                commands(1, "class @s none");
                commands(5, "kill @s");
                step(20, () -> mc.player.respawn());
                commands(30, "class @s omori", "execute in omori:neighbors_room run tp @s 1.0 1 11.0 0 0");
                serverCheck(30, "dead and back: locked still", player -> NeighborsStory.keyholeLocked(player) && NeighborsRoom.isIn(player.level()));
                step(1, () -> mc.setScreen(null));
            } else if (i == 3) {
                serverCheck(1, "...in what is saved of the player too", player -> {
                    var saved = player.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                    return saved.getCompound("neoforge:attachments").getLong("omori:keyhole_time") > 0;
                });
            }
        }
        serverCheck(1, "(almost 5 minutes later)", player -> {
            player.setData(ModAttachments.KEYHOLE_TIME, player.serverLevel().getGameTime() - NeighborsStory.KEYHOLE_LOCK + 40);
            return NeighborsStory.keyholeLocked(player);
        });
        serverCheck(50, "5 minutes later: open again", player -> !NeighborsStory.keyholeLocked(player) && !WhiteSpace.isIn(player.level()));
        step(1, () -> {
            SceneScreen.speed = 4;
            NeighborsStory.keyholeForTests = null;
        });
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        until(20, "...asked again", () -> scene() != null && scene().choices().size() >= 2);
        step(1, () -> scene().choose(0));
        until(20, "\"Do you want to go back to WHITE SPACE?\"", () -> sceneLineIs("neighbors.omori.back_to_white_space") && !scene().choices().isEmpty());
        step(1, () -> scene().choose(0));
        serverUntil(60, "YES: in WHITE SPACE", player -> WhiteSpace.isIn(player.level()));
    }

    // ---------------------------------------------------------------- the photos themselves

    /** A zone's camera: {@code up} blocks over the floor of the lowest of that map, looking at that place of it. {name, x, y, up, x, y, up} (tiles, blocks) */
    private record View(String name, double x, double y, double up, double atX, double atY, double atUp) {
    }

    private static void photos(Minecraft mc) {
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "emotion @s neutral", "clear @s",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "blackspace @s reset");
        step(1, () -> {
            StrangerFight.holdForTests = true;
            mc.options.hideGui = true;
        });
        double church = 2 * Headspace.map(455).level(20, 14), deck = 2 * Headspace.map(460).level(24, 15);
        zone(mc, 1, false, new View("", 21, 64.6, 3, 22.3, 58.6, 2.9));
        zone(mc, 2, false, new View("", 46.5, 28.5, 5, 44.5, 19, 3.5));
        zone(mc, 3, true, new View("", 47, 72, 2.6, 47.2, 60, 6.2));
        zone(mc, 4, false, new View("", 31.8, 32, 5, 28.9, 24, 1.7));
        zone(mc, 5, false, new View("", 3.8, 10.6, 2.6, 24, 8, 1));
        zone(mc, 6, false, new View("", 9.6, 17.3, 3.3, 9.6, 14.2, 1));
        zone(mc, 7, false, new View("", 31.2, 26.4, 2.3, 31.6, 21, 2.5));
        zone(mc, 8, false, new View("", 30.8, 29.2, 2.6, 29.8, 12, 2.2));
        zone(mc, 9, false, new View("", 14.9, 19.8, 3.2, 14.2, 14.2, 2.6));
        zone(mc, 10, true, new View("", 57, 52.6, 3.2, 55.3, 47, 1.8));
        zone(mc, 11, false, new View("", 14.7, 8.2, 2.1, 14.5, 5.5, 1.3));
        zone(mc, 12, false, new View("", 24.5, 16, deck + 4.5, 24, 8, deck + 7.5));
        zone(mc, 13, false, new View("", 20.6, 19.7, 2, 19.3, 16.6, 1.7));
        zone(mc, 14, true, new View("", 10.5, 62, 4, 10.5, 42, 2.5));
        zone(mc, 15, false, new View("", 24.5, 5.4, 1.9, 24.5, 3.5, 1.4));
        zone(mc, 16, false, new View("", 15, 14, 3.5, 14.5, 7.5, 1.8));
        zone(mc, 17, false, new View("", 20.5, 23.5, 3, 20.5, 14, 6.5));
        zone(mc, 18, false, new View("", 10.5, 25, 6, 10.5, 12, 6));
        zone(mc, 19, false, new View("", 20.5, 21.5, church + 2.6, 20.5, 10, church + 7.5));
        serverCheck(1, "(on the RECITAL STAGE, STRANGER beaten)", player -> {
            state(player, true, true);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            ChurchStranger.byDoor(player);
            return true;
        });
        step(40, () -> mc.setScreen(null));
        views(mc, Headspace.RECITAL_STAGE, new View("", 14.5, 23.2, 7.6, 14.5, 5, 4.3));
        step(1, () -> {
            StrangerFight.holdForTests = false;
            mc.options.hideGui = false;
        });
        commands(1, "gamemode survival", "blackspace @s reset", "keys @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }

    /** In that sequence, from each of those places. {@code done}: its KEY had already (it would be in the picture; the RED HANDS come then, not in it). */
    private static void zone(Minecraft mc, int sequence, boolean done, View... views) {
        int map = BlackSpaceSequence.ALL.get(sequence - 1).map();
        commands(1, "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(10, "blackspace @s sequence " + sequence);
        serverUntil(60, "in sequence " + sequence, player -> map(player) == map);
        if (done) {
            serverCheck(1, "(its KEY had)", player -> {
                player.setData(ModAttachments.BLACK_SPACE_PROGRESS, ALL_DONE);
                BlackSpace.sync(player);
                return true;
            });
        }
        step(30, () -> {
            BlackSpaceClient.hush();
            mc.setScreen(null);
        });
        views(mc, map, views);
    }

    private static void views(Minecraft mc, int map, View... views) {
        commands(1, "gamemode spectator");
        for (View view : views) {
            HsWorld.Placement at = HsWorld.placement(map);
            Vec3 from = new Vec3(at.blockX(0) + 2 * view.x, at.y() + 1 + view.up, at.blockZ(0) + 2 * view.y);
            Vec3 to = new Vec3(at.blockX(0) + 2 * view.atX, at.y() + 1 + view.atUp, at.blockZ(0) + 2 * view.atY);
            serverCheck(1, "map " + map + " from " + view.x + ", " + view.y, player -> {
                Vec3 way = to.subtract(from);
                player.connection.teleport(from.x, from.y - player.getEyeHeight(), from.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)),
                        (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
                return true;
            });
            until(300, "...there to be seen", () -> HeadspaceAnchorRenderer.built(map, to, 10) && HeadspaceClient.settledIn());
            step(12, () -> screenshot("omoritest_door_photo_" + map + (view.name.isEmpty() ? "" : "_" + view.name) + ".png"));
        }
    }
}
