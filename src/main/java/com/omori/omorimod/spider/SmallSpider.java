package com.omori.omorimod.spider;

import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.GlitchingFoe;
import com.omori.omorimod.foe.book.BlackSpaceSheets;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Pace;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SpiderOnPayload;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * One of SPIDER's small ones (BLACK SPACE's ninth sequence; the user, 2026-12-24): OMORI's BABY SPIDER, digging its way out of
 * the ground (its picture coming up out of it: client/spider/SmallSpiderRenderer), then after whoever of OMORI's is nearest,
 * jumping at it. One time in seven or so that it hurts an OMORI, it climbs onto it: over its eyes, biting on, nothing hurting
 * it there, slowing it (SPEED DOWN, one amplifier for each on it), till it has been clicked eight times (client/spider/SpiderOnScreen) and falls off onto its back.
 */
public class SmallSpider extends GlitchingFoe {

    public enum State {
        DIG, RUN, LEAP, ON, FALLEN
    }

    /** How long it digs its way out, as set (ticks; as it comes, DIGS); 0 once out. */
    private static final EntityDataAccessor<Integer> WARNS = SynchedEntityData.defineId(SmallSpider.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SmallSpider.class, EntityDataSerializers.INT);
    /** Whom it is on (entity id), or -1. */
    private static final EntityDataAccessor<Integer> ON = SynchedEntityData.defineId(SmallSpider.class, EntityDataSerializers.INT);

    /** Out of the ground; a jump at OMORI; on its back once off it (ticks). */
    public static final int DIGS = 26, LEAPS = 12, LIES = 34;
    /** How often it climbs onto the OMORI it hurts; the clicks it takes. */
    public static final float CLIMBS = 0.15F;
    public static final int CLICKS = 8;
    /** Its bites on OMORI: how often (ticks), how much of its HEART. */
    public static final int BITE_TICKS = 25;
    public static final float BITE_SHARE = 0.035F;
    /** From one jump at OMORI to the next (ticks; and up to LEAP_MORE). */
    public static final int LEAP_WAIT = 24, LEAP_MORE = 22;
    /** Where each on an OMORI sits: before its eyes, to its left, over them (blocks). */
    private static final float[][] PLACES = {{0.3F, 0, -0.25F}, {-0.05F, 0.05F, 0.2F}, {0.05F, 0.34F, -0.45F}, {0.05F, -0.34F, -0.5F}, {-0.32F, 0.08F, -0.55F}, {0.3F, -0.05F, -0.85F}};
    private static final double LEAP_FROM = 3.2, HITS_AT = 1.15, LEAP_ALONG = 0.42;
    private static final Vector3f EARTH = new Vector3f(0.03F, 0, 0.62F), DARK = new Vector3f(0.02F, 0.01F, 0.07F);

    /** For tests: how often it climbs (less than 0: as it is). */
    public static float climbsForTests = -1;

    private int stateTicks, leapIn, clicked;
    private final Pace goes = new Pace();
    private boolean hitThisLeap;
    @Nullable
    private ServerPlayer rides;
    /** Client: when (its own tickCount) its state last changed. */
    private int stateSince;

    public SmallSpider(EntityType<? extends SmallSpider> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    public FoeKind foeKind() {
        return SmallSpiderKind.ONE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, 0);
        builder.define(ON, -1);
        builder.define(WARNS, DIGS);
    }

    /** About to dig its way out: for as long as set. */
    void digs() {
        entityData.set(WARNS, rules().warning(BlackSpaceSheets.SPIDER_NEST, DIGS));
    }

    public State state() {
        return State.values()[Mth.clamp(entityData.get(STATE), 0, State.values().length - 1)];
    }

    /** The entity id of whom it is on, or -1. */
    public int on() {
        return entityData.get(ON);
    }

