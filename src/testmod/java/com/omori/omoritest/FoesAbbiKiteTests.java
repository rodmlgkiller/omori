package com.omori.omoritest;

import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbbiTentacle;
import com.omori.omorimod.abyss.AbyssLayout;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.balance.FoeDuel;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.AbyssSheets;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.KiteSheets;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.MariStory;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.kitekid.FlyingKite;
import com.omori.omorimod.kitekid.KiteKidEntity;
import com.omori.omorimod.kitekid.KiteKidFight;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * KITE KID and his kites, ABBI and her TENTACLES by the settings of OMORI's enemies (foe/book/KiteSheets, AbyssSheets): left with
 * someone who only stands there, and all they do written down, tick by tick. With nothing set, as they were before there was
 * anything to set (the numbers here are those they had in their own code); with something set, as it says.
 */
final class FoesAbbiKiteTests {

    private FoesAbbiKiteTests() {
    }

    static void sectionsAbbiKite(Minecraft mc) {
        kites(mc);
        abbis(mc);
        far();
    }

    private static final String KID = "kite_kid", KITE = "kids_kite", GLITCHED = "glitched_kite", ABBI = "abbi", TENTACLE = "abbi_tentacle", GUARD = "guard", GRABBER = "grabber";

    // ---------------------------------------------------------------- written down

    /** Something that went on: when (the world's time), of whom (its id; what it is), what it began to do or what came of it, and how much of that. */
    private record Line(long at, int who, String kind, String what, double much) {
    }

    /** What comes of what they do, among what they begin. */
    private static final Set<String> CAME = Set.of("HIT", "LIT", "ROW", "MENDED", "ANGRY", "CALM");
    private static final List<Line> DIARY = new ArrayList<>();
    private static final Map<Integer, String> DOING = new HashMap<>();
    private static final Map<Integer, Float> HEART = new HashMap<>();
    private static final Map<String, Integer> LEFT = new HashMap<>();
    private static final Set<Object> SEEN = new HashSet<>();
    /** Who stands there. */
    private static Fighter one;
    /** Ticks written down; of each glitched kite, all of them together; how many there were at most at once: of those, of the TENTACLES beside ABBI. */
    private static int ticks, kiteTicks, mostKites, mostTentacles;
    private static boolean listening, writing, clean;
    /** Done now and then meanwhile (every so many ticks). */
    private static Consumer<ServerLevel> chores;
    private static int every;

    /** From now on, all of it written down ({@code cleaned}: what their blows leave on whoever stands there taken off them at once, each blow as any other). */
    private static void write(boolean cleaned) {
        DIARY.clear();
        DOING.clear();
        HEART.clear();
        LEFT.clear();
        SEEN.clear();
        ticks = kiteTicks = mostKites = mostTentacles = 0;
        clean = cleaned;
        writing = true;
        if (listening) {
            return;
        }
        listening = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.Post.class, event -> {
            if (writing && one != null && event.getEntity() == one && event.getSource().getEntity() instanceof OmoriFoe foe && !kind(foe).isEmpty()) {
                // (ANGRY ones hit harder, as they come: as if they were not.)
                boolean angry = foe instanceof AbbiEntity abbi && abbi.angry() || foe instanceof AbbiTentacle tentacle && tentacle.angry();
                DIARY.add(new Line(foe.level().getGameTime(), foe.getId(), kind(foe), "HIT", event.getNewDamage() / one.getMaxHealth() / (angry ? 1.2 : 1)));
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ServerTickEvent.Post.class, event -> {
            if (writing && one != null) {
                tick(one.serverLevel());
            }
        });
    }

    private static void tick(ServerLevel level) {
        long now = level.getGameTime();
        int glitched = 0, tentacles = 0;
        for (OmoriFoe foe : there(level)) {
            String kind = kind(foe), does = does(foe);
            int id = foe.getId();
            if (!(does + "@" + began(foe)).equals(DOING.put(id, does + "@" + began(foe)))) {
                // (What each was at already as this began: nobody saw when it did.)
                DIARY.add(new Line(now, id, kind, ticks == 0 ? "BEFORE" : does, foe instanceof KiteKidEntity kid ? kid.happyTier() : 0));
            }
            if (foe instanceof FlyingKite) {
                glitched += kind.equals(GLITCHED) && foe.isAlive() ? 1 : 0;
                Float was = HEART.put(id, foe.getHealth());
                if (was != null && foe.getHealth() > was + foe.getMaxHealth() * 0.01F) {
                    DIARY.add(new Line(now, id, kind, "MENDED", (foe.getHealth() - was) / foe.getMaxHealth()));
                }
            } else if (foe instanceof AbbiEntity abbi) {
                for (AbbiEntity.Lunge lunge : abbi.lunges()) {
                    if (SEEN.add(lunge) && ticks > 0) DIARY.add(new Line(now, id, kind, "LIT", lunge.warns()));
                }
                for (AbbiEntity.Row row : abbi.rows()) {
                    if (SEEN.add(row) && ticks > 0) DIARY.add(new Line(now, id, kind, "ROW", row.bursts() - (int) now));
                }
                if (abbi.angry() != SEEN.contains("ANGRY")) {
                    if (ticks > 0) DIARY.add(new Line(now, id, kind, abbi.angry() ? "ANGRY" : "CALM", 0));
                    if (!SEEN.remove("ANGRY")) SEEN.add("ANGRY");
                }
            } else if (kind.equals(TENTACLE) && foe.isAlive()) {
                tentacles++;
            }
        }
        effect(now, "VULNERABLE", ModEffects.VULNERABLE);
        effect(now, "ATTACK_DOWN", ModEffects.ATTACK_DOWN);
        if (clean) {
            for (Holder<MobEffect> effect : List.of(ModEffects.VULNERABLE, ModEffects.ATTACK_DOWN, ModEffects.DEFENSE_DOWN, ModEffects.SPEED_DOWN)) {
                one.removeEffect(effect);
            }
            LEFT.clear();
        }
        ticks++;
        kiteTicks += glitched;
        mostKites = Math.max(mostKites, glitched);
        mostTentacles = Math.max(mostTentacles, tentacles);
        if (chores != null && ticks % every == 0) {
            chores.accept(level);
        }
    }

    /** That effect put on whoever stands there just now (again, or for the first time): for how long. */
    private static void effect(long now, String name, Holder<MobEffect> effect) {
        MobEffectInstance is = one.getEffect(effect);
        int left = is == null ? 0 : is.getDuration();
        Integer was = LEFT.put(name, left);
        if (left > (was == null ? 0 : was)) {
            DIARY.add(new Line(now, 0, "them", name, left));
        }
    }

    private static List<OmoriFoe> there(ServerLevel level) {
        return level.getEntitiesOfClass(OmoriFoe.class, one.getBoundingBox().inflate(64), foe -> !kind(foe).isEmpty());
    }

    private static String kind(Entity foe) {
        return foe instanceof AbbiTentacle tentacle && tentacle.role() != AbbiTentacle.Role.FIGHTER ? tentacle.role().name().toLowerCase(Locale.ROOT)
                : foe instanceof KiteKidEntity || foe instanceof FlyingKite || foe instanceof AbbiEntity || foe instanceof AbbiTentacle ? FoeBook.of(((OmoriFoe) foe).foeKind()).id : "";
    }

    private static String does(OmoriFoe foe) {
        return foe instanceof KiteKidEntity kid ? kid.state() == KiteKidEntity.State.FIGHT ? kid.action().name() : kid.state().name()
                : foe instanceof FlyingKite kite ? kite.move().name()
                : foe instanceof AbbiEntity abbi ? abbi.state() == AbbiEntity.State.FIGHT ? abbi.act().name() : abbi.state().name()
                : foe instanceof AbbiTentacle tentacle ? !tentacle.isAlive() ? "GONE" : tentacle.rising() ? "RISES" : tentacle.holding() ? "HOLDS" : tentacle.act().name() : "";
    }

    /** When it began what it does, where it says so (two of the same one right after the other are two). */
    private static long began(OmoriFoe foe) {
        long now = foe.level().getGameTime();
        return foe instanceof AbbiEntity abbi && abbi.act() != AbbiEntity.Act.NONE ? now - abbi.actTicks()
                : foe instanceof AbbiTentacle tentacle && tentacle.act() != AbbiTentacle.Act.IDLE && !tentacle.holding() && !tentacle.rising() ? now - tentacle.actTicks() : 0;
    }

    // ---------------------------------------------------------------- read

    /** What each of that kind did, one thing after another. */
    private static List<List<Line>> acts(String kind) {
        Map<Integer, List<Line>> each = new TreeMap<>();
        for (Line line : DIARY) {
            if (line.kind.equals(kind) && !CAME.contains(line.what)) each.computeIfAbsent(line.who, who -> new ArrayList<>()).add(line);
        }
        return List.copyOf(each.values());
    }

    /** ...each thing it did, once. */
    private static Set<String> does(String kind) {
        Set<String> does = new HashSet<>();
        acts(kind).forEach(acts -> acts.forEach(line -> does.add(line.what)));
        does.remove("BEFORE");
        return does;
    }

    /** How long each {@code what} of that kind's lasted, those that came right after {@code after} only (none: any). */
    private static List<Integer> lasted(String kind, String what, String... after) {
        List<Integer> all = new ArrayList<>();
        for (List<Line> acts : acts(kind)) {
            for (int i = after.length; i + 1 < acts.size(); i++) {
                boolean so = acts.get(i).what.equals(what);
                for (int n = 0; n < after.length && so; n++) {
                    so = acts.get(i - 1 - n).what.equals(after[n]);
                }
                if (so) all.add((int) (acts.get(i + 1).at - acts.get(i).at));
            }
        }
        return all;
    }

    /** From each {@code what} of that kind's to whatever it began next but those in {@code but}. */
    private static List<Integer> next(String kind, String what, Set<String> but) {
        List<Integer> all = new ArrayList<>();
        for (List<Line> acts : acts(kind)) {
            List<Line> begun = acts.stream().filter(line -> !but.contains(line.what)).toList();
            for (int i = 0; i + 1 < begun.size(); i++) {
                if (begun.get(i).what.equals(what)) all.add((int) (begun.get(i + 1).at - begun.get(i).at));
            }
        }
        return all;
    }

    /** From each time one of that kind did that to the next time it did. */
    private static List<Integer> again(String kind, String what) {
        List<Integer> all = new ArrayList<>();
        for (List<Line> acts : acts(kind)) {
            List<Line> those = acts.stream().filter(line -> line.what.equals(what)).toList();
            for (int i = 0; i + 1 < those.size(); i++) {
                all.add((int) (those.get(i + 1).at - those.get(i).at));
            }
        }
        return all;
    }

    private static List<Line> hits(String kind, String what) {
        List<Line> all = new ArrayList<>();
        Map<Integer, Line> doing = new HashMap<>();
        for (Line line : DIARY) {
            if (!line.kind.equals(kind)) {
                continue;
            }
            Line act = doing.get(line.who);
            if (line.what.equals("HIT")) {
                if (act != null && act.what.equals(what)) all.add(line);
            } else if (!CAME.contains(line.what)) {
                doing.put(line.who, line);
            }
        }
        return all;
    }

    /** How long after one of that kind began to do that each of its blows came. */
    private static List<Integer> blows(String kind, String what) {
        List<Integer> all = new ArrayList<>();
        for (Line hit : hits(kind, what)) {
            long began = DIARY.stream().filter(line -> line.who == hit.who && line.what.equals(what) && line.at <= hit.at).mapToLong(Line::at).max().orElse(-1);
            all.add((int) (hit.at - began));
        }
        return all;
    }

    /** ...of those, whoever they hit not flashing still from another (only what one is harder than that other is taken, then). */
    private static List<Line> whole(String kind, String what) {
        return hits(kind, what).stream().filter(hit -> DIARY.stream().noneMatch(other -> other != hit && other.what.equals("HIT") && other.at <= hit.at && other.at > hit.at - 11)).toList();
    }

    /** ...and the part of the HEART each of them took, in the middle. */
    private static double each(String kind, String what) {
        return whole(kind, what).stream().mapToDouble(Line::much).average().orElse(Double.NaN);
    }

    /** How many of that kind came at once, each time any did (but those there from the first). */
    private static List<Integer> came(String kind) {
        Map<Long, Integer> at = new TreeMap<>();
        Set<Integer> known = new HashSet<>();
        long first = DIARY.isEmpty() ? 0 : DIARY.getFirst().at;
        for (Line line : DIARY) {
            if (line.kind.equals(kind) && known.add(line.who) && line.at > first) at.merge(line.at, 1, Integer::sum);
        }
        return List.copyOf(at.values());
    }

    private static List<Line> lines(String kind, String what) {
        return DIARY.stream().filter(line -> line.kind.equals(kind) && line.what.equals(what)).toList();
    }

    /** All of them between those two, and {@code fewest} of them at least. */
    private static void are(List<String> wrong, String what, List<Integer> all, int fewest, int least, int most) {
        int from = all.stream().mapToInt(n -> n).min().orElse(-1), to = all.stream().mapToInt(n -> n).max().orElse(-1);
        boolean so = all.size() >= fewest && (all.isEmpty() || from >= least && to <= most);
        LOGGER.info("[OMORITEST] DIARY;{};{} times;{}..{} ({}..{} wanted){}", what, all.size(), from, to, least, most, so ? "" : ";NOT SO " + all.subList(0, Math.min(40, all.size())));
        if (!so) wrong.add(what + " " + all.size() + " times, " + from + ".." + to + " for " + least + ".." + most);
    }

    private static boolean none(List<String> wrong, String what) {
        LOGGER.info("[OMORITEST] {}: {} not so {}", what, wrong.size(), wrong);
        return wrong.isEmpty();
    }

    // ---------------------------------------------------------------- set

    /** What each thing that can be set of each thing they do is set to, all of them the same. */
    private record Times(double power, double many, double waits, double warning, double lasts) {

        double of(FoeSkill.Knob knob) {
            return switch (knob) {
                case POWER -> power;
                case MANY -> many;
                case WAIT -> waits;
                case WARNING -> warning;
                case LASTS -> lasts;
            };
        }

        /** ...of all those of those sheets. */
        FoeSettings on(FoeSettings all, String... ids) {
            for (String id : ids) {
                FoeSheet sheet = FoeBook.of(id);
                for (FoeSkill skill : sheet.skills()) {
                    for (FoeSkill.Knob knob : skill.knobs()) all = all.with(sheet, skill, knob, of(knob));
                }
            }
            return all;
        }

        int warned(int comes) {
            return Math.max(1, (int) Math.round(comes * warning));
        }

        int waited(int comes) {
            return (int) Math.round(comes * waits);
        }

        int last(int comes) {
            return (int) Math.round(comes * lasts);
        }

        int many(int comes) {
            return Math.max(1, (int) Math.round(comes * many));
        }
    }

    private static final Times AS_THEY_COME = new Times(1, 1, 1, 1, 1), MORE = new Times(0.5, 2, 2, 2, 2), LESS = new Times(2, 0.5, 0.5, 0.5, 0.5);
    /** What each of their blows took as they come (of the HEART of an OMORI of their level), by whose and of what. */
    private static final Map<String, Double> TOOK = new HashMap<>();

    /** What each of those blows takes: that share of the HEART; or, of what it took as they come, as many times as it is set to. */
    private static void takes(List<String> wrong, String kind, String what, double share, Times times) {
        double each = each(kind, what), was = TOOK.getOrDefault(kind + what, share), much = times == AS_THEY_COME ? each / share : each / was / times.power;
        int many = whole(kind, what).size();
        // (A handful of them: each a fifth more or less, as luck has it.)
        boolean so = many < 4 || Math.abs(much - 1) < (many < 12 ? 0.2 : 0.14);
        LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TAKES;%s;%s;%d blows;%.4f each;%.3f its sheet's;x%.2f of what it should%s", kind, what, many, each, share, much, so ? "" : ";NOT SO"));
        if (times == AS_THEY_COME && many >= 4) TOOK.put(kind + what, each);
        if (!so) wrong.add(what + " takes " + each);
    }

    private static void gone() {
        writing = false;
        chores = null;
        FoesTests.stands(null);
        if (one != null) {
            TestPlayers.leave(one);
            one = null;
        }
    }

    /** Someone who only stands there: an OMORI of that level, or (0) a player who is none, in leather. */
    private static void comes(String what, int omoriLevel, Supplier<Vec3> at, float yaw) {
        serverCheck(1, what, player -> {
            gone();
            one = omoriLevel > 0 ? Fighter.omori(player.serverLevel(), at.get(), yaw, omoriLevel, KnifeKind.SHINY) : Fighter.player(player.serverLevel(), at.get(), yaw, BalanceTests.LEATHER);
            one.whole();
            return true;
        });
    }

    /** Left with them so for that many ticks, as fast as they go by, all of it written down. */
    private static void left(int howLong, boolean cleaned, Supplier<FoeSettings> set, Consumer<ServerLevel> before, int choresEvery, Consumer<ServerLevel> now) {
        serverCheck(1, "(left with them for " + howLong + " ticks)", player -> {
            FoesTests.set(all -> set.get());
            before.accept(one.serverLevel());
            one.whole();
            every = choresEvery;
            chores = now;
            write(cleaned);
            FoesTests.stands(one);
            return true;
        });
        step(1, () -> command("tick rate 300"));
        serverUntil(4000, "(...so long)", player -> FoesTests.stood() >= howLong);
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "(enough)", player -> {
            writing = false;
            chores = null;
            return one.isAlive();
        });
    }

