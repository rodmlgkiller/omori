package com.omori.omoritest;

import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.BalanceRules;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.battle.PlotArmor;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.followup.AngryFollowUps;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.followup.HappyFollowUps;
import com.omori.omorimod.followup.MementoMori;
import com.omori.omorimod.followup.OneShotGuard;
import com.omori.omorimod.followup.Ultis;
import com.omori.omorimod.followup.UltisConfig;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import static com.omori.omoritest.FollowUpDamageTests.FD_HITS;
import static com.omori.omoritest.FollowUpDamageTests.fdCounting;
import static com.omori.omoritest.FollowUpDamageTests.fdHealing;
import static com.omori.omoritest.FollowUpDamageTests.fdTarget;
import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod: its steps and its checks are there): what OMORI's four third follow-ups (FINAL
 * STRIKE, FRENZY, TERMINATE, MEMENTO MORI) do to a player in netherite with Protection IV (/testplayer armored), the
 * user's "podrias hacer un repaso de balanceo a las ultis de omori [...] podrias decirme cual es la causa de porque esto es
 * asi" (2027-01-01).
 * <p>
 * Each used as its player would, by an OMORI of level 50, with its tables as they come ("ultis.comes") and even with a
 * player in netherite ("ultis.even"): on one with 1000 of health (all it takes, counted: "ULTI;" lines), and on one with a
 * player's 20 (whether it lives). Its knife: omoritest.ultis.knife (rusty_knife).
 */
final class UltiTests {

    private UltiTests() {
    }

    private static final String ARENA = "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0";
    /** What the one it is done to got back of itself while it was; the least it was left; whether it died; since when it is counted. */
    private static volatile float healed, least;
    private static volatile boolean died;
    private static long began;
    private static boolean listening;
    /** What was last said over the one it is done to, as this client saw it (null: nothing since it began). */
    private static String saidOver;
    /** The heart with wings over that one (client/WingedHearts): the last moment of it this client saw since it began (ms; -1: none). */
    private static long winged;
    /** Its pictures to be taken: their name (null: none), and how many have been. */
    private static String wingedShots;
    private static int wingedShot;
    /** ...how long after the heart comes each of them is taken (ms); the most pixels of its own red any of them had, out of the HUD. */
    private static final int[] WINGED_AT = {150, 330, 700, 1120, 1500};
    private static int wingedReds;
    /** What each took, one use after another: "even final_strike 1000", as they were asked for; whether it brought its target down. */
    private record Use(float took, boolean died) {
    }

    private static final java.util.Map<String, List<Use>> USES = new java.util.TreeMap<>();

    /** What those took on average (0: none of them), and how many of them brought their target down. */
    private static double mean(String which) {
        return USES.getOrDefault(which, List.of()).stream().mapToDouble(Use::took).average().orElse(0);
    }

    private static boolean all(String which, boolean down) {
        List<Use> uses = USES.getOrDefault(which, List.of());
        // (Chance: a fifth either way each blow. One of three may go the other way.)
        return !uses.isEmpty() && uses.stream().filter(use -> use.died == down).count() >= Math.ceil(uses.size() * 0.6);
    }

