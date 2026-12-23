package com.omori.omorimod.faceless;

import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.GlitchingFoe;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * One of MEAT ROOM's faceless ones (the user, 2026-12-23): half out of one of the floor's holes, its arms on the edge,
 * trembling for some seconds as it heaves itself up; hit meanwhile, it cries out and falls into the nothing below; else it
 * jumps out, and walks after whoever of OMORI's is nearest, to hit it, or to where it shuts its way (Cordon). Hurt and beaten as KEL?, AUBREY? and HERO?
 * (foe/GlitchingFoe). Climbing and falling it stays where its hole is: its picture alone goes up and down
 * (client/faceless/FacelessRenderer).
 */
public class FacelessMob extends GlitchingFoe {

    public enum State {
        CLIMB, FALL, JUMP, WALK, HIT
    }

    /** Whom it was: where its walking frames are in the mannequins' sheet (their first's column and row). */
    public enum Who {
        AUBREY(0, 0), KEL(3, 0), HERO(6, 0), BASIL(9, 0), MARI(0, 4);

        public final int column, row;

        Who(int column, int row) {
            this.column = column;
            this.row = row;
        }
    }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(FacelessMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(FacelessMob.class, EntityDataSerializers.INT);

    /** Up to half out of its hole (ticks); how long it falls; the blow: when it lands, when it is over, the wait after it. */
    public static final int RISES = 14, FALLS = 26, HITS = 5, HIT_TICKS = 12;
    private static final int HIT_WAIT = 26;
    private static final double REACH = 1.7;
    /** Out of its hole: how fast forward and up (blocks a tick). */
    private static final double JUMP_ALONG = 0.2, JUMP_UP = 0.4;
    /** How fast it walks, against what it was at first (the user, 2026-12-23): a mob's pace goes by the square of its speed. */
    public static final float QUICKER = 1.5F;
    private static final double SPEED = Math.sqrt(QUICKER);
    /** That, in blocks a second (about: each has its own). */
    static final double PACE = 3.5;
    private static final EntityDimensions HALF = EntityDimensions.scalable(0.95F, 1.2F);

    private int stateTicks, hitIn, trembles = 60;
    @Nullable
    private ServerPlayer beatenBy;
    /** Where it goes to shut OMORI's way, or null: straight for OMORI. */
    @Nullable
    private Vec3 post;
    /** Client: when (its own tickCount) its state last changed. */
    private int stateSince;

    public FacelessMob(EntityType<? extends FacelessMob> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.FOLLOW_RANGE, 64).add(Attributes.STEP_HEIGHT, 1.1);
    }

    /** Who it is, and how long it trembles (ticks) before it jumps out. */
    void of(Who who, int trembles) {
        entityData.set(WHO, who.ordinal());
        this.trembles = trembles;
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue((0.21 + random.nextDouble() * 0.05) * SPEED);
    }

