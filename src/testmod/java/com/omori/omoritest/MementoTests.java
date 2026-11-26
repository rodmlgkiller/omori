package com.omori.omoritest;

import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.client.EmotionAuras;
import com.omori.omorimod.client.FollowUpClient;
import com.omori.omorimod.client.FollowUpMotion;
import com.omori.omorimod.client.JuiceExhaustionMarkers;
import com.omori.omorimod.client.MementoClient;
import com.omori.omorimod.client.MementoScreen;
import com.omori.omorimod.client.MementoShade;
import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.client.SkillWheelScreen;
import com.omori.omorimod.effect.JuiceExhaustion;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.followup.MementoMori;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.MementoActPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.stats.OmoriCombat;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.omori.omoritest.AngryTests.*;
import static com.omori.omoritest.HappyTests.*;
import static com.omori.omoritest.KnifeTests.*;
import static com.omori.omoritest.OmoriTestMod.*;
import static com.omori.omoritest.SadTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): a SAD OMORI's
 * third follow-up, MEMENTO MORI, and JUICE EXHAUSTION.
 */
final class MementoTests {

    private MementoTests() {
    }

    /** What each blow of a MEMENTO MORI was dealt as: {as it was sent, as it was once the game's rules had their say, 1 if it was shown as a critical hit's worth}. */
    static final List<float[]> MEMENTO_BLOWS = java.util.Collections.synchronizedList(new ArrayList<>());

    static boolean mementoListens;

