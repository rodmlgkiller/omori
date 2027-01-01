package com.omori.omoritest;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.BalanceRules;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.battle.PlotArmor;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.stats.OmoriArmor;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.stats.OmoriStatsConfig;
import com.omori.omorimod.stats.StatWords;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's section "charm_shares" (OmoriTestMod): every CHARM does as much for an OMORI whatever its stats are made (the
 * user's, 2027-01-01: "vi que hiciste que los objetos curaran proporcionalmente a las stats de omori, eso esta correcto pero
 * hiciste lo mismo con los efectos de los charms?"): what it adds to its HEART, its JUICE, its hit and its DEFENSE is the same
 * share of them with OMORI's tables as they come and with others; what it does besides, the same too. Read off an OMORI that
 * wears it, of some levels; and, with its ENERGY up (the charms that grow with it), off its stats.
 */
final class CharmShareTests {

    private CharmShareTests() {
    }

    /** What is read with a CHARM on, or none: each of it a share of what it is without. */
    private enum What {
        HEART, JUICE, HIT, DEFENSE, SWINGS, LUCK, LANDS
    }

    private static final int[] LEVELS = {1, 12, 25, 43, 50};
    private static final KnifeKind[] KNIVES = {KnifeKind.SHINY, KnifeKind.KNIFE, KnifeKind.DULL, KnifeKind.RUSTY, KnifeKind.RED};
    /** With the tables as they come: "flower_crown 50 HEART" -> 0.278. */
    private static final Map<String, Double> COMES = new LinkedHashMap<>();
    private static int measured, off;

    private static void wears(ServerPlayer omori, Charm charm) {
        omori.setData(ModAttachments.CHARMS, charm == null ? CharmData.EMPTY : new CharmData(List.of(charm.id()), charm.id()));
    }

    /** That OMORI's, as it is now: off its attributes (what it lives and hits with), and its stats. */
    private static double[] read(ServerPlayer omori) {
        OmoriStats stats = OmoriStats.current(omori);
        return new double[]{omori.getMaxHealth(), JuiceUtil.get(omori).max(), omori.getAttributeValue(Attributes.ATTACK_DAMAGE), OmoriArmor.uncappedArmor(omori),
                omori.getAttributeValue(Attributes.ATTACK_SPEED), stats.luck(), stats.hit()};
    }

    /** The same of its stats with so much ENERGY (as the EQUIP menu reckons them). */
    private static double[] reckoned(int level, KnifeKind knife, Charm charm, int energy) {
        OmoriStats stats = OmoriStats.of(level, knife, charm, Emotion.NEUTRAL, energy);
        return new double[]{stats.heart(), stats.juice(), OmoriStatsConfig.knife(knife) + stats.attack() / 10, stats.defense(), 1 + stats.speed() / 200, stats.luck(), stats.hit()};
    }

