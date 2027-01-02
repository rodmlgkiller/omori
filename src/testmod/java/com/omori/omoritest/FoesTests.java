package com.omori.omoritest;

import com.omori.omorimod.balance.FoeDuel;
import com.omori.omorimod.abyss.AbbiTentacle;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.AbyssSheets;
import com.omori.omorimod.foe.book.Difficulty;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.FoeWords;
import com.omori.omorimod.foe.book.FoesConfig;
import com.omori.omorimod.foe.book.FriendSheets;
import com.omori.omorimod.foe.book.GlitchSheets;
import com.omori.omorimod.foe.book.Others;
import com.omori.omorimod.foe.book.SomethingSheets;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.friends.FriendBoss;
import com.omori.omorimod.friends.FriendKind;
import com.omori.omorimod.friends.FriendsFight;
import com.omori.omorimod.friends.KelBall;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchSpawner;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.kitekid.KiteKidKind;
import com.omori.omorimod.something.ForestSomethings;
import com.omori.omorimod.something.SomethingKind;
import com.omori.omorimod.something.SomethingMob;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The settings of OMORI's enemies (foe/book/, omori-foes.toml; the user's, 2027-01-02): with nothing set, all of them as they
 * came; with something set, what it says and nothing else.
 */
final class FoesTests {

    private FoesTests() {
    }

    private static final String BOSSES = FoeSettings.group(true), ENEMIES = FoeSettings.group(false);

    static void set(UnaryOperator<FoeSettings> change) {
        FoesConfig.choose(change.apply(FoeSettings.AS_IT_COMES));
    }

    static void asTheyCome() {
        FoesConfig.choose(FoeSettings.AS_IT_COMES);
    }

