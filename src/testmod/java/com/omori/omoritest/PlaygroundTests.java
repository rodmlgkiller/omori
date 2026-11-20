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
import static com.omori.omoritest.DaddyTests.*;
import static com.omori.omoritest.WillowTests.*;
import static com.omori.omoritest.LostForestTests.*;
import static com.omori.omoritest.PyreflyMariTests.*;
import static com.omori.omoritest.MariGuideTests.*;
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): FOREST
 * PLAYGROUND: its models, what stops a walker there, its slide; TV GIRL and DADDY LONGLEGS there.
 */
final class PlaygroundTests {

    private PlaygroundTests() {
    }

    /** "Mari?" (if the world has her, appeared) not with the player: waiting at her picnic, nobody's. */
    static void parkMari() {
        serverCheck(1, "(\"Mari?\" not with it: at her picnic)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null && !mari.isPassenger()) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
                Vec3 picnic = com.omori.omorimod.headspace.MariStory.picnic();
                mari.moveTo(picnic.x, picnic.y, picnic.z, 0, 0);
            }
            return mari == null || mari.owner() == null;
        });
    }

    /** The playground's frames (hanging bars, swings, slide) in the Vast Forest's map, as built: each one's middle at its feet. */
    static List<Vec3> playgroundFrames(java.util.function.Predicate<com.omori.omorimod.headspace.HsMap.Thing> which) {
        var map = Headspace.map(Headspace.PLAYGROUND);
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        List<Vec3> out = new java.util.ArrayList<>();
        for (var t : map.things) {
            if (which.test(t)) {
                int tx = Math.floorDiv(t.left() + t.w() / 2, 32), ty = Math.floorDiv(t.planeZ(), 32);
                out.add(new Vec3(at.blockX(0) + (t.left() + t.w() / 2.0) / 16, at.y() + 1 + 2 * map.level(tx, ty), at.blockZ(0) + t.planeZ() / 16.0));
            }
        }
        return out;
    }

    /**
     * Things fallen into the void kept as lost (DADDY LONGLEGS finds them too); TV GIRL's word on him the first time each
     * player talks to her once he has come to the playground; the playground's frames (hanging bars, swings, slide) built
     * as OMORI draws them, stopping players as built; the slide gone up and down.
     */
    static void sectionsPlayground(Minecraft mc) {
        section("daddy_void");
        // Something fallen into the void (past the world's bottom): kept as lost, as what despawns.
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "vastforest unlock all");
        serverCheck(1, "(nothing lost)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.resetForTests(player.server);
            return com.omori.omorimod.headspace.DaddyLongLegs.lostForTests(player.server, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD)) == 0;
        });
        commands(20, vastTp(com.omori.omorimod.headspace.DaddyLongLegs.spot().add(-6, 0, 2), -90, 0));
        serverCheck(1, "4 EMERALDS falling under the world's bottom", player -> {
            var item = new net.minecraft.world.entity.item.ItemEntity(player.serverLevel(), player.getX(), player.serverLevel().getMinBuildHeight() - 62, player.getZ(),
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 4));
            item.setPickUpDelay(32767);
            item.setDeltaMovement(0, -1.5, 0);
            return player.serverLevel().addFreshEntity(item);
        });
        serverUntil(60, "...gone into the void: kept as lost", player -> com.omori.omorimod.headspace.DaddyLongLegs.lostForTests(player.server,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD)) == 4);
        serverCheck(1, "something merely picked up isn't", player -> {
            var item = new net.minecraft.world.entity.item.ItemEntity(player.serverLevel(), player.getX(), player.getY() + 0.5, player.getZ(),
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_NUGGET, 3));
            item.setPickUpDelay(0);
            return player.serverLevel().addFreshEntity(item);
        });
        serverUntil(40, "...picked up", player -> player.getInventory().countItem(net.minecraft.world.item.Items.GOLD_NUGGET) >= 3);
        serverCheck(5, "...not lost", player -> com.omori.omorimod.headspace.DaddyLongLegs.lostForTests(player.server,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_NUGGET)) == 0);
        commands(1, "clear @s minecraft:gold_nugget");

        section("tv_girl_daddy");
        // The first time this player talks to TV GIRL since DADDY LONGLEGS came to the playground: "Umm... is that a new
        // friend of yours or a sleep paralysis demon?" first, then what she says as ever; the next time, as ever at once.
        Vec3[] tvAt = {null};
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral",
                "vastforest unlock all", "effect give @s minecraft:resistance 900 4 true", "time set day", "weather clear");
        serverCheck(5, "(her house by the way out, plugged in, her monitors' scene been, her REMOTE EXECUTOR had and talked through, not used; DADDY LONGLEGS on the bridge)", player -> {
            com.omori.omorimod.headspace.LadderStory.readyForExecutorForTests(player);
            if (PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR) == 0) {
                PocketUtil.add(player, PocketItem.REMOTE_EXECUTOR, 1);
            }
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.ExecutorData.EMPTY.withTalked(true));
            tvAt[0] = com.omori.omorimod.headspace.LadderStory.tvSpot();
            com.omori.omorimod.headspace.DaddyLongLegs.resetForTests(player.server);
            return !com.omori.omorimod.headspace.DaddyLongLegs.leftBridgeForTests(player.server);
        });
        serverCheck(1, "(\"Mari?\" not with it)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null && !mari.isPassenger()) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
                Vec3 picnic = com.omori.omorimod.headspace.MariStory.picnic();
                mari.moveTo(picnic.x, picnic.y, picnic.z, 0, 0);
            }
            return mari == null || mari.owner() == null;
        });
        Runnable facingHer = () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -8",
                tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6));
        step(1, () -> mc.player.getInventory().selected = 1);
        step(1, facingHer);
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(140, "DADDY LONGLEGS still on the bridge: TV GIRL as ever", () -> sceneLineIs("headspace.omori.story.tv_girl.executor_again.0"));
        advance("headspace.omori.story.tv_girl.executor_again.0");
        until(80, "...over", () -> scene() == null);
        serverCheck(5, "(he comes to the playground)", player -> {
            com.omori.omorimod.headspace.DaddyLongLegs.offBridgeForTests(player.server);
            return com.omori.omorimod.headspace.DaddyLongLegs.leftBridgeForTests(player.server);
        });
        step(1, facingHer);
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "touched: her word to use it (beat tv_girl_executor_again)",
                player -> "tv_girl_executor_again".equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
        until(140, "TV GIRL first: \"Umm... is that a new friend of yours or a sleep paralysis demon?\"",
                () -> sceneLineIs("headspace.omori.story.tv_girl.daddy") && tvGirlSays());
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        step(50, () -> screenshot("omoritest_tv_girl_daddy.png"));
        step(1, () -> WhiteSpaceSceneScreen.speed = 10);
        advance("headspace.omori.story.tv_girl.daddy");
        until(80, "...then as ever: \"Go on, try out my REMOTE EXECUTOR!...\"",
                () -> sceneLineIs("headspace.omori.story.tv_girl.executor_again.0") && tvGirlSays());
        advance("headspace.omori.story.tv_girl.executor_again.0");
        until(80, "...over", () -> scene() == null);
        step(20, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(140, "touched again: as ever at once", () -> sceneLineIs("headspace.omori.story.tv_girl.executor_again.0"));
        advance("headspace.omori.story.tv_girl.executor_again.0");
        until(80, "...over", () -> scene() == null);
        commands(1, "effect clear @s");

        section("playground_models");
        // Each frame seen as OMORI draws it (from over its south, 45 degrees down, far off through a narrow view: nearly
        // OMORI's own projection), and as anyone walking round it sees it.
        // (Not "mari reset": her first cinematic would play at the playground, over everything. She is sent to her picnic.)
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "weather clear", "vastforest unlock all", "clear @s");
        parkMari();
        step(1, () -> mc.player.getInventory().selected = 3);
        int[] fovBefore = {70};
        step(1, () -> {
            fovBefore[0] = mc.options.fov().get();
            mc.options.hideGui = true;
        });
        String[] names = {"bars", "swings", "slide"};
        List<java.util.function.Predicate<com.omori.omorimod.headspace.HsMap.Thing>> kinds = List.of(
                com.omori.omorimod.headspace.HsMap.Thing::bars, com.omori.omorimod.headspace.HsMap.Thing::swing, com.omori.omorimod.headspace.HsMap.Thing::slide);
        for (int k = 0; k < names.length; k++) {
            Vec3 base = playgroundFrames(kinds.get(k)).get(0);
            String name = names[k];
            commands(30, vastTp(base.add(0, 0, 7), 180, 10));
            step(1, () -> {
                mc.options.fov().set(30);
                cameraAt(base.add(0, 1.2 + 16, 16), base.add(0, 1.2, 0));
            });
            step(30, () -> screenshot("omoritest_pg_" + name + "_omori.png"));
            step(1, () -> {
                mc.options.fov().set(70);
                cameraAt(base.add(4.5, 1.7, 5.5), base.add(0, 1.3, 0));
            });
            step(20, () -> screenshot("omoritest_pg_" + name + "_near.png"));
            step(1, () -> cameraAt(base.add(-6, 3.2, -4.5), base.add(0, 1.2, 0)));
            step(20, () -> screenshot("omoritest_pg_" + name + "_behind.png"));
            step(1, () -> cameraAt(null, null));
        }
        step(1, () -> {
            mc.options.fov().set(fovBefore[0]);
            mc.options.hideGui = false;
        });

        section("playground_collision");
        // What is built is what is walked into (HeadspaceBlocks.FRAME shaped by PlaygroundFrames): their posts, legs, seats,
        // chute and ladder stop players; under the hanging bars, between the swings, under the slide's platform, nothing.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "time set noon", "vastforest unlock all", "clear @s",
                "effect give @s minecraft:resistance 900 4 true");
        parkMari();
        Vec3 bars = playgroundFrames(com.omori.omorimod.headspace.HsMap.Thing::bars).get(0);
        Vec3 swings = playgroundFrames(com.omori.omorimod.headspace.HsMap.Thing::swing).get(0);
        Vec3 slide = playgroundFrames(com.omori.omorimod.headspace.HsMap.Thing::slide).get(0);
        commands(30, vastTp(bars.add(0, 0, 3), 180, 0));
        java.util.function.BiFunction<ServerPlayer, AABB, Boolean> free = (player, box) -> player.serverLevel().noCollision(box);
        java.util.function.Function<Vec3, AABB> body = feet -> new AABB(feet.x - 0.3, feet.y + 0.001, feet.z - 0.3, feet.x + 0.3, feet.y + 1.8, feet.z + 0.3);
        java.util.function.Function<Vec3, AABB> dot = p -> new AABB(p, p).inflate(0.02);
        serverCheck(1, "the hanging bars: their posts and rails stop players, under them is free (a player fits)", player -> {
            float x = com.omori.omorimod.headspace.PlaygroundFrames.BARS_HALF, f = com.omori.omorimod.headspace.PlaygroundFrames.BARS_FRONT,
                    t = com.omori.omorimod.headspace.PlaygroundFrames.BARS_TOP;
            boolean post = !free.apply(player, dot.apply(bars.add(-x + 0.06, 1.0, f - 0.06))) && !free.apply(player, dot.apply(bars.add(x - 0.06, 0.3, f - 0.06)));
            boolean rail = !free.apply(player, dot.apply(bars.add(0.2, t - 0.06, f - 0.06)));
            boolean under = free.apply(player, body.apply(bars.add(0, 0, -0.33))) && free.apply(player, body.apply(bars.add(1.7, 0, -0.33)));
            boolean blocks = player.serverLevel().getBlockState(BlockPos.containing(bars.add(-x + 0.06, 1.0, f - 0.06))).is(com.omori.omorimod.headspace.HeadspaceBlocks.FRAME.get());
            LOGGER.info("[OMORITEST] ...post {} rail {} under {} frame block {}", post, rail, under, blocks);
            return post && rail && under && blocks;
        });
        serverCheck(1, "the swings: their legs, seats and bar stop players; between the seats, under the bar, free (their ropes too)", player -> {
            float m = com.omori.omorimod.headspace.PlaygroundFrames.SWING_MIDDLE, h = com.omori.omorimod.headspace.PlaygroundFrames.SWING_HALF;
            float[] seats = com.omori.omorimod.headspace.PlaygroundFrames.swingSeats();
            boolean seat = !free.apply(player, dot.apply(swings.add(seats[0], com.omori.omorimod.headspace.PlaygroundFrames.SEAT_TOP - 0.05, 0)));
            boolean leg = !free.apply(player, dot.apply(swings.add(m - h - 0.06, 0.1, 0.19)));
            boolean bar = !free.apply(player, dot.apply(swings.add(m, com.omori.omorimod.headspace.PlaygroundFrames.SWING_TOP - 0.05, 0)));
            boolean between = free.apply(player, body.apply(swings.add(m, 0, 0)));
            boolean rope = free.apply(player, dot.apply(swings.add(m - 1.655, 1.5, 0)));
            LOGGER.info("[OMORITEST] ...seat {} leg {} bar {} between {} rope {}", seat, leg, bar, between, rope);
            return seat && leg && bar && between && rope;
        });
        serverCheck(1, "the slide: its chute and ladder stop players; under its platform, free", player -> {
            float x = 0, bed = com.omori.omorimod.headspace.PlaygroundFrames.bed(x);
            boolean chute = !free.apply(player, dot.apply(slide.add(x, bed - 0.05, com.omori.omorimod.headspace.PlaygroundFrames.CHUTE_Z)));
            boolean above = free.apply(player, dot.apply(slide.add(x, bed + 0.3, com.omori.omorimod.headspace.PlaygroundFrames.CHUTE_Z)));
            boolean ladder = !free.apply(player, dot.apply(slide.add(com.omori.omorimod.headspace.PlaygroundFrames.LADDER_LEFT, 1.0, com.omori.omorimod.headspace.PlaygroundFrames.LADDER_Z)));
            boolean under = free.apply(player, body.apply(slide.add(1.5, 0, com.omori.omorimod.headspace.PlaygroundFrames.CHUTE_Z)));
            LOGGER.info("[OMORITEST] ...chute {} above it {} ladder {} under the platform {}", chute, above, ladder, under);
            return chute && above && ladder && under;
        });
        // Walked under the hanging bars, from in front to behind: through.
        commands(10, vastTp(bars.add(0.2, 0, 1.6), 180, 0));
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(60, "walking under the hanging bars: through them to behind", player -> player.getZ() < bars.z - 1.6);
        step(1, () -> mc.options.keyUp.setDown(false));
        // Walked into a swing set's leg: stopped there.
        commands(10, vastTp(swings.add(com.omori.omorimod.headspace.PlaygroundFrames.SWING_MIDDLE - com.omori.omorimod.headspace.PlaygroundFrames.SWING_HALF - 0.07,
                0, 1.6), 180, 0));
        step(1, () -> {
            BlockPos foot = BlockPos.containing(swings.add(com.omori.omorimod.headspace.PlaygroundFrames.SWING_MIDDLE - com.omori.omorimod.headspace.PlaygroundFrames.SWING_HALF - 0.07,
                    0.1, 0.19));
            var state = mc.level.getBlockState(foot);
            LOGGER.info("[OMORITEST] ...client: at the leg's foot {} {} shape {}, player at {}", foot.toShortString(), state,
                    state.getCollisionShape(mc.level, foot), mc.player.position());
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        for (int i = 0; i < 8; i++) {
            step(5, () -> LOGGER.info("[OMORITEST] ...walking: {} (z from the swings {})", mc.player.position(), mc.player.getZ() - swings.z));
        }
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "walking into a swing set's leg: stopped in front of it", player -> {
            LOGGER.info("[OMORITEST] ...stopped at z {} (leg's foot at {})", player.getZ() - swings.z, 0.2);
            return player.getZ() > swings.z + 0.2;
        });

        section("playground_slide");
        // Used, the slide: black a moment, at its ladder's foot; up it; over onto its platform; sat; down the chute (its
        // whistle); up off its end, on the ground. One at a time; crouching doesn't get off midway.
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "time set noon", "vastforest unlock all", "clear @s",
                "effect give @s minecraft:resistance 900 4 true");
        parkMari();
        Vec3 slideAt = playgroundFrames(com.omori.omorimod.headspace.HsMap.Thing::slide).get(0);
        float chuteX = -0.4F;
        Vec3 aim = slideAt.add(chuteX, com.omori.omorimod.headspace.PlaygroundFrames.bed(chuteX) + 0.1, com.omori.omorimod.headspace.PlaygroundFrames.CHUTE_Z + 0.44);
        Vec3 stand = slideAt.add(chuteX, 0, 2.2);
        double[] lookAt = {0, 0};
        step(1, () -> {
            Vec3 eye = stand.add(0, 1.62, 0);
            double dx = aim.x - eye.x, dy = aim.y - eye.y, dz = aim.z - eye.z;
            lookAt[0] = Math.toDegrees(Math.atan2(-dx, dz));
            lookAt[1] = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        });
        step(1, () -> command(vastTp(stand, (float) lookAt[0], (float) lookAt[1])));
        step(20, () -> mc.player.getInventory().selected = 3);
        until(20, "looking at the slide's chute (its block, shaped as built)", () -> mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && mc.level.getBlockState(hit.getBlockPos()).is(com.omori.omorimod.headspace.HeadspaceBlocks.FRAME.get()));
        step(1, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        serverUntil(20, "used: on its seat, going up the slide", player -> com.omori.omorimod.headspace.SlideRide.rideForTests(player) >= 0);
        step(5, () -> screenshot("omoritest_slide_dark.png"));
        until(20, "...the screen black a moment", () -> mc.player.getVehicle() instanceof com.omori.omorimod.headspace.SlideSeatEntity seat
                && com.omori.omorimod.client.SlideRideClient.dark(seat.time(0)) >= 1);
        serverUntil(60, "...at its ladder's foot, climbing (standing: not sat)", player -> com.omori.omorimod.headspace.SlideRide.rideForTests(player)
                >= com.omori.omorimod.headspace.SlideRide.CLIMB_FROM + 12 && player.getY() > slideAt.y + 0.8 && player.getVehicle() != null
                && !player.getVehicle().shouldRiderSit());
        step(1, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = true;
        });
        step(2, () -> screenshot("omoritest_slide_climbing.png"));
        serverCheck(1, "...crouching doesn't get it off", player -> {
            player.setShiftKeyDown(true);
            player.stopRiding();
            player.setShiftKeyDown(false);
            return player.getVehicle() instanceof com.omori.omorimod.headspace.SlideSeatEntity;
        });
        serverUntil(60, "...on its platform, sat (as high as it is)", player -> player.getVehicle() != null && player.getVehicle().shouldRiderSit()
                && com.omori.omorimod.headspace.SlideRide.rideForTests(player) >= com.omori.omorimod.headspace.SlideRide.OVER + 8
                && Math.abs(player.getY() - (slideAt.y + com.omori.omorimod.headspace.PlaygroundFrames.platform() - 0.68)) < 0.1);
        step(1, () -> cameraAt(slideAt.add(0.2, 2.6, 6.5), slideAt.add(0, 1.8, -0.6)));
        step(2, () -> screenshot("omoritest_slide_top.png"));
        serverUntil(40, "...down the chute", player -> com.omori.omorimod.headspace.SlideRide.rideForTests(player)
                >= com.omori.omorimod.headspace.SlideRide.SAT + 8);
        step(1, () -> screenshot("omoritest_slide_down.png"));
        step(9, () -> screenshot("omoritest_slide_down_fast.png"));
        serverUntil(60, "...off its end: on the ground there, not riding", player -> player.getVehicle() == null
                && Math.abs(player.getX() - (slideAt.x + com.omori.omorimod.headspace.PlaygroundFrames.OFF.x())) < 0.6
                && Math.abs(player.getY() - slideAt.y) < 0.3);
        step(10, () -> screenshot("omoritest_slide_off.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        serverUntil(20, "...its seat gone, the player standing on the ground", player -> {
            var seats = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.SlideSeatEntity.class, player.getBoundingBox().inflate(16));
            LOGGER.info("[OMORITEST] ...player at {} on ground {}, seats {}", player.position(), player.onGround(), seats.size());
            return player.onGround() && seats.isEmpty() && Math.abs(player.getY() - slideAt.y) < 0.1;
        });
        commands(1, "effect clear @s");
    }
}
