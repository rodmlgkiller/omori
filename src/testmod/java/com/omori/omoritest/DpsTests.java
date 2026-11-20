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
import static com.omori.omoritest.MariGuideTests.*;
import static com.omori.omoritest.TvGirlTests.*;
import static com.omori.omoritest.CoreTests.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): how hard and
 * how fast OMORI hits and is hit, feeling by feeling: measured.
 */
final class DpsTests {

    private DpsTests() {
    }

    /** What the "dps" section counts, of OMORI's plain knife hits on its husk (written on the server's thread). */
    static final class Dps {
        /** Whether it is counting; whether the server itself hits (the tick its attack is whole again) or the client clicks. */
        volatile boolean measuring, serverHits, clicking;
        /** Its husk (an entity's id). */
        volatile int husk = -1;
        /** Ticks counted; hits asked for, the ones that MISS, the ones that took HEART, the critical ones. */
        long ticks, asked, missed, landed, critical;
        /** HEART taken; how whole its attack was as each hit was asked for (what was asked of the game, of its attack damage), summed. */
        double heart, charge;

        void clear() {
            ticks = asked = missed = landed = critical = 0;
            heart = charge = 0;
        }
    }

    static final Dps DPS = new Dps();

    static boolean dpsListening;

    /** The husk the "dps" section hits (the server's). */
    @Nullable
    static Husk dpsHusk(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(24), husk -> husk.getTags().contains("dps") && husk.isAlive())
                .stream().findFirst().orElse(null);
    }

    /** The "dps" section's listeners, once: what is counted of each hit, and what is done every tick while it counts. */
    static void dpsListen() {
        if (dpsListening) {
            return;
        }
        dpsListening = true;
        // (After the mod's own rules, which are of the lowest priority too and were there first: a MISS is its cancelling.)
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true,
                net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
                    if (!DPS.measuring || event.getEntity().level().isClientSide || event.getEntity().getId() != DPS.husk
                            || !(event.getSource().getDirectEntity() instanceof ServerPlayer player)) {
                        return;
                    }
                    DPS.asked++;
                    DPS.charge += event.getOriginalAmount() / player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                    if (event.isCanceled()) {
                        DPS.missed++;
                    } else if (event.getAmount() > event.getOriginalAmount() * 1.2F + 1) {
                        // (A critical hit: x 1.5, then + 2, of a hit that varies by a fifth either way.)
                        DPS.critical++;
                    }
                });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) -> {
            if (DPS.measuring && !event.getEntity().level().isClientSide && event.getEntity().getId() == DPS.husk) {
                DPS.landed++;
                DPS.heart += event.getNewDamage();
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) -> {
            if (!DPS.measuring) {
                return;
            }
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                if (player instanceof com.omori.omorimod.testplayer.TestPlayer || !(player.serverLevel().getEntity(DPS.husk) instanceof Husk husk)) {
                    continue;
                }
                // Its husk never dies of it, its knife never wears (the SHINY KNIFE all through).
                husk.setHealth(husk.getMaxHealth());
                KnifeRules.setDealt(player, 0);
                DPS.ticks++;
                // The very tick its attack is whole again (what its crosshair shows): it hits.
                if (DPS.serverHits && player.getAttackStrengthScale(0) >= 1) {
                    player.attack(husk);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!DPS.clicking || mc.player == null || mc.level == null || mc.gameMode == null) {
                return;
            }
            // The same, as a player does it: the click, the tick its own crosshair shows its attack whole again.
            if (mc.level.getEntity(DPS.husk) instanceof Husk husk && mc.player.getAttackStrengthScale(0) >= 1) {
                mc.gameMode.attack(mc.player, husk);
                mc.player.swing(InteractionHand.MAIN_HAND);
            }
        });
    }

    /**
     * How much HEART a second OMORI's plain knife hits take, by what it feels (the user's: "una prueba de dps de los ataques
     * normales de omori con el shiny knife y todas las emociones, en la prueba el jugador atacara tan pronto como su ataque
     * se recarge ... manic tiene muchisimo mas peso ya que aumenta la velocidad de recarga del ataque"): its SHINY KNIFE
     * (kept new all through: it would wear), a husk with no armor that is healed every tick and cannot be knocked away,
     * OMORI hitting it the very tick its attack is whole again, for minutes of the game's time at each of its emotions (and
     * with BINOCULARS on for the ones that MISS more), at three of its levels. Counted from the game's own events: every hit
     * asked for, the ones that MISS, the critical ones, the HEART each really took.
     * <p>
     * Done by the server itself (its own count of its attack's recharge, a hit the tick it is whole) with the game's ticks
     * run many times faster (/tick rate; a client's own ticks never go faster than twenty a second), after two runs at the
     * game's own pace with the real click (the client's own recharge, the attack sent as a click sends it), to see that both
     * come to the same. Then what each emotion makes of what OMORI itself takes: the same hit some hundreds of times at each.
     * <p>
     * Each result is written "[OMORITEST] DPS;..." or "[OMORITEST] TAKEN;...", for a tool to make its tables of; beside
     * each, what the mod's own rules say it should be (its attack's rate, its HIT, its LUCK, its attack damage).
     * <p>
     * How long and how fast ({@link #setting}): omoritest.dps.ticks (5000 ticks each), omoritest.dps.click (1200 each of
     * the two clicked ones), omoritest.dps.rate (300 ticks a second); omoritest.dps.levels and omoritest.dps.emotions: only
     * those measured ("25", "neutral,angry,enraged,furious").
     * <p>
     * Its parts, each of which runs by itself too: dps.rules (the rules themselves, a moment's work), dps.measure (its
     * hits: minutes), dps.taken (what it takes).
     */
    static void sectionsDps(Minecraft mc) {
        String[] emotions = {"neutral", "happy", "ecstatic", "manic", "angry", "enraged", "furious", "sad", "depressed", "miserable"};
        java.util.List<String> measured = java.util.Arrays.stream(setting("omoritest.dps.emotions", String.join(",", emotions)).split(",")).map(String::trim).toList();
        int[] levels = java.util.Arrays.stream(setting("omoritest.dps.levels", "1,25,50").split(",")).mapToInt(level -> Integer.parseInt(level.trim())).toArray();
        int rate = setting("omoritest.dps.rate", 300), ticks = setting("omoritest.dps.ticks", 5000), clicked = setting("omoritest.dps.click", 1200);

        section("dps.setup");
        step(1, DpsTests::dpsListen);
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "effect clear @s", "emotion @s neutral", "charm @s equip none", "mari reset", "omoriknife set shiny_knife", "followup energy 0",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "kill @e[type=husk,distance=..60]", "testplayer remove",
                "execute in minecraft:overworld run fill 994 -60 996 1007 -56 1012 air",
                "summon minecraft:husk 1000.5 -60 1002.5 {PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"dps\"],Health:1024f,attributes:["
                        + "{id:\"minecraft:generic.max_health\",base:1024},{id:\"minecraft:generic.movement_speed\",base:0},"
                        + "{id:\"minecraft:generic.armor\",base:0},{id:\"minecraft:generic.knockback_resistance\",base:1}]}");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            noChat = true;
        });
        serverCheck(5, "(a husk with no armor, 1024 of health, that cannot be knocked away, two blocks before OMORI; feeling nothing)", player -> {
            Husk husk = dpsHusk(player);
            return husk != null && husk.getAttributeValue(Attributes.ARMOR) == 0 && husk.getMaxHealth() == 1024 && EmotionUtil.get(husk) == Emotion.NEUTRAL
                    && husk.distanceTo(player) < 2.5F;
        });
        // The rules themselves first (the user's, after the first of these measurements: "aplica los cambios pero que angry
        // enraged y furius multiplique 1.15 1.3 1.5"; then: "ahora que angry enraged y furious multipliquen el daño 1.25
        // 1.50 1.80 y el daño recibido ahora sea 1.25 1.35 1.50"), at three levels: what an emotion makes of OMORI's hit, of
        // how fast its attack comes back and of what it takes, each counted once. ANGRY, ENRAGED, FURIOUS: its whole hit
        // (its knife's 5 and a tenth of its ATK) x1.25 / 1.5 / 1.8, and what it takes x1.25 / 1.35 / 1.5; HAPPY, ECSTATIC,
        // MANIC: its attack back x1.15 / 1.3 / 1.5; SAD, DEPRESSED, MISERABLE: x0.9 / 0.8 / 0.7, and what it takes x0.9 /
        // 0.85 / 0.8; its SPEED counting for its attack as it is feeling nothing (1.2 x (1 + SPD / 200)).
        section("dps.rules");
        double[] quick = {1.15, 1.3, 1.5}, slow = {0.9, 0.8, 0.7}, hard = {1.25, 1.5, 1.8}, more = {1.25, 1.35, 1.5}, less = {0.9, 0.85, 0.8};
        for (int level : new int[]{1, 25, 50}) {
            for (String emotion : emotions) {
                commands(1, "omoriexp @s level " + level, "charm @s equip none", "emotion @s " + emotion);
                serverCheck(3, "level " + level + " " + emotion.toUpperCase(java.util.Locale.ROOT) + ": its hit, its attack's speed and what it takes by the rules, each emotion counted once", player -> {
                    OmoriStats plain = OmoriStats.forLevel(level), stats = OmoriStats.current(player);
                    Emotion feels = EmotionUtil.get(player);
                    int tier = Math.max(1, feels.tier());
                    double hits = feels.family() == Emotion.ANGRY ? hard[tier - 1] : 1;
                    double fast = feels.family() == Emotion.HAPPY ? quick[tier - 1] : feels.family() == Emotion.SAD ? slow[tier - 1] : 1;
                    double takes = feels.family() == Emotion.ANGRY ? more[tier - 1] : feels.family() == Emotion.SAD ? less[tier - 1] : 1;
                    double damage = (5 + plain.attack() / 10) * hits, speed = 1.2 * (1 + plain.speed() / 200) * fast;
                    double hit = 100 - (feels.family() == Emotion.HAPPY ? 10 * tier : 0);
                    LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] RULES;%d;%s;%.4f;%.4f;%.4f;%.4f;%.1f;%.3f", level, feels.id(),
                            player.getAttributeValue(Attributes.ATTACK_DAMAGE), damage, player.getAttributeValue(Attributes.ATTACK_SPEED), speed, stats.hit(),
                            com.omori.omorimod.stats.EmotionEffects.damageTaken(feels)));
                    return feels.id().equals(emotion) && near(player.getAttributeValue(Attributes.ATTACK_DAMAGE), damage)
                            && near(player.getAttributeValue(Attributes.ATTACK_SPEED), speed) && near(stats.hit(), hit)
                            && near(stats.attack(), plain.attack() * hits) && near(com.omori.omorimod.stats.EmotionEffects.damageTaken(feels), takes);
                });
            }
        }
        // ...and what a charm's HIT makes up for of an emotion's misses: half of them (it was all of them).
        Object[][] worn = {{"neutral", "binoculars", 300.0}, {"happy", "binoculars", 95.0}, {"ecstatic", "binoculars", 90.0}, {"manic", "binoculars", 85.0},
                {"manic", "gladiolus_hairband", 85.0}, {"manic", "eye_patch", 45.0}, {"manic", "none", 70.0}};
        for (Object[] one : worn) {
            commands(1, "omoriexp @s level 25", "charm @s equip " + one[1], "emotion @s " + one[0]);
            serverCheck(3, ((String) one[0]).toUpperCase(java.util.Locale.ROOT) + " wearing " + one[1] + ": HIT " + one[2], player ->
                    EmotionUtil.get(player).id().equals(one[0]) && near(OmoriStats.current(player).hit(), (Double) one[2]));
        }
        commands(1, "charm @s equip none", "emotion @s neutral");
        section("dps.measure");
        // At the game's own pace, the real click: NEUTRAL and MANIC, a minute each.
        if (clicked > 0) {
            dpsCase(mc, 25, "neutral", "none", clicked, true);
            step(2, () -> screenshot("omoritest_dps_click_neutral.png"));
            dpsCase(mc, 25, "manic", "none", clicked, true);
            step(2, () -> screenshot("omoritest_dps_click_manic.png"));
        }
        // The server's own hits, the game's ticks many times faster.
        commands(1, "tick rate " + rate);
        for (int level : levels) {
            for (String emotion : emotions) {
                if (measured.contains(emotion)) {
                    dpsCase(mc, level, emotion, "none", ticks, false);
                }
            }
            for (String emotion : new String[]{"happy", "ecstatic", "manic"}) {
                if (measured.contains(emotion)) {
                    dpsCase(mc, level, emotion, "binoculars", ticks, false);
                }
            }
            // (And the two strongest with a CHARM that gives ATK, LUCK and HIT at once: what the rules make of all three.)
            if (measured.contains("manic")) {
                dpsCase(mc, level, "manic", "gladiolus_hairband", ticks, false);
            }
            if (measured.contains("furious")) {
                dpsCase(mc, level, "furious", "gladiolus_hairband", ticks, false);
            }
        }
        commands(1, "tick rate 20", "charm @s equip none", "emotion @s neutral");
        section("dps.taken");
        // What OMORI itself takes of a hit, by what it feels: the same blow (a husk's, 40 of damage) two thousand times each
        // (four hundred a tick: each varies by a fifth either way, and its armor makes more than that of it).
        commands(1, "omoriexp @s level 25", "gamemode survival");
        for (String emotion : emotions) {
            if (!measured.contains(emotion)) {
                continue;
            }
            double[] lost = new double[2];
            int rounds = 5, hits = 400;
            commands(1, "emotion @s " + emotion);
            for (int round = 1; round <= rounds; round++) {
                boolean last = round == rounds;
                serverCheck(round == 1 ? 4 : 1, (last ? "" : "(") + "what OMORI takes of a hit, " + emotion.toUpperCase(java.util.Locale.ROOT) + (last ? "" : ": on)"), player -> {
                    Husk husk = dpsHusk(player);
                    if (husk == null) {
                        return false;
                    }
                    int most = JuiceUtil.get(player).max();
                    for (int i = 0; i < hits; i++) {
                        player.setHealth(player.getMaxHealth());
                        JuiceUtil.setAndSync(player, JuiceUtil.get(player).withCurrent(most), false);
                        player.invulnerableTime = 0;
                        float before = player.getHealth();
                        player.hurt(player.damageSources().mobAttack(husk), 40);
                        lost[0] += before - player.getHealth();
                        lost[1] += most - JuiceUtil.get(player).current();
                    }
                    player.setHealth(player.getMaxHealth());
                    JuiceUtil.setAndSync(player, JuiceUtil.get(player).withCurrent(most), false);
                    player.setDeltaMovement(Vec3.ZERO);
                    if (last) {
                        LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] TAKEN;%d;%s;%d;%.3f;%.3f;%.1f", OmoriExp.getLevel(player),
                                EmotionUtil.get(player).id(), rounds * hits, lost[0] / (rounds * hits), lost[1] / (rounds * hits),
                                OmoriArmor.uncappedArmor(player)));
                    }
                    return EmotionUtil.get(player).id().equals(emotion) && lost[0] + lost[1] > 0;
                });
            }
        }
        section("dps.end");
        commands(1, "tick rate 20", "emotion @s neutral", "gamemode creative", "kill @e[type=husk,tag=dps]", "gamerule doDaylightCycle true", "gamerule doMobSpawning true",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(5, () -> noChat = false);
    }

    /**
     * A number given to a run from outside: a system property of that name or, in capitals with underscores for its dots,
     * the environment's (OMORITEST_DPS_TICKS for omoritest.dps.ticks); {@code or} with neither.
     */
    static int setting(String name, int or) {
        String given = System.getenv(name.toUpperCase(java.util.Locale.ROOT).replace('.', '_'));
        return Integer.getInteger(name, given != null && given.matches("\\d+") ? Integer.parseInt(given) : or);
    }

    /** The same for a text (omoritest.dps.levels: "1,25,50"). */
    static String setting(String name, String or) {
        String given = System.getenv(name.toUpperCase(java.util.Locale.ROOT).replace('.', '_'));
        return System.getProperty(name, given != null && !given.isBlank() ? given : or);
    }

    /**
     * One run of the "dps" section: OMORI at that level, feeling that, wearing that CHARM ("none": none), hits its husk for
     * that many ticks ({@code click}: the client's own clicks, at the game's pace; else the server's hits, as fast as the
     * game's ticks are run), and what came of it is written, beside what the mod's rules say it should be.
     */
    static void dpsCase(Minecraft mc, int level, String emotion, String charm, int ticks, boolean click) {
        String name = "level " + level + " " + emotion.toUpperCase(java.util.Locale.ROOT) + (charm.equals("none") ? "" : " with " + charm.toUpperCase(java.util.Locale.ROOT))
                + (click ? " (clicked)" : "");
        commands(1, "omoriexp @s level " + level, "charm @s equip " + charm, "emotion @s " + emotion, "omoriknife set shiny_knife");
        serverCheck(3, "(" + name + ": ready)", player -> {
            Husk husk = dpsHusk(player);
            DPS.clear();
            if (husk == null) {
                return false;
            }
            husk.invulnerableTime = 0;
            DPS.husk = husk.getId();
            DPS.serverHits = !click;
            DPS.measuring = true;
            Object worn = com.omori.omorimod.charm.CharmUtil.worn(player);
            return EmotionUtil.get(player).id().equals(emotion) && OmoriExp.getLevel(player) == level
                    && KnifeRules.kind(player) == com.omori.omorimod.item.KnifeKind.SHINY && (worn == null) == charm.equals("none");
        });
        if (click) {
            step(1, () -> DPS.clicking = DPS.measuring);
        }
        // (Nothing to wait for if there was no husk to hit.)
        serverUntil(ticks + 400, "(" + name + ": " + ticks + " ticks of hitting)", player -> !DPS.measuring || DPS.ticks >= ticks);
        serverCheck(1, name + ": its hits as the mod's rules say (its attack's rate, its HIT, its LUCK, its attack damage)", player -> {
            DPS.measuring = false;
            DPS.clicking = false;
            OmoriStats stats = OmoriStats.current(player);
            double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE), speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
            double seconds = DPS.ticks / 20.0, measured = DPS.heart / seconds;
            // By the rules: a hit every whole tick its recharge takes; HIT in a hundred of them land; LUCK in a hundred of
            // those are critical (x 1.5, + 2); each varies about what it is by a fifth either way.
            double every = Math.ceil(20 / speed - 1e-6), lands = Math.min(1, stats.hit() / 100), critical = Math.min(1, stats.luck() / 100);
            double model = 20 / every * lands * (damage * (1 + 0.5 * critical) + 2 * critical);
            LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] DPS;%s;%d;%s;%s;%d;%d;%d;%d;%d;%.2f;%.4f;%.4f;%.1f;%.1f;%.4f;%.3f;%.3f",
                    click ? "click" : "server", level, emotion, charm, DPS.ticks, DPS.asked, DPS.missed, DPS.landed, DPS.critical, DPS.heart, damage, speed,
                    stats.hit(), stats.luck(), DPS.asked == 0 ? 0 : DPS.charge / DPS.asked, measured, model));
            // (Within what chance alone moves it by, over this many hits.)
            return DPS.landed > 20 && Math.abs(measured - model) < model * (click ? 0.2 : 0.1) && EmotionUtil.get(player).id().equals(emotion)
                    && KnifeRules.kind(player) == com.omori.omorimod.item.KnifeKind.SHINY;
        });
    }

    /** Whether that one wears a whole set of netherite armor, each piece unbreakable with Protection IV (/testplayer armored). */
    static boolean inNetherite(net.minecraft.world.entity.LivingEntity who) {
        var protection = who.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.PROTECTION);
        net.minecraft.world.item.Item[] pieces = {net.minecraft.world.item.Items.NETHERITE_HELMET, net.minecraft.world.item.Items.NETHERITE_CHESTPLATE,
                net.minecraft.world.item.Items.NETHERITE_LEGGINGS, net.minecraft.world.item.Items.NETHERITE_BOOTS};
        net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
        for (int i = 0; i < pieces.length; i++) {
            ItemStack piece = who.getItemBySlot(slots[i]);
            if (!piece.is(pieces[i]) || !piece.has(net.minecraft.core.component.DataComponents.UNBREAKABLE)
                    || net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(protection, piece) != 4) {
                return false;
            }
        }
        return true;
    }
}
