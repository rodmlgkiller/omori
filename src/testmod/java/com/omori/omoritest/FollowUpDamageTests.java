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
import static com.omori.omoritest.HappyTests.*;
import static com.omori.omoritest.AngryTests.*;
import static com.omori.omoritest.SadTests.*;
import static com.omori.omoritest.DpsTests.*;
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
 * The test mod's sections (OmoriTestMod: its steps and its checks are there, and what its sections share): what each of
 * OMORI's follow-ups deals, measured (the user's: "podrias hacer unta tabla comparativa de daño por skill de followup de
 * todas las skills de followup de todas las emociones en estas tablas para comparar las emociones con niveles estaran
 * amplificadas al maximo, se mostrara la calculacion del daño con las pruebas pasadas y la formula que se utiliza para
 * calculcarlas").
 * <p>
 * Each of the twelve used as its player would (or as near that as a test gets: what a click or a key would ask of the
 * server, asked of it), some times over, on a husk with no armor that feels nothing, by an OMORI at one level with its
 * SHINY KNIFE and no CHARM, feeling nothing, MANIC, FURIOUS or MISERABLE: its emotions at their strongest. Every hit it
 * lands is counted from the game's own events: what was asked of the game (what its rule says: checked here against its
 * formula, hit by hit), what its other rules made of that before OMORI's own (STABBING STANCE's half as hard again), what
 * OMORI's own made of it (HIT, LUCK, a fifth either way: stats/OmoriCombat), and what HEART it took.
 * <p>
 * Each use is written "[OMORITEST] FDMG;..." for a tool to make its tables of (tools/FollowUpDamage).
 * <p>
 * Its parts, each of which runs by itself too: fdmg.neutral, fdmg.happy, fdmg.angry, fdmg.sad. How it is run
 * (DpsTests.setting): omoritest.fdmg.level (30), omoritest.fdmg.runs (4 uses of each; the long ones: fewer).
 * <p>
 * Again as even_fdmg, each once: on one of the mod's own (the husk taken for one: AsItComes) with OMORI's tables all
 * askew, each hit what it is by the same rules with the tables as they come (EvenTests has the rest of that).
 */
final class FollowUpDamageTests {

    private FollowUpDamageTests() {
    }

    /** A hit asked for of the one these count: what kind, what was asked, what was left of that before OMORI's own rules, after them, what HEART it took. */
    static final class Hit {
        final String type;
        final float said, before, ruled;
        final boolean missed;
        float took;
        boolean landed;

        Hit(String type, float said, float before, float ruled, boolean missed) {
            this.type = type;
            this.said = said;
            this.before = before;
            this.ruled = ruled;
            this.missed = missed;
        }

        /** A critical hit: x 1.5, then + 2, of a hit that varies by a fifth either way. */
        boolean critical() {
            return !missed && ruled > before * 1.2F + 1;
        }
    }

    static final List<Hit> FD_HITS = java.util.Collections.synchronizedList(new ArrayList<>());
    /** Whether hits are being counted, and whose (an entity's id); whether that one is made whole every tick. */
    static volatile boolean fdCounting, fdHealing;
    static volatile int fdTarget = -1;
    /** What a use has to say for itself besides its hits (written with it). */
    static volatile String fdNote = "";
    static boolean fdListening;
    /** With OMORI's tables made others (even_fdmg); what its knife hits for and its LUCK are with them as they come, feeling each. */
    private static boolean fdEven;
    private static final java.util.Map<Emotion, double[]> FD_COMES = new java.util.EnumMap<>(Emotion.class);

