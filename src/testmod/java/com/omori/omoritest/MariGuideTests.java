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
import static com.omori.omoritest.PyreflyMariTests.*;
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): "Mari?" as
 * OMORI's guide: PYREFLY FOREST's request, the spiders, the rifts.
 */
final class MariGuideTests {

    private MariGuideTests() {
    }

    /** The LOST FOREST's maps in the order they are gone through. */
    static final int[] LOST_ORDER = {161, 162, 349, 350, 351, 352, 353, 354, 163};

    static long fociOf(int map) {
        return com.omori.omorimod.client.GlitchFoci.foci().stream().filter(f -> f.map() == map).count();
    }

    /** PYREFLY FOREST's request and its fear, the rifts of every part the machine brings back, "Mari?"'s ADVICE at every step. */
    static void sectionsGuide(Minecraft mc) {
        section("pyrefly_request");
        // The machine's seventh request (141 rails, 24 cobwebs, 150 dark oak logs, 10 redstone lamps): PYREFLY FOREST comes
        // back (its cinematic, on its way in), the KEY P set down in front of its chute; TV GIRL says it isn't all there.
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "clear @s", "vastforest story visited", "vastforest unlock all",
                "vastforest lock pyrefly", "mari reset", "mari shop open", "recycle request 7", "effect give @s minecraft:resistance 900 4 true",
                "kill @e[type=item,distance=..60]", "give @s minecraft:rail 141", "give @s minecraft:cobweb 24", "give @s minecraft:dark_oak_log 100",
                "give @s minecraft:stripped_dark_oak_log 50", "give @s minecraft:redstone_lamp 10");
        serverCheck(1, "(asking for PYREFLY FOREST's things; OMORI in front of its chute)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.server.getLevel(Headspace.LEVEL), at.x, at.y, at.z, -90, 10);
            return com.omori.omorimod.recycle.RecycleMachine.request(player.server) == 6 && !com.omori.omorimod.headspace.ForestSegments.open(player.server, 152);
        });
        commands(5, "execute in omori:vast_forest run kill @e[type=omori:key]");
        serverUntil(1500, "it takes all of it (141 rails, 24 cobwebs, 150 dark oak logs of either kind, 10 redstone lamps)", player -> {
            int[] given = new int[4];
            for (int i = 0; i < 4; i++) given[i] = com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, i);
            return java.util.Arrays.equals(given, new int[]{141, 24, 150, 10});
        });
        serverUntil(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT + 80, "recycled: PYREFLY FOREST comes back, the camera on its way in", player ->
                com.omori.omorimod.headspace.ForestSegments.open(player.server, 152) && com.omori.omorimod.headspace.ForestSegments.open(player.server, 354)
                        && "restore:pyrefly".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        serverCheck(1, "...the KEY P set down just in front of its chute", player -> {
            Vec3 spot = com.omori.omorimod.recycle.RecycleMachine.keySpot();
            return player.level().getEntitiesOfClass(com.omori.omorimod.hangman.KeyEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(1.5),
                    k -> k.letter() == 'P').size() == 1;
        });
        step(10, () -> screenshot("omoritest_pyrefly_restore_0.png"));
        step(45, () -> screenshot("omoritest_pyrefly_restore_1.png"));
        step(45, () -> screenshot("omoritest_pyrefly_restore_2.png"));
        step(40, () -> screenshot("omoritest_pyrefly_restore_3.png"));
        until(400, "the cinematic over, TV GIRL: it isn't all there", () -> sceneLineIs("headspace.omori.story.pyrefly_back.0"));
        step(40, () -> screenshot("omoritest_pyrefly_back_tv_girl.png"));
        advance("headspace.omori.story.pyrefly_back.0");
        until(60, "...its glitches, even its music", () -> sceneLineIs("headspace.omori.story.pyrefly_back.1"));
        advance("headspace.omori.story.pyrefly_back.1");
        until(60, "(over)", () -> scene() == null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests());
        serverCheck(1, "...and the machine wants the sea's things next", player -> com.omori.omorimod.recycle.RecycleMachine.request(player.server)
                == com.omori.omorimod.recycle.RecycleMachine.OCEAN_REQUEST_INDEX);
        commands(1, "execute in omori:vast_forest run kill @e[type=omori:key]", "clear @s", "effect clear @s");

        section("spiders_mari");
        // PYREFLY FOREST's way in (map 152): afraid of spiders, its fear a wall; with "Mari?" there: her words, the fear
        // bursting away, overcome; then OMORI cuts the web walking up to it, and on through it.
        int webY = HsWorld.placement(Headspace.WEB_MAP).y() + 1 + 2 * Headspace.map(Headspace.WEB_MAP).level(11, 14);
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "vastforest unlock all", "mari reset",
                "fear @s spiders afraid", "fear @s spiders afraid world", "time set noon", "weather clear", "effect give @s minecraft:resistance 900 4 true");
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
        commands(1, forestTp(Headspace.WEB_MAP, 11.5F, 12.5F, webY, 180, 0));
        step(20, () -> mc.options.keyUp.setDown(true));
        step(90, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "afraid of spiders, alone: no further than its fear's wall (no scene)", player -> {
            float ty = Headspace.tileY(Headspace.WEB_MAP, player.getZ());
            LOGGER.info("[OMORITEST] at the fear's wall: tile y {}", ty);
            return ty >= 11.89F && ty < 11.95F && com.omori.omorimod.headspace.ForestStory.playing(player) == null;
        });
        until(20, "...\"You are afraid of spiders.\"", () -> com.omori.omorimod.client.HeadspaceClient.fear() > 0.9F);
        step(1, () -> screenshot("omoritest_spiders_afraid.png"));
        serverCheck(1, "(\"Mari?\" following it, by it)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        until(60, "with \"Mari?\" there: her words", () -> sceneLineIs("headspace.omori.story.spiders.0"));
        step(40, () -> screenshot("omoritest_spiders_mari.png"));
        serverCheck(1, "...the web not cut while she talks", player ->
                player.level().getBlockState(Headspace.webBlocks(true).get(0)).is(com.omori.omorimod.headspace.HeadspaceBlocks.WEB.get()));
        advance("headspace.omori.story.spiders.0");
        serverUntil(200, "...the fear bursts away: overcome in the Vast Forest (not elsewhere)", player ->
                Headspace.overcome(player, com.omori.omorimod.headspace.HsFear.Kind.SPIDERS)
                        && !Headspace.overcomeElsewhere(player, com.omori.omorimod.headspace.HsFear.Kind.SPIDERS));
        step(4, () -> screenshot("omoritest_spiders_burst.png"));
        until(300, "\"You are no longer afraid of spiders.\"", () -> sceneLineIs("headspace.omori.story.spiders.1"));
        advance("headspace.omori.story.spiders.1");
        until(60, "(over)", () -> scene() == null);
        serverUntil(20, "...then OMORI cuts the web, walking up to it", player -> player.level().getBlockState(Headspace.webBlocks(true).get(0)).isAir());
        step(4, () -> screenshot("omoritest_spiders_cut.png"));
        // (On alone: with her by it she is deleted past the web, her last words first, and OMORI held there meanwhile
        // (MariPyrefly, later than this section: "mari_deleted" is where that is tried). Its scene was left playing into
        // the sections after this one.)
        serverCheck(1, "(\"Mari?\" stays where she is)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari != null) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
            }
            return mari == null || mari.owner() == null;
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        step(25, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "...and on through it, into PYREFLY FOREST", player -> Headspace.tileY(Headspace.WEB_MAP, player.getZ()) < 10);
        commands(1, "fear @s spiders afraid", "effect clear @s", "mari reset");

        section("rifts_ladder_pyrefly");
        // GLITCH RIFTS of every part the machine brings back: the long ladder's (GINGERDEAD MEN; never its ladder) and PYREFLY
        // FOREST's (its own glitches), the highest's the likeliest, all sooner.
        int[] riftId = {0};
        double[] riftAt = new double[3];
        java.util.function.Function<ServerPlayer, com.omori.omorimod.rift.GlitchRift> rift = player ->
                com.omori.omorimod.rift.GlitchRifts.byId(player.server, riftId[0]);
        java.util.function.Predicate<com.omori.omorimod.rift.GlitchRift> made = r -> {
            if (r == null) {
                return false;
            }
            riftId[0] = r.id;
            riftAt[0] = r.centreX();
            riftAt[1] = r.floorY + 1;
            riftAt[2] = r.centreZ();
            LOGGER.info("[OMORITEST] rift #{}: map {} tiles {},{} {}x{}, at {} {} {}", r.id, r.map, r.x0, r.y0, r.w, r.h, r.originX, r.floorY, r.originZ);
            return true;
        };
        serverCheck(1, "(rift.melonChance 1)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.RIFT_MELON_CHANCE.set(1.0);
            return true;
        });
        commands(1, "class @s omori", "vastforest unlock all", "gamemode survival", "mari reset", "effect give @s minecraft:resistance 900 4 true",
                "time set noon", "weather clear", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "rift clear");
        commands(20, "execute in minecraft:overworld run fill 965 -60 975 1036 -50 1012 air",
                "execute in minecraft:overworld run fill 965 -60 1013 1036 -50 1050 air",
                "execute in minecraft:overworld run fill 965 -62 975 1036 -62 1050 dirt",
                "execute in minecraft:overworld run fill 965 -61 975 1036 -61 1050 grass_block", "kill @e[type=!player,distance=..80]");
        serverCheck(1, "every part's rifts: PYREFLY FOREST's the likeliest (6 in 10), all sooner", player -> {
            var open = com.omori.omorimod.rift.GlitchRifts.unlocked(player.server);
            var random = net.minecraft.util.RandomSource.create(7);
            int pyrefly = 0;
            for (int i = 0; i < 10000; i++) {
                if (com.omori.omorimod.rift.GlitchRifts.pick(open, random).segment() == com.omori.omorimod.headspace.ForestSegments.Segment.PYREFLY) pyrefly++;
            }
            long most = 0;
            for (int i = 0; i < 200; i++) {
                most = Math.max(most, com.omori.omorimod.rift.GlitchRifts.interval(open.size(), random));
            }
            com.omori.omorimod.rift.GlitchRifts.nextForTests(player, player.serverLevel().getGameTime() + 100000);
            LOGGER.info("[OMORITEST] rifts from {}: PYREFLY FOREST's {} of 10000, the next in {} ticks at most", open.stream().map(s -> s.segment().id()).toList(), pyrefly, most);
            return open.size() == 5 && open.get(3).segment() == com.omori.omorimod.headspace.ForestSegments.Segment.LADDER
                    && open.get(4).segment() == com.omori.omorimod.headspace.ForestSegments.Segment.PYREFLY
                    && pyrefly > 5700 && pyrefly < 6300 && most <= Math.round(1200 * 6 * Math.pow(0.9, 4));
        });
        for (int n = 0; n < 2; n++) {
            int shot = n;
            commands(2, "rift clear", "kill @e[type=!player,distance=..80]");
            serverUntil(60, "a rift of the long ladder in front of OMORI", player -> {
                var r = com.omori.omorimod.rift.GlitchRifts.openNear(player, com.omori.omorimod.headspace.ForestSegments.Segment.LADDER, true);
                return made.test(r) && r.map == com.omori.omorimod.headspace.LadderStory.MAP;
            });
            serverCheck(com.omori.omorimod.rift.GlitchRifts.MARK_TICKS + 5, "...torn in: a WATERMELON of its stage, none of its long ladder", player -> {
                var r = rift.apply(player);
                if (r == null || r.phase != com.omori.omorimod.rift.GlitchRift.Phase.OPEN) return false;
                net.minecraft.world.level.block.Block stageMelon = com.omori.omorimod.melon.WatermelonBlocks.WATERMELONS.get(com.omori.omorimod.melon.WatermelonLoot.Stage
                        .forLevel(com.omori.omorimod.glitch.GlitchSpawner.mostLevelOfRift(r.map)).ordinal()).get();
                int melons = 0, ladders = 0;
                for (int x = r.originX; x < r.originX + 2 * r.w; x++) {
                    for (int z = r.originZ; z < r.originZ + 2 * r.h; z++) {
                        for (int y = r.floorY; y <= r.floorY + 12; y++) {
                            BlockState state = player.serverLevel().getBlockState(new BlockPos(x, y, z));
                            if (state.is(stageMelon)) melons++;
                            if (state.is(com.omori.omorimod.headspace.HeadspaceBlocks.LADDER.get())) ladders++;
                        }
                    }
                }
                LOGGER.info("[OMORITEST] ...its melons of {}: {}, long ladder's blocks: {}", stageMelon, melons, ladders);
                return melons == 1 && ladders == 0;
            });
            step(1, () -> {
                mc.options.hideGui = true;
                cameraAt(new Vec3(riftAt[0], riftAt[1] + 13, riftAt[2] + 15), new Vec3(riftAt[0], riftAt[1], riftAt[2]));
            });
            step(25, () -> screenshot("omoritest_rift_ladder_" + shot + ".png"));
            step(6, () -> screenshot("omoritest_rift_ladder_" + shot + "_again.png"));
            step(1, () -> {
                cameraAt(null, null);
                mc.options.hideGui = false;
            });
        }
        serverUntil(com.omori.omorimod.rift.GlitchRifts.SPAWN_EVERY + 40, "...its glitches come out of it: GINGERDEAD MEN", player -> {
            var r = rift.apply(player);
            var glitches = r == null ? List.<com.omori.omorimod.glitch.GlitchMob>of() : com.omori.omorimod.rift.GlitchRifts.glitches(player.serverLevel(), r);
            return !glitches.isEmpty() && glitches.stream().allMatch(g -> g.kind() == com.omori.omorimod.glitch.GlitchKind.GINGERDEAD_MAN);
        });
        step(5, () -> screenshot("omoritest_rift_ladder_glitch.png"));
        // Each of PYREFLY FOREST's maps, 158's river twice (sunk water over the rift's earth).
        int[] pyreflyMaps = {153, 154, 155, 156, 157, 158, 158, 159, 160};
        for (int n = 0; n < pyreflyMaps.length; n++) {
            int map = pyreflyMaps[n], shot = n;
            commands(2, "rift clear", "kill @e[type=!player,distance=..80]");
            serverUntil(60, "a rift of PYREFLY FOREST's map " + map, player -> {
                var r = com.omori.omorimod.rift.GlitchRifts.openNearForTests(player, com.omori.omorimod.headspace.ForestSegments.Segment.PYREFLY, map);
                return made.test(r) && r.map == map;
            });
            step(com.omori.omorimod.rift.GlitchRifts.MARK_TICKS + 8, () -> {
                mc.options.hideGui = true;
                cameraAt(new Vec3(riftAt[0], riftAt[1] + 13, riftAt[2] + 15), new Vec3(riftAt[0], riftAt[1], riftAt[2]));
            });
            step(25, () -> screenshot("omoritest_rift_pyrefly_" + shot + "_" + map + ".png"));
            step(1, () -> {
                cameraAt(null, null);
                mc.options.hideGui = false;
            });
        }
        serverUntil(com.omori.omorimod.rift.GlitchRifts.SPAWN_EVERY + 40, "...its glitches come out of it: PYREFLY FOREST's (BUG BUNNIES, POTTED PLANTS, moles)", player -> {
            var r = rift.apply(player);
            var glitches = r == null ? List.<com.omori.omorimod.glitch.GlitchMob>of() : com.omori.omorimod.rift.GlitchRifts.glitches(player.serverLevel(), r);
            LOGGER.info("[OMORITEST] its glitches: {}", glitches.stream().map(g -> g.kind() + " at " + g.blockPosition()).toList());
            return !glitches.isEmpty() && glitches.stream().allMatch(g -> g.kind() == com.omori.omorimod.glitch.GlitchKind.BUG_BUNNY
                    || g.kind() == com.omori.omorimod.glitch.GlitchKind.POTTED_PLANT || g.kind() == com.omori.omorimod.glitch.GlitchKind.SPROUT_MOLE);
        });
        step(5, () -> screenshot("omoritest_rift_pyrefly_glitch.png"));
        // By its command too.
        commands(2, "rift clear", "kill @e[type=!player,distance=..80]", "rift spawn pyrefly");
        serverCheck(2, "/rift spawn pyrefly", player -> {
            var all = com.omori.omorimod.rift.GlitchRifts.rifts(player.server);
            return all.size() == 1 && all.get(0).segment == com.omori.omorimod.headspace.ForestSegments.Segment.PYREFLY;
        });
        commands(2, "rift clear", "kill @e[type=!player,distance=..80]", "rift spawn ladder");
        serverCheck(2, "/rift spawn ladder", player -> {
            var all = com.omori.omorimod.rift.GlitchRifts.rifts(player.server);
            return all.size() == 1 && all.get(0).segment == com.omori.omorimod.headspace.ForestSegments.Segment.LADDER;
        });
        commands(1, "rift clear", "kill @e[type=!player,distance=..80]", "effect clear @s");
        serverCheck(1, "(rift.melonChance as it was)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.RIFT_MELON_CHANCE.set(0.25);
            return true;
        });

        section("mari_guide");
        // "Mari?"'s ADVICE: at every step of the story, the next thing to do, and where; if it takes her along and she isn't
        // following, she says so; out of the forest, if it is there, how to go back.
        java.util.function.BiPredicate<ServerPlayer, List<String>> says = (player, keys) -> {
            List<String> now = com.omori.omorimod.headspace.MariAdvice.of(player).stream()
                    .map(c -> c.getContents() instanceof TranslatableContents t ? t.getKey().substring(t.getKey().lastIndexOf('.') + 1) : c.getString()).toList();
            if (!now.equals(keys)) {
                LOGGER.info("[OMORITEST] ADVICE {} instead of {}", now, keys);
            }
            return now.equals(keys);
        };
        float stumpY = HsWorld.placement(89).y() + 1 + 2 * Headspace.map(89).level(10, 23);
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "clear @s", "vastforest lock all", "vastforest unlock crops", "mari reset", "mari shop none",
                "fear @s heights afraid", "fear @s spiders afraid", "effect give @s minecraft:resistance 900 4 true", forestTp(89, 10.5F, 23, stumpY, 180, 0));
        serverCheck(20, "(\"Mari?\" following it, at the stump)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        for (String[] s : new String[][]{{"met", "met"}, {"warned", "warned"}, {"machine", "machine"}, {"hinted", "hinted"}, {"given", "given"},
                {"recycled", "recycled"}, {"portal", "portal"}}) {
            commands(1, "vastforest story " + s[0]);
            serverCheck(2, "ADVICE at " + s[0] + ": " + s[1], player -> says.test(player, List.of(s[1])));
        }
        serverCheck(1, "...the way out takes her along: not following, she says so", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            mari.setOwner(null);
            boolean ok = says.test(player, List.of("portal", "follow_me"));
            mari.setOwner(player.getUUID());
            return ok;
        });
        // Nobody by when the BREAD came out: "Mari?"'s word never said, the way out comes for the first one back.
        float playgroundY = HsWorld.placement(Headspace.PLAYGROUND).y() + 1 + 2 * Headspace.map(Headspace.PLAYGROUND).level(21, 20);
        commands(1, "vastforest story recycled", forestTp(Headspace.PLAYGROUND, 21.5F, 20, playgroundY, 180, 0));
        serverUntil(60, "the BREAD given with nobody by: the way out comes as OMORI gets back", player ->
                com.omori.omorimod.headspace.ForestStory.stage(player.server) == com.omori.omorimod.headspace.ForestStory.Stage.PORTAL);
        until(600, "(its cinematic over)", () -> {
            if (scene() == null) {
                return !com.omori.omorimod.client.ForestStoryClient.cinematicForTests();
            }
            scene().confirm();
            return false;
        });
        commands(1, "vastforest story visited", forestTp(89, 10.5F, 23, stumpY, 180, 0));
        serverCheck(5, "the machine's next request, its list not seen: go and see", player -> {
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server, 1);
            return says.test(player, List.of("new_request"));
        });
        serverCheck(1, "...seen: each thing, all to be found in the Overworld", player -> {
            com.omori.omorimod.recycle.RecycleMachine.open(player);
            return says.test(player, List.of("needs", "need_none", "need_none", "need_none", "need_none", "need_none", "needs_find"));
        });
        step(1, () -> mc.setScreen(null));
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(1, "...in the Overworld: to be found here, nothing about going back", player -> says.test(player,
                List.of("needs", "need_none", "need_none", "need_none", "need_none", "need_none", "needs_find_here")));
        commands(1, "give @s minecraft:oak_sapling 5", "give @s minecraft:wheat_seeds 10", "give @s minecraft:dandelion", "give @s minecraft:poppy",
                "give @s minecraft:blue_orchid", "give @s minecraft:allium", "give @s minecraft:azure_bluet", "give @s minecraft:red_tulip",
                "give @s minecraft:oak_log 10", "give @s minecraft:dirt 30");
        serverCheck(2, "...all carried, out there: to its chute, and how to go back", player -> says.test(player,
                List.of("needs", "need", "need", "need", "need", "need", "needs_ready", "go_back", "go_back_stump")));
        serverCheck(1, "...a new request out there: go and see, and how to go back", player -> {
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server, 2);
            return says.test(player, List.of("new_request", "go_back", "go_back_stump"));
        });
        commands(5, "clear @s", forestTp(89, 10.5F, 23, stumpY, 180, 0), "vastforest unlock train");
        serverCheck(1, "(back, \"Mari?\" with it)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        serverCheck(2, "the train station back: her lemonade stand, each step of it (then the machine's next)", player -> {
            var server = player.server;
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(server, 3);
            boolean ok = true;
            for (Object[] s : new Object[][]{{com.omori.omorimod.headspace.MariShop.Stage.NONE, "lemonade"}, {com.omori.omorimod.headspace.MariShop.Stage.STAND, "lemonade_stand"},
                    {com.omori.omorimod.headspace.MariShop.Stage.TAKEN, "lemonade_taken"}, {com.omori.omorimod.headspace.MariShop.Stage.BACK, "mailbox"},
                    {com.omori.omorimod.headspace.MariShop.Stage.OPEN, "new_request"}}) {
                com.omori.omorimod.headspace.MariShop.setForTests(server, (com.omori.omorimod.headspace.MariShop.Stage) s[0]);
                ok &= says.test(player, List.of((String) s[1]));
            }
            return ok;
        });
        commands(1, "vastforest unlock windmills", "vastforest unlock ladder");
        serverCheck(2, "the long ladder back: its fear with her, up it, her house with her, its cord, her monitors", player -> {
            var server = player.server;
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(server, com.omori.omorimod.recycle.RecycleMachine.TV_GIRLS_REQUEST);
            com.omori.omorimod.recycle.RecycleMachine.untype(server);
            com.omori.omorimod.headspace.LadderStory.tvStepForTests(player, com.omori.omorimod.headspace.LadderStory.TvStep.LADDER);
            boolean ok = says.test(player, List.of("ladder"));
            Headspace.setOvercome(player, com.omori.omorimod.headspace.HsFear.Kind.HEIGHTS, true);
            ok &= says.test(player, List.of("ladder_climb"));
            com.omori.omorimod.headspace.LadderStory.tvStepForTests(player, com.omori.omorimod.headspace.LadderStory.TvStep.TALK);
            ok &= says.test(player, List.of("tv"));
            com.omori.omorimod.headspace.LadderStory.tvStepForTests(player, com.omori.omorimod.headspace.LadderStory.TvStep.CORD);
            ok &= says.test(player, List.of("tv_cord"));
            com.omori.omorimod.headspace.LadderStory.tvStepForTests(player, com.omori.omorimod.headspace.LadderStory.TvStep.MONITORS);
            ok &= says.test(player, List.of("tv_monitors"));
            return ok;
        });
        serverCheck(1, "her request typed in: go and see; seen: each thing, the LOST DATA KITE KID's, the rest to be found", player -> {
            com.omori.omorimod.headspace.LadderStory.tvStepForTests(player, com.omori.omorimod.headspace.LadderStory.TvStep.DONE);
            com.omori.omorimod.recycle.RecycleMachine.typeIn(player.server);
            com.omori.omorimod.kitekid.KiteKidFight.setBeaten(player, false);
            boolean ok = says.test(player, List.of("new_request"));
            com.omori.omorimod.recycle.RecycleMachine.open(player);
            return ok && says.test(player, List.of("needs", "need_none", "need_none", "need_none", "need_none", "need_none", "lost_data", "needs_find"));
        });
        step(1, () -> mc.setScreen(null));
        // What she says, as said: her ADVICE from her menu, on to where the LOST DATA is.
        serverCheck(5, "(talked to, following)", player -> {
            maris(player).get(0).interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            return true;
        });
        step(15, () -> check("\"What is it, OMORI?\"", sceneLineIs("headspace.omori.mari.ask") && scene().choices().size() == 5));
        step(1, () -> scene().choose(3));
        until(300, "...her ADVICE, on to where the LOST DATA is", () -> {
            if (sceneLineIs("headspace.omori.mari.advice.story.lost_data")) {
                return true;
            }
            if (scene() != null) {
                scene().confirm();
            }
            return false;
        });
        step(60, () -> screenshot("omoritest_mari_guide_lost_data.png"));
        step(1, () -> mc.setScreen(null));
        commands(1, "give @s minecraft:redstone 30", "give @s minecraft:diamond 5", "give @s minecraft:gold_ingot 10", "give @s minecraft:iron_ingot 30");
        serverCheck(2, "...all but it carried: only where it is", player -> says.test(player,
                List.of("needs", "need_none", "need", "need", "need", "need", "lost_data")));
        serverCheck(1, "...KITE KID beaten, with none: nothing about him", player -> {
            com.omori.omorimod.kitekid.KiteKidFight.setBeaten(player, true);
            boolean ok = says.test(player, List.of("needs", "need_none", "need", "need", "need", "need", "needs_find"));
            com.omori.omorimod.kitekid.KiteKidFight.setBeaten(player, false);
            return ok;
        });
        commands(1, "give @s omori:lost_data 1");
        serverCheck(2, "...it carried too: to its chute", player -> says.test(player, List.of("needs", "need", "need", "need", "need", "need", "needs_ready")));
        commands(1, "clear @s");
        serverCheck(2, "her REMOTE EXECUTOR out of the machine: taken, shown to her, tried out, told about; then the machine's next", player -> {
            var server = player.server;
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(server, com.omori.omorimod.recycle.RecycleMachine.TV_GIRLS_REQUEST + 1);
            int had = com.omori.omorimod.pocket.PocketUtil.get(player).count(com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR);
            com.omori.omorimod.pocket.PocketUtil.add(player, com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR, -had);
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.ExecutorData.EMPTY);
            boolean ok = says.test(player, List.of("executor_take"));
            com.omori.omorimod.pocket.PocketUtil.add(player, com.omori.omorimod.pocket.PocketItem.REMOTE_EXECUTOR, 1);
            ok &= says.test(player, List.of("executor_tv"));
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.ExecutorData.EMPTY.withTalked(true));
            ok &= says.test(player, List.of("executor_use"));
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.RemoteExecutor.data(player).atLeast(com.omori.omorimod.tvgirl.ExecutorData.USED));
            ok &= says.test(player, List.of("executor_brag"));
            com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.RemoteExecutor.data(player).atLeast(com.omori.omorimod.tvgirl.ExecutorData.BRAGGED));
            ok &= says.test(player, List.of("new_request"));
            return ok;
        });
        serverCheck(1, "PYREFLY FOREST's request, seen: each of its 4 things", player -> {
            com.omori.omorimod.recycle.RecycleMachine.open(player);
            var lines = com.omori.omorimod.headspace.MariAdvice.of(player);
            LOGGER.info("[OMORITEST] ADVICE (PYREFLY FOREST's): {}", lines.stream().map(Component::getString).toList());
            return says.test(player, List.of("needs", "need_none", "need_none", "need_none", "need_none", "needs_find"));
        });
        step(1, () -> mc.setScreen(null));
        commands(1, "vastforest unlock pyrefly");
        serverCheck(2, "PYREFLY FOREST back: its fear with her, on through the web, her shop", player -> {
            var server = player.server;
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(server, com.omori.omorimod.recycle.RecycleMachine.REQUESTS.size());
            boolean ok = says.test(player, List.of("spiders"));
            var mari = com.omori.omorimod.headspace.MariStory.find(server);
            mari.setOwner(null);
            ok &= says.test(player, List.of("spiders", "follow_me"));
            mari.setOwner(player.getUUID());
            Headspace.setOvercome(player, com.omori.omorimod.headspace.HsFear.Kind.SPIDERS, true);
            ok &= says.test(player, List.of("pyrefly", "shop"));
            Headspace.setOvercome(player, com.omori.omorimod.headspace.HsFear.Kind.SPIDERS, false);
            return ok;
        });
        commands(1, "vastforest lock pyrefly");
        serverCheck(2, "(PYREFLY FOREST not back, by command: her shop)", player -> says.test(player, List.of("shop")));
        commands(1, "vastforest unlock all", "clear @s", "effect clear @s", "fear @s heights afraid", "mari reset");
    }
}