    // ---------------------------------------------------------------- KITE KID and his kites

    /** Where they stand on his island: near enough for him to turn round to them, room round them (map 100: 16, 11). */
    private static Vec3 onTheIsland() {
        HsWorld.Placement at = HsWorld.placement(KiteKidFight.MAP);
        return new Vec3(at.blockX(16) + 1.0, at.y() + 1, at.blockZ(11) + 1.0);
    }

    private static KiteKidEntity kid(ServerPlayer player) {
        return KiteKidFight.kid(player.serverLevel());
    }

    private static boolean fights(ServerPlayer player) {
        return kid(player) != null && kid(player).state() == KiteKidEntity.State.FIGHT;
    }

    /** ...with an OMORI of his own level, whichever it is this time (a sheet's figures are those for one of theirs). */
    private static boolean fightsOneOfHis(ServerPlayer player) {
        if (fights(player)) {
            OmoriExp.setLevelAndSync(one, kid(player).omoriLevel());
            one.whole();
        }
        return fights(player);
    }

    /** To his island, this client only watching (nobody to him): he is there once someone he may go after is. */
    private static void toTheIsland() {
        step(1, () -> SceneScreen.speed = 10);
        commands(1, "tick rate 20", "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s", "emotion @s neutral", "mari reset",
                "clear @s", "time set day", "weather clear", "vastforest unlock all", "kitekid @s reset");
        serverCheck(5, "(\"Mari?\" at her picnic; all of them as they come, told nothing)", player -> {
            gone();
            FoesTests.asTheyCome();
            KiteKidEntity.holdForTests = FlyingKite.holdForTests = false;
            KiteKidEntity.forceForTests = null;
            FlyingKite.forceForTests = null;
            var mari = MariStory.find(player.server);
            if (mari != null && !mari.isPassenger()) {
                mari.setOwner(null);
                mari.setWaitingFor(null);
                mari.getNavigation().stop();
                Vec3 picnic = MariStory.picnic();
                mari.moveTo(picnic.x, picnic.y, picnic.z, 0, 0);
            }
            return true;
        });
        commands(1, "gamemode spectator", forestTp(KiteKidFight.MAP, 16.5F, 17, HsWorld.placement(KiteKidFight.MAP).y() + 7, 180, 30));
        serverUntil(400, "(his island there)", player -> Headspace.isIn(player.level())
                && !player.serverLevel().getBlockState(BlockPos.containing(KiteKidFight.spot()).below()).getCollisionShape(player.serverLevel(), BlockPos.containing(KiteKidFight.spot()).below()).isEmpty());
        serverCheck(20, "(none of them there from before)", player -> {
            if (kid(player) != null) {
                kid(player).discard();
            }
            player.serverLevel().getEntitiesOfClass(FlyingKite.class, player.getBoundingBox().inflate(64)).forEach(Entity::discard);
            return true;
        });
        serverCheck(20, "(...nor now)", player -> kid(player) == null && KiteKidFight.kidsKite(player.serverLevel()) == null && KiteKidFight.glitchedKites(player.serverLevel()).isEmpty());
    }

    /** As he was at first: unhurt, feeling nothing, no glitched kites about, KID'S KITE in need of mending. */
    private static void fresh(ServerLevel level, double heart) {
        KiteKidEntity kid = KiteKidFight.kid(level);
        kid.setHealth((float) (kid.getMaxHealth() * heart));
        kid.calmForTests();
        mend(level);
    }

