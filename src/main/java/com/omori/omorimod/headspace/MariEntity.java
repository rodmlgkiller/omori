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
    public static final String NAME = "Mari?";

    public MariEntity(EntityType<? extends MariEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCustomName(Component.literal(NAME));
        // Her name always over her, like a player's (the health bar goes above it).
        setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TOAST, false);
        builder.define(OWNER, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FollowOwner());
        goalSelector.addGoal(2, new WatchOmori());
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
            return;
        }
        super.die(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isToast() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        // Nothing an OMORI does hurts her (its skills, toys, what it sets off).
        if (source.getEntity() instanceof Player player && JuiceUtil.isOmori(player)) {
            return false;
        }
        return super.hurt(source, amount);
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
        if (!level().isClientSide && !forgotten && (reason == RemovalReason.KILLED || reason == RemovalReason.DISCARDED)) {
            MariStory.backAsToast(this);
        }
        super.remove(reason);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            MariStory.talk(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return !isToast();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Toast", isToast());
        UUID id = owner();
        if (id != null) {
            tag.putUUID("Owner", id);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setToast(tag.getBoolean("Toast"));
        setOwner(tag.hasUUID("Owner") ? tag.getUUID("Owner") : null);
    }

    /** Following OMORI: walks after them, and catches up (next to them) when left far behind. */
    private final class FollowOwner extends Goal {
        FollowOwner() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player owner = ownerPlayer();
            // (TOAST too: floating after OMORI, as OMORI's party does out of battle.)
            return owner != null && !owner.isSpectator() && distanceToSqr(owner) > 9;
        }

        @Override
        public boolean canContinueToUse() {
            Player owner = ownerPlayer();
            return owner != null && !owner.isSpectator() && distanceToSqr(owner) > 4;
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
            if (distanceToSqr(owner) > 16 * 16) {
                catchUp(owner);
            } else if (tickCount % 5 == 0) {
                getNavigation().moveTo(owner, 1.1);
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
            if (isToast()) {
                return false;
            }
            looked = level().getNearestPlayer(getX(), getY(), getZ(), 24, p -> !p.isSpectator() && JuiceUtil.isOmori((Player) p));
            return looked != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !isToast() && looked != null && looked.isAlive() && distanceToSqr(looked) < 26 * 26;
        }

        @Override
        public void tick() {
            if (looked != null) {
                getLookControl().setLookAt(looked.getX(), looked.getEyeY(), looked.getZ(), 10, 30);
            }
        }
    }
}
