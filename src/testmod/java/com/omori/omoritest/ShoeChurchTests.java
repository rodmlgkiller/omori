package com.omori.omoritest;

import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod) of the OLD SHOE walked into from round about (the user, 2026-12-20: "que la
 * bota que es la casa de basil tenga colision") and of the CHURCH OF SOMETHING's doors (the same day: shut till the
 * FLOWER CROWN is taken, only it asked about; then gone through walked into or right-clicked, out the same).
 */
final class ShoeChurchTests {

    private ShoeChurchTests() {
    }

    /** OMORI walking from (tx, ty) towards yaw for 50 ticks: where it ends (tiles), logged and checked against a limit. */
    private static void walk(Minecraft mc, String name, float tx, float ty, float yaw, java.util.function.BiPredicate<Double, Double> stopped) {
        commands(10, forestTp(97, tx, ty, 1, yaw, 10));
        step(5, () -> mc.options.keyUp.setDown(true));
        step(50, () -> {
            mc.options.keyUp.setDown(false);
            double x = Headspace.tileX(97, mc.player.getX()), y = Headspace.tileY(97, mc.player.getZ());
            check("the OLD SHOE walked into " + name + ": stopped at tile " + String.format("%.2f, %.2f", x, y)
                    + " (map " + Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) + ")", stopped.test(x, y)
                    && Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) == 97);
            screenshot("omoritest_shoe_" + name.replace(' ', '_') + ".png");
        });
    }

    static void sectionsShoeWalls(Minecraft mc) {
        section("shoe_walls");
        // The shoe is its picture, 4 px thick, standing on its plane (row 11.78, its front 11.84, its back 11.72), tiles
        // 10..14 across; its door (11, 11), the way in. A player (0.3 blocks, 0.15 of a tile, round its middle) stops
        // touching it, and walks behind it, where nothing is drawn (the user: "1:1 el modelo del zapato no bloques
        // invisibles").
        commands(1, "class @s none", "gamemode survival", "gamerule sendCommandFeedback false");
        walk(mc, "from the south left", 10.5F, 13.6F, 180, (x, y) -> y > 11.95 && y < 12.05);
        walk(mc, "from the south right", 12.6F, 13.6F, 180, (x, y) -> y > 11.95 && y < 12.05);
        // (Its heel is drawn high, OMORI drawing it further back: under it, nothing is drawn, and one walks under it.)
        walk(mc, "under its heel", 13.6F, 13.6F, 180, (x, y) -> y < 11.5);
        walk(mc, "from the north", 12.5F, 8.4F, 0, (x, y) -> y > 11.5 && y < 11.6);
        walk(mc, "from the north west", 10.5F, 8.4F, 0, (x, y) -> y > 11.5 && y < 11.6);
        walk(mc, "from the west, along its plane", 8.4F, 11.78F, 270, (x, y) -> x > 9.6 && x < 10.2);
        walk(mc, "from the east, along its plane", 15.6F, 11.78F, 90, (x, y) -> x > 13.05 && x < 13.3);
        walk(mc, "behind it, from the west", 8.4F, 10.9F, 270, (x, y) -> x > 13);
        // Its doorway open: walked into, in.
        commands(10, forestTp(97, 11.45F, 13.6F, 1, 180, 10));
        step(5, () -> mc.options.keyUp.setDown(true));
        serverUntil(80, "the OLD SHOE's door walked into: in BASIL's house", player -> Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 98);
        step(1, () -> mc.options.keyUp.setDown(false));
        commands(1, "gamemode creative", "class @s omori", "gamerule sendCommandFeedback true");
    }

    /** SNOWY HILL's church's doors (map 455, tiles 19, 20 of row 12), at that height over the stoop: their block. */
    private static BlockPos door(int map, int tx, int ty, int up) {
        var at = HsWorld.placement(map);
        return new BlockPos(at.blockX(tx), floorY(map, tx, ty) + up, at.blockZ(ty));
    }

    private static void use(String name, int map, int tx, int ty, int up) {
        serverCheck(1, name, player -> {
            BlockPos pos = door(map, tx, ty, up);
            var state = player.level().getBlockState(pos);
            com.mojang.logging.LogUtils.getLogger().info("[OMORITEST] used {} at {}", state, pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
    }

    private static int map(net.minecraft.server.level.ServerPlayer player) {
        return Headspace.mapAt(player.getX(), player.getY(), player.getZ());
    }

    static void sectionsChurchDoors(Minecraft mc) {
        section("church_doors");
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 19");
        serverCheck(40, "(in SNOWY HILL)", player -> map(player) == 455);
        step(20, com.omori.omorimod.client.BlackSpaceClient::hush);
        step(1, () -> SceneScreen.speed = 10);
        // Without the FLOWER CROWN: walked into, the doors ask about it, and only that; not gone through.
        serverCheck(1, "(two steps before the doors, the FLOWER CROWN not taken)", player -> {
            var at = HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 15), at.blockZ(15) + 1, 180, 0);
            return true;
        });
        step(10, () -> mc.options.keyUp.setDown(true));
        until(80, "walked up to the doors: the FLOWER CROWN asked about", () -> sceneLineIs("blackspace.omori.black_space_rev.message_190"));
        step(40, () -> {
            mc.options.keyUp.setDown(false);
            screenshot("omoritest_church_doors_shut_walked.png");
        });
        serverCheck(1, "...still before the church, not in it", player -> map(player) == 455 && !Headspace.taking(player));
        step(1, () -> check("...not \"The door is locked.\"", !sceneLineIs("blackspace.omori.black_space_flavor_text.message_301")));
        step(1, () -> scene().confirm());
        until(20, "...\"Do you want to pick up the FLOWER CROWN?\"", () -> sceneLineIs("blackspace.omori.black_space_rev.message_189"));
        until(60, "...its choices shown", () -> scene().choices().size() == 2);
        step(1, () -> scene().choose(1));
        step(20, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "...no: still before the church", player -> map(player) == 455 && !Headspace.taking(player));
        // Right-clicked, still without it: the same question, nothing else.
        use("the doors right-clicked, without the FLOWER CROWN", 455, 19, 12, 2);
        until(20, "...the FLOWER CROWN asked about", () -> sceneLineIs("blackspace.omori.black_space_rev.message_190"));
        serverCheck(40, "...still before the church", player -> map(player) == 455 && !Headspace.taking(player));
        step(1, () -> screenshot("omoritest_church_doors_shut_used.png"));
        step(1, () -> scene().confirm());
        until(20, "...asked", () -> sceneLineIs("blackspace.omori.black_space_rev.message_189"));
        until(60, "...its choices shown", () -> scene().choices().size() == 2);
        step(1, () -> scene().choose(0));
        step(20, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "...yes: taken, the doors open", player -> !BlackSpace.wayShut(player, 455, Headspace.map(455).transfers.get(0)));
        // Right-clicked now: in.
        use("the doors right-clicked, the FLOWER CROWN taken", 455, 20, 12, 2);
        serverUntil(80, "...inside the CHURCH OF SOMETHING", player -> map(player) == 456);
        step(30, () -> screenshot("omoritest_church_doors_in_used.png"));
        // Out by right-clicking its doors from inside.
        serverCheck(1, "(inside, a step from its doors out, not touching them, facing them)", player -> {
            var at = HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 45), at.blockZ(45) + 1, 0, 10);
            return true;
        });
        step(20, () -> screenshot("omoritest_church_doors_out_before.png"));
        serverCheck(1, "...still inside, not going out by itself", player -> map(player) == 456 && !Headspace.taking(player));
        use("its doors out right-clicked", 456, 10, 47, 1);
        serverUntil(80, "...out, before the church", player -> map(player) == 455);
        // Walked into: in; walked out: out.
        serverCheck(30, "(two steps before the doors)", player -> {
            var at = HsWorld.placement(455);
            player.connection.teleport(at.blockX(20) + 1, floorY(455, 20, 15), at.blockZ(15) + 1, 180, 0);
            return true;
        });
        step(10, () -> mc.options.keyUp.setDown(true));
        serverUntil(120, "walked into the doors: inside", player -> map(player) == 456);
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(30, "(inside, two steps before its doors out)", player -> {
            var at = HsWorld.placement(456);
            player.connection.teleport(at.blockX(10) + 1, floorY(456, 10, 45), at.blockZ(45) + 1, 0, 0);
            return true;
        });
        step(10, () -> mc.options.keyUp.setDown(true));
        serverUntil(120, "walked out: before the church", player -> map(player) == 455);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }
}
