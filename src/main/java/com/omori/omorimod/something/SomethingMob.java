package com.omori.omorimod.something;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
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
        // SOMETHING IN THE WATER in its well is its walls: what is hit of it there (their ids following its own, as the
        // dragon's parts').
        parts = new WallPart[kind == SomethingKind.SOMETHING_IN_THE_WATER ? WALL_PARTS : 0];
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new WallPart(this);
        }
        if (parts.length > 0) {
            setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        }
    }

    // ---------------------------------------------------------------- SOMETHING IN THE WATER, all round its well

    /** How many parts of it go round the well, how wide and tall each, how far out of the wall. */
    private static final int WALL_PARTS = 28;
    private static final float PART_WIDTH = 3, PART_HEIGHT = 10, PART_OUT = 0.75F;
    private final WallPart[] parts;

    /**
     * Whether it is in its well (the fear of drowning's arena): no longer one thing swimming there but the well's walls
     * all round (client/something/InTheWaterWalls draws them, deeper ever further on), hit where they are (its parts, at
     * the depth of whoever is there), its turns reaching anyone in the well; itself, unseen in the middle.
     */
    public boolean wrapped() {
        return kind == SomethingKind.SOMETHING_IN_THE_WATER && com.omori.omorimod.fear.FearArena.inWell(this);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) {
            for (int i = 0; i < parts.length; i++) {
                parts[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return parts.length > 0;
    }

    @Override
    public net.neoforged.neoforge.entity.PartEntity<?>[] getParts() {
        return parts;
    }

    /** Its parts round the well's walls about its depth; elsewhere, all on it. */
    private void placeParts() {
        boolean wrapped = wrapped();
        for (int i = 0; i < parts.length; i++) {
            Vec3 at = wrapped ? com.omori.omorimod.fear.FearArena.wellWall((i + 0.5) * com.omori.omorimod.fear.FearArena.WELL_ROUND / parts.length, PART_OUT)
                    .add(0, getY() - PART_HEIGHT / 2, 0) : position();
            WallPart part = parts[i];
            part.xo = part.getX();
            part.yo = part.getY();
            part.zo = part.getZ();
            part.setPos(at.x, at.y, at.z);
        }
    }

    /** A part of SOMETHING IN THE WATER in the wall: hit, it is hit. */
    public static final class WallPart extends net.neoforged.neoforge.entity.PartEntity<SomethingMob> {
        private static final net.minecraft.world.entity.EntityDimensions SIZE = net.minecraft.world.entity.EntityDimensions.scalable(PART_WIDTH, PART_HEIGHT);

        WallPart(SomethingMob parent) {
            super(parent);
            refreshDimensions();
        }

        @Override
        protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        }

        @Override
        protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        }

        @Override
        protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        }

        @Override
        public boolean isPickable() {
            return getParent().wrapped() && getParent().isAlive();
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return !isInvulnerableTo(source) && getParent().isAlive() && getParent().hurt(source, amount);
        }

        @Override
        public boolean is(net.minecraft.world.entity.Entity entity) {
            return this == entity || getParent() == entity;
        }

        @Override
        public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
            return SIZE;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    /** Wrapped round its well, nothing of it in the middle to hit (its parts are). */
    @Override
    public boolean isPickable() {
        return !wrapped() && super.isPickable();
    }

    /** Whether {@code target} is down in the well with it (wrapped: all of it is near). */
    private boolean inWellWithIt(LivingEntity target) {
        return target.level() == level() && com.omori.omorimod.fear.FearArena.inWell(target);
    }

    /** The well's wall nearest to {@code target}, at its height. */
    private static Vec3 nearestWall(LivingEntity target) {
        double x0 = com.omori.omorimod.fear.FearArena.Arena.DROWNING.x - com.omori.omorimod.fear.FearArena.WELL_HALF;
        double x1 = x0 + com.omori.omorimod.fear.FearArena.WELL_SIDE, z0 = -com.omori.omorimod.fear.FearArena.WELL_HALF;
        double z1 = z0 + com.omori.omorimod.fear.FearArena.WELL_SIDE, x = target.getX(), z = target.getZ();
        double west = x - x0, east = x1 - x, north = z - z0, south = z1 - z, least = Math.min(Math.min(west, east), Math.min(north, south));
        return least == west ? new Vec3(x0, target.getY(), z) : least == east ? new Vec3(x1, target.getY(), z)
                : least == north ? new Vec3(x, target.getY(), z0) : new Vec3(x, target.getY(), z1);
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

    /** SOMETHING's own HEART and DEFENSE, whatever its level (its DEFENSE as OMORI's: no cap, 95% of each hit at most). */
    public static final int SOMETHING_HEART = 143, SOMETHING_DEFENSE = 143;
    /** How long DRAG DOWN and WHIRLPOOL leave their targets drowning (ModEffects.DROWNING). */
    static final int DRAGGED_TICKS = 10 * 20, WHIRLED_TICKS = 4 * 20;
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
            // (Wrapped round its well it goes nowhere: it is all round them.)
            boolean wrapped = wrapped(), near = near(target, 0), sees = wrapped || getSensing().hasLineOfSight(target);
            if (!wrapped && (!near || !sees)) {
                getNavigation().moveTo(target, 1.0);
            } else {
                getNavigation().stop();
            }
            getLookControl().setLookAt(target, 30, 30);
            if (--turnIn <= 0 && near && sees) {
                turnIn = SomethingKind.TURN_TICKS;
                act(kind.pick(random), target);
            }
        }
    }

    /** Whether {@code target} is within its reach (and {@code more} blocks), edge to edge (wrapped: anywhere in its well). */
    private boolean near(LivingEntity target, float more) {
        if (wrapped()) {
            return inWellWithIt(target);
        }
        double gap = Math.sqrt(distanceToSqr(target)) - getBbWidth() / 2 - target.getBbWidth() / 2;
        return gap <= kind.reach + more;
    }

    /** A turn: its animation and sounds now, what it does on the animation's striking frame. */
    public void act(SomethingSkill skill, LivingEntity target) {
        boolean attack = skill == SomethingSkill.ATTACK;
        int animation = attack ? kind.attackAnimation : skill.animation;
        Object[] sounds = attack ? attackSounds(kind.attackAnimation) : skill.sounds;
        int strike = attack ? attackStrike(kind.attackAnimation) : skill.strikeFrame;
        LivingEntity on = switch (skill) {
            case DEFENCE_UP, SPEED_UP, DODGE -> this;
            default -> target;
        };
        if (animation >= 0) {
            showAnimation(on, animation);
        }
        for (int i = 0; i + 1 < sounds.length; i += 2) {
            String name = (String) sounds[i + 1];
            later(SomethingSkill.ticks((Integer) sounds[i]), () -> playSe(name));
        }
        later(SomethingSkill.ticks(strike), () -> perform(skill, target));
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

    /** The frame its ATTACK strikes on (the screen's shake in OMORI). */
    private static int attackStrike(int animation) {
        return switch (animation) {
            case 140, 287 -> 3;
            case 127 -> 1;
            case 144 -> 11;
            case 129 -> 2;
            default -> 0;
        };
    }

    private void perform(SomethingSkill skill, LivingEntity target) {
        if (!isAlive()) {
            return;
        }
        boolean there = target.isAlive() && near(target, 2);
        switch (skill) {
            case ATTACK, SLAM -> {
                if (there) {
                    hit(target, kind.shareOf(skill));
                }
            }
            case ATTACK_TWICE -> {
                if (there) {
                    hit(target, kind.shareOf(skill));
                    later(8, () -> {
                        if (target.isAlive() && near(target, 2)) {
                            hit(target, kind.shareOf(skill));
                        }
                    });
                }
            }
            case SHOVE -> {
                // (ATTACK, as is: DEFENSE takes nothing from it.)
                if (there && hurtTarget(target, damageTo(target, kind.shareOf(skill), true))) {
                    target.knockback(2.5, getX() - target.getX(), getZ() - target.getZ());
                    target.hurtMarked = true;
                    EmotionUtil.setAndSync(target, Emotion.AFRAID);
                }
            }
            case SCREAM -> {
                // (ATTACK x 2, DEFENSE takes nothing from it.)
                if (there && target.hurt(damageSources().mobAttack(this), damageTo(target, kind.shareOf(skill), true))) {
                    EmotionUtil.setAndSync(target, Emotion.AFRAID);
                }
            }
            case ATTACK_ALL -> {
                for (LivingEntity each : around(kind.reach + 3)) {
                    each.hurt(damageSources().mobAttack(this), damageTo(each, kind.shareOf(skill)));
                }
            }
            case ENGULF -> {
                if (there && trueHit(target, target.getMaxHealth() * 0.3F)) {
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80), this);
                }
            }
            case WATER_ATTACK -> {
                if (there) {
                    trueHit(target, target.getMaxHealth() * 0.15F);
                }
            }
            case DRAG_DOWN -> {
                if (there && trueHit(target, target.getHealth() * 0.5F)) {
                    pull(target, 0.8);
                    // Dragged under: half its breath gone, and drowning for real for a while (OMORI too, see Breath).
                    target.setAirSupply(Math.max(0, target.getAirSupply() - 150));
                    target.addEffect(new MobEffectInstance(ModEffects.DROWNING, DRAGGED_TICKS), this);
                    StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, this);
                }
            }
            case WHIRLPOOL -> {
                boolean first = true;
                for (LivingEntity each : around(8)) {
                    if (trueHit(each, each.getMaxHealth() * 0.1F)) {
                        pull(each, 0.6);
                        each.addEffect(new MobEffectInstance(ModEffects.DROWNING, WHIRLED_TICKS), this);
                        StatDowns.lower(each, ModEffects.SPEED_DOWN, 1, this, first);
                        first = false;
                    }
                }
            }
            case REDUCE_ATTACK_ALL -> {
                boolean first = true;
                for (LivingEntity each : around(10)) {
                    StatDowns.lower(each, ModEffects.ATTACK_DOWN, 1, this, first);
                    first = false;
                }
            }
            case DEFENCE_UP -> {
                StatDowns.raise(this, ModEffects.DEFENSE_UP, 1);
                // "The fear grows larger."
                getAttribute(Attributes.SCALE).setBaseValue(Math.min(1.4, getAttributeBaseValue(Attributes.SCALE) + 0.08));
            }
            case SPIN_WEB -> {
                if (target.isAlive()) {
                    StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, this);
                    spinWebs(target);
                }
            }
            case SPEED_UP -> {
                StatDowns.raise(this, ModEffects.SPEED_UP, 1);
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
            }
            case DODGE -> dodges = 1;
            case SAD_EYES -> {
                if (there) {
                    StatDowns.lower(target, ModEffects.ATTACK_DOWN, 1, this);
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

    /** A hit of so much, through any DEFENSE (OMORI's skills on HP: ENGULF, the water's). */
    private boolean trueHit(LivingEntity target, float amount) {
        return amount > 0 && target.hurt(damageSources().indirectMagic(this, this), amount);
    }

    /** Towards it (wrapped: into the nearest wall, and down). */
    private void pull(LivingEntity target, double strength) {
        boolean wrapped = wrapped();
        Vec3 towards = (wrapped ? nearestWall(target) : position()).subtract(target.position()).normalize().scale(strength);
        target.push(towards.x, wrapped ? -0.2 : 0.15, towards.z);
        target.hurtMarked = true;
    }

    /** Everyone it would go after within {@code range} blocks (wrapped: everyone in its well). */
    private List<LivingEntity> around(float range) {
        if (wrapped()) {
            return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(com.omori.omorimod.fear.FearArena.WELL_SIDE, 100,
                    com.omori.omorimod.fear.FearArena.WELL_SIDE), e -> e != this && OmoriFoe.prey(e) && canAttack(e) && inWellWithIt(e));
        }
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), e -> e != this && OmoriFoe.prey(e) && canAttack(e));
    }

    /** One tier more of an emotion family: NEUTRAL (or another) to its first, then on to its strongest. */
    private static Emotion stronger(Emotion now, Emotion first, Emotion second, Emotion third) {
        return now == first ? second : now == second || now == third ? third : first;
    }

    /** Cobwebs about the target's feet (in air only), gone after 10 seconds. */
    private void spinWebs(LivingEntity target) {
        BlockPos at = target.blockPosition();
        for (int i = 0; i < 8 && webs.size() < 12; i++) {
            BlockPos p = at.offset(random.nextInt(3) - 1, random.nextInt(2), random.nextInt(3) - 1);
            if (level().getBlockState(p).isAir()) {
                level().setBlockAndUpdate(p, Blocks.COBWEB.defaultBlockState());
                webs.add(p);
            }
        }
        websGoAt = tickCount + 200;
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
        if (!(level() instanceof ServerLevel)) {
            return;
        }
        // (Played on whom it is on: whoever sees them sees it.)
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(on, new SkillAnimationPayload(getId(), on.getId(), "something:" + animation, 0));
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
        placeParts();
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
        if (kind == SomethingKind.SOMETHING_IN_THE_WALLS && getTarget() != null && tickCount % 300 == 150) {
            callSpiders();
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
            float hurt = getMaxHealth() > 0 ? Mth.clamp(getHealth() / getMaxHealth(), 0, 1) : 1;
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(SOMETHING_HEART);
            setHealth(getMaxHealth() * hurt);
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

    /** A pair of BABY SPIDERS out of the walls about it (at most four about). */
    private void callSpiders() {
        if (!(level() instanceof ServerLevel level)
                || level.getEntitiesOfClass(SomethingMob.class, getBoundingBox().inflate(16), m -> m.kind == SomethingKind.BABY_SPIDER).size() >= 4) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            SomethingMob spider = SomethingEntities.type(SomethingKind.BABY_SPIDER).create(level);
            if (spider == null) {
                continue;
            }
            spider.moveTo(getX() + random.nextGaussian() * 1.5, getY(), getZ() + random.nextGaussian() * 1.5, random.nextFloat() * 360, 0);
            spider.setOmoriLevel(omoriLevel());
            spider.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED, null);
            spider.setTarget(getTarget());
            level.addFreshEntity(spider);
        }
        playSe("se_bugs4");
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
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
