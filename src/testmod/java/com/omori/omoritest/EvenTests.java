package com.omori.omoritest;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.balance.BalanceConfig;
import com.omori.omorimod.balance.BalanceRules;
import com.omori.omorimod.battle.PlotArmor;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.effect.Bleeding;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchMob;
import com.omori.omorimod.headspace.LooseStranger;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillData;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.stats.AsItComes;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.stats.OmoriStatsApplier;
import com.omori.omorimod.stats.OmoriStatsConfig;
import com.omori.omorimod.stranger.StrangerDuel;
import com.omori.omorimod.stranger.StrangerFight;
import com.omori.omorimod.testplayer.TestPlayers;
import com.omori.omorimod.toy.Toy;
import com.omori.omorimod.toy.ToyUtil;
import com.omori.omorimod.twoside.LooseMirrors;
import com.omori.omorimod.twoside.MirrorBrain;
import com.omori.omorimod.twoside.MirrorOmori;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's section "even" (OmoriTestMod): the mod's own fights are as hard as ever whatever OMORI's tables are made
 * (stats/AsItComes; the user's: "que los bosses enemigos y peleas del mod se mantengan a la misma dificultad sin importar
 * el como esten distribuidas las estadísticas de omori [...] si va a un mayor o menor nivel a un boss eso deberia afectarle
 * de la misma manera y en la misma medida").
 * <p>
 * Everything between an OMORI and each of the mod's own is measured with the tables OMORI comes with, and again with
 * four others (written for netherite; for stone and leather; all askew; much stronger), chance the same each time:
 * what each enemy's blow takes of the HEART and the JUICE of an OMORI of each level; what OMORI's knives, every skill and
 * the toys take of them; what skills cost, snacks and BLEEDING do; OMORI? both ways; STRANGER both ways.
 */
final class EvenTests {

    private static final BalanceConfig.Use OMORI = BalanceConfig.Use.OMORI, LOADOUT = BalanceConfig.Use.LOADOUT;

    /** OMORI's tables, some way they may be made. */
    private record Tables(String name, Runnable write) {
    }

    private static final List<Tables> ALL = List.of(
            new Tables("OMORI's tables as they come", () -> BalanceRules.apply(OMORI, BalanceTests.NETHERITE, BalanceTests.EVEN)),
            new Tables("its tables for netherite", () -> BalanceRules.apply(LOADOUT, BalanceTests.NETHERITE, BalanceTests.EVEN)),
            new Tables("its tables for stone and leather", () -> BalanceRules.apply(LOADOUT, BalanceTests.LEATHER, BalanceTests.EVEN)),
            new Tables("its tables all askew", () -> write(0.25, 0.5, 0.4, 3, 0, 50, 50, 0.5, 0)),
            new Tables("its tables much stronger", () -> write(2, 2, 3, 0.25, 250, 0, 100, 2, 9)));

    /** All of them askew but its SPEED (the follow-ups': FollowUpDamageTests' even_fdmg). */
    static void askew() {
        write(0.25, 0.5, 0.4, 3, -1, 50, 50, 0.5, 0);
    }

    /** HEART, JUICE, ATTACK, DEFENSE and the knives so many times what they come as; SPEED (-1: as it comes), LUCK, HIT and the least of a basic hit that. */
    private static void write(double heart, double juice, double attack, double defense, int speed, int luck, int hit, double knives, double least) {
        BalanceRules.apply(OMORI, BalanceTests.NETHERITE, BalanceTests.EVEN);
        // (By the world's own hand, as the game writes them: after that one.)
        net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer().execute(() -> {
            OmoriStatsConfig.JUICE.set(times(OmoriStats::juice, juice));
            if (speed >= 0) {
                OmoriStatsConfig.SPEED.set(Collections.nCopies(OmoriLevels.MAX_LEVEL, speed));
            }
            OmoriStatsConfig.LUCK.set(Collections.nCopies(OmoriLevels.MAX_LEVEL, luck));
            OmoriStatsConfig.HIT.set(Collections.nCopies(OmoriLevels.MAX_LEVEL, hit));
            List<Double> hits = new ArrayList<>();
            for (KnifeKind kind : KnifeKind.values()) {
                hits.add(kind.attack() * knives);
            }
            OmoriStatsConfig.write(times(OmoriStats::heart, heart), times(OmoriStats::attack, attack), times(OmoriStats::defense, defense), hits, least, "");
        });
    }

    /** That stat's table as it comes, so many times. */
    private static List<Integer> times(java.util.function.ToDoubleFunction<OmoriStats> stat, double times) {
        List<Integer> table = new ArrayList<>();
        for (int level = 1; level <= OmoriLevels.MAX_LEVEL; level++) {
            table.add(Math.max(1, (int) Math.round(stat.applyAsDouble(OmoriStats.defaultsForLevel(level)) * times)));
        }
        return table;
    }

    private EvenTests() {
    }

    // ---------------------------------------------------------------- what is measured

    /** Each thing measured with the tables as they come. */
    private static final Map<String, Double> COMES = new LinkedHashMap<>();
    /** Which tables are on now (0: as they come); of this part so far: how many were measured, how many are not as they were. */
    private static int now, measured, off;
    /** ...and how much of it was something (a blow that did take HEART): a part where nothing happens proves nothing. */
    private static int something;

    /** That thing is so much now: as with the tables as they come, but for {@code slack} (what whole points of JUICE can't say) and a hundredth part. */
    private static void measured(String what, double value, double slack) {
        if (now == 0) {
            if (COMES.put(what, value) != null) {
                LOGGER.info("[OMORITEST] measured twice: {}", what);
                off++;
            }
        }
        double comes = COMES.getOrDefault(what, Double.NaN);
        measured++;
        something += value != 0 ? 1 : 0;
        if (!(Math.abs(value - comes) <= slack + Math.abs(comes) * 0.01 + 1e-6)) {
            if (off++ < 30) {
                LOGGER.info(String.format(Locale.ROOT, "[OMORITEST] NOT EVEN;%s;%s;%.5f;%.5f", ALL.get(now).name, what, comes, value));
            }
        }
    }

    /** That part's over: all of it as it was. */
    private static boolean same(String part, int least) {
        LOGGER.info("[OMORITEST] {}, {}: {} measured ({} of them something), {} not as they were", ALL.get(now).name, part, measured, something, off);
        boolean same = off == 0 && measured >= least && something * 2 >= measured;
        measured = off = something = 0;
        return same;
    }

    // ---------------------------------------------------------------- blows

    /** Whom the blow being measured is for, and what of it got through its DEFENSE (before PLOT ARMOR: all of it). */
    private static LivingEntity hurt;
    private static double through;
    /** The same chance each time: who has it, from what number, and how many blows it has had. */
    private static final Map<LivingEntity, long[]> CHANCE = new HashMap<>();
    private static long tick;
    private static boolean listening;

    private static void listen() {
        if (listening) {
            return;
        }
        listening = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, LivingIncomingDamageEvent.class, event -> {
            // (As something is played between those two, nobody else's blows: what a GLITCH RIFT lets out.)
            Entity by = event.getSource().getEntity();
            for (Pair pair : PAIRS) {
                if (CHANCE.containsKey(pair.other) && (event.getEntity() == pair.one || event.getEntity() == pair.other) && by != null && by != pair.one && by != pair.other) {
                    LOGGER.info("[OMORITEST] (kept from {}: {})", pair.name, by);
                    event.setCanceled(true);
                    return;
                }
            }
            long[] chance = CHANCE.get(event.getEntity());
            if (chance != null) {
                event.getEntity().getRandom().setSeed(chance[0] * 1000 + chance[1]++);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, ServerTickEvent.Post.class, event -> {
            tick++;
            CHANCE.forEach((who, chance) -> who.getRandom().setSeed(chance[0] * 1000 + 500 + tick));
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, false, LivingDamageEvent.Pre.class, event -> {
            if (event.getEntity() == hurt) {
                through = event.getNewDamage();
            }
        });
    }

    /** That OMORI whole, as it comes to be hit (or to hit). */
    private static void whole(ServerPlayer omori) {
        omori.removeAllEffects();
        omori.clearFire();
        omori.invulnerableTime = 0;
        JuiceUtil.setAndSync(omori, JuiceUtil.get(omori).refilled(), false);
        PlotArmor.restore(omori);
        omori.setHealth(omori.getMaxHealth());
    }

    /** How much of its HEART a point of that OMORI's JUICE is worth at the most: what whole points of it can't say. */
    private static double point(ServerPlayer omori) {
        return 1.01 * AsItComes.heartPerJuice(omori) / omori.getMaxHealth();
    }

    /** What that blow takes of that OMORI: of its HEART through its DEFENSE, of the HEART and of the JUICE it is left without; whether it is down. */
    private static void takes(String what, ServerPlayer omori, long seed, Runnable blow) {
        whole(omori);
        hurt = omori;
        through = 0;
        omori.getRandom().setSeed(seed);
        float most = omori.getMaxHealth();
        int juice = JuiceUtil.get(omori).current();
        blow.run();
        hurt = null;
        measured(what + ", through its DEFENSE", through / most, 1e-4);
        boolean down = omori.getHealth() <= AsItComes.last(omori) * 1.001F || !PlotArmor.ready(omori);
        measured(what + ", its HEART", down ? 1 : (most - omori.getHealth()) / most, point(omori));
        int paid = juice - JuiceUtil.get(omori).current();
        if (paid > 0 || COMES.containsKey(what + ", its JUICE")) {
            measured(what + ", its JUICE", paid / (double) juice, 1.01 / juice);
        }
        whole(omori);
    }

    /** What a basic hit of that OMORI's takes of that one, for as often as it hits (of the HEART of an enemy; of an OMORI, the share of it). */
    private static void cuts(String what, ServerPlayer omori, LivingEntity target, long seed) {
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        target.removeAllEffects();
        KnifeTests.fullSwing(omori);
        double wear = KnifeRules.data(omori).dealt(), often = omori.getAttributeValue(Attributes.ATTACK_SPEED);
        target.getRandom().setSeed(seed);
        float had = target.getHealth();
        omori.attack(target);
        measured(what, (had - target.getHealth()) * worth(target) * often, 0.001);
        measured(what + ", its knife's wear", (KnifeRules.data(omori).dealt() - wear) * often, 0.01);
        target.setHealth(target.getMaxHealth());
    }

    /** What a point of that one's Minecraft health is: of an enemy's HEART, so much; of an OMORI's, the share of it. */
    private static double worth(LivingEntity target) {
        return target instanceof OmoriFoe foe ? foe.heartScale() : 100.0 / target.getMaxHealth();
    }

    // ---------------------------------------------------------------- the mod's enemies

    /** One of each of the mod's enemies there are, before that OMORI: {@code each} done to it at the least and at the most of its levels. */
    private static int eachFoe(Fighter omori, java.util.function.BiConsumer<String, OmoriFoe> each) {
        int kinds = 0;
        ServerLevel level = omori.serverLevel();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!EntityType.getKey(type).getNamespace().equals("omori")) {
                continue;
            }
            Entity made = type.create(level);
            if (!(made instanceof OmoriFoe)) {
                if (made != null) {
                    made.discard();
                }
                continue;
            }
            made.discard();
            kinds++;
            int fewest = ((OmoriFoe) made).foeKind().fewestLevel(), most = ((OmoriFoe) made).foeKind().mostLevel();
            for (int of : fewest == most ? new int[]{most} : new int[]{fewest, most}) {
                OmoriFoe foe = (OmoriFoe) type.create(level);
                foe.moveTo(omori.getX(), omori.getY(), omori.getZ() + 2, 180, 0);
                foe.setNoAi(true);
                foe.setPersistenceRequired();
                foe.setOmoriLevel(of);
                each.accept(EntityType.getKey(type).getPath() + " of level " + of, foe);
                foe.discard();
            }
        }
        return kinds;
    }

    /** What each enemy is: its HEART, and what its blows take of an OMORI of each level. */
    private static int foesOnOmori(Fighter omori) {
        int[] levels = {1, 10, 20, 30, 40, 45, 50};
        Emotion[] feels = {Emotion.NEUTRAL, Emotion.MISERABLE, Emotion.FURIOUS};
        return eachFoe(omori, (name, foe) -> {
            measured(name + ": its HEART", foe.getMaxHealth() * foe.heartScale(), 0.01);
            for (int level : levels) {
                for (Emotion emotion : feels) {
                    omori.is(level, KnifeKind.SHINY, emotion);
                    takes(name + " on an OMORI of level " + level + " " + emotion, omori, 9, () -> omori.hurt(foe.damageSources().mobAttack(foe), foe.damageTo(omori)));
                }
                // (Its skills': another share, and through any DEFENSE.)
                omori.is(level, KnifeKind.SHINY, Emotion.NEUTRAL);
                takes(name + "'s skill on an OMORI of level " + level, omori, 11,
                        () -> omori.hurt(OmoriDamageTypes.source(foe, OmoriDamageTypes.SKILL), foe.damageTo(omori, 0.25F)));
                takes(name + "'s skill on an OMORI of level " + level + ", whatever its DEFENSE", omori, 12,
                        () -> omori.hurt(OmoriDamageTypes.source(foe, OmoriDamageTypes.SKILL), foe.damageTo(omori, 0.25F, true)));
            }
            // (With a CHARM on: what its points do goes with its stats.)
            for (String charm : new String[]{"flower_crown", "breadphones", "contract"}) {
                Charm worn = Charms.get(charm);
                if (worn == null) {
                    continue;
                }
                omori.setData(ModAttachments.CHARMS, new CharmData(List.of(charm), charm));
                omori.is(25, KnifeKind.DULL, Emotion.NEUTRAL);
                takes(name + " on an OMORI of level 25 with " + worn.name(), omori, 9, () -> omori.hurt(foe.damageSources().mobAttack(foe), foe.damageTo(omori)));
                omori.setData(ModAttachments.CHARMS, CharmData.EMPTY);
            }
        });
    }

    /** What OMORI's basic hits take of each enemy. */
    private static int omoriOnFoes(Fighter omori) {
        int[] levels = {1, 15, 30, 40, 50};
        KnifeKind[] knives = {KnifeKind.SHINY, KnifeKind.KNIFE, KnifeKind.DULL, KnifeKind.RUSTY, KnifeKind.RED};
        Emotion[] feels = {Emotion.NEUTRAL, Emotion.MANIC, Emotion.MISERABLE, Emotion.FURIOUS};
        return eachFoe(omori, (name, foe) -> {
            // (So much HEART that none of them brings it down, nor to what it does hurt.)
            foe.setHeartTimes(60);
            for (int i = 0; i < levels.length; i++) {
                for (Emotion emotion : feels) {
                    omori.is(levels[i], knives[i], emotion);
                    for (int seed = 1; seed <= 3; seed++) {
                        cuts("OMORI of level " + levels[i] + " " + emotion + " on " + name + " (" + seed + ")", omori, foe, seed * 77L);
                    }
                }
            }
        });
    }

    /** Snacks, BLEEDING, what it can hold: at some levels. */
    private static void itsOwn(Fighter omori) {
        for (int level : new int[]{1, 12, 25, 50}) {
            omori.is(level, KnifeKind.SHINY, Emotion.NEUTRAL);
            int juice = JuiceUtil.get(omori).max();
            for (PocketItem item : PocketItem.values()) {
                if (item.category() == PocketItem.Category.SNACKS && (item.heart() > 0 || item.juice() > 0)) {
                    measured(item + " for an OMORI of level " + level + ": HEART", PocketUtil.heart(omori, item) / omori.getMaxHealth(), 1e-4);
                    measured(item + " for an OMORI of level " + level + ": JUICE", PocketUtil.juice(omori, item) / (double) juice, 0.51 / juice);
                }
            }
            measured("BLEEDING, an OMORI of level " + level, Bleeding.loses(omori, omori.getHealth()) / omori.getMaxHealth(), 1e-4);
            measured("BLEEDING, an OMORI of level " + level + ", half its HEART", Bleeding.loses(omori, omori.getHealth() / 2) / omori.getMaxHealth(), 1e-4);
        }
    }

    // ---------------------------------------------------------------- skills and toys, as they are played

    /** Who does it to whom, and what they felt. */
    private static final class Pair {
        final String name;
        final ServerPlayer one;
        final LivingEntity other;
        final Emotion feels, others;
        /** Where each stands: put back there for each of them (blows push OMORI?). */
        final Vec3 at, otherAt;
        float had;
        double spent;
        boolean done;

        Pair(String name, ServerPlayer one, LivingEntity other, Emotion feels, Emotion others) {
            this.name = name;
            this.one = one;
            this.other = other;
            this.feels = feels;
            this.others = others;
            at = one.position();
            otherAt = other.position();
        }

        void stand() {
            one.moveTo(at.x, at.y, at.z, 0, 0);
            one.setYHeadRot(0);
            one.setDeltaMovement(Vec3.ZERO);
            other.moveTo(otherAt.x, otherAt.y, otherAt.z, 180, 0);
            other.setYHeadRot(180);
            other.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static final List<Pair> PAIRS = new ArrayList<>();
    /** What is played one after another: a skill, or a toy. */
    private static final List<Object> ACTS = new ArrayList<>();

    static {
        Collections.addAll(ACTS, Skill.values());
        Collections.addAll(ACTS, Toy.JACKS, Toy.RUBBER_BAND, Toy.BIG_RUBBER_BAND, Toy.DYNAMITE);
    }

    private static int lasts(Object act) {
        return act instanceof Skill skill ? Math.max(skill.durationTicks(), skill.effectDelayTicks()) + 14 : 40;
    }

    /** What whom that is done to feels: what EXPLOIT, TRICK, SHUN and MOCK make the most of. */
    private static Emotion feels(Object act, Pair pair) {
        return pair.others != null ? pair.others : act == Skill.TRICK ? Emotion.HAPPY : act == Skill.SHUN ? Emotion.SAD : act == Skill.MOCK ? Emotion.ANGRY : Emotion.NEUTRAL;
    }

    private static boolean begins(Object act, Pair pair, int n) {
        ServerPlayer one = pair.one;
        pair.stand();
        whole(one);
        one.setData(ModAttachments.EMOTION, pair.feels);
        OmoriStatsApplier.apply(one, true);
        whole(one);
        if (pair.other instanceof ServerPlayer omori) {
            whole(omori);
        }
        pair.other.removeAllEffects();
        pair.other.setHealth(pair.other.getMaxHealth());
        pair.other.invulnerableTime = 0;
        EmotionUtil.setAndSync(pair.other, feels(act, pair));
        pair.had = pair.other.getHealth();
        CHANCE.put(pair.other, new long[]{100L * n + PAIRS.indexOf(pair), 0});
        int juice = JuiceUtil.get(one).current();
        if (act instanceof Skill skill) {
            // (Whatever level it comes at, and in a slot, as any is used.)
            one.setData(ModAttachments.SKILLS, SkillData.EMPTY.grant(skill).with(0, skill.id()));
            pair.done = SkillUtil.cast(one, skill, List.of(pair.other));
        } else {
            Toy toy = (Toy) act;
            for (PocketItem item : PocketItem.values()) {
                one.getCooldowns().removeCooldown(item.item());
            }
            one.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(toy.pocketItem().item()));
            pair.done = ToyUtil.use(one, toy, false, List.of(pair.other));
        }
        pair.spent = (juice - JuiceUtil.get(one).current()) / (double) juice;
        return pair.done;
    }

    private static void ends(Object act, Pair pair) {
        String what = act + ", " + pair.name;
        measured(what + ": done", pair.done ? 1 : 0, 0);
        measured(what + ": what it costs", pair.spent, 1.01 / JuiceUtil.get(pair.one).max());
        measured(what + ": what it takes", (pair.had - pair.other.getHealth()) * worth(pair.other), pair.other instanceof ServerPlayer omori ? 100 * point(omori) : 0.001);
        CHANCE.remove(pair.other);
    }

    // ---------------------------------------------------------------- how hard each is, for whoever reads (docs/BALANCE.md)

    /** What each enemy is for OMORIs of some levels, as it comes: of docs/BALANCE.md's table. */
    private static void told(Fighter omori) {
        eachFoe(omori, (name, foe) -> {
            StringBuilder line = new StringBuilder(String.format(Locale.ROOT, "FOE;%s;%d;%.0f", EntityType.getKey(foe.getType()).getPath(), foe.omoriLevel(),
                    foe.getMaxHealth() * foe.heartScale()));
            for (int by : new int[]{-10, -5, 0, 5, 10}) {
                int level = Math.clamp(foe.omoriLevel() + by, 1, 50);
                omori.is(level, KnifeKind.SHINY, Emotion.NEUTRAL);
                line.append(String.format(Locale.ROOT, ";%d:%.1f/%.1f", level, foe.getMaxHealth() * foe.heartScale() / omori.getAttributeValue(Attributes.ATTACK_DAMAGE),
                        omori.getMaxHealth() / Math.max(0.01, foe.damageTo(omori))));
            }
            LOGGER.info("[OMORITEST] {}", line);
        });
    }

    // ---------------------------------------------------------------- the section

    static void sectionsEven(Minecraft mc) {
        section("even.setup");
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "weather clear", "gamerule doMobSpawning false", "gamerule sendCommandFeedback false",
                "effect clear @s", "charm @s equip none", "omoriexp @s level 50", "emotion @s neutral", "omoriknife set red_knife", "kill @e[type=!player,distance=..64]",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 -90 0");
        step(5, EvenTests::listen);
        Fighter[] one = new Fighter[1];
        MirrorOmori[] mirror = new MirrorOmori[1];
        serverCheck(1, "(an OMORI of the server's, far from here; four more before what they are to hit; OMORI?)", player -> {
            MirrorBrain.holdForTests = true;
            StrangerFight.stillForTests = true;
            StrangerDuel.chanceForTests = 0;
            ALL.get(0).write.run();
            ServerLevel level = player.server.overworld();
            one[0] = Fighter.omori(level, new Vec3(1400.5, -60, 1400.5), 0, 50, KnifeKind.RED);
            Emotion[] feels = {Emotion.NEUTRAL, Emotion.MANIC, Emotion.MISERABLE, Emotion.FURIOUS};
            Emotion[] others = {null, Emotion.HAPPY, Emotion.SAD, Emotion.ANGRY};
            for (int i = 0; i < 4; i++) {
                Fighter omori = Fighter.omori(level, new Vec3(1400.5 + 40 * i, -60, 1440.5), 0, 50, KnifeKind.RED);
                GlitchMob foe = spawnGlitch(level, GlitchKind.SHADY_MOLE, 3, omori.getX(), -60, omori.getZ() + 3, 180, false);
                foe.setOmoriLevel(50);
                foe.setHeartTimes(60);
                PAIRS.add(new Pair("OMORI " + feels[i] + " on a " + (others[i] == null ? "foe as it suits it" : others[i] + " foe"), omori, foe, feels[i], others[i]));
            }
            Fighter against = Fighter.omori(level, new Vec3(1400.5, -60, 1480.5), 0, 50, KnifeKind.RED);
            mirror[0] = LooseMirrors.put(player, new Vec3(1400.5, -60, 1483.5), 180, MirrorOmori.Version.PERFECT);
            PAIRS.add(new Pair("OMORI on OMORI?", against, mirror[0], Emotion.NEUTRAL, null));
            Fighter other = Fighter.omori(level, new Vec3(1400.5, -60, 1520.5), 0, 50, KnifeKind.RED);
            MirrorOmori another = LooseMirrors.put(player, new Vec3(1400.5, -60, 1523.5), 180, MirrorOmori.Version.PERFECT);
            PAIRS.add(new Pair("OMORI? on OMORI", another, other, Emotion.NEUTRAL, null));
            return LooseStranger.put(level, new Vec3(1003.5, -60, 1000.5), 90);
        });
        serverUntil(400, "(STRANGER and OMORI? up)", player -> LooseStranger.standing() != null && LooseStranger.standing().fights() && mirror[0].fights());
        step(1, () -> noChat = true);

        for (int t = 0; t < ALL.size(); t++) {
            Tables tables = ALL.get(t);
            int which = t;
            section("even." + List.of("comes", "netherite", "leather", "askew", "stronger").get(t));
            // (Each of the others is measured beside the first: with any of them, that one too.)
            serverCheck(1, "(" + tables.name + ")", player -> {
                now = which;
                measured = off = something = 0;
                if (which == 0) {
                    COMES.clear();
                }
                tables.write.run();
                return true;
            });
            serverUntil(40, "(written: every OMORI's)", player -> OmoriStatsConfig.changed() == which > 0
                    && player.getMaxHealth() == OmoriStats.forLevel(OmoriExp.getLevel(player)).heart());
            if (t == 0) {
                serverCheck(1, "(how hard each is)", player -> {
                    told(one[0]);
                    return true;
                });
            }
            serverCheck(1, tables.name + ": what each enemy's blows take of an OMORI of any level, as ever", player -> {
                int kinds = foesOnOmori(one[0]);
                LOGGER.info("[OMORITEST] {} kinds of enemies", kinds);
                return same("enemies on OMORI", 3000) && kinds >= 30;
            });
            serverCheck(1, tables.name + ": what its knives take of each, as ever", player -> {
                omoriOnFoes(one[0]);
                return same("OMORI on enemies", 3000);
            });
            serverCheck(1, tables.name + ": snacks and BLEEDING, as ever", player -> {
                itsOwn(one[0]);
                return same("its own", 100);
            });
            // OMORI?, its basic hits and an OMORI's.
            serverCheck(1, tables.name + ": OMORI? both ways, as ever", player -> {
                Fighter omori = one[0];
                MirrorOmori it = mirror[0];
                for (Emotion emotion : new Emotion[]{Emotion.NEUTRAL, Emotion.MANIC, Emotion.MISERABLE, Emotion.FURIOUS}) {
                    for (int level : new int[]{20, 35, 50}) {
                        omori.is(level, KnifeKind.RUSTY, emotion);
                        for (int seed = 1; seed <= 3; seed++) {
                            whole(it);
                            cuts("OMORI of level " + level + " " + emotion + " on OMORI? (" + seed + ")", omori, it, 31L * seed);
                            whole(it);
                            int by = seed;
                            double often = it.getAttributeValue(Attributes.ATTACK_SPEED);
                            whole(omori);
                            omori.getRandom().setSeed(37L * by);
                            KnifeTests.fullSwing(it);
                            it.attack(omori);
                            measured("OMORI? on an OMORI of level " + level + " " + emotion + " (" + seed + ")",
                                    100.0 * (omori.getMaxHealth() - omori.getHealth()) / omori.getMaxHealth() * often, 100 * point(omori) * often);
                        }
                    }
                }
                return same("OMORI?", 60);
            });
            // STRANGER, its shears and its plants, and OMORI's knife and a skill on it.
            serverCheck(1, tables.name + ": STRANGER both ways, as ever", player -> {
                StrangerPlayer stranger = LooseStranger.standing();
                for (int level : new int[]{30, 45, 50}) {
                    for (Emotion emotion : new Emotion[]{Emotion.NEUTRAL, Emotion.MISERABLE, Emotion.FURIOUS}) {
                        player.setData(ModAttachments.OMORI_EXP, OmoriLevels.totalFor(level));
                        player.setData(ModAttachments.EMOTION, emotion);
                        OmoriStatsApplier.apply(player, true);
                        String who = "an OMORI of level " + level + " " + emotion;
                        for (int seed = 1; seed <= 3; seed++) {
                            EmotionUtil.setAndSync(stranger, Emotion.STRESSED_OUT);
                            whole(player);
                            cuts(who + " on STRANGER (" + seed + ")", player, stranger, 41L * seed);
                            stranger.invulnerableTime = 0;
                            stranger.getRandom().setSeed(43L * seed);
                            float had = stranger.getHealth();
                            stranger.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL), AsItComes.hit(player, stranger) * 3);
                            measured(who + "'s skill on STRANGER (" + seed + ")", had - stranger.getHealth(), 0.001);
                            stranger.setHealth(stranger.getMaxHealth());
                            stranger.invulnerableTime = 0;
                        }
                        takes("STRANGER's shears on " + who, player, 47, () -> player.hurt(player.damageSources().playerAttack(stranger), 1));
                        takes("STRANGER's vine on " + who, player, 48, () -> player.hurt(OmoriDamageTypes.source(stranger, OmoriDamageTypes.WILTED_VINES),
                                StrangerFight.hitOn(player, StrangerFight.VINE)));
                        takes("STRANGER's gladiolus on " + who, player, 49, () -> player.hurt(OmoriDamageTypes.gladius(stranger),
                                StrangerFight.hitThrough(player, StrangerFight.GLADIUS)));
                    }
                }
                whole(player);
                return same("STRANGER", 80);
            });
            // Every skill and the toys that hurt, played.
            commands(1, "tick rate 300");
            for (int a = 0; a < ACTS.size(); a++) {
                Object act = ACTS.get(a);
                int n = a;
                serverCheck(1, "(" + act + ")", player -> {
                    PAIRS.forEach(pair -> begins(act, pair, n));
                    return true;
                });
                int[] from = new int[1];
                serverUntil(400, "(played)", player -> {
                    from[0] = from[0] == 0 ? player.server.getTickCount() : from[0];
                    if (player.server.getTickCount() - from[0] < lasts(act)) {
                        return false;
                    }
                    PAIRS.forEach(pair -> ends(act, pair));
                    return true;
                });
            }
            commands(1, "tick rate 20");
            serverCheck(1, tables.name + ": every skill and toy of an OMORI's, what they cost and take, as ever", player -> same("skills and toys", 250));
        }

        section("even.end");
        commands(1, "tick rate 20");
        serverCheck(1, "(all gone, OMORI's tables as they come)", player -> {
            PAIRS.forEach(pair -> {
                if (pair.one instanceof Fighter omori) {
                    TestPlayers.leave(omori);
                }
                if (pair.other instanceof Fighter omori) {
                    TestPlayers.leave(omori);
                } else if (pair.other instanceof GlitchMob) {
                    pair.other.discard();
                }
            });
            PAIRS.clear();
            CHANCE.clear();
            TestPlayers.leave(one[0]);
            LooseMirrors.all().forEach(MirrorOmori::shatters);
            LooseStranger.gone();
            MirrorBrain.holdForTests = false;
            StrangerFight.stillForTests = false;
            StrangerDuel.chanceForTests = -1;
            BalanceRules.apply(OMORI, BalanceTests.NETHERITE, BalanceTests.EVEN);
            return true;
        });
        commands(5, "gamerule doMobSpawning true", "gamerule sendCommandFeedback true", "omoriknife set shiny_knife", "omoriexp @s level 50", "emotion @s neutral", "gamemode creative");
        step(5, () -> noChat = false);
    }
}
