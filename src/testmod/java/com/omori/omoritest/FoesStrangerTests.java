package com.omori.omoritest;

import com.omori.omorimod.balance.FoeDuel;
import com.omori.omorimod.battle.PlotArmor;
import com.omori.omorimod.client.StrangerDuelClient;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.LooseStranger;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.stats.EmotionEffects;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.stranger.StrangerCocoon;
import com.omori.omorimod.stranger.StrangerDuel;
import com.omori.omorimod.stranger.StrangerFight;
import com.omori.omorimod.stranger.StrangerKind;
import com.omori.omorimod.stranger.StrangerLastStand;
import com.omori.omorimod.twoside.LooseMirrors;
import com.omori.omorimod.twoside.MirrorOmori;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The settings of OMORI's enemies (foe/book/) in the two that are players to the game: STRANGER (stranger/) and OMORI? of the
 * mirrors (twoside/). As they come, what their sheets say of them is what they do; with something set, that and nothing else;
 * and STRANGER's fight, scripted from end to end, goes through each of its parts once whatever is set.
 */
final class FoesStrangerTests {

    private FoesStrangerTests() {
    }

    // ---------------------------------------------------------------- watching

    /** A blow of theirs: by what kind of damage, when (ticks), what part of the HEART of whoever it was on it took. */
    private record Hit(String by, int tick, double took) {
    }

    private static final List<Hit> HITS = new ArrayList<>();
    /** Whoever they are on: whole again each tick. */
    private static final Set<LivingEntity> ON = new HashSet<>();
    /** When STRANGER called each of its skills up (vines, cacti, gladioli, roses, tulips, sunflowers). */
    private static final List<List<Integer>> CALLS = new ArrayList<>();
    private static final FoeSkill[] CALLED = {StrangerSheets.VINES, StrangerSheets.CACTI, StrangerSheets.GLADIUS, StrangerSheets.ROSES, StrangerSheets.TULIPS, StrangerSheets.SUNFLOWERS};
    private static int[] calls = new int[6];
    /** What STRANGER's fight has gone through, in order: its duel's acts, its second phase, its last stand's stages. */
    private static final List<String> WENT = new ArrayList<>();
    /** ...when it came to each, and how many skills it had called up by then. */
    private static final List<int[]> WHEN = new ArrayList<>();
    /** The least part of its HEART it has had in its first phase, in its second. */
    private static float least, leastDry;
    private static int ticks;
    private static boolean listening;
    /** Whether whoever each OMORI? is on strikes back at it (its ENERGY, its toys and its snacks come of that); what part of its HEART each thing it ate gave it. */
    private static boolean strikeBack;
    private static final List<Double> ATE = new ArrayList<>();
    /** What part of its HEART each of their basic hits took of it. */
    private static final List<Double> STRUCK = new ArrayList<>();

