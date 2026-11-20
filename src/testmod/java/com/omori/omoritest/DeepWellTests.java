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
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): the DEEP
 * WELL: its dive, those that live there, drowning, its world's things, DADDY LONGLEGS down there.
 */
final class DeepWellTests {

    private DeepWellTests() {
    }

    /** "Mari?"'s ADVICE now: the last word of each line's key (or the line). */
    static List<String> adviceNow(ServerPlayer player) {
        return com.omori.omorimod.headspace.MariAdvice.of(player).stream()
                .map(c -> c.getContents() instanceof TranslatableContents t ? t.getKey().substring(t.getKey().lastIndexOf('.') + 1) : c.getString()).toList();
    }

    /**
     * The machine's eighth request (the sea's things: 128 kelp, 24 ink sacs, 32 sea pickles, 48 prismarine shards, 4 nautilus
     * shells): NORTH COAST comes back (its cinematic), the KEY S by the chute, "Mari?"'s ADVICE: its fear. Then on its pier:
     * afraid of drowning, alone no further than its fear; with "Mari?" there, her words, the fear gone; on off the pier's end:
     * in it hops (its own camera, a splash, her after it), down into the DEEP WELL, her with it; her ADVICE after.
     */
    static void sectionsDrowning(Minecraft mc) {
        section("ocean_request");
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s", "clear @s", "vastforest story visited",
                "vastforest unlock all", "vastforest lock beach", "mari reset", "mari shop open", "recycle request 8", "fear @s drowning afraid",
                "fear @s drowning afraid world", "effect give @s minecraft:resistance 900 4 true", "kill @e[type=item,distance=..60]",
                "give @s minecraft:kelp 128", "give @s minecraft:ink_sac 24", "give @s minecraft:sea_pickle 32", "give @s minecraft:prismarine_shard 48",
                "give @s minecraft:nautilus_shell 4");
        serverCheck(1, "(asking for the sea's things; OMORI in front of its chute)", player -> {
            Vec3 at = com.omori.omorimod.recycle.RecycleMachine.world(17.5, 0, 32);
            player.teleportTo(player.server.getLevel(Headspace.LEVEL), at.x, at.y, at.z, -90, 10);
            return com.omori.omorimod.recycle.RecycleMachine.request(player.server) == com.omori.omorimod.recycle.RecycleMachine.OCEAN_REQUEST_INDEX
                    && !com.omori.omorimod.headspace.ForestSegments.open(player.server, com.omori.omorimod.deepwell.DeepWell.BEACH_MAP);
        });
        commands(5, "execute in omori:vast_forest run kill @e[type=omori:key]");
        serverUntil(1500, "it takes all of it (128 kelp, 24 ink sacs, 32 sea pickles, 48 prismarine shards, 4 nautilus shells)", player -> {
            int[] given = new int[5];
            for (int i = 0; i < 5; i++) given[i] = com.omori.omorimod.recycle.RecycleMachine.givenForTests(player.server, i);
            return java.util.Arrays.equals(given, new int[]{128, 24, 32, 48, 4});
        });
        serverUntil(com.omori.omorimod.recycle.RecycleMachine.GIVE_AT + 80, "recycled: NORTH COAST comes back (too far off to be seen from here: no camera now)", player ->
                com.omori.omorimod.headspace.ForestSegments.open(player.server, com.omori.omorimod.deepwell.DeepWell.BEACH_MAP)
                        && com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null);
        serverCheck(1, "...the KEY S set down just in front of its chute", player -> {
            Vec3 spot = com.omori.omorimod.recycle.RecycleMachine.keySpot();
            return player.level().getEntitiesOfClass(com.omori.omorimod.hangman.KeyEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(1.5),
                    k -> k.letter() == 'S').size() == 1;
        });
        serverCheck(1, "...and the machine wants nothing more", player -> com.omori.omorimod.recycle.RecycleMachine.request(player.server)
                == com.omori.omorimod.recycle.RecycleMachine.REQUESTS.size());
        serverCheck(1, "\"Mari?\"'s ADVICE now: NORTH COAST's pier, with her (afraid of drowning)", player -> {
            List<String> now = adviceNow(player);
            LOGGER.info("[OMORITEST] ADVICE {}", now);
            return now.contains("drowning");
        });
        commands(1, "execute in omori:vast_forest run kill @e[type=omori:key]", "clear @s");
        // The first time there: NORTH COAST glitching into being, seen from over its sea (DeepWell.firstSight).
        Vec3 pierFootNow = tileSpot(com.omori.omorimod.deepwell.DeepWell.BEACH_MAP, 9.5F, 12.5F);
        serverCheck(1, "(it hasn't seen NORTH COAST come back)", player -> {
            com.omori.omorimod.deepwell.DeepWell.sawCoastForTests(player, false);
            return true;
        });
        commands(1, "fear @s drowning overcome", vastTp(pierFootNow, 0, 10));
        serverUntil(40, "come to NORTH COAST: its camera, over its sea, back to its beach", player ->
                "restore:beach".equals(com.omori.omorimod.headspace.ForestStory.playingForTests(player)));
        step(1, () -> mc.options.hideGui = true);
        step(25, () -> screenshot("omoritest_beach_restore_0.png"));
        step(50, () -> screenshot("omoritest_beach_restore_1.png"));
        step(50, () -> screenshot("omoritest_beach_restore_2.png"));
        until(600, "(its cinematic over)", () -> scene() == null && !com.omori.omorimod.client.ForestStoryClient.cinematicForTests());
        serverCheck(20, "...only the first time", player -> com.omori.omorimod.headspace.ForestStory.playingForTests(player) == null);
        // NORTH COAST as it is now, from its pier: back to its beach, and out to its sea.
        Vec3 pierEndNow = com.omori.omorimod.deepwell.DeepWell.pierEnd();
        commands(30, vastTp(pierEndNow.add(0, 0, 3), 0, 25));
        step(20, () -> screenshot("omoritest_north_coast_beach.png"));
        commands(20, vastTp(pierEndNow.add(0, 0, 3), 180, 15));
        step(10, () -> screenshot("omoritest_north_coast_sea.png"));
        step(1, () -> mc.options.hideGui = false);

