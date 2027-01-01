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
import com.omori.omorimod.client.SceneScreen;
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
import static com.omori.omoritest.LostForestTests.*;
import static com.omori.omoritest.PyreflyMariTests.*;
import static com.omori.omoritest.MariGuideTests.*;
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): the Vast
 * Forest's ground and story, "Mari?", plot armor and OMORI's defeats, its names and menus, RED SPACE, BLACK SPACE's
 * room and first sequences.
 */
final class ForestMariDefeatTests {

    private ForestMariDefeatTests() {
    }

    static void sectionsTwo(Minecraft mc, int startingGuiScale) {
        section("level_wand");
        // The LEVEL WAND (creative): the tile looked at raised a level (its blocks laid out again, the map drawn again),
        // kept in the edits' file; lowered back, as it was: nothing kept. A 3 x 3 brush; RESTORE; /leveledits clear.
        commands(1, "class @s omori", "gamemode creative", "vastforest unlock all", "leveledits clear", "clear @s", "give @s omori:level_wand");
        // (OMORI's knife keeps the first slot: the wand in the second, picked as a player does, its key.)
        step(5, () -> {
            for (int i = 0; i < 9; i++) {
                if (mc.player.getInventory().getItem(i).getItem() instanceof com.omori.omorimod.item.LevelWandItem) {
                    net.minecraft.client.KeyMapping.click(mc.options.keyHotbarSlots[i].getKey());
                }
            }
        });
        java.util.function.IntSupplier wandLevel = () -> Headspace.map(99).level(73, 15);
        serverCheck(5, "(OMORI in PINWHEEL FOREST, looking at a tile)", player -> {
            HsWorld.Placement at = HsWorld.placement(99);
            player.teleportTo(player.server.getLevel(Headspace.levelOf(99)), at.blockX(73) + 1, at.y() + 1, at.blockZ(16) + 1.2, 180, 40);
            return player.getMainHandItem().getItem() instanceof com.omori.omorimod.item.LevelWandItem;
        });
        step(1, () -> mc.setScreen(null));
        until(60, "...the wand points at that tile (map 99: 73, 15)", () -> {
            var t = com.omori.omorimod.item.LevelWandItem.target(mc.player);
            return t != null && t.map() == 99 && t.tx() == 73 && t.ty() == 15;
        });
        step(5, () -> screenshot("omoritest_level_wand_aim.png"));
        step(1, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "right click: raised a level (its floor two blocks up), kept in the file", player -> {
            HsWorld.Placement at = HsWorld.placement(99);
            BlockPos floor = new BlockPos(at.blockX(73), at.y() + 2, at.blockZ(15));
            boolean kept = com.omori.omorimod.headspace.LevelEdits.tiles(99).stream().anyMatch(t -> t[0] == 73 && t[1] == 15);
            String file = "";
            try { file = java.nio.file.Files.readString(com.omori.omorimod.headspace.LevelEdits.file()); } catch (Exception ignored) { }
            LOGGER.info("[OMORITEST] ...height {}, floor there {}, kept {}, file has it {}", wandLevel.getAsInt(), player.serverLevel().getBlockState(floor), kept,
                    file.contains("\"73,15\""));
            return wandLevel.getAsInt() == 1 && player.serverLevel().getBlockState(floor).is(com.omori.omorimod.headspace.HeadspaceBlocks.FLOOR.get())
                    && kept && file.contains("\"73,15\"");
        });
        step(20, () -> screenshot("omoritest_level_wand_raised.png"));
        // LOWER (its mode turned as sneak + scroll does): back as it was, nothing kept.
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(1, 1)));
        serverUntil(20, "...its mode now LOWER", player -> com.omori.omorimod.item.LevelWandItem.settings(player.getMainHandItem()).mode()
                == com.omori.omorimod.item.LevelWandItem.Mode.LOWER);
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "LOWER: as it was again, nothing kept", player -> wandLevel.getAsInt() == 0
                && com.omori.omorimod.headspace.LevelEdits.tiles(99).isEmpty());
        // A 3 x 3 brush, RAISE: nine tiles; RESTORE: all of them back.
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(0, 3)));
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "a 3 x 3 brush: nine tiles raised", player -> com.omori.omorimod.headspace.LevelEdits.tiles(99).size() == 9
                && Headspace.map(99).level(72, 14) == Headspace.map(99).level(73, 15) && wandLevel.getAsInt() == 1);
        step(20, () -> screenshot("omoritest_level_wand_brush.png"));
        // (A 5 x 5 one: OMORI stood on one of them, now raised, and looks at where it is.)
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(5, 5)));
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "RESTORE: all of them back", player -> com.omori.omorimod.headspace.LevelEdits.tiles(99).isEmpty() && wandLevel.getAsInt() == 0);
        // /leveledits clear: whatever is left undone.
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(0, 1)));
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "(one raised again)", player -> wandLevel.getAsInt() == 1);
        commands(1, "leveledits clear");
        serverUntil(20, "/leveledits clear: back as the map has it", player -> wandLevel.getAsInt() == 0
                && com.omori.omorimod.headspace.LevelEdits.counts().isEmpty());
        // Written into the maps meanwhile (tools/headspace/BakeLevels: the file emptied from outside): read again, the
        // changes not written back; one after it, from the tile as it is.
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "(raised again, kept)", player -> wandLevel.getAsInt() == 1 && !com.omori.omorimod.headspace.LevelEdits.tiles(99).isEmpty());
        serverCheck(1, "the file emptied from outside: read again (nothing kept), the tile as it is", player -> {
            emptyLevelEdits();
            return com.omori.omorimod.headspace.LevelEdits.counts().isEmpty() && wandLevel.getAsInt() == 1;
        });
        step(10, () -> PacketDistributor.sendToServer(new com.omori.omorimod.network.LevelWandPayload(1, 1)));
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(40, "...lowered after it: kept as from height 1 (the old change not written back)", player -> {
            String file = "";
            try { file = java.nio.file.Files.readString(com.omori.omorimod.headspace.LevelEdits.file()); } catch (Exception ignored) { }
            return wandLevel.getAsInt() == 0 && file.replaceAll("\\s", "").contains("\"73,15\":{\"level\":0,\"kind\":\".\",\"wasLevel\":1,");
        });
        serverCheck(1, "(emptied again: the map as its file has it)", player -> {
            emptyLevelEdits();
            return com.omori.omorimod.headspace.LevelEdits.counts().isEmpty() && wandLevel.getAsInt() == 0;
        });
        commands(1, "gamemode survival", "clear @s");

        section("headspace_water");
        // The Vast Forest's water moving as in OMORI (client/HeadspaceWater): the ground see-through where its water is as
        // drawn, one tile's picture under it changed every fifth of a second (38, 39, 70, 39); its banks as they are.
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all",
                forestTp(97, 12, 21, HsWorld.placement(97).y() + 10, 180, 45));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> {
            com.omori.omorimod.headspace.HsMap river = Headspace.map(97);
            var ground = mc.getTextureManager().getTexture(com.omori.omorimod.client.HeadspaceGrounds.of(river));
            com.mojang.blaze3d.platform.NativeImage pixels = ground instanceof net.minecraft.client.renderer.texture.DynamicTexture d ? d.getPixels() : null;
            int[] seeThrough = new int[2];
            for (int i = 0; pixels != null && i < 1024; i++) {
                // (Tile 10, 7: the river's middle; 12, 11: the island's.)
                if ((pixels.getPixelRGBA(10 * 32 + i % 32, 7 * 32 + i / 32) >>> 24) == 0) seeThrough[0]++;
                if ((pixels.getPixelRGBA(12 * 32 + i % 32, 11 * 32 + i / 32) >>> 24) == 0) seeThrough[1]++;
            }
            LOGGER.info("[OMORITEST] map 97's ground: see-through pixels in the river's tile {}, in the island's {}", seeThrough[0], seeThrough[1]);
            check("map 97: its river's water see-through (moving under it), its island as it is", pixels != null
                    && com.omori.omorimod.client.HeadspaceGrounds.water(river, 10, 7) && !com.omori.omorimod.client.HeadspaceGrounds.water(river, 12, 11)
                    && seeThrough[0] >= 512 && seeThrough[1] == 0);
        });
        java.util.Set<Integer> waterFrames = new java.util.HashSet<>();
        for (int i = 0; i < 12; i++) {
            step(2, () -> waterFrames.add(com.omori.omorimod.client.HeadspaceWater.shownForTests()));
        }
        step(1, () -> check("...its picture changing as it goes: all three of them in a second", waterFrames.containsAll(List.of(0, 1, 2))));
        // (One after another: the water's picture in each as shown then.)
        for (int i = 0; i < 6; i++) {
            int shot = i;
            step(3, () -> {
                LOGGER.info("[OMORITEST] water shot {}: picture {}", shot, com.omori.omorimod.client.HeadspaceWater.shownForTests());
                screenshot("omoritest_water_97_" + shot + ".png");
            });
        }
        // (Low, from its bank: far off too, the water under the ground and the ground over it don't fight.)
        commands(1, forestTp(97, 12, 3.5F, HsWorld.placement(97).y() + 1, 0, 8));
        step(40, () -> screenshot("omoritest_water_97_low.png"));
        commands(1, forestTp(101, 75, 16, HsWorld.placement(101).y() + 8, 180, 30));
        step(60, () -> screenshot("omoritest_water_101.png"));
        // The beach (NORTH COAST, map 90): its sea and its waves on the shore moving as in OMORI (its own moving tiles,
        // tools/headspace/Moving.java); its bucket and spade and the pier's posts standing up, not drawn on the ground.
        commands(1, forestTp(90, 10, 24, HsWorld.placement(90).y() + 6, 180, 20));
        int[] shoreTile = {-1};
        step(60, () -> {
            com.omori.omorimod.headspace.HsMap beach = Headspace.map(90);
            int shore = 0;
            for (int tx = 0; tx < beach.width; tx++) {
                if (com.omori.omorimod.client.HeadspaceGrounds.moving(beach, tx, 12) >= 0) {
                    shore++;
                    if (shoreTile[0] < 0 || tx == 14) shoreTile[0] = tx;
                }
            }
            long standing = beach.things.stream().filter(t -> t.style() == 1 && t.top() >= 384 && t.top() <= 500
                    && (t.left() == 131 || t.left() == 267 || t.left() == 332)).count();
            LOGGER.info("[OMORITEST] map 90: the sea's tile 10, 3 under {}, {} of row 12's tiles moving; standing bucket and posts {}",
                    com.omori.omorimod.client.HeadspaceGrounds.moving(beach, 10, 3), shore, standing);
            check("map 90: its sea and its shore moving under its ground; its bucket and the pier's posts standing",
                    com.omori.omorimod.client.HeadspaceGrounds.moving(beach, 10, 3) >= 0 && shore >= 10 && standing == 3);
        });
        java.util.Set<String> waves = new java.util.HashSet<>();
        for (int i = 0; i < 15; i++) {
            step(2, () -> waves.add(java.util.Arrays.toString(com.omori.omorimod.client.HeadspaceWater.showingForTests(90,
                    com.omori.omorimod.client.HeadspaceGrounds.moving(Headspace.map(90), shoreTile[0], 12)))));
        }
        step(1, () -> check("...its waves moving: several pictures of them in a second and a half", waves.size() >= 3 && !waves.contains("null")));
        for (int i = 0; i < 3; i++) {
            int shot = i;
            step(7, () -> screenshot("omoritest_beach_north_" + shot + ".png"));
        }
        commands(1, forestTp(90, 9.75F, 7.5F, HsWorld.placement(90).y() + 3, 0, 15));
        step(40, () -> screenshot("omoritest_beach_from_pier.png"));
        commands(1, forestTp(90, 2, 14, HsWorld.placement(90).y() + 2.5F, -90, 12));
        step(40, () -> screenshot("omoritest_beach_shore_low.png"));
        commands(1, forestTp(90, 16, 17, HsWorld.placement(90).y() + 5, 135, 30));
        step(40, () -> screenshot("omoritest_beach_shore_above.png"));
        commands(1, forestTp(90, 6.5F, 17.5F, HsWorld.placement(90).y() + 2.5F, 135, 30));
        step(40, () -> screenshot("omoritest_beach_sand_things.png"));
        commands(1, forestTp(90, 8, 28, HsWorld.placement(90).y() + 3, 180, 30));
        step(40, () -> screenshot("omoritest_beach_flowers.png"));
        // PYREFLY FOREST's pond under its fall (map 153), moving.
        commands(1, forestTp(153, 12, 19, HsWorld.placement(153).y() + 7, 180, 35));
        step(60, () -> screenshot("omoritest_pyrefly_pond_0.png"));
        step(5, () -> screenshot("omoritest_pyrefly_pond_1.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("crops_edge");
        // The CROPS' east edge (map 95, where the WINDMILLS' raised ground meets it): its trees all stand. Only a tree
        // under another map's ground, where two are laid over each other, is buried (still some by the stump, map 89,
        // and by the TRAIN STATION, 105, laid over the lake's).
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon");
        step(1, () -> {
            com.omori.omorimod.headspace.HsMap crops = Headspace.map(95);
            int edge = 0, edgeBuried = 0;
            for (int i = 0; i < crops.things.size(); i++) {
                var t = crops.things.get(i);
                int tx = Math.floorDiv(t.left() + t.w() / 2, 32), ty = Math.floorDiv(t.planeZ(), 32);
                if (t.style() != 0 || tx < 48 || ty < 8 || ty > 21) continue;
                edge++;
                if (Headspace.buried(95, i)) edgeBuried++;
            }
            int[] under = new int[2];
            for (int k = 0; k < 2; k++) {
                int id = k == 0 ? 89 : 105;
                for (int i = 0; i < Headspace.map(id).things.size(); i++) if (Headspace.buried(id, i)) under[k]++;
            }
            LOGGER.info("[OMORITEST] the CROPS' east edge: {} trees, {} buried; buried under another map: {} on 89, {} on 105", edge, edgeBuried, under[0], under[1]);
            check("the CROPS' east edge by the WINDMILLS: its trees all there", edge >= 12 && edgeBuried == 0);
            check("...the trees under another map's ground still buried (by the stump, the TRAIN STATION)", under[0] > 0 && under[1] > 0);
        });
        step(1, () -> mc.options.hideGui = true);
        commands(100, forestTp(95, 40, 34, HsWorld.placement(95).y() + 25, 180, 50));
        step(1, () -> screenshot("omoritest_crops_edge.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("pinwheels");
        // The pinwheels turning as in OMORI (DW_VastForestPINWHEEL's three drawings, a fifth of a second each, all of
        // them together); their grass foot only where they stand on grass: in the water, their pole going on down into it.
        com.omori.omorimod.headspace.HsMap lake = Headspace.map(103);
        com.omori.omorimod.headspace.HsMap.Thing wetPin = pinwheelNear(lake, 43, 20);
        float wetX = (wetPin.left() + 42) / 32F, wetY = (wetPin.top() + wetPin.h()) / 32F, lakeY = HsWorld.placement(103).y() + 1 + 2 * lake.level(43, 20);
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", forestTp(103, wetX, wetY + 4.5F, lakeY + 5, 180, 5));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> {
            int turning = 0, all = 0, wet = 0, wetFooted = 0, footed = 0;
            for (int id : new int[]{99, 100, 102, 103}) {
                com.omori.omorimod.headspace.HsMap m = Headspace.map(id);
                com.mojang.blaze3d.platform.NativeImage atlas;
                try (java.io.InputStream in = mc.getResourceManager().open(ResourceLocation.fromNamespaceAndPath("omori", "textures/headspace/" + id + "_things.png"))) {
                    atlas = com.mojang.blaze3d.platform.NativeImage.read(in);
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
                for (com.omori.omorimod.headspace.HsMap.Thing t : m.things) {
                    if (t.w() != 85) continue;
                    all++;
                    if (t.frameCount() == 3 && t.frameMs() == 200) turning++;
                    // Its grass foot: the forest's teal (36F5D9, 36D2D2) in its drawings' last rows.
                    boolean foot = false;
                    for (int k = 0; k < t.frameCount(); k++) {
                        com.omori.omorimod.headspace.HsMap.Thing d = t.frame(k);
                        for (int y = d.h() - 4; y < d.h(); y++) for (int x = 0; x < d.w(); x++) {
                            int c = atlas.getPixelRGBA(d.u() + x, d.v() + y);
                            foot |= c == 0xFFD9F536 || c == 0xFFD2D236;
                        }
                    }
                    if (foot) footed++;
                    if (com.omori.omorimod.client.HeadspaceGrounds.water(m, Math.floorDiv(t.left() + 42, 32), Math.floorDiv(t.top() + t.h() - 1, 32))) {
                        wet++;
                        if (foot) wetFooted++;
                    }
                }
                atlas.close();
            }
            LOGGER.info("[OMORITEST] pinwheels: {} in all, {} turning (3 drawings, 200 ms), {} with a grass foot; {} standing in water, {} of them with one",
                    all, turning, footed, wet, wetFooted);
            check("the pinwheels (maps 99, 100, 102, 103) turning: three drawings each, a fifth of a second", all == 33 && turning == all);
            check("...a grass foot on grass only: none in the water, the pole on down into it", wet >= 4 && wetFooted == 0 && footed > 0 && footed < all);
        });
        java.util.Set<Integer> turns = new java.util.HashSet<>();
        for (int i = 0; i < 12; i++) {
            step(2, () -> turns.add(wetPin.frameAt(net.minecraft.Util.getMillis())));
        }
        step(1, () -> check("...turning as the time goes: its three drawings in a second", turns.containsAll(List.of(0, 1, 2))));
        // (Each a little over a drawing after the last: each turned on.)
        for (int i = 0; i < 3; i++) {
            int shot = i;
            step(5, () -> {
                LOGGER.info("[OMORITEST] pinwheel shot {}: drawing {}", shot, wetPin.frameAt(net.minecraft.Util.getMillis()));
                screenshot("omoritest_pinwheel_turning_" + shot + ".png");
            });
        }
        commands(1, forestTp(103, wetX, wetY + 1.3F, lakeY + 1.6F, 180, 25));
        step(40, () -> screenshot("omoritest_pinwheel_in_water.png"));
        com.omori.omorimod.headspace.HsMap meadow = Headspace.map(99);
        com.omori.omorimod.headspace.HsMap.Thing dryPin = pinwheelNear(meadow, 31, 45);
        commands(1, forestTp(99, (dryPin.left() + 42) / 32F, (dryPin.top() + dryPin.h()) / 32F + 1.3F,
                HsWorld.placement(99).y() + 1 + 2 * meadow.level(31, 45) + 1.6F, 180, 25));
        step(60, () -> screenshot("omoritest_pinwheel_on_grass.png"));
        // (PINWHEEL FOREST's paths where a tree stood on their corner (tiles 50,14 and 48,45): the path going on under it,
        // as OMORI draws it; seen from above.)
        commands(1, forestTp(99, 50.5F, 16.5F, HsWorld.placement(99).y() + 1 + 2 * meadow.level(50, 14) + 7, 180, 55));
        step(40, () -> screenshot("omoritest_path_99_50_14.png"));
        commands(1, forestTp(99, 48.5F, 47.5F, HsWorld.placement(99).y() + 1 + 2 * meadow.level(48, 45) + 7, 180, 55));
        step(40, () -> screenshot("omoritest_path_99_48_45.png"));
        // (The playground's way north, between its cliffs: grass, not OMORI's stairs drawn on the ground.)
        commands(1, forestTp(Headspace.PLAYGROUND, 22F, 12.5F, HsWorld.placement(Headspace.PLAYGROUND).y() + 7, 180, 45));
        step(40, () -> screenshot("omoritest_playground_north.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("foggy_bridge");
        // The pier past the EAST FOREST BRIDGE (map 326, the bridges' segment), as in OMORI: through the door of smoke at the
        // bridge's way north (map 101, tile 73, 0), a teleport (a piece of its own, not laid beside the bridge); back
        // through its own at its foot (17, 39). OMORI's fog over both (client/ForestFog), not on the coasts.
        com.omori.omorimod.headspace.HsWorld.Placement bridgeAt = HsWorld.placement(101), pierAt = HsWorld.placement(326);
        commands(1, "class @s omori", "gamemode survival", "vastforest unlock all", "mari reset", "effect give @s minecraft:resistance 600 4 true",
                forestTp(101, 73.5F, 3.5F, bridgeAt.y() + 1, 180, 10));
        serverCheck(1, "the pier: a piece of its own, past the bridge only through its fog", player ->
                pierAt.piece() != bridgeAt.piece() && !HsWorld.seam(101, 326) && com.omori.omorimod.headspace.Headspace.known(326));
        until(80, "on the EAST FOREST BRIDGE: OMORI's fog", () -> com.omori.omorimod.client.ForestFog.amount() >= 1);
        step(1, () -> check("...the forest's pictures fogged by how far they are from the camera (their own shader)",
                com.omori.omorimod.client.HeadspaceShaders.loaded()));
        step(2, () -> {
            LOGGER.info("[OMORITEST] seen through the fog up to {} blocks", com.omori.omorimod.client.ForestFog.farSeen);
            check("...seen through it half as far as before (15 blocks, was 30)", Math.abs(com.omori.omorimod.client.ForestFog.farSeen - 15) < 0.01F);
        });
        step(10, () -> screenshot("omoritest_foggy_bridge_door.png"));
        serverCheck(1, "(OMORI into its way north)", player -> {
            player.teleportTo(player.serverLevel(), bridgeAt.blockX(73) + 1, bridgeAt.y() + 1, bridgeAt.blockZ(0) + 1, 180, 10);
            return true;
        });
        serverUntil(40, "through the door of smoke: on the pier, at its foot", player -> com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 326
                && Math.abs(player.getX() - (pierAt.blockX(17) + 1)) < 1 && Math.abs(player.getZ() - (pierAt.blockZ(39) + 1)) < 1);
        serverCheck(1, "(a step up it)", player -> {
            player.teleportTo(player.serverLevel(), pierAt.blockX(17) + 1, pierAt.y() + 1, pierAt.blockZ(37) + 1, 180, 10);
            return true;
        });
        until(60, "...its fog too", () -> com.omori.omorimod.client.ForestFog.amount() >= 1);
        step(20, () -> screenshot("omoritest_foggy_bridge_pier.png"));
        commands(1, "gamemode spectator", forestTp(326, 17.5F, 38.5F, pierAt.y() + 14, 180, 45));
        step(40, () -> screenshot("omoritest_foggy_bridge_above.png"));
        // (Low along its west walkway: the fog even over the ground, the walkways all seen from above.)
        commands(1, forestTp(326, 6.5F, 37.5F, pierAt.y() + 5, 160, 25));
        step(40, () -> screenshot("omoritest_foggy_bridge_walkway.png"));
        commands(1, "gamemode survival");
        serverCheck(5, "(back at its foot, then onto its way back)", player -> {
            player.teleportTo(player.serverLevel(), pierAt.blockX(17) + 1, pierAt.y() + 1, pierAt.blockZ(38) + 1, 0, 10);
            return true;
        });
        serverCheck(5, "(onto it)", player -> {
            player.teleportTo(player.serverLevel(), pierAt.blockX(17) + 1, pierAt.y() + 1, pierAt.blockZ(39) + 1, 0, 10);
            return true;
        });
        serverUntil(40, "through its door of smoke: back on the bridge, at its way north", player -> com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 101
                && Math.abs(player.getX() - (bridgeAt.blockX(73) + 1)) < 1 && Math.abs(player.getZ() - (bridgeAt.blockZ(0) + 1)) < 1);
        commands(1, forestTp(102, 15.5F, 11.5F, HsWorld.placement(102).y() + 1 + 2 * Headspace.map(102).level(15, 11), 90, 10));
        until(80, "on the EAST COAST: no fog", () -> com.omori.omorimod.client.ForestFog.amount() <= 0);
        commands(1, "effect clear @s");

        section("knife_mining");
        // OMORI digs with its knife, whatever is selected: the SHINY KNIFE as an iron pickaxe, axe and shovel (stone, logs,
        // dirt, iron and diamond ore drop; obsidian doesn't), the slashes of its attacks cutting into the block as it goes.
        // (Its other knives dig as more: knives.dig.)
        commands(1, "class @s omori", "omoriknife set shiny_knife", "gamemode survival", "effect clear @s", "clear @s", "mari reset", "kill @e[type=item,distance=..30]",
                "execute in minecraft:overworld run fill 998 -60 1001 1003 -57 1004 air", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0",
                "give @s minecraft:dirt 3");
        // (On the ground first: after the trip from another dimension OMORI is still falling, and digging in the air is 5 times slower.)
        step(20, () -> mc.player.getInventory().selected = 1);
        serverCheck(2, "a block selected, not the knife: still as fast as an iron tool (stone, logs, dirt), what needs iron drops, obsidian doesn't", player -> {
            BlockPos at = new BlockPos(1000, -59, 1002);
            float stone = player.getDigSpeed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), at);
            float log = player.getDigSpeed(net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState(), at);
            float dirt = player.getDigSpeed(net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), at);
            boolean diamond = player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState(), player.level(), at);
            boolean iron = player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.IRON_ORE.defaultBlockState(), player.level(), at);
            boolean obsidian = player.hasCorrectToolForDrops(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), player.level(), at);
            LOGGER.info("[OMORITEST] selected {}: dig speed stone {}, log {}, dirt {}; drops diamond ore {}, iron ore {}, obsidian {}",
                    player.getMainHandItem(), stone, log, dirt, diamond, iron, obsidian);
            return !player.getMainHandItem().is(com.omori.omorimod.item.ModItems.SHINY_KNIFE.get())
                    && stone >= 5.9F && log >= 5.9F && dirt >= 5.9F && diamond && iron && !obsidian;
        });
        int[] slashesBefore = {0};
        String[][] digs = {{"stone", "cobblestone"}, {"oak_log", "oak_log"}, {"dirt", "dirt"}, {"iron_ore", "raw_iron"}, {"diamond_ore", "diamond"}};
        for (String[] dig : digs) {
            commands(1, "kill @e[type=item,distance=..30]", "execute in minecraft:overworld run setblock 1000 -59 1002 minecraft:" + dig[0],
                    "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
            step(3, () -> {
                slashesBefore[0] = com.omori.omorimod.client.MiningSlashes.count;
                holdAttack(true);
            });
            // Held as a player holds it (the game digging tick by tick); a look while it goes.
            step(6, () -> {
                if (dig[0].equals("stone")) screenshot("omoritest_knife_mining_stone.png");
                if (dig[0].equals("oak_log")) screenshot("omoritest_knife_mining_log.png");
            });
            step(30, () -> holdAttack(false));
            serverCheck(5, "dug " + dig[0] + " with the knife: " + dig[1] + " dropped", player -> {
                var drops = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(4),
                        e -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath().equals(dig[1]));
                boolean picked = player.getInventory().countItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(dig[1]))) > (dig[1].equals("dirt") ? 3 : 0);
                LOGGER.info("[OMORITEST] {}: block now {}, drops {}, picked {}", dig[0], player.level().getBlockState(new BlockPos(1000, -59, 1002)), drops.size(), picked);
                return player.level().getBlockState(new BlockPos(1000, -59, 1002)).isAir() && (!drops.isEmpty() || picked);
            });
            step(1, () -> {
                int slashes = com.omori.omorimod.client.MiningSlashes.count - slashesBefore[0];
                LOGGER.info("[OMORITEST] slashes while digging {}: {}", dig[0], slashes);
                check("OMORI's slashes cutting into the " + dig[0], slashes >= 2);
            });
        }
        step(1, () -> mc.player.getInventory().selected = 0);
        commands(1, "clear @s", "kill @e[type=item,distance=..30]", "execute in minecraft:overworld run fill 998 -60 1001 1003 -57 1004 air");

        section("sign_rocks");
        // The signpost out of the playground pointed at where it is drawn (its post, its arms; not beside it); NORTH
        // COAST's boulders standing in the water as its other rocks do.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        com.omori.omorimod.headspace.HsMap signMap = Headspace.map(95);
        com.omori.omorimod.headspace.HsMap.Thing sign = signMap.things.stream().filter(com.omori.omorimod.headspace.HsMap.Thing::sign).findFirst().orElseThrow();
        double signX0 = HsWorld.placement(95).blockX(0) + sign.left() / 16.0, signPost = HsWorld.placement(95).blockX(0) + (sign.left() + 15.5) / 16.0;
        double signZ = HsWorld.placement(95).blockZ(0) + sign.planeZ() / 16.0, signY = HsWorld.placement(95).y() + 1;
        double[][] signAims = {{signPost, signY + 1.2, 1}, {signX0 + 0.45, signY + 2.1, 1}, {signX0 - 0.7, signY + 1.2, 0}};
        String[] signAimNames = {"its post", "its arm", "beside it"};
        // (Over it first, flying: the map laid out under OMORI before it stands on it.)
        commands(20, forestTp(95, (sign.left() + 16) / 32F, sign.planeZ() / 32F + 2, 4, 180, 10));
        commands(60, "gamemode survival");
        for (int i = 0; i < signAims.length; i++) {
            double[] aim = signAims[i];
            String name = signAimNames[i];
            serverCheck(1, "(in front of the signpost, looking at " + name + ")", player -> {
                double ex = signPost, ez = signZ + 3.2, ey = signY;
                double dx = aim[0] - ex, dy = aim[1] - (ey + player.getEyeHeight()), dz = signZ - ez;
                float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
                player.teleportTo(player.serverLevel(), ex, ey, ez, yaw, pitch);
                return true;
            });
            step(i == 0 ? 60 : 10, () -> {
                boolean onSign = mc.hitResult instanceof BlockHitResult b && b.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                        && mc.level.getBlockState(b.getBlockPos()).is(com.omori.omorimod.headspace.HeadspaceBlocks.SIGN.get());
                LOGGER.info("[OMORITEST] looking at {}: {}", name, mc.hitResult);
                check("the signpost pointed at: " + name + (aim[2] > 0 ? " (it)" : " (not it)"), onSign == (aim[2] > 0));
                screenshot("omoritest_sign_" + name.replace(' ', '_') + ".png");
            });
        }
        commands(1, "gamemode spectator", forestTp(90, 10, 20, 6, 180, 15));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> screenshot("omoritest_rocks_beach.png"));
        commands(1, forestTp(90, 7, 9, 4, 120, 10));
        step(40, () -> screenshot("omoritest_rocks_left.png"));
        commands(1, forestTp(90, 13, 9, 4, -120, 10));
        step(40, () -> screenshot("omoritest_rocks_right.png"));
        commands(1, forestTp(90, 10, 16, 22, 180, 50));
        step(40, () -> screenshot("omoritest_rocks_above.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("forest_segments");
        // The Vast Forest a piece at a time: all locked, only the stump and the playground; glitches where the rest
        // would begin; walking on there, walled; brought into a part that isn't there, back at the stump. The beach
        // unlocked, walked onto. The bridges come with the first of the two they join (the pinwheels, the train
        // station's): none of their own to ask for.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, "vastforest lock all");
        step(10, () -> {
            var edges = com.omori.omorimod.client.ForestGlitchTraces.edges();
            LOGGER.info("[OMORITEST] glitch edges, all locked: {}", edges.size());
            check("all locked: glitches where the rest of the forest would begin", edges.size() > 20
                    && !com.omori.omorimod.headspace.ForestSegments.clientOpen(90) && com.omori.omorimod.headspace.ForestSegments.clientOpen(92));
        });
        step(1, () -> mc.options.hideGui = true);
        String[][] segViews = {{"stump_north", "89", "10.5", "9", "4", "180", "8"}, {"stump_west", "89", "6", "14.5", "4", "90", "8"},
                {"stump_east", "89", "15", "15.5", "4", "-90", "8"}, {"playground_south", "92", "23", "37", "5", "0", "12"}};
        for (String[] v : segViews) {
            commands(1, forestTp(Integer.parseInt(v[1]), Float.parseFloat(v[2]), Float.parseFloat(v[3]), Float.parseFloat(v[4]),
                    Float.parseFloat(v[5]), Float.parseFloat(v[6])));
            step(50, () -> screenshot("omoritest_segments_" + v[0] + ".png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival", forestTp(89, 10.5F, 4.5F, 1.05F, 180, 0));
        step(5, () -> mc.options.keyUp.setDown(true));
        step(50, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "walking on to the beach, not there: walled at the stump's edge", player -> {
            int at = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            LOGGER.info("[OMORITEST] walked north: map {} tile y {}", at, Headspace.tileY(89, player.getZ()));
            return at == 89 && Headspace.tileY(89, player.getZ()) >= 0;
        });
        commands(1, forestTp(95, 20.5F, 20.5F, 1.05F, 0, 0));
        serverCheck(20, "brought into the crossroads, not there: back at the stump", player -> {
            int at = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            LOGGER.info("[OMORITEST] after /tp into map 95: map {}", at);
            return at == Headspace.STUMP;
        });
        commands(1, "vastforest unlock beach", forestTp(89, 10.5F, 4.5F, 1.05F, 180, 0));
        step(5, () -> mc.options.keyUp.setDown(true));
        step(60, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "the beach unlocked: walked onto", player -> {
            int at = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            LOGGER.info("[OMORITEST] walked north, the beach unlocked: map {}", at);
            return at == 90;
        });
        step(10, () -> screenshot("omoritest_segments_beach_open.png"));
        commands(1, "vastforest unlock crops", "gamemode spectator", forestTp(99, 78, 38.5F, 4, -90, 8));
        step(10, () -> check("the crossroads back, neither of the two the bridges join: no bridges",
                !com.omori.omorimod.headspace.ForestSegments.clientOpen(101) && !com.omori.omorimod.headspace.ForestSegments.clientOpen(326)));
        commands(1, "vastforest unlock windmills");
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> screenshot("omoritest_segments_bridges_open.png"));
        step(1, () -> check("the pinwheels back: the bridges with them (the client's)",
                com.omori.omorimod.headspace.ForestSegments.clientOpen(101) && com.omori.omorimod.headspace.ForestSegments.clientOpen(102)
                        && com.omori.omorimod.headspace.ForestSegments.clientOpen(104) && com.omori.omorimod.headspace.ForestSegments.clientOpen(326)
                        && !com.omori.omorimod.headspace.ForestSegments.clientOpen(103)));
        serverCheck(1, "the pinwheels back: the bridges with them (the server's), the train station's not", player ->
                com.omori.omorimod.headspace.ForestSegments.open(player.server, 101) && !com.omori.omorimod.headspace.ForestSegments.open(player.server, 103));
        commands(1, "vastforest lock all", "vastforest unlock train");
        serverCheck(10, "the train station's back alone: the bridges with it too", player ->
                com.omori.omorimod.headspace.ForestSegments.open(player.server, 102) && !com.omori.omorimod.headspace.ForestSegments.open(player.server, 99));
        commands(1, "vastforest unlock crops", "vastforest unlock beach", "vastforest unlock windmills");
        step(1, () -> {
            mc.options.hideGui = false;
            LOGGER.info("[OMORITEST] glitch edges, all but the stump's three and BASIL's: {}", com.omori.omorimod.client.ForestGlitchTraces.edges().size());
        });
        commands(1, "vastforest unlock all", "gamemode survival");
        step(40, () -> check("all unlocked: no glitches", com.omori.omorimod.client.ForestGlitchTraces.edges().isEmpty()));

        section("forest_story");
        // The Vast Forest's story: at first no RECYCLING MACHINE; "Mari?" there, the glitches spread round the parts
        // not there; met (her first words; NO glitches into YES); with her at the way into the crossroads, her worry;
        // back, the RECYCLING MACHINE glitches into being (the camera on it); used, what she makes of it, the LOST
        // DATA in the mirror; the mirror gives it; recycled (1), a BREAD, "underwhelming"; the way out comes (a dirt
        // tesseract); into it: a glitched loading screen, the Overworld's spawn, her words there. Falls don't hurt her;
        // the KEYS a pixel deep.
        commands(1, "class @s omori", "gamemode spectator", "effect clear @s", "clear @s", "recycle reset",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 23, 36, 1, 180, 10), "vastforest lock all", "vastforest story start", "mari reset",
                // (Nothing of the user's world to fight meanwhile.)
                "kill @e[type=!minecraft:player,distance=..160]", "effect give @s minecraft:resistance 900 4 true");
        step(40, () -> { });
        // (No world entrances of TV GIRL's set down: the way out straight to the spawn, not her choice of where: tv_executor.)
        serverCheck(1, "(no world entrance flags)", player -> {
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.RemoteExecutor.data(player).withFlags(List.of()));
            return com.omori.omorimod.tvgirl.RemoteExecutor.data(player).flags().isEmpty();
        });
        serverCheck(1, "from the start: no RECYCLING MACHINE, no way out", player -> {
            boolean machine = player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity;
            boolean portal = player.level().getBlockState(com.omori.omorimod.headspace.ForestStory.portalPos()).is(com.omori.omorimod.headspace.HeadspaceBlocks.PORTAL.get());
            LOGGER.info("[OMORITEST] story {}, machine {}, portal {}", com.omori.omorimod.headspace.ForestStory.stage(player.server), machine, portal);
            return com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.START && !machine && !portal;
        });
        step(1, () -> check("before \"Mari?\": no glitches spreading", !com.omori.omorimod.client.ForestStoryClient.mariAppeared()));
        commands(1, "gamemode survival", forestTp(92, 23, 37, 1, 0, 10), "mari summon");
        step(10, () -> {
            var edge = com.omori.omorimod.client.ForestGlitchTraces.edges().get(0);
            float near = com.omori.omorimod.client.ForestGlitchTraces.near((edge.x0() + edge.x1()) / 2 - edge.outX() * 0.8, (edge.z0() + edge.z1()) / 2 - edge.outZ() * 0.8);
            LOGGER.info("[OMORITEST] glitch beside an edge: {}", near);
            check("\"Mari?\" there: the glitches spread round the parts not there", com.omori.omorimod.client.ForestStoryClient.mariAppeared() && near > 0.5F);
        });
        step(1, () -> mc.options.hideGui = true);
        String[][] spreadViews = {{"playground", "92", "23", "39", "3", "0", "22"}, {"stump", "89", "10.5", "5", "3", "180", "18"}};
        for (String[] v : spreadViews) {
            commands(1, "gamemode spectator", forestTp(Integer.parseInt(v[1]), Float.parseFloat(v[2]), Float.parseFloat(v[3]), Float.parseFloat(v[4]),
                    Float.parseFloat(v[5]), Float.parseFloat(v[6])));
            step(50, () -> screenshot("omoritest_story_spread_" + v[0] + "_a.png"));
            step(7, () -> screenshot("omoritest_story_spread_" + v[0] + "_b.png"));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival", forestTp(92, 23, 37, 1, 0, 10));
        serverCheck(20, "(\"Mari?\" beside OMORI, talked to)", player -> {
            var mari = maris(player).get(0);
            mari.teleportTo(player.getX() + 1.5, player.getY(), player.getZ() + 1.5);
            mari.interact(player, InteractionHand.MAIN_HAND);
            return "meet".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player));
        });
        step(15, () -> check("her first words", sceneLineIs("headspace.omori.story.meet.0")));
        step(20, () -> screenshot("omoritest_story_meet_0.png"));
        for (int i = 1; i <= 3; i++) {
            int line = i;
            step(1, () -> {
                scene().confirm();
                scene().confirm();
            });
            step(15, () -> check("her line " + line, sceneLineIs("headspace.omori.story.meet." + line)));
        }
        step(1, () -> scene().confirm());
        step(5, () -> {
            LOGGER.info("[OMORITEST] asked: {}", scene().choices().stream().map(Component::getString).toList());
            check("\"Do you want to join me?\" YES / NO", scene().choices().size() == 2);
            screenshot("omoritest_story_meet_ask.png");
        });
        step(1, () -> scene().choose(1));
        step(4, () -> {
            check("NO: it glitches, the camera shaking (still asked)", com.omori.omorimod.client.CameraShake.shaking()
                    && sceneLineIs("headspace.omori.story.meet.3"));
            screenshot("omoritest_story_meet_no_0.png");
        });
        step(10, () -> screenshot("omoritest_story_meet_no_1.png"));
        step(14, () -> screenshot("omoritest_story_meet_no_2.png"));
        step(30, () -> check("...into YES: she goes on", sceneLineIs("headspace.omori.story.meet.4")));
        for (int i = 5; i <= 6; i++) {
            int line = i;
            step(1, () -> {
                scene().confirm();
                scene().confirm();
            });
            step(15, () -> check("her line " + line, sceneLineIs("headspace.omori.story.meet." + line)));
        }
        step(10, () -> screenshot("omoritest_story_meet_6.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        serverCheck(20, "met: she comes along", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.MET
                && player.getUUID().equals(maris(player).get(0).owner()) && com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null);
        // At the way into the crossroads, with her: her worry.
        commands(1, forestTp(92, 23, 41.7F, 1, 0, 10));
        serverCheck(2, "(she is with OMORI)", player -> {
            maris(player).get(0).teleportTo(player.getX() + 1, player.getY(), player.getZ() - 1.5);
            return true;
        });
        serverCheck(10, "with her by the glitches: her worry", player -> "warn".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        step(15, () -> check("\"W-what is this?\"", sceneLineIs("headspace.omori.story.warn.0")));
        step(10, () -> screenshot("omoritest_story_warn_0.png"));
        for (int i = 1; i <= 2; i++) {
            int line = i;
            step(1, () -> {
                scene().confirm();
                scene().confirm();
            });
            step(15, () -> check("her line " + line, sceneLineIs("headspace.omori.story.warn." + line)));
        }
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        serverCheck(20, "warned", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.WARNED);
        // Back past the user's mark (tile 23.6, 36.8) on the way to the playground's middle: the RECYCLING MACHINE glitches
        // into being (not before: just short of the mark, nothing).
        commands(1, forestTp(92, 23.6F, 37.4F, 1, 180, 10));
        serverCheck(10, "short of the mark: no RECYCLING MACHINE yet", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server)
                == com.omori.omorimod.headspace.ForestStory.Stage.WARNED
                && !(player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity));
        commands(1, forestTp(92, 23.5F, 35.5F, 1, 180, 10));
        serverCheck(2, "(she is with OMORI)", player -> {
            maris(player).get(0).teleportTo(player.getX() + 1, player.getY(), player.getZ() + 1);
            return true;
        });
        serverCheck(10, "past the mark: the RECYCLING MACHINE is there", player -> {
            boolean machine = player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity m
                    && m.appeared() >= 0;
            return machine && "machine".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player))
                    && com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.MACHINE;
        });
        step(10, () -> check("the camera turned to it", com.omori.omorimod.client.ForestStoryClient.focused() != null));
        step(10, () -> screenshot("omoritest_story_machine_0.png"));
        step(20, () -> screenshot("omoritest_story_machine_1.png"));
        step(25, () -> screenshot("omoritest_story_machine_2.png"));
        step(40, () -> screenshot("omoritest_story_machine_3.png"));
        step(30, () -> check("\"What is that?\"", sceneLineIs("headspace.omori.story.machine.0")));
        step(10, () -> screenshot("omoritest_story_machine_line.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        step(15, () -> check("her line 1", sceneLineIs("headspace.omori.story.machine.1")));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        step(20, () -> check("over: the camera free", scene() == null && com.omori.omorimod.client.ForestStoryClient.focused() == null));
        // /recycle remove: its coming undone (gone); back out past the mark and in again: it comes again.
        commands(1, "recycle remove");
        step(10, () -> { });
        serverCheck(1, "/recycle remove: gone, the story back before it", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server)
                == com.omori.omorimod.headspace.ForestStory.Stage.WARNED
                && !(player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity));
        commands(1, forestTp(92, 23.6F, 39, 1, 180, 10));
        commands(5, forestTp(92, 23.5F, 35.5F, 1, 180, 10));
        serverCheck(10, "out and back past the mark: it comes again", player -> "machine".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player))
                && player.level().getBlockEntity(com.omori.omorimod.recycle.RecycleMachine.pos()) instanceof com.omori.omorimod.recycle.RecycleMachineBlockEntity);
        step(1, () -> mc.setScreen(null));
        step(5, () -> { });
        serverCheck(1, "(its beat over)", player -> com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null);
        commands(1, forestTp(92, 24, 36, 1, 90, 10));
        // Used: what she makes of it; the LOST DATA in the mirror.
        serverCheck(1, "(the RECYCLING MACHINE used)", player -> {
            useAt(player, com.omori.omorimod.recycle.RecycleMachine.pos());
            return true;
        });
        step(10, () -> check("its list: 1 LOST DATA; what \"Mari?\" makes of it", mc.screen instanceof com.omori.omorimod.client.RecycleScreen s
                && s.entries().size() == 1 && s.entries().get(0).needed() == 1
                && s.message().getContents() instanceof TranslatableContents t && t.getKey().equals("headspace.omori.story.machine_hint")));
        step(40, () -> screenshot("omoritest_story_machine_hint.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "hinted", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.HINTED);
        commands(1, forestTp(92, 20.5F, 31.2F, 1, 180, 8));
        step(30, () -> {
            check("the LOST DATA in the mirror", com.omori.omorimod.client.ForestStoryClient.stage() == com.omori.omorimod.headspace.ForestStory.Stage.HINTED);
            screenshot("omoritest_story_mirror_lost_data.png");
        });
        serverCheck(1, "the mirror used: it gives it", player -> {
            Headspace.useMirror(player);
            return com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.GIVEN;
        });
        step(4, () -> {
            check("the mirror glitching", com.omori.omorimod.client.ForestStoryClient.mirrorGlitching());
            screenshot("omoritest_story_mirror_glitch.png");
        });
        serverCheck(20, "a LOST DATA out of the mirror: straight into OMORI's inventory (none on the ground)", player -> {
            boolean lying = !player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(10),
                    e -> e.getItem().is(com.omori.omorimod.item.ModItems.LOST_DATA.get())).isEmpty();
            return player.getInventory().countItem(com.omori.omorimod.item.ModItems.LOST_DATA.get()) == 1 && !lying;
        });
        until(20, "...\"Got LOST DATA!\"", () -> boxSays("message.omori.pocket.got"));
        step(5, () -> screenshot("omoritest_story_mirror_after.png"));
        serverCheck(1, "(she is with OMORI)", player -> {
            maris(player).get(0).teleportTo(player.getX() + 1, player.getY(), player.getZ() + 1);
            return true;
        });
        until(80, "\"OMORI, wait, that's the thing the machine asked for!\" (once \"Got LOST DATA!\" has gone)",
                () -> sceneLineIs("headspace.omori.story.mirror.0") && com.omori.omorimod.client.OmoriMessageBox.currentText() == null);
        step(10, () -> screenshot("omoritest_story_mirror_line.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        // Given to the RECYCLING MACHINE: a BREAD; 2 s later, "underwhelming"; then the way out comes.
        step(15, () -> { });
        serverCheck(1, "(OMORI with the LOST DATA in front of its chute, \"Mari?\" beside)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.serverLevel(), at.x, at.y, at.z, -90, 10);
            maris(player).get(0).teleportTo(at.x + 1, at.y, at.z + 1.5);
            return true;
        });
        serverCheck(20, "taken: it recycles", player -> com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, 0) == 1);
        serverCheck(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT + 10, "a BREAD out of its chute", player -> {
            Vec3 chute = com.omori.omorimod.recycle.RecycleMachine.hole();
            var breads = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(chute, chute).inflate(2.5),
                    e -> e.getItem().is(com.omori.omorimod.item.ModItems.BREAD.get()) && e.getAge() < 200);
            return breads.size() == 1 && com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.RECYCLED;
        });
        step(10, () -> check("not yet: 2 s later", !sceneLineIs("headspace.omori.story.underwhelming.0")));
        step(40, () -> check("\"Well, that's underwhelming.\"", sceneLineIs("headspace.omori.story.underwhelming.0")));
        step(10, () -> screenshot("omoritest_story_underwhelming.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        serverCheck(20, "the way out comes", player -> player.level().getBlockState(com.omori.omorimod.headspace.ForestStory.portalPos())
                .is(com.omori.omorimod.headspace.HeadspaceBlocks.PORTAL.get()) && "portal".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        step(3, () -> check("the camera snapped to it, shaking hard, errors on the screen", com.omori.omorimod.client.ForestStoryClient.focused() != null
                && com.omori.omorimod.client.CameraShake.shaking() && com.omori.omorimod.client.ForestStoryClient.screenErrors() > 0));
        step(4, () -> screenshot("omoritest_story_portal_0.png"));
        step(8, () -> screenshot("omoritest_story_portal_1.png"));
        step(12, () -> screenshot("omoritest_story_portal_2.png"));
        step(18, () -> screenshot("omoritest_story_portal_3.png"));
        // Her "...", faceless: everything held still (the game paused, every sound with it, the screen a fifth red) until
        // any key or button; then gone, everything going on where it was.
        long[] heldAt = new long[1];
        step(40, () -> {
            heldAt[0] = mc.level.getGameTime();
            check("\"...\": everything held still (the game paused, its sounds too)", sceneLineIs("headspace.omori.story.portal.0")
                    && scene().holding() && com.omori.omorimod.client.Freeze.on() && mc.isPaused());
        });
        step(10, () -> screenshot("omoritest_story_portal_line.png"));
        step(10, () -> check("...the world held: its time doesn't go on", mc.level.getGameTime() == heldAt[0] && scene() != null && scene().holding()));
        // (Any key: Q.)
        step(1, () -> scene().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_Q, 0, 0));
        step(3, () -> check("any key: everything goes on, her line gone", !com.omori.omorimod.client.Freeze.on() && !mc.isPaused()
                && (scene() == null || scene().line() == null)));
        serverCheck(20, "it is there", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.PORTAL);
        step(1, () -> {
            mc.options.hideGui = true;
            Vec3 p = com.omori.omorimod.headspace.ForestStory.portal();
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(p.add(1, 0.4, -3.2), p));
        });
        for (int i = 0; i < 3; i++) {
            int k = i;
            step(i == 0 ? 10 : 9, () -> screenshot("omoritest_story_tesseract_" + k + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        // Into it: the loading screen, glitched; the Overworld's spawn; what she says there.
        serverCheck(1, "(OMORI into the way out, \"Mari?\" beside)", player -> {
            Vec3 p = com.omori.omorimod.headspace.ForestStory.portal();
            maris(player).get(0).teleportTo(p.x + 1.5, p.y - com.omori.omorimod.headspace.ForestStory.PORTAL_UP, p.z + 1);
            player.teleportTo(player.serverLevel(), p.x, p.y - com.omori.omorimod.headspace.ForestStory.PORTAL_UP, p.z + 0.5, 180, 0);
            return true;
        });
        step(6, () -> {
            check("Minecraft's loading screen, glitched", mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen
                    && com.omori.omorimod.client.ForestStoryClient.loadingGlitched());
            screenshot("omoritest_story_loading_0.png");
        });
        step(8, () -> screenshot("omoritest_story_loading_1.png"));
        serverCheck(40, "at the Overworld's spawn", player -> {
            LOGGER.info("[OMORITEST] after the way out: {} {}", player.level().dimension().location(), player.position());
            return player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD;
        });
        step(85, () -> check("\"Where are we?\"", sceneLineIs("headspace.omori.story.overworld.0")));
        step(10, () -> screenshot("omoritest_story_overworld_0.png"));
        for (int i = 1; i <= 3; i++) {
            int line = i;
            step(1, () -> {
                scene().confirm();
                scene().confirm();
            });
            step(15, () -> check("her line " + line, sceneLineIs("headspace.omori.story.overworld." + line)));
        }
        step(5, () -> screenshot("omoritest_story_overworld_3.png"));
        step(1, () -> {
            scene().confirm();
            scene().confirm();
        });
        serverCheck(20, "visited", player -> com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.VISITED);
        // Her falls don't hurt her.
        float[] mariHeart = {0};
        serverCheck(1, "(\"Mari?\" 25 blocks up)", player -> {
            var all = maris(player);
            if (all.isEmpty()) return false;
            var mari = all.get(0);
            mariHeart[0] = mari.getHealth();
            mari.teleportTo(mari.getX(), mari.getY() + 25, mari.getZ());
            return true;
        });
        serverCheck(60, "fallen: not hurt", player -> {
            var mari = maris(player).get(0);
            LOGGER.info("[OMORITEST] Mari's HEART {} -> {}, on the ground {}", mariHeart[0], mari.getHealth(), mari.onGround());
            return mari.onGround() && mari.getHealth() == mariHeart[0] && !mari.isToast();
        });
        // The KEYS: a pixel deep, their edges black.
        commands(1, "keys @s reset", "kill @e[type=omori:key]", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 20");
        serverCheck(5, "(a KEY placed)", player -> {
            var key = new com.omori.omorimod.hangman.KeyEntity(com.omori.omorimod.hangman.ModEntities.KEY.get(), player.level());
            key.setLetter('W');
            key.moveTo(1000.5, -60, 1002, 0, 0);
            player.level().addFreshEntity(key);
            return true;
        });
        step(1, () -> mc.options.hideGui = true);
        double[][] keyViews = {{1000.5, -58.9, 1000.6}, {1001.6, -59, 1001.2}, {1000.2, -58.5, 1003.4}};
        for (int i = 0; i < keyViews.length; i++) {
            double[] v = keyViews[i];
            int k = i;
            step(i == 0 ? 10 : 3, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(v[0], v[1], v[2]), new Vec3(1000.5, -59.5, 1002))));
            step(4, () -> screenshot("omoritest_story_key_" + k + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        commands(1, "kill @e[type=omori:key]", "vastforest unlock all", "recycle reset", "clear @s", "effect clear @s");

        section("keyhole");
        // NEIGHBOR'S ROOM's door: LOOK INTO THE KEYHOLE goes straight to SOMETHING (every time it's open), then for 5
        // minutes the keyhole and the way back to WHITE SPACE are locked.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        step(40, () -> { });
        commands(1, "tp @s 1.0 1 11.0 0 0");
        step(20, () -> { });
        serverCheck(1, "(the keyhole open)", player -> {
            com.omori.omorimod.neighbors.NeighborsStory.unlockKeyhole(player);
            return true;
        });
        step(1, () -> SceneScreen.speed = 10);
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(15, () -> check("the door: back, the keyhole, nothing", scene() != null && scene().choices().size() == 3));
        step(1, () -> {
            SceneScreen.speed = 1;
            scene().choose(1);
        });
        step(25, () -> check("straight to SOMETHING behind the door", scene() != null && scene().scene() == Scene.KEYHOLE && scene().showsPicture()));
        step(1, () -> screenshot("omoritest_keyhole_1.png"));
        step(20, () -> screenshot("omoritest_keyhole_2.png"));
        step(80, () -> check("...then the room again", mc.screen == null));
        step(1, () -> SceneScreen.speed = 10);
        useNeighbors(WhiteSpaceObject.NR_EXIT_DOOR);
        step(6, () -> scene().choose(0));
        step(20, () -> check("within 5 minutes, back to WHITE SPACE: locked", sceneLineIs("neighbors.omori.locked")));
        step(1, () -> scene().confirm());
        serverCheck(5, "...still in NEIGHBOR'S ROOM", player -> com.omori.omorimod.neighbors.NeighborsRoom.isIn(player.level()));
        serverCheck(1, "(the keyhole open again)", player -> {
            com.omori.omorimod.neighbors.NeighborsStory.unlockKeyhole(player);
            return true;
        });

        section("view105");
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(105, 6, 52, 14, -150, 38));
        step(80, () -> screenshot("omoritest_v105_a.png"));
        commands(1, forestTp(105, 10, 55, 22, 180, 50));
        step(60, () -> screenshot("omoritest_v105_b.png"));
        commands(1, forestTp(103, 18.5F, 13.5F, 6, 180, 40));
        step(60, () -> screenshot("omoritest_v103_tree.png"));
        serverCheck(1, "(owners round the station)", player -> {
            for (int y = 36; y <= 53; y++) {
                StringBuilder sb = new StringBuilder();
                for (int x = 2; x <= 22; x++) {
                    int o = HsWorld.owns(105, x, y) ? 105 : -1;
                    var at = HsWorld.placement(105);
                    int other = HsWorld.mapAt(at.blockX(x) + 1, at.blockZ(y) + 1);
                    int lv = other < 0 ? -1 : Headspace.map(other).level((int) Headspace.tileX(other, at.blockX(x) + 1), (int) Headspace.tileY(other, at.blockZ(y) + 1));
                    sb.append(other == 105 ? "." : other == 103 ? "3" : other < 0 ? " " : "?").append(lv).append(' ');
                }
                LOGGER.info("[OMORITEST] 105 row {} {}", y, sb);
            }
            return true;
        });

        section("stage");
        // The stage (map 105): its planks solid where they are drawn, half a block up; walked onto.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTpThing(9, 0, 3, 105));
        step(40, () -> { });
        serverCheck(1, "the stage's planks: blocks where it is drawn", player -> {
            var at = HsWorld.placement(105);
            for (var t : Headspace.map(105).things) {
                if (!t.stage()) continue;
                double left = at.blockX(0) + t.left() / 16.0, front = at.blockZ(0) + t.planeZ() / 16.0 + 6 / 16.0;
                int n = 0;
                StringBuilder sb = new StringBuilder();
                for (int bz = (int) Math.floor(front - t.h() / 16.0); bz < front; bz++) {
                    sb.setLength(0);
                    for (int bx = (int) Math.floor(left); bx < left + t.w() / 16.0; bx++) {
                        boolean s = player.level().getBlockState(new BlockPos(bx, 1, bz)).is(com.omori.omorimod.headspace.HeadspaceBlocks.STAGE.get());
                        if (s) n++;
                        sb.append(s ? "#" : player.level().getBlockState(new BlockPos(bx, 1, bz)).getBlock().getDescriptionId().replace("block.omori.hs_", "").substring(0, 2) + " ");
                    }
                    LOGGER.info("[OMORITEST] stage row {} {}", bz, sb);
                }
                return n > 10;
            }
            return false;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        commands(1, forestTpThing(9, 2, 0, 105));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(25, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "walked up onto it", player -> {
            LOGGER.info("[OMORITEST] on the stage at {}", player.position());
            return player.getY() > 1.4 && player.getY() < 1.6;
        });
        step(5, () -> screenshot("omoritest_stage.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));

        section("mari_command");
        // /mari: reset, summon, revive, stay, follow, restock.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 30, 30, 1, 180, 10));
        commands(20, "mari reset");
        serverCheck(1, "/mari reset: none", player -> maris(player).isEmpty());
        commands(1, "mari summon");
        step(5, () -> { });
        serverCheck(1, "/mari summon: next to the player, following", player -> maris(player).size() == 1
                && player.getUUID().equals(maris(player).get(0).owner()) && maris(player).get(0).distanceTo(player) < 4);
        serverCheck(1, "(TOAST)", player -> {
            maris(player).get(0).hurt(player.damageSources().generic(), 1000);
            return maris(player).get(0).isToast();
        });
        commands(1, "mari revive");
        step(5, () -> { });
        serverCheck(1, "/mari revive: on her feet", player -> !maris(player).get(0).isToast());
        commands(1, "mari stay");
        step(5, () -> { });
        serverCheck(1, "/mari stay: waiting", player -> maris(player).get(0).owner() == null
                && player.getUUID().equals(maris(player).get(0).waitingFor()));
        commands(1, "mari follow");
        step(5, () -> { });
        serverCheck(1, "/mari follow: following", player -> player.getUUID().equals(maris(player).get(0).owner()));
        commands(1, "mari restock");
        commands(5, "mari reset");
        serverCheck(1, "(reset again)", player -> maris(player).isEmpty());

        section("mari");
        // MARI at the playground: the cinematic the first time an OMORI comes in from the stump, "Mari?" there after;
        // she follows (the party: the menu's TAG), is TOAST when beaten, a picnic brings her back.
        commands(1, "class @s omori", "gamemode spectator", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        // (The playground loaded first: a "Mari?" already in the world is gone too.)
        commands(20, "gamemode spectator", forestTp(92, 20, 20, 6, 0, 0));
        step(40, () -> { });
        serverCheck(1, "MARI can appear", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });
        // OMORI walks its way, whatever it does: come in elsewhere, facing away, its keys held (on, sideways,
        // sprinting, jumping), it still stops where it always does (tile 17, 14), looking at her picture.
        HsWorld.Placement mariPlayground = HsWorld.placement(92);
        double[] stopAt = {mariPlayground.blockX(0) + 2 * 17.5, mariPlayground.blockZ(0) + 2 * 14.5};
        step(1, () -> com.omori.omorimod.client.MariCinematic.speed = 3);
        commands(1, "gamemode survival", forestTp(92, 24.5F, 11.5F, 1, 160, 0));
        until(40, "(come in elsewhere: the cinematic)", com.omori.omorimod.client.MariCinematic::running);
        step(1, () -> {
            mc.options.keyUp.setDown(true);
            mc.options.keyLeft.setDown(true);
            mc.options.keySprint.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        until(60, "...its keys doing nothing, it walks its way to where it always stops", () -> stoppedForMari(stopAt));
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keyLeft.setDown(false);
            mc.options.keySprint.setDown(false);
            mc.options.keyJump.setDown(false);
        });
        until(200, "(over)", () -> !com.omori.omorimod.client.MariCinematic.running());
        serverCheck(1, "(MARI can appear again)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });
        step(1, () -> com.omori.omorimod.client.MariCinematic.speed = 1);
        commands(1, "gamemode survival", forestTp(92, 21.5F, 9, 1, 0, 0));
        step(30, () -> {
            screenshot("omoritest_mari_0_walk.png");
            double[] stop = com.omori.omorimod.client.MariCinematic.stopForTests();
            check("in by the way from the stump: walking its way (half way there)", stop != null
                    && Math.hypot(stop[0] - stopAt[0], stop[1] - stopAt[1]) < 0.01
                    && Math.hypot(mc.player.getX() - stopAt[0], mc.player.getZ() - stopAt[1]) > 4
                    && mc.player.getDeltaMovement().horizontalDistance() > 0.05);
        });
        step(30, () -> screenshot("omoritest_mari_1_turn.png"));
        until(40, "...stopped where it always does, looking at her picture", () -> stoppedForMari(stopAt));
        step(30, () -> screenshot("omoritest_mari_2_picture.png"));
        step(25, () -> screenshot("omoritest_mari_3_joined.png"));
        step(20, () -> screenshot("omoritest_mari_4_glitch.png"));
        step(60, () -> screenshot("omoritest_mari_5_glitch.png"));
        step(85, () -> screenshot("omoritest_mari_7_appeared.png"));
        serverCheck(1, "\"Mari?\" stands at the picnic", player -> {
            LOGGER.info("[OMORITEST] maris {}", maris(player).stream().map(m -> m.position() + (m.isToast() ? " toast" : "")).toList());
            return maris(player).size() == 1;
        });
        serverCheck(1, "an OMORI hitting her: nothing happens", player -> {
            var mari = maris(player).get(0);
            float healthBefore = mari.getHealth();
            player.attack(mari);
            mari.hurt(player.damageSources().playerAttack(player), 10);
            return mari.getHealth() == healthBefore && !mari.isToast();
        });
        step(5, () -> screenshot("omoritest_mari_angry.png"));
        serverCheck(1, "talked to: she follows", player -> {
            var mari = maris(player).get(0);
            mari.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            com.omori.omorimod.headspace.MariStory.act(player, com.omori.omorimod.network.SceneActionPayload.Action.MARI_FOLLOW);
            return player.getUUID().equals(mari.owner());
        });
        step(30, () -> check("her OMORI's player list shows her", com.omori.omorimod.client.MariTabList.listed()));
        step(1, () -> mc.setScreen(null));
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(5, () -> screenshot("omoritest_mari_tab.png"));
        commands(1, "team add omoritest_tab", "team modify omoritest_tab color gold", "team modify omoritest_tab prefix {\"text\":\"[TEST] \"}",
                "team join omoritest_tab @s");
        step(10, () -> screenshot("omoritest_mari_tab_team.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        commands(1, "team remove omoritest_tab", "class @s none", "class @s omori");
        step(5, () -> mc.setScreen(null));
        commands(1, forestTp(92, 30, 30, 1, 180, 10));
        step(80, () -> { });
        serverCheck(1, "...and catches up", player -> maris(player).get(0).distanceTo(player) < 8);
        commands(1, forestTp(92, 30, 30, 1, 0, 15));
        step(10, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(30, () -> screenshot("omoritest_mari_9_following.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(1, OmoriMenuScreen::open);
        step(5, () -> press(GLFW.GLFW_KEY_LEFT));
        step(10, () -> screenshot("omoritest_mari_menu.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "beaten: TOAST", player -> {
            var mari = maris(player).get(0);
            mari.hurt(player.damageSources().generic(), 1000);
            return mari.isToast() && mari.isAlive();
        });
        commands(1, forestTp(92, 36, 30, 1, 0, 15));
        step(80, () -> { });
        serverCheck(1, "TOAST, she still follows", player -> {
            var m = maris(player).get(0);
            LOGGER.info("[OMORITEST] toast at {} player {} dist {} nav done {}", m.position(), player.position(), m.distanceTo(player), m.getNavigation().isDone());
            return m.distanceTo(player) < 8;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(30, () -> screenshot("omoritest_mari_toast.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        commands(1, "kill @e[type=omori:mari]");
        step(40, () -> { });
        serverCheck(1, "killed: back a second later, TOAST", player -> {
            LOGGER.info("[OMORITEST] after kill {}", maris(player).stream().map(m -> m.position() + (m.isToast() ? " toast " : " ") + m.owner()).toList());
            return maris(player).size() == 1 && maris(player).get(0).isToast() && player.getUUID().equals(maris(player).get(0).owner());
        });
        commands(1, forestTp(92, 13.5F, 19.5F, 1, 180, 30));
        step(20, () -> SceneScreen.speed = 10);
        serverCheck(5, "the picnic's sparkles used", player -> {
            player.setHealth(10);
            BlockPos food = null;
            for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-8, -2, -8), player.blockPosition().offset(8, 3, 8))) {
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.PICNIC.get())) { food = p.immutable(); break; }
            }
            LOGGER.info("[OMORITEST] picnic block at {}", food);
            if (food != null) useAt(player, food);
            return food != null;
        });
        step(15, () -> check("\"Would you like to eat some?\" YES / NO", scene() != null && scene().choices().size() == 2));
        step(1, () -> screenshot("omoritest_mari_picnic_ask.png"));
        step(1, () -> scene().choose(0));
        step(6, () -> screenshot("omoritest_mari_picnic_white.png"));
        step(60, () -> { });
        serverCheck(1, "...everyone well: OMORI, and \"Mari?\" back on her feet, JUICE full", player -> {
            var mari = maris(player).get(0);
            return player.getHealth() == player.getMaxHealth() && !mari.isToast() && mari.getHealth() == mari.getMaxHealth()
                    && JuiceUtil.get(mari).current() == JuiceUtil.get(mari).max();
        });
        step(1, () -> SceneScreen.speed = 1);
        // The MAILBOX: in 3D, its shop free, until "Mari?" (near) tells OMORI off; free again with her TOAST. (Still at the
        // playground: the story before she takes it for her shop, MariShop, as in a world that hasn't got there yet.)
        serverCheck(1, "(the playground's MAILBOX not taken yet)", player -> {
            com.omori.omorimod.headspace.MariShop.reset(player.server);
            return !com.omori.omorimod.headspace.MariShop.mailboxTaken(player.server);
        });
        commands(1, forestTp(92, 20.5F, 42.5F, 1, 180, 10));
        step(60, () -> screenshot("omoritest_mari_mailbox.png"));
        serverCheck(1, "the MAILBOX used: its shop", player -> {
            com.omori.omorimod.headspace.MailboxShop.restock(player);
            com.omori.omorimod.clams.ClamsUtil.set(player, 500);
            BlockPos box = null;
            for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-6, -2, -6), player.blockPosition().offset(6, 3, 6))) {
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.MAILBOX.get())) { box = p.immutable(); break; }
            }
            if (box != null) useAt(player, box);
            return box != null && maris(player).get(0).distanceTo(player) < 10;
        });
        step(10, () -> check("its ten things, free, \"no one inside\"", mc.screen instanceof com.omori.omorimod.client.ShopScreen s
                && s.entries().size() == 10 && s.entries().stream().allMatch(e -> e.price() == 0)));
        step(30, () -> screenshot("omoritest_mari_shop.png"));
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.take(); });
        step(10, () -> check("taken for nothing with \"Mari?\" there: told off, prices OMORI's", mc.screen instanceof com.omori.omorimod.client.ShopScreen s
                && s.entries().get(0).price() == 9 && s.entries().get(0).stock() == 5));
        step(30, () -> screenshot("omoritest_mari_shop_scold.png"));
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.choose(9); });
        step(5, () -> screenshot("omoritest_mari_shop_bottom.png"));
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.choose(0); });
        serverCheck(1, "(\"Mari?\" TOAST)", player -> {
            maris(player).get(0).hurt(player.damageSources().generic(), 1000);
            return maris(player).get(0).isToast();
        });
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.take(); });
        step(10, () -> check("...her TOAST: free", mc.screen instanceof com.omori.omorimod.client.ShopScreen s
                && s.entries().get(0).price() == 0 && s.entries().get(0).stock() == 4));
        serverCheck(1, "...no CLAMS paid", player -> com.omori.omorimod.clams.ClamsUtil.get(player) == 500);
        step(1, () -> mc.setScreen(null));
        // Waiting, beaten: TOAST, she follows.
        serverCheck(1, "waiting, beaten: TOAST, she goes after OMORI", player -> {
            var mari = maris(player).get(0);
            mari.revive();
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            mari.hurt(player.damageSources().generic(), 1000);
            return mari.isToast() && player.getUUID().equals(mari.owner());
        });
        // Waiting far away, OMORI at another picnic: she is there, and says sorry.
        serverCheck(1, "(waiting for OMORI here)", player -> {
            var mari = maris(player).get(0);
            mari.revive();
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            return true;
        });
        step(50, () -> { });
        commands(1, forestTp(96, 12, 27, 1, 180, 20));
        step(40, () -> screenshot("omoritest_mari_came.png"));
        serverCheck(1, "she came to that picnic", player -> {
            var all = maris(player);
            LOGGER.info("[OMORITEST] maris after the picnic {}", all.stream().map(m -> m.position().toString()).toList());
            return all.size() == 1 && all.get(0).distanceTo(player) < 8;
        });
        serverCheck(1, "...sorry, when talked to", player -> {
            maris(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(30, () -> screenshot("omoritest_mari_sorry.png"));
        step(5, () -> mc.setScreen(null));
        // OMORI leaves the game and comes back.
        serverCheck(1, "OMORI leaves: she goes", player -> {
            maris(player).get(0).setOwner(player.getUUID());
            com.omori.omorimod.headspace.MariStory.onLogout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
            com.omori.omorimod.headspace.MariStory.onLogin(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
            return maris(player).isEmpty();
        });
        step(115, () -> screenshot("omoritest_mari_welcome.png"));
        serverCheck(1, "...back 5 s after it is, next to it", player -> maris(player).size() == 1 && maris(player).get(0).distanceTo(player) < 5);
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(40, () -> { });
        serverCheck(1, "she comes along to another dimension", player -> !maris(player).isEmpty() && maris(player).get(0).distanceTo(player) < 6);
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_edge");
        // "Mari?" in trouble: fallen off a map, out of the world, left behind far away; the MAILBOX with a full
        // inventory; the game left and joined again (her OMORI's player list still shows her).
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 30, 30, 1, 180, 10));
        step(30, () -> { });
        serverCheck(1, "\"Mari?\" following", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(20, () -> { });
        serverCheck(1, "(dropped below the map)", player -> {
            var m = maris(player).get(0);
            m.teleportTo(m.getX(), -30, m.getZ());
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "fallen off a map: back next to OMORI, alive, one of her", player -> {
            var all = maris(player);
            LOGGER.info("[OMORITEST] after the fall {}", all.stream().map(m -> m.position() + " " + m.isToast()).toList());
            return all.size() == 1 && all.get(0).distanceTo(player) < 5 && all.get(0).getY() > 0;
        });
        step(60, () -> { });
        serverCheck(1, "...and still one after a while (no loop)", player -> maris(player).size() == 1);
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(40, () -> { });
        serverCheck(1, "(out of the overworld)", player -> {
            var all = maris(player);
            LOGGER.info("[OMORITEST] in the overworld {}", all.stream().map(m -> m.position().toString()).toList());
            if (all.isEmpty()) return false;
            all.get(0).teleportTo(all.get(0).getX(), -200, all.get(0).getZ());
            return true;
        });
        step(30, () -> { });
        serverCheck(1, "out of the world: back next to OMORI", player -> maris(player).size() == 1 && maris(player).get(0).distanceTo(player) < 5);
        commands(1, forestTp(92, 30, 30, 1, 180, 10));
        step(40, () -> { });
        commands(1, forestTp(101, 70, 11.5F, 3, 90, 0));
        step(60, () -> { });
        serverCheck(1, "left far behind: next to OMORI again", player -> {
            var all = maris(player);
            LOGGER.info("[OMORITEST] after the far teleport {}", all.stream().map(m -> m.position().toString()).toList());
            return all.size() == 1 && all.get(0).distanceTo(player) < 6;
        });
        commands(1, forestTp(92, 20.5F, 42.5F, 1, 180, 10));
        step(40, () -> { });
        serverCheck(1, "the MAILBOX with a full inventory", player -> {
            com.omori.omorimod.headspace.MailboxShop.restock(player);
            // ("Mari?" TOAST: things free, no telling off.)
            maris(player).get(0).hurt(player.damageSources().generic(), 1000);
            for (int i = 1; i < 36; i++) {
                if (player.getInventory().getItem(i).isEmpty()) player.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE, 64));
            }
            BlockPos box = null;
            for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-6, -2, -6), player.blockPosition().offset(6, 3, 6))) {
                if (player.level().getBlockState(p).is(com.omori.omorimod.headspace.HeadspaceBlocks.MAILBOX.get())) { box = p.immutable(); break; }
            }
            if (box != null) useAt(player, box);
            return box != null;
        });
        step(10, () -> ((com.omori.omorimod.client.ShopScreen) mc.screen).choose(4));
        step(1, () -> { if (mc.screen instanceof com.omori.omorimod.client.ShopScreen s) s.take(); });
        step(10, () -> mc.setScreen(null));
        serverCheck(1, "...what was taken lies in front of OMORI", player -> {
            var items = player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(3),
                    e -> e.getItem().is(com.omori.omorimod.pocket.PocketItem.TOFU.item()));
            boolean inFront = !items.isEmpty() && items.get(0).position().subtract(player.position()).dot(player.getLookAngle()) > 0.3;
            for (int i = 1; i < 36; i++) {
                if (player.getInventory().getItem(i).is(net.minecraft.world.item.Items.STONE)) player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
            items.forEach(net.minecraft.world.entity.Entity::discard);
            return inFront;
        });
        step(20, () -> check("her OMORI's list shows her", com.omori.omorimod.client.MariTabList.listed()));
        step(1, OmoriTestMod::rejoin);
        step(160, () -> { });
        step(1, () -> check("joined again: she is back, and in the list", com.omori.omorimod.client.MariTabList.listed()));
        serverCheck(1, "...next to OMORI", player -> maris(player).size() == 1 && maris(player).get(0).distanceTo(player) < 5);
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(5, () -> screenshot("omoritest_edge_tab_rejoined.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_picnic");
        // "Mari?"'s picnic: refused with a monster near; made where OMORI doesn't look (only her basket while it does,
        // "don't rush me" when talked to); then a safe place (nothing broken or built, no mob's target, she can't be
        // hurt), its food; a bully (not OMORI) hitting OMORI: she shouts, throws things; her cookies; put away when she
        // is told to follow; TOAST, no mob's target; seen as SOMETHING a moment.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 30, 30, 1, 180, 10));
        step(30, () -> { });
        serverCheck(1, "\"Mari?\" following", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(20, () -> SceneScreen.speed = 10);
        Vec3[] home = {Vec3.ZERO};
        serverCheck(1, "a monster near: \"too dangerous\", she keeps following", player -> {
            home[0] = player.position();
            var mari = maris(player).get(0);
            var husk = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            husk.moveTo(player.getX() + 4, player.getY(), player.getZ(), 0, 0);
            husk.setNoAi(true);
            husk.addTag("picnic_husk");
            player.serverLevel().addFreshEntity(husk);
            com.omori.omorimod.headspace.MariPicnic.start(player, mari);
            return com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.NONE
                    && player.getUUID().equals(mari.owner());
        });
        step(10, () -> screenshot("omoritest_picnic_danger.png"));
        commands(1, "kill @e[tag=picnic_husk]");
        serverCheck(1, "asked again: she goes to make it (no longer following)", player -> {
            var mari = maris(player).get(0);
            com.omori.omorimod.headspace.MariPicnic.start(player, mari);
            LOGGER.info("[OMORITEST] picnic stage {} mari at {}", com.omori.omorimod.headspace.MariPicnic.stage(mari), mari.position());
            return com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.GOING
                    && mari.owner() == null;
        });
        step(5, () -> screenshot("omoritest_picnic_ok.png"));
        // Watched all along: her basket, nothing more.
        for (int i = 0; i < 30; i++) {
            step(10, () -> faceMari(true));
            if (i % 3 == 0) {
                serverCheck(0, "(on her way)", player -> {
                    var mari = maris(player).get(0);
                    var nav = mari.getNavigation();
                    LOGGER.info("[OMORITEST] going: stage {} at {} center {} nav done {} target {} path {} speed {} delta {}",
                            com.omori.omorimod.headspace.MariPicnic.stage(mari), mari.position(),
                            com.omori.omorimod.headspace.MariPicnic.state(mari).center(), nav.isDone(), nav.getTargetPos(),
                            nav.getPath() == null ? null : nav.getPath().getNodeCount() + " nodes to " + nav.getPath().getTarget() + " reach " + nav.getPath().canReach(),
                            mari.getSpeed(), mari.getDeltaMovement());
                    return true;
                });
            }
        }
        serverCheck(1, "her basket down; watched, nothing more", player -> {
            var mari = maris(player).get(0);
            var picnics = picnics(player);
            LOGGER.info("[OMORITEST] picnic stage {} mari at {} picnics {}", com.omori.omorimod.headspace.MariPicnic.stage(mari), mari.position(),
                    picnics.stream().map(p -> p.position() + (p.complete() ? " complete" : "")).toList());
            return com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.BASKET
                    && picnics.size() == 1 && !picnics.get(0).complete();
        });
        step(1, () -> faceMari(true));
        step(5, () -> screenshot("omoritest_picnic_basket.png"));
        serverCheck(1, "(talked to)", player -> {
            maris(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("\"don't rush me\"", sceneLineIs("headspace.omori.mari.busy")));
        step(10, () -> screenshot("omoritest_picnic_busy.png"));
        step(1, () -> { if (scene() != null) scene().confirm(); });
        step(5, () -> { if (scene() != null) scene().confirm(); });
        step(10, () -> check("(the talk over)", scene() == null));
        // Looked away: all of it at once; she sits.
        for (int i = 0; i < 8; i++) {
            step(10, () -> faceMari(false));
        }
        serverCheck(1, "not watched: all of it there, she sits on it", player -> {
            var mari = maris(player).get(0);
            var picnics = picnics(player);
            return com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.COMPLETE
                    && picnics.size() == 1 && picnics.get(0).complete() && mari.isPassenger();
        });
        step(1, () -> faceMari(true));
        step(20, () -> screenshot("omoritest_picnic_made.png"));
        serverCheck(1, "(a look from above)", player -> {
            var p = picnics(player).get(0);
            double side = 7;
            double x = p.getX() + (p.alongX() ? 0 : side), z = p.getZ() + (p.alongX() ? side : 0);
            player.connection.teleport(x, p.getY() + 5, z, p.alongX() ? 180 : 90, 35);
            return true;
        });
        step(20, () -> screenshot("omoritest_picnic_above.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(10, () -> screenshot("omoritest_picnic_above_front.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "nothing broken or built in it", player -> {
            var level = player.serverLevel();
            var p = picnics(player).get(0);
            BlockPos ground = p.blockPosition().below(), air = p.blockPosition().above();
            boolean noBreak = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                    new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(level, ground, level.getBlockState(ground), player)).isCanceled();
            boolean noBuild = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent(
                    net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, air), level.getBlockState(ground), player)).isCanceled();
            LOGGER.info("[OMORITEST] no break {} no build {}", noBreak, noBuild);
            return noBreak && noBuild;
        });
        serverCheck(1, "she can't be hurt in it", player -> {
            var mari = maris(player).get(0);
            mari.setHealth(mari.getMaxHealth() - 5);
            mari.hurt(player.damageSources().generic(), 1000);
            return !mari.isToast() && mari.isAlive();
        });
        step(25, () -> { });
        serverCheck(1, "...and is kept whole", player -> maris(player).get(0).getHealth() == maris(player).get(0).getMaxHealth());
        net.minecraft.world.entity.monster.Husk[] husk = {null};
        serverCheck(1, "(OMORI outside, a monster after it)", player -> {
            var p = picnics(player).get(0);
            Vec3 out = outsidePicnic(player, p);
            player.connection.teleport(out.x, out.y, out.z, 0, 0);
            husk[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            husk[0].moveTo(p.getX() + 9, p.getY(), p.getZ() + 9, 0, 0);
            husk[0].setNoAi(true);
            husk[0].addTag("picnic_husk");
            player.serverLevel().addFreshEntity(husk[0]);
            husk[0].setTarget(player);
            return husk[0].getTarget() == player;
        });
        serverCheck(1, "(OMORI in it)", player -> {
            var p = picnics(player).get(0);
            double x = p.getX() + (p.alongX() ? 0 : 1.5), z = p.getZ() + (p.alongX() ? 1.5 : 0);
            player.connection.teleport(x, p.getY(), z, 0, 0);
            return p.holds(player);
        });
        step(25, () -> { });
        serverCheck(1, "in it: the monster after OMORI gave up, nobody in it its target", player -> {
            var mari = maris(player).get(0);
            boolean gaveUp = husk[0].getTarget() == null;
            husk[0].setTarget(player);
            boolean notOmori = husk[0].getTarget() == null;
            husk[0].setTarget(mari);
            boolean notMari = husk[0].getTarget() == null;
            LOGGER.info("[OMORITEST] gave up {} not omori {} not mari {}", gaveUp, notOmori, notMari);
            husk[0].discard();
            return gaveUp && notOmori && notMari;
        });
        serverCheck(1, "its food used: \"would you like to eat some?\"", player -> {
            player.setHealth(6);
            picnics(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("...YES / NO", scene() != null && scene().choices().size() == 2));
        step(1, () -> scene().choose(0));
        step(60, () -> { });
        serverCheck(1, "...OMORI well again", player -> player.getHealth() == player.getMaxHealth());
        step(1, () -> mc.setScreen(null));
        // A bully: a player who isn't OMORI (a fake one, among the level's players) hits OMORI where she sees it.
        net.neoforged.neoforge.common.util.FakePlayer[] bully = {null};
        serverCheck(1, "a bully hits OMORI: she stands up, angry", player -> {
            var level = player.serverLevel();
            var p = picnics(player).get(0);
            var mari = maris(player).get(0);
            Vec3 out = outsidePicnic(player, p);
            player.connection.teleport(out.x, out.y, out.z, 0, 0);
            bully[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.fromString("00000000-0000-0000-0000-00000000b011"), "Bully"));
            Vec3 away = p.position().subtract(out).multiply(1, 0, 1).normalize().scale(7);
            bully[0].moveTo(p.getX() + away.x, p.getY(), p.getZ() + away.z, 0, 0);
            if (!level.players().contains(bully[0])) level.players().add(bully[0]);
            player.hurt(player.damageSources().playerAttack(bully[0]), 2);
            var s = com.omori.omorimod.headspace.MariPicnic.state(mari);
            LOGGER.info("[OMORITEST] bully at {} omori at {} mari at {} sees {} {}", bully[0].position(), player.position(), mari.position(),
                    mari.hasLineOfSight(player), mari.hasLineOfSight(bully[0]));
            return s.fighting() && !mari.isPassenger() && com.omori.omorimod.emotion.EmotionUtil.get(mari) == com.omori.omorimod.emotion.Emotion.ANGRY;
        });
        step(1, () -> faceMari(true));
        step(20, () -> screenshot("omoritest_picnic_angry.png"));
        serverCheck(1, "OMORI in a fight: no eating", player -> {
            player.setHealth(6);
            picnics(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("...no YES / NO", scene() == null));
        step(5, () -> screenshot("omoritest_picnic_no_eating.png"));
        serverCheck(1, "...HEART as it was", player -> player.getHealth() == 6);
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        for (int i = 0; i < 6; i++) {
            int shot = i;
            step(20, () -> {
                faceMari(true);
                screenshot("omoritest_picnic_throw_" + shot + ".png");
            });
        }
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "she throws things", player -> {
            var s = com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0));
            LOGGER.info("[OMORITEST] thrown {}", s.thrown());
            return s.fighting() && s.thrown() >= 2;
        });
        net.minecraft.world.entity.animal.Pig[] pig = {null};
        net.minecraft.world.entity.Entity[] milk = {null};
        serverCheck(1, "(ROTTEN MILK at a pig: not undead, so poison takes)", player -> {
            var mari = maris(player).get(0);
            pig[0] = net.minecraft.world.entity.EntityType.PIG.create(player.serverLevel());
            Vec3 at = mari.position().add(mari.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
            pig[0].moveTo(at.x, mari.getY(), at.z, 0, 0);
            pig[0].setNoAi(true);
            pig[0].addTag("picnic_husk");
            pig[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            pig[0].setHealth(200);
            player.serverLevel().addFreshEntity(pig[0]);
            var t = new com.omori.omorimod.headspace.MariThrown(player.serverLevel(), mari, com.omori.omorimod.headspace.MariThrown.Kind.ROTTEN_MILK);
            t.shoot(pig[0].getX() - t.getX(), pig[0].getY(0.5) - t.getY(), pig[0].getZ() - t.getZ(), 1.0F, 0);
            player.serverLevel().addFreshEntity(t);
            milk[0] = t;
            LOGGER.info("[OMORITEST] milk from {} to pig at {} mari at {}", t.position(), pig[0].position(), mari.position());
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...hurt, poisoned and withered", player -> {
            boolean ok = pig[0].getHealth() < pig[0].getMaxHealth() && pig[0].hasEffect(net.minecraft.world.effect.MobEffects.POISON)
                    && pig[0].hasEffect(net.minecraft.world.effect.MobEffects.WITHER)
                    && pig[0].getEffect(net.minecraft.world.effect.MobEffects.WITHER).getDuration() > 15 * 20 - 40;
            LOGGER.info("[OMORITEST] pig {} at {} effects {} removed {}; milk removed {} at {}", pig[0].getHealth(), pig[0].position(), pig[0].getActiveEffects(), pig[0].isRemoved(), milk[0].isRemoved(), milk[0].position());
            return ok;
        });
        Vec3[] pigWay = {Vec3.ZERO};
        serverCheck(1, "(OMORI beside the way to the pig, looking at it)", player -> {
            var mari = maris(player).get(0);
            Vec3 mid = mari.position().add(pig[0].position()).scale(0.5);
            Vec3 way = pig[0].position().subtract(mari.position()).multiply(1, 0, 1).normalize();
            pigWay[0] = way;
            Vec3 at = mid.add(new Vec3(-way.z, 0, way.x).scale(2.5));
            double dx = mid.x - at.x, dz = mid.z - at.z;
            player.connection.teleport(at.x, pig[0].getY(), at.z, (float) Math.toDegrees(Math.atan2(-dx, dz)), 15);
            return true;
        });
        // CANDY, POPCORN, CHERRY SODA twice each: DEFENSE, ATTACK, SPEED DOWN, one tier lower with each hit.
        for (var kind : new com.omori.omorimod.headspace.MariThrown.Kind[]{com.omori.omorimod.headspace.MariThrown.Kind.CANDY,
                com.omori.omorimod.headspace.MariThrown.Kind.POPCORN, com.omori.omorimod.headspace.MariThrown.Kind.CHERRY_SODA,
                com.omori.omorimod.headspace.MariThrown.Kind.CANDY, com.omori.omorimod.headspace.MariThrown.Kind.POPCORN,
                com.omori.omorimod.headspace.MariThrown.Kind.CHERRY_SODA, com.omori.omorimod.headspace.MariThrown.Kind.JAM,
                com.omori.omorimod.headspace.MariThrown.Kind.TOFU}) {
            serverCheck(1, "(" + kind + " at the pig)", player -> {
                var mari = maris(player).get(0);
                var t = new com.omori.omorimod.headspace.MariThrown(player.serverLevel(), mari, kind);
                // (From a little before the pig on the way it came: "Mari?" is off to her basket now and then, and the
                // way from wherever she is might pass OMORI.)
                Vec3 from = pig[0].position().add(0, 0.6, 0).subtract(pigWay[0].scale(1.5));
                t.setPos(from.x, from.y, from.z);
                LOGGER.info("[OMORITEST] {} at the pig: \"Mari?\" at {} kneeling {}, pig tiers {} {} {}", kind, mari.position(), mari.gatherAt() >= 0,
                        com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.DEFENSE_DOWN),
                        com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.ATTACK_DOWN),
                        com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.SPEED_DOWN));
                t.shoot(pig[0].getX() - t.getX(), pig[0].getY(0.5) - t.getY(), pig[0].getZ() - t.getZ(), 0.5F, 0);
                player.serverLevel().addFreshEntity(t);
                return true;
            });
            step(2, () -> { });
            step(1, () -> screenshot("omoritest_picnic_thrown_" + kind.name().toLowerCase() + ".png"));
            step(4, () -> screenshot("omoritest_picnic_burst_" + kind.name().toLowerCase() + ".png"));
        }
        serverCheck(1, "...DEFENSE, ATTACK, SPEED DOWN at tier 2", player -> {
            int d = com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.DEFENSE_DOWN);
            int a = com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.ATTACK_DOWN);
            int s = com.omori.omorimod.effect.StatDowns.tier(pig[0], com.omori.omorimod.effect.ModEffects.SPEED_DOWN);
            LOGGER.info("[OMORITEST] pig tiers defense {} attack {} speed {} health {}", d, a, s, pig[0].getHealth());
            pig[0].discard();
            return d == 2 && a == 2 && s == 2;
        });
        serverCheck(1, "(JAM PACKETS on the screen)", player -> {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new com.omori.omorimod.network.MariJamPayload());
            return true;
        });
        step(10, () -> screenshot("omoritest_picnic_jam.png"));
        step(70, () -> screenshot("omoritest_picnic_jam_fading.png"));
        serverCheck(1, "(her cookies at OMORI, hurt)", player -> {
            var mari = maris(player).get(0);
            player.setHealth(4);
            var t = new com.omori.omorimod.headspace.MariThrown(player.serverLevel(), mari, com.omori.omorimod.headspace.MariThrown.Kind.COOKIE);
            Vec3 look = player.getLookAngle();
            Vec3 from = player.getEyePosition().add(look.scale(1.5)).add(0, -0.4, 0);
            t.moveTo(from.x, from.y, from.z, 0, 0);
            t.shoot(player.getX() - from.x, player.getY(0.5) - from.y, player.getZ() - from.z, 0.8F, 0);
            player.serverLevel().addFreshEntity(t);
            return true;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(12, () -> screenshot("omoritest_picnic_cookies_0.png"));
        step(10, () -> screenshot("omoritest_picnic_cookies_1.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(4, () -> screenshot("omoritest_picnic_cookies_portrait.png"));
        step(25, () -> { });
        serverCheck(1, "...a quarter of OMORI's HEART back", player -> {
            LOGGER.info("[OMORITEST] after the cookies {}/{}", player.getHealth(), player.getMaxHealth());
            // (Not 75% any more; one more cookie of hers may come in the fight, still well under.)
            return player.getHealth() >= 4 + player.getMaxHealth() * 0.2F && player.getHealth() < 4 + player.getMaxHealth() * 0.6F;
        });
        serverCheck(1, "(the bully gone)", player -> {
            player.serverLevel().players().remove(bully[0]);
            return true;
        });
        step(10, () -> { });
        serverCheck(1, "the fight over: a word about it, calm, sitting again", player -> {
            var mari = maris(player).get(0);
            return !com.omori.omorimod.headspace.MariPicnic.state(mari).fighting() && mari.isPassenger()
                    && com.omori.omorimod.emotion.EmotionUtil.get(mari) == com.omori.omorimod.emotion.Emotion.NEUTRAL;
        });
        step(1, () -> faceMari(true));
        step(10, () -> screenshot("omoritest_picnic_fight_over.png"));
        // Talked to at her picnic: FOLLOW ME puts it away.
        serverCheck(1, "(talked to at her picnic)", player -> {
            maris(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("\"What is it, OMORI?\": FOLLOW ME, TALK, ADVICE, NOTHING", sceneLineIs("headspace.omori.mari.ask")
                && scene().choices().size() == 4));
        step(5, () -> screenshot("omoritest_picnic_menu.png"));
        step(1, () -> scene().choose(0));
        step(10, () -> { });
        serverCheck(1, "FOLLOW ME: all of it gone, she follows", player -> {
            var mari = maris(player).get(0);
            return picnics(player).isEmpty() && com.omori.omorimod.headspace.MariPicnic.stage(mari) == com.omori.omorimod.headspace.MariPicnic.Stage.NONE
                    && player.getUUID().equals(mari.owner()) && !mari.isPassenger();
        });
        step(1, () -> mc.setScreen(null));
        step(20, () -> { });
        serverCheck(1, "(talked to, following)", player -> {
            maris(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("...HAVE A PICNIC, WAIT HERE, TALK, ADVICE, NOTHING", sceneLineIs("headspace.omori.mari.ask")
                && scene().choices().size() == 5));
        step(5, () -> screenshot("omoritest_picnic_menu_following.png"));
        step(1, () -> scene().choose(3));
        step(10, () -> check("...ADVICE: one of hers", scene() != null && scene().line() != null
                && scene().line().getContents() instanceof TranslatableContents t && t.getKey().startsWith("headspace.omori.mari.advice.")));
        step(5, () -> screenshot("omoritest_picnic_advice.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "TOAST: no monster's target", player -> {
            var mari = maris(player).get(0);
            mari.hurt(player.damageSources().generic(), 1000);
            husk[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            husk[0].moveTo(mari.getX() + 3, mari.getY(), mari.getZ(), 0, 0);
            husk[0].setNoAi(true);
            player.serverLevel().addFreshEntity(husk[0]);
            husk[0].setTarget(mari);
            boolean ok = mari.isToast() && husk[0].getTarget() == null;
            husk[0].discard();
            return ok;
        });
        serverCheck(1, "(seen as SOMETHING)", player -> {
            var mari = maris(player).get(0);
            mari.revive();
            mari.setSomething(30);
            return true;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(4, () -> screenshot("omoritest_picnic_something.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(35, () -> { });
        serverCheck(1, "...only a moment", player -> maris(player).get(0).something() == 0);
        step(1, () -> SceneScreen.speed = 1);
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("speed_down_hop");
        // Sprint-jumping ("bunny hop") for 2 seconds on flat ground, without and with SPEED DOWN at its lowest (-30%):
        // the hop goes about as much slower as walking does.
        double[] hop = new double[2];
        for (int run = 0; run < 2; run++) {
            int r = run;
            commands(1, "class @s omori", "gamemode survival", "effect clear @s",
                    "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
            if (run == 1) {
                serverCheck(1, "(SPEED DOWN -30%)", player -> {
                    com.omori.omorimod.effect.StatDowns.lower(player, com.omori.omorimod.effect.ModEffects.SPEED_DOWN, 3, null, false);
                    return com.omori.omorimod.effect.StatDowns.tier(player, com.omori.omorimod.effect.ModEffects.SPEED_DOWN) == 3;
                });
            }
            step(20, () -> {
                mc.player.setYRot(0);
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
                mc.options.keyJump.setDown(true);
            });
            step(40, () -> {
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
                mc.options.keyJump.setDown(false);
                hop[r] = mc.player.getZ() - 1000.5;
                LOGGER.info("[OMORITEST] sprint-jumped {} blocks in 2 s ({})", hop[r], r == 0 ? "no SPEED DOWN" : "SPEED DOWN -30%");
            });
        }
        step(1, () -> check("SPEED DOWN -30%: the bunny hop goes at most ~80% as far", hop[1] > 1 && hop[1] < hop[0] * 0.8));
        commands(1, "effect clear @s");

        section("mari_fade");
        // Following OMORI into a fight: she fades away (unseen, untouchable, nobody's target) and comes back when it
        // is over, "Everything went... blurry". Her OMORI's list shows her all along; nobody's, every OMORI's.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(\"Mari?\" following)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(40, () -> { });
        net.minecraft.world.entity.monster.Husk[] fadeFoe = {null};
        serverCheck(1, "(OMORI hits a monster: a fight)", player -> {
            fadeFoe[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            fadeFoe[0].moveTo(player.getX(), player.getY(), player.getZ() + 3, 180, 0);
            fadeFoe[0].setNoAi(true);
            fadeFoe[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            fadeFoe[0].setHealth(200);
            player.serverLevel().addFreshEntity(fadeFoe[0]);
            fadeFoe[0].hurt(player.damageSources().playerAttack(player), 1);
            return com.omori.omorimod.battle.OmoriBattle.get(player).inCombat();
        });
        step(3, () -> { });
        serverCheck(1, "in the fight: she fades away, untouchable, nobody's target", player -> {
            var mari = maris(player).get(0);
            float health = mari.getHealth();
            mari.hurt(player.damageSources().mobAttack(fadeFoe[0]), 5);
            fadeFoe[0].setTarget(mari);
            LOGGER.info("[OMORITEST] faded {} at {} (OMORI at {}) target {}", mari.vanished(), mari.position(), player.position(), fadeFoe[0].getTarget());
            return mari.vanished() && mari.getHealth() == health && fadeFoe[0].getTarget() == null && mari.distanceTo(player) < 1;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(5, () -> screenshot("omoritest_fade_gone.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(1, () -> check("...still in her OMORI's list", com.omori.omorimod.client.MariTabList.listed()));
        // Walking on while it lasts: she goes along.
        commands(1, "tp @s 1006.5 -60 1000.5 90 0");
        step(30, () -> { });
        serverCheck(1, "...along with OMORI, unseen", player -> maris(player).get(0).vanished() && maris(player).get(0).distanceTo(player) < 1);
        serverCheck(1, "(the monster gone)", player -> {
            fadeFoe[0].discard();
            return true;
        });
        step(415, () -> { });
        serverCheck(1, "the fight over: back next to OMORI", player -> {
            var mari = maris(player).get(0);
            LOGGER.info("[OMORITEST] back {} at {} (OMORI at {})", !mari.vanished(), mari.position(), player.position());
            return !com.omori.omorimod.battle.OmoriBattle.get(player).inCombat() && !mari.vanished() && mari.distanceTo(player) < 4 && mari.distanceTo(player) > 0.8;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(25, () -> screenshot("omoritest_fade_back.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(nobody's \"Mari?\")", player -> {
            var mari = maris(player).get(0);
            mari.setOwner(null);
            mari.setWaitingFor(null);
            return mari.tiedTo() == null;
        });
        step(50, () -> check("nobody's: in every OMORI's list", com.omori.omorimod.client.MariTabList.listed()));
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(5, () -> screenshot("omoritest_fade_tab_nobodys.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_toast");
        // "Mari?" TOAST: says nothing (back from a fight), never pushes OMORI about (her standing body isn't there), makes
        // no steps floating after it, and the toast's shadow turns with the camera as the toast does.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "time set noon",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(\"Mari?\" following, TOAST)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            if (mari == null) {
                return false;
            }
            mari.setToast(true);
            mari.setHealth(1);
            return true;
        });
        step(40, () -> { });
        net.minecraft.world.entity.monster.Husk[] toastFoe = {null};
        serverCheck(1, "(OMORI hits a monster: a fight)", player -> {
            toastFoe[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            toastFoe[0].moveTo(player.getX(), player.getY(), player.getZ() + 3, 180, 0);
            toastFoe[0].setNoAi(true);
            toastFoe[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            toastFoe[0].setHealth(200);
            player.serverLevel().addFreshEntity(toastFoe[0]);
            toastFoe[0].hurt(player.damageSources().playerAttack(player), 1);
            return com.omori.omorimod.battle.OmoriBattle.get(player).inCombat();
        });
        step(3, () -> { });
        serverCheck(1, "TOAST fades in the fight too", player -> maris(player).get(0).vanished());
        serverCheck(1, "(the monster gone)", player -> {
            toastFoe[0].discard();
            return true;
        });
        step(415, () -> { });
        serverCheck(1, "the fight over: TOAST back next to OMORI", player -> !maris(player).get(0).vanished() && maris(player).get(0).isToast());
        step(5, () -> {
            Component said = OmoriMessageBox.currentText();
            LOGGER.info("[OMORITEST] said coming back: {}", said == null ? null : said.getString());
            check("TOAST says nothing coming back from the fight", said == null
                    || !said.getString().equals(Component.translatable("headspace.omori.mari.blurry").getString()));
        });
        // OMORI standing in her: never pushed.
        serverCheck(1, "(OMORI stands in the TOAST)", player -> {
            var mari = maris(player).get(0);
            mari.moveTo(player.getX() + 0.2, player.getY(), player.getZ(), mari.getYRot(), 0);
            return true;
        });
        Vec3[] stood = {Vec3.ZERO};
        step(3, () -> stood[0] = mc.player.position());
        step(30, () -> {
            LOGGER.info("[OMORITEST] OMORI in the TOAST moved {}", mc.player.position().distanceTo(stood[0]));
            check("TOAST never pushes OMORI (standing in her it stays put)", mc.player.position().distanceTo(stood[0]) < 0.01);
        });
        // Floating after OMORI: no steps.
        java.util.List<String> toastSteps = new java.util.ArrayList<>();
        boolean[] hearing = {false};
        step(1, () -> {
            hearing[0] = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) -> {
                var sound = event.getOriginalSound();
                if (hearing[0] && sound != null && sound.getLocation().getPath().contains("step") && mc.player != null
                        && mc.player.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) > 2 * 2) {
                    toastSteps.add(sound.getLocation() + " at " + Math.round(sound.getX()) + " " + Math.round(sound.getZ()));
                }
            });
        });
        commands(1, "tp @s 1010.5 -60 1000.5 90 0");
        step(80, () -> {
            hearing[0] = false;
            LOGGER.info("[OMORITEST] steps heard from her: {}", toastSteps);
            check("TOAST floating after OMORI makes no steps", toastSteps.isEmpty());
        });
        serverCheck(1, "...and she did come after it", player -> maris(player).get(0).distanceTo(player) < 4);
        // Its shadow turned with the camera: looked at from the front, then from the side.
        serverCheck(1, "(she stays)", player -> {
            var mari = maris(player).get(0);
            mari.setOwner(null);
            mari.setNoAi(true);
            mari.moveTo(1004.5, -60, 1000.5, 0, 0);
            return true;
        });
        step(10, () -> {
            mc.options.hideGui = true;
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1004.5, -58.4, 997.6), new Vec3(1004.5, -59.6, 1000.5)));
        });
        step(3, () -> screenshot("omoritest_toast_front.png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1007.4, -58.4, 1000.5), new Vec3(1004.5, -59.6, 1000.5))));
        step(3, () -> screenshot("omoritest_toast_side.png"));
        step(0, () -> com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(new Vec3(1006.6, -58.4, 998.4), new Vec3(1004.5, -59.6, 1000.5))));
        step(3, () -> screenshot("omoritest_toast_corner.png"));
        step(0, () -> {
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });
        // No OMORI heart bar over the TOAST (as over a husk there is).
        serverCheck(1, "(a husk by her)", player -> {
            var barHusk = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            barHusk.moveTo(1006.5, -60, 1003.5, 180, 0);
            barHusk.setNoAi(true);
            barHusk.addTag("toastbar");
            player.serverLevel().addFreshEntity(barHusk);
            return true;
        });
        commands(1, "tp @s 1005.5 -60 994.5 0 0");
        step(20, () -> {
            var toast = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(30)).stream().findFirst();
            var barHusk = mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, mc.player.getBoundingBox().inflate(30)).stream().findFirst();
            check("no OMORI heart bar over \"Mari?\" TOAST (there is one over a husk)", toast.isPresent() && barHusk.isPresent()
                    && !com.omori.omorimod.client.EntityOverlays.barOver(toast.get()) && com.omori.omorimod.client.EntityOverlays.barOver(barHusk.get()));
        });
        step(1, () -> screenshot("omoritest_toast_no_bar.png"));
        commands(1, "kill @e[type=husk,tag=toastbar]");
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_wait_hit");
        // "Mari?" waiting for OMORI: seeing it hit, she does as if following it (her glitch, gone, along with it unseen,
        // back next to it after the fight) and follows it from then on; too far away to see it, she keeps waiting.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "time set noon",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(\"Mari?\" waiting, far away)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            if (mari == null) {
                return false;
            }
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            mari.moveTo(1000.5, -60, 1040.5, 180, 0);
            return true;
        });
        net.minecraft.world.entity.monster.Husk[] waitFoe = {null};
        serverCheck(20, "(a monster hits OMORI)", player -> {
            waitFoe[0] = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            waitFoe[0].moveTo(player.getX(), player.getY(), player.getZ() - 2, 0, 0);
            waitFoe[0].setNoAi(true);
            player.serverLevel().addFreshEntity(waitFoe[0]);
            player.invulnerableTime = 0;
            return player.hurt(player.damageSources().mobAttack(waitFoe[0]), 3);
        });
        step(5, () -> { });
        serverCheck(1, "too far to see it: she keeps waiting", player -> {
            var mari = maris(player).get(0);
            return mari.owner() == null && player.getUUID().equals(mari.waitingFor()) && !mari.vanished();
        });
        serverCheck(1, "(she waits near, in sight)", player -> {
            maris(player).get(0).moveTo(1000.5, -60, 1008.5, 180, 0);
            return true;
        });
        step(10, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        serverCheck(1, "(the monster hits OMORI again)", player -> {
            player.invulnerableTime = 0;
            return player.hurt(player.damageSources().mobAttack(waitFoe[0]), 3);
        });
        step(2, () -> screenshot("omoritest_wait_hit_glitch.png"));
        step(3, () -> { });
        serverCheck(1, "seeing OMORI hit: she follows it, faded away, along with it", player -> {
            var mari = maris(player).get(0);
            LOGGER.info("[OMORITEST] waiting mari after the hit: owner {}, vanished {}, at {} (OMORI at {})",
                    mari.owner(), mari.vanished(), mari.position(), player.position());
            return player.getUUID().equals(mari.owner()) && mari.vanished() && mari.distanceTo(player) < 1;
        });
        step(1, () -> screenshot("omoritest_wait_hit_gone.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(the monster gone)", player -> {
            waitFoe[0].discard();
            return true;
        });
        step(415, () -> { });
        serverCheck(1, "the fight over: back next to OMORI, following it", player -> {
            var mari = maris(player).get(0);
            return !mari.vanished() && player.getUUID().equals(mari.owner()) && mari.distanceTo(player) < 4;
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(20, () -> screenshot("omoritest_wait_hit_back.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_rejoin");
        // OMORI leaves the game and joins again: 5 s later she is back, "Mari joined the game" in its chat.
        java.util.List<Component> chat = new java.util.ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientChatReceivedEvent event) -> chat.add(event.getMessage())));
        commands(1, "class @s omori", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(\"Mari?\" following)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        serverCheck(20, "OMORI leaves: she goes; joins again", player -> {
            chat.clear();
            com.omori.omorimod.headspace.MariStory.onLogout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
            com.omori.omorimod.headspace.MariStory.onLogin(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
            return maris(player).isEmpty();
        });
        step(90, () -> check("...not yet after 4.5 s", chat.stream().noneMatch(OmoriTestMod::mariJoined)));
        step(25, () -> check("back after 5 s: \"Mari joined the game\"", chat.stream().anyMatch(OmoriTestMod::mariJoined)));
        step(1, () -> screenshot("omoritest_rejoin_chat.png"));
        serverCheck(1, "...and she is there", player -> maris(player).size() == 1);
        // Joining again inside WHITE SPACE: she doesn't come back there, only 5 s after OMORI is out of it.
        step(1, chat::clear);
        serverCheck(1, "(OMORI leaves again; joins again in WHITE SPACE)", player -> {
            com.omori.omorimod.headspace.MariStory.onLogout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
            WhiteSpace.send(player);
            com.omori.omorimod.headspace.MariStory.onLogin(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
            return true;
        });
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(130, () -> check("in WHITE SPACE: she doesn't come back", chat.stream().noneMatch(OmoriTestMod::mariJoined)));
        serverCheck(1, "...nor is she there", player -> WhiteSpace.isIn(player.level()) && maris(player).isEmpty());
        serverCheck(1, "(out of WHITE SPACE)", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });
        step(80, () -> check("...not yet right after it is out", chat.stream().noneMatch(OmoriTestMod::mariJoined)));
        step(45, () -> check("...back 5 s after it is out: \"Mari joined the game\"", chat.stream().anyMatch(OmoriTestMod::mariJoined)));
        serverCheck(1, "...and she is there, out of WHITE SPACE", player -> !WhiteSpace.isIn(player.level()) && maris(player).size() == 1);
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("mari_faces");
        // "Mari?"'s glitched face over her lines (the one for each line), her name with it; her choices left of it.
        commands(1, "class @s omori", "gamemode survival", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(92, 30, 30, 1, 180, 10));
        step(40, () -> { });
        for (String key : new String[]{"mari.line.2", "mari.angry.2"}) {
            step(1, () -> com.omori.omorimod.client.OmoriMessageBox.show(Component.literal("MARI?"),
                    Component.translatable("headspace.omori." + key)));
            step(45, () -> screenshot("omoritest_face_" + key.replace('.', '_') + ".png"));
        }
        step(1, () -> check("a line of hers has her face", com.omori.omorimod.client.MariFaces.of(
                Component.translatable("headspace.omori.mari.line.2")) != null));
        step(1, () -> check("...narration has none", com.omori.omorimod.client.MariFaces.of(
                Component.translatable("headspace.omori.mari.follows")) == null));
        serverCheck(1, "(talked to)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            mari.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(40, () -> screenshot("omoritest_face_ask.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(gone for good, for the next tests)", player -> {
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("plot_armor");
        // PLOT ARMOR: a lethal blow leaves OMORI at 1 ("did not succumb", its face, the badge empty), nothing takes it
        // lower for 3 s, it comes back out of combat. Without it: no death; on its knees, the WHITE DOOR, the red
        // hands, WHITE SPACE (HEART, JUICE full, NEUTRAL), part of its things and EXP dropped (never the knife, this
        // mod's things last), WHITE SPACE's way back after its arrival (skipped), not for OMORI itself (its own way out
        // of WHITE SPACE takes it back where it fell).
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "kill @e[type=item,distance=..30]",
                "kill @e[type=experience_orb,distance=..30]");
        serverCheck(20, "(config: back after 2 s, half the EXP and things, door open 8 s)", player -> {
            com.omori.omorimod.battle.OmoriBattle.endCombatForTests(player);
            com.omori.omorimod.battle.DefeatConfig.setForTests(2, "50%", "50%", 8);
            com.omori.omorimod.battle.DefeatConfig.setRecoveryForTests(50, 50);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            return true;
        });
        step(2, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(5, "a lethal blow: 1 HEART left, PLOT ARMOR used", player -> {
            player.setHealth(10);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            LOGGER.info("[OMORITEST] after the blow {} ready {} defeated {}", player.getHealth(),
                    com.omori.omorimod.battle.PlotArmor.ready(player), com.omori.omorimod.battle.OmoriDefeat.active(player));
            return player.getHealth() == 1 && !com.omori.omorimod.battle.PlotArmor.ready(player) && !com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        step(3, () -> check("its heart drops off, falling down the screen", com.omori.omorimod.client.PlotArmorClient.falling()));
        step(1, () -> screenshot("omoritest_plot_armor_fall_0.png"));
        step(5, () -> screenshot("omoritest_plot_armor_fall_1.png"));
        step(5, () -> screenshot("omoritest_plot_armor_fall_2.png"));
        step(11, () -> check("\"OMORI did not succumb.\", its face", com.omori.omorimod.client.PlotArmorClient.justSaved()
                && com.omori.omorimod.client.OmoriMessageBox.currentText() != null
                && com.omori.omorimod.client.OmoriMessageBox.currentText().getContents() instanceof TranslatableContents t
                && t.getKey().equals("battle.omori.did_not_succumb")));
        step(1, () -> screenshot("omoritest_plot_armor_saved.png"));
        serverCheck(1, "for 3 s, nothing takes it below 1", player -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            return player.getHealth() == 1 && !com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        step(1, () -> check("the badge: used", !com.omori.omorimod.client.PlotArmorClient.ready()));
        step(70, () -> check("out of combat 2 s: back", com.omori.omorimod.client.PlotArmorClient.ready()));
        step(3, () -> screenshot("omoritest_plot_armor_back.png"));
        serverCheck(1, "(its things, its EXP; PLOT ARMOR used again)", player -> {
            for (int i = 1; i < 36; i++) player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            player.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 64));
            player.getInventory().setItem(2, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 10));
            player.getInventory().setItem(3, new net.minecraft.world.item.ItemStack(com.omori.omorimod.pocket.PocketItem.TOFU.item(), 5));
            com.omori.omorimod.exp.OmoriExp.setTotalAndSync(player, com.omori.omorimod.exp.OmoriLevels.totalFor(3) + 40);
            // (Not back before the next blow.)
            com.omori.omorimod.battle.DefeatConfig.setForTests(600, "50%", "50%", 8);
            player.setHealth(10);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            return player.getHealth() == 1 && !com.omori.omorimod.battle.PlotArmor.ready(player);
        });
        int[] expBefore = {0};
        // (Looking 40 degrees off the way its body faces: its door comes the way its body faces, as its client shows it, not
        // where it looks.)
        float[] facing = {0, 0};
        step(1, () -> mc.player.setYRot(mc.player.getYRot() + 40));
        serverCheck(100, "no PLOT ARMOR: no death, taken", player -> {
            expBefore[0] = com.omori.omorimod.exp.OmoriExp.getTotal(player);
            facing[0] = Minecraft.getInstance().player.yBodyRot;
            facing[1] = player.getYRot();
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            return player.isAlive() && player.getHealth() == 1 && com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        serverCheck(1, "...half its things dropped, Minecraft's first (40 of 79), the knife and its TOFU kept; the EXP of its level lost",
                player -> {
                    int dropped = player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6)).stream()
                            .mapToInt(item -> item.getItem().getCount()).sum();
                    int tofu = player.getInventory().countItem(com.omori.omorimod.pocket.PocketItem.TOFU.item());
                    int exp = com.omori.omorimod.exp.OmoriExp.getTotal(player);
                    long orbs = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class,
                            player.getBoundingBox().inflate(6)).size();
                    LOGGER.info("[OMORITEST] dropped {} tofu kept {} knife {} exp {} -> {} orbs {}", dropped, tofu, knifeOk(player),
                            expBefore[0], exp, orbs);
                    return dropped == 40 && tofu == 5 && knifeOk(player) && exp == expBefore[0] - 40 && orbs > 0;
                });
        serverCheck(1, "...the WHITE DOOR coming, at least 5 blocks away, before it the way its body faces (not where it looks)", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(12));
            LOGGER.info("[OMORITEST] doors {}", doors.stream().map(d -> d.position() + " " + d.distanceTo(player)).toList());
            if (doors.size() != 1) return false;
            Vec3 to = doors.get(0).position().subtract(player.position());
            float doorYaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            LOGGER.info("[OMORITEST] door at {} degrees; body {}, looking {}", doorYaw, facing[0], facing[1]);
            return doors.get(0).distanceTo(player) >= 4.99 && Math.abs(net.minecraft.util.Mth.wrapDegrees(doorYaw - facing[0])) < 15
                    && Math.abs(net.minecraft.util.Mth.wrapDegrees(facing[1] - facing[0])) > 30;
        });
        serverCheck(1, "...the EXP it lost doesn't fly to it while it is taken (no orb follows it)", player -> {
            var orbs = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, player.getBoundingBox().inflate(8));
            long following = orbs.stream().filter(orb -> orbFollows(orb) == player).count();
            LOGGER.info("[OMORITEST] orbs round it {}, following it {}", orbs.size(), following);
            return !orbs.isEmpty() && following == 0;
        });
        step(5, () -> check("its own view: the defeat's screen; its client's orbs not following it either",
                mc.screen instanceof com.omori.omorimod.client.DefeatScreen && mc.level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class,
                        mc.player.getBoundingBox().inflate(8)).stream().noneMatch(orb -> orbFollows(orb) == mc.player)));
        step(1, () -> screenshot("omoritest_defeat_0_knees.png"));
        serverCheck(1, "nothing hurts it meanwhile (its JUICE down to 2)", player -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            com.omori.omorimod.juice.JuiceUtil.setAndSync(player, com.omori.omorimod.juice.JuiceUtil.get(player).withCurrent(2));
            return player.getHealth() == 1 && com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        step(22, () -> screenshot("omoritest_defeat_1_door.png"));
        step(10, () -> screenshot("omoritest_defeat_2_open.png"));
        step(10, () -> screenshot("omoritest_defeat_3_hands.png"));
        step(7, () -> screenshot("omoritest_defeat_4_dragged.png"));
        step(7, () -> screenshot("omoritest_defeat_5_dragged.png"));
        step(8, () -> screenshot("omoritest_defeat_6_in.png"));
        step(25, () -> { });
        serverCheck(1, "WHITE SPACE: the room's middle, HEART back to 50%, JUICE 50% more (escapeRecoveryPercent), NEUTRAL", player -> {
            var juice = com.omori.omorimod.juice.JuiceUtil.get(player);
            LOGGER.info("[OMORITEST] arrived {} at {} health {} / {} juice {} emotion {}", player.level().dimension().location(), player.position(),
                    player.getHealth(), player.getMaxHealth(), juice, EmotionUtil.get(player));
            return WhiteSpace.isIn(player.level()) && player.position().distanceTo(WhiteSpace.SPAWN) < 1
                    && player.getHealth() == Math.max(1, Math.round(player.getMaxHealth() * 0.5))
                    && juice.current() == Math.min(juice.max(), 2 + (int) Math.round(juice.max() * 0.5))
                    && EmotionUtil.get(player) == com.omori.omorimod.emotion.Emotion.NEUTRAL;
        });
        step(30, () -> check("its arrival plays (with its skip button)", mc.screen instanceof WhiteSpaceIntroScreen));
        step(1, () -> screenshot("omoritest_defeat_7_arrival_skip.png"));
        step(1, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(50, () -> { });
        Vec3[] exitAt = {Vec3.ZERO};
        serverCheck(1, "arrival over: the way back, 4 to 10 blocks from the middle", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(14));
            LOGGER.info("[OMORITEST] ways back {}", doors.stream().map(d -> d.position() + " " + d.position().distanceTo(WhiteSpace.SPAWN)).toList());
            if (doors.size() != 1) return false;
            exitAt[0] = doors.get(0).front(0.25);
            double d = doors.get(0).position().distanceTo(WhiteSpace.SPAWN);
            Vec3 to = doors.get(0).position().subtract(player.position());
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 5);
            // (Set at 4 to 10 blocks, then on its block's middle: up to 0.71 more or less.)
            return d >= 3.25 && d <= 10.75;
        });
        step(20, () -> screenshot("omoritest_defeat_8_way_back.png"));
        serverCheck(1, "(walking into it)", player -> {
            player.connection.teleport(exitAt[0].x, player.getY(), exitAt[0].z, player.getYRot(), 0);
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...not for OMORI itself (still in WHITE SPACE); for anyone else", player -> wayBackOnlyForOthers(player));
        serverCheck(1, "(its own way out of WHITE SPACE)", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...back where it fell", player -> {
            LOGGER.info("[OMORITEST] back at {} in {}", player.position(), player.level().dimension().location());
            return player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                    && player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 12;
        });
        step(5, () -> screenshot("omoritest_defeat_9_back.png"));
        // The first arrival's camera coming down: the bulb's string seen from afar, no bounce at the end.
        serverCheck(20, "(first arrival again)", player -> {
            var p = player.getData(com.omori.omorimod.ModAttachments.WHITE_SPACE_PROGRESS);
            player.setData(com.omori.omorimod.ModAttachments.WHITE_SPACE_PROGRESS,
                    new com.omori.omorimod.whitespace.WhiteSpaceProgress(false, p.looked(), p.knifeFallen(), p.knifeFound(), p.meows(), p.leftByDoor()));
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });
        step(20, () -> WhiteSpaceIntroScreen.speed = 10);
        serverCheck(1, "(to WHITE SPACE)", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.send(player);
            return true;
        });
        step(168, () -> screenshot("omoritest_pan_string_far.png"));
        step(4, () -> screenshot("omoritest_pan_string_far_2.png"));
        // From 2 to 8 ticks after it is back (the camera as drawn then): never off its eyes (a bounce would be up to 1.6).
        double[] eyeGap = {-1};
        int[] since = {-1};
        for (int i = 0; i < 400; i++) {
            step(1, () -> {
                if (since[0] < 0 && !(mc.screen instanceof WhiteSpaceIntroScreen) && !WhiteSpaceCameraPan.panning()) {
                    since[0] = 0;
                } else if (since[0] >= 0 && since[0] < 9 && mc.player != null) {
                    since[0]++;
                    if (since[0] >= 2) {
                        double gap = Math.abs(mc.gameRenderer.getMainCamera().getPosition().y - mc.player.getEyeY());
                        eyeGap[0] = Math.max(eyeGap[0], gap);
                        LOGGER.info("[OMORITEST] camera back +{}: {} from the eyes", since[0], gap);
                    }
                }
            });
        }
        step(1, () -> check("the camera back in its eyes, no bounce", eyeGap[0] >= 0 && eyeGap[0] < 0.05));
        step(1, () -> WhiteSpaceIntroScreen.speed = 1);
        serverCheck(1, "(defaults back)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(20, "10%", "25%", 20);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });

        section("defeat_void");
        // /kill doesn't kill an OMORI either (PLOT ARMOR or not): taken back to WHITE SPACE the same way. Falling into the
        // void: its WHITE DOOR shows up at once lying under it, ahead the way it was going, OMORI falls into it (arms up),
        // WHITE SPACE; its things dropped where it last stood, and leaving WHITE SPACE takes it there. Its "Mari?" never
        // goes along (faded meanwhile, then waiting at her picnic). The lying door's countdown lies flat, read from above
        // whichever way one looks down at it.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "kill @e[type=item,distance=..30]",
                "kill @e[type=experience_orb,distance=..30]");
        serverCheck(20, "(config: nothing lost, door open 8 s; PLOT ARMOR ready)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(600, "0", "0", 8);
            com.omori.omorimod.battle.DefeatConfig.setRecoveryForTests(50, 50);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            return com.omori.omorimod.battle.PlotArmor.ready(player);
        });
        serverCheck(1, "(\"Mari?\" following; her picnic's chunk loaded, to see her there)", player -> {
            forcePicnicChunk(player, true);
            return com.omori.omorimod.headspace.MariStory.summonFor(player) != null;
        });
        step(40, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        commands(1, "kill @s");
        serverCheck(5, "/kill: no death, taken (its PLOT ARMOR untouched)", player -> {
            LOGGER.info("[OMORITEST] after /kill alive {} health {} taken {}", player.isAlive(), player.getHealth(),
                    com.omori.omorimod.battle.OmoriDefeat.active(player));
            return player.isAlive() && player.getHealth() >= 1 && com.omori.omorimod.battle.OmoriDefeat.active(player)
                    && com.omori.omorimod.battle.PlotArmor.ready(player);
        });
        step(5, () -> check("...its defeat's screen, no death screen", mc.screen instanceof com.omori.omorimod.client.DefeatScreen));
        serverCheck(1, "...\"Mari?\" fades away meanwhile", player -> maris(player).size() == 1 && maris(player).get(0).vanished());
        step(1, () -> screenshot("omoritest_kill_0.png"));
        // (No skipping it: only WHITE SPACE's welcome can be skipped.)
        serverCheck(100, "...in WHITE SPACE", player -> WhiteSpace.isIn(player.level()) && !com.omori.omorimod.battle.OmoriDefeat.active(player));
        serverCheck(5, "...without \"Mari?\": she waits at her picnic", player -> {
            var forest = player.server.getLevel(com.omori.omorimod.headspace.Headspace.LEVEL);
            boolean waits = forest != null && !forest.getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(),
                    m -> player.getUUID().equals(m.waitingFor())).isEmpty();
            LOGGER.info("[OMORITEST] maris in WHITE SPACE {}, waiting in the forest {}", maris(player).size(), waits);
            forcePicnicChunk(player, false);
            return maris(player).isEmpty() && waits;
        });
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        // Into the void: it stands on the ground a while (where its things will go), then off the world's bottom, going east.
        commands(20, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 0", "kill @e[type=item,distance=..30]");
        serverCheck(20, "(its things: 10 dirt, half of them lost)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(600, "0", "50%", 8);
            for (int i = 1; i < 36; i++) player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            player.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, 10));
            return player.onGround();
        });
        step(1, () -> mc.gui.getChat().clearMessages(false));
        // The camera each frame while it falls (smooth: no frames standing still between ticks' jumps).
        List<Vec3> fallCamera = new ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.RenderLevelStageEvent event) -> {
                    var s = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
                    if (event.getStage() == net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY && s != null && s.fall()
                            && mc.screen instanceof com.omori.omorimod.client.DefeatScreen) {
                        fallCamera.add(event.getCamera().getPosition());
                    }
                }));
        commands(3, "execute in minecraft:overworld run tp @s 1000.5 -66 1000.5 -90 40");
        step(3, () -> mc.player.setDeltaMovement(0.3, 0, 0));
        // Its height each tick while it falls to its door (never slowed down: it drops more each tick).
        List<Double> fallHeights = new ArrayList<>();
        // How far off over its door (sideways) it is each tick while it falls to it: never (whatever way it was going).
        double[] offDoor = {0};
        long[] fell = {-1, -1};
        Vec3[] fellFrom = {Vec3.ZERO};
        int[] shot = {0};
        int[] shots = {2, 9, 16, 22, 27, 31, 36};
        for (int i = 0; i < 90; i++) {
            step(1, () -> {
                withServerPlayer(player -> {
                    long start = com.omori.omorimod.battle.OmoriDefeat.startedAt(player);
                    fell[1] = start < 0 ? -1 : player.level().getGameTime() - start;
                    if (start < 0 || fell[0] >= 0) {
                        return;
                    }
                    fell[0] = start;
                    fellFrom[0] = player.position();
                    var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class,
                            player.getBoundingBox().inflate(8, 64, 8), com.omori.omorimod.battle.WhiteDoorEntity::lying);
                    var dropped = player.serverLevel().getEntitiesOfClass(ItemEntity.class,
                            new net.minecraft.world.phys.AABB(1000.5, -60, 1000.5, 1000.5, -60, 1000.5).inflate(3));
                    int count = dropped.stream().mapToInt(item -> item.getItem().getCount()).sum();
                    LOGGER.info("[OMORITEST] fell from {} doors {} dropped at the ground {}", player.position(),
                            doors.stream().map(d -> d.position() + " lying " + d.lying() + " yaw " + d.getYRot()).toList(), count);
                    boolean ok = doors.size() == 1 && doors.get(0).lying() && doors.get(0).getY() < player.getY() - 5
                            && Math.abs(doors.get(0).getX() - player.getX()) < 0.5 && Math.abs(doors.get(0).getZ() - player.getZ()) < 0.5;
                    if (!ok) failures++;
                    LOGGER.info("[OMORITEST] {} into the void: taken, its door lying right under it", ok ? "PASS" : "FAIL");
                    boolean things = count == 5 && player.getInventory().countItem(net.minecraft.world.item.Items.DIRT) == 5;
                    if (!things) failures++;
                    LOGGER.info("[OMORITEST] {} ...half its things dropped where it last stood", things ? "PASS" : "FAIL");
                });
                var falling = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
                if (falling != null && falling.fall() && mc.player.getY() > falling.door().y) {
                    if (fell[1] >= 3) {
                        offDoor[0] = Math.max(offDoor[0], Math.hypot(mc.player.getX() - falling.door().x, mc.player.getZ() - falling.door().z));
                    }
                    fallHeights.add(mc.player.getY());
                }
                if (fell[1] >= 1 && fell[1] < 3) {
                    var s = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
                    check("...falling, as its client sees it; its defeat's screen", s != null && s.fall()
                            && mc.screen instanceof com.omori.omorimod.client.DefeatScreen);
                }
                if (shot[0] < shots.length && fell[1] >= shots[shot[0]]) {
                    screenshot("omoritest_void_" + shot[0] + "_t" + fell[1] + ".png");
                    shot[0]++;
                }
            });
        }
        step(1, () -> {
            // (Its first frames and the last ones, the camera standing over the doorway, left out.)
            List<Double> moves = new ArrayList<>();
            for (int i = 4; i + 1 < fallCamera.size() * 3 / 4; i++) moves.add(fallCamera.get(i + 1).distanceTo(fallCamera.get(i)));
            // A stutter: a frame hardly moving next to one that jumps.
            int still = 0;
            for (int i = 1; i + 1 < moves.size(); i++) {
                if (moves.get(i) < 0.3 * Math.max(moves.get(i - 1), moves.get(i + 1))) still++;
            }
            LOGGER.info("[OMORITEST] fall camera: {} frames, {} steps, {} stuck", fallCamera.size(), moves.size(), still);
            check("the camera follows the fall smoothly", moves.size() >= 10 && still <= moves.size() / 10);
            boolean faster = fallHeights.size() >= 6;
            for (int i = 0; i + 2 < fallHeights.size(); i++) {
                double drop = fallHeights.get(i) - fallHeights.get(i + 1), next = fallHeights.get(i + 1) - fallHeights.get(i + 2);
                faster &= next >= drop - 0.02;
            }
            LOGGER.info("[OMORITEST] fall heights {}", fallHeights);
            check("...never slowed down on its way to its door: faster and faster", faster);
            LOGGER.info("[OMORITEST] fall: at most {} off over its door", offDoor[0]);
            check("...straight down into its door, not going on the way it was going", offDoor[0] < 0.3);
        });
        serverCheck(1, "...fallen into its door: WHITE SPACE, HEART back to 50% (escapeRecoveryPercent)", player -> {
            LOGGER.info("[OMORITEST] after the fall {} at {} health {} / {}", player.level().dimension().location(), player.position(),
                    player.getHealth(), player.getMaxHealth());
            return fell[0] >= 0 && WhiteSpace.isIn(player.level()) && player.getHealth() == Math.max(1, Math.round(player.getMaxHealth() * 0.5))
                    && !com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(50, () -> { });
        Vec3[] voidExit = {Vec3.ZERO, Vec3.ZERO};
        int[] wayBackId = {-1};
        serverCheck(1, "(the way back)", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(14));
            if (doors.size() != 1) return false;
            voidExit[0] = doors.get(0).front(0.25);
            voidExit[1] = doors.get(0).front(2.4);
            wayBackId[0] = doors.get(0).getId();
            return true;
        });
        // Coming near it: SOMETHING in its doorway (for this OMORI only), the camera shaking; shoved away.
        serverCheck(1, "(near it, facing it)", player -> {
            Vec3 to = voidExit[0].subtract(voidExit[1]);
            player.connection.teleport(voidExit[1].x, player.getY(), voidExit[1].z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 0);
            return true;
        });
        step(4, () -> {
            check("...SOMETHING in its doorway", com.omori.omorimod.client.SomethingAtDoor.showing(wayBackId[0]));
            screenshot("omoritest_void_something.png");
        });
        serverCheck(10, "...shoved away from it", player -> {
            LOGGER.info("[OMORITEST] {} from the way back after the shove", player.position().distanceTo(voidExit[0]));
            return player.position().distanceTo(voidExit[0]) > 2.9;
        });
        serverCheck(1, "(walking into it)", player -> {
            player.connection.teleport(voidExit[0].x, player.getY(), voidExit[0].z, player.getYRot(), 0);
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...not for OMORI itself (still in WHITE SPACE); for anyone else", player -> wayBackOnlyForOthers(player));
        serverCheck(1, "(its own way out of WHITE SPACE)", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });
        step(20, () -> { });
        serverCheck(1, "...back where it last stood, not in the void", player -> {
            LOGGER.info("[OMORITEST] back at {} in {}", player.position(), player.level().dimension().location());
            return player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                    && player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 2;
        });
        // A lying door, looked down at from two sides: its countdown flat past its top end, the right way up for each.
        commands(1, "gamemode spectator");
        serverCheck(1, "(a lying door on the ground)", player -> {
            var door = com.omori.omorimod.hangman.ModEntities.WHITE_DOOR.get().create(player.serverLevel());
            if (door == null) return false;
            long now = player.serverLevel().getGameTime();
            door.setLying(true);
            door.moveTo(1000.5, -59.95, 1004.5, 0, 0);
            door.schedule(now, now + 2, now + 400);
            player.serverLevel().addFreshEntity(door);
            return true;
        });
        commands(1, "tp @s 1000.5 -56 1001.5 0 52");
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(35, () -> screenshot("omoritest_void_door_top_a.png"));
        commands(1, "tp @s 997.5 -56 1005.5 -90 52");
        step(5, () -> mc.gui.getChat().clearMessages(false));
        step(5, () -> screenshot("omoritest_void_door_top_b.png"));
        commands(1, "kill @e[type=omori:white_door]", "gamemode survival", "tp @s 1000.5 -60 1000.5 0 0",
                "kill @e[type=item,distance=..30]");
        serverCheck(1, "(defaults back)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(20, "10%", "25%", 20);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            com.omori.omorimod.headspace.MariStory.reset(player);
            return true;
        });

        section("defeat_anywhere");
        // Taken wherever it is: walled in with no room for its door anywhere about it, its door still comes (and its
        // red hand); off its feet (mid-jump, up in the air), it comes down to the ground under it first, not frozen there.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "execute in minecraft:overworld run fill 1020 -61 1020 1040 -54 1040 glass",
                "execute in minecraft:overworld run fill 1030 -60 1030 1030 -58 1030 air",
                "execute in minecraft:overworld run tp @s 1030.5 -60 1030.5 0 0", "kill @e[type=item,distance=..30]");
        serverCheck(20, "(config: nothing lost, door open 8 s; walled in glass, no room for a door anywhere about it)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(600, "0", "0", 8);
            return player.blockPosition().equals(new net.minecraft.core.BlockPos(1030, -60, 1030));
        });
        commands(1, "kill @s");
        serverCheck(3, "walled in: its WHITE DOOR comes all the same", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(12));
            LOGGER.info("[OMORITEST] walled in: doors {}", doors.stream().map(d -> d.position() + " " + d.distanceTo(player)).toList());
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && doors.size() == 1 && doors.get(0).distanceTo(player) >= 4.99;
        });
        step(2, () -> {
            var s = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
            check("...seen with its door (its red hand will reach out)", s != null && s.hasDoor());
        });
        step(50, () -> screenshot("omoritest_defeat_walled_hand.png"));
        serverCheck(60, "...in WHITE SPACE", player -> WhiteSpace.isIn(player.level()) && !com.omori.omorimod.battle.OmoriDefeat.active(player));
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        commands(20, "kill @e[type=omori:white_door]", "execute in minecraft:overworld run tp @s 1050.5 -60 1050.5 0 0");
        // (Back where its chunks are loaded: the glass gone.)
        commands(20, "fill 1020 -60 1020 1040 -54 1040 air", "fill 1020 -61 1020 1040 -61 1040 grass_block");
        // Up in the air, then taken.
        commands(20, "tp @s 1050.5 -53 1050.5 0 0");
        commands(1, "kill @s");
        double[] takenAt = {0};
        serverCheck(1, "(taken up in the air)", player -> {
            takenAt[0] = player.getY();
            LOGGER.info("[OMORITEST] taken at {}", player.position());
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && player.getY() > -56;
        });
        step(3, () -> {
            var s = mc.player == null ? null : com.omori.omorimod.client.DefeatClient.of(mc.player);
            check("...where it all happens: the ground under it", s != null && Math.abs(s.origin().y - (-60)) < 0.01 && s.hasDoor());
        });
        serverCheck(30, "...it comes down to the ground, not frozen up there", player -> {
            LOGGER.info("[OMORITEST] taken in the air: now at {} (was {})", player.position(), takenAt[0]);
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && player.getY() < -59.9;
        });
        step(5, () -> screenshot("omoritest_defeat_air_landed.png"));
        serverCheck(80, "...in WHITE SPACE", player -> WhiteSpace.isIn(player.level()) && !com.omori.omorimod.battle.OmoriDefeat.active(player));
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        commands(20, "kill @e[type=omori:white_door]", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(1, "(defaults back)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(20, "10%", "25%", 20);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            return true;
        });

        section("escape_poses");
        // OMORI's defeats, its limbs bending at the knee and elbow (BentLimbs), each held at its moments (as the server
        // would tell it, on the player itself), seen from its side and from before it a little to the side; its knife in
        // its hand on its forearm.
        commands(1, "class @s omori", "gamemode creative", "effect clear @s", "emotion @s neutral", "time set noon",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "item replace entity @s weapon.mainhand with omori:shiny_knife");
        step(20, () -> mc.options.hideGui = true);
        // Its left hand and the red hand get there together, at GRAB: neither waits for the other.
        step(0, () -> {
            float grab = com.omori.omorimod.battle.OmoriDefeat.GRAB;
            boolean together = com.omori.omorimod.client.DefeatClient.reach(grab) >= 1 && com.omori.omorimod.client.DefeatClient.handsOut(grab) >= 1;
            for (float at = grab - 6; at < grab - 0.01F; at += 0.25F) {
                together &= com.omori.omorimod.client.DefeatClient.reach(at) < 0.999F && com.omori.omorimod.client.DefeatClient.handsOut(at) < 0.999F;
            }
            check("escape: OMORI's hand and the red hand get there together (no waiting)", together);
        });
        // Taken where it fell, by its numbers alone (client/DefeatMotion's poses and DefeatClient's way to its door,
        // whatever the game draws of them).
        step(0, () -> {
            var taken = com.omori.omorimod.client.DefeatClient.TAKEN;
            float grab = com.omori.omorimod.battle.OmoriDefeat.GRAB, handsOut = com.omori.omorimod.battle.OmoriDefeat.HANDS_OUT;
            float[] v = new float[com.omori.omorimod.client.FollowUpMotion.CHANNELS];
            // On its hands and knees its hands stay on the floor, where they came down, until it pushes itself back up
            // off them (shortly before the red hand comes out). (With its chest up a little more as it looked at its door
            // they were 2 px over the floor: arms no longer than that.)
            taken.sample(12, true, v);
            org.joml.Vector3f[] cameDown = {com.omori.omorimod.client.DefeatMotion.hand(v, true), com.omori.omorimod.client.DefeatMotion.hand(v, false)};
            float high = 0, astray = 0;
            for (float at = 12; at <= handsOut - 10; at += 0.25F) {
                taken.sample(at, true, v);
                for (int side = 0; side < 2; side++) {
                    org.joml.Vector3f hand = com.omori.omorimod.client.DefeatMotion.hand(v, side == 0);
                    high = Math.max(high, hand.y);
                    astray = Math.max(astray, (float) Math.hypot(hand.x - cameDown[side].x, hand.z - cameDown[side].z));
                }
            }
            LOGGER.info("[OMORITEST] escape: on its hands and knees, its hands at most {} px over the floor, {} px from where they came down", high, astray);
            check("escape: on its hands and knees its hands stay on the floor where they came down (at most 1.2 px over it, 0.6 px astray)",
                    high <= 1.2F && astray <= 0.6F);
            // Nothing of it jumps from one moment to the next, down to the floor and back up to the red hand: its hands
            // (the fastest of it: thrown down at the floor, 2.2 px in a quarter of a tick) never more than 3 px in one.
            float jump = 0;
            taken.sample(0, true, v);
            org.joml.Vector3f[] was = {com.omori.omorimod.client.DefeatMotion.hand(v, true), com.omori.omorimod.client.DefeatMotion.hand(v, false)};
            for (float at = 0.25F; at <= grab; at += 0.25F) {
                taken.sample(at, true, v);
                for (int side = 0; side < 2; side++) {
                    org.joml.Vector3f hand = com.omori.omorimod.client.DefeatMotion.hand(v, side == 0);
                    jump = Math.max(jump, hand.distance(was[side]));
                    was[side] = hand;
                }
            }
            LOGGER.info("[OMORITEST] escape: its hands at most {} px in a quarter of a tick, up to the red hand", jump);
            check("escape: no jump in it, down to the floor and up to the red hand (its hands at most 3 px in a quarter of a tick)", jump > 0.5F && jump <= 3);
            // Up off its hands onto its heels in one go (the user's "un pequeño movimiento hacia delante y atras que hace
            // omori al levantar la manos del suelo y ponerse de rodillas, podrias cambiar eso?"): from as its hands leave
            // the floor until its left hand goes out to the red hand, nothing of it comes forward again once it has been
            // further back (its chest did by 0.14 rad, the top of its head by 2.6 px, its hands by 2 px out before where
            // they had been on the floor), its head never nods back down (it did by 0.19 rad); and never is all of it
            // still on the way (the user's "que no haya un intervalo en el que omori se queda quieto").
            String[] parts = {"chest", "hips", "top of its head", "left hand", "right hand", "head"};
            float[] least = new float[parts.length], again = new float[parts.length];
            java.util.Arrays.fill(least, Float.MAX_VALUE);
            float[] before = null;
            float still = 0, stillest = 0;
            for (float at = handsOut - 9.6F; at <= grab - taken.reaching + 0.001F; at += 0.125F) {
                taken.sample(at, true, v);
                float[] now = {v[com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH], com.omori.omorimod.client.DefeatMotion.hips(v).z,
                        com.omori.omorimod.client.DefeatMotion.crown(v).z, com.omori.omorimod.client.DefeatMotion.hand(v, true).z,
                        com.omori.omorimod.client.DefeatMotion.hand(v, false).z, v[com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH]};
                boolean moves = before == null;
                for (int i = 0; i < now.length; i++) {
                    least[i] = Math.min(least[i], now[i]);
                    again[i] = Math.max(again[i], now[i] - least[i]);
                    moves |= before != null && Math.abs(now[i] - before[i]) > (i == 0 || i == 5 ? 0.0015F : 0.03F);
                }
                still = moves ? 0 : still + 0.125F;
                stillest = Math.max(stillest, still);
                before = now;
            }
            LOGGER.info("[OMORITEST] escape: up onto its heels, forward again at most: its chest {} rad, its hips {} px, the top of its head {} px, its hands {} {} px, its head down again {} rad; still for {} ticks at most",
                    again[0], again[1], again[2], again[3], again[4], again[5], stillest);
            check("escape: up off its hands onto its heels in one go: nothing of it forward again (its chest and its head within 0.01 rad, its hips, the top of its head and its hands within 0.25 px), never all still for a tick",
                    again[0] <= 0.01F && again[5] <= 0.01F && again[1] <= 0.25F && again[2] <= 0.25F && again[3] <= 0.25F && again[4] <= 0.25F && stillest < 1);
            // In the red hand, its left hand goes level and straight at its door, never back: never behind where it had got
            // to by more than what no eye sees (a quarter of a pixel; between two of its poses, taut in the half tick before
            // all of it goes, it is under a fifth of one behind: 0.18).
            taken.sample(grab, true, v);
            org.joml.Vector3f taking = com.omori.omorimod.client.DefeatMotion.hand(v, true);
            float off = 0, back = 0, furthest = taking.z;
            for (float at = grab; at <= grab + 6; at += 0.125F) {
                taken.sample(at, true, v);
                org.joml.Vector3f hand = com.omori.omorimod.client.DefeatMotion.hand(v, true);
                off = Math.max(off, Math.max(Math.abs(hand.x - taking.x), Math.abs(hand.y - taking.y)));
                furthest = Math.max(furthest, hand.z);
                back = Math.max(back, furthest - hand.z);
            }
            LOGGER.info("[OMORITEST] escape: yanked, its left hand at most {} px off its line, {} px behind where it had got to; {} blocks before it, flown",
                    off, back, taken.flown);
            check("escape: yanked, its left hand goes level and straight at its door (within 0.5 px), never back (a quarter of a pixel at the most); flown, 1.5 to 2.2 blocks before it",
                    off <= 0.5F && back <= 0.25F && taken.flown >= 1.5F && taken.flown <= 2.2F);
            // The yank's way, its door 5, 6 or 9 blocks from it: nowhere until it is off the floor (two ticks after it is
            // taken: its arm and its chest go first); then as fast at its first moment as the yank always was (twice the
            // way to where its hand is at its door, in the yank's own 5.6 ticks: within a tenth), never back, never under
            // half that (it slowed to a stop before its door); and all of it in through its doorway within 7 ticks of
            // being taken, whatever the way (it was gone at once, 1.9 blocks before it, no more than its hand in).
            boolean way = true;
            for (double gap : new double[]{5, 6, 9}) {
                var s = new com.omori.omorimod.client.DefeatClient.Sequence(0, Vec3.ZERO, true, new Vec3(0, 0, gap), 180,
                        com.omori.omorimod.battle.DefeatKind.GROUND, 30);
                double first = 2 * (gap - taken.flown) / 5.6, slowest = Double.MAX_VALUE;
                float step = 0.1F, in = 0;
                for (float at = grab + 2; at < grab + 6.45F; at += step) {
                    slowest = Math.min(slowest, (s.position(at + step).z - s.position(at).z) / step);
                }
                for (float at = grab; at < grab + 8 && in == 0; at += 0.05F) {
                    in = s.gone(at) ? at - grab : 0;
                }
                double began = (s.position(grab + 2.1F).z - s.position(grab + 2).z) / 0.1;
                LOGGER.info("[OMORITEST] escape: door {} blocks off: still for 2 ticks {}, then {} blocks a tick (the yank's {}), {} at its slowest; all in {} ticks after it is taken, {} past its doorway",
                        gap, s.position(grab + 1.95F).z, began, first, slowest, in, s.position(grab + in).z - gap);
                way &= Math.abs(s.position(grab + 1.95F).z) < 1e-6 && Math.abs(began - first) <= first * 0.1 && slowest >= first * 0.5
                        && in > 4 && in <= 7 && s.position(grab + in).z - gap >= 0.3 && !s.gone(grab + in - 0.2F);
            }
            check("escape: the yank goes as fast as it did from its first moment, never slows to a stop, and takes all of it in through its doorway", way);
        });
        // Kind, with a door, time, name; how much its knees and elbows bend then at least (negative: elbows forward, at most).
        Object[][] escapes = {
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 16F, "ground_fours", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 30F, "ground_head_up", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 38F, "ground_pushing_up", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 43F, "ground_sat_back", 1.5F, 0F},
                // (On its heels, the red hand out of its door: it started back from it there, and leant to it again.)
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 46F, "ground_watching", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 51F, "ground_reaching", 1.5F, -0.3F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 54F, "ground_holding", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 55.5F, "ground_yanked", 0.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 56.75F, "ground_tipping", 0.5F, 0F},
                // (Dragged: a moment at which all of it is still this side of its door, here 4 blocks before it; it was
                // 59, by which what is seen of it now has its hand in at its doorway.)
                {com.omori.omorimod.battle.DefeatKind.GROUND, true, 58F, "ground_dragged", 0.2F, 0F},
                {com.omori.omorimod.battle.DefeatKind.FALL, false, 12F, "fall", 0.3F, -0.1F},
                {com.omori.omorimod.battle.DefeatKind.FALL, false, 21F, "fall_later", 0.3F, -0.1F},
                {com.omori.omorimod.battle.DefeatKind.STAB, false, 120F, "stab_knees", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.RISE, false, (float) com.omori.omorimod.battle.OmoriDefeat.RISE_FOURS + 2, "rise_fours", 1.5F, 0F},
                {com.omori.omorimod.battle.DefeatKind.RISE, false, (float) com.omori.omorimod.battle.OmoriDefeat.RISE_KNEE_DONE, "rise_one_knee", 1.2F, -0.3F},
        };
        for (Object[] escape : escapes) {
            var kind = (com.omori.omorimod.battle.DefeatKind) escape[0];
            String name = (String) escape[3];
            float knees = (Float) escape[4], elbows = (Float) escape[5];
            step(1, () -> {
                com.omori.omorimod.client.DefeatClient.timeForTests = (Float) escape[2];
                com.omori.omorimod.client.DefeatClient.showForTests(mc.player, kind, (Boolean) escape[1]);
            });
            // (Where it is seen: yanked, that is where the yank has it then, not where its own body is kept.)
            java.util.function.Supplier<Vec3> seen = () -> {
                var s = com.omori.omorimod.client.DefeatClient.of(mc.player);
                Float held = com.omori.omorimod.client.DefeatClient.timeForTests;
                return (s == null || held == null || !s.hasDoor() ? mc.player.position() : s.position(held)).add(0, 0.6, 0);
            };
            step(3, () -> {
                Vec3 hips = seen.get();
                com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 90).scale(2.6)), hips));
            });
            step(3, () -> screenshot("omoritest_escape_" + name + "_side.png"));
            step(1, () -> {
                Vec3 hips = seen.get();
                com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 35).scale(2.8)).add(0, 0.7, 0), hips));
            });
            step(3, () -> {
                screenshot("omoritest_escape_" + name + "_front.png");
                float[] bent = com.omori.omorimod.client.BentLimbs.lastBends;
                LOGGER.info("[OMORITEST] escape {}: knees {} {}, elbows {} {}", name, bent[0], bent[1], bent[2], bent[3]);
                check("escape, " + name + ": its legs bending at the knee" + (elbows < 0 ? ", its arms at the elbow" : ""),
                        net.minecraft.Util.getMillis() - com.omori.omorimod.client.BentLimbs.lastDrawn < 500
                                && Math.max(bent[0], bent[1]) >= knees && (elbows >= 0 || Math.min(bent[2], bent[3]) <= elbows));
                if (kind == com.omori.omorimod.battle.DefeatKind.FALL) {
                    // (Right after being bent over the red hand: nothing of that left on it.)
                    var model = ((net.minecraft.client.renderer.entity.player.PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(mc.player)).getModel();
                    LOGGER.info("[OMORITEST] fall: body z {} head z {} arms z {} {}, arms out {} {}", model.body.z, model.head.z, model.rightArm.z,
                            model.leftArm.z, model.rightArm.zRot, model.leftArm.zRot);
                    check("escape, " + name + ": all of it in one piece, its arms up close by its head but out of it",
                            model.body.z == 0 && model.head.z == 0 && model.rightArm.z == 0 && model.leftArm.z == 0
                                    && model.rightArm.zRot < -0.22F && model.rightArm.zRot > -0.36F && model.leftArm.zRot > 0.22F && model.leftArm.zRot < 0.36F);
                }
            });
        }
        step(1, () -> {
            com.omori.omorimod.client.DefeatClient.showForTests(mc.player, null, false);
            com.omori.omorimod.client.DefeatClient.timeForTests = null;
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });

        section("stab_frames");
        // STAB's going over onto its face and RISE's getting up, frame by frame from its side (the moments held as the
        // server would tell them): slowly, no sudden drop nor jump; each a little further on than the last.
        commands(1, "class @s omori", "gamemode creative", "effect clear @s", "emotion @s neutral", "time set noon",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "item replace entity @s weapon.mainhand with omori:shiny_knife");
        step(20, () -> mc.options.hideGui = true);
        float[] stabFrames = {112, 117, 121, 125, 128, 131, 134, 137, 140, 143, 146, 150};
        float[] riseFrames = {52, 58, 62, 66, 70, 74, 78, 82, 86, 90, 94, 98, 102, 106, 110, 114};
        for (int pass = 0; pass < 2; pass++) {
            var kind = pass == 0 ? com.omori.omorimod.battle.DefeatKind.STAB : com.omori.omorimod.battle.DefeatKind.RISE;
            float[] frames = pass == 0 ? stabFrames : riseFrames;
            for (float at : frames) {
                String name = (pass == 0 ? "stab_" : "rise_") + (int) at;
                step(1, () -> {
                    com.omori.omorimod.client.DefeatClient.timeForTests = at;
                    com.omori.omorimod.client.DefeatClient.showForTests(mc.player, kind, false);
                });
                step(3, () -> {
                    Vec3 hips = mc.player.position().add(0, 0.6, 0);
                    com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 90).scale(3.2)), hips));
                });
                step(3, () -> screenshot("omoritest_frames_" + name + ".png"));
            }
            // How far over it is, tick by tick: never more than 3/10 of the way in 3 ticks (it went 3/4 of it).
            int k = pass;
            step(1, () -> {
                var s = com.omori.omorimod.client.DefeatClient.of(mc.player);
                float most = 0;
                for (float at = 0; at < 160; at += 0.25F) {
                    most = Math.max(most, Math.abs(com.omori.omorimod.client.DefeatClient.lying(s, at + 3) - com.omori.omorimod.client.DefeatClient.lying(s, at)));
                }
                LOGGER.info("[OMORITEST] {}: going over at most {} of the way in 3 ticks", k == 0 ? "STAB" : "RISE", most);
                check((k == 0 ? "STAB: going over onto its face" : "RISE: pushing itself up off the floor") + " slowly (at most 3/10 of the way in 3 ticks)",
                        most > 0 && most <= 0.3F);
            });
        }
        step(1, () -> {
            com.omori.omorimod.client.DefeatClient.showForTests(mc.player, null, false);
            com.omori.omorimod.client.DefeatClient.timeForTests = null;
            com.omori.omorimod.client.CameraFix.cameraOn(mc.player);
            mc.options.hideGui = false;
        });

        section("white_space_stand");
        // Defeated in WHITE SPACE itself (here /kill, past PLOT ARMOR): not taken anywhere; on one knee, hurt, nothing
        // takes its last HEART, the players around it pushed away, "OMORI did not succumb." typed over it; it gets up,
        // its HEART back to whiteSpace.notSuccumbRecoveryPercent (here 25%, not the escape's 50%), its JUICE that much more.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral");
        serverCheck(20, "(to WHITE SPACE; getting up gives back 25%, escaping 50%)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setRecoveryForTests(50, 25);
            WhiteSpace.send(player);
            return true;
        });
        step(40, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(40, () -> mc.gui.getChat().clearMessages(false));
        net.neoforged.neoforge.common.util.FakePlayer[] near = {null};
        serverCheck(1, "(someone next to OMORI; OMORI hurt, its JUICE low)", player -> {
            near[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(player.serverLevel(),
                    new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("near".getBytes()), "near"));
            near[0].moveTo(player.getX() + 1.2, player.getY(), player.getZ(), 0, 0);
            near[0].setDeltaMovement(Vec3.ZERO);
            if (!player.serverLevel().players().contains(near[0])) player.serverLevel().players().add(near[0]);
            player.setHealth(10);
            com.omori.omorimod.juice.JuiceUtil.setAndSync(player, com.omori.omorimod.juice.JuiceUtil.get(player).withCurrent(1));
            return WhiteSpace.isIn(player.level());
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        commands(1, "kill @s");
        serverCheck(3, "/kill in WHITE SPACE: not taken anywhere, on one knee, 1 HEART left", player -> {
            LOGGER.info("[OMORITEST] stand: in {} taken {} health {}", player.level().dimension().location(),
                    com.omori.omorimod.battle.OmoriDefeat.active(player), player.getHealth());
            return WhiteSpace.isIn(player.level()) && com.omori.omorimod.battle.OmoriDefeat.active(player) && player.isAlive()
                    && player.getHealth() == 1;
        });
        step(1, () -> check("...no defeat screen (it goes nowhere)", !(mc.screen instanceof com.omori.omorimod.client.DefeatScreen)
                && com.omori.omorimod.client.DefeatClient.taken()));
        serverCheck(1, "...nothing takes its last HEART", player -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 200);
            return player.getHealth() == 1;
        });
        serverCheck(4, "...the one next to it pushed away", player -> {
            LOGGER.info("[OMORITEST] pushed {}", near[0].getDeltaMovement());
            return near[0].getDeltaMovement().x > 0.2;
        });
        step(10, () -> check("\"OMORI did not succumb.\" typed over it", com.omori.omorimod.client.OverheadLines.typed(mc.player.getId()) > 0));
        java.util.Set<String> standSkins = new java.util.HashSet<>();
        for (int i = 0; i < 6; i++) {
            step(1, () -> standSkins.add(mc.player.getSkin().texture().toString()));
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] skins while not succumbing {}", standSkins);
            check("...its skin blinking, its colours inverted every other moment", standSkins.size() >= 2
                    && standSkins.stream().anyMatch(skin -> skin.contains("inverted_skin")));
            check("...the music and the world's sounds muffled meanwhile", com.omori.omorimod.client.SoundMuffle.muffled());
        });
        step(10, () -> mc.options.hideGui = true);
        step(5, () -> screenshot("omoritest_ws_stand_knee.png"));
        step(1, () -> check("on one knee, its legs bending at the knee: its right knee down, its left foot ahead",
                net.minecraft.Util.getMillis() - com.omori.omorimod.client.BentLimbs.lastDrawn < 500
                        && com.omori.omorimod.client.BentLimbs.lastBends[0] > 1.2F && com.omori.omorimod.client.BentLimbs.lastBends[1] > 1.1F));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(5, () -> screenshot("omoritest_ws_stand_knee_back.png"));
        net.minecraft.world.entity.Marker[] sideCamera = {null};
        step(1, () -> {
            // From its side (a camera of its own, 1 block to its right, looking at it; the third person view 4 behind).
            sideCamera[0] = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
            Vec3 right = Vec3.directionFromRotation(0, mc.player.getYRot() + 90);
            Vec3 at = mc.player.position().add(right.scale(1.0)).add(0, 1.0, 0);
            sideCamera[0].moveTo(at.x, at.y, at.z, mc.player.getYRot() - 90, 10);
            sideCamera[0].setOldPosAndRot();
            com.omori.omorimod.client.CameraFix.cameraOn(sideCamera[0]);
        });
        step(4, () -> screenshot("omoritest_ws_stand_knee_side.png"));
        // Its knees close up, from its side and from before it a little to the side (the camera itself: first person).
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(1, () -> {
            Vec3 hips = mc.player.position().add(0, 0.5, 0);
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 90).scale(2.2)), hips));
        });
        step(4, () -> screenshot("omoritest_ws_stand_knee_close.png"));
        step(1, () -> {
            Vec3 hips = mc.player.position().add(0, 0.5, 0);
            com.omori.omorimod.client.CameraFix.cameraOn(lookCamera(hips.add(Vec3.directionFromRotation(0, mc.player.getYRot() + 35).scale(2.4)).add(0, 0.6, 0), hips));
        });
        step(4, () -> screenshot("omoritest_ws_stand_knee_close2.png"));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(60, "up again: HEART back to 25%, JUICE (1) 25% more (notSuccumbRecoveryPercent), not taken", player -> {
            var juice = com.omori.omorimod.juice.JuiceUtil.get(player);
            LOGGER.info("[OMORITEST] up: taken {} health {} / {} juice {}", com.omori.omorimod.battle.OmoriDefeat.active(player), player.getHealth(),
                    player.getMaxHealth(), juice);
            boolean ok = !com.omori.omorimod.battle.OmoriDefeat.active(player) && player.getHealth() == Math.max(1, Math.round(player.getMaxHealth() * 0.25))
                    && juice.current() == Math.min(juice.max(), 1 + (int) Math.round(juice.max() * 0.25)) && WhiteSpace.isIn(player.level());
            com.omori.omorimod.battle.DefeatConfig.setRecoveryForTests(50, 50);
            return ok;
        });
        step(1, () -> screenshot("omoritest_ws_stand_up.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(out of WHITE SPACE; nobody next to it)", player -> {
            player.serverLevel().players().remove(near[0]);
            com.omori.omorimod.battle.PlotArmor.restore(player);
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            return true;
        });

        section("omori_names");
        // OMORI players' names: "OMORI" over their heads; in the player list their own name struck through in gray,
        // "OMORI" after it. Neither if the config says so.
        commands(20, "class @s omori");
        step(1, () -> {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            Component tab = info == null ? null : info.getTabListDisplayName();
            LOGGER.info("[OMORITEST] tab name {}", tab);
            check("the player list: its name struck through in gray, \"OMORI\" after it", tab != null
                    && tab.getString().equals(mc.player.getGameProfile().getName() + " OMORI")
                    && tab.getSiblings().get(0).getStyle().isStrikethrough()
                    && net.minecraft.network.chat.TextColor.fromLegacyFormat(net.minecraft.ChatFormatting.GRAY).equals(tab.getSiblings().get(0).getStyle().getColor()));
            check("its name tag: \"OMORI\"", nameTag().equals("OMORI"));
            var face = info == null ? null : com.omori.omorimod.client.OmoriNameTags.tabSkin(info, info.getSkin()).texture();
            LOGGER.info("[OMORITEST] face in the list {}", face);
            check("its face in the list: as it looks (OMORI's skin)", face != null && face.getPath().contains("omori_skin"));
        });
        step(1, () -> mc.options.keyPlayerList.setDown(true));
        step(5, () -> screenshot("omoritest_names_tab.png"));
        step(1, () -> mc.options.keyPlayerList.setDown(false));
        // In the chat and every message naming it (its display name): the same.
        serverCheck(1, "in the chat and messages (its display name): its name struck through in gray, \"OMORI\" after it", player -> {
            Component name = player.getDisplayName();
            String own = player.getGameProfile().getName();
            boolean struck = name.visit((style, text) -> style.isStrikethrough() && text.equals(own) ? java.util.Optional.of(true) : java.util.Optional.empty(),
                    net.minecraft.network.chat.Style.EMPTY).isPresent();
            LOGGER.info("[OMORITEST] display name {} (struck {})", name.getString(), struck);
            return name.getString().contains(own + " OMORI") && struck;
        });
        step(1, () -> mc.player.connection.sendChat("hello!"));
        step(10, () -> screenshot("omoritest_names_chat.png"));
        serverCheck(1, "(config: neither)", player -> {
            com.omori.omorimod.classes.OmoriNamesConfig.setForTests(false, false);
            com.omori.omorimod.classes.OmoriNames.refreshAll(player.server);
            return true;
        });
        serverCheck(1, "...its own name in the chat and messages", player -> player.getDisplayName().getString().equals(player.getGameProfile().getName()));
        step(20, () -> {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            check("...its own name in the list, over its head", (info == null || info.getTabListDisplayName() == null
                    || info.getTabListDisplayName().getString().equals(mc.player.getGameProfile().getName()))
                    && nameTag().equals(mc.player.getGameProfile().getName())
                    && (info == null || com.omori.omorimod.client.OmoriNameTags.tabSkin(info, info.getSkin()).texture().equals(info.getSkin().texture())));
        });
        serverCheck(1, "(defaults back)", player -> {
            com.omori.omorimod.classes.OmoriNamesConfig.setForTests(true, true);
            com.omori.omorimod.classes.OmoriNames.refreshAll(player.server);
            return true;
        });

        section("omori_guis");
        // An OMORI's screens in OMORI's menu's style (OmoriGuiStyle): every window black with a white edge, its slots
        // dark with a white edge, its words white; buttons black, OMORI's hand by the one pointed at; tooltips black
        // with a white edge; the hotbar black. Not anyone else's, nor with the config off.
        commands(20, "class @s omori", "gamemode survival", "tp @s 1000 -60 1000 0 0", "clear @s", "effect clear @s",
                "give @s minecraft:iron_sword", "give @s minecraft:oak_log 16", "give @s minecraft:bread 5", "give @s minecraft:torch 32",
                "setblock 1001 -60 1002 minecraft:chest", "setblock 999 -60 1002 minecraft:furnace", "setblock 1000 -60 1003 minecraft:crafting_table",
                "item replace block 1001 -60 1002 container.0 with minecraft:diamond 5", "item replace block 1001 -60 1002 container.13 with minecraft:apple 3",
                "item replace block 999 -60 1002 container.0 with minecraft:raw_iron 8", "item replace block 999 -60 1002 container.1 with minecraft:coal 8");
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, () -> {
            ResourceLocation inventory = ResourceLocation.withDefaultNamespace("textures/gui/container/inventory.png");
            ResourceLocation made = com.omori.omorimod.client.OmoriGuiStyle.texture(inventory);
            LOGGER.info("[OMORITEST] the inventory drawn from {}", made);
            check("the inventory drawn from OMORI's version of its picture", made.getNamespace().equals("omori"));
            var pixels = mc.getTextureManager().getTexture(made) instanceof net.minecraft.client.renderer.texture.DynamicTexture d ? d.getPixels() : null;
            // (inventory.png: its outline at 0, 5; its corner at 0, 0; its light grey at 5, 5; a slot's grey at 85, 70, its shadow at 85, 61. ABGR.)
            check("...its window black, its edge white and square, its slots dark with a dim edge", pixels != null
                    && pixels.getPixelRGBA(0, 5) == 0xFFFFFFFF && pixels.getPixelRGBA(0, 0) == 0xFFFFFFFF && pixels.getPixelRGBA(5, 5) == 0xFF000000
                    && pixels.getPixelRGBA(85, 70) == 0xFF242424 && pixels.getPixelRGBA(85, 61) == 0xFF3A3A3A);
            check("...laid out in windows of OMORI's, its drawings beginning at its armor's row", com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) == 7);
            ResourceLocation atlas = com.omori.omorimod.client.OmoriGuiStyle.texture(com.omori.omorimod.client.OmoriGuiStyle.GUI_ATLAS);
            var button = mc.getGuiSprites().getSprite(ResourceLocation.withDefaultNamespace("widget/button"));
            var atlasPixels = mc.getTextureManager().getTexture(atlas) instanceof net.minecraft.client.renderer.texture.DynamicTexture d ? d.getPixels() : null;
            LOGGER.info("[OMORITEST] the GUI sprites drawn from {}; a button's middle {}, its edge {}", atlas,
                    atlasPixels == null ? "-" : Integer.toHexString(atlasPixels.getPixelRGBA(button.getX() + 5, button.getY() + 5)),
                    atlasPixels == null ? "-" : Integer.toHexString(atlasPixels.getPixelRGBA(button.getX(), button.getY() + 5)));
            check("the GUI sprites too: a button black with a white edge", atlas.getNamespace().equals("omori") && atlasPixels != null
                    && atlasPixels.getPixelRGBA(button.getX() + 5, button.getY() + 5) == 0xFF000000
                    && atlasPixels.getPixelRGBA(button.getX(), button.getY() + 5) == 0xFFFFFFFF);
            check("its dark grey words white", com.omori.omorimod.client.OmoriGuiStyle.color(0xFF404040) == 0xFFFFFFFF
                    && com.omori.omorimod.client.OmoriGuiStyle.color(0xFF123456) == 0xFF123456);
            // (The mouse over the sword, first in the hotbar: its tooltip.)
            var screen = (net.minecraft.client.gui.screens.inventory.InventoryScreen) mc.screen;
            int left = (screen.width - 176) / 2, top = (screen.height - 166) / 2;
            mouseAt(left + 8 + 8, top + 142 + 8);
        });
        step(5, () -> screenshot("omoritest_guis_inventory.png"));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "the chest opened", player -> {
            BlockPos pos = new BlockPos(1001, -60, 1002);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen", mc.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen));
        step(1, () -> screenshot("omoritest_guis_chest.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "the furnace opened (burning)", player -> {
            BlockPos pos = new BlockPos(999, -60, 1002);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(60, () -> check("...its screen", mc.screen instanceof net.minecraft.client.gui.screens.inventory.FurnaceScreen));
        step(1, () -> screenshot("omoritest_guis_furnace.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "the crafting table opened", player -> {
            BlockPos pos = new BlockPos(1000, -60, 1003);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> {
            check("...its screen", mc.screen instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen);
            // Its recipe book open.
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen crafting) {
                crafting.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.ImageButton).findFirst()
                        .ifPresent(b -> ((net.minecraft.client.gui.components.ImageButton) b).onPress());
            }
        });
        step(5, () -> screenshot("omoritest_guis_crafting.png"));
        step(1, () -> {
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen crafting) {
                crafting.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.ImageButton).findFirst()
                        .ifPresent(b -> ((net.minecraft.client.gui.components.ImageButton) b).onPress());
            }
            mc.player.closeContainer();
        });
        serverCheck(1, "an anvil opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.ANVIL.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.AnvilScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_anvil.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "an enchanting table opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.ENCHANTING_TABLE.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.EnchantmentScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_enchanting_table.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a brewing stand opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.BREWING_STAND.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.BrewingStandScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_brewing_stand.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a smithing table opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.SMITHING_TABLE.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.SmithingScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_smithing_table.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a stonecutter opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.STONECUTTER.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.StonecutterScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_stonecutter.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a loom opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.LOOM.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.LoomScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_loom.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a hopper opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.HOPPER.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.HopperScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_hopper.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a grindstone opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.GRINDSTONE.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.GrindstoneScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_grindstone.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a cartography table opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.CartographyTableScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_cartography_table.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a crafter opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.CRAFTER.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.CrafterScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_crafter.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a dispenser opened", player -> {
            BlockPos pos = new BlockPos(1002, -60, 1003);
            player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.DISPENSER.defaultBlockState());
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(10, () -> check("...its screen, in windows", mc.screen instanceof net.minecraft.client.gui.screens.inventory.DispenserScreen
                && com.omori.omorimod.client.OmoriWindows.topForTests(mc.screen.getClass()) >= 0));
        step(1, () -> screenshot("omoritest_guis_dispenser.png"));
        step(1, () -> mc.player.closeContainer());
        serverCheck(1, "(gone)", player -> player.level().setBlockAndUpdate(new BlockPos(1002, -60, 1003), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
        serverCheck(1, "a big chest opened", player -> {
            player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, p) -> net.minecraft.world.inventory.ChestMenu.sixRows(id, inv),
                    net.minecraft.network.chat.Component.literal("Large Chest")));
            return true;
        });
        step(10, () -> screenshot("omoritest_guis_big_chest.png"));
        step(1, () -> mc.player.closeContainer());
        step(5, () -> mc.setScreen(new net.minecraft.client.gui.screens.options.OptionsScreen(null, mc.options)));
        step(5, () -> screenshot("omoritest_guis_options.png"));
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(null, mc.options)));
        step(5, () -> screenshot("omoritest_guis_keys.png"));
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(mc.player.connection.getAdvancements())));
        step(10, () -> screenshot("omoritest_guis_advancements.png"));
        step(1, () -> mc.setScreen(null));
        // The pause menu: the mouse over its first button, OMORI's hand by it.
        step(5, () -> mc.setScreen(new PauseScreen(true)));
        step(5, () -> mc.screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.AbstractButton).findFirst()
                .ifPresent(c -> {
                    var b = (net.minecraft.client.gui.components.AbstractButton) c;
                    mouseAt(b.getX() + b.getWidth() / 2.0, b.getY() + b.getHeight() / 2.0);
                }));
        step(5, () -> screenshot("omoritest_guis_pause.png"));
        step(1, () -> mc.setScreen(null));
        commands(10, "gamemode creative");
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,
                mc.player.connection.enabledFeatures(), mc.options.operatorItemsTab().get())));
        step(10, () -> screenshot("omoritest_guis_creative.png"));
        step(1, () -> mc.setScreen(null));
        commands(10, "gamemode survival");
        step(5, () -> screenshot("omoritest_guis_hotbar.png"));
        // Anyone else: Minecraft's.
        commands(20, "class @s none");
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, () -> {
            ResourceLocation inventory = ResourceLocation.withDefaultNamespace("textures/gui/container/inventory.png");
            check("not an OMORI: Minecraft's screens", com.omori.omorimod.client.OmoriGuiStyle.texture(inventory).equals(inventory)
                    && com.omori.omorimod.client.OmoriGuiStyle.color(0xFF404040) == 0xFF404040);
        });
        step(1, () -> screenshot("omoritest_guis_not_omori.png"));
        step(1, () -> mc.setScreen(null));
        commands(20, "class @s omori");
        step(1, () -> {
            OmoriClientConfig.OMORI_GUIS.set(false);
            ResourceLocation inventory = ResourceLocation.withDefaultNamespace("textures/gui/container/inventory.png");
            check("(config off) Minecraft's screens", com.omori.omorimod.client.OmoriGuiStyle.texture(inventory).equals(inventory));
            OmoriClientConfig.OMORI_GUIS.set(true);
        });
        commands(5, "clear @s", "setblock 1001 -60 1002 minecraft:air", "setblock 999 -60 1002 minecraft:air", "setblock 1000 -60 1003 minecraft:air");

        section("red_space");
        // RED SPACE: standing on its floor, which is not seen; dark red all round with the red hands on it; real red hands
        // floating far off; bs_listening. Back where it was.
        commands(1, "class @s omori", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "redspace");
        serverCheck(40, "in RED SPACE, standing on its floor", player -> {
            var below = player.serverLevel().getBlockState(player.blockPosition().below());
            LOGGER.info("[OMORITEST] red space at {} on {}", player.position(), below);
            return com.omori.omorimod.redspace.RedSpace.isIn(player.level()) && player.onGround()
                    && below.is(com.omori.omorimod.redspace.RedSpaceBlocks.FLOOR.get());
        });
        step(1, () -> check("...its floor not drawn", com.omori.omorimod.redspace.RedSpaceBlocks.FLOOR.get().defaultBlockState()
                .getRenderShape() == net.minecraft.world.level.block.RenderShape.INVISIBLE));
        step(1, () -> mc.gui.getChat().clearMessages(false));
        step(1, () -> mc.player.setXRot(0));
        step(10, () -> screenshot("omoritest_red_space_ahead.png"));
        step(1, () -> mc.player.setXRot(55));
        step(5, () -> screenshot("omoritest_red_space_down.png"));
        step(1, () -> {
            mc.player.setXRot(-35);
            mc.player.setYRot(mc.player.getYRot() + 120);
        });
        step(5, () -> screenshot("omoritest_red_space_up.png"));
        step(1, () -> check("...its music", mc.getMusicManager().isPlayingMusic(com.omori.omorimod.client.RedSpaceClient.MUSIC)));
        // The arms round it, behind it: not in its own eyes; seen by itself in third person, from behind
        // and from before; behind another OMORI, turned to whoever looks, from each side and from above.
        step(1, () -> check("the arms: none in its own eyes", com.omori.omorimod.client.RedSpaceClient.roundForTests == 0));
        step(1, () -> {
            mc.player.setXRot(8);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        });
        step(10, () -> check("...round itself in F5", com.omori.omorimod.client.RedSpaceClient.roundForTests == 1));
        step(1, () -> screenshot("omoritest_red_space_f5_back.png"));
        step(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        step(10, () -> screenshot("omoritest_red_space_f5_front.png"));
        step(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        serverCheck(1, "another OMORI there", player -> {
            Vec3 at = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(5));
            var other = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), at, player.getYRot() + 180);
            player.server.getCommands().performPrefixedCommand(player.server.createCommandSourceStack(), "class " + other.getGameProfile().getName() + " omori");
            return com.omori.omorimod.juice.JuiceUtil.isOmori(other);
        });
        step(1, () -> mc.player.setXRot(0));
        step(20, () -> check("...the arms round it", com.omori.omorimod.client.RedSpaceClient.roundForTests == 1));
        step(1, () -> screenshot("omoritest_red_space_other.png"));
        for (int side = 0; side < 4; side++) {
            int n = side;
            step(1, () -> {
                Vec3 at = mc.player.position().add(Vec3.directionFromRotation(0, mc.player.getYRot()).scale(5));
                double turn = Math.toRadians(mc.player.getYRot() + new int[]{0, 90, 40, 200}[n]);
                double out = new double[]{4.5, 4.5, 3, 12}[n], up = new double[]{1.6, 1.6, 5, 2}[n];
                cameraAt(at.add(-Math.sin(turn) * out, up, Math.cos(turn) * out), at.add(0, 1.1, 0));
            });
            step(15, () -> screenshot("omoritest_red_space_other_" + n + ".png"));
        }
        serverCheck(1, "(gone)", player -> com.omori.omorimod.testplayer.TestPlayers.removeAll() >= 0);
        step(1, () -> cameraAt(null, null));
        step(1, () -> mc.player.setXRot(0));
        commands(1, "redspace @s leave");
        serverCheck(20, "...back where it was", player -> player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                && player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 2);

        section("black_space");
        // BLACK SPACE: WHITE SPACE's room inverted (no LIGHTBULB, only its string), black doors round it; a door is locked
        // without a BLACK KEY; with the room's, it opens into the first sequence (SUSPENSE), its door closing behind; there
        // its BLACK KEY found, the RED HANDS take OMORI back (the screen white) and that door is gone for it. WHITE SPACE's
        // own LAPTOP leads back there; once the HANGMAN is done, WHITE SPACE's LAPTOP leads in.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "keys @s reset",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace");
        serverCheck(40, "in BLACK SPACE, its room there", player -> {
            var level = player.serverLevel();
            long doors = com.omori.omorimod.blackspace.BlackSpace.DOORS.stream().filter(p -> level.getBlockState(p)
                    .is(com.omori.omorimod.whitespace.WhiteSpaceBlocks.object(com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR))).count();
            boolean room = com.omori.omorimod.blackspace.BlackSpace.ROOM.entrySet().stream().allMatch(e -> level.getBlockState(e.getValue().pos())
                    .is(com.omori.omorimod.whitespace.WhiteSpaceBlocks.object(e.getKey())));
            var wayBack = level.getBlockState(com.omori.omorimod.blackspace.BlackSpace.WAY_BACK);
            LOGGER.info("[OMORITEST] black space: {} doors, room {}, way back {}", doors, room, wayBack);
            return com.omori.omorimod.blackspace.BlackSpace.isIn(level) && doors == 18 && room
                    && wayBack.getValue(com.omori.omorimod.whitespace.WhiteSpaceObjectBlock.USED);
        });
        step(1, () -> mc.gui.getChat().clearMessages(false));
        commands(1, "tp @s 0.5 1 7.5 180 18");
        step(20, () -> screenshot("omoritest_black_space_room.png"));
        step(1, () -> check("...bs_entrance", mc.getMusicManager().isPlayingMusic(com.omori.omorimod.client.BlackSpaceClient.MUSIC)));
        commands(1, "tp @s 0.5 1 -9.5 0 12");
        step(10, () -> screenshot("omoritest_black_space_room_back.png"));
        // Its SKETCHBOOK: BLACK SPACE's own drawings (SKETCHBOOKATLAS_BS).
        step(1, () -> SceneScreen.speed = 10);
        serverCheck(1, "BLACK SPACE's SKETCHBOOK used", player -> {
            BlockPos pos = com.omori.omorimod.blackspace.BlackSpace.ROOM.get(WhiteSpaceObject.SKETCHBOOK).pos();
            player.level().getBlockState(pos).useWithoutItem(player.level(), player,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(8, () -> check("...\"Take a look inside?\"", sceneLineIs("whitespace.omori.sketchbook") && scene().choices().size() == 2));
        step(1, () -> scene().choose(0));
        step(8, () -> check("...its first page", scene() != null && scene().page() == 0));
        step(1, () -> scene().turn(1));
        step(3, () -> screenshot("omoritest_black_space_sketchbook.png"));
        step(1, () -> scene().cancel());
        step(3, () -> check("...closed", mc.screen == null));
        step(1, () -> SceneScreen.speed = 1);
        serverCheck(1, "a door without a BLACK KEY: locked", player -> {
            var door = com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3);
            com.omori.omorimod.blackspace.BlackSpace.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR, door,
                    player.level().getBlockState(door));
            return !com.omori.omorimod.blackspace.BlackSpace.entering(player)
                    && com.omori.omorimod.blackspace.BlackSpace.progress(player).next() == 0;
        });
        serverCheck(1, "the room's BLACK KEY taken", player -> {
            var key = com.omori.omorimod.blackspace.BlackSpace.ROOM.get(com.omori.omorimod.whitespace.WhiteSpaceObject.BLACK_KEY).pos();
            com.omori.omorimod.blackspace.BlackSpace.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.BLACK_KEY, key,
                    player.level().getBlockState(key));
            var progress = com.omori.omorimod.blackspace.BlackSpace.progress(player);
            return progress.hasKey() && progress.roomKeyTaken();
        });
        step(5, () -> check("...not there any more for this player", com.omori.omorimod.blackspace.BlackSpace.hiddenFor(mc.player,
                com.omori.omorimod.blackspace.BlackSpace.ROOM.get(com.omori.omorimod.whitespace.WhiteSpaceObject.BLACK_KEY).pos(),
                com.omori.omorimod.whitespace.WhiteSpaceObject.BLACK_KEY)));
        // Door 3 (tile 5, -5: blocks 10, -10, facing south), from in front of it.
        commands(1, "tp @s 10.5 1 -6.5 180 0");
        serverCheck(5, "...a door opens with it", player -> {
            var door = com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3);
            com.omori.omorimod.blackspace.BlackSpace.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR, door,
                    player.level().getBlockState(door));
            return com.omori.omorimod.blackspace.BlackSpace.entering(player)
                    && !com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey();
        });
        step(45, () -> screenshot("omoritest_black_space_door_open.png"));
        serverCheck(40, "...through it: SUSPENSE (map 448), where OMORI comes in", player -> {
            int map = com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ());
            var progress = com.omori.omorimod.blackspace.BlackSpace.progress(player);
            LOGGER.info("[OMORITEST] sequence: map {} at {}, {}", map, player.position(), progress);
            // (Its own dimension, where "Mari?" doesn't follow.)
            return com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level()) && map == 448 && progress.next() == 1
                    && progress.doorUsed(3);
        });
        step(3, () -> check("...its door closing behind", com.omori.omorimod.client.BlackSpaceClient.closingDoors() > 0));
        step(1, () -> {
            mc.player.setYRot(180);
            mc.player.setXRot(10);
        });
        step(8, () -> screenshot("omoritest_black_space_closing_door.png"));
        step(1, () -> mc.player.setYRot(0));
        step(45, () -> {
        });
        step(20, () -> screenshot("omoritest_black_space_suspense.png"));
        step(1, () -> check("...its own parallax all round", com.omori.omorimod.client.BlackSpaceClient.inSequence()));
        // Something that says something (a "Flavor" event at 30, 33).
        serverCheck(1, "SUSPENSE's lines where they are", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(448);
            BlockPos pos = new BlockPos(at.blockX(30), at.y() + 1, at.blockZ(33));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK.get());
        });
        step(5, () -> check("...\"So much pain...\"", sceneLineIs("blackspace.omori.black_space_rev.message_123")));
        step(1, () -> mc.setScreen(null));
        // The window standing up (not turning to the camera), seen from in front and from a side.
        commands(1, "gamemode spectator");
        serverCheck(1, "SUSPENSE's window", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(448);
            player.connection.teleport(at.blockX(12) + 1, at.y() + 5, at.blockZ(12) + 14, 180, 10);
            return true;
        });
        step(20, () -> screenshot("omoritest_black_space_window.png"));
        serverCheck(1, "...from its side", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(448);
            player.connection.teleport(at.blockX(21), at.y() + 5, at.blockZ(12) + 6, 120, 10);
            return true;
        });
        step(10, () -> screenshot("omoritest_black_space_window_side.png"));
        commands(1, "gamemode survival");
        // Its BLACK KEY: seen, then picked up.
        commands(1, "gamemode spectator");
        serverCheck(1, "looking at SUSPENSE's BLACK KEY", player -> {
            var key = com.omori.omorimod.blackspace.BlackSpace.tileCentre(448, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(0).key());
            player.connection.teleport(key.x, key.y + 1.5, key.z + 4, 180, 15);
            return true;
        });
        step(20, () -> screenshot("omoritest_black_space_key.png"));
        commands(1, "gamemode survival");
        serverCheck(1, "onto it", player -> {
            var key = com.omori.omorimod.blackspace.BlackSpace.tileCentre(448, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(0).key());
            player.connection.teleport(key.x, key.y, key.z, 180, 15);
            return true;
        });
        serverCheck(10, "...picked up: a BLACK KEY held", player -> {
            var progress = com.omori.omorimod.blackspace.BlackSpace.progress(player);
            return progress.hasKey() && progress.keyFound(0);
        });
        // The RED HANDS, now there: seen, then touched.
        commands(1, "gamemode spectator");
        serverCheck(1, "looking at the RED HANDS", player -> {
            var hand = com.omori.omorimod.blackspace.BlackSpace.tileCentre(448, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(0).hands().get(6));
            player.connection.teleport(hand.x, hand.y + 1.5, hand.z + 4, 180, 15);
            return true;
        });
        step(20, () -> screenshot("omoritest_black_space_hands.png"));
        commands(1, "gamemode survival");
        serverCheck(1, "onto them", player -> {
            var hand = com.omori.omorimod.blackspace.BlackSpace.tileCentre(448, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(0).hands().get(6));
            player.connection.teleport(hand.x, hand.y, hand.z, 180, 0);
            return true;
        });
        serverCheck(15, "...taken back to BLACK SPACE's room", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level())
                && player.position().distanceTo(com.omori.omorimod.blackspace.BlackSpace.SPAWN) < 2);
        step(1, () -> check("...the screen white", com.omori.omorimod.client.BlackSpaceClient.flashing()));
        serverCheck(5, "...that door gone for it, the key held", player -> com.omori.omorimod.blackspace.BlackSpace.hiddenFor(player,
                com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3), com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR)
                && com.omori.omorimod.blackspace.BlackSpace.progress(player).hasKey());
        step(1, () -> check("...(for its client too)", com.omori.omorimod.blackspace.BlackSpace.hiddenFor(mc.player,
                com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3), com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR)));
        // The door to SNOWY HILL only with every BLACK KEY before it; a sequence left without its key comes first.
        Object[] was = new Object[1];
        serverCheck(1, "a key missed (the fifth), every door gone through: no door to SNOWY HILL, the doors back, leading to it", player -> {
            var bs = com.omori.omorimod.ModAttachments.BLACK_SPACE_PROGRESS;
            was[0] = com.omori.omorimod.blackspace.BlackSpace.progress(player);
            var p = new com.omori.omorimod.blackspace.BlackSpaceProgress(true, false, 18, (1 << 18) - 1, ((1 << 18) - 1) & ~(1 << 4), false);
            player.setData(bs, p);
            return com.omori.omorimod.blackspace.BlackSpace.hiddenFor(player, com.omori.omorimod.blackspace.BlackSpace.SNOWY_HILL,
                    com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR)
                    && !com.omori.omorimod.blackspace.BlackSpace.hiddenFor(player, com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3),
                    com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR)
                    && com.omori.omorimod.blackspace.BlackSpace.roomKeyShown(p)
                    && com.omori.omorimod.blackspace.BlackSpace.behindDoor(p) == 4;
        });
        serverCheck(1, "every key: the door to SNOWY HILL there, the others gone", player -> {
            var bs = com.omori.omorimod.ModAttachments.BLACK_SPACE_PROGRESS;
            var p = new com.omori.omorimod.blackspace.BlackSpaceProgress(true, true, 18, (1 << 18) - 1, (1 << 18) - 1, false);
            player.setData(bs, p);
            return !com.omori.omorimod.blackspace.BlackSpace.hiddenFor(player, com.omori.omorimod.blackspace.BlackSpace.SNOWY_HILL,
                    com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR)
                    && com.omori.omorimod.blackspace.BlackSpace.hiddenFor(player, com.omori.omorimod.blackspace.BlackSpace.DOORS.get(3),
                    com.omori.omorimod.whitespace.WhiteSpaceObject.WHITE_DOOR);
        });
        serverCheck(1, "(as it was)", player -> {
            player.setData(com.omori.omorimod.ModAttachments.BLACK_SPACE_PROGRESS, (com.omori.omorimod.blackspace.BlackSpaceProgress) was[0]);
            com.omori.omorimod.blackspace.BlackSpace.sync(player);
            return true;
        });
        // Back through WHITE SPACE's own LAPTOP; in again through WHITE SPACE's, the HANGMAN done.
        serverCheck(10, "WHITE SPACE's LAPTOP: back to WHITE SPACE", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.skipNextArrival(player);
            var at = com.omori.omorimod.blackspace.BlackSpace.WAY_BACK;
            com.omori.omorimod.blackspace.BlackSpace.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.LAPTOP, at,
                    player.level().getBlockState(at));
            return true;
        });
        serverCheck(30, "...in WHITE SPACE", player -> com.omori.omorimod.whitespace.WhiteSpace.isIn(player.level()));
        commands(1, "keys @s give w", "keys @s give e", "keys @s give l", "keys @s give c", "keys @s give o", "keys @s give m",
                "keys @s give t", "keys @s give b", "keys @s give a", "keys @s give k", "keys @s give s", "keys @s give p");
        step(5, () -> mc.setScreen(null));
        serverCheck(1, "the HANGMAN done: WHITE SPACE's LAPTOP leads to BLACK SPACE", player -> {
            var at = com.omori.omorimod.whitespace.WhiteSpace.ROOM.get(com.omori.omorimod.whitespace.WhiteSpaceObject.LAPTOP).pos();
            com.omori.omorimod.whitespace.WhiteSpaceStory.use(player, com.omori.omorimod.whitespace.WhiteSpaceObject.LAPTOP, at);
            return com.omori.omorimod.hangman.Hangman.state(com.omori.omorimod.hangman.Hangman.get(player))
                    == com.omori.omorimod.hangman.Hangman.State.COMPLETE;
        });
        step(5, () -> check("...its screen", mc.screen instanceof com.omori.omorimod.client.BlackSpaceEntryScreen));
        step(100, () -> screenshot("omoritest_black_space_welcome.png"));
        serverCheck(110, "...in BLACK SPACE, facing up", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level())
                && Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot() - 180)) < 1);
        step(30, () -> screenshot("omoritest_black_space_arrived.png"));
        commands(1, "blackspace @s reset", "keys @s reset", "blackspace @s leave");
        serverCheck(20, "...back where it was", player -> player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                && player.position().distanceTo(new Vec3(1000.5, -60, 1000.5)) < 2);

        // Beaten in a segment: not gone through; its door there again, the BLACK KEY that opened it held.
        serverCheck(5, "(in BLACK SPACE, through door 3 into SUSPENSE, its key picked up)", player -> {
            com.omori.omorimod.battle.DefeatConfig.setForTests(600, "0", "0", 8);
            com.omori.omorimod.blackspace.BlackSpace.send(player);
            player.setData(com.omori.omorimod.ModAttachments.BLACK_SPACE_PROGRESS,
                    new com.omori.omorimod.blackspace.BlackSpaceProgress(true, true, 1, 1 << 3, 1, false));
            player.getPersistentData().putInt("omori_black_space_door", 3);
            player.getPersistentData().putInt("omori_black_space_sequence", 0);
            return true;
        });
        serverCheck(20, "(there)", player -> {
            com.omori.omorimod.blackspace.BlackSpace.goTo(player, com.omori.omorimod.blackspace.BlackSpaceSequence.ALL.get(0));
            return true;
        });
        serverCheck(40, "killed there: taken, SUSPENSE not gone through, door 3 there again, the BLACK KEY held", player -> {
            player.invulnerableTime = 0;
            player.kill();
            var p = com.omori.omorimod.blackspace.BlackSpace.progress(player);
            LOGGER.info("[OMORITEST] killed in SUSPENSE: {}", p);
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && p.next() == 0 && !p.doorUsed(3) && p.hasKey()
                    && !p.keyFound(0) && com.omori.omorimod.blackspace.BlackSpace.behindDoor(p) == 0;
        });
        serverUntil(300, "...in WHITE SPACE", player -> com.omori.omorimod.whitespace.WhiteSpace.isIn(player.level())
                && !com.omori.omorimod.battle.OmoriDefeat.active(player));
        step(30, () -> {
            if (mc.screen instanceof WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(50, () -> {
        });
        serverCheck(20, "...out of WHITE SPACE by its own door: not back into the segment, still not gone through", player -> {
            com.omori.omorimod.whitespace.WhiteSpace.leave(player);
            var p = com.omori.omorimod.blackspace.BlackSpace.progress(player);
            LOGGER.info("[OMORITEST] out at {} {}: {}", player.level().dimension().location(), player.position(), p);
            return !com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level()) && p.next() == 0 && p.hasKey();
        });
        step(1, () -> com.omori.omorimod.battle.DefeatConfig.setForTests(20, "10%", "25%", 20));
        commands(20, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_2");
        // SUBCONSCIOUS SPILL (map 445): its drawings standing (the houses, the trees, the cat), its clouds up in the sky;
        // the LOQUACIOUS CAT asks what OMORI wants to know and answers with one of its lines; BASIL's shadow by the key.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 2");
        serverCheck(40, "in SUBCONSCIOUS SPILL (map 445)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 445);
        step(60, () -> mc.setScreen(null));
        commands(1, "gamemode spectator");
        serverCheck(1, "its houses", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(22), at.y() + 8, at.blockZ(31), 180, 22);
            return true;
        });
        step(30, () -> mc.gui.getChat().clearMessages(false));
        step(10, () -> screenshot("omoritest_bs2_houses.png"));
        serverCheck(1, "the LOQUACIOUS CAT (its drawing)", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(44), at.y() + 5, at.blockZ(29), 180, 8);
            return true;
        });
        step(15, () -> screenshot("omoritest_bs2_cat.png"));
        serverCheck(1, "...from their side", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(46), at.y() + 5, at.blockZ(12), 110, 10);
            return true;
        });
        step(15, () -> screenshot("omoritest_bs2_houses_side.png"));
        serverCheck(1, "its clouds in the sky", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(64), at.y() + 3, at.blockZ(30), 180, -35);
            return true;
        });
        step(15, () -> screenshot("omoritest_bs2_clouds.png"));
        serverCheck(1, "the cereal field and the trees", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            player.connection.teleport(at.blockX(18), at.y() + 6, at.blockZ(52), 180, 15);
            return true;
        });
        step(15, () -> screenshot("omoritest_bs2_south.png"));
        commands(1, "gamemode survival");
        // The LOQUACIOUS CAT (its event at 40, 19, behind its drawing standing at row 20.6): aimed at from in front of
        // it (row 21, where OMORI stands to talk to it), and asked.
        step(1, () -> SceneScreen.speed = 10);
        serverCheck(1, "in front of the LOQUACIOUS CAT", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            int ground = 2 * com.omori.omorimod.headspace.Headspace.map(445).level(40, 21);
            player.connection.teleport(at.blockX(40) + 1, at.y() + 1 + ground, at.blockZ(21) + 1, 180, 25);
            return true;
        });
        step(10, () -> {
            var hit = mc.hitResult;
            boolean talk = hit instanceof BlockHitResult b && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                    && (mc.level.getBlockState(b.getBlockPos()).is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get())
                    // (Or its own drawing, walked into and used wherever it is drawn.)
                    || com.omori.omorimod.headspace.Headspace.thingEvent(b.getBlockPos()) != null);
            LOGGER.info("[OMORITEST] aiming at {}", hit instanceof BlockHitResult b ? mc.level.getBlockState(b.getBlockPos()) : hit);
            check("...aimed at, it can be talked to", talk);
            if (talk) {
                mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (BlockHitResult) hit);
            }
        });
        step(10, () -> check("...\"HI IM LOQUACIOUS CAT ASK ME ANYTHING\", 8 choices",
                sceneLineIs("blackspace.omori.black_space_rev.message_90") && scene().choices().size() == 8));
        step(1, () -> screenshot("omoritest_bs2_cat_ask.png"));
        step(1, () -> scene().choose(6));
        step(10, () -> {
            Component line = scene() == null ? null : scene().line();
            String key = line != null && line.getContents() instanceof TranslatableContents t ? t.getKey() : "";
            LOGGER.info("[OMORITEST] the cat answers {}", key);
            check("...answered with one of its lines", key.matches("blackspace\\.omori\\.black_space_rev\\.message_9[1-8]"));
        });
        step(1, () -> screenshot("omoritest_bs2_cat_reply.png"));
        step(1, () -> mc.setScreen(null));
        step(1, () -> {
            if (mc.hitResult instanceof BlockHitResult hit) {
                mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            }
        });
        until(40, "...asked again", () -> scene() != null && scene().choices().size() == 8);
        step(1, () -> {
            if (scene() != null) {
                scene().choose(7);
            }
        });
        step(10, () -> check("...NEVERMIND just ends it", mc.screen == null));
        // By the BLACK KEY (51, 61), where BASIL's shadow was: nobody to talk to (the user's list, 2026-12-22, point 27).
        serverCheck(1, "by the BLACK KEY: BASIL's shadow not there", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(445);
            int ground = 2 * com.omori.omorimod.headspace.Headspace.map(445).level(51, 61);
            player.connection.teleport(at.blockX(51) + 1, at.y() + 1 + ground, at.blockZ(59), 0, 20);
            BlockPos pos = new BlockPos(at.blockX(51), at.y() + 1 + ground, at.blockZ(61));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return !state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get()) && com.omori.omorimod.headspace.Headspace.thingEvent(pos) == null;
        });
        step(10, () -> check("...nothing said", mc.screen == null));
        step(1, () -> screenshot("omoritest_bs2_basil.png"));
        step(1, () -> mc.setScreen(null));
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_3");
        // EMPTY FIELD (map 265): on its black floor, its stick figures standing (giant) and bent over (arcs), its bells;
        // the SCRIBBLES say one line each time in turn (shared), after SE_bs_strange_movement.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 3");
        serverCheck(40, "in EMPTY FIELD (map 265)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 265);
        step(60, () -> mc.setScreen(null));
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{52, 22, 0, 6}, {47, 72, 180, 4}, {86, 66, 180, 12}, {6, 82, 180, 15}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(265);
                player.connection.teleport(at.blockX(view[0]), at.y() + 4, at.blockZ(view[1]), view[2], view[3]);
                return true;
            });
            step(view[0] == 52 ? 40 : 15, () -> screenshot("omoritest_bs3_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        step(1, () -> {
            SceneScreen.speed = 10;
            check("SE_bs_strange_movement known", mc.getSoundManager().getSoundEvent(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "blackspace.se.se_bs_strange_movement")) != null);
        });
        // Two SCRIBBLES (42, 34 and 23, 16): the first line, the second (counted for both), then the third.
        String[] scribbleLines = {"message_60", "message_61", "message_62"};
        int[][] scribbles = {{42, 34}, {42, 34}, {23, 16}};
        for (int i = 0; i < 3; i++) {
            int[] s = scribbles[i];
            String line = scribbleLines[i];
            serverCheck(1, "a SCRIBBLE used (" + s[0] + ", " + s[1] + ")", player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(265);
                int ground = 2 * com.omori.omorimod.headspace.Headspace.map(265).level(s[0], s[1]);
                player.connection.teleport(at.blockX(s[0]) + 1, at.y() + 1 + ground, at.blockZ(s[1] + 2) + 1, 180, 20);
                BlockPos pos = new BlockPos(at.blockX(s[0]), at.y() + 1 + ground, at.blockZ(s[1]));
                var state = player.level().getBlockState(pos);
                state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
            });
            step(12, () -> check("...says " + line, sceneLineIs("blackspace.omori.black_space_rev." + line)));
            if (i == 0) step(1, () -> screenshot("omoritest_bs3_scribble.png"));
            step(1, () -> mc.setScreen(null));
        }
        // A bell (84, 56).
        serverCheck(1, "a bell rung", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(265);
            BlockPos pos = new BlockPos(at.blockX(84), at.y() + 1, at.blockZ(56));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.getBlock() instanceof com.omori.omorimod.headspace.HsBlock;
        });
        step(12, () -> check("...\"You ring the bell... but it doesn't make a sound.\"",
                sceneLineIs("blackspace.omori.black_space_flavor_text.message_28")));
        step(1, () -> mc.setScreen(null));
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_4");
        // NEIGHBORHOOD (map 505): its houses, fences and street lamps standing, its clouds in the sky; a tree used turns
        // upside down (then says so); the ghosts fade as OMORI comes near;
        // the maid touched screams, the screen red, and is gone.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 4");
        serverCheck(40, "in NEIGHBORHOOD (map 505)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 505);
        step(60, () -> mc.setScreen(null));
        commands(1, "gamemode spectator");
        int[][] bs4Views = {{30, 21, 180, 8, 3}, {30, 46, 180, 8, 3}, {30, 15, 0, 8, 3}, {48, 33, 0, 6, 3}, {40, 14, 180, -40, 2}, {30, 89, 0, 5, 3},
                {30, 19, 180, 0, 3}, {30, 25, 180, 0, 3}, {30, 21, 180, -25, 3}, {30, 33, 180, 0, 3}, {42, 86, 180, 8, 3},
                {12, 24, 120, 5, 4}, {84, 24, -120, 5, 4}};
        for (int v = 0; v < bs4Views.length; v++) {
            int[] view = bs4Views[v];
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(505);
                player.connection.teleport(at.blockX(view[0]), at.y() + view[4], at.blockZ(view[1]), view[2], view[3]);
                return true;
            });
            step(v == 0 ? 40 : 15, () -> screenshot("omoritest_bs4_" + view[0] + "_" + view[1] + ".png"));
        }
        // (The ghost at 42, 77 seen from 9 tiles off: still there.)
        step(1, () -> check("a ghost far off: there", !com.omori.omorimod.client.BlackSpaceClient.vanishing(505, bs4Event(42, 77))));
        serverCheck(1, "near the ghost", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(505);
            player.connection.teleport(at.blockX(42) + 1, at.y() + 3, at.blockZ(80) + 1, 180, 10);
            return true;
        });
        step(10, () -> check("...fading away", com.omori.omorimod.client.BlackSpaceClient.vanishing(505, bs4Event(42, 77))));
        step(5, () -> screenshot("omoritest_bs4_ghost_fading.png"));
        commands(1, "gamemode survival");
        step(1, () -> SceneScreen.speed = 10);
        // A tree (33, 12): used, upside down; used again, "Upside down."
        serverCheck(1, "a tree used", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(505);
            player.connection.teleport(at.blockX(33) + 1, at.y() + 1, at.blockZ(15) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(33), at.y() + 1, at.blockZ(12));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get());
        });
        step(10, () -> check("...turned upside down", com.omori.omorimod.client.BlackSpaceClient.switched(505, bs4Event(33, 12))));
        step(5, () -> screenshot("omoritest_bs4_tree_upside_down.png"));
        serverCheck(1, "...used again", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(505);
            BlockPos pos = new BlockPos(at.blockX(33), at.y() + 1, at.blockZ(12));
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return true;
        });
        step(12, () -> check("...\"Upside down.\"", sceneLineIs("blackspace.omori.basils_deathtrap.message_188")));
        step(1, () -> mc.setScreen(null));
        // The maid (36, 95): bumped into, a scream, the screen red; gone.
        serverCheck(1, "into the maid", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(505);
            player.connection.teleport(at.blockX(36) + 1, at.y() + 1, at.blockZ(94) + 1.5, 180, 10);
            return true;
        });
        step(10, () -> check("...the screen red", com.omori.omorimod.client.BlackSpaceClient.tinted()));
        step(5, () -> screenshot("omoritest_bs4_maid.png"));
        step(30, () -> check("...gone", com.omori.omorimod.client.BlackSpaceClient.switched(505, bs4Event(36, 95))));
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");

        section("bs_sequence_5");
        // FOREST OF STUMPS (map 454): its stumps and arms standing; "Liar." said again and again, more of it further on;
        // the footprints lying on the floor; SOMETHING says "SUNNY... I love you...", then goes along with OMORI.
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        // (No SOMETHING about there by itself meanwhile, something/SequenceSomethings: this OMORI is of level 1.)
        step(1, () -> com.omori.omorimod.something.SequenceSomethings.holdForTests = true);
        commands(20, "blackspace @s sequence 5");
        serverCheck(40, "in FOREST OF STUMPS (map 454)", player -> com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level())
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 454);
        step(1, () -> SceneScreen.speed = 10);
        step(60, () -> {
            mc.player.setYRot(-90);
            mc.player.setXRot(10);
        });
        step(5, () -> screenshot("omoritest_bs5_arrival.png"));
        serverCheck(1, "its first parts' anchors there", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(454);
            int y = com.omori.omorimod.headspace.Headspace.anchorY(454);
            StringBuilder s = new StringBuilder();
            boolean all = true;
            for (int cx = 0; cx < 64; cx += 16) {
                var state = player.level().getBlockState(new BlockPos(at.blockX(cx), y, at.blockZ(0)));
                s.append(cx).append(": ").append(state.getBlock()).append(" loaded ")
                        .append(player.level().isLoaded(new BlockPos(at.blockX(cx), y, at.blockZ(0)))).append("; ");
                all &= state.is(com.omori.omorimod.headspace.HeadspaceBlocks.ANCHOR.get());
            }
            LOGGER.info("[OMORITEST] anchors y {} at {}: {} player {}", y, at, s, player.position());
            return all;
        });
        // (Arrived at 13, 8: "Liar." some 8 seconds later.)
        step(110, () -> check("...\"Liar.\"", sceneLineIs("blackspace.omori.black_space_rev.message_170")));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "past column 72", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(454);
            player.connection.teleport(at.blockX(80) + 1, at.y() + 1, at.blockZ(8) + 1, -90, 5);
            return true;
        });
        step(230, () -> check("...\"Liar. Liar. Liar.\"", sceneLineIs("blackspace.omori.black_space_rev.message_171")));
        step(1, () -> mc.setScreen(null));
        commands(1, "gamemode spectator");
        for (int[] view : new int[][]{{14, 8, -90, 5}, {60, 12, -60, 10}, {130, 9, -90, 5}, {166, 9, -90, 70}, {178, 7, -90, 5}}) {
            serverCheck(1, "looking from " + view[0] + ", " + view[1], player -> {
                var at = com.omori.omorimod.headspace.HsWorld.placement(454);
                player.connection.teleport(at.blockX(view[0]), at.y() + (view[3] > 45 ? 6 : 3), at.blockZ(view[1]), view[2], view[3]);
                return true;
            });
            step(view[0] == 14 ? 80 : 20, () -> screenshot("omoritest_bs5_" + view[0] + "_" + view[1] + ".png"));
        }
        commands(1, "gamemode survival");
        // SOMETHING (184, 6). (Whatever "Liar." is being said first.)
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "SOMETHING used", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(454);
            player.connection.teleport(at.blockX(184) + 1, at.y() + 1, at.blockZ(8) + 1, 180, 10);
            BlockPos pos = new BlockPos(at.blockX(184), at.y() + 1, at.blockZ(6));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            return state.is(com.omori.omorimod.headspace.HeadspaceBlocks.TALK_WALL.get()) || com.omori.omorimod.headspace.Headspace.thingEvent(pos) != null;
        });
        // (A "Liar." said at the same moment comes first: SOMETHING's line waits for it.)
        for (int i = 0; i < 20; i++) {
            step(2, () -> {
                if (scene() != null && !sceneLineIs("blackspace.omori.black_space_rev.message_173")
                        && scene().line() != null && scene().line().getString().startsWith("Liar")) {
                    mc.setScreen(null);
                }
            });
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] said: {}", scene() == null ? null : scene().line());
            check("...\"SUNNY... I love you...\"", sceneLineIs("blackspace.omori.black_space_rev.message_173"));
        });
        step(1, () -> screenshot("omoritest_bs5_something.png"));
        step(1, () -> mc.setScreen(null));
        step(20, () -> check("...it goes along with OMORI", com.omori.omorimod.client.BlackSpaceClient.following()));
        serverCheck(1, "walking off with it", player -> {
            var at = com.omori.omorimod.headspace.HsWorld.placement(454);
            player.connection.teleport(at.blockX(181) + 1, at.y() + 1, at.blockZ(8) + 1, 90, 10);
            return true;
        });
        step(15, () -> {
            mc.player.setYRot(90);
            mc.player.setXRot(15);
        });
        step(10, () -> screenshot("omoritest_bs5_following.png"));
        step(1, () -> {
            SceneScreen.speed = 1;
            com.omori.omorimod.something.SequenceSomethings.holdForTests = false;
        });
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }
}
