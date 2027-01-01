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
        Entity thing = takeableThere(this, player);
        if (thing == null) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            take(thing, serverPlayer);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** Whether that player could pick this KEY up (an OMORI that hasn't got it; STRANGER's: whom it let it fall for). */
    public boolean takeableBy(Player player) {
        return JuiceUtil.isOmori(player) && !Hangman.get(player).has(letter()) && !com.omori.omorimod.headspace.StrangerHung.anothers(player, this);
    }

    /**
     * What a player using one of the things lying about as KEYS do (KEYS, and the POCKET's IMPORTANT things:
     * tvgirl/ImportantItemEntity) takes: that one if it can; else the nearest one lying in the same place that it can (the
     * RECYCLING MACHINE sets them all down on the same spot: each one taken in turn, whichever of them is pointed at, those
     * a creative player has taken already and still sees too); or null.
     */
    @Nullable
    public static Entity takeableThere(Entity used, Player player) {
        if (takeable(used, player)) {
            return used;
        }
        return used.level().getEntities(used, used.getBoundingBox().inflate(SAME_PLACE), e -> e.isAlive() && takeable(e, player)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(used))).orElse(null);
    }

    private static boolean takeable(Entity thing, Player player) {
        return thing instanceof KeyEntity key ? key.takeableBy(player)
                : thing instanceof com.omori.omorimod.tvgirl.ImportantItemEntity important && important.forPlayer(player);
    }

    /** That thing taken by the player, as using it does. */
    public static void take(Entity thing, ServerPlayer player) {
        if (thing instanceof KeyEntity key) {
            pickUp(player, key.letter());
        } else if (thing instanceof com.omori.omorimod.tvgirl.ImportantItemEntity important) {
            important.takeBy(player);
        }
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
