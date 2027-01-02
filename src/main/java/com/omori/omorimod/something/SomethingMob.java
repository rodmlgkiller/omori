package com.omori.omorimod.something;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.SomethingSheets;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * A SOMETHING (SomethingKind), as in OMORI: on its turn (every 3 seconds, near enough to whoever it is after and
 * seeing them) it does what its AI would, with OMORI's animation and sounds, striking on the animation's frame. The fears
 * are bosses: their bar over the screen of whoever is near, unmoved by hits; SOMETHING IN THE WALLS brings BABY SPIDERS
 * about it.
 */
public class SomethingMob extends OmoriFoe {

    private final SomethingKind kind;
    private int turnIn = SomethingKind.TURN_TICKS / 2;
    /** Hits on it that miss (SALLI's DODGE). */
    private int dodges;

    private record Pending(int at, Runnable action) {
    }

    private final List<Pending> pending = new ArrayList<>();
    /** Cobwebs it spun, and when they go. */
    private final List<BlockPos> webs = new ArrayList<>();
    private int websGoAt;
    @Nullable
    private final ServerBossEvent bossBar;
    /** Whether its bar shows (not while it shows itself, FearArena). */
    private boolean revealed = true;

    public SomethingMob(EntityType<? extends SomethingMob> type, Level level, SomethingKind kind) {
        super(type, level);
        this.kind = kind;
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kind.speed);
        if (kind.fear()) {
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        }
        xpReward = kind.fear() ? 60 : kind == SomethingKind.BABY_SPIDER ? 3 : 20;
        bossBar = kind.fear() && !level.isClientSide ? new ServerBossEvent(getDisplayName(), BAR_COLOR, BAR_OVERLAY) : null;
        if (kind == SomethingKind.SOMETHING_IN_THE_WATER) {
            // At home in the water: it sinks and goes along the bottom, never swimming up (nor drowning: none of them do,
            // tag can_breathe_under_water).
            goalSelector.removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.FloatGoal);
            getNavigation().setCanFloat(false);
        }
    }

    // ---------------------------------------------------------------- SOMETHING IN THE WATER, in its well

    /**
     * Whether it is in its well (the fear of drowning's arena, FearArena): there it stays where it is put (at the bottom
     * of the water, against the wall facing the way in), facing the way in rather than whoever looks at it, its turns
     * reaching anyone in the well; and the drawings of the stages it has been through stay over it (stacked()).
     */
    public boolean inItsWell() {
        return kind == SomethingKind.SOMETHING_IN_THE_WATER && com.omori.omorimod.fear.FearArena.inWell(this);
    }

    /** How many of its drawings are stacked (its HEART's thirds gone, plus one) in its well; elsewhere 1. */
    public int stacked() {
        if (!inItsWell()) {
            return 1;
        }
        float left = getMaxHealth() > 0 ? getHealth() / getMaxHealth() : 1;
        return left > 2 / 3F ? 1 : left > 1 / 3F ? 2 : 3;
    }

    /** (Its body as tall as its stacked drawings.) */
    private int stackedWas = 1;

    @Override
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        net.minecraft.world.entity.EntityDimensions base = super.getDefaultDimensions(pose);
        int stacked = stacked();
        return stacked == 1 ? base : net.minecraft.world.entity.EntityDimensions.scalable(base.width(), base.height() * stacked);
    }

    /** Whether {@code target} is down in the well with it. */
    private boolean inWellWithIt(LivingEntity target) {
        return target.level() == level() && com.omori.omorimod.fear.FearArena.inWell(target);
    }

    /**
     * A fear's boss bar: drawn as OMORI's red HP bar under its name (client FearBossBars), known by this colour and these
     * notches.
     */
    private static final BossEvent.BossBarColor BAR_COLOR = BossEvent.BossBarColor.PURPLE;
    private static final BossEvent.BossBarOverlay BAR_OVERLAY = BossEvent.BossBarOverlay.NOTCHED_12;
    /** How near a player must be to see a fear's bar (blocks). */
    private static final double BAR_RANGE = 48;

    public static boolean isFearBar(BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay) {
        return color == BAR_COLOR && overlay == BAR_OVERLAY;
    }

    /**
     * SOMETHING's own HEART and DEFENSE, whatever its level and OMORI's table (its DEFENSE as OMORI's: no cap, 95% of
     * each hit at most).
     */
    public static final int SOMETHING_HEART = 143, SOMETHING_DEFENSE = 143;
    /** How long DRAG DOWN and WHIRLPOOL leave their targets drowning (ModEffects.DROWNING). */
    public static final int DRAGGED_TICKS = 10 * 20, WHIRLED_TICKS = 4 * 20;
    /** How long ENGULF leaves its target in the dark, SPIN WEB its cobwebs, SPEED UP SALLI running. */
    public static final int ENGULFED_TICKS = 4 * 20, WEBS_TICKS = 10 * 20, FASTER_TICKS = 10 * 20;
    /** SOMETHING IN THE WALLS out of its room: so many BABY SPIDERS every so long (ticks), while there are fewer than so many about. */
    private static final int CALLS = 2, CALLS_EVERY = 300, CALLS_UNDER = 4;
    /** A blow that takes anything (/kill, the void): even SOMETHING then. */
    private boolean mortalBlow;

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1);
    }

    public SomethingKind kind() {
        return kind;
    }

    @Override
    public FoeKind foeKind() {
        return kind;
    }

    /** The SOMETHINGS feel nothing (EmotionUtil#canFeel): they come NEUTRAL and stay so. */
    @Override
    protected Emotion spawnEmotion() {
        return Emotion.NEUTRAL;
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new TurnGoal());
    }

    @Override
    protected void addIdleGoals() {
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.6));
    }

    // ---------------------------------------------------------------- its turns

    /** Towards whoever it is after until it is near enough and sees them; then a turn every TURN_TICKS. */
    private final class TurnGoal extends Goal {
        TurnGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public void start() {
            setAggressive(true);
        }

        @Override
        public void stop() {
            setAggressive(false);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            // (In its well it goes nowhere: it stays where it is, reaching all of it.)
            boolean stays = inItsWell(), near = near(target, 0), sees = stays || getSensing().hasLineOfSight(target);
            if (!stays && (!near || !sees)) {
                getNavigation().moveTo(target, 1.0);
            } else {
                getNavigation().stop();
            }
            getLookControl().setLookAt(target, 30, 30);
            if (--turnIn <= 0 && near && sees) {
                turnIn = takeTurn(target);
            }
        }
    }

    /** What it does on a turn, and how long till its next (ticks). */
    public record Turn(SomethingSkill does, int next) {
    }

    private int takeTurn(LivingEntity target) {
        Turn turn = nextTurn();
        act(turn.does(), target);
        return turn.next();
    }

    /**
     * What it does on its next turn: one of the things it does, each as often as its AI picks it (SomethingKind#chanceOf), or as
     * the settings say (foe/book/SomethingSheets), or nothing. Another turn sooner, if it is to do more than it has turns for.
     */
    public Turn nextTurn() {
        int turn = rules().wait(SomethingKind.TURN_TICKS);
        List<SomethingSkill> does = kind.does();
        double[] often = new double[does.size()];
        double all = 0;
        for (int i = 0; i < often.length; i++) {
            FoeSkill its = SomethingSheets.of(kind, does.get(i));
            if (rules().may(its)) {
                // (Its chance each so many ticks; with its wait so many times as long, as many times fewer.)
                often[i] = kind.chanceOf(does.get(i)) * turn / (double) SomethingKind.TURN_TICKS * LONG / rules().wait(its, LONG);
                all += often[i];
            }
        }
        SomethingSkill picked = kind.idle();
        double at = random.nextDouble() * Math.max(1, all);
        for (int i = 0; i < often.length; i++) {
            at -= often[i];
            if (at < 0) {
                picked = does.get(i);
                break;
            }
        }
        return new Turn(picked, all > 1 ? Math.max(1, (int) Math.round(turn / all)) : turn);
    }

    /** (So long a wait that what the settings make of it is not rounded.) */
    private static final int LONG = 10_000;

    /** Whether {@code target} is within its reach (and {@code more} blocks), edge to edge (in its well: anywhere in it). */
    private boolean near(LivingEntity target, float more) {
        if (inItsWell()) {
            return inWellWithIt(target);
        }
        double gap = Math.sqrt(distanceToSqr(target)) - getBbWidth() / 2 - target.getBbWidth() / 2;
        return gap <= kind.reach + more;
    }

    /** A turn: its animation and sounds now, what it does on the animation's striking frame (that frame sooner or later, as the settings say). */
    public void act(SomethingSkill skill, LivingEntity target) {
        boolean attack = skill == SomethingSkill.ATTACK;
        int animation = attack ? kind.attackAnimation : skill.animation;
        Object[] sounds = attack ? attackSounds(kind.attackAnimation) : skill.sounds;
        FoeSkill its = SomethingSheets.of(kind, skill);
        int comes = kind.strikesAt(skill), set = its == null ? comes : rules().warning(its, comes);
        LivingEntity on = switch (skill) {
            case DEFENCE_UP, SPEED_UP, DODGE -> this;
            default -> target;
        };
        if (animation >= 0) {
            showAnimation(on, animation, comes, set);
        }
        for (int i = 0; i + 1 < sounds.length; i += 2) {
            String name = (String) sounds[i + 1];
            later(when(SomethingSkill.ticks((Integer) sounds[i]), comes, set), () -> playSe(name));
        }
        later(set, () -> perform(skill, target));
    }

    /** When what comes at its tick {@code at} does, its blow at {@code set} and not at {@code comes} (what foe/book/Pace#age is the other way round). */
    private static int when(int at, int comes, int set) {
        return comes == set ? at : at >= comes ? at - comes + set : Math.round(at * set / (float) comes);
    }

    /** What a blow of that takes: a share of HEART (SomethingKind#shareOf), as the settings say. */
    private float share(SomethingSkill skill) {
        FoeSkill its = SomethingSheets.of(kind, skill);
        return its == null ? kind.shareOf(skill) : rules().share(its) * bites;
    }

    /** How long what that leaves lasts, as the settings say. */
    private int lasts(SomethingSkill skill, int ticks) {
        FoeSkill its = SomethingSheets.of(kind, skill);
        return its == null ? ticks : rules().lasts(its, ticks);
    }

    private void leave(LivingEntity on, Holder<MobEffect> effect, int ticks) {
        if (ticks > 0) {
            on.addEffect(new MobEffectInstance(effect, ticks), this);
        }
    }

    /** Its ATTACK's sounds (frame, name...), by its animation. */
    private static Object[] attackSounds(int animation) {
        return switch (animation) {
            case 140 -> new Object[]{0, "se_bs_scare3"};
            case 287 -> new Object[]{3, "ba_stab"};
            case 127 -> new Object[]{0, "gen_cut"};
            case 144 -> new Object[]{0, "se_bs_creature", 11, "se_bs_airbeam"};
            case 129 -> new Object[]{0, "ba_stab", 0, "ba_attack_something_2"};
            default -> new Object[0];
        };
    }

    private void perform(SomethingSkill skill, LivingEntity target) {
        if (!isAlive()) {
            return;
        }
        boolean there = target.isAlive() && !ignores(target) && near(target, 2);
        switch (skill) {
            case ATTACK, SLAM, CRUNCH -> {
                if (there) {
                    hit(target, share(skill));
                }
            }
            case ATTACK_TWICE -> {
                if (there) {
                    hit(target, share(skill));
                    later(8, () -> {
                        if (target.isAlive() && near(target, 2)) {
                            hit(target, share(skill));
                        }
                    });
                }
            }
            case SHOVE -> {
                // (ATTACK, as is: DEFENSE takes nothing from it.)
                if (there && hurtTarget(target, damageTo(target, share(skill), true))) {
                    target.knockback(2.5, getX() - target.getX(), getZ() - target.getZ());
                    target.hurtMarked = true;
                    EmotionUtil.setAndSync(target, Emotion.AFRAID);
                }
            }
            case SCREAM -> {
                // (ATTACK x 2, DEFENSE takes nothing from it.)
                if (there && target.hurt(damageSources().mobAttack(this), damageTo(target, share(skill), true))) {
                    EmotionUtil.setAndSync(target, Emotion.AFRAID);
                }
            }
            case ATTACK_ALL -> {
                for (LivingEntity each : around(kind.reach + 3)) {
                    each.hurt(damageSources().mobAttack(this), damageTo(each, share(skill)));
                }
            }
            case ENGULF -> {
                // (Of all the HEART whoever it is can have, and not of an OMORI's of its level.)
                if (there && trueHit(target, asSet(target, target.getMaxHealth() * share(skill)))) {
                    leave(target, MobEffects.DARKNESS, lasts(skill, ENGULFED_TICKS));
                }
            }
            case WATER_ATTACK -> {
                if (there) {
                    trueHit(target, damageTo(target, share(skill), true));
                }
            }
            case DRAG_DOWN -> {
                if (there && trueHit(target, damageTo(target, share(skill), true))) {
                    pull(target, 0.8);
                    if (!inItsWell()) {
                        // Dragged under: half its breath gone, and drowning for real for a while (OMORI too, see Breath).
                        // (In its well the fight takes the breath itself, FearArena.)
                        target.setAirSupply(Math.max(0, target.getAirSupply() - 150));
                        leave(target, ModEffects.DROWNING, lasts(skill, DRAGGED_TICKS));
                    }
                    StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, this, true, lasts(skill, StatDowns.TICKS));
                }
            }
            case WHIRLPOOL -> {
                boolean first = true;
                for (LivingEntity each : around(8)) {
                    if (trueHit(each, damageTo(each, share(skill), true))) {
                        pull(each, 0.6);
                        if (!inItsWell()) {
                            leave(each, ModEffects.DROWNING, lasts(skill, WHIRLED_TICKS));
                        }
                        StatDowns.lower(each, ModEffects.SPEED_DOWN, 1, this, first, lasts(skill, StatDowns.TICKS));
                        first = false;
                    }
                }
            }
            case REDUCE_ATTACK_ALL -> {
                boolean first = true;
                for (LivingEntity each : around(10)) {
                    StatDowns.lower(each, ModEffects.ATTACK_DOWN, 1, this, first, lasts(skill, StatDowns.TICKS));
                    first = false;
                }
            }
            case DEFENCE_UP -> {
                StatDowns.raise(this, ModEffects.DEFENSE_UP, 1, lasts(skill, StatDowns.TICKS));
                // "The fear grows larger."
                getAttribute(Attributes.SCALE).setBaseValue(Math.min(1.4, getAttributeBaseValue(Attributes.SCALE) + 0.08));
            }
            case SPIN_WEB -> {
                if (target.isAlive() && !ignores(target)) {
                    StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, this, true, lasts(skill, StatDowns.TICKS));
                    spinWebs(target, lasts(skill, WEBS_TICKS));
                }
            }
            case SPEED_UP -> {
                StatDowns.raise(this, ModEffects.SPEED_UP, 1, lasts(skill, StatDowns.TICKS));
                if (lasts(skill, FASTER_TICKS) > 0) {
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, lasts(skill, FASTER_TICKS), 1));
                }
            }
            case DODGE -> {
                FoeSkill its = SomethingSheets.of(kind, skill);
                dodges = its == null ? 1 : rules().many(its);
            }
            case SAD_EYES -> {
                if (there) {
                    StatDowns.lower(target, ModEffects.ATTACK_DOWN, 1, this, true, lasts(skill, StatDowns.TICKS));
                }
            }
            case MELODY -> {
                if (there) {
                    EmotionUtil.setAndSync(target, stronger(EmotionUtil.get(target), Emotion.HAPPY, Emotion.ECSTATIC, Emotion.MANIC));
                }
            }
            default -> {
            }
        }
    }

    /** A hit taking {@code share} of HEART (of an OMORI of its level), as a mob's melee hit. */
    private boolean hit(LivingEntity target, float share) {
        return hurtTarget(target, damageTo(target, share));
    }

    /**
     * SOMETHING IN THE WALLS come down on {@code target} unseen (its room, fear/FearArena): its ATTACK, but taking
     * {@code share} of HEART, much more than its others.
     */
    public void ambush(LivingEntity target, float share) {
        showAnimation(target, kind.attackAnimation);
        playSe("ba_stab");
        target.invulnerableTime = 0;
        hit(target, share);
    }

    /** Its turn under way left undone (it goes off elsewhere: up into the dark, fear/FearArena); the next a whole turn on. */
    public void dropTurn() {
        pending.clear();
        turnIn = SomethingKind.TURN_TICKS;
    }

    /** How far up SOMETHING IN THE WALLS' cord goes in its room, from its drawing's top (into the dark, out of sight). */
    public static final float CORD_UP = 48;

    /** Whether it hangs on its long cord: SOMETHING IN THE WALLS in its room (fear/FearArena). */
    public boolean onItsCord() {
        return kind == SomethingKind.SOMETHING_IN_THE_WALLS && com.omori.omorimod.fear.FearArena.inRoom(this);
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        net.minecraft.world.phys.AABB box = super.getBoundingBoxForCulling();
        // (Its cord seen going up even when it is not.)
        return onItsCord() ? box.expandTowards(0, CORD_UP, 0) : box;
    }

    /** Brought by another (SOMETHING IN THE WALLS' BABY SPIDERS; BLACK SPACE's weak ones): beaten, it gives nothing (no CLAMS, no EXP). */
    private boolean summoned;

    public void markSummoned() {
        summoned = true;
        xpReward = 0;
    }

    /**
     * Called up in STRANGER's fight (stranger/StrangerCall): summoned, and after nobody of its own accord (not STRANGER,
     * a player too, nor its LITTLE ONES): after whom that fight says.
     */
    public void calledByStranger() {
        markSummoned();
        targetSelector.removeAllGoals(goal -> true);
    }

    @Override
    public boolean givesNothing() {
        return summoned;
    }

    /** One of those SOMETHING IN THE WALLS brings: how many times what its bites take they do (as the settings say of its bringing them). */
    private float bites = 1;

    /** Brought by {@code walls} (out of the walls about it; out of the dark of its room, fear/FearArena): of its level. It gives nothing. */
    public void broughtBy(SomethingMob walls) {
        bites = walls.rules().power(SomethingSheets.WALLS_SPIDERS);
        setOmoriLevel(SomethingSheets.brought(walls.omoriLevel()));
        markSummoned();
    }

    /** What it gives beaten, if not what its kind gives (PYREFLY FOREST's common ones: ForestSomethings); -1: its kind's. */
    private int givesExp = -1, givesClams = -1;

    public void setGives(int exp, int clams) {
        givesExp = exp;
        givesClams = clams;
    }

    @Override
    public int expGiven() {
        return givesExp >= 0 ? rules().exp(givesExp) : super.expGiven();
    }

    @Override
    public int clamsGiven() {
        return givesClams >= 0 ? rules().clams(givesClams) : super.clamsGiven();
    }

    /** "Mari?" stays by an OMORI fighting the common ones (the six "???"). */
    @Override
    public boolean mariStays() {
        return kind.common();
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Summoned", summoned);
        if (bites != 1) {
            tag.putFloat("Bites", bites);
        }
        if (givesExp >= 0) {
            tag.putInt("GivesExp", givesExp);
            tag.putInt("GivesClams", givesClams);
        }
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Summoned")) {
            markSummoned();
        }
        bites = tag.contains("Bites") ? tag.getFloat("Bites") : 1;
        if (tag.contains("GivesExp")) {
            setGives(tag.getInt("GivesExp"), tag.getInt("GivesClams"));
        }
    }

    /** The BABY SPIDERS drop out of the dark unhurt (as from SOMETHING IN THE WALLS' room's, FearArena). */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return kind != SomethingKind.BABY_SPIDER && super.causeFallDamage(distance, multiplier, source);
    }

    /** A hit of so much, through any DEFENSE (OMORI's skills on HP: ENGULF, the water's). */
    private boolean trueHit(LivingEntity target, float amount) {
        return amount > 0 && target.hurt(damageSources().indirectMagic(this, this), amount);
    }

    private void pull(LivingEntity target, double strength) {
        Vec3 towards = position().subtract(target.position()).normalize().scale(strength);
        target.push(towards.x, 0.15, towards.z);
        target.hurtMarked = true;
    }

    /** Everyone it would go after within {@code range} blocks (in its well: everyone in it). */
    private List<LivingEntity> around(float range) {
        if (inItsWell()) {
            int span = 2 * com.omori.omorimod.fear.FearArena.WELL_HALF + 2;
            return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(span, 100, span),
                    e -> e != this && OmoriFoe.prey(e) && canAttack(e) && inWellWithIt(e));
        }
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), e -> e != this && OmoriFoe.prey(e) && canAttack(e));
    }

    /** One tier more of an emotion family: NEUTRAL (or another) to its first, then on to its strongest. */
    private static Emotion stronger(Emotion now, Emotion first, Emotion second, Emotion third) {
        return now == first ? second : now == second || now == third ? third : first;
    }

    /** Cobwebs about the target's feet (in air only), gone after so long (ticks; 10 seconds as it comes). */
    private void spinWebs(LivingEntity target, int ticks) {
        BlockPos at = target.blockPosition();
        for (int i = 0; i < 8 && webs.size() < 12 && ticks > 0; i++) {
            BlockPos p = at.offset(random.nextInt(3) - 1, random.nextInt(2), random.nextInt(3) - 1);
            if (level().getBlockState(p).isAir()) {
                level().setBlockAndUpdate(p, Blocks.COBWEB.defaultBlockState());
                webs.add(p);
            }
        }
        websGoAt = tickCount + ticks;
    }

    private void clearWebs() {
        for (BlockPos p : webs) {
            if (level().getBlockState(p).is(Blocks.COBWEB)) {
                level().removeBlock(p, false);
            }
        }
        webs.clear();
    }

    private void showAnimation(LivingEntity on, int animation) {
        showAnimation(on, animation, 0, 0);
    }

    /** ...its blow's frame, that comes at its tick {@code comes}, seen at {@code set} (client SkillAnimations#paced). */
    private void showAnimation(LivingEntity on, int animation, int comes, int set) {
        if (!(level() instanceof ServerLevel)) {
            return;
        }
        // (Played on whom it is on: whoever sees them sees it.)
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(on, new SkillAnimationPayload(getId(), on.getId(),
                "something:" + animation + (comes == set ? "" : ":" + comes + ":" + set), 0));
    }

    private void playSe(String name) {
        level().playSound(null, getX(), getY(), getZ(), se(name), getSoundSource(), 1.5F, 1);
    }

    static SoundEvent se(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "something.se." + name));
    }

    private void later(int ticks, Runnable action) {
        pending.add(new Pending(tickCount + ticks, action));
    }

    // ---------------------------------------------------------------- every tick

    @Override
    public void tick() {
        super.tick();
        int stacked = stacked();
        if (stacked != stackedWas) {
            // (A stage on in its well: its next drawing under the others, its body taller.)
            stackedWas = stacked;
            refreshDimensions();
        }
        if (level().isClientSide) {
            return;
        }
        if (!pending.isEmpty()) {
            List<Pending> due = pending.stream().filter(p -> p.at <= tickCount).toList();
            pending.removeAll(due);
            due.forEach(p -> p.action.run());
        }
        if (tickCount % 20 == 0 && EmotionUtil.get(this) != Emotion.NEUTRAL) {
            // (One saved with an emotion, from before they felt nothing.)
            setData(com.omori.omorimod.ModAttachments.EMOTION, Emotion.NEUTRAL);
            EmotionUtil.sync(this);
        }
        if (!webs.isEmpty() && tickCount >= websGoAt) {
            clearWebs();
        }
        if (kind == SomethingKind.SOMETHING_IN_THE_WALLS && getTarget() != null && !onItsCord() && rules().may(SomethingSheets.WALLS_SPIDERS)) {
            // (In its room its spiders come down out of the dark instead, FearArena.)
            int every = rules().wait(SomethingSheets.WALLS_SPIDERS, CALLS_EVERY);
            if (tickCount % every == every / 2) {
                callSpiders();
            }
        }
        if (bossBar != null) {
            bossBar.setProgress(getHealth() / getMaxHealth());
            // Off the screen of whoever is no longer near: gone elsewhere (another world), away, logged out, or it dead.
            for (ServerPlayer player : List.copyOf(bossBar.getPlayers())) {
                if (!sees(player)) {
                    bossBar.removePlayer(player);
                }
            }
            if (tickCount % 10 == 0) {
                for (ServerPlayer player : ((ServerLevel) level()).players()) {
                    if (sees(player) && !bossBar.getPlayers().contains(player)) {
                        bossBar.addPlayer(player);
                    }
                }
            }
        }
    }

    /** Its bar shown (or not yet: its arena's fear still showing itself). */
    public void setRevealed(boolean revealed) {
        this.revealed = revealed;
    }

    public boolean revealed() {
        return revealed;
    }

    /** Whether {@code player} has its bar: alive, shown, both in the same world, near. */
    private boolean sees(ServerPlayer player) {
        return revealed && isAlive() && !isRemoved() && !player.isRemoved() && player.level() == level() && player.distanceToSqr(this) < BAR_RANGE * BAR_RANGE;
    }

    /** No longer followed by that player's game (gone elsewhere, too far, it unloaded or gone): its bar too. */
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bossBar != null) {
            bossBar.removePlayer(player);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (bossBar != null && !isAlive()) {
            bossBar.removeAllPlayers();
        }
    }

    // ---------------------------------------------------------------- SOMETHING, that never dies

    @Override
    protected void applyLevel() {
        super.applyLevel();
        if (kind == SomethingKind.SOMETHING) {
            setHeart(SOMETHING_HEART * rules().times(FoeStat.HEART));
            getAttribute(Attributes.ARMOR).setBaseValue(SOMETHING_DEFENSE);
        }
    }

    @Override
    public boolean omoriArmor() {
        return kind == SomethingKind.SOMETHING;
    }

    /** SOMETHING: never below its last HEART (but /kill, the void). */
    @Override
    public void setHealth(float health) {
        super.setHealth(kind == SomethingKind.SOMETHING && !mortalBlow ? Math.max(1, health) : health);
    }

    /** A pair of BABY SPIDERS out of the walls about it (at most four about); as many as the settings say. */
    private void callSpiders() {
        FoeRules rules = rules();
        if (!(level() instanceof ServerLevel level) || level.getEntitiesOfClass(SomethingMob.class, getBoundingBox().inflate(16),
                m -> m.kind == SomethingKind.BABY_SPIDER).size() >= rules.many(SomethingSheets.WALLS_SPIDERS, CALLS_UNDER)) {
            return;
        }
        for (int i = 0; i < rules.many(SomethingSheets.WALLS_SPIDERS, CALLS); i++) {
            SomethingMob spider = SomethingEntities.type(SomethingKind.BABY_SPIDER).create(level);
            if (spider == null) {
                continue;
            }
            spider.moveTo(getX() + random.nextGaussian() * 1.5, getY(), getZ() + random.nextGaussian() * 1.5, random.nextFloat() * 360, 0);
            spider.broughtBy(this);
            spider.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED, null);
            spider.setTarget(getTarget());
            level.addFreshEntity(spider);
        }
        playSe("se_bugs4");
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerable() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // (Untouchable, a fear showing itself or past a stage, fear/FearArena: even by a creative player.)
            return false;
        }
        if (dodges > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !level().isClientSide) {
            dodges--;
            Popups.showAround(this, Popup.MISS, 0);
            return false;
        }
        mortalBlow = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        try {
            return super.hurt(source, amount);
        } finally {
            mortalBlow = false;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            clearWebs();
            if (bossBar != null) {
                bossBar.removeAllPlayers();
            }
        }
        super.remove(reason);
    }

    @Override
    public boolean isPushable() {
        return !kind.fear() && super.isPushable();
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return se("ba_something_bite");
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.NEIGHBORS_SOMETHING_DISAPPEARS.get();
    }
}
