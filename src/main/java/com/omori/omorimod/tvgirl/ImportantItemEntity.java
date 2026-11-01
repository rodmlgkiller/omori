package com.omori.omorimod.tvgirl;

import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.ImportantPickupPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * One of the POCKET's IMPORTANT things lying about as a HANGMAN KEY does (the RECYCLING MACHINE sets TV GIRL'S REMOTE
 * EXECUTOR down so): only omori players that haven't got it see it; it doesn't move, can't be hurt (a creative player's
 * hit, or /kill, removes it). Used, it is the player's: into its POCKET, with OMORI's KEY pickup scene
 * (ImportantPickupPayload); it stays there for the others.
 */
public class ImportantItemEntity extends Entity {

    private static final EntityDataAccessor<String> ITEM = SynchedEntityData.defineId(ImportantItemEntity.class, EntityDataSerializers.STRING);

    /** Set by the client code: whether the local player sees (and can aim at) it. */
    public static Predicate<ImportantItemEntity> clientSees = entity -> true;

    public ImportantItemEntity(EntityType<? extends ImportantItemEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ITEM, PocketItem.REMOTE_EXECUTOR.id());
    }

    @Nullable
    public PocketItem item() {
        return PocketItem.byId(entityData.get(ITEM));
    }

    public void setItem(PocketItem item) {
        entityData.set(ITEM, item.id());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Item")) {
            entityData.set(ITEM, tag.getString("Item"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Item", entityData.get(ITEM));
    }

    @Override
    public void tick() {
        setDeltaMovement(0, 0, 0);
        super.tick();
    }

    @Override
    public boolean isPickable() {
        return !level().isClientSide() || clientSees.test(this);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && source.getEntity() instanceof Player player && player.isCreative()) {
            discard();
            return true;
        }
        return false;
    }

    /** Whether that player could take it (an OMORI that hasn't got it). */
    public boolean forPlayer(Player player) {
        PocketItem item = item();
        return item != null && JuiceUtil.isOmori(player) && PocketUtil.get(player).count(item) <= 0;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!forPlayer(player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PocketItem item = item();
            PocketUtil.add(serverPlayer, item, 1);
            PacketDistributor.sendToPlayer(serverPlayer, new ImportantPickupPayload(item.id()));
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }
}
