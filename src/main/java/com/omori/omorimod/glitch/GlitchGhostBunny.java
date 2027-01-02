package com.omori.omorimod.glitch;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * GHOST BUNNY and a vex: it floats about where it came, through anything in its way, and dashes at whoever it is
 * after.
 */
public class GlitchGhostBunny extends GlitchMob {

    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(GlitchGhostBunny.class, EntityDataSerializers.BOOLEAN);
    /** What goes by from one dash to the next, about: as it comes, as long as it takes it to float somewhere (foe/book/GlitchSheets#GHOST_DASH). */
    private static final int ROUND = (GlitchSheets.ROUND_LEAST + GlitchSheets.ROUND_MOST) / 2;
    @Nullable
    private BlockPos home;

    public GlitchGhostBunny(EntityType<? extends GlitchGhostBunny> type, Level level) {
        super(type, level);
        moveControl = new GhostMoveControl(this);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.GHOST_BUNNY;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHARGING, false);
    }

    public boolean charging() {
        return entityData.get(CHARGING);
    }

    void setCharging(boolean charging) {
        entityData.set(CHARGING, charging);
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new ChargeGoal());
    }

    @Override
    protected void addIdleGoals() {
        goalSelector.addGoal(8, new FloatAroundGoal());
    }

    @Override
    public void tick() {
        // Through walls and floors, as a vex.
        noPhysics = true;
        super.tick();
        noPhysics = false;
        setNoGravity(true);
        if (home == null && !level().isClientSide) {
            home = blockPosition();
        }
    }

    @Override
    protected boolean canSkipNow() {
        return !charging();
    }

    @Override
    @Nullable
    protected Vec3 standingAt(Vec3 at) {
        // (Floating: anywhere not inside the world's blocks.)
        Vec3 there = at.add(0, 0.5, 0);
        return level().noCollision(this, getBoundingBox().move(there.subtract(position()))) ? there : null;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
    }

    /** As a vex's: pulled straight to where it wants to be, turned the way it goes (or to its target). */
    private static final class GhostMoveControl extends MoveControl {
        GhostMoveControl(Mob mob) {
            super(mob);
        }

        @Override
        public void tick() {
            if (operation != Operation.MOVE_TO) {
                return;
            }
            Vec3 to = new Vec3(wantedX - mob.getX(), wantedY - mob.getY(), wantedZ - mob.getZ());
            double length = to.length();
            if (length < mob.getBoundingBox().getSize()) {
                operation = Operation.WAIT;
                mob.setDeltaMovement(mob.getDeltaMovement().scale(0.5));
                return;
            }
            mob.setDeltaMovement(mob.getDeltaMovement().add(to.scale(speedModifier * 0.05 / length)));
            LivingEntity target = mob.getTarget();
            Vec3 look = target == null ? mob.getDeltaMovement() : target.position().subtract(mob.position());
            mob.setYRot(-(float) Mth.atan2(look.x, look.z) * Mth.RAD_TO_DEG);
            mob.yBodyRot = mob.getYRot();
        }
    }

    /** Now and then a dash at its target's eyes; it hits when it gets there. */
    private final class ChargeGoal extends Goal {
        private int dashed = -ROUND;

        ChargeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            // (Made to wait longer: so much more, floating about; less: it leaves off floating and is at them.)
            int round = rules().waitBasic(ROUND), since = tickCount - dashed;
            return target != null && target.isAlive() && (!getMoveControl().hasWanted() && since >= round - ROUND || round < ROUND && since >= round)
                    && random.nextInt(reducedTickDelay(7)) == 0 && distanceToSqr(target) > 4;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = getTarget();
            return getMoveControl().hasWanted() && charging() && target != null && target.isAlive();
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            if (target != null) {
                Vec3 eyes = target.getEyePosition();
                getMoveControl().setWantedPosition(eyes.x, eyes.y, eyes.z, rules().times(FoeStat.SPEED));
            }
            setCharging(true);
            playSound(SoundEvents.VEX_CHARGE, 1, getVoicePitch());
        }

        @Override
        public void stop() {
            setCharging(false);
            dashed = tickCount;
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
            if (getBoundingBox().intersects(target.getBoundingBox())) {
                doHurtTarget(target);
                setCharging(false);
            } else if (distanceToSqr(target) < 9) {
                Vec3 eyes = target.getEyePosition();
                getMoveControl().setWantedPosition(eyes.x, eyes.y, eyes.z, rules().times(FoeStat.SPEED));
            }
        }
    }

    /** Idle: off to somewhere near where it came, in the air a little over the ground. */
    private final class FloatAroundGoal extends Goal {
        FloatAroundGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !getMoveControl().hasWanted() && random.nextInt(reducedTickDelay(7)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void tick() {
            BlockPos origin = home != null ? home : blockPosition();
            for (int i = 0; i < 3; i++) {
                BlockPos at = origin.offset(random.nextInt(15) - 7, random.nextInt(4), random.nextInt(15) - 7);
                if (level().isEmptyBlock(at)) {
                    getMoveControl().setWantedPosition(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 0.25 * rules().times(FoeStat.SPEED));
                    if (getTarget() == null) {
                        getLookControl().setLookAt(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 180, 20);
                    }
                    break;
                }
            }
        }
    }
}
