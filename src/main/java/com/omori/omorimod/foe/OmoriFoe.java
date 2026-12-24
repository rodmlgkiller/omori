package com.omori.omorimod.foe;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.item.ShinyKnifeItem;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.stats.OmoriArmor;
import com.omori.omorimod.stats.OmoriCombat;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

/**
 * One of OMORI's enemies loose in the world (the glitches, the SOMETHINGS): of an OMORI level, as tough and hitting as
 * hard as that OMORI's stats (the configurable table) say for its kind (FoeKind). Like OMORI's enemies it comes NEUTRAL,
 * HAPPY, SAD or ANGRY. It goes after everyone and everything alive but "Mari?" and OMORI's other enemies; beaten by an
 * OMORI it also gives what its enemy gave (ClamsUtil).
 */
public abstract class OmoriFoe extends Monster {

    private static final Emotion[] EMOTIONS = {Emotion.NEUTRAL, Emotion.NEUTRAL, Emotion.HAPPY, Emotion.SAD, Emotion.ANGRY};

    /** The OMORI level it is an enemy for (0: not given yet). */
    private int omoriLevel;
    /** One of its hits on an OMORI. */
    private float omoriDamage;
    /** The table it took its stats from (OmoriStats#tableVersion): reloaded, it takes them again. */
    private int tableVersion = -1;
    /** Its HEART over its Minecraft health: more than a mob can have (see {@link #setHeart}). */
    private float heartScale = 1;
    /**
     * How many times what it gives, beaten, it gives (CLAMS, EXP: ClamsUtil; Minecraft's too): more for one met on its own
     * (glitch/TutorialMoles).
     */
    private int rewardTimes = 1;

    protected OmoriFoe(EntityType<? extends OmoriFoe> type, Level level) {
        super(type, level);
    }

    public abstract FoeKind foeKind();

    /**
     * Anyone it goes after: all that lives, but "Mari?" and OMORI's enemies (and whoever DADDY LONGLEGS is talking to down in
     * the DEEP WELL, meanwhile: deepwell/DeepWellDaddy).
     */
    public static boolean prey(LivingEntity entity) {
        return !(entity instanceof OmoriFoe) && !(entity instanceof MariEntity) && !(entity instanceof ArmorStand) && entity.isAlive()
                && !com.omori.omorimod.deepwell.DeepWellDaddy.spared(entity);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        addAttackGoals();
        addIdleGoals();
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // Hit by "Mari?" or another of OMORI's enemies: never after them.
        targetSelector.addGoal(1, new HurtByTargetGoal(this, OmoriFoe.class, MariEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, OmoriFoe::prey));
    }

    protected abstract void addAttackGoals();

