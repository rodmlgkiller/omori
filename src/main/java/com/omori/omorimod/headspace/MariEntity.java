package com.omori.omorimod.headspace;

import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

/**
 * "Mari?": what came out of MARI's picture at the playground's picnic (see MariStory). She looks like a player (her
 * skin, a slim player's model). She stays where she is, her eyes on the nearest OMORI; talked to, she can follow one,
 * as one of the party. Beaten, she is TOAST (OMORI's): she lies there until a picnic basket brings her back.
 */
public class MariEntity extends PathfinderMob {

    private static final EntityDataAccessor<Boolean> TOAST = SynchedEntityData.defineId(MariEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(MariEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    /** Ticks left of her seen as SOMETHING (a glitch, now and then). */
    private static final EntityDataAccessor<Integer> SOMETHING = SynchedEntityData.defineId(MariEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VANISHED = SynchedEntityData.defineId(MariEntity.class, EntityDataSerializers.BOOLEAN);
    /** Her picnic's fight (MariPicnic): when she knelt by her basket for things, when her next throw goes (game time; -1: not). */
    private static final EntityDataAccessor<Long> GATHER_AT = SynchedEntityData.defineId(MariEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> THROW_AT = SynchedEntityData.defineId(MariEntity.class, EntityDataSerializers.LONG);
    /** Being deleted by PYREFLY FOREST (MariPyrefly): since when (game time); -1: not. */
    private static final EntityDataAccessor<Long> DELETING = SynchedEntityData.defineId(MariEntity.class, EntityDataSerializers.LONG);
    public static final String NAME = "Mari?";

    public MariEntity(EntityType<? extends MariEntity> type, Level level) {
        super(type, level);
        // (What she has in her hand is only ever what she is about to throw: never dropped.)
        setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0);
        setPersistenceRequired();
        setCustomName(Component.literal(NAME));
        // Her name always over her, like a player's (the health bar goes above it).
        setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TOAST, false);
        builder.define(OWNER, Optional.empty());
        builder.define(SOMETHING, 0);
        builder.define(VANISHED, false);
        builder.define(GATHER_AT, -1L);
        builder.define(THROW_AT, -1L);
        builder.define(DELETING, -1L);
    }

    /** When PYREFLY FOREST started deleting her (game time), or -1 (MariPyrefly; client/glitch/MariDeletion draws it). */
    public long deleting() {
        return entityData.get(DELETING);
    }

    /** How far her deletion has gone (0 to 1, by the level's time), or -1: not being deleted. */
    public float deletion(float partialTick) {
        long since = deleting();
        return since < 0 ? -1 : Math.min(1, Math.max(0, (level().getGameTime() - since + partialTick) / MariPyrefly.EFFECT_TICKS));
    }

    /** Deleted from now on: still, untouchable, nobody's target, until she is gone (MariPyrefly). */
    void startDeletion(long now) {
        heldUntil = -1;
        entityData.set(DELETING, now);
        getNavigation().stop();
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
    }

    /** Held still for a scene (MariPyrefly's last words): until when (game time); -1: not. */
    private long heldUntil = -1;

    public boolean held() {
        return heldUntil >= 0 && level().getGameTime() < heldUntil;
    }

    void hold(int ticks) {
        heldUntil = level().getGameTime() + ticks;
        getNavigation().stop();
    }

    void letGo() {
        heldUntil = -1;
    }

    /** Held or being deleted: she stays where she is, doing nothing of her own. */
    private boolean stopped() {
        return deleting() >= 0 || held();
    }

    /** When she knelt by her basket for things (game time), or -1. */
    public long gatherAt() {
        return entityData.get(GATHER_AT);
    }

    void setGatherAt(long time) {
        entityData.set(GATHER_AT, time);
    }

    /** When her next (or last) throw goes (game time), or -1: her arm goes back before it, over at it. */
    public long throwAt() {
        return entityData.get(THROW_AT);
    }

    void setThrowAt(long time) {
        entityData.set(THROW_AT, time);
    }

    /** (Her right hand throws.) */
    @Override
    public boolean isLeftHanded() {
        return false;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowOwner());
        goalSelector.addGoal(2, new WatchOmori());
    }

    /** Her picnic (MariPicnic), if she is making one. */
    final MariPicnic.State picnic = new MariPicnic.State();

    public int something() {
        return entityData.get(SOMETHING);
    }

    public void setSomething(int ticks) {
        entityData.set(SOMETHING, ticks);
    }

    /** Faded away while her OMORI fights (MariFade): unseen, untouchable, nobody's target. */
    public boolean vanished() {
        return entityData.get(VANISHED);
    }

    void setVanished(boolean vanished) {
        entityData.set(VANISHED, vanished);
    }

    /** When she last said, coming back from a fight, that it all went blurry (game time). */
    long saidBlurry = Long.MIN_VALUE / 2;

    @Override
    public boolean isInvisible() {
        return vanished() || super.isInvisible();
    }

    @Override
    public boolean isPickable() {
        return !vanished() && deleting() < 0 && super.isPickable();
    }

    public boolean isToast() {
        return entityData.get(TOAST);
    }

    public void setToast(boolean toast) {
        entityData.set(TOAST, toast);
    }

    @Nullable
    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    public void setOwner(@Nullable UUID owner) {
        entityData.set(OWNER, Optional.ofNullable(owner));
        if (owner != null) {
            waitingFor = null;
        }
        MariStory.tied(this);
    }

    /** The OMORI she waits for (told to stay, or gone to WHITE SPACE), or null. */
    @Nullable
    private UUID waitingFor;

    @Nullable
    public UUID waitingFor() {
        return waitingFor;
    }

    public void setWaitingFor(@Nullable UUID player) {
        waitingFor = player;
        MariStory.tied(this);
    }

    /** Whose she is: the OMORI she follows or waits for. */
    @Nullable
    public UUID tiedTo() {
        return owner() != null ? owner() : waitingFor;
    }

    /** What she looks at instead of OMORI while near it (a scene's: TV GIRL's screen), until when (her tickCount); or null. */
    @Nullable
    private net.minecraft.world.phys.Vec3 watching;
    private int watchingUntil;

    /** Her eyes on that for at most {@code ticks} (instead of on OMORI), or back on OMORI (null). */
    public void watch(@Nullable net.minecraft.world.phys.Vec3 at, int ticks) {
        watching = at;
        watchingUntil = tickCount + ticks;
    }

    @Override
    public void tick() {
        super.tick();
        if (gatherAt() >= 0) {
            // Kneeling by her basket: all of her facing it, as her head does (no turning round to it slowly).
            setYBodyRot(getYHeadRot());
            yBodyRotO = yBodyRot;
        }
        if (level().isClientSide) {
            return;
        }
        // Not the world's "Mari?" (a copy of her left behind, there again unseen), or she is away: gone at once.
        if (MariStory.stray(this)) {
            return;
        }
        // Being deleted by PYREFLY FOREST: still where she is until it is over (MariPyrefly), then gone.
        if (deleting() >= 0) {
            getNavigation().stop();
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            if (level().getGameTime() - deleting() >= MariPyrefly.EFFECT_TICKS) {
                forget();
            }
            return;
        }
        // Fallen off a map of the Vast Forest (as OMORI is sent back to the stump): back, not dead.
        if (Headspace.isIn(level()) && getY() < -16) {
            MariStory.rescue(this);
            return;
        }
        if (something() > 0) {
            setSomething(something() - 1);
        }
        if (heldUntil >= 0 && !held()) {
            // (Held for a scene that never said it was over: let go.)
            heldUntil = -1;
        }
        if (held()) {
            getNavigation().stop();
        } else {
            MariPicnic.tick(this);
            MariFade.tick(this);
            // Into PYREFLY FOREST (past its web): deleted.
            MariPyrefly.tick(this);
            if (deleting() >= 0 || isRemoved()) {
                return;
            }
        }
        // (Sitting with no picnic: a seat left from one, after a reload: up, and the seat gone. Not by OMORI after its fall.)
        if (isPassenger() && picnic.stage() == MariPicnic.Stage.NONE && !LadderStory.seatedWithOmori(getVehicle())) {
            net.minecraft.world.entity.Entity seat = getVehicle();
            stopRiding();
            if (seat != null && MariPicnic.isSeat(seat)) {
                // (Up on the ground the seat is under.)
                moveTo(getX(), seat.getY() + 0.55, getZ(), getYRot(), getXRot());
                seat.discard();
            }
        }
        // TOAST (or faded away): mobs after her give up.
        if ((isToast() || vanished()) && tickCount % 20 == 0) {
            for (net.minecraft.world.entity.Mob mob : level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, getBoundingBox().inflate(32), m -> m.getTarget() == this)) {
                mob.setTarget(null);
            }
        }
        if (tickCount % 40 == 0) {
            MariStory.track(this);
        }
        // Down in the DEEP WELL by OMORI (not swimming after it: near enough), treading water at its height, as it is.
        Player owner = ownerPlayer();
        if (com.omori.omorimod.deepwell.DeepWell.isIn(level()) && owner != null && owner.level() == level() && !onGround() && !held()
                && distanceToSqr(owner) < 6 * 6) {
            net.minecraft.world.phys.Vec3 v = getDeltaMovement();
            double wanted = Math.max(-0.15, Math.min(0.15, (owner.getY() - getY()) * 0.08));
            setDeltaMovement(v.x, v.y + (wanted - v.y) * 0.2, v.z);
        }
    }

