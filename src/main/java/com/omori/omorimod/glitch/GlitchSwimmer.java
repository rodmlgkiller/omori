package com.omori.omorimod.glitch;

import com.omori.omorimod.rift.GlitchRift;
import com.omori.omorimod.rift.SeaRift;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import com.omori.omorimod.foe.book.FoeStat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * A glitch that swims (the DEEP WELL's fish: deepwell/DeepWell): it never sinks, it swims about where it came, a little
 * over the floor, and straight at whoever it is after, hitting them when it gets there. Nothing stops it but the world's
 * blocks; out of the DEEP WELL it swims through the air the same (it is a glitch). One come with a GLITCH RIFT of the sea
 * (rift/SeaRift) never leaves its water: after someone out of it, it goes as near as the water gets.
 */
public abstract class GlitchSwimmer extends GlitchMob {

    /** Ticks between its hits. */
    protected static final int HIT_EVERY = 20;
    @Nullable
    private BlockPos home;
    private int hitIn;

    protected GlitchSwimmer(EntityType<? extends GlitchSwimmer> type, Level level) {
        super(type, level);
        moveControl = new SwimMoveControl(this);
        setNoGravity(true);
    }

    /** How fast it swims at whoever it is after now (its MoveControl's speed: about 7 blocks a second at 1). */
    protected abstract double chase();

    /** How fast it swims about by itself. */
    protected double wander() {
        return 0.12;
    }

    /** Its hit landed (a sound of its own, more). */
    protected void hit(LivingEntity target) {
    }

    /** The piece of sea it came with, or null (the server's). */
    @Nullable
    private GlitchRift sea() {
        return SeaRift.of(this);
    }

    /** {@code to}, or the nearest to it in the water of the piece of sea it came with. */
    private Vec3 kept(Vec3 to) {
        GlitchRift sea = sea();
        return sea == null ? to : SeaRift.within((ServerLevel) level(), sea, to, getBbHeight());
    }

    /** Where it swims to, after someone: to their middle. */
    protected Vec3 chaseTo(LivingEntity target) {
        return target.position().add(0, (target.getBbHeight() - getBbHeight()) / 2, 0);
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new SwimAtGoal());
    }

    @Override
    protected void addIdleGoals() {
        goalSelector.addGoal(7, new SwimAboutGoal());
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        if (!level().isClientSide) {
            if (home == null) {
                home = blockPosition();
            }
            if (hitIn > 0) {
                hitIn--;
            }
            if (tickCount % 10 == 0 && getTarget() == null && !isInWater() && sea() != null) {
                // (Thrown out of its sea: back into it.)
                Vec3 back = kept(position());
                getMoveControl().setWantedPosition(back.x, back.y, back.z, 0.5);
            }
        }
    }

    @Override
    public void travel(Vec3 input) {
        // Swum: slowed as much every way (the sea's drag; terminal speed about 0.37 blocks a tick at speed 1).
        if (isEffectiveAi()) {
            moveRelative(0.02F, input);
            GlitchRift sea = sea();
            if (sea != null) {
                // (As high as its water's top at most, however fast it comes up.)
                double room = SeaRift.highest(sea, getBbHeight()) - getY();
                Vec3 going = getDeltaMovement();
                if (going.y > room) {
                    setDeltaMovement(going.x, Math.max(room, Math.min(going.y, -0.1)), going.z);
                }
            }
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(DRAG));
        }
        calculateEntityAnimation(true);
    }

    private static final double DRAG = 0.88;

    @Override
    public void baseTick() {
        super.baseTick();
        // (Never out of breath.)
        setAirSupply(getMaxAirSupply());
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    @Nullable
    protected Vec3 standingAt(Vec3 at) {
        // (Swimming: anywhere not in the world's blocks.)
        Vec3 there = kept(at.add(0, 0.5, 0));
        return level().noCollision(this, getBoundingBox().move(there.subtract(position()))) ? there : null;
    }

    /** The floor's top under (x, z) (where its feet would stand). */
    protected int floorAt(int x, int z) {
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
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

    /** Pushed the way it wants to go, slowing in the water (the air's drag), turned the way it goes or to its target. */
    private static final class SwimMoveControl extends MoveControl {
        SwimMoveControl(Mob mob) {
            super(mob);
        }

        @Override
        public void tick() {
            if (operation != Operation.MOVE_TO) {
                return;
            }
            Vec3 to = new Vec3(wantedX - mob.getX(), wantedY - mob.getY(), wantedZ - mob.getZ());
            double length = to.length();
            if (length < 0.3) {
                operation = Operation.WAIT;
                mob.setDeltaMovement(mob.getDeltaMovement().scale(0.6));
                return;
            }
            mob.setDeltaMovement(mob.getDeltaMovement().add(to.scale(speedModifier * 0.05 / length)));
            LivingEntity target = mob.getTarget();
            Vec3 look = target == null ? mob.getDeltaMovement() : target.position().subtract(mob.position());
            if (look.horizontalDistanceSqr() > 1e-4) {
                mob.setYRot(Mth.rotLerp(0.35F, mob.getYRot(), -(float) Mth.atan2(look.x, look.z) * Mth.RAD_TO_DEG));
                mob.yBodyRot = mob.getYRot();
            }
        }
    }

    /** At whoever it is after: to the middle of them, hitting them every so often while it touches them. */
    private final class SwimAtGoal extends Goal {
        SwimAtGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            getLookControl().setLookAt(target, 30, 30);
            Vec3 at = kept(chaseTo(target));
            getMoveControl().setWantedPosition(at.x, at.y, at.z, chase() * rules().times(FoeStat.SPEED));
            if (hitIn <= 0 && getBoundingBox().inflate(0.35).intersects(target.getBoundingBox())) {
                swing(InteractionHand.MAIN_HAND);
                if (doHurtTarget(target)) {
                    hit(target);
                }
                hitIn = rules().waitBasic(HIT_EVERY);
            }
        }
    }

    /** By itself: now and then off somewhere near where it came, a little over the floor there. */
    private final class SwimAboutGoal extends Goal {
        SwimAboutGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && !getMoveControl().hasWanted() && random.nextInt(reducedTickDelay(6)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            BlockPos origin = home != null ? home : blockPosition();
            for (int i = 0; i < 4; i++) {
                int x = origin.getX() + random.nextInt(21) - 10, z = origin.getZ() + random.nextInt(21) - 10;
                double y = floorAt(x, z) + 1.5 + random.nextDouble() * 7;
                GlitchRift sea = sea();
                Vec3 there = sea != null ? SeaRift.somewhere((ServerLevel) level(), sea, random, getBbHeight()) : new Vec3(x + 0.5, y, z + 0.5);
                if (level().noCollision(GlitchSwimmer.this, getBoundingBox().move(there.subtract(position())))) {
                    getMoveControl().setWantedPosition(there.x, there.y, there.z, wander() * rules().times(FoeStat.SPEED));
                    getLookControl().setLookAt(there.x, there.y, there.z, 180, 20);
                    return;
                }
            }
        }
    }
}
