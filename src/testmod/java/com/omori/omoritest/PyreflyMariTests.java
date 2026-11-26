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
import static com.omori.omoritest.DaddyTests.*;
import static com.omori.omoritest.WillowTests.*;
import static com.omori.omoritest.LostForestTests.*;
import static com.omori.omoritest.MariGuideTests.*;
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): "Mari?" in
 * PYREFLY FOREST: deleted, strayed; DADDY LONGLEGS' bridge.
 */
final class PyreflyMariTests {

    private PyreflyMariTests() {
    }

    /**
     * "Mari?" deleted by PYREFLY FOREST (headspace/MariPyrefly); a copy of her there again unseen, gone; the glitched bridge
     * the tracks go on over the void on, DADDY LONG LEGS past its break (headspace/GlitchBridge).
     */
    static void sectionsPyreflyMari(Minecraft mc) {
        section("mari_deleted");
        // The first time OMORI goes through PYREFLY FOREST's web with her: the camera turned to her, "OMORI, I don't fe-", cut
        // off; she is deleted (the screens near erroring); gone, away; back once OMORI is out of PYREFLY FOREST and away from
        // it ("What just happened?"). The next time: deleted, no scene; back, not a word. Waiting there herself: deleted too.
        java.util.function.Function<ServerPlayer, com.omori.omorimod.headspace.MariEntity> her = player -> com.omori.omorimod.headspace.MariStory.find(player.server);
        String what = "headspace.omori.mari.what_happened";
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s", "effect give @s minecraft:resistance 900 4 true",
                "effect give @s minecraft:saturation 900 1 true", "time set noon", "weather clear", "vastforest unlock all", "fear @s spiders overcome", "mari reset");
        commands(30, forestTp(152, 11.5F, 13.5F, 1, 180, 5));
        serverCheck(1, "past the web is PYREFLY FOREST, before it (and the rest of its way in) isn't", player ->
                !com.omori.omorimod.headspace.MariPyrefly.inside(152, 11.5F, 11.5F) && !com.omori.omorimod.headspace.MariPyrefly.inside(152, 11.5F, 10.7F)
                        && !com.omori.omorimod.headspace.MariPyrefly.inside(152, 15.5F, 10.4F) && !com.omori.omorimod.headspace.MariPyrefly.inside(152, 20.5F, 9.5F)
                        && !com.omori.omorimod.headspace.MariPyrefly.inside(152, 18.5F, 6.5F) && !com.omori.omorimod.headspace.MariPyrefly.inside(152, 50.5F, 5.5F)
                        && com.omori.omorimod.headspace.MariPyrefly.inside(152, 11.5F, 10.3F) && com.omori.omorimod.headspace.MariPyrefly.inside(152, 11.5F, 6.5F)
                        && com.omori.omorimod.headspace.MariPyrefly.inside(152, 12.5F, 0.5F) && com.omori.omorimod.headspace.MariPyrefly.inside(153, 20.5F, 20.5F)
                        && com.omori.omorimod.headspace.MariPyrefly.inside(162, 10.5F, 10.5F) && !com.omori.omorimod.headspace.MariPyrefly.inside(92, 17.5F, 14.5F));
        serverCheck(20, "(\"Mari?\" following OMORI, before the web)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            return mari != null && !com.omori.omorimod.headspace.MariPyrefly.inside(player.serverLevel(), mari.position());
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(240, "through the web: her last words' scene", player -> {
            String beat = com.omori.omorimod.headspace.ForestStory.playingForTests(player);
            return beat != null && beat.startsWith(com.omori.omorimod.headspace.MariPyrefly.BEAT);
        });
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "...she is held still, not deleted yet", player -> her.apply(player) != null && her.apply(player).held() && her.apply(player).deleting() < 0);
        until(80, "...OMORI's eyes turned to hers", () -> {
            Vec3 focus = com.omori.omorimod.client.ForestStoryClient.focused();
            var mari = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(40)).stream().findFirst().orElse(null);
            return focus != null && mari != null && focus.distanceTo(mari.getEyePosition()) < 0.6;
        });
        step(30, () -> screenshot("omoritest_mari_deleted_0_turned.png"));
        until(200, "...\"OMORI, I don't fe-\"", () -> sceneLineIs("headspace.omori.story.mari_deleted.0"));
        step(6, () -> screenshot("omoritest_mari_deleted_1_line.png"));
        step(6, () -> screenshot("omoritest_mari_deleted_1_line_later.png"));
        until(80, "...cut off: its box gone at once, no key", () -> scene() != null && scene().line() == null);
        serverUntil(40, "...she is being deleted", player -> her.apply(player) != null && her.apply(player).deleting() >= 0);
        until(10, "...the screen erroring", () -> com.omori.omorimod.client.ForestStoryClient.screenErrors() > 0);
        for (int[] shot : new int[][]{{3, 5}, {8, 13}, {8, 21}, {9, 30}, {8, 38}, {7, 45}, {5, 50}, {4, 54}}) {
            step(shot[0], () -> screenshot("omoritest_mari_deleted_2_tick" + shot[1] + ".png"));
        }
        serverUntil(60, "...gone: deleted, away, none of her left", player -> her.apply(player) == null && com.omori.omorimod.headspace.MariPyrefly.deletedForTests(player.server)
                && com.omori.omorimod.headspace.MariStory.countForTests(player.server) == 0);
        until(300, "...her scene over", () -> scene() == null);
        serverCheck(1, "...her last words said (not again)", player -> com.omori.omorimod.headspace.MariPyrefly.lastWordsSaidForTests(player.server));
        step(1, () -> screenshot("omoritest_mari_deleted_3_gone.png"));
        serverCheck(200, "...in PYREFLY FOREST still: not back", player -> her.apply(player) == null);
        commands(1, forestTp(152, 40.5F, 9.5F, 1, 90, 5));
        serverCheck(200, "...on its way in (before the web): not back either", player -> her.apply(player) == null);
        commands(1, forestTp(92, 17.5F, 14.5F, 3, 0, 10));
        serverUntil(320, "out of PYREFLY FOREST, away from it: back, by OMORI", player -> her.apply(player) != null
                && !com.omori.omorimod.headspace.MariPyrefly.deletedForTests(player.server) && player.getUUID().equals(her.apply(player).owner())
                && her.apply(player).distanceTo(player) < 6);
        until(60, "...\"What just happened?\"", () -> messageIs(what));
        step(5, () -> screenshot("omoritest_mari_deleted_4_back.png"));
        serverCheck(1, "...said (once)", player -> com.omori.omorimod.headspace.MariPyrefly.backSaidForTests(player.server));
        // The next time: deleted, no scene.
        step(100, () -> {
        });
        commands(20, forestTp(152, 11.5F, 13.5F, 1, 180, 5));
        serverCheck(5, "(\"Mari?\" by OMORI before the web again)", player -> {
            var mari = her.apply(player);
            if (mari == null) return false;
            Vec3 by = player.position().add(1.2, 0, 1.0);
            mari.teleportTo(by.x, by.y, by.z);
            return player.getUUID().equals(mari.owner()) && !mari.isToast();
        });
        step(20, () -> mc.options.keyUp.setDown(true));
        serverUntil(240, "through the web again: deleted at once", player -> her.apply(player) != null && her.apply(player).deleting() >= 0);
        serverCheck(1, "...no scene", player -> com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null);
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            var mari = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(40)).stream().findFirst().orElse(null);
            if (mari != null) {
                Vec3 at = mari.position();
                cameraAt(at.add(2.6, 1.6, -2.2), at.add(0, 1.0, 0));
            }
            mc.options.hideGui = true;
        });
        for (int[] shot : new int[][]{{6, 8}, {10, 18}, {10, 28}, {10, 38}, {8, 46}, {5, 51}, {4, 55}}) {
            step(shot[0], () -> screenshot("omoritest_mari_deleted_5_again_tick" + shot[1] + ".png"));
        }
        step(10, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverUntil(60, "...gone", player -> her.apply(player) == null && com.omori.omorimod.headspace.MariPyrefly.deletedForTests(player.server));
        commands(1, forestTp(92, 17.5F, 14.5F, 3, 0, 10));
        serverUntil(320, "...out and away: back", player -> her.apply(player) != null && !com.omori.omorimod.headspace.MariPyrefly.deletedForTests(player.server));
        step(10, () -> check("...without a word (10 ticks)", !messageIs(what)));
        step(20, () -> check("...(30 ticks)", !messageIs(what)));
        // Waiting past the web herself, OMORI before it: deleted there; back by OMORI once it is out and away.
        commands(20, forestTp(152, 11.5F, 13.5F, 1, 180, 5));
        serverCheck(5, "(\"Mari?\" waiting past the web)", player -> {
            var mari = her.apply(player);
            if (mari == null) return false;
            mari.setOwner(null);
            mari.setWaitingFor(player.getUUID());
            Vec3 past = tileSpot(152, 11.5F, 6.5F);
            mari.teleportTo(past.x, past.y, past.z);
            return true;
        });
        serverUntil(60, "...deleted there", player -> her.apply(player) == null || her.apply(player).deleting() >= 0);
        serverUntil(100, "...gone", player -> her.apply(player) == null && com.omori.omorimod.headspace.MariPyrefly.deletedForTests(player.server));
        serverCheck(100, "...OMORI before the web, on PYREFLY FOREST's way in: not back", player -> her.apply(player) == null);
        commands(1, forestTp(92, 17.5F, 14.5F, 3, 0, 10));
        serverUntil(320, "...out and away: back, following OMORI", player -> her.apply(player) != null && player.getUUID().equals(her.apply(player).owner()));
        commands(1, "mari reset", "difficulty normal", "effect clear @s");

        section("mari_deleted_toast");
        // TOAST following OMORI in: deleted at once, no scene (TOAST says nothing), her last words still to come; back TOAST,
        // not a word.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s", "effect give @s minecraft:resistance 900 4 true",
                "time set noon", "weather clear", "vastforest unlock all", "fear @s spiders overcome", "mari reset");
        commands(30, forestTp(152, 11.5F, 13.5F, 1, 180, 5));
        serverCheck(20, "(\"Mari?\" following OMORI, TOAST)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            if (mari == null) return false;
            mari.setToast(true);
            mari.setHealth(1);
            return true;
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(240, "through the web: TOAST deleted at once", player -> her.apply(player) != null && her.apply(player).deleting() >= 0);
        serverCheck(1, "...no scene, her last words still to come", player -> com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null
                && !com.omori.omorimod.headspace.MariPyrefly.lastWordsSaidForTests(player.server));
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            var mari = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(40)).stream().findFirst().orElse(null);
            if (mari != null) {
                Vec3 at = mari.position();
                cameraAt(at.add(2.2, 1.4, -1.8), at.add(0, 0.6, 0));
            }
            mc.options.hideGui = true;
        });
        step(14, () -> screenshot("omoritest_mari_deleted_toast_14.png"));
        step(16, () -> screenshot("omoritest_mari_deleted_toast_30.png"));
        step(18, () -> screenshot("omoritest_mari_deleted_toast_48.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverUntil(60, "...gone", player -> her.apply(player) == null && com.omori.omorimod.headspace.MariPyrefly.deletedForTests(player.server));
        commands(1, forestTp(92, 17.5F, 14.5F, 3, 0, 10));
        serverUntil(320, "...out and away: back, TOAST", player -> her.apply(player) != null && her.apply(player).isToast());
        step(10, () -> check("...not a word (10 ticks)", !messageIs(what)));
        step(20, () -> check("...(30 ticks)", !messageIs(what)));
        serverCheck(1, "...nothing said yet", player -> !com.omori.omorimod.headspace.MariPyrefly.backSaidForTests(player.server));
        commands(1, "mari reset", "difficulty normal", "effect clear @s");

        section("mari_stray");
        // A copy of "Mari?" there again unseen (as one left where nothing ticked, a new one put by OMORI meanwhile): gone at
        // once, the world's one staying, for the server and on the screen.
        commands(1, "class @s omori", "gamemode creative", "time set noon", "vastforest unlock all", "mari reset");
        commands(30, forestTp(92, 17.5F, 14.5F, 3, 0, 10));
        java.util.UUID[] real = {null};
        com.omori.omorimod.headspace.MariEntity[] copy = {null};
        serverCheck(20, "(\"Mari?\" following OMORI)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            real[0] = mari == null ? null : mari.getUUID();
            return real[0] != null;
        });
        serverCheck(1, "(a copy of her there, behind the story's back: two of her for a moment)", player ->
                (copy[0] = com.omori.omorimod.headspace.MariStory.copyForTests(player)) != null
                        && com.omori.omorimod.headspace.MariStory.countForTests(player.server) == 2);
        serverUntil(30, "...the copy gone", player -> copy[0].isRemoved());
        serverCheck(5, "...the world's one there still, following OMORI, the only one", player -> {
            var mari = her.apply(player);
            return mari != null && mari.getUUID().equals(real[0]) && player.getUUID().equals(mari.owner())
                    && com.omori.omorimod.headspace.MariStory.countForTests(player.server) == 1;
        });
        until(30, "...one of her on the screen", () -> mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.MariEntity.class, mc.player.getBoundingBox().inflate(200)).size() == 1);
        commands(1, "mari reset");
        // She is reset (to appear again, none of her anywhere): an older copy of her coming in then (one kept where nothing was
        // loaded as she was reset, its place loaded again) is not let in. It was taken for the world's one: hers again,
        // catching up with her OMORI, the reset undone (MariStory.onJoin: only once she has appeared).
        serverCheck(5, "\"Mari?\" reset: an older copy of her coming in is not let in, nor taken for the world's one; she has not appeared", player -> {
            var level = player.serverLevel();
            var old = com.omori.omorimod.hangman.ModEntities.MARI.get().create(level);
            if (old == null || com.omori.omorimod.headspace.MariStory.appeared(player.server) || com.omori.omorimod.headspace.MariStory.find(player.server) != null) {
                return false;
            }
            old.moveTo(player.getX() - 1.5, player.getY(), player.getZ(), 0, 0);
            boolean in = level.addFreshEntity(old);
            LOGGER.info("[OMORITEST] a copy of \"Mari?\" after her reset: let in {}, the world's one {}, {} of her in all", in,
                    com.omori.omorimod.headspace.MariStory.find(player.server) != null, com.omori.omorimod.headspace.MariStory.countForTests(player.server));
            return !in && com.omori.omorimod.headspace.MariStory.find(player.server) == null
                    && com.omori.omorimod.headspace.MariStory.countForTests(player.server) == 0 && !com.omori.omorimod.headspace.MariStory.appeared(player.server);
        });
        // ...and she appears as ever after that: summoned, the world's one, the only one.
        serverCheck(5, "...and she is there as ever when she comes: the world's one, the only one", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            return mari != null && com.omori.omorimod.headspace.MariStory.find(player.server) == mari
                    && com.omori.omorimod.headspace.MariStory.countForTests(player.server) == 1 && com.omori.omorimod.headspace.MariStory.appeared(player.server);
        });
        commands(1, "mari reset");

        section("daddy_bridge");
        // Where PYREFLY FOREST's tracks end (map 160, north) they go on over the void, a glitched bridge broken off at its end;
        // DADDY LONG LEGS past the break, his back to OMORI. Walked to its end: it holds; walled along its sides and across
        // its end. Seen from the tracks, from its end, from beside it, from below and beyond.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect give @s minecraft:resistance 900 4 true",
                "effect give @s minecraft:saturation 900 1 true", "time set noon", "weather clear", "vastforest unlock all", "fear @s spiders overcome", "mari reset");
        step(1, () -> {
            check("map 160's way north (to a map not here) gone", Headspace.map(160).transfers.stream().noneMatch(t -> t.y0() == 0 && t.x0() <= 20 && t.x1() >= 22));
            Vec3 s = com.omori.omorimod.headspace.GlitchBridge.deck(0);
            int taken = 0;
            for (int dx = -16; dx <= 16; dx++) {
                for (int along = 1; along <= com.omori.omorimod.headspace.GlitchBridge.LENGTH + 34; along++) {
                    int there = HsWorld.mapAt(s.x + dx, s.z - along);
                    if (there >= 0) {
                        if (taken++ < 3) LOGGER.info("[OMORITEST] ...map {} at {},{}", there, dx, along);
                    }
                }
            }
            check("...nothing else laid where it goes, nor round what is left of it past its break (" + taken + ")", taken == 0);
        });
        commands(40, forestTp(160, 21.5F, 4.5F, 1, 180, 8));
        serverCheck(5, "its deck's floor, its side walls, its end walled", player -> {
            var level = player.serverLevel();
            Vec3 s = com.omori.omorimod.headspace.GlitchBridge.deck(0);
            int x0 = Mth.floor(s.x - com.omori.omorimod.headspace.GlitchBridge.MIDDLE), z0 = Mth.floor(s.z), ground = Mth.floor(s.y) - 1;
            int length = com.omori.omorimod.headspace.GlitchBridge.LENGTH;
            boolean ok = true;
            for (int along = 1; along <= length; along++) {
                for (int x = com.omori.omorimod.headspace.GlitchBridge.DECK_X0; x <= com.omori.omorimod.headspace.GlitchBridge.DECK_X1; x++) {
                    ok &= level.getBlockState(new BlockPos(x0 + x, ground, z0 - along)).is(com.omori.omorimod.headspace.HeadspaceBlocks.FLOOR.get());
                    ok &= level.getBlockState(new BlockPos(x0 + x, ground + 1, z0 - along)).isAir();
                }
                ok &= level.getBlockState(new BlockPos(x0 + com.omori.omorimod.headspace.GlitchBridge.WALL_W, ground + 1, z0 - along)).is(com.omori.omorimod.headspace.HeadspaceBlocks.WALL.get());
                ok &= level.getBlockState(new BlockPos(x0 + com.omori.omorimod.headspace.GlitchBridge.WALL_E, ground + 2, z0 - along)).is(com.omori.omorimod.headspace.HeadspaceBlocks.WALL.get());
            }
            for (int x = com.omori.omorimod.headspace.GlitchBridge.DECK_X0; x <= com.omori.omorimod.headspace.GlitchBridge.DECK_X1; x++) {
                ok &= level.getBlockState(new BlockPos(x0 + x, ground + 1, z0 - length - 1)).is(com.omori.omorimod.headspace.HeadspaceBlocks.WALL.get());
                // (The map's own edge there open onto it: no wall on its tracks' tiles, nor north of them.)
                ok &= level.getBlockState(new BlockPos(x0 + x, ground + 1, z0)).isAir() && level.getBlockState(new BlockPos(x0 + x, ground + 1, z0 + 1)).isAir();
            }
            return ok;
        });
        step(1, () -> mc.options.hideGui = true);
        step(30, () -> screenshot("omoritest_daddy_bridge_0_tracks.png"));
        double[] lowest = {Double.MAX_VALUE};
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(400, "walked north on it, to its end", player -> {
            lowest[0] = Math.min(lowest[0], player.getY());
            return player.getZ() < com.omori.omorimod.headspace.GlitchBridge.deck(com.omori.omorimod.headspace.GlitchBridge.LENGTH - 1.2F).z;
        });
        step(40, () -> {
        });
        serverCheck(1, "...held up all the way (never fell)", player -> {
            lowest[0] = Math.min(lowest[0], player.getY());
            return lowest[0] > com.omori.omorimod.headspace.GlitchBridge.deck(0).y - 0.2;
        });
        serverCheck(1, "...not past its broken end", player -> player.getZ() > com.omori.omorimod.headspace.GlitchBridge.deck(com.omori.omorimod.headspace.GlitchBridge.LENGTH).z - 0.01);
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keyLeft.setDown(true);
        });
        step(30, () -> mc.options.keyLeft.setDown(false));
        serverCheck(1, "...nor off its west side", player -> player.getX() > com.omori.omorimod.headspace.GlitchBridge.deck(0).x - 2.01
                && player.getY() > com.omori.omorimod.headspace.GlitchBridge.deck(0).y - 0.2);
        step(1, () -> mc.options.keyRight.setDown(true));
        step(45, () -> mc.options.keyRight.setDown(false));
        serverCheck(1, "...nor its east side", player -> player.getX() < com.omori.omorimod.headspace.GlitchBridge.deck(0).x + 2.01
                && player.getY() > com.omori.omorimod.headspace.GlitchBridge.deck(0).y - 0.2);
        // Seen: from its end, at DADDY (a few moments, to see him glitch); from beside it; from below; from beyond him.
        commands(10, vastTp(com.omori.omorimod.headspace.GlitchBridge.deck(com.omori.omorimod.headspace.GlitchBridge.LENGTH - 0.6F), 180, -12));
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(i == 0 ? 25 : 7, () -> screenshot("omoritest_daddy_bridge_1_end_" + n + ".png"));
        }
        commands(10, vastTp(com.omori.omorimod.headspace.GlitchBridge.deck(com.omori.omorimod.headspace.GlitchBridge.LENGTH * 0.45F), 180, 2));
        step(20, () -> screenshot("omoritest_daddy_bridge_2_middle.png"));
        Vec3 middle = com.omori.omorimod.headspace.GlitchBridge.deck(com.omori.omorimod.headspace.GlitchBridge.LENGTH * 0.6F);
        step(1, () -> cameraAt(middle.add(16, 5, 6), middle.add(0, -1, -4)));
        step(25, () -> screenshot("omoritest_daddy_bridge_3_side.png"));
        step(1, () -> cameraAt(middle.add(9, -9, 10), middle.add(0, -3, -2)));
        step(25, () -> screenshot("omoritest_daddy_bridge_4_below.png"));
        Vec3 daddy = com.omori.omorimod.headspace.GlitchBridge.daddy();
        step(1, () -> cameraAt(daddy.add(5, 6, -10), daddy.add(0, 1, 6)));
        step(25, () -> screenshot("omoritest_daddy_bridge_5_beyond.png"));
        step(1, () -> cameraAt(daddy.add(-3, 2.5, 7), daddy.add(0, 2.6, 0)));
        step(25, () -> screenshot("omoritest_daddy_bridge_6_daddy.png"));
        step(1, () -> cameraAt(com.omori.omorimod.headspace.GlitchBridge.deck(-8).add(-14, 22, 18), middle));
        step(25, () -> screenshot("omoritest_daddy_bridge_7_above.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, "difficulty normal", "effect clear @s");
    }
}
