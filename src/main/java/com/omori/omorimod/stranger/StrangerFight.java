package com.omori.omorimod.stranger;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.effect.Bleeding;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.LooseStranger;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Others;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.StrangerDuelInputPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.stats.EmotionEffects;
import com.omori.omorimod.stats.OmoriArmor;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.stats.AsItComes;

import net.neoforged.neoforge.event.entity.living.LivingEvent;
import org.joml.Vector3f;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * STRANGER's fight on the RECITAL STAGE (the user, 2026-12-27): "que tenga armadura como la de omori, pensado para un
 * boss de nivel 45, tendra 999 de vida [...] ponle la skill de flower crown". STRANGER is the one standing there
 * (ChurchStranger's StrangerPlayer), or the one out of its spawn egg anywhere (LooseStranger; where it fights:
 * {@link StrangerArena}). It begins a moment after OMORI is there with it; with nobody there (dead, taken to
 * WHITE SPACE) it begins again from nothing; beaten, it is gone for whoever fought it (STRANGER_BEATEN, /vastforest
 * church reset; the egg's counts for nothing). Its parries, its JUICE running out and the clash of knife and shears:
 * {@link StrangerDuel}.
 * <p>
 * Its armor is OMORI's (its curve, OmoriArmor): the DEFENSE of an OMORI of level 45, as STRESSED OUT has it. Its hits
 * (the GARDEN SHEARS, each vine) take what {@link #hitOn} says, after the target's DEFENSE, as OMORI's foes' do. All of it
 * as it comes: what the settings of OMORI's enemies make of it, {@link #rules}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class StrangerFight {

    /** The level it is made for (the user's). */
    public static final int LEVEL = 45;
    /**
     * Of the HEART of an OMORI of that level, what one hit takes from it: a cut of the shears, a vine (each way it goes),
     * a cactus' prick, a gladiolus (nothing taken off it), its roses' thorns (each attack of one they wrap), a row of its
     * tulips coming up under one (each times STRESSED OUT's ATTACK: 12%, 7%, 6%, 18%, 5%, 8%); a petal of its sunflowers
     * (5%); its second phase's tendril (8%).
     */
    public static final float SHEARS = 0.10F, VINE = 0.06F, CACTUS = 0.05F, GLADIUS = 0.15F, ROSE = 0.04F, TULIPS = 0.07F,
            PETAL = 0.04F, LASH = 0.07F;
    /** Of an OMORI's basic hit on it, its DEFENSE not counted: in its first phase, its second ({@link #basicShare}). */
    private static final float BASIC_SHARE = 0.2F, BASIC_SHARE_DRY = 0.4F;

    /** How long one pricked or impaled bleeds (ticks: the user's 5 seconds). */
    public static final int BLEEDS = 100;
    /** Ticks: standing before it fights; with nobody there before it begins again; going to pieces once beaten. */
    public static final int STANDS = 40, AWAY = 60, FALLS = 30;
    /** Blocks: how near one must be to the egg's STRANGER to be in its fight (the stage's: on the stage). */
    public static final int SEES = 40;

    /** For tests: it doesn't begin on its own; it stands where it is (no moving, cutting nor calling). */
    public static boolean holdForTests, stillForTests;

    private static final WiltedVines VINES = new WiltedVines();
    private static final CactusField CACTI = new CactusField();
    private static final Gladius GLADII = new Gladius();
    private static final Roses ROSES = new Roses();
    private static final Tulips TULIP_ROWS = new Tulips();
    private static final SunflowerPatch SUNFLOWERS = new SunflowerPatch();
    private static final StrangerDuel DUEL = new StrangerDuel();
    /** Its cocoon of vines against what would take too much of it. */
    private static final StrangerCocoon COCOON = new StrangerCocoon();
    /** What its SOMETHING calls up to it in its second phase, its JUICE spent. */
    private static final StrangerCall CALLED = new StrangerCall();
    /** The end of its second phase, as far as it goes yet. */
    private static final StrangerLastStand LAST = new StrangerLastStand();
    /**
     * Keeps the ground about it ticking while it fights, so that what comes out of it (LITTLE ONES, SOMETHINGs) moves even
     * if the game is slow to (after teleports one after another, chunks by the player can stay not ticking for a while).
     */
    private static final TicketType<Integer> FIGHTS = TicketType.create("omori_stranger_fight", Integer::compareTo, 100);
    @Nullable
    private static StrangerPlayer one;
    @Nullable
    private static StrangerBrain brain;
    @Nullable
    private static ServerBossEvent bar;
    private static final Set<UUID> fought = new HashSet<>();
    private static int waiting, away, falling;
    /** How many times it has begun (its music's: another fight, its song from the beginning). */
    private static int number;
    /** The level this fight of its is of (see {@link #start}). */
    private static int itsLevel = LEVEL;
    /** Its HEART over its Minecraft health: more than a player can have (as OmoriFoe#heartScale). */
    private static float heartScale = 1;
    /** What the settings make of its speed. */
    private static final ResourceLocation AS_SET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "foes_as_set");
    /** The players no OMORI who have struck at it (foe/book/Others#DEFENDS). */
    private static final Set<UUID> PROVOKED_BY = new HashSet<>();

    private StrangerFight() {
    }

    // ---------------------------------------------------------------- what the settings make of it (omori-foes.toml)

    /** What is set of it (foe/book/StrangerSheets#STRANGER); nothing set: all of it as it comes. */
    public static FoeRules rules() {
        return FoeRules.of(StrangerSheets.STRANGER);
    }

    /** Whether it does that at all: it is to, and not to bring none of what it is. */
    static boolean does(FoeSkill skill) {
        return rules().may(skill) && (skill.brings() <= 0 || rules().many(skill) > 0);
    }

    /** How many times its HEART is over its Minecraft health (1 most often): of each hit it takes that much less. */
    public static float heartScale() {
        return heartScale;
    }

    /** So much of the HEART it comes with, as much more or less as it has more or less of it: of its Minecraft health. */
    static float hearts(float comes) {
        return comes * heartTimes() / heartScale;
    }

    /** Its Minecraft health at the least, however little HEART it is given: room for the lines its fight goes by (its {@link #floor}, and weak over it). */
    public static final float LEAST_HEART = 10;

    /** How many times the HEART it comes with it has. */
    private static float heartTimes() {
        return Math.max(rules().times(FoeStat.HEART), LEAST_HEART / StrangerConfig.heart());
    }

    /** Its HEART, its DEFENSE and its speed as they are to be; hurt, it stays as hurt. */
    private static void asSet(StrangerPlayer stranger) {
        FoeRules rules = rules();
        float hurt = Mth.clamp(stranger.getHealth() / stranger.getMaxHealth(), 0, 1), heart = StrangerConfig.heart() * heartTimes();
        boolean kept = floor(stranger) > 0;
        heartScale = Math.max(1, heart / (float) Attributes.MAX_HEALTH.value().sanitizeValue(Double.MAX_VALUE));
        base(stranger, Attributes.MAX_HEALTH, Math.round(heart / heartScale));
        stranger.setHealth(Math.max(stranger.getMaxHealth() * hurt, kept ? least(stranger) : 0));
        base(stranger, Attributes.ARMOR, defense());
        AttributeInstance speed = stranger.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(AS_SET);
            if (rules.times(FoeStat.SPEED) != 1) {
                speed.addTransientModifier(new AttributeModifier(AS_SET, rules.times(FoeStat.SPEED) - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    /** Something of it was changed while it is there. */
    public static void rulesChanged(StrangerPlayer stranger) {
        if (stranger == one && stranger.fights()) {
            asSet(stranger);
        }
    }

    /** Whether it fights that one: an OMORI, always; anyone else as the settings say, perhaps only once they have struck at it. */
    private static boolean after(ServerPlayer player) {
        return JuiceUtil.isOmori(player) || switch (rules().others()) {
            case ATTACKS -> true;
            case DEFENDS -> PROVOKED_BY.contains(player.getUUID());
            case IGNORES -> false;
        };
    }

    /** Whether what it throws, or what goes off all round it, is for that one. */
    public static boolean strikes(LivingEntity target) {
        return !(target instanceof Player) || JuiceUtil.isOmori(target) || rules().others() != Others.IGNORES;
    }

    /** What is left of a hit of that one's (null: nobody's) once what it does not feel of it is taken off. */
    private static float felt(@Nullable Entity by) {
        return (1 - rules().times(FoeStat.DEFENSE)) * (by instanceof Player player && !JuiceUtil.isOmori(player) ? rules().times(FoeStat.OTHERS_HITS) : 1);
    }

    /** How many times what they take as it comes its blows take of that one. */
    static float harder(LivingEntity target) {
        return rules().times(FoeStat.DAMAGE) * (target instanceof Player && !JuiceUtil.isOmori(target) ? rules().times(FoeStat.OTHERS_DAMAGE) : 1);
    }

    // ---------------------------------------------------------------- whom, where

    public static boolean beaten(ServerPlayer player) {
        return player.getData(ModAttachments.STRANGER_BEATEN);
    }

    /** To fight it again (/vastforest church reset; tests): not beaten, and what it left on the floor for them gone. */
    public static void reset(ServerPlayer player) {
        player.setData(ModAttachments.STRANGER_BEATEN, false);
        StrangerStain.wipe(player);
        // (And what comes after it: the hall, its KEY, the staircase.)
        com.omori.omorimod.stairs.HandStairsStory.reset(player);
    }

    /** Going to pieces (beaten, not gone yet). */
    public static boolean falling() {
        return falling > 0;
    }

    public static WiltedVines vines() {
        return VINES;
    }

    public static CactusField cacti() {
        return CACTI;
    }

    public static Gladius gladius() {
        return GLADII;
    }

    public static Roses roses() {
        return ROSES;
    }

    public static Tulips tulips() {
        return TULIP_ROWS;
    }

    public static SunflowerPatch sunflowers() {
        return SUNFLOWERS;
    }

    public static StrangerDuel duel() {
        return DUEL;
    }

    /** Whom all of this is about: standing before its fight, or in it (null: nobody). */
    @Nullable
    public static StrangerPlayer one() {
        return one;
    }

    public static int number() {
        return number;
    }

    public static StrangerLastStand last() {
        return LAST;
    }

    public static StrangerCall called() {
        return CALLED;
    }

    /** Its SOMETHING calls help up out of the floor about it (StrangerDuel). */
    static void call(StrangerPlayer self) {
        CALLED.call(self, arena(), fighters(self.serverLevel()).stream().filter(p -> !p.isCreative()).toList(), self.getRandom());
    }

    @Nullable
    public static ServerBossEvent bar() {
        return bar;
    }

    /** Whom it fights: OMORI's on the stage (its scene over) who have not beaten it; out of its egg, whoever is near. */
    public static List<ServerPlayer> fighters(ServerLevel level) {
        var about = level.players().stream().filter(p -> !p.isFakePlayer() && p.isAlive() && !p.isSpectator()
                && !OmoriDefeat.active(p) && (after(p) || LAST.holds(p.getUUID())));
        if (one != null && LooseStranger.is(one)) {
            return about.filter(p -> p.distanceToSqr(one) < SEES * SEES).toList();
        }
        return about.filter(p -> !beaten(p) && !ChurchStranger.BEAT.equals(ForestStory.playing(p))
                && Headspace.mapAt(p.getX(), p.getY(), p.getZ()) == Headspace.RECITAL_STAGE).toList();
    }

    /** Where it fights now: the stage's boards, or, out of its egg, the ground about. */
    public static StrangerArena arena() {
        return one != null && LooseStranger.is(one) ? LooseStranger.arena() : new StrangerArena.Boards(stage());
    }

    /** From nothing again, if it fights (/blackspace stranger). */
    public static void restart() {
        if (one != null && one.fights()) {
            again(one);
        }
    }

    /** From nothing again, if {@code player} has been fighting it (/blackspace reset). */
    public static void restartFor(ServerPlayer player) {
        if (fought.contains(player.getUUID())) {
            restart();
        }
    }

    /** The stage's boards (blocks: their top the floor, minY): what of its map is up on it, not the hall before it. */
    public static AABB stage() {
        HsMap map = Headspace.map(Headspace.RECITAL_STAGE);
        HsWorld.Placement at = HsWorld.placement(Headspace.RECITAL_STAGE);
        int x0 = map.width, y0 = map.height, x1 = -1, y1 = -1, level = 0;
        for (int y = 0; y < map.height; y++) {
            for (int x = 0; x < map.width; x++) {
                if (map.cell(x, y) == '.' && map.level(x, y) > 0) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                    level = map.level(x, y);
                }
            }
        }
        double floor = at.y() + 1 + 2 * level;
        return new AABB(at.blockX(0) + 2 * x0, floor, at.blockZ(0) + 2 * y0, at.blockX(0) + 2 * (x1 + 1), floor + 8,
                at.blockZ(0) + 2 * (y1 + 1));
    }

    // ---------------------------------------------------------------- its hits

    /**
     * What a hit of its of that {@code share} takes from that one, after its DEFENSE (OmoriFoe#through), STRESSED OUT's ATTACK
     * and what the settings make of its blows counted: with the tables as they come, as that share of the HEART an OMORI has
     * (stats/AsItComes).
     */
    public static float hitOn(LivingEntity target, float share) {
        float times = (float) (StrangerConfig.damage() * EmotionEffects.of(Emotion.STRESSED_OUT).attack()) * harder(target);
        if (share <= 0) {
            return 0;
        }
        if (JuiceUtil.isOmori(target)) {
            OmoriStats mine = OmoriStats.defaultsForLevel(itsLevel);
            return OmoriFoe.through(share * mine.heart(), (float) mine.defense(), (float) AsItComes.defense(target)) * times * AsItComes.heartTimes(target);
        }
        return share * 20 * times;
    }

    /** The same, nothing of DEFENSE or armor taken off it (its gladioli: "un daño considerable que ignorara armadura"). */
    public static float hitThrough(LivingEntity target, float share) {
        float times = (float) (StrangerConfig.damage() * EmotionEffects.of(Emotion.STRESSED_OUT).attack()) * harder(target);
        return share * (JuiceUtil.isOmori(target) ? OmoriStats.defaultsForLevel(itsLevel).heart() * AsItComes.heartTimes(target) : 20) * times;
    }

    /** A blow of that skill's ({@code share}: as it comes), as the settings have it. */
    static float hitOf(FoeSkill skill, LivingEntity target, float share) {
        return hitOn(target, share * rules().power(skill));
    }

    /**
     * BLEEDING for 5 seconds (effect/Bleeding) from what pricked or impaled it. Pricked again while it bleeds, it goes on
     * to at least 5 seconds more, at the same beat: a new effect each time would never come to its first loss.
     */
    public static void bleed(LivingEntity target, @Nullable Entity from) {
        bleed(target, from, BLEEDS);
    }

    /** ...for so long (none at all: 0). */
    static void bleed(LivingEntity target, @Nullable Entity from, int bleeds) {
        if (bleeds <= 0) {
            return;
        }
        MobEffectInstance has = target.getEffect(ModEffects.BLEEDING);
        int ticks = bleeds;
        if (has != null && !has.isInfiniteDuration()) {
            int left = has.getDuration();
            if (left >= ticks) {
                return;
            }
            ticks = left + Bleeding.EVERY * Mth.ceil((bleeds - left) / (float) Bleeding.EVERY);
        }
        target.addEffect(new MobEffectInstance(ModEffects.BLEEDING, ticks, 0), from);
    }

    /** Its second phase (BASIL's SOMETHING round it: StrangerDuel): everything of its dried up, harder and disordered. */
    public static boolean dry() {
        return DUEL.wrapped();
    }

    /**
     * How much of an OMORI's basic hit gets to it, its DEFENSE not counted (the user, 2026-12-29: "que los golpes basicos
     * de omori ignoren defensa pero hagan solo un 20% de su daño en vez de 3 fijo a stranger"; in its second phase 40%).
     */
    public static float basicShare() {
        return dry() ? BASIC_SHARE_DRY : BASIC_SHARE;
    }

    /** Its second phase begins (StrangerDuel, its clash won and BASIL's SOMETHING round it): its plants wither. */
    static void withers(StrangerPlayer stranger) {
        if (brain != null) {
            brain.withers();
        }
        ServerLevel level = stranger.serverLevel();
        level.sendParticles(new DustParticleOptions(new Vector3f(0.45F, 0.33F, 0.18F), 1.4F), stranger.getX(), stranger.getY() + 1,
                stranger.getZ(), 90, 2.4, 1.1, 2.4, 0.02);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEAD_BUSH.defaultBlockState()), stranger.getX(),
                stranger.getY() + 1.2, stranger.getZ(), 60, 1.2, 0.8, 1.2, 0.15);
        sound(stranger, "blackspace.se.se_tree_rustle", 1.2F, 0.5F);
        sound(stranger, "blackspace.se.ft_sand", 1.0F, 0.7F);
        sound(stranger, "whitespace.mess_paper", 1.0F, 0.6F);
    }

    /** One wrapped in dry roses jumps: their thorns dig in too (the second phase's). */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && one != null && ROSES.dryGripped(player.getUUID())) {
            ROSES.attacked(one, player);
        }
    }

    /** For tests: its second phase at once. */
    public static void dryForTests() {
        if (one != null && one.fights()) {
            DUEL.wrapForTests(one);
            withers(one);
        }
    }

    /** Its DEFENSE: an OMORI's of its level as it comes, as STRESSED OUT has it. */
    public static double defense() {
        return OmoriStats.defaultsForLevel(itsLevel).defense() * EmotionEffects.of(Emotion.STRESSED_OUT).defense();
    }

    /** Its GARDEN SHEARS' cut on a player: that much (after its DEFENSE already). None of its blows for whoever it is to leave alone. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCut(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof StrangerPlayer stranger && stranger.fights() && !strikes(event.getEntity())) {
            event.setCanceled(true);
        } else if (event.getSource().getDirectEntity() instanceof StrangerPlayer stranger && stranger.fights()
                && !event.getSource().is(OmoriDamageTypes.WILTED_VINES) && !event.getSource().is(OmoriDamageTypes.DUEL)
                && event.getEntity() instanceof Player player) {
            float cuts = hitOf(StrangerSheets.SHEARS, player, SHEARS);
            event.setAmount(cuts);
            if (cuts <= 0) {
                event.setCanceled(true);
            }
        }
    }

    /** It heals only by what it does, not as a player fed (nor on PEACEFUL). */
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof StrangerPlayer stranger && stranger.fights()) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- the fight

    // ---------------------------------------------------------------- its cocoon

    public static StrangerCocoon cocoon() {
        return COCOON;
    }

    /** Whether that is the STRANGER fought now. */
    public static boolean fought(LivingEntity target) {
        return one != null && target == one && one.fights();
    }

    /** Whether that is the STRANGER fought now, wrapped in its cocoon of vines. */
    public static boolean covered(LivingEntity target) {
        return fought(target) && COCOON.covered();
    }

    /**
     * An attack of an OMORI's ({@code by}) is about to take {@code expected} of its HEART, over {@code ticks}: STRANGER
     * covers itself if that is too much (StrangerCocoon).
     */
    public static void threatened(ServerPlayer by, LivingEntity target, float expected, int ticks) {
        if (fought(target) && by != one && !LAST.on() && JuiceUtil.isOmori(by)) {
            COCOON.threatened(one, floored(one, expected * felt(by) / heartScale), ticks);
        }
    }

    /** Its first phase: what of its HEART it is never taken under (500 of 999). */
    public static final float FLOOR_SHARE = 500F / 999F;

    /**
     * The HEART it cannot be taken under now (the user, 2026-12-30: "que en la fase 1 stranger no pueda bajar de 500 de
     * vida"): its first phase's, until its head is broken open on its way into its second; 0 otherwise.
     */
    public static float floor(StrangerPlayer stranger) {
        if (stranger != one) {
            return 0;
        }
        float floor = least(stranger);
        return floor > 0 && stranger.getHealth() >= floor ? floor : 0;
    }

    /** ...whatever it has left: its second phase, never under 20, its last stand's. */
    private static float least(StrangerPlayer stranger) {
        return !DUEL.broken() ? Math.round(stranger.getMaxHealth() * FLOOR_SHARE) : DUEL.wrapped() ? hearts(StrangerLastStand.FLOOR) : 0;
    }

    /** As much of {@code damage} about to come off its HEART as leaves it on its {@link #floor}. */
    public static float floored(StrangerPlayer stranger, float damage) {
        float floor = floor(stranger);
        return floor <= 0 ? damage : Math.min(damage, stranger.getHealth() - floor);
    }

    /** It covers itself: what it was calling up left off. */
    static void coversItself() {
        if (brain != null) {
            brain.interrupt();
        }
    }

    /** Its cocoon burst: at once its cacti, and its knees give way (as when the last of its skills spends its JUICE). */
    static void collapses() {
        if (brain != null) {
            brain.collapse(fighters(one.serverLevel()).stream().filter(p -> !p.isCreative()).toList(), arena());
        }
    }

    /**
     * What it feels of a hit, as the settings say, and of HEART over a player's as much less of it (as OMORI's other enemies:
     * OmoriCombat#onFoeDamagePre). One who is no OMORI has struck at it.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFelt(LivingDamageEvent.Pre event) {
        if (!fought(event.getEntity()) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (event.getSource().getEntity() instanceof Player by) {
            PROVOKED_BY.add(by.getUUID());
        }
        float left = felt(event.getSource().getEntity()) / heartScale;
        if (left != 1) {
            event.setNewDamage(event.getNewDamage() * left);
        }
    }

    /** A hit on its way as its cocoon burst: nothing of it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDropped(LivingIncomingDamageEvent event) {
        if (fought(event.getEntity()) && COCOON.dropped(SkillEffects.running())) {
            event.setCanceled(true);
        }
    }

    /**
     * What is left of a hit on it after all else of it: a quarter under its SOMETHING's tendrils; nothing while it is
     * covered (or covers itself for one too big).
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCovered(LivingDamageEvent.Pre event) {
        if (fought(event.getEntity())) {
            if (DUEL.sheltered() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setNewDamage(event.getNewDamage() * StrangerDuel.SHELTERED);
            }
            float left = COCOON.absorbs(one, event.getSource(), event.getNewDamage());
            if (left != event.getNewDamage()) {
                event.setNewDamage(left);
                // (Nothing of it on its HEART: no number of it either.)
                com.omori.omorimod.stats.OmoriCombat.showNothing(event.getEntity());
            }
            // (Its first phase: not under its floor. A command's kill goes through.)
            if (event.getEntity() instanceof StrangerPlayer stranger && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setNewDamage(floored(stranger, event.getNewDamage()));
                // (Of HEART over a player's: as much as it takes of it.)
                if (heartScale > 1 && event.getNewDamage() > 0) {
                    com.omori.omorimod.stats.OmoriCombat.showAs(stranger, event.getNewDamage() * heartScale);
                }
            }
        }
    }

    /**
     * Held in its last stand's cutscene: nothing else gets to them (what it takes of their HEART there is its own doing:
     * StrangerLastStand#hurts). A command's kill goes through.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHeldHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && LAST.holds(player.getUUID())
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onKnockedBack(LivingKnockBackEvent event) {
        if (covered(event.getEntity()) || fought(event.getEntity()) && (DUEL.sheltered() || LAST.on())) {
            event.setCanceled(true);
        }
    }

    /** Nothing harmful gets to it through its vines. */
    @SubscribeEvent
    public static void onAfflicted(MobEffectEvent.Applicable event) {
        if (covered(event.getEntity()) && !event.getEffectInstance().getEffect().value().isBeneficial()) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerTickDone(ServerTickEvent.Post event) {
        if (one != null) {
            COCOON.tick(one);
        }
    }

    /** Its own tick (StrangerPlayer), while it fights: what it does now. */
    public static void think(StrangerPlayer stranger) {
        if (stranger == one && brain != null) {
            // (Its last stand: nothing else of its goes on. Its tail is none of this one's: another's, taken already.)
            if (LAST.on() && LAST.stage() != StrangerLastStand.Stage.TAIL) {
                LAST.tick(stranger);
                return;
            }
            if (DUEL.wrapped() && stranger.getHealth() <= hearts(StrangerLastStand.FLOOR) + 0.5F) {
                lastStand(stranger);
                return;
            }
            // (Wrapped in its vines: nothing else of its goes on.)
            if (COCOON.covered()) {
                stranger.zza = stranger.xxa = 0;
                stranger.setSprinting(false);
                return;
            }
            DUEL.tick(stranger);
            // (Its duel may have ended the fight just now, the clash's slash taking its last HEART: over, no more of it.)
            if (brain == null) {
                return;
            }
            // (Its second phase's JUICE spent and hit after hit holding it braced: past 4 s it goes down to call anyway.)
            if (!stillForTests && DUEL.heldTooLong(stranger)) {
                brain.interrupt();
                DUEL.goesDown(stranger);
                return;
            }
            if (DUEL.busy()) {
                // (At its attack, or thrown off it, the time to its skills goes on.)
                if (DUEL.act() == StrangerDuel.Act.STRIKE || DUEL.act() == StrangerDuel.Act.REEL
                        || DUEL.act() == StrangerDuel.Act.BRACE || DUEL.lashing()) {
                    brain.waits();
                }
                // (Held braced by hit after hit, a skill of its comes out of it all the same now and then.)
                if (DUEL.act() == StrangerDuel.Act.BRACE && !stillForTests) {
                    brain.braced(fighters(stranger.serverLevel()).stream().filter(p -> !p.isCreative()).toList(), arena());
                }
                return;
            }
            if (stillForTests) {
                stranger.zza = stranger.xxa = 0;
                stranger.setSprinting(false);
                return;
            }
            brain.tick(fighters(stranger.serverLevel()).stream().filter(p -> !p.isCreative()).toList(), arena());
        }
    }

    /** A hit on it (StrangerPlayer#hurt): whether its shears turn it aside, or it starts their clash (StrangerDuel). */
    public static boolean turnedAside(StrangerPlayer stranger, DamageSource source) {
        return stranger == one && stranger.fights() && !COCOON.covered() && !LAST.on() && DUEL.turnedAside(stranger, source);
    }

    /** What a player of STRANGER's does against it (network/StrangerDuelInputPayload): its right click or a key of the clash. */
    public static void input(ServerPlayer player, int input) {
        if (one == null || !one.fights() || player.level() != one.level() || LAST.on()) {
            return;
        }
        if (input == StrangerDuelInputPayload.PARRY) {
            DUEL.playerParry(one, player);
        } else if (input == StrangerDuelInputPayload.CONFIRM) {
            DUEL.confirm(one, player);
        } else {
            DUEL.key(player, input);
        }
    }

    /** Who begins to see it is told how it is (its head broken open, BASIL's SOMETHING round it). */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() == one && one != null && event.getEntity() instanceof ServerPlayer player) {
            DUEL.tellState(one, player);
            COCOON.tell(one, player);
            LAST.tell(one, player);
        }
    }

    /** One who leaves in the middle of its finale: with what they felt before it. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DUEL.leaves(player);
        }
    }

    /** One wrapped in its roses attacks: their thorns dig in (an attack with the hand; a skill's hit, onSkill). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGrippedAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && one != null && ROSES.gripped(player.getUUID())) {
            ROSES.attacked(one, player);
        }
    }

    /** The same for a hit of theirs that is no hand's (a skill's), once an attack with the above (Roses#attacked). */
    @SubscribeEvent
    public static void onSkill(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity() && one != null
                && ROSES.gripped(player.getUUID()) && attacks(event.getSource())) {
            ROSES.attacked(one, player);
        }
    }

    /** Whether that damage is an attack of its causer's (not what goes on by itself after one). */
    private static boolean attacks(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) || source.getDirectEntity() != null && source.getDirectEntity() != source.getEntity()
                || source.typeHolder().unwrapKey().filter(k -> k.location().getPath().startsWith("skill")).isPresent();
    }

    /**
     * A cactus or a sunflower struck: how charged the attack is (gone by the time the hit comes). It itself, perhaps not
     * fighting yet: whoever does has something to answer for.
     */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (one != null && event.getTarget() == one) {
            PROVOKED_BY.add(event.getEntity().getUUID());
        }
        if (event.getTarget() instanceof StrangerCactus cactus) {
            cactus.charged(event.getEntity().getAttackStrengthScale(0.5F));
        } else if (event.getTarget() instanceof StrangerSunflower flower) {
            flower.charged(event.getEntity().getAttackStrengthScale(0.5F));
        }
    }

    /** (A call a test asks for: with JUICE enough for it, not its cacti instead as its last.) */
    private static void fullForTests() {
        juiceForTests(StrangerConfig.juice());
    }

    /** For tests: its gladioli now; its roses now. */
    public static void gladiusForTests() {
        fullForTests();
        if (brain != null) {
            brain.gladiusNow();
        }
    }

    public static void rosesForTests() {
        fullForTests();
        if (brain != null) {
            brain.roseNow();
        }
    }

    /** For tests: how many times it has called its vines, cacti, gladioli, roses, tulips and sunflowers up. */
    public static int[] callsForTests() {
        return brain == null ? new int[6] : new int[]{brain.casts(), brain.cactiCalls(), brain.gladiusCalls(), brain.roseCalls(),
                brain.tulipCalls(), brain.sunflowerCalls()};
    }

    /** For tests: its sunflowers now. */
    public static void sunflowersForTests() {
        fullForTests();
        if (brain != null) {
            brain.sunflowersNow();
        }
    }

    /** For tests: its skills' timers as at the fight's start. */
    public static void freshForTests() {
        if (brain != null) {
            brain.freshForTests();
        }
    }

    /** For tests: its tulips now. */

    public static void tulipsForTests() {
        fullForTests();
        if (brain != null) {
            brain.tulipsNow();
        }
    }


    /** For tests: the vines called up now. */
    public static void callForTests() {
        fullForTests();
        if (brain != null) {
            brain.callNow();
        }
    }

    /** For tests: how many vines its last call has shot, and how many it has still to. */
    public static int[] shotsForTests() {
        return brain == null ? new int[2] : brain.shots();
    }

    /** For tests: the cacti called up now. */
    public static void cactiForTests() {
        fullForTests();
        if (brain != null) {
            brain.cactiNow();
        }
    }

    /** For tests: its JUICE made {@code current}. */
    public static void juiceForTests(int current) {
        if (one != null) {
            JuiceUtil.setAndSync(one, JuiceUtil.get(one).withCurrent(current), false);
        }
    }

    /** For tests: on its feet again at once, whatever of its knees giving way (or its clash) it was at. */
    public static void upForTests() {
        if (one != null) {
            DUEL.stop(one);
        }
    }

    /** For tests: its attack with the shears at {@code target} now; whether it began. */
    public static boolean strikeForTests(ServerPlayer target) {
        return one != null && DUEL.strike(one, target);
    }

    /** For tests: the finale of its third clash, at {@code player}, now. */
    public static void finaleForTests(ServerPlayer player) {
        if (one != null) {
            DUEL.finaleForTests(one, player);
        }
    }

    /** For tests: its knees give way now. */
    public static void exhaustForTests() {
        DUEL.exhaust();
    }

    private static void start(StrangerPlayer stranger) {
        stranger.fights(true);
        number++;
        itsLevel = rules().level(LooseStranger.is(stranger) ? FoePlace.EGG : FoePlace.CHURCH, FoeRules.strongest(fighters(stranger.serverLevel())));
        asSet(stranger);
        stranger.setHealth(stranger.getMaxHealth());
        base(stranger, Attributes.KNOCKBACK_RESISTANCE, 0.7);
        int juice = StrangerConfig.juice();
        JuiceUtil.setAndSync(stranger, new Juice(juice, juice), false);
        DUEL.clear();
        DUEL.newFight();
        DUEL.tellState(stranger);
        COCOON.stop(stranger);
        if (bar != null) {
            bar.removeAllPlayers();
        }
        bar = new ServerBossEvent(Component.literal(StrangerPlayer.NAME), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
        brain = new StrangerBrain(stranger);
        fought.clear();
        waiting = away = 0;
        sound(stranger, "blackspace.se.se_bs_shocking", 1.0F, 1.0F);
    }

    /** Its last stand begins: all of its own put away, its HEART at the least 20. */
    private static void lastStand(StrangerPlayer stranger) {
        ServerLevel level = stranger.serverLevel();
        DUEL.stop(stranger);
        COCOON.stop(stranger);
        if (brain != null) {
            brain.interrupt();
        }
        clearSkills(level);
        CACTI.sink();
        CALLED.clear(level);
        stranger.setHealth(Math.max(stranger.getHealth(), hearts(StrangerLastStand.FLOOR)));
        LAST.begin(stranger);
    }

    /** From nothing again: back where it stood, whole, its vines gone, waiting. */
    private static void again(StrangerPlayer stranger) {
        COCOON.stop(stranger);
        LAST.clear(stranger.server, stranger);
        DUEL.stop(stranger);
        DUEL.newFight();
        DUEL.tellState(stranger);
        stranger.fights(false);
        stranger.setHealth(stranger.getMaxHealth());
        int juice = StrangerConfig.juice();
        JuiceUtil.setAndSync(stranger, new Juice(juice, juice), false);
        boolean egg = LooseStranger.is(stranger);
        Vec3 spot = egg ? LooseStranger.home() : ChurchStranger.onStage(ChurchStranger.STRANGER_X, ChurchStranger.FACE_Y);
        float yaw = egg ? LooseStranger.yaw() : ChurchStranger.STRANGER_YAW;
        stranger.setDeltaMovement(Vec3.ZERO);
        stranger.moveTo(spot.x, spot.y, spot.z, yaw, 0);
        stranger.setYHeadRot(yaw);
        over();
        clearSkills(stranger.serverLevel());
        CACTI.clear();
        SUNFLOWERS.clear(stranger.serverLevel());
        CALLED.clear(stranger.serverLevel());
    }

    /**
     * What it called up and has no body of its own (the vines, the gladioli, the roses, the tulips): gone; its sunflowers
     * back into the floor, their petals and little ones gone.
     */
    static void clearSkills(ServerLevel level) {
        VINES.clear(level);
        GLADII.clear(level);
        ROSES.clear(level);
        TULIP_ROWS.clear(level);
        SUNFLOWERS.sink(level);
    }

    /** The bar and what it does put away. */
    private static void over() {
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
        brain = null;
        fought.clear();
        PROVOKED_BY.clear();
        waiting = away = 0;
    }

    /** Its last HEART gone: beaten, for all who fought it; it goes to pieces. */
    private static void beat(StrangerPlayer stranger) {
        COCOON.stop(stranger);
        DUEL.stop(stranger);
        LAST.clear(stranger.server, stranger);
        stranger.setHealth(1);
        stranger.fights(false);
        ServerLevel level = stranger.serverLevel();
        for (UUID id : fought) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            // (The egg's beaten counts for nothing: the story's is the stage's.)
            if (player != null && !LooseStranger.is(stranger)) {
                player.setData(ModAttachments.STRANGER_BEATEN, true);
            }
        }
        over();
        clearSkills(level);
        CACTI.sink();
        CALLED.clear(level);
        falling = FALLS;
        sound(stranger, "blackspace.se.se_bs_scare2", 1.0F, 0.8F);
    }

    /**
     * Taken at the end of its last stand (StrangerLastStand#taken): beaten, for all who fought it, and gone at once, with
     * nothing of it going to pieces; what is left of its last stand goes on without it.
     */
    private static void taken(StrangerPlayer stranger) {
        COCOON.stop(stranger);
        DUEL.stop(stranger);
        stranger.fights(false);
        ServerLevel level = stranger.serverLevel();
        boolean egg = LooseStranger.is(stranger);
        for (UUID id : fought) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && !egg) {
                player.setData(ModAttachments.STRANGER_BEATEN, true);
            }
        }
        over();
        clearSkills(level);
        CACTI.sink();
        CALLED.clear(level);
        falling = 0;
        if (egg) {
            LooseStranger.gone();
        } else {
            ChurchStranger.beaten();
        }
        one = null;
    }

    private static void sound(StrangerPlayer at, String id, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY() + 1, at.getZ(),
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id)),
                SoundSource.HOSTILE, volume, pitch);
    }

    private static void base(StrangerPlayer stranger, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        AttributeInstance instance = stranger.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof StrangerPlayer stranger && stranger.fights()) {
            event.setCanceled(true);
            beat(stranger);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // (Its sunflowers go on by themselves until they are gone: sinking once it is beaten too.)
        SUNFLOWERS.tick();
        // (Its last stand's end: taken now, the tick's own work done; and what is left of it, without it.)
        if (LAST.stage() == StrangerLastStand.Stage.TAIL) {
            StrangerPlayer gone = LAST.taking();
            if (gone != null && gone == one) {
                taken(gone);
            }
            LAST.tail(event.getServer());
        }
        StrangerPlayer stranger = ChurchStranger.standing() != null ? ChurchStranger.standing() : LooseStranger.standing();
        if (stranger == null || stranger.isRemoved() || stranger != one) {
            if (one != null) {
                COCOON.stop(one);
                DUEL.stop(one);
                over();
                clearSkills(one.serverLevel());
                LAST.clear(one.server, one);
                CACTI.clear();
                SUNFLOWERS.clear(one.serverLevel());
                CALLED.clear(one.serverLevel());
                falling = 0;
            }
            one = stranger == null || stranger.isRemoved() ? null : stranger;
            if (one == null) {
                return;
            }
        }
        ServerLevel level = one.serverLevel();
        if (falling > 0) {
            level.sendParticles(ParticleTypes.SQUID_INK, one.getX(), one.getY() + 1, one.getZ(), 12, 0.3, 0.7, 0.3, 0.04);
            if (--falling == 0) {
                if (LooseStranger.is(one)) {
                    LooseStranger.gone();
                } else {
                    ChurchStranger.beaten();
                }
                one = null;
            }
            return;
        }
        List<ServerPlayer> there = fighters(level);
        if (!one.fights()) {
            if (!holdForTests && there.stream().anyMatch(p -> !p.isCreative())) {
                if (++waiting >= STANDS) {
                    start(one);
                }
            } else {
                waiting = 0;
            }
            return;
        }
        if (!there.isEmpty()) {
            away = 0;
        } else if (++away >= AWAY) {
            again(one);
            return;
        }
        there.forEach(p -> fought.add(p.getUUID()));
        if (bar != null) {
            bar.setProgress(Mth.clamp(one.getHealth() / one.getMaxHealth(), 0, 1));
            for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
                if (!there.contains(player)) {
                    bar.removePlayer(player);
                }
            }
            there.forEach(bar::addPlayer);
        }
        List<ServerPlayer> struck = there.stream().filter(p -> !p.isCreative()).toList();
        if (one.tickCount % 20 == 0) {
            one.serverLevel().getChunkSource().addRegionTicket(FIGHTS, one.chunkPosition(), 4, one.getId());
        }
        CALLED.tick(one, struck);

        VINES.tick(one, struck);
        GLADII.tick(one, struck);
        ROSES.tick(one, struck);
        TULIP_ROWS.tick(one, struck);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        LAST.clear(event.getServer(), one);
        event.getServer().getPlayerList().getPlayers().forEach(DUEL::leaves);
        DUEL.clear();
        over();
        if (one != null) {
            COCOON.stop(one);
            clearSkills(one.serverLevel());
            SUNFLOWERS.clear(one.serverLevel());
            CALLED.clear(one.serverLevel());
        }
        CACTI.clear();

        falling = 0;
        one = null;
    }
}
