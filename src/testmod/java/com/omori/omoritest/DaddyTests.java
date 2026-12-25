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
import static com.omori.omoritest.WillowTests.*;
import static com.omori.omoritest.LostForestTests.*;
import static com.omori.omoritest.PyreflyMariTests.*;
import static com.omori.omoritest.MariGuideTests.*;
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): DADDY
 * LONGLEGS: what he recovers, his CHARMS, his talk on the bridge.
 */
final class DaddyTests {

    private DaddyTests() {
    }

    /** The world's DADDY LONGLEGS, if he is at the playground and loaded. */
    @Nullable
    static com.omori.omorimod.headspace.DaddyLongLegsEntity daddyAt(ServerPlayer player) {
        Vec3 spot = com.omori.omorimod.headspace.DaddyLongLegs.spot();
        return player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.DaddyLongLegsEntity.class,
                new net.minecraft.world.phys.AABB(spot, spot).inflate(8)).stream().findFirst().orElse(null);
    }

    /** Whether this client has DADDY LONGLEGS near (away or not: his countdown is drawn where he stood), still running. */
    static boolean daddyOnScreen() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.player != null && !mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.DaddyLongLegsEntity.class,
                mc.player.getBoundingBox().inflate(48)).isEmpty();
    }

    /** Through each of these lines in turn, as they come (confirmed). */
    static void through(String... keys) {
        for (String key : keys) {
            until(200, "...\"" + key.substring(key.lastIndexOf('.') + 1) + "\"", () -> sceneLineIs(key));
            advance(key);
        }
    }

    /**
     * The RECYCLING MACHINE's CHARMS, OMORI's recycling's in its order; the 4-LEAF CLOVER hidden at the train station;
     * DADDY LONGLEGS: his words on the glitched bridge, off it to the playground; what is lost kept; asked for (a lost thing,
     * a CHARM), away (his countdown), back, given.
     */
    static void sectionsDaddy(Minecraft mc) {
        section("recycle_charms");
        // Requests done in turn: SEER GOGGLES (the 2nd), FLASHLIGHT (3rd), CELLPHONE (5th), UNIVERSAL REMOTE (7th), to whoever is near;
        // the ones of requests done before, to whoever comes near the machine.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "vastforest story visited", "vastforest unlock all", "recycle request 1");
        serverCheck(1, "(no CHARMS yet)", player -> {
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmData.EMPTY);
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.server.getLevel(Headspace.LEVEL), at.x, at.y, at.z, -90, 10);
            return true;
        });
        serverCheck(5, "the first request's: no CHARM", player -> {
            com.omori.omorimod.recycle.RecycleCharms.give(player.serverLevel(), 0, player.position());
            return com.omori.omorimod.charm.CharmUtil.get(player).owned().isEmpty();
        });
        serverCheck(1, "the second's: SEER GOGGLES", player -> {
            com.omori.omorimod.recycle.RecycleCharms.give(player.serverLevel(), 1, player.position());
            return com.omori.omorimod.charm.CharmUtil.get(player).has("seer_goggles");
        });
        serverCheck(1, "(none again)", player -> {
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmData.EMPTY);
            return true;
        });
        commands(1, "recycle request 6");
        serverUntil(80, "five requests done, by the machine: SEER GOGGLES, FLASHLIGHT, CELLPHONE (not UNIVERSAL REMOTE yet)", player -> {
            var charms = com.omori.omorimod.charm.CharmUtil.get(player);
            return charms.has("seer_goggles") && charms.has("flashlight") && charms.has("cellphone") && !charms.has("universal_remote");
        });
        commands(1, "recycle request 1");

        section("hidden_clover");
        // The 4-LEAF CLOVER at the train station's waiting area: a faint sparkle; walked up to, found; gone then.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "time set noon", "vastforest unlock all");
        serverCheck(1, "(no CHARMS)", player -> {
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmData.EMPTY);
            return true;
        });
        com.omori.omorimod.headspace.HiddenCharms.Spot clover = com.omori.omorimod.headspace.HiddenCharms.SPOTS.get(0);
        commands(40, forestTp(clover.map(), clover.tx() + 2.5F, clover.ty(), 1, 90, 30));
        until(20, "its sparkle there", () -> com.omori.omorimod.client.HiddenCharmsClient.shownForTests(clover));
        step(1, () -> mc.options.hideGui = true);
        step(30, () -> screenshot("omoritest_hidden_clover.png"));
        step(1, () -> mc.options.hideGui = false);
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(100, "walked up to it: the 4-LEAF CLOVER", player -> com.omori.omorimod.charm.CharmUtil.get(player).has("four_leaf_clover"));
        step(1, () -> mc.options.keyUp.setDown(false));
        until(20, "...its sparkle gone", () -> !com.omori.omorimod.client.HiddenCharmsClient.shownForTests(clover));

        section("basil_book");
        // The BOOK on BASIL's bookshelf (the user, 2026-12-25): a sparkle before it, the shelves used, the BOOK taken; DADDY
        // LONGLEGS has it only once the house is eaten (all of the word found), and has the SEASHELL NECKLACE, not the COUGH MASK.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "time set noon", "vastforest unlock all");
        serverCheck(1, "(no CHARMS, no letters)", player -> {
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmData.EMPTY);
            Hangman.set(player, new com.omori.omorimod.hangman.KeyData(List.of(), false));
            return true;
        });
        until(40, "...the house as ever", () -> com.omori.omorimod.headspace.BasilStage.seen() == 0);
        commands(20, forestTp(98, 7.5F, 7.4F, 1, 180, 12));
        step(OmoriTestMod.seenAfter(98, 7, 7) + 80, () -> mc.options.hideGui = true);
        until(20, "a sparkle before the bookshelf", () -> com.omori.omorimod.client.HiddenCharmsClient.bookShownForTests());
        step(30, () -> screenshot("omoritest_book_sparkle.png"));
        step(24, () -> screenshot("omoritest_book_sparkle_later.png"));
        step(1, () -> mc.options.hideGui = false);
        step(2, () -> check("its shelves are what is pointed at", mc.hitResult instanceof BlockHitResult hit
                && com.omori.omorimod.headspace.HiddenCharms.bookshelf(mc.level, hit.getBlockPos())));
        step(3, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "the shelves used (right-click): the BOOK", player -> com.omori.omorimod.charm.CharmUtil.get(player).has("book"));
        until(20, "...its sparkle gone", () -> !com.omori.omorimod.client.HiddenCharmsClient.bookShownForTests());
        step(10, () -> screenshot("omoritest_book_taken.png"));
        serverCheck(1, "DADDY LONGLEGS: no BOOK (the shelves are there), no COUGH MASK; the SEASHELL NECKLACE; 40 CHARMS", player -> {
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmData.EMPTY);
            var ids = com.omori.omorimod.headspace.DaddyLongLegs.menu(player).stream()
                    .filter(e -> e.kind() == com.omori.omorimod.headspace.DaddyLongLegs.CHARM).map(e -> e.charm()).toList();
            return ids.size() == 40 && !ids.contains("book") && !ids.contains("cough_mask") && ids.contains("seashell_necklace")
                    && !com.omori.omorimod.headspace.DaddyLongLegs.finds("book");
        });
        serverCheck(1, "all twelve letters of the word", player -> {
            Hangman.set(player, new com.omori.omorimod.hangman.KeyData(List.of("W", "E", "L", "C", "O", "M", "T", "B", "A", "K", "S", "P"), false));
            return true;
        });
        until(60, "...the house eaten: no sparkle", () -> com.omori.omorimod.headspace.BasilStage.seen() == 2
                && !com.omori.omorimod.client.HiddenCharmsClient.bookShownForTests());
        serverCheck(5, "...the BOOK is DADDY LONGLEGS's to find now; the shelves give nothing", player -> {
            var ids = com.omori.omorimod.headspace.DaddyLongLegs.menu(player).stream()
                    .filter(e -> e.kind() == com.omori.omorimod.headspace.DaddyLongLegs.CHARM).map(e -> e.charm()).toList();
            var at = com.omori.omorimod.headspace.HiddenCharms.bookAt();
            return ids.size() == 41 && ids.contains("book") && !com.omori.omorimod.headspace.HiddenCharms.bookshelf(player.level(),
                    BlockPos.containing(at.x - 0.5, at.y + 1, at.z - 1.3));
        });
        serverCheck(1, "(the letters as before)", player -> {
            Hangman.set(player, new com.omori.omorimod.hangman.KeyData(List.of(), false));
            return true;
        });

        section("daddy_bridge_talk");
        // Up to the glitched bridge's break: what DADDY LONGLEGS says; he glitches away, and is at the playground.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect give @s minecraft:resistance 900 4 true", "time set noon",
                "vastforest unlock all", "mari reset");
        step(1, () -> SceneScreen.speed = 1);
        serverCheck(1, "(he is on the bridge, nothing lost, nothing asked)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.resetForTests(player.server);
            return !com.omori.omorimod.headspace.DaddyLongLegs.leftBridgeForTests(player.server);
        });
        commands(20, vastTp(com.omori.omorimod.headspace.GlitchBridge.deck(com.omori.omorimod.headspace.GlitchBridge.LENGTH - 6), 180, -8));
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(200, "up to its break: his words", player -> com.omori.omorimod.headspace.DaddyLongLegs.BRIDGE.equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        step(1, () -> mc.options.keyUp.setDown(false));
        until(200, "...\"There is nothing...\"", () -> sceneLineIs("headspace.omori.daddy.bridge.0"));
        step(20, () -> screenshot("omoritest_daddy_talk_0.png"));
        for (int i = 0; i < 10; i++) {
            String key = "headspace.omori.daddy.bridge." + i;
            until(200, "...line " + i, () -> sceneLineIs(key));
            if (i == 8) step(10, () -> screenshot("omoritest_daddy_talk_8.png"));
            advance(key);
        }
        serverUntil(40, "...off the bridge", player -> com.omori.omorimod.headspace.DaddyLongLegs.leftBridgeForTests(player.server));
        step(20, () -> screenshot("omoritest_daddy_bridge_vanish_20.png"));
        step(15, () -> screenshot("omoritest_daddy_bridge_vanish_35.png"));
        until(300, "...his scene over", () -> scene() == null);
        step(1, () -> {
            mc.options.hideGui = true;
            screenshot("omoritest_daddy_bridge_gone.png");
            mc.options.hideGui = false;
        });
        Vec3 spot = com.omori.omorimod.headspace.DaddyLongLegs.spot();
        commands(20, vastTp(spot.add(-4, 0, 0.5), -90, -15));
        serverUntil(200, "...at the playground", player -> daddyAt(player) != null);
        serverUntil(200, "...there (come into being)", player -> daddyAt(player) != null
                && daddyAt(player).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.THERE);
        step(1, () -> mc.options.hideGui = true);
        step(5, () -> screenshot("omoritest_daddy_playground.png"));
        step(1, () -> mc.options.hideGui = false);

        section("daddy_recover");
        // What despawns is kept; asked for (3 of 5 DIAMONDS): his goodbye, he glitches away, a countdown; back, he gives them.
        // A CHARM the same way.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect give @s minecraft:resistance 900 4 true", "time set noon",
                "vastforest unlock all", "clear @s");
        step(1, () -> SceneScreen.speed = 1);
        serverCheck(1, "(he is at the playground, nothing lost, nothing asked)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.resetForTests(player.server);
            com.omori.omorimod.charm.CharmUtil.setAndSync(player, com.omori.omorimod.charm.CharmData.EMPTY);
            return true;
        });
        // (Off the bridge at once: its words were heard above.)
        serverCheck(5, "(off the bridge)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.offBridgeForTests(player.server);
            return com.omori.omorimod.headspace.DaddyLongLegs.leftBridgeForTests(player.server);
        });
        commands(20, vastTp(spot.add(-3, 0, 0.5), -90, -15));
        serverCheck(1, "5 DIAMONDS lying about, despawning", player -> {
            var item = new net.minecraft.world.entity.item.ItemEntity(player.serverLevel(), spot.x + 6, spot.y + 1, spot.z + 6,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 5));
            item.setPickUpDelay(32767);
            item.lifespan = 2;
            return player.serverLevel().addFreshEntity(item);
        });
        serverUntil(40, "...kept as lost", player -> com.omori.omorimod.headspace.DaddyLongLegs.lostForTests(player.server,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND)) == 5);
        // (The world's one, come into being there: not one saved there before, in a world that has been played in, which
        // goes as soon as it is seen.)
        serverUntil(500, "...he is there", player -> {
            Vec3 at = com.omori.omorimod.headspace.DaddyLongLegs.spot();
            var all = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.DaddyLongLegsEntity.class, new AABB(at, at).inflate(8));
            return all.size() == 1 && all.get(0).tickCount > 40
                    && all.get(0).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.THERE;
        });
        serverCheck(1, "(talked to)", player -> {
            daddyAt(player).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return com.omori.omorimod.headspace.DaddyLongLegs.ASK.equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player));
        });
        until(100, "...\"Ask. What does your heart desire...\"", () -> sceneLineIs("headspace.omori.daddy.ask"));
        step(10, () -> screenshot("omoritest_daddy_ask.png"));
        advance("headspace.omori.daddy.ask");
        until(100, "...what can be asked of him: the CHARMS and the DIAMONDS", () -> mc.screen instanceof com.omori.omorimod.client.DaddyScreen d
                && d.entries().stream().anyMatch(e -> e.kind() == com.omori.omorimod.headspace.DaddyLongLegs.ITEM && e.item().is(net.minecraft.world.item.Items.DIAMOND) && e.count() == 5)
                && d.entries().stream().filter(e -> e.kind() == com.omori.omorimod.headspace.DaddyLongLegs.CHARM).count() == com.omori.omorimod.headspace.DaddyLongLegs.CHARMS.size());
        step(1, () -> {
            if (!(mc.screen instanceof com.omori.omorimod.client.DaddyScreen d)) return;
            int row = 0;
            for (int i = 0; i < d.entries().size(); i++) if (d.entries().get(i).kind() == com.omori.omorimod.headspace.DaddyLongLegs.ITEM) row = i;
            d.choose(row);
            d.many(2);
        });
        step(10, () -> screenshot("omoritest_daddy_menu.png"));
        step(1, () -> {
            LOGGER.info("[OMORITEST] ...asking: the screen is {}", mc.screen == null ? null : mc.screen.getClass().getSimpleName());
            if (mc.screen instanceof com.omori.omorimod.client.DaddyScreen d) d.ask();
        });
        serverCheck(10, "(asked)", player -> {
            var daddy = daddyAt(player);
            LOGGER.info("[OMORITEST] ...asked: finding {}, playing {}, DIAMONDS lost {}, he is {} at {} blocks, OMORI {}",
                    com.omori.omorimod.headspace.DaddyLongLegs.findingForTests(player.server), com.omori.omorimod.headspace.ForestStory.playingForTests(player),
                    com.omori.omorimod.headspace.DaddyLongLegs.lostForTests(player.server, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND)),
                    daddy == null ? null : daddy.doing(player.serverLevel().getGameTime()), daddy == null ? -1 : player.distanceTo(daddy),
                    com.omori.omorimod.juice.JuiceUtil.isOmori(player));
            return true;
        });
        serverUntil(60, "3 of them asked for: his goodbye", player -> com.omori.omorimod.headspace.DaddyLongLegs.findingForTests(player.server)
                && com.omori.omorimod.headspace.DaddyLongLegs.GOODBYE.equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        serverCheck(1, "...2 of them left lost", player -> com.omori.omorimod.headspace.DaddyLongLegs.lostForTests(player.server,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND)) == 2);
        through("headspace.omori.daddy.goodbye");
        serverUntil(60, "...he glitches away", player -> daddyAt(player).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.LEAVING);
        step(15, () -> screenshot("omoritest_daddy_leaving_15.png"));
        step(15, () -> screenshot("omoritest_daddy_leaving_30.png"));
        serverUntil(80, "...away", player -> daddyAt(player).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.AWAY);
        until(200, "...(scene over)", () -> scene() == null);
        step(1, () -> mc.options.hideGui = true);
        step(10, () -> screenshot("omoritest_daddy_countdown.png"));
        step(1, () -> mc.options.hideGui = false);
        // The user's crash (the game went down a few seconds into a countdown: one of its glitched figures was picked past
        // the last there is): every figure it can show, at every moment; and it stays up on screen a good while.
        step(1, () -> {
            int glitched = -1;
            try {
                glitched = com.omori.omorimod.client.DaddyLongLegsRenderer.glitchedForTests(600000);
            } catch (RuntimeException e) {
                LOGGER.info("[OMORITEST] ...his countdown's figures: {}", e.toString());
            }
            LOGGER.info("[OMORITEST] ...{} glitched figures in 600000 moments of his countdown", glitched);
            check("his countdown's figures, glitched now and then: every one of them there to be shown, at every moment of the world's time", glitched > 10000);
        });
        step(240, () -> check("...his countdown on screen twelve seconds on: the game still up", daddyOnScreen()));
        serverCheck(1, "...talked to while away: nothing", player -> {
            daddyAt(player).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null;
        });
        serverCheck(1, "(what he takes, over)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.hurryForTests(player.server);
            return true;
        });
        serverUntil(40, "...back: glitching into being", player -> daddyAt(player).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.RETURNING);
        step(20, () -> screenshot("omoritest_daddy_returning.png"));
        serverUntil(80, "...there", player -> daddyAt(player).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.THERE);
        serverCheck(1, "(talked to)", player -> {
            daddyAt(player).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return com.omori.omorimod.headspace.DaddyLongLegs.BACK.equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player));
        });
        serverCheck(1, "...the 3 DIAMONDS given", player -> player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 3
                && !com.omori.omorimod.headspace.DaddyLongLegs.findingForTests(player.server));
        step(10, () -> screenshot("omoritest_daddy_back.png"));
        through("headspace.omori.daddy.back");
        until(100, "(scene over)", () -> scene() == null);
        // A CHARM: the quickest he can find.
        serverCheck(5, "(talked to again)", player -> {
            daddyAt(player).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return com.omori.omorimod.headspace.DaddyLongLegs.ASK.equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player));
        });
        through("headspace.omori.daddy.ask");
        String[] charm = {""};
        until(100, "...the menu", () -> mc.screen instanceof com.omori.omorimod.client.DaddyScreen);
        step(1, () -> {
            if (!(mc.screen instanceof com.omori.omorimod.client.DaddyScreen d)) return;
            d.choose(0);
            charm[0] = d.entries().get(0).charm();
            LOGGER.info("[OMORITEST] ...asking for {} ({} ticks)", charm[0], d.entries().get(0).oneTicks());
            d.ask();
        });
        through("headspace.omori.daddy.goodbye");
        serverUntil(80, "...away for it", player -> daddyAt(player).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.AWAY);
        serverCheck(1, "(over)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.hurryForTests(player.server);
            return true;
        });
        serverUntil(120, "...back, there", player -> daddyAt(player).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.THERE);
        until(100, "(scenes over)", () -> scene() == null);
        serverCheck(1, "(talked to)", player -> {
            daddyAt(player).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        serverCheck(5, "...the CHARM given", player -> !charm[0].isEmpty() && com.omori.omorimod.charm.CharmUtil.get(player).has(charm[0]));
        through("headspace.omori.daddy.back");
        commands(1, "effect clear @s", "difficulty normal");

        section("cleanup");
        // TV GIRL's new thingy (the user's, 2026-12-10): PASSIVE CLEANUP on her REMOTE EXECUTOR, off until turned on. On: what
        // lies about, no longer seen by anyone, goes to what he can be asked for, marked "(cleanup)"; never what was dropped
        // in a defeat. He is four times as quick for that OMORI: its times and his countdown in her pink.
        var ITEM = net.minecraft.world.item.Items.EMERALD;
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "vastforest unlock all", "clear @s", "followup stage unlocked");
        step(1, () -> SceneScreen.speed = 10);
        serverCheck(5, "her REMOTE EXECUTOR talked through, OMORI's follow-ups got: its PASSIVE CLEANUP there, off", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.resetForTests(player.server);
            com.omori.omorimod.headspace.DaddyLongLegs.offBridgeForTests(player.server);
            if (com.omori.omorimod.pocket.PocketUtil.get(player).count(com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR) == 0) {
                com.omori.omorimod.pocket.PocketUtil.add(player, com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR, 1);
            }
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.RemoteExecutor.data(player).withTalked(true).withCleanup(false));
            return com.omori.omorimod.tvgirl.PassiveCleanup.has(player) && !com.omori.omorimod.tvgirl.PassiveCleanup.on(player);
        });
        net.minecraft.world.entity.item.ItemEntity[] lying = {null, null};
        for (int round = 0; round < 2; round++) {
            boolean on = round == 1;
            commands(20, vastTp(spot.add(-3, 0, 0.5), -90, -15));
            if (on) {
                step(10, () -> mc.setScreen(new com.omori.omorimod.client.RemoteExecutorScreen()));
                step(5, () -> screenshot("omoritest_cleanup_executor_off.png"));
                step(1, () -> {
                    int[] at = com.omori.omorimod.client.RemoteExecutorScreen.cleanupForTests();
                    check("...its row in her menu of hacks clicked", mc.screen instanceof com.omori.omorimod.client.RemoteExecutorScreen s && s.mouseClicked(at[0], at[1], 0));
                });
                serverUntil(40, "...turned on", player -> com.omori.omorimod.tvgirl.PassiveCleanup.on(player));
                step(5, () -> screenshot("omoritest_cleanup_executor_on.png"));
                step(1, () -> mc.setScreen(null));
            }
            serverCheck(10, "3 EMERALDS lying about, and 2 GOLD INGOTS dropped in a defeat", player -> {
                for (var old : player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(spot, spot).inflate(16))) old.discard();
                lying[0] = new net.minecraft.world.entity.item.ItemEntity(player.serverLevel(), spot.x + 6, spot.y + 1, spot.z + 6, new net.minecraft.world.item.ItemStack(ITEM, 3));
                lying[1] = new net.minecraft.world.entity.item.ItemEntity(player.serverLevel(), spot.x + 6, spot.y + 1, spot.z + 3,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 2));
                com.omori.omorimod.tvgirl.PassiveCleanup.keep(lying[1]);
                for (var item : lying) item.setPickUpDelay(32767);
                return player.serverLevel().addFreshEntity(lying[0]) && player.serverLevel().addFreshEntity(lying[1]);
            });
            serverUntil(60, "...seen by OMORI", player -> com.omori.omorimod.tvgirl.PassiveCleanup.seenForTests(lying[0])
                    && com.omori.omorimod.tvgirl.PassiveCleanup.seenForTests(lying[1]));
            commands(5, "execute in minecraft:overworld run tp @s 0 200 0");
            if (on) {
                serverUntil(60, "OMORI gone elsewhere, its PASSIVE CLEANUP on: the 3 EMERALDS lost, marked as cleaned up", player ->
                        com.omori.omorimod.headspace.DaddyLongLegs.lostForTests(player.server, new net.minecraft.world.item.ItemStack(ITEM)) == 3
                                && com.omori.omorimod.headspace.DaddyLongLegs.cleanupForTests(player.server, new net.minecraft.world.item.ItemStack(ITEM)));
            } else {
                serverCheck(40, "OMORI gone elsewhere, its PASSIVE CLEANUP off: nothing lost", player ->
                        com.omori.omorimod.headspace.DaddyLongLegs.lostForTests(player.server, new net.minecraft.world.item.ItemStack(ITEM)) == 0);
            }
            serverCheck(1, "...the GOLD INGOTS of a defeat not lost", player -> com.omori.omorimod.headspace.DaddyLongLegs.lostForTests(player.server,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT)) == 0);
            commands(20, vastTp(spot.add(-3, 0, 0.5), -90, -15));
            serverUntil(500, "...back there: " + (on ? "the EMERALDS gone from the ground, the GOLD INGOTS still there" : "both still on the ground"), player -> {
                var there = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(spot, spot).inflate(16));
                boolean emeralds = there.stream().anyMatch(i -> i.getItem().is(ITEM)), gold = there.stream().anyMatch(i -> i.getItem().is(net.minecraft.world.item.Items.GOLD_INGOT));
                return gold && emeralds != on && daddyAt(player) != null && daddyAt(player).tickCount > 40;
            });
        }
        // His menu: the EMERALDS marked, 5 DIAMONDS lost as ever not; every time a quarter of what it is, in her pink.
        serverCheck(1, "(5 DIAMONDS lost as ever; talked to)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.lose(player.server, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 5));
            daddyAt(player).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return com.omori.omorimod.headspace.DaddyLongLegs.ASK.equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player));
        });
        through("headspace.omori.daddy.ask");
        until(100, "his menu: he is quicker for this OMORI; the EMERALDS marked (cleanup), the DIAMONDS not", () -> mc.screen instanceof com.omori.omorimod.client.DaddyScreen d
                && d.fast()
                && d.entries().stream().anyMatch(e -> e.kind() == com.omori.omorimod.headspace.DaddyLongLegs.ITEM && e.item().is(ITEM) && e.count() == 3 && e.cleanup())
                && d.entries().stream().anyMatch(e -> e.kind() == com.omori.omorimod.headspace.DaddyLongLegs.ITEM && e.item().is(net.minecraft.world.item.Items.DIAMOND) && !e.cleanup()));
        long[] takes = {0};
        step(1, () -> {
            if (!(mc.screen instanceof com.omori.omorimod.client.DaddyScreen d)) return;
            boolean quarter = true;
            int row = 0;
            for (int i = 0; i < d.entries().size(); i++) {
                var e = d.entries().get(i);
                if (e.kind() == com.omori.omorimod.headspace.DaddyLongLegs.CHARM) {
                    long whole = com.omori.omorimod.headspace.DaddyLongLegs.charmTicks(com.omori.omorimod.charm.Charms.get(e.charm()));
                    quarter &= e.oneTicks() == Math.round(whole / 4.0);
                } else if (e.item().is(ITEM)) {
                    row = i;
                }
            }
            check("...each CHARM's time a quarter of what it takes him", quarter);
            d.choose(row);
            d.many(2);
            takes[0] = com.omori.omorimod.headspace.DaddyLongLegs.scaled(d.entries().get(row).oneTicks(), 3);
        });
        step(10, () -> screenshot("omoritest_cleanup_menu.png"));
        step(1, () -> {
            if (mc.screen instanceof com.omori.omorimod.client.DaddyScreen d) d.ask();
        });
        serverUntil(60, "the 3 EMERALDS asked for: found in a quarter of the time, for one he is quicker for", player ->
                com.omori.omorimod.headspace.DaddyLongLegs.findingFastForTests(player.server)
                        && com.omori.omorimod.headspace.DaddyLongLegs.findingTicksForTests(player.server) == takes[0]);
        through("headspace.omori.daddy.goodbye");
        serverUntil(200, "...away: his countdown a quicker one's", player -> daddyAt(player).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.AWAY
                && daddyAt(player).fast());
        until(200, "...(scene over)", () -> scene() == null);
        step(1, () -> mc.options.hideGui = true);
        step(10, () -> screenshot("omoritest_cleanup_countdown.png"));
        step(1, () -> cameraAt(spot.add(-4, 2.6, 0), spot.add(0, 2.2, 0)));
        step(10, () -> screenshot("omoritest_cleanup_countdown_near.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "(what he takes, over)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.hurryForTests(player.server);
            return true;
        });
        serverUntil(200, "...back, there", player -> daddyAt(player).doing(player.serverLevel().getGameTime()) == com.omori.omorimod.headspace.DaddyLongLegsEntity.Doing.THERE);
        serverCheck(1, "(talked to)", player -> {
            daddyAt(player).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        serverCheck(5, "...the 3 EMERALDS given; nothing of a quicker one's left on him", player -> player.getInventory().countItem(ITEM) == 3
                && !com.omori.omorimod.headspace.DaddyLongLegs.findingFastForTests(player.server) && !daddyAt(player).fast());
        through("headspace.omori.daddy.back");
        step(1, () -> {
            for (String key : List.of("headspace.omori.story.tv_girl.followups.5", "headspace.omori.story.tv_girl.followups.6", "executor.omori.cleanup",
                    "executor.omori.cleanup.tip", "executor.omori.panel.passive")) {
                check("its words there: " + key, net.minecraft.client.resources.language.I18n.exists(key));
            }
        });
        commands(1, "followup stage none", "difficulty normal");
    }

    /**
     * PYREFLY FOREST's common SOMETHINGS tougher, softer; WEEPING WILLOW at its pond (headspace/WeepingWillow); the stump
     * facing south; the RUBBER BANDS' drawings.
     */
    /**
     * What a scene's end asks of the server is taken only from one whose scene it is (the scenes' one message from a
     * client: its action alone, sent by one that scene is not being played for, does nothing): leaving THE ABYSS under
     * one of its rays of light; DADDY LONGLEGS going off his bridge. (His going for what was asked of him is taken the
     * same way: it needs something asked of him to be tried, as "daddy_recover" does, through its scene.)
     */
    static void sectionsSceneChecks(Minecraft mc) {
        var abyssLeave = com.omori.omorimod.network.SceneActionPayload.Action.ABYSS_LEAVE;
        var daddyLeaveBridge = com.omori.omorimod.network.SceneActionPayload.Action.DADDY_LEAVE_BRIDGE;
        var daddyLeave = com.omori.omorimod.network.SceneActionPayload.Action.DADDY_LEAVE;
        section("scene_checks");
        step(1, () -> {
            SceneScreen.speed = 1;
            cameraAt(null, null);
            if (mc.screen != null) {
                mc.setScreen(null);
            }
        });
        commands(1, "class @s omori", "gamemode creative", "effect clear @s");
        serverCheck(5, "(DADDY LONGLEGS on his bridge; OMORI down in THE ABYSS, no scene being played for it)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.resetForTests(player.server);
            com.omori.omorimod.headspace.ForestStory.playingForTests(player, null);
            com.omori.omorimod.abyss.TheAbyss.sendTo(player, com.omori.omorimod.abyss.AbyssLayout.Floor.ENTRANCE);
            return com.omori.omorimod.abyss.TheAbyss.isIn(player.level()) && !com.omori.omorimod.headspace.DaddyLongLegs.leftBridgeForTests(player.server);
        });
        serverCheck(20, "(asked of the server by one that is in neither scene: to leave THE ABYSS, DADDY LONGLEGS off his bridge, and gone for what was asked)", player -> {
            com.omori.omorimod.whitespace.WhiteSpaceStory.act(player, abyssLeave);
            com.omori.omorimod.whitespace.WhiteSpaceStory.act(player, daddyLeaveBridge);
            com.omori.omorimod.whitespace.WhiteSpaceStory.act(player, daddyLeave);
            return true;
        });
        serverCheck(60, "what a scene's end asks, from one that scene is not being played for, does nothing: still down in THE ABYSS, DADDY LONGLEGS still on his bridge",
                player -> com.omori.omorimod.abyss.TheAbyss.isIn(player.level()) && !com.omori.omorimod.headspace.DaddyLongLegs.leftBridgeForTests(player.server));
        serverCheck(1, "(another scene being played for it: his goodbye, not his words on the bridge)", player -> {
            com.omori.omorimod.headspace.ForestStory.playingForTests(player, com.omori.omorimod.headspace.DaddyLongLegs.GOODBYE);
            com.omori.omorimod.whitespace.WhiteSpaceStory.act(player, daddyLeaveBridge);
            com.omori.omorimod.whitespace.WhiteSpaceStory.act(player, abyssLeave);
            return true;
        });
        serverCheck(40, "...nor from one in another scene than the one it belongs to", player -> com.omori.omorimod.abyss.TheAbyss.isIn(player.level())
                && !com.omori.omorimod.headspace.DaddyLongLegs.leftBridgeForTests(player.server));
        serverCheck(1, "(his words on the bridge being played for it)", player -> {
            com.omori.omorimod.headspace.ForestStory.playingForTests(player, com.omori.omorimod.headspace.DaddyLongLegs.BRIDGE);
            com.omori.omorimod.whitespace.WhiteSpaceStory.act(player, daddyLeaveBridge);
            return true;
        });
        serverCheck(2, "from one whose scene it is: DADDY LONGLEGS leaves his bridge", player -> com.omori.omorimod.headspace.DaddyLongLegs.leftBridgeForTests(player.server));
        serverCheck(1, "(the ray of light's question being played for it)", player -> {
            com.omori.omorimod.headspace.ForestStory.playingForTests(player, com.omori.omorimod.abyss.TheAbyss.LIGHT_BEAT);
            com.omori.omorimod.whitespace.WhiteSpaceStory.act(player, abyssLeave);
            return true;
        });
        serverUntil(160, "...and it leaves THE ABYSS, up to the DEEP WELL", player -> !com.omori.omorimod.abyss.TheAbyss.isIn(player.level())
                && player.level().dimension() == com.omori.omorimod.deepwell.DeepWell.LEVEL);
        serverCheck(1, "(as it was)", player -> {
            com.omori.omorimod.headspace.ForestStory.playingForTests(player, null);
            com.omori.omorimod.headspace.DaddyLongLegs.resetForTests(player.server);
            return true;
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "gamemode survival");
    }
}
