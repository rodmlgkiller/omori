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
import static com.omori.omoritest.ForestMariDefeatTests.*;
import static com.omori.omoritest.BlackSpaceFoesTests.*;
import static com.omori.omoritest.KnifeTests.*;
import static com.omori.omoritest.FollowUpTests.*;
import static com.omori.omoritest.DpsTests.*;
import static com.omori.omoritest.HappyTests.*;
import static com.omori.omoritest.AngryTests.*;
import static com.omori.omoritest.SadTests.*;
import static com.omori.omoritest.MementoTests.*;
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
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): NORTH
 * COAST's pier and sand, PYREFLY FOREST, the foggy pier, HECTOR's whispers, OMORI sitting, WHITE SPACE's chase and
 * fight, the cinematic camera.
 */
final class CoastPyreflyChaseTests {

    private CoastPyreflyChaseTests() {
    }

    static void sectionsFour(Minecraft mc, int startingGuiScale) {
        section("beach_pier");
        // NORTH COAST (map 90): the shore round its pier moving on both sides; its rocks at the sides standing whole.
        float beachY = HsWorld.placement(90).y();
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon", forestTp(90, 9.5F, 16.5F, beachY + 8, 180, 50));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> screenshot("omoritest_beach_pier_bulge_0.png"));
        step(4, () -> screenshot("omoritest_beach_pier_bulge_1.png"));
        step(4, () -> screenshot("omoritest_beach_pier_bulge_2.png"));
        commands(1, forestTp(90, 6, 15, beachY + 4, 135, 15));
        step(40, () -> screenshot("omoritest_beach_rocks_west.png"));
        commands(1, forestTp(90, 13, 15, beachY + 4, -135, 15));
        step(40, () -> screenshot("omoritest_beach_rocks_east.png"));
        commands(1, forestTp(90, 3.5F, 14, beachY + 2.6F, 160, 10));
        step(40, () -> screenshot("omoritest_beach_rocks_west_near.png"));
        commands(1, forestTp(90, 16.5F, 14, beachY + 2.6F, -160, 10));
        step(40, () -> screenshot("omoritest_beach_rocks_east_near.png"));
        commands(1, forestTp(90, 9.5F, 2, beachY + 5, 0, 25));
        step(40, () -> screenshot("omoritest_beach_from_sea.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("beach_sand");
        // NORTH COAST's pink sand patches whole where its trees had eaten them (tools/headspace/SandEdges), and its pier's
        // ladder standing at the pier's end, down into the sea (PierLadder: no longer drawn on the water).
        HsWorld.Placement beach = HsWorld.placement(90);
        com.omori.omorimod.headspace.HsMap beachMap = Headspace.map(90);
        com.omori.omorimod.headspace.HsMap.Thing pierLadder = beachMap.things.stream().filter(com.omori.omorimod.headspace.HsMap.Thing::pierLadder).findFirst().orElse(null);
        Vec3 ladderAt = pierLadder == null ? Vec3.ZERO : new Vec3(beach.blockX(0) + (pierLadder.left() + pierLadder.w() / 2.0) / 16,
                beach.y() + 1, beach.blockZ(0) + pierLadder.planeZ() / 16.0);
        step(1, () -> check("the pier's ladder a thing of its own, standing at the pier's end (tile 9, 7's north side)", pierLadder != null
                && pierLadder.planeZ() == 7 * 32 && (pierLadder.left() + pierLadder.w() / 2) / 32 == 9 && beachMap.cell(9, 7) == '.'));
        // (Its fear of drowning overcome meanwhile: none of its darkness over the sea.)
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon", "weather clear", "fear @s drowning overcome",
                forestTp(90, 9.5F, 9, beach.y() + 3, 180, 20));
        step(1, () -> mc.options.hideGui = true);
        step(80, () -> cameraAt(ladderAt.add(1.6, 1.3, 2.6), ladderAt.add(0, 0.4, 0)));
        step(30, () -> screenshot("omoritest_beach_ladder.png"));
        step(1, () -> cameraAt(ladderAt.add(-3.2, 1.0, -0.6), ladderAt.add(0, 0.3, 0)));
        step(30, () -> screenshot("omoritest_beach_ladder_side.png"));
        step(1, () -> cameraAt(ladderAt.add(0.3, 0.9, -3.4), ladderAt.add(0, 0.3, 0)));
        step(30, () -> screenshot("omoritest_beach_ladder_sea.png"));
        // The patches: from over the beach's south side, then down the forest.
        step(1, () -> cameraAt(new Vec3(beach.blockX(0) + 20, beach.y() + 22, beach.blockZ(0) + 56), new Vec3(beach.blockX(0) + 20, beach.y() + 1, beach.blockZ(0) + 40)));
        step(40, () -> screenshot("omoritest_beach_sand_north.png"));
        commands(1, forestTp(90, 12, 26, beach.y() + 3, 180, 20));
        step(1, () -> cameraAt(new Vec3(beach.blockX(0) + 25, beach.y() + 22, beach.blockZ(0) + 70), new Vec3(beach.blockX(0) + 25, beach.y() + 1, beach.blockZ(0) + 52)));
        step(40, () -> screenshot("omoritest_beach_sand_middle.png"));
        commands(1, forestTp(90, 9, 40, beach.y() + 3, 180, 20));
        step(1, () -> cameraAt(new Vec3(beach.blockX(0) + 20, beach.y() + 20, beach.blockZ(0) + 94), new Vec3(beach.blockX(0) + 20, beach.y() + 1, beach.blockZ(0) + 78)));
        step(40, () -> screenshot("omoritest_beach_sand_south.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, "gamemode survival", "fear @s drowning afraid");

        section("pyrefly_look");
        // PYREFLY FOREST's maps from above (its fear of spiders overcome meanwhile): each map's view (map, tile x, tile y).
        int[][] pyreflyViews = {{153, 17, 12}, {153, 38, 13}, {154, 10, 8}, {154, 20, 12}, {155, 12, 17}, {156, 17, 8}, {156, 6, 13},
                {157, 12, 12}, {158, 10, 14}, {158, 19, 3}, {159, 12, 26}, {160, 6, 5}, {160, 20, 10}, {161, 55, 28}, {161, 30, 16},
                {162, 15, 12}, {163, 12, 22}, {349, 12, 10}, {350, 14, 18}, {351, 12, 12}, {352, 12, 11}, {353, 12, 11}, {354, 12, 12}};
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon", "weather clear", "fear @s spiders overcome");
        step(1, () -> mc.options.hideGui = true);
        for (int[] view : pyreflyViews) {
            HsWorld.Placement at = HsWorld.placement(view[0]);
            Vec3 middle = new Vec3(at.blockX(view[1]) + 1, at.y() + 1, at.blockZ(view[2]) + 1);
            commands(1, forestTp(view[0], view[1], view[2] + 8, at.y() + 4, 180, 40));
            step(40, () -> cameraAt(middle.add(0, 17, 13), middle));
            step(30, () -> screenshot("omoritest_pyrefly_" + view[0] + "_" + view[1] + "_" + view[2] + ".png"));
        }
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, "gamemode survival", "fear @s spiders afraid");

        section("pyrefly_heights");
        // PYREFLY FOREST's plateaus raised (tools/headspace/Plateaus.java): 154's, and 156's walked up its stairs.
        HsWorld.Placement p156 = HsWorld.placement(156), p154 = HsWorld.placement(154);
        com.omori.omorimod.headspace.HsMap m154 = Headspace.map(154), m156 = Headspace.map(156);
        step(1, () -> check("the plateaus raised: 154's (its faces on their south side), 156's (its stairs in the middle of its south side)",
                m154.level(10, 7) == 1 && m154.kind(7, 8) == 'f' && m154.level(10, 11) == 0 && m156.level(16, 8) == 1
                        && m156.kind(16, 11) == 'r' && m156.kind(15, 11) == 'f' && m156.level(16, 12) == 0));
        commands(1, "class @s omori", "gamemode survival", "vastforest unlock all", "time set noon", "weather clear", "fear @s spiders overcome",
                "effect give @s minecraft:resistance 900 4 true", forestTp(156, 16.5F, 12.8F, p156.y() + 1, 180, 0));
        step(40, () -> mc.options.keyUp.setDown(true));
        step(40, () -> mc.options.keyUp.setDown(false));
        serverCheck(5, "...up 156's stairs onto its plateau (two blocks up)", player -> {
            LOGGER.info("[OMORITEST] after 156's stairs: {} (tile y {})", player.position(), Headspace.tileY(156, player.getZ()));
            return player.getY() > p156.y() + 2.9 && Headspace.tileY(156, player.getZ()) < 11;
        });
        step(1, () -> mc.options.hideGui = true);
        step(1, () -> cameraAt(new Vec3(p156.blockX(12), p156.y() + 9, p156.blockZ(15)), new Vec3(p156.blockX(16) + 1, p156.y() + 2, p156.blockZ(9))));
        step(30, () -> screenshot("omoritest_pyrefly_heights_156.png"));
        commands(1, forestTp(154, 10.5F, 13, p154.y() + 1, 180, 0));
        step(1, () -> cameraAt(new Vec3(p154.blockX(6), p154.y() + 9, p154.blockZ(14)), new Vec3(p154.blockX(10) + 1, p154.y() + 2, p154.blockZ(8))));
        step(40, () -> screenshot("omoritest_pyrefly_heights_154.png"));
        // 158's river sunk a block (tools/headspace/Sink.java), its banks standing, its bridge's side under it.
        HsWorld.Placement p158 = HsWorld.placement(158);
        step(1, () -> check("158's river sunk (its banks' and bridges' faces in its atlas)", Headspace.map(158).sunken(10, 14)
                && !Headspace.map(158).sunken(10, 12) && Headspace.map(158).banksU >= 0 && Headspace.map(158).bridgesU >= 0));
        commands(1, forestTp(158, 15.5F, 13.5F, p158.y() + 1, 90, 20));
        step(1, () -> cameraAt(new Vec3(p158.blockX(15), p158.y() + 3.5, p158.blockZ(16)), new Vec3(p158.blockX(10) + 1, p158.y() + 0.5, p158.blockZ(12) + 1)));
        step(40, () -> screenshot("omoritest_pyrefly_heights_158_bridge.png"));
        step(1, () -> cameraAt(new Vec3(p158.blockX(6), p158.y() + 6, p158.blockZ(19)), new Vec3(p158.blockX(10) + 1, p158.y() + 0.5, p158.blockZ(14))));
        step(30, () -> screenshot("omoritest_pyrefly_heights_158_river.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, "fear @s spiders afraid", "effect clear @s");

        section("glitch_foci");
        // PYREFLY FOREST's glitch foci (client/GlitchFoci, tools/headspace/Foci.java): at its flat cliffs (153's) and a
        // few anywhere; what stands near them glitching, the ground torn; its music skipping, out of tune a moment.
        HsWorld.Placement f153 = HsWorld.placement(153);
        Vec3 cliffFocus = new Vec3(f153.blockX(0) + 275 / 16.0, f153.y() + 1, f153.blockZ(0) + 256 / 16.0);
        step(1, () -> check("foci on PYREFLY FOREST's maps: 153's flat cliffs, and at least one anywhere on each",
                Headspace.map(153).foci.size() >= 10 && java.util.stream.IntStream.of(152, 153, 154, 155, 156, 157, 158, 159, 160, 161, 162, 163,
                        349, 350, 351, 352, 353, 354).allMatch(id -> !Headspace.map(id).foci.isEmpty())
                        && Headspace.map(153).foci.stream().anyMatch(f -> f[0] == 275 && f[1] == 256)));
        // (Below the cliff, by the pond: "Mari?" there, the forest's glitches with her.)
        commands(1, "class @s omori", "gamemode survival", "vastforest unlock all", "time set noon", "weather clear", "fear @s spiders overcome",
                "effect give @s minecraft:resistance 900 4 true", forestTp(153, 8.5F, 14.5F, f153.y() + 1, 180, 20));
        serverCheck(20, "(\"Mari?\" there: the forest's glitches with her)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        until(100, "...near 153's cliff focus, what stands glitches fully at its middle, less further off",
                () -> com.omori.omorimod.client.ForestGlitchTraces.near(cliffFocus.x, cliffFocus.z) > 0.9F
                        && com.omori.omorimod.client.GlitchFoci.weight(cliffFocus.x + 4, cliffFocus.z) < 0.8F
                        && com.omori.omorimod.client.GlitchFoci.weight(cliffFocus.x, cliffFocus.z + 12) == 0);
        int[] glitchesBefore = {0};
        step(1, () -> {
            mc.options.hideGui = true;
            glitchesBefore[0] = com.omori.omorimod.client.GlitchFoci.glitchesForTests();
            cameraAt(cliffFocus.add(0, 6, 9), cliffFocus.add(0, 1, 0));
        });
        step(30, () -> screenshot("omoritest_glitch_focus_cliff_0.png"));
        step(5, () -> screenshot("omoritest_glitch_focus_cliff_1.png"));
        until(600, "...its music glitching now and then near it (skipping, out of tune)", () -> com.omori.omorimod.client.GlitchFoci.glitchesForTests() > glitchesBefore[0]);
        int[] detunedBefore = {0};
        step(1, () -> detunedBefore[0] = com.omori.omorimod.client.GlitchFoci.detunedForTests());
        // (Its own music playing, once the music has started there: put out of tune a moment, now and then.)
        until(1500, "...the music playing put out of tune a moment (if any plays)", () -> !com.omori.omorimod.client.GlitchFoci.musicForTests()
                ? false : com.omori.omorimod.client.GlitchFoci.detunedForTests() > detunedBefore[0]);
        step(1, () -> LOGGER.info("[OMORITEST] music glitches near the focus: {}, out of tune: {} (music playing: {})",
                com.omori.omorimod.client.GlitchFoci.glitchesForTests() - glitchesBefore[0], com.omori.omorimod.client.GlitchFoci.detunedForTests(),
                com.omori.omorimod.client.GlitchFoci.musicForTests()));
        // One of the foci anywhere (162's, by its path).
        HsWorld.Placement f162 = HsWorld.placement(162);
        Vec3 anyFocus = new Vec3(f162.blockX(0) + 624 / 16.0, f162.y() + 1, f162.blockZ(0) + 336 / 16.0);
        // (Back in its own eyes first: its game says where it goes only then, and it would fall out of the world unseen.)
        step(1, () -> cameraAt(null, null));
        commands(1, forestTp(162, 19.5F, 10.5F, f162.y() + 1, 180, 30));
        step(40, () -> cameraAt(anyFocus.add(-5, 7, 8), anyFocus.add(0, 1, 0)));
        step(30, () -> screenshot("omoritest_glitch_focus_anywhere.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, "fear @s spiders afraid", "effect clear @s", "mari reset");

        section("foggy_pier");
        // The FOGGY BRIDGE's pier (map 326) with "Mari?" (headspace/FoggyPier): its walkway north to its end not there at
        // first; through the door of smoke with her, the door and its walkway there while in OMORI's sight, then gone;
        // walking about with her, her lines in turn (OMORI still while she speaks; HECTOR out of her pocket, his "..."
        // slowly with his face, into the IMPORTANT things); with the last both walkways there again; at the pier's end the
        // figure on the platform turns, looks at OMORI and fades away, KEY R behind OMORI.
        HsWorld.Placement pierAt = HsWorld.placement(326), eastAt = HsWorld.placement(101);
        commands(1, "class @s omori", "gamemode survival", "vastforest unlock all", "mari reset", "mari pier none", "pocket @s take hector",
                "keys @s take R", "effect give @s minecraft:resistance 900 4 true", "effect give @s minecraft:saturation 900 1 true", "time set noon",
                forestTp(326, 17.5F, 19.5F, pierAt.y() + 1, 180, 10));
        step(1, () -> SceneScreen.speed = 1);
        until(60, "the pier at first: its walkway north to its end not there (its part drawn without it)", () ->
                (com.omori.omorimod.client.FoggyPierClient.variant(326, 16, 16) & 1) != 0 && !com.omori.omorimod.client.FoggyPierClient.wayGoneForTests());
        step(5, () -> mc.options.keyUp.setDown(true));
        step(30, () -> mc.options.keyUp.setDown(false));
        serverCheck(2, "...walked into: a wall where it isn't", player -> {
            LOGGER.info("[OMORITEST] walking north from the maze's top walkway: at row {}", Headspace.tileY(326, player.getZ()));
            return Headspace.tileY(326, player.getZ()) > 18.9F;
        });
        // (From over the maze's top walkway: where the walkway north would be, the sea; within the fog.)
        commands(1, "gamemode spectator", forestTp(326, 17.5F, 22.5F, pierAt.y() + 6, 180, 30));
        step(1, () -> mc.options.hideGui = true);
        step(40, () -> screenshot("omoritest_pier_before_above.png"));
        step(1, () -> mc.options.hideGui = false);
        // Onto the pier through the EAST FOREST BRIDGE's door of smoke, "Mari?" following.
        commands(1, "gamemode survival", forestTp(101, 73.5F, 2.5F, eastAt.y() + 1, 180, 10));
        java.util.UUID[] pierMari = {null};
        serverCheck(20, "(\"Mari?\" following OMORI on the EAST FOREST BRIDGE)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            if (mari == null) return false;
            mari.teleportTo(player.getX(), player.getY(), player.getZ() + 2);
            pierMari[0] = mari.getUUID();
            return true;
        });
        serverCheck(5, "(OMORI into the bridge's way north)", player -> {
            player.teleportTo(player.serverLevel(), eastAt.blockX(73) + 1, eastAt.y() + 1, eastAt.blockZ(0) + 1, 180, 10);
            return true;
        });
        serverUntil(80, "through the door with \"Mari?\": on the pier, she just behind OMORI; its door to go once out of sight", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            boolean ok = Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 326 && mari != null && mari.getUUID().equals(pierMari[0])
                    && mari.distanceTo(player) < 4 && com.omori.omorimod.headspace.FoggyPier.stage(player) == com.omori.omorimod.headspace.FoggyPier.Stage.ARRIVED;
            if (ok) LOGGER.info("[OMORITEST] on the pier at {}, {} with \"Mari?\"", Headspace.tileX(326, player.getX()), Headspace.tileY(326, player.getZ()));
            return ok;
        });
        // Its door in sight (from the maze's south walkway, looking its way): still there.
        serverCheck(30, "(on the maze's south walkway, looking at the door; \"Mari?\" by OMORI)", player -> {
            player.teleportTo(player.serverLevel(), pierAt.blockX(21) + 1, pierAt.y() + 1, pierAt.blockZ(35) + 1, 45, 15);
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) mari.teleportTo(pierAt.blockX(22) + 1, pierAt.y() + 1, pierAt.blockZ(35) + 1);
            return true;
        });
        step(30, () -> check("the door in sight: the way back still there", com.omori.omorimod.client.FoggyPierClient.waySeenForTests()
                && com.omori.omorimod.client.FoggyPierClient.stage() == com.omori.omorimod.headspace.FoggyPier.Stage.ARRIVED
                && !com.omori.omorimod.client.FoggyPierClient.wayGoneForTests()));
        step(1, () -> mc.options.hideGui = true);
        step(1, () -> screenshot("omoritest_pier_door_in_sight.png"));
        step(1, () -> mc.options.hideGui = false);
        // Turned away from it: out of sight, gone.
        serverCheck(1, "(OMORI turned away from it)", player -> {
            player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), -135, 10);
            return true;
        });
        serverUntil(60, "out of OMORI's sight: the way back gone (lost on the pier)", player ->
                com.omori.omorimod.headspace.FoggyPier.stage(player) == com.omori.omorimod.headspace.FoggyPier.Stage.LOST);
        serverCheck(1, "...its walkway a wall for OMORI and \"Mari?\"", player -> {
            BlockPos p = new BlockPos(pierAt.blockX(17), pierAt.y() + 1, pierAt.blockZ(37));
            var state = player.level().getBlockState(p);
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            boolean wall = !state.getCollisionShape(player.level(), p, net.minecraft.world.phys.shapes.CollisionContext.of(player)).isEmpty();
            boolean mariWall = mari != null && !state.getCollisionShape(player.level(), p, net.minecraft.world.phys.shapes.CollisionContext.of(mari)).isEmpty();
            LOGGER.info("[OMORITEST] the way back's block {}: a wall for OMORI {}, for \"Mari?\" {}", state, wall, mariWall);
            return wall && mariWall;
        });
        until(20, "...its part drawn without it, its door of smoke gone", () -> (com.omori.omorimod.client.FoggyPierClient.variant(326, 16, 32) & 2) != 0
                && com.omori.omorimod.client.FoggyPierClient.wayGoneForTests());
        commands(1, "gamemode spectator", forestTp(326, 17.5F, 32.5F, pierAt.y() + 6, 0, 30));
        step(1, () -> mc.options.hideGui = true);
        step(40, () -> screenshot("omoritest_pier_lost_above.png"));
        commands(1, forestTp(326, 17.5F, 31.5F, pierAt.y() + 3, 0, 15));
        step(40, () -> screenshot("omoritest_pier_lost_where_door_was.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival", forestTp(326, 17.5F, 35.5F, pierAt.y() + 1, -90, 5));
        serverCheck(2, "(\"Mari?\" behind OMORI)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) mari.teleportTo(pierAt.blockX(16) + 1, pierAt.y() + 1, pierAt.blockZ(35) + 1);
            return true;
        });
        // Walking back and forth along the maze's south walkway: each of her lines in turn.
        String[][] pierLines = {{"pier.0"}, {"pier.1"}, {"pier.2"}, {"pier.3.0", "pier.3.1"}, {"pier.4.0", "pier.4.hector", "pier.4.1", "pier.4.got"}, {"pier.5"}};
        for (int n = 0; n < pierLines.length; n++) {
            String beat = "pier." + n;
            String[] lines = pierLines[n];
            step(1, () -> mc.options.keyUp.setDown(true));
            until(1500, "walking on with \"Mari?\": her line " + n, () -> {
                var p = mc.player;
                float tx = Headspace.tileX(326, p.getX());
                if (tx > 26) p.setYRot(90);
                if (tx < 7) p.setYRot(-90);
                return scene() != null && scene().stateForTests().startsWith(beat + " ");
            });
            step(1, () -> mc.options.keyUp.setDown(false));
            for (String line : lines) {
                String key = "headspace.omori.story." + line;
                until(200, "...\"" + line + "\"", () -> sceneLineIs(key));
                if (line.equals("pier.4.hector")) {
                    step(12, () -> {
                        int typed = scene() == null ? -1 : scene().typedForTests();
                        Component speaker = scene() == null ? null : scene().speaker();
                        LOGGER.info("[OMORITEST] HECTOR's line: speaker {}, {} letter(s) typed after 12 ticks, face {}", speaker == null ? null : speaker.getString(),
                                typed, com.omori.omorimod.client.MariFaces.other(scene().line()));
                        check("HECTOR says it, with his face, slowly (a dot or two typed after 12 ticks, not all three)", speaker != null
                                && speaker.getString().equals("HECTOR") && com.omori.omorimod.client.MariFaces.other(scene().line()) != null && typed >= 1 && typed < 3);
                    });
                    step(1, () -> screenshot("omoritest_pier_hector.png"));
                }
                if (line.equals("pier.4.got")) {
                    serverCheck(1, "HECTOR in OMORI's IMPORTANT things", player -> com.omori.omorimod.pocket.PocketUtil.get(player)
                            .count(com.omori.omorimod.pocket.PocketItem.HECTOR) == 1);
                    step(10, () -> screenshot("omoritest_pier_hector_got.png"));
                }
                if (line.equals("pier.5")) {
                    step(20, () -> screenshot("omoritest_pier_see_something.png"));
                    serverCheck(1, "with her last line, both walkways there again", player ->
                            com.omori.omorimod.headspace.FoggyPier.stage(player) == com.omori.omorimod.headspace.FoggyPier.Stage.FOUND);
                }
                if (line.equals("pier.0") || line.equals("pier.3.1")) {
                    step(10, () -> screenshot("omoritest_" + line.replace('.', '_') + ".png"));
                }
                advance(key);
            }
        }
        until(60, "...drawn there again (its door too)", () -> com.omori.omorimod.client.FoggyPierClient.variant(326, 16, 16) == 0
                && com.omori.omorimod.client.FoggyPierClient.variant(326, 16, 32) == 0 && !com.omori.omorimod.client.FoggyPierClient.wayGoneForTests());
        // To the pier's end: the figure on the platform.
        commands(1, forestTp(326, 17.5F, 19.5F, pierAt.y() + 1, 180, 0));
        serverCheck(2, "(\"Mari?\" behind OMORI)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) mari.teleportTo(pierAt.blockX(19) + 1, pierAt.y() + 1, pierAt.blockZ(19) + 1);
            return true;
        });
        step(20, () -> mc.options.hideGui = true);
        step(1, () -> screenshot("omoritest_pier_reach.png"));
        step(1, () -> mc.options.hideGui = false);
        step(1, () -> mc.options.keyUp.setDown(true));
        until(100, "walked to the pier's end (its walkway there now): the figure on the platform", () ->
                scene() != null && scene().stateForTests().startsWith("pier_figure "));
        step(1, () -> mc.options.keyUp.setDown(false));
        step(4, () -> screenshot("omoritest_pier_figure_0.png"));
        until(30, "...it turns (left)", () -> com.omori.omorimod.client.FoggyPierClient.figureDirForTests() == 4);
        step(3, () -> screenshot("omoritest_pier_figure_1.png"));
        until(30, "...it looks at OMORI", () -> com.omori.omorimod.client.FoggyPierClient.figureDirForTests() == 2);
        step(5, () -> screenshot("omoritest_pier_figure_2.png"));
        until(40, "...it fades away", () -> com.omori.omorimod.client.FoggyPierClient.figureAlpha() < 0.7F);
        step(1, () -> screenshot("omoritest_pier_figure_3.png"));
        serverUntil(80, "...gone: KEY R just behind OMORI", player -> {
            var keys = player.level().getEntitiesOfClass(com.omori.omorimod.hangman.KeyEntity.class, player.getBoundingBox().inflate(3),
                    k -> k.letter() == 'R');
            return com.omori.omorimod.headspace.FoggyPier.stage(player) == com.omori.omorimod.headspace.FoggyPier.Stage.DONE && !keys.isEmpty();
        });
        step(5, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(35);
            mc.options.hideGui = true;
        });
        step(10, () -> screenshot("omoritest_pier_key_behind.png"));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(1, "the way back a walkway again (no wall)", player -> {
            BlockPos p = new BlockPos(pierAt.blockX(17), pierAt.y() + 1, pierAt.blockZ(37));
            return player.level().getBlockState(p).getCollisionShape(player.level(), p, net.minecraft.world.phys.shapes.CollisionContext.of(player)).isEmpty();
        });
        commands(1, "mari reset", "mari pier none", "pocket @s take hector", "keys @s take R", "kill @e[type=omori:key,distance=..20]", "effect clear @s");
        step(1, () -> SceneScreen.speed = 1);

