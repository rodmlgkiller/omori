package com.omori.omorimod.friends;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.network.SkillAnimationPayload;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

/**
 * One of the three at PLAYGROUND's end (KelBoss, AubreyBoss, HeroBoss), put there and taken away by FriendsFight. What is
 * the same of them: they stand unhurt while HERO whistles (SHOWN), then fight, each after whoever of OMORI's is nearest,
 * its bar a fear's (client/FearBossBars) for whoever is in the fight; what each is doing is seen (its {@link Act}, its
 * picture's frames: client/friends/FriendRenderer); and beaten, it is gone in a glitch at once (GOING_TICKS).
 */
public abstract class FriendBoss extends OmoriFoe {

    /** What one of them is doing (which of its frames: the client). */
    public enum Act {
        NONE,
        /** KEL: a ball thrown; a ball bounced on the ground, faster and faster, then thrown to bounce after its target. */
        THROW, CHARGE,
        /** AUBREY: the bat swung; her way marked on the ground; dashing along it; getting her breath. */
        SWING, DASH_AIM, DASH, REST,
        /** HERO: a jump, a cookie thrown from it; whistling; food thrown. */
        COOKIE, WHISTLE, FOOD
    }

    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(FriendBoss.class, EntityDataSerializers.INT);
    /** Whether it fights now (else shown, unhurt). */
    private static final EntityDataAccessor<Boolean> FIGHTS = SynchedEntityData.defineId(FriendBoss.class, EntityDataSerializers.BOOLEAN);
    /** A dash's way (degrees, as a yaw), and whether it is set now. */
    private static final EntityDataAccessor<Float> AIM = SynchedEntityData.defineId(FriendBoss.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> AIM_SET = SynchedEntityData.defineId(FriendBoss.class, EntityDataSerializers.BOOLEAN);

    /** Beaten: gone in this many ticks. */
    public static final int GOING_TICKS = 16;
    private static final double BAR_RANGE = 80;
    static final Vector3f PINK = new Vector3f(1, 0.43F, 0.78F), CYAN = new Vector3f(0.17F, 0.96F, 1);
    /** For tests: they only do what they are told to (each its {@link #forced}), standing where they are otherwise. */
    public static boolean holdForTests;

    public final FriendKind friend;
    /** For tests: what it does next. */
    @Nullable
    public Act forced;
    protected int actTicks;
    private int walkIn;
    @Nullable
    private final ServerBossEvent bossBar;
    /** Client: when (its own tickCount) its act last changed. */
    private int actSince;

    protected FriendBoss(EntityType<? extends FriendBoss> type, Level level, FriendKind friend) {
        super(type, level);
        this.friend = friend;
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        xpReward = 30;
        setPersistenceRequired();
        // (A fear's bar, by its colour and notches: SomethingMob#isFearBar.)
        bossBar = level.isClientSide ? null : new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
    }

    public static AttributeSupplier.Builder attributes(double speed) {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FOLLOW_RANGE, 64).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    public FoeKind foeKind() {
        return friend;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACT, 0);
        builder.define(FIGHTS, false);
        builder.define(AIM, 0F);
        builder.define(AIM_SET, false);
    }

    public Act act() {
        return Act.values()[Mth.clamp(entityData.get(ACT), 0, Act.values().length - 1)];
    }

    protected void setAct(Act act) {
        entityData.set(ACT, act.ordinal());
        actTicks = 0;
    }

    public boolean fights() {
        return entityData.get(FIGHTS);
    }

    public float aim() {
        return entityData.get(AIM);
    }

    public boolean aimSet() {
        return entityData.get(AIM_SET);
    }

