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
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): a HAPPY
 * OMORI's follow-ups (SPRINT, TRICKSHOT, FRENZY).
 */
final class HappyTests {

    private HappyTests() {
    }

    // ---------------------------------------------------------------- a HAPPY OMORI's follow-ups

    /**
     * What a HAPPY OMORI's follow-ups were dealt as on a husk or a test player, before anything is made of it: {how much, 0 a
     * skill's hit / 1 one that cannot MISS / 2 FRENZY's}.
     */
    static final List<float[]> HAPPY_DEALT = java.util.Collections.synchronizedList(new ArrayList<>());

    static boolean happyListens;

    static void happyListen() {
        if (happyListens) {
            return;
        }
        happyListens = true;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false,
                net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
                    var source = event.getSource();
                    int kind = source.is(com.omori.omorimod.skill.OmoriDamageTypes.SKILL_FRENZY) ? 2
                            : source.is(com.omori.omorimod.skill.OmoriDamageTypes.SKILL_CERTAIN) ? 1 : source.is(com.omori.omorimod.skill.OmoriDamageTypes.SKILL) ? 0 : -1;
                    if (kind >= 0 && (event.getEntity() instanceof Husk || event.getEntity() instanceof ServerPlayer other && other.isFakePlayer())) {
                        HAPPY_DEALT.add(new float[]{event.getOriginalAmount(), kind});
                    }
                });
    }

    /** The husk of these tests nearest to that player, however far along their track. */
    static Husk happyHusk(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(100), husk -> husk.getTags().contains("fu") && husk.isAlive())
                .stream().min(java.util.Comparator.comparingDouble(husk -> husk.distanceToSqr(player))).orElse(null);
    }

    /** As this client sees it: the husk nearest before its player (further along the track: z), or null. */
    static Husk huskAhead(Minecraft mc) {
        return mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(100), husk -> husk.isAlive() && husk.getZ() > mc.player.getZ() + 0.5)
                .stream().min(java.util.Comparator.comparingDouble(husk -> husk.distanceToSqr(mc.player))).orElse(null);
    }

    /** Its keys to run forward held, or let go of. */
    static void happyRun(Minecraft mc, boolean on) {
        mc.options.keyUp.setDown(on);
        mc.options.keySprint.setDown(on);
    }

    /** How fast that player runs along the ground as it is (blocks a tick), by the game's own rule. */
    static double happyPlain(net.minecraft.world.entity.player.Player player) {
        return player.getAttributeValue(Attributes.MOVEMENT_SPEED) * (player.isSprinting() ? 1 : 1.3) * 0.98 / (1 - 0.546);
    }

    @Nullable
    static AttributeModifier happyModifier(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, String id) {
        var instance = player.getAttribute(attribute);
        return instance == null ? null : instance.getModifier(ResourceLocation.fromNamespaceAndPath("omori", id));
    }

    /** TRICKSHOT chosen on its wheel and clicked for on whom its target's hand is on (the steps of it). */
    static void happyTrickshot(Minecraft mc, String whom) {
        step(6, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.setScreen(new SkillWheelScreen());
        });
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + com.omori.omorimod.followup.FollowUp.TRICKSHOT.slot()));
        until(12, "(TRICKSHOT's target to be picked: " + whom + ")", () -> SkillTargeting.active() && SkillTargeting.target() != null);
        step(1, () -> KeyMapping.click(mc.options.keyAttack.getKey()));
    }

    /** The model this client's own player is drawn with, as its last drawing left it. */
    static net.minecraft.client.model.HumanoidModel<?> happyModel(Minecraft mc) {
        return (net.minecraft.client.model.HumanoidModel<?>) ((net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?>) mc.getEntityRenderDispatcher()
                .getRenderer(mc.player)).getModel();
    }

    /**
     * FRENZY's marks pressed for as a player would (client/FrenzyBar: each lane's key as its mark is due), every tick while it
     * lasts ({@link #alongside}); {@code at}: the mark it has got to; {@code skips}: which marks it lets go by (the last
     * mark, all four at once: with {@code chordKeys} of its keys only).
     */
    static void happyPlay(int[] at, java.util.function.IntPredicate skips, int chordKeys) {
        float t = com.omori.omorimod.client.FrenzyBar.timeForTests();
        var marks = com.omori.omorimod.followup.FrenzyChart.marks();
        if (t < 0) {
            return;
        }
        while (at[0] < marks.size() && t >= marks.get(at[0]).at() - 0.4F) {
            int index = at[0]++;
            if (index < com.omori.omorimod.followup.FrenzyChart.FREE || skips.test(index)) {
                continue;
            }
            if (marks.get(index).lane() == com.omori.omorimod.followup.FrenzyChart.ALL) {
                for (int lane = 0; lane < chordKeys; lane++) {
                    com.omori.omorimod.client.FrenzyBar.pressForTests(lane);
                }
            } else {
                com.omori.omorimod.client.FrenzyBar.pressForTests(marks.get(index).lane());
            }
        }
    }

    /**
     * A HAPPY OMORI's follow-ups (followup/HappyFollowUps; the user's: "ahora las habilidades de follow up con omori al tener
     * la emocion feliz o superiores": SPRINT, TRICKSHOT, FRENZY), each as its player would use it: chosen on its wheel, its
     * keys held, its mouse clicked, on a flat track with husks and test players along it; what the server deals and to whom,
     * and what its client makes of it (where its player's body goes, what is seen, its camera, its bars).
     * <p>
     * Its parts, each of which runs by itself too: happy.wheel (its wheel's bubbles by what it feels), happy.sprint,
     * happy.trickshot, happy.frenzy, happy.motion (what a motion leaves of its body as it ends, its neck, its trails),
     * happy.cuts (FRENZY's cuts: each another way, each seen over whom it lands on).
     */
    static void sectionsHappy(Minecraft mc) {
        var attackAgain = com.omori.omorimod.followup.FollowUp.ATTACK_AGAIN;
        var trip = com.omori.omorimod.followup.FollowUp.TRIP;
        var finalStrike = com.omori.omorimod.followup.FollowUp.FINAL_STRIKE;
        var sprint = com.omori.omorimod.followup.FollowUp.SPRINT;
        var trickshot = com.omori.omorimod.followup.FollowUp.TRICKSHOT;
        var frenzy = com.omori.omorimod.followup.FollowUp.FRENZY;
        // A husk that stays where it is put (it can't walk) with HEART to spare and no armor; it can be thrown.
        String still = "PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"fu\"],Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000},"
                + "{id:\"minecraft:generic.movement_speed\",base:0},{id:\"minecraft:generic.armor\",base:0}]";
        String arena = "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0";
        String clear = "kill @e[type=husk,distance=..160]";
        float[] heart = {0, 0};
        Vec3[] was = {null, null, null};
        double[] speeds = new double[4];
        int[] count = {0, 0, 0};
        net.minecraft.world.entity.LivingEntity[] done = {null};
        // This client's player tick by tick, as each part needs it.
        List<double[]> track = new ArrayList<>();

        section("happy.setup");
        step(1, () -> {
            SceneScreen.speed = 1;
            alongside = null;
        });
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "effect clear @s", "emotion @s happy", "charm @s equip none", "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife",
                "followup stage unlocked", "testplayer remove", arena, clear,
                // (A flat place to drive someone round and round in, and a long track on from it.)
                "execute in minecraft:overworld run fill 985 -61 990 1040 -61 1045 grass_block", "execute in minecraft:overworld run fill 990 -61 1046 1010 -61 1080 grass_block",
                "execute in minecraft:overworld run fill 985 -60 990 1040 -54 1045 air", "execute in minecraft:overworld run fill 990 -60 1046 1010 -54 1080 air",
                "followup energy 10");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            noChat = true;
            com.omori.omorimod.client.KeysOff.offForTests = false;
            happyRun(mc, false);
        });
        serverCheck(2, "(a HAPPY OMORI with its follow-ups, in a fight: 10 ENERGY, its bar up)", player -> {
            happyListen();
            player.setHealth(player.getMaxHealth());
            return EmotionUtil.get(player) == Emotion.HAPPY && com.omori.omorimod.followup.FollowUps.unlocked(player) && OmoriBattle.energy(player) == 10
                    && com.omori.omorimod.followup.FollowUps.barShown(player);
        });

        // Its wheel: the three bubbles are other follow-ups while it is HAPPY, ECSTATIC or MANIC, in that emotion's own colours
        // (the user's: "los iconos como en este caso son de la emocion happy ecstatic y manic deben ser de esos colores").
        section("happy.wheel");
        commands(1, "emotion @s happy", "followup energy 10", arena);
        step(8, () -> mc.setScreen(new SkillWheelScreen()));
        step(5, () -> {
            var has = com.omori.omorimod.followup.FollowUp.of(EmotionUtil.get(mc.player));
            check("HAPPY: its wheel's follow-ups are SPRINT, TRICKSHOT and FRENZY, in ATTACK AGAIN's, TRIP's and FINAL STRIKE's places, for 3, 6 and 10 ENERGY",
                    EmotionUtil.get(mc.player) == Emotion.HAPPY && has.length == 3 && has[0] == sprint && has[1] == trickshot && has[2] == frenzy
                            && sprint.slot() == 0 && trickshot.slot() == 1 && frenzy.slot() == 2 && sprint.energy(mc.player) == 3
                            && trickshot.energy(mc.player) == 6 && frenzy.energy(mc.player) == 10 && SkillWheelScreen.unusable(sprint) == null
                            && SkillWheelScreen.unusable(trickshot) == null && SkillWheelScreen.unusable(frenzy) == null);
        });
        step(3, () -> screenshot("omoritest_happy_wheel_happy.png"));
        for (var one : new com.omori.omorimod.followup.FollowUp[]{sprint, trickshot, frenzy}) {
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
                screenshot("omoritest_happy_wheel_" + one.id() + ".png");
            });
        }
        step(1, () -> {
            for (String language : new String[]{"en_us", "es_es"}) {
                try (var in = mc.getResourceManager().open(ResourceLocation.fromNamespaceAndPath("omori", "lang/" + language + ".json"));
                     var reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
                    var texts = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    for (var one : new com.omori.omorimod.followup.FollowUp[]{sprint, trickshot, frenzy}) {
                        String tells = texts.get("followup.omori." + one.id() + ".description").getAsString();
                        var lines = mc.font.split(Component.literal(tells).withStyle(style -> style.withFont(com.omori.omorimod.client.OmoriFont.MENU_ID)), 288);
                        LOGGER.info("[OMORITEST] {}'s bubble tells ({}): {} lines, the widest {}: {}", one.id(), language, lines.size(),
                                lines.stream().mapToInt(mc.font::width).max().orElse(0), tells);
                        check("what " + one.id().toUpperCase(java.util.Locale.ROOT) + "'s bubble tells it does (" + language + ") fits two lines of its box",
                                lines.size() <= 2 && texts.has("followup.omori." + one.id()));
                    }
                } catch (java.io.IOException e) {
                    check("(reading " + language + ")", false);
                }
            }
            // Each in its emotion's own colours: a picture of its own for each, there in the game's files.
            for (Emotion feels : new Emotion[]{Emotion.HAPPY, Emotion.ECSTATIC, Emotion.MANIC}) {
                for (var one : new com.omori.omorimod.followup.FollowUp[]{sprint, trickshot, frenzy}) {
                    ResourceLocation picture = ResourceLocation.fromNamespaceAndPath("omori", "textures/gui/followup/" + one.id() + "_" + feels.id() + ".png");
                    check(one.id() + "'s bubble in " + feels.id().toUpperCase(java.util.Locale.ROOT) + "'s colours is there", mc.getResourceManager().getResource(picture).isPresent());
                }
            }
        });
        for (String emotion : new String[]{"ecstatic", "manic", "neutral", "sad", "angry"}) {
            commands(1, "emotion @s " + emotion);
            step(8, () -> {
                Emotion feels = EmotionUtil.get(mc.player);
                var has = com.omori.omorimod.followup.FollowUp.of(feels);
                boolean happy = feels.family() == Emotion.HAPPY, neutral = feels == Emotion.NEUTRAL;
                check(emotion.toUpperCase(java.util.Locale.ROOT) + ": " + (happy ? "the same three, in its own colours" : neutral ? "ATTACK AGAIN, TRIP and FINAL STRIKE"
                                : "three of its own, none of HAPPY's nor of NEUTRAL's"),
                        feels.id().equals(emotion) && (happy ? has[0] == sprint && has[1] == trickshot && has[2] == frenzy
                                : neutral ? has[0] == attackAgain && has[1] == trip && has[2] == finalStrike
                                : java.util.Arrays.stream(has).noneMatch(java.util.Set.of(sprint, trickshot, frenzy, attackAgain, trip, finalStrike)::contains)));
                screenshot("omoritest_happy_wheel_" + emotion + ".png");
            });
        }
        step(1, () -> mc.setScreen(null));
        // Which it can choose, by what it feels: the server's own word.
        commands(1, "emotion @s happy", "followup energy 10");
        serverCheck(6, "HAPPY: ATTACK AGAIN, TRIP and FINAL STRIKE can't be chosen (they are not its own now): nothing ready, nothing taken", player -> {
            for (var other : new com.omori.omorimod.followup.FollowUp[]{attackAgain, trip, finalStrike}) {
                com.omori.omorimod.followup.FollowUps.choose(player, other);
            }
            return com.omori.omorimod.followup.FollowUps.armed(player) == null && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null
                    && OmoriBattle.energy(player) == 10;
        });
        commands(1, "emotion @s neutral");
        serverCheck(6, "NEUTRAL: SPRINT and FRENZY can't be chosen; ATTACK AGAIN can: ready", player -> {
            com.omori.omorimod.followup.FollowUps.choose(player, sprint);
            com.omori.omorimod.followup.FollowUps.choose(player, frenzy);
            boolean none = com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null && OmoriBattle.energy(player) == 10;
            com.omori.omorimod.followup.FollowUps.choose(player, attackAgain);
            return none && com.omori.omorimod.followup.FollowUps.armed(player) == attackAgain;
        });
        commands(1, "emotion @s happy");
        serverUntil(10, "...HAPPY now: what it had ready is put away by itself (its follow-ups are others), nothing taken", player ->
                com.omori.omorimod.followup.FollowUps.armed(player) == null && OmoriBattle.energy(player) == 10);
        // TRICKSHOT's target is picked as a skill's: nobody far enough, none.
        step(2, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.setScreen(new SkillWheelScreen());
        });
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + trickshot.slot()));
        step(6, () -> {
            check("TRICKSHOT chosen on its wheel: its target to be picked, as a skill's (nobody about: none)", mc.screen == null && SkillTargeting.active()
                    && SkillTargeting.target() == null);
            screenshot("omoritest_happy_wheel_no_target.png");
        });
        serverCheck(1, "...nothing used so far: its ENERGY as it was", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null
                && OmoriBattle.energy(player) == 10);
        step(1, () -> mc.setScreen(new PauseScreen(true)));
        step(3, () -> check("Esc: back to its wheel", mc.screen instanceof SkillWheelScreen && !SkillTargeting.active()));
        step(1, () -> mc.setScreen(null));

        // SPRINT (the user's: "durante los proximos 5 segundos cuando omori se este corriendo hacia delante acelerara su
        // movimiento progresivamente hasta tener un 40% de velocidad de movimiento adicional despues de 1 segundo corriendo ...
        // el reach de golpeo del jugador se duplica cuando este a velocidad maxima si omori hace un golpe cuerpo a cuerpo cuando
        // esta a velocidad maxima hara una animacion muy rapida en la que dasheara por un lateral del objetivo y lo cortara al
        // pasar ... (cuando omori esta en esta animacion no puede recibir daño) despues del corte omori conserva la velocidad
        // maxima de movimiento y puede seguir repitiendo lo mismo ... el daño sera mas o menos el doble que un ataque basico").
        section("happy.sprint");
        // (Run after another of these parts: whatever that one left going on is over first.)
        serverUntil(130, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s happy", clear, "testplayer remove", arena, "followup energy 10");
        step(10, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
        });
        // (How fast it runs as ever: what SPRINT adds is told from it.)
        step(2, () -> happyRun(mc, true));
        step(24, () -> was[0] = mc.player.position());
        step(10, () -> {
            speeds[0] = (mc.player.getZ() - was[0].z) / 10;
            LOGGER.info("[OMORITEST] SPRINT: a HAPPY OMORI at level 30 runs {} blocks a tick as ever (the game's rule: {})", speeds[0], happyPlain(mc.player));
            check("(it runs as ever: what its SPEED makes of the game's own running)", Math.abs(speeds[0] - happyPlain(mc.player)) < 0.02);
            happyRun(mc, false);
        });
        commands(8, arena);
        step(8, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.setScreen(new SkillWheelScreen());
        });
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + sprint.slot()));
        serverUntil(10, "SPRINT chosen on its wheel with 10 ENERGY: it begins at once, 3 of it taken", player ->
                com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == sprint && OmoriBattle.energy(player) == 7);
        step(3, () -> check("...its wheel closed; its client told: SPRINT going on, shown under its ENERGY bar with how long is left of it", mc.screen == null
                && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.SPRINT
                && com.omori.omorimod.network.FollowUpStatePayload.armed() == sprint && com.omori.omorimod.network.FollowUpStatePayload.armedLeftMs() > 3000));
        step(2, () -> screenshot("omoritest_happy_sprint_hud.png"));
        serverCheck(5, "standing still: none of its speed yet, its knife reaches as ever (3 blocks)", player ->
                com.omori.omorimod.followup.HappyFollowUps.sprintForTests(player) == 0 && happyModifier(player, Attributes.MOVEMENT_SPEED, "sprint_followup") == null
                        && near(player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), 3));
        step(1, () -> {
            track.clear();
            count[2] = 0;
            happyRun(mc, true);
            alongside = () -> {
                count[2]++;
                track.add(new double[]{mc.player.getZ(), com.omori.omorimod.client.HappyClient.chargeForTests(mc.player)});
            };
        });
        // (The user's, having played it: "que sprint llege a su velocidad maxima instantaneamente al correr". It came little
        // by little over a second of running at first.)
        serverUntil(8, "the moment it runs forward: at its fastest at once: 40% faster, its knife reaching twice as far (6 blocks)", player -> {
            var faster = happyModifier(player, Attributes.MOVEMENT_SPEED, "sprint_followup");
            boolean fastest = com.omori.omorimod.followup.HappyFollowUps.sprintForTests(player) >= 1 && faster != null && Math.abs(faster.amount() - 0.4) < 1e-6
                    && near(player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), 6);
            if (fastest) {
                count[1] = count[2];
            }
            return fastest;
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] SPRINT: at its fastest for the server {} ticks after its keys to run were pressed", count[1]);
            check("...within four ticks of its keys being pressed (no second of running first)", count[1] <= 4);
        });
        step(9, () -> was[0] = mc.player.position());
        step(10, () -> {
            speeds[1] = (mc.player.getZ() - was[0].z) / 10;
            float[] shown = com.omori.omorimod.client.HappyClient.shownForTests(mc.player);
            // (How long its body took to get up to that speed: the ticks until it covered nine tenths of it in one.)
            StringBuilder went = new StringBuilder();
            int upTo = -1;
            for (int i = 1; i < track.size(); i++) {
                double covered = track.get(i)[0] - track.get(i - 1)[0];
                if (i <= 12) {
                    went.append(String.format(java.util.Locale.ROOT, " %.3f", covered));
                }
                if (upTo < 0 && covered >= 0.9 * speeds[1]) {
                    upTo = i;
                }
            }
            LOGGER.info("[OMORITEST] SPRINT at its fastest: {} blocks a tick ({} times as fast as it ran); what it covered each of its first ticks:{}; nine tenths"
                    + " of its speed from its tick {}", speeds[1], speeds[1] / speeds[0], went, upTo);
            check("...and so it goes: 1.4 times as fast as it ran", speeds[1] / speeds[0] > 1.33 && speeds[1] / speeds[0] < 1.47);
            check("...its body up to that speed in a few ticks (as any run sets off in the game: it took a second and more)", upTo > 0 && upTo <= 5);
            check("...its client counts the same (at its fastest); its avatar in its run's motion: leaning well forward",
                    com.omori.omorimod.client.HappyClient.chargeForTests(mc.player) >= 1 && shown != null
                            && shown[com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH] > 0.5F);
        });
        step(1, () -> happyRun(mc, false));
        serverUntil(14, "it stops running: its speed is lost again (within half a second)", player ->
                com.omori.omorimod.followup.HappyFollowUps.sprintForTests(player) == 0 && happyModifier(player, Attributes.MOVEMENT_SPEED, "sprint_followup") == null
                        && near(player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), 3));
        step(3, () -> {
            alongside = null;
            check("...its avatar out of its run's motion", com.omori.omorimod.client.HappyClient.shownForTests(mc.player) == null);
        });
        serverUntil(80, "five seconds from its beginning: SPRINT over", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        step(4, () -> check("...its client told: nothing shown under its ENERGY bar", com.omori.omorimod.client.HappyClient.actForTests(mc.player) == -1
                && com.omori.omorimod.network.FollowUpStatePayload.armed() == null));
        // Its run seen from one side (a camera of the test's own; its player's own keys do nothing to it with the camera off
        // it: kept running as its keys would have it).
        commands(1, arena, "followup energy 10");
        step(8, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.options.hideGui = true;
            com.omori.omorimod.client.KeysOff.offForTests = true;
        });
        serverCheck(2, "(SPRINT again, for its pictures)", player -> com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, sprint));
        step(1, () -> {
            happyRun(mc, true);
            cameraAt(new Vec3(1005.0, -58.7, 1004.0), new Vec3(1000.5, -59.1, 1003.6));
            alongside = () -> {
                mc.player.zza = 1;
                mc.player.setSprinting(true);
            };
        });
        until(60, "(by the first camera: a few ticks after it set off)", () -> mc.player.getZ() >= 1003.3);
        step(1, () -> {
            LOGGER.info("[OMORITEST] SPRINT, first picture: at {} of its fastest", com.omori.omorimod.client.HappyClient.chargeForTests(mc.player));
            screenshot("omoritest_happy_sprint_side_1.png");
        });
        step(1, () -> cameraAt(new Vec3(1005.2, -58.7, 1013.2), new Vec3(1000.5, -59.1, 1012.6)));
        until(80, "(by the second: at its fastest)", () -> mc.player.getZ() >= 1012.2);
        step(1, () -> {
            LOGGER.info("[OMORITEST] SPRINT, second picture: at {} of its fastest", com.omori.omorimod.client.HappyClient.chargeForTests(mc.player));
            screenshot("omoritest_happy_sprint_side_2.png");
        });
        step(2, () -> {
            alongside = null;
            happyRun(mc, false);
            cameraAt(null, null);
            com.omori.omorimod.client.KeysOff.offForTests = false;
            mc.options.hideGui = false;
        });
        serverCheck(2, "(that one put an end to)", player -> {
            com.omori.omorimod.followup.HappyFollowUps.chargeForTests(player, 0);
            return true;
        });
        // Its dash: two husks along its way, each clicked for from further off than its knife reaches as ever.
        commands(1, clear, arena, "followup energy 10");
        serverUntil(110, "(the SPRINT before over)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "summon minecraft:husk 1000.5 -60 1014.5 {" + still + "}", "summon minecraft:husk 1000.5 -60 1028.5 {" + still + "}");
        step(10, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            track.clear();
        });
        serverCheck(2, "(SPRINT; two husks before it, fourteen and twenty-eight blocks off)", player -> {
            HAPPY_DEALT.clear();
            player.setHealth(player.getMaxHealth());
            return happyHusk(player) != null && com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, sprint);
        });
        step(1, () -> {
            happyRun(mc, true);
            alongside = () -> track.add(new double[]{mc.player.getX(), mc.player.getZ(), com.omori.omorimod.client.HappyClient.dashingForTests(mc.player) ? 1 : 0});
        });
        for (int dash = 1; dash <= 2; dash++) {
            int which = dash;
            until(70, "running at husk " + which + ": at its fastest its knife reaches it from five blocks off (twice as far as ever); clicked for there", () -> {
                Husk husk = huskAhead(mc);
                if (husk == null) {
                    return false;
                }
                // (Its eyes on it, as its player's would be.)
                mc.player.setYRot((float) Math.toDegrees(Math.atan2(-(husk.getX() - mc.player.getX()), husk.getZ() - mc.player.getZ())));
                double far = husk.position().subtract(mc.player.position()).horizontalDistance();
                boolean aimed = mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() == husk;
                if (com.omori.omorimod.client.HappyClient.chargeForTests(mc.player) < 1 || far > 5.4 || !aimed) {
                    return false;
                }
                was[0] = mc.player.position();
                was[1] = husk.position();
                count[0] = track.size();
                LOGGER.info("[OMORITEST] SPRINT: husk {} clicked for from {} blocks off (its knife reaches {})", which, far, mc.player.entityInteractionRange());
                KeyMapping.click(mc.options.keyAttack.getKey());
                return far > 3.6;
            });
            until(8, "...no hit as any other: its dash", () -> com.omori.omorimod.client.HappyClient.dashingForTests(mc.player));
            step(1, () -> screenshot("omoritest_happy_sprint_dash_" + which + ".png"));
            serverCheck(1, "...nothing hurts it meanwhile", player -> !player.hurt(player.damageSources().generic(), 4) && player.getHealth() >= player.getMaxHealth());
            until(16, "(its dash over)", () -> !com.omori.omorimod.client.HappyClient.dashingForTests(mc.player));
            step(1, () -> {
                // (Where it was as it went by the husk, and where its dash left it: across its way, and along it.)
                Vec3 way = was[1].subtract(was[0]).multiply(1, 0, 1).normalize(), left = new Vec3(way.z, 0, -way.x);
                double beside = 99, past = -99, nearest = 99;
                for (int i = count[0]; i < track.size(); i++) {
                    double[] at = track.get(i);
                    if (at[2] != 1) {
                        continue;
                    }
                    Vec3 from = new Vec3(at[0] - was[1].x, 0, at[1] - was[1].z);
                    if (Math.abs(from.dot(way)) < nearest) {
                        nearest = Math.abs(from.dot(way));
                        beside = from.dot(left);
                    }
                    past = Math.max(past, from.dot(way));
                }
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] SPRINT, dash %d: by the husk %.2f blocks to its own left of it (the husk on its right), ended %.2f"
                        + " blocks past it", which, beside, past));
                // (The user's, having played it: "en el dash al atacar de sprint pase por 3 bloques al objetivo despues de cortarlo".)
                check("...by the husk's side, the husk a block off on its right, and on three blocks past it", beside > 0.7 && beside < 1.5 && past > 2.7 && past < 3.4);
            });
            serverCheck(6, "...and on it runs, at its fastest still (its speed kept through its dash)", player ->
                    com.omori.omorimod.followup.HappyFollowUps.sprintForTests(player) >= 1 && player.isSprinting());
        }
        serverCheck(2, "each dash's cut dealt as two knife hits' worth, a skill's hit", player -> {
            double knife = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            StringBuilder said = new StringBuilder();
            boolean ok = HAPPY_DEALT.size() == 2;
            for (float[] dealt : HAPPY_DEALT) {
                said.append(String.format(java.util.Locale.ROOT, " %.2f (%d)", dealt[0], (int) dealt[1]));
                ok &= dealt[1] == 0 && Math.abs(dealt[0] - 2 * knife) < 0.01;
            }
            LOGGER.info("[OMORITEST] SPRINT's dashes dealt:{} (a knife hit: {})", said, knife);
            return ok;
        });
        step(1, () -> {
            alongside = null;
            happyRun(mc, false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        // Its dash seen from one side (begun for it at its fastest: no running up to it).
        commands(1, clear, arena, "followup energy 10");
        serverUntil(110, "(that SPRINT over)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "summon minecraft:husk 1000.5 -60 1005.2 {" + still + "}");
        step(10, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.options.hideGui = true;
            cameraAt(new Vec3(1007.0, -58.2, 1005.4), new Vec3(1001.0, -59.0, 1004.8));
        });
        serverCheck(3, "(SPRINT at its fastest, a husk before it; its knife hit)", player -> {
            Husk husk = happyHusk(player);
            boolean ok = husk != null && com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, sprint)
                    && com.omori.omorimod.followup.HappyFollowUps.chargeForTests(player, 1);
            if (ok) {
                husk.invulnerableTime = 0;
                fullSwing(player);
                player.attack(husk);
            }
            return ok;
        });
        until(8, "(its dash, seen from its side)", () -> com.omori.omorimod.client.HappyClient.dashingForTests(mc.player));
        for (int shot = 1; shot <= 4; shot++) {
            int which = shot;
            step(shot == 1 ? 1 : 2, () -> screenshot("omoritest_happy_sprint_dash_side_" + which + ".png"));
        }
        step(12, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "(put an end to)", player -> {
            com.omori.omorimod.followup.HappyFollowUps.chargeForTests(player, 0);
            return true;
        });

        // TRICKSHOT (the user's: "se abre el seleccionador de objetivo ... a almenos 10 bloques de distancia y como maximo a 50
        // ... vision directa ... lanzara su cuchillo con una enorme velocidad y potencia y este se clavara en el objetivo
        // empujandolo unos bloques y quitandole como 2 golpes basicos de daño y bloqueandolo en esa posicion, este atque no
        // puede missear, inmediatamente despues ... omori empezara a accelerar hacia delante cogiendo mas velocidad cuanta
        // mayor sea el recorrido ... se lanzara y hara un dropkick ... un daño variable entre 2 ataques basicos y 6 segun la
        // distancia y empujara una distancia variable de entre 6 bloques hasta 15 ... al mismo tiempo de hacer el dropkick
        // omori recuperara el cuchillo, si el golpe del cuchillo inicial mata al objetivo no habra animacion y en su lugar
        // ocurrira un pequeño glitch en la mano de omori y reaparecera su cuchillo, despues del dropkick si el objetivo era
        // un jugador lo tirara al suelo como el trip pero con mas potencia").
        section("happy.trickshot");
        // (Run after another of these parts: whatever that one left going on is over first.)
        serverUntil(130, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s happy", clear, "testplayer remove", arena, "followup energy 10",
                "execute in minecraft:overworld run fill 1003 -60 1018 1007 -57 1018 stone", "summon minecraft:husk 1000.5 -60 1006.5 {" + still + "}",
                "summon minecraft:husk 1000.5 -60 1063.5 {" + still + "}", "summon minecraft:husk 1005.5 -60 1021.5 {" + still + "}");
        step(10, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.setScreen(new SkillWheelScreen());
        });
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + trickshot.slot()));
        step(6, () -> check("TRICKSHOT, three husks about: one 6 blocks off (too near), one 63 off (too far), one 21 off behind a wall (not seen): none can be picked",
                SkillTargeting.active() && SkillTargeting.target() == null));
        step(1, () -> mc.player.setYRot(-13.4F));
        step(4, () -> {
            check("...looking right at the one behind the wall: none", SkillTargeting.active() && SkillTargeting.target() == null);
            mc.player.setYRot(0);
        });
        commands(1, "summon minecraft:husk 1000.5 -60 1020.5 {" + still + "}");
        step(8, () -> {
            var target = SkillTargeting.target();
            LOGGER.info("[OMORITEST] TRICKSHOT's target: {} at {}", target, target == null ? null : target.position());
            check("...a husk 20 blocks off, in sight: that one", SkillTargeting.active() && target instanceof Husk && Math.abs(target.getZ() - 1020.5) < 0.1);
            screenshot("omoritest_happy_trickshot_target.png");
        });
        step(1, () -> mc.setScreen(new PauseScreen(true)));
        step(3, () -> mc.setScreen(null));
        commands(1, clear, "execute in minecraft:overworld run fill 1003 -60 1018 1007 -57 1018 air");
        // Thrown at husks 20, 12 and 45 blocks off: the further OMORI has to run, the faster it comes and the harder its kick.
        double[][] kicks = new double[3][];
        int[] fars = {20, 12, 45};
        for (int run = 0; run < fars.length; run++) {
            int far = fars[run], index = run;
            String tag = "omoritest_happy_trickshot_" + far;
            boolean pictures = far != 12;
            // (What its kick should be, as the server counts it: by how far it is from where it threw to where its knife left its target.)
            double power = Math.max(0, Math.min(1, (far + 0.62 * 4.6 - 10) / 40));
            commands(1, clear, arena, "followup energy 10", "summon minecraft:husk 1000.5 -60 " + (1000.5 + far) + " {" + still + "}");
            step(10, () -> {
                cameraAt(null, null);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
                track.clear();
            });
            serverCheck(2, "(a husk " + far + " blocks before OMORI)", player -> {
                Husk husk = happyHusk(player);
                HAPPY_DEALT.clear();
                player.setHealth(player.getMaxHealth());
                heart[0] = husk == null ? 0 : husk.getHealth();
                was[0] = husk == null ? null : husk.position();
                was[1] = player.position();
                was[2] = null;
                return husk != null && Math.abs(husk.distanceTo(player) - far) < 0.1;
            });
            happyTrickshot(mc, "the husk " + far + " blocks off");
            serverUntil(10, "clicked for: TRICKSHOT used on it, 6 of its ENERGY taken", player ->
                    com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == trickshot && OmoriBattle.energy(player) == 4);
            step(1, () -> alongside = () -> track.add(new double[]{com.omori.omorimod.client.HappyClient.actForTests(mc.player),
                    com.omori.omorimod.client.HappyClient.timeForTests(mc.player), mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.onGround() ? 1 : 0}));
            until(10, "its client: its throw, seen from behind it (a camera of its own), its keys doing nothing", () -> {
                int act = com.omori.omorimod.client.HappyClient.actForTests(mc.player);
                return (act == com.omori.omorimod.network.HappyActPayload.THROW || act == com.omori.omorimod.network.HappyActPayload.CHARGE)
                        && com.omori.omorimod.client.HappyClient.cameraForTests() && com.omori.omorimod.client.FollowUpClient.locked() && !SkillTargeting.active();
            });
            if (pictures) {
                step(2, () -> screenshot(tag + "_1_throw.png"));
            }
            until(20, "its knife out of its hand: flying, its hand empty", () -> com.omori.omorimod.client.ThrownKnife.outForTests(mc.player)
                    && com.omori.omorimod.client.KnifeDisplay.shown(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, mc.player.getMainHandItem()).isEmpty());
            if (pictures) {
                step(1, () -> screenshot(tag + "_2_thrown.png"));
            }
            serverUntil(30, "its knife lands: two knife hits' worth, dealt as a hit that cannot MISS; its target is its own to run at", player -> {
                double knife = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                Husk husk = happyHusk(player);
                return com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 2 && HAPPY_DEALT.size() == 1 && HAPPY_DEALT.get(0)[1] == 1
                        && Math.abs(HAPPY_DEALT.get(0)[0] - 2 * knife) < 0.01 && husk != null && husk.getHealth() < heart[0];
            });
            serverCheck(com.omori.omorimod.followup.HappyFollowUps.PINNED_AFTER + 3, "...knocked back by it some blocks, and kept there (its mind off): pushed, it does not move", player -> {
                Husk husk = happyHusk(player);
                double back = husk.position().subtract(was[0]).horizontalDistance();
                was[2] = husk.position();
                heart[1] = husk.getHealth();
                husk.setDeltaMovement(0.8, 0.5, 0.3);
                husk.hasImpulse = true;
                LOGGER.info("[OMORITEST] TRICKSHOT ({}): its knife knocked its target back {} blocks", far, back);
                return back > 1.6 && back < 4.5 && husk.isNoAi() && !player.hurt(player.damageSources().generic(), 4);
            });
            if (pictures) {
                step(1, () -> screenshot(tag + "_3_run.png"));
            }
            until(90, "it runs at it, faster and faster, and near enough it leaps", () ->
                    com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.DROPKICK);
            if (pictures) {
                step(1, () -> screenshot(tag + "_4_leap.png"));
                step(3, () -> screenshot(tag + "_5_flying.png"));
                step(3, () -> screenshot(tag + "_6_kick.png"));
                step(3, () -> screenshot(tag + "_7_after.png"));
                step(6, () -> screenshot(tag + "_8_landed.png"));
            }
            serverUntil(40, "its drop kick lands: dealt as a hit that cannot MISS", player -> HAPPY_DEALT.size() == 2 && HAPPY_DEALT.get(1)[1] == 1);
            serverCheck(1, "...its target where its knife left it until then (nothing moved it meanwhile)", player -> {
                Husk husk = happyHusk(player);
                return husk != null && was[2] != null;
            });
            until(60, "all of it over: back in its head, its keys its own, its knife in its hand, on its feet", () ->
                    com.omori.omorimod.client.HappyClient.actForTests(mc.player) == -1 && !com.omori.omorimod.client.HappyClient.cameraForTests()
                            && !com.omori.omorimod.client.FollowUpClient.locked() && !com.omori.omorimod.client.ThrownKnife.outForTests(mc.player)
                            && !com.omori.omorimod.client.KnifeDisplay.shown(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, mc.player.getMainHandItem()).isEmpty()
                            && mc.player.onGround());
            step(1, () -> {
                alongside = null;
                // Its run, as its client took it: how fast along its way a few ticks in, and as it leapt.
                double first = -1, last = -1, most = 0, high = 0;
                int ran = 0;
                double[] before = null;
                for (double[] at : track) {
                    if (at[0] == com.omori.omorimod.network.HappyActPayload.CHARGE && before != null && before[0] == at[0]) {
                        double went = Math.hypot(at[2] - before[2], at[4] - before[4]);
                        ran++;
                        if (ran == 4) {
                            first = went;
                        }
                        last = went;
                        most = Math.max(most, went);
                    }
                    if (at[0] == com.omori.omorimod.network.HappyActPayload.DROPKICK) {
                        high = Math.max(high, at[3] + 60);
                    }
                    before = at;
                }
                kicks[index] = new double[]{ran, first, last, most, high, 0, 0};
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] TRICKSHOT (%d): it ran for %d ticks: %.2f blocks a tick four ticks in, %.2f as it leapt"
                        + " (%.2f at its fastest); its leap took it %.2f blocks over the floor", far, ran, first, last, most, high));
                check("...its run faster and faster (faster as it leapt than as it set off), its leap up off the floor to its target's chest",
                        ran >= 5 && first > 0.2 && last > first + 0.1 && high > 0.6 && high < 3.2);
            });
            serverCheck(34, "its kick: " + String.format(java.util.Locale.ROOT, "%.2f", 2 + 4 * power) + " knife hits' worth and its target thrown about "
                    + String.format(java.util.Locale.ROOT, "%.1f", 6 + 9 * power) + " blocks, by how far it ran (" + far + " blocks and its knife's knock)", player -> {
                double knife = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                Husk husk = happyHusk(player);
                double thrown = husk == null || was[2] == null ? -1 : husk.position().subtract(was[2]).horizontalDistance();
                double dealt = HAPPY_DEALT.size() < 2 ? -1 : HAPPY_DEALT.get(1)[0] / knife;
                kicks[index][5] = dealt;
                kicks[index][6] = thrown;
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] TRICKSHOT (%d): its kick dealt %.2f knife hits' worth (it should: %.2f), threw its target"
                        + " %.2f blocks (it should: about %.1f); its target's mind back on: %b; OMORI's HEART %.0f of %.0f", far, dealt, 2 + 4 * power, thrown,
                        6 + 9 * power, husk != null && !husk.isNoAi(), player.getHealth(), player.getMaxHealth()));
                return husk != null && Math.abs(dealt - (2 + 4 * power)) < 0.06 && thrown > (6 + 9 * power) * 0.8 && thrown < (6 + 9 * power) * 1.2 && !husk.isNoAi()
                        && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null && player.getHealth() >= player.getMaxHealth();
            });
        }
        step(1, () -> {
            LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] TRICKSHOT by how far: 12 blocks: ran %.0f ticks, %.2f a tick at its leap, kick %.2f hits, thrown %.2f |"
                            + " 20: %.0f ticks, %.2f, %.2f, %.2f | 45: %.0f ticks, %.2f, %.2f, %.2f", kicks[1][0], kicks[1][2], kicks[1][5], kicks[1][6],
                    kicks[0][0], kicks[0][2], kicks[0][5], kicks[0][6], kicks[2][0], kicks[2][2], kicks[2][5], kicks[2][6]));
            check("the further it has to run the faster it is as it leaps, the harder its kick and the further its target is thrown (12, 20, 45 blocks)",
                    kicks[1][2] < kicks[0][2] && kicks[0][2] < kicks[2][2] && kicks[1][5] < kicks[0][5] && kicks[0][5] < kicks[2][5]
                            && kicks[1][6] < kicks[0][6] && kicks[0][6] < kicks[2][6]);
        });
        // Its knife kills whom it is thrown at: no run, no kick; its knife back in its hand with a glitch.
        commands(1, clear, arena, "followup energy 10", "summon minecraft:husk 1000.5 -60 1015.5 {PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"fu\"],Health:3f,"
                + "attributes:[{id:\"minecraft:generic.movement_speed\",base:0},{id:\"minecraft:generic.armor\",base:0}]}");
        step(10, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        serverCheck(2, "(a husk with next to no HEART, fifteen blocks off)", player -> {
            HAPPY_DEALT.clear();
            return happyHusk(player) != null;
        });
        happyTrickshot(mc, "the husk with next to no HEART");
        serverUntil(40, "its knife kills whom it was thrown at: no run on to it, no kick: no more of it", player ->
                com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 4 && happyHusk(player) == null && HAPPY_DEALT.size() == 1);
        until(10, "its client: its knife back in its hand with a glitch; back in its head, its keys its own", () ->
                com.omori.omorimod.client.ThrownKnife.glitchingForTests(mc.player) && !com.omori.omorimod.client.HappyClient.cameraForTests()
                        && !com.omori.omorimod.client.FollowUpClient.locked()
                        && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.GLITCH);
        step(1, () -> screenshot("omoritest_happy_trickshot_glitch_1.png"));
        step(3, () -> screenshot("omoritest_happy_trickshot_glitch_2.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(2, () -> screenshot("omoritest_happy_trickshot_glitch_3.png"));
        serverUntil(30, "...and that is all of it: nothing more dealt", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null
                && HAPPY_DEALT.size() == 1);
        step(3, () -> {
            check("...its knife in its hand again", !com.omori.omorimod.client.ThrownKnife.glitchingForTests(mc.player)
                    && !com.omori.omorimod.client.KnifeDisplay.shown(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, mc.player.getMainHandItem()).isEmpty());
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        // A block in its way is a step to it as it runs; a wall, the end of it.
        commands(1, clear, arena, "followup energy 10", "execute in minecraft:overworld run fill 996 -60 1009 1005 -60 1009 stone",
                "summon minecraft:husk 1000.5 -60 1024.5 {" + still + "}");
        serverCheck(8, "(a row of blocks across its way, a husk 24 blocks off past it)", player -> {
            HAPPY_DEALT.clear();
            return happyHusk(player) != null;
        });
        happyTrickshot(mc, "the husk past the row of blocks");
        serverUntil(140, "a block high in its way: over it as it runs, and its kick lands all the same", player -> HAPPY_DEALT.size() == 2);
        serverUntil(60, "(over)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, clear, "execute in minecraft:overworld run fill 996 -60 1009 1005 -60 1009 air", arena, "followup energy 10",
                "summon minecraft:husk 1000.5 -60 1024.5 {" + still + "}");
        serverCheck(8, "(a husk 24 blocks off again)", player -> {
            HAPPY_DEALT.clear();
            return happyHusk(player) != null;
        });
        happyTrickshot(mc, "the husk");
        serverUntil(10, "(used)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == trickshot);
        commands(1, "execute in minecraft:overworld run fill 992 -60 1008 1009 -56 1008 stone");
        serverUntil(80, "a wall come between them as it runs: it gets nowhere: no more of it, its knife back in its hand with a glitch", player ->
                com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 4 && HAPPY_DEALT.size() == 1);
        serverUntil(40, "...over; whom its knife was in let go of (its mind back on)", player -> {
            Husk husk = happyHusk(player);
            return com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null && husk != null && !husk.isNoAi();
        });
        commands(1, clear, "execute in minecraft:overworld run fill 992 -60 1008 1009 -56 1008 air", arena, "followup energy 10");
        // On a player (a test player): seen held with its knife in it; kicked, it is thrown and down after, harder than a TRIP throws.
        serverCheck(8, "(a test player sixteen blocks before OMORI)", player -> {
            done[0] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1016.5), 180, 1024, false);
            HAPPY_DEALT.clear();
            return done[0] != null;
        });
        happyTrickshot(mc, "the test player");
        until(60, "whom its knife is in, a player: seen held there, bent over it", () -> {
            var there = clientPlayerNamed(mc, "Test1");
            return there != null && com.omori.omorimod.client.HappyClient.actForTests(there) == com.omori.omorimod.network.HappyActPayload.PINNED;
        });
        step(4, () -> screenshot("omoritest_happy_trickshot_player_pinned.png"));
        serverCheck(1, "...held for the server too (nothing of its own to do)", player -> com.omori.omorimod.followup.FollowUps.held((ServerPlayer) done[0]));
        serverUntil(120, "its kick lands on it", player -> {
            was[0] = HAPPY_DEALT.size() == 2 ? was[0] : done[0].position();
            return HAPPY_DEALT.size() == 2;
        });
        until(20, "...thrown, and down after: on its back, as one shoved over (harder: longer in the air)", () -> {
            var there = clientPlayerNamed(mc, "Test1");
            return there != null && com.omori.omorimod.client.FollowUpClient.actForTests(there) == com.omori.omorimod.network.FollowUpActPayload.DOWN_HARD
                    && com.omori.omorimod.client.HappyClient.actForTests(there) != com.omori.omorimod.network.HappyActPayload.PINNED;
        });
        step(14, () -> screenshot("omoritest_happy_trickshot_player_down.png"));
        serverCheck(30, "...thrown some seven blocks (sixteen blocks' run), down until it has got up again", player -> {
            double thrown = done[0].position().subtract(was[0]).horizontalDistance();
            LOGGER.info("[OMORITEST] TRICKSHOT on a test player: thrown {} blocks; held still: {}", thrown, com.omori.omorimod.followup.FollowUps.held((ServerPlayer) done[0]));
            return thrown > 5.5 && thrown < 10 && com.omori.omorimod.followup.FollowUps.held((ServerPlayer) done[0]);
        });
        // One its knife is in, as its own client has it (this client's player, told so): knocked back, then held where it is.
        commands(1, "testplayer remove", clear, arena, "followup energy 10");
        step(20, () -> {
            com.omori.omorimod.client.HappyClient.showForTests(mc.player, -1, com.omori.omorimod.network.HappyActPayload.PINNED, 60, 4);
            mc.options.keyLeft.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        step(8, () -> was[0] = mc.player.position());
        step(20, () -> {
            double moved = mc.player.position().subtract(was[0]).length();
            LOGGER.info("[OMORITEST] a player a TRICKSHOT's knife is in (its keys to go left and to leap held): moved {} blocks in a second", moved);
            check("a player with that knife in it: held where it is by its own client, its keys doing nothing", moved < 0.05
                    && com.omori.omorimod.client.FollowUpClient.locked());
            com.omori.omorimod.client.HappyClient.showForTests(mc.player, -1, com.omori.omorimod.network.HappyActPayload.NONE, 0, 0);
        });
        step(12, () -> {
            check("...let go of: its keys its own again, and off it goes", !com.omori.omorimod.client.FollowUpClient.locked()
                    && mc.player.position().subtract(was[0]).horizontalDistance() > 0.5);
            mc.options.keyLeft.setDown(false);
            mc.options.keyJump.setDown(false);
        });

        // FRENZY (the user's: "se posiciona para tomar impulso y con un muy potente dash empieza a correr a un 200% su velocidad
        // sin la opcion de parar o frenar ... se multiplicara por 3 el rango de golpeo ... durante 5 segundos ... si no se
        // golpea a nadie en ese tiempo omori hara un frenado rapido ... si omori golpea a alguien ... lockeara a su objetivo
        // ... reducira su velocidad de sprint a 150% subiendo un 3% por cada segundo ... vista en tercera persona en la que el
        // jugador solo podra dirigir hacia que direccion gira omori con el raton ... estilo guitar hero ... fallar las teclas
        // aqui hara que salgan misses completos ... carriles de la tecla s d y finalmente f ... la animacion total durara como
        // 15 segundos ... todas las teclas haciendo una barra que requiere presionarlas todas al mismo tiempo ... un corte
        // lateral con un 30% del daño de la habilidad con efectos de impact frame ... empujando al objetivo 6 bloques y
        // tirandolo al suelo si es un jugador ... subira un nivel de emocion ... por cada 5 segundos ... si el jugador falla un
        // 10% de todas las marcas o la barra de marcas finales la animacion terminara ... resbalandose rodando recibiendo un
        // poco de daño y clavando su cuchillo en el suelo").
        section("happy.frenzy");
        // (Run after another of these parts: whatever that one left going on is over first.)
        serverUntil(130, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        int chord = com.omori.omorimod.followup.FrenzyChart.chord(), most = com.omori.omorimod.followup.FrenzyChart.mostMissed();
        int hit = com.omori.omorimod.followup.FrenzyChart.HIT, tooSoon = com.omori.omorimod.followup.FrenzyChart.EARLY,
                tooLate = com.omori.omorimod.followup.FrenzyChart.LATE, pending = com.omori.omorimod.followup.FrenzyChart.PENDING;
        // Its marks and their count, the rules by themselves (nothing of the game in them).
        step(1, () -> {
            var marks = com.omori.omorimod.followup.FrenzyChart.marks();
            int[] per = new int[4];
            float[] first = {-1, -1, -1, -1};
            int[] bySecond = new int[16];
            boolean order = true;
            for (int i = 0; i < chord; i++) {
                var mark = marks.get(i);
                per[mark.lane()]++;
                first[mark.lane()] = first[mark.lane()] < 0 ? mark.at() : first[mark.lane()];
                bySecond[(int) (mark.at() / 20)]++;
                order &= i == 0 || mark.at() >= marks.get(i - 1).at();
            }
            LOGGER.info("[OMORITEST] FRENZY's marks: {} and the last, all four at once, at {} ticks; a lane's each: {}; each lane's first at {}; a second's each: {};"
                    + " {} missed end it", chord, marks.get(chord).at(), java.util.Arrays.toString(per), java.util.Arrays.toString(first), java.util.Arrays.toString(bySecond), most);
            check("its marks: the first at its very beginning (its click's own); its click's lane alone at first, S's from 3.5 seconds, D's from 6.5, F's from 9.5;"
                            + " faster and faster (three a second at first, six or more by its end), fifteen seconds of them; then all four at once",
                    order && marks.get(0).at() == 0 && marks.get(0).lane() == 0 && first[1] >= 70 && first[1] < 77 && first[2] >= 130 && first[2] < 136
                            && first[3] >= 190 && first[3] < 195 && bySecond[0] + bySecond[1] <= 7 && bySecond[13] + bySecond[14] >= 12
                            && marks.get(chord - 1).at() > 290 && marks.get(chord - 1).at() <= 300
                            && marks.get(chord).lane() == com.omori.omorimod.followup.FrenzyChart.ALL && chord >= 60 && chord <= 90 && most == (int) Math.ceil((chord + 1) * 0.1));
            var judge = new com.omori.omorimod.followup.FrenzyChart.Judge();
            float second = marks.get(1).at(), third = marks.get(2).at(), fourth = marks.get(3).at();
            check("the count: its first mark is hit by itself; a key as a mark is due: hit; the same key again right then: nothing more", judge.verdict(0) == hit
                    && judge.press(0, second + 0.5F) == 1 && judge.verdict(1) == hit && judge.press(0, second + 1.4F) == -1 && judge.verdict(2) == pending);
            check("...a key for a mark on its bar and not due yet: that mark missed; pressed again as it is due: nothing more, the one after it still to come",
                    judge.press(0, third - 4) == 2 && judge.verdict(2) == tooSoon && judge.press(0, third) == -1 && judge.verdict(3) == pending
                            && judge.press(0, fourth - 1) == 3 && judge.verdict(3) == hit && judge.missed() == 1);
            check("...another lane's key before that lane has a mark on its bar: nothing, and nothing lost", judge.press(1, fourth + 1) == -1 && judge.missed() == 1);
            int late = judge.pass(marks.get(4).at() + 2.1F);
            check("...no key by the end of its time: missed", late == 4 && judge.verdict(4) == tooLate && judge.missed() == 2 && !judge.failed());
            var none = new com.omori.omorimod.followup.FrenzyChart.Judge();
            none.pass(marks.get(most).at() + 2.1F);
            check("...a tenth of them all missed (" + most + "): it has come to nothing", none.missed() == most && none.failed() && !none.done());
            var all = new com.omori.omorimod.followup.FrenzyChart.Judge();
            float last = marks.get(chord).at();
            for (int i = 1; i < chord; i++) {
                all.pass(marks.get(i).at());
                all.press(marks.get(i).lane(), marks.get(i).at());
            }
            boolean three = all.missed() == 0 && all.press(0, last - 0.5F) == -1 && all.press(1, last) == -1 && all.press(2, last + 0.3F) == -1 && !all.done();
            check("...every mark hit, then the last, all four at once: three of its keys are not it; the fourth, within its time: kept up to the end",
                    three && all.press(3, last + 1) == chord && all.done() && !all.failed());
            var soon = new com.omori.omorimod.followup.FrenzyChart.Judge();
            for (int i = 1; i < chord; i++) {
                soon.pass(marks.get(i).at());
                soon.press(marks.get(i).lane(), marks.get(i).at());
            }
            check("...a key a little before the last one's time (a slip at the marks before it): nothing lost; right before it: too soon, it has come to nothing",
                    soon.press(3, last - 12) == -1 && !soon.failed() && soon.press(2, last - 5) == chord && soon.failed());
            var slow = new com.omori.omorimod.followup.FrenzyChart.Judge();
            for (int i = 1; i < chord; i++) {
                slow.pass(marks.get(i).at());
                slow.press(marks.get(i).lane(), marks.get(i).at());
            }
            slow.press(0, last);
            slow.press(1, last);
            slow.press(2, last);
            check("...only three of its keys for the last one, its time over: it has come to nothing", slow.pass(last + 2.1F) == chord && slow.failed() && !slow.done());
        });
        // Nobody hit: it runs its five seconds, whatever its keys say, and stops.
        commands(1, "emotion @s happy", clear, "testplayer remove", arena, "followup energy 10");
        step(10, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.setScreen(new SkillWheelScreen());
        });
        step(4, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + frenzy.slot()));
        serverUntil(10, "FRENZY chosen on its wheel with 10 ENERGY: all of it taken; it sets itself to take off first", player ->
                com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == frenzy && OmoriBattle.energy(player) == 0
                        && com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 10);
        step(2, () -> {
            was[0] = mc.player.position();
            check("...its client: down like a runner on its marks, its keys doing nothing", mc.screen == null
                    && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.WINDUP
                    && com.omori.omorimod.client.FollowUpClient.locked());
            mc.options.keyLeft.setDown(true);
        });
        step(6, () -> {
            check("...its key to go left held meanwhile: where it was all the same", mc.player.position().subtract(was[0]).horizontalDistance() < 0.05
                    && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.WINDUP);
            mc.options.keyLeft.setDown(false);
        });
        serverUntil(20, "...and off: its run, its knife reaching three times as far (9 blocks)", player ->
                com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 11 && near(player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), 9));
        step(1, () -> speeds[0] = happyPlain(mc.player));
        step(4, () -> was[0] = mc.player.position());
        step(10, () -> {
            Vec3 went = mc.player.position().subtract(was[0]);
            speeds[2] = went.z / 10;
            LOGGER.info("[OMORITEST] FRENZY's run: {} blocks a tick with no key held ({} times as fast as it runs: {}); sideways {}", speeds[2], speeds[2] / speeds[0],
                    speeds[0], went.x);
            check("its run: straight on with no key held, twice as fast as it runs; shown under its ENERGY bar with how long is left of it",
                    speeds[2] / speeds[0] > 1.9 && speeds[2] / speeds[0] < 2.1 && Math.abs(went.x) < 0.05 && !com.omori.omorimod.client.FollowUpClient.locked()
                            && com.omori.omorimod.network.FollowUpStatePayload.armed() == frenzy);
            screenshot("omoritest_happy_frenzy_run.png");
            was[0] = mc.player.position();
            mc.options.keyDown.setDown(true);
        });
        step(10, () -> {
            double went = (mc.player.getZ() - was[0].z) / 10;
            check("...its key to go back held: it runs on as fast (it cannot stop)", went / speeds[0] > 1.9);
            mc.options.keyDown.setDown(false);
            mc.player.setYRot(90);
            was[0] = mc.player.position();
        });
        step(10, () -> {
            Vec3 went = mc.player.position().subtract(was[0]);
            LOGGER.info("[OMORITEST] FRENZY's run, turned a quarter to its right with the mouse: went {}", went);
            check("...turned with the mouse: it runs the way it looks", -went.x / 10 / speeds[0] > 1.8 && Math.abs(went.z) < 1.5);
            mc.player.setYRot(0);
        });
        serverUntil(100, "five seconds and nobody hit: it stops (its feet dug in), its knife's reach as ever", player ->
                com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 12 && near(player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), 3));
        until(40, "...and that is all: its keys its own again", () -> !com.omori.omorimod.client.FollowUpClient.locked()
                && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == -1);
        serverCheck(2, "...over, nothing dealt", player -> {
            int[] ended = com.omori.omorimod.followup.HappyFollowUps.lastFrenzyForTests(player);
            return com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null && ended != null && ended[0] == 0 && ended[1] == 3;
        });
        // Its start and its run seen from one side.
        commands(1, clear, arena, "followup energy 10");
        step(10, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.options.hideGui = true;
            cameraAt(new Vec3(1005.0, -58.6, 1001.4), new Vec3(1000.5, -59.2, 1000.9));
        });
        serverCheck(2, "(FRENZY, for its pictures)", player -> com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, frenzy));
        for (int shot = 1; shot <= 4; shot++) {
            int which = shot;
            step(3, () -> screenshot("omoritest_happy_frenzy_start_" + which + ".png"));
        }
        step(1, () -> cameraAt(new Vec3(1005.4, -58.6, 1012.0), new Vec3(1000.5, -59.1, 1011.2)));
        until(60, "(its run, by the camera)", () -> mc.player.getZ() >= 1010.6);
        step(1, () -> screenshot("omoritest_happy_frenzy_run_side.png"));
        serverUntil(120, "(to its end)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        step(2, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        // A player hit in its run (a test player): driven on before it for fifteen seconds, every mark hit; its last cut.
        for (int play = 0; play < 3; play++) {
            int which = play;
            // 0: on a test player, every mark hit. 1: on a husk, no key at all. 2: on a husk, every mark but the last, with three of its four keys.
            String whom = play == 0 ? "a test player" : "a husk";
            String tag = "omoritest_happy_frenzy_" + (play == 0 ? "all" : play == 1 ? "none" : "last");
            commands(1, "emotion @s happy", clear, "testplayer remove", arena, "followup energy 10");
            if (play > 0) {
                commands(1, "summon minecraft:husk 1000.5 -60 1022.5 {" + still + "}");
            }
            step(10, () -> {
                cameraAt(null, null);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
                mc.player.setYRot(0);
                mc.player.setXRot(0);
                com.omori.omorimod.client.DamagePopups.forgetSeenForTests();
                track.clear();
                count[0] = 0;
                count[1] = com.omori.omorimod.client.ImpactFrame.drawnForTests();
                count[2] = com.omori.omorimod.client.HappyClient.lastCutsForTests();
            });
            serverCheck(3, "(" + whom + " 22 blocks before a HAPPY OMORI; FRENZY)", player -> {
                done[0] = which == 0 ? com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1022.5), 180, 1024, false) : happyHusk(player);
                HAPPY_DEALT.clear();
                player.setHealth(player.getMaxHealth());
                heart[0] = done[0] == null ? 0 : done[0].getHealth();
                heart[1] = player.getHealth();
                return done[0] != null && EmotionUtil.get(player) == Emotion.HAPPY && com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, frenzy);
            });
            until(60, "its run: whom it runs at reached by its knife from eight blocks off (three times as far as ever); clicked for there", () -> {
                var there = which == 0 ? clientPlayerNamed(mc, "Test1") : huskAhead(mc);
                if (there == null || com.omori.omorimod.client.HappyClient.actForTests(mc.player) != com.omori.omorimod.network.HappyActPayload.RUN) {
                    return false;
                }
                double far = there.position().subtract(mc.player.position()).horizontalDistance();
                boolean aimed = mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult at && at.getEntity() == there;
                if (far > 8.3 || !aimed) {
                    return false;
                }
                LOGGER.info("[OMORITEST] FRENZY: clicked for from {} blocks off (its knife reaches {})", far, mc.player.entityInteractionRange());
                KeyMapping.click(mc.options.keyAttack.getKey());
                return far > 4.5;
            });
            serverUntil(10, "its knife hit lands: it drives it on before it; nothing hurts OMORI meanwhile", player ->
                    com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 13 && !player.hurt(player.damageSources().generic(), 4)
                            && (which == 0 ? com.omori.omorimod.followup.FollowUps.held((ServerPlayer) done[0]) : ((Husk) done[0]).isNoAi()));
            until(10, "its client: seen from behind and above (a camera of its own), its marks' bars up, its first mark its click's own; whom it drives shown right"
                    + " before it", () -> {
                var there = which == 0 ? clientPlayerNamed(mc, "Test1") : huskAhead(mc);
                var judge = com.omori.omorimod.client.FrenzyBar.judgeForTests();
                return com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.PUSH
                        && com.omori.omorimod.client.HappyClient.cameraForTests() && judge != null && judge.verdict(0) == hit
                        && com.omori.omorimod.client.FrenzyBar.drawnForTests() != null && there != null && com.omori.omorimod.client.HappyClient.carriedForTests(there)
                        && com.omori.omorimod.client.FollowUpClient.locked();
            });
            step(1, () -> {
                // (The user's, having played it: "en vez de que sea de izquierda a derecha las marcas sean de arriva a bajo y
                // este el carril en un lateral de la pantalla".)
                int[] bars = com.omori.omorimod.client.FrenzyBar.drawnForTests();
                int wide = mc.getWindow().getGuiScaledWidth(), high = mc.getWindow().getGuiScaledHeight();
                LOGGER.info("[OMORITEST] FRENZY's lanes drawn at {} (x, y, width, height) of a screen {} by {}", java.util.Arrays.toString(bars), wide, high);
                check("its marks' lanes stand on end down the right side of its screen: far taller than wide, all four within its right third, clear of its top and"
                        + " its bottom", bars != null && bars[3] > bars[2] * 2 && bars[0] > wide * 2 / 3 && bars[0] + 4 * 18 <= wide && bars[1] >= 10
                        && bars[1] + bars[3] <= high - 10);
            });
            step(1, () -> alongside = () -> {
                happyPlay(count, index -> which == 1, which == 2 ? 3 : 4);
                float t = com.omori.omorimod.client.FrenzyBar.timeForTests();
                track.add(new double[]{t, mc.player.getX(), mc.player.getZ(), mc.player.getYRot()});
                // (Turned with the mouse all the while, as its player might: round and round, to its left. Fifteen seconds
                // straight on would take it a hundred and fifty blocks off.)
                if (which != 1 && t >= 8 && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.PUSH) {
                    mc.player.setYRot(mc.player.getYRot() - 3);
                }
            });
            if (play == 0) {
                // (Pictures of it as its bars come and its marks quicken.)
                int[] shots = {8, 40, 66, 100, 126, 160, 186, 230, 270, 296};
                for (int i = 0; i < shots.length; i++) {
                    int at = shots[i], shot = i + 1;
                    until(120, "(" + at + " ticks in)", () -> com.omori.omorimod.client.FrenzyBar.timeForTests() >= at || com.omori.omorimod.client.FrenzyBar.timeForTests() < 0);
                    step(1, () -> screenshot(tag + "_" + (shot < 10 ? "0" : "") + shot + "_at_" + at + ".png"));
                }
                // (In one of these ticks: where its client has run to comes now and then two ticks at once, past whom it drives on.)
                serverUntil(8, "(a little before its last mark) whom it drives on is right before it the way it faces, round as its player turns it; MANIC by now"
                        + " (a stage happier every five seconds)", player -> {
                    Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot());
                    Vec3 to = done[0].position().subtract(player.position());
                    LOGGER.info("[OMORITEST] FRENZY, driving: its target {} blocks before it, {} to its side; OMORI faces {}, feels {}, is at {}", to.dot(ahead),
                            to.subtract(ahead.scale(to.dot(ahead))).horizontalDistance(), player.getYRot(), EmotionUtil.get(player), player.position());
                    // (As the server has the two of them between its ticks: OMORI a tick's run on from where its target was put before it.)
                    return to.dot(ahead) > 0.05 && to.dot(ahead) < 1.7 && to.subtract(ahead.scale(to.dot(ahead))).horizontalDistance() < 0.6
                            && Math.abs(Mth.wrapDegrees(player.getYRot())) > 5 && EmotionUtil.get(player) == Emotion.MANIC;
                });
                until(40, "every mark hit: the last one, all four at once: its last cut", () ->
                        com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.FINISH);
                serverCheck(1, "(where whom it drove on was as its last cut began)", player -> {
                    was[2] = done[0].position();
                    return true;
                });
                for (int shot = 1; shot <= 6; shot++) {
                    int one = shot;
                    step(shot == 1 ? 1 : 3, () -> screenshot(tag + "_finish_" + one + ".png"));
                }
                until(50, "...over: back in its head, its keys its own", () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == -1
                        && !com.omori.omorimod.client.HappyClient.cameraForTests() && !com.omori.omorimod.client.FollowUpClient.locked());
                step(1, () -> {
                    alongside = null;
                    var judge = com.omori.omorimod.client.FrenzyBar.judgeForTests();
                    // (How fast it drove it on a little after it began, and by its end: 1.5 times as fast as it runs, and 3% more each second.)
                    double early = -1, lateOn = -1;
                    for (int i = 10; i < track.size(); i++) {
                        double[] now = track.get(i), before = track.get(i - 10);
                        double went = Math.hypot(now[1] - before[1], now[2] - before[2]) / (now[0] - before[0]);
                        if (before[0] >= 6 && early < 0) {
                            early = went;
                        }
                        if (before[0] >= 60 && before[0] < 90) {
                            lateOn = went;
                        }
                    }
                    LOGGER.info("[OMORITEST] FRENZY, every mark hit: {} missed of {}; drove it on at {} blocks a tick at first ({} times as fast as it runs), {} three"
                            + " seconds on; impact frames drawn: {}", judge == null ? -1 : judge.missed(), chord + 1, early, early / speeds[0], lateOn,
                            com.omori.omorimod.client.ImpactFrame.drawnForTests() - count[1]);
                    check("...driven on at one and a half times its running speed at first, faster a little later; its last cut's impact frames seen",
                            early / speeds[0] > 1.4 && early / speeds[0] < 1.62 && lateOn > early && com.omori.omorimod.client.ImpactFrame.drawnForTests() > count[1]);
                    check("...and that last cut itself seen over whom it throws: the biggest of them all, level",
                            com.omori.omorimod.client.HappyClient.lastCutsForTests() == count[2] + 1);
                });
                until(10, "whom it cut its last: a player: seen down on its back (thrown harder than a TRIP throws)", () -> {
                    var there = clientPlayerNamed(mc, "Test1");
                    return there != null && com.omori.omorimod.client.FollowUpClient.actForTests(there) == com.omori.omorimod.network.FollowUpActPayload.DOWN_HARD;
                });
                step(1, () -> screenshot(tag + "_down.png"));
                serverCheck(1, "...down for the server too (nothing of its own to do until it has got up)", player -> com.omori.omorimod.followup.FollowUps.held((ServerPlayer) done[0]));
                serverCheck(24, "all its cuts (on a player fourteen knife hits' worth in all, followup/Ultis; seven tenths of that between them, each its share, dealt as FRENZY's"
                        + " own: never a MISS) and its last (the other three tenths), which throws whom it cut about six blocks on from where it had driven it", player -> {
                    double knife = player.getAttributeValue(Attributes.ATTACK_DAMAGE), worth = com.omori.omorimod.followup.Ultis.FRENZY_WORTH;
                    int[] ended = com.omori.omorimod.followup.HappyFollowUps.lastFrenzyForTests(player);
                    double sum = 0, lastCut = HAPPY_DEALT.isEmpty() ? 0 : HAPPY_DEALT.get(HAPPY_DEALT.size() - 1)[0];
                    boolean own = true;
                    for (int i = 0; i < HAPPY_DEALT.size() - 1; i++) {
                        sum += HAPPY_DEALT.get(i)[0];
                        own &= HAPPY_DEALT.get(i)[1] == 2;
                    }
                    double thrown = done[0].position().subtract(was[2]).horizontalDistance();
                    LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] FRENZY, every mark hit: %d cuts dealt (ended %d), %.2f knife hits' worth between them, its"
                                    + " last %.2f; its target took %.1f HEART, is %.2f blocks from where it was as that last cut began; OMORI feels %s",
                            ended == null ? -1 : ended[0], ended == null ? -1 : ended[1], sum / knife, lastCut / knife, heart[0] - done[0].getHealth(), thrown,
                            EmotionUtil.get(player)));
                    // (Driven on some two blocks more as that cut is wound up, then thrown its six.)
                    return ended != null && ended[1] == 1 && ended[0] >= chord - 3 && HAPPY_DEALT.size() == ended[0] + 1 && own
                            && Math.abs(sum / knife - 0.7 * worth * ended[0] / chord) < 0.15 && Math.abs(lastCut / knife - 0.3 * worth) < 0.05 && thrown > 6 && thrown < 11.5
                            && player.getHealth() >= heart[1] && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null;
                });
                continue;
            }
            // (A husk: no key at all, or every mark but the last with three keys only.)
            if (play == 1) {
                int[] shots = {12, 30, 44};
                for (int at : shots) {
                    until(80, "(" + at + " ticks in)", () -> com.omori.omorimod.client.FrenzyBar.timeForTests() >= at || com.omori.omorimod.client.FrenzyBar.timeForTests() < 0);
                    step(1, () -> screenshot(tag + "_at_" + at + ".png"));
                }
            } else {
                until(340, "(to its last mark, every one before it hit)", () -> com.omori.omorimod.client.FrenzyBar.timeForTests() >= com.omori.omorimod.followup.FrenzyChart.marks().get(chord).at() - 3
                        || com.omori.omorimod.client.FrenzyBar.timeForTests() < 0);
                step(1, () -> screenshot(tag + "_before.png"));
            }
            until(120, play == 1 ? "no key for its marks: " + most + " of them missed (a tenth of them all): it slips" : "its last mark with three of its four keys: it slips",
                    () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.FAIL);
            int[] slips = {1, 4, 7, 10, 14, 20, 28};
            for (int i = 0; i < slips.length; i++) {
                int shot = i + 1, wait = i == 0 ? 1 : slips[i] - slips[i - 1];
                step(wait, () -> screenshot(tag + "_slip_" + shot + ".png"));
            }
            until(40, "...over: back in its head, its keys its own", () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == -1
                    && !com.omori.omorimod.client.HappyClient.cameraForTests() && !com.omori.omorimod.client.FollowUpClient.locked());
            step(1, () -> alongside = null);
            serverCheck(4, play == 1 ? "it slipped: hurt a little (a twentieth of its HEART), only its first cut dealt; the husk let go of, not thrown"
                    : "it slipped at the very end: every cut dealt but its last; hurt a little; the husk let go of, not thrown", player -> {
                int[] ended = com.omori.omorimod.followup.HappyFollowUps.lastFrenzyForTests(player);
                Husk husk = (Husk) done[0];
                float hurt = heart[1] - player.getHealth(), should = Math.max(2, player.getMaxHealth() * 0.05F);
                LOGGER.info("[OMORITEST] FRENZY, slipped ({}): {} cuts dealt (ended {}), OMORI hurt {} (it should: {}); MISS shown {} times; the husk's mind on: {}",
                        which == 1 ? "no key" : "its last mark", ended == null ? -1 : ended[0], ended == null ? -1 : ended[1], hurt, should,
                        com.omori.omorimod.client.DamagePopups.seenForTests(Popup.MISS), !husk.isNoAi());
                // (What its slip takes of it: that much before its DEFENSE has its say.)
                return ended != null && ended[1] == 2 && (which == 1 ? ended[0] == 1 : ended[0] >= chord - 3) && HAPPY_DEALT.size() == ended[0]
                        && hurt > 0.4 && hurt <= should + 0.01 && !husk.isNoAi() && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null;
            });
            if (play == 1) {
                step(1, () -> check("...a MISS shown for each mark missed", com.omori.omorimod.client.DamagePopups.seenForTests(Popup.MISS) >= most - 1));
            }
        }

        // Its last cut's impact frames, one at a time (each is on the screen a twentieth of a second: kept there for its picture).
        commands(1, clear, "testplayer remove", arena, "emotion @s manic", "summon minecraft:husk 1000.5 -60 1003.2 {" + still + "}");
        step(10, () -> {
            mc.options.hideGui = false;
            cameraAt(new Vec3(1004.4, -58.3, 1000.0), new Vec3(1000.5, -59.0, 1002.0));
        });
        for (int frame = 1; frame <= 4; frame++) {
            int one = frame;
            step(2, () -> com.omori.omorimod.client.ImpactFrame.holdForTests(one));
            step(3, () -> screenshot("omoritest_happy_frenzy_impact_" + one + ".png"));
        }
        step(1, () -> {
            com.omori.omorimod.client.ImpactFrame.holdForTests(-1);
            cameraAt(null, null);
        });

        // The second round's, the user having played them ("algunas veces al terminar la animacion omori se queda bugeado, no
        // se porque puede ocurrir ... en las animaciones limita como se mueve la cabeza de omori ya que por el angulo mirar
        // hacia en frente hace que incline la cabeza por encima de lo que es fisicamente possible y añade trails y effectos
        // segun la velocidad a la que corra omori"): what a motion leaves of its body as it ends, its neck, its trails.
        section("happy.motion");
        // (Run after another of these parts: whatever that one left going on is over first.)
        serverUntil(130, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, "emotion @s happy", clear, "testplayer remove", arena, "followup energy 10");
        step(10, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
        });
        step(6, () -> check("(standing, in none of them: its model's head and chest where the game has them; no trail of it)",
                com.omori.omorimod.client.DefeatClient.leftoverForTests(happyModel(mc)) == 0 && com.omori.omorimod.client.HappyClient.trailForTests(mc.player) == -1
                        && com.omori.omorimod.client.HappyClient.trailsForTests() == 0));
        // From one moment of a skill into the next (FRENZY: it sets itself, then its run: the server's word of its run comes
        // a tick or two after its start's own time is up): its body its motion's all through.
        serverCheck(2, "(FRENZY: it sets itself, then runs)", player -> com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, frenzy));
        step(1, () -> {
            count[0] = 0;
            count[1] = 0;
            alongside = () -> {
                if (com.omori.omorimod.client.HappyClient.actForTests(mc.player) != -1) {
                    count[1]++;
                } else if (count[1] > 0) {
                    count[0]++;
                }
            };
        });
        until(40, "(running)", () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.RUN
                && com.omori.omorimod.client.HappyClient.dataForTests(mc.player) == 0 && com.omori.omorimod.client.HappyClient.timeForTests(mc.player) > 6);
        step(1, () -> {
            LOGGER.info("[OMORITEST] FRENZY, from its start into its run: {} ticks in one or the other, {} with neither", count[1], count[0]);
            check("from its setting itself into its run: in one or the other every tick, none with neither between the two", count[0] == 0 && count[1] > 12);
            speeds[3] = 0;
            alongside = () -> speeds[3] = Math.max(speeds[3], com.omori.omorimod.client.DefeatClient.leftoverForTests(happyModel(mc)));
        });
        // A motion gone all at once in the middle of itself (as its dash was, its SPRINT's time up in the middle of it; as
        // any other may be): nothing of it left on its body. Its run: its chest far forward, turning with each stride.
        step(12, () -> {
            alongside = null;
            LOGGER.info("[OMORITEST] in FRENZY's run its model's head and chest are up to {} off where the game has them (pixels to a side, radians tilted)", speeds[3]);
            check("in its run its model's head and chest are off where the game has them (its chest leaning and turning: its neck off to one side)", speeds[3] > 0.2);
            screenshot("omoritest_happy_motion_run.png");
            com.omori.omorimod.client.HappyClient.dropForTests(mc.player);
        });
        step(3, () -> {
            float left = com.omori.omorimod.client.DefeatClient.leftoverForTests(happyModel(mc));
            LOGGER.info("[OMORITEST] that motion gone all at once: {} of it left on its model", left);
            check("that motion gone all at once, in the middle of it: its head and chest back where the game has them the next time it is drawn (they stayed"
                    + " as that motion had left them: its head off to one side of its body for good)", left == 0);
            screenshot("omoritest_happy_motion_dropped.png");
        });
        // Its dash begun in its SPRINT's last moments: all of it all the same, three blocks past whom it cuts (it ended with
        // its SPRINT's own time, in the middle of its cut).
        serverUntil(130, "(that FRENZY over)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        commands(1, clear, arena, "followup energy 10", "summon minecraft:husk 1000.5 -60 1005.2 {" + still + "}");
        step(12, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            track.clear();
        });
        serverCheck(2, "(SPRINT, a husk before it)", player -> happyHusk(player) != null && com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, sprint));
        until(120, "(SPRINT's last moments: a quarter of a second left of it)", () -> com.omori.omorimod.network.FollowUpStatePayload.armed() == sprint
                && com.omori.omorimod.network.FollowUpStatePayload.armedLeftMs() >= 0 && com.omori.omorimod.network.FollowUpStatePayload.armedLeftMs() <= 250);
        serverCheck(1, "(its knife hit at its fastest, right then)", player -> {
            Husk husk = happyHusk(player);
            boolean ok = husk != null && com.omori.omorimod.followup.HappyFollowUps.chargeForTests(player, 1);
            if (ok) {
                HAPPY_DEALT.clear();
                was[0] = player.position();
                was[1] = husk.position();
                husk.invulnerableTime = 0;
                fullSwing(player);
                player.attack(husk);
            }
            return ok;
        });
        step(1, () -> alongside = () -> track.add(new double[]{mc.player.getX(), mc.player.getZ(), com.omori.omorimod.client.HappyClient.dashingForTests(mc.player) ? 1 : 0}));
        until(8, "(its dash)", () -> com.omori.omorimod.client.HappyClient.dashingForTests(mc.player));
        step(3, () -> screenshot("omoritest_happy_motion_last_dash.png"));
        until(16, "(its dash over)", () -> !com.omori.omorimod.client.HappyClient.dashingForTests(mc.player));
        step(2, () -> {
            alongside = null;
            Vec3 way = was[1].subtract(was[0]).multiply(1, 0, 1).normalize();
            int dashed = 0;
            double past = -99;
            for (double[] at : track) {
                if (at[2] == 1) {
                    dashed++;
                    past = Math.max(past, new Vec3(at[0] - was[1].x, 0, at[1] - was[1].z).dot(way));
                }
            }
            float left = com.omori.omorimod.client.DefeatClient.leftoverForTests(happyModel(mc));
            LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] SPRINT's dash begun in its last moments: seen dashing %d ticks, ended %.2f blocks past the husk;"
                    + " after it: in %d, %.3f left on its model", dashed, past, com.omori.omorimod.client.HappyClient.actForTests(mc.player), left));
            check("its dash begun with a few ticks left of its SPRINT: all of it all the same, on three blocks past whom it cut", dashed >= 6 && past > 2.7 && past < 3.4);
            check("...and nothing of it left on its body after it: in none of them now, its head and chest where the game has them",
                    com.omori.omorimod.client.HappyClient.actForTests(mc.player) == -1 && left == 0);
            screenshot("omoritest_happy_motion_after_dash.png");
        });
        serverCheck(6, "...its cut dealt all the same (two knife hits' worth); its SPRINT over", player -> {
            double knife = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            return HAPPY_DEALT.size() == 1 && Math.abs(HAPPY_DEALT.get(0)[0] - 2 * knife) < 0.01 && com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null;
        });
        // Its neck, and its trails: SPRINT, seen from behind it.
        commands(1, clear, arena, "followup energy 10");
        step(12, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            count[2] = com.omori.omorimod.client.SpeedLines.drawnForTests();
        });
        serverCheck(2, "(SPRINT)", player -> com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, sprint));
        step(6, () -> {
            check("SPRINT, standing: no trail, nothing on its screen", com.omori.omorimod.client.HappyClient.trailForTests(mc.player) < 0.03F
                    && com.omori.omorimod.client.HappyClient.trailsForTests() == 0 && com.omori.omorimod.client.SpeedLines.drawnForTests() == count[2]);
            happyRun(mc, true);
        });
        // (At its fastest the tick it runs, now: its trail comes as its body gets up to that speed, over its first ticks.)
        step(3, () -> {
            speeds[3] = com.omori.omorimod.client.HappyClient.trailForTests(mc.player);
            LOGGER.info("[OMORITEST] SPRINT, three ticks of running (at {} of its fastest): {} of a trail", com.omori.omorimod.client.HappyClient.chargeForTests(mc.player), speeds[3]);
            screenshot("omoritest_happy_motion_trail_1.png");
        });
        until(40, "(at its fastest)", () -> com.omori.omorimod.client.HappyClient.chargeForTests(mc.player) >= 1);
        step(9, () -> {
            float trail = com.omori.omorimod.client.HappyClient.trailForTests(mc.player);
            LOGGER.info("[OMORITEST] SPRINT at its fastest: {} of a trail, {} drawn", trail, com.omori.omorimod.client.HappyClient.trailsForTests());
            check("its trail: little of it as it sets off, more up to its speed; drawn behind it in the world", speeds[3] < trail && trail > 0.4
                    && com.omori.omorimod.client.HappyClient.trailsForTests() == 1);
            screenshot("omoritest_happy_motion_trail_2.png");
        });
        // (Its player looking level, right up, right down: its head by its chest, never further back or forward from it
        // than a neck goes; its chest far forward meanwhile.)
        float[] looks = {0, -80, 70};
        String[] looking = {"level", "right up", "right down"};
        // (Seen from its side, by a camera of the test's own that goes along with it; its player's own keys do nothing to it
        // with the camera off it: kept running as its keys would have it.)
        step(1, () -> {
            com.omori.omorimod.client.KeysOff.offForTests = true;
            mc.options.hideGui = true;
            alongside = () -> {
                mc.player.zza = 1;
                mc.player.setSprinting(true);
                Vec3 at = mc.player.position();
                cameraAt(at.add(3.6, 1.5, 1.6), at.add(0, 0.95, 0.5));
            };
        });
        for (int i = 0; i < looks.length; i++) {
            int which = i;
            step(1, () -> mc.player.setXRot(looks[which]));
            step(4, () -> {
                var model = happyModel(mc);
                float back = model.head.xRot - model.body.xRot, round = Mth.wrapDegrees((float) Math.toDegrees(model.head.yRot - model.body.yRot)),
                        tilt = model.head.zRot - model.body.zRot;
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] SPRINT at its fastest, looking %s: its chest %.2f forward, its head %.2f from it (back: less"
                        + " than nothing), %.0f degrees round from it, %.2f tilted", looking[which], model.body.xRot, back, round, tilt));
                check("flat out, looking " + looking[which] + ": its chest far forward, its head no further back from it than a neck goes (nor forward, round or to"
                                + " a side)", model.body.xRot > 0.5F && back >= -com.omori.omorimod.client.FollowUpMotion.NECK_BACK - 0.02F
                                && back <= com.omori.omorimod.client.FollowUpMotion.NECK_FORWARD + 0.02F
                                && Math.abs(round) <= Math.toDegrees(com.omori.omorimod.client.FollowUpMotion.NECK_ROUND) + 1
                                && Math.abs(tilt) <= com.omori.omorimod.client.FollowUpMotion.NECK_TILT + 0.02F);
                screenshot("omoritest_happy_motion_neck_" + (which + 1) + ".png");
            });
        }
        // (In its own eyes: no trail of its own before them, it is behind it; its speed on its screen instead.)
        step(1, () -> {
            alongside = null;
            cameraAt(null, null);
            com.omori.omorimod.client.KeysOff.offForTests = false;
            mc.options.hideGui = false;
            mc.player.setXRot(0);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            count[2] = com.omori.omorimod.client.SpeedLines.drawnForTests();
        });
        step(9, () -> {
            LOGGER.info("[OMORITEST] SPRINT at its fastest, in its own eyes: its screen's streaks drawn {} times in nine ticks; trails drawn: {}",
                    com.omori.omorimod.client.SpeedLines.drawnForTests() - count[2], com.omori.omorimod.client.HappyClient.trailsForTests());
            check("in its own eyes: streaks in from the edges of its screen, no trail of its own before them",
                    com.omori.omorimod.client.SpeedLines.drawnForTests() > count[2] + 3 && com.omori.omorimod.client.HappyClient.trailsForTests() == 0);
            screenshot("omoritest_happy_motion_streaks.png");
            happyRun(mc, false);
        });
        until(30, "it stops running: its trail goes with its speed", () -> com.omori.omorimod.client.HappyClient.trailForTests(mc.player) < 0.03F);
        step(8, () -> count[2] = com.omori.omorimod.client.SpeedLines.drawnForTests());
        step(6, () -> {
            check("...and its screen's streaks", com.omori.omorimod.client.SpeedLines.drawnForTests() == count[2]);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        serverCheck(1, "(put an end to)", player -> {
            com.omori.omorimod.followup.HappyFollowUps.chargeForTests(player, 0);
            return true;
        });

        // The third round's, the user having played them again ("en frenzy faltan los slashes visuales cortando rapidamente al
        // objetivo desde diferentes direcciones ademas de que haya viariaciones en la animacion de los cortes para que no sea
        // todo el rato la misma animacion de corte"): FRENZY's cuts, each another way, each seen over whom it lands on.
        section("happy.cuts");
        // (Run after another of these parts: whatever that one left going on is over first.)
        serverUntil(130, "(nothing of these going on from before)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
        var cutMarks = com.omori.omorimod.followup.FrenzyChart.marks();
        int cutsChord = com.omori.omorimod.followup.FrenzyChart.chord();
        int pushAct = com.omori.omorimod.network.HappyActPayload.PUSH, failAct = com.omori.omorimod.network.HappyActPayload.FAIL;
        // Its arm's cuts as its marks have them: the rules by themselves.
        step(1, () -> {
            int[] used = new int[8];
            int spins = 0, same = 0, backAgain = 0, last = -1, before = -2, arm = 0;
            float lastAt = -1;
            StringBuilder said = new StringBuilder();
            for (int i = 0; i < cutsChord; i++) {
                if (cutMarks.get(i).at() - lastAt < 0.01F) {
                    // (The second of two marks at once: its arm's one cut.)
                    continue;
                }
                int kind = com.omori.omorimod.client.HappyClient.cutKindForTests(i);
                boolean spin = kind >= 100;
                kind %= 100;
                used[kind]++;
                arm++;
                spins += spin ? 1 : 0;
                same += kind == last ? 1 : 0;
                backAgain += !spin && kind == before ? 1 : 0;
                said.append(' ').append(kind).append(spin ? "*" : "");
                before = last;
                last = kind;
                lastAt = cutMarks.get(i).at();
            }
            int least = java.util.Arrays.stream(used).min().orElse(0), mostUsed = java.util.Arrays.stream(used).max().orElse(0);
            LOGGER.info("[OMORITEST] FRENZY's arm's cuts, one for each mark ({} of them; * spun into):{}; each way's count: {}", arm, said, java.util.Arrays.toString(used));
            check("its arm's cuts: every way a knife cuts (eight of them: level both ways, down and up along both diagonals, straight down, straight up), each as"
                    + " often as any other; no two running the same, nor one way, another, and the first again; a few of them spun right round into, while they"
                    + " still come slowly", least >= 6 && mostUsed - least <= 3 && same == 0 && backAgain == 0 && spins >= 3 && spins <= 8
                    && com.omori.omorimod.client.HappyClient.cutKindForTests(0) == 1);
        });
        // In the game, as its player sees it (the game's own camera, from behind it): a test player driven on, every mark hit
        // for its first five seconds.
        commands(1, "emotion @s happy", clear, "testplayer remove", arena, "followup energy 10");
        step(10, () -> {
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            track.clear();
            count[0] = 0;
            count[1] = (int) com.omori.omorimod.client.HappyClient.cutForTests()[5];
            count[2] = com.omori.omorimod.client.SlashEffects.cutsDrawnForTests()[0];
        });
        serverCheck(3, "(a test player ten blocks before a HAPPY OMORI; FRENZY)", player -> {
            done[0] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1010.5), 180, 1024, false);
            HAPPY_DEALT.clear();
            player.setHealth(player.getMaxHealth());
            return done[0] != null && EmotionUtil.get(player) == Emotion.HAPPY && com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, frenzy);
        });
        serverUntil(60, "(its run: its knife hit lands on that one from six blocks off)", player -> {
            if (com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) != 11 || player.distanceTo(done[0]) > 6.5) {
                return false;
            }
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            return com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 13;
        });
        until(10, "(its client: driving it on, its marks' lanes up)", () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == pushAct
                && com.omori.omorimod.client.FrenzyBar.judgeForTests() != null);
        step(1, () -> alongside = () -> {
            float t = com.omori.omorimod.client.FrenzyBar.timeForTests();
            // (Every mark hit for five seconds, none after: it slips.)
            happyPlay(count, index -> cutMarks.get(index).at() > 100, 4);
            float[] seen = com.omori.omorimod.client.HappyClient.cutForTests();
            if (seen[5] > count[1] + track.size()) {
                track.add(new double[]{seen[0], seen[1], seen[2], seen[3], seen[4], t});
            }
            // (Turned with the mouse all the while, as its player might: round and round, not off the place.)
            if (t >= 8 && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == pushAct) {
                mc.player.setYRot(mc.player.getYRot() - 3);
            }
        });
        for (int cut = 1; cut <= 3; cut++) {
            int which = cut;
            until(40, "(its cut number " + which + " seen)", () -> com.omori.omorimod.client.HappyClient.cutForTests()[0] >= which);
            // (Two ticks on: its picture's second and third frames, the whole of it.)
            step(2, () -> screenshot("omoritest_happy_cuts_0" + which + ".png"));
        }
        // (Its fourth it spins right round into: all of the gap before it, a tick at a time, and its landing.)
        until(20, "(the gap before its fourth cut)", () -> com.omori.omorimod.client.FrenzyBar.timeForTests() >= cutMarks.get(3).at() + 1.2F);
        for (int shot = 1; shot <= 8; shot++) {
            int which = shot;
            step(1, () -> screenshot("omoritest_happy_cuts_spin_" + which + ".png"));
        }
        for (int cut = 5; cut <= 12; cut++) {
            int which = cut;
            until(60, "(its cut number " + which + " seen)", () -> com.omori.omorimod.client.HappyClient.cutForTests()[0] >= which);
            step(2, () -> screenshot("omoritest_happy_cuts_" + (which < 10 ? "0" : "") + which + ".png"));
        }
        until(160, "no key from five seconds on: a tenth of its marks missed, it slips", () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == failAct);
        until(70, "...over: back in its head", () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == -1 && !com.omori.omorimod.client.HappyClient.cameraForTests());
        step(1, () -> {
            alongside = null;
            int n = track.size();
            java.util.Set<Integer> ways = new java.util.HashSet<>(), kinds = new java.util.HashSet<>();
            double least = 360;
            boolean inTurn = true;
            StringBuilder said = new StringBuilder();
            for (int i = 0; i < n; i++) {
                double[] one = track.get(i);
                kinds.add((int) one[1]);
                ways.add((int) Math.floor((Mth.wrapDegrees((float) one[4]) + 180) / 30.0));
                if (i > 0) {
                    least = Math.min(least, Math.abs(Mth.wrapDegrees((float) (one[4] - track.get(i - 1)[4]))));
                    inTurn &= one[0] == track.get(i - 1)[0] + 1;
                }
                said.append(String.format(java.util.Locale.ROOT, " %d:way %d %.0f%s", (int) one[0], (int) one[1], one[4], one[3] == 1 ? "'" : ""));
            }
            int drawn = com.omori.omorimod.client.SlashEffects.cutsDrawnForTests()[0] - count[2];
            LOGGER.info("[OMORITEST] FRENZY's cuts seen over whom it drove on (mark: which of its arm's eight ways, the way it went on the screen in degrees, ': drawn"
                    + " the other way round):{}; {} of them, {} of the eight ways, {} twelfths of a turn used, the least between two running: {} degrees; drawn"
                    + " {} times", said, n, kinds.size(), ways.size(), least, drawn);
            check("each mark hit: a cut seen over whom it drives on, going across it the way its arm's cut goes, drawn in the world: one for every mark, in turn",
                    n >= 16 && inTurn && drawn > n);
            check("...each from another way (the user's \"desde diferentes direcciones\"): never two running the same way (an eighth of a turn between them at the"
                    + " least), six ways and more in its first five seconds, its arm cutting seven ways and more", least >= 45 && ways.size() >= 6 && kinds.size() >= 7);
        });
        serverCheck(4, "...and each of them a cut dealt: as many as were seen (then none: it slipped)", player -> {
            int[] ended = com.omori.omorimod.followup.HappyFollowUps.lastFrenzyForTests(player);
            LOGGER.info("[OMORITEST] FRENZY, its marks hit for five seconds: {} cuts dealt (ended {}), {} seen", ended == null ? -1 : ended[0], ended == null ? -1 : ended[1],
                    track.size());
            return ended != null && ended[1] == 2 && ended[0] == track.size() && HAPPY_DEALT.size() == ended[0];
        });
        // The same seen from before it and to its right (a camera of the test's own that goes along with it, there from
        // before its knife hit lands: the game's own, from behind it, never begins): its arm's cuts, each another, and its spin.
        commands(1, "emotion @s happy", clear, "testplayer remove", arena, "followup energy 10");
        step(10, () -> {
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.options.hideGui = true;
            com.omori.omorimod.client.KeysOff.offForTests = true;
            count[0] = 0;
            speeds[3] = 0;
            alongside = () -> {
                Vec3 at = mc.player.position();
                cameraAt(at.add(-2.5, 1.5, 4.6), at.add(0, 1.0, 0.7));
                // (Its first cuts' marks hit, then none: it slips.)
                happyPlay(count, index -> cutMarks.get(index).at() > 34, 4);
                float[] shown = com.omori.omorimod.client.HappyClient.shownForTests(mc.player);
                if (shown != null && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == pushAct) {
                    speeds[3] = Math.min(speeds[3], shown[com.omori.omorimod.client.FollowUpMotion.ROOT_YAW]);
                }
            };
        });
        serverCheck(3, "(a test player ten blocks before a HAPPY OMORI; FRENZY)", player -> {
            done[0] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1010.5), 180, 1024, false);
            return done[0] != null && com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, frenzy);
        });
        serverUntil(60, "(its run: its knife hit lands on that one)", player -> {
            if (com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) != 11 || player.distanceTo(done[0]) > 6.5) {
                return false;
            }
            done[0].invulnerableTime = 0;
            fullSwing(player);
            player.attack(done[0]);
            return com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 13;
        });
        until(10, "(its client: driving it on)", () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == pushAct
                && com.omori.omorimod.client.FrenzyBar.judgeForTests() != null);
        until(20, "(a little before its second cut)", () -> com.omori.omorimod.client.FrenzyBar.timeForTests() >= cutMarks.get(1).at() - 2.5F);
        for (int shot = 1; shot <= 26; shot++) {
            int which = shot;
            step(1, () -> screenshot("omoritest_happy_cuts_side_" + (which < 10 ? "0" : "") + which + ".png"));
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] FRENZY, into its fourth cut: all of it turned up to {} radians round to its right", -speeds[3]);
            check("its fourth cut it spins right round into: all of it turned about itself, through its back to whom it drives on, and round to it again",
                    speeds[3] < -4.5 && speeds[3] > -6.4);
        });
        until(160, "(no key after that: it slips)", () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == failAct);
        until(70, "(over)", () -> com.omori.omorimod.client.HappyClient.actForTests(mc.player) == -1);
        step(1, () -> {
            alongside = null;
            cameraAt(null, null);
            com.omori.omorimod.client.KeysOff.offForTests = false;
            float[] shown = com.omori.omorimod.client.HappyClient.shownForTests(mc.player);
            check("...nothing of that turn left on it after", shown == null);
        });
        // One of them landing on this client's own player, in its own eyes: across its whole screen, each its own way.
        commands(1, clear, "testplayer remove", arena, "summon minecraft:husk 1000.5 -60 1003.0 {" + still + "}");
        step(12, () -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            count[2] = com.omori.omorimod.client.SlashEffects.cutsDrawnForTests()[1];
        });
        int[] own = {1, 2, 3, 6, 9};
        for (int i = 0; i < own.length; i++) {
            int mark = own[i], shot = i + 1;
            step(5, () -> {
                Husk husk = huskAhead(mc);
                if (husk != null) {
                    com.omori.omorimod.client.HappyClient.showForTests(husk, mc.player.getId(), com.omori.omorimod.network.HappyActPayload.CUT, 0, mark);
                }
            });
            step(2, () -> screenshot("omoritest_happy_cuts_own_" + shot + ".png"));
        }
        step(5, () -> {
            int drawn = com.omori.omorimod.client.SlashEffects.cutsDrawnForTests()[1] - count[2];
            LOGGER.info("[OMORITEST] FRENZY's cuts on this client's own player, in its own eyes: drawn over its screen {} times", drawn);
            check("one of them landing on this client's own player, in its own eyes: across its screen", drawn >= own.length);
        });

        section("happy.end");
        step(1, () -> {
            alongside = null;
            happyRun(mc, false);
            mc.options.keyLeft.setDown(false);
            mc.options.keyDown.setDown(false);
            mc.options.keyJump.setDown(false);
            com.omori.omorimod.client.KeysOff.offForTests = false;
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        commands(1, "testplayer remove", clear, "emotion @s neutral", "charm @s equip none", "gamemode creative", arena);
        step(5, () -> noChat = false);
    }
}