    static void mementoListen() {
        if (mementoListens) {
            return;
        }
        mementoListens = true;
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        // (After the mod's own rules, which are the last of the game's: what they made of it.)
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
            if (event.getSource().is(OmoriDamageTypes.SKILL_MEMENTO)) {
                MEMENTO_BLOWS.add(new float[]{event.getOriginalAmount(), event.getAmount(), event.getSource().is(OmoriDamageTypes.CRITICAL_COUNTED) ? 1 : 0});
            }
        });
    }

    /**
     * MEMENTO MORI (followup/MementoMori; the user's: "para la ultima skill de sad se llamara memento mori..."), as its
     * player would use it: chosen on its wheel, its words typed on its keys, its knife's hit; on a flat place with a husk, a
     * test player and a pig; what the server does and deals, and what its client makes of it.
     * <p>
     * Its parts, each of which runs by itself too: memento.wheel, memento.sit (sat down, its words typed, each stage of its
     * gloom, up again), memento.time (its time up, sat and up), memento.husk (what it ends in), memento.heal (JUICE
     * EXHAUSTION), memento.player (done to a player), memento.pig (something low, that would die of it), memento.seen (each
     * stage of its gloom on another, from near).
     */
    static void sectionsMemento(Minecraft mc) {
        FollowUp memento = FollowUp.MEMENTO_MORI;
        String still = "PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"fu\"],Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000},"
                + "{id:\"minecraft:generic.movement_speed\",base:0},{id:\"minecraft:generic.armor\",base:0}]";
        String arena = "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0";
        String clear = "kill @e[type=husk,distance=..160]", noPigs = "kill @e[type=pig,distance=..160]";
        LivingEntity[] done = new LivingEntity[4];
        float[] num = new float[16];
        int[] count = new int[16];
        String[] word = {null};
        int cut = MementoMori.EXEC_CUT, first = MementoMori.EXEC_FIRST_STAB, last = MementoMori.EXEC_LAST;
        Runnable own = () -> {
            if (mc.screen != null && !(mc.screen instanceof MementoScreen)) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
        };
        // (Nothing of it going on: whatever was is over.)
        Runnable settle = () -> serverUntil(260, "(no MEMENTO MORI going on from before)", player -> {
            MementoMori.expireForTests(player);
            return MementoMori.phaseForTests(player) == -1 && com.omori.omorimod.followup.SadFollowUps.goingForTests(player) == null;
        });
        // (Sat down and all its words typed, as the server has it: up with its sixty seconds ahead.)
        Runnable primed = () -> {
            serverCheck(4, "(it sits down)", player -> {
                player.setHealth(player.getMaxHealth());
                return MementoMori.beginForTests(player);
            });
            serverCheck(16, "(all its words typed: it is up, a minute ahead of it)", player -> {
                for (int i = 0; i < MementoMori.PHRASES_EACH; i++) {
                    MementoMori.typeForTests(player);
                }
                return MementoMori.phaseForTests(player) == 1;
            });
            step(34, own);
        };
        // (A picture as this client's own OMORI is that far into what it is seen doing.)
        java.util.function.BiConsumer<Float, String> shotAt = (t, name) -> until(160, "(" + name + ")", () -> {
            if (MementoClient.timeForTests(mc.player) >= t) {
                screenshot(name);
                return true;
            }
            return false;
        });

        section("memento.setup");
        step(1, () -> {
            SceneScreen.speed = 1;
            alongside = null;
            mc.options.keyAttack.setDown(false);
            mc.options.keyUse.setDown(false);
            mc.options.keyUp.setDown(false);
        });
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "effect clear @s", "emotion @s sad", "charm @s equip none", "mari reset", "omoriexp @s level 30", "omoriknife set shiny_knife",
                "followup stage unlocked", "testplayer remove", arena, clear, noPigs, "kill @e[type=omori:juice_drop]", "gamerule naturalRegeneration false",
                "execute in minecraft:overworld run fill 985 -61 990 1016 -61 1020 grass_block", "execute in minecraft:overworld run fill 985 -60 990 1016 -52 1020 air",
                "followup energy 10");
        step(20, () -> {
            own.run();
            mc.gui.getChat().clearMessages(false);
            noChat = true;
            com.omori.omorimod.client.KeysOff.offForTests = false;
        });
        serverCheck(2, "(a SAD OMORI with its follow-ups, in a fight: 10 ENERGY, its bar up)", player -> {
            happyListen();
            angryListen();
            sadListen();
            mementoListen();
            player.setHealth(player.getMaxHealth());
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            return EmotionUtil.get(player) == Emotion.SAD && FollowUps.unlocked(player) && OmoriBattle.energy(player) == 10 && FollowUps.barShown(player);
        });

        // Its wheel: its third bubble, for all its ENERGY; what it says it does; chosen there, it sits down.
        section("memento.wheel");
        settle.run();
        commands(1, "emotion @s sad", "followup energy 10", arena);
        step(8, () -> mc.setScreen(new SkillWheelScreen()));
        step(5, () -> {
            FollowUp[] has = FollowUp.of(EmotionUtil.get(mc.player));
            check("SAD: its wheel's third follow-up is MEMENTO MORI, in FINAL STRIKE's place, for 10 ENERGY; FINAL STRIKE is not a SAD OMORI's any more",
                    has.length == 3 && has[2] == memento && memento.slot() == 2 && memento.energy(mc.player) == 10 && SkillWheelScreen.unusable(memento) == null
                            && memento.ownTo(Emotion.SAD) && memento.ownTo(Emotion.MISERABLE) && !FollowUp.FINAL_STRIKE.fits(Emotion.SAD)
                            && FollowUp.of(Emotion.NEUTRAL)[2] == FollowUp.FINAL_STRIKE);
        });
        step(2, () -> {
            int[] at = SkillWheelScreen.bubbleOffsetForTests(memento);
            ((SkillWheelScreen) mc.screen).pointForTests(at[0], at[1]);
        });
        step(3, () -> {
            SkillWheelScreen wheel = (SkillWheelScreen) mc.screen;
            int[] box = wheel.describedForTests();
            check("MEMENTO MORI's bubble pointed at: what it does in its box along the bottom, within the screen, on two lines at most",
                    wheel.hoveredForTests() == SkillWheelScreen.FOLLOW_UPS + memento.slot() && box != null && box[0] >= 60 && box[0] + box[2] <= mc.screen.width - 60
                            && box[1] + box[3] <= mc.screen.height && box[4] >= 1 && box[4] <= 2 && box[5] <= box[2] - 12);
            screenshot("omoritest_memento_wheel.png");
        });
        step(1, () -> {
            for (String language : new String[]{"en_us", "es_es"}) {
                try (var in = mc.getResourceManager().open(ResourceLocation.fromNamespaceAndPath("omori", "lang/" + language + ".json"));
                     var reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
                    var texts = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    String tells = texts.get("followup.omori.memento_mori.description").getAsString();
                    var lines = mc.font.split(Component.literal(tells).withStyle(style -> style.withFont(com.omori.omorimod.client.OmoriFont.MENU_ID)), 288);
                    LOGGER.info("[OMORITEST] memento_mori's bubble tells ({}): {} lines, the widest {}: {}", language, lines.size(),
                            lines.stream().mapToInt(mc.font::width).max().orElse(0), tells);
                    check("what MEMENTO MORI's bubble tells it does (" + language + ") fits two lines of its box; it, its keys' word and JUICE EXHAUSTION have their names",
                            lines.size() <= 2 && texts.has("followup.omori.memento_mori") && texts.has("followup.omori.memento_mori.type")
                                    && texts.has("effect.omori.juice_exhaustion"));
                } catch (java.io.IOException e) {
                    check("(reading " + language + ")", false);
                }
            }
            boolean all = mc.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("omori", "textures/gui/followup/memento_mori.png")).isPresent();
            for (Emotion feels : new Emotion[]{Emotion.SAD, Emotion.DEPRESSED, Emotion.MISERABLE}) {
                all &= mc.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("omori", "textures/gui/followup/memento_mori_" + feels.id() + ".png")).isPresent();
            }
            check("its bubble's pictures are there: in black and white, and in SAD's, DEPRESSED's and MISERABLE's colours; JUICE EXHAUSTION's heart and its picture too", all
                    && mc.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("omori", "textures/effect/juice_exhaustion_heart.png")).isPresent()
                    && mc.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("omori", "textures/mob_effect/juice_exhaustion.png")).isPresent());
            int[] longest = MementoScreen.laidForTests("dont be afraid its not as scary as you think", 384);
            LOGGER.info("[OMORITEST] its longest words laid out in keys: {} lines, the widest {} of 384, {} keys", longest[0], longest[1], longest[2]);
            boolean words = MementoMori.PHRASES.length == 12;
            for (String phrase : MementoMori.PHRASES) {
                words &= phrase.equals(phrase.toLowerCase(java.util.Locale.ROOT)) && phrase.chars().allMatch(c -> c == ' ' || c >= 'a' && c <= 'z');
            }
            check("its words: the user's twelve, letters and what is between them; the longest laid out in keys: a key a letter, no line wider than its place", words
                    && longest[0] >= 2 && longest[0] <= 3 && longest[1] <= 384 && longest[2] == 35 && MementoMori.letters("i love you") == 8
                    && MementoScreen.laidForTests("dont be afraid its not as scary as you think", 275)[1] <= 275);
        });
        for (String emotion : new String[]{"depressed", "miserable"}) {
            commands(1, "emotion @s " + emotion);
            step(8, () -> {
                check(emotion.toUpperCase(java.util.Locale.ROOT) + ": the same, in its own colours", FollowUp.of(EmotionUtil.get(mc.player))[2] == memento);
                screenshot("omoritest_memento_wheel_" + emotion + ".png");
            });
        }
        commands(1, "emotion @s sad");
        step(8, () -> ((SkillWheelScreen) mc.screen).select(SkillWheelScreen.FOLLOW_UPS + memento.slot()));
        serverUntil(20, "MEMENTO MORI chosen on its wheel: it sits down (all its 10 ENERGY taken), its five words drawn, no two alike", player -> {
            int[] phrases = MementoMori.phrasesForTests(player);
            boolean ok = phrases != null && phrases.length == MementoMori.PHRASES_EACH && java.util.Arrays.stream(phrases).distinct().count() == phrases.length;
            for (int i = 0; ok && i < phrases.length; i++) {
                ok = phrases[i] >= 0 && phrases[i] < MementoMori.PHRASES.length;
            }
            return ok && MementoMori.phaseForTests(player) == 0 && OmoriBattle.energy(player) == 0;
        });
        until(20, "...and this client knows: its wheel closed, its words' keys shown instead, the first of them to type", () -> {
            int[] state = MementoScreen.stateForTests();
            return MementoScreen.shownForTests() && state[0] == 1 && state[1] == 0 && state[2] == 0 && MementoClient.actForTests(mc.player) == MementoActPayload.HUDDLE;
        });

        // Sat down: its pose, its keys nothing else's, half of what hurts it; its words typed; a stage sadder with each, its
        // gloom deeper; all of them: up again.
        section("memento.sit");
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", arena, "effect clear @s", "followup energy 10");
        step(10, own);
        serverCheck(2, "(it sits down)", player -> {
            player.setHealth(player.getMaxHealth());
            num[0] = (float) player.getX();
            num[1] = (float) player.getZ();
            return MementoMori.beginForTests(player);
        });
        until(20, "(this client knows)", () -> MementoScreen.shownForTests() && MementoClient.actForTests(mc.player) == MementoActPayload.HUDDLE);
        step(2, () -> screenshot("omoritest_memento_sitting_down.png"));
        step(18, () -> {
            float[] v = MementoClient.shownForTests(mc.player);
            LOGGER.info("[OMORITEST] MEMENTO MORI: sat: its hips {} blocks down, its chest leaning {}, its head {}, its thighs {} and knees {}", v == null ? null : v[FollowUpMotion.ROOT_Y],
                    v == null ? null : v[FollowUpMotion.TORSO_PITCH], v == null ? null : v[FollowUpMotion.HEAD_PITCH], v == null ? null : v[FollowUpMotion.R_LEG_PITCH],
                    v == null ? null : v[FollowUpMotion.R_KNEE]);
            check("sat on the floor: its hips down on it, its knees drawn up before its chest, its back bent over them, its head low",
                    v != null && v[FollowUpMotion.ROOT_Y] < -0.6F && v[FollowUpMotion.R_LEG_PITCH] < -2.3F && v[FollowUpMotion.L_LEG_PITCH] < -2.3F && v[FollowUpMotion.R_KNEE] > 1.8F
                            && v[FollowUpMotion.TORSO_PITCH] > 0.25F && v[FollowUpMotion.HEAD_PITCH] > 0.4F && v[FollowUpMotion.R_ELBOW] > 0.3F && v[FollowUpMotion.L_ELBOW] > 0.3F);
            check("...seen from out of its head, from before it; its keys its words' alone", MementoClient.cameraForTests() && FollowUpClient.locked());
            screenshot("omoritest_memento_sat.png");
            mc.options.keyUp.setDown(true);
        });
        serverCheck(12, "its keys held: it goes nowhere, sat where it was", player -> Math.abs(player.getX() - num[0]) < 0.01 && Math.abs(player.getZ() - num[1]) < 0.01);
        step(1, () -> mc.options.keyUp.setDown(false));
        serverCheck(2, "what hurts it sat down: half of what it would be", player -> {
            ANGRY_GUARDED.clear();
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 8);
            float[] took = ANGRY_GUARDED.isEmpty() ? null : ANGRY_GUARDED.get(ANGRY_GUARDED.size() - 1);
            LOGGER.info("[OMORITEST] MEMENTO MORI: sat, 8 came as {}", took == null ? null : took[1]);
            player.setHealth(player.getMaxHealth());
            return took != null && took[0] == 8 && Math.abs(took[1] - 8 * MementoMori.HUDDLE_TAKES) < 1e-4;
        });
        serverCheck(2, "...it hits nothing meanwhile", player -> {
            Husk husk = net.minecraft.world.entity.EntityType.HUSK.create(player.serverLevel());
            husk.moveTo(1000.5, -60, 1001.7, 180, 0);
            husk.addTag("fu");
            player.serverLevel().addFreshEntity(husk);
            float had = husk.getHealth();
            fullSwing(player);
            player.attack(husk);
            boolean ok = husk.getHealth() == had;
            husk.discard();
            return ok;
        });
        // Its first word, on its keys: a key that is not the one, then each of its letters.
        step(2, () -> {
            word[0] = MementoScreen.phraseForTests();
            count[0] = 0;
            count[1] = MementoScreen.stateForTests()[4];
            char next = word[0].charAt(0);
            MementoScreen.typeForTests(next == 'q' ? 'x' : 'q');
            int[] state = MementoScreen.stateForTests();
            check("a key that is not its next one: nothing typed by it", word[0] != null && state[2] == 0 && state[4] == count[1] + 1);
        });
        step(2, () -> screenshot("omoritest_memento_wrong_key.png"));
        until(120, "its first word typed, a key a tick: its keys go down one by one, and the next word is laid out", () -> {
            String now = MementoScreen.phraseForTests();
            if (now == null || !now.equals(word[0])) {
                return true;
            }
            int typed = MementoScreen.stateForTests()[2], seen = 0;
            for (int i = 0; i < now.length(); i++) {
                char c = now.charAt(i);
                if (Character.isLetter(c) && seen++ == typed) {
                    MementoScreen.typeForTests(typed % 3 == 0 ? Character.toUpperCase(c) : c);
                    break;
                }
            }
            if (typed == MementoMori.letters(now) / 2) {
                screenshot("omoritest_memento_typing.png");
            }
            return false;
        });
        serverUntil(20, "...the server told so: one of its five typed out, a stage sadder: DEPRESSED", player ->
                MementoMori.doneForTests(player) == 1 && EmotionUtil.get(player) == Emotion.DEPRESSED && MementoMori.phaseForTests(player) == 0);
        until(30, "...and everyone: its gloom begins (a fifth of it), the shadow over its eyes", () -> {
            float[] gloom = MementoClient.gloomForTests(mc.player);
            int[] state = MementoScreen.stateForTests();
            return gloom != null && gloom[1] == 1 && gloom[0] > 0.17F && gloom[0] <= 0.2001F && state[1] == 1 && state[3] == 1 && MementoShade.drawnForTests()[0] > 0;
        });
        step(2, () -> screenshot("omoritest_memento_gloom_1.png"));
        for (int typed = 2; typed <= 4; typed++) {
            int nth = typed;
            serverCheck(2, "word " + nth + " typed out: " + (nth == 2 ? "a stage sadder: MISERABLE" : "as sad as it gets already: MISERABLE still"), player ->
                    MementoMori.typeForTests(player) && MementoMori.doneForTests(player) == nth && EmotionUtil.get(player) == Emotion.MISERABLE);
            until(40, "...its gloom " + nth + " fifths: the shadow " + (nth == 2 ? "over its eyes at its darkest" : "going down its face") + ", its aura bigger; its next word to type", () -> {
                float[] gloom = MementoClient.gloomForTests(mc.player), shade = MementoShade.drawnForTests(), aura = EmotionAuras.gloomDrawnForTests();
                int[] state = MementoScreen.stateForTests();
                if (gloom == null || aura == null || gloom[0] < nth / 5F - 0.02F) {
                    return false;
                }
                LOGGER.info("[OMORITEST] MEMENTO MORI: {} words: gloom {}, shadow {} dark down to {}, aura {} x {} (with gloom {})", nth, gloom[0], shade[1], shade[2], aura[0], aura[1], aura[2]);
                // (Its aura: MISERABLE's own, 1.6 x 2.64 by 1.3, and as much more as its gloom.)
                return gloom[1] == nth && state[1] == nth && state[2] == 0 && (nth == 2 ? shade[2] < -1.8F : shade[2] > -1.8F) && shade[1] > 0.8F
                        && Math.abs(aura[0] - 1.6F * 1.3F * (1 + EmotionAuras.GLOOM_WIDER * aura[2])) < 0.01F
                        && Math.abs(aura[1] - 2.64F * 1.3F * (1 + EmotionAuras.GLOOM_TALLER * aura[2])) < 0.01F;
            });
            step(2, () -> screenshot("omoritest_memento_gloom_" + nth + ".png"));
        }
        serverCheck(2, "its fifth word typed out: up again, a minute ahead of it; its ENERGY bar shows it ready", player ->
                MementoMori.typeForTests(player) && MementoMori.doneForTests(player) == 5 && MementoMori.phaseForTests(player) == 1 && !FollowUps.held(player));
        until(20, "...this client: its keys shown no more, getting up", () -> mc.screen == null && MementoClient.actForTests(mc.player) == MementoActPayload.PRIMED
                && MementoScreen.stateForTests()[0] == 0);
        shotAt.accept(6F, "omoritest_memento_rising_1.png");
        shotAt.accept(12F, "omoritest_memento_rising_2.png");
        step(26, () -> {
            float[] gloom = MementoClient.gloomForTests(mc.player);
            check("up: its body its own again (no pose, its keys back, seen through its own eyes), all its gloom on it",
                    MementoClient.shownForTests(mc.player) == null && !FollowUpClient.locked() && !MementoClient.cameraForTests() && gloom != null && gloom[0] > 0.9F);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        });
        step(8, () -> {
            float[] shade = MementoShade.drawnForTests(), aura = EmotionAuras.gloomDrawnForTests();
            LOGGER.info("[OMORITEST] MEMENTO MORI: up: shadow {} dark down to {}, aura {} x {} (with gloom {})", shade[1], shade[2], aura == null ? null : aura[0],
                    aura == null ? null : aura[1], aura == null ? null : aura[2]);
            check("its whole face dark, down to its chin; its aura at its biggest (near half as wide again, over half as tall again)",
                    shade[1] > 0.9F && shade[2] > -0.1F && aura != null && aura[2] > 0.95F && aura[0] > 1.6F * 1.3F * 1.42F && aura[1] > 2.64F * 1.3F * 1.5F);
            screenshot("omoritest_memento_up.png");
        });
        step(2, own);

        // Its time: twenty seconds sat down, sixty up. Gone, nothing is kept but how sad its words made it.
        section("memento.time");
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", arena, "effect clear @s", "followup energy 10");
        step(10, own);
        serverCheck(2, "(it sits down, and types two of its words)", player -> MementoMori.beginForTests(player) && MementoMori.typeForTests(player)
                && MementoMori.typeForTests(player) && MementoMori.HUDDLE_TICKS == 400 && MementoMori.PRIMED_TICKS == 1200);
        until(20, "(this client knows)", () -> MementoScreen.shownForTests() && MementoScreen.stateForTests()[1] == 2);
        serverCheck(2, "(its twenty seconds as good as gone)", MementoMori::expireForTests);
        serverUntil(30, "its time up, sat down: it is over, nothing kept: two of its words typed, MISERABLE for them, its ENERGY spent", player -> {
            float[] ended = MementoMori.lastForTests(player);
            return MementoMori.phaseForTests(player) == -1 && ended != null && ended[0] == 2 && ended[3] == 2 && EmotionUtil.get(player) == Emotion.MISERABLE
                    && OmoriBattle.energy(player) == 0 && !FollowUps.held(player);
        });
        until(20, "...this client: its keys shown no more, getting up as it is", () -> mc.screen == null && MementoScreen.stateForTests()[0] == 0
                && MementoClient.actForTests(mc.player) == 100);
        step(4, () -> screenshot("omoritest_memento_time_up.png"));
        until(60, "...and up: its body its own again, its gloom gone with it", () -> MementoClient.actForTests(mc.player) == -1 && !FollowUpClient.locked()
                && !MementoClient.cameraForTests() && MementoClient.gloomForTests(mc.player) == null);
        commands(1, "emotion @s sad", "followup energy 10");
        primed.run();
        serverCheck(2, "(its sixty seconds as good as gone)", MementoMori::expireForTests);
        serverUntil(30, "its time up, up with all its words typed and nobody hit: it is over, nothing kept", player -> {
            float[] ended = MementoMori.lastForTests(player);
            return MementoMori.phaseForTests(player) == -1 && ended != null && ended[0] == 5 && ended[3] == 3;
        });
        until(40, "...its gloom gone", () -> MementoClient.gloomForTests(mc.player) == null || MementoClient.gloomForTests(mc.player)[0] < 0.05F);

        // What it ends in, on a husk: cut down, got onto, stabbed five times and once more; ten critical knife hits' worth in
        // all, none missed; JUICE EXHAUSTION after.
        section("memento.husk");
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", arena, "effect clear @s", "followup energy 10",
                "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(10, own);
        primed.run();
        serverUntil(40, "its knife hits the husk: that is whom it is done to (neither of them doing anything meanwhile)", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.6);
            if (done[0] == null) {
                return false;
            }
            if (MementoMori.phaseForTests(player) == 1) {
                MEMENTO_BLOWS.clear();
                done[0].invulnerableTime = 0;
                fullSwing(player);
                player.attack(done[0]);
            }
            num[2] = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            return MementoMori.phaseForTests(player) == 2 && ((Mob) done[0]).isNoAi() && FollowUps.held(player);
        });
        serverCheck(1, "all it deals reckoned as its knife lands: ten critical knife hits' worth (each a knife hit half as much again and 2 more)", player -> {
            float[] now = MementoMori.lastForTests(player);
            float wants = MementoMori.HARD * (num[2] * OmoriCombat.CRIT_MULTIPLIER + OmoriCombat.CRIT_BONUS);
            num[3] = now == null ? 0 : now[1];
            LOGGER.info("[OMORITEST] MEMENTO MORI: a knife hit {}: all of it {} (ten critical hits' worth: {})", num[2], num[3], wants);
            return now != null && MementoMori.HARD == 10 && Math.abs(num[3] - wants) < 0.01F;
        });
        until(20, "...this client: what it ends in, seen from out of its head, its keys nothing's", () -> MementoClient.actForTests(mc.player) == MementoActPayload.EXECUTE
                && MementoClient.cameraForTests() && FollowUpClient.locked());
        float onHusk = first - 3;
        for (float at : new float[]{1, cut - 2, cut, cut + 1.5F, cut + 3, cut + 7, onHusk, first, first + 1.5F, first + 4, first + 9, last - 15, last - 9, last - 4, last - 1,
                last + 0.5F, last + 1.5F, last + 3, last + 8, last + 14, last + 20}) {
            shotAt.accept(at, "omoritest_memento_husk_" + String.format(java.util.Locale.ROOT, "%04.1f", at) + ".png");
            if (at == onHusk) {
                step(1, () -> {
                    LivingEntity husk = (LivingEntity) mc.level.getEntity(done[0].getId());
                    float[] laid = MementoClient.laidForTests(husk);
                    float on = MementoClient.onItForTests(mc.player);
                    double wants = MementoMori.astride(mc.player, husk);
                    LOGGER.info("[OMORITEST] MEMENTO MORI: the husk put down {} (how: {}), drawn so {} times; OMORI {} blocks onto it (all the way: {})", laid[0], laid[1], laid[2],
                            on, wants);
                    check("the husk is put down by its cut: over on its back, away from OMORI; OMORI moved onto it, its knees over it",
                            laid[0] > 0.9F && laid[1] == 1 && laid[2] > 0 && laid[3] > 0.5F && on > 1.2F && Math.abs(on - wants) < 0.05F);
                });
                serverCheck(1, "...its body brought right before the husk for its cut, and no nearer: its model alone is on it", player ->
                        Math.abs(player.getZ() - (1002.6 - 0.6 - MementoMori.EXEC_NEAR)) < 0.08 && Math.abs(player.getX() - 1000.5) < 0.08);
            }
        }
        serverUntil(60, "its last stab fallen: seven blows in all, none missed (its cut, five quick stabs, its last), each shown as the critical hit it is worth, made no more of by it", player -> {
            float[] now = MementoMori.lastForTests(player);
            if (now == null || now[3] != 1) {
                return false;
            }
            float sum = 0;
            boolean ok = MEMENTO_BLOWS.size() == 7 && now[2] == 7 && MementoMori.QUICK_STABS == 5;
            for (int i = 0; ok && i < 7; i++) {
                float[] blow = MEMENTO_BLOWS.get(i);
                float share = i == 6 ? 1 - MementoMori.CUT_SHARE - 5 * MementoMori.QUICK_SHARE : i == 0 ? MementoMori.CUT_SHARE : MementoMori.QUICK_SHARE;
                sum += blow[0];
                LOGGER.info("[OMORITEST] MEMENTO MORI: blow {}: {} ({} of all), dealt as {}", i + 1, blow[0], blow[0] / num[3], blow[1]);
                // (Each as it was sent, a fifth more or less as any hit: half as much again and 2 more would be far over that.)
                ok = Math.abs(blow[0] - num[3] * share) < 0.01F && blow[2] == 1 && blow[1] >= blow[0] * 0.8F - 0.01F && blow[1] <= blow[0] * 1.2F + 0.01F;
            }
            return ok && Math.abs(sum - num[3]) < 0.01F && MEMENTO_BLOWS.get(6)[0] > 6 * MEMENTO_BLOWS.get(1)[0];
        });
        serverCheck(2, "...which leaves the husk JUICE EXHAUSTION for sixty seconds, and its mind back", player -> {
            var has = done[0].getEffect(ModEffects.JUICE_EXHAUSTION);
            LOGGER.info("[OMORITEST] MEMENTO MORI: JUICE EXHAUSTION for {} ticks; the husk's HEART {}", has == null ? -1 : has.getDuration(), done[0].getHealth());
            return has != null && has.getDuration() > 1150 && has.getDuration() <= 1200 && MementoMori.EXHAUSTION_TICKS == 1200 && !((Mob) done[0]).isNoAi()
                    && done[0].isAlive();
        });
        until(20, "...this client knows it has it: its heart over it, in JUICE's blues", () -> JuiceExhaustionMarkers.leftForTests(done[0].getId()) > 1100
                && JuiceExhaustionMarkers.drawnForTests()[0] > 0);
        serverUntil(60, "what it ends in over: OMORI its own again", player -> MementoMori.phaseForTests(player) == -1 && !FollowUps.held(player));
        until(30, "...this client: up off the husk, the husk up again; through its own eyes, its keys back", () -> {
            LivingEntity husk = (LivingEntity) mc.level.getEntity(done[0].getId());
            return MementoClient.actForTests(mc.player) == -1 && !MementoClient.cameraForTests() && !FollowUpClient.locked() && husk != null
                    && MementoClient.laidForTests(husk)[0] <= 0;
        });
        step(1, () -> {
            own.run();
            cameraAt(new Vec3(1002.6, -58.6, 1000.9), new Vec3(1000.5, -58.3, 1002.6));
        });
        step(6, () -> screenshot("omoritest_memento_exhausted.png"));
        step(1, own);

        // JUICE EXHAUSTION: what would give HEART back goes to JUICE instead, a point for a point, while there is room for it.
        section("memento.heal");
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", arena, "effect clear @s", "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(10, own);
        serverCheck(4, "one with JUICE EXHAUSTION, its JUICE 10 short of full: 4 of HEART given back: 4 of JUICE instead, none of HEART", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.6);
            JuiceExhaustion.give(done[0], 1200, player);
            Juice juice = JuiceUtil.get(done[0]);
            JuiceUtil.setAndSync(done[0], juice.withCurrent(juice.max() - 10), false);
            done[0].setHealth(500);
            count[2] = JuiceExhaustionMarkers.drawnForTests()[1];
            done[0].heal(4);
            Juice now = JuiceUtil.get(done[0]);
            LOGGER.info("[OMORITEST] JUICE EXHAUSTION: JUICE {} of {}, HEART {}", now.current(), now.max(), done[0].getHealth());
            return JuiceExhaustion.has(done[0]) && now.current() == now.max() - 6 && done[0].getHealth() == 500;
        });
        until(20, "...its heart beats for it, as this client sees", () -> JuiceExhaustionMarkers.drawnForTests()[1] > count[2]
                && JuiceExhaustionMarkers.leftForTests(done[0].getId()) > 1100);
        step(1, () -> cameraAt(new Vec3(1001.7, -58.2, 1000.6), new Vec3(1000.5, -57.5, 1002.6)));
        serverCheck(6, "less than a point at a time: kept, and counted with what comes next (2.5 and 1.5: 2 of JUICE, then 2 more)", player -> {
            Juice had = JuiceUtil.get(done[0]);
            done[0].heal(2.5F);
            int first2 = JuiceUtil.get(done[0]).current() - had.current();
            float part = JuiceExhaustion.partForTests(done[0]);
            done[0].heal(1.5F);
            int both = JuiceUtil.get(done[0]).current() - had.current();
            return first2 == 2 && Math.abs(part - 0.5F) < 1e-4 && both == 4 && JuiceExhaustion.partForTests(done[0]) == 0 && done[0].getHealth() == 500;
        });
        step(1, () -> screenshot("omoritest_memento_heart_beat.png"));
        serverCheck(8, "more than its JUICE has room for (5, room for 2): its JUICE full, the rest its HEART's; full, all of what comes is its HEART's, as ever", player -> {
            done[0].heal(5);
            Juice now = JuiceUtil.get(done[0]);
            float heart = done[0].getHealth();
            done[0].heal(3);
            return now.current() == now.max() && heart == 503 && done[0].getHealth() == 506 && JuiceUtil.get(done[0]).current() == now.max();
        });
        step(4, () -> screenshot("omoritest_memento_heart_still.png"));
        serverCheck(2, "its JUICE down again: to its JUICE again; the effect gone: to its HEART", player -> {
            Juice juice = JuiceUtil.get(done[0]);
            JuiceUtil.setAndSync(done[0], juice.withCurrent(juice.max() - 3), false);
            done[0].heal(2);
            boolean stored = JuiceUtil.get(done[0]).current() == juice.max() - 1 && done[0].getHealth() == 506;
            done[0].removeEffect(ModEffects.JUICE_EXHAUSTION);
            done[0].heal(2);
            return stored && done[0].getHealth() == 508 && JuiceUtil.get(done[0]).current() == juice.max() - 1;
        });
        until(20, "...and this client knows it has it no more", () -> JuiceExhaustionMarkers.leftForTests(done[0].getId()) == 0);
        // All four marks over one: BLEEDING's heart, VULNERABLE's, JUICE LEAK's drop, JUICE EXHAUSTION's heart, side by side.
        serverCheck(2, "(BLEEDING, VULNERABLE, JUICE LEAK and JUICE EXHAUSTION on it at once)", player -> {
            JuiceExhaustion.give(done[0], 600, player);
            done[0].addEffect(new net.minecraft.world.effect.MobEffectInstance(ModEffects.BLEEDING, 600, 0), player);
            done[0].addEffect(new net.minecraft.world.effect.MobEffectInstance(ModEffects.VULNERABLE, 600, 0), player);
            done[0].addEffect(new net.minecraft.world.effect.MobEffectInstance(ModEffects.JUICE_LEAK, 600, 0), player);
            return true;
        });
        step(12, () -> screenshot("omoritest_memento_four_marks.png"));
        step(1, own);
        commands(1, "effect clear @e[type=husk,distance=..40]");

        // Done to a player: cut down by its own motion, lying under OMORI, thrown by each stab; up again after.
        section("memento.player");
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", arena, "effect clear @s", "followup energy 10");
        step(10, own);
        serverCheck(2, "(a test player before it)", player -> {
            done[1] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1002.6), 180, 1024, false);
            return done[1] != null;
        });
        primed.run();
        serverUntil(40, "its knife hits the player: that is whom it is done to; that one can do nothing of its own until it is up again", player -> {
            if (MementoMori.phaseForTests(player) == 1) {
                MEMENTO_BLOWS.clear();
                done[1].invulnerableTime = 0;
                fullSwing(player);
                player.attack(done[1]);
            }
            return MementoMori.phaseForTests(player) == 2 && FollowUps.held((ServerPlayer) done[1]);
        });
        until(20, "...this client: that player seen cut down", () -> mc.level.getEntity(done[1].getId()) != null
                && MementoClient.actForTests(mc.level.getEntity(done[1].getId())) == MementoActPayload.PINNED);
        float onPlayer = first - 4;
        for (float at : new float[]{cut, cut + 2, cut + 4, onPlayer, first + 1, first + 6, last - 8, last - 1, last + 1, last + 4, last + 16}) {
            shotAt.accept(at, "omoritest_memento_player_" + String.format(java.util.Locale.ROOT, "%04.1f", at) + ".png");
            if (at == onPlayer) {
                step(1, () -> {
                    LivingEntity other = (LivingEntity) mc.level.getEntity(done[1].getId());
                    float[] v = MementoClient.shownForTests(other);
                    LOGGER.info("[OMORITEST] MEMENTO MORI: the player tipped {} over its feet, its hips {} up", v == null ? null : v[FollowUpMotion.ROOT_PITCH],
                            v == null ? null : v[FollowUpMotion.ROOT_Y]);
                    check("the player lies on its back, its feet towards OMORI (its own motion: nothing else puts it down); OMORI on it",
                            v != null && Math.abs(v[FollowUpMotion.ROOT_PITCH] + Mth_HALF_PI) < 0.1F && MementoClient.laidForTests(other)[1] == 0
                                    && MementoClient.onItForTests(mc.player) > 0.8F);
                });
            }
        }
        serverUntil(60, "its last stab fallen on it: seven blows, none missed; JUICE EXHAUSTION on it", player -> {
            float[] now = MementoMori.lastForTests(player);
            return now != null && now[3] == 1 && now[2] == 7 && MEMENTO_BLOWS.size() == 7 && done[1].hasEffect(ModEffects.JUICE_EXHAUSTION);
        });
        serverUntil(80, "...and a while after it is up again: its own to do as it will", player -> !FollowUps.held((ServerPlayer) done[1]) && MementoMori.phaseForTests(player) == -1);
        until(40, "...this client: that player on its feet again", () -> MementoClient.actForTests(mc.level.getEntity(done[1].getId())) == -1);
        step(2, () -> {
            own.run();
            screenshot("omoritest_memento_player_after.png");
        });

        // Something low, that all of it would kill many times over: put down on its side; not dead of it before its last stab.
        section("memento.pig");
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", arena, "effect clear @s", "followup energy 10",
                "summon minecraft:pig 1000.5 -60 1002.3 {NoAI:1b,PersistenceRequired:1b,Rotation:[90f,0f],Tags:[\"fu\"],Health:60f,"
                        + "attributes:[{id:\"minecraft:generic.max_health\",base:60}]}");
        step(10, own);
        primed.run();
        serverUntil(40, "its knife hits a pig (60 of HEART): that is whom it is done to", player -> {
            List<Pig> pigs = player.serverLevel().getEntitiesOfClass(Pig.class, player.getBoundingBox().inflate(8));
            if (pigs.isEmpty()) {
                return false;
            }
            done[2] = pigs.get(0);
            if (MementoMori.phaseForTests(player) == 1) {
                MEMENTO_BLOWS.clear();
                done[2].invulnerableTime = 0;
                fullSwing(player);
                player.attack(done[2]);
            }
            return MementoMori.phaseForTests(player) == 2;
        });
        shotAt.accept((float) cut + 4, "omoritest_memento_pig_cut.png");
        shotAt.accept(first + 16.5F, "omoritest_memento_pig_stabs.png");
        step(1, () -> {
            LivingEntity pig = (LivingEntity) mc.level.getEntity(done[2].getId());
            float[] laid = pig == null ? null : MementoClient.laidForTests(pig);
            check("the pig is put down by its cut: over on its side (it is not taller than wide)", laid != null && laid[0] > 0.9F && laid[1] == 2);
        });
        serverCheck(1, "...alive still, just its last of its HEART left, after its cut and its five quick stabs (far more than it had): it does not die of it before its last stab", player -> {
            float sent = 0;
            for (float[] blow : MEMENTO_BLOWS) {
                sent += blow[1];
            }
            LOGGER.info("[OMORITEST] MEMENTO MORI: the pig's HEART {} after {} blows of {} in all", done[2].getHealth(), MEMENTO_BLOWS.size(), sent);
            return done[2].isAlive() && Math.abs(done[2].getHealth() - 1) < 1e-3 && MEMENTO_BLOWS.size() == 6 && sent > 60;
        });
        shotAt.accept(last - 2F, "omoritest_memento_pig_raised.png");
        serverUntil(40, "...and dies of its last stab: all seven of its blows fallen", player -> {
            float[] now = MementoMori.lastForTests(player);
            return now != null && now[3] == 1 && now[2] == 7 && !done[2].isAlive();
        });
        shotAt.accept(last + 2F, "omoritest_memento_pig_last.png");
        serverUntil(60, "(over)", player -> MementoMori.phaseForTests(player) == -1);

        // Each stage of its gloom on another, from near: a player sat with its words, and up with all of them typed.
        section("memento.seen");
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", arena, "effect clear @s");
        step(10, own);
        serverCheck(2, "(a test player before it, MISERABLE)", player -> {
            done[1] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1003.5), 180, 1024, false);
            EmotionUtil.setAndSync(done[1], Emotion.MISERABLE);
            return done[1] != null;
        });
        step(10, () -> {
            var other = mc.level.getEntity(done[1].getId());
            MementoClient.showForTests(other, -1, MementoActPayload.HUDDLE, 4000, 0);
            cameraAt(new Vec3(1001.5, -59.1, 1001.4), new Vec3(1000.5, -59.5, 1003.4));
        });
        step(30, () -> screenshot("omoritest_memento_seen_0.png"));
        for (int typed = 1; typed <= 5; typed++) {
            int nth = typed;
            step(1, () -> MementoClient.showForTests(mc.level.getEntity(done[1].getId()), -1, MementoActPayload.PHRASE, 0, nth));
            step(36, () -> {
                float[] gloom = MementoClient.gloomForTests(mc.level.getEntity(done[1].getId()));
                check("another's gloom, " + nth + " of its words typed: " + nth + " fifths of it", gloom != null && Math.abs(gloom[0] - nth / 5F) < 0.03F);
                screenshot("omoritest_memento_seen_" + nth + ".png");
            });
        }
        step(1, () -> {
            MementoClient.showForTests(mc.level.getEntity(done[1].getId()), -1, MementoActPayload.PRIMED, 1200, 5);
            cameraAt(new Vec3(1001.1, -58.5, 1001.9), new Vec3(1000.5, -58.45, 1003.5));
        });
        for (int at : new int[]{4, 10, 16, 30}) {
            step(at == 4 ? 4 : at == 30 ? 14 : 6, () -> screenshot("omoritest_memento_seen_up_" + at + ".png"));
        }
        step(1, () -> cameraAt(new Vec3(1000.9, -58.3, 1002.7), new Vec3(1000.5, -58.3, 1003.5)));
        step(8, () -> screenshot("omoritest_memento_seen_face.png"));
        step(1, () -> {
            MementoClient.showForTests(mc.level.getEntity(done[1].getId()), -1, MementoActPayload.NONE, 0, 0);
            own.run();
        });

        section("memento.end");
        settle.run();
        step(1, () -> {
            alongside = null;
            mc.options.keyUp.setDown(false);
            com.omori.omorimod.client.KeysOff.offForTests = false;
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        commands(1, "testplayer remove", clear, noPigs, "effect clear @s", "emotion @s neutral", "charm @s equip none", "gamerule naturalRegeneration true",
                "gamemode creative", arena);
        step(5, () -> noChat = false);
    }

    private static final float Mth_HALF_PI = (float) (Math.PI / 2);
}