    private static void listen() {
        if (listening) {
            return;
        }
        listening = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.Post.class, event -> {
            if (ON.contains(event.getEntity()) && event.getSource().getEntity() != null && event.getSource().getEntity() != event.getEntity()) {
                String by = event.getSource().getEntity() instanceof MirrorOmori mirror ? mirror.brain().blow(event.getSource()).toString()
                        : event.getSource().typeHolder().unwrapKey().map(key -> key.location().getPath()).orElse("?");
                HITS.add(new Hit(by, ticks, event.getNewDamage() / event.getEntity().getMaxHealth()));
            }
            if (event.getEntity() instanceof MirrorOmori its && MIRRORS.contains(its) && event.getSource().getEntity() instanceof Fighter) {
                STRUCK.add(event.getNewDamage() * its.heartScale() / (double) (its.getMaxHealth() * its.heartScale()));
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingHealEvent.class, event -> {
            if (event.getEntity() instanceof MirrorOmori its && MIRRORS.contains(its) && event.getAmount() > its.getMaxHealth() * 0.05F) {
                ATE.add(event.getAmount() / (double) its.getMaxHealth());
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ServerTickEvent.Post.class, event -> {
            ticks++;
            for (LivingEntity one : ON) {
                one.setHealth(one.getMaxHealth());
                if (one instanceof ServerPlayer player) PlotArmor.restore(player);
            }
            for (int i = 0; strikeBack && i < MIRRORS.size(); i++) {
                MirrorOmori its = MIRRORS.get(i);
                if (WITH.get(i).getAttackStrengthScale(0.5F) >= 1 && WITH.get(i).distanceToSqr(its) < 12) {
                    WITH.get(i).attack(its);
                }
                if (its.getHealth() < its.getMaxHealth() * 0.1F) {
                    its.setHealth(its.getMaxHealth());
                    PlotArmor.restore(its);
                }
            }
            int[] now = StrangerFight.callsForTests();
            for (int i = 0; i < calls.length && i < CALLS.size(); i++) {
                if (now[i] > calls[i]) CALLS.get(i).add(ticks);
            }
            calls = now;
            StrangerPlayer it = StrangerFight.one();
            if (it != null && it.fights()) {
                var duel = StrangerFight.duel();
                var last = StrangerFight.last();
                float heart = it.getHealth() / it.getMaxHealth();
                if (!duel.broken()) least = Math.min(least, heart);
                else if (duel.wrapped() && !last.on()) leastDry = Math.min(leastDry, heart);
                String at = last.on() ? "LAST_" + last.stage() : switch (duel.act()) {
                    case NONE, STRIKE, REEL, BRACE -> duel.wrapped() ? "dry" : "whole";
                    case CLASH -> "CLASH" + duel.round();
                    default -> (duel.wrapped() ? "dry " : "") + duel.act();
                };
                if (WENT.isEmpty() || !WENT.getLast().equals(at)) {
                    WENT.add(at);
                    WHEN.add(new int[]{ticks, CALLS.stream().mapToInt(List::size).sum()});
                }
            }
        });
    }

    private static void watches(LivingEntity... on) {
        listen();
        HITS.clear();
        ON.clear();
        ON.addAll(List.of(on));
        CALLS.clear();
        for (int i = 0; i < CALLED.length; i++) CALLS.add(new ArrayList<>());
        calls = StrangerFight.callsForTests();
        WENT.clear();
        WHEN.clear();
        ATE.clear();
        STRUCK.clear();
        least = leastDry = 1;
        ticks = 0;
    }

    /** What part of the HEART of one who stands there they took a second, all of it told (but BLEEDING). */
    private static double took(String how, int of) {
        Map<String, double[]> by = new TreeMap<>();
        for (Hit hit : HITS) {
            double[] its = by.computeIfAbsent(hit.by, k -> new double[2]);
            its[0]++;
            its[1] += hit.took;
        }
        by.forEach((kind, its) -> LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] BLOWS;%s;%s;%.0f in %d ticks;%.4f each;%.5f a second", how, kind, its[0], ticks, its[1] / its[0],
                its[1] * 20 / ticks / of)));
        double all = HITS.stream().filter(hit -> !hit.by.contains("bleed")).mapToDouble(Hit::took).sum() * 20 / ticks / of;
        LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] BLOWS;%s;all;%.5f a second", how, all));
        return all;
    }

    /** ...by blows of that kind alone. */
    private static double tookBy(String by) {
        return HITS.stream().filter(hit -> hit.by.equals(by)).mapToDouble(Hit::took).sum() * 20 / ticks;
    }

    /** What each of its blows of that kind takes (NaN: none came). */
    private static double each(String by) {
        return HITS.stream().filter(hit -> hit.by.equals(by)).mapToDouble(Hit::took).average().orElse(Double.NaN);
    }

    /** The most one of them took (one that came as another's was still felt takes what it is harder: Minecraft's). */
    private static double most(String by) {
        return HITS.stream().filter(hit -> hit.by.equals(by)).mapToDouble(Hit::took).max().orElse(Double.NaN);
    }

    /** Ticks from one of its calls of that skill to the next, as a whole (NaN: not two of them). */
    private static double apart(int skill) {
        List<Integer> at = CALLS.get(skill);
        return at.size() < 2 ? Double.NaN : (at.getLast() - at.getFirst()) / (double) (at.size() - 1);
    }

    private static boolean near(double a, double b, double off) {
        return Math.abs(a - b) <= off * Math.abs(b) + 1e-6;
    }

    // ---------------------------------------------------------------- STRANGER on its stage

    private static final String CHURCH = FoeSettings.of(StrangerSheets.STRANGER);

    private static FoeSettings all(FoeSettings of, FoeStat stat, double value) {
        return of.with(CHURCH, stat, value);
    }

    private static FoeSettings off(FoeSettings of, FoeSkill... skills) {
        for (FoeSkill skill : skills) {
            of = of.with(FoeSettings.does(StrangerSheets.STRANGER, skill), false);
        }
        return of;
    }

    private static FoeSkill[] canBeOff() {
        return StrangerSheets.STRANGER.skills().stream().filter(skill -> !skill.always()).toArray(FoeSkill[]::new);
    }

    /** OMORI (level 45, whole, nothing on it) on the church's stage with STRANGER, which has not begun to fight. */
    private static void onStage() {
        step(1, () -> {
            FoesTests.asTheyCome();
            StrangerFight.holdForTests = true;
            StrangerFight.stillForTests = false;
            StrangerDuel.chanceForTests = -1;
            StrangerDuel.lashForTests = -1;
            StrangerCocoon.offForTests = false;
        });
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "tick rate 20", "omoriexp @s level 45", "omoriknife set shiny_knife", "charm @s equip none", "emotion @s neutral",
                "effect clear @s", "vastforest church reset");
        commands(1, "blackspace @s stranger");
        serverUntil(160, "(on the stage with STRANGER)", player -> ChurchStranger.standing() != null && !ChurchStranger.standing().fights()
                && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == com.omori.omorimod.headspace.Headspace.RECITAL_STAGE);
    }

    /** Its fight from nothing, with those settings; OMORI some blocks from it. */
    private static void begins(String how, UnaryOperator<FoeSettings> as) {
        serverCheck(1, "(" + how + ": from nothing)", player -> {
            FoesTests.set(as);
            StrangerFight.restart();
            StrangerPlayer it = ChurchStranger.standing();
            player.removeAllEffects();
            player.setHealth(player.getMaxHealth());
            player.connection.teleport(it.getX() - 4, it.getY(), it.getZ(), -90, 5);
            StrangerFight.stillForTests = false;
            StrangerFight.holdForTests = false;
            watches(player);
            return !it.fights();
        });
        serverUntil(160, "(...it fights)", player -> ChurchStranger.standing().fights());
    }

    /** Left at it for so long, as fast as it goes. */
    private static void left(int howLong) {
        step(1, () -> command("tick rate 300"));
        serverUntil(20 * howLong, "(...left for " + howLong + " ticks)", player -> ticks >= howLong);
        step(1, () -> command("tick rate 20"));
    }

    private static void offStage() {
        serverCheck(1, "(nothing set, none of the tests' own)", player -> {
            ON.clear();
            FoesTests.asTheyCome();
            StrangerFight.stillForTests = StrangerFight.holdForTests = false;
            StrangerDuel.chanceForTests = StrangerDuel.lashForTests = -1;
            StrangerCocoon.offForTests = false;
            return true;
        });
        commands(1, "tick rate 20", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "vastforest church reset", "blackspace @s reset", "effect clear @s", "emotion @s neutral");
    }

    /** One blow of OMORI's on it, of so much (its DEFENSE and its own part of a basic hit still to come off). */
    private static void strikes(ServerPlayer player, float much) {
        StrangerPlayer it = StrangerFight.one();
        it.invulnerableTime = 0;
        it.hurt(player.damageSources().playerAttack(player), much);
    }

    /** What gets to it of each of so many of OMORI's blows of so much (of its Minecraft health, whole again after each). */
    private static double gets(ServerPlayer player, int many, float much) {
        StrangerPlayer it = StrangerFight.one();
        float was = it.getHealth();
        double took = 0;
        for (int i = 0; i < many; i++) {
            it.setHealth(it.getMaxHealth());
            strikes(player, much);
            took += it.getMaxHealth() - it.getHealth();
        }
        it.setHealth(was);
        return took / many;
    }

    /** OMORI right before it, looking at it. */
    private static void before(ServerPlayer player, double far) {
        StrangerPlayer it = StrangerFight.one();
        var stage = StrangerFight.stage();
        Vec3 middle = new Vec3((stage.minX + stage.maxX) / 2, it.getY(), (stage.minZ + stage.maxZ) / 2), way = middle.subtract(it.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 1 ? new Vec3(1, 0, 0) : way.normalize();
        Vec3 at = it.position().add(way.scale(far));
        player.connection.teleport(at.x, it.getY(), at.z, (float) Math.toDegrees(Math.atan2(way.x, -way.z)), 10);
        player.setPos(at.x, it.getY(), at.z);
    }

    static void sections(Minecraft mc) {
        told();
        set(mc);
        least();
        off();
        through();
        others();
        mirrorTold();
        mirrorSet();
        mirrorFight(mc);
    }

    // ---------------------------------------------------------------- as it comes

    private static void told() {
        section("foes.stranger_told");
        onStage();
        serverCheck(1, "its sheet's blows: what each of them takes of a level 45 OMORI", player -> {
            FoesTests.asTheyCome();
            double heart = OmoriStats.defaultsForLevel(45).heart();
            List<String> wrong = new ArrayList<>();
            Map<FoeSkill, Float> comes = Map.of(StrangerSheets.SHEARS, StrangerFight.SHEARS, StrangerSheets.TENDRIL, StrangerFight.LASH, StrangerSheets.VINES, StrangerFight.VINE,
                    StrangerSheets.GLADIUS, StrangerFight.GLADIUS, StrangerSheets.ROSES, StrangerFight.ROSE, StrangerSheets.TULIPS, StrangerFight.TULIPS, StrangerSheets.SUNFLOWERS, StrangerFight.PETAL,
                    StrangerSheets.CACTI, StrangerFight.CACTUS, StrangerSheets.COCOON, StrangerFight.CACTUS, StrangerSheets.LAST_STAND, StrangerLastStand.SHARE_ONE);
            comes.forEach((skill, share) -> {
                double takes = (skill == StrangerSheets.GLADIUS ? StrangerFight.hitThrough(player, share) : StrangerFight.hitOn(player, share)) / heart;
                LOGGER.info("[OMORITEST] {}: {} of its HEART, {} in its sheet", skill, takes, skill.share());
                if (!near(takes, skill.share(), 1e-3)) wrong.add(skill + ": " + takes);
            });
            return wrong.isEmpty() && StrangerKind.ATTACK == (float) EmotionEffects.of(Emotion.STRESSED_OUT).attack() && player.getMaxHealth() == heart;
        });
        double[] in = new double[2];
        begins("as it comes", all -> all);
        left(6000);
        serverCheck(1, "its first phase, before an OMORI who stands there: each of its skills called, its knees given way and up again", player -> {
            in[0] = took("first phase", 1);
            return calledAll() && WENT.contains("TIRED") && WENT.contains("HERBAL") && WENT.contains("RISE");
        });
        serverCheck(1, "(its second)", player -> {
            StrangerFight.dryForTests();
            watches(player);
            return StrangerFight.dry();
        });
        left(6000);
        serverCheck(1, "its second phase: each of them too, down on its hands and knees and up again", player -> {
            // (But what the common SOMETHINGS it calls do: theirs, by their own settings. And up again with its remedy or without, as
            // its LITTLE ONES gave it its JUICE back or not.)
            in[1] = took("second phase", 1) - tookBy("mob_attack");
            return calledAll() && WENT.contains("dry DRAINED") && WENT.contains("dry RISE");
        });
        serverCheck(1, "what one told of its fight takes standing there, a second, beside what it took in the game", player -> {
            double told = FoeDuel.takes(FoeSettings.AS_IT_COMES, StrangerSheets.STRANGER, FoePlace.CHURCH, 45, 1, new FoeDuel.Rival(45, null, 0), 120), was = (in[0] + in[1]) / 2;
            LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TOLD;stranger;45;%.5f of the HEART a second;%.5f in the game (%.5f, %.5f);x%.2f", told, was, in[0], in[1], told / was));
            return told / was > 0.6 && told / was < 1.7;
        });
        offStage();
    }

    /** Whether it has called each of its skills up; told how far apart. */
    private static boolean calledAll() {
        boolean all = true;
        for (int i = 0; i < CALLED.length; i++) {
            LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] CALLS;%s;%d;%.1f ticks apart", CALLED[i], CALLS.get(i).size(), apart(i)));
            all &= !CALLS.get(i).isEmpty();
        }
        LOGGER.info("[OMORITEST] it went through {}", WENT);
        return all;
    }

    // ---------------------------------------------------------------- as it is set

    /** Ticks from a call of its to the first blow of that kind. */
    private static int first(String by) {
        return HITS.stream().filter(hit -> hit.by.equals(by)).mapToInt(Hit::tick).findFirst().orElse(-1);
    }

    private static void set(Minecraft mc) {
        section("foes.stranger_set");
        onStage();
        begins("as it comes", all -> all);
        step(1, () -> {
            StrangerFight.stillForTests = true;
            StrangerDuel.chanceForTests = 0;
            StrangerCocoon.offForTests = true;
        });
        // Its shears: how long they are seen coming, what they take (a dozen of them: no two take the same), and the picture of it.
        String[] how = {"as it comes", "warned of for twice as long, half as hard", "...for half as long, twice as hard"};
        double[] warnings = {1, 2, 0.5}, powers = {1, 0.5, 2};
        int[][] at = new int[3][2];
        double[][] took = new double[3][2];
        for (int i = 0; i < 3; i++) {
            int n = i;
            serverCheck(20, "(its shears, " + how[i] + ")", player -> {
                FoesTests.set(all -> all.with(StrangerSheets.STRANGER, StrangerSheets.SHEARS, FoeSkill.Knob.WARNING, warnings[n]).with(StrangerSheets.STRANGER, StrangerSheets.SHEARS, FoeSkill.Knob.POWER, powers[n]));
                StrangerFight.duel().parriedForTests(0);
                before(player, 2);
                watches(player);
                return StrangerFight.strikeForTests(player);
            });
            step((int) Math.round(6 * warnings[n]), () -> screenshot("omoritest_foes_shears" + n + ".png"));
            serverUntil(80, "(...it cuts)", player -> first("player_attack") >= 0);
            step(1, () -> {
                at[n][0] = first("player_attack");
                command("tick rate 200");
            });
            serverUntil(6000, "(...a dozen of them)", player -> {
                boolean dozen = HITS.stream().filter(hit -> hit.by.equals("player_attack")).count() >= 12, still = StrangerFight.duel().act() == StrangerDuel.Act.NONE;
                if (!dozen && still) {
                    before(player, 2);
                    StrangerFight.strikeForTests(player);
                }
                // (The last of them over too, before what is set changes.)
                return dozen && still;
            });
            step(1, () -> {
                took[n][0] = each("player_attack");
                command("tick rate 20");
            });
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] its shears land {} ticks after it begins; take {}", Arrays.toString(new int[]{at[0][0], at[1][0], at[2][0]}), Arrays.toString(new double[]{took[0][0], took[1][0], took[2][0]}));
            int comes = at[0][0], strike = StrangerDuel.STRIKE;
            check("its shears' warning as long as set (and the blow when it is over)", Math.abs(at[1][0] - comes - strike) <= 1 && Math.abs(comes - at[2][0] - strike / 2) <= 1);
            check("...and its power as set", near(took[1][0], took[0][0] / 2, 0.2) && near(took[2][0], took[0][0] * 2, 0.2));
        });
        // Its skills' warnings, how many, how long they last: of each call.
        int[][] cacti = new int[3][3], roses = new int[3][2], tulips = new int[3][2], gladii = new int[3][2], vines = new int[3][3];
        double[] many = {1, 2, 0.5};
        for (int i = 0; i < 3; i++) {
            int n = i;
            serverCheck(2, "(all its warnings x" + warnings[i] + ", as many x" + many[i] + ", lasting x" + many[i] + ": its cacti)", player -> {
                FoesTests.set(all -> {
                    all = all(all, FoeStat.WARNINGS, warnings[n]);
                    for (FoeSkill skill : new FoeSkill[]{StrangerSheets.CACTI, StrangerSheets.ROSES, StrangerSheets.VINES}) all = all.with(StrangerSheets.STRANGER, skill, FoeSkill.Knob.MANY, many[n]);
                    for (FoeSkill skill : new FoeSkill[]{StrangerSheets.CACTI, StrangerSheets.ROSES, StrangerSheets.VINES, StrangerSheets.GLADIUS}) all = all.with(StrangerSheets.STRANGER, skill, FoeSkill.Knob.LASTS, many[n]);
                    return all;
                });
                StrangerFight.cacti().clear();
                cleared(player);
                before(player, 5);
                StrangerFight.cactiForTests();
                StrangerFight.stillForTests = false;
                return true;
            });
            serverUntil(100, "(...they come)", player -> StrangerFight.cacti().any());
            serverCheck(1, "(...told)", player -> {
                StrangerFight.stillForTests = true;
                var all = StrangerFight.cacti().cacti();
                cacti[n][0] = all.size();
                cacti[n][1] = all.stream().mapToInt(com.omori.omorimod.stranger.StrangerCactus::marked).min().orElse(0);
                cacti[n][2] = (int) all.stream().mapToInt(c -> c.sinksAt() - c.marked()).average().orElse(0);
                StrangerFight.cacti().clear();
                StrangerPlayer it = StrangerFight.one();
                var arena = StrangerFight.arena();
                // (Its roses, tulips and gladioli, as it aims them: twenty of each.)
                for (int k = 0; k < 20; k++) {
                    var bushes = com.omori.omorimod.stranger.Roses.aim(it.position(), player.position(), arena, it.getRandom());
                    roses[n][0] += bushes.size();
                    roses[n][1] = bushes.getFirst().marked();
                    var rows = com.omori.omorimod.stranger.Tulips.aim(it.position(), player.position(), arena, it.getRandom()).rows();
                    tulips[n][0] = rows.getFirst().at();
                    tulips[n][1] += rows.getLast().at();
                    var gladius = com.omori.omorimod.stranger.Gladius.aim(it.position(), new Vec3(1, 0, 0), arena, it.getRandom());
                    gladii[n][0] = gladius.marked();
                    gladii[n][1] = gladius.stands();
                }
                before(player, 4);
                watches(player);
                StrangerFight.callForTests();
                StrangerFight.stillForTests = false;
                return true;
            });
            step((int) Math.round(8 * warnings[n]), () -> screenshot("omoritest_foes_vines" + n + ".png"));
            serverUntil(500, "(...its vines, to the last)", player -> {
                StrangerFight.vines().liveForTests().keySet().forEach(vine -> vines[n][1] = vine.telegraph());
                return first("wilted_vines") >= 0 && StrangerFight.shotsForTests()[1] == 0 && StrangerFight.shotsForTests()[0] > 0;
            });
            serverCheck(1, "(...told)", player -> {
                StrangerFight.stillForTests = true;
                vines[n][0] = StrangerFight.shotsForTests()[0];
                vines[n][2] = first("wilted_vines");
                var bleeds = player.getEffect(com.omori.omorimod.effect.ModEffects.BLEEDING);
                LOGGER.info("[OMORITEST] warnings x{}, many x{}: cacti {}, roses {}, tulips {}, gladioli {}, vines {}, it bleeds {}", warnings[n], many[n], Arrays.toString(cacti[n]), Arrays.toString(roses[n]),
                        Arrays.toString(tulips[n]), Arrays.toString(gladii[n]), Arrays.toString(vines[n]), bleeds == null ? 0 : bleeds.getDuration());
                cleared(player);
                player.removeAllEffects();
                return true;
            });
        }
        step(1, () -> {
            boolean warned = true, asMany = true, last = true;
            for (int n = 0; n < 3; n++) {
                double w = warnings[n], m = many[n];
                // (The first of its vines that gets to OMORI: whichever it is, none before it was seen for so long.)
                warned &= near(cacti[n][1], cacti[0][1] * w, 0.25) && near(roses[n][1], roses[0][1] * w, 0.1) && near(tulips[n][0], tulips[0][0] * w, 0.1) && near(tulips[n][1], tulips[0][1] * w, 0.1)
                        && near(gladii[n][0], gladii[0][0] * w, 0.1) && near(vines[n][1], com.omori.omorimod.stranger.WiltedVines.TELEGRAPH * w, 0.01) && vines[n][2] >= vines[n][1];
                // (Twice as many: as many as there is room for on the stage.)
                asMany &= (m > 1 ? roses[n][0] > roses[0][0] * 1.4 : near(roses[n][0], roses[0][0] * m, 0.15)) && (m > 1 ? cacti[n][0] > cacti[0][0] * 1.3 : near(cacti[n][0], cacti[0][0] * m, 0.15))
                        && vines[n][0] >= Math.floor(com.omori.omorimod.stranger.WiltedVines.LEAST * m) && vines[n][0] <= Math.ceil(com.omori.omorimod.stranger.WiltedVines.MOST * m);
                last &= near(cacti[n][2], cacti[0][2] * m, 0.15) && near(gladii[n][1], gladii[0][1] * m, 0.1);
            }
            check("its cacti, roses, tulips, gladioli and vines marked for as long as set", warned);
            check("...as many of them as set", asMany);
            check("...for as long as set", last);
        });
        // All its waits three times as long, what its blows take halved: a fight of it. (How long it is at each, and on its knees, are no waits.)
        double[] apart = new double[2], alone = new double[1];
        step(1, () -> alone[0] = took[0][0]);
        for (int i = 0; i < 2; i++) {
            int n = i;
            begins(i == 0 ? "as it comes" : "its waits x3, its blows half as hard, its vines' as they were", all -> n == 0 ? all
                    : all(all(all, FoeStat.WAITS, 3), FoeStat.DAMAGE, 0.5).with(StrangerSheets.STRANGER, StrangerSheets.VINES, FoeSkill.Knob.POWER, 2));
            step(1, () -> StrangerDuel.chanceForTests = 0);
            left(n == 0 ? 2400 : 4800);
            serverCheck(1, "(...told)", player -> {
                took(n == 0 ? "as it comes" : "waits x3, half as hard", 1);
                calledAll();
                int all = CALLS.stream().mapToInt(List::size).sum();
                apart[n] = ticks / (double) Math.max(1, all);
                took[n][0] = each("player_attack");
                took[n][1] = each("wilted_vines");
                return all > 0;
            });
        }
        step(1, () -> {
            LOGGER.info("[OMORITEST] a skill of its each {} ticks; its shears {}, {}; its vines {}, {}", Arrays.toString(apart), took[0][0], took[1][0], took[0][1], took[1][1]);
            check("its waits longer, as set", apart[1] / apart[0] > 1.4 && apart[1] / apart[0] < 3.4);
            // (Its shears beside what they take alone, above: in its fight as it comes, one that lands while another of its blows is still felt takes no more than it is harder.)
            check("...its blows half as hard, but its vines", near(took[1][0], alone[0] / 2, 0.15) && near(took[1][1], took[0][1], 0.2));
        });
        // Its HEART, DEFENSE, speed, level: one that is fighting, changed (told of it once what sets them is through: a tick).
        double[] comes = new double[2];
        serverCheck(1, "(as it comes, a fifth of its HEART gone)", player -> {
            FoesTests.asTheyCome();
            StrangerFight.stillForTests = true;
            StrangerFight.upForTests();
            return true;
        });
        serverCheck(3, "(...what a blow takes of it)", player -> {
            StrangerPlayer it = StrangerFight.one();
            comes[0] = gets(player, 40, 50);
            comes[1] = it.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            it.setHealth(it.getMaxHealth() * 0.8F);
            FoesTests.set(all -> all(all, FoeStat.HEART, 4));
            return comes[0] > 0 && it.getMaxHealth() == 999;
        });
        serverCheck(3, "its HEART four times: at once, as hurt as it was; over a player's, its blows felt as much less", player -> {
            StrangerPlayer it = StrangerFight.one();
            float whole = it.getMaxHealth() * StrangerFight.heartScale(), part = it.getHealth() / it.getMaxHealth();
            double four = gets(player, 40, 50) * StrangerFight.heartScale();
            LOGGER.info("[OMORITEST] {} of HEART, {} of it left; a blow takes {} of it, {} as it comes", whole, part, four, comes[0]);
            FoesTests.set(all -> all(all(all, FoeStat.DEFENSE, 0.5), FoeStat.SPEED, 2));
            return near(whole, 3996, 0.002) && near(part, 0.8, 0.005) && near(four, comes[0], 0.2);
        });
        serverCheck(3, "...and its DEFENSE, its speed", player -> {
            StrangerPlayer it = StrangerFight.one();
            double twice = it.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), half = gets(player, 40, 50);
            LOGGER.info("[OMORITEST] its speed {}, {}; a blow on it half of which it does not feel {}, as it comes {}", comes[1], twice, half, comes[0]);
            return it.getMaxHealth() == 999 && near(twice, comes[1] * 2, 0.01) && near(half / comes[0], 0.5, 0.2);
        });
        serverCheck(1, "its level where it is met: as set, its blows and its DEFENSE that one's", player -> {
            double of45 = StrangerFight.defense();
            FoesTests.set(all -> all.with(FoeSettings.levels(StrangerSheets.STRANGER, FoePlace.CHURCH), List.of(20, 30)));
            StrangerFight.restart();
            LOGGER.info("[OMORITEST] DEFENSE of level 45 {}", of45);
            return true;
        });
        serverUntil(160, "(...it fights again)", player -> ChurchStranger.standing().fights());
        serverCheck(1, "...of level 30 before an OMORI of 45", player -> {
            double stressed = EmotionEffects.of(Emotion.STRESSED_OUT).defense();
            double is = StrangerFight.defense();
            LOGGER.info("[OMORITEST] DEFENSE now {}", is);
            return near(is, OmoriStats.defaultsForLevel(30).defense() * stressed, 0.001);
        });
        offStage();
    }

    // ---------------------------------------------------------------- the least there is of it

    /** What its fight hangs on, however little of it is set: none of its parts is left out, or has no time to come. */
    private static void least() {
        section("foes.stranger_least");
        onStage();
        // (HEART twice over, of all the bosses and its own: no less than either could be set to.)
        String group = FoeSettings.group(true);
        through("a hair of its HEART, its waits and its warnings", all -> all(all(all(all(all.with(group, FoeStat.HEART, 0.05), FoeStat.HEART, 0.05), FoeStat.WAITS, 0.05), FoeStat.WARNINGS, 0), FoeStat.DAMAGE, 0.05)
                .with(StrangerSheets.STRANGER, StrangerSheets.REMEDY, FoeSkill.Knob.WAIT, 0.05), FoeStat.HEART.within(0));
        // Its JUICE: in its second phase too it lasts it for more than one skill.
        begins("its remedy waited for a twentieth as long", all -> all.with(StrangerSheets.STRANGER, StrangerSheets.REMEDY, FoeSkill.Knob.WAIT, 0.05));
        serverCheck(1, "(its second phase)", player -> {
            StrangerDuel.chanceForTests = 0;
            StrangerFight.dryForTests();
            watches(player);
            return StrangerFight.dry();
        });
        left(3000);
        serverCheck(1, "each time it gets up it has the JUICE for a skill or two before it goes down again", player -> {
            List<Integer> calls = new ArrayList<>();
            for (int i = 0; i < WENT.size(); i++) if (WENT.get(i).equals("dry DRAINED")) calls.add(WHEN.get(i)[1]);
            LOGGER.info("[OMORITEST] down {} times; skills by then {}", calls.size(), calls);
            boolean some = calls.size() >= 2;
            for (int i = 1; i < calls.size(); i++) some &= calls.get(i) > calls.get(i - 1);
            return some;
        });
        // On its knees: time to begin the clashes, whatever its warnings; its JUICE back there and then.
        int[] tired = new int[2];
        for (int i = 0; i < 2; i++) {
            int n = i;
            begins(n == 0 ? "as it comes" : "no warnings at all, no remedy", all -> n == 0 ? all : off(all(all, FoeStat.WARNINGS, 0), StrangerSheets.REMEDY));
            serverCheck(1, "(its knees give way)", player -> {
                StrangerFight.stillForTests = true;
                watches(player);
                StrangerFight.exhaustForTests();
                return true;
            });
            serverUntil(400, "(...and up again)", player -> WENT.contains("RISE"));
            step(1, () -> tired[n] = WHEN.get(WENT.indexOf("TIRED") + 1)[0] - WHEN.get(WENT.indexOf("TIRED"))[0]);
        }
        step(1, () -> check("down and tired for " + tired[0] + " ticks as it comes, " + tired[1] + " at the least", tired[0] == StrangerDuel.TIRED && tired[1] == StrangerDuel.LEAST_TIRED));
        // No clashes: its finale begins on the floor, though OMORI struck in a leap.
        double[] floor = new double[1];
        begins("no clashes", all -> off(all, StrangerSheets.CLASH));
        serverCheck(1, "(its finale, OMORI struck in a leap)", player -> {
            StrangerFight.stillForTests = true;
            before(player, 2);
            floor[0] = StrangerFight.one().getY();
            player.setPos(player.getX(), floor[0] + 1.2, player.getZ());
            StrangerFight.finaleForTests(player);
            return true;
        });
        serverCheck(6, "...the two of them on the floor", player -> {
            LOGGER.info("[OMORITEST] the floor {}, OMORI {}, STRANGER {}", floor[0], player.getY(), StrangerFight.one().getY());
            return StrangerFight.duel().act() == StrangerDuel.Act.FINALE && Math.abs(player.getY() - floor[0]) < 0.01 && Math.abs(StrangerFight.one().getY() - floor[0]) < 0.01;
        });
        // Its sunflowers: with no warning, all three of its petals; the dried ones, up till they have shaken.
        begins("its sunflowers' petals with no warning", all -> all.with(StrangerSheets.STRANGER, StrangerSheets.SUNFLOWERS, FoeSkill.Knob.WARNING, 0));
        serverCheck(1, "(its sunflowers)", player -> {
            before(player, 5);
            StrangerFight.sunflowersForTests();
            return true;
        });
        serverUntil(400, "...a shot of one is its three petals", player -> StrangerFight.sunflowers().flowers().stream()
                .anyMatch(flower -> flower.actAt() > 0 && flower.age() - flower.actAt() > 14 && flower.shotForTests() == com.omori.omorimod.stranger.StrangerSunflower.PETALS));
        begins("all its waits ten times, its sunflowers for a twentieth of their time", all -> all(all, FoeStat.WAITS, 10).with(StrangerSheets.STRANGER, StrangerSheets.SUNFLOWERS, FoeSkill.Knob.LASTS, 0.05));
        serverCheck(1, "(its second phase, its sunflowers)", player -> {
            StrangerFight.dryForTests();
            StrangerFight.sunflowersForTests();
            watches(player);
            return true;
        });
        step(1, () -> command("tick rate 300"));
        serverUntil(6000, "...they shake, and its LITTLE ONES drop, before they go back in", player -> StrangerFight.sunflowers().flowers().stream().anyMatch(flower -> flower.shakesForTests()[1] > 0));
        step(1, () -> command("tick rate 20"));
        offStage();
    }

    // ---------------------------------------------------------------- what it may not do

    private static void off() {
        section("foes.stranger_off");
        onStage();
        for (boolean dry : new boolean[]{false, true}) {
            begins("as it comes", all -> all);
            serverCheck(1, dry ? "(its second phase)" : "(its first phase)", player -> {
                if (dry) StrangerFight.dryForTests();
                return StrangerFight.dry() == dry;
            });
            for (int i = 0; i < CALLED.length; i++) {
                int n = i;
                serverCheck(1, "(" + CALLED[i] + " off)", player -> {
                    FoesTests.set(all -> off(all, CALLED[n]));
                    StrangerFight.upForTests();
                    StrangerFight.cacti().clear();
                    cleared(player);
                    StrangerFight.juiceForTests(999);
                    StrangerFight.freshForTests();
                    watches(player);
                    return true;
                });
                left(dry ? 500 : 800);
                serverCheck(1, "none of its " + CALLED[i] + ", the rest as ever" + (dry ? " (its second phase)" : ""), player -> {
                    int others = 0;
                    for (int k = 0; k < CALLS.size(); k++) others += k == n ? 0 : CALLS.get(k).size();
                    LOGGER.info("[OMORITEST] {} off: called {}", CALLED[n], CALLS);
                    return CALLS.get(n).isEmpty() && others >= 3;
                });
            }
        }
        // (In its second phase still.)
        int[] lashed = new int[1];
        serverCheck(1, "(its parry and its tendril off; always they would)", player -> {
            FoesTests.set(all -> off(all, StrangerSheets.PARRY, StrangerSheets.TENDRIL));
            StrangerFight.upForTests();
            cleared(player);
            StrangerFight.stillForTests = true;
            StrangerDuel.chanceForTests = 1;
            StrangerDuel.lashForTests = 1;
            StrangerCocoon.offForTests = true;
            before(player, 2);
            watches(player);
            int parried = StrangerFight.duel().parries();
            lashed[0] = StrangerFight.duel().lashesForTests()[0];
            for (int i = 0; i < 5; i++) strikes(player, 20);
            return StrangerFight.one().getHealth() < 999 && StrangerFight.duel().parries() == parried && StrangerFight.strikeForTests(player);
        });
        serverCheck(60, "...none of its blows brings its tendril", player -> StrangerFight.duel().lashesForTests()[0] == lashed[0] && first("player_attack") >= 0);
        serverCheck(1, "(its cocoon off; a blow that would take too much)", player -> {
            FoesTests.set(all -> off(all, StrangerSheets.COCOON, StrangerSheets.PARRY));
            StrangerCocoon.offForTests = false;
            StrangerFight.one().setHealth(900);
            strikes(player, 300);
            LOGGER.info("[OMORITEST] no cocoon: HEART {}", StrangerFight.one().getHealth());
            return !StrangerFight.cocoon().covered() && StrangerFight.one().getHealth() < 860;
        });
        serverCheck(1, "(its LITTLE ONES, its SOMETHINGs and its remedy off; its JUICE spent)", player -> {
            FoesTests.set(all -> off(all, StrangerSheets.LITTLE_ONES, StrangerSheets.SOMETHINGS, StrangerSheets.REMEDY));
            StrangerFight.juiceForTests(0);
            StrangerFight.stillForTests = false;
            watches(player);
            return true;
        });
        serverUntil(400, "...down on its hands and knees all the same", player -> WENT.contains("dry DRAINED"));
        int[] came = new int[1];
        serverUntil(700, "...nobody comes, and up it gets, with JUICE, none of its remedy", player -> {
            came[0] += StrangerFight.called().little().size() + StrangerFight.called().somethings().size();
            return StrangerFight.duel().act() == StrangerDuel.Act.NONE && !WENT.contains("dry HERBAL") && JuiceUtil.get(StrangerFight.one()).current() >= 250 - 60 && came[0] == 0;
        });
        offStage();
    }

    // ---------------------------------------------------------------- its whole fight, whatever is set

    private static void through() {
        section("foes.stranger_through");
        onStage();
        through("as it comes", all -> all, 1);
        through("a quarter of its HEART, its waits and its warnings, its blows nothing", all -> all(all(all(all(all, FoeStat.HEART, 0.25), FoeStat.WAITS, 0.25), FoeStat.WARNINGS, 0.25), FoeStat.DAMAGE, 0), 0.25);
        through("four times its HEART, its waits and its warnings, its blows ten times", all -> all(all(all(all(all, FoeStat.HEART, 4), FoeStat.WAITS, 4), FoeStat.WARNINGS, 4), FoeStat.DAMAGE, 10), 4);
        through("nothing but its shears", all -> off(all, canBeOff()), 1);
        offStage();
    }

    /** Its fight gone through from end to end: each part of it once, its lines of HEART where they are to be. */
    private static void through(String how, UnaryOperator<FoeSettings> as, double heart) {
        begins(how, as);
        serverCheck(1, how + ": so much HEART; taken no further than its first phase's line", player -> {
            StrangerPlayer it = StrangerFight.one();
            StrangerDuel.chanceForTests = 0;
            StrangerDuel.lashForTests = -1;
            StrangerCocoon.offForTests = true;
            float whole = it.getMaxHealth() * StrangerFight.heartScale();
            strikes(player, 30000);
            strikes(player, 30000);
            LOGGER.info("[OMORITEST] {}: HEART {}, taken to {} of it", how, whole, it.getHealth() / it.getMaxHealth());
            return near(whole, 999 * heart, 0.003) && near(it.getHealth() / it.getMaxHealth(), 500 / 999.0, 0.004);
        });
        step(1, () -> command("tick rate 300"));
        // (Its JUICE goes by itself; then OMORI's knife at it.)
        serverUntil(16000, "...its knees give way by themselves, and OMORI's knife at it begins its clashes (or, none, what follows them)", player -> {
            StrangerPlayer it = StrangerFight.one();
            var act = StrangerFight.duel().act();
            if (act == StrangerDuel.Act.TIRED) {
                before(player, 2);
                it.invulnerableTime = 0;
                player.attack(it);
                act = StrangerFight.duel().act();
            }
            return act == StrangerDuel.Act.CLASH || act == StrangerDuel.Act.FINALE;
        });
        // (At the game's own pace: a client never ticks faster, and it is there that the keys are pressed.)
        step(1, () -> command("tick rate 20"));
        int[] at = {0, -1, 0};
        until(3000, "...through its clashes and its lines to its second phase", () -> {
            var duel = StrangerFight.duel();
            if (duel.wrapped() && duel.act() == StrangerDuel.Act.NONE) {
                return true;
            }
            at[0]++;
            if (duel.act() == StrangerDuel.Act.FINALE) {
                if (at[0] % 10 == 0) StrangerDuelClient.pressForTests(GLFW.GLFW_KEY_SPACE);
            } else if (duel.act() == StrangerDuel.Act.CLASH && StrangerDuelClient.clashScreenForTests()) {
                // (From the screen's first key on, one every other tick.)
                if (at[1] < 0) {
                    at[1] = StrangerDuelClient.nextKeyForTests();
                    at[2] = 0;
                }
                if (++at[2] > 4 && at[2] % 2 == 0) {
                    StrangerDuelClient.pressForTests(new int[]{GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D}[at[1]]);
                    at[1] = (at[1] + 1) % 3;
                }
            } else {
                at[1] = -1;
            }
            return false;
        });
        serverCheck(1, "...its STAB has taken as much of its HEART as ever, its head broken, its HEART once more", player -> {
            StrangerPlayer it = StrangerFight.one();
            LOGGER.info("[OMORITEST] {}: went through {}; the least of its HEART {}; now {}", how, WENT, least, it.getHealth() / it.getMaxHealth());
            long finales = WENT.stream().filter("FINALE"::equals).count();
            return finales == 1 && StrangerFight.dry() && least > 499.0 / 999 - 0.004 && it.getHealth() > 0;
        });
        step(1, () -> command("tick rate 300"));
        // (The LITTLE ONES of its dried sunflowers finished before they get to it, as OMORI would: each gives it back the JUICE one of its skills takes, and it might never run out of it.)
        serverUntil(4000, "...its JUICE spent again: down on its hands and knees, and up", player -> {
            player.serverLevel().getEntitiesOfClass(com.omori.omorimod.stranger.StrangerLittleOne.class, player.getBoundingBox().inflate(48))
                    .forEach(little -> little.hurt(player.damageSources().playerAttack(player), 1));
            return WENT.contains("dry DRAINED") && StrangerFight.duel().act() == StrangerDuel.Act.NONE;
        });
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "...taken no further than its last line", player -> {
            StrangerPlayer it = StrangerFight.one();
            for (int i = 0; i < 4; i++) strikes(player, 30000);
            LOGGER.info("[OMORITEST] {}: taken to {} of its HEART", how, it.getHealth() / it.getMaxHealth());
            return near(it.getHealth() / it.getMaxHealth(), 20 / 999.0, 0.06);
        });
        serverUntil(700, "...its last stand, down and waiting", player -> StrangerFight.last().stage() == StrangerLastStand.Stage.DOWN);
        serverCheck(30, "...each part of it gone through, and once", player -> {
            boolean lashes = FoeRules.of(StrangerSheets.STRANGER).may(StrangerSheets.LAST_STAND);
            long attacks = WENT.stream().filter("LAST_ATTACK"::equals).count(), downs = WENT.stream().filter("LAST_DOWN"::equals).count();
            LOGGER.info("[OMORITEST] {}: went through {}", how, WENT);
            return attacks == (lashes ? 1 : 0) && downs == 1 && StrangerFight.last().stage() != StrangerLastStand.Stage.ATTACK && StrangerFight.one() != null;
        });
    }

    // ---------------------------------------------------------------- those who are no OMORI

    private static void others() {
        section("foes.stranger_others");
        commands(1, "class @s none", "gamemode survival", "difficulty normal", "tick rate 20", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 5", "effect clear @s");
        serverCheck(20, "(out of its egg, nothing to do with whoever is no OMORI)", player -> {
            StrangerFight.holdForTests = StrangerFight.stillForTests = false;
            StrangerDuel.chanceForTests = 0;
            FoesTests.set(all -> all.with(FoeSettings.others(StrangerSheets.STRANGER), "IGNORES"));
            watches(player);
            return !JuiceUtil.isOmori(player) && LooseStranger.put(player.serverLevel(), new Vec3(1005.5, -60, 1000.5), 90);
        });
        serverCheck(100, "...it does not fight them", player -> LooseStranger.standing() != null && !LooseStranger.standing().fights() && HITS.isEmpty());
        serverCheck(1, "(only once they have struck at it)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.others(StrangerSheets.STRANGER), "DEFENDS"));
            return true;
        });
        serverCheck(80, "...not before", player -> !LooseStranger.standing().fights() && HITS.isEmpty());
        serverCheck(1, "(struck at)", player -> {
            player.attack(LooseStranger.standing());
            return true;
        });
        serverUntil(100, "...and then it does", player -> LooseStranger.standing().fights());
        serverUntil(400, "...and strikes", player -> !HITS.isEmpty());
        double[] each = new double[2];
        for (int i = 0; i < 2; i++) {
            int n = i;
            serverCheck(1, i == 0 ? "(as it comes, a while)" : "(three times as hard on them)", player -> {
                FoesTests.set(all -> n == 0 ? all : all.with(CHURCH, FoeStat.OTHERS_DAMAGE, 3));
                before(player, 2);
                watches(player);
                return true;
            });
            left(900);
            serverCheck(1, "(...told)", player -> {
                took(n == 0 ? "on no OMORI" : "on no OMORI x3", 1);
                each[n] = most("player_attack");
                return !Double.isNaN(each[n]);
            });
        }
        step(1, () -> check(String.format(Locale.ROOT, "its blows on them as hard as set (%.4f, %.4f)", each[0], each[1]), near(each[1], each[0] * 3, 0.2)));
        serverCheck(1, "(nothing to do with them again)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.others(StrangerSheets.STRANGER), "IGNORES"));
            watches(player);
            return true;
        });
        serverUntil(200, "...it leaves off, and begins no more", player -> !LooseStranger.standing().fights() && ticks > 120);
        serverCheck(1, "(put away)", player -> {
            LooseStranger.gone();
            ON.clear();
            FoesTests.asTheyCome();
            StrangerDuel.chanceForTests = -1;
            return true;
        });
        commands(1, "class @s omori", "tick rate 20", "effect clear @s");
    }

    /** Nothing left standing of what it called up. */
    private static void cleared(ServerPlayer player) {
        StrangerFight.vines().clear(player.serverLevel());
        StrangerFight.gladius().clear(player.serverLevel());
        StrangerFight.roses().clear(player.serverLevel());
        StrangerFight.tulips().clear(player.serverLevel());
        List.copyOf(StrangerFight.sunflowers().flowers()).forEach(net.minecraft.world.entity.Entity::discard);
    }

    // ---------------------------------------------------------------- OMORI? of the mirrors

    private static final String OF_MIRRORS = FoeSettings.of(StrangerSheets.MIRROR);
    private static final List<MirrorOmori> MIRRORS = new ArrayList<>();
    private static final List<Fighter> WITH = new ArrayList<>();
    private static final FoeSkill[] ITS = {StrangerSheets.MIRROR_KNIFE, StrangerSheets.MIRROR_SKILLS, StrangerSheets.MIRROR_FOLLOW_UPS, StrangerSheets.MIRROR_TOYS};

    /** So many of it, each as an OMORI of that level, before that OMORI (or one who is none), who stands there. (Those before gone by then: {@link #none}.) */
    private static boolean mirrored(ServerPlayer player, int many, int level, boolean omori) {
        for (int i = 0; i < many; i++) {
            Vec3 at = FoeWatch.place(i);
            Fighter on = Fighter.omori(player.server.overworld(), at, 0, level, com.omori.omorimod.item.KnifeKind.SHINY);
            MIRRORS.add(LooseMirrors.put(on, at.add(0, 0, 5), 180, MirrorOmori.Version.IMPERFECT));
            if (!omori) {
                com.omori.omorimod.testplayer.TestPlayers.leave(on);
                on = Fighter.player(player.server.overworld(), at, 0, BalanceTests.LEATHER);
                on.getInventory().clearContent();
            }
            WITH.add(on);
        }
        watches(WITH.toArray(LivingEntity[]::new));
        return MIRRORS.size() == many && !MIRRORS.contains(null);
    }

    private static void noMirrors() {
        strikeBack = false;
        ON.clear();
        MIRRORS.stream().filter(java.util.Objects::nonNull).forEach(MirrorOmori::shatters);
        WITH.forEach(com.omori.omorimod.testplayer.TestPlayers::leave);
        MIRRORS.clear();
        WITH.clear();
    }

    /** Those there gone, a tick before others come: never more than six of them at once (LooseMirrors). */
    private static void none() {
        serverCheck(1, "(none of it about)", player -> {
            noMirrors();
            return true;
        });
    }

    private static int did(com.omori.omorimod.twoside.MirrorBrain.Did what) {
        return MIRRORS.stream().mapToInt(mirror -> mirror.brain().did.getOrDefault(what, 0)).sum();
    }

    private static void mirrorsReady() {
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "tick rate 20", "time set noon", "gamerule doMobSpawning false",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 0");
    }

    private static void mirrorTold() {
        section("foes.mirror_told");
        mirrorsReady();
        // (Two minutes of it, four times over: no two of their fights are alike. At each level: an OMORI's blow takes more of a young
        // one's HEART than of an old one's.)
        for (int level : new int[]{30, 15, 50}) {
            none();
            serverCheck(20, "(four of OMORI?, as they come, each before an OMORI of level " + level + " who stands there, striking back)", player -> {
                FoesTests.asTheyCome();
                boolean all = mirrored(player, 4, level, true);
                strikeBack = true;
                return all && MIRRORS.stream().allMatch(mirror -> mirror.getMaxHealth() == WITH.getFirst().getMaxHealth() && mirror.heartScale() == 1 && OmoriExp.getLevel(mirror) == level);
            });
            left(2400);
            serverCheck(1, "what one told of its fight takes standing there, a second, beside what it took in the game", player -> {
                double was = took("OMORI? " + level, 4);
                for (com.omori.omorimod.twoside.MirrorBrain.Did what : com.omori.omorimod.twoside.MirrorBrain.Did.values()) {
                    LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] DID;OMORI? %d;%s;%d;one each %.0f ticks", level, what, did(what), 4.0 * ticks / Math.max(1, did(what))));
                }
                LOGGER.info("[OMORITEST] ATE;OMORI? {};{}", level, ATE);
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] STRUCK;OMORI? %d;%d basic hits of an OMORI's on it, one each %.0f ticks;%.4f of its HEART each (%.1f)", level, STRUCK.size(),
                        4.0 * ticks / Math.max(1, STRUCK.size()), STRUCK.stream().mapToDouble(Double::doubleValue).average().orElse(0), STRUCK.stream().mapToDouble(Double::doubleValue).average().orElse(0) * MIRRORS.getFirst().getMaxHealth()));
                double told = FoeDuel.takes(FoeSettings.AS_IT_COMES, StrangerSheets.MIRROR, FoePlace.MIRRORS, level, 1, new FoeDuel.Rival(level, null, 0), 90);
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TOLD;mirror_omori;%d;%.5f of the HEART a second;%.5f in the game;x%.2f", level, told, was, told / was));
                // (An OMORI of level 50 who strikes back leaves it next to no room for its knife: less than a hundredth a second either way.)
                return told / was > 0.6 && told / was < 1.7 || told < 0.01 && was < 0.01;
            });
        }
        none();
    }

    private static FoeSettings mirrors(FoeSettings of, FoeStat stat, double value) {
        return of.with(OF_MIRRORS, stat, value);
    }

    private static void mirrorSet() {
        section("foes.mirror_set");
        mirrorsReady();
        double[][] each = new double[3][ITS.length];
        int[][] done = new int[3][2];
        String[] how = {"(as they come)", "(half as hard, but its skills; twice as long from a cut to the next, three times from a skill to the next)", "(from a skill to the next a third as long)"};
        for (int i = 0; i < 3; i++) {
            int n = i;
            none();
            serverCheck(20, how[i], player -> {
                FoesTests.set(all -> switch (n) {
                    case 0 -> all;
                    case 1 -> mirrors(all, FoeStat.DAMAGE, 0.5).with(StrangerSheets.MIRROR, StrangerSheets.MIRROR_SKILLS, FoeSkill.Knob.POWER, 2)
                            .with(StrangerSheets.MIRROR, StrangerSheets.MIRROR_KNIFE, FoeSkill.Knob.WAIT, 2).with(StrangerSheets.MIRROR, StrangerSheets.MIRROR_SKILLS, FoeSkill.Knob.WAIT, 3);
                    default -> all.with(StrangerSheets.MIRROR, StrangerSheets.MIRROR_SKILLS, FoeSkill.Knob.WAIT, 1 / 3.0);
                });
                return mirrored(player, 4, 30, true);
            });
            left(2400);
            serverCheck(1, "(...told)", player -> {
                took(how[n], 4);
                for (int k = 0; k < ITS.length; k++) each[n][k] = each(ITS[k].toString());
                done[n][0] = did(com.omori.omorimod.twoside.MirrorBrain.Did.HIT);
                done[n][1] = did(com.omori.omorimod.twoside.MirrorBrain.Did.SKILL);
                LOGGER.info("[OMORITEST] each of its blows {}; cuts {}, skills {}", Arrays.toString(each[n]), done[n][0], done[n][1]);
                return done[n][0] > 0;
            });
        }
        step(1, () -> {
            check("its cuts half as hard, its skills as they were", near(each[1][0], each[0][0] / 2, 0.25) && near(each[1][1], each[0][1], 0.35));
            check("...fewer cuts, fewer skills", done[1][0] < done[0][0] * 0.75 && done[1][1] < done[0][1] * 0.65);
            check("...more skills, waited for less", done[2][1] > done[0][1] * 1.3);
        });
        var does = com.omori.omorimod.twoside.MirrorBrain.Did.class;
        Map<FoeSkill, com.omori.omorimod.twoside.MirrorBrain.Did> which = Map.of(StrangerSheets.MIRROR_SKILLS, com.omori.omorimod.twoside.MirrorBrain.Did.SKILL, StrangerSheets.MIRROR_FOLLOW_UPS,
                com.omori.omorimod.twoside.MirrorBrain.Did.FOLLOW_UP, StrangerSheets.MIRROR_TOYS, com.omori.omorimod.twoside.MirrorBrain.Did.TOY, StrangerSheets.MIRROR_SNACKS,
                com.omori.omorimod.twoside.MirrorBrain.Did.EAT, StrangerSheets.MIRROR_DODGES, com.omori.omorimod.twoside.MirrorBrain.Did.DODGE);
        for (FoeSkill skill : StrangerSheets.MIRROR.skills()) {
            if (skill.always()) {
                continue;
            }
            none();
            serverCheck(3, "(without " + skill + "; low in HEART half the time)", player -> {
                FoesTests.set(all -> all.with(FoeSettings.does(StrangerSheets.MIRROR, skill), false));
                boolean all = mirrored(player, 4, 30, true);
                strikeBack = true;
                return all;
            });
            step(1, () -> command("tick rate 300"));
            serverUntil(12000, "(...left)", player -> {
                MIRRORS.forEach(mirror -> mirror.setHealth(mirror.getMaxHealth() * (ticks % 400 < 200 ? 0.35F : 0.8F)));
                return ticks >= 1600;
            });
            step(1, () -> command("tick rate 20"));
            serverCheck(1, "none of its " + skill + ", and the rest of what it does", player -> {
                LOGGER.info("[OMORITEST] without {}: did {}", skill, MIRRORS.stream().map(mirror -> mirror.brain().did.toString()).toList());
                return did(which.get(skill)) == 0 && Arrays.stream(does.getEnumConstants()).mapToInt(FoesStrangerTests::did).filter(many -> many > 0).count() >= 3;
            });
        }
        none();
        serverCheck(3, "its level where it is met; what it carries", player -> {
            FoesTests.set(all -> all.with(FoeSettings.levels(StrangerSheets.MIRROR, FoePlace.EGG), List.of(5, 20)).with(StrangerSheets.MIRROR, StrangerSheets.MIRROR_SNACKS, FoeSkill.Knob.MANY, 2)
                    .with(StrangerSheets.MIRROR, StrangerSheets.MIRROR_TOYS, FoeSkill.Knob.MANY, 0));
            if (!mirrored(player, 1, 30, true)) return false;
            MirrorOmori one = MIRRORS.getFirst();
            int things = Arrays.stream(com.omori.omorimod.pocket.PocketItem.values()).mapToInt(item -> com.omori.omorimod.pocket.PocketUtil.get(one).count(item)).sum();
            LOGGER.info("[OMORITEST] of an OMORI of 30: level {}, HEART {}, {} things in its POCKET", OmoriExp.getLevel(one), one.getMaxHealth(), things);
            return OmoriExp.getLevel(one) == 20 && one.getMaxHealth() == OmoriStats.defaultsForLevel(20).heart() && things == 10;
        });
        none();
        serverCheck(3, "(four times its HEART, at level 50: over a player's)", player -> {
            FoesTests.set(all -> mirrors(mirrors(all, FoeStat.HEART, 4), FoeStat.SPEED, 1.5));
            return mirrored(player, 1, 50, true) && MIRRORS.getFirst().heartScale() > 1
                    && near(MIRRORS.getFirst().getMaxHealth() * MIRRORS.getFirst().heartScale(), 4 * WITH.getFirst().getMaxHealth(), 0.002);
        });
        serverCheck(40, "...the least a basic hit takes of it as much as ever, and half with half of it not felt", player -> {
            MirrorOmori one = MIRRORS.getFirst();
            double[] took = new double[3];
            for (int i = 0; i < 3; i++) {
                int n = i;
                FoesTests.set(all -> n == 0 ? mirrors(all, FoeStat.HEART, 4) : n == 1 ? all : mirrors(all, FoeStat.DEFENSE, 0.5));
                for (int k = 0; k < 20; k++) {
                    one.setHealth(one.getMaxHealth());
                    one.invulnerableTime = 0;
                    WITH.getFirst().ready();
                    one.hurt(player.damageSources().playerAttack(WITH.getFirst()), 6);
                    took[i] += (one.getMaxHealth() - one.getHealth()) * one.heartScale() / 20;
                }
            }
            FoesTests.set(all -> mirrors(mirrors(all, FoeStat.HEART, 4), FoeStat.SPEED, 1.5));
            LOGGER.info("[OMORITEST] a light basic hit on it, with four times its HEART, as it comes, feeling half of it: {}", Arrays.toString(took));
            return took[1] > 0 && near(took[0], took[1], 0.15) && near(took[2], took[1] / 2, 0.15);
        });
        serverCheck(40, "...each blow on it takes as much as ever, and what it eats gives as much more of it back", player -> {
            MirrorOmori one = MIRRORS.getFirst();
            double[] took = new double[2], ate = new double[2];
            for (int i = 0; i < 2; i++) {
                if (i == 1) FoesTests.asTheyCome();
                for (int k = 0; k < 40; k++) {
                    one.setHealth(one.getMaxHealth());
                    one.invulnerableTime = 0;
                    one.hurt(player.damageSources().indirectMagic(player, player), 30);
                    took[i] += (one.getMaxHealth() - one.getHealth()) * one.heartScale() / 40;
                }
                one.setHealth(one.getMaxHealth() * 0.2F);
                float was = one.getHealth();
                one.heal(20);
                ate[i] = (one.getHealth() - was) * one.heartScale();
            }
            LOGGER.info("[OMORITEST] a blow takes {} of four times its HEART, {} of it as it comes; healed by 20: {}, {}", took[0], took[1], ate[0], ate[1]);
            return took[1] > 0 && near(took[0], took[1], 0.1) && near(ate[0], ate[1] * 4, 0.02);
        });
        serverCheck(3, "(...as it comes again)", player -> MIRRORS.getFirst().heartScale() == 1);
        none();
        serverCheck(3, "(before those who are no OMORI: nothing to do with them)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.others(StrangerSheets.MIRROR), "IGNORES"));
            return mirrored(player, 3, 30, false);
        });
        left(400);
        serverCheck(1, "...not a hit; then only once struck at", player -> {
            boolean none = HITS.isEmpty();
            FoesTests.set(all -> all.with(FoeSettings.others(StrangerSheets.MIRROR), "DEFENDS"));
            ticks = 0;
            return none;
        });
        left(300);
        serverCheck(1, "...not before", player -> {
            boolean none = HITS.isEmpty();
            for (int i = 0; i < 3; i++) {
                MIRRORS.get(i).invulnerableTime = 0;
                MIRRORS.get(i).hurt(player.damageSources().playerAttack(WITH.get(i)), 4);
            }
            ticks = 0;
            return none;
        });
        left(900);
        double[] hard = new double[2];
        serverCheck(1, "...and then, yes", player -> {
            took("on no OMORI", 3);
            hard[0] = each(StrangerSheets.MIRROR_KNIFE.toString());
            FoesTests.set(all -> mirrors(all, FoeStat.OTHERS_DAMAGE, 0.25));
            HITS.clear();
            ticks = 0;
            return hard[0] > 0;
        });
        left(900);
        serverCheck(1, "a quarter as hard on them", player -> {
            took("on no OMORI x0.25", 3);
            hard[1] = each(StrangerSheets.MIRROR_KNIFE.toString());
            LOGGER.info("[OMORITEST] its cuts on no OMORI {}, {}", hard[0], hard[1]);
            FoesTests.asTheyCome();
            return near(hard[1], hard[0] / 4, 0.3);
        });
        none();
    }

    /** Behind the last of BLACK SPACE's mirrors: of the level set there, with the HEART set, giving what is set. */
    private static void mirrorFight(Minecraft mc) {
        section("foes.mirror_fight");
        serverCheck(1, "(its level there 20, four times its HEART, twice the EXP, three times the CLAMS)", player -> {
            com.omori.omorimod.twoside.MirrorBrain.holdForTests = true;
            FoesTests.set(all -> mirrors(mirrors(mirrors(all, FoeStat.HEART, 4), FoeStat.EXP, 2), FoeStat.CLAMS, 3).with(FoeSettings.levels(StrangerSheets.MIRROR, FoePlace.MIRRORS), List.of(20, 20)));
            return true;
        });
        ZoneTests.enter(15);
        commands(1, "gamemode survival");
        int map = com.omori.omorimod.twoside.MirrorFight.MAP;
        var mirrors = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(map).events().stream().filter(e -> e.after() != null).toList();
        for (var event : mirrors) {
            serverCheck(2, "(a mirror broken)", player -> {
                Vec3 at = com.omori.omorimod.blackspace.BlackSpace.tileCentre(map, new int[]{event.x(), event.y()});
                Vec3 way = com.omori.omorimod.blackspace.BlackSpace.tileCentre(map, new int[]{15, 15}).subtract(at).multiply(1, 0, 1).normalize().scale(2.6);
                player.connection.teleport(at.x + way.x, at.y, at.z + way.z, 0, 0);
                com.omori.omorimod.blackspace.BlackSpace.useForTests(player, map, event.x(), event.y());
                return true;
            });
        }
        serverUntil(300, "OMORI? behind the last, fighting", player -> com.omori.omorimod.twoside.MirrorFight.mirror() != null && com.omori.omorimod.twoside.MirrorFight.mirror().fights());
        int[] had = new int[2];
        serverCheck(1, "...of level 20 for an OMORI of 40, with four times that one's HEART", player -> {
            MirrorOmori one = com.omori.omorimod.twoside.MirrorFight.mirror();
            had[0] = OmoriExp.getTotal(player);
            had[1] = com.omori.omorimod.clams.ClamsUtil.get(player);
            LOGGER.info("[OMORITEST] OMORI? of level {}, HEART {}", OmoriExp.getLevel(one), one.getMaxHealth() * one.heartScale());
            return OmoriExp.getLevel(one) == 20 && near(one.getMaxHealth() * one.heartScale(), 4 * OmoriStats.defaultsForLevel(20).heart(), 0.002);
        });
        serverUntil(300, "(beaten)", player -> {
            MirrorOmori one = com.omori.omorimod.twoside.MirrorFight.mirror();
            if (one != null) {
                one.invulnerableTime = 0;
                one.hurt(player.damageSources().playerAttack(player), 99999);
            }
            return one == null;
        });
        serverCheck(5, "...twice its EXP, three times its CLAMS", player -> {
            int exp = OmoriExp.getTotal(player) - had[0], clams = com.omori.omorimod.clams.ClamsUtil.get(player) - had[1];
            LOGGER.info("[OMORITEST] given {} EXP, {} CLAMS", exp, clams);
            return exp == 2 * com.omori.omorimod.twoside.MirrorFight.EXP && clams == 3 * com.omori.omorimod.twoside.MirrorFight.CLAMS;
        });
        serverCheck(1, "(as it was)", player -> {
            com.omori.omorimod.twoside.MirrorBrain.holdForTests = false;
            FoesTests.asTheyCome();
            return true;
        });
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(1, () -> mc.setScreen(null));
    }
}