    protected void addIdleGoals() {
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return prey(target) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return entity instanceof OmoriFoe || super.isAlliedTo(entity);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        Emotion emotion = spawnEmotion();
        if (emotion != Emotion.NEUTRAL) {
            setData(ModAttachments.EMOTION, emotion);
        }
        if (omoriLevel == 0) {
            setOmoriLevel(randomLevel());
        }
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    /** The emotion it comes with: as OMORI's enemies, NEUTRAL most often, else HAPPY, SAD or ANGRY. */
    protected Emotion spawnEmotion() {
        return EMOTIONS[random.nextInt(EMOTIONS.length)];
    }

    private int randomLevel() {
        FoeKind kind = foeKind();
        return kind.fewestLevel() + random.nextInt(kind.mostLevel() - kind.fewestLevel() + 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && omoriLevel == 0) {
            // (Summoned as it was saved, with no level: one of its kind's.)
            setOmoriLevel(randomLevel());
        } else if (!level().isClientSide && tableVersion != OmoriStats.tableVersion()) {
            // The config reloaded: OMORI's table may say otherwise now.
            applyLevel();
        }
    }

    // ---------------------------------------------------------------- an enemy for an OMORI of its level

    /** The HEART one of its hits takes from a NEUTRAL OMORI of its level (on others: {@link #damageTo}). */
    public float omoriDamage() {
        return omoriDamage;
    }

    public int omoriLevel() {
        return omoriLevel;
    }

    /** Of that OMORI level: its HEART and hits from that level's stats (OmoriStatsConfig's table, as it is now). */
    public void setOmoriLevel(int level) {
        omoriLevel = Mth.clamp(level, OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL);
        applyLevel();
    }

    /** OMORI's hit at a level's stats: its fist and SHINY KNIFE, and ATTACK / 10 (OmoriStatsApplier). */
    public static float omoriHit(OmoriStats stats) {
        return (float) (1 + ShinyKnifeItem.ATTACK_DAMAGE_BONUS + stats.attack() / 10);
    }

    /**
     * How much harder than the table as it comes (OmoriStatsConfig's defaults) the configured one makes an OMORI of that
     * level hit, all told: its hit ({@link #omoriHit}: ATTACK), how often it lands (HIT), its criticals (LUCK: x1.5 +2,
     * OmoriCombat) and how often it swings (SPEED, OmoriStatsApplier). 1 with the default table.
     */
    public static float offenseRatio(int level) {
        return offense(OmoriStats.forLevel(level)) / Math.max(1e-6F, offense(OmoriStats.defaultsForLevel(level)));
    }

    /** What an OMORI with these stats takes away in a while of hitting (in no unit: only compared). */
    private static float offense(OmoriStats stats) {
        double hit = Mth.clamp(stats.hit(), 0, 100) / 100, luck = Mth.clamp(stats.luck(), 0, 100) / 100;
        double perHit = omoriHit(stats) * (1 + (OmoriCombat.CRIT_MULTIPLIER - 1) * luck) + OmoriCombat.CRIT_BONUS * luck;
        return (float) (hit * perHit * Math.max(0, 1 + stats.speed() / 200));
    }

    /**
     * Its stats for its level: as much HEART as that OMORI's hits ({@link FoeKind#hits}) take away with the table as it
     * comes, as much more or less as the configured table makes that OMORI hit harder or softer ({@link #offenseRatio}),
     * so beating it takes as long whatever the table says; and hits that take that OMORI's {@link FoeKind#share} of HEART
     * after its DEFENSE (both as configured). Again on each load and config reload: the table may have changed. Hurt, it
     * stays as hurt.
     */
    protected void applyLevel() {
        if (omoriLevel == 0) {
            return;
        }
        tableVersion = OmoriStats.tableVersion();
        setHeart(hits() * omoriHit(OmoriStats.defaultsForLevel(omoriLevel)) * offenseRatio(omoriLevel) * heartTimes);
        omoriDamage = capped(share()) * (float) OmoriStats.forLevel(omoriLevel).heart();
    }

    /**
     * Its HEART that much, hurt staying as hurt. Over what Minecraft lets a mob have (1024), it has that and takes as much
     * less of each hit ({@link #heartScale}, OmoriCombat): all the same.
     */
    protected void setHeart(float heart) {
        float was = getMaxHealth(), hurt = was > 0 ? Mth.clamp(getHealth() / was, 0, 1) : 1;
        AttributeInstance maxHealth = getAttribute(Attributes.MAX_HEALTH);
        float most = (float) maxHealth.getAttribute().value().sanitizeValue(Double.MAX_VALUE);
        heartScale = Math.max(1, heart / most);
        maxHealth.setBaseValue(Math.max(1, Math.round(heart / heartScale)));
        setHealth(getMaxHealth() * hurt);
    }

    /** How many times its HEART is over its Minecraft health (1 most often): of each hit it takes that much less. */
    public float heartScale() {
        return heartScale;
    }

    /** Whether its armor works as an OMORI's (OmoriArmor: no cap, up to 95% of a hit) instead of vanilla's. */
    public boolean omoriArmor() {
        return false;
    }

    protected float hits() {
        return foeKind().hits();
    }

    protected float share() {
        return foeKind().share();
    }

    protected float minecraftDamage() {
        return foeKind().minecraftDamage();
    }

    /** What one of its hits does to someone: to an OMORI, as its level says; to anyone else, as its Minecraft mob's. */
    public float damageTo(Entity target) {
        return damageTo(target, share());
    }

    /**
     * A hit of another strength (its skills): to an OMORI, one that takes {@code share} of HEART from a NEUTRAL OMORI of
     * its level (see {@link #omoriHitOn}); to anyone else, its Minecraft damage as much stronger as that share is than its
     * usual one.
     */
    public float damageTo(Entity target, float share) {
        return damageTo(target, share, false);
    }

    /** The same, {@code throughDefense}: a hit OMORI's DEFENSE takes nothing from (SCREAM, SHOVE). */
    public float damageTo(Entity target, float share, boolean throughDefense) {
        share = capped(share);
        if (target instanceof LivingEntity living && JuiceUtil.isOmori(living) && omoriLevel > 0) {
            return omoriHitOn(living, share, throughDefense);
        }
        return minecraftDamage() * share / Math.max(0.01F, share());
    }

    /**
     * Its hit on {@code omori}: {@code share} of HEART from a NEUTRAL OMORI of its level; on this OMORI, more or less as its
     * DEFENSE as it is now (its level's, its charm's, its emotion's) is under or over that one's: {@link #through}, never
     * less than 1 ({@code throughDefense}: that share whatever its DEFENSE). That is what it takes: OMORI's armor
     * curve leaves the foes' hits on OMORI alone (OmoriArmor#formulaHit), so emotional advantage and the variance
     * (OmoriCombat) scale what it takes, as in OMORI.
     */
    private float omoriHitOn(LivingEntity omori, float share, boolean throughDefense) {
        OmoriStats stats = OmoriStats.forLevel(omoriLevel);
        float meant = share * (float) stats.heart();
        float defense = (float) OmoriArmor.uncappedArmor(omori);
        return throughDefense ? meant : through(meant, (float) stats.defense(), defense);
    }

    /**
     * What a hit meant to take {@code meant} through {@code its} DEFENSE takes through {@code defense}. OMORI's formula (ATTACK x
     * 2 - DEFENSE) takes off all there is between the two: nothing to a hard hit, but nearly all of a weak one's (a small
     * spider's 10 were 1 four levels on; the user, 2026-12-24: "mirar porque hay una diferencia tan fuerte de daño por tan solo
     * 4 niveles"). So never more of a change than how many times one DEFENSE is the other: the gentler of the two.
     */
    public static float through(float meant, float its, float defense) {
        float formula = meant + its - defense, times = meant * its / Math.max(1, defense);
        return Math.max(1, defense > its ? Math.max(formula, times) : Math.min(formula, times));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return hurtTarget(target, damageTo(target));
    }

    /** A melee hit on {@code target} of that much (its attack's knockback, enchantments, sounds as a mob's). */
    protected boolean hurtTarget(Entity target, float damage) {
        AttributeInstance attack = getAttribute(Attributes.ATTACK_DAMAGE);
        double was = attack.getBaseValue();
        attack.setBaseValue(damage);
        try {
            return super.doHurtTarget(target);
        } finally {
            attack.setBaseValue(was);
        }
    }

    /**
     * Whether "Mari?" stays by an OMORI fighting it in the Vast Forest, rather than fading away with her glitch until it is
     * over (headspace/MariFade): only for the least of them (LOST SPROUT MOLES, the common SOMETHINGS).
     */
    public boolean mariStays() {
        return false;
    }

    /** Whether beaten it gives nothing at all: no CLAMS, no EXP (brought by another foe: SOMETHING IN THE WALLS' spiders). */
    public boolean givesNothing() {
        return false;
    }

    /** The share of its OMORI enemy's EXP and CLAMS it gives (a dust slime's pieces, less). */
    protected float rewardShare() {
        return 1;
    }

    /** How many times what it gives (its CLAMS and EXP) it gives. */
    public int rewardTimes() {
        return rewardTimes;
    }

    public void setRewardTimes(int times) {
        rewardTimes = Math.max(1, times);
    }

    @Override
    protected int getBaseExperienceReward() {
        return super.getBaseExperienceReward() * rewardTimes;
    }

    /** OMORI EXP it gives, beaten (as its enemy gave them with its emotion; a share of it: rounded up or down by chance). */
    public int expGiven() {
        return byChance(foeKind().gives(EmotionUtil.get(this), omoriLevel)[0] * rewardShare());
    }

    /** CLAMS it gives, beaten, besides what any foe gives (ClamsUtil). */
    public int clamsGiven() {
        return byChance(foeKind().gives(EmotionUtil.get(this), omoriLevel)[1] * rewardShare());
    }

    private int byChance(float amount) {
        int whole = (int) amount;
        return whole + (random.nextFloat() < amount - whole ? 1 : 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("OmoriLevel", omoriLevel);
        if (rewardTimes != 1) {
            tag.putInt("RewardTimes", rewardTimes);
        }
        if (heartTimes != 1) {
            tag.putFloat("HeartTimes", heartTimes);
        }
        if (shareMost > 0) {
            tag.putFloat("ShareMost", shareMost);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // (Before its level: its HEART from both.)
        if (tag.contains("HeartTimes")) {
            heartTimes = Math.max(0.01F, tag.getFloat("HeartTimes"));
        }
        if (tag.contains("ShareMost")) {
            shareMost = tag.getFloat("ShareMost");
        }
        if (tag.getInt("OmoriLevel") > 0) {
            setOmoriLevel(tag.getInt("OmoriLevel"));
        }
        if (tag.contains("RewardTimes")) {
            setRewardTimes(tag.getInt("RewardTimes"));
        }
    }

    // ---------------------------------------------------------------- tougher, softer

    /** How many times the HEART of its level it has (1: its kind's); the most HEART one of its hits may take (-1: as it is). */
    private float heartTimes = 1, shareMost = -1;

    /** That many times the HEART of its level (hurt staying as hurt). */
    public void setHeartTimes(float times) {
        heartTimes = Math.max(0.01F, times);
        applyLevel();
    }

    public float heartTimes() {
        return heartTimes;
    }

    /**
     * None of its hits (its skills' too) taking more than that share of HEART: of an OMORI of its level, and, whatever
     * it hits, of what it has at most ({@link #capHit}).
     */
    public void setShareMost(float most) {
        shareMost = most;
        applyLevel();
    }

    public float shareMost() {
        return shareMost;
    }

    /** A share of HEART, no more than its most. */
    protected float capped(float share) {
        return shareMost > 0 ? Math.min(share, shareMost) : share;
    }

    /**
     * Whatever made it more (its target's emotion, a critical, chance): one of its hits takes no more than its most of
     * HEART (something/ForestSomethings hears it, last).
     */
    public static void capHit(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (event.getSource().getEntity() instanceof OmoriFoe foe && foe.shareMost > 0) {
            float most = event.getEntity().getMaxHealth() * foe.shareMost;
            if (event.getNewDamage() > most) {
                event.setNewDamage(most);
            }
        }
    }
}
