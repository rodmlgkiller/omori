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
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): an ANGRY
 * OMORI's follow-ups (CRIPPLING STAB, LACERATION, TERMINATE), BLEEDING, VULNERABLE.
 */
final class AngryTests {

    private AngryTests() {
    }

    // ---------------------------------------------------------------- an ANGRY OMORI's follow-ups

    /** What was taken of what was dealt to a husk or a test player: {what it was before VULNERABLE had its say, what it took}. */
    static final List<float[]> ANGRY_TAKEN = java.util.Collections.synchronizedList(new ArrayList<>());

    /** What was dealt to this world's own player: {as it came, as it was once what guards it had its say}. */
    static final List<float[]> ANGRY_GUARDED = java.util.Collections.synchronizedList(new ArrayList<>());

    static final java.util.Map<net.minecraft.world.entity.LivingEntity, Float> ANGRY_PRE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    static boolean angryListens;

    static void angryListen() {
        if (angryListens) {
            return;
        }
        angryListens = true;
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false, net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre.class, event -> {
            if (event.getEntity() instanceof Husk || event.getEntity() instanceof ServerPlayer other && other.isFakePlayer()) {
                ANGRY_PRE.put(event.getEntity(), event.getNewDamage());
            }
        });
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post.class, event -> {
            Float pre = ANGRY_PRE.remove(event.getEntity());
            if (pre != null) {
                ANGRY_TAKEN.add(new float[]{pre, event.getNewDamage()});
            }
        });
        bus.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false, net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player && !player.isFakePlayer()) {
                ANGRY_GUARDED.add(new float[]{event.getOriginalAmount(), event.getAmount()});
            }
        });
    }

    /** The husk of these tests nearest to that point (the server's own). */
    static Husk angryHusk(ServerPlayer player, double x, double z) {
        return player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(60), husk -> husk.getTags().contains("fu"))
                .stream().min(java.util.Comparator.comparingDouble(husk -> husk.distanceToSqr(x, husk.getY(), z))).orElse(null);
    }

    /** angry.vulnerable: the husk a case is about; how many times VULNERABLE had been used up by a hit as it began. */
    static Husk vulnerableHusk;

    static int vulnerableBroken;

    /** Of what has landed on the husks of these tests since ANGRY_TAKEN was cleared: {how many hits, how many of them half as much again}. */
    static int[] angryBoosted() {
        int hits = 0, boosted = 0;
        synchronized (ANGRY_TAKEN) {
            for (float[] took : ANGRY_TAKEN) {
                if (took[0] > 0) {
                    hits++;
                    boosted += Math.abs(took[1] / took[0] - 1.5F) < 0.002 ? 1 : 0;
                }
            }
        }
        return new int[]{hits, boosted};
    }

    /**
     * One of angry.vulnerable's: a husk before OMORI is made VULNERABLE and {@code begins} lands something of more than
     * one hit on it ({@code thenAfter} ticks on, {@code then}, if there is more to it). {@code midAfter} ticks in (0: not
     * looked at), some of its hits have landed, each half as much again, and it is VULNERABLE still; within {@code waits}
     * ticks it is over with the last of them ({@code leavesNew}: and VULNERABLE anew, what a CRIPPLING STAB leaves): all
     * its hits half as much again, {@code least} to {@code most} of them, and heard to break once.
     */
    static void vulnerableCase(Minecraft mc, String name, int midAfter, int waits, int least, int most, boolean leavesNew,
                                java.util.function.BiPredicate<ServerPlayer, Husk> begins, int thenAfter,
                                java.util.function.BiConsumer<ServerPlayer, Husk> then, String... before) {
        commands(1, before);
        step(10, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
        });
        serverCheck(4, "(" + name + ": a husk made VULNERABLE, and it begins)", player -> {
            // (The one just put there: the one before it, killed, is still falling.)
            vulnerableHusk = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(60), husk -> husk.getTags().contains("fu") && husk.isAlive())
                    .stream().min(java.util.Comparator.comparingDouble(husk -> husk.distanceToSqr(player))).orElse(null);
            if (vulnerableHusk == null) {
                return false;
            }
            vulnerableHusk.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.omori.omorimod.effect.ModEffects.VULNERABLE, 400, 0));
            vulnerableHusk.invulnerableTime = 0;
            ANGRY_TAKEN.clear();
            vulnerableBroken = com.omori.omorimod.effect.Vulnerable.brokenForTests();
            return begins.test(player, vulnerableHusk);
        });
        if (then != null) {
            serverCheck(thenAfter, "(" + name + ": ...and what sets its hits off)", player -> {
                vulnerableHusk.invulnerableTime = 0;
                then.accept(player, vulnerableHusk);
                return true;
            });
        }
        if (midAfter > 0) {
            serverCheck(midAfter, name + ": some of its hits have landed, each half as much again, and its target is VULNERABLE still (not over with the first)", player -> {
                int[] hits = angryBoosted();
                LOGGER.info("[OMORITEST] VULNERABLE, {}: {} ticks in, {} hits, {} of them half as much again; used up so far: {}", name, midAfter, hits[0], hits[1],
                        com.omori.omorimod.effect.Vulnerable.brokenForTests() - vulnerableBroken);
                return hits[0] >= 1 && hits[1] == hits[0] && vulnerableHusk.hasEffect(com.omori.omorimod.effect.ModEffects.VULNERABLE)
                        && com.omori.omorimod.effect.Vulnerable.brokenForTests() == vulnerableBroken && com.omori.omorimod.effect.Vulnerable.usingForTests(player);
            });
        }
        serverUntil(waits, name + ": over with the last of its hits: " + (leavesNew ? "what it found is used up (and it is VULNERABLE anew, for a minute)" : "VULNERABLE no more"), player -> {
            var has = vulnerableHusk.getEffect(com.omori.omorimod.effect.ModEffects.VULNERABLE);
            return com.omori.omorimod.effect.Vulnerable.brokenForTests() > vulnerableBroken && (leavesNew ? has != null && has.getDuration() > 1100 : has == null);
        });
        serverCheck(3, name + ": all its hits half as much again (" + least + (most > least ? " to " + most : "") + " of them), and VULNERABLE heard to break once", player -> {
            int[] hits = angryBoosted();
            LOGGER.info("[OMORITEST] VULNERABLE, {}: {} hits, {} of them half as much again; used up {} time(s)", name, hits[0], hits[1],
                    com.omori.omorimod.effect.Vulnerable.brokenForTests() - vulnerableBroken);
            return hits[0] >= least && hits[0] <= most && hits[1] == hits[0] && com.omori.omorimod.effect.Vulnerable.brokenForTests() == vulnerableBroken + 1;
        });
        serverUntil(400, "(" + name + ": over)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null
                && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null && com.omori.omorimod.followup.FollowUps.running(player) == null
                && com.omori.omorimod.skill.SkillTimers.busyTicks(player) == 0 && !com.omori.omorimod.effect.Vulnerable.usingForTests(player));
    }

    /**
     * An ANGRY OMORI's follow-ups (followup/AngryFollowUps; the user's: "ahora vamos a hacer las habilidades follow up de la
     * emocion angry enraged furious": CRIPPLING STAB, LACERATION, TERMINATE), each as its player would use it: chosen on its
     * wheel, its mouse clicked, on a flat place with husks and test players; what the server deals and to whom, and what its
     * client makes of it (what is seen, its screen, its camera).
     * <p>
     * Its parts, each of which runs by itself too: angry.wheel, angry.stab, angry.laceration (and BLEEDING), angry.terminate
     * (its charge, its lines, what it takes; its wrath kept; what it ends in, on a husk, a weak one and a test player).
     */
    static void sectionsAngry(Minecraft mc) {
        // (What is left of one's HEART each time it loses some to BLEEDING: the user's tenth of it, since 2026-11-27; fifteen
        // hundredths before.)
        // (Fifteen HEART at the most each time: bleeding.mostDamage.)
        final java.util.function.BiFunction<Float, Integer, Float> bled = (had, times) -> {
            float left = had;
            for (int i = 0; i < times; i++) {
                left -= Math.min(left * com.omori.omorimod.effect.Bleeding.SHARE, 15);
            }
            return left;
        };
        var attackAgain = com.omori.omorimod.followup.FollowUp.ATTACK_AGAIN;
        var cripplingStab = com.omori.omorimod.followup.FollowUp.CRIPPLING_STAB;
        var laceration = com.omori.omorimod.followup.FollowUp.LACERATION;
        var terminate = com.omori.omorimod.followup.FollowUp.TERMINATE;
        String still = "PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"fu\"],Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000},"
                + "{id:\"minecraft:generic.movement_speed\",base:0},{id:\"minecraft:generic.armor\",base:0}]";
        String weak = "PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"fu\"],Health:40f,attributes:[{id:\"minecraft:generic.max_health\",base:40},"
                + "{id:\"minecraft:generic.movement_speed\",base:0},{id:\"minecraft:generic.armor\",base:0}]";
        String arena = "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0";
        String clear = "kill @e[type=husk,distance=..160]";
        net.minecraft.world.entity.LivingEntity[] done = new net.minecraft.world.entity.LivingEntity[6];
        float[] heart = new float[10];
        int[] count = new int[10];
        Vec3[] was = {null, null};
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

        section("angry.setup");
        step(1, () -> {
            SceneScreen.speed = 1;
            alongside = null;
        });
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "effect clear @s", "emotion @s angry", "charm @s equip none", "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife",
                "followup stage unlocked", "testplayer remove", arena, clear, "gamerule naturalRegeneration false",
                "execute in minecraft:overworld run fill 985 -61 990 1016 -61 1020 grass_block", "execute in minecraft:overworld run fill 985 -60 990 1016 -52 1020 air",
                "followup energy 10");
        step(20, () -> {
            own.run();
            mc.gui.getChat().clearMessages(false);
            noChat = true;
            com.omori.omorimod.client.KeysOff.offForTests = false;
        });
        serverCheck(2, "(an ANGRY OMORI with its follow-ups, in a fight: 10 ENERGY, its bar up)", player -> {
            happyListen();
            angryListen();
            player.setHealth(player.getMaxHealth());
            return EmotionUtil.get(player) == Emotion.ANGRY && com.omori.omorimod.followup.FollowUps.unlocked(player) && OmoriBattle.energy(player) == 10
                    && com.omori.omorimod.followup.FollowUps.barShown(player);
        });

        // Its wheel: the three bubbles are other follow-ups while it is ANGRY, ENRAGED or FURIOUS, in that emotion's own colours.
        section("angry.wheel");
        commands(1, "emotion @s angry", "followup energy 10", arena);
        step(8, () -> mc.setScreen(new SkillWheelScreen()));
        step(5, () -> {
            var has = com.omori.omorimod.followup.FollowUp.of(EmotionUtil.get(mc.player));
            check("ANGRY: its wheel's follow-ups are CRIPPLING STAB, LACERATION and TERMINATE, in ATTACK AGAIN's, TRIP's and FINAL STRIKE's places, for 3, 6 and 10 ENERGY",
                    EmotionUtil.get(mc.player) == Emotion.ANGRY && has.length == 3 && has[0] == cripplingStab && has[1] == laceration && has[2] == terminate
                            && cripplingStab.slot() == 0 && laceration.slot() == 1 && terminate.slot() == 2 && cripplingStab.energy(mc.player) == 3
                            && laceration.energy(mc.player) == 6 && terminate.energy(mc.player) == 10 && SkillWheelScreen.unusable(cripplingStab) == null
                            && SkillWheelScreen.unusable(laceration) == null && SkillWheelScreen.unusable(terminate) == null);
        });
        step(3, () -> screenshot("omoritest_angry_wheel_angry.png"));
        for (var one : new com.omori.omorimod.followup.FollowUp[]{cripplingStab, laceration, terminate}) {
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
                screenshot("omoritest_angry_wheel_" + one.id() + ".png");
            });
        }
        step(1, () -> {
            for (String language : new String[]{"en_us", "es_es"}) {
                try (var in = mc.getResourceManager().open(ResourceLocation.fromNamespaceAndPath("omori", "lang/" + language + ".json"));
                     var reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
                    var texts = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    for (var one : new com.omori.omorimod.followup.FollowUp[]{cripplingStab, laceration, terminate}) {
                        String tells = texts.get("followup.omori." + one.id() + ".description").getAsString();
                        var lines = mc.font.split(Component.literal(tells).withStyle(style -> style.withFont(com.omori.omorimod.client.OmoriFont.MENU_ID)), 288);
                        LOGGER.info("[OMORITEST] {}'s bubble tells ({}): {} lines, the widest {}: {}", one.id(), language, lines.size(),
                                lines.stream().mapToInt(mc.font::width).max().orElse(0), tells);
                        check("what " + one.id().toUpperCase(java.util.Locale.ROOT) + "'s bubble tells it does (" + language + ") fits two lines of its box",
                                lines.size() <= 2 && texts.has("followup.omori." + one.id()));
                    }
                    check("BLEEDING and its wrath have their words (" + language + ")", texts.has("effect.omori.bleeding") && texts.has("gui.omori.wrath"));
                } catch (java.io.IOException e) {
                    check("(reading " + language + ")", false);
                }
            }
            for (Emotion feels : new Emotion[]{Emotion.ANGRY, Emotion.ENRAGED, Emotion.FURIOUS}) {
                for (var one : new com.omori.omorimod.followup.FollowUp[]{cripplingStab, laceration, terminate}) {
                    ResourceLocation picture = ResourceLocation.fromNamespaceAndPath("omori", "textures/gui/followup/" + one.id() + "_" + feels.id() + ".png");
                    check(one.id() + "'s bubble in " + feels.id().toUpperCase(java.util.Locale.ROOT) + "'s colours is there", mc.getResourceManager().getResource(picture).isPresent());
                }
            }
        });
        for (String emotion : new String[]{"enraged", "furious", "neutral", "happy"}) {
            commands(1, "emotion @s " + emotion);
            step(8, () -> {
                Emotion feels = EmotionUtil.get(mc.player);
                var has = com.omori.omorimod.followup.FollowUp.of(feels);
                boolean angry = feels.family() == Emotion.ANGRY;
                check(emotion.toUpperCase(java.util.Locale.ROOT) + ": " + (angry ? "the same three, in its own colours" : "not these three: its own"),
                        feels.id().equals(emotion) && (has[0] == cripplingStab && has[1] == laceration && has[2] == terminate) == angry
                                // (The others' sets as ever: NEUTRAL's, HAPPY's.)
                                && (angry || has[0] == (feels.family() == Emotion.HAPPY ? com.omori.omorimod.followup.FollowUp.SPRINT : attackAgain)
                                && has[1] == (feels.family() == Emotion.HAPPY ? com.omori.omorimod.followup.FollowUp.TRICKSHOT : com.omori.omorimod.followup.FollowUp.TRIP)
                                && has[2] == (feels.family() == Emotion.HAPPY ? com.omori.omorimod.followup.FollowUp.FRENZY : com.omori.omorimod.followup.FollowUp.FINAL_STRIKE)));
                screenshot("omoritest_angry_wheel_" + emotion + ".png");
            });
        }
        step(1, () -> mc.setScreen(null));
        commands(1, "emotion @s angry", "followup energy 10");
        serverCheck(6, "ANGRY: ATTACK AGAIN can't be chosen (not its own now); CRIPPLING STAB can: ready, nothing taken yet", player -> {
            com.omori.omorimod.followup.FollowUps.choose(player, attackAgain);
            boolean none = com.omori.omorimod.followup.FollowUps.armed(player) == null;
            com.omori.omorimod.followup.FollowUps.choose(player, cripplingStab);
            return none && com.omori.omorimod.followup.FollowUps.armed(player) == cripplingStab && OmoriBattle.energy(player) == 10
                    && com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null;
        });
        commands(1, "emotion @s neutral");
        serverUntil(10, "...NEUTRAL now: what it had ready is put away by itself; LACERATION and TERMINATE can't be chosen", player -> {
            if (com.omori.omorimod.followup.FollowUps.armed(player) != null) {
                return false;
            }
            com.omori.omorimod.followup.FollowUps.choose(player, laceration);
            com.omori.omorimod.followup.FollowUps.choose(player, terminate);
            return com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null && OmoriBattle.energy(player) == 10;
        });
        commands(1, "emotion @s angry");

        // CRIPPLING STAB (the user's: "al activarse el proximo ataque cuerpo a cuerpo que haga omori hara un x3 de daño despues de
        // golpear al objetivo con una muy veloz animacion de stab con particulas ademas de aplicar el efecto vulnerable durante 60
        // segundos").
        section("angry.stab");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null
                && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s angry", clear, "testplayer remove", arena, "effect clear @s", "followup energy 10",
                "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(10, own);
        step(2, () -> mc.setScreen(new SkillWheelScreen()));
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + cripplingStab.slot()));
        serverUntil(20, "CRIPPLING STAB chosen on its wheel: ready, as ATTACK AGAIN is (nothing taken yet)", player ->
                com.omori.omorimod.followup.FollowUps.armed(player) == cripplingStab && OmoriBattle.energy(player) == 10);
        step(4, () -> screenshot("omoritest_angry_stab_ready.png"));
        step(1, () -> {
            cameraAt(new Vec3(1004.2, -58.7, 1001.7), new Vec3(1000.5, -59.0, 1001.7));
            mc.options.hideGui = true;
            count[0] = com.omori.omorimod.client.AngryClient.sprayedForTests();
        });
        serverCheck(8, "its knife hit lands on a husk: its stab follows it (3 ENERGY taken; no longer ready)", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.6);
            heart[0] = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            HAPPY_DEALT.clear();
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            return com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == cripplingStab && OmoriBattle.energy(player) == 7
                    && com.omori.omorimod.followup.FollowUps.armed(player) == null;
        });
        for (int at : new int[]{1, 2, 3, 4, 6, 9}) {
            until(40, "(" + at + " ticks into its stab)", () -> com.omori.omorimod.client.AngryClient.timeForTests(mc.player) >= at
                    || com.omori.omorimod.client.AngryClient.timeForTests(mc.player) < 0);
            step(1, () -> screenshot("omoritest_angry_stab_" + at + ".png"));
        }
        serverUntil(60, "its stab: over", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null);
        serverCheck(2, "its stab dealt 3 knife hits' worth, a skill's hit; the husk is VULNERABLE for a minute", player -> {
            float[] stab = null;
            synchronized (HAPPY_DEALT) {
                for (float[] dealt : HAPPY_DEALT) {
                    stab = dealt[1] == 0 ? dealt : stab;
                }
            }
            var effect = done[0].getEffect(com.omori.omorimod.effect.ModEffects.VULNERABLE);
            LOGGER.info("[OMORITEST] CRIPPLING STAB: a knife hit {}, its stab {} (x{}); VULNERABLE for {} ticks more", heart[0], stab == null ? "none" : stab[0],
                    stab == null ? 0 : stab[0] / heart[0], effect == null ? -1 : effect.getDuration());
            return stab != null && Math.abs(stab[0] - heart[0] * 3) < 0.01 && effect != null && effect.getDuration() > 1100 && effect.getDuration() <= 1200;
        });
        step(2, () -> check("as this client saw it: blood thrown out of whom it stabbed",
                com.omori.omorimod.client.AngryClient.sprayedForTests() > count[0] && com.omori.omorimod.client.BloodParticle.madeForTests() > 0));
        // VULNERABLE's heart over it, for an omori player (the user's: "a demas del corazon que has puesto para el sangrado otro
        // que indique que la entidad tiene el efecto vulnerable como el que aplica crippling stab"): broken in two; beside
        // BLEEDING's, where it bleeds too; and seen to break as the hit it was waiting for lands.
        step(1, () -> {
            if (mc.level.getEntity(done[0].getId()) instanceof net.minecraft.world.entity.LivingEntity living) {
                cameraAt(living.position().add(2.0, 2.5, -2.0), living.position().add(0, 2.7, 0));
            }
            count[6] = com.omori.omorimod.client.VulnerableMarkers.drawnForTests();
        });
        step(5, () -> {
            int left = com.omori.omorimod.client.VulnerableMarkers.leftForTests(done[0].getId());
            LOGGER.info("[OMORITEST] VULNERABLE's heart: drawn {} times in 5 ticks; the husk known to be VULNERABLE for {} ticks more",
                    com.omori.omorimod.client.VulnerableMarkers.drawnForTests() - count[6], left);
            check("an omori player sees VULNERABLE's heart over whom its stab left so (this client knows for how long), and no BLEEDING's: it does not bleed",
                    left > 1100 && left <= 1200 && mc.level.getEntity(done[0].getId()) instanceof net.minecraft.world.entity.LivingEntity living
                            && com.omori.omorimod.client.VulnerableMarkers.shown(living) && !com.omori.omorimod.client.BleedingMarkers.shown(living)
                            && com.omori.omorimod.client.VulnerableMarkers.drawnForTests() > count[6]);
            screenshot("omoritest_angry_vulnerable_heart_1.png");
        });
        step(5, () -> screenshot("omoritest_angry_vulnerable_heart_2.png"));
        commands(1, "effect give @e[type=husk,distance=..40] omori:bleeding 30");
        step(6, () -> {
            check("...bleeding too: both hearts over it, BLEEDING's and VULNERABLE's, side by side",
                    mc.level.getEntity(done[0].getId()) instanceof net.minecraft.world.entity.LivingEntity living
                            && com.omori.omorimod.client.VulnerableMarkers.shown(living) && com.omori.omorimod.client.BleedingMarkers.shown(living));
            screenshot("omoritest_angry_vulnerable_heart_both_1.png");
        });
        step(5, () -> {
            screenshot("omoritest_angry_vulnerable_heart_both_2.png");
            count[7] = com.omori.omorimod.client.VulnerableMarkers.brokeForTests();
        });
        serverCheck(8, "its next knife hit on it lands half as much again, and VULNERABLE is used up", player -> {
            ANGRY_TAKEN.clear();
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            float[] took = ANGRY_TAKEN.isEmpty() ? null : ANGRY_TAKEN.get(ANGRY_TAKEN.size() - 1);
            LOGGER.info("[OMORITEST] VULNERABLE: a knife hit of {} landed as {}", took == null ? "none" : took[0], took == null ? "none" : took[1]);
            return took != null && Math.abs(took[1] / took[0] - 1.5F) < 0.001 && !done[0].hasEffect(com.omori.omorimod.effect.ModEffects.VULNERABLE);
        });
        step(2, () -> {
            check("...and its heart is seen to break: gone from over it (BLEEDING's is still there)",
                    com.omori.omorimod.client.VulnerableMarkers.brokeForTests() == count[7] + 1 && !com.omori.omorimod.client.VulnerableMarkers.vulnerable(done[0].getId())
                            && com.omori.omorimod.client.BleedingMarkers.bleeds(done[0].getId()));
            screenshot("omoritest_angry_vulnerable_heart_breaks_1.png");
        });
        step(3, () -> screenshot("omoritest_angry_vulnerable_heart_breaks_2.png"));
        step(8, () -> screenshot("omoritest_angry_vulnerable_heart_gone.png"));
        serverCheck(14, "...and the one after that as ever", player -> {
            ANGRY_TAKEN.clear();
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            float[] took = ANGRY_TAKEN.isEmpty() ? null : ANGRY_TAKEN.get(ANGRY_TAKEN.size() - 1);
            return took != null && Math.abs(took[1] / took[0] - 1) < 0.001;
        });
        // Through its own eyes (the user's: "al hacer un golpe con la skill 1 se vera en primera persona el movimiento de apuñalada
        // con el brazo y el cuchillo"): its knife arm before them, from its hit until its knife is back in its hand.
        commands(1, clear, arena, "followup energy 10", "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(10, own);
        serverCheck(4, "(CRIPPLING STAB ready again, a husk before it)", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.6);
            com.omori.omorimod.followup.FollowUps.choose(player, cripplingStab);
            return done[0] != null && com.omori.omorimod.followup.FollowUps.armed(player) == cripplingStab;
        });
        step(3, () -> {
            count[6] = com.omori.omorimod.client.AngryClient.ownDrawnForTests();
            screenshot("omoritest_angry_stab_own_0.png");
            // (How far out before it its fist gets, and with its knife in it: every tick of it.)
            heart[8] = heart[9] = 0;
            alongside = () -> {
                float[] last = com.omori.omorimod.client.AngryClient.ownLastForTests();
                if (last != null && last[0] == com.omori.omorimod.network.AngryActPayload.STAB && com.omori.omorimod.client.AngryClient.ownDrawnForTests() > count[6]) {
                    heart[8] = Math.max(heart[8], last[4]);
                    heart[9] = Math.max(heart[9], last[5]);
                }
            };
        });
        serverCheck(2, "(its knife hit lands on it)", player -> {
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            return com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == cripplingStab;
        });
        for (int at : new int[]{1, 3, 6, 10}) {
            until(40, "(" + at + " ticks into its stab, through its own eyes)", () -> com.omori.omorimod.client.AngryClient.timeForTests(mc.player) >= at
                    || com.omori.omorimod.client.AngryClient.timeForTests(mc.player) < 0);
            step(1, () -> screenshot("omoritest_angry_stab_own_" + at + ".png"));
        }
        serverUntil(60, "(over)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null);
        // (Its client is done with it a frame or two after its server.)
        until(20, "(...for its client too)", () -> com.omori.omorimod.client.AngryClient.timeForTests(mc.player) < 0);
        step(1, () -> {
            alongside = null;
            LOGGER.info("[OMORITEST] CRIPPLING STAB, through its own eyes: its arm drawn {} times; its fist as far as {} blocks out before it",
                    com.omori.omorimod.client.AngryClient.ownDrawnForTests() - count[6], heart[8]);
            check("through its own eyes: its knife arm before them, its knife in its fist, driven out at arm's length",
                    com.omori.omorimod.client.AngryClient.ownDrawnForTests() > count[6] + 5 && heart[9] == 1 && heart[8] > 0.8F);
            count[7] = com.omori.omorimod.client.AngryClient.ownDrawnForTests();
        });
        step(8, () -> {
            check("...its stab over: its own arm no longer drawn there (its knife held out as ever)", com.omori.omorimod.client.AngryClient.ownDrawnForTests() == count[7]);
            screenshot("omoritest_angry_stab_own_after.png");
        });
        // (Each moment of it, held still to be looked at: as if it were stabbing all that time.)
        step(1, () -> com.omori.omorimod.client.AngryClient.showForTests(mc.player, done[0].getId(), com.omori.omorimod.network.AngryActPayload.STAB, 900, 0));
        for (float at : new float[]{0, 0.9F, 1.4F, 1.7F, 2.1F, 2.4F, 2.7F, 3, 4.5F, 6.5F, 8.5F, 10.5F, 12.5F, 13.5F, 14.5F}) {
            step(2, () -> com.omori.omorimod.client.AngryClient.ownAtForTests(at));
            step(2, () -> screenshot("omoritest_angry_stab_frame_" + String.format(java.util.Locale.ROOT, "%04.1f", at) + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.AngryClient.ownAtForTests(Float.NaN);
            com.omori.omorimod.client.AngryClient.showForTests(mc.player, -1, com.omori.omorimod.network.AngryActPayload.NONE, 0, 0);
        });
        step(8, () -> {
        });

        // LACERATION (the user's: "al usarse durante 0.5 segundo omori contrae su brazo hacia el lado izquierdo para hacer un potente
        // y rapido corte horizontal de izquierda a derecha con el x4 del daño de un ataque normal en un area de 4x4 bloques delante de
        // omori (golpea en area), el efecto visual del ataque sera un slash con bordes ligeramente serrados ... las entidades golpeadas
        // por el ataque recibiran el efecto bleeding por 30 segundos que hara ... que cada 2 segundos pierda un 15% de su vida actual
        // ignorando encantamientos de proteccion y cualquier otra resistencia y salgan particulas de sangrado con gravedad").
        section("angry.laceration");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null
                && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        // (It looks along +z; its left is +x. Within its cut: one right before it, one far and to its left; without: one too far,
        // one too far to its left, one behind it.)
        commands(1, "emotion @s angry", clear, "testplayer remove", arena, "effect clear @s", "followup energy 10",
                "summon minecraft:husk 1000.5 -60 1002.5 {" + still + "}", "summon minecraft:husk 1002.2 -60 1004.0 {" + still + "}",
                "summon minecraft:husk 1000.5 -60 1005.4 {" + still + "}", "summon minecraft:husk 1003.9 -60 1002.0 {" + still + "}",
                "summon minecraft:husk 1000.5 -60 998.4 {" + still + "}");
        step(10, own);
        serverCheck(4, "(two husks within what it cuts through, three without; a test player in full netherite, Protection IV, within it too)", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.5);
            done[1] = angryHusk(player, 1002.2, 1004.0);
            done[2] = angryHusk(player, 1000.5, 1005.4);
            done[3] = angryHusk(player, 1003.9, 1002.0);
            done[4] = angryHusk(player, 1000.5, 998.4);
            done[5] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(999.3, -60, 1002.8), 180, 1024, true);
            heart[0] = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            HAPPY_DEALT.clear();
            boolean in = true;
            for (int i = 0; i < 6; i++) {
                in &= done[i] != null && com.omori.omorimod.followup.AngryFollowUps.lacerated(player, done[i]) == (i < 2 || i == 5);
            }
            return in;
        });
        step(6, () -> mc.setScreen(new SkillWheelScreen()));
        step(4, () -> {
            count[1] = com.omori.omorimod.client.LacerationSlash.shownForTests()[0];
            ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + laceration.slot());
        });
        until(20, "LACERATION chosen on its wheel: it begins at once (its arm drawn back)", () ->
                com.omori.omorimod.client.AngryClient.actForTests(mc.player) == com.omori.omorimod.network.AngryActPayload.LACERATE && mc.screen == null);
        step(1, () -> {
            cameraAt(new Vec3(1004.6, -56.6, 997.4), new Vec3(1000.6, -59.2, 1002.2));
            mc.options.hideGui = true;
        });
        for (int at : new int[]{4, 8, 10, 11, 12, 13, 15, 18}) {
            until(40, "(" + at + " ticks into its LACERATION)", () -> com.omori.omorimod.client.AngryClient.timeForTests(mc.player) >= at
                    || com.omori.omorimod.client.AngryClient.timeForTests(mc.player) < 0);
            step(1, () -> screenshot("omoritest_angry_laceration_" + at + ".png"));
        }
        serverUntil(60, "its LACERATION: over (6 ENERGY taken)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null && OmoriBattle.energy(player) == 4);
        serverCheck(1, "its cut landed on the three within it, 4 knife hits' worth each, a skill's hit; they bleed, for half a minute; the three without: nothing", player -> {
            int[] last = com.omori.omorimod.followup.AngryFollowUps.lastCutForTests(player);
            int fours = 0;
            synchronized (HAPPY_DEALT) {
                for (float[] dealt : HAPPY_DEALT) {
                    fours += dealt[1] == 0 && Math.abs(dealt[0] - heart[0] * 4) < 0.01 ? 1 : 0;
                }
            }
            boolean bleeds = true;
            for (int i = 0; i < 6; i++) {
                var effect = done[i].getEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
                boolean within = i < 2 || i == 5;
                bleeds &= within ? effect != null && effect.getDuration() > 540 && effect.getDuration() <= 600 : effect == null && done[i].getHealth() == done[i].getMaxHealth();
            }
            LOGGER.info("[OMORITEST] LACERATION: it cut {}; {} hits of 4 knife hits' worth ({}); the first husk has {} HEART left", last == null ? -1 : last[0], fours,
                    heart[0] * 4, done[0].getHealth());
            // (How much HEART each has as it begins to bleed; the test player: nothing more can hurt it from now, but for this.)
            heart[1] = done[0].getHealth();
            heart[2] = done[5].getHealth();
            done[5].addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 400, 4));
            return last != null && last[0] == 3 && fours == 3 && bleeds;
        });
        step(1, () -> {
            check("as this client saw it: its cut drawn before it, and blood out of those it cut",
                    com.omori.omorimod.client.LacerationSlash.shownForTests()[0] == count[1] + 1 && com.omori.omorimod.client.BloodParticle.madeForTests() > 0);
            count[6] = com.omori.omorimod.client.BleedingMarkers.drawnForTests();
        });
        // BLEEDING's heart over those that bleed, for an omori player (the user's: "los jugadores omori podran ver el corazon del
        // effecto de laceration en las entidades que tengan el efecto").
        step(4, () -> {
            boolean hearts = true;
            for (int i = 0; i < 6; i++) {
                boolean within = i < 2 || i == 5;
                int left = com.omori.omorimod.client.BleedingMarkers.leftForTests(done[i].getId());
                hearts &= within ? left > 540 && left <= 600 && mc.level.getEntity(done[i].getId()) instanceof net.minecraft.world.entity.LivingEntity living
                        && com.omori.omorimod.client.BleedingMarkers.shown(living) : left == 0;
            }
            LOGGER.info("[OMORITEST] BLEEDING's heart: drawn {} times in 4 ticks; the first husk known to bleed for {} ticks more",
                    com.omori.omorimod.client.BleedingMarkers.drawnForTests() - count[6], com.omori.omorimod.client.BleedingMarkers.leftForTests(done[0].getId()));
            check("an omori player sees BLEEDING's heart over the three that bleed (this client knows for how long), over none of the others",
                    hearts && com.omori.omorimod.client.BleedingMarkers.drawnForTests() > count[6]);
        });
        serverUntil(50, "two seconds on: each has lost a tenth of the HEART it had left (Bleeding.SHARE), 15 at most, the one in netherite with Protection IV and Resistance V the same", player -> {
            float[] husk = com.omori.omorimod.effect.Bleeding.bledForTests(done[0]), test = com.omori.omorimod.effect.Bleeding.bledForTests(done[5]);
            if (husk[0] < 1 || test[0] < 1) {
                return false;
            }
            LOGGER.info("[OMORITEST] BLEEDING: the husk had {} HEART, lost {}, has {}; the test player in netherite had {}, lost {}, has {}", heart[1], husk[1],
                    done[0].getHealth(), heart[2], test[1], done[5].getHealth());
            return Math.abs(husk[1] - Math.min(15, heart[1] * com.omori.omorimod.effect.Bleeding.SHARE)) < 0.01 && Math.abs(done[0].getHealth() - bled.apply(heart[1], 1)) < 0.01
                    && Math.abs(test[1] - Math.min(15, heart[2] * com.omori.omorimod.effect.Bleeding.SHARE)) < 0.01 && Math.abs(done[5].getHealth() - bled.apply(heart[2], 1)) < 0.01;
        });
        step(1, () -> {
            cameraAt(new Vec3(1003.4, -58.4, 1000.4), new Vec3(1000.9, -59.2, 1003.0));
            count[2] = com.omori.omorimod.client.BloodParticle.madeForTests();
        });
        serverCheck(1, "(a husk with hardly any HEART left, bleeding)", player -> {
            done[1].setHealth(0.2F);
            count[5] = (int) com.omori.omorimod.effect.Bleeding.bledForTests(done[1])[0];
            return true;
        });
        serverUntil(50, "two seconds more: a tenth again, of what each has left now", player -> {
            float[] husk = com.omori.omorimod.effect.Bleeding.bledForTests(done[0]);
            return husk[0] >= 2 && Math.abs(done[0].getHealth() - bled.apply(heart[1], 2)) < 0.01 && Math.abs(done[5].getHealth() - bled.apply(heart[2], 2)) < 0.01;
        });
        step(2, () -> screenshot("omoritest_angry_bleeding_1.png"));
        step(3, () -> screenshot("omoritest_angry_bleeding_2.png"));
        step(6, () -> {
            screenshot("omoritest_angry_bleeding_3.png");
            check("blood out of those that bleed, falling to the ground", com.omori.omorimod.client.BloodParticle.madeForTests() > count[2] + 10);
        });
        serverCheck(1, "the one with hardly any HEART left has lost a tenth of that, and lives: nobody dies of bleeding alone", player -> {
            int times = (int) com.omori.omorimod.effect.Bleeding.bledForTests(done[1])[0] - count[5];
            LOGGER.info("[OMORITEST] BLEEDING: with 0.2 HEART left, {} times on: {}", times, done[1].getHealth());
            return done[1].isAlive() && times >= 1 && Math.abs(done[1].getHealth() - bled.apply(0.2F, times)) < 0.001;
        });
        // BLEEDING's heart, near: a husk that bleeds, one that does not; and one that is no omori player sees none.
        step(1, () -> cameraAt(new Vec3(1001.7, -57.9, 1000.6), new Vec3(1000.6, -57.6, 1002.5)));
        step(5, () -> screenshot("omoritest_angry_bleeding_heart_1.png"));
        step(4, () -> screenshot("omoritest_angry_bleeding_heart_2.png"));
        step(4, () -> screenshot("omoritest_angry_bleeding_heart_3.png"));
        commands(1, "class @s none");
        until(40, "one that is no omori player sees no heart over those that bleed (they bleed all the same)", () ->
                mc.level.getEntity(done[0].getId()) instanceof net.minecraft.world.entity.LivingEntity living && com.omori.omorimod.client.BleedingMarkers.bleeds(living.getId())
                        && !com.omori.omorimod.client.BleedingMarkers.shown(living));
        step(3, () -> screenshot("omoritest_angry_bleeding_heart_none.png"));
        commands(1, "class @s omori", "gamemode survival", "emotion @s angry", "charm @s equip none", "omoriexp @s level 30", "omoriknife set shiny_knife",
                "followup stage unlocked", "followup energy 10");
        until(40, "...an omori player again: it does", () -> mc.level.getEntity(done[0].getId()) instanceof net.minecraft.world.entity.LivingEntity living
                && com.omori.omorimod.client.BleedingMarkers.shown(living));
        commands(1, "effect clear @e[type=husk,distance=..40]");
        until(40, "bleeding no more (its effect taken off it): no heart over it", () -> !com.omori.omorimod.client.BleedingMarkers.bleeds(done[0].getId()));
        // Seen through its own eyes (the user's: "se vera en primera persona el movimiento ... con el brazo y el cuchillo y igual con
        // laceration"): its knife arm brought across before them to its left, and its cut from there to its right.
        commands(1, "testplayer remove", "followup energy 10", arena);
        step(6, own);
        serverCheck(2, "(an omori player with its follow-ups still, ANGRY, its ENERGY whole)", player -> EmotionUtil.get(player) == Emotion.ANGRY
                && com.omori.omorimod.followup.FollowUps.unlocked(player) && OmoriBattle.energy(player) == 10);
        step(4, () -> mc.setScreen(new SkillWheelScreen()));
        step(4, () -> {
            count[6] = com.omori.omorimod.client.AngryClient.ownDrawnForTests();
            // (How far to its left its fist gets, and how far to its right after: every tick of it.)
            heart[8] = heart[9] = 0;
            alongside = () -> {
                float[] last = com.omori.omorimod.client.AngryClient.ownLastForTests();
                if (last != null && last[0] == com.omori.omorimod.network.AngryActPayload.LACERATE && last[5] == 1
                        && com.omori.omorimod.client.AngryClient.ownDrawnForTests() > count[6]) {
                    heart[8] = Math.min(heart[8], last[2]);
                    heart[9] = last[1] > com.omori.omorimod.followup.AngryFollowUps.LACERATION_CUTS ? Math.max(heart[9], last[2]) : heart[9];
                }
            };
            ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + laceration.slot());
        });
        for (int at : new int[]{3, 8, 11, 14, 20}) {
            until(40, "(" + at + " ticks into its LACERATION, through its own eyes)", () -> com.omori.omorimod.client.AngryClient.timeForTests(mc.player) >= at
                    || com.omori.omorimod.client.AngryClient.timeForTests(mc.player) < 0);
            step(1, () -> screenshot("omoritest_angry_laceration_own_" + at + ".png"));
        }
        serverUntil(60, "(over)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null);
        step(1, () -> {
            alongside = null;
            LOGGER.info("[OMORITEST] LACERATION, through its own eyes: its arm drawn {} times; its fist from {} blocks to its left to {} to its right",
                    com.omori.omorimod.client.AngryClient.ownDrawnForTests() - count[6], -heart[8], heart[9]);
            check("through its own eyes: its knife arm before them, its knife in its fist, drawn across to its left and cut out to its right",
                    com.omori.omorimod.client.AngryClient.ownDrawnForTests() > count[6] + 8 && heart[8] < -0.3F && heart[9] > 0.3F);
        });
        step(8, () -> screenshot("omoritest_angry_laceration_own_after.png"));
        // (Each moment of it, held still to be looked at.)
        step(1, () -> com.omori.omorimod.client.AngryClient.showForTests(mc.player, -1, com.omori.omorimod.network.AngryActPayload.LACERATE, 900, 0));
        for (float at : new float[]{0, 1.2F, 2.2F, 3.5F, 5, 8.7F, 9.2F, 9.5F, 9.8F, 10, 10.2F, 10.5F, 10.8F, 11.1F, 11.4F, 12, 14, 16, 18, 21, 23, 25}) {
            step(2, () -> com.omori.omorimod.client.AngryClient.ownAtForTests(at));
            step(2, () -> screenshot("omoritest_angry_laceration_frame_" + String.format(java.util.Locale.ROOT, "%04.1f", at) + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.AngryClient.ownAtForTests(Float.NaN);
            com.omori.omorimod.client.AngryClient.showForTests(mc.player, -1, com.omori.omorimod.network.AngryActPayload.NONE, 0, 0);
        });
        step(8, () -> {
        });

        // TERMINATE (the user's: its charge behind its arms, its heart and its lines, its "Wrath Damage multiplier"; its wrath
        // kept forty seconds; what it ends in on whom its knife hits first).
        section("angry.terminate");
        serverUntil(200, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null
                && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s angry", clear, "testplayer remove", arena, "effect clear @s", "followup energy 10",
                "summon minecraft:husk 1003.5 -60 1005.5 {" + still + "}");
        step(10, own);
        serverCheck(2, "(all its HEART)", player -> {
            player.setHealth(player.getMaxHealth());
            ANGRY_GUARDED.clear();
            return true;
        });
        step(4, () -> mc.setScreen(new SkillWheelScreen()));
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + terminate.slot()));
        serverUntil(20, "TERMINATE chosen on its wheel: behind its arms at once (10 ENERGY taken), its wrath x1", player ->
                com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 2 && OmoriBattle.energy(player) == 0
                        && com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player) == 1 && com.omori.omorimod.followup.AngryFollowUps.guarding(player));
        until(20, "...its own screen: its charge's (its heart, its wrath x1), its attack and use keys its lines' and its end's", () ->
                com.omori.omorimod.client.WrathGame.charging() && com.omori.omorimod.client.WrathGame.wrath() == 1
                        && com.omori.omorimod.client.AngryClient.actForTests(mc.player) == com.omori.omorimod.network.AngryActPayload.GUARD);
        step(1, () -> {
            // (When it is first seen ENRAGED, and FURIOUS, behind its arms: ticks into its charge.)
            heart[8] = heart[9] = -1;
            alongside = () -> {
                if (com.omori.omorimod.client.AngryClient.actForTests(mc.player) == com.omori.omorimod.network.AngryActPayload.GUARD) {
                    Emotion feels = EmotionUtil.get(mc.player);
                    float t = com.omori.omorimod.client.AngryClient.timeForTests(mc.player);
                    heart[8] = feels == Emotion.ENRAGED && heart[8] < 0 ? t : heart[8];
                    heart[9] = feels == Emotion.FURIOUS && heart[9] < 0 ? t : heart[9];
                }
            };
        });
        step(9, () -> {
            int unit = com.omori.omorimod.client.WrathGame.unitForTests();
            count[3] = unit;
            LOGGER.info("[OMORITEST] TERMINATE: its heart's pixel is {} of the window's ({} high); its screen's things at {}", unit, mc.getWindow().getHeight(),
                    mc.getWindow().getGuiScale());
            check("its heart is drawn by the window's own height: a pixel of it a hundred-and-eighth of that", unit == Math.max(3, Math.round(mc.getWindow().getHeight() / 108F)));
            screenshot("omoritest_angry_terminate_guard.png");
            was[0] = new Vec3(mc.options.guiScale().get(), 0, 0);
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
        });
        step(4, () -> {
            check("...the same with its screen's things at another size (" + mc.getWindow().getGuiScale() + ")", com.omori.omorimod.client.WrathGame.unitForTests() == count[3]
                    && mc.getWindow().getGuiScale() == 2);
            screenshot("omoritest_angry_terminate_guard_scale2.png");
            mc.options.guiScale().set((int) was[0].x);
            mc.resizeDisplay();
        });
        // Its lines (the user's: "tendran rango hasta salirse de la pantalla por ambas direcciones y en vez de acomularse solo saldra
        // una cuando la anterior sea fijada sin cooldown entre si ... la precision dara de entre 0.05 minimo a 0.4 maximo"): one at
        // a time; stopped right through its heart's middle, half way to its edge, well clear of it; and by a click as it comes.
        until(40, "a line has come, turning", () -> com.omori.omorimod.client.WrathGame.stateForTests()[2] >= 1);
        step(4, () -> {
            float[] state = com.omori.omorimod.client.WrathGame.stateForTests();
            check("one line, and no other while it turns (" + state[1] + " come, " + state[2] + " turning)", state[1] == 1 && state[2] == 1);
            screenshot("omoritest_angry_terminate_line_turning.png");
        });
        step(1, () -> {
            float added = com.omori.omorimod.client.WrathGame.stopForTests(0);
            float[] state = com.omori.omorimod.client.WrathGame.stateForTests();
            check("stopped right through its heart's middle: +0.4 (" + added + ")", Math.abs(added - 0.4F) < 0.002);
            check("...and the next one comes at once: one turning again (" + state[1] + " come, " + state[2] + " turning)", state[1] == 2 && state[2] == 1);
        });
        step(3, () -> screenshot("omoritest_angry_terminate_line_hit.png"));
        step(1, () -> {
            float added = com.omori.omorimod.client.WrathGame.stopForTests(0.5F);
            check("stopped half way from its middle to its edge: between the two (" + added + ")", Math.abs(added - 0.225F) < 0.015);
        });
        step(1, () -> {
            float added = com.omori.omorimod.client.WrathGame.stopForTests(2.2F);
            check("stopped well clear of its heart: nothing (" + added + ")", added == 0);
        });
        step(3, () -> screenshot("omoritest_angry_terminate_line_miss.png"));
        step(1, () -> {
            float[] before = com.omori.omorimod.client.WrathGame.stateForTests();
            com.omori.omorimod.client.WrathGame.clickForTests();
            float[] after = com.omori.omorimod.client.WrathGame.stateForTests();
            LOGGER.info("[OMORITEST] TERMINATE: a click as it came added {}", after[6]);
            check("a click stops the line that is turning, as it is: nothing, or 0.05 to 0.4; and the next one is there",
                    after[1] == before[1] + 1 && after[2] == 1 && (after[6] == 0 || after[6] >= 0.05F && after[6] <= 0.4F));
        });
        // (As many as its player stops: thirty more, clear of its heart, one after the other with nothing between them.)
        step(1, () -> {
            for (int i = 0; i < 30; i++) {
                com.omori.omorimod.client.WrathGame.stopForTests(2.2F);
            }
            float[] state = com.omori.omorimod.client.WrathGame.stateForTests();
            check("as many lines as its player stops, with nothing between them: thirty more at once (" + state[1] + " come by now), still one turning",
                    state[1] == 35 && state[2] == 1);
            heart[3] = state[3];
        });
        step(3, () -> screenshot("omoritest_angry_terminate_lines_many.png"));
        serverUntil(20, "the server's count of its wrath: what its lines added", player ->
                Math.abs(com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player) - (1 + heart[3])) < 0.002);
        // What it takes: less by three tenths, and its wrath grows by how much of its HEART that was.
        serverCheck(2, "hurt behind its arms: what would hurt it is seven tenths of that; its wrath grows by how much of all its HEART it took, a point for a fifth", player -> {
            float had = player.getHealth(), wrath = com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player);
            ANGRY_GUARDED.clear();
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().cactus(), 20);
            float took = had - player.getHealth(), grew = com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player) - wrath;
            float[] guarded = ANGRY_GUARDED.isEmpty() ? null : ANGRY_GUARDED.get(ANGRY_GUARDED.size() - 1);
            LOGGER.info("[OMORITEST] TERMINATE: 20 dealt to it came to {} past its guard; it took {} of its {} HEART; its wrath grew {}", guarded == null ? "none" : guarded[1],
                    took, player.getMaxHealth(), grew);
            heart[4] = grew;
            return guarded != null && Math.abs(guarded[1] / guarded[0] - 0.7F) < 0.001 && took > 0 && Math.abs(grew - took / player.getMaxHealth() * 5) < 0.002;
        });
        until(20, "...its own screen's count of it: its lines' and what it took", () ->
                Math.abs(com.omori.omorimod.client.WrathGame.wrath() - (1 + heart[3] + heart[4])) < 0.003);
        step(2, () -> screenshot("omoritest_angry_terminate_hurt.png"));
        step(1, () -> {
            check("behind its arms it hits nothing: its attack key is its lines'", com.omori.omorimod.client.WrathGame.charging());
            was[1] = mc.player.position();
            mc.options.keyUp.setDown(true);
        });
        step(10, () -> {
            mc.options.keyUp.setDown(false);
            check("...and it walks as it will (" + mc.player.position().distanceTo(was[1]) + " blocks in half a second)", mc.player.position().distanceTo(was[1]) > 0.8);
        });
        // Much wrath: its screen red, those near it outlined, all of it shaken; and as others see it.
        serverCheck(2, "(its wrath as if it were x4.5)", player -> com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player, 4.5F));
        until(40, "much wrath: its screen's count follows; those near it are outlined in red, bright", () -> {
            Husk near = huskAhead(mc);
            return Math.abs(com.omori.omorimod.client.WrathGame.wrath() - 4.5F) < 0.02 && near != null && com.omori.omorimod.client.AngryClient.glows(near)
                    && mc.shouldEntityAppearGlowing(near) && (near.getTeamColor() >> 16 & 255) > 200 && (near.getTeamColor() & 255) < 40;
        });
        step(6, () -> screenshot("omoritest_angry_terminate_wrath.png"));
        step(4, () -> screenshot("omoritest_angry_terminate_wrath_2.png"));
        step(1, () -> {
            cameraAt(new Vec3(mc.player.getX() + 2.2, -58.4, mc.player.getZ() + 2.6), mc.player.position().add(0, 1.2, 0));
            mc.options.hideGui = true;
        });
        step(6, () -> {
            float[] shown = com.omori.omorimod.client.AngryClient.wrathForTests(mc.player), eye = com.omori.omorimod.client.AngryEye.drawnForTests();
            LOGGER.info("[OMORITEST] TERMINATE, as others see it: {} of its wrath shows; the shadow over its eyes {} dark; lit eyes drawn so far {}", shown == null ? -1 : shown[0],
                    eye[3], eye[0]);
            check("as others see it: behind its arms, much of its wrath showing, a deep shadow over its eyes, no eye lit yet",
                    shown != null && shown[0] > 0.6F && eye[3] > 0.6F && eye[1] == 0 && com.omori.omorimod.client.AngryClient.shownForTests(mc.player) != null);
            screenshot("omoritest_angry_terminate_guard_seen.png");
        });
        step(4, () -> screenshot("omoritest_angry_terminate_guard_seen_2.png"));
        // Behind its arms it gets angrier (the user's: "al estar cargando con terminate cada 2 segundos si omori no esta en su
        // emocion maxima de rabia subira un nivel de emocion de rabia sin texto pero con el sonido como con frenzy").
        until(140, "behind its arms it gets angrier: seen ENRAGED, then FURIOUS", () -> heart[9] >= 0);
        step(1, () -> {
            alongside = null;
            LOGGER.info("[OMORITEST] TERMINATE: behind its arms, ENRAGED {} ticks in, FURIOUS {} ticks in", heart[8], heart[9]);
            check("...a stage every two seconds: ENRAGED two seconds in, FURIOUS four (" + heart[8] + ", " + heart[9] + " ticks)",
                    Math.abs(heart[8] - 40) <= 5 && Math.abs(heart[9] - 80) <= 5);
        });
        serverCheck(2, "...FURIOUS on the server too, and still behind its arms", player -> EmotionUtil.get(player) == Emotion.FURIOUS
                && com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 2);
        // Its use key: its charge over; its wrath kept, its eye lit.
        step(1, () -> com.omori.omorimod.client.WrathGame.releaseForTests());
        serverUntil(20, "its use key: its charge over, its wrath kept for forty seconds (shown as ready, with how long)", player ->
                com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 3 && Math.abs(com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player) - 4.5F) < 0.01
                        && !com.omori.omorimod.followup.AngryFollowUps.guarding(player));
        until(20, "...its own client: no charge any more, its wrath kept (x4.5), TERMINATE shown as ready with its time", () -> {
            float[] state = com.omori.omorimod.client.WrathGame.stateForTests();
            return state[0] == 0 && Math.abs(state[7] - 4.5F) < 0.01 && com.omori.omorimod.network.FollowUpStatePayload.armed() == terminate
                    && com.omori.omorimod.network.FollowUpStatePayload.armedLeftMs() > 30000;
        });
        for (int i = 0; i < 4; i++) {
            int shot = i;
            step(i == 0 ? 2 : 3, () -> screenshot("omoritest_angry_terminate_primed_seen_" + shot + ".png"));
        }
        step(2, () -> {
            float[] eye = com.omori.omorimod.client.AngryEye.drawnForTests();
            check("as others see it: out from behind its arms, its left eye lit", eye[0] > 0 && eye[1] == 1);
        });
        // Going about with its wrath kept: seen from before it, its eye's trail after it.
        step(1, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.options.hideGui = false;
            mc.options.keyLeft.setDown(true);
        });
        step(8, () -> screenshot("omoritest_angry_terminate_primed_trail.png"));
        step(3, () -> {
            float[] eye = com.omori.omorimod.client.AngryEye.drawnForTests();
            check("its lit eye leaves a trail where it has been", eye[2] >= 1);
            screenshot("omoritest_angry_terminate_primed_trail_2.png");
            mc.options.keyLeft.setDown(false);
        });
        step(4, own);
        step(6, () -> screenshot("omoritest_angry_terminate_primed_own.png"));
        // What it ends in: on a husk, through its own camera.
        commands(1, clear, arena, "summon minecraft:husk 1000.5 -60 1002.4 {" + still + "}");
        step(8, own);
        serverCheck(6, "its knife hit lands on a husk: what its TERMINATE ends in, on it (neither of them doing anything meanwhile)", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.4);
            heart[0] = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            heart[5] = com.omori.omorimod.skill.SkillEffects.afterArmorOf(player, done[0], heart[0] * 5 * 4.5F);
            was[0] = done[0].position();
            HAPPY_DEALT.clear();
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            return com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 4 && com.omori.omorimod.followup.FollowUps.held(player)
                    && done[0] instanceof net.minecraft.world.entity.Mob mob && mob.isNoAi();
        });
        serverCheck(1, "...nothing hurts OMORI meanwhile", player -> {
            float had = player.getHealth();
            player.invulnerableTime = 0;
            return !player.hurt(player.damageSources().cactus(), 5) && player.getHealth() == had;
        });
        step(1, () -> {
            count[4] = com.omori.omorimod.client.AngryClient.sprayedForTests();
            heart[6] = -99;
            alongside = () -> {
                Husk there = huskAhead(mc);
                if (there != null) {
                    heart[6] = Math.max(heart[6], (float) (there.getY() - was[0].y));
                }
            };
        });
        for (int at : new int[]{4, 8, 10, 13, 18, 24, 28, 32, 36, 39, 40, 42, 45, 50, 58}) {
            until(60, "(" + at + " ticks into it)", () -> com.omori.omorimod.client.AngryClient.timeForTests(mc.player) >= at
                    || com.omori.omorimod.client.AngryClient.timeForTests(mc.player) < 0);
            step(1, () -> {
                if (at == 13) {
                    check("seen from out of its head: its camera's own", com.omori.omorimod.client.AngryClient.cameraForTests());
                }
                screenshot("omoritest_angry_terminate_end_" + at + ".png");
            });
            if (at == 13) {
                // (The user's: "despues de la apuñalada aplicara el effecto de bleeding por 10 segudos x multiplicador de daño final".)
                serverCheck(1, "run through, it bleeds: ten seconds for each point of its wrath (x4.5: forty-five seconds)", player -> {
                    var bleeds = done[0].getEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
                    LOGGER.info("[OMORITEST] TERMINATE: its stab left the husk BLEEDING for {} ticks more", bleeds == null ? -1 : bleeds.getDuration());
                    return bleeds != null && bleeds.getDuration() > 880 && bleeds.getDuration() <= 900;
                });
            }
        }
        serverUntil(80, "it is over", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null);
        serverCheck(2, "what it dealt: 5 knife hits' worth times its wrath in all: a fifth of it as it went in, ten hundredths as it was turned, the rest as it was torn out;"
                + " none of them a MISS", player -> {
            List<Float> dealt = new ArrayList<>();
            synchronized (HAPPY_DEALT) {
                for (float[] one : HAPPY_DEALT) {
                    if (one[1] == 2) {
                        dealt.add(one[0]);
                    }
                }
            }
            float all = 0;
            for (float one : dealt) {
                all += one;
            }
            float[] last = com.omori.omorimod.followup.AngryFollowUps.lastEndForTests(player);
            LOGGER.info("[OMORITEST] TERMINATE: a knife hit {}, its wrath x4.5: {} in all ({} blows: {}); the server's own: {}", heart[0], all, dealt.size(), dealt,
                    java.util.Arrays.toString(last));
            boolean shares = dealt.size() == 12 && Math.abs(dealt.get(0) - heart[5] * 0.2F) < 0.02 && Math.abs(dealt.get(11) - heart[5] * 0.7F) < 0.05;
            for (int i = 1; i <= 10 && shares; i++) {
                shares = Math.abs(dealt.get(i) - heart[5] * 0.01F) < 0.01;
            }
            return shares && Math.abs(all - heart[5]) < 0.1 && Math.abs(heart[5] - heart[0] * 5 * 4.5F) < 0.1 && last != null && last[2] == 12 && last[3] == 1;
        });
        step(1, () -> {
            alongside = null;
            LOGGER.info("[OMORITEST] TERMINATE: torn out of it, the husk went {} blocks up", heart[6]);
            check("its last cut throws whom it is done to up: some three blocks", heart[6] > 2.4F && heart[6] < 4.5F);
            check("blood, every moment of it: far more of it as it is torn out", com.omori.omorimod.client.AngryClient.sprayedForTests() > count[4] + 200);
            check("its camera is its own again; nothing of its wrath left on its screen", !com.omori.omorimod.client.AngryClient.cameraForTests()
                    && com.omori.omorimod.client.WrathGame.stateForTests()[7] == 0 && com.omori.omorimod.client.WrathGame.wrath() == 1);
        });
        // On a weak one: it does not die of it before its last cut; its charge left to run its ten seconds first.
        commands(1, clear, arena, "followup energy 10", "summon minecraft:husk 1000.5 -60 1002.4 {" + weak + "}");
        step(8, own);
        serverCheck(4, "(TERMINATE again)", player -> {
            heart[7] = player.server.getTickCount();
            return com.omori.omorimod.followup.AngryFollowUps.beginForTests(player, terminate);
        });
        serverUntil(230, "left alone, its charge is over after ten seconds: its wrath kept (x1: no line stopped)", player -> {
            if (com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) != 3) {
                return false;
            }
            float took = player.server.getTickCount() - heart[7];
            LOGGER.info("[OMORITEST] TERMINATE: its charge, left alone, lasted {} ticks", took);
            return com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player) == 1 && took >= 199 && took <= 204;
        });
        step(1, () -> {
            cameraAt(new Vec3(1003.4, -58.9, 1000.2), new Vec3(1000.5, -59.0, 1001.6));
            mc.options.hideGui = true;
        });
        serverCheck(6, "its knife hit lands on a husk with 40 HEART, its wrath as if x3: run through, it lives on with the last of it", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.4);
            com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player, 3);
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            return com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 4;
        });
        for (int at : new int[]{7, 9, 11, 16, 23, 27, 31, 36, 38, 39, 41, 44}) {
            until(60, "(" + at + " ticks into it)", () -> com.omori.omorimod.client.AngryClient.timeForTests(mc.player) >= at
                    || com.omori.omorimod.client.AngryClient.timeForTests(mc.player) < 0);
            step(1, () -> {
                if (at == 31) {
                    Husk there = huskAhead(mc);
                    check("its knife in it and turned in it ten times: it has not died of it (" + (there == null ? "gone" : there.getHealth() + " HEART") + ")",
                            there != null && there.isAlive() && there.getHealth() <= 1.01F);
                }
                screenshot("omoritest_angry_terminate_side_" + at + ".png");
            });
        }
        serverUntil(80, "its last cut: that is what it dies of", player -> !done[0].isAlive());
        serverUntil(80, "(over)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null);
        // On a player: its own motion of it, and thrown up, down on its back after.
        commands(1, clear, arena, "followup energy 10");
        step(8, own);
        serverCheck(4, "(TERMINATE again, its charge let go of; a test player before it)", player -> {
            done[1] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1002.4), 180, 1024, false);
            boolean begun = com.omori.omorimod.followup.AngryFollowUps.beginForTests(player, terminate);
            com.omori.omorimod.followup.AngryFollowUps.releaseForTests(player);
            return begun && com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 3;
        });
        step(6, () -> {
            cameraAt(new Vec3(1003.5, -58.8, 1001.4), new Vec3(1000.5, -58.9, 1001.5));
            mc.options.hideGui = true;
        });
        serverCheck(4, "its knife hit lands on a player: done to it; it can do nothing meanwhile", player -> {
            done[1].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[1]);
            return com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 4 && done[1] instanceof ServerPlayer other
                    && com.omori.omorimod.followup.FollowUps.held(other);
        });
        until(20, "as this client sees that player: run through, in its own motion of it", () -> {
            var other = clientPlayerNamed(mc, "Test1");
            return other != null && com.omori.omorimod.client.AngryClient.actForTests(other) == com.omori.omorimod.network.AngryActPayload.EXECUTED;
        });
        for (int at : new int[]{7, 9, 10, 12, 18, 24, 28, 32, 37, 39, 41, 44, 48, 54, 62}) {
            until(60, "(" + at + " ticks into it)", () -> com.omori.omorimod.client.AngryClient.timeForTests(mc.player) >= at
                    || com.omori.omorimod.client.AngryClient.timeForTests(mc.player) < 0);
            step(1, () -> {
                if (at == 44) {
                    var other = clientPlayerNamed(mc, "Test1");
                    check("torn out of it: that player thrown up, in its motion of being thrown down from high", other != null
                            && com.omori.omorimod.client.FollowUpClient.actForTests(other) == com.omori.omorimod.network.FollowUpActPayload.DOWN_HIGH && other.getY() > -59.5);
                }
                screenshot("omoritest_angry_terminate_player_" + at + ".png");
            });
        }
        serverUntil(120, "(over; that player on its feet again)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null
                && done[1] instanceof ServerPlayer other && !com.omori.omorimod.followup.FollowUps.held(other));
        // Its wrath kept and never used: gone when its time is up.
        commands(1, "testplayer remove", arena, "followup energy 10");
        step(4, own);
        serverCheck(4, "(TERMINATE again, its charge let go of, its forty seconds as good as over)", player -> {
            boolean begun = com.omori.omorimod.followup.AngryFollowUps.beginForTests(player, terminate);
            com.omori.omorimod.followup.AngryFollowUps.releaseForTests(player);
            return begun && com.omori.omorimod.followup.AngryFollowUps.expireForTests(player);
        });
        serverUntil(20, "nobody hit in time: its wrath gone", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null);
        until(20, "...on its own screen too: nothing kept, nothing ready", () -> com.omori.omorimod.client.WrathGame.stateForTests()[7] == 0
                && com.omori.omorimod.network.FollowUpStatePayload.armed() == null && com.omori.omorimod.client.AngryClient.actForTests(mc.player) < 0);

        // VULNERABLE and what lands more than one hit (the user's: "que el effecto vulnerable no cuente los multihits de las mismas
        // skills y followups de omori como daños diferentes que lo desactiven, por ejemplo el terminate no se eliminaria el effecto
        // vulnerable con el primer golpe si no con el ultimo ya que es 1 sola habilidad aunque tenga muchos golpes, lo mismo con las
        // demas skills y followups de omori ademas añade un sonido de romperse cuando se gaste el effecto al recibir daño y no por
        // que se agote por tiempo"): each of them on a husk made VULNERABLE; and that it is heard to break, used up; unheard, worn off.
        section("angry.vulnerable");
        serverUntil(300, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null
                && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null && com.omori.omorimod.followup.FollowUps.running(player) == null);
        Object[] loadout = new Object[1];
        String near = "summon minecraft:husk 1000.5 -60 1002.4 {" + still + "}", far = "summon minecraft:husk 1000.5 -60 1012.5 {" + still + "}";
        var finalStrike = com.omori.omorimod.followup.FollowUp.FINAL_STRIKE;
        commands(1, "testplayer remove", "effect clear @s", "gamemode survival", "emotion @s angry");
        serverCheck(2, "(its skills kept as they are; HACK AWAY, RED HANDS and FINAL STRIKE in its slots meanwhile)", player -> {
            loadout[0] = SkillUtil.get(player);
            SkillUtil.grant(player, Skill.HACK_AWAY);
            SkillUtil.grant(player, Skill.RED_HANDS);
            SkillUtil.grant(player, Skill.FINAL_STRIKE);
            return SkillUtil.equip(player, 0, "hack_away") && SkillUtil.equip(player, 1, "red_hands") && SkillUtil.equip(player, 2, "final_strike");
        });
        vulnerableCase(mc, "a knife hit by itself", 0, 10, 1, 1, false, (player, husk) -> {
            fullSwing(player);
            player.attack(husk);
            return true;
        }, 0, null, clear, arena, near, "emotion @s angry", "followup energy 10");
        vulnerableCase(mc, "HACK AWAY", 12, 60, 3, 5, false, (player, husk) -> SkillUtil.cast(player, Skill.HACK_AWAY, List.<net.minecraft.world.entity.LivingEntity>of(husk)),
                0, null, clear, arena, near, "juice @s set 120");
        vulnerableCase(mc, "RED HANDS", 9, 40, 3, 4, false, (player, husk) -> SkillUtil.cast(player, Skill.RED_HANDS, List.<net.minecraft.world.entity.LivingEntity>of(husk)),
                0, null, clear, arena, near, "juice @s set 120");
        vulnerableCase(mc, "FINAL STRIKE (the skill)", 30, 120, 10, 14, false, (player, husk) -> SkillUtil.cast(player, Skill.FINAL_STRIKE, List.<net.minecraft.world.entity.LivingEntity>of(husk)),
                0, null, clear, arena, near, "juice @s set 120");
        vulnerableCase(mc, "ATTACK AGAIN", 8, 40, 2, 3, false, (player, husk) -> {
            boolean ready = com.omori.omorimod.followup.FollowUps.armForTests(player, attackAgain);
            fullSwing(player);
            player.attack(husk);
            return ready && com.omori.omorimod.followup.FollowUps.running(player) == attackAgain;
        }, 0, null, clear, arena, near, "emotion @s neutral", "followup energy 10");
        vulnerableCase(mc, "FINAL STRIKE (the follow-up)", 30, 170, 10, 14, false, (player, husk) -> {
            com.omori.omorimod.followup.FollowUps.finalStrikeForTests(player, husk);
            return com.omori.omorimod.followup.FollowUps.running(player) == finalStrike;
        }, 0, null, clear, arena, near, "emotion @s neutral", "followup energy 10");
        vulnerableCase(mc, "CRIPPLING STAB on one VULNERABLE already", 0, 30, 2, 2, true, (player, husk) -> {
            boolean ready = com.omori.omorimod.followup.FollowUps.armForTests(player, cripplingStab);
            fullSwing(player);
            player.attack(husk);
            return ready && com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == cripplingStab;
        }, 0, null, clear, arena, near, "emotion @s angry", "followup energy 10");
        vulnerableCase(mc, "TERMINATE", 20, 70, 13, 13, false, (player, husk) -> {
            boolean begun = com.omori.omorimod.followup.AngryFollowUps.beginForTests(player, terminate);
            com.omori.omorimod.followup.AngryFollowUps.releaseForTests(player);
            com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player, 2);
            fullSwing(player);
            player.attack(husk);
            return begun && com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 4;
        }, 0, null, clear, arena, near, "emotion @s angry", "followup energy 10");
        vulnerableCase(mc, "TRICKSHOT", 0, 300, 2, 2, false, (player, husk) -> {
            com.omori.omorimod.followup.HappyFollowUps.use(player, com.omori.omorimod.followup.FollowUp.TRICKSHOT, husk);
            return com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == com.omori.omorimod.followup.FollowUp.TRICKSHOT;
        }, 0, null, clear, arena, far, "emotion @s happy", "followup energy 10");
        vulnerableCase(mc, "FRENZY (its marks left alone: it slips)", 0, 260, 1, 4, false,
                (player, husk) -> com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, com.omori.omorimod.followup.FollowUp.FRENZY),
                20, (player, husk) -> {
                    fullSwing(player);
                    player.attack(husk);
                }, clear, arena, near, "emotion @s happy", "followup energy 10");
        // Worn off, or taken off it: gone unheard (nothing is used up).
        commands(1, clear, arena, near, "emotion @s angry");
        step(10, own);
        serverCheck(4, "(a husk VULNERABLE for a second, and nobody hits it)", player -> {
            vulnerableHusk = angryHusk(player, player.getX(), player.getZ());
            vulnerableBroken = com.omori.omorimod.effect.Vulnerable.brokenForTests();
            count[8] = com.omori.omorimod.client.VulnerableMarkers.brokeForTests();
            return vulnerableHusk != null && vulnerableHusk.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.omori.omorimod.effect.ModEffects.VULNERABLE, 20, 0));
        });
        serverUntil(40, "its time up: VULNERABLE no more, and nothing heard to break", player -> !vulnerableHusk.hasEffect(com.omori.omorimod.effect.ModEffects.VULNERABLE)
                && com.omori.omorimod.effect.Vulnerable.brokenForTests() == vulnerableBroken);
        step(3, () -> check("...nor seen to: its heart just gone from over it", com.omori.omorimod.client.VulnerableMarkers.brokeForTests() == count[8]
                && !com.omori.omorimod.client.VulnerableMarkers.vulnerable(vulnerableHusk.getId())));
        step(1, () -> {
            try (var in = mc.getResourceManager().open(ResourceLocation.fromNamespaceAndPath("omori", "sounds.json"));
                 var reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
                var sounds = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                check("its breaking has a sound of its own, with its words", sounds.has("vulnerable.break")
                        && mc.getSoundManager().getSoundEvent(ResourceLocation.fromNamespaceAndPath("omori", "vulnerable.break")) != null
                        && net.minecraft.client.resources.language.I18n.exists("subtitles.omori.vulnerable.break"));
            } catch (java.io.IOException e) {
                check("(reading sounds.json)", false);
            }
        });
        serverCheck(2, "(its skills as they were)", player -> {
            player.setData(com.omori.omorimod.ModAttachments.SKILLS, (com.omori.omorimod.skill.SkillData) loadout[0]);
            SkillUtil.sync(player);
            return SkillUtil.get(player).equals(loadout[0]);
        });

        section("angry.end");
        step(1, () -> {
            alongside = null;
            mc.options.keyUp.setDown(false);
            mc.options.keyLeft.setDown(false);
            com.omori.omorimod.client.KeysOff.offForTests = false;
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        commands(1, "testplayer remove", clear, "effect clear @s", "emotion @s neutral", "charm @s equip none", "gamerule naturalRegeneration true", "gamemode creative", arena);
        step(5, () -> noChat = false);
    }
}