        section("train_stairs");
        // (Where map 103's ground had OMORI's stairs drawn flat, by the way to the TRAIN STATION: grass.)
        commands(1, "class @s omori", "gamemode spectator", "vastforest unlock all", "time set noon",
                forestTp(103, 17.5F, 19.5F, HsWorld.placement(103).y() + 9, 180, 40));
        step(1, () -> mc.options.hideGui = true);
        step(60, () -> screenshot("omoritest_train_stairs_gone.png"));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode survival");

        section("hector_whispers");
        // HECTOR in OMORI's IMPORTANT things (hector/Hector): "someone is near" (another player within 200 blocks) and
        // "someone is watching" (one looking at OMORI, nothing in between), in his small voice with his face, each once
        // every 30 s; not with what he tells turned off (OMORI menu: POCKET, IMPORTANT, HECTOR), nor in a fight with a player.
        // (HECTOR alone in the POCKET, whatever the world's copy has there: his choices in the menu are found by the keys.)
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "pocket @s take all 99", "pocket @s take hall_key",
                "pocket @s give hector", "hector set near on", "hector set watching on", "hector cooldown reset",
                "execute in minecraft:overworld run fill 995 -60 1003 1006 -56 1007 air", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        net.neoforged.neoforge.common.util.FakePlayer[] someone = {null};
        serverCheck(30, "nobody else about: HECTOR says nothing", player -> com.omori.omorimod.hector.Hector.near(player) == null
                && com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) == 0);
        serverCheck(1, "(another player 60 blocks off, looking away)", player -> {
            someone[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(player.serverLevel(),
                    new com.mojang.authlib.GameProfile(java.util.UUID.fromString("00000000-0000-0000-0000-0000000004ec"), "Someone"));
            someone[0].moveTo(1000.5, -60, 1060.5, 0, 0);
            if (!player.serverLevel().players().contains(someone[0])) player.serverLevel().players().add(someone[0]);
            return true;
        });
        until(40, "someone within 200 blocks: HECTOR says \"someone is near\"", () -> boxSays("headspace.omori.hector.near"));
        step(4, () -> screenshot("omoritest_hector_near.png"));
        serverCheck(1, "...not again for 30 s", player -> com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) > 500);
        serverCheck(1, "(they come and look at OMORI, 10 blocks off)", player -> {
            someone[0].moveTo(1000.5, -60, 1010.5, 180, 0);
            com.omori.omorimod.hector.Hector.resetCooldowns(player);
            return true;
        });
        until(40, "looked at: HECTOR says \"someone is watching\"", () -> boxSays("headspace.omori.hector.watching"));
        step(4, () -> screenshot("omoritest_hector_watching.png"));
        commands(1, "execute in minecraft:overworld run fill 998 -60 1005 1003 -56 1005 stone", "hector cooldown reset");
        until(60, "...a wall in between: not watching, only near", () -> boxSays("headspace.omori.hector.near"));
        serverCheck(1, "...(nobody watching)", player -> com.omori.omorimod.hector.Hector.watching(player) == null);
        commands(1, "execute in minecraft:overworld run fill 998 -60 1005 1003 -56 1005 air", "hector set near off", "hector set watching off", "hector cooldown reset");
        serverCheck(40, "both turned off: HECTOR says nothing", player ->
                com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) == 0
                        && com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.WATCHING) == 0);
        commands(1, "hector set near on", "hector set watching on", "hector cooldown reset");
        serverCheck(1, "(the other player hits OMORI)", player -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().playerAttack(someone[0]), 1);
            // (His lines ready again from here: none said just before the hit.)
            com.omori.omorimod.hector.Hector.resetCooldowns(player);
            return com.omori.omorimod.battle.OmoriBattle.inPlayerCombat(player);
        });
        serverCheck(40, "in a fight with another player: HECTOR says nothing", player -> {
            LOGGER.info("[OMORITEST] in the fight: in player combat {} near cooldown {} watching cooldown {}", com.omori.omorimod.battle.OmoriBattle.inPlayerCombat(player),
                    com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR),
                    com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.WATCHING));
            return com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) == 0
                    && com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.WATCHING) == 0;
        });
        serverCheck(1, "(gone)", player -> {
            player.serverLevel().players().remove(someone[0]);
            return true;
        });
        // His choices in the OMORI menu: POCKET, IMPORTANT, HECTOR.
        step(60, () -> mc.setScreen(new com.omori.omorimod.client.OmoriMenuScreen()));
        int[] menuKeys = {GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_Z};
        for (int key : menuKeys) {
            step(3, () -> mc.screen.keyPressed(key, 0, 0));
        }
        step(5, () -> screenshot("omoritest_hector_menu.png"));
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_Z, 0, 0));
        step(3, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_DOWN, 0, 0));
        step(3, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_Z, 0, 0));
        step(5, () -> screenshot("omoritest_hector_menu_off.png"));
        serverCheck(5, "in the menu: \"someone near\" and \"someone watching\" each turned off (the server keeps it)", player -> {
            var s = com.omori.omorimod.hector.Hector.settings(player);
            LOGGER.info("[OMORITEST] HECTOR tells: near {}, watching {}", s.near(), s.watching());
            return !s.near() && !s.watching();
        });
        step(1, () -> mc.screen.keyPressed(GLFW.GLFW_KEY_Z, 0, 0));
        serverCheck(5, "...on again", player -> !com.omori.omorimod.hector.Hector.settings(player).near()
                && com.omori.omorimod.hector.Hector.settings(player).watching());
        step(1, () -> mc.setScreen(null));
        commands(1, "hector set near on", "hector set watching on", "hector say near");
        until(20, "/hector say near: his line at once", () -> boxSays("headspace.omori.hector.near"));
        // Not in WHITE SPACE: someone there, near, looking at OMORI, and he says nothing.
        serverCheck(1, "(to WHITE SPACE, no arrival; someone there)", player -> {
            WhiteSpace.skipNextArrival(player);
            WhiteSpace.send(player);
            com.omori.omorimod.hector.Hector.resetCooldowns(player);
            var whiteSpace = player.serverLevel();
            someone[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(whiteSpace,
                    new com.mojang.authlib.GameProfile(java.util.UUID.fromString("00000000-0000-0000-0000-0000000004ec"), "Someone"));
            someone[0].moveTo(player.getX(), player.getY(), player.getZ() + 6, 180, 0);
            if (!whiteSpace.players().contains(someone[0])) whiteSpace.players().add(someone[0]);
            return WhiteSpace.isIn(player.level()) && com.omori.omorimod.hector.Hector.near(player) != null;
        });
        serverCheck(40, "in WHITE SPACE: HECTOR says nothing (someone near and watching all the same)", player ->
                com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.NEAR) == 0
                        && com.omori.omorimod.hector.Hector.cooldownLeft(player, com.omori.omorimod.hector.Hector.Line.WATCHING) == 0);
        serverCheck(1, "(gone; out of WHITE SPACE)", player -> {
            player.serverLevel().players().remove(someone[0]);
            WhiteSpace.leave(player);
            return true;
        });
        commands(1, "pocket @s take hector", "hector cooldown reset");

        section("omori_sits");
        // OMORI sits down on the ground after ten seconds still in WHITE SPACE or at a picnic (sit/Sitting; client/SitClient):
        // squatting, then its legs out in front of it, its hands in its lap, its own eyes lower; up at once as it moves.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "mari reset");
        serverCheck(1, "(to WHITE SPACE: no arrival)", player -> {
            WhiteSpace.skipNextArrival(player);
            return true;
        });
        commands(1, "whitespace @s");
        step(20, () -> {
            if (mc.screen != null) mc.setScreen(null);
        });
        serverCheck(1, "in WHITE SPACE, on its feet", player -> WhiteSpace.isIn(player.level()) && !com.omori.omorimod.sit.Sitting.sitting(player));
        serverCheck(150, "still 7.5 s: not sat yet", player -> {
            LOGGER.info("[OMORITEST] still for {} ticks", com.omori.omorimod.sit.Sitting.stillFor(player));
            return !com.omori.omorimod.sit.Sitting.sitting(player);
        });
        serverUntil(80, "still 10 s: OMORI sits down", com.omori.omorimod.sit.Sitting::sitting);
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(10, () -> screenshot("omoritest_sit_squat.png"));
        step(16, () -> {
            check("...sat on its client too, its knees bending (BentLimbs)", com.omori.omorimod.client.SitClient.amount(mc.player, 1) >= 0.99F
                    && com.omori.omorimod.client.DefeatClient.bends(mc.player) != null);
            screenshot("omoritest_sit_whitespace_front.png");
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(10, () -> screenshot("omoritest_sit_whitespace_back.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(4, () -> {
            double eye = mc.gameRenderer.getMainCamera().getPosition().y - mc.player.getY();
            LOGGER.info("[OMORITEST] sat: its eyes {} over its feet", eye);
            check("...its own eyes lower (first person)", eye < mc.player.getEyeHeight() - 0.4);
            screenshot("omoritest_sit_whitespace_first.png");
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(sideOf(mc.player, 2.4, 0.9, 0.3), mc.player.position().add(0, 0.45, 0));
        });
        step(5, () -> screenshot("omoritest_sit_whitespace_side.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        step(2, () -> check("moving: up at once (its client)", !com.omori.omorimod.client.SitClient.sitting(mc.player)));
        step(4, () -> mc.options.keyUp.setDown(false));
        serverCheck(2, "...and for everyone (the server)", player -> !com.omori.omorimod.sit.Sitting.sitting(player));
        step(4, () -> check("...on its feet", com.omori.omorimod.client.SitClient.amount(mc.player, 1) == 0));
        // By one of the Vast Forest's picnics (the PLAYGROUND's): the same.
        commands(1, "whitespace @s leave", forestTp(92, 13.5F, 18.5F, 1, 135, 10));
        serverCheck(30, "by the PLAYGROUND's picnic: where OMORI may sit", player -> com.omori.omorimod.sit.Sitting.atPicnic(player)
                && com.omori.omorimod.sit.Sitting.canSit(player));
        serverUntil(220, "still 10 s there: OMORI sits down", com.omori.omorimod.sit.Sitting::sitting);
        step(22, () -> {
            mc.options.hideGui = true;
            cameraAt(sideOf(mc.player, 3, 1.3, 0.5), mc.player.position().add(0, 0.4, 0));
        });
        step(5, () -> screenshot("omoritest_sit_picnic.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        step(1, () -> mc.options.keyJump.setDown(true));
        step(3, () -> mc.options.keyJump.setDown(false));
        serverCheck(3, "jumping: up again", player -> !com.omori.omorimod.sit.Sitting.sitting(player));
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(30, "...and not in the Overworld (nor WHITE SPACE, nor a picnic)", player -> !com.omori.omorimod.sit.Sitting.canSit(player));

        section("mari_gathers");
        // "Mari?"'s fight at her picnic (headspace/MariPicnic; client/MariPoses): to her basket, down on one knee by it, her
        // right arm in it rummaging, out with a thing in her hand, up again; each thing thrown overarm, her arm back first.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "mari reset", forestTp(92, 30, 30, 1, 180, 10));
        step(30, () -> SceneScreen.speed = 10);
        serverCheck(1, "(\"Mari?\" following)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        step(20, () -> { });
        serverCheck(1, "(her picnic made at once)", player -> com.omori.omorimod.headspace.MariPicnic.makeForTests(player, maris(player).get(0)));
        serverCheck(5, "(OMORI in it, away from her basket)", player -> {
            var p = picnics(player).get(0);
            player.connection.teleport(p.getX() + (p.alongX() ? 2 : 0), p.getY(), p.getZ() + (p.alongX() ? 0 : 2), 0, 0);
            return true;
        });
        serverCheck(2, "at her picnic: where OMORI may sit too", com.omori.omorimod.sit.Sitting::atPicnic);
        net.neoforged.neoforge.common.util.FakePlayer[] gatherBully = {null};
        serverCheck(1, "a bully hits OMORI: her fight", player -> {
            var level = player.serverLevel();
            var p = picnics(player).get(0);
            Vec3 out = outsidePicnic(player, p);
            player.connection.teleport(out.x, out.y, out.z, 0, 0);
            gatherBully[0] = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.fromString("00000000-0000-0000-0000-00000000b011"), "Bully"));
            Vec3 away = p.position().subtract(out).multiply(1, 0, 1).normalize().scale(7);
            gatherBully[0].moveTo(p.getX() + away.x, p.getY(), p.getZ() + away.z, 0, 0);
            if (!level.players().contains(gatherBully[0])) level.players().add(gatherBully[0]);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().playerAttack(gatherBully[0]), 2);
            return com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0)).fighting();
        });
        int[] going = {0};
        serverUntil(140, "...to her basket: down on one knee by it", player -> {
            var mari = maris(player).get(0);
            var p = picnics(player).get(0);
            if (going[0]++ % 10 == 0 || mari.gatherAt() >= 0) {
                LOGGER.info("[OMORITEST] to her basket: at {} basket {} nav done {} delta {} kneeling {}", mari.position(), p.basket(),
                        mari.getNavigation().isDone(), mari.getDeltaMovement(), mari.gatherAt() >= 0);
            }
            return mari.gatherAt() >= 0;
        });
        step(1, () -> {
            var mari = clientMari();
            var picnic = mari == null ? null : mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.PicnicEntity.class,
                    mari.getBoundingBox().inflate(8)).stream().findFirst().orElse(null);
            if (picnic == null) return;
            mc.options.hideGui = true;
            // From her side (the one away from her MAILBOX, if it is there), a little ahead of her, over her.
            Vec3 ahead = picnic.basket().subtract(mari.position()).multiply(1, 0, 1).normalize(), side = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 mailbox = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariMailboxEntity.class, mari.getBoundingBox().inflate(8))
                    .stream().findFirst().map(net.minecraft.world.entity.Entity::position).orElse(null);
            if (mailbox != null && mailbox.subtract(mari.position()).dot(side) > 0) side = side.scale(-1);
            cameraAt(mari.position().add(side.scale(3.4)).add(ahead.scale(0.6)).add(0, 1.7, 0), mari.position().add(ahead.scale(0.45)).add(0, 0.5, 0));
        });
        step(7, () -> screenshot("omoritest_mari_gather_kneel.png"));
        step(6, () -> {
            var mari = clientMari();
            check("knelt, her arm in the basket: her knees and elbows bending (BentLimbs), lower",
                    mari != null && com.omori.omorimod.client.DefeatClient.bends(mari) != null
                            && com.omori.omorimod.client.MariPoses.drop(mari, 1) > 0.2F);
            screenshot("omoritest_mari_gather_rummage.png");
        });
        step(10, () -> {
            var mari = clientMari();
            check("...out with a thing in her hand", mari != null && !mari.getMainHandItem().isEmpty());
            screenshot("omoritest_mari_gather_out.png");
        });
        step(5, () -> screenshot("omoritest_mari_gather_up.png"));
        until(60, "her arm back for a throw, the thing still in her hand", () -> {
            var mari = clientMari();
            return mari != null && mari.gatherAt() < 0 && mari.throwAt() >= 0 && mc.level.getGameTime() >= mari.throwAt() - 1
                    && !mari.getMainHandItem().isEmpty();
        });
        step(0, () -> screenshot("omoritest_mari_throw_back.png"));
        step(2, () -> screenshot("omoritest_mari_throw_over.png"));
        serverCheck(20, "...thrown", player -> com.omori.omorimod.headspace.MariPicnic.state(maris(player).get(0)).thrown() >= 1);
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "(the bully gone)", player -> {
            player.serverLevel().players().remove(gatherBully[0]);
            return true;
        });
        serverUntil(260, "the fight over: nothing in her hand, sat by her basket again", player -> {
            var mari = maris(player).get(0);
            return !com.omori.omorimod.headspace.MariPicnic.state(mari).fighting() && mari.getMainHandItem().isEmpty()
                    && mari.gatherAt() < 0 && mari.isPassenger();
        });
        commands(1, "mari reset");

        section("white_space_chase");
        // Chased into WHITE SPACE (whitespace/WhiteSpaceChase; client/WhiteSpaceChaseClient): OMORI defeated, through its
        // door; someone who isn't an OMORI after it through it (fake players here, each drawn by a stand-in) cuts its
        // arrival short: BLACK SPACE's photo a moment, black, OMORI's face (whoever came hidden right behind its head),
        // the camera drawing back as OMORI turns round, its knife out, whoever came 20 blocks behind it (side by side), the
        // door they came out of open behind them; nobody moving or fighting meanwhile; once (anyone after it later: nothing).
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "mari reset",
                "execute in minecraft:overworld run fill 990 -60 990 1010 -55 1010 air",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(20, () -> WhiteSpaceIntroScreen.speed = 1);
        commands(1, "kill @s");
        serverCheck(20, "defeated: its door came, for it", player -> {
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class, player.getBoundingBox().inflate(12));
            return com.omori.omorimod.battle.OmoriDefeat.active(player) && !doors.isEmpty() && player.getUUID().equals(doors.get(0).cameFor());
        });
        until(200, "...taken through it: its arrival in WHITE SPACE", () -> mc.screen instanceof WhiteSpaceIntroScreen && WhiteSpaceClient.inWhiteSpace());
        step(60, () -> screenshot("omoritest_chase_arrival.png"));
        net.neoforged.neoforge.common.util.FakePlayer[] chasers = {null, null, null};
        serverCheck(1, "someone who isn't an OMORI after it, through its door: cut to at once, they 20 blocks behind it", player -> {
            chasers[0] = chaserIn(player, "00000000-0000-0000-0000-0000000c4a50", "Chaser");
            com.omori.omorimod.whitespace.WhiteSpaceChase.chaserCame(chasers[0], player.getUUID());
            Vec3 spot = com.omori.omorimod.whitespace.WhiteSpaceChase.placeForTests(player, 0);
            LOGGER.info("[OMORITEST] chase: OMORI at {} chaser at {} ({} from it)", player.position(), chasers[0].position(), spot.distanceTo(player.position()));
            return com.omori.omorimod.whitespace.WhiteSpaceChase.startedAt(player) >= 0 && chasers[0].position().distanceTo(spot) < 0.1
                    && Math.abs(spot.distanceTo(player.position()) - 20) < 0.1;
        });
        until(20, "...its arrival cut short, no music, the cinematic's camera", () -> com.omori.omorimod.client.WhiteSpaceChaseClient.running()
                && !(mc.screen instanceof WhiteSpaceIntroScreen) && mc.getCameraEntity() != mc.player
                && !mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC));
        step(1, () -> check("...whoever came (not really there here) drawn as a stand-in", mc.level.getEntity(chasers[0].getId())
                instanceof net.minecraft.client.player.RemotePlayer));
        step(0, () -> screenshot("omoritest_chase_cut_flash.png"));
        step(7, () -> screenshot("omoritest_chase_cut_black.png"));
        step(12, () -> {
            var camera = com.omori.omorimod.client.WhiteSpaceChaseClient.cameraForTests();
            Vec3 head = mc.player.position().add(0, 1.72, 0), cam = camera == null ? Vec3.ZERO : camera.position();
            Vec3 toChaser = chasers[0].position().add(0, 1.62, 0).subtract(cam), toHead = head.subtract(cam);
            double angle = Math.toDegrees(Math.acos(toChaser.normalize().dot(toHead.normalize())));
            LOGGER.info("[OMORITEST] face: camera {} from OMORI's head, whoever came {} degrees off it", cam.distanceTo(head), angle);
            check("OMORI's face close, whoever came right behind its head (hidden)", camera != null && cam.distanceTo(head) < 0.9 && angle < 8);
            screenshot("omoritest_chase_face.png");
        });
        step(18, () -> { });
        serverCheck(0, "someone else after it meanwhile: beside the first", player -> {
            chasers[1] = chaserIn(player, "00000000-0000-0000-0000-0000000c4a51", "Another");
            com.omori.omorimod.whitespace.WhiteSpaceChase.chaserCame(chasers[1], player.getUUID());
            return chasers[1].position().distanceTo(com.omori.omorimod.whitespace.WhiteSpaceChase.placeForTests(player, 1)) < 0.1;
        });
        step(1, () -> check("...drawn too", mc.level.getEntity(chasers[1].getId()) instanceof net.minecraft.client.player.RemotePlayer));
        step(1, () -> mc.options.keyUp.setDown(true));
        serverCheck(1, "nobody fights meanwhile", player -> {
            float before = chasers[0].getHealth();
            player.attack(chasers[0]);
            return chasers[0].getHealth() == before;
        });
        step(5, () -> mc.options.keyUp.setDown(false));
        step(8, () -> screenshot("omoritest_chase_turning.png"));
        step(20, () -> screenshot("omoritest_chase_turning_2.png"));
        step(25, () -> {
            check("...OMORI turned round, its arms relaxed (nothing bending), its knife in its hand",
                    com.omori.omorimod.client.WhiteSpaceChaseClient.knifeOut(mc.player) && com.omori.omorimod.client.DefeatClient.bends(mc.player) == null);
            screenshot("omoritest_chase_ready.png");
        });
        until(40, "over: the camera back in OMORI's own eyes", () -> !com.omori.omorimod.client.WhiteSpaceChaseClient.running()
                && mc.getCameraEntity() == mc.player);
        serverCheck(2, "...OMORI where it was (it didn't move), turned round to them; the door they came out of open behind them", player -> {
            Vec3 behind = com.omori.omorimod.whitespace.WhiteSpaceChase.placeForTests(player, 0);
            Vec3 away = behind.subtract(player.position()).normalize();
            var doors = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.battle.WhiteDoorEntity.class,
                    new net.minecraft.world.phys.AABB(behind, behind).inflate(6, 3, 6));
            float yaw = net.minecraft.util.Mth.wrapDegrees(player.getYRot());
            LOGGER.info("[OMORITEST] after the chase: OMORI at {} yaw {} doors {}", player.position(), yaw, doors.stream().map(d -> d.position() + (d.isOpen() ? " open" : "")).toList());
            return player.position().distanceTo(WhiteSpace.SPAWN) < 0.1 && Math.abs(Math.abs(yaw) - 180) < 1 && !doors.isEmpty()
                    && doors.get(0).isOpen() && !doors.get(0).mayGoThrough(player)
                    && doors.get(0).position().subtract(behind).dot(away) > 3;
        });
        serverCheck(1, "anyone after it now that it is over: nothing", player -> {
            long started = com.omori.omorimod.whitespace.WhiteSpaceChase.startedAt(player);
            chasers[2] = chaserIn(player, "00000000-0000-0000-0000-0000000c4a52", "Late");
            com.omori.omorimod.whitespace.WhiteSpaceChase.chaserCame(chasers[2], player.getUUID());
            return com.omori.omorimod.whitespace.WhiteSpaceChase.startedAt(player) == started
                    && !com.omori.omorimod.whitespace.WhiteSpaceChase.playing(player.level());
        });
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(10, () -> screenshot("omoritest_chase_after.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(1, "(the fake ones gone)", player -> {
            for (var chaser : chasers) {
                if (chaser != null) player.serverLevel().players().remove(chaser);
            }
            return true;
        });
        step(1, () -> {
            for (var chaser : chasers) {
                if (chaser != null && mc.level != null) mc.level.removeEntity(chaser.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
        });
        commands(1, "whitespace @s leave");
        // /whitespace chase, to try it alone: from outside WHITE SPACE (its arrival first, cut short a moment later), 3 made
        // up after it, drawn as stand-ins, gone again once it is over.
        commands(1, "whitespace chase 3");
        until(40, "/whitespace chase: to WHITE SPACE, its arrival", () -> mc.screen instanceof WhiteSpaceIntroScreen && WhiteSpaceClient.inWhiteSpace());
        java.util.List<Integer> madeUp = new java.util.ArrayList<>();
        until(160, "...cut short a moment later: 3 after it, each drawn where they stand", () -> {
            var ids = com.omori.omorimod.client.WhiteSpaceChaseClient.chasersForTests();
            if (!com.omori.omorimod.client.WhiteSpaceChaseClient.running() || ids.size() < 3 || mc.screen instanceof WhiteSpaceIntroScreen) return false;
            java.util.Set<String> places = new java.util.HashSet<>();
            for (int id : ids) {
                if (!(mc.level.getEntity(id) instanceof net.minecraft.client.player.RemotePlayer standIn)) return false;
                places.add(standIn.blockPosition().toShortString());
            }
            madeUp.clear();
            madeUp.addAll(ids);
            return places.size() == 3;
        });
        step(95, () -> screenshot("omoritest_chase_command.png"));
        until(40, "...over: its fight on, whoever came still there", () -> !com.omori.omorimod.client.WhiteSpaceChaseClient.running()
                && com.omori.omorimod.client.WhiteSpaceFightMusic.phase() == com.omori.omorimod.whitespace.WhiteSpaceChase.PHASE
                && madeUp.stream().allMatch(id -> mc.level.getEntity(id) != null));
        serverCheck(1, "(they are gone)", player -> {
            com.omori.omorimod.whitespace.WhiteSpaceChase.leaveForTests(player);
            return true;
        });
        until(20, "...gone: its fight over, the stand-ins gone", () -> com.omori.omorimod.client.WhiteSpaceFightMusic.phase() == 0
                && madeUp.stream().allMatch(id -> mc.level.getEntity(id) == null));
        serverCheck(2, "...and the made-up ones gone from WHITE SPACE", player -> player.serverLevel().players().stream()
                .noneMatch(p -> p instanceof net.neoforged.neoforge.common.util.FakePlayer));
        commands(1, "whitespace @s leave");

        section("white_space_fight");
        // After the chase, its fight (WhiteSpaceChase; client/WhiteSpaceFightMusic): OMORI's boss theme ("OMORI") with its
        // first phase's white noise, for everyone in WHITE SPACE, shown as it starts (client/NowPlaying: its record, its
        // title, composer and [----] 0.00-4.13); none who came left in it: it fades away (5 s), quiet (10 s), WHITE SPACE's
        // own comes back up (5 s), shown too. The song info switched off and on again from the pause menu.
        List<String> heard = new ArrayList<>();
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) -> {
                    if (event.getSound() != null) heard.add(event.getSound().getLocation().toString());
                }));
        // ("Mari?" not following: not in front of its camera.)
        commands(1, "mari reset", "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral");
        serverCheck(1, "(to WHITE SPACE, no arrival)", player -> {
            WhiteSpace.skipNextArrival(player);
            return true;
        });
        commands(1, "whitespace @s");
        step(20, () -> {
            if (mc.screen != null) mc.setScreen(null);
            heard.clear();
        });
        // (Watched in third person, from in front: its cutscene from its own camera all the same.)
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        commands(1, "whitespace chase 2");
        until(60, "(chased)", com.omori.omorimod.client.WhiteSpaceChaseClient::running);
        until(60, "in third person (in front of OMORI): its cutscene from its own camera, the way it looks", () -> {
            net.minecraft.world.entity.Entity camera = com.omori.omorimod.client.WhiteSpaceChaseClient.cameraForTests();
            return camera != null && mc.getCameraEntity() == camera && seenFrom(camera.position(), camera.getLookAngle());
        });
        step(30, () -> screenshot("omoritest_fight_chase_third_person.png"));
        until(140, "its end: its fight, OMORI's boss theme and its white noise for everyone there; WHITE SPACE's music waits", () ->
                !com.omori.omorimod.client.WhiteSpaceChaseClient.running() && com.omori.omorimod.client.WhiteSpaceFightMusic.phase() == 1
                        && "fight".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests())
                        && heard.contains("omori:music.boss_omori") && heard.contains("omori:music.boss_omori_noise")
                        && !mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC));
        until(20, "...shown as it starts: \"OMORI\" (Pedro Silva, 4.13)", () -> "OMORI".equals(com.omori.omorimod.client.NowPlaying.shownForTests()));
        step(1, () -> {
            check("...over: in front of OMORI again (its own camera mode)", mc.getCameraEntity() == mc.player
                    && mc.gameRenderer.getMainCamera().isDetached());
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        step(29, () -> screenshot("omoritest_fight_now_playing.png"));
        step(1, () -> check("...still there 1.5 s in", "OMORI".equals(com.omori.omorimod.client.NowPlaying.shownForTests())));
        until(40, "...away by itself 3 s in", () -> com.omori.omorimod.client.NowPlaying.shownForTests() == null);
        step(10, () -> mc.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
        step(1, () -> check("Escape: up again, over the pause menu", "OMORI".equals(com.omori.omorimod.client.NowPlaying.shownForTests())));
        step(12, () -> screenshot("omoritest_fight_pause_menu.png"));
        step(1, () -> {
            var button = mc.screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button b
                    && b.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals("menu.omori.now_playing")).findFirst();
            button.ifPresent(b -> ((net.minecraft.client.gui.components.Button) b).onPress());
            check("the pause menu's switch: the song info off, away", button.isPresent() && !com.omori.omorimod.OmoriClientConfig.NOW_PLAYING.get()
                    && com.omori.omorimod.client.NowPlaying.shownForTests() == null);
        });
        step(12, () -> screenshot("omoritest_fight_pause_switch.png"));
        step(1, () -> {
            mc.screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button b
                    && b.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals("menu.omori.now_playing"))
                    .findFirst().ifPresent(b -> ((net.minecraft.client.gui.components.Button) b).onPress());
            check("...on again: up again", com.omori.omorimod.OmoriClientConfig.NOW_PLAYING.get()
                    && "OMORI".equals(com.omori.omorimod.client.NowPlaying.shownForTests()));
            mc.setScreen(null);
        });
        step(1, () -> check("...back in the game: away again", com.omori.omorimod.client.NowPlaying.shownForTests() == null));
        serverCheck(5, "(none who came left in it)", player -> {
            com.omori.omorimod.whitespace.WhiteSpaceChase.leaveForTests(player);
            return true;
        });
        until(20, "...its fight over: its music fading away", () -> com.omori.omorimod.client.WhiteSpaceFightMusic.phase() == 0
                && "fading".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests()));
        step(110, () -> check("...away after 5 s: quiet, WHITE SPACE's music still waiting", "quiet".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests())
                && !mc.getMusicManager().isPlayingMusic(WhiteSpaceClient.MUSIC)));
        step(1, heard::clear);
        until(220, "...10 s quiet, then WHITE SPACE's music coming back up", () -> "back".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests())
                && heard.contains("omori:music.white_space"));
        until(20, "...shown too: \"WHITE SPACE\"", () -> "WHITE SPACE".equals(com.omori.omorimod.client.NowPlaying.shownForTests()));
        step(5, () -> screenshot("omoritest_fight_white_space_back.png"));
        commands(1, "whitespace @s leave");
        until(40, "out of WHITE SPACE: nothing more of it", () -> "none".equals(com.omori.omorimod.client.WhiteSpaceFightMusic.stateForTests()));

        section("cinematic_camera");
        // The cinematics whatever the player's camera mode (F5; CameraFix.cinematic, CameraMixin): a cinematic's own camera
        // (a marker) seen from where it is, the way it looks (not 4 blocks behind it, nor turned round); OMORI's eyes
        // turned for a scene (ForestStoryClient.focus, as for a fear showing itself or MARI's picture) seen from them; the
        // player's own mode again once over.
        commands(1, "mari reset", "class @s omori", "gamemode survival", "effect clear @s",
                "execute in minecraft:overworld run fill 990 -60 990 1010 -55 1010 air",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        net.minecraft.world.entity.Marker[] film = {null};
        step(20, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            film[0] = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
            film[0].moveTo(mc.player.getX() + 3, mc.player.getY() + 2, mc.player.getZ() - 2, 40, 10);
            film[0].setOldPosAndRot();
            com.omori.omorimod.client.CameraFix.cameraOn(film[0]);
        });
        until(10, "third person, from behind: a cinematic's camera where it is, the way it looks", () -> seenFrom(film[0].position(), film[0].getLookAngle()));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        until(10, "...from in front: the same, not turned round", () -> seenFrom(film[0].position(), film[0].getLookAngle()));
        step(1, () -> com.omori.omorimod.client.CameraFix.cameraOn(mc.player));
        until(10, "...over: the player's own mode again (in front of it)", () -> mc.gameRenderer.getMainCamera().isDetached());
        Vec3[] lookAt = {null};
        step(1, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            lookAt[0] = mc.player.getEyePosition().add(-6, 0, 0);
            com.omori.omorimod.client.ForestStoryClient.focus(lookAt[0], 6);
        });
        until(30, "third person: OMORI's eyes turned for a scene, seen from them", () -> seenFrom(mc.player.getEyePosition(), new Vec3(-1, 0, 0)));
        step(1, com.omori.omorimod.client.ForestStoryClient::unfocus);
        until(10, "...over: from behind it again", () -> mc.gameRenderer.getMainCamera().isDetached());
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        sectionsFive(mc);
        sectionsGuide(mc);
        sectionsLost(mc);
        sectionsPyreflyMari(mc);
        sectionsWillow(mc);
        sectionsDaddy(mc);
        sectionsSceneChecks(mc);
        sectionsPlayground(mc);
        sectionsDeepWell(mc);
        sectionsDeepWellFoes(mc);
        sectionsDrowning(mc);
        sectionsDeepWellRework(mc);
        sectionsAbyss(mc);
        sectionsTentacles(mc);
        sectionsKnives(mc);
        sectionsFollowUps(mc);
        sectionsHappy(mc);
        sectionsAngry(mc);
        sectionsSad(mc);
        sectionsMemento(mc);
        EscapeTests.sectionsEscape(mc);
        FogTests.sectionsVoidFog(mc);
        sectionsDps(mc);
        FollowUpDamageTests.sectionsFollowUpDamage(mc);
        BasilStageTests.sectionsBasilStages(mc);
        BasilStageTests.sectionsDrySky(mc);
        BasilStageTests.sectionsPathFirst(mc);
        StrangerTests.sectionsStranger(mc);
        StrangerTests.sectionsTvVulnerability(mc);
        BasilHoleTests.sectionsBasilHole(mc);
        StrangerTests.sectionsDrySkySmooth(mc);
        ShoeChurchTests.sectionsShoeWalls(mc);
        ShoeChurchTests.sectionsChurchDoors(mc);
        HiddenKeysTests.sectionsHiddenKeys(mc);
        StationTests.sectionsBridgeFog(mc);
        ConfigScreenTests.sectionsConfigScreen(mc);
        BalanceTests.sectionsBalance(mc);
        UltiTests.sectionsUltis(mc);
        WingedHeartTests.sectionsWingedHeart(mc);
        BasicCutTests.sectionsBasicCuts(mc);
        CharmShareTests.sectionsCharmShares(mc);
        EvenTests.sectionsEven(mc);
        FoesTests.sectionsFoes(mc);
        FoesBlackSpaceTests.sections(mc);
        FoesStrangerTests.sections(mc);
        FoeScreenTests.sectionsFoeScreen(mc);
        FoesAbbiKiteTests.sectionsAbbiKite(mc);
        FoesSomethingTests.sections(mc);
        ForestEntryTests.sectionsForestEntry(mc);
        ByYourSideTests.sectionsByYourSide(mc);
        HandStairsTests.sectionsHandStairs(mc);
        StrangerHungTests.sectionsHung(mc);
        BlackDoorTests.sections(mc);
        StationTests.sectionsStation(mc);
        SeaRiftTests.sectionsFirewall(mc);
        SeaRiftTests.sectionsSeaRift(mc);
    }
}
