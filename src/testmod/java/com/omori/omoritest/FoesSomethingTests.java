package com.omori.omoritest;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.balance.FoeDuel;
import com.omori.omorimod.classes.ClassData;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.client.FearStruggleScreen;
import com.omori.omorimod.client.SkillAnimations;
import com.omori.omorimod.deepwell.DeepWellSpawner;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.fear.WorldFears;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.SomethingSheets;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsFear;
import com.omori.omorimod.item.KnifeData;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.something.ForestSomethings;
import com.omori.omorimod.something.SequenceSomethings;
import com.omori.omorimod.something.SomethingKind;
import com.omori.omorimod.something.SomethingMob;
import com.omori.omorimod.something.SomethingSkill;
import com.omori.omorimod.stats.OmoriStatsApplier;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The settings of the SOMETHINGs and of the three fears (foe/book/SomethingSheets): as they come, what their sheets say is what
 * they do in the game; with something set, that, and nothing else.
 */
final class FoesSomethingTests {

    private static final SomethingKind DARK = SomethingKind.SOMETHING_IN_THE_DARK, WALLS = SomethingKind.SOMETHING_IN_THE_WALLS, WATER = SomethingKind.SOMETHING_IN_THE_WATER;
    private static final FearArena.Arena HEIGHTS = FearArena.Arena.HEIGHTS, SPIDERS = FearArena.Arena.SPIDERS, DROWNING = FearArena.Arena.DROWNING;
    /** What the fears do only in their own places. */
    private static final Map<SomethingKind, List<FoeSkill>> AT_HOME = Map.of(DARK, List.of(SomethingSheets.DARK_FALL, SomethingSheets.DARK_CRUMBLES),
            WALLS, List.of(SomethingSheets.WALLS_AMBUSH, SomethingSheets.WALLS_SPIDERS, SomethingSheets.WALLS_CLIMB, SomethingSheets.WALLS_SHIELD, SomethingSheets.WALLS_LIGHTS),
            WATER, List.of(SomethingSheets.WATER_HAND, SomethingSheets.WATER_BREATH));

    private FoesSomethingTests() {
    }

    private static FoeSheet sheet(SomethingKind kind) {
        return FoeBook.of(kind);
    }

    /** Those that are so, or none. */
    private static boolean none(List<String> wrong, String what, int of) {
        LOGGER.info("[OMORITEST] {}: {} of {} not so {}", what, wrong.size(), of, wrong.subList(0, Math.min(16, wrong.size())));
        return wrong.isEmpty() && of > 0;
    }

    /** That of each of the things each of them does on its turns. */
    private static FoeSettings each(FoeSettings all, FoeSkill.Knob knob, double value) {
        for (SomethingKind kind : SomethingKind.values()) {
            for (SomethingSkill skill : kind.does()) {
                FoeSkill its = SomethingSheets.of(kind, skill);
                if (its.knobs().contains(knob)) all = all.with(sheet(kind), its, knob, value);
            }
        }
        return all;
    }

    private static FoeSettings off(FoeSettings all, SomethingKind kind, FoeSkill... skills) {
        for (FoeSkill skill : skills) all = all.with(FoeSettings.does(sheet(kind), skill), false);
        return all;
    }

    /** Nothing of what they do only in their own places (and no BABY SPIDERS). */
    private static FoeSettings away(FoeSettings all) {
        for (Map.Entry<SomethingKind, List<FoeSkill>> one : AT_HOME.entrySet()) all = off(all, one.getKey(), one.getValue().toArray(FoeSkill[]::new));
        return all;
    }

    static void sections(Minecraft mc) {
        turns();
        blows();
        loose();
        others();
        arenas();
        heights();
        spiders();
        drowning();
        levels(mc);
        pictures(mc);
        section("foes.end");
        serverCheck(1, "(all of them as they come again, nobody left)", player -> {
            Stood.leave();
            FoeWatch.clear();
            Drill.ALL.clear();
            FoesTests.asTheyCome();
            return true;
        });
    }

    private static boolean telling;

