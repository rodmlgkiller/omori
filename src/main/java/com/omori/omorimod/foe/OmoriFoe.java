package com.omori.omorimod.foe;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Others;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.item.ShinyKnifeItem;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.stats.AsItComes;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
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
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * One of OMORI's enemies loose in the world (the glitches, the SOMETHINGS): of an OMORI level, as tough and hitting as
 * hard as that OMORI's stats say for its kind (FoeKind): its stats as they come, whatever the config makes of them
 * (stats/AsItComes: it is as hard to an OMORI of each level whatever its tables). Like OMORI's enemies it comes NEUTRAL,
 * HAPPY, SAD or ANGRY. It goes after everyone and everything alive but "Mari?" and OMORI's other enemies; beaten by an
 * OMORI it also gives what its enemy gave (ClamsUtil).
 */
public abstract class OmoriFoe extends Monster implements FoeRules.Ruled {

    private static final Emotion[] EMOTIONS = {Emotion.NEUTRAL, Emotion.NEUTRAL, Emotion.HAPPY, Emotion.SAD, Emotion.ANGRY};

    /** The OMORI level it is an enemy for (0: not given yet). */
    private int omoriLevel;
    /** One of its hits on an OMORI. */
    private float omoriDamage;
    /** Its HEART over its Minecraft health: more than a mob can have (see {@link #setHeart}). */
    private float heartScale = 1;
    /**
     * How many times what it gives, beaten, it gives (CLAMS, EXP: ClamsUtil; Minecraft's too): more for one met on its own
     * (glitch/TutorialMoles).
     */
    private int rewardTimes = 1;
    /** What the settings make of its speed and its sight. */
    private static final ResourceLocation AS_SET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "foes_as_set");
    /** The players no OMORI who have hurt it (foe/book/Others#DEFENDS). */
    private final Set<UUID> provokedBy = new HashSet<>();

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
        targetSelector.addGoal(1, new HurtByTargetGoal(this, OmoriFoe.class, MariEntity.class) {
            /** (Those about it who come: that one has hurt them too.) */
            @Override
            protected void alertOther(Mob other, LivingEntity by) {
                if (other instanceof OmoriFoe foe) {
                    if (foe.ignores(by)) {
                        return;
                    }
                    foe.provoked(by);
                }
                super.alertOther(other, by);
            }
        }.setAlertOthers());
        targetSelector.addGoal(2, new SeekGoal<>(Player.class));
        targetSelector.addGoal(3, new SeekGoal<>(LivingEntity.class));
    }

    /** After the nearest of those it goes after by itself, as far off as it sees. */
    private final class SeekGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {

        SeekGoal(Class<T> whom) {
            super(OmoriFoe.this, whom, 10, true, false, one -> prey(one) && after(one));
        }

        @Override
        protected void findTarget() {
            // (As far as its kind sees, as Minecraft's own goal has it: not the little more or less that each one is given.)
            double far = getAttributeBaseValue(Attributes.FOLLOW_RANGE) * rules().times(FoeStat.SIGHT);
            if (far <= 0) {
                // (Seeing nobody: for Minecraft, none is however far.)
                target = null;
                return;
            }
            targetConditions.range(far);
            super.findTarget();
        }
    }

    // ---------------------------------------------------------------- what the settings make of it (omori-foes.toml)

    /** What is set of its kind (foe/book/FoeRules); nothing set: all of it as it comes. */
    public FoeRules rules() {
        return FoeRules.of(foeKind());
    }

    /** Something of it was changed while it is there. */
    @Override
    public void rulesChanged() {
        applyLevel();
        // (A mob on the ground goes as fast as the square of it: Mob#setSpeed is both how hard it pushes and how hard it is pushed.)
        asSet(Attributes.MOVEMENT_SPEED, Math.sqrt(rules().times(FoeStat.SPEED)));
        asSet(Attributes.FOLLOW_RANGE, rules().times(FoeStat.SIGHT));
        if (getTarget() != null && !canAttack(getTarget())) {
            setTarget(null);
        }
    }

    private void asSet(Holder<Attribute> attribute, double times) {
        AttributeInstance its = getAttribute(attribute);
        if (its == null) {
            return;
        }
        its.removeModifier(AS_SET);
        if (times != 1) {
            its.addTransientModifier(new AttributeModifier(AS_SET, times - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) {
            rulesChanged();
        }
    }

    /** How it is with that one, as the settings say: with an OMORI, always after it. */
    private Others with(LivingEntity one) {
        return JuiceUtil.isOmori(one) ? Others.ATTACKS : one instanceof Player ? rules().others() : rules().creatures();
    }

    /** Whether it goes after that one by itself: whoever is no OMORI, perhaps only once they have hurt it, or never. */
    public boolean after(LivingEntity one) {
        return switch (with(one)) {
            case ATTACKS -> true;
            case DEFENDS -> provokedBy.contains(one.getUUID());
            case IGNORES -> false;
        };
    }

    /** Whether it never has anything to do with that one, whatever they do. */
    public boolean ignores(LivingEntity one) {
        return with(one) == Others.IGNORES;
    }

    /** Whether nothing of its is for that one: one it ignores, or who has not hurt it and is not to be gone after before. */
    public boolean spares(LivingEntity one) {
        return !after(one);
    }

    /** Whether a blow of its all round it, or whatever it throws, is for that one. */
    public boolean strikes(LivingEntity one) {
        return prey(one) && !spares(one);
    }

    /** That one has hurt it. */
    public void provoked(LivingEntity by) {
        provokedBy.add(by.getUUID());
    }

    /** What is left of a hit of that one's (null: nobody's) once what it does not feel of it is taken off. */
    public float felt(@Nullable Entity by) {
        return (1 - rules().times(FoeStat.DEFENSE)) * (by instanceof Player player && !JuiceUtil.isOmori(player) ? rules().times(FoeStat.OTHERS_HITS) : 1);
    }

    /** A blow of its that is not reckoned by {@link #damageTo}, as the settings say. */
    public float asSet(Entity target, float damage) {
        return damage * rules().times(FoeStat.DAMAGE) * (target instanceof Player player && !JuiceUtil.isOmori(player) ? rules().times(FoeStat.OTHERS_DAMAGE) : 1);
    }

    /** Its health as it comes, whatever the settings make of its HEART: what its CLAMS are reckoned by (ClamsUtil#worth). */
    public float healthAsItComes() {
        return Math.min((float) getAttribute(Attributes.MAX_HEALTH).getAttribute().value().sanitizeValue(Double.MAX_VALUE),
                getMaxHealth() * heartScale / rules().times(FoeStat.HEART));
    }

    protected abstract void addAttackGoals();

    protected void addIdleGoals() {
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return strikes(target) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return entity instanceof OmoriFoe || super.isAlliedTo(entity);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        Emotion emotion = rules().emotion() == null ? spawnEmotion() : rules().emotion();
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
        return rules().level(FoePlace.EGG, random);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && omoriLevel == 0) {
            // (Summoned as it was saved, with no level: one of its kind's.)
            setOmoriLevel(randomLevel());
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

    /** Of that OMORI level: its HEART and hits from that level's stats (OmoriStatsConfig's tables as they come). */
    public void setOmoriLevel(int level) {
        omoriLevel = Mth.clamp(level, OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL);
        applyLevel();
    }

    /** OMORI's hit at a level's stats: its fist and SHINY KNIFE, and ATTACK / 10 (OmoriStatsApplier). */
    public static float omoriHit(OmoriStats stats) {
        return (float) (1 + ShinyKnifeItem.ATTACK_DAMAGE_BONUS + stats.attack() / 10);
    }

    /**
     * Its stats for its level: as much HEART as that OMORI's hits ({@link FoeKind#hits}) take away, and hits that take that
     * OMORI's {@link FoeKind#share} of HEART after its DEFENSE; all of it with the tables as they come, whatever the config
     * says: an OMORI with others is as strong against it as with those (stats/AsItComes). Again on each load. Hurt, it stays
     * as hurt.
     */
    protected void applyLevel() {
        if (omoriLevel == 0) {
            return;
        }
        OmoriStats stats = OmoriStats.defaultsForLevel(omoriLevel);
        setHeart(hits() * omoriHit(stats) * heartTimes * rules().times(FoeStat.HEART));
        omoriDamage = capped(share() * rules().basicPower()) * stats.heart() * rules().times(FoeStat.DAMAGE);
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
        return damageTo(target, share() * rules().basicPower());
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
        if (share <= 0) {
            // (Set to take nothing: not the least an OMORI is hit for.)
            return 0;
        }
        share = capped(share);
        if (target instanceof LivingEntity living && JuiceUtil.isOmori(living) && omoriLevel > 0) {
            return asSet(target, omoriHitOn(living, share, throughDefense));
        }
        return asSet(target, minecraftDamage() * share / Math.max(0.01F, share()));
    }

    /**
     * Its hit on {@code omori}: {@code share} of HEART from a NEUTRAL OMORI of its level; on this OMORI, more or less as its
     * DEFENSE as it is now (its level's, its charm's, its emotion's) is under or over that one's: {@link #through}, never
     * less than 1 ({@code throughDefense}: that share whatever its DEFENSE). All of it with the tables as they come, and the
     * same share then of the HEART this one has (stats/AsItComes). That is what it takes: OMORI's armor
     * curve leaves the foes' hits on OMORI alone (OmoriArmor#formulaHit), so emotional advantage and the variance
     * (OmoriCombat) scale what it takes, as in OMORI.
     */
    private float omoriHitOn(LivingEntity omori, float share, boolean throughDefense) {
        OmoriStats stats = OmoriStats.defaultsForLevel(omoriLevel);
        float meant = share * stats.heart();
        return (throughDefense ? meant : through(meant, (float) stats.defense(), (float) AsItComes.defense(omori))) * AsItComes.heartTimes(omori);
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

    /** (To an OMORI, EXP of theirs as any, each point of it: as their EXP is set.) */
    @Override
    protected int getBaseExperienceReward() {
        float times = rules().times(lastHurtByPlayer != null && JuiceUtil.isOmori(lastHurtByPlayer) ? FoeStat.EXP : FoeStat.OTHERS_XP);
        int comes = super.getBaseExperienceReward() * rewardTimes;
        return times == 1 ? comes : Math.round(comes * times);
    }

    /** OMORI EXP it gives, beaten (as its enemy gave them with its emotion; a share of it: rounded up or down by chance). */
    public int expGiven() {
        return byChance(foeKind().gives(EmotionUtil.get(this), omoriLevel)[0] * rewardShare() * rules().times(FoeStat.EXP));
    }

    /** CLAMS it gives, beaten, besides what any foe gives (ClamsUtil). */
    public int clamsGiven() {
        return byChance(foeKind().gives(EmotionUtil.get(this), omoriLevel)[1] * rewardShare() * rules().times(FoeStat.CLAMS));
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
            float most = foe.asSet(event.getEntity(), event.getEntity().getMaxHealth() * foe.shareMost);
            if (event.getNewDamage() > most) {
                event.setNewDamage(most);
            }
        }
    }
}
