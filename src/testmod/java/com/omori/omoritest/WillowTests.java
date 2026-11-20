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
import static com.omori.omoritest.LostForestTests.*;
import static com.omori.omoritest.PyreflyMariTests.*;
import static com.omori.omoritest.MariGuideTests.*;
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): SOMETHING's
 * tough ones, the WEEPING WILLOW, the stump, the rubber bands.
 */
final class WillowTests {

    private WillowTests() {
    }

    static void sectionsWillow(Minecraft mc) {
        section("something_tough");
        // Five times their HEART, no hit of theirs taking more than a tenth of anyone's (BLACK SPACE's as they were).
        com.omori.omorimod.something.ForestSomethings.Spot first = com.omori.omorimod.something.ForestSomethings.SPOTS.get(0);
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "vastforest unlock all", "effect clear @s", "fear @s spiders overcome",
                "omoriexp @s level 11", "mari reset");
        serverCheck(1, "(none of them yet)", player -> {
            com.omori.omorimod.something.ForestSomethings.resetForTests(player.server);
            return true;
        });
        commands(1, forestTp(first.map(), first.tx() + 3.5F, first.ty() + 0.5F, 1 + 2 * Headspace.map(first.map()).level(first.tx() + 3, first.ty()) + 1, 90, 15));
        com.omori.omorimod.something.SomethingMob[] tough = {null};
        serverUntil(80, first.id() + " there", player -> (tough[0] = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class,
                player.getBoundingBox().inflate(100), m -> m.isAlive() && first.equals(com.omori.omorimod.something.ForestSomethings.of(m))).stream().findFirst().orElse(null)) != null);
        serverCheck(1, "...five times the HEART of one of its kind and level (BLACK SPACE's), its hits a tenth at most", player -> {
            var plain = com.omori.omorimod.something.SomethingEntities.type(first.kind()).create(player.serverLevel());
            plain.setOmoriLevel(first.level());
            float ours = tough[0].getMaxHealth() * tough[0].heartScale(), theirs = plain.getMaxHealth() * plain.heartScale();
            LOGGER.info("[OMORITEST] ...HEART {} (one of BLACK SPACE's {}), most {} (theirs {})", ours, theirs, tough[0].shareMost(), plain.shareMost());
            boolean ok = Math.abs(ours / theirs - 5) < 0.1 && tough[0].shareMost() == 0.10F && plain.shareMost() < 0;
            plain.discard();
            return ok;
        });
        serverCheck(1, "...its hardest hit on OMORI: a tenth of its HEART at most", player -> {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            float before = player.getHealth();
            player.hurt(player.damageSources().mobAttack(tough[0]), tough[0].damageTo(player, first.kind().share() * 3));
            float lost = before - player.getHealth();
            LOGGER.info("[OMORITEST] ...lost {} of {}", lost, player.getMaxHealth());
            return lost > 0 && lost <= player.getMaxHealth() * 0.1F + 0.01F;
        });
        serverCheck(1, "...nor anything else whatever was meant (1000)", player -> {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            float before = player.getHealth();
            player.hurt(player.damageSources().mobAttack(tough[0]), 1000);
            return before - player.getHealth() <= player.getMaxHealth() * 0.1F + 0.01F && player.isAlive();
        });
        serverCheck(1, "(gone)", player -> {
            com.omori.omorimod.something.ForestSomethings.resetForTests(player.server);
            player.setHealth(player.getMaxHealth());
            return true;
        });
        commands(1, "difficulty peaceful");

        section("weeping_willow");
        // A sparkle in front of PYREFLY FOREST's pond; OMORI up to it: the water stirs, WEEPING WILLOW rises out of it glitched
        // past knowing, says what can't be read, sinks back; the sparkle gone for good, not again.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s", "effect give @s minecraft:resistance 900 4 true",
                "time set noon", "weather clear", "vastforest unlock all", "fear @s spiders overcome", "mari reset");
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        serverCheck(1, "(she hasn't risen yet)", player -> {
            com.omori.omorimod.headspace.WeepingWillow.resetForTests(player.server);
            return !com.omori.omorimod.headspace.WeepingWillow.seenForTests(player.server);
        });
        commands(30, forestTp(com.omori.omorimod.headspace.WeepingWillow.MAP, 12.5F, 17.6F, 1, 180, 12));
        until(20, "its sparkle there", com.omori.omorimod.client.WeepingWillowClient::sparkleForTests);
        step(1, () -> mc.options.hideGui = true);
        // (Once the screen is back from black, come in.)
        step(70, () -> screenshot("omoritest_willow_0_sparkle.png"));
        step(5, () -> mc.options.keyUp.setDown(true));
        serverUntil(100, "up to it: her scene", player -> com.omori.omorimod.headspace.WeepingWillow.BEAT.equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        step(1, () -> mc.options.keyUp.setDown(false));
        until(10, "...she comes", com.omori.omorimod.client.WeepingWillowClient::risingForTests);
        // Its moments (ms of hers): the water stirring, her rising, there (what she says), sinking.
        long[] at = {900, 2300, 3300, 5000, 6100, 7300, 8900, 10900, 11300};
        long done = 0;
        for (long ms : at) {
            int ticks = (int) ((ms - done) / 50);
            done = ms;
            step(Math.max(1, ticks), () -> screenshot("omoritest_willow_1_" + ms + ".png"));
        }
        until(120, "...her scene over", () -> scene() == null);
        serverCheck(1, "...risen (the world's)", player -> com.omori.omorimod.headspace.WeepingWillow.seenForTests(player.server));
        step(5, () -> check("...its sparkle gone", !com.omori.omorimod.client.WeepingWillowClient.sparkleForTests()));
        step(1, () -> screenshot("omoritest_willow_2_after.png"));
        commands(10, forestTp(com.omori.omorimod.headspace.WeepingWillow.MAP, 12.5F, 17.6F, 1, 180, 12));
        step(1, () -> mc.options.keyUp.setDown(true));
        step(40, () -> mc.options.keyUp.setDown(false));
        serverCheck(20, "...up to where it was again: nothing", player -> com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null);
        step(1, () -> mc.options.hideGui = false);

        section("stump_fixed");
        // The stump at the Vast Forest's start: its outline blue all round; facing south as drawn (not turning to the camera).
        step(1, () -> check("the stump keeps facing south", Headspace.map(Headspace.STUMP).things.stream()
                .filter(t -> t.u() == 61 && t.v() == 169 && t.w() == 78).allMatch(com.omori.omorimod.headspace.HsMap.Thing::fixed)));
        step(1, () -> {
            try (var in = mc.getResourceManager().open(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("omori", "textures/headspace/89_things.png"));
                 var image = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                // (ABGR: the outline's 00388E.)
                check("...no brown pixel in its outline", image.getPixelRGBA(118, 186) == 0xFF8E3800);
            } catch (java.io.IOException e) {
                check("...its picture read", false);
            }
        });
        commands(1, "gamemode creative", "time set noon");
        step(1, () -> mc.options.hideGui = true);
        Vec3 stump = new Vec3(HsWorld.placement(Headspace.STUMP).blockX(0) + 296 / 16.0 + 78 / 32.0, 1, HsWorld.placement(Headspace.STUMP).blockZ(0) + 464 / 16.0);
        step(1, () -> cameraAt(stump.add(0, 2.5, 7), stump.add(0, 1.2, 0)));
        step(25, () -> screenshot("omoritest_stump_south.png"));
        step(1, () -> cameraAt(stump.add(7, 2.5, 0.5), stump.add(0, 1.2, 0)));
        step(25, () -> screenshot("omoritest_stump_east.png"));
        step(1, () -> cameraAt(stump.add(-5, 2.5, 5), stump.add(0, 1.2, 0)));
        step(25, () -> screenshot("omoritest_stump_southwest.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });

        section("rubber_bands");
        // The RUBBER BANDS' drawings: their insides see-through (not black), the big one bigger.
        step(1, () -> {
            int[] small = band(mc, "rubber_band"), big = band(mc, "big_rubber_band");
            LOGGER.info("[OMORITEST] ...RUBBER BAND {}x{} inside {} ; BIG {}x{} inside {}", small[0], small[1], small[2], big[0], big[1], big[2]);
            check("the RUBBER BAND's inside see-through", small[2] == 0);
            check("...the BIG RUBBER BAND's too", big[2] == 0);
            check("...the big one bigger (each way)", big[0] > small[0] + 4 && big[1] > small[1] + 2);
        });
        commands(1, "clear @s", "give @s omori:rubber_band 1", "give @s omori:big_rubber_band 1");
        step(10, () -> screenshot("omoritest_rubber_bands.png"));
    }
}
