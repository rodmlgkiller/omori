package com.omori.omoritest;

import com.omori.omorimod.balance.FoeDuel;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.client.melon.MelonClient;
import com.omori.omorimod.crawler.CrawlerFight;
import com.omori.omorimod.crawler.CrawlerKind;
import com.omori.omorimod.crawler.KingCrawler;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.faceless.FacelessKind;
import com.omori.omorimod.faceless.FacelessMob;
import com.omori.omorimod.faceless.MeatRoom;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.BlackSpaceSheets;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Pace;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.melon.boss.MelonArm;
import com.omori.omorimod.melon.boss.MelonFight;
import com.omori.omorimod.melon.boss.MelonKind;
import com.omori.omorimod.melon.boss.MelonMimic;
import com.omori.omorimod.melon.boss.MelonShot;
import com.omori.omorimod.spider.SmallSpider;
import com.omori.omorimod.spider.SpiderNest;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The settings of BLACK SPACE's own enemies (foe/book/BlackSpaceSheets): the faceless ones, the small spiders, KING CRAWLER and
 * MELON MIMIC, each where it is met, with whoever stands there and does nothing (a Fighter: the test's own player only looks on).
 * As they come, what their sheets say of them; with something set, that, and nothing else.
 */
final class FoesBlackSpaceTests {

    private FoesBlackSpaceTests() {
    }

    /**
     * What hit whoever stands there: when (ticks since it is watched), what part of its whole health it took, what with, how far into
     * that (ticks) and whether that was {@code seen} from its start; and what it takes by itself, {@code blow}: in Minecraft's flash
     * of another it takes only what it is more than that one, and of an OMORI the least it may (stats/OmoriCombat).
     */
    private record Hit(int tick, double took, String with, int into, boolean seen, double blow) {
    }

    /** What the one that is watched did, from when till when; {@code whole}: all of it seen. */
    private record Did(String act, int from, int till, boolean whole) {
        int lasted() {
            return till - from;
        }
    }

    /** The picture of it (the client's own of it) as one of its blows landed: how far into what it did it was drawn. */
    private record Drawn(Hit hit, float age) {
    }

    private static final List<Hit> HITS = new ArrayList<>();
    private static final List<Did> DID = new ArrayList<>();
    private static final List<Drawn> DRAWN = Collections.synchronizedList(new ArrayList<>());
    /** ...and the furthest into each thing it did that it was drawn. */
    private static final Map<String, Float> FURTHEST = new ConcurrentHashMap<>();
    /** Whoever stands there; who is watched, and what it is at. */
    @Nullable
    private static Fighter on;
    @Nullable
    private static volatile OmoriFoe foe;
    private static Supplier<? extends Enum<?>> act = () -> null;
    private static String at = "";
    private static int since, ticks;
    private static boolean listening, whole;
    /** What the last of its blows was, the flash of which another may land in. */
    private static double last;
    /** How far into what it does one of them is drawn (client), and what that is. */
    @Nullable
    private static volatile Function<Entity, Float> age;
    private static volatile Function<Entity, Enum<?>> does = one -> null;
    /** Each tick of the game's, besides. */
    private static Runnable also = () -> {
    };

    private static void listen() {
        if (listening) {
            return;
        }
        listening = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.Post.class, event -> {
            if (on == null || event.getEntity() != on || event.getSource().getEntity() != foe || foe == null) {
                return;
            }
            Entity with = event.getSource().getDirectEntity();
            double took = event.getNewDamage() / on.getMaxHealth();
            boolean flash = on.invulnerableTime < 20, begun = !act.get().name().equals(at);
            last = flash ? last + took : took;
            // (Of what it shoots: how long that has been on its way. Of what it has begun in this very tick: none of it yet.)
            Hit hit = with instanceof MelonShot shot ? new Hit(ticks + 1, took, shot.kind().name(), shot.tickCount, true, flash && JuiceUtil.isOmori(on) ? last / 0.8 : last)
                    : new Hit(ticks + 1, took, act.get().name(), begun ? 0 : ticks + 1 - since, begun || whole, flash && JuiceUtil.isOmori(on) ? last / 0.8 : last);
            HITS.add(hit);
            Function<Entity, Float> how = age;
            int id = foe.getId();
            if (how != null && !(with instanceof MelonShot)) {
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    Entity there = mc.level == null ? null : mc.level.getEntity(id);
                    if (there != null) DRAWN.add(new Drawn(hit, how.apply(there)));
                });
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ServerTickEvent.Post.class, event -> {
            if (on == null) {
                return;
            }
            ticks++;
            on.setHealth(on.getMaxHealth());
            on.clearFire();
            if (foe != null && !act.get().name().equals(at)) {
                DID.add(new Did(at, since, ticks, whole));
                at = act.get().name();
                since = ticks;
                whole = true;
            }
            also.run();
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ClientTickEvent.Post.class, event -> {
            Minecraft mc = Minecraft.getInstance();
            OmoriFoe one = foe;
            Function<Entity, Float> how = age;
            Entity there = one == null || how == null || mc.level == null ? null : mc.level.getEntity(one.getId());
            if (there != null) {
                FURTHEST.merge(does.apply(there).name(), how.apply(there), Math::max);
            }
        });
    }

    /** Watched from now, as it comes there. */
    private static void watch(OmoriFoe one, Supplier<? extends Enum<?>> does) {
        foe = one;
        act = does;
        anew();
        whole = true;
    }

    private static void anew() {
        HITS.clear();
        DID.clear();
        DRAWN.clear();
        FURTHEST.clear();
        ticks = since = 0;
        at = foe == null ? "" : act.get().name();
        whole = false;
    }

    // ---------------------------------------------------------------- what it did

    private static List<Hit> hits(String with) {
        return HITS.stream().filter(hit -> hit.with.equals(with)).toList();
    }

    /** Each time it did that, from so far on (ticks). */
    private static List<Did> did(String act, int after) {
        return DID.stream().filter(one -> one.act.equals(act) && one.whole && one.from >= after).toList();
    }

    private static List<Did> did(String act) {
        return did(act, 0);
    }

    /** What one of them takes by itself, on average. */
    private static double took(List<Hit> hits) {
        return hits.stream().mapToDouble(Hit::blow).average().orElse(-1);
    }

    private static double mean(List<Did> acts) {
        return acts.stream().mapToInt(Did::lasted).average().orElse(-1);
    }

    /** From one of them to the next (ticks), in the middle of them all. */
    private static double apart(List<Hit> hits) {
        List<Integer> gaps = new ArrayList<>();
        for (int i = 1; i < hits.size(); i++) {
            gaps.add(hits.get(i).tick - hits.get(i - 1).tick);
        }
        gaps.sort(null);
        return gaps.isEmpty() ? -1 : gaps.get(gaps.size() / 2);
    }

    private static int first() {
        return HITS.isEmpty() ? 0 : HITS.getFirst().tick;
    }

    /** Whether that is between those two: told either way. */
    private static boolean is(String what, double is, double least, double most) {
        boolean so = is >= least - 1e-6 && is <= most + 1e-6;
        LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] %s %s: %.3f (%.3f to %.3f)", so ? "so:" : "NOT SO:", what, is, least, most));
        return so;
    }

    private static boolean is(String what, double is, double as) {
        return is(what, is, as, as);
    }

    private static boolean is(String what, boolean so) {
        LOGGER.info("[OMORITEST] {} {}", so ? "so:" : "NOT SO:", what);
        return so;
    }

    /** Whether all of them lasted so long (ticks), there being some. */
    private static boolean lasted(String what, List<Did> all, int least, int most) {
        return is(what + ", the shortest of " + all.size(), all.stream().mapToInt(Did::lasted).min().orElse(-1), least, most)
                & is(what + ", the longest", all.stream().mapToInt(Did::lasted).max().orElse(-1), least, most);
    }

    private static boolean lasted(String what, List<Did> all, int ticks) {
        return lasted(what, all, ticks, ticks);
    }

    /** Whether all of them landed so far into what it did (ticks), there being some: of those it began while it was watched. */
    private static boolean into(String what, List<Hit> hits, int least, int most) {
        List<Hit> all = hits.stream().filter(Hit::seen).toList();
        return is(what + ", the soonest of " + all.size(), all.stream().mapToInt(Hit::into).min().orElse(-1), least, most)
                & is(what + ", the latest", all.stream().mapToInt(Hit::into).max().orElse(-1), least, most);
    }

    private static boolean into(String what, List<Hit> all, int ticks) {
        return into(what, all, ticks, ticks);
    }

    /** Whether they took that share on average (each a fifth more or less than the last, by chance: the fewer, the further off). */
    private static boolean takes(String what, List<Hit> all, double share) {
        double off = 0.02 + Math.min(0.2, 0.35 / Math.sqrt(Math.max(1, all.size())));
        return is(what + " takes, " + all.size() + " of them", took(all), share * (1 - off), share * (1 + off));
    }

    /** What it did and what that took, all of it: for the log. */
    private static void told(String how) {
        Map<String, List<Did>> acts = new LinkedHashMap<>();
        DID.stream().filter(Did::whole).forEach(one -> acts.computeIfAbsent(one.act, a -> new ArrayList<>()).add(one));
        acts.forEach((what, all) -> LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] DID;%s;%s;%d times;%.1f ticks each;one every %.1f", how, what, all.size(), mean(all), ticks / (double) all.size())));
        Map<String, List<Hit>> with = new LinkedHashMap<>();
        HITS.forEach(one -> with.computeIfAbsent(one.with, a -> new ArrayList<>()).add(one));
        with.forEach((what, all) -> LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] HIT;%s;%s;%d times;%.4f each;%d to %d ticks into it", how, what, all.size(), took(all),
                all.stream().mapToInt(Hit::into).min().orElse(0), all.stream().mapToInt(Hit::into).max().orElse(0))));
        LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] IN;%s;%d ticks;%.4f of the HEART a second", how, ticks, HITS.stream().mapToDouble(Hit::took).sum() / ticks * 20));
    }

    /** What is told of a fight with it (balance/FoeDuel) beside what it took of whoever stood there, a second, from its first hit on. */
    private static boolean toldAsItIs(String id, FoePlace place, int level, FoeSettings settings) {
        double told = FoeDuel.takes(settings, FoeBook.of(id), place, level, 1, new FoeDuel.Rival(level, null, 0), 60);
        double took = HITS.stream().mapToDouble(Hit::took).sum() / Math.max(1, ticks - first()) * 20;
        LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TOLD;%s;%d;%.4f of the HEART a second;%.4f in the game;x%.2f", id, level, told, took, told / took));
        return is("told of it, beside what it is", told / took, 0.6, 1.7);
    }

    // ---------------------------------------------------------------- there

    /** There, looking on. */
    private static void enter(int sequence) {
        ZoneTests.enter(sequence);
        commands(1, "gamemode spectator", "difficulty normal");
        serverCheck(1, "(nothing set)", player -> {
            FoesTests.asTheyCome();
            listen();
            return true;
        });
    }

    /** Whoever stands there from now: an OMORI of that level, or (0) a player who is none, with nothing on. */
    private static void stands(ServerPlayer player, Vec3 at, int omoriLevel) {
        gone();
        comes(player, at, omoriLevel);
    }

    /** ...another, who is watched being the same. */
    private static void comes(ServerPlayer player, Vec3 at, int omoriLevel) {
        if (on != null) {
            TestPlayers.leave(on);
        }
        on = omoriLevel > 0 ? Fighter.omori(player.serverLevel(), at, 0, omoriLevel, KnifeKind.SHINY) : Fighter.player(player.serverLevel(), at, 0, BalanceTests.LEATHER);
        if (omoriLevel == 0) {
            on.getInventory().clearContent();
        }
        on.whole();
        // (Seen by the test's own from near.)
        player.connection.teleport(at.x + 4, at.y + 4, at.z + 6, 150, 30);
    }

    private static void gone() {
        if (on != null) {
            TestPlayers.leave(on);
        }
        on = null;
        foe = null;
        age = null;
        also = () -> {
        };
    }

    /** Left to it till that is so, as fast as it goes. */
    private static void left(int seconds, String what, Predicate<ServerPlayer> till) {
        step(1, () -> command("tick rate 300"));
        serverUntil(20 * seconds, what, till);
        step(1, () -> command("tick rate 20"));
    }

    /** ...till it has been watched for so many ticks. */
    private static void left(int forTicks) {
        left(60, "...left for " + forTicks + " ticks", player -> ticks >= forTicks);
    }

    private static void so(String what, Consumer<ServerPlayer> is) {
        serverCheck(1, "(" + what + ")", player -> {
            is.accept(player);
            return true;
        });
    }

    private static UnaryOperator<FoeSettings> knob(String id, FoeSkill skill, FoeSkill.Knob knob, double times) {
        return all -> all.with(FoeBook.of(id), skill, knob, times);
    }

    private static UnaryOperator<FoeSettings> off(String id, FoeSkill... skills) {
        return all -> {
            for (FoeSkill skill : skills) all = all.with(FoeSettings.does(FoeBook.of(id), skill), false);
            return all;
        };
    }

    private static UnaryOperator<FoeSettings> stat(String id, FoeStat stat, double times) {
        return all -> all.with(FoeSettings.of(FoeBook.of(id)), stat, times);
    }

    private static UnaryOperator<FoeSettings> levels(String id, FoePlace place, int fewest, int most) {
        return all -> all.with(FoeSettings.levels(FoeBook.of(id), place), List.of(fewest, most));
    }

    private static UnaryOperator<FoeSettings> others(String id, String are) {
        return all -> all.with(FoeSettings.others(FoeBook.of(id)), are);
    }

    @SafeVarargs
    private static UnaryOperator<FoeSettings> both(UnaryOperator<FoeSettings>... changes) {
        return all -> {
            for (UnaryOperator<FoeSettings> change : changes) all = change.apply(all);
            return all;
        };
    }

    /** All of those set, and nothing else. */
    @SafeVarargs
    private static void set(UnaryOperator<FoeSettings>... changes) {
        FoesTests.set(both(changes));
    }

    // ---------------------------------------------------------------- its picture

    /**
     * Seen at its own pace: what {@code begins} has it do, all it has coming for so many times as long ({@code times}); as its blow
     * lands, its picture (the client's) is so far into it too. {@code comes}: so far into it its blow is, as it comes.
     */
    private static void pictured(String id, String what, double times, Function<Entity, Float> drawn, Function<Entity, Enum<?>> doing, Consumer<ServerPlayer> begins, Predicate<Hit> blow, int comes) {
        so(what + ", its warning x" + times + ": seen", player -> {
            set(stat(id, FoeStat.WARNINGS, times));
            begins.accept(player);
            age = drawn;
            does = doing;
            anew();
        });
        serverUntil(400, "...it lands", player -> DRAWN.stream().anyMatch(one -> blow.test(one.hit)));
        serverCheck(1, "...and its picture is there too", player -> {
            Drawn one = DRAWN.stream().filter(d -> blow.test(d.hit)).findFirst().orElseThrow();
            float as = Pace.age(one.hit.into, comes, (int) Math.round(comes * times));
            age = null;
            return is("drawn so far into it, " + one.hit.into + " ticks after it began", one.age, as - 1.5 - 2.5 / times, as + 1.5);
        });
    }

    private static Vec3 tile(int map, double tx, double ty) {
        return BlackSpace.tileCentre(map, new int[]{0, 0}).add(2 * tx, 0, 2 * ty);
    }

    static void sections(Minecraft mc) {
        faceless();
        horde();
        spiders();
        crawler();
        melon();
    }

    // ---------------------------------------------------------------- MEAT ROOM: one of them

    private static final String FACELESS = "faceless";
    private static final int[] HOLE = {16, 13};
    private static FacelessMob one;

    /** Only that one there from now, out of its hole; so long trembling at its edge as it comes (ticks). */
    private static void outOfItsHole(ServerPlayer player, int trembles) {
        MeatRoom.ones().forEach(Entity::discard);
        one = MeatRoom.come(player.serverLevel(), HOLE, trembles);
        watch(one, one::state);
    }

    /** One that has learnt to run, there for long enough to dive. */
    private static void runs(ServerPlayer player) {
        outOfItsHole(player, 0);
        also = () -> {
            if (one.state() == FacelessMob.State.WALK && !one.runs()) {
                one.learnForTests();
            }
        };
    }

    /** None of them there, and whoever stands there not just let go by one of them: spared for a while then (faceless/Grip). */
    private static void freed() {
        so("none of them there", player -> {
            MeatRoom.ones().forEach(Entity::discard);
            foe = null;
            anew();
        });
        left(80);
    }

    /** An OMORI (0: a player who is none) in MEAT ROOM, the survival on, none of them there nor coming. */
    private static void meatRoom(int omoriLevel) {
        so("nobody there", player -> {
            gone();
            MeatRoom.holdForTests = MeatRoom.blindForTests = MeatRoom.plainForTests = false;
            MeatRoom.noneForTests = true;
            MeatRoom.grabsForTests = 0;
            MeatRoom.speedForTests = 1;
        });
        serverUntil(20, "...nor any of them", player -> !MeatRoom.on());
        so("whoever stands there", player -> stands(player, tile(MeatRoom.MAP, 15, 18), omoriLevel));
        left(40, "the survival on", player -> MeatRoom.surviving());
        so("those there gone", player -> MeatRoom.ones().forEach(Entity::discard));
    }

    private static void meatRoomAsItWas() {
        so("as it was", player -> {
            FoesTests.asTheyCome();
            MeatRoom.ones().forEach(Entity::discard);
            MeatRoom.noneForTests = MeatRoom.plainForTests = false;
            MeatRoom.grabsForTests = -1;
            gone();
        });
    }

    private static void faceless() {
        FoeSkill blow = BlackSpaceSheets.FACELESS_BLOW, dive = BlackSpaceSheets.FACELESS_DIVE, pin = BlackSpaceSheets.FACELESS_PIN, climb = BlackSpaceSheets.FACELESS_CLIMB;
        section("foes.black_space.faceless");
        enter(11);
        meatRoom(35);
        so("one of them", player -> outOfItsHole(player, 10));
        left(1200);
        serverCheck(1, "as it comes: out of its hole, its blow, its waits, what it takes: as its sheet says", player -> {
            told(FACELESS);
            return lasted("it climbs out for", did("CLIMB"), FacelessMob.RISES + 10)
                    & into("its blow lands", hits("HIT"), blow.warning())
                    & lasted("its blow goes on for", did("HIT"), blow.busy())
                    & lasted("it waits for", did("WALK", first()), blow.least(), blow.most())
                    & takes("its blow", hits("HIT"), blow.share())
                    & toldAsItIs(FACELESS, FoePlace.MEAT_ROOM, 35, FoeSettings.AS_IT_COMES);
        });
        so("twice the waits, its warnings twice as long, half as much again", player -> {
            set(stat(FACELESS, FoeStat.WAITS, 2), stat(FACELESS, FoeStat.WARNINGS, 2), knob(FACELESS, blow, FoeSkill.Knob.POWER, 1.5));
            outOfItsHole(player, 10);
        });
        left(1600);
        serverCheck(1, "...so it is", player -> {
            told(FACELESS + " set");
            return lasted("it climbs out for", did("CLIMB"), 48) & into("its blow lands", hits("HIT"), 10) & lasted("its blow goes on for", did("HIT"), 17)
                    & lasted("it waits for", did("WALK", first()), 2 * blow.least(), 2 * blow.most()) & takes("its blow", hits("HIT"), 1.5 * blow.share());
        });
        so("its warnings half as long", player -> {
            set(stat(FACELESS, FoeStat.WARNINGS, 0.5));
            outOfItsHole(player, 10);
        });
        left(600);
        serverCheck(1, "...so it is", player -> lasted("it climbs out for", did("CLIMB"), 12) & into("its blow lands", hits("HIT"), 3) & takes("its blow", hits("HIT"), blow.share()));
        for (double times : new double[]{2, 0.5}) {
            pictured(FACELESS, "its blow", times, e -> ((FacelessMob) e).stateAge(0), e -> ((FacelessMob) e).state(), player -> outOfItsHole(player, 10), hit -> hit.with.equals("HIT"), blow.warning());
            serverCheck(1, "...and as it climbed out", player -> is("the furthest into it that it was drawn", FURTHEST.getOrDefault("CLIMB", -1F),
                    FacelessMob.RISES + 10 * times - 1.5 - 1 / times, FacelessMob.RISES + 10 * times + 1.5));
        }

        // The dive, and holding OMORI down.
        so("one that runs, as it comes", player -> {
            FoesTests.asTheyCome();
            runs(player);
        });
        left(500);
        serverCheck(1, "...it crouches, dives, and holds whoever it gets down, hitting", player -> {
            told(FACELESS + " diving");
            return lasted("it crouches for", did("CROUCH"), dive.warning()) & is("its dive gets them", hits("DIVE").size(), 1) & takes("that", hits("DIVE"), dive.share())
                    & is("it is on top of them", one.state() == FacelessMob.State.PIN) & is("a blow each", apart(hits("PIN")), pin.least()) & takes("each", hits("PIN"), pin.share());
        });
        freed();
        so("its dive seen coming for twice as long; on top of them twice as hard, half as often", player -> {
            set(knob(FACELESS, dive, FoeSkill.Knob.WARNING, 2), knob(FACELESS, pin, FoeSkill.Knob.POWER, 2), knob(FACELESS, pin, FoeSkill.Knob.WAIT, 2));
            runs(player);
        });
        left(900);
        serverCheck(1, "...so it is", player -> {
            told(FACELESS + " diving, set");
            return lasted("it crouches for", did("CROUCH"), 2 * dive.warning()) & is("a blow each", apart(hits("PIN")), 2 * pin.least()) & takes("each", hits("PIN"), 2 * pin.share());
        });
        freed();
        so("it does not hold anybody down", player -> {
            set(off(FACELESS, pin));
            runs(player);
        });
        left(600);
        serverCheck(1, "...it gets up, and hits them as the others", player -> {
            told(FACELESS + " holding nobody");
            return is("dives", hits("DIVE").size(), 1, 20) & is("none of them on top of them", did("PIN").isEmpty() && one.state() != FacelessMob.State.PIN) & is("blows", hits("HIT").size(), 2, 40);
        });
        so("it does not dive, nor wait at its hole", player -> {
            set(off(FACELESS, dive, climb));
            runs(player);
        });
        left(500);
        serverCheck(1, "...it walks up to them and hits", player -> lasted("it climbs out for", did("CLIMB"), 0, 2) & is("no dive", did("CROUCH").isEmpty() && hits("DIVE").isEmpty())
                & is("blows", hits("HIT").size(), 4, 40));

        // Whom it is after, of those who are no OMORI.
        meatRoom(0);
        so("a player who is none, as it comes", player -> outOfItsHole(player, 0));
        left(500);
        serverCheck(1, "...hit, three of their 20 at a time", player -> is("its blow takes of their 20", took(HITS) * 20, FacelessKind.ONE.minecraftDamage()));
        so("twice as hard on them", player -> {
            set(stat(FACELESS, FoeStat.OTHERS_DAMAGE, 2));
            outOfItsHole(player, 0);
        });
        left(400);
        serverCheck(1, "...so it is", player -> is("its blow takes of their 20", took(HITS) * 20, 2 * FacelessKind.ONE.minecraftDamage()));
        so("nothing to do with them", player -> {
            set(others(FACELESS, "IGNORES"));
            outOfItsHole(player, 0);
        });
        left(400);
        serverCheck(1, "...not a hit", player -> HITS.isEmpty() && one.getTarget() == null);
        so("nothing to do with them until they hit it", player -> {
            set(others(FACELESS, "DEFENDS"));
            outOfItsHole(player, 0);
        });
        left(400);
        serverCheck(1, "...not a hit", player -> {
            boolean none = HITS.isEmpty() && one.getTarget() == null;
            one.hurt(on.damageSources().playerAttack(on), 0.5F);
            return none;
        });
        left(900);
        serverCheck(1, "...hit, it is after them", player -> !HITS.isEmpty());
        meatRoomAsItWas();
    }

    // ---------------------------------------------------------------- MEAT ROOM: all of them

    private static final Set<Integer> SEEN = new HashSet<>();
    private static int most, posts;

    /** They come by themselves, from none, for so long (ticks): how many came, how many at most at once, how many went to shut a way. */
    private static void come(String what, UnaryOperator<FoeSettings> as, int forTicks, Predicate<ServerPlayer> is) {
        so(what, player -> {
            MeatRoom.ones().forEach(Entity::discard);
            FoesTests.set(as);
            SEEN.clear();
            most = posts = 0;
            foe = null;
            MeatRoom.noneForTests = false;
            also = () -> {
                MeatRoom.ones().forEach(each -> SEEN.add(each.getId()));
                most = Math.max(most, MeatRoom.many());
                posts = Math.max(posts, (int) MeatRoom.ones().stream().filter(each -> each.post() != null).count());
            };
            anew();
        });
        left(forTicks);
        serverCheck(1, "...so they do", player -> {
            LOGGER.info("[OMORITEST] {}: {} came in {} ticks, {} at once at most, {} where OMORI is heading", what, SEEN.size(), ticks, most, posts);
            MeatRoom.noneForTests = true;
            also = () -> {
            };
            return is.test(player);
        });
    }

    private static void horde() {
        FoeSkill horde = BlackSpaceSheets.FACELESS_HORDE, run = BlackSpaceSheets.FACELESS_RUN;
        section("foes.black_space.horde");
        enter(11);
        meatRoom(35);
        int[] came = {0};
        come("as they come", all -> all, 400, player -> {
            came[0] = SEEN.size();
            return came[0] >= 12 && posts > 0;
        });
        come("one a third as often", knob(FACELESS, horde, FoeSkill.Knob.WAIT, 3), 400, player -> SEEN.size() >= 3 && SEEN.size() <= came[0] * 0.5);
        come("a quarter as many", knob(FACELESS, horde, FoeSkill.Knob.MANY, 0.25), 800, player -> most == MeatRoom.MOST / 4);
        come("none", off(FACELESS, horde), 300, player -> SEEN.isEmpty());
        come("all of them straight for OMORI", off(FACELESS, BlackSpaceSheets.FACELESS_CORDON), 400, player -> SEEN.size() >= 12 && posts == 0);

        // Learning to run: how long after the last of them beaten.
        int[] when = {0, 0};
        for (double times : new double[]{1, 2, 0}) {
            so(times == 0 ? "none learns" : "they learn to run, x" + times, player -> {
                set(times == 0 ? off(FACELESS, run) : knob(FACELESS, run, FoeSkill.Knob.WAIT, times));
                when[0] = when[1] = 0;
                // (One beaten on its feet: from the start, as set.)
                MeatRoom.plainForTests = true;
                outOfItsHole(player, 0);
                also = () -> {
                    if (MeatRoom.plainForTests && one.state() == FacelessMob.State.WALK) {
                        one.hurt(on.damageSources().genericKill(), Float.MAX_VALUE);
                        MeatRoom.plainForTests = false;
                        one = MeatRoom.come(on.serverLevel(), HOLE, 0);
                        watch(one, one::state);
                    } else if (!MeatRoom.plainForTests && when[0] == 0 && one.state() == FacelessMob.State.WALK) {
                        when[0] = ticks;
                    } else if (!MeatRoom.plainForTests && when[1] == 0 && one.runs()) {
                        when[1] = ticks;
                    }
                };
            });
            left(20, "...left", player -> when[0] > 0 && ticks > when[0] + 350);
            serverCheck(1, "...so it is", player -> times == 0 ? !one.runs() : is("it learns", when[1] - when[0], MeatRoom.LEARNS * times - 3, MeatRoom.LEARNS * times + 3));
        }

        // A hand in a hole: whoever steps on one (the test's own).
        int[][] hole = {null};
        so("(in MEAT ROOM itself)", player -> {
            also = () -> {
            };
            hole[0] = MeatRoom.holes().stream().filter(h -> h[0] > 10 && h[0] < 20 && h[1] > 10 && h[1] < 20
                    && MeatRoom.holes().stream().noneMatch(o -> o[0] == h[0] && o[1] == h[1] + 1)).findFirst().orElseThrow();
        });
        commands(1, "gamemode survival");
        for (boolean takes : new boolean[]{false, true}) {
            so(takes ? "a hand in every hole" : "none in any", player -> {
                set(takes ? all -> all : off(FACELESS, BlackSpaceSheets.FACELESS_GRAB));
                MeatRoom.ones().forEach(Entity::discard);
                foe = null;
                MeatRoom.grabsForTests = 1;
                steps(player, hole[0][0], hole[0][1] + 1);
            });
            serverCheck(8, "...stepping on one", player -> {
                boolean none = MeatRoom.ones().isEmpty();
                steps(player, hole[0][0], hole[0][1]);
                return none;
            });
            serverCheck(8, takes ? "...held" : "...nothing", player -> MeatRoom.ones().stream().anyMatch(each -> each.state() == FacelessMob.State.GRAB) == takes);
        }
        so("(off it)", player -> {
            MeatRoom.grabsForTests = 0;
            MeatRoom.ones().forEach(Entity::discard);
        });
        commands(5, "gamemode spectator");

        // How long it has to be survived; what it gives; their level.
        so("a twentieth of the time to survive, twice the EXP, three times the CLAMS, of level 20", player -> {
            gone();
            set(knob(FACELESS, BlackSpaceSheets.FACELESS_SURVIVAL, FoeSkill.Knob.LASTS, 0.05), stat(FACELESS, FoeStat.EXP, 2), stat(FACELESS, FoeStat.CLAMS, 3),
                    levels(FACELESS, FoePlace.MEAT_ROOM, 20, 20));
        });
        serverUntil(20, "...from the start", player -> !MeatRoom.on());
        so("an OMORI", player -> {
            stands(player, tile(MeatRoom.MAP, 15, 18), 35);
            when[0] = when[1] = 0;
            also = () -> {
                if (when[0] == 0 && MeatRoom.surviving()) when[0] = ticks;
                if (when[1] == 0 && MeatRoom.survived()) when[1] = ticks;
            };
        });
        left(40, "...survived", player -> when[1] > 0);
        int[] had = {0, 0};
        serverCheck(1, "...so soon; one of them, of that level, beaten", player -> {
            outOfItsHole(player, 0);
            had[0] = OmoriExp.getTotal(on);
            had[1] = ClamsUtil.get(on);
            also = () -> {
                if (one.state() == FacelessMob.State.WALK && !one.isDeadOrDying()) beaten(one);
            };
            return is("survived in", when[1] - when[0], MeatRoom.LASTS * 0.05 - 2, MeatRoom.LASTS * 0.05 + 2) & is("its level", one.omoriLevel(), 20);
        });
        serverUntil(100, "...it leaves the BLACK KEY, and gives that", player -> DroppedKeys.at(on, MeatRoom.MAP) != null);
        serverCheck(1, "...twice and three times as much", player -> is("EXP", OmoriExp.getTotal(on) - had[0], 2 * FacelessKind.EXP, 2 * FacelessKind.EXP + 50)
                & is("CLAMS", ClamsUtil.get(on) - had[1], 3 * FacelessKind.CLAMS));
        so("no survival: the first of them beaten has it, and none of them comes but for that", player -> {
            gone();
            set(off(FACELESS, BlackSpaceSheets.FACELESS_SURVIVAL, horde));
        });
        serverUntil(20, "...from the start", player -> !MeatRoom.on());
        so("an OMORI", player -> {
            stands(player, tile(MeatRoom.MAP, 15, 18), 35);
            MeatRoom.noneForTests = false;
            most = 0;
        });
        left(40, "...begun, and survived at once", player -> MeatRoom.survived());
        so("the first ones gone", player -> {
            MeatRoom.ones().forEach(Entity::discard);
            also = () -> most = Math.max(most, MeatRoom.many());
            anew();
        });
        left(200);
        serverCheck(1, "...one comes, and no more", player -> is("at once", most, 1));
        meatRoomAsItWas();
    }

    private static void steps(ServerPlayer player, int tx, int ty) {
        Vec3 to = tile(MeatRoom.MAP, tx, ty);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.teleport(to.x, to.y, to.z, 180, 10);
        player.setHealth(player.getMaxHealth());
    }

    /** Beaten by whoever stands there, however often their blows MISS. */
    private static void beaten(OmoriFoe foe) {
        for (int i = 0; i < 60 && !foe.isDeadOrDying(); i++) {
            foe.invulnerableTime = 0;
            foe.hurt(on.damageSources().playerAttack(on), 1e6F);
        }
    }

    // ---------------------------------------------------------------- SPIDER

    private static final String SPIDER = "small_spider";
    private static SmallSpider spider;

    /** Another of them, out of the ground by whoever stands there. */
    private static void spider(ServerPlayer player, boolean climbs) {
        SpiderNest.ones().forEach(Entity::discard);
        SmallSpider.climbsForTests = climbs ? 1 : 0;
        spider = SpiderNest.come(player.serverLevel(), on.position().add(0, 0, 2.5));
        watch(spider, spider::state);
    }

    /** ...eight clicks and it is off, once it has been on them for so long (ticks). */
    private static void clickedOff(int after) {
        also = () -> {
            if (spider.state() == SmallSpider.State.ON && ticks - since >= after) {
                for (int i = 0; i < SmallSpider.CLICKS; i++) SpiderNest.clicked(on, spider.getId());
                SmallSpider.climbsForTests = 0;
            }
        };
    }

    private static void spiders() {
        FoeSkill leap = BlackSpaceSheets.SPIDER_LEAP, climb = BlackSpaceSheets.SPIDER_CLIMB, nest = BlackSpaceSheets.SPIDER_NEST;
        section("foes.black_space.spiders");
        enter(9);
        Vec3[] there = {Vec3.ZERO};
        so("one of them, as it comes, never climbing", player -> {
            SpiderNest.holdForTests = true;
            there[0] = player.position();
            stands(player, there[0], 40);
            spider(player, false);
        });
        left(1200);
        serverCheck(1, "...as its sheet says", player -> {
            told(SPIDER);
            // (Its leap over as it is on the ground again.)
            return lasted("it digs for", did("DIG"), nest.warning()) & lasted("it waits for", did("RUN", first()), leap.least(), leap.most() + 2)
                    & is("it jumps for", mean(did("LEAP")), 4, leap.busy() + 2) & takes("its blow", hits("LEAP"), leap.share())
                    & toldAsItIs(SPIDER, FoePlace.SPIDERS, 40, FoeSettings.AS_IT_COMES.with(FoeSettings.does(FoeBook.of(SPIDER), climb), false));
        });
        so("twice the waits, out of the ground in twice the time, twice as hard", player -> {
            set(stat(SPIDER, FoeStat.WAITS, 2), stat(SPIDER, FoeStat.WARNINGS, 2), knob(SPIDER, leap, FoeSkill.Knob.POWER, 2));
            spider(player, false);
        });
        left(1200);
        serverCheck(1, "...so it is", player -> lasted("it digs for", did("DIG"), 2 * nest.warning()) & lasted("it waits for", did("RUN", first()), 2 * leap.least(), 2 * leap.most() + 2)
                & takes("its blow", hits("LEAP"), 2 * leap.share()));
        so("out of the ground in half the time", player -> {
            set(stat(SPIDER, FoeStat.WARNINGS, 0.5));
            spider(player, false);
        });
        left(100);
        serverCheck(1, "...so it is", player -> lasted("it digs for", did("DIG"), nest.warning() / 2));
        for (double times : new double[]{2, 0.5}) {
            so("seen coming out, x" + times, player -> {
                set(stat(SPIDER, FoeStat.WARNINGS, times));
                spider(player, false);
                age = e -> ((SmallSpider) e).stateAge(0);
                does = e -> ((SmallSpider) e).state();
            });
            serverUntil(120, "...out", player -> !did("DIG").isEmpty());
            serverCheck(1, "...and its picture too", player -> {
                age = null;
                return is("the furthest into it that it was drawn", FURTHEST.getOrDefault("DIG", -1F), nest.warning() - 1.5 - 1 / times, nest.warning() + 1.5);
            });
        }

        // On OMORI.
        so("on OMORI's eyes, as it comes, clicked off after a while", player -> {
            FoesTests.asTheyCome();
            spider(player, true);
            clickedOff(260);
        });
        left(600);
        serverCheck(1, "...as its sheet says", player -> {
            told(SPIDER + " on OMORI");
            // (Clicked off at the end of a tick: seen there from the next.)
            return is("its bites", apart(hits("ON")), climb.least()) & takes("each", hits("ON"), climb.share()) & lasted("it lies there for", did("FALLEN"), climb.lasts() - 1, climb.lasts() + 2);
        });
        so("half as often, twice as hard, twice as long on its back", player -> {
            set(knob(SPIDER, climb, FoeSkill.Knob.WAIT, 2), knob(SPIDER, climb, FoeSkill.Knob.POWER, 2), knob(SPIDER, climb, FoeSkill.Knob.LASTS, 2));
            spider(player, true);
            clickedOff(460);
        });
        left(900);
        serverCheck(1, "...so it is", player -> is("its bites", apart(hits("ON")), 2 * climb.least()) & takes("each", hits("ON"), 2 * climb.share())
                & lasted("it lies there for", did("FALLEN"), 2 * climb.lasts() - 1, 2 * climb.lasts() + 2));
        int[] atOnce = {0};
        so("four of them, a third as many on OMORI at once", player -> {
            set(knob(SPIDER, climb, FoeSkill.Knob.MANY, 0.34));
            spider(player, true);
            for (int i = 0; i < 3; i++) SpiderNest.come(player.serverLevel(), on.position().add(0.6 * (i - 1), 0, 3));
            atOnce[0] = 0;
            also = () -> atOnce[0] = Math.max(atOnce[0], SpiderNest.allOn(on).size());
        });
        left(600);
        serverCheck(1, "...two", player -> {
            LOGGER.info("[OMORITEST] {} of them there", SpiderNest.ones().stream().filter(Entity::isAlive).count());
            also = () -> {
            };
            return is("on OMORI", SpiderNest.allOn(on).size(), 2) & is("at most, at any time", atOnce[0], 2);
        });
        so("it never climbs", player -> {
            set(off(SPIDER, climb));
            spider(player, true);
        });
        left(500);
        serverCheck(1, "...it goes on jumping", player -> is("not on them", did("ON").isEmpty() && spider.state() != SmallSpider.State.ON) & is("jumps that hit", hits("LEAP").size(), 3, 40));

        // The nest.
        Set<Integer> out = new HashSet<>();
        int[] once = {0, 0};
        for (int i = 0; i < 4; i++) {
            int n = i;
            so(List.of("out of the ground, as they come", "a third as often", "a quarter as many", "none").get(n), player -> {
                set(n == 1 ? knob(SPIDER, nest, FoeSkill.Knob.WAIT, 3) : n == 2 ? knob(SPIDER, nest, FoeSkill.Knob.MANY, 0.25) : n == 3 ? off(SPIDER, nest) : all -> all);
                SpiderNest.ones().forEach(Entity::discard);
                SmallSpider.climbsForTests = 0;
                foe = null;
                out.clear();
                once[1] = 0;
                SpiderNest.holdForTests = false;
                also = () -> {
                    SpiderNest.ones().forEach(each -> out.add(each.getId()));
                    once[1] = Math.max(once[1], SpiderNest.ones().size());
                    // (Each gone once it has been seen, but where it is how many at once that matters.)
                    if (n != 2) SpiderNest.ones().forEach(Entity::discard);
                };
                anew();
            });
            left(600);
            serverCheck(1, "...so they do", player -> {
                SpiderNest.holdForTests = true;
                LOGGER.info("[OMORITEST] {} out of the ground in {} ticks, {} at once at most", out.size(), ticks, once[1]);
                if (n == 0) once[0] = out.size();
                return n == 0 ? out.size() >= 35 : n == 1 ? out.size() >= 6 && out.size() <= once[0] * 0.45 : n == 2 ? once[1] == SpiderNest.MOST / 4 : out.isEmpty();
            });
        }
        serverCheck(1, "their levels: where they are, and of whoever fears them", player -> {
            set(levels(SPIDER, FoePlace.SPIDERS, 10, 10), levels(SPIDER, FoePlace.OVERWORLD, 5, 7));
            also = () -> {
            };
            spider(player, false);
            SmallSpider feared = SpiderNest.oneMore(player.serverLevel(), on.position().add(3, 0, 0), 50);
            boolean so = is("in SPIDER", spider.omoriLevel(), 10) & is("in the overworld", feared.omoriLevel(), 7);
            feared.discard();
            FoesTests.asTheyCome();
            feared = SpiderNest.oneMore(player.serverLevel(), on.position().add(3, 0, 0), 50);
            so &= is("in the overworld, as it comes", feared.omoriLevel(), 50);
            feared.discard();
            return so;
        });

        // A player who is no OMORI.
        for (String are : List.of("ATTACKS", "IGNORES", "DEFENDS")) {
            so("a player who is no OMORI: " + are, player -> {
                set(others(SPIDER, are), stat(SPIDER, FoeStat.OTHERS_DAMAGE, 2));
                stands(player, there[0], 0);
                spider(player, true);
            });
            left(400);
            serverCheck(1, "...so it is", player -> {
                told(SPIDER + " and no OMORI: " + are);
                boolean so = are.equals("ATTACKS") ? is("its blow takes of their 20", took(HITS) * 20, 2.9, 3.1) & is("never on them", did("ON").isEmpty())
                        : HITS.isEmpty() && spider.getTarget() == null;
                if (are.equals("DEFENDS")) spider.hurt(on.damageSources().playerAttack(on), 0.1F);
                return so && spider.isAlive();
            });
        }
        left(1000);
        serverCheck(1, "...hit, it is after them", player -> !HITS.isEmpty());
        so("as it was", player -> {
            FoesTests.asTheyCome();
            SpiderNest.ones().forEach(Entity::discard);
            SpiderNest.holdForTests = false;
            SmallSpider.climbsForTests = -1;
            gone();
        });
    }

    // ---------------------------------------------------------------- INCUBATION CHAMBER

    private static final String KING = "king_crawler";
    /** More than its body takes of an OMORI of its level (a blow of its is a fifth more or less, by chance). */
    private static final double BLOWS = 0.085;

    private static KingCrawler king() {
        return CrawlerFight.boss();
    }

    private static List<Hit> blows(String with) {
        return hits(with).stream().filter(hit -> hit.blow > BLOWS).toList();
    }

    /** A fight with it begun anew by an OMORI of that level (0: a player who is none) that stands there. */
    private static void kingComes(int omoriLevel) {
        so("nobody there", player -> gone());
        left(30, "...nor it", player -> king() == null);
        so("whoever fights it", player -> stands(player, CrawlerFight.within(CrawlerFight.keyAt().add(-11, 0, 1), 1), omoriLevel));
        left(30, "it comes, and fights", player -> king() != null && king().fights());
        so("watched", player -> watch(king(), king()::act));
    }

    /** That set, all its HEART there, left for so long (ticks). */
    private static void kingWith(String what, UnaryOperator<FoeSettings> as, int forTicks) {
        so(what, player -> {
            FoesTests.set(as);
            king().setHealth(king().getMaxHealth());
            anew();
        });
        left(forTicks);
        so("...told", player -> told(KING + ": " + what));
    }

    private static int each(String act) {
        return did(act).size();
    }

    /** How long it had gone along the ground before each bite of its own, not those its coils end with (ticks). */
    private static List<Integer> crawledBeforeBites() {
        return crawledBefore("BITE");
    }

    /** ...before each of those. */
    private static List<Integer> crawledBefore(String... acts) {
        return java.util.stream.IntStream.range(1, DID.size()).filter(i -> List.of(acts).contains(DID.get(i).act) && DID.get(i - 1).act.equals("CRAWL") && DID.get(i - 1).whole)
                .map(i -> DID.get(i - 1).lasted()).boxed().toList();
    }

    private static int most(List<Integer> of) {
        return of.stream().mapToInt(Integer::intValue).max().orElse(-1);
    }

    /** ...and from each of them, over, to the next. */
    private static List<Integer> betweenBites() {
        List<Integer> own = java.util.stream.IntStream.range(1, DID.size()).filter(FoesBlackSpaceTests::itsOwnBite).boxed().toList();
        return java.util.stream.IntStream.range(1, own.size()).map(i -> DID.get(own.get(i)).from - DID.get(own.get(i - 1)).till).boxed().toList();
    }

    private static boolean itsOwnBite(int i) {
        return DID.get(i).act.equals("BITE") && DID.get(i - 1).act.equals("CRAWL") && DID.get(i - 1).whole;
    }

    private static int least(List<Integer> of) {
        return of.stream().mapToInt(Integer::intValue).min().orElse(-1);
    }

    private static void crawler() {
        FoeSkill bite = BlackSpaceSheets.CRAWLER_BITE, charge = BlackSpaceSheets.CRAWLER_CHARGE, burrow = BlackSpaceSheets.CRAWLER_BURROW, coil = BlackSpaceSheets.CRAWLER_COIL,
                touch = BlackSpaceSheets.CRAWLER_TOUCH, eat = BlackSpaceSheets.CRAWLER_EAT, feast = BlackSpaceSheets.CRAWLER_FEAST, brood = BlackSpaceSheets.CRAWLER_BROOD;
        section("foes.black_space.crawler");
        enter(17);
        so("by itself", player -> KingCrawler.holdForTests = false);
        kingComes(44);
        serverCheck(1, "its level and its HEART", player -> {
            LOGGER.info("[OMORITEST] KING CRAWLER: HEART {} x{}", foe.getMaxHealth(), foe.heartScale());
            return is("level", foe.omoriLevel(), CrawlerKind.LEVEL)
                    & is("a body, of its HEART", KingCrawler.EATEN / (foe.getMaxHealth() * foe.heartScale()), KingCrawler.EATEN_PART * 0.98, KingCrawler.EATEN_PART * 1.02);
        });
        kingWith("as it comes", all -> all, 6000);
        double[] was = {0};
        serverCheck(1, "...as its sheet says", player -> {
            was[0] = mean(did("CHARGE"));
            return into("its bite lands", blows("BITE"), bite.warning(), bite.warning() + 2) & takes("its bite", blows("BITE"), bite.share())
                    & into("its charge lands", blows("CHARGE"), charge.warning(), charge.busy()) & takes("its charge", blows("CHARGE"), charge.share())
                    & into("it comes up", blows("BURROW"), burrow.warning()) & takes("that", blows("BURROW"), burrow.share())
                    & lasted("its bite goes on for", did("BITE"), bite.busy()) & lasted("it is under there for", did("BURROW"), burrow.busy())
                    & lasted("it coils for", did("COIL"), coil.warning() - bite.warning())
                    // (As before any of it could be set: no bite till it has gone so long along the ground, and then at once.)
                    & is("along the ground before a bite, at the least", least(crawledBeforeBites()), bite.least()) & is("from a bite to the next, at the least", least(betweenBites()), bite.least(), 60)
                    & is("before anything else, at the least", least(crawledBefore("CHARGE", "BURROW", "COIL")), bite.least(), KingCrawler.WAIT + KingCrawler.WAIT_MORE)
                    & is("at the most", most(crawledBefore("CHARGE", "BURROW", "COIL")), bite.least(), KingCrawler.WAIT + KingCrawler.WAIT_MORE)
                    & is("its body, each time", took(HITS.stream().filter(hit -> hit.blow <= BLOWS).toList()), touch.share() * 0.9, touch.share() * 1.1)
                    & toldAsItIs(KING, FoePlace.CRAWLER, 44, FoeSettings.AS_IT_COMES);
        });
        kingWith("twice the waits, twice the warnings, a bite half as much again", both(stat(KING, FoeStat.WAITS, 2), stat(KING, FoeStat.WARNINGS, 2), knob(KING, bite, FoeSkill.Knob.POWER, 1.5)), 4000);
        serverCheck(1, "...so it is", player -> into("its bite lands", blows("BITE"), 28, 30) & into("its charge lands", blows("CHARGE"), 52, 73)
                & into("it comes up", blows("BURROW"), 166) & takes("that", blows("BURROW"), burrow.share()) & lasted("it coils for", did("COIL"), 168)
                // (Those its coils end with are theirs: as they come.)
                & is("its hardest bite", blows("BITE").stream().mapToDouble(Hit::blow).max().orElse(-1), bite.share() * 1.25, bite.share() * 1.82)
                & is("along the ground before a bite, at the least", least(crawledBeforeBites()), 2 * bite.least(), 2 * bite.least() + 20)
                & is("before anything else, at the least", least(crawledBefore("CHARGE", "BURROW", "COIL")), 2 * bite.least(), 2 * (KingCrawler.WAIT + KingCrawler.WAIT_MORE))
                & is("at the most", most(crawledBefore("CHARGE", "BURROW", "COIL")), 2 * bite.least(), 2 * (KingCrawler.WAIT + KingCrawler.WAIT_MORE)));
        kingWith("half the warnings", stat(KING, FoeStat.WARNINGS, 0.5), 3000);
        serverCheck(1, "...so it is", player -> into("its bite lands", blows("BITE"), 7, 9) & into("its charge lands", blows("CHARGE"), 13, 34)
                & into("it comes up", blows("BURROW"), 41, 42) & lasted("it coils for", did("COIL"), 42));
        kingWith("neither charge, burrow nor coil, its body no harm", off(KING, charge, burrow, coil, touch), 1000);
        serverCheck(1, "...it goes on biting", player -> is("none of those", each("CHARGE") + each("BURROW") + each("COIL"), 0) & is("bites", each("BITE"), 5, 60)
                & is("nothing hits but its bites", HITS.stream().allMatch(hit -> hit.blow > BLOWS && hit.with.equals("BITE"))));
        // (More than it goes along the ground for, at any time: it bites all the same, so long after the last of them.)
        kingWith("its bite's own wait ten times as long", knob(KING, bite, FoeSkill.Knob.WAIT, 10), 4000);
        serverCheck(1, "...so it is", player -> is("bites of its own", crawledBeforeBites().size(), 4, 31) & is("from a bite to the next, at the least", least(betweenBites()), 10 * bite.least(), 1000));
        kingWith("its charge's own wait a tenth", knob(KING, charge, FoeSkill.Knob.WAIT, 0.1), 3000);
        serverCheck(1, "...every other thing it does", player -> is("charges, of the three", each("CHARGE") / (double) (each("CHARGE") + each("BURROW") + each("COIL")), 0.44, 0.56));
        kingWith("its charge's own wait ten times as long", knob(KING, charge, FoeSkill.Knob.WAIT, 10), 3000);
        serverCheck(1, "...hardly any", player -> is("charges", each("CHARGE"), 0, 1) & is("the others", each("BURROW") + each("COIL"), 8, 40));
        kingWith("twice as fast, stunned three times as long", both(stat(KING, FoeStat.SPEED, 2), knob(KING, charge, FoeSkill.Knob.LASTS, 3)), 3000);
        serverCheck(1, "...so it is", player -> is("its charge goes on for", mean(did("CHARGE")), charge.warning(), was[0] - 4)
                & (did("STUNNED").isEmpty() || lasted("stunned for", did("STUNNED"), 3 * KingCrawler.STUN)));
        so("(only what it is told)", player -> KingCrawler.holdForTests = true);
        for (double times : new double[]{2, 0.5}) {
            for (KingCrawler.Act one : List.of(KingCrawler.Act.BURROW, KingCrawler.Act.CHARGE)) {
                left(20, "it waits", player -> king().act() == KingCrawler.Act.CRAWL);
                pictured(KING, "its " + one, times, e -> ((KingCrawler) e).actAge(0), e -> ((KingCrawler) e).act(), player -> king().forced = one,
                        hit -> hit.with.equals(one.name()) && hit.blow > BLOWS, one == KingCrawler.Act.BURROW ? burrow.warning() : charge.warning());
            }
        }
        so("(by itself)", player -> KingCrawler.holdForTests = false);

        // Hurt: what comes off it, and the bodies it eats.
        float[] gained = {0, 0};
        int[] gone = {0, 0};
        Set<String> wrong = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            int n = i;
            so("all its HEART, every body there", player -> {
                FoesTests.asTheyCome();
                king().setHealth(king().getMaxHealth());
                king().broodForTests().forEach(Entity::discard);
            });
            left(30, "...so they are", player -> {
                king().setHealth(king().getMaxHealth());
                return java.util.stream.IntStream.range(0, CrawlerFight.bodies().size()).allMatch(CrawlerFight::thereStill) && king().act() == KingCrawler.Act.CRAWL;
            });
            so(List.of("hurt, as it comes", "a body gives it twice as much, and is gone half as long; twice as many come off it, of other levels", "nothing comes off it, nor does it eat").get(n), player -> {
                set(n == 1 ? both(knob(KING, eat, FoeSkill.Knob.POWER, 2), knob(KING, eat, FoeSkill.Knob.LASTS, 0.5), knob(KING, feast, FoeSkill.Knob.POWER, 2), knob(KING, brood, FoeSkill.Knob.MANY, 2),
                        levels(FACELESS, FoePlace.CALLED, 12, 12), levels("sprout_mole", FoePlace.CALLED, 11, 11)) : n == 2 ? off(KING, eat, feast, brood) : all -> all);
                // (None of those that came off it before: what levels they are to have is for those that come off it from now on.)
                List.copyOf(king().broodForTests()).forEach(net.minecraft.world.entity.Entity::discard);
                king().setHealth(king().getMaxHealth() * 0.45F);
                gained[0] = king().getHealth();
                gained[1] = 0;
                gone[0] = gone[1] = 0;
                wrong.clear();
                also = () -> {
                    KingCrawler king = king();
                    if (king == null) return;
                    if (king.getHealth() > gained[0] + 0.01F) {
                        gained[1] = Math.max(gained[1], (king.getHealth() - gained[0]) * king.heartScale());
                        king.setHealth(king.getMaxHealth() * 0.45F);
                    }
                    gained[0] = king.getHealth();
                    for (int body = 0; body < CrawlerFight.bodies().size(); body++) gone[0] = Math.max(gone[0], CrawlerFight.eatenForTests(body));
                    gone[1] = Math.max(gone[1], king.broodForTests().size());
                    king.broodForTests().forEach(one -> {
                        int level = ((OmoriFoe) one).omoriLevel(), as = n != 1 ? CrawlerKind.THEIRS : one instanceof FacelessMob ? 12 : 11;
                        if (level != as) wrong.add(one.getType() + " of level " + level);
                    });
                };
                anew();
            });
            left(4000);
            serverCheck(1, "...so it is", player -> {
                told(KING + " hurt " + n);
                LOGGER.info("[OMORITEST] a body gave it {} of HEART and was gone {} ticks; {} came off it, not as they should be {}", gained[1], gone[0], gone[1], wrong);
                also = () -> {
                };
                return n == 2 ? is("none of that", each("EAT") + each("FEAST") + each("SHAKE") + gone[1], 0) & is("HEART", gained[1], 0)
                        : is("HEART from a body", gained[1], KingCrawler.EATEN * (n + 1) - 1.5, KingCrawler.EATEN * (n + 1) + 1.5)
                        & is("gone for", gone[0], CrawlerFight.BODY_BACK / (n + 1.0) + CrawlerFight.BODY_RISES - 2, CrawlerFight.BODY_BACK / (n + 1.0) + CrawlerFight.BODY_RISES)
                        & is("shakes", each("SHAKE"), 1, 20) & is("came off it", gone[1], n + 1, 18) & wrong.isEmpty();
            });
        }

        // Its level, and what it gives.
        so("of level 30 to 35, twice the EXP, three times the CLAMS", player -> set(levels(KING, FoePlace.CRAWLER, 30, 35), stat(KING, FoeStat.EXP, 2), stat(KING, FoeStat.CLAMS, 3)));
        kingComes(20);
        int[] had = {0, 0};
        serverCheck(1, "...so it is", player -> {
            had[0] = OmoriExp.getTotal(on);
            had[1] = ClamsUtil.get(on);
            boolean so = is("its level", foe.omoriLevel(), 30);
            foe.hurt(on.damageSources().genericKill(), Float.MAX_VALUE);
            return so;
        });
        left(20, "...beaten", player -> DroppedKeys.at(on, CrawlerFight.MAP) != null);
        serverCheck(1, "...what it gives", player -> is("EXP", OmoriExp.getTotal(on) - had[0], 2 * CrawlerKind.EXP) & is("CLAMS", ClamsUtil.get(on) - had[1], 3 * CrawlerKind.CLAMS));

        // A player who is no OMORI.
        so("with those who are no OMORI as it comes, half as hard", player -> set(stat(KING, FoeStat.OTHERS_DAMAGE, 0.5)));
        kingComes(0);
        left(1000);
        serverCheck(1, "...so it is", player -> {
            told(KING + " and no OMORI");
            double a = CrawlerKind.KING.minecraftDamage() / CrawlerKind.KING.share() * 0.5;
            return is("its bite takes of their 20", took(hits("BITE").stream().filter(hit -> hit.blow * 20 > a * touch.share() * 1.2).toList()) * 20, a * bite.share() * 0.98, a * bite.share() * 1.02);
        });
        so("nothing to do with them", player -> {
            set(others(KING, "IGNORES"));
            anew();
        });
        left(600);
        serverCheck(1, "...not a hit", player -> HITS.isEmpty());
        so("nothing until they hit it", player -> {
            set(others(KING, "DEFENDS"));
            anew();
        });
        left(600);
        serverCheck(1, "...not a hit", player -> {
            boolean none = HITS.isEmpty();
            foe.hurt(on.damageSources().playerAttack(on), 1);
            anew();
            return none;
        });
        left(800);
        serverCheck(1, "...hit, it is after them", player -> !HITS.isEmpty());

        // In the middle of something, and nobody to go after any more: done with it, up out of the ground too.
        for (KingCrawler.Act one : List.of(KingCrawler.Act.BURROW, KingCrawler.Act.CHARGE, KingCrawler.Act.COIL)) {
            so("after them", player -> {
                FoesTests.asTheyCome();
                KingCrawler.holdForTests = true;
            });
            left(20, "it waits", player -> king().act() == KingCrawler.Act.CRAWL);
            so(one + ", after them", player -> {
                king().forced = one;
                anew();
            });
            serverUntil(100, "...in the middle of it", player -> king().act() == one && ticks - since >= 15 && (one != KingCrawler.Act.BURROW || king().getY() < CrawlerFight.keyAt().y - 3));
            so("...and from now on nothing to do with them", player -> {
                set(others(KING, "IGNORES"));
                HITS.clear();
            });
            serverUntil(200, "...done with it", player -> king().act() == KingCrawler.Act.CRAWL);
            serverCheck(1, "...there on the ground, where it can be hit, having hit nobody", player -> {
                float whole = king().getHealth();
                king().invulnerableTime = 0;
                beatenBy(king(), 2);
                return is("over the ground", king().getY() - CrawlerFight.keyAt().y, -0.1, 0.5) & is("hit", king().getHealth() < whole) & is("hits", HITS.size(), 0);
            });
        }
        so("as it was", player -> {
            FoesTests.asTheyCome();
            KingCrawler.holdForTests = false;
            gone();
        });
    }

    /** Hit by whoever stands there, for that much, however often their blows MISS. */
    private static void beatenBy(OmoriFoe foe, float much) {
        for (int i = 0; i < 20 && !foe.hurt(on.damageSources().playerAttack(on), much); i++) {
            foe.invulnerableTime = 0;
        }
    }

    // ---------------------------------------------------------------- WATERMELON

    private static final String MELON = "melon_mimic", ARM = "melon_arm";
    /** Each of its shots seen since it is watched. */
    private static final Map<MelonShot.Kind, Set<Integer>> SHOT = new EnumMap<>(MelonShot.Kind.class);

    private static MelonMimic mimic() {
        return MelonFight.boss();
    }

    /** A fight with it begun anew by an OMORI of that level (0: a player who is none) that stands there. */
    private static void mimicComes(int omoriLevel) {
        so("nobody there", player -> gone());
        left(30, "...nor it", player -> mimic() == null);
        so("whoever fights it, all the melons used", player -> {
            BlackSpaceSequence sequence = BlackSpaceSequence.onMap(MelonFight.MAP);
            List<BlackSpaceSequence.Event> melons = sequence.events().stream().filter(e -> e.name().equals(sequence.keyIn())).toList();
            BlackSpaceSequence.Event last = melons.getLast();
            stands(player, BlackSpace.tileCentre(MelonFight.MAP, new int[]{last.x(), last.y()}).add(0, 0, 2.6), omoriLevel);
            for (BlackSpaceSequence.Event melon : melons) {
                BlackSpace.useForTests(on, MelonFight.MAP, melon.x(), melon.y());
            }
        });
        left(30, "it comes together, and fights", player -> mimic() != null && mimic().fights());
        so("watched", player -> watch(mimic(), mimic()::act));
    }

    /** That set, all its HEART there, left for so long (ticks). */
    private static void mimicWith(String what, UnaryOperator<FoeSettings> as, int forTicks) {
        so(what, player -> {
            FoesTests.set(as);
            MelonMimic.holdForTests = false;
            mimic().setHealth(mimic().getMaxHealth());
            anew();
        });
        left(forTicks);
        so("...told", player -> told(MELON + ": " + what));
    }

    /** That one thing it does, once, with that set; then whether it was so. */
    private static void once(MelonMimic.Act one, String what, UnaryOperator<FoeSettings> as, Predicate<ServerPlayer> is) {
        so("(only what it is told)", player -> {
            MelonMimic.holdForTests = true;
            mimic().setHealth(mimic().getMaxHealth());
        });
        left(20, "it waits", player -> mimic().act() == MelonMimic.Act.WAIT && shots().isEmpty());
        so(one + ": " + what, player -> {
            FoesTests.set(as);
            SHOT.clear();
            also = () -> shots().forEach(shot -> SHOT.computeIfAbsent(shot.kind(), k -> new HashSet<>()).add(shot.getId()));
            mimic().forced = one;
            anew();
        });
        left(30, "...done", player -> each(one.name()) > 0 && shots().isEmpty());
        serverCheck(1, "...so it is", player -> {
            told(MELON + ": " + one + ", " + what);
            also = () -> {
            };
            return is.test(player);
        });
    }

    private static List<MelonShot> shots() {
        return mimic() == null ? List.of() : mimic().level().getEntitiesOfClass(MelonShot.class, mimic().getBoundingBox().inflate(90));
    }

    private static int shot(MelonShot.Kind kind) {
        return SHOT.getOrDefault(kind, Set.of()).size();
    }

    /**
     * What it did next before any of it could be set (MelonMimic#waits, 2027-01-01), so far from whom it is after, with nothing
     * done yet: by the same chance, draw by draw.
     */
    private static MelonMimic.Act didNext(RandomSource random, double far) {
        if (far > 15 || far > 6.5 && random.nextFloat() < 0.72F) {
            return MelonMimic.Act.DRAG;
        }
        float r = random.nextFloat();
        return far < 8.5 ? r < 0.52F ? MelonMimic.Act.SLAM : r < 0.76F ? MelonMimic.Act.BOTH : r < 0.9F ? MelonMimic.Act.SPIT : MelonMimic.Act.SEEDS : r < 0.6F ? MelonMimic.Act.SPIT : MelonMimic.Act.SEEDS;
    }

    /** Whether it does next what it did then, each time of so many, from near to far. */
    private static boolean asBefore(String what) {
        Map<String, Integer> all = new java.util.TreeMap<>();
        int other = 0;
        for (double far : new double[]{3, 7.5, 12, 20}) {
            for (int seed = 0; seed < 500; seed++) {
                mimic().getRandom().setSeed(seed);
                MelonMimic.Act now = mimic().nextForTests(far), was = didNext(RandomSource.create(seed), far);
                other += now == was ? 0 : 1;
                all.merge(far + " " + now, 1, Integer::sum);
            }
        }
        LOGGER.info("[OMORITEST] {}: {}", what, all);
        return is(what + ": not what it did, of 2000", other, 0);
    }

    /** DRAG begun, with that set: from how long after that on (ticks) it may be next again with OMORI far from it, and from how long after it is what is next (-1: never for sure, in 140). */
    private static void dragsAgain(String what, UnaryOperator<FoeSettings> as, int may, int sure) {
        int[] from = {-1, -1};
        so("(only what it is told)", player -> {
            FoesTests.asTheyCome();
            MelonMimic.holdForTests = true;
        });
        left(20, "it waits", player -> mimic().act() == MelonMimic.Act.WAIT);
        // (Three at most, one after another, whatever is set: something else first.)
        so("SLAM", player -> {
            mimic().forced = MelonMimic.Act.SLAM;
            anew();
        });
        left(20, "...done", player -> each("SLAM") > 0);
        so("DRAG, " + what, player -> {
            FoesTests.set(as);
            from[0] = from[1] = -1;
            also = () -> {
                if (did("DRAG").isEmpty()) return;
                int next = 0, began = did("DRAG").getFirst().from();
                for (int i = 0; i < 40; i++) next += mimic().nextForTests(10) == MelonMimic.Act.DRAG ? 1 : 0;
                if (next > 0 && from[0] < 0) from[0] = ticks - began;
                if (next == 40 && from[1] < 0) from[1] = ticks - began;
            };
            mimic().forced = MelonMimic.Act.DRAG;
            anew();
        });
        left(20, "...left", player -> ticks >= 150);
        serverCheck(1, "...so it is", player -> {
            also = () -> {
            };
            return is("it may again, after", from[0], may, may + 2) & is("it does before anything else, after", from[1], sure, sure < 0 ? sure : sure + 2);
        });
    }

    private static void breaks(boolean left) {
        MelonArm arm = mimic().arm(left);
        arm.invulnerableTime = 0;
        arm.hurt(on.damageSources().genericKill(), Float.MAX_VALUE);
    }

    private static void melon() {
        FoeSkill slam = BlackSpaceSheets.MELON_SLAM, hands = BlackSpaceSheets.MELON_BOTH, spit = BlackSpaceSheets.MELON_SPIT, seeds = BlackSpaceSheets.MELON_SEEDS,
                drag = BlackSpaceSheets.MELON_DRAG, guard = BlackSpaceSheets.MELON_GUARD;
        section("foes.black_space.melon");
        enter(7);
        so("(only what it is told)", player -> MelonMimic.holdForTests = true);
        mimicComes(42);
        serverCheck(1, "nothing set, what it does next is what it did before any of it could be", player -> is("its arms there", mimic().arm(true) != null && mimic().arm(false) != null)
                & asBefore("with its arms"));
        // (There again after a defeat, its arms are still to grow: it goes at whoever is there all the same.)
        so("gone, whoever fought it there still", player -> mimic().discard());
        serverUntil(600, "...there again", player -> mimic() != null && mimic().fights());
        serverCheck(1, "...and so without them", player -> is("no arms", mimic().arm(true) == null && mimic().arm(false) == null) & asBefore("without arms"));
        so("by itself", player -> {
            watch(mimic(), mimic()::act);
            MelonMimic.holdForTests = false;
        });
        serverUntil(400, "...till they have grown", player -> mimic().arm(true) != null && mimic().arm(false) != null);
        serverCheck(1, "...in as long as they take", player -> {
            LOGGER.info("[OMORITEST] with no arms yet it did {}, and is at {}", DID.stream().map(Did::act).toList(), at);
            return is("they grew in", ticks, 60, MelonMimic.GROWS + 3);
        });
        serverCheck(1, "its level and its HEART", player -> {
            LOGGER.info("[OMORITEST] MELON MIMIC: HEART {} x{}, an arm's {}", foe.getMaxHealth(), foe.heartScale(), mimic().arm(true).getMaxHealth());
            return is("level", foe.omoriLevel(), MelonKind.LEVEL) & is("its arms' too", mimic().arm(true).omoriLevel(), MelonKind.LEVEL);
        });
        mimicWith("as it comes", all -> all, 6000);
        serverCheck(1, "...as its sheet says", player -> into("its hand comes down", hits("SLAM"), slam.warning()) & takes("that", hits("SLAM"), slam.share())
                & into("both of them", hits("BOTH"), hands.warning()) & takes("that", hits("BOTH"), hands.share())
                & into("a melon out of the sky", hits("WHOLE"), MelonMimic.SPIT_FLIES, MelonMimic.SPIT_FLIES + 7) & takes("that", hits("WHOLE"), spit.share())
                & takes("a piece of it", hits("PIECE"), MelonShot.PIECE_SHARE) & takes("a seed", hits("SEED"), seeds.share())
                & lasted("SLAM goes on for", did("SLAM"), slam.busy()) & lasted("BOTH", did("BOTH"), hands.busy()) & lasted("SEEDS", did("SEEDS"), seeds.busy())
                & lasted("SPIT", did("SPIT"), MelonMimic.SPITS + MelonMimic.SPIT_MANY * MelonMimic.SPITS_EVERY + MelonMimic.SPIT_OVER + 1)
                & lasted("between any two", did("WAIT"), slam.least(), slam.most())
                & toldAsItIs(MELON, FoePlace.WATERMELON, 42, FoeSettings.AS_IT_COMES));
        mimicWith("twice the waits, half the warnings", both(stat(MELON, FoeStat.WAITS, 2), stat(MELON, FoeStat.WARNINGS, 0.5)), 3000);
        serverCheck(1, "...so it is", player -> into("its hand comes down", hits("SLAM"), slam.warning() / 2) & into("both of them", hits("BOTH"), hands.warning() / 2)
                & lasted("between any two", did("WAIT"), 2 * slam.least(), 2 * slam.most()));
        mimicWith("nothing but its hand", off(MELON, hands, spit, seeds), 1000);
        serverCheck(1, "...so it is", player -> is("SLAM", each("SLAM"), 12, 20) & is("the rest", each("BOTH") + each("SPIT") + each("SEEDS") + each("DRAG"), 0));
        mimicWith("its seeds' own wait a tenth", knob(MELON, seeds, FoeSkill.Knob.WAIT, 0.1), 3000);
        serverCheck(1, "...nearly every other thing it does", player -> is("SEEDS, of all", each("SEEDS") / (double) (each("SEEDS") + each("SLAM") + each("BOTH") + each("SPIT")), 0.4, 0.55));
        mimicWith("its seeds' own wait ten times as long", knob(MELON, seeds, FoeSkill.Knob.WAIT, 10), 3000);
        serverCheck(1, "...hardly any", player -> is("SEEDS", each("SEEDS"), 0, 1));

        once(MelonMimic.Act.SLAM, "its warning twice as long, half as much again", both(knob(MELON, slam, FoeSkill.Knob.WARNING, 2), knob(MELON, slam, FoeSkill.Knob.POWER, 1.5)),
                player -> into("it comes down", hits("SLAM"), 2 * slam.warning()) & takes("that", hits("SLAM"), 1.5 * slam.share()) & lasted("it goes on for", did("SLAM"), slam.busy() + slam.warning()));
        once(MelonMimic.Act.BOTH, "twice as long, half as hard", both(stat(MELON, FoeStat.WARNINGS, 2), knob(MELON, hands, FoeSkill.Knob.POWER, 0.5)),
                player -> into("they come down", hits("BOTH"), 2 * hands.warning()) & takes("that", hits("BOTH"), 0.5 * hands.share()) & lasted("it goes on for", did("BOTH"), hands.busy() + hands.warning()));
        once(MelonMimic.Act.SPIT, "as it comes", all -> all, player -> is("melons", shot(MelonShot.Kind.WHOLE), MelonMimic.SPIT_MANY) & is("pieces", shot(MelonShot.Kind.PIECE), MelonMimic.SPIT_MANY * MelonShot.PIECES));
        once(MelonMimic.Act.SPIT, "twice as many, twice as long in the sky, twice as hard", both(knob(MELON, spit, FoeSkill.Knob.MANY, 2), knob(MELON, spit, FoeSkill.Knob.WARNING, 2), knob(MELON, spit, FoeSkill.Knob.POWER, 2)),
                player -> is("melons", shot(MelonShot.Kind.WHOLE), 2 * MelonMimic.SPIT_MANY) & into("out of the sky", hits("WHOLE"), 2 * MelonMimic.SPIT_FLIES, 2 * MelonMimic.SPIT_FLIES + 14)
                        & takes("that", hits("WHOLE"), 2 * spit.share()));
        once(MelonMimic.Act.SPIT, "a quarter as long in the sky", knob(MELON, spit, FoeSkill.Knob.WARNING, 0.25), player -> into("out of the sky", hits("WHOLE"), 11, 13));
        once(MelonMimic.Act.SEEDS, "as they come", all -> all, player -> is("seeds", shot(MelonShot.Kind.SEED), seeds.brings()));
        once(MelonMimic.Act.SEEDS, "three times as many", knob(MELON, seeds, FoeSkill.Knob.MANY, 3), player -> is("seeds", shot(MelonShot.Kind.SEED), 3 * seeds.brings()));
        once(MelonMimic.Act.SEEDS, "a quarter as many, twice as hard", both(knob(MELON, seeds, FoeSkill.Knob.MANY, 0.25), knob(MELON, seeds, FoeSkill.Knob.POWER, 2)),
                player -> is("seeds", shot(MelonShot.Kind.SEED), seeds.brings() / 4) & takes("one", hits("SEED"), 2 * seeds.share()));
        for (double times : new double[]{2, 0.5}) {
            for (MelonMimic.Act one : List.of(MelonMimic.Act.SLAM, MelonMimic.Act.BOTH)) {
                left(20, "it waits", player -> mimic().act() == MelonMimic.Act.WAIT);
                pictured(MELON, "its " + one, times, e -> ((MelonMimic) e).actAge(0), e -> ((MelonMimic) e).act(), player -> mimic().forced = one,
                        hit -> hit.with.equals(one.name()), one == MelonMimic.Act.SLAM ? slam.warning() : hands.warning());
            }
        }

        // An arm broken: it guards itself till it has another.
        int[] back = {0};
        for (double times : new double[]{1, 2, 0.5, 0}) {
            so(times == 0 ? "it does not guard itself" : "an arm grown again, x" + times, player -> {
                set(times == 0 ? off(MELON, guard, spit, seeds) : knob(MELON, guard, FoeSkill.Knob.LASTS, times));
                MelonMimic.holdForTests = false;
                anew();
            });
            // (As long as that since the last time, for it to grow as at first: each time it is kept at it, sooner.)
            left(40, "...long after the last", player -> ticks >= 1600 && mimic().act() == MelonMimic.Act.WAIT && mimic().growing() == 1);
            so("...broken", player -> {
                back[0] = 0;
                also = () -> {
                    if (back[0] == 0 && mimic().arm(true) != null) back[0] = ticks;
                };
                anew();
                breaks(true);
                // (Both of them: nothing it could do, then, till they have grown.)
                if (times == 0) breaks(false);
            });
            left(20, "...back", player -> back[0] > 0 && ticks > back[0] + 200);
            serverCheck(1, "...so it is", player -> {
                told(MELON + ": an arm broken, x" + times);
                also = () -> {
                };
                int as = (int) Math.round(MelonMimic.GROWS * (times == 0 ? 1 : times));
                return is("an arm grows in", back[0], as - 2, as + 3) & (times == 0 ? is("no guard", did("GUARD").isEmpty() && mimic().act() != MelonMimic.Act.GUARD) & is("nothing till then", DID.stream()
                        .noneMatch(one -> one.whole && !one.act.equals("WAIT") && one.from < back[0])) : is("on its guard", DID.stream().filter(one -> one.act.equals("GUARD")).mapToInt(Did::lasted).sum(), as - 3, as + 4))
                        & is("at it again", did("SLAM", back[0]).size() + did("BOTH", back[0]).size() + did("SPIT", back[0]).size() + did("SEEDS", back[0]).size(), 1, 6);
            });
        }

        // Its dragging itself: its own wait.
        dragsAgain("as it comes", all -> all, drag.busy(), -1);
        dragsAgain("half its own wait", knob(MELON, drag, FoeSkill.Knob.WAIT, 0.5), drag.busy(), (int) Math.ceil(Math.log(2) * 70));
        dragsAgain("twice its own wait", knob(MELON, drag, FoeSkill.Knob.WAIT, 2), 70, -1);
        so("(by itself)", player -> MelonMimic.holdForTests = false);

        // OMORI far from it: it drags itself after them.
        Vec3[] near = {Vec3.ZERO, Vec3.ZERO, Vec3.ZERO};
        double[] steps = {0, 0};
        for (int i = 0; i < 3; i++) {
            int n = i;
            so(List.of("OMORI far from it, as it comes", "twice as fast", "it does not drag itself").get(n), player -> {
                set(n == 1 ? stat(MELON, FoeStat.SPEED, 2) : n == 2 ? off(MELON, drag) : all -> all);
                mimic().setHealth(mimic().getMaxHealth());
                Vec3 far = MelonFight.boss().position();
                // (On the side there is ground on.)
                Vec3 middle = tile(MelonFight.MAP, com.omori.omorimod.headspace.Headspace.map(MelonFight.MAP).width / 2.0, 18);
                double way = middle.x > far.x ? 1 : -1;
                comes(player, new Vec3(far.x + 14 * way, on.getY(), far.z), 42);
                near[0] = near[1] = mimic().position();
                steps[0] = 0;
                also = () -> {
                    // (Begun in this very tick: its body where it was still.)
                    if (at.equals("DRAG") && since == ticks) near[1] = mimic().position();
                    steps[0] = Math.max(steps[0], mimic().position().distanceTo(near[1]));
                };
                anew();
            });
            left(n == 2 ? 1000 : 400);
            serverCheck(1, "...so it does", player -> {
                told(MELON + ": OMORI far from it, " + n);
                also = () -> {
                };
                if (n == 0) steps[1] = steps[0];
                double left = mimic().position().subtract(on.position()).horizontalDistance();
                return n == 2 ? is("it stays where it was", mimic().position().distanceTo(near[0]), 0, 0.01) & is("SPIT and SEEDS", each("SPIT") + each("SEEDS"), 5, 20) & is("the rest", each("SLAM") + each("BOTH"), 0)
                        : is("DRAG", each("DRAG"), 1, 20) & is("as far from them in the end", left, 2, 8.5) & is("each time", steps[0], n == 0 ? 3 : steps[1] * 1.6, n == 0 ? 3.5 : steps[1] * 2.1);
            });
        }

        // Its level, its arms' and what it gives.
        so("of level 25 to 30, its arms of 10, twice the EXP, three times the CLAMS", player -> set(levels(MELON, FoePlace.WATERMELON, 25, 30), levels(ARM, FoePlace.WATERMELON, 10, 10),
                stat(MELON, FoeStat.EXP, 2), stat(MELON, FoeStat.CLAMS, 3)));
        mimicComes(20);
        int[] had = {0, 0};
        serverCheck(1, "...so it is", player -> {
            had[0] = OmoriExp.getTotal(on);
            had[1] = ClamsUtil.get(on);
            boolean so = is("its level", foe.omoriLevel(), 25) & is("its arms'", mimic().arm(false).omoriLevel(), 10);
            foe.hurt(on.damageSources().genericKill(), Float.MAX_VALUE);
            return so;
        });
        left(20, "...beaten", player -> DroppedKeys.at(on, MelonFight.MAP) != null);
        serverCheck(1, "...what it gives", player -> is("EXP", OmoriExp.getTotal(on) - had[0], 2 * MelonKind.EXP) & is("CLAMS", ClamsUtil.get(on) - had[1], 3 * MelonKind.CLAMS));

        // A player who is no OMORI.
        so("with those who are no OMORI as it comes, half as hard", player -> set(stat(MELON, FoeStat.OTHERS_DAMAGE, 0.5)));
        mimicComes(0);
        left(1500);
        serverCheck(1, "...so it is", player -> {
            told(MELON + " and no OMORI");
            double a = MelonKind.BODY.minecraftDamage() / MelonKind.BODY.share() * 0.5;
            return is("its hand takes of their 20", took(hits("SLAM")) * 20, a * slam.share() * 0.98, a * slam.share() * 1.02)
                    & (hits("SEED").isEmpty() || is("a seed", took(hits("SEED")) * 20, a * seeds.share() * 0.98, a * seeds.share() * 1.02));
        });
        so("nothing to do with them", player -> {
            set(others(MELON, "IGNORES"));
            anew();
        });
        left(600);
        serverCheck(1, "...not a hit", player -> HITS.isEmpty());
        so("nothing until they hit it", player -> {
            set(others(MELON, "DEFENDS"));
            anew();
        });
        left(600);
        serverCheck(1, "...not a hit; an arm of its hit, and nothing else of it", player -> {
            boolean none = HITS.isEmpty();
            float was = foe.getHealth();
            beatenBy(mimic().arm(true), 1);
            anew();
            return none & is("its own HEART as it was", foe.getHealth(), was);
        });
        left(800);
        serverCheck(1, "...it is after them", player -> !HITS.isEmpty());
        // In the middle of something, and nobody to go after any more: done with it.
        so("after them", player -> {
            FoesTests.asTheyCome();
            MelonMimic.holdForTests = true;
        });
        left(20, "it waits", player -> mimic().act() == MelonMimic.Act.WAIT);
        so("SLAM, after them", player -> {
            mimic().forced = MelonMimic.Act.SLAM;
            anew();
        });
        serverUntil(100, "...in the middle of it", player -> mimic().act() == MelonMimic.Act.SLAM && ticks - since >= 8);
        so("...and from now on nothing to do with them", player -> set(others(MELON, "IGNORES")));
        serverUntil(200, "...done with it", player -> mimic().act() == MelonMimic.Act.WAIT);
        serverCheck(1, "...having hit nobody", player -> HITS.isEmpty());

        // Its red, on the screen of whoever it hits (the test's own).
        so("the test's own there, its red twice as long", player -> {
            set(knob(MELON, spit, FoeSkill.Knob.LASTS, 2));
            gone();
            MelonMimic.holdForTests = true;
        });
        commands(1, "gamemode survival");
        serverUntil(200, "it waits", player -> {
            player.setHealth(player.getMaxHealth());
            return mimic() != null && mimic().act() == MelonMimic.Act.WAIT;
        });
        so("SPIT", player -> mimic().forced = MelonMimic.Act.SPIT);
        until(200, "...its red", () -> MelonClient.splats() > 0);
        long[] from = {0, 0};
        step(1, () -> from[0] = net.minecraft.Util.getMillis());
        so("(no more of them)", player -> {
            shots().forEach(Entity::discard);
            player.setHealth(player.getMaxHealth());
        });
        until(300, "...gone", () -> MelonClient.splats() == 0);
        step(1, () -> check("...twice as long", is("its red, in ticks", (net.minecraft.Util.getMillis() - from[0]) / 50.0, 2 * MelonShot.BLINDS - 12, 2 * MelonShot.BLINDS + 20)));
        commands(1, "gamemode spectator");
        so("as it was", player -> {
            FoesTests.asTheyCome();
            MelonMimic.holdForTests = false;
            gone();
        });
    }
}