    private static void mend(ServerLevel level) {
        EmotionUtil.setAndSync(KiteKidFight.kid(level), Emotion.NEUTRAL);
        KiteKidFight.glitchedKites(level).forEach(Entity::discard);
        FlyingKite kite = KiteKidFight.kidsKite(level);
        if (kite != null) {
            kite.setHealth(kite.getMaxHealth() * 0.3F);
        }
    }

    /** All that KITE KID and his kites did, so set; under half his HEART or not; so many blows of his at least. */
    private static List<String> kiteKidDoes(Times set, boolean worse, boolean calls, int fewest) {
        List<String> wrong = new ArrayList<>();
        int few = Math.min(2, fewest);
        int windUp = set.warned(worse ? 7 : 10);
        are(wrong, "his blow, from its wind-up", blows(KID, "SWIPE"), fewest, windUp, windUp);
        are(wrong, "his blow, all of it", lasted(KID, "SWIPE"), fewest, windUp + 8, windUp + 8);
        // (As happy as he is, the sooner.)
        List<Integer> rests = new ArrayList<>(), off = new ArrayList<>();
        int least = worse ? 16 : 26, most = worse ? 29 : 43;
        for (List<Line> acts : acts(KID)) {
            for (int i = 1; i + 1 < acts.size(); i++) {
                Line rest = acts.get(i);
                if (!rest.what.equals("NONE")) continue;
                int is = (int) (acts.get(i + 1).at - rest.at);
                float calm = 1 - 0.1F * (float) rest.much;
                if (acts.get(i - 1).what.equals("SWIPE")) {
                    rests.add(is);
                    if (is < set.waited(Math.round(least * calm)) || is > set.waited(Math.round(most * calm))) off.add(is);
                } else if (is < Math.round(least * calm)) {
                    off.add(is);
                }
            }
        }
        are(wrong, "the wait after his blow", rests, fewest, 1, set.waited(most));
        are(wrong, "...those not as happy as he was has them", off, 0, 0, off.isEmpty() ? 0 : -1);
        are(wrong, "aiming a RUSH", lasted(KID, "RUSH_AIM", "NONE"), few, set.warned(worse ? 14 : 20), set.warned(worse ? 14 : 20));
        are(wrong, "aiming another right after it", lasted(KID, "RUSH_AIM", "RUSH"), set.many(worse ? 2 : 1) > 1 ? few : 0, set.warned(10), set.warned(10));
        are(wrong, "his RUSH", lasted(KID, "RUSH"), few, 2, 14);
        are(wrong, "dizzy after it", lasted(KID, "DIZZY"), few, set.last(worse ? 26 : 34), set.last(worse ? 26 : 34));
        int rushes = 0, dizzy = 0;
        for (List<Line> acts : acts(KID)) {
            for (Line line : acts) {
                rushes += line.what.equals("RUSH") ? 1 : 0;
                dizzy += line.what.equals("DIZZY") ? 1 : 0;
            }
        }
        int each = set.many(worse ? 2 : 1);
        LOGGER.info("[OMORITEST] DIARY;{} RUSHES, dizzy {} times, {} in a row wanted", rushes, dizzy, each);
        if (Math.abs(rushes - each * dizzy) > each) wrong.add(rushes + " RUSHES, dizzy " + dizzy + " times");
        if (calls) {
            are(wrong, "bragging", lasted(KID, "BRAG"), 1, set.warned(30), set.warned(30));
            are(wrong, "...and again", again(KID, "BRAG"), 0, set.waited(260), 100000);
            are(wrong, "calling his kites", lasted(KID, "CALL"), 1, set.warned(20), set.warned(20));
            are(wrong, "...and again", again(KID, "CALL"), 0, set.waited(worse ? 300 : 420), 100000);
            are(wrong, "...so many of them", came(GLITCHED), 1, 1, set.many(worse ? 3 : 2));
            if (came(GLITCHED).stream().noneMatch(n -> n == set.many(worse ? 3 : 2)) || mostKites > set.many(4)) wrong.add(mostKites + " kites at once, called " + came(GLITCHED));
        } else if (!lines(KID, "BRAG").isEmpty() || !lines(KID, "CALL").isEmpty() || mostKites > 0) {
            wrong.add("he brags or calls his kites: " + mostKites);
        }
        are(wrong, "mending his kite", lasted(KID, "REPAIR"), worse ? 0 : 1, set.warned(40), set.warned(40));
        are(wrong, "...and again", again(KID, "REPAIR"), 0, set.waited(400), 100000);
        List<Line> mended = lines(KITE, "MENDED");
        LOGGER.info("[OMORITEST] DIARY;KID'S KITE mended by {}", mended.stream().map(Line::much).toList());
        if (!worse && mended.isEmpty() || mended.stream().anyMatch(line -> Math.abs(line.much - 0.25 * set.power) > 0.01)) wrong.add("mended by " + mended);

        are(wrong, "KID'S KITE about to dive", lasted(KITE, "SWOOP_AIM"), few, set.warned(14), set.warned(14));
        are(wrong, "...round them after a dive", lasted(KITE, "CIRCLE", "CLIMB", "SWOOP"), few, set.waited(50), set.waited(79));
        are(wrong, "...round them after a FLY", lasted(KITE, "CIRCLE", "CLIMB", "GROUNDED"), 1, 50, 79);
        are(wrong, "...going up", lasted(KITE, "FLY_UP"), 1, 18, 18);
        are(wrong, "...its shadow after them", lasted(KITE, "SHADOW"), 1, set.warned(40), set.warned(40));
        are(wrong, "...staying put", lasted(KITE, "LOCK"), 1, set.warned(16), set.warned(16));
        are(wrong, "...lying there", lasted(KITE, "GROUNDED"), 1, set.last(34), set.last(34));
        are(wrong, "a glitched kite about to dive", lasted(GLITCHED, "SWOOP_AIM"), calls ? 3 : 0, set.warned(10), set.warned(10));
        are(wrong, "...round them after a dive", lasted(GLITCHED, "CIRCLE", "CLIMB"), calls ? 3 : 0, set.waited(40), set.waited(69));
        takes(wrong, KID, "SWIPE", 0.12, set);
        takes(wrong, KID, "RUSH", 0.18, set);
        takes(wrong, KITE, "SWOOP", 0.1, set);
        takes(wrong, KITE, "SLAM", 0.2, set);
        takes(wrong, GLITCHED, "SWOOP", 0.06, set);
        return wrong;
    }

    /** What those of that kind took of whoever stood there, of their HEART a second. */
    private static double took(String kind, int ofTicks) {
        return DIARY.stream().filter(line -> line.kind.equals(kind) && line.what.equals("HIT")).mapToDouble(Line::much).sum() / Math.max(1, ofTicks) * 20;
    }

    /** ...and would have by themselves: as many of each of their blows, each taking all it takes. */
    private static double alone(String kind, int ofTicks, String... blows) {
        double all = 0;
        for (String blow : blows) {
            if (!whole(kind, blow).isEmpty()) all += hits(kind, blow).size() * each(kind, blow);
        }
        return all / Math.max(1, ofTicks) * 20;
    }

    private static double told(String id, FoePlace place, int level) {
        return FoeDuel.takes(FoeSettings.AS_IT_COMES, FoeBook.of(id), place, level, 1, new FoeDuel.Rival(level, null, 0), 60);
    }

    private static boolean told(String what, double told, double took) {
        LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TOLD;%s;%.4f of the HEART a second;%.4f in the game;x%.2f", what, told, took, told / took));
        return told / took > 0.6 && told / took < 1.7;
    }

    /** How much of what he goes at them with was a RUSH (however many in a row), not a blow; as he comes ({@code rushed}). */
    private static double rushes() {
        return (double) lines(KID, "DIZZY").size() / Math.max(1, lines(KID, "DIZZY").size() + lines(KID, "SWIPE").size());
    }

    private static double rushed;

    private static FoeSettings off(FoeSettings all, FoeSheet sheet, FoeSkill... skills) {
        for (FoeSkill skill : skills) all = all.with(FoeSettings.does(sheet, skill), false);
        return all;
    }