    protected void aimAt(Vec3 at, boolean set) {
        face(at);
        entityData.set(AIM, getYRot());
        entityData.set(AIM_SET, set);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACT.equals(key)) {
            actSince = tickCount;
        }
    }

    /** Client: ticks since what it does last changed. */
    public int actAge() {
        return tickCount - actSince;
    }

    // ---------------------------------------------------------------- not a mob of the world's

    @Override
    protected Emotion spawnEmotion() {
        return Emotion.NEUTRAL;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BossGoal());
    }

    @Override
    protected void addAttackGoals() {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** What the three give is given when the last goes, to everyone who fought them (FriendsFight). */
    @Override
    public boolean givesNothing() {
        return true;
    }

    // ---------------------------------------------------------------- the fight

    /** HERO has whistled: from now on they fight and can be hurt. */
    void fight() {
        entityData.set(FIGHTS, true);
        setInvulnerable(false);
        setAct(Act.NONE);
        begins();
    }

    /** Its waits as the fight starts. */
    protected abstract void begins();

    /** A tick of it with someone to fight: what it does. */
    protected abstract void fightTick(LivingEntity target);

    private final class BossGoal extends Goal {
        BossGoal() {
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
            LivingEntity target = target();
            setTarget(fights() ? target : null);
            if (!fights() || target == null) {
                getNavigation().stop();
                if (target != null) {
                    face(target.position());
                }
                if (!fights()) {
                    shownTick();
                }
                return;
            }
            actTicks++;
            fightTick(target);
        }
    }

    /** A tick of it while HERO whistles, before the fight. */
    protected void shownTick() {
        actTicks++;
    }

    /** Whom it goes after: the nearest of those in the fight. */
    @Nullable
    protected LivingEntity target() {
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : FriendsFight.fighters((ServerLevel) level())) {
            double d = distanceToSqr(player);
            if (d < best) {
                best = d;
                nearest = player;
            }
        }
        return nearest;
    }

    /** Whether it is the only one left. */
    protected boolean alone() {
        return FriendsFight.standing((ServerLevel) level()).size() <= 1;
    }

    /** Its waits shorter with fewer of them left (the only one: a quarter less). */
    protected int wait(int least, int more) {
        int wait = least + random.nextInt(more + 1);
        return switch (FriendsFight.standing((ServerLevel) level()).size()) {
            case 0, 1 -> wait * 3 / 4;
            case 2 -> wait * 9 / 10;
            default -> wait;
        };
    }

    /** For tests: whether it stays where it is, doing nothing it isn't told to; what it is told, taken. */
    @Nullable
    protected Act told() {
        Act told = forced;
        forced = null;
        return told;
    }

    // ---------------------------------------------------------------- moving about

    /**
     * Keeping between {@code near} and {@code far} blocks of {@code target}: away from it if nearer (to wherever of the
     * place is furthest from it, not past it), after it if further or not seeing it, else a few steps to one side now and
     * then.
     */
    protected void keepAway(LivingEntity target, double near, double far, double speed) {
        getLookControl().setLookAt(target, 30, 30);
        if (--walkIn > 0) {
            if (getNavigation().isDone()) {
                face(target.position());
            }
            return;
        }
        double d = distanceTo(target);
        if (d > far || !hasLineOfSight(target)) {
            getNavigation().moveTo(target, speed);
            walkIn = 10;
            return;
        }
        boolean flees = d < near;
        if (!flees && random.nextFloat() < 0.5F) {
            walkIn = 12 + random.nextInt(16);
            return;
        }
        Vec3 away = position().subtract(target.position()).multiply(1, 0, 1).normalize();
        Vec3 best = null;
        double most = -Double.MAX_VALUE;
        for (int i = 0; i < 14; i++) {
            double turn = (random.nextDouble() - 0.5) * (flees ? 4.2 : 6.2), go = flees ? 6 + random.nextDouble() * 6 : 3 + random.nextDouble() * 4;
            Vec3 to = position().add(away.yRot((float) turn).scale(go));
            if (!FriendsFight.ground(to)) {
                continue;
            }
            double there = to.distanceTo(target.position());
            // (Not by it on the way.)
            Vec3 half = position().lerp(to, 0.5);
            double value = flees ? there + Math.min(0, half.distanceTo(target.position()) - d) * 3 : -Math.abs(there - (near + far) / 2);
            if (value > most) {
                most = value;
                best = to;
            }
        }
        if (best != null) {
            getNavigation().moveTo(best.x, best.y, best.z, flees ? speed * 1.15 : speed * 0.85);
        }
        walkIn = flees ? 14 : 24;
    }

    protected void face(Vec3 at) {
        if (at.subtract(position()).horizontalDistanceSqr() < 1e-4) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-(at.x - getX()), at.z - getZ()));
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    // ---------------------------------------------------------------- hits, its bar

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!fights() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || bossBar == null) {
            return;
        }
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
    }

    /** Its bar for those who are in the fight now (FriendsFight: KEL?'s, AUBREY?'s, HERO?'s, in turn). */
    void bar(List<ServerPlayer> fighters) {
        if (bossBar == null) {
            return;
        }
        boolean shown = fights() && isAlive();
        for (ServerPlayer player : List.copyOf(bossBar.getPlayers())) {
            if (!shown || !fighters.contains(player)) {
                bossBar.removePlayer(player);
            }
        }
        if (shown) {
            for (ServerPlayer player : fighters) {
                if (!bossBar.getPlayers().contains(player) && player.distanceToSqr(this) < BAR_RANGE * BAR_RANGE) {
                    bossBar.addPlayer(player);
                }
            }
        }
    }

    // ---------------------------------------------------------------- beaten

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide) {
            return;
        }
        setAct(Act.NONE);
        getNavigation().stop();
        if (bossBar != null) {
            bossBar.removeAllPlayers();
        }
        playSe("blackspace.se.se_bs_glitchyoop", 1.6F, 0.9F + 0.1F * friend.ordinal());
        playSe("mari.glitch", 1.4F, 0.7F);
        glitchBurst(30);
    }

    /** Beaten: not a mob's fall over; gone in a glitch, quickly (its picture torn apart meanwhile: the client). */
    @Override
    protected void tickDeath() {
        deathTime++;
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (deathTime % 3 == 0) {
            glitchBurst(8);
        }
        if (deathTime == GOING_TICKS - 5) {
            playSe("mari.tv_off", 1.4F, 1.2F);
        }
        if (deathTime >= GOING_TICKS && !isRemoved()) {
            Vec3 middle = position().add(0, getBbHeight() / 2, 0);
            level.sendParticles(new DustParticleOptions(PINK, 1.6F), middle.x, middle.y, middle.z, 24, 0.4, 0.6, 0.4, 0);
            level.sendParticles(new DustParticleOptions(CYAN, 1.6F), middle.x, middle.y, middle.z, 24, 0.4, 0.6, 0.4, 0);
            level.sendParticles(ParticleTypes.FLASH, middle.x, middle.y, middle.z, 1, 0, 0, 0, 0);
            FriendsFight.gone(this);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bossBar != null) {
            bossBar.removeAllPlayers();
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- shown, heard

    /** Specks of the glitch (its pink and cyan) bursting off it. */
    void glitchBurst(int count) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(random.nextBoolean() ? PINK : CYAN, 1.2F), getX(), getY() + getBbHeight() / 2, getZ(),
                    count, 0.35, 0.6, 0.35, 0);
        }
    }

    /** An animation of OMORI's ("something:" + its id, "mari:cookies") on {@code on}, for whoever sees them. */
    void showAnimation(LivingEntity on, String animation) {
        if (level() instanceof ServerLevel) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(on, new SkillAnimationPayload(getId(), on.getId(), animation, 0));
        }
    }

    /** One of the mod's sounds, by its id, at it. */
    void playSe(String id, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound(id), SoundSource.HOSTILE, volume, pitch);
    }

    static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id));
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return sound("mari.static");
    }

    @Override
    protected float getSoundVolume() {
        return 0.45F;
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return null;
    }

    /** (A dash's mark on the ground ahead of her is drawn even when she isn't on screen.) */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        net.minecraft.world.phys.AABB box = super.getBoundingBoxForCulling().inflate(1);
        return act() == Act.DASH_AIM ? box.inflate(AubreyBoss.DASH_LENGTH + 1, 1, AubreyBoss.DASH_LENGTH + 1) : box;
    }
}