    private void setState(State state) {
        entityData.set(WARNS, 0);
        entityData.set(STATE, state.ordinal());
        stateTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            stateSince = tickCount;
        }
    }

    /** Client: how far into what it is at it is (ticks): out of the ground at DIGS, for however long it digs. */
    public float stateAge(float partialTick) {
        return Pace.age(tickCount - stateSince + partialTick, state() == State.DIG ? DIGS : 0, entityData.get(WARNS));
    }

    /** (The user's: "ni las arañas something de clams ni experiencia de ningun tipo al matarlos".) */
    @Override
    public boolean givesNothing() {
        return true;
    }

    @Override
    protected float goingVolume() {
        return 0.3F;
    }

    @Override
    protected float goingPitch() {
        return 1.5F;
    }

    @Override
    protected void gone() {
    }

    @Override
    protected float getSoundVolume() {
        return 0.25F;
    }

    @Override
    public boolean isPushable() {
        return state() != State.ON && state() != State.DIG && super.isPushable();
    }

    @Override
    public boolean isPickable() {
        return state() != State.ON && super.isPickable();
    }

    // ---------------------------------------------------------------- what it does

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new SpiderGoal());
    }

    private final class SpiderGoal extends Goal {
        SpiderGoal() {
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
            LivingEntity target = SpiderNest.nearest(SmallSpider.this);
            leapIn--;
            setTarget(state() == State.RUN ? target : null);
            State was = state();
            for (int n = goes.steps(stateTicks, was == State.DIG ? DIGS : 0, entityData.get(WARNS)); n > 0 && state() == was; n--) {
                stateTicks++;
                does(target);
            }
        }
    }

    private void does(@Nullable LivingEntity target) {
        switch (state()) {
            case DIG -> dig(target);
            case RUN -> run(target);
            case LEAP -> leap(target);
            case ON -> {
            }
            case FALLEN -> {
                if (stateTicks >= rules().lasts(BlackSpaceSheets.SPIDER_CLIMB, LIES) && onGround()) {
                    leapIn = rules().waitBasic(20);
                    setState(State.RUN);
                }
            }
        }
    }

    private void dig(@Nullable LivingEntity target) {
        setDeltaMovement(Vec3.ZERO);
        if (target != null) {
            face(target.position());
        }
        if (stateTicks == 1) {
            playSe("blackspace.se.se_bed_shuffle", 0.5F, 1.4F + random.nextFloat() * 0.4F);
        }
        if (level() instanceof ServerLevel level && stateTicks % 2 == 0) {
            // (The ground it throws up.)
            level.sendParticles(new DustParticleOptions(stateTicks % 4 == 0 ? EARTH : DARK, 1.1F), getX(), getY() + 0.1, getZ(), 5, 0.28, 0.08, 0.28, 0.02);
        }
        if (stateTicks >= DIGS) {
            setState(State.RUN);
            leapIn = rules().waitBasic(6 + random.nextInt(12));
            setDeltaMovement(0, 0.25, 0);
            playSe("something.se.se_bugs4", 0.25F, 1.5F + random.nextFloat() * 0.3F);
        }
    }

    private void run(@Nullable LivingEntity target) {
        if (target == null) {
            getNavigation().stop();
            return;
        }
        getLookControl().setLookAt(target, 40, 40);
        double far = target.position().subtract(position()).horizontalDistance();
        if (leapIn <= 0 && far < LEAP_FROM && onGround() && Math.abs(target.getY() - getY()) < 1.5) {
            Vec3 way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            face(target.position());
            getNavigation().stop();
            setState(State.LEAP);
            hitThisLeap = false;
            // (However fast it goes, not past whom it jumps at.)
            double along = LEAP_ALONG * Math.min(1.6, rules().times(FoeStat.SPEED));
            setDeltaMovement(way.x * along, 0.34, way.z * along);
            hasImpulse = true;
            setOnGround(false);
            return;
        }
        if (far < 0.9) {
            getNavigation().stop();
        } else if (getNavigation().isDone() || (tickCount + getId()) % 5 == 0) {
            getNavigation().moveTo(target, 1);
        }
    }

    private void leap(@Nullable LivingEntity target) {
        if (!hitThisLeap && target != null && target.position().subtract(position()).horizontalDistance() < HITS_AT
                && getY() < target.getY() + target.getBbHeight() && getY() > target.getY() - 0.8) {
            hitThisLeap = true;
            boolean hurt = doHurtTarget(target);
            if (hurt && target instanceof ServerPlayer player && player.isAlive() && JuiceUtil.isOmori(player) && rules().may(BlackSpaceSheets.SPIDER_CLIMB)
                    && random.nextFloat() < (climbsForTests < 0 ? CLIMBS : climbsForTests) && SpiderNest.free(player)) {
                climb(player);
                return;
            }
        }
        if (stateTicks > 3 && onGround() || stateTicks > LEAPS * 3) {
            leapIn = rules().waitBasic(LEAP_WAIT + random.nextInt(LEAP_MORE));
            setState(State.RUN);
        }
    }

    // ---------------------------------------------------------------- on OMORI

    /** Onto it: over its eyes. */
    public void climb(ServerPlayer player) {
        rides = player;
        clicked = 0;
        noPhysics = true;
        setNoGravity(true);
        getNavigation().stop();
        entityData.set(ON, player.getId());
        setState(State.ON);
        SpiderNest.on(player, this);
        playSe("something.se.se_bugs4", 0.9F, 1.3F);
        PacketDistributor.sendToPlayer(player, new SpiderOnPayload(getId(), 0));
    }

    /** A click of that player's on it: it trembles; the eighth, and it falls off. */
    void click(ServerPlayer player) {
        if (rides != player || !isAlive()) {
            return;
        }
        clicked++;
        playSe("mari.static", 0.4F, 1.5F + 0.05F * clicked);
        if (clicked >= CLICKS) {
            fall();
        } else {
            PacketDistributor.sendToPlayer(player, new SpiderOnPayload(getId(), clicked));
        }
    }

    /** Off it, onto its back before it. */
    void fall() {
        ServerPlayer player = rides;
        rides = null;
        noPhysics = false;
        setNoGravity(false);
        entityData.set(ON, -1);
        if (player != null) {
            SpiderNest.off(player, this);
            PacketDistributor.sendToPlayer(player, new SpiderOnPayload(getId(), SpiderOnPayload.OFF));
            Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
            Vec3 at = player.position().add(0, player.getEyeHeight() - 0.4, 0);
            Vec3 before = at.add(way.scale(0.7));
            // (Never into a wall.)
            Vec3 to = level().noCollision(this, getDimensions(getPose()).makeBoundingBox(before)) ? before : at;
            moveTo(to.x, to.y, to.z, player.getYRot() + 180, 0);
            setDeltaMovement(way.x * 0.22, 0.18, way.z * 0.22);
            hasImpulse = true;
        }
        setState(State.FALLEN);
        playSe("blackspace.se.se_impact2", 0.5F, 1.6F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || state() != State.ON) {
            return;
        }
        ServerPlayer player = rides;
        if (player == null || !SpiderNest.there(player) || player.level() != level()) {
            // (OMORI beaten, or gone from there.)
            if (player != null) {
                SpiderNest.off(player, this);
                PacketDistributor.sendToPlayer(player, new SpiderOnPayload(getId(), SpiderOnPayload.OFF));
            }
            rides = null;
            discard();
            return;
        }
        Vec3 way = Vec3.directionFromRotation(0, player.getYHeadRot());
        // (Each its own place: over its eyes, on its head, its sides, its back.)
        float[] place = PLACES[SpiderNest.place(player, this) % PLACES.length];
        Vec3 left = new Vec3(way.z, 0, -way.x);
        setPos(player.getX() + way.x * place[0] + left.x * place[1], player.getY() + player.getEyeHeight() + place[2],
                player.getZ() + way.z * place[0] + left.z * place[1]);
        setDeltaMovement(Vec3.ZERO);
        setYRot(player.getYHeadRot());
        yBodyRot = getYRot();
        int every = rules().wait(BlackSpaceSheets.SPIDER_CLIMB, BITE_TICKS);
        if (stateTicks % every == every - 1) {
            hurtTarget(player, damageTo(player, rules().share(BlackSpaceSheets.SPIDER_CLIMB)));
            playSe("something.se.gen_cut", 0.5F, 1.4F);
        }
    }

    /** On OMORI nothing hurts it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (state() == State.ON && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && rides != null) {
            SpiderNest.off(rides, this);
            PacketDistributor.sendToPlayer(rides, new SpiderOnPayload(getId(), SpiderOnPayload.OFF));
            rides = null;
        }
        super.remove(reason);
    }
}