    /** Fallen out of the world: back next to OMORI (or at the picnic), with her glitch; not killed over and over. */
    @Override
    protected void onBelowWorld() {
        if (level().isClientSide) {
            super.onBelowWorld();
            return;
        }
        MariStory.rescue(this);
    }

    /** No portals of her own (she goes along with OMORI, see MariStory), no boats or carts, no leads. */
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected boolean canRide(net.minecraft.world.entity.Entity vehicle) {
        // (Only her own seat at her picnic.)
        return MariPicnic.isSeat(vehicle);
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Nullable
    private Player ownerPlayer() {
        UUID id = owner();
        return id == null ? null : level().getPlayerByUUID(id);
    }

    /** Beaten: TOAST, not gone (a /kill still takes her). */
    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !isToast() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            setHealth(1);
            setToast(true);
            getNavigation().stop();
            // Waiting for OMORI: TOAST, she goes after it.
            if (owner() == null && waitingFor != null) {
                setOwner(waitingFor);
            }
            return;
        }
        super.die(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if ((isToast() || vanished()) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        // Being deleted (or held for her last words): nothing hurts her.
        if (stopped() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        // At her picnic, made: nothing hurts her.
        if (MariPicnic.safe(this) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        // Falls never hurt her; nor being inside a block (the Vast Forest's unseen walls are everywhere, her stand's too).
        if (source.is(DamageTypeTags.IS_FALL) || source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            return false;
        }
        // Nothing an OMORI does hurts her (its skills, toys, what it sets off).
        if (source.getEntity() instanceof Player player && JuiceUtil.isOmori(player)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** Back on her feet: HEART to {@code share} of its most, JUICE full. */
    public void revive(float share) {
        setToast(false);
        setHealth(getMaxHealth() * share);
        fullJuice();
    }

    public void revive() {
        revive(1);
    }

    /** JUICE back to its most (a picnic, a JAM). */
    public void fullJuice() {
        com.omori.omorimod.juice.Juice juice = JuiceUtil.get(this);
        JuiceUtil.setAndSync(this, juice.withCurrent(juice.max()));
    }

    /** Taken out of the world for good (not back as TOAST, see {@link #remove}). */
    private boolean forgotten;

    public void forget() {
        forgotten = true;
        discard();
    }

    /** Killed or discarded (/kill): a second later she is back, TOAST (MariStory). */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            MariPicnic.cancel(this);
        }
        if (!level().isClientSide && !forgotten && (reason == RemovalReason.KILLED || reason == RemovalReason.DISCARDED)) {
            MariStory.backAsToast(this);
        }
        super.remove(reason);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || deleting() >= 0) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer && !held()) {
            MariStory.talk(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** (Not up the long ladder to OTHERWORLD after OMORI: she waits at its foot, LadderStory.waitingSpot.) */
    @Override
    public boolean onClimbable() {
        return super.onClimbable() && !LadderStory.onTallLadder(this);
    }

    @Override
    public boolean isPushable() {
        return !isToast() && !vanished() && !stopped();
    }

    /** TOAST (a slice of bread) or faded away: her standing body isn't there to push anyone (OMORI) about. */
    @Override
    protected void pushEntities() {
        if (!isToast() && !vanished() && deleting() < 0) {
            super.pushEntities();
        }
    }

    /** TOAST floats after OMORI, faded she is nowhere: no steps heard (nor felt). */
    @Override
    protected MovementEmission getMovementEmission() {
        return isToast() || vanished() ? MovementEmission.NONE : super.getMovementEmission();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Toast", isToast());
        if (waitingFor != null) {
            tag.putUUID("WaitingFor", waitingFor);
        }
        UUID id = owner();
        if (id != null) {
            tag.putUUID("Owner", id);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setToast(tag.getBoolean("Toast"));
        // (A fight's thing in her hand isn't kept: the fight isn't.)
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        entityData.set(OWNER, Optional.ofNullable(tag.hasUUID("Owner") ? tag.getUUID("Owner") : null));
        waitingFor = tag.hasUUID("WaitingFor") ? tag.getUUID("WaitingFor") : null;
    }

    /** Following OMORI: walks after them, and catches up (next to them) when left far behind. */
    private final class FollowOwner extends Goal {
        /** Ticks she has been on her way to her spot at the long ladder's foot, at most (then there). */
        private static final int WAIT_STUCK = 60;
        private int waitStuck;

        FollowOwner() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player owner = ownerPlayer();
            // (TOAST too: floating after OMORI, as OMORI's party does out of battle. Watching a scene's thing by it, she
            // stays put unless it goes far. Held or being deleted: still.)
            return owner != null && !owner.isSpectator() && !stopped() && distanceToSqr(owner) > (watching != null && tickCount < watchingUntil ? 8 * 8 : 9);
        }

        @Override
        public boolean canContinueToUse() {
            Player owner = ownerPlayer();
            return owner != null && !owner.isSpectator() && !stopped() && distanceToSqr(owner) > 4;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            Player owner = ownerPlayer();
            if (owner == null) {
                return;
            }
            getLookControl().setLookAt(owner, 30, 30);
            // Down in the DEEP WELL: she swims after OMORI, any way it goes (up, down: no ground to walk on up there).
            if (com.omori.omorimod.deepwell.DeepWell.isIn(level())) {
                swimAfter(owner);
                return;
            }
            // OMORI up the long ladder (LadderStory): she waits at its foot (no catching up with it up there); somewhere
            // she can't walk there from (behind the ladder), there anyway after a while. The same up KITE KID's island
            // before he is beaten.
            net.minecraft.world.phys.Vec3 wait = LadderStory.waitingSpot(owner);
            if (wait == null) {
                wait = LadderStory.islandWaitingSpot(owner);
            }
            if (wait != null) {
                if (distanceToSqr(wait) <= 1.5 * 1.5) {
                    waitStuck = 0;
                    return;
                }
                if (tickCount % 10 == 0) {
                    getNavigation().moveTo(wait.x, wait.y, wait.z, 1);
                }
                if (++waitStuck > WAIT_STUCK && getNavigation().isDone()) {
                    moveTo(wait.x, wait.y, wait.z, getYRot(), getXRot());
                    getNavigation().stop();
                    waitStuck = 0;
                }
                return;
            }
            waitStuck = 0;
            if (distanceToSqr(owner) > 16 * 16) {
                catchUp(owner);
            } else if (tickCount % 5 == 0) {
                // As fast as OMORI running (its own speed, SPD and all), a quarter faster when it gets away. (A mob's speed
                // is also its steps' push, so it goes as its square: a player's run, 0.98 x its speed x 1.3.)
                double run = owner.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.3 * 0.98 * (distanceToSqr(owner) > 6 * 6 ? 1.25 : 1);
                getNavigation().moveTo(owner, Math.sqrt(run) / getAttributeValue(Attributes.MOVEMENT_SPEED));
            }
        }

        /**
         * Swimming after OMORI in the DEEP WELL: towards a little behind it, quicker the farther she is (as fast as it swims
         * at most, a bit faster when left behind), slowing as she comes up to it; far behind (or lost), next to it at once.
         */
        private void swimAfter(Player owner) {
            getNavigation().stop();
            net.minecraft.world.phys.Vec3 look = owner.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() < 1e-4) {
                look = new net.minecraft.world.phys.Vec3(0, 0, 1);
            }
            net.minecraft.world.phys.Vec3 to = owner.position().subtract(look.normalize().scale(1.6)).add(0, 0.2, 0);
            net.minecraft.world.phys.Vec3 way = to.subtract(position());
            double far = way.length();
            if (far > 28) {
                moveTo(to.x, to.y, to.z, getYRot(), getXRot());
                setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                return;
            }
            net.minecraft.world.phys.Vec3 wanted = far < 0.6 ? net.minecraft.world.phys.Vec3.ZERO
                    : way.scale(Math.min(0.42, 0.05 + far * 0.035) / far);
            net.minecraft.world.phys.Vec3 now = getDeltaMovement();
            setDeltaMovement(now.add(wanted.subtract(now).scale(0.3)));
            if (wanted.horizontalDistanceSqr() > 1e-4) {
                float yaw = (float) Math.toDegrees(Math.atan2(-wanted.x, wanted.z));
                setYRot(yaw);
                setYBodyRot(yaw);
            }
        }

        /** Next to OMORI: a free place round them with ground under it. */
        private void catchUp(Player owner) {
            BlockPos at = owner.blockPosition();
            for (int i = 0; i < 12; i++) {
                BlockPos p = at.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
                if (level().getBlockState(p.below()).isSolid() && level().noCollision(MariEntity.this, getBoundingBox().move(
                        p.getX() + 0.5 - getX(), p.getY() - getY(), p.getZ() + 0.5 - getZ()))) {
                    moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, getYRot(), getXRot());
                    getNavigation().stop();
                    return;
                }
            }
        }
    }

    /** Her eyes on the nearest OMORI (her head turning, and her body after it). */
    private final class WatchOmori extends Goal {
        @Nullable
        private Player looked;

        WatchOmori() {
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            // (Making a picnic: her eyes on it, see MariPicnic. Being deleted: frozen as she was.)
            if (isToast() || deleting() >= 0 || picnic.stage() != MariPicnic.Stage.NONE) {
                return false;
            }
            looked = level().getNearestPlayer(getX(), getY(), getZ(), 24, p -> !p.isSpectator() && JuiceUtil.isOmori((Player) p));
            return looked != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !isToast() && deleting() < 0 && picnic.stage() == MariPicnic.Stage.NONE && looked != null && looked.isAlive() && distanceToSqr(looked) < 26 * 26;
        }

        @Override
        public void tick() {
            // (Something of a scene's to look at instead, for a while.)
            if (watching != null && tickCount < watchingUntil) {
                getLookControl().setLookAt(watching.x, watching.y, watching.z, 10, 30);
                return;
            }
            watching = null;
            if (looked != null) {
                getLookControl().setLookAt(looked.getX(), looked.getEyeY(), looked.getZ(), 10, 30);
            }
        }
    }
}
