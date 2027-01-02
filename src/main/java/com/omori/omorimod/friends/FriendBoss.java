package com.omori.omorimod.friends;

import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FriendSheets;
import com.omori.omorimod.foe.book.Pace;
import com.omori.omorimod.foe.GlitchingFoe;
import com.omori.omorimod.network.SkillAnimationPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

/**
 * One of the three at PLAYGROUND's end (KelBoss, AubreyBoss, HeroBoss), put there and taken away by FriendsFight. What is
 * the same of them: they stand unhurt while HERO whistles (SHOWN), then fight, each after whoever of OMORI's is nearest,
 * its bar a fear's (client/FearBossBars) for whoever is in the fight; what each is doing is seen (its {@link Act}, its
 * picture's frames: client/friends/FriendRenderer); and beaten, it is gone in a glitch at once (GOING_TICKS).
 */
public abstract class FriendBoss extends GlitchingFoe {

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

    /** How long the blow of what it is doing is to be seen coming, as set (ticks: foe/book/Pace). */
    private static final EntityDataAccessor<Integer> WARNS = SynchedEntityData.defineId(FriendBoss.class, EntityDataSerializers.INT);
    private static final double BAR_RANGE = 80;
    /** For tests: they only do what they are told to (each its {@link #forced}), standing where they are otherwise. */
    public static boolean holdForTests;

    public final FriendKind friend;
    /** For tests: what it does next. */
    @Nullable
    public Act forced;
    /** How far into what it does it is (its own ticks: {@link #pace}). */
    protected int actTicks;
    private final Pace pace = new Pace();
    private int walkIn;
    /** Ticks it has been out of the playground (FriendsFight brings it back). */
    int lost;
    @Nullable
    private final ServerBossEvent bossBar;
    /** Client: when (its own tickCount) its act last changed. */
    private int actSince;

    protected FriendBoss(EntityType<? extends FriendBoss> type, Level level, FriendKind friend) {
        super(type, level);
        this.friend = friend;
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        xpReward = friend.orbs();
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
        builder.define(WARNS, 0);
    }

    public Act act() {
        return Act.values()[Mth.clamp(entityData.get(ACT), 0, Act.values().length - 1)];
    }

    protected void setAct(Act act) {
        entityData.set(ACT, act.ordinal());
        FoeSkill skill = skillOf(act);
        entityData.set(WARNS, skill == null ? 0 : rules().warning(skill));
        actTicks = 0;
        pace.begins();
    }

    /** The same, its blow (if it has one) as it comes whatever the settings say: not of the fight, a scene of theirs. */
    protected void show(Act act) {
        setAct(act);
        entityData.set(WARNS, blowAt());
    }

    /** What that is in the settings (omori-foes.toml), or null: nothing of them. */
    @Nullable
    private static FoeSkill skillOf(Act act) {
        return switch (act) {
            case THROW -> FriendSheets.KEL_THROW;
            case CHARGE -> FriendSheets.KEL_CHARGE;
            case SWING -> FriendSheets.AUBREY_SWING;
            case DASH_AIM -> FriendSheets.AUBREY_DASH;
            case COOKIE -> FriendSheets.HERO_COOKIE;
            case WHISTLE -> FriendSheets.HERO_WHISTLE;
            case FOOD -> FriendSheets.HERO_FOOD;
            default -> null;
        };
    }

    /** When the blow of what it is doing comes, as it comes (its own ticks; 0: none does). */
    private int blowAt() {
        FoeSkill skill = skillOf(act());
        return skill == null ? 0 : skill.warning();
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

    /** Client: how far into what it does it is (its own ticks since that last changed). */
    public float actAge(float partialTick) {
        return Pace.age(tickCount - actSince + partialTick, blowAt(), entityData.get(WARNS));
    }

    // ---------------------------------------------------------------- not a mob of the world's

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BossGoal());
    }

    @Override
    public boolean isPushable() {
        return false;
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

    /** A tick less of its waits. */
    protected abstract void waited();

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
            waited();
            // (As many of its own ticks as go by in this one: its blow seen coming for longer, or less, than it comes.)
            Act was = act();
            for (int n = pace.steps(actTicks, blowAt(), entityData.get(WARNS)); n > 0 && act() == was; n--) {
                actTicks++;
                fightTick(target);
            }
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
            if (d < best && after(player)) {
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

    /** Its waits (as set) shorter with fewer of them left (the only one: a quarter less). */
    protected int wait(FoeSkill skill, int least, int more) {
        int wait = least + random.nextInt(more + 1);
        return rules().wait(skill, switch (FriendsFight.standing((ServerLevel) level()).size()) {
            case 0, 1 -> wait * 3 / 4;
            case 2 -> wait * 9 / 10;
            default -> wait;
        });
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
        if (bossBar != null) {
            bossBar.removeAllPlayers();
        }
    }

    @Override
    protected float goingPitch() {
        return 0.9F + 0.1F * friend.ordinal();
    }

    @Override
    protected void gone() {
        FriendsFight.gone(this);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bossBar != null) {
            bossBar.removeAllPlayers();
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- shown, heard

    /** An animation of OMORI's ("something:" + its id, "mari:cookies") on {@code on}, for whoever sees them. */
    void showAnimation(LivingEntity on, String animation) {
        if (level() instanceof ServerLevel) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(on, new SkillAnimationPayload(getId(), on.getId(), animation, 0));
        }
    }

    /** (A dash's mark on the ground ahead of her is drawn even when she isn't on screen.) */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        net.minecraft.world.phys.AABB box = super.getBoundingBoxForCulling().inflate(1);
        return act() == Act.DASH_AIM ? box.inflate(AubreyBoss.DASH_LENGTH + 1, 1, AubreyBoss.DASH_LENGTH + 1) : box;
    }
}
