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
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): a SAD
 * OMORI's follow-ups (DEFENSIVE RECOVERY, STABBING STANCE), JUICE LEAK and its drops on the ground. (Its third, MEMENTO MORI:
 * MementoTests.)
 */
final class SadTests {

    private SadTests() {
    }

    // ---------------------------------------------------------------- a SAD OMORI's follow-ups

    /**
     * What a plain knife hit (no skill's) of a player's was dealt as to a husk or a test player: {as it came, as it was once
     * all its rules had their say, before armor}.
     */
    static final List<float[]> SAD_STABS = java.util.Collections.synchronizedList(new ArrayList<>());

    static final java.util.Map<net.minecraft.world.entity.LivingEntity, Float> SAD_PRE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** How many blows a test player's shield has stopped. */
    static int sadBlocked;

    static boolean sadListens;

    static void sadListen() {
        if (sadListens) {
            return;
        }
        sadListens = true;
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false, net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
            if ((event.getEntity() instanceof Husk || event.getEntity() instanceof ServerPlayer other && other.isFakePlayer())
                    && event.getSource().getDirectEntity() instanceof ServerPlayer && !event.getSource().is(com.omori.omorimod.skill.OmoriDamageTypes.IS_SKILL)) {
                SAD_PRE.put(event.getEntity(), event.getAmount());
            }
        });
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
            Float pre = SAD_PRE.remove(event.getEntity());
            if (pre != null) {
                SAD_STABS.add(new float[]{pre, event.getAmount()});
            }
        });
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent.class, event -> {
            if (event.getBlocked() && event.getEntity() instanceof ServerPlayer other && other.isFakePlayer()) {
                sadBlocked++;
            }
        });
    }

    /** How bright the pictures of the SAD section's drops were at noon, then at midnight: from above and from their side each. */
    static final float[] glow = new float[4];

    /**
     * How bright what is in the middle of the screen is, as it was last drawn (0 to 255: a square about its middle, not its
     * very middle), and how bright its four corners are.
     */
    static float[] centreLight(Minecraft mc) {
        try (com.mojang.blaze3d.platform.NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = image.getWidth(), h = image.getHeight(), box = Math.max(4, h / 60);
            float middle = 0, corners = 0;
            int[][] about = {{-2, -2}, {1, -2}, {-2, 1}, {1, 1}};
            for (int[] one : about) {
                middle += lightOf(image, w / 2 + one[0] * box, h / 2 + one[1] * box, box) / about.length;
            }
            int[][] far = {{w / 10, h / 10}, {w * 9 / 10 - box, h / 10}, {w / 10, h * 9 / 10 - box}, {w * 9 / 10 - box, h * 9 / 10 - box}};
            for (int[] one : far) {
                corners += lightOf(image, one[0], one[1], box) / far.length;
            }
            return new float[]{middle, corners};
        }
    }

    /** The colour in the very middle of the screen as it is drawn now (a small square of it: its red, green and blue, of 255). */
    static float[] middleColour(Minecraft mc) {
        try (com.mojang.blaze3d.platform.NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = image.getWidth(), h = image.getHeight(), box = Math.max(3, h / 120);
            float r = 0, g = 0, b = 0;
            for (int y = h / 2 - box; y < h / 2 + box; y++) {
                for (int x = w / 2 - box; x < w / 2 + box; x++) {
                    int abgr = image.getPixelRGBA(x, y);
                    r += abgr & 255;
                    g += abgr >> 8 & 255;
                    b += abgr >> 16 & 255;
                }
            }
            int n = 4 * box * box;
            return new float[]{r / n, g / n, b / n};
        }
    }

    /** The middle of the screen as it is drawn now: a square of twice {@code half} pixels each way about its very middle, each pixel as the game has it. */
    static int[] middlePixels(Minecraft mc, int half) {
        try (com.mojang.blaze3d.platform.NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = image.getWidth(), h = image.getHeight(), side = 2 * half;
            int[] out = new int[side * side];
            for (int y = 0; y < side; y++) {
                for (int x = 0; x < side; x++) {
                    out[y * side + x] = image.getPixelRGBA(w / 2 - half + x, h / 2 - half + y);
                }
            }
            return out;
        }
    }

    /** How many of those pixels are not the same in the two (their red, their green or their blue more than {@code by} apart, of 255): of all of them, 0 to 1. */
    static float changed(int[] a, int[] b, int by) {
        int count = 0;
        for (int i = 0; i < a.length; i++) {
            int p = a[i], q = b[i];
            if (Math.abs((p & 255) - (q & 255)) > by || Math.abs((p >> 8 & 255) - (q >> 8 & 255)) > by || Math.abs((p >> 16 & 255) - (q >> 16 & 255)) > by) {
                count++;
            }
        }
        return (float) count / a.length;
    }

    /**
     * How many of the screen's pixels, as it is drawn now, within that box of the GUI's own pixels ({@code x0}, {@code y0} to
     * {@code x1}, {@code y1}) are that colour (each of its red, green and blue within {@code near} of it).
     */
    static int pixelsOf(Minecraft mc, int x0, int y0, int x1, int y1, int rgb, int near) {
        try (com.mojang.blaze3d.platform.NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            double scale = mc.getWindow().getGuiScale();
            int count = 0;
            for (int y = Math.max(0, (int) (y0 * scale)); y < Math.min(image.getHeight(), (int) (y1 * scale)); y++) {
                for (int x = Math.max(0, (int) (x0 * scale)); x < Math.min(image.getWidth(), (int) (x1 * scale)); x++) {
                    int abgr = image.getPixelRGBA(x, y), r = abgr & 255, g = abgr >> 8 & 255, b = abgr >> 16 & 255;
                    if (Math.abs(r - (rgb >> 16 & 255)) <= near && Math.abs(g - (rgb >> 8 & 255)) <= near && Math.abs(b - (rgb & 255)) <= near) {
                        count++;
                    }
                }
            }
            return count;
        }
    }

    static float lightOf(com.mojang.blaze3d.platform.NativeImage image, int x0, int y0, int box) {
        float sum = 0;
        for (int y = y0; y < y0 + box; y++) {
            for (int x = x0; x < x0 + box; x++) {
                int abgr = image.getPixelRGBA(x, y);
                sum += 0.299F * (abgr & 255) + 0.587F * (abgr >> 8 & 255) + 0.114F * (abgr >> 16 & 255);
            }
        }
        return sum / (box * box);
    }

    /**
     * Where STABBING STANCE's own marks are on the screen as it is drawn now (the window's pixels): what is in its charge's
     * colour when full (its charge, and its corners then) within a dozen of the GUI's pixels of the screen's middle: {the
     * middle of all of it from left to right, the middle of its corners alone from top to bottom, how many pixels of it}.
     */
    static double[] sadCrossBox(Minecraft mc) {
        try (com.mojang.blaze3d.platform.NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = image.getWidth(), h = image.getHeight();
            double scale = mc.getWindow().getGuiScale();
            int reach = (int) Math.ceil(13 * scale), barFrom = (int) Math.floor((mc.getWindow().getGuiScaledHeight() - 15) / 2 * scale + 15 * scale);
            int x0 = Integer.MAX_VALUE, x1 = -1, y0 = Integer.MAX_VALUE, y1 = -1, count = 0;
            for (int y = h / 2 - reach; y <= h / 2 + reach; y++) {
                for (int x = w / 2 - reach; x <= w / 2 + reach; x++) {
                    int abgr = image.getPixelRGBA(x, y), r = abgr & 255, g = abgr >> 8 & 255, b = abgr >> 16 & 255;
                    if (r > 6 || Math.abs(g - 229) > 6 || Math.abs(b - 213) > 6) {
                        continue;
                    }
                    count++;
                    x0 = Math.min(x0, x);
                    x1 = Math.max(x1, x);
                    if (y < barFrom) {
                        y0 = Math.min(y0, y);
                        y1 = Math.max(y1, y);
                    }
                }
            }
            return new double[]{(x0 + x1 + 1) / 2.0, (y0 + y1 + 1) / 2.0, count};
        }
    }

    /** The drops of JUICE on the ground within that far of that one. */
    static List<com.omori.omorimod.juice.JuiceDropEntity> sadDrops(net.minecraft.world.entity.Entity about, double within) {
        return about.level().getEntitiesOfClass(com.omori.omorimod.juice.JuiceDropEntity.class, about.getBoundingBox().inflate(within));
    }

    /**
     * A SAD OMORI's follow-ups (followup/SadFollowUps; the user's: "ahora las 3 skills de emocion sad depressed y miserable":
     * DEFENSIVE RECOVERY, STABBING STANCE; its third, MEMENTO MORI: MementoTests), each as its player would use it: chosen on its wheel,
     * its keys held and clicked, on a flat place with husks and test players; what the server deals and to whom, and what
     * its client makes of it (what is seen, through its own eyes too).
     * <p>
     * Its parts, each of which runs by itself too: sad.wheel, sad.recovery (its keys, its hand on its chest), sad.parry (a
     * blow turned aside, something shot knocked away), sad.leak (JUICE LEAK, its drops on the ground, who takes them up),
     * sad.stance (its stabs, a shield put down, its clicks), sad.eyes (each moment of them, held still to be looked at).
     */
    static void sectionsSad(Minecraft mc) {
        var defensiveRecovery = com.omori.omorimod.followup.FollowUp.DEFENSIVE_RECOVERY;
        var stabbingStance = com.omori.omorimod.followup.FollowUp.STABBING_STANCE;
        var finalStrike = com.omori.omorimod.followup.FollowUp.FINAL_STRIKE;
        var mementoMori = com.omori.omorimod.followup.FollowUp.MEMENTO_MORI;
        String still = "PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"fu\"],Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000},"
                + "{id:\"minecraft:generic.movement_speed\",base:0},{id:\"minecraft:generic.armor\",base:0}]";
        String arena = "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0";
        String clear = "kill @e[type=husk,distance=..160]";
        String noDrops = "kill @e[type=omori:juice_drop]";
        net.minecraft.world.entity.LivingEntity[] done = new net.minecraft.world.entity.LivingEntity[6];
        net.minecraft.world.entity.projectile.Projectile[] shot = {null};
        float[] heart = new float[12];
        int[] count = new int[12];
        long[] when = new long[4];
        Vec3[] was = {null, null};
        int[] seen = new int[8];
        final int noMode = com.omori.omorimod.followup.SadFollowUps.NO_MODE, heals = com.omori.omorimod.followup.SadFollowUps.HEALS,
                parries = com.omori.omorimod.followup.SadFollowUps.PARRIES;
        Runnable own = () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
        };
        Runnable keysUp = () -> {
            mc.options.keyAttack.setDown(false);
            mc.options.keyUse.setDown(false);
            mc.options.keyUp.setDown(false);
        };
        // (Whatever of them was going on is over, and DEFENSIVE RECOVERY or STABBING STANCE begins again: all its time ahead.)
        java.util.function.BiFunction<ServerPlayer, com.omori.omorimod.followup.FollowUp, Boolean> restart = (player, what) -> {
            com.omori.omorimod.followup.SadFollowUps.expireForTests(player);
            return com.omori.omorimod.followup.SadFollowUps.beginForTests(player, what);
        };

        section("sad.setup");
        step(1, () -> {
            SceneScreen.speed = 1;
            alongside = null;
            keysUp.run();
        });
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "effect clear @s", "emotion @s sad", "charm @s equip none", "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife",
                "followup stage unlocked", "testplayer remove", arena, clear, noDrops, "kill @e[type=warden,distance=..160]", "gamerule naturalRegeneration false",
                "execute in minecraft:overworld run fill 985 -61 990 1016 -61 1020 grass_block", "execute in minecraft:overworld run fill 985 -60 990 1016 -52 1020 air",
                "followup energy 10");
        step(20, () -> {
            own.run();
            mc.gui.getChat().clearMessages(false);
            noChat = true;
            com.omori.omorimod.client.KeysOff.offForTests = false;
            com.omori.omorimod.client.SadClient.wantForTests(-1);
            com.omori.omorimod.client.SadClient.ownAtForTests(Float.NaN);
        });
        serverCheck(2, "(a SAD OMORI with its follow-ups, in a fight: 10 ENERGY, its bar up)", player -> {
            happyListen();
            angryListen();
            sadListen();
            player.setHealth(player.getMaxHealth());
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            return EmotionUtil.get(player) == Emotion.SAD && com.omori.omorimod.followup.FollowUps.unlocked(player) && OmoriBattle.energy(player) == 10
                    && com.omori.omorimod.followup.FollowUps.barShown(player);
        });

        // Its wheel: its three bubbles are other follow-ups while it is SAD, DEPRESSED or MISERABLE, in that emotion's own
        // colours (its third, MEMENTO MORI: MementoTests).
        section("sad.wheel");
        commands(1, "emotion @s sad", "followup energy 10", arena);
        step(8, () -> mc.setScreen(new SkillWheelScreen()));
        step(5, () -> {
            var has = com.omori.omorimod.followup.FollowUp.of(EmotionUtil.get(mc.player));
            check("SAD: its wheel's follow-ups are DEFENSIVE RECOVERY and STABBING STANCE, in ATTACK AGAIN's and TRIP's places, for 3 and 6 ENERGY; its third is MEMENTO MORI, in FINAL STRIKE's, for 10",
                    EmotionUtil.get(mc.player) == Emotion.SAD && has.length == 3 && has[0] == defensiveRecovery && has[1] == stabbingStance && has[2] == mementoMori
                            && defensiveRecovery.slot() == 0 && stabbingStance.slot() == 1 && defensiveRecovery.energy(mc.player) == 3
                            && stabbingStance.energy(mc.player) == 6 && mementoMori.energy(mc.player) == 10 && SkillWheelScreen.unusable(defensiveRecovery) == null
                            && SkillWheelScreen.unusable(stabbingStance) == null && !finalStrike.fits(Emotion.SAD) && !finalStrike.ownTo(Emotion.SAD)
                            && defensiveRecovery.ownTo(Emotion.MISERABLE));
        });
        step(3, () -> screenshot("omoritest_sad_wheel_sad.png"));
        for (var one : new com.omori.omorimod.followup.FollowUp[]{defensiveRecovery, stabbingStance}) {
            step(2, () -> {
                int[] at = SkillWheelScreen.bubbleOffsetForTests(one);
                ((SkillWheelScreen) mc.screen).pointForTests(at[0], at[1]);
            });
            step(3, () -> {
                SkillWheelScreen wheel = (SkillWheelScreen) mc.screen;
                int[] box = wheel.describedForTests();
                LOGGER.info("[OMORITEST] wheel: what {} does, in a box at {} (screen {} x {})", one.id(), box == null ? "none" : java.util.Arrays.toString(box),
                        mc.screen.width, mc.screen.height);
                check(one.id().toUpperCase(java.util.Locale.ROOT) + "'s bubble pointed at: what it does in its box along the bottom, within the screen, on two lines at most",
                        wheel.hoveredForTests() == SkillWheelScreen.FOLLOW_UPS + one.slot() && box != null && box[0] >= 60 && box[0] + box[2] <= mc.screen.width - 60
                                && box[1] + box[3] <= mc.screen.height && box[4] >= 1 && box[4] <= 2 && box[5] <= box[2] - 12);
                screenshot("omoritest_sad_wheel_" + one.id() + ".png");
            });
        }
        step(1, () -> {
            for (String language : new String[]{"en_us", "es_es"}) {
                try (var in = mc.getResourceManager().open(ResourceLocation.fromNamespaceAndPath("omori", "lang/" + language + ".json"));
                     var reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
                    var texts = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    for (var one : new com.omori.omorimod.followup.FollowUp[]{defensiveRecovery, stabbingStance}) {
                        String tells = texts.get("followup.omori." + one.id() + ".description").getAsString();
                        var lines = mc.font.split(Component.literal(tells).withStyle(style -> style.withFont(com.omori.omorimod.client.OmoriFont.MENU_ID)), 288);
                        LOGGER.info("[OMORITEST] {}'s bubble tells ({}): {} lines, the widest {}: {}", one.id(), language, lines.size(),
                                lines.stream().mapToInt(mc.font::width).max().orElse(0), tells);
                        check("what " + one.id().toUpperCase(java.util.Locale.ROOT) + "'s bubble tells it does (" + language + ") fits two lines of its box",
                                lines.size() <= 2 && texts.has("followup.omori." + one.id()));
                    }
                    check("JUICE LEAK, its drop and its two keys have their words (" + language + ")", texts.has("effect.omori.juice_leak")
                            && texts.has("entity.omori.juice_drop") && texts.has("gui.omori.sad.heal") && texts.has("gui.omori.sad.parry"));
                } catch (java.io.IOException e) {
                    check("(reading " + language + ")", false);
                }
            }
            for (Emotion feels : new Emotion[]{Emotion.SAD, Emotion.DEPRESSED, Emotion.MISERABLE}) {
                for (var one : new com.omori.omorimod.followup.FollowUp[]{defensiveRecovery, stabbingStance}) {
                    ResourceLocation picture = ResourceLocation.fromNamespaceAndPath("omori", "textures/gui/followup/" + one.id() + "_" + feels.id() + ".png");
                    check(one.id() + "'s bubble in " + feels.id().toUpperCase(java.util.Locale.ROOT) + "'s colours is there", mc.getResourceManager().getResource(picture).isPresent());
                }
            }
        });
        for (String emotion : new String[]{"depressed", "miserable", "neutral", "angry"}) {
            commands(1, "emotion @s " + emotion);
            step(8, () -> {
                Emotion feels = EmotionUtil.get(mc.player);
                var has = com.omori.omorimod.followup.FollowUp.of(feels);
                boolean sad = feels.family() == Emotion.SAD;
                check(emotion.toUpperCase(java.util.Locale.ROOT) + ": " + (sad ? "the same, in its own colours" : "not these: its own"),
                        feels.id().equals(emotion) && (has[0] == defensiveRecovery && has[1] == stabbingStance) == sad
                                && has[2] == (feels.family() == Emotion.ANGRY ? com.omori.omorimod.followup.FollowUp.TERMINATE : sad ? mementoMori : finalStrike));
                screenshot("omoritest_sad_wheel_" + emotion + ".png");
            });
        }
        step(1, () -> mc.setScreen(null));
        commands(1, "emotion @s neutral", "followup energy 10");
        serverCheck(6, "NEUTRAL: neither can be chosen (not its own now)", player -> {
            com.omori.omorimod.followup.FollowUps.choose(player, defensiveRecovery);
            com.omori.omorimod.followup.FollowUps.choose(player, stabbingStance);
            return com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null && OmoriBattle.energy(player) == 10;
        });
        commands(1, "emotion @s sad");

        // DEFENSIVE RECOVERY (the user's: "al activarse omori pierde la capacidad de atacar con golpes basicors por 10 segundos en
        // su lugar le sale la opcion de presionar click izquierdo para hacer una animacion en la que se pone la mano izquierda en
        // el pecho y parece mas relajado y se queda inmovil y empieza a recuperar un 10% de vida maxima cada segundo que este en
        // la animacion gastanto un 10% de juice maximo si no tiene suficiente juice no lo podra hacer ... habra un windup/endlag
        // de 0.25 segundos para activar/ desactivar un modo").
        section("sad.recovery");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null
                && com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s sad", clear, noDrops, "testplayer remove", arena, "effect clear @s", "followup energy 10",
                "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(10, () -> {
            own.run();
            keysUp.run();
        });
        step(2, () -> mc.setScreen(new SkillWheelScreen()));
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + defensiveRecovery.slot()));
        serverUntil(20, "DEFENSIVE RECOVERY chosen on its wheel: it begins (3 ENERGY taken)", player -> {
            when[0] = player.server.getTickCount();
            return com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == defensiveRecovery && OmoriBattle.energy(player) == 7;
        });
        until(20, "...and this client knows: in neither of its two ways yet, its wheel closed", () -> {
            int[] state = com.omori.omorimod.client.SadClient.stateForTests(mc.player);
            return state != null && state[0] == 0 && state[1] == noMode && mc.screen == null;
        });
        step(2, () -> count[0] = com.omori.omorimod.client.SadClient.drawnForTests()[0]);
        step(4, () -> {
            check("its two keys and what each is are shown under its crosshair", com.omori.omorimod.client.SadClient.drawnForTests()[0] > count[0]);
            screenshot("omoritest_sad_recovery_hints.png");
        });
        serverCheck(2, "its knife hits nothing meanwhile: a husk hit takes nothing", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.6);
            float had = done[0].getHealth();
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            return done[0].getHealth() == had;
        });
        // Its attack key held: its left hand to its chest.
        serverCheck(1, "(hurt: three tenths of its HEART left; all its JUICE)", player -> {
            player.setHealth(player.getMaxHealth() * 0.3F);
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            heart[0] = player.getHealth();
            heart[1] = player.getMaxHealth();
            count[1] = JuiceUtil.get(player).current();
            count[2] = com.omori.omorimod.followup.SadFollowUps.healCost(player);
            LOGGER.info("[OMORITEST] DEFENSIVE RECOVERY: HEART {} of {}, JUICE {} of {}; a second of it gives {} back for {}", heart[0], heart[1], count[1],
                    JuiceUtil.get(player).max(), heart[1] * 0.1F, count[2]);
            return count[2] == Math.max(1, Math.round(JuiceUtil.get(player).max() * 0.1F));
        });
        step(1, () -> {
            mc.options.keyAttack.setDown(true);
            count[3] = com.omori.omorimod.client.HealPulse.beatsForTests();
            count[9] = com.omori.omorimod.client.SadClient.ownLoweredForTests();
        });
        serverUntil(10, "its attack key held: its hand goes to its chest (its own client tells so)", player -> {
            int[] mode = com.omori.omorimod.followup.SadFollowUps.modeForTests(player);
            return mode != null && mode[0] == heals;
        });
        serverCheck(1, "...three ticks to be in it: not yet, nothing got back", player -> {
            int[] mode = com.omori.omorimod.followup.SadFollowUps.modeForTests(player);
            return mode != null && mode[1] == 0 && player.getHealth() == heart[0];
        });
        step(1, () -> {
            mc.options.keyUp.setDown(true);
            was[0] = mc.player.position();
        });
        step(6, () -> screenshot("omoritest_sad_heal_own_1.png"));
        serverUntil(40, "a second with its hand on its chest: a tenth of all its HEART back, for a tenth of all its JUICE", player ->
                Math.abs(player.getHealth() - (heart[0] + heart[1] * 0.1F)) < 0.01F && JuiceUtil.get(player).current() == count[1] - count[2]);
        step(2, () -> {
            int[] state = com.omori.omorimod.client.SadClient.stateForTests(mc.player);
            check("...it stands where it is, its keys moving it nowhere; seen so (its hand on its chest, all of it showing)",
                    mc.player.position().distanceTo(was[0]) < 0.05 && state != null && state[1] == heals && state[2] == 100);
            check("...and its screen breathes green as its HEART comes back", com.omori.omorimod.client.HealPulse.beatsForTests() > count[3]);
            LOGGER.info("[OMORITEST] DEFENSIVE RECOVERY: its knife arm drawn going down out of its own view {} times as its hand came to its chest",
                    com.omori.omorimod.client.SadClient.ownLoweredForTests() - count[9]);
            check("...its knife arm was seen let down out of its own view as its other hand came up (not gone all at once)",
                    com.omori.omorimod.client.SadClient.ownLoweredForTests() > count[9]);
            count[9] = com.omori.omorimod.client.SadClient.ownLoweredForTests();
            screenshot("omoritest_sad_heal_own_2.png");
        });
        step(3, () -> check("...and is drawn no more while its hand stays there: out of its view", com.omori.omorimod.client.SadClient.ownLoweredForTests() == count[9]));
        step(1, () -> {
            cameraAt(new Vec3(1002.6, -58.7, 1002.9), new Vec3(1000.5, -59.0, 1000.5));
            mc.options.hideGui = true;
        });
        step(3, () -> screenshot("omoritest_sad_heal_front.png"));
        step(1, () -> cameraAt(new Vec3(1003.8, -58.8, 1000.5), new Vec3(1000.5, -59.0, 1000.5)));
        step(3, () -> screenshot("omoritest_sad_heal_side.png"));
        step(1, own);
        serverUntil(30, "another second: another tenth", player -> Math.abs(player.getHealth() - (heart[0] + heart[1] * 0.2F)) < 0.01F
                && JuiceUtil.get(player).current() == count[1] - 2 * count[2]);
        step(1, () -> mc.options.keyAttack.setDown(false));
        serverUntil(10, "its key let go: out of it", player -> {
            int[] mode = com.omori.omorimod.followup.SadFollowUps.modeForTests(player);
            return mode != null && mode[0] == noMode;
        });
        step(14, () -> check("...and it walks again", mc.player.position().distanceTo(was[0]) > 0.3));
        step(1, () -> mc.options.keyUp.setDown(false));
        commands(1, arena);
        // With all its HEART: nothing to get back, no JUICE taken. Without JUICE enough: it can't.
        serverCheck(5, "(all its HEART)", player -> {
            player.setHealth(player.getMaxHealth());
            count[1] = JuiceUtil.get(player).current();
            return true;
        });
        step(1, () -> mc.options.keyAttack.setDown(true));
        serverCheck(28, "with all its HEART there is nothing to get back: its hand on its chest takes no JUICE", player -> {
            int[] mode = com.omori.omorimod.followup.SadFollowUps.modeForTests(player);
            return mode != null && mode[0] == heals && mode[1] == 1 && JuiceUtil.get(player).current() == count[1];
        });
        step(1, () -> mc.options.keyAttack.setDown(false));
        serverCheck(8, "(hurt again, and no JUICE left)", player -> {
            player.setHealth(player.getMaxHealth() * 0.5F);
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).withCurrent(0), false);
            heart[2] = player.getHealth();
            return true;
        });
        step(1, () -> mc.options.keyAttack.setDown(true));
        serverCheck(14, "without JUICE enough it can't: its hand does not go to its chest, nothing got back", player -> {
            int[] mode = com.omori.omorimod.followup.SadFollowUps.modeForTests(player);
            return mode != null && mode[0] == noMode && player.getHealth() == heart[2];
        });
        step(1, () -> mc.options.keyAttack.setDown(false));
        // Its ten seconds.
        serverUntil(240, "ten seconds after it began: over", player -> {
            when[1] = player.server.getTickCount();
            return com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null;
        });
        serverCheck(1, "...ten seconds it was (200 ticks, a tick or two either way); and its knife hits again", player -> {
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            player.setHealth(player.getMaxHealth());
            float had = done[0].getHealth();
            boolean landed = false;
            for (int i = 0; i < 6 && !landed; i++) {
                done[0].invulnerableTime = 0;
                fullSwing(player);
                player.attack(done[0]);
                landed = done[0].getHealth() < had;
            }
            LOGGER.info("[OMORITEST] DEFENSIVE RECOVERY lasted {} ticks", when[1] - when[0]);
            return landed && when[1] - when[0] >= 198 && when[1] - when[0] <= 204;
        });
        step(2, () -> check("...and this client knows it is over: its keys are its own again", com.omori.omorimod.client.SadClient.stateForTests(mc.player) == null));
        // From one of its two ways of standing into the other (the user's: "reduce a la mitad el windup para cambiar entre parry
        // y recovery"): out of the one and into the other in five ticks, where it took ten. Seen from before it, tick by tick.
        serverCheck(4, "(DEFENSIVE RECOVERY begun again, all its time ahead; hurt, all its JUICE)", player -> {
            player.setHealth(player.getMaxHealth() * 0.6F);
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            return restart.apply(player, defensiveRecovery);
        });
        step(3, () -> {
            own.run();
            keysUp.run();
        });
        serverCheck(4, "(its hand to its chest, as the server is told)", player -> {
            com.omori.omorimod.followup.SadFollowUps.wantForTests(player, heals);
            return true;
        });
        serverUntil(14, "(in it)", player -> {
            int[] mode = com.omori.omorimod.followup.SadFollowUps.modeForTests(player);
            return mode != null && mode[0] == heals && mode[1] == 1;
        });
        serverCheck(1, "(its knife arm up instead)", player -> {
            com.omori.omorimod.followup.SadFollowUps.wantForTests(player, parries);
            when[2] = player.server.getTickCount();
            return true;
        });
        serverUntil(14, "(ready to turn a blow aside)", player -> {
            when[3] = player.server.getTickCount();
            return com.omori.omorimod.followup.SadFollowUps.parrying(player);
        });
        serverCheck(1, "from its hand on its chest to ready to turn a blow aside: five ticks (two out of the one, three into the other), where it took ten", player -> {
            LOGGER.info("[OMORITEST] DEFENSIVE RECOVERY: from its hand on its chest to its knife arm up and ready in {} ticks (as counted from outside: a tick or two over)",
                    when[3] - when[2]);
            return com.omori.omorimod.followup.SadFollowUps.MODE_WINDUP + com.omori.omorimod.followup.SadFollowUps.MODE_ENDLAG == 5 && when[3] - when[2] >= 5
                    && when[3] - when[2] <= 7;
        });
        serverCheck(1, "(and its hand to its chest again)", player -> {
            com.omori.omorimod.followup.SadFollowUps.wantForTests(player, heals);
            when[2] = player.server.getTickCount();
            return true;
        });
        serverUntil(14, "(in it)", player -> {
            when[3] = player.server.getTickCount();
            int[] mode = com.omori.omorimod.followup.SadFollowUps.modeForTests(player);
            return mode != null && mode[0] == heals && mode[1] == 1;
        });
        serverCheck(1, "...and as long back the other way", player -> {
            LOGGER.info("[OMORITEST] DEFENSIVE RECOVERY: from its knife arm up to its hand on its chest in {} ticks", when[3] - when[2]);
            return when[3] - when[2] >= 5 && when[3] - when[2] <= 7;
        });
        step(1, () -> {
            cameraAt(new Vec3(1002.3, -58.6, 1003.3), new Vec3(1000.5, -58.9, 1000.6));
            mc.options.hideGui = true;
        });
        serverCheck(6, "(seen from before it: from its hand on its chest into its knife arm up)", player -> {
            com.omori.omorimod.followup.SadFollowUps.wantForTests(player, parries);
            return true;
        });
        for (int n = 1; n <= 7; n++) {
            int nth = n;
            step(1, () -> screenshot("omoritest_sad_switch_guard_" + nth + ".png"));
        }
        step(1, () -> {
            float[] shown = com.omori.omorimod.client.SadClient.shownForTests(mc.player);
            int[] state = com.omori.omorimod.client.SadClient.stateForTests(mc.player);
            check("...one way into the other: seen so all the way (never down to how it stood between the two)", shown != null && state != null && state[1] == parries);
        });
        serverCheck(8, "(and back: from its knife arm up into its hand on its chest)", player -> {
            com.omori.omorimod.followup.SadFollowUps.wantForTests(player, heals);
            return true;
        });
        for (int n = 1; n <= 7; n++) {
            int nth = n;
            step(1, () -> screenshot("omoritest_sad_switch_heal_" + nth + ".png"));
        }
        serverCheck(6, "(out of both, and over)", player -> {
            com.omori.omorimod.followup.SadFollowUps.wantForTests(player, noMode);
            com.omori.omorimod.followup.SadFollowUps.expireForTests(player);
            player.setHealth(player.getMaxHealth());
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            return true;
        });
        step(8, own);

        // Its use key held: its knife arm up before its neck (the user's: "al click derecho se cubrira con el brazo derecho sobre
        // la altura del cuello preparado para cortar con el cuchillo cuando esta defendiendose de esta manera al recibir un ataque
        // cuerpo a cuerpo que venga desde la direccion hacia la que se esta cubriendo (180 grados) saldran chispas y un sonido de
        // parry metalico (si el atacante tiene una herramienta o arma) al repeler el ataque moviendo el cuchillo rapidamente y
        // cortando al atacante con un daño 1.5 veces el daño de un ataque normal con un efecto de slash de corte azul y aplicando
        // un nuevo effecto llamado \"juice leak\" ... si esta preparado para parrear y de esa direccion le golpea un proyectil lo
        // parreara ... repeliendo el proyectil empujandolo ligeramente en un angulo aleatorio hacia la direccion contraria de omori").
        section("sad.parry");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null
                && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s sad", clear, noDrops, "testplayer remove", arena, "effect clear @s", "followup energy 10",
                "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(10, () -> {
            own.run();
            keysUp.run();
        });
        serverCheck(4, "(DEFENSIVE RECOVERY begun; a husk with an iron sword before it)", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.6);
            done[0].setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            player.setHealth(player.getMaxHealth());
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            heart[3] = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            return restart.apply(player, defensiveRecovery);
        });
        step(4, () -> mc.options.keyUse.setDown(true));
        serverUntil(10, "its use key held: its knife arm goes up before its neck", player -> {
            int[] mode = com.omori.omorimod.followup.SadFollowUps.modeForTests(player);
            return mode != null && mode[0] == parries;
        });
        serverCheck(1, "a blow as it is still getting it up lands as ever (three ticks to be ready)", player -> {
            float had = player.getHealth();
            player.invulnerableTime = 0;
            done[0].doHurtTarget(player);
            float[] last = com.omori.omorimod.followup.SadFollowUps.lastRecoveryForTests(player);
            return player.getHealth() < had && last != null && last[1] == 0 && !com.omori.omorimod.followup.SadFollowUps.parrying(player);
        });
        serverUntil(10, "(ready: its knife arm up all the way)", com.omori.omorimod.followup.SadFollowUps::parrying);
        step(3, () -> {
            count[3] = com.omori.omorimod.client.SparkParticle.madeForTests();
            count[4] = com.omori.omorimod.client.SadClient.drawnForTests()[1];
            count[5] = com.omori.omorimod.client.SadClient.ownDrawnForTests();
            screenshot("omoritest_sad_parry_own_guard.png");
        });
        serverCheck(3, "a blow from before it, by one with a weapon: turned aside, nothing of it taken", player -> {
            player.setHealth(player.getMaxHealth());
            float had = player.getHealth();
            player.invulnerableTime = 0;
            HAPPY_DEALT.clear();
            done[0].invulnerableTime = 0;
            done[0].doHurtTarget(player);
            float[] last = com.omori.omorimod.followup.SadFollowUps.lastRecoveryForTests(player);
            return player.getHealth() == had && last[1] == 1;
        });
        for (int at : new int[]{1, 2, 3, 5}) {
            until(20, "(" + at + " ticks into its knife's answer, through its own eyes)", () -> com.omori.omorimod.client.SadClient.momentForTests(mc.player) >= at
                    || com.omori.omorimod.client.SadClient.momentForTests(mc.player) < 0);
            step(1, () -> screenshot("omoritest_sad_parry_own_" + at + ".png"));
        }
        serverCheck(2, "...and its knife answers: a cut of a knife hit and a half on who struck (a skill's hit that cannot MISS), which leaves it JUICE LEAK for twenty seconds", player -> {
            float[] cut = null;
            synchronized (HAPPY_DEALT) {
                for (float[] dealt : HAPPY_DEALT) {
                    cut = dealt[1] == 1 ? dealt : cut;
                }
            }
            var leak = done[0].getEffect(com.omori.omorimod.effect.ModEffects.JUICE_LEAK);
            float[] last = com.omori.omorimod.followup.SadFollowUps.lastRecoveryForTests(player);
            LOGGER.info("[OMORITEST] DEFENSIVE RECOVERY: a knife hit {}, its answer {} (x{}); JUICE LEAK for {} ticks more", heart[3], cut == null ? "none" : cut[0],
                    cut == null ? 0 : cut[0] / heart[3], leak == null ? -1 : leak.getDuration());
            return cut != null && Math.abs(cut[0] - heart[3] * 1.5F) < 0.01 && leak != null && leak.getDuration() > 380 && leak.getDuration() <= 400
                    && Math.abs(last[3] - heart[3] * 1.5F) < 0.01;
        });
        step(2, () -> {
            check("as this client saw it: sparks where the two met, its answer's cut over who struck, its own knife arm before its eyes all through",
                    com.omori.omorimod.client.SparkParticle.madeForTests() > count[3] && com.omori.omorimod.client.SadClient.drawnForTests()[1] == count[4] + 1
                            && com.omori.omorimod.client.SadClient.ownDrawnForTests() > count[5] + 5);
            check("...and JUICE LEAK's drop is over who was cut, for an omori player",
                    mc.level.getEntity(done[0].getId()) instanceof net.minecraft.world.entity.LivingEntity living && com.omori.omorimod.client.JuiceLeakMarkers.shown(living)
                            && com.omori.omorimod.client.JuiceLeakMarkers.leftForTests(done[0].getId()) > 300);
            count[3] = com.omori.omorimod.client.SparkParticle.madeForTests();
        });
        serverCheck(8, "a blow by one with nothing in its hand: turned aside and answered the same", player -> {
            done[0].setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            float had = player.getHealth();
            player.invulnerableTime = 0;
            done[0].doHurtTarget(player);
            return player.getHealth() == had && com.omori.omorimod.followup.SadFollowUps.lastRecoveryForTests(player)[1] == 2
                    && !com.omori.omorimod.followup.SadFollowUps.armed(done[0]);
        });
        step(6, () -> check("...without sparks: no metal met", com.omori.omorimod.client.SparkParticle.madeForTests() == count[3]));
        // (No mind of its own: within reach of OMORI as it is knocked about, it would hit it by itself.)
        commands(1, "summon minecraft:husk 1000.5 -60 998.4 {NoAI:1b," + still + "}");
        serverCheck(6, "a blow from behind it lands as ever", player -> {
            Husk behind = angryHusk(player, 1000.5, 998.4);
            float had = player.getHealth();
            player.invulnerableTime = 0;
            behind.doHurtTarget(player);
            return behind != done[0] && player.getHealth() < had && com.omori.omorimod.followup.SadFollowUps.lastRecoveryForTests(player)[1] == 2;
        });
        // Seen from outside: its knife arm before its neck, and its answer.
        step(1, () -> {
            cameraAt(new Vec3(1003.1, -58.7, 1003.0), new Vec3(1000.5, -58.85, 1000.9));
            mc.options.hideGui = true;
        });
        step(1, () -> {
            com.omori.omorimod.client.KnifeSparkles.watchHeld = true;
            seen[0] = com.omori.omorimod.client.KnifeSparkles.heldDrawn;
        });
        step(13, () -> screenshot("omoritest_sad_parry_guard.png"));
        // Its knife held the other way round (the user's, with a picture: "haga un reverse grip similar a la persona de esta
        // imagen, usa solo la postura de la imagen para el cuchillo y el brazo derecho"): as its motion has it, and as the game
        // really draws its knife (client/KnifeSparkles: the world's own ways; it faces south, its right is west).
        step(1, () -> {
            float[] shown = com.omori.omorimod.client.SadClient.shownForTests(mc.player);
            float[] hold = shown == null ? null : com.omori.omorimod.client.SadMotion.holdForTests(shown);
            var handle = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.heldHandle);
            var blade = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.heldTip).sub(handle).normalize();
            var edge = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.heldEdge);
            LOGGER.info("[OMORITEST] DEFENSIVE RECOVERY's knife arm before its neck: its fist {} {} {}, its elbow {} {} {} (pixels: to its left, down from its neck, back); "
                            + "its blade goes {} west, {} up, {} south; its edge looks {} west, {} up, {} south; the worst of its blade {} pixels inside its forearm",
                    hold == null ? "-" : hold[0], hold == null ? "-" : hold[1], hold == null ? "-" : hold[2], hold == null ? "-" : hold[3], hold == null ? "-" : hold[4],
                    hold == null ? "-" : hold[5], -blade.x, blade.y, blade.z, -edge.x, edge.y, edge.z, hold == null ? "-" : hold[15]);
            check("its knife arm before its neck as the picture's: its fist before its throat, its elbow up at its shoulder's height, out before its knife arm's side",
                    hold != null && Math.abs(hold[0]) < 3.5F && hold[1] > -2.5F && hold[1] < 3 && hold[2] < -3.5F && hold[3] < -3.5F && hold[4] < 3.2F && hold[5] < -3);
            check("...its knife the other way round: its blade back along its forearm, out to its right and level, as the game draws it; none of it inside its arm",
                    com.omori.omorimod.client.KnifeSparkles.heldDrawn > seen[0] && blade.x < -0.8F && Math.abs(blade.y) < 0.35F && hold != null && hold[15] <= 0.01F);
            check("...and its edge out, towards who comes (not against its own arm)", edge.z > 0.6F);
            com.omori.omorimod.client.KnifeSparkles.watchHeld = false;
        });
        serverCheck(1, "(another blow from before it, by one with a weapon)", player -> {
            done[0].setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            done[0].doHurtTarget(player);
            return com.omori.omorimod.followup.SadFollowUps.lastRecoveryForTests(player)[1] == 3;
        });
        for (int at : new int[]{1, 2, 3, 4, 6}) {
            until(20, "(" + at + " ticks into its knife's answer)", () -> com.omori.omorimod.client.SadClient.momentForTests(mc.player) >= at
                    || com.omori.omorimod.client.SadClient.momentForTests(mc.player) < 0);
            step(1, () -> screenshot("omoritest_sad_parry_" + at + ".png"));
        }
        step(8, own);
        // Something shot at it.
        serverCheck(2, "(DEFENSIVE RECOVERY begun again, its knife arm up; an arrow shot at it from before it)", player -> {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            if (!restart.apply(player, defensiveRecovery)) {
                return false;
            }
            com.omori.omorimod.followup.SadFollowUps.wantForTests(player, parries);
            return true;
        });
        serverUntil(12, "(ready)", com.omori.omorimod.followup.SadFollowUps::parrying);
        step(1, () -> count[3] = com.omori.omorimod.client.SparkParticle.madeForTests());
        serverCheck(1, "(shot)", player -> {
            var arrow = new net.minecraft.world.entity.projectile.Arrow(player.level(), player.getX(), player.getY() + 1.2, player.getZ() + 5,
                    new ItemStack(net.minecraft.world.item.Items.ARROW), null);
            arrow.setDeltaMovement(0, 0.02, -2.0);
            player.level().addFreshEntity(arrow);
            shot[0] = arrow;
            heart[4] = player.getHealth();
            return true;
        });
        serverUntil(20, "something shot at it from before it: knocked away, not landed; it goes off slowly, away from it", player -> {
            float[] last = com.omori.omorimod.followup.SadFollowUps.lastRecoveryForTests(player);
            if (last[2] < 1) {
                return false;
            }
            Vec3 goes = shot[0].getDeltaMovement();
            LOGGER.info("[OMORITEST] DEFENSIVE RECOVERY: an arrow knocked away: now at {} going {} ({} blocks a tick)", shot[0].position(), goes, goes.length());
            return last[2] == 1 && player.getHealth() == heart[4] && shot[0].isAlive() && goes.length() < 0.6 && shot[0].getZ() > player.getZ()
                    && (goes.lengthSqr() < 1e-6 || goes.z > 0);
        });
        step(4, () -> check("...with sparks (and nobody cut: there is nobody there)", com.omori.omorimod.client.SparkParticle.madeForTests() > count[3]));
        serverCheck(1, "(another, from behind it and to one side)", player -> {
            shot[0].discard();
            var arrow = new net.minecraft.world.entity.projectile.Arrow(player.level(), player.getX() + 3, player.getY() + 1.2, player.getZ() - 3,
                    new ItemStack(net.minecraft.world.item.Items.ARROW), null);
            arrow.setDeltaMovement(new Vec3(-3, 0.03, 3).normalize().scale(2.0));
            player.level().addFreshEntity(arrow);
            shot[0] = arrow;
            heart[4] = player.getHealth();
            player.invulnerableTime = 0;
            return true;
        });
        serverUntil(20, "something shot at it from behind lands as ever", player -> player.getHealth() < heart[4]
                && com.omori.omorimod.followup.SadFollowUps.lastRecoveryForTests(player)[2] == 1);
        serverCheck(1, "(done)", player -> {
            com.omori.omorimod.followup.SadFollowUps.wantForTests(player, noMode);
            com.omori.omorimod.followup.SadFollowUps.expireForTests(player);
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            return true;
        });
        step(1, keysUp);
        commands(1, "kill @e[type=arrow,distance=..60]");

        // JUICE LEAK (the user's: "cada 2 segundos el jugador soltara particulas de juice al suelo parecido a como funciona el
        // sangrado y perdera un 10% de su juice maximo, si no tiene juice suficiente se consumira la saturacion de su barra de
        // comida a una conversion de 1 saturacion = 1 de juice, si el jugador tampoco tiene saturacion el efecto no hara nada, el
        // juice que caiga al suelo sera absorbido por jugadores omori que no tenga su juice al maximo al pasar a 3 bloques de
        // juice que este en el suelo, el juice que este en el suelo solo durara 20 segundos sin ser absorbido antes de despawnear
        // y tendra un tamaño variado ligeramente segun cuanto juice represente de 1 a 5 maximo ... un warden soltaria 10 juice de
        // 5 cada uno al suelo cada vez").
        section("sad.leak");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s sad", clear, noDrops, "testplayer remove", "kill @e[type=warden,distance=..160]", arena, "effect clear @s",
                // (No mind of its own: within reach of an OMORI that walks up to it, it would hit it, and a SAD one pays for that in JUICE.)
                "summon minecraft:husk 1000.5 -60 1005.0 {NoAI:1b," + still + "}");
        step(10, own);
        serverCheck(6, "(a husk with all its JUICE, as much as its HEART: 1000; JUICE LEAK given it)", player -> {
            done[0] = angryHusk(player, 1000.5, 1005.0);
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            count[0] = JuiceUtil.get(done[0]).current();
            com.omori.omorimod.effect.JuiceLeak.give(done[0], player, 70);
            return count[0] == 1000 && done[0].hasEffect(com.omori.omorimod.effect.ModEffects.JUICE_LEAK);
        });
        step(6, () -> {
            count[1] = com.omori.omorimod.client.JuiceLeakMarkers.drawnForTests()[0];
            count[2] = com.omori.omorimod.client.JuiceLeakMarkers.drawnForTests()[1];
        });
        step(5, () -> {
            check("an omori player sees JUICE LEAK's drop over it (this client knows for how long)",
                    mc.level.getEntity(done[0].getId()) instanceof net.minecraft.world.entity.LivingEntity living && com.omori.omorimod.client.JuiceLeakMarkers.shown(living)
                            && com.omori.omorimod.client.JuiceLeakMarkers.drawnForTests()[0] > count[1]);
            // (The user's: "que tenga el estilo similar a los sprites de los corazones de los demas effectos".)
            float[] picture = com.omori.omorimod.client.JuiceLeakMarkers.pictureForTests();
            int[] size = {0, 0};
            try (var in = mc.getResourceManager().open(com.omori.omorimod.client.JuiceLeakMarkers.textureForTests());
                 var image = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                size[0] = image.getWidth();
                size[1] = image.getHeight();
            } catch (java.io.IOException e) {
                LOGGER.info("[OMORITEST] JUICE LEAK's drop's pictures could not be read: {}", e.toString());
            }
            LOGGER.info("[OMORITEST] JUICE LEAK's drop: pictures of {} x {}, {} of them ({} x {} in all), its drop {} rows of them, a pixel {} of a heart's", (int) picture[0],
                    (int) picture[1], (int) picture[2], size[0], size[1], (int) picture[3], picture[4]);
            check("its drop is drawn as the hearts beside it are: a pixel of it as big as one of theirs, as wide as they are (9 pixels); its pictures are what it draws them as",
                    picture[0] == 9 && picture[4] == 1 && size[0] == picture[0] * picture[2] && size[1] == picture[1] && picture[3] < picture[1]);
            cameraAt(new Vec3(1002.3, -57.6, 1003.0), new Vec3(1000.5, -57.4, 1005.0));
        });
        step(3, () -> screenshot("omoritest_sad_leak_drop_1.png"));
        step(4, () -> screenshot("omoritest_sad_leak_drop_2.png"));
        // (From near: its drop itself.)
        step(1, () -> cameraAt(new Vec3(1001.25, -57.15, 1003.95), new Vec3(1000.5, -56.95, 1005.0)));
        step(3, () -> screenshot("omoritest_sad_leak_mark.png"));
        serverCheck(8, "not yet: its first loss comes two seconds after", player -> com.omori.omorimod.effect.JuiceLeak.leakedForTests(done[0])[0] == 0
                && JuiceUtil.get(done[0]).current() == 1000);
        step(1, () -> {
            cameraAt(new Vec3(1003.6, -58.2, 1002.2), new Vec3(1000.5, -59.6, 1005.0));
            seen[1] = com.omori.omorimod.client.JuiceDropRenderer.trailedForTests();
        });
        serverUntil(30, "two seconds on: a tenth of all its JUICE lost (100 of 1000), fallen out of it as 20 drops of 5", player -> {
            float[] leaked = com.omori.omorimod.effect.JuiceLeak.leakedForTests(done[0]);
            return leaked[0] == 1 && leaked[1] == 100 && leaked[2] == 0 && leaked[3] == 20 && JuiceUtil.get(done[0]).current() == 900;
        });
        step(2, () -> screenshot("omoritest_sad_leak_burst_1.png"));
        step(3, () -> screenshot("omoritest_sad_leak_burst_2.png"));
        step(4, () -> screenshot("omoritest_sad_leak_burst_3.png"));
        step(3, () -> screenshot("omoritest_sad_leak_burst_4.png"));
        serverCheck(13, "its drops lie on the ground round it: 20 of them, 5 JUICE each; an OMORI with all its JUICE draws none in", player -> {
            var drops = sadDrops(done[0], 8);
            int five = (int) drops.stream().filter(drop -> drop.amount() == 5).count(), lying = (int) drops.stream().filter(net.minecraft.world.entity.Entity::onGround).count();
            LOGGER.info("[OMORITEST] JUICE LEAK: {} drops ({} of 5, {} on the ground), the furthest {} blocks from the husk", drops.size(), five, lying,
                    drops.stream().mapToDouble(drop -> drop.distanceTo(done[0])).max().orElse(0));
            return drops.size() == 20 && five == 20 && lying >= 18 && JuiceUtil.get(player).current() == JuiceUtil.get(player).max();
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] JUICE LEAK: {} pieces of trail drawn behind its drops as they fell", com.omori.omorimod.client.JuiceDropRenderer.trailedForTests() - seen[1]);
            check("each drop left a trail of its own colour behind it as it fell", com.omori.omorimod.client.JuiceDropRenderer.trailedForTests() > seen[1] + 20);
            seen[1] = com.omori.omorimod.client.JuiceDropRenderer.trailedForTests();
        });
        step(6, () -> check("...and none where it lies", com.omori.omorimod.client.JuiceDropRenderer.trailedForTests() == seen[1]));
        // Their own light (the user's: "haz que brillen para que no se oscurezcan solas"): at midnight, one of them looked at
        // from above and from its side: as bright as at noon, the ground about it dark.
        for (int pass = 0; pass < 2; pass++) {
            boolean night = pass == 1;
            // (Nothing lying about in the way: what husks leave behind was in the very middle of the picture, twice.)
            commands(1, night ? "time set midnight" : "time set noon", "kill @e[type=item,distance=..60]");
            if (!night) {
                serverCheck(1, "(a drop of 5 put down by itself, away from the others)", player -> {
                    com.omori.omorimod.juice.JuiceDropEntity.spawn(player.serverLevel(), new Vec3(994.5, -59.6, 1000.5), Vec3.ZERO, 5, null);
                    return true;
                });
            }
            for (int view = 0; view < 2; view++) {
                boolean above = view == 0;
                step(above ? 30 : 1, () -> {
                    var drops = mc.level.getEntitiesOfClass(com.omori.omorimod.juice.JuiceDropEntity.class, mc.player.getBoundingBox().inflate(12));
                    var one = drops.stream().filter(net.minecraft.world.entity.Entity::onGround).min(java.util.Comparator.comparingDouble(d -> d.distanceToSqr(994.5, -60, 1000.5)))
                            .orElse(null);
                    if (one != null && one.distanceToSqr(994.5, -60, 1000.5) > 1) {
                        one = null;
                    }
                    if (one != null) {
                        Vec3 at = one.position().add(0, 0.05, 0);
                        cameraAt(above ? at.add(0.25, 0.75, -0.25) : at.add(-0.8, 0.03, 0.3), at);
                        mc.options.hideGui = true;
                    }
                    seen[2] = one == null ? 0 : 1;
                });
                step(6, () -> {
                    float[] lit = centreLight(mc);
                    LOGGER.info("[OMORITEST] JUICE drop at {} seen from {}: its middle {} bright (of 255), the screen's corners {}", night ? "midnight" : "noon",
                            above ? "above" : "its side", lit[0], lit[1]);
                    int at = (night ? 2 : 0) + (above ? 0 : 1);
                    glow[at] = lit[0];
                    if (night) {
                        check("a drop of JUICE glows: at midnight, seen from " + (above ? "above" : "its side") + ", as bright as at noon, far brighter than the ground about it",
                                // (At noon the sky and the grass behind it, seen from its side, make some of that middle: 88 % of it at midnight is as bright.)
                                seen[2] == 1 && lit[0] > (above ? 90 : 60) && lit[0] > glow[at - 2] * (above ? 0.9F : 0.8F) && lit[0] > lit[1] * 2);
                        screenshot("omoritest_sad_leak_glow_" + (above ? "above" : "side") + ".png");
                    } else {
                        check("(a drop of JUICE at noon, seen from " + (above ? "above" : "its side") + ")", seen[2] == 1 && lit[0] > (above ? 90 : 60));
                    }
                });
            }
        }
        commands(1, "time set noon", "kill @e[type=omori:juice_drop,x=994.5,y=-60,z=1000.5,distance=..1.5]");
        step(1, () -> cameraAt(new Vec3(1003.6, -58.2, 1002.2), new Vec3(1000.5, -59.6, 1005.0)));
        step(1, () -> {
            check("...seen: cubes of JUICE on the ground, one of 5 wider than one of 1 would be, and its drop jumped as it lost them",
                    com.omori.omorimod.client.JuiceDropRenderer.drawnForTests()[0] > 0 && com.omori.omorimod.client.JuiceDropRenderer.wide(5)
                            > com.omori.omorimod.client.JuiceDropRenderer.wide(1) && com.omori.omorimod.client.JuiceLeakMarkers.drawnForTests()[1] > count[2]
                            && com.omori.omorimod.client.JuiceParticle.madeForTests() > 0);
            screenshot("omoritest_sad_leak_ground.png");
        });
        step(1, () -> cameraAt(new Vec3(1004.0, -58.0, 1001.6), new Vec3(1000.5, -59.4, 1004.4)));
        serverCheck(3, "(OMORI short of JUICE walks up to them)", player -> {
            var juice = JuiceUtil.get(player);
            count[3] = Math.min(60, juice.max() / 10 * 5);
            JuiceUtil.setAndSync(player, juice.withCurrent(juice.max() - count[3]), false);
            count[4] = com.omori.omorimod.juice.JuiceDropEntity.takenForTests()[0];
            count[10] = com.omori.omorimod.juice.JuiceDropEntity.shownForTests()[0];
            count[11] = com.omori.omorimod.juice.JuiceDropEntity.shownForTests()[1];
            seen[1] = com.omori.omorimod.client.JuiceDropRenderer.trailedForTests();
            player.teleportTo(1000.5, -60, 1003.9);
            LOGGER.info("[OMORITEST] JUICE LEAK: OMORI {} JUICE short of its {}", count[3], juice.max());
            return count[3] >= 5;
        });
        // (Seen as they fly to it: they are with it in a few ticks.)
        step(2, () -> screenshot("omoritest_sad_leak_drawn_1.png"));
        step(2, () -> screenshot("omoritest_sad_leak_drawn_2.png"));
        step(2, () -> screenshot("omoritest_sad_leak_drawn_3.png"));
        serverUntil(60, "within three blocks of them, short of JUICE: it draws them in, and has all its JUICE back (no more of them than it took)", player -> {
            var juice = JuiceUtil.get(player);
            return juice.current() == juice.max() && com.omori.omorimod.juice.JuiceDropEntity.takenForTests()[0] - count[4] == count[3] / 5;
        });
        serverUntil(40, "...what it took up shown over it as a number or two for all of it, not one for each drop", player -> {
            int[] shown = com.omori.omorimod.juice.JuiceDropEntity.shownForTests();
            if (shown[1] - count[11] != count[3]) {
                return false;
            }
            LOGGER.info("[OMORITEST] JUICE LEAK: {} drops taken up for {} JUICE, shown as {} number(s)", count[3] / 5, shown[1] - count[11], shown[0] - count[10]);
            return shown[0] - count[10] >= 1 && shown[0] - count[10] <= 2;
        });
        step(3, () -> {
            LOGGER.info("[OMORITEST] JUICE LEAK: {} pieces of trail drawn behind the drops it drew in", com.omori.omorimod.client.JuiceDropRenderer.trailedForTests() - seen[1]);
            check("...each leaving its trail behind it as it flew to it", com.omori.omorimod.client.JuiceDropRenderer.trailedForTests() > seen[1] + 10);
            screenshot("omoritest_sad_leak_drawn_4.png");
        });
        serverCheck(20, "...the rest lie there still: it can hold no more", player -> sadDrops(done[0], 10).size() == 20 - count[3] / 5
                && sadDrops(done[0], 10).stream().noneMatch(com.omori.omorimod.juice.JuiceDropEntity::drawnIn));
        serverCheck(1, "(as if they had lain there nearly twenty seconds)", player -> {
            sadDrops(done[0], 10).forEach(drop -> drop.ageForTests(com.omori.omorimod.juice.JuiceDropEntity.LIFE - 14));
            return true;
        });
        step(8, () -> screenshot("omoritest_sad_leak_going.png"));
        serverUntil(30, "twenty seconds on the ground, not taken up: gone", player -> sadDrops(done[0], 10).isEmpty());
        step(1, own);
        // A warden: the user's own example.
        commands(1, arena, "summon minecraft:warden 1008.5 -60 1012.5 {NoAI:1b,Silent:1b,Tags:[\"fu_warden\"]}");
        serverCheck(10, "(a warden: 500 HEART, as much JUICE; JUICE LEAK given it)", player -> {
            var wardens = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.warden.Warden.class, player.getBoundingBox().inflate(40));
            if (wardens.isEmpty()) {
                return false;
            }
            done[1] = wardens.get(0);
            com.omori.omorimod.effect.JuiceLeak.give(done[1], player, 60);
            return JuiceUtil.get(done[1]).max() == 500 && JuiceUtil.get(done[1]).current() == 500;
        });
        step(1, () -> cameraAt(new Vec3(1004.0, -56.5, 1007.5), new Vec3(1008.5, -59.0, 1012.5)));
        serverUntil(60, "a warden loses 50 JUICE at a time: 10 drops of 5", player -> {
            float[] leaked = com.omori.omorimod.effect.JuiceLeak.leakedForTests(done[1]);
            return leaked[0] == 1 && leaked[1] == 50 && leaked[3] == 10 && JuiceUtil.get(done[1]).current() == 450;
        });
        step(14, () -> screenshot("omoritest_sad_leak_warden.png"));
        step(1, own);
        commands(1, "kill @e[type=warden,distance=..160]", noDrops);
        // One with no JUICE left pays with its food's saturation; with neither, nothing.
        serverCheck(5, "(one that is no OMORI, with no JUICE left and 5 of saturation; JUICE LEAK given it)", player -> {
            var other = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1006.5, -60, 1002.5), 90);
            done[2] = other;
            JuiceUtil.setAndSync(other, JuiceUtil.get(other).withCurrent(0), false);
            other.getFoodData().setSaturation(5);
            com.omori.omorimod.effect.JuiceLeak.give(other, player, 100);
            return JuiceUtil.get(other).max() == 20 && com.omori.omorimod.effect.JuiceLeak.share(other) == 2 && com.omori.omorimod.effect.JuiceLeak.dry(other);
        });
        serverUntil(60, "with no JUICE it pays with its food's saturation, a point for a point: 2 of its 5, fallen as one drop of 2", player -> {
            float[] leaked = com.omori.omorimod.effect.JuiceLeak.leakedForTests(done[2]);
            var drops = sadDrops(done[2], 6);
            return leaked[0] == 1 && leaked[1] == 0 && leaked[2] == 2 && leaked[3] == 1 && drops.size() == 1 && drops.get(0).amount() == 2
                    && Math.abs(((ServerPlayer) done[2]).getFoodData().getSaturationLevel() - 3) < 0.01;
        });
        serverCheck(1, "(no saturation left either)", player -> {
            ((ServerPlayer) done[2]).getFoodData().setSaturation(0);
            return true;
        });
        serverCheck(50, "with neither JUICE nor saturation it does nothing", player -> com.omori.omorimod.effect.JuiceLeak.leakedForTests(done[2])[0] == 1
                && sadDrops(done[2], 6).size() == 1);
        commands(1, "testplayer remove", noDrops);
        // An OMORI leaks as anyone; what falls out of it is not its own to take up again.
        serverCheck(4, "(OMORI itself, half its JUICE left, JUICE LEAK given it)", player -> {
            var juice = JuiceUtil.get(player);
            JuiceUtil.setAndSync(player, juice.withCurrent(juice.max() / 2), false);
            count[5] = juice.max() / 2;
            count[6] = com.omori.omorimod.effect.JuiceLeak.share(player);
            count[7] = (int) com.omori.omorimod.effect.JuiceLeak.leakedForTests(player)[0];
            com.omori.omorimod.effect.JuiceLeak.give(player, null, 50);
            return true;
        });
        serverUntil(60, "an OMORI leaks as anyone: a tenth of all its JUICE", player -> com.omori.omorimod.effect.JuiceLeak.leakedForTests(player)[0] == count[7] + 1
                && JuiceUtil.get(player).current() == count[5] - count[6]);
        serverCheck(30, "...and what fell out of it is not its own to take up again: it lies there", player -> {
            var drops = sadDrops(player, 6);
            return !drops.isEmpty() && drops.stream().allMatch(drop -> player.getUUID().equals(drop.fromForTests())) && JuiceUtil.get(player).current() == count[5] - count[6];
        });
        commands(1, noDrops, "effect clear @s");

        // STABBING STANCE (the user's: "al activarse omori se colocara con el brazo flexionado y elevado listo para apuñalar con el
        // cuchillo en la mano este modo remplazara los golpes basicos durante su duracion (20 segundos), ahora los golpes solo se
        // podran hacer cuando esten completamente cargados y seran el doble de lentos de lo que eran de cargar pero haran siempre
        // critico y tendran un daño base 50% mayor que los ataques basicos normales como si fueran un hacha inutilizaran el
        // escudo solo que 3 segundos en vez de lo que inutiliza el hacha de normal, cada golpe aplicara 20 segundos de juice leak
        // si la entidad ya tiene el effecto le suma 20 segundos al contador, hasta un maximo de 45 segundos, si la entidad que
        // esta siendo golpeada no tiene juice restante el golpe ademas de ser criticos en vez de un 50% de daño base adicional
        // tendran un 100% y haran un sonido diferente").
        section("sad.stance");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null
                && com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s sad", clear, noDrops, "testplayer remove", arena, "effect clear @s", "followup energy 10",
                "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(10, () -> {
            own.run();
            keysUp.run();
        });
        serverCheck(2, "(its knife's own time to charge, as ever; all its JUICE)", player -> {
            heart[0] = player.getCurrentItemAttackStrengthDelay();
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            player.setHealth(player.getMaxHealth());
            return heart[0] > 0;
        });
        step(2, () -> mc.setScreen(new SkillWheelScreen()));
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + stabbingStance.slot()));
        serverUntil(20, "STABBING STANCE chosen on its wheel: it begins (6 ENERGY taken); its knife takes twice as long to charge", player -> {
            when[0] = player.server.getTickCount();
            return com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == stabbingStance && OmoriBattle.energy(player) == 4
                    && Math.abs(player.getCurrentItemAttackStrengthDelay() / heart[0] - 2) < 0.01;
        });
        until(20, "...and this client knows: its knife up beside its head, its wheel closed", () -> {
            int[] state = com.omori.omorimod.client.SadClient.stateForTests(mc.player);
            return state != null && state[0] == 1 && mc.screen == null;
        });
        step(10, () -> screenshot("omoritest_sad_stance_own.png"));
        // Its own crosshair there (the user's: "que la barra de carga de la crosshair de stabing stance oculte la normal y que
        // tenga su propio indicador de que esta apuntando a una entidad"): the game's own left out, its charge under it; whom
        // its knife would land on marked at its corners, nobody once it looks away.
        int[] sadCross = new int[2];
        boolean[] sadHid = new boolean[1];
        step(1, () -> {
            int[] now = com.omori.omorimod.client.SadClient.crosshairForTests();
            sadCross[0] = now[0];
            sadCross[1] = now[1];
            sadHid[0] = mc.options.hideGui;
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
        });
        step(8, () -> {
            int[] now = com.omori.omorimod.client.SadClient.crosshairForTests();
            LOGGER.info("[OMORITEST] STABBING STANCE's crosshair: drawn {} times more, the game's own left out {} times more; aimed at entity {} (under the game's: {})",
                    now[0] - sadCross[0], now[1] - sadCross[1], now[2], mc.crosshairPickEntity == null ? -1 : mc.crosshairPickEntity.getId());
            check("its own crosshair drawn in its STABBING STANCE, the game's own (its charge and its mark under it) left out",
                    now[0] > sadCross[0] && now[1] > sadCross[1]);
            check("...the husk before it: marked as whom its knife would land on", now[2] >= 0 && mc.crosshairPickEntity != null
                    && now[2] == mc.crosshairPickEntity.getId());
        });
        step(1, () -> {
            // (About its crosshair's own middle pixel, which is not always the screen's: the user's "se muestra descentrada".)
            double scale = mc.getWindow().getGuiScale();
            int[] middle = com.omori.omorimod.client.SadClient.crosshairMiddleForTests(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            double[] box = sadCrossBox(mc);
            double x = (middle[0] + 0.5) * scale, y = (middle[1] + 0.5) * scale;
            LOGGER.info("[OMORITEST] STABBING STANCE's crosshair: its marks' middle from left to right {} (its crosshair's: {}), its corners' from top to bottom {} ({}); {} pixels of them",
                    box[0], x, box[1], y, (int) box[2]);
            check("its charge and its corners are about its crosshair's own middle pixel: as far to its left as to its right, as far above it as below",
                    box[2] > 20 && Math.abs(box[0] - x) < 0.01 && Math.abs(box[1] - y) < 0.01);
        });
        step(1, () -> screenshot("omoritest_sad_stance_aimed.png"));
        step(1, () -> mc.player.setXRot(-80));
        step(8, () -> check("...looking up at nobody: no mark", com.omori.omorimod.client.SadClient.crosshairForTests()[2] == -1));
        step(1, () -> screenshot("omoritest_sad_stance_unaimed.png"));
        step(1, () -> {
            mc.player.setXRot(0);
            mc.options.hideGui = sadHid[0];
        });
        serverCheck(2, "a hit not charged all the way does not land", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.6);
            float had = done[0].getHealth();
            done[0].invulnerableTime = 0;
            player.resetAttackStrengthTicker();
            player.attack(done[0]);
            LOGGER.info("[OMORITEST] STABBING STANCE: its knife charges in {} ticks (as ever: {})", player.getCurrentItemAttackStrengthDelay(), heart[0]);
            return done[0].getHealth() == had && com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player)[0] == 0;
        });
        // Its stabs, one at a time: what each deals, and JUICE LEAK added up.
        for (int stab = 1; stab <= 3; stab++) {
            int nth = stab;
            serverCheck(3, "stab " + nth + ", charged all the way: half as hard again; JUICE LEAK " + (nth == 1 ? "for twenty seconds" : nth == 2 ? "for twenty more: forty"
                    : "no more than forty-five seconds in all"), player -> {
                boolean landed = false;
                // (One that MISSes is no stab landed: again.)
                for (int i = 0; i < 8 && !landed; i++) {
                    float before = com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player)[0];
                    done[0].invulnerableTime = 0;
                    fullSwing(player);
                    player.attack(done[0]);
                    landed = com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player)[0] > before;
                }
                float[] last = com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player);
                var leak = done[0].getEffect(com.omori.omorimod.effect.ModEffects.JUICE_LEAK);
                int left = leak == null ? -1 : leak.getDuration();
                LOGGER.info("[OMORITEST] STABBING STANCE: stab {}: {} made {} (x{}); JUICE LEAK for {} ticks", nth, last[1], last[2], last[2] / last[1], left);
                return landed && last[0] == nth && Math.abs(last[2] / last[1] - 1.5F) < 0.001 && last[3] == 0
                        && (nth == 1 ? left > 390 && left <= 400 : nth == 2 ? left > 780 && left <= 800 : left == 900);
            });
        }
        step(2, () -> check("as this client saw it: each stab's own cut over whom it landed on", com.omori.omorimod.client.SadClient.drawnForTests()[1] >= 3));
        serverCheck(2, "every one of its stabs is critical: twelve of them, each more than any that is not could be", player -> {
            SAD_STABS.clear();
            int landed = 0;
            for (int i = 0; i < 30 && landed < 12; i++) {
                float before = com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player)[0];
                done[0].invulnerableTime = 0;
                done[0].setHealth(done[0].getMaxHealth());
                fullSwing(player);
                player.attack(done[0]);
                landed += com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player)[0] > before ? 1 : 0;
            }
            int critical = 0;
            float least = Float.MAX_VALUE;
            synchronized (SAD_STABS) {
                for (float[] one : SAD_STABS) {
                    // (Not critical it is at most what came, half as hard again, a fifth more; critical, at least that and 2.)
                    critical += one[1] > one[0] * 1.5F * 1.2F + 1.9F ? 1 : 0;
                    least = Math.min(least, one[1] / one[0]);
                }
            }
            LOGGER.info("[OMORITEST] STABBING STANCE: {} stabs landed, {} of them critical; the least x{} of a knife hit as it came", landed, critical, least);
            return landed == 12 && SAD_STABS.size() == 12 && critical == 12;
        });
        step(1, () -> count[0] = com.omori.omorimod.client.SadClient.drawnForTests()[1]);
        serverCheck(2, "on one with no JUICE left: as hard again, not half", player -> {
            JuiceUtil.setAndSync(done[0], JuiceUtil.get(done[0]).withCurrent(0), false);
            boolean landed = false;
            for (int i = 0; i < 8 && !landed; i++) {
                float before = com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player)[0];
                done[0].invulnerableTime = 0;
                fullSwing(player);
                player.attack(done[0]);
                landed = com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player)[0] > before;
            }
            float[] last = com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player);
            LOGGER.info("[OMORITEST] STABBING STANCE: on one with no JUICE: {} made {} (x{})", last[1], last[2], last[2] / last[1]);
            return landed && last[3] == 1 && Math.abs(last[2] / last[1] - 2) < 0.001;
        });
        step(3, () -> check("...and seen to be so (its own cut over it)", com.omori.omorimod.client.SadClient.drawnForTests()[1] > count[0]));
        // A shield.
        serverCheck(2, "(a test player behind its shield, facing OMORI)", player -> {
            var other = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1002.7, -60, 1000.5), 90);
            other.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(net.minecraft.world.item.Items.SHIELD));
            other.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
            done[3] = other;
            return true;
        });
        serverUntil(30, "(its shield up)", player -> done[3].isBlocking());
        serverCheck(1, "a stab stopped by a shield takes nothing...", player -> {
            ServerPlayer other = (ServerPlayer) done[3];
            float had = other.getHealth();
            int blocked = sadBlocked;
            for (int i = 0; i < 8 && sadBlocked == blocked; i++) {
                other.invulnerableTime = 0;
                fullSwing(player);
                player.attack(other);
            }
            return sadBlocked == blocked + 1 && other.getHealth() == had;
        });
        serverCheck(3, "...and puts that shield down, as an axe's blow does", player -> {
            ServerPlayer other = (ServerPlayer) done[3];
            LOGGER.info("[OMORITEST] STABBING STANCE: its shield: in use {}, put down {} (what is left of that: {})", other.isUsingItem(),
                    other.getCooldowns().isOnCooldown(net.minecraft.world.item.Items.SHIELD), other.getCooldowns().getCooldownPercent(net.minecraft.world.item.Items.SHIELD, 0));
            return !other.isUsingItem() && other.getCooldowns().isOnCooldown(net.minecraft.world.item.Items.SHIELD)
                    && other.getCooldowns().getCooldownPercent(net.minecraft.world.item.Items.SHIELD, 0) > 0.9F;
        });
        serverCheck(50, "...for three seconds: not yet its own again a little before that", player ->
                ((ServerPlayer) done[3]).getCooldowns().isOnCooldown(net.minecraft.world.item.Items.SHIELD));
        serverCheck(12, "...and its own again after (an axe's would be five)", player -> !((ServerPlayer) done[3]).getCooldowns().isOnCooldown(net.minecraft.world.item.Items.SHIELD));
        commands(1, "testplayer remove");
        // Its own clicks.
        serverCheck(2, "(STABBING STANCE begun again: all its time ahead; a husk with all its JUICE before it)", player -> {
            JuiceUtil.setAndSync(done[0], JuiceUtil.get(done[0]).refilled(), false);
            done[0].removeAllEffects();
            // (Back before it: its stabs have knocked it a long way off.)
            done[0].teleportTo(1000.5, -60, 1002.6);
            SAD_PRE.clear();
            done[0].setDeltaMovement(Vec3.ZERO);
            done[0].setHealth(done[0].getMaxHealth());
            done[0].invulnerableTime = 0;
            boolean begun = restart.apply(player, stabbingStance);
            when[0] = player.server.getTickCount();
            return begun;
        });
        step(1, own);
        until(120, "(its knife charged all the way, as its own client counts it)", () -> mc.player.getAttackStrengthScale(0) >= 1
                && com.omori.omorimod.client.SadClient.stateForTests(mc.player) != null && com.omori.omorimod.client.SadClient.stateForTests(mc.player)[2] == 100);
        step(2, () -> {
            count[0] = com.omori.omorimod.client.SadClient.drawnForTests()[0];
            count[1] = com.omori.omorimod.client.SadClient.ownDrawnForTests();
            KeyMapping.click(mc.options.keyAttack.getKey());
        });
        until(10, "its attack key, its knife charged: it stabs, at once on its own screen", () -> {
            int[] state = com.omori.omorimod.client.SadClient.stateForTests(mc.player);
            return state != null && state[4] == 1;
        });
        for (int at : new int[]{1, 2, 3, 5, 8}) {
            until(20, "(" + at + " ticks into its stab, through its own eyes)", () -> com.omori.omorimod.client.SadClient.momentForTests(mc.player) >= at
                    || com.omori.omorimod.client.SadClient.momentForTests(mc.player) < 0);
            step(1, () -> screenshot("omoritest_sad_stab_own_" + at + ".png"));
        }
        serverCheck(1, "...and its stab landed on whom it looked at: a stab's worth, JUICE LEAK left", player -> {
            float[] last = com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player);
            LOGGER.info("[OMORITEST] STABBING STANCE: its click: {} stab(s) landed, the last {} made {}", last[0], last[1], last[2]);
            // (Or it MISSed: its hit came, and came to nothing: nothing landed, and no JUICE LEAK.)
            count[8] = (int) last[0];
            return last[0] == 1 ? Math.abs(last[2] / last[1] - 1.5F) < 0.001 && done[0].hasEffect(com.omori.omorimod.effect.ModEffects.JUICE_LEAK)
                    : last[0] == 0 && SAD_PRE.containsKey(done[0]) && !done[0].hasEffect(com.omori.omorimod.effect.ModEffects.JUICE_LEAK);
        });
        step(1, () -> {
            check("...its charge shown under its crosshair, its own knife arm before its eyes", com.omori.omorimod.client.SadClient.drawnForTests()[0] > count[0]
                    && com.omori.omorimod.client.SadClient.ownDrawnForTests() > count[1] + 5);
            KeyMapping.click(mc.options.keyAttack.getKey());
        });
        serverCheck(4, "its attack key before its knife is charged again: nothing", player -> {
            float[] last = com.omori.omorimod.followup.SadFollowUps.lastStanceForTests(player);
            return last[0] <= 1 && player.getAttackStrengthScale(0.5F) < 1;
        });
        step(1, () -> {
            mc.player.setYRot(180);
            mc.player.setXRot(-30);
        });
        until(120, "(charged again; nobody before it now)", () -> mc.player.getAttackStrengthScale(0) >= 1 && !(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult));
        step(12, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
        until(10, "a stab at nothing: seen all the same", () -> {
            int[] state = com.omori.omorimod.client.SadClient.stateForTests(mc.player);
            return state != null && state[4] == 1;
        });
        serverCheck(3, "...and its charge begun again, as the server counts it too", player -> player.getAttackStrengthScale(0.5F) < 0.6F);
        step(1, own);
        // Seen from outside.
        step(1, () -> {
            cameraAt(new Vec3(1003.1, -58.7, 1003.0), new Vec3(1000.5, -58.85, 1000.9));
            mc.options.hideGui = true;
        });
        step(1, () -> {
            com.omori.omorimod.client.KnifeSparkles.watchHeld = true;
            seen[0] = com.omori.omorimod.client.KnifeSparkles.heldDrawn;
        });
        step(29, () -> screenshot("omoritest_sad_stance_held.png"));
        // Its hold (the user's: "el cuchillo esta en un angulo incorrecto medio metido dentro del brazo del jugador ademas que
        // no levante el brazo izquierdo y mire hacia el frente ya que por ahora se le ve mirando al lado").
        step(1, () -> {
            float[] shown = com.omori.omorimod.client.SadClient.shownForTests(mc.player);
            float[] hold = shown == null ? null : com.omori.omorimod.client.SadMotion.holdForTests(shown);
            var blade = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.heldTip).sub(com.omori.omorimod.client.KnifeSparkles.heldHandle).normalize();
            LOGGER.info("[OMORITEST] STABBING STANCE's hold: its head turned {} and its chest {} (radians); its left hand {} pixels under its neck; the worst of its blade {} "
                            + "pixels inside its forearm; its blade goes {} west, {} up, {} south as the game draws it",
                    shown == null ? "-" : shown[com.omori.omorimod.client.FollowUpMotion.HEAD_YAW], shown == null ? "-" : shown[com.omori.omorimod.client.FollowUpMotion.TORSO_YAW],
                    hold == null ? "-" : hold[7], hold == null ? "-" : hold[15], -blade.x, blade.y, blade.z);
            check("its knife up beside its head: out of the bottom of its fist, forward and a little down, none of its blade inside its own arm",
                    hold != null && hold[15] <= 0.01F && com.omori.omorimod.client.KnifeSparkles.heldDrawn > seen[0] && blade.z > 0.7F && blade.y < 0.1F && blade.y > -0.6F);
            check("...its other arm let down at its side (its hand at its hips' height, not held out before it)", hold != null && hold[7] > 8 && hold[8] > -3);
            check("...and it looks to the front: its head not turned at all, its chest hardly",
                    shown != null && Math.abs(shown[com.omori.omorimod.client.FollowUpMotion.HEAD_YAW]) < 0.02F
                            && Math.abs(shown[com.omori.omorimod.client.FollowUpMotion.TORSO_YAW]) < 0.25F);
            com.omori.omorimod.client.KnifeSparkles.watchHeld = false;
        });
        serverCheck(1, "(a stab, seen from outside)", player -> {
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            return true;
        });
        for (int at : new int[]{1, 2, 3, 4, 6, 8}) {
            until(20, "(" + at + " ticks into its stab)", () -> com.omori.omorimod.client.SadClient.momentForTests(mc.player) >= at
                    || com.omori.omorimod.client.SadClient.momentForTests(mc.player) < 0);
            step(1, () -> screenshot("omoritest_sad_stab_" + at + ".png"));
        }
        step(6, own);
        serverUntil(440, "twenty seconds after it began: over, and its knife charges as ever again", player -> {
            when[1] = player.server.getTickCount();
            return com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null && Math.abs(player.getCurrentItemAttackStrengthDelay() / heart[0] - 1) < 0.01;
        });
        serverCheck(1, "...twenty seconds it was (400 ticks, a tick or two either way)", player -> {
            LOGGER.info("[OMORITEST] STABBING STANCE lasted {} ticks", when[1] - when[0]);
            return when[1] - when[0] >= 398 && when[1] - when[0] <= 404;
        });
        step(8, () -> {
            check("...and this client knows it is over: its knife held out as ever", com.omori.omorimod.client.SadClient.stateForTests(mc.player) == null);
            screenshot("omoritest_sad_stance_after.png");
        });

        // Each moment of them, held still to be looked at: through its own eyes, and from outside.
        section("sad.eyes");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s sad", clear, noDrops, "testplayer remove", arena, "effect clear @s", "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(10, () -> {
            own.run();
            keysUp.run();
            // (Its screen's own things left on: with them off the game draws no hand at all.)
        });
        // Its knife arm up before its neck, and its knife's answer.
        step(1, () -> {
            com.omori.omorimod.client.SadClient.showForTests(mc.player, -1, com.omori.omorimod.network.SadActPayload.RECOVERY, 4000, 0);
            com.omori.omorimod.client.SadClient.showForTests(mc.player, -1, com.omori.omorimod.network.SadActPayload.PARRY, 4000, 0);
        });
        for (float at : new float[]{0, 0.6F, 1.2F, 1.8F, 2.4F, 3}) {
            step(2, () -> com.omori.omorimod.client.SadClient.ownAtForTests(at));
            step(2, () -> screenshot("omoritest_sad_eyes_guard_" + String.format(java.util.Locale.ROOT, "%04.1f", at) + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.SadClient.ownAtForTests(Float.NaN);
            com.omori.omorimod.client.SadClient.showForTests(mc.player, -1, com.omori.omorimod.network.SadActPayload.PARRIED, 9, 1);
        });
        for (float at : new float[]{0, 0.5F, 0.9F, 1.3F, 1.7F, 2, 2.4F, 2.9F, 3.3F, 4, 4.6F, 5.5F, 6.6F, 7.8F, 9}) {
            step(2, () -> com.omori.omorimod.client.SadClient.ownAtForTests(at));
            step(2, () -> screenshot("omoritest_sad_eyes_parry_" + String.format(java.util.Locale.ROOT, "%04.1f", at) + ".png"));
        }
        // Its left hand to its chest.
        step(1, () -> {
            com.omori.omorimod.client.SadClient.ownAtForTests(Float.NaN);
            com.omori.omorimod.client.SadClient.showForTests(mc.player, -1, com.omori.omorimod.network.SadActPayload.IDLE, 4000, 0);
        });
        step(10, () -> com.omori.omorimod.client.SadClient.showForTests(mc.player, -1, com.omori.omorimod.network.SadActPayload.HEAL, 4000, 0));
        for (float at : new float[]{0, 0.6F, 1.2F, 1.8F, 2.4F, 3}) {
            step(2, () -> com.omori.omorimod.client.SadClient.ownAtForTests(at));
            step(2, () -> screenshot("omoritest_sad_eyes_heal_" + String.format(java.util.Locale.ROOT, "%04.1f", at) + ".png"));
        }
        // Its knife up beside its head, and a stab of it.
        step(1, () -> {
            com.omori.omorimod.client.SadClient.ownAtForTests(Float.NaN);
            com.omori.omorimod.client.SadClient.showForTests(mc.player, -1, com.omori.omorimod.network.SadActPayload.NONE, 0, 0);
        });
        step(8, () -> com.omori.omorimod.client.SadClient.showForTests(mc.player, -1, com.omori.omorimod.network.SadActPayload.STANCE, 4000, 0));
        for (int at : new int[]{1, 3, 5, 8}) {
            step(at == 1 ? 1 : at == 8 ? 3 : 2, () -> screenshot("omoritest_sad_eyes_raise_" + at + ".png"));
        }
        step(1, () -> com.omori.omorimod.client.SadClient.showForTests(mc.player, done[0] == null ? -1 : done[0].getId(), com.omori.omorimod.network.SadActPayload.STAB, 10, 0));
        for (float at : new float[]{0, 0.5F, 1, 1.4F, 1.8F, 2.2F, 2.6F, 3, 3.6F, 4.6F, 5.6F, 6.4F, 7.5F, 8.7F, 10}) {
            step(2, () -> com.omori.omorimod.client.SadClient.ownAtForTests(at));
            step(2, () -> screenshot("omoritest_sad_eyes_stab_" + String.format(java.util.Locale.ROOT, "%04.1f", at) + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.SadClient.ownAtForTests(Float.NaN);
            com.omori.omorimod.client.SadClient.showForTests(mc.player, -1, com.omori.omorimod.network.SadActPayload.NONE, 0, 0);
        });
        step(10, () -> {
        });

        // STABBING STANCE's hold of its knife, looked at from all round, close (the user's, with a picture of it from behind
        // its right side: "el stabbing stance el cuchillo esta mal colocado y rotado el cuchillo atraviesta el brazo y el
        // mango esta por fuera de la mano atravesando unicamente el filo"; and later, of how that was put right: "podrias
        // mover el cuchillo mas acia delante ya que desde fuera no se ve que este agarrando el cuchillo del mango si no que
        // parece que salga el filo del brazo directamente"; and of four holds tried, each further out: "el que marcaste
        // como 1.8 me parece el mas correcto").
        section("sad.grip");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null
                && com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s sad", clear, noDrops, "testplayer remove", arena, "effect clear @s", "followup energy 10", "time set noon", "kill @e[type=item,distance=..160]",
                "summon minecraft:husk 1000.5 -60 1002.9 {NoAI:1b," + still + "}");
        step(10, () -> {
            own.run();
            keysUp.run();
        });
        serverCheck(2, "(STABBING STANCE begun)", player -> restart.apply(player, stabbingStance));
        until(40, "(this client knows: its knife up beside its head)", () -> {
            int[] state = com.omori.omorimod.client.SadClient.stateForTests(mc.player);
            return state != null && state[0] == 1 && state[2] >= 100;
        });
        until(160, "(its next stab charged all the way: its knife drawn tight)", () -> mc.player.getAttackStrengthScale(0) >= 1);
        // As its own player sees it: from behind it (F5), and through its own eyes.
        step(2, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = false;
        });
        step(6, () -> screenshot("omoritest_sad_grip_f5.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        step(6, () -> screenshot("omoritest_sad_grip_own.png"));
        // From all round its fist, close: drawn tight (charged), and loose (its charge just begun).
        Vec3 fist = new Vec3(1000.1, -58.38, 1000.75);
        Object[][] round = {{"right", new Vec3(-1.3, 0.05, 0)}, {"back_right", new Vec3(-0.9, 0.2, -0.95)}, {"back", new Vec3(0.1, 0.15, -1.4)},
                {"front", new Vec3(-0.1, 0.05, 1.5)}, {"front_right", new Vec3(-0.95, 0.1, 0.9)}, {"front_left", new Vec3(1.0, 0.15, 0.9)}, {"above", new Vec3(-0.05, 1.3, -0.25)},
                // (And from further off, as another player sees it.)
                {"far_right", new Vec3(-3.2, 0.2, 0.6)}, {"far_back", new Vec3(0.4, 0.5, -3.6)}};
        for (String charge : new String[]{"taut", "loose"}) {
            if (charge.equals("loose")) {
                step(1, () -> mc.player.resetAttackStrengthTicker());
            }
            step(1, () -> {
                mc.options.hideGui = true;
                com.omori.omorimod.client.KnifeSparkles.watchHeld = true;
                seen[0] = com.omori.omorimod.client.KnifeSparkles.heldDrawn;
            });
            for (Object[] from : round) {
                step(1, () -> {
                    if (charge.equals("loose")) {
                        mc.player.resetAttackStrengthTicker();
                    }
                    cameraAt(fist.add((Vec3) from[1]), fist);
                });
                step(3, () -> screenshot("omoritest_sad_grip_" + charge + "_" + from[0] + ".png"));
            }
            // Its hold in numbers: as its motion has it, and as the game draws its knife.
            step(1, () -> {
                float[] shown = com.omori.omorimod.client.SadClient.shownForTests(mc.player);
                float[] hold = shown == null ? null : com.omori.omorimod.client.SadMotion.holdForTests(shown);
                var drawnBlade = new org.joml.Vector3f(com.omori.omorimod.client.KnifeSparkles.heldTip).sub(com.omori.omorimod.client.KnifeSparkles.heldHandle).normalize();
                // (Its motion's own ways, x to its left, y down, z back, are the world's east, down and north as it faces south.)
                var saidBlade = hold == null ? new org.joml.Vector3f() : new org.joml.Vector3f(hold[9], -hold[10], -hold[11]);
                LOGGER.info("[OMORITEST] STABBING STANCE's hold ({}): {} pixels of its handle inside its fist; its blade begins {} pixels outside its arm, the worst of it {} inside; "
                                + "its butt {} out of its fist; its blade goes {} east, {} up, {} south as its motion says, {} {} {} as the game draws it; its edge looks {} up; "
                                + "its fist {} to its right of its middle, {} over its neck, {} before it",
                        charge, hold == null ? "-" : hold[16], hold == null ? "-" : hold[17], hold == null ? "-" : hold[15], hold == null ? "-" : hold[18], saidBlade.x, saidBlade.y,
                        saidBlade.z, drawnBlade.x, drawnBlade.y, drawnBlade.z, hold == null ? "-" : -hold[13], hold == null ? "-" : -hold[0], hold == null ? "-" : -hold[1],
                        hold == null ? "-" : -hold[2]);
                // (OMORI's fist is three pixels across. Its blade began one pixel before it, its butt two out behind: "parece que
                // salga el filo del brazo directamente".)
                check("its knife up beside its head (" + charge + "): its fist round its handle (all three pixels of it across), two pixels of its handle before its fist "
                                + "before its blade begins, a pixel of its butt out behind, none of its blade inside its arm",
                        hold != null && hold[16] >= 2.9F && hold[17] > 1.6F && hold[17] < 2.5F && hold[15] <= 0.01F && hold[18] > 0.5F && hold[18] < 1.3F);
                check("...its blade ahead and a little down, out of the side of its fist that looks ahead; its edge down",
                        hold != null && saidBlade.z > 0.85F && saidBlade.y < 0.05F && saidBlade.y > -0.55F && Math.abs(saidBlade.x) < 0.3F && hold[13] > 0.7F);
                check("...and the game draws it so: its blade as its motion says it is (within a few degrees)",
                        com.omori.omorimod.client.KnifeSparkles.heldDrawn > seen[0] && drawnBlade.dot(saidBlade) > 0.97F);
                check("...its fist beside its head, over its shoulder: clear of its head's side, between its chin and its crown",
                        hold != null && -hold[0] > 6.4F && -hold[0] < 9 && -hold[1] > 3.5F && -hold[1] < 7.5F && Math.abs(hold[2]) < 3);
                com.omori.omorimod.client.KnifeSparkles.watchHeld = false;
            });
        }
        // A stab of it, from its right side and from before it, moment by moment.
        for (String from : new String[]{"right", "front_right"}) {
            until(160, "(charged again)", () -> mc.player.getAttackStrengthScale(0) >= 1);
            step(1, () -> cameraAt(from.equals("right") ? new Vec3(997.6, -58.6, 1001.4) : new Vec3(998.3, -58.5, 1003.2), new Vec3(1000.4, -58.9, 1001.3)));
            serverCheck(1, "(a stab, seen from its " + from.replace('_', ' ') + ")", player -> {
                done[0] = angryHusk(player, 1000.5, 1002.9);
                done[0].invulnerableTime = 0;
                fullSwing(player);
                player.attack(done[0]);
                return true;
            });
            for (int at : new int[]{1, 2, 3, 4, 6}) {
                until(20, "(" + at + " ticks into its stab)", () -> com.omori.omorimod.client.SadClient.momentForTests(mc.player) >= at
                        || com.omori.omorimod.client.SadClient.momentForTests(mc.player) < 0);
                step(1, () -> {
                    if (at == 2 && from.equals("right")) {
                        float[] shown = com.omori.omorimod.client.SadClient.shownForTests(mc.player);
                        float[] hold = shown == null ? null : com.omori.omorimod.client.SadMotion.holdForTests(shown);
                        LOGGER.info("[OMORITEST] STABBING STANCE's stab, in: {} pixels of its handle inside its fist; its blade begins {} outside its arm, the worst of it {} inside; "
                                        + "its blade goes {} down, {} forward", hold == null ? "-" : hold[16], hold == null ? "-" : hold[17], hold == null ? "-" : hold[15],
                                hold == null ? "-" : hold[10], hold == null ? "-" : -hold[11]);
                        check("its stab, driven in: its handle still through its fist, its blade beginning a pixel or more out of it, none of it inside its arm; its point down "
                                        + "and forward",
                                hold != null && hold[16] >= 2.2F && hold[17] >= 1.2F && hold[17] < 2.5F && hold[15] <= 0.01F && hold[10] > 0.6F && hold[11] < 0);
                    }
                    screenshot("omoritest_sad_grip_stab_" + from + "_" + at + ".png");
                });
            }
        }
        step(6, own);
        serverCheck(2, "(STABBING STANCE over)", player -> {
            com.omori.omorimod.followup.SadFollowUps.expireForTests(player);
            return true;
        });
        step(10, () -> {
        });

        // JUICE lying on the Vast Forest's ground (the user's: "las gotas de juice del suelo se renderizan por debajo de cosas
        // como el suelo del vast forest"): seen on it, not painted over by it.
        section("sad.ground");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s sad", noDrops, "effect clear @s", "gamemode creative");
        commands(30, forestTp(92, 30, 30, 1, 180, 20));
        until(400, "(the Vast Forest there to be seen)", () -> mc.screen == null && mc.level != null && mc.level.dimension() == Headspace.LEVEL);
        step(60, () -> {
        });
        Vec3[] lies = new Vec3[3];
        // (What is seen in the middle of the screen from straight over each of three places on its ground: with nothing there,
        // with a drop there drawn as they were, and drawn as they are now.)
        float[][][] colours = new float[3][3][];
        String[] ways = {"bare", "before", "now"};
        serverCheck(2, "(three places on the Vast Forest's ground, before its feet)", player -> {
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            for (int i = 0; i < 3; i++) {
                lies[i] = new Vec3(player.getX() + (i - 1) * 1.2, player.getY(), player.getZ() - 2.5);
            }
            return true;
        });
        for (int w = 0; w < ways.length; w++) {
            int which = w;
            String way = ways[w];
            if (way.equals("before")) {
                serverCheck(40, "(a drop of JUICE let fall on each: of one, of three and of five)", player -> {
                    for (int i = 0; i < 3; i++) {
                        com.omori.omorimod.juice.JuiceDropEntity.spawn(player.serverLevel(), lies[i].add(0, 0.6, 0), Vec3.ZERO, 1 + 2 * i, player.getUUID());
                    }
                    return true;
                });
                serverCheck(40, "...lying there, on it", player -> {
                    var drops = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.juice.JuiceDropEntity.class, player.getBoundingBox().inflate(8));
                    LOGGER.info("[OMORITEST] JUICE on the Vast Forest's ground: {} drops, at {} (the player's feet at {})", drops.size(),
                            drops.stream().map(drop -> drop.position().toString()).toList(), player.position());
                    return drops.size() == 3 && drops.stream().allMatch(drop -> drop.lain() > 0 && Math.abs(drop.getY() - player.getY()) < 0.3
                            && java.util.Arrays.stream(lies).anyMatch(place -> place.distanceTo(drop.position()) < 0.35));
                });
            }
            step(1, () -> {
                mc.options.hideGui = true;
                com.omori.omorimod.client.JuiceDropRenderer.atOnceForTests = way.equals("before");
                seen[1] = com.omori.omorimod.client.JuiceDropRenderer.drawnForTests()[0];
            });
            for (int i = 0; i < 3; i++) {
                int nth = i;
                step(1, () -> cameraAt(lies[nth].add(0, 1.3, 0.01), lies[nth]));
                step(4, () -> {
                    colours[which][nth] = middleColour(mc);
                    if (nth == 2) {
                        screenshot("omoritest_sad_ground_" + way + "_above.png");
                    }
                });
            }
            step(1, () -> cameraAt(lies[1].add(0.3, 1.1, 2.4), lies[1]));
            step(4, () -> screenshot("omoritest_sad_ground_" + way + "_seen.png"));
            if (which > 0) {
                step(1, () -> {
                    boolean drawn = com.omori.omorimod.client.JuiceDropRenderer.drawnForTests()[0] > seen[1];
                    float least = Float.MAX_VALUE, most = 0;
                    for (int i = 0; i < 3; i++) {
                        float[] c = colours[which][i], bare = colours[0][i];
                        float apart = Math.abs(c[0] - bare[0]) + Math.abs(c[1] - bare[1]) + Math.abs(c[2] - bare[2]);
                        least = Math.min(least, apart);
                        most = Math.max(most, apart);
                        LOGGER.info("[OMORITEST] JUICE on the Vast Forest's ground ({}), drop {}: where it is the screen is ({}, {}, {}); its ground alone was ({}, {}, {}): {} apart",
                                way, i, c[0], c[1], c[2], bare[0], bare[1], bare[2], apart);
                    }
                    if (way.equals("before")) {
                        check("drawn with the level's creatures, as they were: drawn, and painted over by the ground they lie on (where each is, the screen is as its ground alone was)",
                                drawn && most < 12);
                    } else {
                        check("drawn after the level's block entities, as they are now: each seen on the ground it lies on (where it is, the screen is JUICE's, not its ground's)",
                                drawn && least > 60);
                    }
                });
            }
        }
        step(1, () -> {
            com.omori.omorimod.client.JuiceDropRenderer.atOnceForTests = false;
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, noDrops, "gamemode survival", arena);
        step(20, own);

        // JUICE lying on the ground does not flicker against it (the user's: "el juice dropeado al suelo parece estar haciendo z
        // fighting con el propio suelo"): its underside lay in the very plane of the ground's top, and of two faces in one plane
        // the game shows now the one, now the other, in stripes, another way with every step of the camera. Not from right
        // by it: within a block of it the game still tells the two apart, by the few hundred-millionths of a block its sums
        // put between them, and the one or the other has all of it (looked at from a quarter of a block, as this did at
        // first, there was nothing to see). From where one who plays stands, it cannot. So, seen from there: its eyes' height
        // over the ground, two blocks and a half from it and five, the game's view at its narrowest (to see it as big as
        // may be); all of it held still (the game's ticks frozen); what is in the very middle of the screen, where it lies;
        // the camera in five places a hair apart (hundred-thousandths of a block: not a tenth of a pixel on the screen),
        // each drawn three ways: its underside in the ground's plane (as it was), a hair over it (as it is), and with none
        // (what is seen of an underside is what is other than that). In the ground's plane it is seen in more of a drop from
        // one place and in less from the next, what is drawn there other each time; a hair over it, in as much of it from
        // all five, the same to the pixel. On grass, and on the Vast Forest's ground (drawn another way:
        // client/HeadspaceAnchorRenderer).
        section("sad.fight");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null);
        Vec3[] fought = new Vec3[3];
        Vec3[] nudges = {Vec3.ZERO, new Vec3(0.00002, 0.00001, 0.00001), new Vec3(0.00007, 0.00003, 0.00005), new Vec3(-0.00005, 0.0001, 0.00002), new Vec3(0.00003, -0.00006, -0.00004)};
        String[] fightViews = {"near", "far"};
        double[] fightAway = {2.5, 5};
        int[] fovWas = {70};
        // (For each way of drawing, each drop, each view, each place of the camera: what was in its middle.)
        int[][][][][] frames = new int[3][3][2][nudges.length][];
        String[] grounds = {"grass", "forest"};
        for (int g = 0; g < grounds.length; g++) {
            String on = grounds[g];
            if (on.equals("grass")) {
                commands(1, "emotion @s sad", noDrops, clear, "effect clear @s", "gamemode creative", arena, "time set noon", "kill @e[type=item,distance=..160]");
                step(20, own);
            } else {
                commands(1, noDrops, "effect clear @s", "gamemode creative");
                commands(30, forestTp(92, 30, 30, 1, 180, 20));
                until(400, "(the Vast Forest there to be seen)", () -> mc.screen == null && mc.level != null && mc.level.dimension() == Headspace.LEVEL);
                step(60, () -> {
                });
            }
            serverCheck(2, "(a drop of JUICE let fall on three places of the " + on + " before its feet: of one, of three and of five)", player -> {
                JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
                for (int i = 0; i < 3; i++) {
                    fought[i] = on.equals("grass") ? new Vec3(1000.5 + (i - 1) * 1.5, -60, 1004.5) : new Vec3(player.getX() + (i - 1) * 1.2, player.getY(), player.getZ() - 2.5);
                    com.omori.omorimod.juice.JuiceDropEntity.spawn(player.serverLevel(), fought[i].add(0, 0.6, 0), Vec3.ZERO, 1 + 2 * i, player.getUUID());
                }
                return true;
            });
            serverCheck(40, "...lying there, on it", player -> {
                var drops = player.serverLevel().getEntitiesOfClass(com.omori.omorimod.juice.JuiceDropEntity.class, player.getBoundingBox().inflate(10));
                for (var drop : drops) {
                    for (int i = 0; i < 3; i++) {
                        if (fought[i].distanceTo(drop.position()) < 0.35) {
                            fought[i] = drop.position();
                        }
                    }
                }
                LOGGER.info("[OMORITEST] JUICE lying on the {}: {} drops, at {}", on, drops.size(), drops.stream().map(drop -> drop.position().toString()).toList());
                return drops.size() == 3 && drops.stream().allMatch(drop -> drop.lain() > 4 && java.util.Arrays.stream(fought).anyMatch(place -> place.distanceTo(drop.position()) < 0.01));
            });
            // (All of it still from here on: no tremble of a drop, no breath of its halo between one look and the next.)
            commands(1, "tick freeze");
            step(10, () -> {
                mc.options.hideGui = true;
                fovWas[0] = mc.options.fov().get();
                mc.options.fov().set(30);
            });
            // (The camera out of its player's eyes, and come to rest where it is put, before anything is looked at: the game
            // brings a camera's height down from its player's eyes' to what it is put on by halves, tick by tick, and how
            // wide it sees to another's: a look taken in the first of those ticks was from well over where it was put, and
            // each one after from a little lower. No hair's move, that: the first drop's looks, taken so, said nothing.)
            step(1, () -> cameraAt(fought[0].add(-1.8, 1.62, 1.8), fought[0]));
            step(40, () -> {
            });
            // (Three ways: its underside in the ground's plane, as it was; a hair over it, as it is; and none, to see beside each
            // of those what of it its underside is seen in.)
            for (int w = 0; w < 3; w++) {
                int which = w;
                String way = w == 0 ? "was" : w == 1 ? "now" : "bare";
                step(1, () -> {
                    com.omori.omorimod.client.JuiceDropRenderer.underForTests = which == 0 ? com.omori.omorimod.client.JuiceDropRenderer.UNDER_AS_WAS
                            : which == 2 ? com.omori.omorimod.client.JuiceDropRenderer.UNDER_NONE : 0;
                    seen[1] = com.omori.omorimod.client.JuiceDropRenderer.drawnForTests()[0];
                });
                for (int i = 0; i < 3; i++) {
                    int nth = i;
                    for (int v = 0; v < fightViews.length; v++) {
                        int view = v;
                        // (From its south, off to the side its player and the other two are not on: nothing between it and the
                        // camera. Where it lies, in the middle of the screen, the least of them is fifty pixels deep from two
                        // blocks and a half, sixteen from five: the square looked at is well inside each.)
                        double along = fightAway[v] * Math.sqrt(0.5);
                        Vec3 off = new Vec3(i == 0 ? -along : along, 1.62, along);
                        int half = v == 0 ? 12 : 6;
                        for (int n = 0; n < nudges.length; n++) {
                            int moved = n;
                            step(1, () -> cameraAt(fought[nth].add(off).add(nudges[moved]), fought[nth]));
                            step(3, () -> {
                                frames[which][nth][view][moved] = middlePixels(mc, half);
                                screenshot("omoritest_sad_fight_" + on + "_" + way + "_" + fightViews[view] + "_" + (1 + 2 * nth) + "_" + moved + ".png");
                            });
                        }
                    }
                }
                step(1, () -> check("(drops drawn, their underside " + (which == 0 ? "in the ground's plane, as they were" : which == 1 ? "a hair over it, as they are now" : "left out")
                        + ")", com.omori.omorimod.client.JuiceDropRenderer.drawnForTests()[0] > seen[1]));
            }
            step(1, () -> {
                float wasMost = 0, nowMost = 0, wasVaried = 0, nowVaried = 0, nowSeen = 0;
                for (int i = 0; i < 3; i++) {
                    for (int v = 0; v < 2; v++) {
                        float asWas = 0, asNow = 0, wasLeast = 1, wasMostSeen = 0, nowLeast = 1, nowMostSeen = 0;
                        for (int a = 0; a < nudges.length; a++) {
                            // (How much of its middle its underside is seen in: with it and with none, from the very same place.
                            // Not all of it even when it is drawn all over: its picture is clear in places.)
                            float sawWas = changed(frames[0][i][v][a], frames[2][i][v][a], 12), sawNow = changed(frames[1][i][v][a], frames[2][i][v][a], 12);
                            wasLeast = Math.min(wasLeast, sawWas);
                            wasMostSeen = Math.max(wasMostSeen, sawWas);
                            nowLeast = Math.min(nowLeast, sawNow);
                            nowMostSeen = Math.max(nowMostSeen, sawNow);
                            for (int b = a + 1; b < nudges.length; b++) {
                                asWas = Math.max(asWas, changed(frames[0][i][v][a], frames[0][i][v][b], 12));
                                asNow = Math.max(asNow, changed(frames[1][i][v][a], frames[1][i][v][b], 12));
                            }
                        }
                        wasMost = Math.max(wasMost, asWas);
                        nowMost = Math.max(nowMost, asNow);
                        wasVaried = Math.max(wasVaried, wasMostSeen - wasLeast);
                        nowVaried = Math.max(nowVaried, nowMostSeen - nowLeast);
                        nowSeen = Math.max(nowSeen, nowLeast);
                        LOGGER.info("[OMORITEST] JUICE lying on the {}, the drop of {} from {}: between two of the camera's five places, a hair apart, up to {} of its middle changed "
                                        + "with its underside in the ground's plane, {} with it a hair over; its underside was seen in {} to {} of its middle, is seen in {} to {}",
                                on, 1 + 2 * i, fightViews[v], asWas, asNow, wasLeast, wasMostSeen, nowLeast, nowMostSeen);
                    }
                }
                LOGGER.info("[OMORITEST] FIGHT;{};{};{};{};{};{}", on, wasMost, nowMost, wasVaried, nowVaried, nowSeen);
                check("on the " + on + ", as they were: its underside in the ground's own plane, seen in more of a drop from one place and in less of it from another a hair away, "
                        + "what is in its middle other with that hair's move of the camera (a flicker)", wasMost > 0.05F && wasVaried > 0.05F);
                check("on the " + on + ", as they are now: the same to the pixel, all but, with a hair's move of the camera (no flicker): from near and from further, each of the three",
                        nowMost < 0.03F);
                check("...its underside seen, a hair over the ground (a drop with its floor), and in as much of it from each of those places", nowSeen > 0.05F && nowVaried < 0.03F);
                com.omori.omorimod.client.JuiceDropRenderer.underForTests = 0;
                mc.options.fov().set(fovWas[0]);
            });
            commands(1, "tick unfreeze");
            step(5, () -> {
                cameraAt(null, null);
                mc.options.hideGui = false;
            });
        }
        commands(1, noDrops, "gamemode survival", arena);
        step(20, own);

        // What a follow-up takes, written by its bubble on its wheel, in its emotion's own colour; and the ENERGY there is not
        // said there any more (the user's: "la energia en el menu de skills tiene el texto en amarillo, haz que en su lugar tenga
        // el texto del mismo color que la emocion actual del jugador y quita el indicador de: energy --/-- ya que la energy ya se
        // muestra en otro sitio").
        section("sad.cost");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null);
        commands(1, arena, "effect clear @s", "time set noon");
        step(10, () -> {
            own.run();
            mc.player.setXRot(55);
        });
        int[][] emotionColours = {{0xFFFFFF}, {0xFFF07A}, {0xFFE552}, {0xFFD42E}, {0x8FBCFF}, {0x6F9BFF}, {0x5578F2}, {0xFF8A75}, {0xFF6450}, {0xF23D30}};
        String[] emotions = {"neutral", "happy", "ecstatic", "manic", "sad", "depressed", "miserable", "angry", "enraged", "furious"};
        for (int e = 0; e < emotions.length; e++) {
            String emotion = emotions[e];
            int colour = emotionColours[e][0];
            commands(1, "emotion @s " + emotion, "followup energy 10");
            step(6, () -> mc.setScreen(new SkillWheelScreen()));
            step(6, () -> {
                SkillWheelScreen wheel = (SkillWheelScreen) mc.screen;
                Emotion feels = EmotionUtil.get(mc.player);
                int[] drawn = wheel.costColoursForTests();
                var first = com.omori.omorimod.followup.FollowUp.of(feels)[0];
                int[] at = SkillWheelScreen.bubbleOffsetForTests(first);
                int cx = mc.screen.width / 2 + at[0], cy = mc.screen.height / 2 + at[1];
                int written = pixelsOf(mc, cx - 46, cy - 24 - 13, cx + 46, cy - 24 - 1, colour, 3);
                // (Where the ENERGY there is was said: down on the left, between its skills.)
                int ex = mc.screen.width / 2 - 92, ey = mc.screen.height / 2 + 47;
                int yellow = pixelsOf(mc, ex - 36, ey - 12, ex + 36, ey + 12, 0xF4D35E, 3), white = pixelsOf(mc, ex - 36, ey - 12, ex + 36, ey + 12, 0xFFFFFF, 3);
                LOGGER.info("[OMORITEST] wheel, {}: what its follow-ups take is written in {} {} {} (its emotion's: {}); {} of the screen's pixels by its first bubble are that; "
                                + "where its ENERGY was said: {} yellow, {} white", emotion, Integer.toHexString(drawn[0]), Integer.toHexString(drawn[1]), Integer.toHexString(drawn[2]),
                        Integer.toHexString(colour), written, yellow, white);
                check(emotion.toUpperCase(java.util.Locale.ROOT) + ": what each of its follow-ups takes is written in its emotion's own colour, and seen so on the screen",
                        feels.id().equals(emotion) && drawn[0] == (0xFF000000 | colour) && drawn[1] == drawn[0] && drawn[2] == drawn[0]
                                && SkillWheelScreen.costColour(feels, true, false) == drawn[0] && written > 12);
                check("...and the ENERGY there is is not said on its wheel any more (nothing written down on its left)", yellow == 0 && white == 0);
                screenshot("omoritest_sad_cost_" + emotion + ".png");
            });
            if (emotion.equals("sad") || emotion.equals("furious")) {
                // Without ENERGY enough: the same colour, dim (as its bubble is); the one ready: white.
                step(1, () -> mc.setScreen(null));
                commands(1, "followup energy 4");
                step(6, () -> mc.setScreen(new SkillWheelScreen()));
                step(6, () -> {
                    SkillWheelScreen wheel = (SkillWheelScreen) mc.screen;
                    Emotion feels = EmotionUtil.get(mc.player);
                    int[] drawn = wheel.costColoursForTests();
                    int dim = SkillWheelScreen.costColour(feels, false, false);
                    LOGGER.info("[OMORITEST] wheel, {} with 4 ENERGY: written in {} {} {} (dim: {})", emotion, Integer.toHexString(drawn[0]), Integer.toHexString(drawn[1]),
                            Integer.toHexString(drawn[2]), Integer.toHexString(dim));
                    check("..." + emotion.toUpperCase(java.util.Locale.ROOT) + " with 4 ENERGY: what takes 3 in its colour, what takes 6 and 10 in the same, dim",
                            drawn[0] == (0xFF000000 | colour) && drawn[1] == dim && drawn[2] == dim && dim != drawn[0]
                                    && (dim >> 16 & 255) < (colour >> 16 & 255) && SkillWheelScreen.costColour(feels, true, true) == 0xFFFFFFFF);
                    screenshot("omoritest_sad_cost_" + emotion + "_short.png");
                });
            }
            step(1, () -> mc.setScreen(null));
        }
        step(1, () -> {
            for (String language : new String[]{"en_us", "es_es"}) {
                try (var in = mc.getResourceManager().open(ResourceLocation.fromNamespaceAndPath("omori", "lang/" + language + ".json"));
                     var reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
                    var texts = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    check("its wheel's word for the ENERGY there is is gone (" + language + "); what a follow-up takes still has its own",
                            !texts.has("menu.omori.skills.followup.energy") && texts.has("menu.omori.skills.followup.cost"));
                } catch (java.io.IOException e) {
                    check("(reading " + language + ")", false);
                }
            }
        });
        commands(1, "emotion @s sad", "followup energy 10");
        step(2, own);

        // What a creature loses and gets, said over its head, begins over what else is drawn there (the user's: "haz que los
        // props numericos (curacion daño juice etc) aparezcan mas arriva si el jugador tiene effectos que se muestren encima de
        // su cabeza como juice leak o observed ya que si no se solapan en esos casos").
        section("sad.props");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s sad", clear, noDrops, "testplayer remove", arena, "effect clear @s", "time set noon", "kill @e[type=item,distance=..160]",
                "summon minecraft:husk 1000.5 -60 1003.5 {NoAI:1b," + still + "}");
        step(10, () -> {
            own.run();
            keysUp.run();
            mc.options.hideGui = true;
        });
        step(1, () -> cameraAt(new Vec3(1000.9, -58.0, 1000.7), new Vec3(1000.5, -56.95, 1003.5)));
        String[] over = {"none", "leak", "observed", "both"};
        // (Where its props begin, over where it stands: [what is over it][as they did, as they do].)
        float[][] begins = new float[over.length][2];
        float[] reaches = new float[over.length];
        for (int c = 0; c < over.length; c++) {
            int which = c;
            String what = over[c];
            boolean leak = what.equals("leak") || what.equals("both"), observed = what.equals("observed") || what.equals("both");
            serverCheck(3, "(a husk with " + (what.equals("none") ? "nothing" : what.equals("both") ? "JUICE LEAK's drop over OBSERVE's eye" : leak ? "JUICE LEAK's drop"
                    : "OBSERVE's eye") + " over its head)", player -> {
                Husk husk = angryHusk(player, 1000.5, 1003.5);
                if (husk == null) {
                    return false;
                }
                done[0] = husk;
                husk.removeAllEffects();
                husk.setHealth(husk.getMaxHealth());
                if (leak) {
                    com.omori.omorimod.effect.JuiceLeak.give(husk, player, 900);
                }
                if (observed) {
                    husk.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.omori.omorimod.effect.ModEffects.OBSERVED, 900, 0), player);
                }
                return true;
            });
            until(30, "(this client knows what is over it)", () -> {
                Husk husk = huskAhead(mc);
                return husk != null && com.omori.omorimod.client.JuiceLeakMarkers.shown(husk) == leak
                        && com.omori.omorimod.client.ObservedMarkers.isObserved(husk.getId()) == observed;
            });
            for (int way = 0; way < 2; way++) {
                int how = way;
                // (Whatever was said over it before is gone by now: a prop lasts a little over a second.)
                step(30, () -> com.omori.omorimod.client.EntityOverlays.overMarksForTests = how == 1);
                serverCheck(1, "(what it loses said over it)", player -> {
                    com.omori.omorimod.popup.Popups.showAround(done[0], com.omori.omorimod.popup.Popup.HP_DAMAGE, 37);
                    return true;
                });
                serverCheck(3, "(...what it gets)", player -> {
                    com.omori.omorimod.popup.Popups.showAround(done[0], com.omori.omorimod.popup.Popup.HP_HEAL, 12);
                    return true;
                });
                serverCheck(3, "(...and its JUICE)", player -> {
                    com.omori.omorimod.popup.Popups.showAround(done[0], com.omori.omorimod.popup.Popup.JUICE_DAMAGE, 5);
                    return true;
                });
                step(10, () -> {
                    float[] last = com.omori.omorimod.client.EntityOverlays.lastPropsForTests();
                    Husk husk = huskAhead(mc);
                    begins[which][how] = husk != null && last[0] == husk.getId() ? last[1] : Float.NaN;
                    if (how == 1) {
                        reaches[which] = last[2];
                    }
                    screenshot("omoritest_sad_props_" + what + (how == 0 ? "_before" : "_now") + ".png");
                });
            }
            step(1, () -> {
                Husk husk = huskAhead(mc);
                float head = husk == null ? 0 : husk.getBbHeight(), began = begins[which][0] - head, is = begins[which][1] - head;
                // (Over its head's top: its marks' own middle one block up, 1.45 with OBSERVE's eye under them; that eye's top 1.17.)
                float marks = what.equals("none") ? 0 : what.equals("leak") ? 1.0F + 0.24F : what.equals("observed") ? 1.17F : 1.45F + 0.24F;
                LOGGER.info("[OMORITEST] props over a husk with {} over its head: they began {} blocks over its head's top, now {} (what is over it reaches {}: its top at the least {})",
                        what, began, is, reaches[which], marks);
                if (what.equals("none")) {
                    check("nothing over its head: its props begin where they did, right over its HEART bar", Math.abs(is - began) < 0.001F && reaches[which] == 0);
                } else {
                    check((what.equals("both") ? "JUICE LEAK's drop over OBSERVE's eye" : leak ? "JUICE LEAK's drop" : "OBSERVE's eye")
                                    + " over its head: its props began in among it (under its top); now they begin over it",
                            began < marks && is >= marks && reaches[which] >= marks && is - reaches[which] < 0.15F);
                }
            });
        }
        step(1, () -> {
            com.omori.omorimod.client.EntityOverlays.overMarksForTests = true;
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        commands(1, clear, noDrops);
        step(5, own);

        section("sad.end");
        step(1, () -> {
            alongside = null;
            keysUp.run();
            com.omori.omorimod.client.KeysOff.offForTests = false;
            com.omori.omorimod.client.SadClient.wantForTests(-1);
            com.omori.omorimod.client.SadClient.ownAtForTests(Float.NaN);
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        commands(1, "testplayer remove", clear, noDrops, "kill @e[type=warden,distance=..160]", "kill @e[type=arrow,distance=..60]", "effect clear @s", "emotion @s neutral",
                "charm @s equip none", "gamerule naturalRegeneration true", "gamemode creative", arena);
        step(5, () -> noChat = false);
    }
}