    private static void kites(Minecraft mc) {
        section("foes.kite");
        toTheIsland();
        comes("(an OMORI by him, who only stands there)", 10, FoesAbbiKiteTests::onTheIsland, 180);
        serverUntil(400, "(he turns round to them: the fight)", FoesAbbiKiteTests::fightsOneOfHis);
        left(4800, false, () -> FoeSettings.AS_IT_COMES, level -> fresh(level, 1), 1000, null);
        serverCheck(1, "nothing set: all that KITE KID and his kites do as they did it", player -> {
            rushed = rushes();
            return none(kiteKidDoes(AS_THEY_COME, false, true, 8), "KITE KID");
        });
        serverCheck(1, "what is told of a fight with him is what they take of one who stands there", player -> {
            int of = kid(player).omoriLevel();
            FoesTests.toldAsItIs(FoeBook.of(KID), FoePlace.KITE_ISLAND, of);
            double kite = told(KITE, FoePlace.KITE_ISLAND, of), glitched = told(GLITCHED, FoePlace.KITE_ISLAND, of), all = told(KID, FoePlace.KITE_ISLAND, of);
            double his = took(KID, ticks), its = took(KITE, ticks), theirs = took(GLITCHED, kiteTicks);
            LOGGER.info("[OMORITEST] ...{} ticks; {} of glitched kites, {} at once at most", ticks, kiteTicks, mostKites);
            // (Each of them is told of by itself, where nobody else's blow would leave whoever it hits flashing still. Two glitched kites
            // about him in what is told of him: more of them about whoever lets them be.)
            return told("KID'S KITE", kite, alone(KITE, ticks, "SWOOP", "SLAM")) & told("a GLITCHED KITE", glitched, alone(GLITCHED, kiteTicks, "SWOOP"))
                    & told("all of them", all, his + its + 2 * theirs);
        });
        left(2400, false, () -> FoeSettings.AS_IT_COMES, level -> fresh(level, 0.45), 800, FoesAbbiKiteTests::mend);
        serverCheck(1, "...and under half his HEART", player -> none(kiteKidDoes(AS_THEY_COME, true, true, 6), "KITE KID, worse"));

        section("foes.kite_set");
        toTheIsland();
        comes("(an OMORI by him, who only stands there)", 10, FoesAbbiKiteTests::onTheIsland, 180);
        serverUntil(400, "(he turns round to them: the fight)", FoesAbbiKiteTests::fightsOneOfHis);
        left(5400, false, () -> MORE.on(FoeSettings.AS_IT_COMES, KID, KITE, GLITCHED), level -> fresh(level, 1), 900, FoesAbbiKiteTests::mend);
        serverCheck(1, "all of it seen coming for twice as long, twice as long between, half as strong, twice as many, twice as long what it leaves: so it is", player ->
                none(kiteKidDoes(MORE, false, true, 6), "KITE KID, more"));
        // (His RUSH as often as it comes: twice as often, he hardly swings at them. Seen by itself, after this.)
        left(3000, false, () -> off(LESS.on(FoeSettings.AS_IT_COMES, KID, KITE, GLITCHED), FoeBook.of(KID), KiteSheets.KITE_KID_BRAG, KiteSheets.KITE_KID_CALL)
                .with(FoeBook.of(KID), KiteSheets.KITE_KID_RUSH, FoeSkill.Knob.WAIT, 1), level -> fresh(level, 1), 800, FoesAbbiKiteTests::mend);
        serverCheck(1, "all of it half of that, twice as strong; no BRAG, no glitched kites: so it is", player -> none(kiteKidDoes(LESS, false, false, 6), "KITE KID, less"));
        left(4800, false, () -> FoeSettings.AS_IT_COMES.with(FoeBook.of(KID), KiteSheets.KITE_KID_RUSH, FoeSkill.Knob.WAIT, 0.5), level -> fresh(level, 1), 1600, FoesAbbiKiteTests::mend);
        serverCheck(1, "his RUSH with half as long between: more of them than blows", player -> {
            LOGGER.info("[OMORITEST] a RUSH {} of the times it is that or a blow, {} as he comes", rushes(), rushed);
            return rushes() > rushed + 0.1;
        });
        left(3600, false, () -> FoeSettings.AS_IT_COMES.with(FoeBook.of(KID), KiteSheets.KITE_KID_RUSH, FoeSkill.Knob.WAIT, 4), level -> fresh(level, 1), 1200, FoesAbbiKiteTests::mend);
        serverCheck(1, "...four times as long: fewer", player -> {
            LOGGER.info("[OMORITEST] a RUSH {} of the times it is that or a blow, {} as he comes", rushes(), rushed);
            return rushes() < rushed - 0.2;
        });
        // What is seen of it: his RUSH and the FLY, each seen coming for twice as long, drawn as far on at the half of it as they were at the half of theirs.
        List<Float> ages = new ArrayList<>(), shadows = new ArrayList<>();
        serverCheck(1, "(he and his kite told what to do, seen coming for twice as long)", player -> {
            FoesTests.set(all -> MORE.on(all, KID, KITE));
            fresh(player.serverLevel(), 1);
            KiteKidFight.kidsKite(player.serverLevel()).calmForTests();
            FoesTests.stands(one);
            KiteKidEntity.holdForTests = FlyingKite.holdForTests = true;
            KiteKidEntity.forceForTests = KiteKidEntity.Action.RUSH_AIM;
            return true;
        });
        until(60, "(he aims a RUSH)", () -> seen(mc, KiteKidEntity.class) instanceof KiteKidEntity kid && kid.action() == KiteKidEntity.Action.RUSH_AIM);
        step(1, () -> {
            Vec3 them = onTheIsland(), him = seen(mc, KiteKidEntity.class).position();
            cameraAt(them.lerp(him, 0.5).add(5, 7, 5), them.lerp(him, 0.5));
        });
        int[] shot = {0};
        // (Seen whole: with the server ahead of who watches, as it is when it was held up, some ticks of it are not: then the next one. Two in
        // a row, so set: the second of them aimed for less.)
        until(900, "...his RUSH aimed, all of it seen", () -> {
            KiteKidEntity kid = (KiteKidEntity) seen(mc, KiteKidEntity.class);
            if (kid.action() != KiteKidEntity.Action.RUSH_AIM) {
                if (ages.size() >= 36) return true;
                if (ages.size() > 22) LOGGER.info("[OMORITEST] (one of which {} ticks were seen)", ages.size());
                ages.clear();
                shot[0] = 0;
                KiteKidEntity.forceForTests = KiteKidEntity.Action.RUSH_AIM;
                return false;
            }
            ages.add(kid.actionAge(0));
            if (++shot[0] == 16) screenshot("omoritest_foes_rush_aim_twice.png");
            if (shot[0] == 32) screenshot("omoritest_foes_rush_set_twice.png");
            return false;
        });
        step(1, () -> {
            KiteKidEntity.forceForTests = null;
            LOGGER.info("[OMORITEST] ...its picture's ticks as it was seen: {}", ages);
            check("...its picture as slow: each tick half a tick of it, as far on as he goes as ever", ages.getLast() > 17.5F && ages.getLast() <= 20
                    && ages.getLast() - ages.getFirst() < 0.55F * ages.size());
        });
        serverCheck(1, "(KID'S KITE's FLY)", player -> {
            FlyingKite.forceForTests = FlyingKite.Move.FLY_UP;
            return true;
        });
        until(60, "...its shadow", () -> seenKite(mc) != null && seenKite(mc).move() == FlyingKite.Move.SHADOW);
        step(1, () -> {
            Vec3 them = onTheIsland();
            cameraAt(them.add(3.5, 7, 3.5), them);
            shot[0] = 0;
        });
        until(120, "...after them", () -> {
            if (seenKite(mc).move() != FlyingKite.Move.SHADOW) return true;
            shadows.add(seenKite(mc).shadowSet(0));
            if (++shot[0] == 36) screenshot("omoritest_foes_shadow_twice.png");
            return false;
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] ...how much of it was set as it was seen: {}", shadows);
            check("...its shadow as slow to set, and set as it stays put", shadows.size() > 55 && shadows.getLast() > 0.93F && shadows.getLast() <= 1 && shadows.get(shadows.size() / 2) < 0.62F);
            cameraAt(null, null);
        });
        serverCheck(1, "(nobody tells them what to do)", player -> {
            KiteKidEntity.holdForTests = FlyingKite.holdForTests = false;
            return true;
        });
        // (Once under half his HEART he is so for good: last.)
        left(1500, false, () -> off(off(FoeSettings.AS_IT_COMES, FoeBook.of(KID), KiteSheets.KITE_KID_BRAG, KiteSheets.KITE_KID_CALL, KiteSheets.KITE_KID_RUSH, KiteSheets.KITE_KID_REPAIR),
                FoeBook.of(KITE), KiteSheets.KITE_FLY), level -> fresh(level, 0.45), 800, FoesAbbiKiteTests::mend);
        serverCheck(1, "nothing but their blows left to them, under half his HEART: those, and nothing stops", player -> {
            Set<String> does = does(KID);
            LOGGER.info("[OMORITEST] he does {}; {} blows of his, {} dives of KID'S KITE", does, hits(KID, "SWIPE").size(), lines(KITE, "SWOOP").size());
            return does.equals(Set.of("NONE", "SWIPE")) && hits(KID, "SWIPE").size() >= 8 && lines(KITE, "SWOOP").size() >= 6 && lines(KITE, "FLY_UP").isEmpty();
        });
        serverCheck(1, "(as they come again)", player -> {
            FoesTests.asTheyCome();
            gone();
            return true;
        });