    /** What that CHARM does of each, against what it does with the tables as they come. */
    private static void same(String which, boolean comes, double[] without, double[] with) {
        for (What what : What.values()) {
            int i = what.ordinal();
            // (A CHARM's LUCK and HIT are so many in a hundred: added. The rest, so much more or less of what there was.)
            boolean added = what == What.LUCK || what == What.LANDS;
            double does = added ? with[i] - without[i] : with[i] / without[i] - 1;
            String key = which + " " + what;
            // (Whole points of HEART and of JUICE: half of one, either way, of what there is.)
            double slack = what == What.HEART || what == What.JUICE ? 0.51 / without[i] * (1 + with[i] / without[i]) : 1e-4;
            if (comes) {
                COMES.put(key, does);
                COMES.put(key + " slack", slack);
            }
            measured++;
            if (!(Math.abs(does - COMES.getOrDefault(key, Double.NaN)) <= slack + COMES.getOrDefault(key + " slack", 0.0) + 1e-6)) {
                if (off++ < 40) {
                    LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] CHARM NOT THE SAME;%s;%.4f as it comes;%.4f now", key, COMES.getOrDefault(key, Double.NaN), does));
                }
            }
        }
    }

    private static boolean all(Fighter omori, boolean comes) {
        measured = off = 0;
        for (int l = 0; l < LEVELS.length; l++) {
            int level = LEVELS[l];
            KnifeKind knife = KNIVES[l];
            wears(omori, null);
            omori.is(level, knife, Emotion.NEUTRAL);
            double[] without = read(omori);
            for (Charm charm : Charms.all()) {
                wears(omori, charm);
                omori.is(level, knife, Emotion.NEUTRAL);
                same(charm.id() + " " + level, comes, without, read(omori));
                same(charm.id() + " " + level + " with 10 ENERGY", comes, reckoned(level, knife, null, 10), reckoned(level, knife, charm, 10));
            }
        }
        wears(omori, null);
        return off == 0;
    }

    /** What some do besides their stats, as a share of what an OMORI has. */
    private static boolean besides(Fighter omori, boolean comes, StringBuilder said) {
        double[] does = new double[3];
        omori.is(50, KnifeKind.RED, Emotion.NEUTRAL);
        for (int i = 0; i < 2; i++) {
            // BREADPHONES: SNACKS heal twice as much.
            wears(omori, i == 0 ? null : Charms.get("breadphones"));
            omori.is(50, KnifeKind.RED, Emotion.NEUTRAL);
            omori.setHealth(1);
            for (PocketItem item : PocketItem.values()) {
                omori.getCooldowns().removeCooldown(item.item());
            }
            float had = omori.getHealth();
            PocketUtil.eat(omori, PocketItem.BREAD);
            does[i] = (omori.getHealth() - had) / omori.getMaxHealth();
        }
        // LUCKY TOKEN: a blow that would kill leaves it that much.
        wears(omori, Charms.get("lucky_token"));
        omori.is(50, KnifeKind.RED, Emotion.NEUTRAL);
        omori.setHealth(omori.getMaxHealth());
        omori.invulnerableTime = 0;
        PlotArmor.restore(omori);
        omori.hurt(omori.damageSources().generic(), 100000);
        does[2] = omori.getHealth() / omori.getMaxHealth();
        wears(omori, null);
        omori.is(50, KnifeKind.RED, Emotion.NEUTRAL);
        boolean same = true;
        String[] names = {"BREAD heals", "BREAD heals with BREADPHONES", "LUCKY TOKEN leaves"};
        for (int i = 0; i < does.length; i++) {
            if (comes) {
                COMES.put(names[i], does[i]);
            }
            same &= Math.abs(does[i] - COMES.get(names[i])) < 0.004;
            said.append(String.format(Locale.ROOT, "%s%s %.2f%%", i == 0 ? "" : ", ", names[i], does[i] * 100));
        }
        // (From 1 of HEART: what it has with it on is more, and so BREAD's share of it a little less than twice.)
        return same && does[1] > 1.6 * does[0] && does[0] > 0.05;
    }

    static void sectionsCharmShares(Minecraft mc) {
        section("charm_shares");
        commands(1, "class @s omori", "omoriexp @s level 50", "omoriknife set red_knife", "charm @s equip none", "emotion @s neutral", "testplayer remove", "gamerule doMobSpawning false",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        Fighter[] one = {null};
        String[] names = {"as they come", "even with a player in netherite (the user's)", "even with one in leather", "all askew"};
        for (int t = 0; t < names.length; t++) {
            int which = t;
            serverCheck(2, "(OMORI's tables " + names[t] + ")", player -> {
                if (one[0] == null) {
                    one[0] = Fighter.omori(player.server.overworld(), new Vec3(1400.5, -60, 1400.5), 0, 50, KnifeKind.RED);
                }
                Loadout gear = which == 2 ? BalanceTests.LEATHER : BalanceTests.NETHERITE;
                if (which == 3) {
                    EvenTests.askew();
                } else {
                    BalanceRules.apply(which == 0 ? BalanceConfig.Use.OMORI : BalanceConfig.Use.LOADOUT, gear, BalanceTests.EVEN);
                }
                return true;
            });
            serverUntil(60, "(written)", player -> OmoriStatsConfig.changed() == which > 0 && player.getMaxHealth() == OmoriStats.forLevel(OmoriExp.getLevel(player)).heart());
            serverCheck(2, "tables " + names[t] + ": every CHARM adds the same share of its HEART, its JUICE, its hit and its DEFENSE as with them as they come", player -> {
                boolean same = all(one[0], which == 0);
                LOGGER.info("[OMORITEST] CHARMS;{};{} CHARMS, {} measured, {} not the same", names[which], Charms.all().size(), measured, off);
                return same && measured > 5000;
            });
            serverCheck(1, "...and what some do besides is the same", player -> {
                StringBuilder said = new StringBuilder();
                boolean same = besides(one[0], which == 0, said);
                LOGGER.info("[OMORITEST] CHARMS;{};{}", names[which], said);
                return same;
            });
            // CHEF'S HAT: so much of its JUICE every three seconds.
            serverCheck(1, "(CHEF'S HAT on, no JUICE)", player -> {
                wears(one[0], Charms.get("chefs_hat"));
                one[0].is(50, KnifeKind.RED, Emotion.NEUTRAL);
                JuiceUtil.setCurrentAndSync(one[0], 0);
                return true;
            });
            serverCheck(121, "...CHEF'S HAT gives back the same share of its JUICE in six seconds", player -> {
                Juice juice = JuiceUtil.get(one[0]);
                double back = juice.current() / (double) juice.max();
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] CHARMS;%s;CHEF'S HAT gives back %d of %d: %.2f%%", names[which], juice.current(), juice.max(), back * 100));
                if (which == 0) {
                    COMES.put("CHEF'S HAT", back);
                }
                wears(one[0], null);
                one[0].is(50, KnifeKind.RED, Emotion.NEUTRAL);
                // (Whole points: up to one a time, rounded up.)
                return back >= 0.1 && Math.abs(back - COMES.get("CHEF'S HAT")) <= 2.01 / juice.max();
            });
            if (which < 2) {
                // For the report: what each says it gives (an OMORI's of level 50 with the RED KNIFE), and its HEART, hit and DEFENSE with it.
                serverCheck(1, "(what they say)", player -> {
                    wears(one[0], null);
                    one[0].is(50, KnifeKind.RED, Emotion.NEUTRAL);
                    double[] without = read(one[0]);
                    for (Charm charm : Charms.all()) {
                        wears(one[0], charm);
                        one[0].is(50, KnifeKind.RED, Emotion.NEUTRAL);
                        double[] with = read(one[0]);
                        LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] CHARMWORDS;%d;%s;%s;HEART %.0f -> %.0f;JUICE %.0f -> %.0f;hit %.2f -> %.2f;DEF %.1f -> %.1f", which, charm.name(),
                                StatWords.gives(charm.effect(), one[0]), without[0], with[0], without[1], with[1], without[2], with[2], without[3], with[3]));
                    }
                    wears(one[0], null);
                    return true;
                });
            }
        }
        serverCheck(1, "(OMORI's tables as they come)", player -> {
            BalanceRules.apply(BalanceConfig.Use.OMORI, BalanceTests.NETHERITE, BalanceTests.EVEN);
            TestPlayers.leave(one[0]);
            return true;
        });
        commands(5, "omoriknife set shiny_knife", "omoriexp @s level 50", "gamemode creative");
    }
}