        section("drowning_mari");
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "vastforest unlock all", "mari reset",
                "fear @s drowning afraid", "fear @s drowning afraid world", "time set noon", "weather clear", "effect give @s minecraft:resistance 900 4 true");
        serverCheck(1, "(nobody down in the DEEP WELL yet; the machine wanting nothing more)", player -> {
            com.omori.omorimod.deepwell.DeepWell.resetForTests(player.server);
            com.omori.omorimod.recycle.RecycleMachine.requestForTests(player.server, com.omori.omorimod.recycle.RecycleMachine.REQUESTS.size());
            com.omori.omorimod.deepwell.DeepWell.sawCoastForTests(player, true);
            return true;
        });
        parkMari();
        Vec3 pierFoot = tileSpot(com.omori.omorimod.deepwell.DeepWell.BEACH_MAP, 9.5F, 12.5F);
        commands(20, vastTp(pierFoot, 180, 0));
        until(300, "(on NORTH COAST's pier, the world round it loaded)", () -> mc.screen == null && mc.level != null && Headspace.isIn(mc.level)
                && mc.player != null && mc.player.position().distanceTo(pierFoot) < 1.5);
        step(20, () -> {
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        step(80, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "afraid of drowning, alone: along the pier no further than its fear (no scene, not in the sea)", player -> {
            float ty = Headspace.tileY(com.omori.omorimod.deepwell.DeepWell.BEACH_MAP, player.getZ());
            LOGGER.info("[OMORITEST] at the fear's wall: tile y {}", ty);
            return ty > 9.3F && ty < 9.8F && com.omori.omorimod.headspace.ForestStory.playing(player) == null && Headspace.isIn(player.level());
        });
        until(20, "...\"You are afraid of drowning.\"", () -> com.omori.omorimod.client.HeadspaceClient.fear() > 0.9F);
        step(1, () -> screenshot("omoritest_drowning_afraid.png"));
        serverCheck(1, "(\"Mari?\" following it, by it)", player -> com.omori.omorimod.headspace.MariStory.summonFor(player) != null);
        until(80, "with \"Mari?\" there: her words", () -> sceneLineIs("headspace.omori.story.drowning.0"));
        step(40, () -> screenshot("omoritest_drowning_mari.png"));
        advance("headspace.omori.story.drowning.0");
        serverUntil(200, "...the fear bursts away: overcome in the Vast Forest (not elsewhere)", player ->
                Headspace.overcome(player, com.omori.omorimod.headspace.HsFear.Kind.DROWNING)
                        && !Headspace.overcomeElsewhere(player, com.omori.omorimod.headspace.HsFear.Kind.DROWNING));
        step(4, () -> screenshot("omoritest_drowning_burst.png"));
        until(300, "\"You are no longer afraid of drowning.\"", () -> sceneLineIs("headspace.omori.story.drowning.1"));
        advance("headspace.omori.story.drowning.1");
        until(60, "(over)", () -> scene() == null);
        serverCheck(1, "\"Mari?\"'s ADVICE: into the water off the pier", player -> {
            List<String> now = adviceNow(player);
            LOGGER.info("[OMORITEST] ADVICE {}", now);
            return now.contains("dive");
        });
        // On along the pier and off its end, "Mari?" with it: in it hops (its own camera), a splash, her after it.
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(200, "...on along the pier and off its end: going in (a hop, a splash)", com.omori.omorimod.deepwell.DeepWell::diving);
        until(5, "...seen from a little behind and over itself", () -> com.omori.omorimod.client.DeepWellDive.divingForTests()
                && com.omori.omorimod.client.ForestStoryClient.cinematicForTests());
        step(1, () -> mc.options.hideGui = true);
        step(7, () -> screenshot("omoritest_drowning_dive_hop.png"));
        until(20, "...its splash", () -> com.omori.omorimod.client.DeepWellDive.splashesForTests() > 0);
        step(2, () -> screenshot("omoritest_drowning_dive_splash.png"));
        step(9, () -> screenshot("omoritest_drowning_dive_mari.png"));
        serverUntil(60, "...down into the DEEP WELL", player -> com.omori.omorimod.deepwell.DeepWell.isIn(player.level()));
        step(1, () -> mc.options.keyUp.setDown(false));
        serverUntil(60, "\"Mari?\" came along: down there too, by OMORI, following it", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            if (mari == null) {
                return false;
            }
            LOGGER.info("[OMORITEST] ...\"Mari?\" in {} at {}, owner {}", mari.level().dimension().location(), mari.position(), mari.owner());
            return com.omori.omorimod.deepwell.DeepWell.isIn(mari.level()) && player.getUUID().equals(mari.owner()) && mari.distanceTo(player) < 8;
        });
        step(30, () -> screenshot("omoritest_drowning_down.png"));
        step(1, () -> mc.options.hideGui = false);
        serverCheck(1, "\"Mari?\"'s ADVICE after: the DEEP WELL", player -> {
            List<String> now = adviceNow(player);
            LOGGER.info("[OMORITEST] ADVICE {}", now);
            return now.contains("deep_well");
        });
        commands(1, "execute in omori:vast_forest run tp @s " + String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", pierFoot.x, pierFoot.y, pierFoot.z),
                "effect clear @s", "mari reset");
    }

    /** The nearest of that class round a place on the client (or null). */
    @Nullable
    static <T extends net.minecraft.world.entity.Entity> T nearestClient(Minecraft mc, Class<T> type, Vec3 around) {
        if (mc.level == null) return null;
        T best = null;
        for (T e : mc.level.getEntitiesOfClass(type, new net.minecraft.world.phys.AABB(around, around).inflate(48))) {
            if (best == null || e.distanceToSqr(around) < best.distanceToSqr(around)) best = e;
        }
        return best;
    }

    /**
     * The DEEP WELL's glitches (glitch/GlitchSwimmer, deepwell/DeepWellSpawner): FISH BUNNY, MUSSEL, SHARK FIN and SNALEY
     * out on the sand of a site's clearing: the swimmers floating where they are (never sinking), MUSSEL on the floor; each
     * seen close; at OMORI as soon as it can be hurt (SHARK FIN rushing); SNALEY's ink blinding; the spawner's own (the
     * DEEP WELL's kinds, the swimmers over the floor, none round the ship), and by itself.
     */
    static void sectionsDeepWellFoes(Minecraft mc) {
        section("deep_well_foes");
        serverCheck(1, "(the DEEP WELL's glitches not coming by themselves yet)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.DEEP_WELL_SPAWN.set(false);
            return true;
        });
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "vastforest unlock all", "clear @s",
                "effect give @s minecraft:resistance 900 4 true", "effect give @s minecraft:regeneration 900 4 true", "fear @s drowning overcome");
        parkMari();
        // The reef nearest the middle: its clearing.
        double[] site = null;
        for (int r = 1; r <= 4 && site == null; r++) {
            for (int i = -r; i <= r && site == null; i++) {
                for (int j = -r; j <= r && site == null; j++) {
                    if (com.omori.omorimod.deepwell.DeepWellTerrain.site(i, j) == com.omori.omorimod.deepwell.DeepWellTerrain.Site.REEF) {
                        site = com.omori.omorimod.deepwell.DeepWellTerrain.siteAt(i, j);
                    }
                }
            }
        }
        int sx = (int) Math.floor(site[0]), sz = (int) Math.floor(site[1]);
        Vec3 s = new Vec3(sx + 0.5, com.omori.omorimod.deepwell.DeepWellTerrain.top(sx, sz) + 1, sz + 0.5);
        commands(60, String.format(java.util.Locale.ROOT, "execute in omori:deep_well run tp @s %.2f %.2f %.2f 180 10", s.x, s.y, s.z + 12));
        serverCheck(1, "(down in the DEEP WELL, by a reef)", player -> com.omori.omorimod.deepwell.DeepWell.isIn(player.level()));
        // The reef as seen from over its edge: its things whole (none with bits of its neighbours on OMORI's sheet: no strips
        // down their sides, no bars over them).
        Vec3 eye = s.add(2, 9, 26);
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(eye, s.add(0, 4, 0));
        });
        step(20, () -> screenshot("omoritest_deepwell_reef.png"));
        step(1, () -> cameraAt(null, null));
        // Each summoned out in front of OMORI (in creative: let alone), the swimmers a few blocks up: on the open sand by
        // the ship (few things standing about there to hide them).
        Vec3 c = new Vec3(24.5, com.omori.omorimod.deepwell.DeepWellTerrain.top(24, 40) + 1, 40.5);
        commands(40, String.format(java.util.Locale.ROOT, "execute in omori:deep_well run tp @s %.2f %.2f %.2f 180 10", c.x, c.y, c.z + 12));
        String[] ids = {"fish_bunny", "mussel", "shark_fin", "snaley"};
        for (int k = 0; k < ids.length; k++) {
            boolean swims = k != 1;
            commands(1, String.format(java.util.Locale.ROOT, "execute in omori:deep_well run summon omori:glitch_%s %.2f %.2f %.2f", ids[k],
                    c.x - 9 + k * 6, c.y + (swims ? 3 : 0), c.z));
        }
        serverCheck(80, "the swimmers still up in the water (not sunk to the floor), MUSSEL standing on it", player -> {
            var level = player.serverLevel();
            var all = level.getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, new net.minecraft.world.phys.AABB(c, c).inflate(30));
            boolean ok = all.size() == 4;
            for (var g : all) {
                int floor = com.omori.omorimod.deepwell.DeepWellTerrain.top(g.getBlockX(), g.getBlockZ()) + 1;
                LOGGER.info("[OMORITEST] ...{} at {} (floor {}), on the ground {}", g.kind(), g.position(), floor, g.onGround());
                ok &= g instanceof com.omori.omorimod.glitch.GlitchSwimmer ? g.getY() > floor + 0.9 && !g.onGround() : g.onGround();
            }
            return ok;
        });
        Class<?>[] classes = {com.omori.omorimod.glitch.GlitchFishBunny.class, com.omori.omorimod.glitch.GlitchMussel.class,
                com.omori.omorimod.glitch.GlitchSharkFin.class, com.omori.omorimod.glitch.GlitchSnaley.class};
        for (int k = 0; k < ids.length; k++) {
            String id = ids[k];
            @SuppressWarnings("unchecked") Class<? extends net.minecraft.world.entity.Entity> type = (Class<? extends net.minecraft.world.entity.Entity>) classes[k];
            step(1, () -> {
                var e = nearestClient(mc, type, c);
                if (e != null) {
                    double back = 2.2 + e.getBbWidth() * 1.6;
                    Vec3 mid = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    cameraAt(mid.add(0.8, e.getBbHeight() * 0.35 + 0.3, back), mid);
                }
            });
            step(12, () -> screenshot("omoritest_deepwell_foe_" + id + ".png"));
        }
        step(1, () -> cameraAt(null, null));
        step(1, () -> {
            cameraAt(c.add(0, 7, 18), c.add(0, 2, 0));
        });
        step(10, () -> screenshot("omoritest_deepwell_foes_all.png"));
        step(1, () -> cameraAt(null, null));
        // Hurtable: at OMORI. The SHARK FIN rushes at it now and then; the FISH BUNNY swims up to it. (MUSSEL's punches
        // throwing it back only so far: the sea holds it.)
        commands(1, "gamemode survival");
        int[] watched = {0};
        double[] highest = {-1e9};
        java.util.function.Consumer<ServerPlayer> watch = player -> {
            highest[0] = Math.max(highest[0], player.getY());
            if (watched[0]++ % 40 == 0) {
                var level = player.serverLevel();
                for (var g : level.getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, player.getBoundingBox().inflate(60))) {
                    LOGGER.info("[OMORITEST] ...{} {} blocks off OMORI (at {}), after {}{}", g.kind(), String.format(java.util.Locale.ROOT, "%.1f",
                            g.distanceTo(player)), player.position(), g.getTarget() == null ? "nobody" : g.getTarget().getName().getString(),
                            g instanceof com.omori.omorimod.glitch.GlitchSharkFin shark && shark.rushing() ? ", rushing" : "");
                }
            }
        };
        serverUntil(300, "the SHARK FIN rushes at OMORI", player -> {
            watch.accept(player);
            return player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchSharkFin.class, player.getBoundingBox().inflate(40))
                    .stream().anyMatch(com.omori.omorimod.glitch.GlitchSharkFin::rushing);
        });
        serverUntil(300, "the FISH BUNNY swum up to OMORI", player -> {
            watch.accept(player);
            var fish = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchFishBunny.class, player.getBoundingBox().inflate(40));
            return !fish.isEmpty() && fish.get(0).distanceTo(player) < 2.5;
        });
        serverCheck(1, "...hit and hit, OMORI never thrown far up (the sea holds it)", player -> {
            int floor = com.omori.omorimod.deepwell.DeepWellTerrain.top(player.getBlockX(), player.getBlockZ()) + 1;
            LOGGER.info("[OMORITEST] ...highest {}, floor here {}, now {}", highest[0], floor, player.getY());
            return highest[0] < c.y + 5;
        });
        step(1, () -> {
            mc.options.hideGui = false;
            screenshot("omoritest_deepwell_foes_at_omori.png");
        });
        serverCheck(1, "SNALEY's ink: OMORI blinded a moment, right by it", player -> {
            var level = player.serverLevel();
            var snaley = level.getEntitiesOfClass(com.omori.omorimod.glitch.GlitchSnaley.class, player.getBoundingBox().inflate(40));
            if (snaley.isEmpty()) return false;
            snaley.get(0).teleportTo(player.getX() + 2, player.getY(), player.getZ());
            snaley.get(0).ink(level);
            return player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS);
        });
        step(3, () -> screenshot("omoritest_deepwell_snaley_ink.png"));
        commands(1, "effect clear @s minecraft:blindness", "kill @e[type=omori:glitch_fish_bunny]", "kill @e[type=omori:glitch_mussel]",
                "kill @e[type=omori:glitch_shark_fin]", "kill @e[type=omori:glitch_snaley]", "kill @e[type=omori:glitch_reverse_mermaid]");
        // The spawner's own: twelve about OMORI out at the reef.
        commands(40, String.format(java.util.Locale.ROOT, "execute in omori:deep_well run tp @s %.2f %.2f %.2f 180 10", s.x, s.y, s.z + 12));
        serverCheck(5, "the spawner's: the DEEP WELL's kinds, the swimmers in the water over the floor, the others on it", player -> {
            var level = player.serverLevel();
            java.util.Set<com.omori.omorimod.glitch.GlitchKind> fit = java.util.EnumSet.of(com.omori.omorimod.glitch.GlitchKind.FISH_BUNNY,
                    com.omori.omorimod.glitch.GlitchKind.MUSSEL, com.omori.omorimod.glitch.GlitchKind.SHARK_FIN,
                    com.omori.omorimod.glitch.GlitchKind.SNALEY, com.omori.omorimod.glitch.GlitchKind.REVERSE_MERMAID);
            boolean ok = true;
            int made = 0;
            java.util.Map<com.omori.omorimod.glitch.GlitchKind, Integer> count = new java.util.EnumMap<>(com.omori.omorimod.glitch.GlitchKind.class);
            for (int i = 0; i < 12; i++) {
                var g = com.omori.omorimod.deepwell.DeepWellSpawner.spawnNear(level, player, level.getRandom());
                if (g == null) continue;
                made++;
                count.merge(g.kind(), 1, Integer::sum);
                int floor = com.omori.omorimod.deepwell.DeepWellTerrain.top(g.getBlockX(), g.getBlockZ()) + 1;
                double far = Math.sqrt(g.getX() * g.getX() + g.getZ() * g.getZ());
                ok &= fit.contains(g.kind()) && far >= com.omori.omorimod.deepwell.DeepWellSpawner.SAFE
                        && (g instanceof com.omori.omorimod.glitch.GlitchSwimmer ? g.getY() >= floor + 1.4 : Math.abs(g.getY() - floor) < 0.01)
                        && g.omoriLevel() >= g.kind().fewestLevel && g.omoriLevel() <= g.kind().mostLevel;
            }
            LOGGER.info("[OMORITEST] ...{} made: {}", made, count);
            return ok && made >= 10;
        });
        commands(1, "kill @e[type=omori:glitch_fish_bunny]", "kill @e[type=omori:glitch_mussel]", "kill @e[type=omori:glitch_shark_fin]",
                "kill @e[type=omori:glitch_snaley]", "kill @e[type=omori:glitch_reverse_mermaid]");
        // By the ship: none.
        commands(40, "execute in omori:deep_well run tp @s 0.5 52 16.5 180 10");
        serverCheck(1, "none come round the sunken ship (where OMORI comes down)", player -> {
            var level = player.serverLevel();
            for (int i = 0; i < 12; i++) {
                var g = com.omori.omorimod.deepwell.DeepWellSpawner.spawnNear(level, player, level.getRandom());
                if (g != null) {
                    LOGGER.info("[OMORITEST] ...one came at {}", g.position());
                    g.discard();
                    return false;
                }
            }
            return true;
        });
        // By themselves, out at the reef, as often as can be: soon some round OMORI.
        commands(40, String.format(java.util.Locale.ROOT, "execute in omori:deep_well run tp @s %.2f %.2f %.2f 180 10", s.x, s.y, s.z + 12));
        serverCheck(1, "(coming by themselves, every second)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.EVERY_SECONDS.set(1);
            com.omori.omorimod.glitch.GlitchConfig.DEEP_WELL_SPAWN.set(true);
            return true;
        });
        serverUntil(200, "by themselves: some of the DEEP WELL's glitches come round OMORI", player ->
                player.serverLevel().getEntitiesOfClass(com.omori.omorimod.glitch.GlitchMob.class, player.getBoundingBox().inflate(40)).size() >= 2);
        serverCheck(1, "(as often as they come again)", player -> {
            com.omori.omorimod.glitch.GlitchConfig.EVERY_SECONDS.set(10);
            return true;
        });
        commands(1, "kill @e[type=omori:glitch_fish_bunny]", "kill @e[type=omori:glitch_mussel]", "kill @e[type=omori:glitch_shark_fin]",
                "kill @e[type=omori:glitch_snaley]", "kill @e[type=omori:glitch_reverse_mermaid]", "effect clear @s", "difficulty peaceful");
    }

    /**
     * The sea under NORTH COAST (deepwell/DeepWell): off the end of its pier, no longer afraid of drowning, OMORI goes down
     * into the DEEP WELL, slowly, onto the sand by the sunken ship; swims (up, down; walks as out of the water; no fall
     * hurts); its things (client/DeepWellDecor) and its sites; the bubbles by the ship carry it up and out: back on the pier.
     */
    static void sectionsDeepWell(Minecraft mc) {
        section("deep_well_dive");
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "time set noon", "vastforest unlock all", "clear @s",
                "effect give @s minecraft:resistance 900 4 true", "fear @s drowning overcome");
        parkMari();
        serverCheck(1, "(NORTH COAST seen come back already)", player -> {
            com.omori.omorimod.deepwell.DeepWell.sawCoastForTests(player, true);
            return true;
        });
        Vec3 pier = com.omori.omorimod.deepwell.DeepWell.pierEnd();
        commands(40, vastTp(pier, 180, 10));
        serverCheck(1, "(on the end of NORTH COAST's pier, out over the sea, still in the Vast Forest)", player ->
                com.omori.omorimod.headspace.Headspace.isIn(player.level()) && player.position().distanceTo(pier) < 1);
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(80, "walked off the pier's end into the sea: down in the DEEP WELL", player -> com.omori.omorimod.deepwell.DeepWell.isIn(player.level()));
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "...coming down over the sand south of the sunken ship", player -> {
            LOGGER.info("[OMORITEST] ...at {} (arrival {})", player.position(), com.omori.omorimod.deepwell.DeepWell.arrival());
            return player.position().distanceTo(com.omori.omorimod.deepwell.DeepWell.arrival()) < 4;
        });
        step(1, () -> mc.options.hideGui = true);
        step(20, () -> screenshot("omoritest_deepwell_arrive.png"));
        double[] y0 = {0};
        serverCheck(1, "(how high now)", player -> {
            y0[0] = player.getY();
            return true;
        });
        serverCheck(20, "...sinking slowly (not falling)", player -> {
            double fell = y0[0] - player.getY();
            LOGGER.info("[OMORITEST] ...sank {} blocks in 20 ticks", fell);
            return fell > 0.3 && fell < 5;
        });
        serverUntil(500, "...down on the sand, unhurt", player -> player.onGround() && player.getHealth() >= player.getMaxHealth() - 0.01F);
        step(10, () -> screenshot("omoritest_deepwell_floor.png"));
        // Swimming: up while jump is held, down while crouch is held; walking as out of the water.
        serverCheck(1, "(how high now)", player -> {
            y0[0] = player.getY();
            return true;
        });
        step(1, () -> mc.options.keyJump.setDown(true));
        step(30, () -> mc.options.keyJump.setDown(false));
        serverCheck(1, "jump held: swum up", player -> {
            LOGGER.info("[OMORITEST] ...up {} blocks", player.getY() - y0[0]);
            return player.getY() - y0[0] > 3;
        });
        step(1, () -> screenshot("omoritest_deepwell_swimming.png"));
        step(1, () -> mc.options.keyShift.setDown(true));
        serverUntil(200, "crouch held: swum down to the sand again", net.minecraft.world.entity.Entity::onGround);
        step(1, () -> mc.options.keyShift.setDown(false));
        double[] at = {0, 0};
        serverCheck(5, "(where it stands)", player -> {
            at[0] = player.getX();
            at[1] = player.getZ();
            return true;
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        step(20, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "walking on the sand as out of the water (as far in a second)", player -> {
            double d = Math.hypot(player.getX() - at[0], player.getZ() - at[1]);
            LOGGER.info("[OMORITEST] ...walked {} blocks in 20 ticks", d);
            return d > 3;
        });
        // Its things round the ship, as seen (from all round, and from over it).
        Vec3 hub = new Vec3(0.5, com.omori.omorimod.deepwell.DeepWellTerrain.top(0, 0) + 1, 0.5);
        int[][] views = {{0, 26, 0}, {28, 6, 1}, {-30, -4, 2}, {4, -40, 3}};
        for (int[] v : views) {
            int k = v[2];
            step(1, () -> cameraAt(hub.add(v[0], 7, v[1]), hub.add(0, 5, -8)));
            step(15, () -> screenshot("omoritest_deepwell_hub_" + k + ".png"));
        }
        step(1, () -> cameraAt(hub.add(0, 46, 34), hub.add(0, 0, -6)));
        step(15, () -> screenshot("omoritest_deepwell_hub_above.png"));
        // Looking up from the sand: the sea's top all round (no hole over the view of it).
        step(1, () -> cameraAt(hub.add(6, 2, 10), hub.add(6, 60, -20)));
        step(15, () -> screenshot("omoritest_deepwell_up.png"));
        step(1, () -> cameraAt(null, null));
        until(5, "its things drawn round it", () -> com.omori.omorimod.client.DeepWellDecor.drawnForTests() > 20);
        // Each kind of site, the nearest of each to the middle: in its clearing (flat sand, no rock standing in it).
        for (com.omori.omorimod.deepwell.DeepWellTerrain.Site kind : com.omori.omorimod.deepwell.DeepWellTerrain.Site.values()) {
            if (kind == com.omori.omorimod.deepwell.DeepWellTerrain.Site.SHIP) continue;
            double[] site = null;
            for (int r = 1; r <= 4 && site == null; r++) {
                for (int i = -r; i <= r && site == null; i++) {
                    for (int j = -r; j <= r && site == null; j++) {
                        if (com.omori.omorimod.deepwell.DeepWellTerrain.site(i, j) == kind) site = com.omori.omorimod.deepwell.DeepWellTerrain.siteAt(i, j);
                    }
                }
            }
            if (site == null) continue;
            int sx = (int) Math.floor(site[0]), sz = (int) Math.floor(site[1]);
            Vec3 s = new Vec3(site[0], com.omori.omorimod.deepwell.DeepWellTerrain.top(sx, sz) + 1, site[1]);
            String name = kind.name().toLowerCase(java.util.Locale.ROOT);
            int highest = Integer.MIN_VALUE, rocks = 0;
            for (int dx = -18; dx <= 18; dx++) {
                for (int dz = -18; dz <= 18; dz++) {
                    if (dx * dx + dz * dz > 18 * 18) continue;
                    highest = Math.max(highest, com.omori.omorimod.deepwell.DeepWellTerrain.top(sx + dx, sz + dz));
                    rocks += com.omori.omorimod.deepwell.DeepWellTerrain.sand(sx + dx, sz + dz) ? 0 : 1;
                }
            }
            int high = highest, rocky = rocks;
            step(1, () -> {
                LOGGER.info("[OMORITEST] ...{} at ({}, {}): {} rock columns, its floor {} .. {}", name, sx, sz, rocky, (int) s.y - 1, high);
                check("the " + name + " in its clearing: no rock in it, its sand nearly flat", rocky == 0 && high - (s.y - 1) < 6);
            });
            Vec3 eye = s.add(2, Math.max(8, high - s.y + 6), 26);
            commands(60, String.format(java.util.Locale.ROOT, "execute in omori:deep_well run tp @s %.2f %.2f %.2f 180 10", s.x, s.y + 3, s.z + 22));
            step(1, () -> cameraAt(eye, s.add(0, 4, 0)));
            step(30, () -> screenshot("omoritest_deepwell_site_" + name + ".png"));
            step(1, () -> cameraAt(null, null));
        }
        // The bubbles by the ship: carried up and out of the top, back on the pier.
        Vec3 column = new Vec3(com.omori.omorimod.deepwell.DeepWell.BUBBLES_X, 0, com.omori.omorimod.deepwell.DeepWell.BUBBLES_Z);
        commands(60, String.format(java.util.Locale.ROOT, "execute in omori:deep_well run tp @s %.2f %.2f %.2f 0 -20", column.x,
                (double) com.omori.omorimod.deepwell.DeepWellTerrain.top((int) Math.floor(column.x), (int) Math.floor(column.z)) + 2, column.z));
        step(10, () -> screenshot("omoritest_deepwell_bubbles.png"));
        serverUntil(400, "in the bubbles by the ship: carried up and out of the top, on the pier again", player ->
                com.omori.omorimod.headspace.Headspace.isIn(player.level()) && player.position().distanceTo(pier) < 2);
        step(1, () -> mc.options.hideGui = false);
        serverCheck(20, "...not straight back down (the pier isn't the sea)", player -> com.omori.omorimod.headspace.Headspace.isIn(player.level()));
        commands(1, "effect clear @s");
    }

    /** The DEEP WELL's things round (x, z) as client/DeepWellDecor has them: name, kind, x, y, z, width, height, glitch. */
    static List<String[]> deepWellThings(double x, double z, double reach) {
        List<String[]> out = new java.util.ArrayList<>();
        for (String s : com.omori.omorimod.client.DeepWellDecor.aroundForTests(x, z, reach)) out.add(s.split(" "));
        return out;
    }

    /** The first of the DEEP WELL's things of that kind (or name) found going out from the ship (x, y, z), or null. */
    @Nullable
    static Vec3 findDeepWellThing(String kindOrName, int most) {
        for (int r = 0; r <= most; r += 48) {
            for (int a = 0; a < Math.max(1, r / 16); a++) {
                double ang = a * Math.PI * 2 / Math.max(1, r / 16), x = Math.cos(ang) * r, z = Math.sin(ang) * r;
                for (String[] t : deepWellThings(x, z, 40)) {
                    if (t[0].equals(kindOrName) || t[1].equals(kindOrName)) {
                        return new Vec3(Double.parseDouble(t[2]), Double.parseDouble(t[3]), Double.parseDouble(t[4]));
                    }
                }
            }
        }
        return null;
    }

    /** The nearest site of that kind to the ship (its middle, on its floor), or null. */
    @Nullable
    static Vec3 deepWellSite(com.omori.omorimod.deepwell.DeepWellTerrain.Site kind) {
        double[] best = null;
        for (int i = -4; i <= 4; i++) {
            for (int j = -4; j <= 4; j++) {
                if (com.omori.omorimod.deepwell.DeepWellTerrain.site(i, j) != kind) continue;
                double[] at = com.omori.omorimod.deepwell.DeepWellTerrain.siteAt(i, j);
                if (best == null || at[0] * at[0] + at[1] * at[1] < best[0] * best[0] + best[1] * best[1]) best = at;
            }
        }
        if (best == null) return null;
        int x = (int) Math.floor(best[0]), z = (int) Math.floor(best[1]);
        return new Vec3(best[0], com.omori.omorimod.deepwell.DeepWellTerrain.top(x, z) + 1, best[1]);
    }

    /** The painting of that site (DeepWellSites), or null. */
    @Nullable
    static com.omori.omorimod.deepwell.DeepWellSites.Painting paintingAt(Vec3 site) {
        com.omori.omorimod.deepwell.DeepWellSites.Painting best = null;
        for (var p : com.omori.omorimod.deepwell.DeepWellSites.paintingsNear(site.x, site.z)) {
            if (best == null || Math.hypot(p.x() - site.x, p.z() - site.z) < Math.hypot(best.x() - site.x, best.z() - site.z)) best = p;
        }
        return best;
    }

    /** A camera's place there, kept over the DEEP WELL's floor (never inside its ground). */
    static Vec3 overFloor(Vec3 at) {
        return new Vec3(at.x, Math.max(at.y, com.omori.omorimod.deepwell.DeepWellTerrain.top((int) Math.floor(at.x), (int) Math.floor(at.z)) + 2.2), at.z);
    }

    /** (DADDY LONGLEGS as if seen down there already: his scene doesn't come in the middle of another section's.) */
    static void daddySeenDown() {
        serverCheck(1, "(DADDY LONGLEGS seen down there already)", player -> {
            com.omori.omorimod.deepwell.DeepWellDaddy.seenForTests(player, true);
            return true;
        });
    }

    /** The player taken down into the DEEP WELL near a place (by {@code off}), if it is known (else left where it is). */
    static boolean deepWellNear(net.minecraft.server.level.ServerPlayer player, @Nullable Vec3 at, Vec3 off, float yaw, float pitch) {
        if (at != null) {
            Vec3 to = at.add(off);
            player.teleportTo(player.server.getLevel(com.omori.omorimod.deepwell.DeepWell.LEVEL), to.x, to.y, to.z, yaw, pitch);
        }
        return true;
    }

    static String deepTp(Vec3 at, float yaw, float pitch) {
        return String.format(java.util.Locale.ROOT, "execute in omori:deep_well run tp @s %.2f %.2f %.2f %.1f %.1f", at.x, at.y, at.z, yaw, pitch);
    }

    /**
     * The DEEP WELL reworked (the user's list): "Mari?" swimming after OMORI down there; its music ("Sinking" only, its
     * name shown); its paintings standing still (the ship, the ways in), walled, their doors only painted; a share of its
     * things glitched, its sea cows the most; BLACK SPACE's reeds where the BRANCH CORAL was; its clams in 3D; black hands
     * and darker rock down in its trenches; the KEYS' holes and their smoke; its jellyfish see-through; the DEEPER WELL's
     * twelve residents and their lines (mumbling to anyone but OMORI); its WATERMELONS; its foes' Minecraft loot; THE ABYSS's
     * SOMETHINGS; DADDY LONGLEGS's word.
     */
    static void sectionsDeepWellRework(Minecraft mc) {
        section("deep_well_mari_swim");
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "effect clear @s", "vastforest unlock all");
        Vec3 swimAt = new Vec3(0.5, com.omori.omorimod.deepwell.DeepWellTerrain.top(0, 30) + 1, 30.5);
        commands(40, deepTp(swimAt, 180, 0));
        serverCheck(1, "(\"Mari?\" following it, down there with it)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.summonFor(player);
            if (mari == null) return false;
            if (mari.level() != player.level()) {
                mari.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(player.serverLevel(), player.position().add(2, 0, 0),
                        Vec3.ZERO, 0, 0, net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
            }
            return true;
        });
        serverUntil(60, "(\"Mari?\" down there, by it)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            return mari != null && com.omori.omorimod.deepwell.DeepWell.isIn(mari.level()) && mari.distanceTo(player) < 6;
        });
        serverCheck(1, "(OMORI up off the floor, staying there)", player -> {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(swimAt.x, swimAt.y + 12, swimAt.z);
            return true;
        });
        serverUntil(200, "\"Mari?\" swims up after it (no ground to walk on up there)", player -> {
            var mari = com.omori.omorimod.headspace.MariStory.find(player.server);
            return mari != null && mari.distanceTo(player) < 4 && mari.getY() > swimAt.y + 7;
        });
        step(1, () -> {
            mc.options.hideGui = true;
            cameraAt(swimAt.add(7, 13, 4), swimAt.add(0, 12, 0));
        });
        step(10, () -> screenshot("omoritest_dw2_mari_swim.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "(down again)", player -> {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            return true;
        });
        parkMari();

        section("deep_well_world");
        commands(1, "class @s omori", "gamemode creative", "difficulty peaceful", "time set noon", "effect clear @s");
        parkMari();
        daddySeenDown();
        // Its music: only "Sinking" (DEEPER WELL's), its name in the corner.
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5");
        commands(60, deepTp(new Vec3(0.5, 60, 16.5), 180, 10));
        until(600, "its music: \"Sinking\", its name shown in the corner", () -> "Sinking".equals(com.omori.omorimod.client.NowPlaying.shownForTests()));
        step(5, () -> screenshot("omoritest_dw2_now_playing.png"));
        step(1, () -> mc.options.hideGui = true);
        // The sunken ship: a painting, standing still as drawn (from its front, aside, its edge).
        var ship = com.omori.omorimod.deepwell.DeepWellSites.paintings(0, 0).get(0);
        int shipFoot = com.omori.omorimod.deepwell.DeepWellSites.foot(ship);
        Vec3 shipMid = new Vec3(ship.x(), shipFoot + 8, ship.z());
        step(1, () -> cameraAt(shipMid.add(0, 3, 32), shipMid));
        step(20, () -> screenshot("omoritest_dw2_ship_front.png"));
        step(1, () -> cameraAt(shipMid.add(24, 3, 22), shipMid));
        step(10, () -> screenshot("omoritest_dw2_ship_angle.png"));
        step(1, () -> cameraAt(shipMid.add(34, 2, 0.5), shipMid));
        step(10, () -> screenshot("omoritest_dw2_ship_side.png"));
        // Its other paintings, at their sites (front and aside), and what is round them.
        for (var kind : new com.omori.omorimod.deepwell.DeepWellTerrain.Site[]{com.omori.omorimod.deepwell.DeepWellTerrain.Site.SUBMARINE,
                com.omori.omorimod.deepwell.DeepWellTerrain.Site.ANGLER, com.omori.omorimod.deepwell.DeepWellTerrain.Site.FARM,
                com.omori.omorimod.deepwell.DeepWellTerrain.Site.REEF}) {
            Vec3 site = deepWellSite(kind);
            if (site == null) continue;
            String name = kind.name().toLowerCase(java.util.Locale.ROOT);
            var p = paintingAt(site);
            Vec3 mid = p == null ? site.add(0, 4, 0) : new Vec3(p.x(), com.omori.omorimod.deepwell.DeepWellSites.foot(p) + com.omori.omorimod.deepwell.DeepWellSites.height(p) / 2, p.z());
            Vec3 front = p == null ? new Vec3(0, 0, 1) : new Vec3(p.outX(), 0, p.outZ());
            Vec3 side = p == null ? new Vec3(1, 0, 0) : new Vec3(p.acrossX(), 0, p.acrossZ());
            commands(60, deepTp(site.add(front.scale(20)).add(0, 2, 0), 0, 0));
            step(1, () -> cameraAt(mid.add(front.scale(22)).add(0, 4, 0), mid));
            step(30, () -> screenshot("omoritest_dw2_" + name + "_front.png"));
            step(1, () -> cameraAt(mid.add(front.scale(14)).add(side.scale(16)).add(0, 3, 0), mid));
            step(10, () -> screenshot("omoritest_dw2_" + name + "_angle.png"));
        }
        step(1, () -> cameraAt(null, null));
        // A share of its things glitched; its sea cows (at the farm) all of them, the most.
        step(1, () -> {
            int all = 0, glitched = 0, cows = 0, cowsGlitched = 0;
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    for (String[] t : deepWellThings(i * 176, j * 176, 120)) {
                        all++;
                        glitched += Float.parseFloat(t[7]) > 0 ? 1 : 0;
                        if (t[0].equals("seacow")) {
                            cows++;
                            cowsGlitched += Float.parseFloat(t[7]) >= 1 ? 1 : 0;
                        }
                    }
                }
            }
            LOGGER.info("[OMORITEST] ...{} of {} things glitched; sea cows {} ({} all glitched)", glitched, all, cows, cowsGlitched);
            check("about 15% of its things glitched (10-22%)", all > 200 && glitched > all * 0.10 && glitched < all * 0.22);
            check("...its sea cows all of them, the most", cows > 0 && cowsGlitched == cows);
        });
        Vec3 farm = deepWellSite(com.omori.omorimod.deepwell.DeepWellTerrain.Site.FARM);
        if (farm != null) {
            commands(40, deepTp(farm.add(0, 2, 18), 180, 10));
            step(1, () -> cameraAt(farm.add(4, 5, 16), farm.add(0, 1, 6)));
            step(20, () -> screenshot("omoritest_dw2_seacows_0.png"));
            step(3, () -> screenshot("omoritest_dw2_seacows_1.png"));
            step(1, () -> cameraAt(null, null));
        }
        // Where the BRANCH CORAL stood (the reef's middle): BLACK SPACE's black reeds; none of the coral, its dead one, its apple tree.
        Vec3 reef = deepWellSite(com.omori.omorimod.deepwell.DeepWellTerrain.Site.REEF);
        if (reef != null) {
            step(1, () -> check("no BRANCH CORAL (nor its dead one, nor its apple tree, nor the uncut rock tower) anywhere, BLACK SPACE's reeds at the reef",
                    deepWellThings(reef.x, reef.z, 60).stream().noneMatch(t -> t[0].equals("coral_swing") || t[0].equals("tree_black")
                            || t[0].equals("tree_dead") || t[0].equals("tower_blue") || t[0].equals("clam"))
                            && deepWellThings(reef.x, reef.z, 6).stream().anyMatch(t -> t[0].startsWith("bs_weed"))));
            commands(40, deepTp(reef.add(0, 2, 14), 180, 10));
            step(1, () -> cameraAt(reef.add(3, 4, 11), reef.add(0, 2, 0)));
            step(20, () -> screenshot("omoritest_dw2_reef_reeds.png"));
            step(1, () -> cameraAt(null, null));
        }
        // A giant clam (3D), its shell opening and closing. (Its things found when the step runs: the client's.)
        java.util.concurrent.atomic.AtomicReference<Vec3> clam = new java.util.concurrent.atomic.AtomicReference<>();
        step(1, () -> {
            clam.set(findDeepWellThing("CLAM", 400));
            check("giant clams on the sand (in 3D)", clam.get() != null);
        });
        serverCheck(1, "(by a clam)", player -> deepWellNear(player, clam.get(), new Vec3(0, 2, 6), 180, 20));
        step(50, () -> {
            if (clam.get() != null) cameraAt(clam.get().add(2.6, 2.4, 3.4), clam.get().add(0, 0.4, 0));
        });
        step(20, () -> screenshot("omoritest_dw2_clam_0.png"));
        step(30, () -> screenshot("omoritest_dw2_clam_1.png"));
        step(1, () -> {
            if (clam.get() != null) cameraAt(clam.get().add(-3.4, 1.2, -1.5), clam.get().add(0, 0.5, 0));
        });
        step(5, () -> screenshot("omoritest_dw2_clam_2.png"));
        step(1, () -> cameraAt(null, null));
        // Down in a trench: black hands reaching up; its rock darker the deeper.
        java.util.concurrent.atomic.AtomicReference<Vec3> hands = new java.util.concurrent.atomic.AtomicReference<>();
        step(1, () -> {
            hands.set(findDeepWellThing("HAND", 900));
            check("black hands down in the trenches", hands.get() != null);
            check("...its ground darker that deep", hands.get() != null
                    && com.omori.omorimod.client.DeepWellClient.groundTint((int) hands.get().y - 1, true) < 0x909090
                    && com.omori.omorimod.client.DeepWellClient.groundTint(com.omori.omorimod.deepwell.DeepWellTerrain.FLOOR, true) == 0xFFFFFF);
        });
        serverCheck(1, "(by the hands)", player -> deepWellNear(player, hands.get(), new Vec3(0, 12, 0), 180, 60));
        step(60, () -> {
            if (hands.get() != null) cameraAt(overFloor(hands.get().add(0.7, 3.2, 1.6)), hands.get().add(0, 0.8, 0));
        });
        step(30, () -> screenshot("omoritest_dw2_hands_0.png"));
        step(1, () -> {
            if (hands.get() != null) cameraAt(overFloor(hands.get().add(5, 26, 7)), hands.get());
        });
        step(10, () -> screenshot("omoritest_dw2_trench_dark.png"));
        step(1, () -> cameraAt(null, null));
        // A KEY's hole, its black smoke up out of it, seen from far off (through the fog) and close.
        int[] hole = null;
        for (int r = 0; r <= 6 && hole == null; r++) {
            for (int i = -r; i <= r && hole == null; i++) {
                for (int j = -r; j <= r && hole == null; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) == r) hole = com.omori.omorimod.deepwell.DeepWellSites.hole(i, j);
                }
            }
        }
        int[] theHole = hole;
        step(1, () -> check("the holes the KEYS leave (rare)", theHole != null));
        if (theHole != null) {
            Vec3 h = new Vec3(theHole[0] + 0.5, com.omori.omorimod.deepwell.DeepWellTerrain.top(theHole[0], theHole[1]) + 1, theHole[1] + 0.5);
            LOGGER.info("[OMORITEST] ...a hole at {} (deep {})", h, com.omori.omorimod.deepwell.DeepWellTerrain.trench(h.x, h.z));
            Vec3 far = overFloor(new Vec3(h.x + 60, h.y + 30, h.z + 60)).add(0, 10, 0);
            // (OMORI a little behind the camera, not where it is: the camera would be inside it.)
            commands(60, deepTp(far.add(6, 0, 6), 135, 0));
            step(1, () -> cameraAt(far, h.add(0, 40, 0)));
            step(30, () -> screenshot("omoritest_dw2_hole_far.png"));
            until(5, "...its smoke drawn from afar (through the fog)", () -> com.omori.omorimod.client.DeepWellClient.smokeForTests() > 0);
            commands(40, deepTp(h.add(0, 9, 0), 180, 60));
            step(1, () -> cameraAt(overFloor(h.add(2, 7, 3.5)), h));
            step(20, () -> screenshot("omoritest_dw2_hole_near.png"));
            step(1, () -> cameraAt(overFloor(h.add(3, 1, 4)), h.add(0, 30, 0)));
            step(5, () -> screenshot("omoritest_dw2_hole_up.png"));
            step(1, () -> cameraAt(null, null));
        }
        // Its jellyfish (see-through where they are), its bushes (clean cut), close.
        java.util.concurrent.atomic.AtomicReference<Vec3> jelly = new java.util.concurrent.atomic.AtomicReference<>();
        step(1, () -> jelly.set(findDeepWellThing("DRIFT", 300)));
        serverCheck(1, "(by a jellyfish)", player -> deepWellNear(player, jelly.get(), new Vec3(0, -1, 5), 180, 0));
        step(40, () -> {
            if (jelly.get() != null) cameraAt(jelly.get().add(0, 1.2, 3.5), jelly.get().add(0, 1.2, 0));
        });
        step(20, () -> screenshot("omoritest_dw2_jelly.png"));
        java.util.concurrent.atomic.AtomicReference<Vec3> bush = new java.util.concurrent.atomic.AtomicReference<>();
        step(1, () -> {
            cameraAt(null, null);
            bush.set(findDeepWellThing("bush_teal", 300));
        });
        serverCheck(1, "(by a bush)", player -> deepWellNear(player, bush.get(), new Vec3(0, 1, 5), 180, 10));
        step(40, () -> {
            if (bush.get() != null) cameraAt(bush.get().add(0, 2, 4), bush.get().add(0, 1.6, 0));
        });
        step(20, () -> screenshot("omoritest_dw2_bush.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });

        section("deep_well_paintings");
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect give @s minecraft:resistance 900 4 true");
        parkMari();
        daddySeenDown();
        // The ship's wall (invisible, along its drawing, all over its door), and trying to go in by its door.
        Vec3 shipDoor;
        {
            var d = com.omori.omorimod.deepwell.DeepWellDrawings.get("ship");
            double along = ((ship.door()[0] + ship.door()[2]) / 2.0 - d.w() / 2.0) * ship.pixel();
            double x = ship.x() + ship.acrossX() * along + ship.outX() * 1.6, z = ship.z() + ship.acrossZ() * along + ship.outZ() * 1.6;
            shipDoor = new Vec3(x, com.omori.omorimod.deepwell.DeepWellTerrain.top((int) Math.floor(x), (int) Math.floor(z)) + 1, z);
        }
        commands(60, deepTp(shipDoor, 180, 0));
        serverUntil(100, "the ship walled along its drawing (unseen), all over its door", player -> {
            var level = player.serverLevel();
            int walls = 0, all = 0;
            for (int[] c : com.omori.omorimod.deepwell.DeepWellSites.wall(ship)) {
                all++;
                walls += level.getBlockState(new BlockPos(c[0], c[1], c[2])).is(com.omori.omorimod.deepwell.DeepWellBlocks.WALL.get())
                        || !level.getBlockState(new BlockPos(c[0], c[1], c[2])).isAir() ? 1 : 0;
            }
            LOGGER.info("[OMORITEST] ...{} of its {} wall's blocks there", walls, all);
            return all > 100 && walls == all;
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        until(80, "up against its door, trying to go in: \"It's just a painting unconnected to anything.\"", () -> {
            Component text = com.omori.omorimod.client.OmoriMessageBox.currentText();
            return text != null && text.getContents() instanceof TranslatableContents t && t.getKey().equals("deepwell.omori.painting");
        });
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(1, "...and not through it (still in front of it)", player ->
                (player.getX() - ship.x()) * ship.outX() + (player.getZ() - ship.z()) * ship.outZ() > 0.4);
        step(10, () -> screenshot("omoritest_dw2_painted_door.png"));
        // The submarine's door too.
        Vec3 sub = deepWellSite(com.omori.omorimod.deepwell.DeepWellTerrain.Site.SUBMARINE);
        if (sub != null) {
            var p = paintingAt(sub);
            var d = com.omori.omorimod.deepwell.DeepWellDrawings.get("submarine");
            double along = ((p.door()[0] + p.door()[2]) / 2.0 - d.w() / 2.0) * p.pixel();
            double dx = p.x() + p.acrossX() * along + p.outX() * 1.6, dz = p.z() + p.acrossZ() * along + p.outZ() * 1.6;
            Vec3 door = new Vec3(dx, com.omori.omorimod.deepwell.DeepWellTerrain.top((int) Math.floor(dx), (int) Math.floor(dz)) + 1, dz);
            float yaw = (float) Math.toDegrees(Math.atan2(p.outX(), -p.outZ()));
            commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5");
            step(10, () -> com.omori.omorimod.client.OmoriMessageBox.show(null, Component.literal("-")));
            commands(60, deepTp(door, yaw, 0));
            step(1, () -> mc.options.keyUp.setDown(true));
            until(80, "the submarine's door: only painted too", () -> {
                Component text = com.omori.omorimod.client.OmoriMessageBox.currentText();
                return text != null && text.getContents() instanceof TranslatableContents t && t.getKey().equals("deepwell.omori.painting");
            });
            step(1, () -> mc.options.keyUp.setDown(false));
            step(10, () -> screenshot("omoritest_dw2_painted_door_sub.png"));
        }

        section("deep_well_residents");
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "effect give @s minecraft:resistance 900 4 true");
        parkMari();
        daddySeenDown();
        var homes = com.omori.omorimod.deepwell.DeepWellSites.homes();
        step(1, () -> mc.options.hideGui = true);
        for (var home : homes) {
            var who = com.omori.omorimod.deepwell.DeeperWellResident.Who.values()[home.index()];
            int hx = (int) Math.floor(home.x()), hz = (int) Math.floor(home.z());
            Vec3 at = new Vec3(home.x(), com.omori.omorimod.deepwell.DeepWellTerrain.top(hx, hz) + 1, home.z());
            // (OMORI out of the way, behind the camera.)
            commands(60, deepTp(overFloor(at.add(0, 0.5, 10)), 180, 10));
            serverUntil(200, who.name() + " at its home (by the " + (home.index() + 1) + "th site nearest the ship)", player ->
                    !player.serverLevel().getEntitiesOfClass(com.omori.omorimod.deepwell.DeeperWellResident.class,
                            new net.minecraft.world.phys.AABB(at, at).inflate(2.5), r -> r.who() == who).isEmpty());
            serverCheck(1, "(where " + who.name() + " is)", player -> {
                for (var r : player.serverLevel().getEntitiesOfClass(com.omori.omorimod.deepwell.DeeperWellResident.class,
                        new net.minecraft.world.phys.AABB(at, at).inflate(6))) {
                    LOGGER.info("[OMORITEST] ...server: {} at {} (home {})", r.who(), r.position(), at);
                }
                return true;
            });
            step(1, () -> {
                cameraAt(overFloor(at.add(0.8, who.tall * 0.5 + 0.8, 3.2 + who.tall * 0.45)), at.add(0, who.tall * 0.45, 0));
                for (var r : mc.level.getEntitiesOfClass(com.omori.omorimod.deepwell.DeeperWellResident.class, new net.minecraft.world.phys.AABB(at, at).inflate(6))) {
                    LOGGER.info("[OMORITEST] ...client: {} at {} box {}", r.who(), r.position(), r.getBoundingBox());
                }
            });
            step(12, () -> screenshot("omoritest_dw2_resident_" + who.name().toLowerCase(java.util.Locale.ROOT) + ".png"));
            step(1, () -> cameraAt(null, null));
        }
        step(1, () -> mc.options.hideGui = false);
        // Talked to: BLANK's line (OMORI's), the second time its other one; anyone else only hears it mumble.
        var blankHome = homes.get(0);
        Vec3 blankAt = new Vec3(blankHome.x(), com.omori.omorimod.deepwell.DeepWellTerrain.top((int) Math.floor(blankHome.x()), (int) Math.floor(blankHome.z())) + 1, blankHome.z());
        serverCheck(1, "(nothing heard from them yet)", player -> {
            player.getPersistentData().remove("omori:deeper_well_heard");
            return true;
        });
        commands(60, deepTp(blankAt.add(0, 0, 2.3), 180, 20));
        step(1, () -> mc.options.keyUse.setDown(false));
        step(5, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(40, "talked to as OMORI: BLANK's line", () -> {
            Component text = com.omori.omorimod.client.OmoriMessageBox.currentText();
            return text != null && text.getContents() instanceof TranslatableContents t && t.getKey().equals("deepwell.omori.resident.blank.0");
        });
        step(30, () -> screenshot("omoritest_dw2_resident_talk.png"));
        step(5, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(40, "...the second time, its other one", () -> {
            Component text = com.omori.omorimod.client.OmoriMessageBox.currentText();
            return text != null && text.getContents() instanceof TranslatableContents t && t.getKey().equals("deepwell.omori.resident.blank.1");
        });
        commands(5, "class @s none");
        step(5, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        until(40, "not OMORI: it only mumbles", () -> {
            Component text = com.omori.omorimod.client.OmoriMessageBox.currentText();
            return text != null && text.getContents() instanceof TranslatableContents t && t.getKey().equals("deepwell.omori.resident.mumbles");
        });
        commands(1, "class @s omori");

        section("deep_well_melons");
        commands(1, "class @s omori", "gamemode survival", "difficulty peaceful", "kill @e[type=item,distance=..30]");
        daddySeenDown();
        // The nearest chunks with a WATERMELON (a green one, a blue one): set down on the sand; smashed, OMORI's third stage's.
        int[] green = null, blue = null;
        for (int r = 0; r <= 14 && (green == null || blue == null); r++) {
            for (int i = -r; i <= r; i++) {
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    int[] m = com.omori.omorimod.deepwell.DeepWellSites.melon(i, j);
                    if (m == null) continue;
                    if (m[2] == 0 && green == null) green = m;
                    if (m[2] == 1 && blue == null) blue = m;
                }
            }
        }
        int[][] melons = {green, blue};
        for (int k = 0; k < 2; k++) {
            int[] m = melons[k];
            String what = k == 0 ? "green (food)" : "blue (a CHARM)";
            if (m == null) {
                step(1, () -> check("a " + what + " WATERMELON somewhere near", false));
                continue;
            }
            BlockPos melonPos = new BlockPos(m[0], com.omori.omorimod.deepwell.DeepWellTerrain.top(m[0], m[1]) + 1, m[1]);
            boolean charm = k == 1;
            commands(60, deepTp(Vec3.atBottomCenterOf(melonPos).add(0, 0, 3), 180, 30));
            serverUntil(200, "a " + what + " WATERMELON on the sand there (OMORI's third stage's)", player -> {
                var state = player.serverLevel().getBlockState(melonPos);
                return state.getBlock() instanceof com.omori.omorimod.melon.WatermelonBlock melon
                        && melon.stage() == com.omori.omorimod.melon.WatermelonLoot.Stage.THREE
                        && (state.getBlock() == com.omori.omorimod.melon.WatermelonBlocks.CHARM_WATERMELONS.get(2).get()) == charm;
            });
            step(1, () -> mc.options.hideGui = true);
            step(5, () -> screenshot("omoritest_dw2_melon_" + (charm ? "blue" : "green") + ".png"));
            step(1, () -> mc.options.hideGui = false);
            com.omori.omorimod.charm.CharmData[] before = {null};
            serverCheck(1, "...smashed", player -> {
                before[0] = com.omori.omorimod.charm.CharmUtil.get(player);
                var melon = (com.omori.omorimod.melon.WatermelonBlock) player.serverLevel().getBlockState(melonPos).getBlock();
                melon.smash(player.serverLevel(), melonPos, player);
                player.serverLevel().removeBlock(melonPos, false);
                return true;
            });
            serverCheck(5, charm ? "...a CHARM in it" : "...food in it", player -> charm
                    ? com.omori.omorimod.charm.CharmUtil.get(player).owned().size() > before[0].owned().size()
                    || player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(melonPos).inflate(3)).size() > 0
                    : player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(melonPos).inflate(3)).size() > 0);
        }

        section("deep_well_loot");
        commands(1, "class @s omori", "gamemode survival", "difficulty easy", "effect give @s minecraft:resistance 900 4 true", "kill @e[type=item,distance=..40]",
                "kill @e[type=experience_orb,distance=..40]");
        daddySeenDown();
        Vec3 lootAt = reef != null ? reef.add(0, 0, 12) : new Vec3(200, 50, 200);
        commands(60, deepTp(lootAt, 180, 0));
        int[] expBefore = {0};
        serverCheck(1, "a FISH BUNNY beaten by OMORI down there", player -> {
            com.omori.omorimod.glitch.GlitchConfig.DEEP_WELL_SPAWN.set(false);
            expBefore[0] = com.omori.omorimod.exp.OmoriExp.getTotal(player);
            var fish = com.omori.omorimod.deepwell.DeepWellSpawner.spawn(player.serverLevel(), com.omori.omorimod.glitch.GlitchKind.FISH_BUNNY,
                    player.getX(), player.getZ() - 3, player.getY() + 1.5, player.getRandom());
            if (fish == null) return false;
            fish.setHealth(1);
            fish.hurt(player.damageSources().playerAttack(player), 50);
            return !fish.isAlive();
        });
        serverCheck(10, "...a pufferfish (its Minecraft half's loot) and experience orbs; no OMORI EXP for it", player -> {
            var box = player.getBoundingBox().inflate(12);
            boolean puffer = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box,
                    i -> i.getItem().is(net.minecraft.world.item.Items.PUFFERFISH)).size() > 0 || player.getInventory().countItem(net.minecraft.world.item.Items.PUFFERFISH) > 0;
            int orbs = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).size();
            int got = com.omori.omorimod.exp.OmoriExp.getTotal(player) - expBefore[0];
            LOGGER.info("[OMORITEST] ...pufferfish {}, orbs {}, OMORI EXP +{}", puffer, orbs, got);
            // (Orbs picked up meanwhile go to OMORI's EXP as ever, a few points: never the FISH BUNNY's 450+.)
            return puffer && (orbs > 0 || got > 0) && got < 100;
        });
        commands(1, "kill @e[type=item,distance=..40]", "difficulty peaceful");

        section("deep_well_abyss");
        commands(1, "class @s omori", "gamemode creative", "difficulty easy");
        daddySeenDown();
        java.util.concurrent.atomic.AtomicReference<Vec3> abyssAt = new java.util.concurrent.atomic.AtomicReference<>();
        commands(40, deepTp(lootAt, 180, 10));
        serverCheck(1, "now and then one of THE ABYSS's SOMETHINGS instead (LILI or MERCI): of higher levels, tougher, giving nothing", player -> {
            var level = player.serverLevel();
            level.getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(120)).forEach(e -> e.discard());
            var s = com.omori.omorimod.deepwell.DeepWellSpawner.abyssNear(level, player, level.getRandom());
            if (s == null) return false;
            LOGGER.info("[OMORITEST] ...{} level {} heart x{} gives nothing {}", s.kind(), s.omoriLevel(), s.heartTimes(), s.givesNothing());
            boolean ok = (s.kind() == com.omori.omorimod.something.SomethingKind.LILLI || s.kind() == com.omori.omorimod.something.SomethingKind.MERCI)
                    && s.omoriLevel() >= com.omori.omorimod.deepwell.DeepWellSpawner.ABYSS_FEWEST && s.omoriLevel() > com.omori.omorimod.glitch.GlitchKind.SNALEY.fewestLevel
                    && s.heartTimes() == com.omori.omorimod.deepwell.DeepWellSpawner.ABYSS_HEART_TIMES && s.givesNothing();
            s.moveTo(player.getX(), com.omori.omorimod.deepwell.DeepWellTerrain.top(player.getBlockX(), player.getBlockZ() - 6) + 1, player.getZ() - 6, 0, 0);
            s.setNoAi(true);
            abyssAt.set(s.position());
            return ok;
        });
        serverCheck(1, "...one at a time round here", player -> com.omori.omorimod.deepwell.DeepWellSpawner.abyssNear(player.serverLevel(), player, player.getRandom()) == null);
        step(1, () -> {
            mc.options.hideGui = true;
            if (abyssAt.get() != null) cameraAt(overFloor(abyssAt.get().add(1.5, 1.6, 3.4)), abyssAt.get().add(0, 1.2, 0));
        });
        step(20, () -> screenshot("omoritest_dw2_abyss.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, "kill @e[type=omori:something_lilli]", "kill @e[type=omori:something_merci]", "difficulty peaceful");

        section("deep_well_daddy");
        step(1, () -> WhiteSpaceSceneScreen.speed = 1);
        commands(1, "class @s omori", "gamemode survival", "difficulty easy", "effect give @s minecraft:resistance 900 4 true", "effect clear @s minecraft:blindness");
        parkMari();
        Vec3 daddyAt = reef != null ? reef.add(0, 0, 16) : new Vec3(200, 50, 200);
        commands(60, deepTp(daddyAt.add(0, 1, 0), 180, 5));
        int[] shark = {-1};
        serverCheck(1, "(he hasn't come to it down here; a SHARK FIN after it)", player -> {
            com.omori.omorimod.deepwell.DeepWellDaddy.seenForTests(player, false);
            com.omori.omorimod.deepwell.DeepWellDaddy.downForTests(player, 0);
            var fin = com.omori.omorimod.deepwell.DeepWellSpawner.spawn(player.serverLevel(), com.omori.omorimod.glitch.GlitchKind.SHARK_FIN,
                    player.getX() + 6, player.getZ() + 3, player.getY() + 2, player.getRandom());
            if (fin == null) return false;
            fin.setTarget(player);
            shark[0] = fin.getId();
            return true;
        });
        serverCheck(40, "not before half a minute down there", player -> !com.omori.omorimod.deepwell.DeepWellDaddy.visitingForTests(player));
        serverCheck(1, "(half a minute down there)", player -> {
            com.omori.omorimod.deepwell.DeepWellDaddy.downForTests(player, com.omori.omorimod.deepwell.DeepWellDaddy.AFTER);
            return true;
        });
        serverUntil(80, "then, on the floor: DADDY LONGLEGS glitching into being as at the playground, its eyes turned to him", player ->
                com.omori.omorimod.deepwell.DeepWellDaddy.visitingForTests(player)
                        && String.valueOf(com.omori.omorimod.headspace.ForestStory.playingForTests(player)).startsWith(com.omori.omorimod.deepwell.DeepWellDaddy.BEAT));
        serverCheck(1, "(where he is: server)", player -> {
            for (var d : player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.DaddyLongLegsEntity.class, player.getBoundingBox().inflate(32))) {
                LOGGER.info("[OMORITEST] ...server DADDY {} at {} doing {} (player {} yaw {})", d.getId(), d.position(),
                        d.doing(player.level().getGameTime()), player.position(), player.getYRot());
            }
            return true;
        });
        until(20, "...him there on this client too, its eyes on him", () -> {
            var list = mc.level.getEntitiesOfClass(com.omori.omorimod.headspace.DaddyLongLegsEntity.class, mc.player.getBoundingBox().inflate(32));
            Vec3 focus = com.omori.omorimod.client.ForestStoryClient.focused();
            LOGGER.info("[OMORITEST] ...client: {} DADDY {}; focus {}; yaw {}", list.size(),
                    list.stream().map(d -> d.getId() + "@" + d.position() + " " + d.doing(mc.level.getGameTime())).toList(), focus, mc.player.getYRot());
            return list.size() == 1 && list.get(0).visiting() && focus != null && focus.distanceTo(list.get(0).position()) < 5;
        });
        step(4, () -> screenshot("omoritest_dw2_daddy_comes.png"));
        step(30, () -> screenshot("omoritest_dw2_daddy_coming.png"));
        step(36, () -> screenshot("omoritest_dw2_daddy_there.png"));
        serverCheck(1, "...nothing after it meanwhile (the SHARK FIN that was isn't)", player -> {
            var fin = player.serverLevel().getEntity(shark[0]);
            return fin instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() != player;
        });
        serverCheck(1, "...nothing hurts it meanwhile", player -> {
            var fin = player.serverLevel().getEntity(shark[0]);
            float before = player.getHealth();
            boolean hurt = player.hurt(player.damageSources().mobAttack((net.minecraft.world.entity.LivingEntity) fin), 6);
            return !hurt && player.getHealth() >= before;
        });
        for (int i = 0; i < com.omori.omorimod.deepwell.DeepWellDaddy.LINES; i++) {
            String key = "headspace.omori.daddy.deep_well." + i;
            until(300, "...his line " + i, () -> sceneLineIs(key));
            if (i == 0 || i == 2 || i == 6) {
                int n = i;
                step(25, () -> screenshot("omoritest_dw2_daddy_line_" + n + ".png"));
            }
            advance(key);
        }
        step(20, () -> screenshot("omoritest_dw2_daddy_going.png"));
        until(300, "...his scene over", () -> scene() == null);
        serverUntil(120, "...gone (glitching away as at the playground)", player -> player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.DaddyLongLegsEntity.class,
                player.getBoundingBox().inflate(32)).isEmpty() && !com.omori.omorimod.deepwell.DeepWellDaddy.visitingForTests(player));
        step(1, () -> screenshot("omoritest_dw2_daddy_gone.png"));
        serverCheck(1, "...only once", player -> com.omori.omorimod.deepwell.DeepWellDaddy.seen(player));
        commands(1, "kill @e[type=omori:glitch_shark_fin]", "difficulty peaceful", "effect clear @s");
    }
}