    private static void begin() {
        if (!telling) {
            telling = true;
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, net.neoforged.neoforge.event.entity.living.LivingDeathEvent.class, event -> {
                if (event.getEntity() instanceof SomethingMob one) {
                    LOGGER.info("[OMORITEST] DEAD;{};{} by {};{}", one.kind(), event.getSource().getMsgId(), event.getSource().getEntity(), one.position());
                }
            });
        }
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "gamerule doMobSpawning false", "gamerule sendCommandFeedback false",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 0");
        step(0, () -> WorldFears.holdForTests = true);
    }

    /** Where each of them will be: there already, and living (FoeWatch#ready). */
    private static void ground() {
        serverUntil(1200, "(where each of them will be: there already)", player -> FoeWatch.ready(player.server.overworld(), SomethingKind.values().length));
    }

    private static void fast() {
        step(1, () -> command("tick rate 300"));
    }

    private static void slow() {
        step(1, () -> command("tick rate 20"));
    }

    // ---------------------------------------------------------------- what they do on their turns, how often

    private static void turns() {
        section("foes.something_turns");
        begin();
        serverCheck(10, "as they come: each thing as often as OMORI's AI picked it, as its sheet says; a turn every three seconds", player ->
                turnsAre(player, "as they come", all -> all, (kind, skill) -> 1.0) && turnsLast(player, 60));
        serverCheck(1, "their WAITS twice as long: each half as often", player -> turnsAre(player, "WAITS x2",
                all -> all.with(FoeSettings.group(true), FoeStat.WAITS, 2).with(FoeSettings.group(false), FoeStat.WAITS, 2), (kind, skill) -> 2.0));
        serverCheck(1, "CINDI's SLAM and SOMETHING IN THE DARK's SHOVE twice as often, the rest as it was", player -> turnsAre(player, "two of them WAIT x0.5",
                all -> all.with(sheet(SomethingKind.CINDI), SomethingSheets.of(SomethingKind.CINDI, SomethingSkill.SLAM), FoeSkill.Knob.WAIT, 0.5)
                        .with(sheet(DARK), SomethingSheets.of(DARK, SomethingSkill.SHOVE), FoeSkill.Knob.WAIT, 0.5),
                (kind, skill) -> kind == SomethingKind.CINDI && skill == SomethingSkill.SLAM || kind == DARK && skill == SomethingSkill.SHOVE ? 0.5 : 1));
        serverCheck(1, "nothing but what each does if nothing else: the rest never, that as often as it was", player -> turnsAre(player, "the rest off", all -> {
            for (SomethingKind kind : SomethingKind.values()) {
                for (SomethingSkill skill : kind.does()) {
                    if (!SomethingSheets.of(kind, skill).always()) all = off(all, kind, SomethingSheets.of(kind, skill));
                }
            }
            return all;
        }, (kind, skill) -> SomethingSheets.of(kind, skill).always() ? 1.0 : 0));
        serverCheck(1, "(as they come again)", player -> {
            FoesTests.asTheyCome();
            return true;
        });
    }

    /** Whether each of theirs comes so many times as far apart as it comes (0: never), with that set. */
    private static boolean turnsAre(ServerPlayer player, String how, UnaryOperator<FoeSettings> as, java.util.function.BiFunction<SomethingKind, SomethingSkill, Double> times) {
        FoesTests.set(as);
        List<String> wrong = new ArrayList<>();
        int of = 0, turns = 60_000;
        for (SomethingKind kind : SomethingKind.values()) {
            SomethingMob mob = (SomethingMob) FoeWatch.type(player.serverLevel(), kind).create(player.serverLevel());
            Map<SomethingSkill, Integer> did = new EnumMap<>(SomethingSkill.class);
            long ticks = 0;
            for (int i = 0; i < turns; i++) {
                SomethingMob.Turn turn = mob.nextTurn();
                ticks += turn.next();
                did.merge(turn.does(), 1, Integer::sum);
            }
            StringBuilder said = new StringBuilder();
            for (SomethingSkill skill : kind.does()) {
                of++;
                FoeSkill its = SomethingSheets.of(kind, skill);
                double every = did.containsKey(skill) ? ticks / (double) did.get(skill) : 0, meant = times.apply(kind, skill) * its.least();
                said.append(String.format(Locale.ROOT, " %s %.1f (%.1f)", its.id(), every, meant));
                if (meant == 0 ? every > 0 : Math.abs(every / meant - 1) > 0.05) wrong.add(kind + "'s " + its.id() + ": every " + every + " for " + meant);
            }
            LOGGER.info("[OMORITEST] TURNS;{};{};{}", how, kind, said);
            mob.discard();
        }
        return none(wrong, how, of);
    }

    private static boolean turnsLast(ServerPlayer player, int ticks) {
        for (SomethingKind kind : SomethingKind.values()) {
            SomethingMob mob = (SomethingMob) FoeWatch.type(player.serverLevel(), kind).create(player.serverLevel());
            for (int i = 0; i < 200; i++) {
                if (mob.nextTurn().next() != ticks) return false;
            }
            mob.discard();
        }
        return true;
    }

    // ---------------------------------------------------------------- each thing they do: seen coming, its blow, what it leaves

    /**
     * One of them that stands still before an OMORI of its level, within its reach, and does each of the things it does on its
     * turns, one after another, some times over.
     */
    private static final class Drill {
        static final List<Drill> ALL = new ArrayList<>();
        static final int ROUNDS = 6, APART = 110;
        private static boolean listening;

        /** What came of one of those: ticks to its first blow (-1: none), how many blows, what they took. */
        record Done(int after, int blows, double took) {
        }

        final FoeWatch watch;
        final SomethingMob mob;
        final SomethingKind kind;
        final List<SomethingSkill> does;
        final Map<SomethingSkill, List<Done>> done = new EnumMap<>(SomethingSkill.class);
        /** What each leaves on whom it is for, or on itself: by its name, {ticks to it, how long}. */
        final Map<SomethingSkill, Map<String, int[]>> left = new EnumMap<>(SomethingSkill.class);
        private final Map<String, Integer> had = new HashMap<>();
        private int at = -1, began, hits, webbed = -1;

        Drill(ServerLevel level, int number, SomethingKind kind) {
            this.kind = kind;
            does = kind.does();
            watch = FoeWatch.put(level, number, kind, kind.mostLevel(), true, 2, foe -> foe.setNoAi(true));
            mob = (SomethingMob) watch.foe;
            ALL.add(this);
            if (!listening) {
                listening = true;
                NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerTickEvent.Pre.class, event -> ALL.forEach(Drill::tick));
            }
        }

        boolean over() {
            return at >= does.size() * ROUNDS;
        }

        private SomethingSkill doing() {
            return does.get(at % does.size());
        }

        /** Before each tick of the world. */
        private void tick() {
            // (Not before it is ticking there itself.)
            if (over() || mob.tickCount < 20) {
                return;
            }
            int now = watch.ticks;
            if (at >= 0) {
                see("", watch.on, now);
                see("its ", mob, now);
                if (doing() == SomethingSkill.MELODY && EmotionUtil.get(watch.on) == Emotion.HAPPY) {
                    left.computeIfAbsent(doing(), s -> new TreeMap<>()).putIfAbsent("happy", new int[]{now - began, 0});
                }
                // (The cobwebs at their feet: how long there are any.)
                BlockPos feet = watch.on.blockPosition();
                boolean webs = BlockPos.betweenClosedStream(feet.offset(-1, 0, -1), feet.offset(1, 1, 1)).anyMatch(p -> mob.level().getBlockState(p).is(Blocks.COBWEB));
                if (webs && webbed < 0) {
                    webbed = now;
                } else if (!webs && webbed >= 0) {
                    left.computeIfAbsent(SomethingSkill.SPIN_WEB, s -> new TreeMap<>()).put("webs", new int[]{0, now - webbed});
                    webbed = -1;
                }
            }
            if (at < 0 || now - began >= APART) {
                if (at >= 0) {
                    List<FoeWatch.Hit> its = watch.hits.subList(hits, watch.hits.size());
                    done.computeIfAbsent(doing(), s -> new ArrayList<>()).add(new Done(its.isEmpty() ? -1 : its.getFirst().tick() - began + 1, its.size(),
                            its.stream().mapToDouble(FoeWatch.Hit::took).sum()));
                }
                at++;
                if (over()) {
                    return;
                }
                watch.on.whole();
                mob.removeAllEffects();
                had.clear();
                hits = watch.hits.size();
                began = now;
                mob.act(doing(), watch.on);
            }
        }

        /** What {@code one} has on it that it had not, or not so much of. */
        private void see(String whose, LivingEntity one, int now) {
            for (MobEffectInstance effect : one.getActiveEffects()) {
                String name = whose + BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value()).getPath();
                if (effect.getDuration() > had.getOrDefault(name, 0)) {
                    left.computeIfAbsent(doing(), s -> new TreeMap<>()).put(name, new int[]{now - began, effect.getDuration()});
                }
                had.put(name, effect.getDuration());
            }
        }

        double took(SomethingSkill skill) {
            return done.get(skill).stream().mapToDouble(Done::took).average().orElse(0);
        }
    }

    /** What each of those leaves, and for how long as it comes. */
    private static final Map<SomethingSkill, Map<String, Integer>> LEAVES = Map.of(
            SomethingSkill.ENGULF, Map.of("darkness", SomethingMob.ENGULFED_TICKS),
            SomethingSkill.REDUCE_ATTACK_ALL, Map.of("attack_down", StatDowns.TICKS),
            SomethingSkill.DEFENCE_UP, Map.of("its defense_up", StatDowns.TICKS),
            SomethingSkill.SPIN_WEB, Map.of("speed_down", StatDowns.TICKS, "webs", SomethingMob.WEBS_TICKS),
            SomethingSkill.DRAG_DOWN, Map.of("speed_down", StatDowns.TICKS, "drowning", SomethingMob.DRAGGED_TICKS),
            SomethingSkill.WHIRLPOOL, Map.of("speed_down", StatDowns.TICKS, "drowning", SomethingMob.WHIRLED_TICKS),
            SomethingSkill.SPEED_UP, Map.of("its speed_up", StatDowns.TICKS, "its speed", SomethingMob.FASTER_TICKS),
            SomethingSkill.SAD_EYES, Map.of("attack_down", StatDowns.TICKS));

    private static void blows() {
        section("foes.something_blows");
        begin();
        drilled("as they come", all -> all, 1, 1, 1);
        drilled("seen coming for twice as long, what they leave half as long", all -> each(all, FoeSkill.Knob.LASTS, 0.5).with(FoeSettings.group(true), FoeStat.WARNINGS, 2)
                .with(FoeSettings.group(false), FoeStat.WARNINGS, 2), 2, 1, 0.5);
        drilled("seen coming for half as long, half as hard, what they leave half as long again", all -> each(each(each(all, FoeSkill.Knob.LASTS, 1.5), FoeSkill.Knob.POWER, 0.5),
                FoeSkill.Knob.WARNING, 0.5), 0.5, 0.5, 1.5);
        SomethingMob[] salli = {null};
        serverCheck(1, "(SALLI, that stands still)", player -> {
            salli[0] = (SomethingMob) FoeWatch.type(player.serverLevel(), SomethingKind.SALLI).create(player.serverLevel());
            salli[0].moveTo(1010.5, -60, 1010.5, 0, 0);
            salli[0].setNoAi(true);
            salli[0].setOmoriLevel(40);
            return player.serverLevel().addFreshEntity(salli[0]);
        });
        for (int many : new int[]{1, 3}) {
            serverCheck(10, "(...its DODGE, " + (many == 1 ? "as it comes" : "of three") + ")", player -> {
                FoesTests.set(all -> many == 1 ? all : all.with(sheet(SomethingKind.SALLI), SomethingSheets.of(SomethingKind.SALLI, SomethingSkill.DODGE), FoeSkill.Knob.MANY, many));
                salli[0].act(SomethingSkill.DODGE, player);
                return true;
            });
            serverCheck(10, "...so many hits on it miss", player -> {
                int missed = 0;
                while (missed < 9 && !salli[0].hurt(player.damageSources().generic(), 1)) missed++;
                LOGGER.info("[OMORITEST] SALLI's DODGE: {} missed ({})", missed, many);
                return missed == many;
            });
        }
        serverCheck(1, "(gone)", player -> {
            salli[0].discard();
            FoesTests.asTheyCome();
            return true;
        });
    }

    /**
     * Each of them doing each of the things it does, {@link Drill#ROUNDS} times over, with that set: its blow so many times as
     * late as its sheet says it comes, so many times as hard, and what it leaves so many times as long.
     */
    private static void drilled(String how, UnaryOperator<FoeSettings> as, double later, double harder, double longer) {
        ground();
        serverCheck(1, "(" + how + ")", player -> {
            FoeWatch.clear();
            Drill.ALL.clear();
            FoesTests.set(as);
            int n = 0;
            for (SomethingKind kind : SomethingKind.values()) new Drill(player.server.overworld(), n++, kind);
            return true;
        });
        fast();
        serverUntil(1200, "(...each of their things, " + Drill.ROUNDS + " times over)", player -> Drill.ALL.stream().allMatch(Drill::over));
        slow();
        serverCheck(1, how + ": their blows, what they take and what they leave, as their sheets say", player -> {
            List<String> wrong = new ArrayList<>();
            int of = 0;
            for (Drill drill : Drill.ALL) {
                for (SomethingSkill skill : drill.does) {
                    of++;
                    FoeSkill its = SomethingSheets.of(drill.kind, skill);
                    // (A tick at least: what comes at once, on its next.)
                    int meant = Math.max(1, (int) Math.round(its.warning() * later));
                    // (Two in a row: the second only what it is harder than the first, still flashing from it: a sixth of what they vary by.)
                    double takes = its.share() * harder * (its.blows() > 1 ? 1 + 0.4 / 6 : 1), took = drill.took(skill);
                    List<Integer> after = drill.done.get(skill).stream().map(Drill.Done::after).distinct().toList();
                    String left = drill.left.getOrDefault(skill, Map.of()).entrySet().stream().map(e -> e.getKey() + " " + e.getValue()[1] + " at " + e.getValue()[0]).toList().toString();
                    LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] DRILL;%s;%s;%s;seen %s (%d);took %.4f (%.4f);%s", how, drill.kind, its.id(), after, meant, took, takes, left));
                    String what = drill.kind + "'s " + its.id() + ": ";
                    if (its.share() > 0) {
                        if (after.size() != 1 || after.getFirst() != meant) wrong.add(what + "seen for " + after + " ticks and not " + meant);
                        if (Math.abs(took / takes - 1) > 0.18) wrong.add(what + "took " + took + " for " + takes);
                    } else if (!after.equals(List.of(-1))) {
                        wrong.add(what + "took something");
                    }
                    for (Map.Entry<String, Integer> leaves : LEAVES.getOrDefault(skill, Map.of()).entrySet()) {
                        int[] there = drill.left.getOrDefault(skill, Map.of()).get(leaves.getKey());
                        int lasts = (int) Math.round(leaves.getValue() * longer);
                        if (there == null || Math.abs(there[1] - lasts) > 2 || !leaves.getKey().equals("webs") && there[0] != meant) {
                            wrong.add(what + leaves.getKey() + " " + (there == null ? "none" : there[1] + " at " + there[0]) + " and not " + lasts + " at " + meant);
                        }
                    }
                    if (skill == SomethingSkill.MELODY && (drill.left.getOrDefault(skill, Map.of()).get("happy") == null || drill.left.get(skill).get("happy")[0] != meant)) {
                        wrong.add(what + "not HAPPY");
                    }
                }
            }
            FoeWatch.clear();
            Drill.ALL.clear();
            FoesTests.asTheyCome();
            return none(wrong, how, of);
        });
    }

    // ---------------------------------------------------------------- left to fight, away from their own places

    private static void loose() {
        section("foes.something_loose");
        begin();
        Map<SomethingKind, double[]> asItCame = new EnumMap<>(SomethingKind.class);
        int long_ = 5000;
        watched("as they come", all -> away(all), true, long_, watch -> {
            asItCame.put((SomethingKind) watch.foe.foeKind(), new double[]{watch.hits.size(), watch.took()});
            return watch.hits.size() >= 10 ? null : watch.hits.size() + " hits";
        });
        serverCheck(1, "what one told of a fight takes standing there, a second, beside what they took in the game (balance/FoeDuel)", player -> {
            List<String> wrong = new ArrayList<>();
            for (SomethingKind kind : SomethingKind.values()) {
                double took = asItCame.get(kind)[1] / long_ * 20;
                double told = FoeDuel.takes(away(FoeSettings.AS_IT_COMES), sheet(kind), FoePlace.EGG, kind.mostLevel(), 1, new FoeDuel.Rival(kind.mostLevel(), null, 0), 120);
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TOLD;%s;%d;%.4f of the HEART a second;%.4f in the game;x%.2f", sheet(kind).id, kind.mostLevel(), told, took, told / took));
                if (told / took > 1.7 || told / took < 0.6) wrong.add(kind + ": " + told + " for " + took);
            }
            return none(wrong, "told of as they are", SomethingKind.values().length);
        });
        watched("their waits twice as long", all -> away(all).with(FoeSettings.group(true), FoeStat.WAITS, 2).with(FoeSettings.group(false), FoeStat.WAITS, 2), true, long_, watch -> {
            double part = watch.took() / asItCame.get((SomethingKind) watch.foe.foeKind())[1];
            return part > 0.3 && part < 0.72 ? null : "took " + part + " of what it did";
        });
        watched("their blows half as hard", all -> away(all).with(FoeSettings.group(true), FoeStat.DAMAGE, 0.5).with(FoeSettings.group(false), FoeStat.DAMAGE, 0.5), true, long_, watch -> {
            double part = watch.took() / asItCame.get((SomethingKind) watch.foe.foeKind())[1];
            return part > 0.33 && part < 0.72 ? null : "took " + part + " of what it did";
        });
    }

    /** One of each of them, left for so long before an OMORI of its level (or a player who is none) that stands there. */
    private static void watched(String how, UnaryOperator<FoeSettings> as, boolean omori, int ticks, Function<FoeWatch, String> wrong) {
        ground();
        serverCheck(1, "(" + how + ")", player -> {
            FoeWatch.clear();
            FoesTests.set(as);
            int n = 0;
            for (SomethingKind kind : SomethingKind.values()) {
                FoeWatch watch = FoeWatch.put(player.server.overworld(), n++, kind, kind.mostLevel(), omori, 5, null);
                // (Afraid of nothing out there: bitten ten times, the fear of spiders takes an OMORI away: fear/WorldFears.)
                for (HsFear.Kind fear : HsFear.Kind.values()) Headspace.setOvercomeElsewhere(watch.on, fear, true);
            }
            return true;
        });
        fast();
        serverUntil(2400, "(...left for " + ticks + " ticks)", player -> FoeWatch.all().getFirst().ticks >= ticks);
        slow();
        serverCheck(1, how + ": so they are", player -> {
            List<String> off = new ArrayList<>();
            for (FoeWatch watch : FoeWatch.all()) {
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] WATCHED;%s;%s;%d;%d hits;%.4f each;%.1f apart;%.1f between;%s, %.1f away, %s", how, watch.foe.foeKind(), watch.foe.omoriLevel(),
                        watch.hits.size(), watch.each(), watch.apart(), watch.between(), watch.foe.isAlive() ? "alive" : "gone: " + watch.foe.getRemovalReason(), watch.foe.distanceTo(watch.on),
                        watch.foe.getTarget() == watch.on ? "after them" : "after " + watch.foe.getTarget()));
                LOGGER.info("[OMORITEST] ...{}'s distance: {}", watch.foe.foeKind(), watch.trail);
                String is = wrong.apply(watch);
                if (is != null) off.add(watch.foe.foeKind() + ": " + is);
            }
            return none(off, how, FoeWatch.all().size());
        });
    }

    // ---------------------------------------------------------------- with a player who is no OMORI

    private static void others() {
        section("foes.something_others");
        begin();
        Map<SomethingKind, Double> asItCame = new EnumMap<>(SomethingKind.class);
        watched("with a player who is no OMORI, as they come", all -> away(all), false, 1500, watch -> {
            asItCame.put((SomethingKind) watch.foe.foeKind(), watch.hits.stream().mapToDouble(FoeWatch.Hit::took).max().orElse(0));
            return watch.hits.isEmpty() ? "never hit" : null;
        });
        watched("what they do to one who is no OMORI, half as hard", all -> away(all).with(FoeSettings.group(true), FoeStat.OTHERS_DAMAGE, 0.5)
                .with(FoeSettings.group(false), FoeStat.OTHERS_DAMAGE, 0.5), false, 1500, watch -> {
            double part = watch.hits.stream().mapToDouble(FoeWatch.Hit::took).max().orElse(0) / asItCame.get((SomethingKind) watch.foe.foeKind());
            // (Another of the things it does may have been its hardest.)
            return part > 0.2 && part < 0.8 ? null : "took " + part + " of what it did";
        });
        watched("nothing to do with those who are no OMORI until hurt", all -> others(away(all), "DEFENDS"), false, 400, watch ->
                watch.hits.isEmpty() && watch.foe.getTarget() == null ? null : watch.hits.size() + " hits");
        serverCheck(1, "(hurt by them)", player -> {
            for (FoeWatch watch : FoeWatch.all()) {
                watch.foe.invulnerableTime = 0;
                watch.foe.hurt(watch.on.damageSources().playerAttack(watch.on), 1);
            }
            return true;
        });
        fast();
        serverUntil(1200, "(...left)", player -> FoeWatch.all().getFirst().ticks >= 1900);
        slow();
        serverCheck(1, "...after them, and hitting them", player -> {
            List<String> wrong = new ArrayList<>();
            for (FoeWatch watch : FoeWatch.all()) {
                if (watch.hits.isEmpty()) wrong.add(watch.foe.foeKind() + " after " + watch.foe.getTarget());
            }
            return none(wrong, "those hurt", FoeWatch.all().size());
        });
        serverCheck(1, "(nothing to do with them whatever they do)", player -> {
            FoesTests.set(all -> others(away(all), "IGNORES"));
            FoeWatch.all().forEach(watch -> watch.hits.clear());
            return true;
        });
        fast();
        serverUntil(1200, "(...left)", player -> FoeWatch.all().getFirst().ticks >= 2500);
        slow();
        serverCheck(1, "...not a hit", player -> {
            List<String> wrong = new ArrayList<>();
            for (FoeWatch watch : FoeWatch.all()) {
                if (!watch.hits.isEmpty() || watch.foe.getTarget() != null) wrong.add(watch.foe.foeKind() + ": " + watch.hits.size() + " hits");
            }
            int of = FoeWatch.all().size();
            FoeWatch.clear();
            FoesTests.asTheyCome();
            return none(wrong, "those with nothing to do with them", of);
        });
    }

    private static FoeSettings others(FoeSettings all, String are) {
        for (SomethingKind kind : SomethingKind.values()) all = all.with(FoeSettings.others(sheet(kind)), are);
        return all;
    }

    // ---------------------------------------------------------------- the fears, in their own places

    /** Someone with nobody behind it in a fear's arena, that stands there: what takes its health there; whole again after each tick. */
    private static final class Stood {
        static final Map<FearArena.Arena, Stood> ALL = new EnumMap<>(FearArena.Arena.class);
        private static boolean listening;

        record Took(int tick, double part, String by) {
        }

        /** The fear of spiders going up into the dark, and what after it. */
        record Gone(int tick, FearArena.Climb what) {
        }

        final TestPlayer who;
        final FearArena.Arena arena;
        final List<Took> took = new ArrayList<>();
        final List<Gone> climbs = new ArrayList<>();
        /** When a black hand had it, and when it let go (after {@link #holds}: pressed free). */
        final List<int[]> held = new ArrayList<>();
        int ticks, out, shielded;
        /** So long in a black hand before it is free of it (-1: never); whether its breath is given back to it. */
        int holds = 20;
        boolean breathes = true;
        private FearArena.Climb climb = FearArena.Climb.NONE;

        Stood(TestPlayer who, FearArena.Arena arena) {
            this.who = who;
            this.arena = arena;
            ALL.put(arena, this);
            if (!listening) {
                listening = true;
                NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.Post.class, event -> {
                    for (Stood one : ALL.values()) {
                        if (event.getEntity() == one.who) {
                            one.took.add(new Took(one.ticks, event.getNewDamage() / one.who.getMaxHealth(),
                                    event.getSource().getEntity() instanceof SomethingMob by ? by.kind().id : event.getSource().getMsgId()));
                        }
                    }
                });
                NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ServerTickEvent.Post.class, event -> ALL.values().forEach(Stood::tick));
            }
        }

        /** After each tick of the world, and of the arenas' fights. */
        private void tick() {
            if (arena == SPIDERS) {
                FearArena.Climb now = FearArena.climbing();
                if (now != climb) {
                    climbs.add(new Gone(ticks, now));
                    climb = now;
                }
                if (FearArena.shielded()) shielded++;
                if (now != FearArena.Climb.NONE || FearArena.shielded()) out++;
            }
            if (arena == DROWNING) {
                if (FearArena.grabbedTo(who) != null) {
                    if (held.isEmpty() || held.getLast()[1] >= 0) {
                        held.add(new int[]{ticks, -1});
                    } else if (holds >= 0 && ticks - held.getLast()[0] >= holds) {
                        FearArena.struggledFree(who);
                        held.getLast()[1] = ticks;
                    }
                }
                if (breathes) who.setAirSupply(who.getMaxAirSupply());
            }
            ticks++;
            who.setHealth(who.getMaxHealth());
            who.clearFire();
        }

        List<Took> by(String whom) {
            return took.stream().filter(one -> one.by.equals(whom)).toList();
        }

        void fresh() {
            took.clear();
            climbs.clear();
            held.clear();
            ticks = out = shielded = 0;
            climb = arena == SPIDERS ? FearArena.climbing() : FearArena.Climb.NONE;
        }

        /** All of them gone (and so, their fears and the fights). */
        static void leave() {
            ALL.clear();
            TestPlayers.removeAll();
        }

        @Nullable
        SomethingMob fear() {
            return who.serverLevel().getEntitiesOfClass(SomethingMob.class, new AABB(arena.x - 40, -64, -40, arena.x + 40, 320, 100),
                    m -> m.getTags().contains(FearArena.TAG)).stream().findFirst().orElse(null);
        }
    }

    private static Stood in(FearArena.Arena arena) {
        return Stood.ALL.get(arena);
    }

    /** An OMORI of that level with nobody behind it. */
    private static TestPlayer omori(ServerLevel level, Vec3 at, float yaw, int omoriLevel) {
        TestPlayer one = TestPlayers.put(level, at, yaw);
        ClassData data = new ClassData();
        data.setIdentifier(OmoriClassRules.OMORI);
        one.setData(ModAttachments.PLAYER_CLASS, data);
        one.setData(ModAttachments.OMORI_EXP, OmoriLevels.totalFor(omoriLevel));
        one.setData(ModAttachments.KNIFE, new KnifeData(KnifeKind.SHINY, false, 0, 0));
        one.setData(ModAttachments.EMOTION, Emotion.NEUTRAL);
        OmoriStatsApplier.apply(one, true);
        return one;
    }

    /** One of that level (0: one who is no OMORI) in each of those arenas, where its fight is, with that set: the fear shown, and after it. */
    private static void into(String how, UnaryOperator<FoeSettings> as, int omoriLevel, FearArena.Arena... arenas) {
        serverCheck(1, "(" + how + ": nobody in the fears' places)", player -> {
            Stood.leave();
            FoesTests.set(as);
            return true;
        });
        serverUntil(60, "(...their fights over)", player -> java.util.stream.Stream.of(arenas).noneMatch(FearArena::fighting));
        serverCheck(1, "(...in)", player -> {
            ServerLevel there = player.server.getLevel(FearArena.LEVEL);
            for (FearArena.Arena arena : arenas) {
                TestPlayer one = omoriLevel > 0 ? omori(there, arena.entry(), arena.entryYaw(), omoriLevel) : TestPlayers.put(there, arena.entry(), arena.entryYaw());
                FearArena.enter(one, arena);
                new Stood(one, arena);
            }
            return true;
        });
        serverCheck(10, "(...to where it shows itself)", player -> {
            for (FearArena.Arena arena : arenas) {
                TestPlayer one = in(arena).who;
                switch (arena) {
                    case HEIGHTS -> one.teleportTo(one.serverLevel(), arena.x + 0.5, FearArena.LANDING + 1, 51.5, 0, 0);
                    case SPIDERS -> one.teleportTo(one.serverLevel(), arena.x + 0.5, FearArena.SPIDERS_FLOOR + 1, FearArena.SPIDERS_HALF - 3.5, 180, 0);
                    default -> {
                    }
                }
            }
            return true;
        });
        step(1, () -> command("tick rate 100"));
        serverUntil(400, "...each of their fears shown, after it", player -> java.util.stream.Stream.of(arenas).allMatch(arena -> {
            SomethingMob fear = in(arena).fear();
            return fear != null && !fear.isNoAi() && fear.revealed() && !fear.isInvulnerable();
        }));
        slow();
        serverCheck(1, "(from here on)", player -> {
            for (FearArena.Arena arena : arenas) in(arena).fresh();
            return true;
        });
    }

    /** So many ticks go by, fast. */
    private static void left(FearArena.Arena arena, int ticks) {
        fast();
        serverUntil(2400, "(...left for " + ticks + " ticks)", player -> in(arena).ticks >= ticks);
        slow();
    }

    /** What takes their HEART there a second beside what one is told; what part of the time the fear of spiders can be got at. */
    private static void arenas() {
        section("foes.something_arenas");
        begin();
        int long_ = 9000;
        for (FearArena.Arena arena : FearArena.Arena.values()) {
            int level = arena.kind.mostLevel();
            into("an OMORI of level " + level + " before " + arena.kind, all -> all, level, arena);
            left(arena, long_);
            serverCheck(1, arena.id() + ": what one told of a fight takes standing there, a second, beside what goes there (balance/FoeDuel)", player -> {
                Stood stood = in(arena);
                Map<String, double[]> by = new TreeMap<>();
                stood.took.forEach(one -> {
                    double[] sum = by.computeIfAbsent(one.by, b -> new double[2]);
                    sum[0]++;
                    sum[1] += one.part;
                });
                by.forEach((whom, sum) -> LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] ARENA;%s;%s;%.0f hits;%.4f each;%.5f a second", arena.id(), whom, sum[0], sum[1] / sum[0],
                        sum[1] / stood.ticks * 20)));
                double took = stood.took.stream().mapToDouble(Stood.Took::part).sum() / stood.ticks * 20;
                double told = FoeDuel.takes(FoeSettings.AS_IT_COMES, sheet(arena.kind), FoePlace.FEARS, level, 1, new FoeDuel.Rival(level, null, 0), 300);
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TOLD;%s;%d;%.4f of the HEART a second;%.4f in the game;x%.2f;out of reach %.2f of the time;at %s", sheet(arena.kind).id, level, told,
                        took, told / took, stood.out / (double) stood.ticks, stood.who.position()));
                return told / took < 1.7 && told / took > 0.6;
            });
        }
        serverCheck(1, "(nobody in them)", player -> {
            Stood.leave();
            return true;
        });
    }

    private static boolean sameLevel(FearArena.Arena arena, int level) {
        SomethingMob fear = in(arena).fear();
        LOGGER.info("[OMORITEST] {} of level {}", fear.kind(), fear.omoriLevel());
        return fear.omoriLevel() == level;
    }

    /** Fallen into the dark: what it took (of its health: of an OMORI's, a fifth more or less each time), whether AFRAID (an OMORI never is). */
    private static void falls(String how, UnaryOperator<FoeSettings> as, double takes, boolean afraid) {
        serverCheck(1, "(" + how + ": off the landing)", player -> {
            FoesTests.set(as);
            Stood stood = in(HEIGHTS);
            stood.fear().setNoAi(true);
            stood.took.clear();
            EmotionUtil.setAndSync(stood.who, Emotion.NEUTRAL);
            stood.who.invulnerableTime = 0;
            stood.who.teleportTo(stood.who.serverLevel(), HEIGHTS.x + 0.5, FearArena.FALLEN + 1, 30.5, 0, 0);
            return true;
        });
        serverUntil(60, "...back on the landing", player -> in(HEIGHTS).who.getY() > FearArena.LANDING);
        serverCheck(2, how + ": the fall takes as much as it is to, and no more", player -> {
            Stood stood = in(HEIGHTS);
            double took = stood.took.stream().mapToDouble(Stood.Took::part).sum();
            LOGGER.info("[OMORITEST] the fall, {}: {} ({}); {}", how, stood.took, takes, EmotionUtil.get(stood.who));
            return Math.abs(took - takes) < 0.21 * takes + 1e-4 && (EmotionUtil.get(stood.who) == Emotion.AFRAID) == afraid;
        });
    }

    private static void heights() {
        section("foes.something_heights");
        begin();
        into("level 50, the fear of heights", all -> all, 50, HEIGHTS);
        serverCheck(1, "as it comes: of its own most level at most", player -> sameLevel(HEIGHTS, 46));
        falls("as it comes", all -> all, 0.25, false);
        falls("THE FALL twice as hard", all -> all.with(sheet(DARK), SomethingSheets.DARK_FALL, FoeSkill.Knob.POWER, 2), 0.5, false);
        falls("its blows half as hard", all -> all.with(FoeSettings.of(sheet(DARK)), FoeStat.DAMAGE, 0.5), 0.125, false);
        falls("no FALL", all -> off(all, DARK, SomethingSheets.DARK_FALL), 0, false);
        int[] whole = {0};
        serverCheck(1, "(the landing as it is to stay, its HEART down to its last stage)", player -> {
            FoesTests.set(all -> off(all, DARK, SomethingSheets.DARK_CRUMBLES));
            SomethingMob fear = in(HEIGHTS).fear();
            whole[0] = arenaCount(in(HEIGHTS).who, HEIGHTS);
            fear.setHealth(fear.getMaxHealth() * 0.3F);
            return whole[0] > 0;
        });
        serverCheck(10, "...so it stays, whatever its stage", player -> {
            LOGGER.info("[OMORITEST] the landing, stage {}: {} blocks, it was {}", FearArena.phase(HEIGHTS), arenaCount(in(HEIGHTS).who, HEIGHTS), whole[0]);
            return FearArena.phase(HEIGHTS) == 3 && arenaCount(in(HEIGHTS).who, HEIGHTS) == whole[0];
        });
        into("level 50, its levels from 10 to 20", all -> all.with(FoeSettings.levels(sheet(DARK), FoePlace.FEARS), List.of(10, 20)), 50, HEIGHTS);
        serverCheck(1, "...of the most of those", player -> sameLevel(HEIGHTS, 20));
        into("level 12, its levels from 10 to 20", all -> all.with(FoeSettings.levels(sheet(DARK), FoePlace.FEARS), List.of(10, 20)), 12, HEIGHTS);
        serverCheck(1, "...of the OMORI's", player -> sameLevel(HEIGHTS, 12));
        into("one who is no OMORI", all -> all, 0, HEIGHTS);
        falls("one who is no OMORI, as it comes", all -> all, 0.25, true);
        falls("one who is no OMORI, hurt half as much", all -> all.with(FoeSettings.of(sheet(DARK)), FoeStat.OTHERS_DAMAGE, 0.5), 0.125, true);
        falls("one who is no OMORI, left alone", all -> all.with(FoeSettings.others(sheet(DARK)), "IGNORES"), 0, false);
        serverCheck(1, "(nobody there)", player -> {
            Stood.leave();
            FoesTests.asTheyCome();
            return true;
        });
    }

    /** From its coming down to its next going up, as it does with nothing in the way; what it has done up there. */
    private static List<Integer> gaps(Stood stood) {
        List<Integer> gaps = new ArrayList<>();
        int down = -1;
        for (Stood.Gone gone : stood.climbs) {
            if (gone.what == FearArena.Climb.NONE) {
                down = gone.tick;
            } else if (gone.what == FearArena.Climb.UP && down >= 0) {
                gaps.add(gone.tick - down);
            }
        }
        return gaps;
    }

    private static int times(Stood stood, FearArena.Climb what) {
        return (int) stood.climbs.stream().filter(gone -> gone.what == what).count();
    }

    /** With that set, it goes up into the dark so long after it is down (-1: it does not), and does that there. */
    private static void climbs(String how, UnaryOperator<FoeSettings> as, int after, int ticks, Predicate<Stood> and) {
        serverCheck(1, "(" + how + ")", player -> {
            FoesTests.set(as);
            fearSpidersGone(in(SPIDERS));
            return true;
        });
        // (Down from the one before this, if it was up.)
        serverUntil(300, "(...down on the floor)", player -> FearArena.climbing() == FearArena.Climb.NONE);
        serverCheck(1, "(from here on)", player -> {
            in(SPIDERS).fresh();
            return true;
        });
        left(SPIDERS, ticks);
        serverCheck(1, how + ": so it is", player -> {
            Stood stood = in(SPIDERS);
            List<Integer> gaps = gaps(stood);
            LOGGER.info("[OMORITEST] CLIMBS;{};{} ticks apart ({});AMBUSH {}, RAIN {}, DROP {};up {} of {} ticks", how, gaps, after, times(stood, FearArena.Climb.AMBUSH),
                    times(stood, FearArena.Climb.RAIN), times(stood, FearArena.Climb.DROP), stood.out, stood.ticks);
            return (after < 0 ? gaps.isEmpty() : !gaps.isEmpty() && gaps.stream().allMatch(gap -> Math.abs(gap - after) <= 1)) && and.test(stood);
        });
    }

    private static void fearSpidersGone(Stood stood) {
        fearSpiders(stood.who).forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** The lights on in the fear of spiders' room (its webs, more each stage, left out). */
    private static int lightsOn(ServerPlayer there) {
        int half = FearArena.SPIDERS_HALF, floor = FearArena.SPIDERS_FLOOR, on = 0;
        for (net.minecraft.core.BlockPos at : net.minecraft.core.BlockPos.betweenClosed(SPIDERS.x - half, floor + 1, -half, SPIDERS.x + half, floor + 6, half)) {
            if (there.serverLevel().getBlockState(at).is(net.minecraft.world.level.block.Blocks.LIGHT)) on++;
        }
        return on;
    }

    /** It comes down behind them: so long seen coming, so hard a blow. */
    private static void ambush(String how, UnaryOperator<FoeSettings> as, int seen, double takes) {
        serverCheck(1, "(" + how + ": up, to come down behind them)", player -> {
            FoesTests.set(as);
            Stood stood = in(SPIDERS);
            fearSpidersGone(stood);
            // (None of its turns in the way.)
            stood.fear().setNoAi(true);
            stood.who.teleportTo(stood.who.serverLevel(), SPIDERS.x + 0.5, FearArena.SPIDERS_FLOOR + 1, 0.5, 180, 0);
            EmotionUtil.setAndSync(stood.who, Emotion.NEUTRAL);
            stood.fresh();
            FearArena.climbNow(FearArena.AMBUSH);
            return true;
        });
        serverUntil(400, "...down", player -> times(in(SPIDERS), FearArena.Climb.NONE) > 0 && times(in(SPIDERS), FearArena.Climb.AMBUSH) > 0);
        serverCheck(1, how + ": seen coming as long as it is to be, and its blow", player -> {
            Stood stood = in(SPIDERS);
            int began = stood.climbs.stream().filter(gone -> gone.what == FearArena.Climb.AMBUSH).findFirst().orElseThrow().tick;
            LOGGER.info("[OMORITEST] AMBUSH;{};began {};{} (seen {}, takes {})", how, began, stood.took, seen, takes);
            return stood.took.size() == 1 && stood.took.getFirst().tick - began == seen && Math.abs(stood.took.getFirst().part / takes - 1) < 0.23;
        });
    }

    private static void spiders() {
        section("foes.something_spiders");
        begin();
        into("level 48, the fear of spiders", all -> all, 48, SPIDERS);
        ambush("as it comes", all -> all, SomethingSheets.WALLS_AMBUSH.warning(), SomethingSheets.WALLS_AMBUSH.share());
        ambush("its AMBUSH seen coming for twice as long, half as hard", all -> all.with(sheet(WALLS), SomethingSheets.WALLS_AMBUSH, FoeSkill.Knob.WARNING, 2)
                .with(sheet(WALLS), SomethingSheets.WALLS_AMBUSH, FoeSkill.Knob.POWER, 0.5), 2 * SomethingSheets.WALLS_AMBUSH.warning(), SomethingSheets.WALLS_AMBUSH.share() / 2);
        ambush("its AMBUSH seen coming for half as long", all -> all.with(sheet(WALLS), SomethingSheets.WALLS_AMBUSH, FoeSkill.Knob.WARNING, 0.5), SomethingSheets.WALLS_AMBUSH.warning() / 2,
                SomethingSheets.WALLS_AMBUSH.share());
        serverCheck(1, "(on its feet again)", player -> {
            in(SPIDERS).fear().setNoAi(false);
            return true;
        });
        climbs("as it comes, up into the dark 10 seconds after it is down", all -> all, FearArena.CLIMB_EVERY[0], 3000, stood -> times(stood, FearArena.Climb.DROP) > 0);
        climbs("its AMBUSH twice as often", all -> all.with(sheet(WALLS), SomethingSheets.WALLS_AMBUSH, FoeSkill.Knob.WAIT, 0.5), 150, 2000, stood -> true);
        climbs("nothing but AMBUSHES", all -> off(all, WALLS, SomethingSheets.WALLS_CLIMB, SomethingSheets.WALLS_SPIDERS), 3 * FearArena.CLIMB_EVERY[0], 2200, stood ->
                times(stood, FearArena.Climb.AMBUSH) >= 2 && times(stood, FearArena.Climb.RAIN) == 0 && times(stood, FearArena.Climb.DROP) == 0);
        climbs("none of the three", all -> off(all, WALLS, SomethingSheets.WALLS_CLIMB, SomethingSheets.WALLS_SPIDERS, SomethingSheets.WALLS_AMBUSH), -1, 1500, stood -> stood.climbs.isEmpty());
        // Its BABY SPIDERS: how many, and what their bites take.
        double[] bite = {0};
        for (boolean set : new boolean[]{false, true}) {
            serverUntil(300, "(...down on the floor)", player -> FearArena.climbing() == FearArena.Climb.NONE);
            serverCheck(1, set ? "(a rain of twice as many, biting twice as hard)" : "(a rain of its BABY SPIDERS, as it comes)", player -> {
                FoesTests.set(all -> off(!set ? all : all.with(sheet(WALLS), SomethingSheets.WALLS_SPIDERS, FoeSkill.Knob.MANY, 2)
                        .with(sheet(WALLS), SomethingSheets.WALLS_SPIDERS, FoeSkill.Knob.POWER, 2), WALLS, SomethingSheets.WALLS_CLIMB, SomethingSheets.WALLS_AMBUSH));
                fearSpidersGone(in(SPIDERS));
                in(SPIDERS).fresh();
                FearArena.climbNow(FearArena.RAIN);
                return true;
            });
            serverUntil(400, "...down after them", player -> times(in(SPIDERS), FearArena.Climb.DROP) > 0 && FearArena.climbing() == FearArena.Climb.NONE);
            serverCheck(1, set ? "...twice as many" : "...as many as at its first stage", player -> {
                int there = fearSpiders(in(SPIDERS).who).size();
                LOGGER.info("[OMORITEST] BABY SPIDERS: {}, of level {}", there, fearSpiders(in(SPIDERS).who).stream().map(SomethingMob::omoriLevel).distinct().toList());
                in(SPIDERS).fear().setNoAi(true);
                in(SPIDERS).fresh();
                return there == FearArena.RAIN_SPIDERS[0] * (set ? 2 : 1);
            });
            left(SPIDERS, 2500);
            serverCheck(1, set ? "...their bites twice as hard" : "...and they bite", player -> {
                List<Stood.Took> bites = in(SPIDERS).by(SomethingKind.BABY_SPIDER.id);
                // (Two at once: of the second, what it is harder than the first. So the whole ones only.)
                double each = bites.stream().mapToDouble(Stood.Took::part).filter(part -> part > (set ? 0.09 : 0.045)).average().orElse(0);
                LOGGER.info("[OMORITEST] {} bites, {} each (it was {})", bites.size(), each, bite[0]);
                in(SPIDERS).fear().setNoAi(false);
                if (!set) {
                    bite[0] = each;
                    return Math.abs(each / SomethingKind.BABY_SPIDER.share() - 1) < 0.15;
                }
                return Math.abs(each / bite[0] - 2) < 0.25;
            });
        }
        // Its stages: untouchable for a while, and up into the dark at once; at the last, the lights out.
        serverCheck(1, "(its second stage, as it comes)", player -> {
            FoesTests.asTheyCome();
            fearSpidersGone(in(SPIDERS));
            return true;
        });
        serverUntil(300, "(...down on the floor)", player -> FearArena.climbing() == FearArena.Climb.NONE);
        serverCheck(1, "(...its HEART at the threshold)", player -> {
            in(SPIDERS).fresh();
            in(SPIDERS).fear().setHealth(in(SPIDERS).fear().getMaxHealth() * 0.6F);
            return true;
        });
        // (By the ticks that go by there, not the client's: a busy PC.)
        serverUntil(600, "(...four seconds)", player -> in(SPIDERS).ticks >= FearArena.PHASE_SHIELD + 20);
        serverCheck(1, "...untouchable for three seconds, up into the dark at once", player -> {
            LOGGER.info("[OMORITEST] stage {}: untouchable {} ticks, {}", FearArena.phase(SPIDERS), in(SPIDERS).shielded, in(SPIDERS).climbs);
            return Math.abs(in(SPIDERS).shielded - FearArena.PHASE_SHIELD) <= 1 && in(SPIDERS).climbs.getFirst().what == FearArena.Climb.UP && in(SPIDERS).climbs.getFirst().tick <= 1;
        });
        serverCheck(1, "(half as long untouchable; the lights as they are)", player -> {
            FoesTests.set(all -> off(all.with(sheet(WALLS), SomethingSheets.WALLS_SHIELD, FoeSkill.Knob.LASTS, 0.5), WALLS, SomethingSheets.WALLS_LIGHTS));
            return true;
        });
        serverUntil(300, "(...down on the floor)", player -> FearArena.climbing() == FearArena.Climb.NONE);
        int[] lights = {0};
        serverCheck(1, "(...its last stage)", player -> {
            in(SPIDERS).fresh();
            lights[0] = lightsOn(in(SPIDERS).who);
            in(SPIDERS).fear().setHealth(in(SPIDERS).fear().getMaxHealth() * 0.3F);
            return lights[0] > 0;
        });
        serverUntil(600, "(...three seconds)", player -> in(SPIDERS).ticks >= FearArena.PHASE_SHIELD);
        serverCheck(1, "...untouchable half as long; the lights still on, nothing over their eyes", player -> {
            LOGGER.info("[OMORITEST] stage {}: untouchable {} ticks; lights {} (they were {}), dark {}", FearArena.phase(SPIDERS), in(SPIDERS).shielded,
                    lightsOn(in(SPIDERS).who), lights[0], in(SPIDERS).who.hasEffect(MobEffects.DARKNESS));
            return FearArena.phase(SPIDERS) == 3 && Math.abs(in(SPIDERS).shielded - FearArena.PHASE_SHIELD / 2) <= 1 && lightsOn(in(SPIDERS).who) == lights[0]
                    && !in(SPIDERS).who.hasEffect(MobEffects.DARKNESS);
        });
        into("level 48, never untouchable, never up", all -> off(all, WALLS, SomethingSheets.WALLS_SHIELD, SomethingSheets.WALLS_CLIMB, SomethingSheets.WALLS_SPIDERS, SomethingSheets.WALLS_AMBUSH), 48,
                SPIDERS);
        serverCheck(1, "(its second stage)", player -> {
            in(SPIDERS).fear().setHealth(in(SPIDERS).fear().getMaxHealth() * 0.6F);
            return true;
        });
        serverCheck(40, "...on the floor, to be hurt", player -> in(SPIDERS).shielded == 0 && in(SPIDERS).climbs.isEmpty() && FearArena.phase(SPIDERS) == 2 && !in(SPIDERS).fear().isInvulnerable());
        serverCheck(1, "(nobody there)", player -> {
            Stood.leave();
            FoesTests.asTheyCome();
            return true;
        });
    }

    /** With that set, a black hand so long after the last let go (-1: none), and so much breath gone in 200 ticks. */
    private static void hands(String how, UnaryOperator<FoeSettings> as, int after, int ticks) {
        serverCheck(1, "(" + how + ")", player -> {
            FoesTests.set(as);
            return true;
        });
        // (The one that is to come by what was set before this.)
        serverUntil(600, "(...none holds them)", player -> FearArena.grabbedTo(in(DROWNING).who) == null && (after < 0 || in(DROWNING).held.stream().anyMatch(held -> held[1] >= 0)));
        serverCheck(1, "(from here on)", player -> {
            in(DROWNING).fresh();
            return true;
        });
        left(DROWNING, ticks);
        serverCheck(1, how + ": so they come", player -> {
            List<int[]> held = in(DROWNING).held;
            List<Integer> gaps = new ArrayList<>();
            for (int i = 1; i < held.size(); i++) gaps.add(held.get(i)[0] - held.get(i - 1)[1]);
            LOGGER.info("[OMORITEST] BLACK HANDS;{};{} of them;{} ticks from one to the next ({})", how, held.size(), gaps, after);
            return after < 0 ? held.isEmpty() : !gaps.isEmpty() && gaps.stream().allMatch(gap -> Math.abs(gap - after) <= 1);
        });
    }

    private static void breath(String how, UnaryOperator<FoeSettings> as, int goes) {
        int[] had = {0, 0};
        serverCheck(1, "(" + how + ": a whole breath)", player -> {
            FoesTests.set(all -> off(as.apply(all), WATER, SomethingSheets.WATER_HAND));
            Stood stood = in(DROWNING);
            stood.breathes = false;
            stood.who.setAirSupply(stood.who.getMaxAirSupply());
            had[0] = stood.who.getAirSupply();
            had[1] = stood.ticks;
            return stood.who.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
        });
        serverCheck(100, how + ": so it goes", player -> {
            Stood stood = in(DROWNING);
            int ticks = stood.ticks - had[1], lost = had[0] - stood.who.getAirSupply();
            double meant = goes * ticks / 100.0;
            LOGGER.info("[OMORITEST] BREATH;{};{} gone in {} ticks ({})", how, lost, ticks, meant);
            stood.breathes = true;
            return Math.abs(lost - meant) <= 2;
        });
    }

    private static void drowning() {
        section("foes.something_drowning");
        begin();
        into("level 50, the fear of drowning", all -> all, 50, DROWNING);
        hands("as it comes, a black hand 13 seconds after the last let go", all -> all, FearArena.GRAB_EVERY[0], 1200);
        hands("its black hands twice as often", all -> all.with(sheet(WATER), SomethingSheets.WATER_HAND, FoeSkill.Knob.WAIT, 0.5), FearArena.GRAB_EVERY[0] / 2, 800);
        hands("no black hands", all -> off(all, WATER, SomethingSheets.WATER_HAND), -1, 900);
        // (4 a second at its first stage.)
        breath("their breath, as it comes", all -> all, 20);
        breath("their breath going half as fast", all -> all.with(sheet(WATER), SomethingSheets.WATER_BREATH, FoeSkill.Knob.WAIT, 2), 10);
        breath("their breath going two and a half times as fast", all -> all.with(sheet(WATER), SomethingSheets.WATER_BREATH, FoeSkill.Knob.WAIT, 0.4), 50);
        breath("no breath of theirs going", all -> off(all, WATER, SomethingSheets.WATER_BREATH), 0);
        into("one who is no OMORI, left alone in the water", all -> all.with(FoeSettings.others(sheet(WATER)), "IGNORES"), 0, DROWNING);
        serverCheck(1, "(their breath their own)", player -> {
            in(DROWNING).breathes = true;
            return true;
        });
        left(DROWNING, 900);
        serverCheck(1, "...no hand, no blow", player -> {
            LOGGER.info("[OMORITEST] left alone in the water: {} {}", in(DROWNING).held.size(), in(DROWNING).took);
            return in(DROWNING).held.isEmpty() && in(DROWNING).took.isEmpty();
        });
        serverCheck(1, "(nobody there)", player -> {
            Stood.leave();
            FoesTests.asTheyCome();
            return true;
        });
    }

    // ---------------------------------------------------------------- their levels where they are met

    private static void levels(Minecraft mc) {
        section("foes.something_levels");
        begin();
        serverCheck(10, "in BLACK SPACE: of 40 as they come, of the level set, as often as set", player -> {
            ServerLevel level = player.serverLevel();
            List<String> wrong = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                int now = i;
                FoesTests.set(all -> now == 0 ? all : all.with(FoeSettings.levels(sheet(SomethingKind.MERCI), FoePlace.BLACK_SPACE), List.of(21, 21)).with(FoeSettings.levels(false), 3));
                for (SomethingKind kind : SequenceSomethings.KINDS) {
                    SomethingMob one = SequenceSomethings.come(level, kind, player.position().add(3, 0, 0));
                    int meant = now == 0 ? 40 : kind == SomethingKind.MERCI ? 24 : 43;
                    if (one == null || one.omoriLevel() != meant || one.heartTimes() != SequenceSomethings.HEART_TIMES || one.shareMost() != SequenceSomethings.SHARE_MOST) {
                        wrong.add(kind + " " + (one == null ? "none" : one.omoriLevel() + " x" + one.heartTimes()));
                    }
                    if (one != null) one.discard();
                }
            }
            // (Only NANCI ever.)
            FoesTests.set(all -> {
                for (SomethingKind kind : SequenceSomethings.KINDS) {
                    if (kind != SomethingKind.NANCI) all = all.with(FoeSettings.of(sheet(kind)), FoeStat.OFTEN, 0);
                }
                return all;
            });
            for (int i = 0; i < 20; i++) {
                SomethingMob one = SequenceSomethings.comeAny(level, player.position().add(3, 0, 0));
                if (one == null || one.kind() != SomethingKind.NANCI) wrong.add("one of " + (one == null ? "none" : one.kind()));
                if (one != null) one.discard();
            }
            FoesTests.asTheyCome();
            return none(wrong, "in BLACK SPACE", 2 * SequenceSomethings.KINDS.length + 20);
        });
        serverCheck(1, "in PYREFLY FOREST: each of its own level, so many more, as far along the levels set; a BABY SPIDER of its bringer's", player -> {
            List<String> wrong = new ArrayList<>();
            int of = 0;
            for (ForestSomethings.Spot spot : ForestSomethings.SPOTS) {
                of++;
                int[] two = ForestSomethings.levels(spot.kind());
                FoesTests.asTheyCome();
                int comes = SomethingSheets.level(spot.kind(), FoePlace.PYREFLY_FOREST, spot.level());
                FoesTests.set(all -> all.with(FoeSettings.levels(false), 5));
                int more = SomethingSheets.level(spot.kind(), FoePlace.PYREFLY_FOREST, spot.level());
                FoesTests.set(all -> all.with(FoeSettings.levels(sheet(spot.kind()), FoePlace.PYREFLY_FOREST), List.of(30, 40)));
                int set = SomethingSheets.level(spot.kind(), FoePlace.PYREFLY_FOREST, spot.level());
                int meant = two[0] == two[1] ? 35 : spot.level() == two[0] ? 30 : 40;
                if (comes != spot.level() || more != comes + 5 || set != meant) wrong.add(spot.id() + ": " + comes + ", " + more + ", " + set + " (" + meant + ")");
            }
            FoesTests.asTheyCome();
            int as = SomethingSheets.brought(44);
            FoesTests.set(all -> all.with(FoeSettings.levels(sheet(SomethingKind.BABY_SPIDER), FoePlace.CALLED), List.of(10, 12)));
            if (as != 44 || SomethingSheets.brought(44) != 12) wrong.add("a BABY SPIDER: " + as + ", " + SomethingSheets.brought(44));
            FoesTests.asTheyCome();
            return none(wrong, "in PYREFLY FOREST", of);
        });
        // One of them there, for good: its HEART, its level, what it gives; not one of a kind that never comes out.
        ForestSomethings.Spot first = ForestSomethings.SPOTS.getFirst();
        Function<ServerPlayer, SomethingMob> its = player -> player.serverLevel().getEntitiesOfClass(SomethingMob.class, player.getBoundingBox().inflate(100),
                m -> m.isAlive() && first.equals(ForestSomethings.of(m))).stream().findFirst().orElse(null);
        commands(1, "vastforest unlock all", "fear @s spiders overcome", "mari reset");
        serverCheck(1, "(none of them yet; its kind never to come out)", player -> {
            ForestSomethings.resetForTests(player.server);
            FoesTests.set(all -> all.with(FoeSettings.of(sheet(first.kind())), FoeStat.OFTEN, 0));
            return true;
        });
        commands(1, forestTp(first.map(), first.tx() + 3.5F, first.ty() + 0.5F, 1 + 2 * Headspace.map(first.map()).level(first.tx() + 3, first.ty()) + 1, 90, 15));
        serverCheck(80, "in PYREFLY FOREST itself: never to come out, it does not", player -> its.apply(player) == null);
        serverCheck(1, "(to come out again, of levels 30 to 40, giving twice as much)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.levels(sheet(first.kind()), FoePlace.PYREFLY_FOREST), List.of(30, 40)).with(FoeSettings.of(sheet(first.kind())), FoeStat.EXP, 2)
                    .with(FoeSettings.of(sheet(first.kind())), FoeStat.CLAMS, 3));
            return true;
        });
        serverUntil(120, "...there, of the level set, giving as much as set", player -> {
            SomethingMob one = its.apply(player);
            if (one == null) return false;
            int[] gives = ForestSomethings.gives();
            LOGGER.info("[OMORITEST] {} of level {}, x{} of its HEART, gives {} and {} ({} and {} as it comes)", one.kind(), one.omoriLevel(), one.heartTimes(), one.expGiven(), one.clamsGiven(),
                    gives[0], gives[1]);
            return one.omoriLevel() == SomethingSheets.level(first.kind(), FoePlace.PYREFLY_FOREST, first.level()) && one.omoriLevel() >= 30 && one.heartTimes() == ForestSomethings.HEART_TIMES
                    && one.expGiven() == 2 * gives[0] && one.clamsGiven() == 3 * gives[1];
        });
        serverCheck(1, "(gone)", player -> {
            ForestSomethings.resetForTests(player.server);
            FoesTests.asTheyCome();
            return true;
        });
        // Down in the DEEP WELL.
        commands(40, "execute in omori:deep_well run tp @s 400 60 400 180 10");
        serverCheck(1, "in the DEEP WELL: of 33 to 38 as they come; of the level set, and never the one that is not to", player -> {
            List<String> wrong = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                int now = i;
                FoesTests.set(all -> now < 6 ? all : all.with(FoeSettings.levels(sheet(SomethingKind.MERCI), FoePlace.DEEP_WELL), List.of(7, 7))
                        .with(FoeSettings.of(sheet(SomethingKind.LILLI)), FoeStat.OFTEN, 0));
                player.serverLevel().getEntitiesOfClass(SomethingMob.class, player.getBoundingBox().inflate(160)).forEach(net.minecraft.world.entity.Entity::discard);
                SomethingMob one = null;
                for (int tries = 0; tries < 30 && one == null; tries++) one = DeepWellSpawner.abyssNear(player.serverLevel(), player, player.getRandom());
                if (one == null) {
                    wrong.add("none");
                } else if (now < 6 ? one.omoriLevel() < DeepWellSpawner.ABYSS_FEWEST || one.omoriLevel() > DeepWellSpawner.ABYSS_MOST : one.omoriLevel() != 7 || one.kind() != SomethingKind.MERCI) {
                    wrong.add(one.kind() + " of " + one.omoriLevel());
                }
                if (one != null) one.discard();
            }
            FoesTests.asTheyCome();
            return none(wrong, "in the DEEP WELL", 12);
        });
        // One that a fear took from the world one plays in: of the levels set for those.
        commands(1, "omoriexp @s level 50", "gamemode survival", "effect clear @s", "fear @s heights afraid world", "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0");
        // (Out there again first: what is not loaded cannot be filled.)
        commands(30, "fill 1038 -61 998 1052 -52 1012 minecraft:stone", "fill 1039 -60 999 1051 -53 1011 minecraft:air", "tp @s 1044.5 -60 1004.5 0 0");
        serverCheck(20, "(in the dark out there, all but taken; its levels out there from 5 to 6)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.levels(sheet(DARK), FoePlace.OVERWORLD), List.of(5, 6)));
            Headspace.setOvercomeElsewhere(player, HsFear.Kind.HEIGHTS, false);
            WorldFears.forgive(player);
            WorldFears.holdForTests = false;
            WorldFears.setForTests(player, HsFear.Kind.HEIGHTS, 0.98F);
            return true;
        });
        serverUntil(200, "...taken by the dark", WorldFears::taking);
        checkOnceIn(FearArena.LEVEL, 60, "...in the fear's place", () -> true);
        serverCheck(1, "(down where it shows itself)", player -> {
            player.teleportTo(HEIGHTS.x + 0.5, FearArena.LANDING + 1, 51.5);
            return true;
        });
        serverUntil(300, "...of the levels set for out there", player -> {
            SomethingMob fear = fearOf(player, HEIGHTS);
            if (fear != null && fear.omoriLevel() != 6 && fear.tickCount % 60 == 1) LOGGER.info("[OMORITEST] a fear of level {} out there", fear.omoriLevel());
            return fear != null && fear.omoriLevel() == 6;
        });
        serverCheck(1, "(the fear gone, back out)", player -> {
            FoesTests.asTheyCome();
            WorldFears.holdForTests = true;
            return true;
        });
        commands(1, "gamemode creative", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "fear @s heights overcome world");
        checkOnceIn(Level.OVERWORLD, 20, "(out again)", () -> !FearArena.fighting(HEIGHTS));
    }

    // ---------------------------------------------------------------- what is seen of it

    private static void pictures(Minecraft mc) {
        section("foes.something_seen");
        begin();
        SomethingMob[] cindi = {null};
        serverCheck(20, "(CINDI before OMORI)", player -> {
            FoesTests.asTheyCome();
            cindi[0] = (SomethingMob) FoeWatch.type(player.serverLevel(), SomethingKind.CINDI).create(player.serverLevel());
            cindi[0].moveTo(1004.5, -60, 1000.5, 90, 0);
            cindi[0].setNoAi(true);
            cindi[0].setOmoriLevel(40);
            player.serverLevel().addFreshEntity(cindi[0]);
            player.teleportTo(player.serverLevel(), 1000.5, -60, 1000.5, -90, 0);
            return true;
        });
        step(5, () -> mc.options.hideGui = true);
        // Its BLOW's picture: its blow's frame at its blow, however long it is seen coming.
        int strikes = SomethingKind.CINDI.strikesAt(SomethingSkill.ATTACK);
        for (double times : new double[]{1, 2, 0.5}) {
            int set = (int) Math.round(strikes * times);
            int[] frames = new int[120];
            serverCheck(20, "(its BLOW seen coming for x" + times + ")", player -> {
                FoesTests.set(all -> all.with(FoeSettings.of(sheet(SomethingKind.CINDI)), FoeStat.WARNINGS, times));
                cindi[0].act(SomethingSkill.ATTACK, player);
                return true;
            });
            for (int i = 0; i < set + 6; i++) {
                int at = i;
                step(1, () -> {
                    frames[at] = SkillAnimations.frameForTests("something/144");
                    if (at == set / 2 || at == set) screenshot("omoritest_foes_cindi_x" + times + "_" + at + ".png");
                });
            }
            step(1, () -> {
                int first = -1;
                for (int i = 0; i < set + 6 && first < 0; i++) {
                    if (frames[i] >= 11) first = i;
                }
                LOGGER.info("[OMORITEST] SEEN;x{};its blow at {};frames {}", times, set, java.util.Arrays.toString(java.util.Arrays.copyOf(frames, set + 6)));
                // (A tick or two for the word of it to come from the server.)
                check("its BLOW seen coming for x" + times + ": the frame of its blow as it comes", first >= set - 2 && first <= set + 3);
            });
        }
        serverCheck(1, "(CINDI gone)", player -> {
            cindi[0].discard();
            FoesTests.asTheyCome();
            return true;
        });
        // A black hand's keys: as it comes, and with so many that they go on by rows.
        step(1, () -> mc.options.hideGui = false);
        step(0, () -> FearArena.grabsForTests(false));
        commands(1, "omoriexp @s level 50", "fear @s drowning face");
        checkOnceIn(FearArena.LEVEL, 80, "(in the fear of drowning's water)", () -> true);
        for (double times : new double[]{1, 4}) {
            serverCheck(20, "(a black hand that holds them x" + times + ")", player -> {
                FoesTests.set(all -> all.with(sheet(WATER), SomethingSheets.WATER_HAND, FoeSkill.Knob.LASTS, times));
                FearArena.grabSoon();
                return fearOf(player, DROWNING) != null;
            });
            until(60, "...its keys on the screen", () -> FearStruggleScreen.open() != null);
            step(6, () -> {
                int keys = FearStruggleScreen.open() == null ? 0 : FearStruggleScreen.open().keys().length() / 2;
                LOGGER.info("[OMORITEST] KEYS;x{};{} letters", times, keys);
                check("...so many of them", keys == Math.round(FearArena.GRAB_KEYS[0] * times));
                screenshot("omoritest_foes_keys_x" + times + "_0.png");
            });
            if (times > 1) {
                step(1, () -> press(11));
                step(3, () -> screenshot("omoritest_foes_keys_x" + times + "_11.png"));
                step(1, () -> press(10));
                step(3, () -> screenshot("omoritest_foes_keys_x" + times + "_21.png"));
            }
            step(1, () -> press(100));
            until(10, "...all of them pressed: gone", () -> FearStruggleScreen.open() == null);
            serverCheck(5, "...free of it", player -> FearArena.grabbedTo(player) == null);
        }
        serverCheck(1, "(as they come again)", player -> {
            FoesTests.asTheyCome();
            return true;
        });
        step(0, () -> FearArena.grabsForTests(true));
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        checkOnceIn(Level.OVERWORLD, 20, "(out of it)", () -> true);
    }

    /** So many of the black hand's keys more, in turn. */
    private static void press(int many) {
        FearStruggleScreen screen = FearStruggleScreen.open();
        for (int i = 0; screen != null && i < many && screen.done() < screen.keys().length(); i++) {
            screen.charTyped(screen.keys().charAt(screen.done()), 0);
        }
    }
}