    /** What a hit of its knife's is worth here, what these rules are of. */
    private static double fdKnife(ServerPlayer player) {
        return fdEven ? FD_COMES.get(EmotionUtil.get(player))[0] : player.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** ...and its LUCK. */
    private static double fdLuck(ServerPlayer player) {
        return fdEven ? FD_COMES.get(EmotionUtil.get(player))[1] : OmoriStats.current(player).luck();
    }

    /** What was asked of the game for the hit going on, as it was before OMORI's own rules (a listener of the lowest priority has only what they left). */
    private static float fdBefore;

    static String fdType(net.minecraft.world.damagesource.DamageSource source) {
        return source.typeHolder().unwrapKey().map(key -> key.location().getPath()).orElse("?");
    }

    static void fdListen() {
        if (fdListening) {
            return;
        }
        fdListening = true;
        // (After whatever makes more of a hit before OMORI's own rules: SadFollowUps' stab, of high priority.)
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, false, net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
            if (fdCounting && !event.getEntity().level().isClientSide && event.getEntity().getId() == fdTarget) {
                fdBefore = event.getAmount();
            }
        });
        // (After the mod's own rules, which are of the lowest priority too and were there first: a MISS is their cancelling.)
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true, net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, event -> {
            if (!fdCounting || event.getEntity().level().isClientSide || event.getEntity().getId() != fdTarget
                    || !(event.getSource().getEntity() instanceof ServerPlayer)) {
                return;
            }
            FD_HITS.add(new Hit(fdType(event.getSource()), event.getOriginalAmount(), event.isCanceled() ? event.getOriginalAmount() : fdBefore,
                    event.isCanceled() ? 0 : event.getAmount(), event.isCanceled()));
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) -> {
            if (fdCounting && !event.getEntity().level().isClientSide && event.getEntity().getId() == fdTarget && !FD_HITS.isEmpty()) {
                Hit last = FD_HITS.get(FD_HITS.size() - 1);
                if (!last.landed && !last.missed) {
                    last.took = event.getNewDamage();
                    last.landed = true;
                }
            }
        });
        // What hurts OMORI itself meanwhile (nothing should, but the husk it goes up to): said.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) -> {
            if (fdCounting && event.getEntity() instanceof ServerPlayer player && !(player instanceof com.omori.omorimod.testplayer.TestPlayer)) {
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] FHURT;%s;%s;%.3f;%.1f;%.2f,%.2f,%.2f", event.getSource().getMsgId(),
                        event.getSource().getEntity(), event.getNewDamage(), player.getHealth(), player.getX(), player.getY(), player.getZ()));
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) -> {
            if (!fdCounting) {
                return;
            }
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                if (player instanceof com.omori.omorimod.testplayer.TestPlayer) {
                    continue;
                }
                // Its knife never wears (the SHINY KNIFE all through); whom it hits never dies of it.
                KnifeRules.setDealt(player, 0);
                if (fdHealing && player.serverLevel().getEntity(fdTarget) instanceof net.minecraft.world.entity.LivingEntity target && target.isAlive()) {
                    target.setHealth(target.getMaxHealth());
                }
            }
        });
    }

    /** Whom these count the hits on (the server's), or null. */
    @Nullable
    static net.minecraft.world.entity.LivingEntity fdWhom(ServerPlayer player) {
        return player.serverLevel().getEntity(fdTarget) instanceof net.minecraft.world.entity.LivingEntity target && target.isAlive() ? target : null;
    }

    /**
     * The world's own mobs that would go for its player, within two hundred blocks of it: not the husks these put there
     * (their tag), nor anything of the mod's.
     */
    static List<net.minecraft.world.entity.Mob> fdStrays(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(200),
                mob -> mob instanceof net.minecraft.world.entity.monster.Enemy && !mob.getTags().contains("fu")
                        && "minecraft".equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace()));
    }

    /** How many hits of that kind have been asked for so far (those that MISS too). */
    static int fdCount(String type) {
        synchronized (FD_HITS) {
            return (int) FD_HITS.stream().filter(hit -> hit.type.equals(type)).count();
        }
    }

    static boolean fdNear(double value, double expected) {
        return Math.abs(value - expected) <= 0.02 + 0.002 * Math.abs(expected);
    }

    private static final String FD_STILL = "PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"fu\"],Health:1000f,attributes:[{id:\"minecraft:generic.max_health\",base:1000},"
            + "{id:\"minecraft:generic.movement_speed\",base:0},{id:\"minecraft:generic.armor\",base:0}]";
    private static final String FD_ARENA = "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", FD_CLEAR = "kill @e[type=husk,distance=..200]";

    /**
     * A use of one of them begins: OMORI feels that, where these are done, with all its ENERGY, a new husk that far before
     * it; its hits counted from now.
     */
    static void fdBegin(Minecraft mc, String what, String emotion, int run, double far) {
        commands(1, "emotion @s " + emotion, FD_CLEAR, "testplayer remove", FD_ARENA, "effect clear @s", "followup energy 10", "kill @e[type=omori:juice_drop]",
                "kill @e[type=item,distance=..200]",
                String.format(java.util.Locale.ROOT, "summon minecraft:husk 1000.5 -60 %.1f {%s}", 1000.5 + far, FD_STILL));
        step(6, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            alongside = null;
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
        });
        serverCheck(3, "(" + what + ", " + emotion.toUpperCase(java.util.Locale.ROOT) + ", use " + run + ": ready)", player -> {
            Husk husk = happyHusk(player);
            FD_HITS.clear();
            fdNote = "";
            if (husk == null) {
                return false;
            }
            husk.invulnerableTime = 0;
            fdTarget = husk.getId();
            fdHealing = true;
            player.setHealth(player.getMaxHealth());
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            KnifeRules.setDealt(player, 0);
            fdCounting = true;
            boolean ready = EmotionUtil.get(player).id().equals(emotion) && KnifeRules.kind(player) == com.omori.omorimod.item.KnifeKind.SHINY && OmoriBattle.energy(player) == 10
                    && Math.abs(husk.distanceTo(player) - far) < 0.2 && husk.getAttributeValue(Attributes.ARMOR) == 0;
            if (!ready) {
                // (Which of those it is not: said, for whoever reads this after.)
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] FREADY;%s;%d;%s;%s;%d;%.3f;%.3f;%.1f;%.2f,%.2f,%.2f;%b", what, run, EmotionUtil.get(player).id(),
                        KnifeRules.kind(player), OmoriBattle.energy(player), husk.distanceTo(player), far, husk.getAttributeValue(Attributes.ARMOR), player.getX(), player.getY(),
                        player.getZ(), player.onGround()));
            }
            return ready;
        });
    }

    /**
     * Its knife hit, again and again until it has landed (one that MISSes sets nothing off), each charged all the way: until
     * what it sets off has begun.
     */
    static void fdStrike(String what, java.util.function.Predicate<ServerPlayer> begun) {
        serverUntil(80, "(" + what + ": its knife hit lands, and sets it off)", player -> {
            if (begun.test(player)) {
                return true;
            }
            net.minecraft.world.entity.LivingEntity whom = fdWhom(player);
            if (whom != null) {
                whom.invulnerableTime = 0;
                fullSwing(player);
                player.attack(whom);
            }
            return begun.test(player);
        });
    }

    /**
     * A use of one of them is over: its hits are written, and what was asked of the game for each is what its rule says
     * ({@code wrong}: null if so; else what is not).
     */
    static void fdEnd(String what, String emotion, int run, java.util.function.BiFunction<ServerPlayer, List<Hit>, String> wrong) {
        serverCheck(2, what + " (" + emotion.toUpperCase(java.util.Locale.ROOT) + ", use " + run + "): each hit it asks of the game is what its rule says", player -> {
            fdCounting = false;
            List<Hit> hits;
            synchronized (FD_HITS) {
                hits = new ArrayList<>(FD_HITS);
            }
            OmoriStats stats = OmoriStats.current(player);
            double knife = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            float said = 0, took = 0;
            int missed = 0, critical = 0;
            StringBuilder each = new StringBuilder();
            for (Hit hit : hits) {
                said += hit.said;
                took += hit.took;
                missed += hit.missed ? 1 : 0;
                critical += hit.critical() ? 1 : 0;
                each.append(each.length() == 0 ? "" : "|").append(String.format(java.util.Locale.ROOT, "%s:%.3f:%.3f:%.3f:%.3f:%s", hit.type, hit.said, hit.before, hit.ruled,
                        hit.took, hit.missed ? "M" : hit.critical() ? "C" : "-"));
            }
            String problem = wrong.apply(player, hits);
            LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] FDMG;%s;%s;%d;%d;%.4f;%.2f;%.1f;%.1f;%.4f;%.1f;%d;%.3f;%.3f;%d;%d;%s;%s;%s", what, emotion, run,
                    OmoriExp.getLevel(player), knife, stats.attack(), stats.luck(), stats.hit(), player.getAttributeValue(Attributes.ATTACK_SPEED),
                    player.getCurrentItemAttackStrengthDelay(), hits.size(), said, took, missed, critical, fdNote.isEmpty() ? "-" : fdNote, problem == null ? "ok" : problem,
                    each));
            return problem == null;
        });
    }

    /** The hits of that kind among those. */
    static List<Hit> fdOf(List<Hit> hits, String type) {
        return hits.stream().filter(hit -> hit.type.equals(type)).toList();
    }

    static void sectionsFollowUpDamage(Minecraft mc) {
        sections(mc, "fdmg", false, setting("omoritest.fdmg.runs", 4));
        sections(mc, "even_fdmg", true, 1);
    }

    private static void sections(Minecraft mc, String group, boolean even, int runs) {
        int level = setting("omoritest.fdmg.level", 30);
        var attackAgain = com.omori.omorimod.followup.FollowUp.ATTACK_AGAIN;
        var trip = com.omori.omorimod.followup.FollowUp.TRIP;
        var finalStrike = com.omori.omorimod.followup.FollowUp.FINAL_STRIKE;
        var sprint = com.omori.omorimod.followup.FollowUp.SPRINT;
        var trickshot = com.omori.omorimod.followup.FollowUp.TRICKSHOT;
        var frenzy = com.omori.omorimod.followup.FollowUp.FRENZY;
        var cripplingStab = com.omori.omorimod.followup.FollowUp.CRIPPLING_STAB;
        var laceration = com.omori.omorimod.followup.FollowUp.LACERATION;
        var terminate = com.omori.omorimod.followup.FollowUp.TERMINATE;
        var defensiveRecovery = com.omori.omorimod.followup.FollowUp.DEFENSIVE_RECOVERY;
        var stabbingStance = com.omori.omorimod.followup.FollowUp.STABBING_STANCE;
        int[] cuts = com.omori.omorimod.skill.SkillEffects.finalStrikeCuts();
        int[] count = new int[4];
        float[] heart = new float[8];

        section(group + ".setup");
        step(1, FollowUpDamageTests::fdListen);
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "effect clear @s", "emotion @s neutral", "charm @s equip none", "mari reset", "omoriexp @s level " + level, "omoriknife set shiny_knife",
                "followup stage unlocked", "testplayer remove", FD_ARENA, FD_CLEAR, "kill @e[type=omori:juice_drop]", "gamerule naturalRegeneration false",
                "execute in minecraft:overworld run fill 975 -61 990 1035 -61 1075 grass_block",
                "execute in minecraft:overworld run fill 975 -60 990 1035 -57 1030 air", "execute in minecraft:overworld run fill 975 -60 1031 1035 -57 1075 air",
                "followup energy 10");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            alongside = null;
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            noChat = true;
            com.omori.omorimod.client.KeysOff.offForTests = false;
            com.omori.omorimod.client.SadClient.wantForTests(-1);
            // (Its knife in its hand, whatever it held before.)
            for (int i = 0; i < 9; i++) {
                if (KnifeRules.isKnife(mc.player.getInventory().getItem(i))) {
                    mc.player.getInventory().selected = i;
                }
            }
        });
        serverCheck(3, "(an OMORI of level " + level + " with its SHINY KNIFE in its hand, no CHARM and its follow-ups)", player ->
                OmoriExp.getLevel(player) == level && KnifeRules.kind(player) == com.omori.omorimod.item.KnifeKind.SHINY
                        && KnifeRules.isKnife(player.getMainHandItem())
                        && com.omori.omorimod.charm.CharmUtil.worn(player) == null && com.omori.omorimod.followup.FollowUps.unlocked(player));
        // Nothing else there that would hit it or shove it between its uses: with other sections done first, in a world that
        // still let its own mobs come (this flat ground's, at noon too), those that had come hit it, a little each time, pushed
        // it off its mark and into the air (a knife hit dealt falling is half as hard again): a use in five began out of
        // place. None are to come from now (doMobSpawning, above); those there already go: and one put there now, to see
        // that they do.
        commands(1, "execute in minecraft:overworld run summon minecraft:slime 1020.5 -60 1010.5 {Size:1}");
        serverCheck(2, "(no mob of the world's own there: those that had come, and the one put there to see that they go, gone)", player -> {
            List<net.minecraft.world.entity.Mob> strays = fdStrays(player);
            LOGGER.info("[OMORITEST] FSTRAYS;" + strays.size());
            strays.forEach(net.minecraft.world.entity.Entity::discard);
            return !strays.isEmpty() && fdStrays(player).isEmpty();
        });
        // What it is, feeling each of what these are done in: for the tables.
        for (String emotion : new String[]{"neutral", "manic", "furious", "miserable"}) {
            commands(1, "emotion @s " + emotion);
            serverCheck(3, "(its numbers, " + emotion.toUpperCase(java.util.Locale.ROOT) + ")", player -> {
                OmoriStats stats = OmoriStats.current(player);
                double knife = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                FD_COMES.put(EmotionUtil.get(player), new double[]{knife, stats.luck()});
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] FSTAT;%s;%d;%.4f;%.2f;%.1f;%.1f;%.4f;%.1f;%d;%d", emotion, OmoriExp.getLevel(player),
                        knife, stats.attack(), stats.luck(), stats.hit(), player.getAttributeValue(Attributes.ATTACK_SPEED),
                        player.getCurrentItemAttackStrengthDelay(), stats.heart(), stats.juice()));
                return EmotionUtil.get(player).id().equals(emotion);
            });
        }
        if (even) {
            // (Its SPEED as it comes: a basic hit is as much harder as it swings slower, and these rules are of one.)
            serverCheck(1, "(OMORI's tables made others; the husk one of the mod's own)", player -> {
                com.omori.omorimod.stats.AsItComes.ownForTests = entity -> entity instanceof Husk && entity.getTags().contains("fu");
                EvenTests.askew();
                fdEven = true;
                return true;
            });
            serverUntil(40, "(written)", player -> com.omori.omorimod.stats.OmoriStatsConfig.changed()
                    && player.getAttributeValue(Attributes.ATTACK_DAMAGE) < 0.6 * fdKnife(player));
        }
        // FINAL STRIKE against the other emotions' third follow-ups (the user's, with these tables before them: "Final strike
        // deberia llegar a almenos un 70 % del daño medio de otros follow up 3"): by the rules themselves, every cut timed
        // and every key hit, each at its emotion's strongest, with the SHINY KNIFE, at its first level, at this one's and at
        // its last. TERMINATE's wrath has no one number: taken at 1 (what it begins with) and at 3, as the tables have it.
        if (!even) serverCheck(1, "FINAL STRIKE with every cut timed is worth seven tenths at the least of the mean of the other emotions' third follow-ups (FRENZY, TERMINATE with"
                + " its wrath at 1 and at 3, MEMENTO MORI), at levels 1, 30 and 50", player -> {
            boolean enough = true;
            var shiny = com.omori.omorimod.item.KnifeKind.SHINY;
            for (int at : new int[]{1, 30, 50}) {
                OmoriStats plain = OmoriStats.of(at, shiny, null, Emotion.NEUTRAL, 0), manic = OmoriStats.of(at, shiny, null, Emotion.MANIC, 0),
                        furious = OmoriStats.of(at, shiny, null, Emotion.FURIOUS, 0);
                double knife = shiny.attack() + plain.attack() / 10, wrathful = knife * furious.attack() / plain.attack();
                double luck = Math.min(1, plain.luck() / 100), manicLuck = Math.min(1, manic.luck() / 100);
                double more = com.omori.omorimod.stats.OmoriCombat.CRIT_MULTIPLIER - 1, bonus = com.omori.omorimod.stats.OmoriCombat.CRIT_BONUS;
                int marks = com.omori.omorimod.followup.FrenzyChart.count() - 1;
                // (Each: what its rule asks, a critical's half more on LUCK in a hundred of it, and its 2 HEART on as many of its hits.)
                double strike = knife * 3 * com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_TIMES * (cuts.length + 2) / cuts.length
                        * com.omori.omorimod.followup.StrikeTiming.TIMED * (1 + more * luck) + cuts.length * luck * bonus;
                double frenzied = knife * (com.omori.omorimod.followup.HappyFollowUps.CUTS_WORTH + com.omori.omorimod.followup.HappyFollowUps.FINISH_WORTH) * (1 + more * manicLuck)
                        + (marks + 1) * manicLuck * bonus;
                double ended = wrathful * com.omori.omorimod.followup.AngryFollowUps.TERMINATE_HARD * (1 + more * luck) + 12 * luck * bonus;
                double endedHard = wrathful * com.omori.omorimod.followup.AngryFollowUps.TERMINATE_HARD * 3 * (1 + more * luck) + 12 * luck * bonus;
                double remembered = com.omori.omorimod.followup.MementoMori.HARD * (knife * com.omori.omorimod.stats.OmoriCombat.CRIT_MULTIPLIER + bonus);
                double others = (frenzied + ended + endedHard + remembered) / 4;
                LOGGER.info(String.format(java.util.Locale.ROOT, "[OMORITEST] FRULE;%d;%.4f;%.3f;%.3f;%.3f;%.3f;%.3f;%.3f;%.4f", at, knife, strike, frenzied, ended, endedHard,
                        remembered, others, strike / others));
                enough &= strike >= 0.7 * others;
            }
            return enough;
        });

        // ---------------------------------------------------------------- feeling nothing

        section(group + ".neutral");
        for (int use = 0; use < runs; use++) {
            int run = use;
            // ATTACK AGAIN: its knife hit, then two cuts, each (twice its knife hit and a tenth of its LUCK) less three tenths.
            fdBegin(mc, "attack_again", "neutral", run, 2.6);
            serverCheck(2, "(ATTACK AGAIN ready)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, attackAgain));
            fdStrike("ATTACK AGAIN", player -> com.omori.omorimod.followup.FollowUps.armed(player) == null);
            serverUntil(60, "(its two cuts)", player -> fdCount("skill") >= 2);
            step(20, () -> {
            });
            fdEnd("attack_again", "neutral", run, (player, hits) -> {
                double knife = fdKnife(player), each = (knife * 2 + fdLuck(player) / 10) * 0.7;
                List<Hit> skill = fdOf(hits, "skill");
                return skill.size() == 2 && fdNear(skill.get(0).said, each) && fdNear(skill.get(1).said, each) ? null : "two cuts of " + each + " each";
            });

            // TRIP: one that is within four blocks is run at and shoved: its knife hit and a tenth of its LUCK.
            fdBegin(mc, "trip", "neutral", run, 2.6);
            serverCheck(2, "(TRIP ready)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, trip));
            serverUntil(100, "(its shove)", player -> fdCount("skill") >= 1);
            step(30, () -> {
            });
            fdEnd("trip", "neutral", run, (player, hits) -> {
                double shove = fdKnife(player) + fdLuck(player) / 10;
                List<Hit> skill = fdOf(hits, "skill");
                return skill.size() == 1 && fdNear(skill.get(0).said, shove) ? null : "one shove of " + shove;
            });

            // FINAL STRIKE: its knife hit, then fourteen cuts of thrice its knife hit, as many times as hard as it has them
            // (FollowUps.FINAL_STRIKE_TIMES), the last one three cuts' worth; each timed (its player's click as its mark is in
            // the middle), a quarter more. Its last use: none of them timed (no click at all): a fifth each, but its first,
            // which is nobody's to time.
            boolean timed = run < runs - 1 || runs == 1;
            String strike = timed ? "final_strike" : "final_strike_mistimed";
            fdBegin(mc, strike, "neutral", run, 2.6);
            serverCheck(2, "(FINAL STRIKE ready)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, finalStrike));
            step(1, () -> {
                count[0] = 0;
                alongside = timed ? () -> strikeClicks("HHHHHHHHHHHHHH", count) : null;
            });
            fdStrike("FINAL STRIKE", player -> com.omori.omorimod.followup.FollowUps.armed(player) == null);
            serverUntil(220, "(its fourteen cuts)", player -> {
                int[] fell = com.omori.omorimod.followup.FollowUps.lastStrikeForTests(player);
                return fell != null && java.util.Arrays.stream(fell).allMatch(cut -> cut != 0);
            });
            step(40, () -> alongside = null);
            fdEnd(strike, "neutral", run, (player, hits) -> {
                double all = fdKnife(player) * 3 * com.omori.omorimod.followup.FollowUps.FINAL_STRIKE_TIMES;
                List<Hit> said = hits.stream().filter(hit -> hit.type.startsWith("skill")).toList();
                int[] fell = com.omori.omorimod.followup.FollowUps.lastStrikeForTests(player);
                if (said.size() != cuts.length || fell == null) {
                    return cuts.length + " cuts";
                }
                for (int i = 0; i < cuts.length; i++) {
                    boolean hit = i < com.omori.omorimod.followup.StrikeTiming.FREE || timed;
                    double cut = all / cuts.length * (i == cuts.length - 1 ? 3 : 1) * (hit ? 1.25 : 0.2);
                    if (!fdNear(said.get(i).said, cut) || fell[i] != (hit ? 1 : 2) || !said.get(i).type.equals(hit ? "skill_armor_applied" : "skill_mistimed")) {
                        return "cut " + i + " of " + cut + (hit ? ", timed" : ", mistimed");
                    }
                }
                return null;
            });
        }

        // ---------------------------------------------------------------- MANIC

        section(group + ".happy");
        for (int use = 0; use < runs; use++) {
            int run = use;
            // SPRINT: at its fastest a knife hit is a dash past its target, a cut of twice its knife hit; as often as its
            // knife is ready again, for its five seconds.
            fdBegin(mc, "sprint", "manic", run, 2.6);
            serverCheck(2, "(SPRINT begun)", player -> com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, sprint));
            serverUntil(160, "(its dashes: each as soon as its knife is ready, as if it ran at its fastest all the while; its five seconds)", player -> {
                if (com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) != sprint) {
                    return true;
                }
                net.minecraft.world.entity.LivingEntity whom = fdWhom(player);
                if (whom != null && player.getAttackStrengthScale(0) >= 1) {
                    com.omori.omorimod.followup.HappyFollowUps.chargeForTests(player, 1);
                    whom.invulnerableTime = 0;
                    player.attack(whom);
                }
                return false;
            });
            step(15, () -> {
            });
            fdEnd("sprint", "manic", run, (player, hits) -> {
                double dash = fdKnife(player) * 2;
                List<Hit> skill = fdOf(hits, "skill");
                return !skill.isEmpty() && skill.stream().allMatch(hit -> fdNear(hit.said, dash)) && hits.size() == skill.size() ? null : "dashes of " + dash + " each, nothing else";
            });

            // TRICKSHOT: its knife thrown (twice its knife hit), then its drop kick: two to six knife hits by how far it ran.
            // From fifty blocks off (as far as it goes): six; its last use: from ten, as near as it goes.
            boolean far = run < runs - 1 || runs == 1;
            String shot = far ? "trickshot" : "trickshot_near";
            fdBegin(mc, shot, "manic", run, far ? 49.5 : 10.2);
            happyTrickshot(mc, "the husk " + (far ? 50 : 10) + " blocks off");
            serverUntil(20, "(TRICKSHOT used on it)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == trickshot);
            serverUntil(400, "(its knife thrown, its run, its kick)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
            step(10, () -> {
            });
            fdEnd(shot, "manic", run, (player, hits) -> {
                double knife = fdKnife(player);
                List<Hit> certain = fdOf(hits, "skill_certain");
                if (certain.size() != 2 || !fdNear(certain.get(0).said, knife * 2)) {
                    return "its knife's " + knife * 2 + " and its kick";
                }
                double kick = certain.get(1).said / knife;
                fdNote = String.format(java.util.Locale.ROOT, "kick=%.3f", kick);
                return (far ? kick > 5.9 && kick <= 6.001 : kick >= 2 && kick < 2.6) ? null : "a kick of " + (far ? "six" : "a little over two") + " knife hits: " + kick;
            });

            // FRENZY: whom its knife hits in its run it drives on, cut after cut, every mark hit: seven knife hits' worth in
            // all, and a last cut of three. Half as many uses: each is twenty seconds.
            if (run < Math.max(1, runs / 2)) {
                fdBegin(mc, "frenzy", "manic", run, 22);
                serverCheck(2, "(FRENZY begun)", player -> com.omori.omorimod.followup.HappyFollowUps.beginForTests(player, frenzy));
                until(100, "(its run; clicked for as its knife reaches the husk)", () -> {
                    var there = huskAhead(mc);
                    if (there == null || com.omori.omorimod.client.HappyClient.actForTests(mc.player) != com.omori.omorimod.network.HappyActPayload.RUN) {
                        return false;
                    }
                    double off = there.position().subtract(mc.player.position()).horizontalDistance();
                    if (off > 8.3 || !(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult at && at.getEntity() == there)) {
                        return false;
                    }
                    KeyMapping.click(mc.options.keyAttack.getKey());
                    return true;
                });
                serverUntil(20, "(its knife hit lands: it drives it on)", player -> com.omori.omorimod.followup.HappyFollowUps.phaseForTests(player) == 13);
                step(1, () -> {
                    count[0] = 0;
                    alongside = () -> {
                        happyPlay(count, index -> false, 4);
                        float t = com.omori.omorimod.client.FrenzyBar.timeForTests();
                        // (Turned all the while, round and round: fifteen seconds straight on would take it a hundred and fifty blocks off.)
                        if (t >= 8 && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.PUSH) {
                            mc.player.setYRot(mc.player.getYRot() - 3);
                        }
                    };
                });
                serverUntil(520, "(its fifteen seconds of cuts, every mark hit, and its last cut)", player -> com.omori.omorimod.followup.HappyFollowUps.goingForTests(player) == null);
                step(10, () -> alongside = null);
                fdEnd("frenzy", "manic", run, (player, hits) -> {
                    double knife = fdKnife(player);
                    int marks = com.omori.omorimod.followup.FrenzyChart.count() - 1;
                    List<Hit> said = fdOf(hits, "skill_frenzy");
                    int[] ended = com.omori.omorimod.followup.HappyFollowUps.lastFrenzyForTests(player);
                    fdNote = "marks=" + marks + ",cuts=" + (said.size() - 1) + ",ended=" + (ended == null ? "?" : ended[0] + "/" + ended[1]);
                    if (said.size() != marks + 1) {
                        return marks + " cuts and its last";
                    }
                    for (int i = 0; i < marks; i++) {
                        if (!fdNear(said.get(i).said, knife * 7 / marks)) {
                            return "cut " + i + " of " + knife * 7 / marks;
                        }
                    }
                    return fdNear(said.get(marks).said, knife * 3) ? null : "a last cut of " + knife * 3;
                });
            }
        }

        // ---------------------------------------------------------------- FURIOUS

        section(group + ".angry");
        for (int use = 0; use < runs; use++) {
            int run = use;
            // CRIPPLING STAB: its knife hit, then a stab of three.
            fdBegin(mc, "crippling_stab", "furious", run, 2.6);
            serverCheck(2, "(CRIPPLING STAB ready)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, cripplingStab));
            fdStrike("CRIPPLING STAB", player -> com.omori.omorimod.followup.FollowUps.armed(player) == null);
            serverUntil(40, "(its stab)", player -> fdCount("skill") >= 1);
            step(15, () -> {
            });
            fdEnd("crippling_stab", "furious", run, (player, hits) -> {
                double stab = fdKnife(player) * 3;
                List<Hit> skill = fdOf(hits, "skill");
                net.minecraft.world.entity.LivingEntity whom = fdWhom(player);
                fdNote = "vulnerable=" + (whom != null && whom.hasEffect(com.omori.omorimod.effect.ModEffects.VULNERABLE));
                return skill.size() == 1 && fdNear(skill.get(0).said, stab) ? null : "a stab of " + stab;
            });

            // LACERATION: one cut of four knife hits through all that is before it. Its first use: how much HEART its BLEEDING
            // then takes of that husk in its thirty seconds, nothing else done to it.
            fdBegin(mc, "laceration", "furious", run, 2.6);
            serverCheck(2, "(LACERATION begun)", player -> com.omori.omorimod.followup.FollowUps.armForTests(player, laceration));
            serverUntil(60, "(its cut)", player -> fdCount("skill") >= 1);
            if (run == 0) {
                serverCheck(3, "(its cut landed: BLEEDING; left to it for thirty seconds)", player -> {
                    net.minecraft.world.entity.LivingEntity whom = fdWhom(player);
                    fdHealing = false;
                    if (whom == null) {
                        return false;
                    }
                    whom.setHealth(whom.getMaxHealth());
                    heart[0] = whom.getHealth();
                    return true;
                });
                serverUntil(700, "(its thirty seconds of BLEEDING)", player -> {
                    net.minecraft.world.entity.LivingEntity whom = fdWhom(player);
                    return whom == null || !whom.hasEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
                });
                serverCheck(2, "(...over)", player -> {
                    net.minecraft.world.entity.LivingEntity whom = fdWhom(player);
                    heart[1] = whom == null ? 0 : whom.getHealth();
                    fdNote = String.format(java.util.Locale.ROOT, "bled=%.2f,of=%.2f", heart[0] - heart[1], heart[0]);
                    return whom != null;
                });
            } else {
                step(25, () -> {
                });
            }
            fdEnd("laceration", "furious", run, (player, hits) -> {
                double cut = fdKnife(player) * 4;
                List<Hit> skill = fdOf(hits, "skill");
                return skill.size() == 1 && fdNear(skill.get(0).said, cut) ? null : "a cut of " + cut;
            });

            // TERMINATE: five knife hits' worth times its wrath: a fifth of it its stab, a hundredth each of ten turns of its
            // knife, the rest its last cut. With no wrath but what it begins with (1), and with three times that.
            for (float wrath : new float[]{1, 3}) {
                String name = wrath == 1 ? "terminate_x1" : "terminate_x3";
                fdBegin(mc, name, "furious", run, 2.6);
                serverCheck(2, "(TERMINATE begun: behind its arms; its wrath " + wrath + "; its charge over)", player -> {
                    boolean begun = com.omori.omorimod.followup.FollowUps.armForTests(player, terminate)
                            && com.omori.omorimod.followup.AngryFollowUps.wrathForTests(player, wrath);
                    com.omori.omorimod.followup.AngryFollowUps.releaseForTests(player);
                    return begun;
                });
                serverUntil(40, "(its wrath kept)", player -> com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 3);
                fdStrike("TERMINATE", player -> com.omori.omorimod.followup.AngryFollowUps.phaseForTests(player) == 4);
                serverUntil(140, "(its stab, its knife turned, its last cut)", player -> com.omori.omorimod.followup.AngryFollowUps.goingForTests(player) == null);
                step(10, () -> {
                });
                fdEnd(name, "furious", run, (player, hits) -> {
                    double all = fdKnife(player) * 5 * wrath;
                    List<Hit> said = fdOf(hits, "skill_frenzy");
                    double sum = said.stream().mapToDouble(hit -> hit.said).sum();
                    float[] last = com.omori.omorimod.followup.AngryFollowUps.lastEndForTests(player);
                    fdNote = String.format(java.util.Locale.ROOT, "wrath=%.2f,blows=%d", last == null ? -1 : last[0], said.size());
                    return said.size() == 12 && fdNear(said.get(0).said, all * 0.2) && Math.abs(sum - all) < 0.05 + all * 0.002 ? null : "twelve blows of " + all + " in all: " + sum;
                });
            }
        }

        // ---------------------------------------------------------------- MISERABLE

        section(group + ".sad");
        for (int use = 0; use < runs; use++) {
            int run = use;
            // DEFENSIVE RECOVERY: a blow from before it turned aside and answered: a knife hit and a half. Three of them.
            fdBegin(mc, "defensive_recovery", "miserable", run, 2.6);
            serverCheck(2, "(DEFENSIVE RECOVERY begun: its knife arm up before its neck)", player -> {
                boolean begun = com.omori.omorimod.followup.SadFollowUps.beginForTests(player, defensiveRecovery);
                com.omori.omorimod.followup.SadFollowUps.wantForTests(player, com.omori.omorimod.followup.SadFollowUps.PARRIES);
                return begun;
            });
            step(1, () -> com.omori.omorimod.client.SadClient.wantForTests(com.omori.omorimod.followup.SadFollowUps.PARRIES));
            serverUntil(30, "(ready to turn a blow aside)", player -> {
                int[] mode = com.omori.omorimod.followup.SadFollowUps.modeForTests(player);
                return mode != null && mode[0] == com.omori.omorimod.followup.SadFollowUps.PARRIES && mode[1] == 1;
            });
            for (int blow = 0; blow < 3; blow++) {
                serverCheck(14, "(the husk's blow, from before it)", player -> {
                    if (!(fdWhom(player) instanceof Husk husk)) {
                        return false;
                    }
                    // (Back where it was first: its knife's answer to the blow before knocked it away.)
                    husk.teleportTo(player.getX(), player.getY(), player.getZ() + 1.8);
                    husk.setDeltaMovement(Vec3.ZERO);
                    player.invulnerableTime = 0;
                    husk.doHurtTarget(player);
                    return true;
                });
            }
            serverCheck(10, "(its time up)", player -> {
                com.omori.omorimod.followup.SadFollowUps.expireForTests(player);
                return true;
            });
            step(10, () -> com.omori.omorimod.client.SadClient.wantForTests(-1));
            fdEnd("defensive_recovery", "miserable", run, (player, hits) -> {
                double answer = fdKnife(player) * 1.5;
                List<Hit> certain = fdOf(hits, "skill_certain");
                return certain.size() == 3 && certain.stream().allMatch(hit -> fdNear(hit.said, answer)) ? null : "three answers of " + answer + " each";
            });

            // STABBING STANCE: each stab its knife hit half as hard again, always critical; as often as it is charged, which
            // takes twice as long. Its first use: all its twenty seconds; then: six stabs of it.
            fdBegin(mc, "stabbing_stance", "miserable", run, 2.6);
            serverCheck(2, "(STABBING STANCE begun)", player -> {
                count[1] = player.server.getTickCount();
                return com.omori.omorimod.followup.SadFollowUps.beginForTests(player, stabbingStance);
            });
            serverUntil(460, "(its stabs, each as soon as it is charged all the way)", player -> {
                if (com.omori.omorimod.followup.SadFollowUps.goingForTests(player) != stabbingStance) {
                    return true;
                }
                if (run > 0 && FD_HITS.size() >= 6) {
                    com.omori.omorimod.followup.SadFollowUps.expireForTests(player);
                    return true;
                }
                net.minecraft.world.entity.LivingEntity whom = fdWhom(player);
                if (whom != null && player.getAttackStrengthScale(0) >= 1) {
                    whom.invulnerableTime = 0;
                    player.attack(whom);
                }
                return false;
            });
            step(10, () -> {
            });
            fdEnd("stabbing_stance", "miserable", run, (player, hits) -> {
                double knife = fdKnife(player);
                fdNote = "ticks=" + (player.server.getTickCount() - count[1]) + ",whole=" + (run == 0);
                for (Hit hit : hits) {
                    // (As hard again on one with no JUICE left: the husk leaks it all in its twenty seconds.)
                    boolean dry = fdNear(hit.before, hit.said * 2);
                    if (!hit.type.equals("player_attack") || !fdNear(hit.said, knife) || !dry && !fdNear(hit.before, hit.said * 1.5) || !hit.missed && !hit.critical()) {
                        return "stabs of its knife hit, half as hard again, each critical";
                    }
                }
                return hits.isEmpty() ? "stabs" : null;
            });

            // MEMENTO MORI: its three words typed; its knife hit; then ten critical knife hits' worth: eight hundredths its
            // cut, eight hundredths each of five quick stabs, the rest its last.
            fdBegin(mc, "memento_mori", "miserable", run, 2.6);
            serverCheck(2, "(MEMENTO MORI begun: sat down)", com.omori.omorimod.followup.MementoMori::beginForTests);
            for (int word = 0; word < com.omori.omorimod.followup.MementoMori.PHRASES_EACH; word++) {
                serverCheck(4, "(a word typed)", com.omori.omorimod.followup.MementoMori::typeForTests);
            }
            serverUntil(80, "(up, its hit ahead of it)", player -> com.omori.omorimod.followup.MementoMori.phaseForTests(player) == 1);
            step(30, () -> {
            });
            fdStrike("MEMENTO MORI", player -> com.omori.omorimod.followup.MementoMori.phaseForTests(player) == 2);
            serverUntil(160, "(its cut, its five quick stabs, its last)", player -> com.omori.omorimod.followup.MementoMori.phaseForTests(player) == -1);
            step(10, () -> {
            });
            fdEnd("memento_mori", "miserable", run, (player, hits) -> {
                double all = 10 * (fdKnife(player) * 1.5 + 2);
                List<Hit> said = fdOf(hits, "skill_memento");
                double sum = said.stream().mapToDouble(hit -> hit.said).sum();
                return said.size() == 7 && fdNear(said.get(0).said, all * 0.08) && fdNear(said.get(1).said, all * 0.08) && Math.abs(sum - all) < 0.05 + all * 0.002
                        && said.stream().noneMatch(hit -> hit.missed) ? null : "seven blows of " + all + " in all: " + sum;
            });

            // DEFENSIVE RECOVERY's other way, once: its hand on its chest for five seconds, from a tenth of its HEART.
            if (run == 0) {
                fdBegin(mc, "defensive_recovery_heal", "miserable", run, 6);
                serverCheck(2, "(DEFENSIVE RECOVERY begun, with a tenth of its HEART: its hand on its chest)", player -> {
                    boolean begun = com.omori.omorimod.followup.SadFollowUps.beginForTests(player, defensiveRecovery);
                    player.setHealth(player.getMaxHealth() * 0.1F);
                    heart[2] = player.getHealth();
                    heart[3] = JuiceUtil.get(player).current();
                    com.omori.omorimod.followup.SadFollowUps.wantForTests(player, com.omori.omorimod.followup.SadFollowUps.HEALS);
                    return begun;
                });
                step(1, () -> com.omori.omorimod.client.SadClient.wantForTests(com.omori.omorimod.followup.SadFollowUps.HEALS));
                serverCheck(108, "(five seconds of it)", player -> {
                    fdNote = String.format(java.util.Locale.ROOT, "healed=%.2f,of=%.2f,juice=%d,ofjuice=%d", player.getHealth() - heart[2], player.getMaxHealth(),
                            (int) heart[3] - JuiceUtil.get(player).current(), JuiceUtil.get(player).max());
                    com.omori.omorimod.followup.SadFollowUps.expireForTests(player);
                    return player.getHealth() > heart[2];
                });
                step(10, () -> com.omori.omorimod.client.SadClient.wantForTests(-1));
                fdEnd("defensive_recovery_heal", "miserable", run, (player, hits) -> hits.isEmpty() ? null : "no hit of its own");
            }
        }

        section(group + ".end");
        step(1, () -> {
            alongside = null;
            fdCounting = false;
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            com.omori.omorimod.client.SadClient.wantForTests(-1);
        });
        serverCheck(1, "(OMORI's tables as they come)", player -> {
            fdEven = false;
            com.omori.omorimod.stats.AsItComes.ownForTests = null;
            if (even) {
                com.omori.omorimod.stats.OmoriStatsConfig.writeAsItComes();
            }
            return true;
        });
        commands(1, "testplayer remove", FD_CLEAR, "kill @e[type=omori:juice_drop]", "effect clear @s", "emotion @s neutral", "charm @s equip none",
                "gamerule naturalRegeneration true", "gamemode creative", FD_ARENA);
        step(5, () -> noChat = false);
    }
}
