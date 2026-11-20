package com.omori.omoritest;

import net.minecraft.world.level.Level;
import net.minecraft.world.inventory.ChestMenu;
import com.omori.omorimod.client.WhiteSpaceObjectRenderer;
import com.omori.omorimod.whitespace.Scene;
import com.omori.omorimod.neighbors.DrawerBlockEntity;
import com.omori.omorimod.neighbors.NeighborsBlocks;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.client.HeadspaceClient;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.network.AvatarPayload;
import com.omori.omorimod.classes.OmoriAvatar;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.client.CameraShake;
import com.omori.omorimod.toy.Toy;
import com.omori.omorimod.client.FearEffects;
import com.omori.omorimod.client.HangmanScreen;
import com.omori.omorimod.client.KeyPickupScreen;
import com.omori.omorimod.client.OmoriMessageBox;
import com.omori.omorimod.client.WhiteSpaceClient;
import com.omori.omorimod.client.WhiteSpaceIntroScreen;
import com.omori.omorimod.client.WhiteSpaceCameraPan;
import com.omori.omorimod.client.KnifeFallScene;
import com.omori.omorimod.client.WhiteSpaceSceneScreen;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceBlocks;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlock;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlockEntity;
import com.omori.omorimod.whitespace.WhiteSpaceProgress;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.omori.omorimod.hangman.KeyEntity;
import com.omori.omorimod.client.OmoriMenuScreen;
import com.omori.omorimod.client.ObservedMarkers;
import com.omori.omorimod.client.SkillTargeting;
import com.omori.omorimod.client.SkillWheelScreen;
import com.omori.omorimod.network.EquipSkillPayload;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.pocket.PocketData;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.InvulnerablePayload;
import com.omori.omorimod.stats.EmotionCombat;
import com.omori.omorimod.stats.OmoriArmor;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.item.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.Screenshot;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static com.omori.omoritest.OmoriTestMod.*;
import static com.omori.omoritest.ForestMariDefeatTests.*;
import static com.omori.omoritest.BlackSpaceFoesTests.*;
import static com.omori.omoritest.CoastPyreflyChaseTests.*;
import static com.omori.omoritest.KnifeTests.*;
import static com.omori.omoritest.FollowUpTests.*;
import static com.omori.omoritest.DpsTests.*;
import static com.omori.omoritest.HappyTests.*;
import static com.omori.omoritest.AngryTests.*;
import static com.omori.omoritest.SadTests.*;
import static com.omori.omoritest.TentacleTests.*;
import static com.omori.omoritest.DeepWellTests.*;
import static com.omori.omoritest.AbyssTests.*;
import static com.omori.omoritest.PlaygroundTests.*;
import static com.omori.omoritest.DaddyTests.*;
import static com.omori.omoritest.WillowTests.*;
import static com.omori.omoritest.PyreflyMariTests.*;
import static com.omori.omoritest.MariGuideTests.*;
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): the LOST
 * FOREST: walking it, its puzzle, its glitches, "Mari?" there.
 */
final class LostForestTests {

    private LostForestTests() {
    }