    /** (KEL?'s HEART and FOREST RABBIT?'s damage set to that, and nothing else.) */
    private static boolean both(double times) {
        FoeSettings now = FoeRules.settings();
        return now.all().size() == 2 && now.number("foes.kel.heart", 1) == times && now.number("foes.rabbit.damage", 1) == times;
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) <= 1e-4 + Math.abs(b) * 1e-3;
    }

    /** Of those that are so. */
    private static boolean all(List<String> wrong, String what, int of) {
        LOGGER.info("[OMORITEST] {}: {} of {} not so {}", what, wrong.size(), of, wrong.subList(0, Math.min(12, wrong.size())));
        return wrong.isEmpty() && of > 0;
    }

    /** One of each that there is in the book, with whoever it is to hit; {@code each}: what is not as it should be of it (null: all is). */
    private static List<String> eachOfTheBook(ServerLevel level, java.util.function.BiFunction<FoeSheet, OmoriFoe, String> each) {
        List<String> wrong = new ArrayList<>();
        for (FoeSheet sheet : FoeBook.all()) {
            EntityType<?> type = sheet.kind == null ? null : FoeWatch.type(level, sheet.kind);
            if (type == null) {
                continue;
            }
            OmoriFoe foe = (OmoriFoe) type.create(level);
            foe.moveTo(1030.5, -60, 1000.5, 0, 0);
            foe.setNoAi(true);
            foe.setOmoriLevel(sheet.kind.mostLevel());
            String is = each.apply(sheet, foe);
            foe.discard();
            if (is != null) {
                wrong.add(sheet.id + ": " + is);
            }
        }
        return wrong;
    }

    private static int inTheWorld(ServerLevel level) {
        return (int) FoeBook.all().stream().filter(sheet -> sheet.kind != null && FoeWatch.type(level, sheet.kind) != null).count();
    }

    /** What one who only stands there has lost of their HEART, a part of it, since {@link #stands}. */
    private static final double[] LOST = {0};
    private static int stood;
    private static ServerPlayer standing;
    private static net.minecraft.world.phys.Vec3 where;
    /** Of whoever stands there, by what it was that hit them: {how many times, what it took}; and how often they were brought back. */
    private static final Map<String, double[]> BY = new java.util.TreeMap<>();
    private static int brought;
    private static boolean counting;

    /** That one stands there from now on (back there, if thrown off), whole again each tick, and what is taken of them counted ({@code null}: no more). */
    static void stands(@org.jetbrains.annotations.Nullable ServerPlayer player) {
        if (!counting) {
            counting = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post.class, event -> {
                if (standing != null && event.getEntity() == standing) {
                    double took = event.getNewDamage() / standing.getMaxHealth();
                    LOST[0] += took;
                    net.minecraft.world.entity.Entity by = event.getSource().getEntity();
                    double[] its = BY.computeIfAbsent(event.getSource().type().msgId() + " of " + (by == null ? "nobody" : net.minecraft.world.entity.EntityType.getKey(by.getType()).getPath()), name -> new double[2]);
                    its[0]++;
                    its[1] += took;
                }
            });
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, net.neoforged.neoforge.event.tick.ServerTickEvent.Post.class, event -> {
                if (standing != null) {
                    stood++;
                    standing.setHealth(standing.getMaxHealth());
                    if (stood % 20 == 0 && standing.position().distanceTo(where) > 2.5) {
                        standing.teleportTo(where.x, where.y, where.z);
                        brought++;
                    }
                }
            });
        }
        standing = player;
        where = player == null ? null : player.position();
        LOST[0] = 0;
        stood = 0;
        brought = 0;
        BY.clear();
    }

    static int stood() {
        return stood;
    }

    /** What was taken of whoever stands there, a second, beside what is told of that one (balance/FoeDuel), there, of that level. */
    static boolean toldAsItIs(FoeSheet sheet, FoePlace place, int level) {
        return toldAsItIs(FoeSettings.AS_IT_COMES, sheet, place, level);
    }

    static boolean toldAsItIs(FoeSettings set, FoeSheet sheet, FoePlace place, int level) {
        double took = LOST[0] / stood * 20, told = FoeDuel.takes(set, sheet, place, level, 1, new FoeDuel.Rival(level, null, 0), 60);
        LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TOLD;%s;%d;%.4f of the HEART a second;%.4f in the game;x%.2f", sheet.id, level, told, took, told / took));
        BY.forEach((what, its) -> LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] ...%s: %d times, %.3f each", what, (int) its[0], its[1] / its[0])));
        LOGGER.info("[OMORITEST] ...brought back {} times in {} ticks", brought, stood);
        return told / took > 0.6 && told / took < 1.7;
    }

    private static void friends() {
        section("foes.friends");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s", "emotion @s neutral",
                "clear @s", "charm @s equip none", "omoriexp @s level 40", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 18");
        step(60, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "in PLAYGROUND, its scene seen before", player -> {
            asTheyCome();
            BlackSpace.seeScene(player, BlackSpaceSequence.onMap(FriendsFight.MAP));
            return FriendsTests.whole(player);
        });
        serverUntil(120, "...no fight on", player -> !FriendsFight.on());
        commands(1, "blackspace @s sequence 18");
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "up to them", player -> {
            FriendsTests.put(player, 10.5, 25, 180);
            return true;
        });
        serverUntil(200, "...the fight", player -> FriendsFight.fighting());
        serverCheck(1, "(one who only stands there)", player -> {
            FriendsTests.whole(player);
            stands(player);
            return true;
        });
        step(1, () -> command("tick rate 120"));
        serverUntil(2400, "(...a minute and a half)", player -> stood() >= 1800);
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "what is told of a fight with KEL?, AUBREY? and HERO? is what they take of one who stands there", player -> {
            boolean as = toldAsItIs(FoeBook.of("kel"), FoePlace.PLAYGROUND, 40);
            // (The same fight going on, as NIGHTMARE makes it from now on.)
            set(com.omori.omorimod.foe.book.Difficulty.NIGHTMARE::on);
            stands(player);
            return as;
        });
        step(1, () -> command("tick rate 120"));
        serverUntil(2400, "(...another minute and a half, in NIGHTMARE)", player -> stood() >= 1800);
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "...and in NIGHTMARE", player -> {
            boolean as = toldAsItIs(FoeRules.settings(), FoeBook.of("kel"), FoePlace.PLAYGROUND, 40);
            stands(null);
            asTheyCome();
            return as;
        });
        // KEL?'s charged ball by its own POWER (it went by his common throw's hit, whatever it was set to).
        double[] each = new double[2];
        step(1, () -> command("tick rate 100"));
        for (int i = 0; i < 2; i++) {
            int of = i;
            serverCheck(1, "KEL? told to charge one, its POWER x" + (i + 1), player -> {
                FriendBoss.holdForTests = true;
                set(all -> all.with(FoeSettings.knob(FoeBook.of("kel"), FriendSheets.KEL_CHARGE, FoeSkill.Knob.POWER), of + 1.0));
                FriendsTests.put(player, 16.5, 27, 180);
                FriendsTests.whole(player);
                return FriendsTests.tell(FriendKind.KEL, FriendBoss.Act.CHARGE);
            });
            serverUntil(200, "...thrown", player -> bounces(player));
            serverCheck(1, "(what it takes, each time)", player -> {
                stands(player);
                return true;
            });
            serverUntil(400, "...done with bouncing", player -> !bounces(player));
            serverCheck(1, i == 0 ? "...it hit more than once" : "...and takes twice as much", player -> {
                double[] his = BY.entrySet().stream().filter(by -> by.getKey().endsWith("kel")).map(Map.Entry::getValue).findFirst().orElse(new double[2]);
                each[of] = his[1] / Math.max(1, his[0]);
                LOGGER.info("[OMORITEST] his charged ball, POWER x{}: {} times, {} each", of + 1, (int) his[0], each[of]);
                stands(null);
                return his[0] > 1 && (of == 0 || Math.abs(each[1] / each[0] - 2) < 0.5);
            });
        }
        serverCheck(1, "(as they come)", player -> {
            FriendBoss.holdForTests = false;
            asTheyCome();
            return true;
        });
        step(1, () -> command("tick rate 20"));
        commands(20, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }

    private static boolean bounces(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(KelBall.class, player.getBoundingBox().inflate(60)).stream().anyMatch(ball -> ball.charged() && !ball.rests());
    }

    /** What is told of the fights with that one there, as it comes and on each difficulty; into {@code wrong}, one that is easier on a harder one. */
    private static List<String> fights(FoeSheet sheet, FoePlace place, List<String> wrong) {
        List<String> lines = new ArrayList<>();
        int omori = FoeDuel.meant(sheet, place);
        for (com.omori.omorimod.balance.Loadout gear : new com.omori.omorimod.balance.Loadout[]{null, BalanceTests.NETHERITE}) {
            StringBuilder line = new StringBuilder(String.format(Locale.ROOT, "FIGHT;%s;%s;%d;%s", sheet.id, place, omori, gear == null ? "omori" : "netherite"));
            double before = Double.MAX_VALUE, slowest = 0;
            for (Difficulty difficulty : Difficulty.values()) {
                FoeSettings set = difficulty.on(FoeSettings.AS_IT_COMES).about(sheet);
                long began = System.nanoTime();
                FoeDuel.Told told = FoeDuel.reckon(set, sheet, place, FoeDuel.met(set, sheet, place, omori), 1, new FoeDuel.Rival(omori, gear == null ? null : gear.gear(), 50));
                slowest = Math.max(slowest, (System.nanoTime() - began) / 1e9);
                // (What they are left with, of all the fights, those lost too.)
                double left = told.wins() / 100 * Math.max(0, told.left());
                line.append(String.format(Locale.ROOT, ";%s %.0f%% %.0fs %.0f%% left, %d", difficulty, told.wins(), told.seconds(), left * 100, told.hard()));
                if (left > before + 0.04) wrong.add(sheet.id + " " + place + " " + difficulty + (gear == null ? "" : " (netherite)") + ": " + before + " -> " + left);
                before = left;
            }
            lines.add(line + String.format(Locale.ROOT, ";%.2f s", slowest));
        }
        return lines;
    }

    static void sectionsFoes(Minecraft mc) {
        Fighter[] with = new Fighter[2];

        section("foes.fights");
        serverCheck(1, "the harder the difficulty, the harder each of the fights is told to be", player -> {
            List<String> wrong = java.util.Collections.synchronizedList(new ArrayList<>());
            List<String> lines = FoeBook.all().parallelStream().flatMap(sheet -> sheet.homes().stream().flatMap(home -> fights(sheet, home.place(), wrong).stream())).toList();
            lines.forEach(line -> LOGGER.info("[OMORITEST] {}", line));
            return all(wrong, "fights", lines.size() * Difficulty.values().length);
        });
        serverCheck(1, "STRANGER: minutes of it, its shears turning most of it aside; and nobody but an OMORI brings it down", player -> {
            FoeDuel.Told[] told = new FoeDuel.Told[2];
            for (int i = 0; i < 2; i++) {
                told[i] = FoeDuel.reckon(FoeSettings.AS_IT_COMES, StrangerSheets.STRANGER, FoePlace.CHURCH, 45, 1, new FoeDuel.Rival(45, i == 0 ? null : BalanceTests.NETHERITE.gear(), 50));
                LOGGER.info("[OMORITEST] STRANGER, {}: {}", i == 0 ? "an OMORI" : "in netherite", told[i]);
            }
            return told[0].seconds() > 180 && told[0].seconds() < 360 && told[0].blows() > 200 && told[0].blows() < 450 && told[0].hard() < 6 && told[1].hard() == 6 && told[1].wins() == 0;
        });

        section("foes.as_they_come");
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "gamerule doMobSpawning false", "gamerule sendCommandFeedback false",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 0");
        serverCheck(20, "nothing set: every figure of every enemy as it came", player -> {
            asTheyCome();
            with[0] = Fighter.omori(player.server.overworld(), new Vec3(1020.5, -60, 1000.5), 0, 50, KnifeKind.SHINY);
            int changed = FoeFigures.changed(FoeFigures.now(with[0], EntityType.HUSK.create(player.server.overworld())));
            TestPlayers.leave(with[0]);
            return changed == 0 && !FoeRules.settings().any("");
        });
        serverCheck(1, "...nor anything of what each does", player -> {
            List<String> wrong = new ArrayList<>();
            int of = 0;
            for (FoeSheet sheet : FoeBook.all()) {
                FoeRules rules = FoeRules.of(sheet);
                for (FoeStat stat : FoeStat.values()) {
                    if (rules.times(stat) != (float) stat.comes) wrong.add(sheet + "." + stat);
                }
                for (FoeSheet.Home home : sheet.homes()) {
                    int[] levels = rules.levels(home.place());
                    if (levels[0] != home.fewest() || levels[1] != home.most()) wrong.add(sheet + " at " + home.place());
                }
                for (FoeSkill skill : sheet.skills()) {
                    of++;
                    if (!rules.may(skill) || rules.share(skill) != skill.share() || rules.heals(skill) != skill.heals() || rules.many(skill) != skill.brings()
                            || rules.wait(skill, 37) != 37 || rules.warning(skill) != skill.warning() || rules.lasts(skill, 91) != 91) {
                        wrong.add(sheet + "'s " + skill);
                    }
                }
                // (A part of another has no manner of its own: nothing it spares by itself.)
                if (rules.others() != (sheet.others() == null ? Others.ATTACKS : sheet.others()) || rules.emotion() != null || rules.exp(1234) != 1234 || rules.clams(1234) != 1234) wrong.add(sheet.id);
            }
            return all(wrong, "what each does", of);
        });
        serverCheck(1, "what an OMORI gets for beating each, as it is told", player -> {
            int[] of = {0};
            return all(eachOfTheBook(player.server.overworld(), (sheet, foe) -> {
                // (A dust slime's are of it and all its pieces; those whose fight gives it all: their own tests.)
                if (foe.givesNothing() && sheet.kind != KiteKidKind.KITE_KID || sheet.kind == GlitchKind.DUST_BUNNY || !sheet.falls(false)) return null;
                of[0]++;
                FoePlace place = sheet.kind == KiteKidKind.KITE_KID ? FoePlace.KITE_ISLAND : FoePlace.EGG;
                int[] told = sheet.gives(place, foe.omoriLevel());
                int exp = foe.expGiven() + foe.getExperienceReward(player.server.overworld(), null), clams = foe.clamsGiven() + com.omori.omorimod.clams.ClamsUtil.worth(foe);
                LOGGER.info("[OMORITEST] GIVES;{};{};{} EXP, {} CLAMS told;{}, {} so", sheet.id, foe.omoriLevel(), told[0], told[1], exp, clams);
                return Math.abs(told[0] - exp) <= 1 && Math.abs(told[1] - clams) <= 1 ? null : told[0] + " EXP and " + told[1] + " CLAMS for " + exp + " and " + clams;
            }), "what they give", of[0]) && of[0] >= 20;
        });

        section("foes.told");
        serverCheck(1, "a fight told the same by all that is set as by what bears on that one alone", player -> {
            List<String> wrong = new ArrayList<>();
            int of = 0;
            for (Difficulty difficulty : new Difficulty[]{Difficulty.EASY, Difficulty.NIGHTMARE}) {
                FoeSettings all = difficulty.on(FoeSettings.AS_IT_COMES);
                for (FoeSheet sheet : FoeBook.all()) {
                    of++;
                    FoePlace place = sheet.home();
                    int omori = FoeDuel.meant(sheet, place);
                    FoeDuel.Rival rival = new FoeDuel.Rival(omori, null, 50);
                    FoeDuel.Told by = FoeDuel.reckon(all, sheet, place, FoeDuel.met(all, sheet, place, omori), 1, rival),
                            alone = FoeDuel.reckon(all.about(sheet), sheet, place, FoeDuel.met(all, sheet, place, omori), 1, rival);
                    if (!by.equals(alone)) wrong.add(sheet.id + " on " + difficulty + ": " + by + ", " + alone);
                }
            }
            return all(wrong, "told by what bears on them", of);
        });
        serverCheck(1, "no more told of a blow than it may take in that place; a fear's own room only there", player -> {
            FoeSheet salli = FoeBook.of("salli"), cindi = FoeBook.of("cindi"), dark = FoeBook.of("something_in_the_dark"), walls = FoeBook.of("something_in_the_walls");
            FoeRules comes = new FoeRules(FoeSettings.AS_IT_COMES, salli), hard = new FoeRules(FoeSettings.AS_IT_COMES.with("foes.salli", FoeStat.DAMAGE, 2), salli),
                    strong = new FoeRules(FoeSettings.AS_IT_COMES.with(salli, salli.basic(), FoeSkill.Knob.POWER, 3), salli);
            int of = salli.home(FoePlace.PYREFLY_FOREST).most();
            List<String> wrong = new ArrayList<>();
            if (!close(FoeWords.blow(comes, salli.basic(), FoePlace.PYREFLY_FOREST, of), ForestSomethings.SHARE_MOST)) wrong.add("SALLI's " + FoeWords.blow(comes, salli.basic(), FoePlace.PYREFLY_FOREST, of));
            if (!close(FoeWords.blow(strong, salli.basic(), FoePlace.PYREFLY_FOREST, of), ForestSomethings.SHARE_MOST)) wrong.add("SALLI's, stronger");
            if (!close(FoeWords.blow(hard, salli.basic(), FoePlace.PYREFLY_FOREST, of), 2 * ForestSomethings.SHARE_MOST)) wrong.add("SALLI's, twice the DAMAGE");
            if (!close(FoeWords.blow(comes, salli.basic(), FoePlace.EGG, of), salli.kind.share())) wrong.add("SALLI's, out of an egg");
            if (!close(FoeWords.blowOnOthers(comes, salli.basic(), FoePlace.PYREFLY_FOREST, of), salli.kind.minecraftDamage() * ForestSomethings.SHARE_MOST / salli.kind.share())) wrong.add("SALLI's on others");
            if (!FoeWords.takes(comes, cindi.basic(), FoePlace.PYREFLY_FOREST, of).getString().contains("10%")) wrong.add("CINDI's: " + FoeWords.takes(comes, cindi.basic(), FoePlace.PYREFLY_FOREST, of).getString());
            if (dark.skill(FoePlace.EGG, SomethingSheets.DARK_FALL) != null || dark.skill(FoePlace.FEARS, SomethingSheets.DARK_FALL) == null) wrong.add("DARK's fall");
            FoeSkill calls = walls.skill(FoePlace.EGG, SomethingSheets.WALLS_SPIDERS), rains = walls.skill(FoePlace.OVERWORLD, SomethingSheets.WALLS_SPIDERS);
            if (calls == null || calls.brings() != 2 || calls.most() != 300 || rains == null || rains.brings() != 7) wrong.add("WALLS' BABY SPIDERS: " + calls + ", " + rains);
            FoeRules dark1 = new FoeRules(FoeSettings.AS_IT_COMES, dark);
            if (!close(FoeWords.blowOnOthers(dark1, SomethingSheets.DARK_FALL, FoePlace.FEARS, 45), 5)) wrong.add("a fall, of one who is none: " + FoeWords.blowOnOthers(dark1, SomethingSheets.DARK_FALL, FoePlace.FEARS, 45));
            return all(wrong, "what is told of a blow there", 10);
        });
        serverCheck(1, "so many levels more than each of them is of, wherever it is met", player -> {
            List<String> wrong = new ArrayList<>();
            int of = 0;
            for (FoeSheet sheet : FoeBook.all()) {
                for (FoeSheet.Home home : sheet.homes()) {
                    FoeRules comes = new FoeRules(FoeSettings.AS_IT_COMES, sheet), more = new FoeRules(FoeSettings.AS_IT_COMES.with(FoeSettings.levels(sheet.boss), 5), sheet),
                            fewer = new FoeRules(FoeSettings.AS_IT_COMES.with(FoeSettings.levels(sheet.boss), -5), sheet);
                    for (int omori : new int[]{1, 10, 23, 50}) {
                        int as = comes.level(home.place(), omori);
                        if (as != net.minecraft.util.Mth.clamp(omori, home.fewest(), home.most())) wrong.add(sheet.id + " " + home.place() + " as it comes: " + as + " for " + omori);
                        if (more.level(home.place(), omori) != Math.min(50, as + 5)) wrong.add(sheet.id + " " + home.place() + " +5: " + more.level(home.place(), omori) + " for " + omori);
                        if (fewer.level(home.place(), omori) != Math.max(1, as - 5)) wrong.add(sheet.id + " " + home.place() + " -5: " + fewer.level(home.place(), omori) + " for " + omori);
                        int its = more.level(home.place(), omori);
                        if (more.within(home.place(), its) != its) wrong.add(sheet.id + " " + home.place() + ": not of its levels once there");
                        of += 4;
                    }
                }
            }
            return all(wrong, "levels more and fewer", of);
        });
        serverCheck(1, "those it brings as hard as they are set; as many blows as it lasts", player -> {
            FoeSheet walls = FoeBook.of("something_in_the_walls"), baby = FoeBook.of("baby_spider"), abbi = FoeBook.of("abbi");
            List<String> wrong = new ArrayList<>();
            UnaryOperator<FoeSettings> set = all -> all.with("foes.something_in_the_walls", FoeStat.DAMAGE, 2).with("foes.baby_spider", FoeStat.DAMAGE, 3).with("foes.baby_spider", FoeStat.OTHERS_DAMAGE, 2)
                    .with(walls, SomethingSheets.WALLS_SPIDERS, FoeSkill.Knob.POWER, 1.5).with("general.bosses.levels", 2).with("general.enemies.levels", 2);
            set(set);
            SomethingMob by = (SomethingMob) FoeWatch.type(player.server.overworld(), SomethingKind.SOMETHING_IN_THE_WALLS).create(player.server.overworld()),
                    spider = (SomethingMob) FoeWatch.type(player.server.overworld(), SomethingKind.BABY_SPIDER).create(player.server.overworld());
            by.setOmoriLevel(44);
            spider.broughtBy(by);
            if (spider.omoriLevel() != 44) wrong.add("a BABY SPIDER of level " + spider.omoriLevel());
            FoeRules rules = FoeRules.of(walls);
            double told = FoeWords.blow(rules, SomethingSheets.WALLS_SPIDERS, FoePlace.FEARS, 44), toldOthers = FoeWords.blowOnOthers(rules, SomethingSheets.WALLS_SPIDERS, FoePlace.FEARS, 44);
            if (!close(told, baby.kind.share() * 1.5 * 3)) wrong.add("a bite told " + told);
            if (!close(toldOthers, baby.kind.minecraftDamage() * 1.5 * 3 * 2)) wrong.add("a bite on others told " + toldOthers);
            Fighter omori = Fighter.omori(player.server.overworld(), new Vec3(1000.5, -60, 1000.5), 0, 44, KnifeKind.SHINY),
                    other = Fighter.player(player.server.overworld(), new Vec3(1002.5, -60, 1000.5), 0, com.omori.omorimod.balance.Loadout.NOTHING);
            float its = spider.share(com.omori.omorimod.something.SomethingSkill.ATTACK), bites = spider.damageTo(omori, its) / omori.getMaxHealth(), onOthers = spider.damageTo(other, its);
            TestPlayers.leave(omori);
            TestPlayers.leave(other);
            LOGGER.info("[OMORITEST] BITES;{} of HEART told, {} so;{} told, {} so", told, bites, toldOthers, onOthers);
            if (Math.abs(bites / told - 1) > 0.06) wrong.add("a bite takes " + bites + ", told " + told);
            if (!close(onOthers, toldOthers)) wrong.add("a bite does " + onOthers + ", told " + toldOthers);
            by.discard();
            spider.discard();
            asTheyCome();
            for (double times : new double[]{1, 2, 0}) {
                FoeRules hers = new FoeRules(FoeSettings.AS_IT_COMES.with(abbi, AbyssSheets.ABBI_SEIZE, FoeSkill.Knob.LASTS, times), abbi);
                int blows = hers.blows(AbyssSheets.ABBI_SEIZE), so = (int) java.util.stream.IntStream.range(1, hers.lasts(AbyssSheets.ABBI_SEIZE, AbbiTentacle.HOLD)).filter(t -> t % AbbiTentacle.SQUEEZE_EVERY == 0).count();
                if (blows != so) wrong.add("SEIZE lasting x" + times + ": " + blows + " squeezes told, " + so);
            }
            return all(wrong, "those it brings", 8);
        });

        section("foes.set");
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "gamerule doMobSpawning false", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 0");
        Map<String, float[]> came = new HashMap<>();
        serverCheck(20, "(as they come: written down)", player -> {
            asTheyCome();
            ServerLevel level = player.server.overworld();
            with[0] = Fighter.omori(level, new Vec3(1020.5, -60, 1000.5), 0, 30, KnifeKind.SHINY);
            with[1] = Fighter.player(level, new Vec3(1020.5, -60, 1020.5), 0, BalanceTests.LEATHER);
            eachOfTheBook(level, (sheet, foe) -> {
                came.put(sheet.id, new float[]{foe.getMaxHealth() * foe.heartScale(), foe.damageTo(with[0]), foe.damageTo(with[1]), foe.damageTo(with[0], 0.03F),
                        (float) foe.getAttributeValue(Attributes.MOVEMENT_SPEED), (float) foe.getAttributeValue(Attributes.FOLLOW_RANGE), foe.expGiven(), foe.clamsGiven(),
                        com.omori.omorimod.clams.ClamsUtil.worth(foe), foe.getExperienceReward(level, null)});
                return null;
            });
            return came.size() == inTheWorld(level) && came.size() >= 16;
        });
        serverCheck(1, "HEART, damage, speed, sight: of all the bosses, of all the rest, of each: together", player -> {
            set(all -> {
                all = all.with(BOSSES, FoeStat.HEART, 2).with(ENEMIES, FoeStat.HEART, 0.5).with(BOSSES, FoeStat.DAMAGE, 0.5).with(ENEMIES, FoeStat.DAMAGE, 3)
                        .with(ENEMIES, FoeStat.SPEED, 2).with(BOSSES, FoeStat.SPEED, 2).with(ENEMIES, FoeStat.SIGHT, 0.5);
                for (FoeSheet sheet : FoeBook.all()) {
                    if (sheet.has(FoeStat.HEART)) all = all.with(FoeSettings.of(sheet), FoeStat.HEART, 1.5);
                    if (sheet.has(FoeStat.OTHERS_DAMAGE)) all = all.with(FoeSettings.of(sheet), FoeStat.OTHERS_DAMAGE, 2);
                }
                return all;
            });
            return all(eachOfTheBook(player.server.overworld(), (sheet, foe) -> {
                float[] was = came.get(sheet.id);
                foe.rulesChanged();
                double heart = was[0] * (sheet.has(FoeStat.HEART) ? (sheet.boss ? 3 : 0.75) : 1), damage = sheet.has(FoeStat.DAMAGE) ? sheet.boss ? 0.5 : 3 : 1;
                float now = foe.getMaxHealth() * foe.heartScale();
                // (Minecraft's health in whole points.)
                if (Math.abs(now - heart) > Math.max(1, 0.76 * (sheet.boss ? 3 : 1)) * foe.heartScale()) return "HEART " + now + " for " + heart;
                if (!close(foe.damageTo(with[0]), was[1] * damage)) return "its blow " + foe.damageTo(with[0]) + " for " + was[1] * damage;
                if (!close(foe.damageTo(with[1]), was[2] * damage * (sheet.has(FoeStat.OTHERS_DAMAGE) ? 2 : 1))) return "on no OMORI " + foe.damageTo(with[1]) + ", it was " + was[2];
                if (!close(foe.damageTo(with[0], 0.03F), was[3] * damage)) return "a skill's blow " + foe.damageTo(with[0], 0.03F) + " for " + was[3] * damage;
                if (foe.damageTo(with[0], 0) != 0 || foe.damageTo(with[1], 0) != 0) return "a blow set to take nothing: " + foe.damageTo(with[0], 0);
                // (A mob goes as fast as its square: section foes.speed.)
                if (sheet.has(FoeStat.SPEED) && !close(foe.getAttributeValue(Attributes.MOVEMENT_SPEED), was[4] * Math.sqrt(2))) return "speed " + foe.getAttributeValue(Attributes.MOVEMENT_SPEED);
                if (sheet.has(FoeStat.SIGHT) && !close(foe.getAttributeValue(Attributes.FOLLOW_RANGE), was[5] / 2)) return "sight " + foe.getAttributeValue(Attributes.FOLLOW_RANGE);
                // (By its HEART before anything is set, in whole points: one more or less.)
                return foe.expGiven() >= was[6] - 1 && Math.abs(com.omori.omorimod.clams.ClamsUtil.worth(foe) - was[8]) <= 1 ? null
                        : "CLAMS " + com.omori.omorimod.clams.ClamsUtil.worth(foe) + " for " + was[8] + ", whatever its HEART";
            }), "HEART, damage, speed, sight", came.size());
        });
        serverCheck(1, "EXP, CLAMS, Minecraft's experience; DEFENSE and the hits of those who are no OMORI", player -> {
            set(all -> {
                for (boolean bosses : new boolean[]{true, false}) {
                    String group = FoeSettings.group(bosses);
                    all = all.with(group, FoeStat.EXP, 2).with(group, FoeStat.CLAMS, 3).with(group, FoeStat.OTHERS_XP, 4).with(group, FoeStat.DEFENSE, 0.5).with(group, FoeStat.OTHERS_HITS, 0.5);
                }
                return all;
            });
            return all(eachOfTheBook(player.server.overworld(), (sheet, foe) -> {
                float[] was = came.get(sheet.id);
                // (Those that give nothing have none of these to be set.)
                int exp = sheet.has(FoeStat.EXP) ? 2 : 1, clams = sheet.has(FoeStat.CLAMS) ? 3 : 1, xp = sheet.has(FoeStat.OTHERS_XP) ? 4 : 1;
                if (Math.abs(foe.expGiven() - exp * was[6]) > 2 || Math.abs(foe.clamsGiven() - clams * was[7]) > 3) return "gives " + foe.expGiven() + ", " + foe.clamsGiven();
                if (Math.abs(com.omori.omorimod.clams.ClamsUtil.worth(foe) - clams * was[8]) > 3) return "worth " + com.omori.omorimod.clams.ClamsUtil.worth(foe);
                if (foe.getExperienceReward(player.server.overworld(), null) != Math.round(xp * was[9])) return "xp " + foe.getExperienceReward(player.server.overworld(), null);
                // (Beaten by an OMORI, EXP as any: as their EXP is set.)
                foe.setLastHurtByPlayer(with[0]);
                if (foe.getExperienceReward(player.server.overworld(), null) != Math.round(exp * was[9])) return "xp to an OMORI " + foe.getExperienceReward(player.server.overworld(), null);
                foe.setLastHurtByPlayer(with[1]);
                if (foe.getExperienceReward(player.server.overworld(), null) != Math.round(xp * was[9])) return "xp to one who is none " + foe.getExperienceReward(player.server.overworld(), null);
                return foe.felt(with[0]) == 0.5F && foe.felt(with[1]) == 0.25F && foe.felt(null) == 0.5F ? null : "felt " + foe.felt(with[0]) + ", " + foe.felt(with[1]);
            }), "what each gives and feels", came.size());
        });
        serverCheck(1, "its levels where it is met: each one's own, and so many more for all", player -> {
            set(all -> {
                for (FoeSheet sheet : FoeBook.all()) {
                    for (FoeSheet.Home home : sheet.homes()) all = all.with(FoeSettings.levels(sheet, home.place()), List.of(7, 9));
                }
                return all.with(FoeSettings.levels(false), 3);
            });
            List<String> wrong = new ArrayList<>();
            int of = 0;
            RandomSource random = player.getRandom();
            for (FoeSheet sheet : FoeBook.all()) {
                int more = sheet.boss ? 0 : 3;
                for (FoeSheet.Home home : sheet.homes()) {
                    of++;
                    FoeRules rules = FoeRules.of(sheet);
                    int one = rules.level(home.place(), random);
                    if (one < 7 + more || one > 9 + more || rules.level(home.place(), 50) != 9 + more || rules.level(home.place(), 1) != 7 + more) wrong.add(sheet + " at " + home.place());
                }
            }
            return all(wrong, "levels", of) && GlitchSpawner.levelAt(GlitchKind.SPROUT_MOLE, 90, random) >= 10;
        });
        OmoriFoe[] there = new OmoriFoe[1];
        serverCheck(1, "one there, hurt, as it is changed: at once, as hurt as it was", player -> {
            asTheyCome();
            there[0] = spawnGlitch(player.server.overworld(), GlitchKind.SHADY_MOLE, 3, 1010.5, -60, 1000.5, 90, true);
            there[0].setOmoriLevel(41);
            there[0].setHealth(there[0].getMaxHealth() / 4);
            came.put("there", new float[]{there[0].getMaxHealth(), (float) there[0].getAttributeValue(Attributes.MOVEMENT_SPEED)});
            set(all -> all.with("foes.shady_mole", FoeStat.HEART, 2).with("foes.shady_mole", FoeStat.SPEED, 1.5));
            return true;
        });
        serverCheck(2, "...so it is", player -> {
            float[] was = came.get("there");
            LOGGER.info("[OMORITEST] HEART {} (it was {}), {} of it left; speed {} ({})", there[0].getMaxHealth(), was[0], there[0].getHealth(),
                    there[0].getAttributeValue(Attributes.MOVEMENT_SPEED), was[1]);
            boolean so = Math.abs(there[0].getMaxHealth() - 2 * was[0]) <= 1 && Math.abs(there[0].getHealth() / there[0].getMaxHealth() - 0.25) < 0.01
                    && close(there[0].getAttributeValue(Attributes.MOVEMENT_SPEED), was[1] * Math.sqrt(1.5));
            there[0].discard();
            return so;
        });
        serverCheck(1, "the file read again says the same; nothing set, nothing in it but what comes", player -> {
            set(all -> all.with("foes.shady_mole", FoeStat.HEART, 2).with(FoeBook.of("sprout_mole"), GlitchSheets.BURST, FoeSkill.Knob.WARNING, 1.5)
                    .with(FoeSettings.does(FoeBook.of("shark_fin"), GlitchSheets.RUSH), false).with(FoeSettings.emotion(FoeBook.of("rabbit")), "SAD")
                    .with(FoeSettings.others(FoeBook.of("rabbit")), "DEFENDS"));
            FoeSettings is = FoeRules.settings();
            boolean so = is.all().size() == 5 && FoeRules.of(GlitchKind.SPROUT_MOLE).warning(GlitchSheets.BURST) == 45 && !FoeRules.of(GlitchKind.SHARK_FIN).may(GlitchSheets.RUSH)
                    && FoeRules.of(GlitchKind.RABBIT).emotion() == Emotion.SAD && FoeRules.of(GlitchKind.RABBIT).others() == Others.DEFENDS;
            LOGGER.info("[OMORITEST] {} names to set; set: {}", FoesConfig.names().size(), is);
            // (All of them and one of them together, no further than either goes; one level alone: that one.)
            set(all -> all.with(BOSSES, FoeStat.EXP, 1000).with("foes.kel", FoeStat.EXP, 1000).with(ENEMIES, FoeStat.HEART, 0.05).with("foes.rabbit", FoeStat.HEART, 0.05)
                    .with(FoeSettings.levels(FoeBook.of("rabbit"), FoePlace.EGG), List.of(12)));
            so &= FoeRules.of(FoeBook.of("kel")).times(FoeStat.EXP) == 1000 && FoeRules.of(GlitchKind.RABBIT).times(FoeStat.HEART) == 0.05F
                    && java.util.Arrays.equals(FoeRules.of(GlitchKind.RABBIT).levels(FoePlace.EGG), new int[]{12, 12});
            asTheyCome();
            TestPlayers.leave(with[0]);
            TestPlayers.leave(with[1]);
            return so && FoeRules.settings().all().isEmpty();
        });

        // ---------------------------------------------------------------- one change on the heels of another

        section("foes.quick");
        // (Once written, the file is read again on its own half a second later, in another thread: what is set right then is not to be lost, nor put back.)
        for (int ticks = 9; ticks <= 16; ticks++) {
            double times = 1 + ticks / 10.0;
            serverCheck(40, "(one thing set)", player -> {
                set(all -> all.with("foes.kel", FoeStat.HEART, times));
                return FoeRules.settings().all().size() == 1;
            });
            serverCheck(ticks, "another " + ticks + " ticks later: both of them, at once", player -> {
                FoesConfig.choose(FoeRules.settings().with("foes.rabbit", FoeStat.DAMAGE, times));
                return both(times);
            });
            serverCheck(40, "...and with the file read again", player -> both(times));
        }
        serverCheck(1, "(as they come again)", player -> {
            asTheyCome();
            return FoeRules.settings().all().isEmpty();
        });

        // ---------------------------------------------------------------- left to fight

        section("foes.loose");
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "gamerule doMobSpawning false", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 0");
        serverUntil(1200, "(where each of them will be: there already)", player -> FoeWatch.ready(player.server.overworld(), GlitchKind.values().length));
        Map<FoeKind, double[]> asItCame = new HashMap<>();
        Map<FoeKind, Double> inTheGame = new HashMap<>();
        // (For long enough: a WATERMELON MIMIC's shots go round about, and some of them for a good while.)
        watched("as they come", all -> all, true, 2400, watch -> {
            asItCame.put(watch.foe.foeKind(), new double[]{watch.hits.size(), watch.each(), watch.apart(), watch.between()});
            inTheGame.put(watch.foe.foeKind(), watch.took() / watch.ticks * 20);
            // (Each of them gets to whoever is there, and hits.)
            return watch.hits.size() >= 3 || watch.foe.foeKind() == GlitchKind.SPROUT_MOLE ? null : watch.hits.size() + " hits";
        });
        serverCheck(1, "what one told of a fight takes standing there, a second, beside what they took in the game (balance/FoeDuel)", player -> {
            List<String> wrong = new ArrayList<>();
            inTheGame.forEach((kind, took) -> {
                FoeSheet sheet = FoeBook.of(kind);
                int of = kind.mostLevel();
                double told = FoeDuel.takes(FoeSettings.AS_IT_COMES, sheet, sheet.homes().getFirst().place(), of, 1, new FoeDuel.Rival(of, null, 0), 30);
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TOLD;%s;%d;%.4f of the HEART a second;%.4f in the game;x%.2f", sheet.id, of, told, took, told / took));
                // (A SPROUT MOLE's one burst; those that go round or dash, now nearer and now farther.)
                if (kind != GlitchKind.SPROUT_MOLE && (told / took > 1.7 || told / took < 0.6)) wrong.add(sheet.id + ": " + told + " for " + took);
            });
            return all(wrong, "told of as they are", inTheGame.size());
        });
        // (The same of a player who is no OMORI, in diamond; for longer, as those that dash now and then have their luck.)
        Map<FoeKind, Double> ofOthers = new HashMap<>();
        watched("with a player in diamond", all -> all, BalanceTests.DIAMOND, 2400, watch -> {
            ofOthers.put(watch.foe.foeKind(), watch.took() / watch.ticks * 20);
            return watch.hits.size() >= 3 || watch.foe.foeKind() == GlitchKind.SPROUT_MOLE ? null : watch.hits.size() + " hits";
        });
        serverCheck(1, "what one told of a fight takes of a player in diamond who stands there, beside what they took in the game", player -> {
            List<String> wrong = new ArrayList<>();
            ofOthers.forEach((kind, took) -> {
                FoeSheet sheet = FoeBook.of(kind);
                int of = kind.mostLevel();
                double told = FoeDuel.takes(FoeSettings.AS_IT_COMES, sheet, sheet.homes().getFirst().place(), of, 1, new FoeDuel.Rival(of, BalanceTests.DIAMOND.gear(), 0), 30);
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] TOLD;%s;in diamond;%.4f of the health a second;%.4f in the game;x%.2f", sheet.id, told, took, told / took));
                if (kind != GlitchKind.SPROUT_MOLE && (told / took > 1.7 || told / took < 0.6)) wrong.add(sheet.id + ": " + told + " for " + took);
            });
            return all(wrong, "told of as they are", ofOthers.size());
        });
        watched("what their blows take, halved", all -> all.with(ENEMIES, FoeStat.DAMAGE, 0.5), true, 400, watch -> {
            double was = asItCame.get(watch.foe.foeKind())[1];
            return watch.foe.foeKind() == GlitchKind.SPROUT_MOLE || Math.abs(watch.each() / was - 0.5) < 0.12 ? null : watch.each() + ", it was " + was;
        });
        watched("their waits three times as long", all -> all.with(ENEMIES, FoeStat.WAITS, 3), true, 1200, watch -> {
            double[] was = asItCame.get(watch.foe.foeKind());
            // (So many fewer in the same time as their sheet says; half of that at least, as luck has it.)
            FoeSkill basic = FoeBook.of(watch.foe.foeKind()).basic();
            double wait = (basic.least() + basic.most()) / 2.0, longer = (3 * wait + basic.busy()) / Math.max(1, wait + basic.busy());
            LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] WAITS;%s;%d hits;%d it was;x%.2f told;x%.2f so", watch.foe.foeKind(), watch.hits.size(), (int) was[0], longer, was[0] / Math.max(1, watch.hits.size())));
            // (...or no more often than that wait: one that hops about hits as soon as it may.)
            double most = Math.max(was[0] / (1 + (longer - 1) / 2), watch.ticks / (3 * wait + basic.busy()));
            return watch.foe.foeKind() == GlitchKind.SPROUT_MOLE || watch.hits.size() <= most + 1 ? null : watch.hits.size() + " hits, it was " + was[0];
        });
        watched("nothing to do with those who are no OMORI until hurt", all -> {
            for (FoeSheet sheet : FoeBook.all()) all = all.with(FoeSettings.others(sheet), "DEFENDS");
            return all;
        }, false, 300, watch -> watch.hits.isEmpty() && watch.foe.getTarget() == null ? null : watch.hits.size() + " hits");
        serverCheck(1, "...hurt by them, after them", player -> {
            for (FoeWatch watch : FoeWatch.all()) {
                watch.foe.invulnerableTime = 0;
                watch.foe.hurt(watch.on.damageSources().playerAttack(watch.on), 1);
            }
            return true;
        });
        step(1, () -> command("tick rate 300"));
        serverUntil(400, "(...left)", player -> FoeWatch.all().getFirst().ticks >= 800);
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "...and they do", player -> {
            List<String> wrong = new ArrayList<>();
            for (FoeWatch watch : FoeWatch.all()) {
                // (One that keeps its distance may not have hit yet: after them, then.)
                if (watch.hits.isEmpty() && watch.foe.isAlive() && watch.foe.getTarget() != watch.on) {
                    wrong.add(watch.foe.foeKind() + " after " + watch.foe.getTarget() + ", " + watch.foe.distanceTo(watch.on) + " from them, hurt by " + watch.foe.getLastHurtByMob());
                }
            }
            return all(wrong, "those hurt", FoeWatch.all().size());
        });
        serverCheck(1, "nothing to do with them whatever they do", player -> {
            set(all -> {
                for (FoeSheet sheet : FoeBook.all()) all = all.with(FoeSettings.others(sheet), "IGNORES");
                return all;
            });
            FoeWatch.all().forEach(watch -> watch.hits.clear());
            return true;
        });
        step(1, () -> command("tick rate 300"));
        serverUntil(400, "(...left)", player -> FoeWatch.all().getFirst().ticks >= 1200);
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "...not a hit", player -> {
            List<String> wrong = new ArrayList<>();
            for (FoeWatch watch : FoeWatch.all()) {
                // (A SPROUT MOLE may have burst before that.)
                if (watch.foe.isAlive() && (!watch.hits.isEmpty() || watch.foe.getTarget() != null)) wrong.add(watch.foe.foeKind() + ": " + watch.hits.size() + " hits");
            }
            int of = FoeWatch.all().size();
            FoeWatch.clear();
            asTheyCome();
            return all(wrong, "those with nothing to do with them", of);
        });

        // ---------------------------------------------------------------- how fast they go, how far they see

        section("foes.speed");
        commands(1, "class @s omori", "gamemode creative", "difficulty normal", "time set noon", "gamerule doMobSpawning false", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 0");
        serverUntil(1200, "(where each of them will be: there already)", player -> FoeWatch.ready(player.server.overworld(), GlitchKind.values().length));
        Map<FoeKind, Double> pace = new HashMap<>(), near = new HashMap<>();
        for (double times : new double[]{1, 2, 4, 0.5}) {
            serverCheck(1, "(from afar, x" + times + " as fast)", player -> {
                FoeWatch.clear();
                set(all -> {
                    all = all.with(ENEMIES, FoeStat.SPEED, times).with(ENEMIES, FoeStat.SIGHT, 3);
                    for (GlitchKind kind : GlitchKind.values()) {
                        // (On its way, and nothing else.)
                        FoeSheet sheet = FoeBook.of(kind);
                        for (FoeSkill skill : sheet.skills()) if (!skill.always()) all = all.with(FoeSettings.does(sheet, skill), false);
                    }
                    return all;
                });
                int n = 0;
                for (GlitchKind kind : GlitchKind.values()) {
                    FoeWatch watch = FoeWatch.put(player.server.overworld(), n++, kind, kind.mostLevel(), true, 26, null);
                    // (There, or as near as it wants to be, too soon for two seconds of it.)
                    if (kind == GlitchKind.GHOST_BUNNY || kind == GlitchKind.SHADY_MOLE || times > 2) watch.over = 12;
                }
                return true;
            });
            step(1, () -> command("tick rate 300"));
            serverUntil(600, "(...on their way)", player -> FoeWatch.all().getFirst().ticks >= 180);
            step(1, () -> command("tick rate 20"));
            serverCheck(1, "x" + times + " as fast: so they go", player -> {
                List<String> wrong = new ArrayList<>();
                for (FoeWatch watch : FoeWatch.all()) {
                    FoeKind kind = watch.foe.foeKind();
                    pace.putIfAbsent(kind, watch.fastest);
                    near.putIfAbsent(kind, watch.nearest);
                    double was = pace.get(kind), so = watch.fastest / Math.max(0.01, was);
                    LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] PACE;%s;x%s;%.2f blocks a second;x%.2f of %.2f;%.1f off;%s", kind, times, watch.fastest, so, was, watch.nearest, watch.trail));
                    if (kind == GlitchKind.WATERMELON_MIMIC) continue;
                    // (Seen for a moment only, the fastest: of one that hops, its hop, and none of its rest before the next.)
                    if (watch.fastest < 0.3 || so < times * (times > 2 ? 0.45 : 0.7) || so > times * (times > 2 ? 1.8 : 1.4)) wrong.add(kind + ": x" + so);
                    if (times > 1 && watch.nearest > near.get(kind) + 3) wrong.add(kind + " no nearer than " + watch.nearest + ": as it comes, " + near.get(kind));
                }
                return all(wrong, "x" + times + " as fast", FoeWatch.all().size());
            });
        }
        serverCheck(1, "(seeing nobody)", player -> {
            FoeWatch.clear();
            set(all -> all.with(ENEMIES, FoeStat.SIGHT, 0));
            int n = 0;
            for (GlitchKind kind : GlitchKind.values()) {
                FoeWatch.put(player.server.overworld(), n++, kind, kind.mostLevel(), true, 6, null);
            }
            return true;
        });
        step(1, () -> command("tick rate 300"));
        serverUntil(600, "(...left there)", player -> FoeWatch.all().getFirst().ticks >= 200);
        step(1, () -> command("tick rate 20"));
        serverCheck(1, "SIGHT at none: after nobody", player -> {
            List<String> wrong = new ArrayList<>();
            for (FoeWatch watch : FoeWatch.all()) {
                if (!watch.hits.isEmpty() || watch.foe.getTarget() != null) wrong.add(watch.foe.foeKind() + ": " + watch.hits.size() + " hits, after " + watch.foe.getTarget());
            }
            int of = FoeWatch.all().size();
            FoeWatch.clear();
            asTheyCome();
            return all(wrong, "those that see nobody", of);
        });
        friends();
    }

    /** Each of those that are met loose, left for so long before an OMORI of its level (or a player who is none) that stands there. */
    private static void watched(String how, UnaryOperator<FoeSettings> as, boolean omori, int ticks, java.util.function.Function<FoeWatch, String> wrong) {
        watched(how, as, omori ? null : com.omori.omorimod.balance.Loadout.NOTHING, ticks, wrong);
    }

    /** ...or one with that weapon and armor (null: an OMORI). */
    private static void watched(String how, UnaryOperator<FoeSettings> as, com.omori.omorimod.balance.Loadout gear, int ticks, java.util.function.Function<FoeWatch, String> wrong) {
        serverCheck(1, "(" + how + ")", player -> {
            FoeWatch.clear();
            set(as);
            ServerLevel level = player.server.overworld();
            int n = 0;
            for (GlitchKind kind : GlitchKind.values()) {
                FoeWatch.put(level, n++, kind, kind.mostLevel(), gear, 5, null);
            }
            return true;
        });
        step(1, () -> command("tick rate 300"));
        serverUntil(1200, "(...left for " + ticks + " ticks)", player -> FoeWatch.all().getFirst().ticks >= ticks);
        step(1, () -> command("tick rate 20"));
        serverCheck(1, how + ": so they are", player -> {
            List<String> off = new ArrayList<>();
            for (FoeWatch watch : FoeWatch.all()) {
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] WATCHED;%s;%s;%d;%d hits;%.4f each;%.1f apart;%.1f between", how, watch.foe.foeKind(), watch.foe.omoriLevel(),
                        watch.hits.size(), watch.each(), watch.apart(), watch.between()));
                String is = wrong.apply(watch);
                if (is != null) {
                    off.add(watch.foe.foeKind() + ": " + is);
                    LOGGER.info("[OMORITEST] ...{}'s distance: {}", watch.foe.foeKind(), watch.trail);
                }
            }
            return all(off, how, FoeWatch.all().size());
        });
    }
}
