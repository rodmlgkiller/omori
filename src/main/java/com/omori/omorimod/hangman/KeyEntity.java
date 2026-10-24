package com.omori.omorimod.hangman;

import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.KeyPickupPayload;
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
import java.util.Comparator;
import java.util.function.Predicate;

/**
 * A HANGMAN KEY lying around, as in OMORI: only omori players see it (each until it picks it up), it doesn't move, has
 * no health and can't be hurt (a creative player's hit, or /kill, removes it). Using it picks it up: the KEY is the
 * player's for good and OMORI's pickup scene plays (see KeyPickupPayload); it stays there for the others.
 */
public class KeyEntity extends Entity {

    private static final EntityDataAccessor<String> LETTER = SynchedEntityData.defineId(KeyEntity.class, EntityDataSerializers.STRING);
    /** How near another KEY is to lie in the same place as this one (blocks round its box). */
    private static final double SAME_PLACE = 0.25;

    /** Set by the client code: whether the local player sees (and can aim at) this KEY. */
    public static Predicate<KeyEntity> clientSees = key -> true;

    public KeyEntity(EntityType<? extends KeyEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LETTER, "A");
    }

    public char letter() {
        String letter = entityData.get(LETTER);
        return letter.isEmpty() ? 'A' : letter.charAt(0);
    }

    public void setLetter(char letter) {
        entityData.set(LETTER, String.valueOf(Character.toUpperCase(letter)));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Letter")) {
            setLetter(tag.getString("Letter").charAt(0));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Letter", String.valueOf(letter()));
    }

    @Override
    public void tick() {
        // Stays exactly where it was put.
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

    /** Invulnerable; only a creative player's hit removes it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && source.getEntity() instanceof Player player && player.isCreative()) {
            discard();
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        KeyEntity key = JuiceUtil.isOmori(player) ? forPlayer(player) : null;
        if (key == null) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            pickUp(serverPlayer, key.letter());
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /**
     * The KEY a player using this one picks up: this one; or, if it has it already, one lying in the same place that it
     * hasn't (KEYS set down on the same spot, the recycling machine's: each one picked up in turn, whichever is pointed at,
     * a creative player's that still sees the ones it has).
     */
    @Nullable
    private KeyEntity forPlayer(Player player) {
        KeyData keys = Hangman.get(player);
        if (!keys.has(letter())) {
            return this;
        }
        return level().getEntitiesOfClass(KeyEntity.class, getBoundingBox().inflate(SAME_PLACE), key -> key.isAlive() && !keys.has(key.letter()))
                .stream().min(Comparator.comparingDouble(key -> key.distanceToSqr(this))).orElse(null);
    }

    /** The KEY becomes the player's, with OMORI's pickup scene and "N KEYS left...". */
    public static void pickUp(ServerPlayer player, char letter) {
        KeyData before = Hangman.get(player);
        KeyData after = before.with(letter);
        Hangman.set(player, after);
        int left = Hangman.isCorrect(letter) ? (int) Hangman.correctLeft(after) : -1;
        PacketDistributor.sendToPlayer(player, new KeyPickupPayload(String.valueOf(letter), left, before.letters().isEmpty()));
    }
}