    private static void listen() {
        if (listening) {
            return;
        }
        listening = true;
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, LivingHealEvent.class, event -> {
            if (fdCounting && !fdHealing && event.getEntity().getId() == fdTarget && !event.getEntity().level().isClientSide && !event.isCanceled()) {
                healed += Math.min(event.getAmount(), event.getEntity().getMaxHealth() - event.getEntity().getHealth());
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) -> {
            if (fdCounting && event.getEntity().getId() == fdTarget && !event.getEntity().level().isClientSide) {
                least = Math.min(least, event.getEntity().getHealth());
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> {
            net.minecraft.network.chat.Component line = com.omori.omorimod.client.OverheadLines.lineForTests(fdTarget);
            if (line != null) {
                saidOver = line.getString();
            }
            long since = com.omori.omorimod.client.WingedHearts.sinceForTests(fdTarget);
            winged = Math.max(winged, since);
            if (wingedShots != null && wingedShot < WINGED_AT.length && since >= WINGED_AT[wingedShot]) {
                screenshot("omoritest_ultis_guard_" + wingedShots + "_" + ++wingedShot + ".png");
                wingedReds = Math.max(wingedReds, WingedHeartTests.reds(Minecraft.getInstance(), 0.17, 0.08, 1, 0.86));
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) -> {
            if (fdCounting && event.getEntity().getId() == fdTarget && !event.getEntity().level().isClientSide) {
                died = true;
            }
        });
    }

    /** As this client sees it: the test player before its own (further along the track: z), or null. */
    private static Player ahead(Minecraft mc) {
        return mc.level.players().stream().filter(player -> player != mc.player && player.isAlive() && player.getZ() > mc.player.getZ() + 0.5)
                .min(java.util.Comparator.comparingDouble(player -> player.distanceToSqr(mc.player))).orElse(null);
    }

    /** A use of one begins: OMORI feels that, with all its ENERGY, a new player in netherite with that much health that far before it. */
    private static void begin(Minecraft mc, String what, String emotion, double far, int hp) {
        begin(mc, what, emotion, far, hp, 5);
    }

    /** ...that one fed so well ({@code fed}: its saturation, 5 as it is put there; golden carrots, 20): the more, the more it heals meanwhile. */
    private static void begin(Minecraft mc, String what, String emotion, double far, int hp, float fed) {
        begin(mc, what, emotion, far, hp, fed, other -> {
        });
    }

    /** ...and {@code ready} done to that one last. */
    private static void begin(Minecraft mc, String what, String emotion, double far, int hp, float fed, Consumer<TestPlayer> ready) {
        commands(1, "emotion @s " + emotion, "testplayer remove", ARENA, "effect clear @s", "followup energy 10", "kill @e[type=omori:juice_drop]",
                "kill @e[type=item,distance=..200]");
        serverCheck(4, "(a player in netherite, " + hp + " of health)", player -> {
            TestPlayer other = TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1000.5 + far), 180, hp, true);
            if (other == null) {
                return false;
            }
            fdTarget = other.getId();
            other.getFoodData().setSaturation(fed);
            return true;
        });
        step(6, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            alongside = null;
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            saidOver = null;
            winged = -1;
            wingedShot = 0;
            wingedReds = 0;
        });
        serverCheck(3, "(" + what + ", " + emotion.toUpperCase(Locale.ROOT) + ": ready)", player -> {
            FD_HITS.clear();
            healed = 0;
            least = hp;
            died = false;
            fdHealing = hp > 20;
            player.setHealth(player.getMaxHealth());
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).refilled(), false);
            began = player.server.getTickCount();
            if (!(FollowUpDamageTests.fdWhom(player) instanceof TestPlayer other) || other.getArmorValue() != 20 || other.getHealth() != hp) {
                return false;
            }
            ready.accept(other);
            fdCounting = true;
            return EmotionUtil.get(player).id().equals(emotion) && OmoriBattle.energy(player) == 10;
        });
    }

    /** ...is over: all it took written. */
    private static void end(String tables, String what, String emotion, int hp, float wrath) {
        serverCheck(2, what + " (" + emotion.toUpperCase(Locale.ROOT) + ", " + hp + " of health): counted", player -> {
            fdCounting = false;
            List<FollowUpDamageTests.Hit> hits;
            synchronized (FD_HITS) {
                hits = new ArrayList<>(FD_HITS);
            }
            float said = 0, took = 0, first = 0;
            int missed = 0, critical = 0;
            StringBuilder each = new StringBuilder();
            for (FollowUpDamageTests.Hit hit : hits) {
                // (The knife hit that sets it off: apart.)
                if (hit.type.equals("player_attack")) {
                    first += hit.took;
                } else {
                    said += hit.said;
                    took += hit.took;
                    critical += hit.critical() ? 1 : 0;
                }
                missed += hit.missed ? 1 : 0;
                each.append(each.length() == 0 ? "" : "|").append(String.format(Locale.ROOT, "%s:%.3f:%.3f:%.3f", hit.type, hit.said, hit.ruled, hit.took));
            }
            OmoriStats stats = OmoriStats.current(player);
            LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] ULTI;%s;%s;%s;%s;%s;%d;%.1f;%.4f;%.1f;%d;%.3f;%.3f;%.3f;%d;%d;%s;%.2f;%.2f;%d;%s", tables, KnifeRules.kind(player).id(), what, emotion,
                    EmotionUtil.get(player).id(), hp, wrath, player.getAttributeValue(Attributes.ATTACK_DAMAGE), stats.luck(), hits.size(), first, said, took, missed, critical,
                    died ? "dead" : "alive", least, healed, player.server.getTickCount() - began, each));
            USES.computeIfAbsent(tables + " " + what + (wrath > 0 ? "_x" + (int) wrath : "") + " " + hp, which -> new ArrayList<>()).add(new Use(took, died));
            return !hits.isEmpty();
        });
    }

    /** Its knife hit, again and again until it has landed, until what it sets off has begun. */
    private static void strike(String what, java.util.function.Predicate<ServerPlayer> begun) {
        FollowUpDamageTests.fdStrike(what, begun);
    }

    private static void finalStrike(Minecraft mc, String tables, int hp, boolean timed) {
        int[] count = {0};
        String what = timed ? "final_strike" : "final_strike_mistimed";
        begin(mc, what, "neutral", 2.6, hp);
        serverCheck(2, "(FINAL STRIKE ready)", player -> FollowUps.armForTests(player, FollowUp.FINAL_STRIKE));
        step(1, () -> {
            count[0] = 0;
            alongside = timed ? () -> FollowUpTests.strikeClicks("HHHHHHHHHHHHHH", count) : null;
        });
        strike("FINAL STRIKE", player -> FollowUps.armed(player) == null);
        serverUntil(220, "(its fourteen cuts, or its target down)", player -> {
            int[] fell = FollowUps.lastStrikeForTests(player);
            return died || fell != null && java.util.Arrays.stream(fell).allMatch(cut -> cut != 0);
        });
        step(5, () -> alongside = null);
        end(tables, what, "neutral", hp, 0);
        step(30, () -> {
        });
    }

    private static void frenzy(Minecraft mc, String tables, String emotion, int hp, float fed) {
        int[] count = {0};
        String what = fed > 5 ? "frenzy_fed" : "frenzy";
        begin(mc, what, emotion, 22, hp, fed);
        serverCheck(2, "(FRENZY begun)", player -> HappyFollowUps.beginForTests(player, FollowUp.FRENZY));
        until(100, "(its run; clicked for as its knife reaches whom it runs at)", () -> {
            Player there = ahead(mc);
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
        serverUntil(20, "(its knife hit lands: it drives it on)", player -> HappyFollowUps.phaseForTests(player) == 13);
        step(1, () -> {
            count[0] = 0;
            alongside = () -> {
                HappyTests.happyPlay(count, index -> false, 4);
                if (com.omori.omorimod.client.FrenzyBar.timeForTests() >= 8
                        && com.omori.omorimod.client.HappyClient.actForTests(mc.player) == com.omori.omorimod.network.HappyActPayload.PUSH) {
                    mc.player.setYRot(mc.player.getYRot() - 3);
                }
            };
        });
        serverUntil(520, "(its fifteen seconds of cuts, every mark hit, and its last cut; or its target down)", player -> died || HappyFollowUps.goingForTests(player) == null);
        step(10, () -> alongside = null);
        end(tables, what, emotion, hp, 0);
        step(30, () -> {
        });
    }

    private static void terminate(Minecraft mc, String tables, String emotion, int hp, float wrath) {
        terminate(mc, tables, emotion, hp, wrath, other -> {
        });
        step(45, () -> {
        });
    }

    private static void terminate(Minecraft mc, String tables, String emotion, int hp, float wrath, Consumer<TestPlayer> ready) {
        serverUntil(120, "(the one before over)", player -> AngryFollowUps.goingForTests(player) == null);
        begin(mc, "terminate", emotion, 2.6, hp, 5, ready);
        serverCheck(2, "(TERMINATE begun: its wrath " + wrath + "; its charge over)", player -> {
            boolean begun = FollowUps.armForTests(player, FollowUp.TERMINATE) && AngryFollowUps.wrathForTests(player, wrath);
            AngryFollowUps.releaseForTests(player);
            return begun;
        });
        serverUntil(40, "(its wrath kept)", player -> AngryFollowUps.phaseForTests(player) == 3);
        strike("TERMINATE", player -> AngryFollowUps.phaseForTests(player) == 4);
        serverUntil(140, "(its stab, its knife turned, its last cut)", player -> died || AngryFollowUps.goingForTests(player) == null);
        step(3, () -> {
        });
        end(tables, "terminate", emotion, hp, wrath);
    }

    private static void memento(Minecraft mc, String tables, String emotion, int hp) {
        begin(mc, "memento_mori", emotion, 2.6, hp);
        serverCheck(2, "(MEMENTO MORI begun: sat down)", MementoMori::beginForTests);
        for (int word = 0; word < MementoMori.PHRASES_EACH; word++) {
            serverCheck(4, "(a word typed)", MementoMori::typeForTests);
        }
        serverUntil(80, "(up, its hit ahead of it)", player -> MementoMori.phaseForTests(player) == 1);
        step(30, () -> {
        });
        strike("MEMENTO MORI", player -> MementoMori.phaseForTests(player) == 2);
        serverUntil(160, "(its cut, its five quick stabs, its last)", player -> died || MementoMori.phaseForTests(player) == -1);
        step(3, () -> {
        });
        end(tables, "memento_mori", emotion, hp, 0);
        step(45, () -> {
        });
    }

    /** The pictures of the heart over the one it is done to, as it is done: five of them, of that name. */
    private static void shoot(String what) {
        step(1, () -> wingedShots = what.toLowerCase(Locale.ROOT).replace(' ', '_'));
    }

    /**
     * Done to one it was not to kill at once (followup/OneShotGuard): left with a tenth of their 20, no less at any moment; its ten
     * minutes begun; a heart with wings seen to break over them (client/WingedHearts), nothing said.
     */
    private static void spared(Minecraft mc, String what) {
        serverCheck(30, what + ": not killed by it, nor by the fall it ends in: left with a tenth, no less at any moment; its ten minutes begun", player -> {
            TestPlayer other = FollowUpDamageTests.fdWhom(player) instanceof TestPlayer test ? test : null;
            LOGGER.info("[OMORITEST] GUARD;{};{};least {};now {};used {} ticks ago", what, died ? "dead" : "alive", least, other == null ? null : other.getHealth(),
                    other == null ? null : OneShotGuard.usedForTests(other));
            return !died && Math.abs(least - 2) < 0.01 && other != null && other.getHealth() > 1.99F && OneShotGuard.usedForTests(other) >= 0 && !OneShotGuard.ready(other);
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] GUARD;{};the heart over them, seen up to {} ms of it;said: {}", what, winged, saidOver);
            check(what + ": a heart with wings seen to break over whom it spared; no line over them", winged >= com.omori.omorimod.client.WingedHeart.BREAKS && saidOver == null);
            if (wingedShots != null) {
                LOGGER.info("[OMORITEST] GUARD;{};{} pixels of its red at the most", what, wingedReds);
                check("...in view of the OMORI who did it, wherever it has thrown them", wingedReds > 100);
            }
            wingedShots = null;
        });
    }

    private static TestPlayer fresh(ServerPlayer player, double x) {
        TestPlayer other = TestPlayers.put(player.serverLevel(), new Vec3(x, -60, 1006.5), 180);
        other.invulnerableTime = 0;
        return other;
    }

    /** Nobody with most of their health brought down at once by one of them (the user's: followup/OneShotGuard). */
    private static void guard(Minecraft mc) {
        section("ultis.guard");
        serverCheck(1, "(an OMORI even with a player in netherite; the one-shot guard on, as it comes)", player -> {
            boolean comes = UltisConfig.SPEC.isLoaded();
            BalanceRules.apply(BalanceConfig.Use.LOADOUT, BalanceTests.NETHERITE, BalanceTests.EVEN);
            UltisConfig.setForTests(true, true);
            return comes;
        });
        serverUntil(40, "(written)", player -> com.omori.omorimod.stats.OmoriStatsConfig.changed());
        // Each of the four, played well, on one in netherite with all their health, whom it would bring down ("ultis.even").
        shoot("FINAL STRIKE");
        finalStrike(mc, "guard", 20, true);
        spared(mc, "FINAL STRIKE");
        shoot("FRENZY");
        frenzy(mc, "guard", "manic", 20, 5);
        spared(mc, "FRENZY");
        shoot("TERMINATE");
        terminate(mc, "guard", "furious", 20, 5, other -> {
        });
        spared(mc, "TERMINATE");
        shoot("MEMENTO MORI");
        memento(mc, "guard", "sad", 20);
        spared(mc, "MEMENTO MORI");
        // Its ten minutes: not again within them; again after.
        terminate(mc, "guard", "furious", 20, 5, other -> OneShotGuard.usedForTests(other, 1200));
        serverCheck(1, "spared a minute ago: the next one kills", player -> died);
        step(1, () -> check("...and no heart with wings", winged < 0));
        terminate(mc, "guard", "furious", 20, 5, other -> OneShotGuard.usedForTests(other, 12000));
        spared(mc, "ten minutes after");
        // More than seven tenths of their health: as it was before the knife hit that set it off.
        terminate(mc, "guard", "furious", 20, 5, other -> other.setHealth(14));
        serverCheck(1, "with seven tenths of their health and no more: it kills; its time not begun", player -> died);
        terminate(mc, "guard", "furious", 20, 5, other -> other.setHealth(14.5F));
        serverCheck(1, "(the knife hit that sets it off took them under seven tenths)", player -> {
            FollowUpDamageTests.Hit first;
            synchronized (FD_HITS) {
                first = FD_HITS.stream().filter(hit -> hit.type.equals("player_attack")).findFirst().orElse(null);
            }
            return first != null && 14.5F - first.took < 14;
        });
        spared(mc, "with more than that before its knife hit");
        // No armor on: what it throws them up for would hurt them as they come down.
        terminate(mc, "guard", "furious", 20, 5, other -> {
            for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                if (slot.isArmor()) {
                    other.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            // (Its knife hit alone takes them half of their 20: no more of it than the wrath needs.)
            other.setHealth(20);
        });
        spared(mc, "no armor");
        // A totem in their hand: not used up by what they are spared; used (it saves them), ten minutes of no guard.
        ItemStack totem = new ItemStack(Items.TOTEM_OF_UNDYING);
        terminate(mc, "guard", "furious", 20, 5, other -> other.setItemInHand(InteractionHand.OFF_HAND, totem.copy()));
        spared(mc, "a totem in their hand");
        serverCheck(1, "...the totem still theirs", player -> FollowUpDamageTests.fdWhom(player) instanceof TestPlayer other && other.getOffhandItem().is(Items.TOTEM_OF_UNDYING));
        terminate(mc, "guard", "furious", 20, 5, other -> {
            other.setItemInHand(InteractionHand.OFF_HAND, totem.copy());
            OneShotGuard.usedForTests(other, 11000);
        });
        serverCheck(1, "spared nine minutes ago: the totem saves them, and the ten minutes begin again", player -> {
            TestPlayer other = FollowUpDamageTests.fdWhom(player) instanceof TestPlayer test ? test : null;
            return !died && other != null && other.getOffhandItem().isEmpty() && OneShotGuard.usedForTests(other) < 100 && !OneShotGuard.ready(other);
        });

        // Blow by blow, each taking exactly so much (nobody's armor nor chance in it): what it would have come to.
        commands(1, "testplayer remove", ARENA);
        serverCheck(8, "blows that come to 19 of their 20: 1 left, under the tenth; nothing used up", player -> {
            TestPlayer other = fresh(player, 996.5);
            OneShotGuard.ultiForTests(player, other, false, 3.8F, 3.8F, 3.8F, 3.8F, 3.8F);
            LOGGER.info("[OMORITEST] GUARD;19 of 20;{} left", other.getHealth());
            return Math.abs(other.getHealth() - 1) < 1e-3 && OneShotGuard.ready(other);
        });
        serverCheck(1, "...to 19 with its last, which throws them: the fall of that takes nothing (4 blocks: 1 of their last 1); one from higher does", player -> {
            TestPlayer one = fresh(player, 1010.5), two = fresh(player, 1012.5);
            OneShotGuard.ultiForTests(player, one, true, 4, 15);
            OneShotGuard.ultiForTests(player, two, true, 4, 15);
            float left = one.getHealth();
            // (Past the moment in which a blow keeps the next one from hurting.)
            one.invulnerableTime = two.invulnerableTime = 0;
            one.causeFallDamage(4, 1, one.damageSources().fall());
            two.causeFallDamage(6, 1, two.damageSources().fall());
            LOGGER.info("[OMORITEST] GUARD;19 of 20, thrown;{} left;{} once down;{} from higher", left, one.getHealth(), two.getHealth());
            return Math.abs(left - 1) < 1e-3 && one.isAlive() && one.getHealth() == left && !two.isAlive();
        });
        serverCheck(1, "...to 21: 2 left, and used up; the same again at once (on 20): dead", player -> {
            TestPlayer other = fresh(player, 998.5);
            OneShotGuard.ultiForTests(player, other, false, 4.2F, 4.2F, 4.2F, 4.2F, 4.2F);
            float left = other.getHealth();
            boolean used = !OneShotGuard.ready(other);
            other.setHealth(20);
            OneShotGuard.ultiForTests(player, other, false, 4.2F, 4.2F, 4.2F, 4.2F, 4.2F);
            LOGGER.info("[OMORITEST] GUARD;21 of 20;{} left;again {}", left, other.getHealth());
            return Math.abs(left - 2) < 1e-3 && used && !other.isAlive();
        });
        serverCheck(1, "...to far more, blow after blow after it would have killed: 2 left all the same; one that kills with its last blow only, the same", player -> {
            TestPlayer one = fresh(player, 1002.5), two = fresh(player, 1004.5);
            OneShotGuard.ultiForTests(player, one, false, 15, 15, 15, 15, 15);
            OneShotGuard.ultiForTests(player, two, true, 15, 15, 15, 15, 15);
            return Math.abs(one.getHealth() - 2) < 1e-3 && Math.abs(two.getHealth() - 2) < 1e-3 && !OneShotGuard.ready(one) && !OneShotGuard.ready(two);
        });
        serverCheck(1, "golden hearts go first and count: 8 of them and 20, blows that come to 27.5: 0.5 left; to 28.5: 2 left", player -> {
            TestPlayer one = fresh(player, 1006.5), two = fresh(player, 1008.5);
            for (TestPlayer other : List.of(one, two)) {
                other.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.ABSORPTION, 1200, 1));
            }
            float gold = one.getAbsorptionAmount();
            OneShotGuard.ultiForTests(player, one, false, 5.5F, 5.5F, 5.5F, 5.5F, 5.5F);
            OneShotGuard.ultiForTests(player, two, false, 5.7F, 5.7F, 5.7F, 5.7F, 5.7F);
            LOGGER.info("[OMORITEST] GUARD;{} golden;{} left;{} left", gold, one.getHealth(), two.getHealth());
            return gold == 8 && Math.abs(one.getHealth() - 0.5F) < 1e-3 && OneShotGuard.ready(one) && Math.abs(two.getHealth() - 2) < 1e-3 && !OneShotGuard.ready(two)
                    && two.getAbsorptionAmount() == 0;
        });
        commands(1, "testplayer remove");
        serverCheck(4, "a totem used on anything else: no guard for ten minutes; kept with them when they are saved", player -> {
            TestPlayer other = fresh(player, 996.5);
            other.setItemInHand(InteractionHand.OFF_HAND, totem.copy());
            boolean before = OneShotGuard.ready(other);
            other.hurt(OmoriDamageTypes.glitch(other.level()), 100);
            boolean saved = other.isAlive() && other.getOffhandItem().isEmpty(), after = OneShotGuard.ready(other);
            String data = other.saveWithoutId(new net.minecraft.nbt.CompoundTag()).toString();
            other.setHealth(20);
            other.setAbsorptionAmount(0);
            OneShotGuard.ultiForTests(player, other, false, 30);
            return before && saved && !after && data.contains("omori:one_shot_guard") && !other.isAlive();
        });
        serverCheck(1, "its time as the world's: 9 minutes and 59 seconds on, not yet; 10 minutes on, again", player -> {
            TestPlayer other = fresh(player, 998.5);
            OneShotGuard.usedForTests(other, 11980);
            boolean early = OneShotGuard.ready(other);
            OneShotGuard.usedForTests(other, 12000);
            return !early && OneShotGuard.ready(other);
        });
        TestPlayer[] omori = {null};
        serverCheck(1, "(a test player made an OMORI)", player -> {
            omori[0] = fresh(player, 1002.5);
            ClassUtil.setIdentifierAndSync(omori[0], OmoriClassRules.OMORI);
            com.omori.omorimod.exp.OmoriExp.setTotalAndSync(omori[0], com.omori.omorimod.exp.OmoriLevels.totalFor(50));
            return true;
        });
        // (The user's: "el plot armor no debe proteger a otros omori".)
        int[] id = {0};
        serverCheck(10, "another OMORI: not kept from it; its own PLOT ARMOR is what it has against it, and used up", player -> {
            TestPlayer other = omori[0];
            id[0] = other.getId();
            float most = other.getMaxHealth();
            other.setHealth(most);
            boolean armor = PlotArmor.ready(other);
            OneShotGuard.ultiForTests(player, other, false, most, most);
            LOGGER.info("[OMORITEST] GUARD;an OMORI of {};{} left, PLOT ARMOR {} -> {};its guard used {}", most, other.getHealth(), armor, PlotArmor.ready(other), OneShotGuard.usedForTests(other));
            return most > 50 && armor && !PlotArmor.ready(other) && Math.abs(other.getHealth() - com.omori.omorimod.stats.AsItComes.last(other)) < 1e-3
                    && OneShotGuard.usedForTests(other) < 0 && OneShotGuard.ready(other);
        });
        step(6, () -> check("...no heart with wings over it", com.omori.omorimod.client.WingedHearts.sinceForTests(id[0]) < 0));
        serverCheck(1, "...with no PLOT ARMOR left it is beaten by it", player -> {
            TestPlayer other = omori[0];
            float most = other.getMaxHealth();
            other.setHealth(most);
            OneShotGuard.ultiForTests(player, other, false, most, most);
            return OneShotGuard.usedForTests(other) < 0 && (other.getHealth() <= com.omori.omorimod.stats.AsItComes.last(other) + 1e-3 || com.omori.omorimod.battle.OmoriDefeat.active(other));
        });
        commands(1, "testplayer remove");

        // The two settings: as they come, on; the first one off: what they are worth by their own rules (on a husk, always).
        serverCheck(4, "switched off: no guard; on a player, each of the four worth what it is by its own rules", player -> {
            TestPlayer other = fresh(player, 996.5);
            float[] on = {Ultis.finalStrikeTimes(player, other), Ultis.terminateHard(player, other), Ultis.frenzy(player, other, false) + Ultis.frenzy(player, other, true)};
            UltisConfig.setForTests(false, false);
            float[] off = {Ultis.finalStrikeTimes(player, other), Ultis.terminateHard(player, other), Ultis.frenzy(player, other, false) + Ultis.frenzy(player, other, true)};
            OneShotGuard.ultiForTests(player, other, false, 30);
            boolean dead = !other.isAlive();
            UltisConfig.setForTests(true, true);
            LOGGER.info("[OMORITEST] GUARD;on {};off {}", java.util.Arrays.toString(on), java.util.Arrays.toString(off));
            return dead && on[0] == Ultis.FINAL_STRIKE_TIMES && on[1] == Ultis.TERMINATE_HARD && off[0] == FollowUps.FINAL_STRIKE_TIMES && off[1] == AngryFollowUps.TERMINATE_HARD
                    && Math.abs(on[2] / off[2] - Ultis.FRENZY_WORTH / (HappyFollowUps.CUTS_WORTH + HappyFollowUps.FINISH_WORTH)) < 1e-3;
        });
        commands(1, "testplayer remove");

        // As whom it spares sees it: a player of no class (its pictures, moment by moment: WingedHeartTests).
        commands(1, "class @s none", "gamemode survival", "effect clear @s", ARENA);
        step(10, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        serverCheck(5, "(this client's own player, no OMORI, all their health: an ulti that would kill them)", player -> {
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(10);
            OneShotGuard.usedForTests(player, -1);
            TestPlayer by = fresh(player, 1000.5);
            OneShotGuard.ultiForTests(by, player, false, 9, 9, 9);
            LOGGER.info("[OMORITEST] GUARD;this client's own;{} of {} left", player.getHealth(), player.getMaxHealth());
            return player.getMaxHealth() == 20 && Math.abs(player.getHealth() - 2) < 1e-3;
        });
        int[] drawn = {0};
        step(1, () -> drawn[0] = com.omori.omorimod.client.WingedHearts.drawnForTests()[1]);
        until(60, "...a heart with wings breaks in the middle of their own screen", () -> com.omori.omorimod.client.WingedHearts.sinceForTests(mc.player.getId()) >= com.omori.omorimod.client.WingedHeart.BREAKS
                && com.omori.omorimod.client.WingedHearts.drawnForTests()[1] > drawn[0]);
        step(1, () -> check("...nothing said in the box of messages", com.omori.omorimod.client.OmoriMessageBox.currentText() == null));
        serverCheck(1, "(as it was)", player -> {
            OneShotGuard.usedForTests(player, -1);
            player.getFoodData().setFoodLevel(20);
            return true;
        });
        commands(1, "testplayer remove", "class @s omori", "omoriexp @s level 50", "followup stage unlocked");
    }

    static void sectionsUltis(Minecraft mc) {
        int runs = DpsTests.setting("omoritest.ultis.runs", 1);
        String knife = DpsTests.setting("omoritest.ultis.knife", "rusty_knife");
        // (FRENZY alone, by an OMORI even with a player in netherite: omoritest.ultis.frenzy=1.)
        boolean all = DpsTests.setting("omoritest.ultis.frenzy", 0) == 0;
        section("ultis.setup");
        step(1, () -> {
            FollowUpDamageTests.fdListen();
            listen();
            USES.clear();
        });
        // (What each of them takes, and whether it kills: nobody kept from dying of it. "ultis.guard" is that one's.)
        serverCheck(1, "(as they come: the four worth as much as each other on a player, and the one-shot guard on; that one off for what follows)", player -> {
            boolean on = UltisConfig.even() && UltisConfig.guard();
            UltisConfig.setForTests(true, false);
            return on;
        });
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "effect clear @s", "emotion @s neutral", "charm @s equip none", "mari reset", "omoriexp @s level 50", "omoriknife set " + knife,
                "followup stage unlocked", "testplayer remove", ARENA, "kill @e[type=husk,distance=..200]", "kill @e[type=omori:juice_drop]", "gamerule naturalRegeneration true",
                "execute in minecraft:overworld run fill 975 -61 990 1035 -61 1075 grass_block",
                "execute in minecraft:overworld run fill 975 -60 990 1035 -57 1030 air", "execute in minecraft:overworld run fill 975 -60 1031 1035 -57 1075 air");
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
            for (int i = 0; i < 9; i++) {
                if (KnifeRules.isKnife(mc.player.getInventory().getItem(i))) {
                    mc.player.getInventory().selected = i;
                }
            }
        });
        serverCheck(3, "(an OMORI of level 50 with its " + knife + " in its hand, no CHARM and its follow-ups)", player -> {
            FollowUpDamageTests.fdStrays(player).forEach(net.minecraft.world.entity.Entity::discard);
            return OmoriExp.getLevel(player) == 50 && KnifeRules.kind(player).id().equals(knife) && KnifeRules.isKnife(player.getMainHandItem())
                    && com.omori.omorimod.charm.CharmUtil.worn(player) == null && FollowUps.unlocked(player);
        });
        for (boolean even : all ? new boolean[]{true, false} : new boolean[]{true}) {
            String tables = even ? "even" : "comes";
            section("ultis." + tables);
            serverCheck(1, "(OMORI's tables: " + (even ? "even with a player in netherite, Sharpness 5, Protection 4" : "as they come") + ")", player -> {
                BalanceRules.apply(even ? BalanceConfig.Use.LOADOUT : BalanceConfig.Use.OMORI, BalanceTests.NETHERITE, BalanceTests.EVEN);
                return true;
            });
            serverUntil(40, "(written)", player -> com.omori.omorimod.stats.OmoriStatsConfig.changed() == even);
            for (int run = 0; run < runs; run++) {
                // All they take, on one with health enough for it.
                if (!all) {
                    if (run == 0) {
                        frenzy(mc, tables, "manic", 1000, 5);
                    }
                    frenzy(mc, tables, "manic", 20, 5);
                    frenzy(mc, tables, "manic", 20, 20);
                    continue;
                }
                if (run == 0) {
                    finalStrike(mc, tables, 1000, true);
                    frenzy(mc, tables, "manic", 1000, 5);
                    for (float wrath : even ? new float[]{1, 2, 5} : new float[]{1, 5}) {
                        terminate(mc, tables, "furious", 1000, wrath);
                    }
                    memento(mc, tables, "sad", 1000);
                }
                // And on a player's 20 (as they come: all four kill it, by far).
                if (even) {
                    finalStrike(mc, tables, 20, true);
                    finalStrike(mc, tables, 20, false);
                    frenzy(mc, tables, "manic", 20, 5);
                    terminate(mc, tables, "furious", 20, 2);
                    terminate(mc, tables, "furious", 20, 5);
                    memento(mc, tables, "sad", 20);
                }
            }
            if (!all) {
                continue;
            }
            String[] well = {"final_strike", "frenzy", "terminate_x5", "memento_mori"};
            serverCheck(1, "(" + tables + ") on another player the four are worth as much as each other, each played well (TERMINATE with a wrath of x5)", player -> {
                double[] took = java.util.Arrays.stream(well).mapToDouble(what -> mean(tables + " " + what + " 1000")).toArray();
                LOGGER.info("[OMORITEST] ULTIS;" + tables + ";" + java.util.Arrays.toString(took));
                return java.util.Arrays.stream(took).min().orElse(0) > 0 && java.util.Arrays.stream(took).max().orElse(0) < 1.7 * java.util.Arrays.stream(took).min().orElse(0);
            });
            if (even) {
                serverCheck(1, "...and each brings down one in netherite with Protection IV and all their health; a TERMINATE of x2, or a FINAL STRIKE with no cut timed, does not", player ->
                        java.util.Arrays.stream(well).allMatch(what -> all(tables + " " + what + " 20", true)) && all(tables + " terminate_x2 20", false)
                                && all(tables + " final_strike_mistimed 20", false));
            }
        }
        if (all) {
            guard(mc);
        }
        section("ultis.end");
        serverCheck(1, "(both settings on again)", player -> {
            UltisConfig.setForTests(true, true);
            return true;
        });
        step(1, () -> {
            alongside = null;
            fdCounting = false;
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        serverCheck(1, "(OMORI's tables as they come)", player -> {
            BalanceRules.apply(BalanceConfig.Use.OMORI, BalanceTests.NETHERITE, BalanceTests.EVEN);
            return true;
        });
        commands(1, "testplayer remove", "kill @e[type=omori:juice_drop]", "effect clear @s", "emotion @s neutral", "gamemode creative", ARENA);
        step(5, () -> noChat = false);
    }
}
