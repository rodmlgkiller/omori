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
    /** A test player made to walk, a tick at a time (the server's): which, and how far each tick along x and z; null: none. */
    static volatile ServerPlayer mementoWalker;
    static volatile double mementoWalkX, mementoWalkZ;

    static void mementoListen() {
        if (mementoListens) {
            return;
        }
        mementoListens = true;
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        // (A test player walked: moved that far each tick, facing the way it goes, as one walking is.)
        bus.addListener(net.neoforged.neoforge.event.tick.ServerTickEvent.Post.class, event -> {
            ServerPlayer walker = mementoWalker;
            if (walker != null && !walker.isRemoved()) {
                float yaw = (float) Math.toDegrees(Math.atan2(-mementoWalkX, mementoWalkZ));
                walker.absMoveTo(walker.getX() + mementoWalkX, walker.getY(), walker.getZ() + mementoWalkZ, yaw, 0);
                walker.setYHeadRot(yaw);
                walker.yBodyRot = yaw;
            }
        });
        // (After the mod's own rules, which are the last of the game's: what they made of it.)
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
            if (event.getSource().is(OmoriDamageTypes.SKILL_MEMENTO)) {
                MEMENTO_BLOWS.add(new float[]{event.getOriginalAmount(), event.getAmount(), event.getSource().is(OmoriDamageTypes.CRITICAL_COUNTED) ? 1 : 0});
            }
        });
    }

    /** How bright the upper corners of what is seen are, as it was last drawn (0 to 255): the sky there, nothing of its keys'. */
    static float upperLight(Minecraft mc) {
        try (com.mojang.blaze3d.platform.NativeImage image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = image.getWidth(), h = image.getHeight(), box = Math.max(4, h / 30);
            return (lightOf(image, w / 16, h / 14, box) + lightOf(image, w * 15 / 16 - box, h / 14, box)) / 2;
        }
    }

    /** How far over the floor each foot is in that pose (pixels): {its right, its left}, its hips let down as its motion lets them. */
    static float[] feetUp(float[] v) {
        float right = (float) ((6 * Math.cos(v[FollowUpMotion.R_LEG_PITCH]) + 6 * Math.cos(v[FollowUpMotion.R_LEG_PITCH] + v[FollowUpMotion.R_KNEE]))
                * Math.cos(v[FollowUpMotion.R_LEG_ROLL]));
        float left = (float) ((6 * Math.cos(v[FollowUpMotion.L_LEG_PITCH]) + 6 * Math.cos(v[FollowUpMotion.L_LEG_PITCH] + v[FollowUpMotion.L_KNEE]))
                * Math.cos(v[FollowUpMotion.L_LEG_ROLL]));
        float low = Math.max(right, left);
        return new float[]{low - right, low - left};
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
        serverUntil(20, "MEMENTO MORI chosen on its wheel: it sits down (all its 10 ENERGY taken), its three words drawn, no two alike", player -> {
            int[] phrases = MementoMori.phrasesForTests(player);
            boolean ok = phrases != null && MementoMori.PHRASES_EACH == 3 && phrases.length == 3 && java.util.Arrays.stream(phrases).distinct().count() == phrases.length;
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
            num[8] = upperLight(mc);
            LOGGER.info("[OMORITEST] MEMENTO MORI: none of its words typed: the sky {} bright", num[8]);
            check("none of its words typed yet: nothing of what is seen is darker for them", MementoScreen.dimForTests()[0] == 0 && num[8] > 120);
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
            count[3] = MementoScreen.rightsForTests();
            char next = word[0].charAt(0);
            MementoScreen.typeForTests(next == 'q' ? 'x' : 'q');
            int[] state = MementoScreen.stateForTests();
            check("a key that is not its next one: nothing typed by it (nor heard as one that is)", word[0] != null && state[2] == 0 && state[4] == count[1] + 1
                    && MementoScreen.rightsForTests() == count[3]);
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
        step(1, () -> {
            ResourceLocation heard = MementoScreen.heardForTests();
            LOGGER.info("[OMORITEST] MEMENTO MORI: its keys heard as {} ({} of them since)", heard, MementoScreen.rightsForTests() - count[3]);
            check("each of its keys was heard as a letter of OMORI's text box is (its letter sound, message.text), not as the hangman's keys",
                    com.omori.omorimod.sound.ModSounds.MESSAGE_TEXT.getId().equals(heard) && MementoScreen.rightsForTests() - count[3] == MementoMori.letters(word[0])
                            && !com.omori.omorimod.sound.ModSounds.HANGMAN_KEY_1.getId().equals(heard));
        });
        serverUntil(20, "...the server told so: one of its three typed out, a stage sadder: DEPRESSED", player ->
                MementoMori.doneForTests(player) == 1 && EmotionUtil.get(player) == Emotion.DEPRESSED && MementoMori.phaseForTests(player) == 0);
        until(40, "...and everyone: its gloom begins (a third of it), the shadow over its eyes", () -> {
            float[] gloom = MementoClient.gloomForTests(mc.player), shade = MementoShade.drawnForTests();
            int[] state = MementoScreen.stateForTests();
            return gloom != null && gloom[1] == 1 && gloom[0] > 0.31F && gloom[0] <= 0.3334F && state[1] == 1 && state[3] == 1 && shade[0] > 0 && shade[1] > 0.6F
                    && shade[2] < -1.8F;
        });
        until(40, "...and all else that is seen a little darker for it, for as long as it sits with the rest", () -> {
            float[] dim = MementoScreen.dimForTests();
            if (dim[0] < 0.97F) {
                return false;
            }
            num[9] = upperLight(mc);
            LOGGER.info("[OMORITEST] MEMENTO MORI: one word typed: the sky {} bright (it was {}), all of it drawn {} darker", num[9], num[8], dim[1]);
            return num[9] < num[8] * 0.88F && num[9] > num[8] * 0.5F && dim[1] > 0.1F && dim[1] < 0.3F;
        });
        step(2, () -> screenshot("omoritest_memento_gloom_1.png"));
        for (int typed = 2; typed < MementoMori.PHRASES_EACH; typed++) {
            int nth = typed;
            serverCheck(2, "word " + nth + " typed out: " + (nth == 2 ? "a stage sadder: MISERABLE" : "as sad as it gets already: MISERABLE still"), player ->
                    MementoMori.typeForTests(player) && MementoMori.doneForTests(player) == nth && EmotionUtil.get(player) == Emotion.MISERABLE);
            until(40, "...its gloom " + nth + " thirds: the shadow over its eyes at its darkest and going down its face, its aura bigger; its next word to type", () -> {
                float[] gloom = MementoClient.gloomForTests(mc.player), shade = MementoShade.drawnForTests(), aura = EmotionAuras.gloomDrawnForTests();
                int[] state = MementoScreen.stateForTests();
                if (gloom == null || aura == null || gloom[0] < nth / (float) MementoMori.PHRASES_EACH - 0.02F) {
                    return false;
                }
                LOGGER.info("[OMORITEST] MEMENTO MORI: {} words: gloom {}, shadow {} dark down to {}, aura {} x {} (with gloom {})", nth, gloom[0], shade[1], shade[2], aura[0], aura[1], aura[2]);
                // (Its aura: MISERABLE's own, 1.6 x 2.64 by 1.3, and as much more as its gloom.)
                return gloom[1] == nth && state[1] == nth && state[2] == 0 && shade[2] > -1.8F && shade[2] < -0.3F && shade[1] > 0.8F
                        && Math.abs(aura[0] - 1.6F * 1.3F * (1 + EmotionAuras.GLOOM_WIDER * aura[2])) < 0.01F
                        && Math.abs(aura[1] - 2.64F * 1.3F * (1 + EmotionAuras.GLOOM_TALLER * aura[2])) < 0.01F;
            });
            until(40, "...and all else darker again for it", () -> {
                float[] dim = MementoScreen.dimForTests();
                if (dim[0] < nth - 0.03F) {
                    return false;
                }
                float light = upperLight(mc);
                LOGGER.info("[OMORITEST] MEMENTO MORI: {} words typed: the sky {} bright (it was {}, and {} at first), all of it drawn {} darker", nth, light, num[9], num[8], dim[1]);
                boolean ok = light < num[9] * 0.9F && light > num[8] * 0.25F && dim[1] > 0.25F && dim[1] < 0.45F;
                num[9] = light;
                return ok;
            });
            step(2, () -> screenshot("omoritest_memento_gloom_" + nth + ".png"));
        }
        serverCheck(2, "its last word typed out (its third): up again, a minute ahead of it; its ENERGY bar shows it ready", player ->
                MementoMori.typeForTests(player) && MementoMori.doneForTests(player) == 3 && MementoMori.phaseForTests(player) == 1 && !FollowUps.held(player));
        until(20, "...this client: its keys shown no more, getting up", () -> mc.screen == null && MementoClient.actForTests(mc.player) == MementoActPayload.PRIMED
                && MementoScreen.stateForTests()[0] == 0);
        step(1, () -> {
            float[] dim = MementoScreen.dimForTests();
            LOGGER.info("[OMORITEST] MEMENTO MORI: its last word typed: all else {} words dark as it gets up", dim[0]);
            check("all else at its darkest as it gets up (its keys' screen gone: drawn over what is seen all the same)", dim[0] > 2);
        });
        shotAt.accept(6F, "omoritest_memento_rising_1.png");
        shotAt.accept(12F, "omoritest_memento_rising_2.png");
        step(26, () -> {
            float[] gloom = MementoClient.gloomForTests(mc.player), v = MementoClient.shownForTests(mc.player), gait = MementoClient.gaitForTests(mc.player);
            check("up: its keys back, seen through its own eyes, all its gloom on it", !FollowUpClient.locked() && !MementoClient.cameraForTests() && gloom != null
                    && gloom[0] > 0.9F);
            LOGGER.info("[OMORITEST] MEMENTO MORI: up: its chest leaning {}, its head {}, its arms {} / {} (elbows {} / {}), its legs {} / {}", v == null ? null : v[FollowUpMotion.TORSO_PITCH],
                    v == null ? null : v[FollowUpMotion.HEAD_PITCH], v == null ? null : v[FollowUpMotion.R_ARM_PITCH], v == null ? null : v[FollowUpMotion.L_ARM_PITCH],
                    v == null ? null : v[FollowUpMotion.R_ELBOW], v == null ? null : v[FollowUpMotion.L_ELBOW], v == null ? null : v[FollowUpMotion.R_LEG_PITCH],
                    v == null ? null : v[FollowUpMotion.L_LEG_PITCH]);
            check("...stood bowed: its chest sunk forward, its head hung, its arms let fall straight down from its shoulders, its legs under it",
                    v != null && gait != null && gait[1] < 0.05F && gait[2] == 1 && v[FollowUpMotion.TORSO_PITCH] > 0.22F && v[FollowUpMotion.HEAD_PITCH] > 0.6F
                            && Math.abs(v[FollowUpMotion.R_ARM_PITCH] + v[FollowUpMotion.TORSO_PITCH]) < 0.1F
                            && Math.abs(v[FollowUpMotion.L_ARM_PITCH] + v[FollowUpMotion.TORSO_PITCH]) < 0.1F && v[FollowUpMotion.R_ELBOW] < 0.25F
                            && v[FollowUpMotion.L_ELBOW] < 0.25F && Math.abs(v[FollowUpMotion.R_LEG_PITCH]) < 0.12F && Math.abs(v[FollowUpMotion.L_LEG_PITCH]) < 0.12F);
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
        until(60, "...and what is seen light again, its words done with", () -> MementoScreen.dimForTests()[0] == 0);
        // Going about meanwhile, its own keys': its head hung, its arms let fall, its feet dragged; its hand's swing its own still.
        step(2, () -> {
            own.run();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            java.util.Arrays.fill(num, 10, 16, 0);
            num[10] = 9;
            num[12] = 9;
            count[4] = 0;
            mc.options.keyUp.setDown(true);
        });
        serverCheck(8, "(it walks: where it is)", player -> {
            num[6] = (float) player.getZ();
            return true;
        });
        until(60, "its keys its own: it walks, and that is its going about: a stride's cycle gone round", () -> {
            float[] v = MementoClient.shownForTests(mc.player), gait = MementoClient.gaitForTests(mc.player);
            if (v == null || gait == null || gait[1] < 0.99F) {
                return false;
            }
            float[] feet = feetUp(v);
            // {its right leg's furthest forward and back, its left's; the most a knee bends; the least its head hangs; the furthest an arm is from hanging; the furthest a foot is off the floor}
            num[10] = Math.min(num[10], v[FollowUpMotion.R_LEG_PITCH]);
            num[11] = Math.max(num[11], v[FollowUpMotion.R_LEG_PITCH]);
            num[12] = Math.min(num[12], v[FollowUpMotion.L_LEG_PITCH]);
            num[13] = Math.max(num[13], v[FollowUpMotion.L_LEG_PITCH]);
            num[14] = Math.max(num[14], Math.max(v[FollowUpMotion.R_KNEE], v[FollowUpMotion.L_KNEE]));
            num[15] = Math.max(num[15], Math.max(feet[0], feet[1]));
            num[4] = count[4] == 0 ? v[FollowUpMotion.HEAD_PITCH] : Math.min(num[4], v[FollowUpMotion.HEAD_PITCH]);
            num[5] = Math.max(count[4] == 0 ? 0 : num[5], Math.max(Math.abs(v[FollowUpMotion.R_ARM_PITCH] + v[FollowUpMotion.TORSO_PITCH]),
                    Math.abs(v[FollowUpMotion.L_ARM_PITCH] + v[FollowUpMotion.TORSO_PITCH])));
            if (count[4] == 6) {
                screenshot("omoritest_memento_walk_own.png");
            }
            return ++count[4] >= 36;
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] MEMENTO MORI: going about: its right leg {} to {}, its left {} to {}, its knees {} at most, a foot {} px off the floor at most; its head hung {} at least, "
                    + "its arms {} from hanging at most", num[10], num[11], num[12], num[13], num[14], num[15], num[4], num[5]);
            check("its steps short, one foot before it and then the other (a third of how far a walk swings its legs)", num[10] < -0.2F && num[11] > 0.25F && num[12] < -0.2F
                    && num[13] > 0.25F && num[10] > -0.55F && num[11] < 0.6F && num[12] > -0.55F && num[13] < 0.6F);
            check("its feet dragged: neither ever more than a pixel and a half off the floor, its knees hardly bent for it", num[15] < 1.5F && num[14] < 0.9F);
            check("its head hung all the while, its arms let fall: never far from straight down", num[4] > 0.55F && num[5] < 0.25F);
            mc.options.keyUp.setDown(false);
        });
        serverCheck(2, "...and it has gone where its keys took it (nothing holds it)", player -> player.getZ() - num[6] > 3);
        step(10, () -> {
            float[] gait = MementoClient.gaitForTests(mc.player);
            check("stood still again: bowed as before", gait != null && gait[1] < 0.1F && MementoClient.shownForTests(mc.player) != null);
            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        // (Its swing is under way two ticks after it is begun, and drawn so the frame after that.)
        step(4, () -> {
            var model = ((net.minecraft.client.renderer.entity.player.PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(mc.player)).getModel();
            LOGGER.info("[OMORITEST] MEMENTO MORI: its hand swung: its arm {} (hanging: about -0.3), its head {}", model.rightArm.xRot, model.head.xRot);
            check("its hand swung as it hits: its arm up before it as the game swings it, its head hung still", mc.player.getAttackAnim(1) > 0 && model.rightArm.xRot < -0.8F
                    && model.head.xRot > 0.5F);
            screenshot("omoritest_memento_swing.png");
        });
        step(8, () -> mc.options.keyShift.setDown(true));
        step(12, () -> {
            float[] gait = MementoClient.gaitForTests(mc.player);
            check("crouched: its body as the game has it crouched (its going about given up meanwhile)", gait != null && gait[2] == 0 && MementoClient.shownForTests(mc.player) == null);
            mc.options.keyShift.setDown(false);
        });
        step(12, () -> {
            float[] gait = MementoClient.gaitForTests(mc.player);
            check("...and up from it: bowed again", gait != null && gait[2] == 1 && MementoClient.shownForTests(mc.player) != null);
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
            return MementoMori.phaseForTests(player) == -1 && ended != null && ended[0] == MementoMori.PHRASES_EACH && ended[3] == 3;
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

        // Whom it is done to, level with its OMORI as it begins (the user's: "que la animacion de memento mori nivele al
        // objetivo a la altura de omori al entrar en animacion"): hit in the air, brought down to it; lower than it, up to
        // it and kept there; on higher ground, left there, OMORI getting up onto it; OMORI itself in the air as its knife
        // hits (it jumped at it): where it is coming down to.
        section("memento.level");
        String air = "execute in minecraft:overworld run fill 996 -60 996 1004 -57 1006 air", floating = "NoGravity:1b," + still;
        // {which; what is built first (or nothing); how high OMORI stands; how high the husk is put, and how it is; how much
        // higher than its OMORI it is once its knife has hit; how far up onto it OMORI is drawn}
        Object[][] levels = {
                {"was", null, -60.0, -58.0, floating, 2F, 0F},
                {"above", null, -60.0, -58.0, floating, 0F, 0F},
                {"below", "execute in minecraft:overworld run fill 999 -60 998 1001 -60 1001 stone", -59.0, -60.0, still, 0F, 0F},
                {"ledge", "execute in minecraft:overworld run fill 999 -60 1002 1001 -60 1004 stone", -60.0, -59.0, still, 1F, 1F}};
        String[] said = {"as it was: hit two blocks up in the air, the husk is left there, OMORI under it",
                "hit two blocks up in the air: the husk is brought down level with its OMORI as its knife hits",
                "lower than its OMORI (which stands on a step): the husk is put up level with it as its knife hits, in the air",
                "on higher ground than its OMORI (a step up): the husk cannot be brought down to it, and is left on its step"};
        for (int i = 0; i < levels.length; i++) {
            Object[] level = levels[i];
            String which = (String) level[0], about = said[i];
            float over = (float) level[5], up = (float) level[6];
            settle.run();
            commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", air);
            if (level[1] != null) {
                commands(1, (String) level[1]);
            }
            commands(1, "execute in minecraft:overworld run tp @s 1000.5 " + level[2] + " 1000.5 0 0", "effect clear @s", "followup energy 10",
                    "summon minecraft:husk 1000.5 " + level[3] + " 1002.6 {" + level[4] + "}");
            step(10, own);
            primed.run();
            serverUntil(40, about, player -> {
                done[0] = angryHusk(player, 1000.5, 1002.6);
                if (done[0] == null) {
                    return false;
                }
                if (MementoMori.phaseForTests(player) == 1) {
                    MementoMori.levelOffForTests = which.equals("was");
                    num[4] = (float) (done[0].getY() - player.getY());
                    done[0].invulnerableTime = 0;
                    fullSwing(player);
                    player.attack(done[0]);
                    num[5] = (float) (done[0].getY() - player.getY());
                    LOGGER.info("[OMORITEST] LEVEL;{};the husk {} over its OMORI as its knife hits, {} once it has", which, num[4], num[5]);
                }
                return MementoMori.phaseForTests(player) == 2 && Math.abs(num[5] - over) < 1e-3;
            });
            until(20, "(this client: what it ends in)", () -> MementoClient.actForTests(mc.player) == MementoActPayload.EXECUTE);
            shotAt.accept(2F, "omoritest_memento_level_" + which + "_begins.png");
            shotAt.accept((float) cut, "omoritest_memento_level_" + which + "_cut.png");
            step(1, () -> {
                LivingEntity husk = (LivingEntity) mc.level.getEntity(done[0].getId());
                num[6] = husk == null ? 99 : (float) (husk.getY() - mc.player.getY());
                LOGGER.info("[OMORITEST] LEVEL;{};as its cut lands this client has the husk {} over its OMORI", which, num[6]);
                check("..." + which + ": and this client sees it there by the time its cut lands", Math.abs(num[6] - over) < 0.06F);
            });
            shotAt.accept(first - 3F, "omoritest_memento_level_" + which + "_on.png");
            step(1, () -> {
                float on = MementoClient.onItForTests(mc.player), upNow = MementoClient.upOnItForTests(mc.player);
                LOGGER.info("[OMORITEST] LEVEL;{};OMORI drawn {} forward onto it and {} up", which, on, upNow);
                check("..." + which + ": OMORI drawn onto it " + (up > 0 ? "and up, as high as it lies: not into the ground before it" : "no higher than it stands"),
                        on > 0.5F && Math.abs(upNow - up) < 0.06F);
            });
            serverCheck(1, "..." + which + ": kept at that height while it is held", player -> Math.abs(done[0].getY() - player.getY() - over) < 1e-3 && ((Mob) done[0]).isNoAi());
            shotAt.accept(last - 4F, "omoritest_memento_level_" + which + "_raised.png");
            serverCheck(1, "..." + which + ": until its last stab", player -> Math.abs(done[0].getY() - player.getY() - over) < 1e-3);
            serverUntil(60, "(its last stab fallen)", player -> {
                float[] now = MementoMori.lastForTests(player);
                return now != null && now[3] == 1;
            });
            if (which.equals("below")) {
                serverUntil(60, "...below: let go of after its last stab, it comes down to its own ground", player -> done[0].onGround() && Math.abs(done[0].getY() + 60) < 1e-3);
            }
            serverUntil(60, "(over)", player -> {
                MementoMori.levelOffForTests = false;
                return MementoMori.phaseForTests(player) == -1;
            });
        }
        // OMORI itself in the air as its knife hits: whom it is done to is where OMORI is coming down to, not lifted to where
        // it only passes.
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", air, arena, "effect clear @s", "followup energy 10",
                "summon minecraft:husk 1000.5 -60 1002.6 {" + still + "}");
        step(10, own);
        primed.run();
        step(1, () -> mc.options.keyJump.setDown(true));
        serverUntil(40, "OMORI in the air as its knife hits (it jumped at it): it is taken for on the ground it is coming down to, and the husk is not lifted off that", player -> {
            done[0] = angryHusk(player, 1000.5, 1002.6);
            if (done[0] == null) {
                return false;
            }
            if (MementoMori.phaseForTests(player) == 1 && !player.onGround() && player.getY() > -59.6) {
                num[4] = (float) (player.getY() + 60);
                num[5] = (float) (MementoMori.stands(player) + 60);
                done[0].invulnerableTime = 0;
                fullSwing(player);
                player.attack(done[0]);
                num[6] = (float) (done[0].getY() + 60);
                LOGGER.info("[OMORITEST] LEVEL;jump;OMORI {} over the ground as its knife hits, taken to stand {} over it; the husk {} over it once it has", num[4], num[5],
                        num[6]);
            }
            return MementoMori.phaseForTests(player) == 2 && num[4] > 0.4F && Math.abs(num[5]) < 1e-3 && Math.abs(num[6]) < 1e-3;
        });
        step(1, () -> mc.options.keyJump.setDown(false));
        shotAt.accept(cut + 1.5F, "omoritest_memento_level_jump_cut.png");
        serverCheck(1, "...jump: OMORI down by its cut, the two of them on the same ground", player -> player.onGround() && Math.abs(player.getY() + 60) < 1e-3
                && Math.abs(done[0].getY() + 60) < 1e-3);
        shotAt.accept(first - 3F, "omoritest_memento_level_jump_on.png");
        serverUntil(80, "(its last stab fallen)", player -> {
            float[] now = MementoMori.lastForTests(player);
            return now != null && now[3] == 1;
        });
        serverUntil(60, "(over)", player -> MementoMori.phaseForTests(player) == -1);
        // A player, lower than its OMORI: up level with it, and kept there in the air though it would come down of itself.
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", air, "execute in minecraft:overworld run fill 999 -60 998 1001 -60 1001 stone",
                "execute in minecraft:overworld run tp @s 1000.5 -59 1000.5 0 0", "effect clear @s", "followup energy 10");
        step(10, own);
        serverCheck(2, "(a test player before it, on the ground under its step)", player -> {
            done[1] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1002.6), 180, 1024, false);
            return done[1] != null;
        });
        primed.run();
        serverUntil(40, "a player lower than its OMORI (which stands on a step): put up level with it as its knife hits", player -> {
            if (MementoMori.phaseForTests(player) == 1) {
                num[4] = (float) (done[1].getY() - player.getY());
                done[1].invulnerableTime = 0;
                fullSwing(player);
                player.attack(done[1]);
                num[5] = (float) (done[1].getY() - player.getY());
                LOGGER.info("[OMORITEST] LEVEL;player;the player {} over its OMORI as its knife hits, {} once it has", num[4], num[5]);
            }
            return MementoMori.phaseForTests(player) == 2 && Math.abs(num[5]) < 1e-3 && Math.abs(player.getY() + 59) < 1e-3;
        });
        shotAt.accept(first - 3F, "omoritest_memento_level_player_on.png");
        step(1, () -> {
            LivingEntity other = (LivingEntity) mc.level.getEntity(done[1].getId());
            num[6] = other == null ? 99 : (float) (other.getY() - mc.player.getY());
            LOGGER.info("[OMORITEST] LEVEL;player;this client has it {} over its OMORI, OMORI drawn {} up onto it", num[6], MementoClient.upOnItForTests(mc.player));
            check("...player: as this client sees it too, OMORI on it no higher than it stands", Math.abs(num[6]) < 0.06F && Math.abs(MementoClient.upOnItForTests(mc.player)) < 0.06F);
        });
        serverCheck(1, "...player: kept there in the air, though it would come down of itself", player -> Math.abs(done[1].getY() - player.getY()) < 1e-3);
        shotAt.accept(last - 4F, "omoritest_memento_level_player_raised.png");
        serverCheck(1, "...player: until its last stab", player -> Math.abs(done[1].getY() - player.getY()) < 1e-3);
        serverUntil(80, "...player: let go of after its last stab, it comes down to its own ground", player -> {
            float[] now = MementoMori.lastForTests(player);
            return now != null && now[3] == 1 && Math.abs(done[1].getY() + 60) < 1e-3;
        });
        serverUntil(120, "(over, that player up again)", player -> !FollowUps.held((ServerPlayer) done[1]) && MementoMori.phaseForTests(player) == -1);
        commands(1, "testplayer remove", clear, air, arena);
        step(4, own);

        // Each stage of its gloom on another, from near: a player sat with its words, its shadow from before it, from its
        // corner and from its side; up with all of them typed: stood bowed, and going about.
        section("memento.seen");
        settle.run();
        commands(1, "emotion @s sad", clear, noPigs, "testplayer remove", arena, "effect clear @s", "kill @e[type=item,distance=..160]");
        step(10, own);
        serverCheck(2, "(a test player before it, MISERABLE)", player -> {
            done[1] = com.omori.omorimod.testplayer.TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1003.5), 180, 1024, false);
            EmotionUtil.setAndSync(done[1], Emotion.MISERABLE);
            return done[1] != null;
        });
        step(1, () -> {
            // Its shadow as it is laid on its head, pixel by pixel: its face (from its middle out to its side, down from its
            // brow), and round its corner.
            for (float gloom : new float[]{1 / 3F, 2 / 3F, 1}) {
                StringBuilder rows = new StringBuilder();
                for (int row = 2; row < 8; row++) {
                    rows.append(" | row ").append(row).append(':');
                    for (float across : new float[]{0.5F, 1.5F, 2.5F, 3.5F}) {
                        rows.append(String.format(java.util.Locale.ROOT, " %.2f", MementoShade.darkForTests(gloom, across, row + 0.5F, 0)));
                    }
                    rows.append(" /");
                    for (float back : new float[]{0.5F, 1.5F, 2.5F, 3.5F, 4.5F}) {
                        rows.append(String.format(java.util.Locale.ROOT, " %.2f", MementoShade.darkForTests(gloom, 4, row + 0.5F, back)));
                    }
                }
                LOGGER.info("[OMORITEST] MEMENTO MORI: its shadow with {} of its gloom (its face from its middle out / round its corner):{}", gloom, rows);
            }
            float third = 1 / 3F, two = 2 / 3F;
            check("one word typed: its shadow over its eyes, dark; none of it up under its hair, little of it on its mouth, none on its chin's middle",
                    MementoShade.darkForTests(third, 0.5F, 4.5F, 0) > 0.65F && MementoShade.darkForTests(third, 3.5F, 5.5F, 0) > 0.65F
                            && MementoShade.darkForTests(third, 0.5F, 1.5F, 0) == 0 && MementoShade.darkForTests(third, 0.5F, 6.5F, 0) < 0.25F
                            && MementoShade.darkForTests(third, 0.5F, 7.5F, 0) == 0);
            check("...no bar straight across its face: it hangs lower at the sides of its face than in its middle (its cheeks' outsides in it before its mouth is)",
                    MementoShade.darkForTests(third, 3.5F, 6.5F, 0) > MementoShade.darkForTests(third, 0.5F, 6.5F, 0) + 0.4F
                            && MementoShade.darkForTests(third, 2.5F, 6.5F, 0) > MementoShade.darkForTests(third, 1.5F, 6.5F, 0) + 0.1F
                            && MementoShade.darkForTests(third, 3.5F, 3.5F, 0) > MementoShade.darkForTests(third, 0.5F, 3.5F, 0) + 0.1F);
            check("...nor ended dead at its face's corners: it goes on round them onto its temples, fading out towards the back of its head",
                    MementoShade.darkForTests(third, 4, 4.5F, 0.5F) > 0.5F && MementoShade.darkForTests(third, 4, 4.5F, 0.5F) > MementoShade.darkForTests(third, 4, 4.5F, 1.5F) + 0.15F
                            && MementoShade.darkForTests(third, 4, 4.5F, 1.5F) > MementoShade.darkForTests(third, 4, 4.5F, 2.5F) + 0.1F
                            && MementoShade.darkForTests(third, 4, 4.5F, 3.5F) == 0);
            check("two words typed: down its face: its mouth in it, its chin's middle not yet", MementoShade.darkForTests(two, 0.5F, 6.5F, 0) > 0.6F
                    && MementoShade.darkForTests(two, 0.5F, 7.5F, 0) < 0.3F && MementoShade.darkForTests(two, 3.5F, 7.5F, 0) > 0.6F);
            check("all three: its whole face dark from its brow to its chin, round its corners to the middle of its head's sides and no further, and under its chin",
                    MementoShade.darkForTests(1, 0.5F, 7.5F, 0) > 0.9F && MementoShade.darkForTests(1, 3.5F, 3.5F, 0) > 0.9F && MementoShade.darkForTests(1, 0.5F, 1.5F, 0) == 0
                            && MementoShade.darkForTests(1, 4, 7.5F, 0.5F) > 0.7F && MementoShade.darkForTests(1, 4, 4.5F, 2.5F) > 0.2F
                            && MementoShade.darkForTests(1, 4, 4.5F, 5.5F) == 0 && MementoShade.darkForTests(1, 0.5F, 8.2F, 0.5F) > 0.5F);
        });
        Vec3 sat = new Vec3(1000.5, -58.97, 1003.38), stood = new Vec3(1000.5, -58.4, 1003.15);
        // (Its head from before it and below, from its corner, and from its side.)
        // (Its face looks down, sat as it is: from before it, low down, straight at it; from its corner, as low; from its side.)
        Vec3[] eyes = {new Vec3(1000.5, -59.52, 1002.5), new Vec3(1001.24, -59.4, 1002.76), new Vec3(1001.5, -59.1, 1003.2)};
        String[] ways = {"front", "corner", "side"};
        step(10, () -> {
            var other = mc.level.getEntity(done[1].getId());
            MementoClient.showForTests(other, -1, MementoActPayload.HUDDLE, 4000, 0);
            cameraAt(new Vec3(1001.5, -59.1, 1001.4), new Vec3(1000.5, -59.5, 1003.4));
        });
        step(30, () -> screenshot("omoritest_memento_seen_0.png"));
        for (int typed = 1; typed <= MementoMori.PHRASES_EACH; typed++) {
            int nth = typed;
            step(1, () -> {
                MementoClient.showForTests(mc.level.getEntity(done[1].getId()), -1, MementoActPayload.PHRASE, 0, nth);
                cameraAt(new Vec3(1001.5, -59.1, 1001.4), new Vec3(1000.5, -59.5, 1003.4));
            });
            step(36, () -> {
                float[] gloom = MementoClient.gloomForTests(mc.level.getEntity(done[1].getId()));
                check("another's gloom, " + nth + " of its words typed: " + nth + " thirds of it", gloom != null
                        && Math.abs(gloom[0] - nth / (float) MementoMori.PHRASES_EACH) < 0.03F);
                screenshot("omoritest_memento_seen_" + nth + ".png");
            });
            for (int way = 0; way < eyes.length; way++) {
                int from2 = way;
                step(1, () -> cameraAt(eyes[from2], sat));
                step(3, () -> screenshot("omoritest_memento_shade_" + nth + "_" + ways[from2] + ".png"));
            }
        }
        step(1, () -> {
            MementoClient.showForTests(mc.level.getEntity(done[1].getId()), -1, MementoActPayload.PRIMED, 1200, MementoMori.PHRASES_EACH);
            cameraAt(new Vec3(1001.1, -58.5, 1001.9), new Vec3(1000.5, -58.45, 1003.5));
        });
        for (int at : new int[]{4, 10, 16, 30}) {
            step(at == 4 ? 4 : at == 30 ? 14 : 6, () -> screenshot("omoritest_memento_seen_up_" + at + ".png"));
        }
        step(1, () -> {
            LivingEntity other = (LivingEntity) mc.level.getEntity(done[1].getId());
            float[] v = MementoClient.shownForTests(other), gait = MementoClient.gaitForTests(other);
            check("another up with all its words typed: seen stood bowed, its head hung, its arms let fall", v != null && gait != null && gait[1] < 0.05F
                    && v[FollowUpMotion.TORSO_PITCH] > 0.22F && v[FollowUpMotion.HEAD_PITCH] > 0.6F && Math.abs(v[FollowUpMotion.R_ARM_PITCH] + v[FollowUpMotion.TORSO_PITCH]) < 0.1F);
            cameraAt(new Vec3(998.1, -58.9, 1003.3), new Vec3(1000.5, -59.05, 1003.4));
        });
        step(4, () -> screenshot("omoritest_memento_bowed_side.png"));
        step(1, () -> cameraAt(new Vec3(1001.9, -59.0, 1001.3), new Vec3(1000.5, -59.05, 1003.4)));
        step(4, () -> screenshot("omoritest_memento_bowed_front.png"));
        // (Its face under its hung head: from before it, low down, and from its side.)
        step(1, () -> cameraAt(new Vec3(1000.95, -59.2, 1002.25), stood));
        step(4, () -> screenshot("omoritest_memento_seen_face.png"));
        step(1, () -> cameraAt(new Vec3(1001.6, -58.55, 1003.05), stood));
        step(4, () -> screenshot("omoritest_memento_seen_face_side.png"));
        // Going about: walked along before the camera (as others see it), a picture every other tick: seen from its side.
        // (This client's own player out of the pictures meanwhile, and what the husks left lying about.)
        commands(1, "execute in minecraft:overworld run tp @s 1014.5 -60 1008.5 180 0", "kill @e[type=item,distance=..160]");
        serverCheck(2, "(it is walked off to one side, as fast as a player walks)", player -> {
            done[1].absMoveTo(996.5, -60, 1003.5, -90, 0);
            mementoWalkX = 0.2158;
            mementoWalkZ = 0;
            mementoWalker = (ServerPlayer) done[1];
            return true;
        });
        step(1, () -> {
            count[5] = 0;
            java.util.Arrays.fill(num, 10, 16, 0);
            num[10] = 9;
        });
        until(80, "another going about: seen walking so, its strides slow and short, its feet along the floor, its head hung", () -> {
            LivingEntity other = (LivingEntity) mc.level.getEntity(done[1].getId());
            float[] v = other == null ? null : MementoClient.shownForTests(other), gait = other == null ? null : MementoClient.gaitForTests(other);
            if (v == null || gait == null || gait[1] < 0.99F || other.getX() < 998.2) {
                return false;
            }
            // (From its side, the camera going along with it.)
            cameraAt(new Vec3(other.getX() + 0.25, -59.0, 1006.25), new Vec3(other.getX() + 0.25, -59.1, 1003.5));
            float[] feet = feetUp(v);
            num[10] = Math.min(num[10], v[FollowUpMotion.R_LEG_PITCH]);
            num[11] = Math.max(num[11], v[FollowUpMotion.R_LEG_PITCH]);
            num[15] = Math.max(num[15], Math.max(feet[0], feet[1]));
            num[4] = count[5] == 0 ? v[FollowUpMotion.HEAD_PITCH] : Math.min(num[4], v[FollowUpMotion.HEAD_PITCH]);
            if (count[5] >= 2 && count[5] % 2 == 0 && count[5] <= 32) {
                screenshot("omoritest_memento_walk_" + String.format(java.util.Locale.ROOT, "%02d", count[5] / 2) + ".png");
            }
            if (++count[5] < 36) {
                return false;
            }
            LOGGER.info("[OMORITEST] MEMENTO MORI: another going about: its right leg {} to {}, a foot {} px off the floor at most, its head hung {} at least; a cycle every {} ticks",
                    num[10], num[11], num[15], num[4], 15 / 0.2158F / 4);
            return num[10] < -0.2F && num[11] > 0.25F && num[10] > -0.55F && num[11] < 0.6F && num[15] < 1.5F && num[4] > 0.55F;
        });
        // ...and from before it, as it comes.
        serverCheck(1, "(it is turned and walked towards the camera)", player -> {
            mementoWalker = null;
            done[1].absMoveTo(1000.5, -60, 1010.5, 180, 0);
            mementoWalkX = 0;
            mementoWalkZ = -0.2158;
            mementoWalker = (ServerPlayer) done[1];
            return true;
        });
        step(1, () -> {
            count[5] = 0;
            cameraAt(new Vec3(1001.6, -58.9, 1001.2), new Vec3(1000.5, -59.1, 1005.5));
        });
        until(80, "(it comes)", () -> {
            LivingEntity other = (LivingEntity) mc.level.getEntity(done[1].getId());
            float[] gait = other == null ? null : MementoClient.gaitForTests(other);
            if (gait == null || gait[1] < 0.99F || other.getZ() > 1007.2) {
                return false;
            }
            if (count[5] % 3 == 0 && count[5] <= 15) {
                screenshot("omoritest_memento_walk_front_" + count[5] / 3 + ".png");
            }
            return ++count[5] > 16;
        });
        serverCheck(1, "(it stops)", player -> {
            mementoWalker = null;
            return true;
        });
        step(12, () -> {
            LivingEntity other = (LivingEntity) mc.level.getEntity(done[1].getId());
            float[] gait = MementoClient.gaitForTests(other);
            check("...stopped: stood bowed again", gait != null && gait[1] < 0.1F);
            MementoClient.showForTests(other, -1, MementoActPayload.NONE, 0, 0);
            own.run();
        });

        section("memento.end");
        settle.run();
        step(1, () -> {
            alongside = null;
            mementoWalker = null;
            mc.options.keyUp.setDown(false);
            mc.options.keyShift.setDown(false);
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