    /** A band's drawing: how wide, how high what is seen of it is; how many of its middle's pixels are dark and seen (its inside). */
    static int[] band(Minecraft mc, String name) {
        try (var in = mc.getResourceManager().open(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "textures/item/" + name + ".png"));
             var image = com.mojang.blaze3d.platform.NativeImage.read(in)) {
            int x0 = 99, y0 = 99, x1 = -1, y1 = -1, dark = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int p = image.getPixelRGBA(x, y);
                    if ((p >>> 24) >= 128) {
                        x0 = Math.min(x0, x);
                        y0 = Math.min(y0, y);
                        x1 = Math.max(x1, x);
                        y1 = Math.max(y1, y);
                    }
                }
            }
            // (Its middle: a quarter of the way in from each side of what is seen.)
            for (int y = y0 + (y1 - y0) / 3; y <= y1 - (y1 - y0) / 3; y++) {
                for (int x = x0 + (x1 - x0) / 3; x <= x1 - (x1 - x0) / 3; x++) {
                    int p = image.getPixelRGBA(x, y);
                    if ((p >>> 24) >= 128 && (p & 255) + (p >> 8 & 255) + (p >> 16 & 255) < 3 * 0x60) dark++;
                }
            }
            return new int[]{x1 - x0 + 1, y1 - y0 + 1, dark};
        } catch (java.io.IOException e) {
            return new int[]{0, 0, -1};
        }
    }

    /** The LOST FOREST walked map by map; its puzzle's zones each on its own; its glitches; PYREFLY FOREST's SOMETHINGS. */
    static void sectionsLost(Minecraft mc) {
        section("lost_forest_walk");
        // Its blocks as they are, walked from each way in to each way out (LostForestWalk): pictures in run-test/lost_walk.
        commands(1, "vastforest unlock all");
        serverCheck(1, "each way out of each map of the LOST FOREST reached from each way in", player ->
                LostForestWalk.report(player.server, new java.io.File("lost_walk"), 1.2, 161, 162, 349, 350, 351, 352, 353, 354, 163));

        section("lost_forest_arrive");
        // Teleported there: how long until all of it is drawn (each map, then the same place in map 162).
        commands(1, "gamemode creative", "time set noon", "weather clear", "vastforest unlock all", "fear @s spiders overcome", "mari reset");
        step(1, () -> mc.options.hideGui = true);
        for (int id : new int[]{162, 349, 351, 352, 354}) {
            LostForestWalk.View view = LostForestWalk.views(id).get(id == 162 ? 2 : 0);
            commands(1, forestTp(id, view.tx(), view.ty(), 1, view.yaw(), 8));
            for (int after : new int[]{10, 20, 30, 60, 120}) {
                step(after == 10 ? 10 : after == 20 ? 10 : after == 30 ? 10 : after == 60 ? 30 : 60, () -> {
                    LOGGER.info("[OMORITEST] arrive map {} tile {},{} after {}: at {} map {} ; anchors loaded {}", id, view.tx(), view.ty(), after, mc.player.position(),
                            Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()), mc.level.isLoaded(new net.minecraft.core.BlockPos(HsWorld.placement(id).blockX(0), Headspace.anchorY(id), HsWorld.placement(id).blockZ(0))));
                    screenshot("omoritest_arrive_" + id + "_" + after + ".png");
                });
            }
        }
        step(1, () -> mc.options.hideGui = false);

        section("lost_forest_tour");
        // What one sees on the way to each of its ways out, map by map.
        commands(1, "gamemode creative", "effect give @s minecraft:night_vision 900 0 true", "time set noon", "weather clear", "vastforest unlock all", "fear @s spiders overcome", "mari reset");
        step(1, () -> mc.options.hideGui = true);
        for (int id : new int[]{161, 162, 349, 350, 351, 352, 353, 354, 163}) {
            for (LostForestWalk.View view : LostForestWalk.views(id)) {
                commands(1, forestTp(id, view.tx(), view.ty(), 1, view.yaw(), 8));
                step(25, () -> screenshot("omoritest_tour_" + view.map() + "_" + view.name() + ".png"));
                step(25, () -> screenshot("omoritest_tour_" + view.map() + "_" + view.name() + "_later.png"));
            }
            var map = Headspace.map(id);
            HsWorld.Placement at = HsWorld.placement(id);
            Vec3 middle = new Vec3(at.blockX(0) + map.width, 1, at.blockZ(0) + map.height);
            step(1, () -> cameraAt(middle.add(0, Math.max(map.width, map.height) * 1.4, map.height * 0.9), middle));
            step(25, () -> screenshot("omoritest_tour_" + id + "_above.png"));
            step(1, () -> cameraAt(null, null));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "effect clear @s");

        section("lost_puzzle");
        // The LOST FOREST's puzzle, its zones each on its own: walked through as OMORI goes through it, each way in turn (the
        // screen going black, then there); the wrong ones back to its first zone; nowhere DADDY LONGLEGS's old ways.
        step(1, () -> check("each of its zones a piece of its own, no way between them walked across", java.util.stream.IntStream.of(349, 350, 351, 352, 353, 354).allMatch(a ->
                java.util.stream.IntStream.of(162, 163, 349, 350, 351, 352, 353, 354).allMatch(b -> a == b || !HsWorld.seam(a, b) && HsWorld.placement(a).piece() != HsWorld.placement(b).piece()))));
        step(1, () -> check("...nobody taken back by an invisible way of DADDY LONGLEGS's", java.util.stream.IntStream.of(349, 350, 351, 352, 353, 354).allMatch(a ->
                Headspace.map(a).transfers.stream().noneMatch(t -> t.name().equals("daddy")))));
        commands(1, "class @s omori", "gamemode survival", "effect give @s minecraft:resistance 900 4 true", "effect give @s minecraft:saturation 900 1 true",
                "vastforest unlock all", "fear @s spiders overcome", "mari reset", "kill @e[type=!minecraft:player]");
        // Each way: from where to walk straight into it (tile, yaw), the map it ends up on. The right ones in turn.
        Object[][] rightWays = {
                {162, 22.5F, 9.5F, 180F, 349}, // the clearing's way north-east
                {349, 2.5F, 5.5F, 90F, 350},   // west
                {350, 20.5F, 15.5F, -90F, 351},// east
                {351, 1.5F, 1.5F, 180F, 352},  // north-west
                {352, 17.5F, 18.5F, 0F, 353},  // south
                {353, 3.5F, 11.5F, 90F, 354},  // west
                {354, 6.5F, 3.5F, 180F, 163},  // north
        };
        for (Object[] way : rightWays) {
            int from = (Integer) way[0], to = (Integer) way[4];
            commands(1, forestTp(from, (Float) way[1], (Float) way[2], 1, (Float) way[3], 10));
            step(5, () -> mc.options.keyUp.setDown(true));
            serverUntil(120, "from " + from + ", walked on: to " + to, player -> {
                int now = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
                if (now != from && now >= 0) LOGGER.info("[OMORITEST] ...on map {} tile {},{}", now, Headspace.tileX(now, player.getX()), Headspace.tileY(now, player.getZ()));
                return now == to;
            });
            step(1, () -> mc.options.keyUp.setDown(false));
            step(30, () -> screenshot("omoritest_lost_puzzle_" + to + ".png"));
        }
        // The wrong ones: back at its first zone (the clearing's, back in the clearing).
        for (int id : new int[]{162, 349, 350, 351, 352, 353, 354}) {
            for (com.omori.omorimod.headspace.HsMap.Transfer t : Headspace.map(id).transfers) {
                if (t.map() != (id == 162 ? 162 : 349) || id == 350 && t.ty() == 5) continue;
                // (Walked into from the walkable tile nearest it that isn't on it: the side of the map it is on.)
                float[] spot = LostForestWalk.intoWay(id, t);
                commands(1, forestTp(id, spot[0], spot[1], 1, spot[2], 10));
                step(3, () -> mc.options.keyUp.setDown(true));
                int target = t.map();
                serverUntil(100, "from " + id + " the wrong way (" + t.x0() + "," + t.y0() + "): back on " + target, player ->
                        Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == target
                                && Math.abs(Headspace.tileY(target, player.getZ()) - t.ty()) < 4);
                step(1, () -> mc.options.keyUp.setDown(false));
                step(3, () -> {
                });
            }
        }
        // Where a zone lay beside another once: nothing left of it (its anchors, its floor).
        serverCheck(5, "nothing left of 352 and 354 where they lay beside 351 and 163", player -> {
            net.minecraft.server.level.ServerLevel level = player.server.getLevel(Headspace.LEVEL);
            Headspace.ensure(level, 351);
            Headspace.ensure(level, 163);
            for (int[] was : HsWorld.LAID_BEFORE) {
                var map = Headspace.map(was[0]);
                HsWorld.Placement old = new HsWorld.Placement(was[0], was[1], was[2], was[3], 0);
                for (int cy = 0; cy < map.height; cy += 16) {
                    for (int cx = 0; cx < map.width; cx += 16) {
                        if (!level.getBlockState(new net.minecraft.core.BlockPos(old.blockX(cx), Headspace.anchorY(was[0]), old.blockZ(cy))).isAir()) {
                            LOGGER.info("[OMORITEST] ...an anchor left of {} at tile {},{}", was[0], cx, cy);
                            return false;
                        }
                    }
                }
            }
            return true;
        });
        commands(1, "effect clear @s");

        section("lost_glitch");
        // The LOST FOREST more glitched the further in, its music with it: on each map in turn, how much, its pictures.
        step(1, () -> check("each map further in than the one before", java.util.stream.IntStream.range(1, LOST_ORDER.length).allMatch(i ->
                HsWorld.lostDepth(LOST_ORDER[i]) > HsWorld.lostDepth(LOST_ORDER[i - 1])) && HsWorld.lostDepth(160) == 0 && HsWorld.lostDepth(LOST_ORDER[LOST_ORDER.length - 1]) == 1));
        commands(1, "class @s omori", "gamemode creative", "time set noon", "weather clear", "vastforest unlock all", "fear @s spiders overcome");
        serverCheck(20, "(\"Mari?\" there: the forest's glitches with her)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(1, () -> mc.options.hideGui = true);
        step(1, () -> check("more foci the further in, on each map's walked ground", fociOf(162) >= 3 && fociOf(354) > fociOf(349) && fociOf(163) > fociOf(349)));
        float[] pitchWas = {1};
        for (int id : LOST_ORDER) {
            LostForestWalk.View view = LostForestWalk.views(id).get(0);
            commands(1, forestTp(id, view.tx(), view.ty(), 1, view.yaw(), 8));
            // (From over her head, looking on.)
            step(30, () -> {
                Vec3 eye = mc.player.position().add(0, 4.5, 0);
                cameraAt(eye, eye.add(Vec3.directionFromRotation(12, view.yaw())));
            });
            step(10, () -> screenshot("omoritest_lost_glitch_" + id + "_0.png"));
            step(8, () -> {
                screenshot("omoritest_lost_glitch_" + id + "_1.png");
                cameraAt(null, null);
            });
            // (One of its ways out, from a little way off.)
            LostForestWalk.View at = LostForestWalk.views(id).get(1);
            commands(1, forestTp(id, at.tx(), at.ty(), 1, at.yaw(), 8));
            step(20, () -> {
                Vec3 eye = mc.player.position().add(0, 3.5, 0);
                cameraAt(eye, eye.add(Vec3.directionFromRotation(10, at.yaw())));
            });
            step(10, () -> {
                screenshot("omoritest_lost_glitch_" + id + "_way.png");
                cameraAt(null, null);
            });
            until(40, "on " + id + " all that stands glitches by how far in it is (" + HsWorld.lostDepth(id) + "), lower music", () -> {
                float weight = com.omori.omorimod.client.GlitchFoci.lostWeight(id), base = com.omori.omorimod.client.GlitchFoci.basePitchForTests();
                boolean ok = weight > 0 && Math.abs(weight - 0.7F * HsWorld.lostDepth(id)) < 0.01F && base < pitchWas[0] + 0.03F;
                if (ok) {
                    LOGGER.info("[OMORITEST] ...map {}: weight {}, music's pitch {}", id, weight, base);
                    pitchWas[0] = base;
                }
                return ok;
            });
        }
        // At its end no music, as in OMORI: static only.
        int[] before = new int[3];
        step(1, () -> {
            before[0] = com.omori.omorimod.client.GlitchFoci.staticsForTests();
            before[1] = com.omori.omorimod.client.GlitchFoci.errorBurstsForTests();
            before[2] = com.omori.omorimod.client.GlitchFoci.glitchesForTests();
        });
        until(900, "...static breaking through, errors on the screen a moment", () -> com.omori.omorimod.client.GlitchFoci.staticsForTests() > before[0]
                && com.omori.omorimod.client.GlitchFoci.errorBurstsForTests() > before[1]);
        // Out of it: the music as it was.
        commands(1, forestTp(160, 25.5F, 15.5F, 1, 90, 10));
        until(60, "...back in PYREFLY FOREST: the music's pitch itself again", () -> com.omori.omorimod.client.GlitchFoci.basePitchForTests() == 1);
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("forest_somethings");
        // PYREFLY FOREST's common SOMETHINGS: scattered along it, each from when one comes near, until it is beaten (never two
        // of one), three times what a POTTED PLANT gives; beaten, not again until the forest comes anew.
        java.util.function.BiFunction<ServerPlayer, com.omori.omorimod.something.ForestSomethings.Spot, com.omori.omorimod.something.SomethingMob> forestSomething = (player, spot) ->
                player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(100),
                        m -> m.isAlive() && spot.equals(com.omori.omorimod.something.ForestSomethings.of(m))).stream().findFirst().orElse(null);
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "vastforest unlock all", "clear @s", "fear @s spiders overcome",
                "effect give @s minecraft:resistance 900 4 true", "clams @s set 0", "omoriexp @s level 14", "mari reset");
        serverCheck(1, "(none of them yet, none beaten)", player -> {
            com.omori.omorimod.something.ForestSomethings.resetForTests(player.server);
            return true;
        });
        step(1, () -> check("the common ones, a dozen, each of the six twice, on OMORI's walked ground on PYREFLY FOREST's maps",
                com.omori.omorimod.something.ForestSomethings.SPOTS.size() == 12
                        && com.omori.omorimod.something.ForestSomethings.SPOTS.stream().allMatch(s -> s.kind().common() && s.map() >= 153 && s.map() <= 160
                        && !Headspace.map(s.map()).solid(s.tx(), s.ty()))
                        && com.omori.omorimod.something.ForestSomethings.SPOTS.stream().collect(java.util.stream.Collectors.groupingBy(s -> s.kind(), java.util.stream.Collectors.counting()))
                        .values().stream().allMatch(n -> n == 2)));
        int[] beforeFoe = new int[3];
        for (com.omori.omorimod.something.ForestSomethings.Spot spot : com.omori.omorimod.something.ForestSomethings.SPOTS) {
            commands(1, forestTp(spot.map(), spot.tx() + 3.5F, spot.ty() + 0.5F, 1 + 2 * Headspace.map(spot.map()).level(spot.tx() + 3, spot.ty()) + 1, 90, 15));
            serverUntil(80, spot.id() + " there, where it stands, of its level, staying", player -> {
                var m = forestSomething.apply(player, spot);
                if (m == null) return false;
                LOGGER.info("[OMORITEST] ...{} at {} ({} off its tile), level {}, persistent {}", spot.id(), m.position(),
                        String.format("%.1f", m.position().distanceTo(com.omori.omorimod.something.ForestSomethings.spot(spot))), m.omoriLevel(), m.isPersistenceRequired());
                return m.kind() == spot.kind() && m.omoriLevel() == spot.level() && m.isPersistenceRequired() && m.position().distanceTo(com.omori.omorimod.something.ForestSomethings.spot(spot)) < 16;
            });
            if (spot.id().equals("salli_153") || spot.id().equals("cindi_156") || spot.id().equals("merci_160")) {
                step(25, () -> screenshot("omoritest_forest_something_" + spot.id() + ".png"));
            }
            if (spot.id().equals("salli_153")) {
                serverCheck(1, "...never two of one: another of it doesn't come into the world", player -> {
                    var copy = com.omori.omorimod.something.SomethingEntities.type(spot.kind()).create(player.serverLevel());
                    copy.getPersistentData().putString("omori:forest_something", spot.id());
                    copy.moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
                    return !player.serverLevel().addFreshEntity(copy);
                });
            }
            serverCheck(1, "(OMORI beats it)", player -> {
                var m = forestSomething.apply(player, spot);
                if (m == null) return false;
                beforeFoe[0] = ClamsUtil.get(player);
                beforeFoe[1] = OmoriExp.getTotal(player);
                beforeFoe[2] = ClamsUtil.worth(m);
                m.setHealth(1);
                m.invulnerableTime = 0;
                // (SALLI's DODGE aside.)
                for (int i = 0; i < 3 && m.isAlive(); i++) {
                    m.hurt(player.damageSources().playerAttack(player), 1000);
                    m.invulnerableTime = 0;
                }
                return !m.isAlive();
            });
            serverCheck(2, "...three times a POTTED PLANT's CLAMS and EXP", player -> {
                var charm = com.omori.omorimod.charm.CharmUtil.worn(player);
                int[] gives = com.omori.omorimod.glitch.GlitchKind.POTTED_PLANT.gives(com.omori.omorimod.emotion.Emotion.NEUTRAL, 15);
                int clams = (beforeFoe[2] + gives[1]) * (charm != null && charm.has(com.omori.omorimod.charm.CharmEffect.CLAMS_X2) ? 2 : 1);
                int exp = (int) Math.round(gives[0] * (charm == null ? 1 : charm.expMultiplier()));
                int gotClams = ClamsUtil.get(player) - beforeFoe[0], gotExp = OmoriExp.getTotal(player) - beforeFoe[1];
                LOGGER.info("[OMORITEST] ...{}: {} CLAMS (3 x {}), {} EXP (3 x {})", spot.id(), gotClams, clams, gotExp, exp);
                return gotClams == 3 * clams && gotExp == 3 * exp;
            });
            serverCheck(30, "...beaten: not again", player -> forestSomething.apply(player, spot) == null
                    && com.omori.omorimod.something.ForestSomethings.beaten(player.server, spot));
        }
        // PYREFLY FOREST anew (locked, then unlocked again): back.
        commands(1, "vastforest lock pyrefly");
        commands(5, "vastforest unlock pyrefly");
        var firstSpot = com.omori.omorimod.something.ForestSomethings.SPOTS.get(0);
        commands(10, forestTp(firstSpot.map(), firstSpot.tx() + 3.5F, firstSpot.ty() + 0.5F, 2, 90, 15));
        serverUntil(80, "PYREFLY FOREST anew: back", player -> forestSomething.apply(player, firstSpot) != null);
        serverCheck(1, "(gone again)", player -> {
            com.omori.omorimod.something.ForestSomethings.resetForTests(player.server);
            return true;
        });

        section("mari_stays");
        // "Mari?" doesn't fade while OMORI fights only LOST SPROUT MOLES or the common SOMETHINGS in the Vast Forest: she stays and
        // follows. Against anything else she does as ever; against those out of the Vast Forest too.
        java.util.function.Function<ServerPlayer, com.omori.omorimod.headspace.MariEntity> theMari = player -> com.omori.omorimod.headspace.MariStory.find(player.server);
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "vastforest unlock all", "effect clear @s", "fear @s spiders overcome", "emotion @s neutral");
        commands(1, forestTp(95, 15.5F, 25.5F, 3, 0, 0));
        serverCheck(20, "(\"Mari?\" following OMORI)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        java.util.function.BiConsumer<ServerPlayer, net.minecraft.world.entity.LivingEntity> hitIt = (player, foe) -> {
            foe.invulnerableTime = 0;
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(foe), 0.5F);
        };
        // (Each kind let loose next to OMORI, frozen: hitting it, then being hit.)
        Object[][] fights = {
                {"a LOST SPROUT MOLE", net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "glitch_sprout_mole"), false},
                {"a common SOMETHING (CINDI)", net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "something_cindi"), false},
                {"a BUG BUNNY", net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "glitch_bug_bunny"), true},
        };
        for (Object[] fight : fights) {
            String name = (String) fight[0];
            net.minecraft.resources.ResourceLocation type = (net.minecraft.resources.ResourceLocation) fight[1];
            boolean fades = (Boolean) fight[2];
            net.minecraft.world.entity.LivingEntity[] foe = new net.minecraft.world.entity.LivingEntity[1];
            serverCheck(1, "(" + name + " there)", player -> {
                var made = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(type).create(player.serverLevel());
                foe[0] = (net.minecraft.world.entity.LivingEntity) made;
                made.moveTo(player.getX() + 3, player.getY(), player.getZ(), 0, 0);
                if (made instanceof net.minecraft.world.entity.Mob mob) mob.setNoAi(true);
                player.serverLevel().addFreshEntity(made);
                return true;
            });
            serverCheck(1, "(hit by it)", player -> {
                hitIt.accept(player, foe[0]);
                return com.omori.omorimod.battle.OmoriBattle.get(player).inCombat();
            });
            serverCheck(20, name + ", in the Vast Forest: \"Mari?\" " + (fades ? "fades" : "stays"), player -> theMari.apply(player).vanished() == fades);
            step(1, () -> screenshot("omoritest_mari_stays_" + name.replaceAll("[^a-zA-Z]", "") + ".png"));
            serverCheck(1, "(it gone, the fight over)", player -> {
                foe[0].discard();
                com.omori.omorimod.battle.OmoriBattle.endCombatForTests(player);
                return true;
            });
            serverCheck(20, "...over: there", player -> !theMari.apply(player).vanished());
        }
        // A mole first, then something else: she goes then.
        net.minecraft.world.entity.LivingEntity[] pair = new net.minecraft.world.entity.LivingEntity[2];
        serverCheck(1, "(a mole, then a BUG BUNNY too)", player -> {
            pair[0] = (net.minecraft.world.entity.LivingEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                    .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "glitch_sprout_mole")).create(player.serverLevel());
            pair[1] = (net.minecraft.world.entity.LivingEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                    .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "glitch_bug_bunny")).create(player.serverLevel());
            for (var foe : pair) {
                foe.moveTo(player.getX() + 3, player.getY(), player.getZ(), 0, 0);
                ((net.minecraft.world.entity.Mob) foe).setNoAi(true);
                player.serverLevel().addFreshEntity(foe);
            }
            hitIt.accept(player, pair[0]);
            return true;
        });
        serverCheck(10, "...with the mole only, she stays", player -> !theMari.apply(player).vanished());
        serverCheck(1, "(hit by the BUG BUNNY)", player -> {
            hitIt.accept(player, pair[1]);
            return true;
        });
        serverCheck(10, "...something else too: she fades", player -> theMari.apply(player).vanished());
        serverCheck(1, "(gone)", player -> {
            pair[0].discard();
            pair[1].discard();
            com.omori.omorimod.battle.OmoriBattle.endCombatForTests(player);
            return true;
        });
        serverCheck(20, "...over: there", player -> !theMari.apply(player).vanished());
        // (Hopping from map to map: still only one of her, for the server and on the screen.)
        for (int id : LOST_ORDER) {
            LostForestWalk.View view = LostForestWalk.views(id).get(0);
            commands(40, forestTp(id, view.tx(), view.ty(), 1, view.yaw(), 8));
            step(1, () -> {
                long seen = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(300)).size();
                check("on " + id + " one \"Mari?\" at most on the screen (" + seen + ")", seen <= 1);
            });
            serverCheck(1, "...and one for the server", player -> {
                int all = 0;
                for (net.minecraft.server.level.ServerLevel level : player.server.getAllLevels()) {
                    all += level.getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(), e -> true).size();
                }
                LOGGER.info("[OMORITEST] ...{} of her", all);
                return all <= 1;
            });
        }
        commands(1, "effect clear @s", "mari reset");

        section("mari_copies");
        // The "Mari?" of the world as it was saved (following, back 5 s after one comes in), hopped about from map to map as a
        // tour of them: how many of her there are, on the screen and for the server.
        commands(1, "gamemode creative", "time set noon", "weather clear", "vastforest unlock all", "fear @s spiders overcome");
        step(1, () -> mc.options.hideGui = true);
        commands(120, forestTp(161, 1.5F, 14.5F, 1, 180, 8));
        for (int id : LOST_ORDER) {
            for (LostForestWalk.View view : LostForestWalk.views(id)) {
                commands(1, forestTp(id, view.tx(), view.ty(), 1, view.yaw(), 8));
                step(25, () -> {
                    List<com.omori.omorimod.headspace.MariEntity> seen = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(500));
                    StringBuilder sb = new StringBuilder();
                    for (var m : seen) sb.append(' ').append(m.getId()).append('@').append(m.blockPosition().toShortString()).append(m.vanished() ? " vanished" : "");
                    LOGGER.info("[OMORITEST] ...{} {}: {} on the screen:{}", id, view.name(), seen.size(), sb);
                    if (seen.size() > 1) failures++;
                    if (seen.size() > 1) screenshot("omoritest_mari_copies_" + id + "_" + view.name() + ".png");
                });
                serverCheck(1, "...at most one for the server", player -> {
                    StringBuilder sb = new StringBuilder();
                    int all = 0;
                    for (net.minecraft.server.level.ServerLevel level : player.server.getAllLevels()) {
                        for (var m : level.getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(), e -> true)) {
                            all++;
                            sb.append(' ').append(m.getId()).append('@').append(m.blockPosition().toShortString());
                        }
                    }
                    LOGGER.info("[OMORITEST] ...{} for the server:{}", all, sb);
                    return all <= 1;
                });
            }
            // (Seen from over the map for a moment, as the tour does.)
            var map = Headspace.map(id);
            HsWorld.Placement at = HsWorld.placement(id);
            Vec3 middle = new Vec3(at.blockX(0) + map.width, 1, at.blockZ(0) + map.height);
            step(1, () -> cameraAt(middle.add(0, Math.max(map.width, map.height) * 1.4, map.height * 0.9), middle));
            step(25, () -> screenshot("omoritest_mari_copies_above_" + id + ".png"));
            step(1, () -> cameraAt(null, null));
        }
        step(1, () -> mc.options.hideGui = false);
    }

    /** Where a map's tile (fractional) is walked: its ground, as high as its level. */
    static Vec3 tileSpot(int map, float tx, float ty) {
        HsWorld.Placement at = HsWorld.placement(map);
        return new Vec3(at.blockX(0) + 2 * tx, at.y() + 1 + 2 * Headspace.map(map).level((int) tx, (int) ty), at.blockZ(0) + 2 * ty);
    }

    /** /tp into the Vast Forest at that place. */
    static String vastTp(Vec3 at, float yaw, float pitch) {
        return String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f %.1f %.1f", at.x, at.y, at.z, yaw, pitch);
    }

    /** Whether the HUD's message box (OmoriMessages) shows that line now. */
    static boolean messageIs(String key) {
        Component text = com.omori.omorimod.client.OmoriMessageBox.currentText();
        return text != null && text.getContents() instanceof TranslatableContents t && t.getKey().equals(key);
    }
}