        section("foes.kite_others");
        toTheIsland();
        serverCheck(1, "(he of level 20 there; his glitched kites of 5 or 6; twice the EXP, three times the CLAMS)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.levels(FoeBook.of(KID), FoePlace.KITE_ISLAND), List.of(20, 20)).with(FoeSettings.levels(FoeBook.of(GLITCHED), FoePlace.KITE_ISLAND), List.of(5, 6))
                    .with(FoeSettings.of(FoeBook.of(KID)), FoeStat.EXP, 2).with(FoeSettings.of(FoeBook.of(KID)), FoeStat.CLAMS, 3));
            return true;
        });
        comes("(an OMORI of level 10 by him)", 10, FoesAbbiKiteTests::onTheIsland, 180);
        serverUntil(400, "(the fight)", player -> fights(player));
        serverCheck(1, "he is of level 20, KID'S KITE with him", player -> {
            KiteKidEntity.holdForTests = true;
            kid(player).calmForTests();
            KiteKidEntity.forceForTests = KiteKidEntity.Action.CALL;
            return kid(player).omoriLevel() == 20 && KiteKidFight.kidsKite(player.serverLevel()).omoriLevel() == 20;
        });
        serverUntil(100, "...the glitched kites he calls of level 6", player -> KiteKidFight.glitchedKites(player.serverLevel()).size() == 2
                && KiteKidFight.glitchedKites(player.serverLevel()).stream().allMatch(kite -> kite.omoriLevel() == 6));
        serverCheck(1, "beaten, he gives them twice the EXP and three times the CLAMS", player -> {
            KiteKidEntity.holdForTests = false;
            KiteKidEntity kid = kid(player);
            int exp = OmoriExp.getTotal(one), clams = ClamsUtil.get(one), worth = ClamsUtil.worth(kid);
            kid.invulnerableTime = 0;
            kid.hurt(one.damageSources().playerAttack(one), 100000);
            int gotExp = OmoriExp.getTotal(one) - exp, gotClams = ClamsUtil.get(one) - clams;
            LOGGER.info("[OMORITEST] got {} EXP, {} CLAMS (he was worth {})", gotExp, gotClams, worth);
            return !kid.isAlive() && gotExp == 2000 && gotClams == 3 * 350 + worth && KiteKidFight.beatenBy(one);
        });
        serverCheck(60, "(as he comes again; a player who is no OMORI by him)", player -> {
            FoesTests.asTheyCome();
            return true;
        });
        comes("(...in leather)", 0, FoesAbbiKiteTests::onTheIsland, 180);
        serverCheck(80, "as he comes he is not there for those who are no OMORI", player -> kid(player) == null && one.isAlive());
        serverCheck(1, "(set to leave them alone until they hit him)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.others(FoeBook.of(KID)), "DEFENDS"));
            return true;
        });
        serverUntil(200, "...he is there, at the edge", player -> kid(player) != null && kid(player).state() == KiteKidEntity.State.IDLE);
        serverCheck(80, "...nothing to do with them, near as they are", player -> kid(player).state() == KiteKidEntity.State.IDLE);
        serverCheck(1, "(they hit him)", player -> {
            kid(player).hurt(one.damageSources().playerAttack(one), 1);
            return kid(player).getHealth() == kid(player).getMaxHealth();
        });
        serverUntil(200, "...he turns round to them: the fight", player -> fights(player));
        left(900, false, () -> FoeSettings.AS_IT_COMES.with(FoeSettings.others(FoeBook.of(KID)), "DEFENDS"), level -> fresh(level, 1), 1000, null);
        serverCheck(1, "...he and his kite after them", player -> {
            LOGGER.info("[OMORITEST] {} blows of his, {} of KID'S KITE", lines(KID, "HIT").size(), lines(KITE, "HIT").size());
            return lines(KID, "HIT").size() >= 4 && lines(KITE, "HIT").size() >= 2;
        });
        left(900, false, () -> FoeSettings.AS_IT_COMES.with(FoeSettings.others(FoeBook.of(KID)), "ATTACKS").with(FoeSettings.others(FoeBook.of(KITE)), "IGNORES"), level -> fresh(level, 1), 1000, null);
        serverCheck(1, "...his kite set to leave them alone: he alone", player -> {
            LOGGER.info("[OMORITEST] {} blows of his, {} of KID'S KITE", lines(KID, "HIT").size(), lines(KITE, "HIT").size());
            return lines(KID, "HIT").size() >= 4 && lines(KITE, "HIT").isEmpty();
        });
        serverCheck(1, "beaten by them: never there for them again; no CLAMS nor LOST DATA (those are OMORI's)", player -> {
            KiteKidEntity kid = kid(player);
            kid.invulnerableTime = 0;
            kid.hurt(one.damageSources().playerAttack(one), 100000);
            return !kid.isAlive() && KiteKidFight.beatenBy(one) && ClamsUtil.get(one) == 0 && OmoriExp.getTotal(one) == 0;
        });
        // As he comes, with an OMORI to fight: whoever is beside them is in the way of his blows, as ever.
        Fighter[] omori = new Fighter[1];
        serverCheck(60, "(as he comes; an OMORI by him, and right beside them a player who is none)", player -> {
            FoesTests.asTheyCome();
            gone();
            one = Fighter.player(player.serverLevel(), onTheIsland().add(0.9, 0, 0), 180, BalanceTests.LEATHER);
            omori[0] = Fighter.omori(player.serverLevel(), onTheIsland(), 180, 10, KnifeKind.SHINY);
            return true;
        });
        serverUntil(400, "(the fight)", player -> fights(player));
        serverCheck(1, "(whoever is no OMORI not in it, as he comes)", player -> KiteKidFight.fighters(player.serverLevel()).equals(List.of(omori[0])));
        left(1200, false, () -> FoeSettings.AS_IT_COMES, level -> {
            fresh(level, 1);
            omori[0].whole();
        }, 20, level -> omori[0].setHealth(omori[0].getMaxHealth()));
        serverCheck(1, "...in the way of his blows, and of his kite's", player -> {
            LOGGER.info("[OMORITEST] {} blows of his, {} of KID'S KITE, {} of glitched ones on whoever is no OMORI", lines(KID, "HIT").size(), lines(KITE, "HIT").size(), lines(GLITCHED, "HIT").size());
            return lines(KID, "HIT").size() >= 3 && lines(KITE, "HIT").size() + lines(GLITCHED, "HIT").size() >= 1;
        });
        serverCheck(1, "(all of it as it was)", player -> {
            TestPlayers.leave(omori[0]);
            gone();
            FoesTests.asTheyCome();
            return true;
        });
        commands(60, "gamemode creative", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "gamerule sendCommandFeedback true");
    }

    /** The first of that class this client sees about, or null. */
    private static <T extends Entity> T seen(Minecraft mc, Class<T> of) {
        List<T> all = mc.level.getEntitiesOfClass(of, mc.player.getBoundingBox().inflate(64));
        return all.isEmpty() ? null : all.getFirst();
    }

    private static FlyingKite seenKite(Minecraft mc) {
        return mc.level.getEntitiesOfClass(FlyingKite.class, mc.player.getBoundingBox().inflate(64), kite -> kind(kite).equals(KITE)).stream().findFirst().orElse(null);
    }

    // ---------------------------------------------------------------- ABBI and her TENTACLES

    private static final double FLOOR = AbyssLayout.Floor.FINAL.y + 1;

    /** In the middle of her lair, all four of her TENTACLES within reach. */
    private static Vec3 amongThem() {
        return new Vec3(AbyssLayout.ABBI_X - 9.5, FLOOR, AbyssLayout.ABBI_Z + 0.5);
    }

    /** Right before her, where she is struck at by hand from. */
    private static Vec3 beforeHer() {
        return new Vec3(AbyssLayout.ABBI_X - 3.5, FLOOR, AbyssLayout.ABBI_Z + 0.5);
    }

    private static AbbiEntity abbi(ServerPlayer player) {
        return AbyssTests.abbiOf(player);
    }

    private static List<AbbiTentacle> beside(ServerPlayer player) {
        return AbyssTests.tentaclesOf(player).stream().filter(tentacle -> tentacle.role() == AbbiTentacle.Role.FIGHTER).toList();
    }

    /** ...all those of theirs are set to come, but for how often what is not their usual blow does: that as it comes. */
    private static FoeSettings blowsAlone(FoeSettings all, String... ids) {
        for (String id : ids) {
            FoeSheet sheet = FoeBook.of(id);
            for (FoeSkill skill : sheet.skills()) {
                if (!skill.always() && skill.knobs().contains(FoeSkill.Knob.WAIT)) all = all.with(sheet, skill, FoeSkill.Knob.WAIT, 1);
            }
        }
        return all;
    }

    /** To her lair, this client only watching; she as before she was ever fought. */
    private static void toHerLair() {
        step(1, () -> SceneScreen.speed = 1);
        commands(1, "tick rate 20", "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s", "emotion @s neutral", "clear @s");
        serverCheck(1, "(to ABBI's lair; she there, as before she was ever fought)", player -> {
            gone();
            FoesTests.asTheyCome();
            player.setHealth(player.getMaxHealth());
            TheAbyss.revive(player.server);
            TheAbyss.sendTo(player, new Vec3(AbyssLayout.ABBI_X - 22.5, FLOOR, AbyssLayout.ABBI_Z), -90);
            return true;
        });
        commands(20, "gamemode spectator");
        serverUntil(400, "(there, asleep)", player -> abbi(player) != null && abbi(player).state() == AbbiEntity.State.ASLEEP);
    }

    private static void herFight(int level, Supplier<Vec3> at) {
        comes("(" + (level > 0 ? "an OMORI of level " + level : "a player who is no OMORI") + " before her, who only stands there)", level, at, -90);
        serverUntil(500, "(she wakes: the fight)", player -> abbi(player) != null && abbi(player).state() == AbbiEntity.State.FIGHT);
    }

    /** All that ABBI and her TENTACLES did, so set. */
    private static List<String> abbiDoes(Times set, int fewest) {
        List<String> wrong = new ArrayList<>();
        // (Not each of them takes anything: whoever it is for may be flashing still from a TENTACLE's, a harder one.)
        are(wrong, "her ATTACK, from its first shudder", blows(ABBI, "ATTACK"), 1, set.warned(31), set.warned(31));
        are(wrong, "...all of it", lasted(ABBI, "ATTACK"), 3, set.warned(31) + 12, set.warned(31) + 12);
        // (Longer, if whoever it would be for is held as her turn comes.)
        List<Integer> next = next(ABBI, "ATTACK", Set.of("NONE")).stream().sorted().toList();
        are(wrong, "...from one to what she does next", next, 3, set.waited(80), 100000);
        if (!next.isEmpty() && next.get(next.size() / 2) > set.waited(99)) wrong.add("from one ATTACK to what is next: " + next);
        List<Line> rows = lines(ABBI, "ROW");
        are(wrong, "ERUPT's rows, from as they are seen", rows.stream().map(line -> (int) line.much).toList(), 2, set.warned(18), set.warned(24));
        if (rows.stream().anyMatch(line -> line.much != set.warned(18) && line.much != set.warned(24))) wrong.add("ERUPT's rows");
        are(wrong, "ERUPT's blows that come as a row of it does", hits(ABBI, "ERUPT").stream().map(hit -> rows.stream().anyMatch(row -> row.at + row.much == hit.at) ? 1 : 0).toList(), 1, 1, 1);
        List<Line> lit = lines(ABBI, "LIT");
        are(wrong, "LUNGE's spots, from as each is lit", lit.stream().map(line -> (int) line.much).toList(), 6, set.warned(17), set.warned(17));
        are(wrong, "LUNGE's blows that come as one of those does", hits(ABBI, "LUNGE").stream().map(hit -> lit.stream().anyMatch(spot -> spot.at + set.warned(17) == hit.at) ? 1 : 0).toList(), 3, 1, 1);
        are(wrong, "spots in each LUNGE", in(ABBI, "LUNGE", "LIT"), 2, set.many(3), set.many(8));
        are(wrong, "rows in each ERUPT", in(ABBI, "ERUPT", "ROW"), 2, set.many(1), set.many(2));
        List<Integer> angry = new ArrayList<>();
        for (Line line : lines(ABBI, "ANGRY")) {
            lines(ABBI, "CALM").stream().filter(calm -> calm.at > line.at).findFirst().ifPresent(calm -> angry.add((int) (calm.at - line.at)));
        }
        are(wrong, "ANGRY at her order", angry, 1, set.last(300) + 1, set.last(300) + 1);
        List<Integer> back = new ArrayList<>();
        Set<Integer> known = new HashSet<>();
        for (Line line : DIARY) {
            if (line.kind.equals(TENTACLE) && known.add(line.who) && line.what.equals("RISES")) {
                DIARY.stream().filter(act -> act.what.equals("REVIVE") && act.at <= line.at).mapToLong(Line::at).max().ifPresent(act -> back.add((int) (line.at - act)));
            }
        }
        are(wrong, "TENTACLES brought back, from as she begins to", back, 1, set.warned(20), set.warned(20));
        are(wrong, "...so many at once", came(TENTACLE), 1, 1, set.many(1));
        int rises = (int) Math.round(set.warned(26) * 12 / 26.0);
        are(wrong, "the one that grabs coming up", lasted(GRABBER, "RISES"), 2, rises, rises);
        are(wrong, "...reared back", lasted(GRABBER, "GRAB"), 2, set.warned(26) - rises, set.warned(26) - rises);
        are(wrong, "...holding them", lasted(GRABBER, "HOLDS"), 2, set.last(80), set.last(80));
        are(wrong, "...its squeezes, ten ticks apart", blows(GRABBER, "HOLDS").stream().map(at -> at % 10).toList(), 6, 0, 0);

        are(wrong, "a TENTACLE's ATTACK, from as it rears back", blows(TENTACLE, "SLAM"), fewest, set.warned(17), set.warned(17));
        are(wrong, "...from one to what it does next", next(TENTACLE, "SLAM", Set.of("IDLE", "HOLDS", "RISES", "GONE")), fewest, set.waited(70), 100000);
        are(wrong, "its GRAB", blows(TENTACLE, "GRAB"), 2, set.warned(19), set.warned(19));
        are(wrong, "...holding them", lasted(TENTACLE, "HOLDS"), 2, set.last(20), set.last(20));
        effects(wrong, "WEAKEN", "VULNERABLE", set.warned(18), set.last(160));
        effects(wrong, "GOOP", "ATTACK_DOWN", set.warned(22), set.last(1200));
        takes(wrong, ABBI, "ATTACK", 0.15, set);
        takes(wrong, ABBI, "ERUPT", 0.2, set);
        takes(wrong, ABBI, "LUNGE", 0.1, set);
        takes(wrong, GRABBER, "HOLDS", 0.035, set);
        takes(wrong, TENTACLE, "SLAM", 0.19, set);
        takes(wrong, TENTACLE, "GRAB", 0.22, set);
        LOGGER.info("[OMORITEST] DIARY;{} TENTACLES beside her at most", mostTentacles);
        if (mostTentacles != set.many(4)) wrong.add(mostTentacles + " TENTACLES beside her");
        return wrong;
    }

    /** How many of those came in each of that kind's acts of that name. */
    private static List<Integer> in(String kind, String act, String what) {
        List<Integer> all = new ArrayList<>();
        int count = -1;
        for (Line line : DIARY) {
            if (!line.kind.equals(kind)) continue;
            if (line.what.equals(what) && count >= 0) {
                count++;
            } else if (!CAME.contains(line.what)) {
                if (count >= 0) all.add(count);
                // (The first of them may be there as it begins, in the same tick.)
                count = line.what.equals(act) ? 0 : -1;
            }
        }
        return all;
    }

    /** What that of a TENTACLE's leaves on whoever stands there: so long after it begins, for so long. */
    private static void effects(List<String> wrong, String act, String effect, int after, int lasts) {
        List<Line> begun = lines(TENTACLE, act);
        List<Integer> those = new ArrayList<>(), left = new ArrayList<>();
        for (Line line : DIARY) {
            // (Of one begun before all of this, nobody saw when: none of them takes as long as this, however it was set.)
            if (line.what.equals(effect) && line.at > DIARY.getFirst().at + 60) {
                those.add(begun.stream().anyMatch(one -> one.at + after == line.at) ? 1 : 0);
                left.add((int) line.much);
            }
        }
        are(wrong, act + "'s that come " + after + " ticks after it begins", those, 2, 1, 1);
        are(wrong, "...for so long", left, 2, lasts - 1, lasts);
    }

    /** One of those beside her brought down (for her to bring back). */
    private static void one(ServerLevel level) {
        there(level).stream().filter(foe -> kind(foe).equals(TENTACLE) && foe.isAlive()).findFirst().ifPresent(OmoriFoe::kill);
    }

    /** What she, and her TENTACLES, picked to do, turn after turn, none of it let go on: how often each of it comes, when it is by chance. */
    private static final Map<String, Integer> PICKED = new TreeMap<>();

    private static void picks(ServerLevel level) {
        for (OmoriFoe foe : there(level)) {
            if (foe instanceof AbbiEntity abbi) {
                if (abbi.act() != AbbiEntity.Act.NONE) PICKED.merge(ABBI + " " + abbi.act(), 1, Integer::sum);
                abbi.calmForTests();
                abbi.actForTests(AbbiEntity.Act.NONE, abbi.position());
                if (ticks % 3 == 0) abbi.turnNowForTests();
            } else if (foe instanceof AbbiTentacle tentacle && tentacle.role() == AbbiTentacle.Role.GRABBER) {
                tentacle.discard();
            } else if (foe instanceof AbbiTentacle tentacle && tentacle.act() != AbbiTentacle.Act.IDLE) {
                // (Those farther off only throw GOOP.)
                if (Math.hypot(tentacle.getX() - one.getX(), tentacle.getZ() - one.getZ()) <= AbbiTentacle.REACH) PICKED.merge(TENTACLE + " " + tentacle.act(), 1, Integer::sum);
                tentacle.actForTests(AbbiTentacle.Act.IDLE, tentacle.position());
                tentacle.holdTurnsForTests(false);
            }
        }
    }

    /** Whether they picked so, each of it that part of the times. */
    private static boolean picked(String who, Map<String, Double> wanted) {
        int of = PICKED.entrySet().stream().filter(one -> one.getKey().startsWith(who + " ")).mapToInt(Map.Entry::getValue).sum();
        boolean so = of >= 500 && PICKED.keySet().stream().allMatch(one -> !one.startsWith(who + " ") || wanted.containsKey(one.substring(who.length() + 1)));
        for (Map.Entry<String, Double> one : new TreeMap<>(wanted).entrySet()) {
            double part = PICKED.getOrDefault(who + " " + one.getKey(), 0) / (double) Math.max(1, of);
            LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] PICKS;%s;%s;%.3f of %d;%.3f wanted", who, one.getKey(), part, of, one.getValue()));
            so &= Math.abs(part - one.getValue()) < 0.065;
        }
        return so;
    }

    /** ...that many ticks of it, so set. */
    private static void picking(Supplier<FoeSettings> set) {
        left(3600, true, set, level -> PICKED.clear(), 1, FoesAbbiKiteTests::picks);
    }

    /** ABBI there as before she was ever fought, and whoever stands there with her at once again. */
    private static void again() {
        serverCheck(1, "(she there again, as before she was ever fought)", player -> {
            TheAbyss.revive(player.server);
            return true;
        });
        serverCheck(5, "(...asleep, or waking)", player -> abbi(player) != null && abbi(player).state() != AbbiEntity.State.FIGHT);
        serverUntil(500, "(she is fought again)", player -> abbi(player) != null && abbi(player).state() == AbbiEntity.State.FIGHT);
    }

    // ---------------------------------------------------------------- as far as it can be set

    /** As many as can be of each, over at once and again at once; or each of it very long, and very long between; or next to nothing of it. */
    private static final Times HURRIED = new Times(1, 10, 0.05, 0, 0), SLOW = new Times(1, 10, 50, 10, 50), NOTHING = new Times(0, 0, 1, 0, 0);

    /** Left with them for so long, all that they do set so: it goes on, {@code fewest} things done at least. */
    private static void far(String what, int howLong, int fewest, Supplier<FoeSettings> set, String whose, int choresEvery, Consumer<ServerLevel> now) {
        left(howLong, false, set, level -> { }, choresEvery, now);
        serverCheck(1, what, player -> {
            List<Line> did = acts(whose).stream().flatMap(List::stream).filter(line -> !Set.of("NONE", "BEFORE").contains(line.what)).toList();
            Map<String, Integer> many = new TreeMap<>();
            did.forEach(line -> many.merge(line.what, 1, Integer::sum));
            LOGGER.info("[OMORITEST] FAR;{};{} things done {};the last {} ticks before the end;{} glitched kites, {} TENTACLES at once at most;{} hits, {} spots lit, {} rows", what, did.size(), many,
                    did.isEmpty() ? -1 : one.serverLevel().getGameTime() - did.getLast().at, mostKites, mostTentacles, DIARY.stream().filter(line -> line.what.equals("HIT")).count(),
                    DIARY.stream().filter(line -> line.what.equals("LIT")).count(), DIARY.stream().filter(line -> line.what.equals("ROW")).count());
            return did.size() >= fewest;
        });
    }

    private static void far() {
        section("foes.abbi_kite_far");
        toTheIsland();
        comes("(an OMORI by him, who only stands there)", 10, FoesAbbiKiteTests::onTheIsland, 180);
        serverUntil(400, "(he turns round to them: the fight)", FoesAbbiKiteTests::fightsOneOfHis);
        far("KITE KID and his kites, next to nothing of all they do: their blows, that take nothing", 2400, 20, () -> NOTHING.on(FoeSettings.AS_IT_COMES, KID, KITE, GLITCHED), KID, 800, FoesAbbiKiteTests::mend);
        serverCheck(1, "...of nobody", player -> lines(KID, "HIT").isEmpty() && lines(KITE, "HIT").isEmpty() && lines(GLITCHED, "HIT").isEmpty() && mostKites == 0);
        far("KITE KID and his kites, ten times as many of each, one right after the other", 3600, 40, () -> HURRIED.on(FoeSettings.AS_IT_COMES, KID, KITE, GLITCHED), KID, 900, FoesAbbiKiteTests::mend);
        serverCheck(1, "...forty glitched kites about, and not one more", player -> mostKites == 40);
        far("KITE KID and his kites, all of it very slow", 9000, 3, () -> SLOW.on(FoeSettings.AS_IT_COMES, KID, KITE, GLITCHED), KID, 10000, null);
        serverCheck(1, "...beaten all the same", player -> {
            kid(player).invulnerableTime = 0;
            kid(player).hurt(one.damageSources().playerAttack(one), 100000);
            return KiteKidFight.beatenBy(one);
        });
        serverUntil(300, "...he and all those kites gone", player -> kid(player) == null && KiteKidFight.kidsKite(player.serverLevel()) == null && KiteKidFight.glitchedKites(player.serverLevel()).isEmpty());
        toHerLair();
        herFight(43, FoesAbbiKiteTests::amongThem);
        far("ABBI and her TENTACLES, next to nothing of all they do: their blows, that take nothing", 2400, 10, () -> NOTHING.on(FoeSettings.AS_IT_COMES, ABBI, TENTACLE), ABBI, 2000, null);
        serverCheck(1, "...of nobody", player -> DIARY.stream().noneMatch(line -> line.what.equals("HIT")));
        far("ABBI and her TENTACLES, all of it very slow", 12000, 2, () -> SLOW.on(FoeSettings.AS_IT_COMES, ABBI, TENTACLE), ABBI, 4000, FoesAbbiKiteTests::one);
        serverCheck(1, "(as they come, again)", player -> {
            FoesTests.asTheyCome();
            return true;
        });
        again();
        far("ABBI and her TENTACLES, ten times as many of each, one right after the other", 2400, 15, () -> HURRIED.on(FoeSettings.AS_IT_COMES, ABBI, TENTACLE), ABBI, 300, FoesAbbiKiteTests::one);
        // (Her ORDER goes before the rest: so often, there is no turn left for those.)
        far("...and so but for her ORDER", 3600, 20, () -> HURRIED.on(FoeSettings.AS_IT_COMES, ABBI, TENTACLE).with(FoeBook.of(ABBI), AbyssSheets.ABBI_ORDER, FoeSkill.Knob.WAIT, 1), ABBI, 300, FoesAbbiKiteTests::one);
        serverCheck(1, "...SEIZE, ERUPT and LUNGE among it, forty TENTACLES up", player -> does(ABBI).containsAll(Set.of("SEIZE", "ERUPT", "LUNGE")) && mostTentacles == 40);
        serverCheck(1, "(hit all over, forty times)", player -> {
            float was = abbi(player).getHealth();
            for (int i = 0; i < 40; i++) hit(player, i % 3);
            LOGGER.info("[OMORITEST] FAR;her HEART {} of {}, {} before;{} guards", abbi(player).getHealth(), abbi(player).getMaxHealth(), was, abbi(player).guards().size());
            return abbi(player).getHealth() < was;
        });
        serverCheck(1, "...beaten all the same", player -> {
            abbi(player).hurtForTests(0);
            return abbi(player).state() == AbbiEntity.State.BEATEN;
        });
        serverUntil(300, "...and all of her TENTACLES gone", player -> beside(player).isEmpty() && there(player.serverLevel()).stream().noneMatch(foe -> foe instanceof AbbiTentacle && foe.isAlive()));
        serverCheck(1, "(as they come again)", player -> {
            gone();
            FoesTests.asTheyCome();
            TheAbyss.revive(player.server);
            return true;
        });
        commands(60, "gamemode creative", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "gamerule sendCommandFeedback true");
    }

    private static void abbis(Minecraft mc) {
        section("foes.abbi");
        toHerLair();
        herFight(43, FoesAbbiKiteTests::amongThem);
        left(5400, false, () -> FoeSettings.AS_IT_COMES, level -> { }, 1000, null);
        serverCheck(1, "what is told of a fight with ABBI is what she and hers take of one who stands there, among her TENTACLES", player -> {
            told("one of her TENTACLES", told(TENTACLE, FoePlace.THE_ABYSS, 43), took(TENTACLE, ticks) / 4);
            return FoesTests.toldAsItIs(FoeBook.of(ABBI), FoePlace.THE_ABYSS, 43);
        });
        left(5400, true, () -> FoeSettings.AS_IT_COMES, level -> { }, 500, FoesAbbiKiteTests::one);
        serverCheck(1, "nothing set: all that ABBI and her TENTACLES do as they did it", player -> none(abbiDoes(AS_THEY_COME, 6), "ABBI"));
        herFight(43, FoesAbbiKiteTests::beforeHer);
        left(3000, false, () -> FoeSettings.AS_IT_COMES, level -> { }, 1000, null);
        serverCheck(1, "...and right before her, where she is struck at from", player -> FoesTests.toldAsItIs(FoeBook.of(ABBI), FoePlace.THE_ABYSS, 43));

        section("foes.abbi_set");
        toHerLair();
        serverCheck(1, "(all of hers seen coming for twice as long, twice as long between, half as strong, twice as many, twice as long what it leaves)", player -> {
            FoesTests.set(all -> MORE.on(all, ABBI, TENTACLE));
            return true;
        });
        herFight(43, FoesAbbiKiteTests::amongThem);
        // (How often she and they do anything besides their blows is by chance: seen by itself, after this.)
        left(7200, true, () -> blowsAlone(MORE.on(FoeSettings.AS_IT_COMES, ABBI, TENTACLE), ABBI, TENTACLE), level -> { }, 700, FoesAbbiKiteTests::one);
        serverCheck(1, "...so it is", player -> none(abbiDoes(MORE, 4), "ABBI, more"));
        left(5400, true, () -> blowsAlone(LESS.on(FoeSettings.AS_IT_COMES, ABBI, TENTACLE), ABBI, TENTACLE), level -> {
            List<AbbiTentacle> those = new ArrayList<>();
            there(level).forEach(foe -> {
                if (kind(foe).equals(TENTACLE)) those.add((AbbiTentacle) foe);
            });
            those.stream().skip(2).forEach(AbbiTentacle::kill);
        }, 500, FoesAbbiKiteTests::one);
        serverCheck(1, "all of it half of that, twice as strong: so it is", player -> none(abbiDoes(LESS, 6), "ABBI, less"));
        serverCheck(1, "(as they come, again)", player -> {
            FoesTests.asTheyCome();
            return true;
        });
        again();
        picking(() -> FoeSettings.AS_IT_COMES);
        serverCheck(1, "what she and her TENTACLES do next, nothing set: each thing as often as ever", player ->
                picked(ABBI, Map.of("ORDER", 0.35, "SEIZE", 0.65 * 0.25, "ERUPT", 0.65 * 0.2, "LUNGE", 0.65 * 0.27, "ATTACK", 0.65 * 0.28))
                        & picked(TENTACLE, Map.of("SLAM", 0.4, "WEAKEN", 0.6 * 0.3, "GRAB", 0.42 * 0.3, "GOOP", 0.42 * 0.7)));
        picking(() -> FoeSettings.AS_IT_COMES.with(FoeBook.of(ABBI), AbyssSheets.ABBI_ORDER, FoeSkill.Knob.WAIT, 2).with(FoeBook.of(ABBI), AbyssSheets.ABBI_SEIZE, FoeSkill.Knob.WAIT, 2)
                .with(FoeBook.of(ABBI), AbyssSheets.ABBI_ERUPT, FoeSkill.Knob.WAIT, 0.5).with(FoeBook.of(TENTACLE), AbyssSheets.TENTACLE_WEAKEN, FoeSkill.Knob.WAIT, 2)
                .with(FoeBook.of(TENTACLE), AbyssSheets.TENTACLE_GRAB, FoeSkill.Knob.WAIT, 0.5));
        serverCheck(1, "...twice as long between some of them: half as often; half as long: twice; the rest as ever, out of their blows", player ->
                picked(ABBI, Map.of("ORDER", 0.175, "SEIZE", 0.825 * 0.125, "ERUPT", 0.825 * 0.4, "LUNGE", 0.825 * 0.27, "ATTACK", 0.825 * 0.205))
                        & picked(TENTACLE, Map.of("SLAM", 0.364, "WEAKEN", 0.09, "GRAB", 0.252, "GOOP", 0.294)));
        again();
        // What is seen of it: LUNGE's spot alight for twice as long.
        serverCheck(1, "(LUNGE, seen coming for twice as long; her turns and theirs held)", player -> {
            FoesTests.set(all -> MORE.on(all, ABBI));
            FoesTests.stands(one);
            abbi(player).holdTurnsForTests(true);
            beside(player).forEach(tentacle -> tentacle.holdTurnsForTests(true));
            return true;
        });
        serverCheck(80, "(one spot)", player -> {
            abbi(player).lungeForTests(one.position(), 1, 20);
            return abbi(player).act() == AbbiEntity.Act.LUNGE;
        });
        until(20, "...this client told of it: alight for 31 ticks, its TENTACLE out 3 later", () -> {
            AbbiEntity her = seen(mc, AbbiEntity.class);
            return her != null && her.lunges().size() == 1 && her.lunges().getFirst().warns() == 34 && her.lunges().getFirst().tell() == 31;
        });
        step(1, () -> {
            AbbiEntity.Lunge lunge = seen(mc, AbbiEntity.class).lunges().getFirst();
            Vec3 mid = lunge.from().add(lunge.at()).scale(0.5), side = new Vec3(-(lunge.at().z - lunge.from().z), 0, lunge.at().x - lunge.from().x).normalize();
            cameraAt(mid.add(side.scale(5.5)).add(0, 2.4, 0), new Vec3(mid.x, FLOOR + 0.6, mid.z));
        });
        step(20, () -> screenshot("omoritest_foes_lunge_lit_twice.png"));
        step(12, () -> screenshot("omoritest_foes_lunge_out_twice.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(20, "(none of it but her ATTACK left to her, nor to her TENTACLES; none of those, no wall behind whoever fights her; ERUPT and LUNGE of none at all)", player -> {
            FoesTests.set(all -> {
                all = off(all, FoeBook.of(ABBI), AbyssSheets.ABBI_SEIZE, AbyssSheets.ABBI_ORDER, AbyssSheets.ABBI_TENTACLES, AbyssSheets.ABBI_REVIVE, AbyssSheets.ABBI_GUARD, AbyssSheets.ABBI_CAGE);
                return all.with(FoeBook.of(ABBI), AbyssSheets.ABBI_ERUPT, FoeSkill.Knob.MANY, 0).with(FoeBook.of(ABBI), AbyssSheets.ABBI_LUNGE, FoeSkill.Knob.MANY, 0);
            });
            return true;
        });
        again();
        serverCheck(1, "...nothing stops for want of them: no TENTACLES, no wall", player -> !abbi(player).caged() && beside(player).isEmpty());
        serverCheck(1, "(...a part of her hit over and over)", player -> {
            for (int i = 0; i < 8; i++) hit(player, 1);
            LOGGER.info("[OMORITEST] her HEART {} of {}", abbi(player).getHealth(), abbi(player).getMaxHealth());
            return abbi(player).guards().isEmpty() && abbi(player).getHealth() < abbi(player).getMaxHealth() * 0.9F;
        });
        left(1500, true, FoeRules::settings, level -> { }, 1000, null);
        serverCheck(1, "...only her ATTACK, and no guard of hers", player -> {
            Set<String> does = does(ABBI);
            LOGGER.info("[OMORITEST] she does {}: {} blows; {} others about", does, hits(ABBI, "ATTACK").size(), there(player.serverLevel()).size() - 1);
            return does.equals(Set.of("NONE", "ATTACK")) && hits(ABBI, "ATTACK").size() >= 8 && there(player.serverLevel()).size() == 1;
        });
        serverCheck(1, "beaten all the same", player -> {
            abbi(player).hurtForTests(0);
            return abbi(player).state() == AbbiEntity.State.BEATEN;
        });
        serverCheck(1, "(as they come again)", player -> {
            gone();
            FoesTests.asTheyCome();
            TheAbyss.revive(player.server);
            return true;
        });

        section("foes.abbi_guard");
        toHerLair();
        herFight(43, FoesAbbiKiteTests::amongThem);
        int[] up = new int[3];
        serverCheck(1, "(her turns and theirs held; a part of her hit enough)", player -> {
            FoesTests.stands(one);
            abbi(player).holdTurnsForTests(true);
            beside(player).forEach(tentacle -> tentacle.holdTurnsForTests(true));
            hitPart(player, 0);
            return abbi(player).guards().size() == 1 && abbi(player).guardOf(0) != null;
        });
        serverCheck(10, "...another: two guards", player -> {
            hitPart(player, 1);
            return abbi(player).guards().size() == 2 && abbi(player).guardOf(0) != null && abbi(player).guardOf(1) != null;
        });
        serverCheck(10, "the third: her oldest guard goes, two at once as she comes", player -> {
            hitPart(player, 2);
            up[0] = abbi(player).tickCount;
            return abbi(player).guards().size() == 2 && abbi(player).guardOf(0) == null && abbi(player).guardOf(2) != null;
        });
        step(1, () -> command("tick rate 300"));
        serverUntil(400, "...each gone once it has stood its while", player -> abbi(player).guards().isEmpty());
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "...twelve seconds of it", player -> {
            int stood = abbi(player).tickCount - up[0];
            LOGGER.info("[OMORITEST] gone {} ticks after the last of them went up", stood);
            return stood >= 240 && stood < 300;
        });
        serverCheck(1, "(one of them broken)", player -> {
            hitPart(player, 1);
            AbbiTentacle guard = abbi(player).guardOf(1);
            up[1] = abbi(player).tickCount;
            guard.tickCount = 100;
            guard.invulnerableTime = 0;
            guard.hurt(one.damageSources().playerAttack(one), 100000);
            hitPart(player, 1);
            return !guard.isAlive() && abbi(player).guardOf(1) == null;
        });
        step(1, () -> command("tick rate 300"));
        serverUntil(400, "...that part guarded again only after a while", player -> {
            if (abbi(player).getHealth() < abbi(player).getMaxHealth() * 0.4F) abbi(player).setHealth(abbi(player).getMaxHealth());
            hit(player, 1);
            return abbi(player).guardOf(1) != null;
        });
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "...twelve seconds of it", player -> {
            // (Tried once a tick of this client's: a few ticks late, at most.)
            int waited = abbi(player).tickCount - up[1];
            LOGGER.info("[OMORITEST] guarded again within {} ticks of it", waited);
            return waited >= 240;
        });
        serverCheck(1, "(three of them at once, each for half as long, each part guarded again half as soon)", player -> {
            FoeSheet sheet = FoeBook.of(ABBI);
            FoesTests.set(all -> all.with(sheet, AbyssSheets.ABBI_GUARD, FoeSkill.Knob.MANY, 1.5).with(sheet, AbyssSheets.ABBI_GUARD, FoeSkill.Knob.LASTS, 0.5)
                    .with(sheet, AbyssSheets.ABBI_GUARD, FoeSkill.Knob.WAIT, 0.5));
            return true;
        });
        again();
        serverCheck(1, "...so they are: three", player -> {
            abbi(player).holdTurnsForTests(true);
            beside(player).forEach(tentacle -> tentacle.holdTurnsForTests(true));
            for (int part = 0; part < 3; part++) hitPart(player, part);
            up[0] = abbi(player).tickCount;
            return abbi(player).guards().size() == 3;
        });
        step(1, () -> command("tick rate 300"));
        serverUntil(400, "...gone again", player -> abbi(player).guards().isEmpty());
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "...in six seconds", player -> {
            int stood = abbi(player).tickCount - up[0];
            LOGGER.info("[OMORITEST] gone {} ticks after they went up", stood);
            return stood >= 120 && stood < 200;
        });
        serverCheck(1, "(as they come again)", player -> {
            gone();
            FoesTests.asTheyCome();
            TheAbyss.revive(player.server);
            return true;
        });

        section("foes.abbi_others");
        toHerLair();
        serverCheck(1, "(of level 20 there, her TENTACLES of 30 to 31; half the EXP, twice the CLAMS)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.levels(FoeBook.of(ABBI), FoePlace.THE_ABYSS), List.of(20, 20)).with(FoeSettings.levels(FoeBook.of(TENTACLE), FoePlace.THE_ABYSS), List.of(30, 31))
                    .with(FoeSettings.of(FoeBook.of(ABBI)), FoeStat.EXP, 0.5).with(FoeSettings.of(FoeBook.of(ABBI)), FoeStat.CLAMS, 2));
            return true;
        });
        herFight(43, FoesAbbiKiteTests::amongThem);
        serverCheck(1, "she is of level 20, her TENTACLES of 30", player -> abbi(player).omoriLevel() == 20 && beside(player).size() == 4 && beside(player).stream().allMatch(one -> one.omoriLevel() == 30));
        serverCheck(1, "beaten, she gives them half the EXP and twice the CLAMS", player -> {
            int exp = OmoriExp.getTotal(one), clams = ClamsUtil.get(one);
            abbi(player).hurtForTests(0);
            int gotExp = OmoriExp.getTotal(one) - exp, gotClams = ClamsUtil.get(one) - clams;
            LOGGER.info("[OMORITEST] got {} EXP, {} CLAMS", gotExp, gotClams);
            return abbi(player).state() == AbbiEntity.State.BEATEN && gotExp == 10000 && gotClams == 20000;
        });
        serverCheck(1, "(set to have nothing to do with those who are no OMORI; she there again, one of them before her)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.others(FoeBook.of(ABBI)), "IGNORES"));
            gone();
            TheAbyss.revive(player.server);
            return true;
        });
        comes("(...in leather)", 0, FoesAbbiKiteTests::amongThem, -90);
        serverCheck(80, "...she sleeps on", player -> abbi(player).state() == AbbiEntity.State.ASLEEP);
        serverCheck(1, "(hit)", player -> {
            abbi(player).hurt(one.damageSources().playerAttack(one), 5);
            return true;
        });
        serverCheck(40, "...whatever they do", player -> abbi(player).state() == AbbiEntity.State.ASLEEP);
        serverCheck(1, "(set to leave them alone until they hit her)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.others(FoeBook.of(ABBI)), "DEFENDS"));
            return true;
        });
        serverCheck(40, "...she sleeps on", player -> abbi(player).state() == AbbiEntity.State.ASLEEP);
        serverCheck(1, "(hit)", player -> {
            abbi(player).hurt(one.damageSources().playerAttack(one), 5);
            return true;
        });
        serverUntil(200, "...she wakes: the fight", player -> abbi(player).state() == AbbiEntity.State.FIGHT);
        left(1500, false, () -> FoeSettings.AS_IT_COMES.with(FoeSettings.others(FoeBook.of(ABBI)), "DEFENDS"), level -> { }, 1000, null);
        serverCheck(1, "...she and hers after them", player -> {
            LOGGER.info("[OMORITEST] {} blows of hers, {} of her TENTACLES", lines(ABBI, "HIT").size(), lines(TENTACLE, "HIT").size());
            return lines(ABBI, "HIT").size() >= 2 && lines(TENTACLE, "HIT").size() >= 4;
        });
        left(1500, false, () -> FoeSettings.AS_IT_COMES.with(FoeSettings.others(FoeBook.of(TENTACLE)), "IGNORES"), level -> { }, 1000, null);
        serverCheck(1, "...her TENTACLES alone set to have nothing to do with them: she alone, the one that grabs for her too", player -> {
            LOGGER.info("[OMORITEST] {} blows of hers, {} of the one that grabs, {} of her TENTACLES", lines(ABBI, "HIT").size(), lines(GRABBER, "HIT").size(), lines(TENTACLE, "HIT").size());
            return lines(ABBI, "HIT").size() >= 2 && lines(TENTACLE, "HIT").isEmpty();
        });
        Fighter[] omori = new Fighter[1];
        serverCheck(1, "(nothing to do with those who are no OMORI; an OMORI right beside them)", player -> {
            FoesTests.set(all -> all.with(FoeSettings.others(FoeBook.of(ABBI)), "IGNORES").with(FoeSettings.others(FoeBook.of(TENTACLE)), "IGNORES"));
            omori[0] = Fighter.omori(player.serverLevel(), amongThem().add(0, 0, 0.9), -90, 43, KnifeKind.SHINY);
            return true;
        });
        left(2400, false, () -> FoeSettings.AS_IT_COMES.with(FoeSettings.others(FoeBook.of(ABBI)), "IGNORES").with(FoeSettings.others(FoeBook.of(TENTACLE)), "IGNORES"), level -> omori[0].whole(), 20,
                level -> omori[0].setHealth(omori[0].getMaxHealth()));
        serverCheck(1, "...she fights on with the OMORI, and not one blow is for them, in the way of them as they are", player -> {
            LOGGER.info("[OMORITEST] she does {}; {} hits on whoever is no OMORI", acts(ABBI).stream().mapToInt(List::size).sum(), DIARY.stream().filter(line -> line.what.equals("HIT")).count());
            return acts(ABBI).stream().mapToInt(List::size).sum() >= 20 && DIARY.stream().noneMatch(line -> line.what.equals("HIT"));
        });
        serverCheck(1, "(all of it as it was)", player -> {
            TestPlayers.leave(omori[0]);
            gone();
            FoesTests.asTheyCome();
            TheAbyss.revive(player.server);
            return true;
        });
        commands(20, "gamemode creative", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "gamerule sendCommandFeedback true");
    }

    /** That part of her hit till she guards it (or as much as would make her). */
    private static void hitPart(ServerPlayer player, int part) {
        for (int i = 0; i < 12 && abbi(player).guardOf(part) == null; i++) hit(player, part);
    }

    /** That part of her (0 north .. 2 south) hit, by whoever stands there looking at it: a fiftieth of her HEART. */
    private static void hit(ServerPlayer player, int part) {
        AbbiEntity abbi = abbi(player);
        double[] across = AbbiEntity.partAcross(part);
        Vec3 eye = one.getEyePosition(), at = new Vec3(AbbiEntity.FACE_X, eye.y + 1, (across[0] + across[1]) / 2);
        double dx = at.x - eye.x, dy = at.y - eye.y, dz = at.z - eye.z;
        one.setYRot((float) Math.toDegrees(Mth.atan2(-dx, dz)));
        one.setYHeadRot(one.getYRot());
        one.setXRot((float) -Math.toDegrees(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        abbi.invulnerableTime = 0;
        abbi.hurt(OmoriDamageTypes.source(one, OmoriDamageTypes.SKILL_FIXED_CERTAIN), abbi.getMaxHealth() * 0.02F);
    }
}