    @Override
    public FoeKind foeKind() {
        return FacelessKind.ONE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, 0);
        builder.define(WHO, 0);
    }

    public State state() {
        return State.values()[Mth.clamp(entityData.get(STATE), 0, State.values().length - 1)];
    }

    public Who who() {
        return Who.values()[Mth.clamp(entityData.get(WHO), 0, Who.values().length - 1)];
    }

    @Nullable
    public Vec3 post() {
        return post;
    }

    void setPost(@Nullable Vec3 post) {
        this.post = post;
    }

    private void setState(State state) {
        entityData.set(STATE, state.ordinal());
        stateTicks = 0;
    }

    /** In its hole: climbing out of it, or falling down it. */
    public boolean inHole() {
        return state() == State.CLIMB || state() == State.FALL;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            stateSince = tickCount;
            refreshDimensions();
        }
    }

    /** Client: ticks since its state last changed. */
    public int stateAge() {
        return tickCount - stateSince;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return inHole() ? HALF : super.getDefaultDimensions(pose);
    }

    // ---------------------------------------------------------------- what it does

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FacelessGoal());
    }

    private final class FacelessGoal extends Goal {
        FacelessGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = MeatRoom.nearest(FacelessMob.this);
            setTarget(state() == State.WALK || state() == State.HIT ? target : null);
            stateTicks++;
            hitIn--;
            switch (state()) {
                case CLIMB -> climb(target);
                case FALL -> {
                    if (stateTicks >= FALLS) {
                        discard();
                    }
                }
                case JUMP -> {
                    if (stateTicks > 3 && onGround() || stateTicks > 40) {
                        setState(State.WALK);
                    }
                }
                case WALK -> walk(target);
                case HIT -> hit(target);
            }
        }
    }

    private void climb(@Nullable LivingEntity target) {
        setDeltaMovement(Vec3.ZERO);
        if (stateTicks == 1) {
            playSe("something.se.se_bs_popping", 0.35F, 0.6F + random.nextFloat() * 0.2F);
        }
        if (target != null && stateTicks <= RISES) {
            face(target.position());
        }
        if (stateTicks == RISES || stateTicks > RISES && stateTicks % 17 == 0) {
            playSe("blackspace.se.se_bed_shuffle", 0.35F, 0.6F + random.nextFloat() * 0.3F);
        }
        if (stateTicks >= RISES + trembles) {
            Vec3 way = Vec3.directionFromRotation(0, getYRot());
            setState(State.JUMP);
            setDeltaMovement(way.x * JUMP_ALONG, JUMP_UP, way.z * JUMP_ALONG);
            hasImpulse = true;
            setOnGround(false);
            playSe("blackspace.se.gen_jump", 0.7F, 0.75F + random.nextFloat() * 0.15F);
        }
    }

    private void walk(@Nullable LivingEntity target) {
        if (target == null) {
            getNavigation().stop();
            return;
        }
        // (OMORI running past it: the blow begun before it is there, to land as it is.)
        boolean near = near(target, REACH - 0.25)
                || hitIn <= 0 && near(target, 3.2) && MeatRoom.soon(target, HITS).subtract(position()).horizontalDistance() < REACH - 0.25;
        if (!near && post != null) {
            if (post.subtract(position()).horizontalDistance() < 0.7) {
                getNavigation().stop();
                getLookControl().setLookAt(target, 30, 30);
                face(target.position());
            } else if (getNavigation().isDone() || (tickCount + getId()) % 4 == 0) {
                getNavigation().moveTo(post.x, post.y, post.z, 1);
            }
            return;
        }
        getLookControl().setLookAt(target, 30, 30);
        if (!near) {
            // (Its way looked for again now and then, not every tick: there are twenty of them.)
            if (getNavigation().isDone() || (tickCount + getId()) % 4 == 0) {
                getNavigation().moveTo(target, MeatRoom.opening() ? 0.6 : 1);
            }
            return;
        }
        getNavigation().stop();
        face(target.position());
        if (hitIn <= 0 && !MeatRoom.opening()) {
            setState(State.HIT);
        }
    }

    private void hit(@Nullable LivingEntity target) {
        getNavigation().stop();
        if (stateTicks == HITS) {
            playSe("something.se.ba_basic_attack_soft", 0.7F, 0.85F + random.nextFloat() * 0.2F);
            if (target != null && near(target, REACH + 0.3)) {
                doHurtTarget(target);
            }
        }
        if (stateTicks >= HIT_TICKS) {
            hitIn = HIT_WAIT + random.nextInt(10);
            setState(State.WALK);
        }
    }

    private boolean near(LivingEntity target, double reach) {
        return target.position().subtract(position()).horizontalDistance() < reach && Math.abs(target.getY() - getY()) < 2;
    }

    // ---------------------------------------------------------------- hit

    /** Hit while it climbs, however softly: a cry, and down it goes, not to come up. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (state() == State.FALL) {
            return false;
        }
        if (state() == State.CLIMB) {
            if (level() instanceof ServerLevel level && amount > 0) {
                setState(State.FALL);
                level.broadcastDamageEvent(this, source);
                playSe("blackspace.se.se_bs_little_scream", 0.8F, 0.85F + random.nextFloat() * 0.3F);
                glitchBurst(10);
            }
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return !inHole() && super.isPushable();
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!inHole()) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    public boolean isPickable() {
        return state() != State.FALL && super.isPickable();
    }

    @Override
    public void die(DamageSource source) {
        beatenBy = source.getEntity() instanceof ServerPlayer player ? player : getKillCredit() instanceof ServerPlayer credit ? credit : null;
        super.die(source);
    }

    @Override
    protected float goingPitch() {
        return 1.05F + 0.05F * who().ordinal();
    }

    @Override
    protected void gone() {
        MeatRoom.beaten(this, beatenBy);
    }

    /** (Falling, its picture goes a long way down from where it is.) */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling().inflate(1);
        return inHole() ? box.expandTowards(0, -30, 0) : box;
    }
}
