package com.omori.omorimod.juice;

import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.stats.AsItComes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A drop of JUICE on the ground (the user's, of JUICE LEAK, effect/JuiceLeak: "el juice que caiga al suelo sera absorbido
 * por jugadores omori que no tenga su juice al maximo al pasar a 3 bloques de juice que este en el suelo, el juice que
 * este en el suelo solo durara 20 segundos sin ser absorbido antes de despawnear y tendra un tamaño variado ligeramente
 * segun cuanto juice represente de 1 a 5 maximo").
 * <p>
 * Thrown out of whoever leaks it, it falls and lies where it lands, {@link #amount} points of JUICE (1 to
 * {@link #MOST}: the more, the bigger; client/JuiceDropRenderer), for {@link #LIFE} ticks. An omori player with less JUICE
 * than it can hold that comes within {@link #NEAR} blocks of it draws it in ({@link #goesTo}: it flies to it, through
 * anything), and has that much more JUICE as it gets there. Not the one it fell out of: what one leaks is lost to it. Nor
 * anyone for its first {@link #FALLS} ticks: it is seen to fall first.
 * <p>
 * Where it has been over its last ticks is kept by those that see it ({@link #been}): its trail as it falls and as it is
 * drawn in (the user's: "que tengan una trail de su mismo color al caer y al recogerse"; client/JuiceDropRenderer).
 */
public class JuiceDropEntity extends Entity {

    /** How much JUICE one is at most; how long it lies there (ticks: twenty seconds); how near an OMORI draws it in (blocks). */
    public static final int MOST = 5, LIFE = 20 * 20;
    public static final double NEAR = 3;
    /** Nobody draws it in before this (ticks); how near whom it flies to it is taken up (blocks); how long it takes to be gone at its end. */
    public static final int FALLS = 12, GOES = 12;
    private static final double TAKEN = 0.55;

    private static final EntityDataAccessor<Integer> AMOUNT = SynchedEntityData.defineId(JuiceDropEntity.class, EntityDataSerializers.INT);
    /** Whom it flies to (an entity's id; 0: nobody, it lies where it is). */
    private static final EntityDataAccessor<Integer> GOES_TO = SynchedEntityData.defineId(JuiceDropEntity.class, EntityDataSerializers.INT);
    /** How old it is (ticks), told to those that see it as they begin to: what is left of its time. */
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(JuiceDropEntity.class, EntityDataSerializers.INT);

    private int age;
    /** How long it has been flying to someone (ticks): faster and faster. */
    private int flying;
    /** How long it has lain on the ground (ticks; the client's: how flat it is drawn). */
    private int lain;
    /** How many ticks back its trail goes. */
    public static final int TRAIL = 6;
    /** The client's: where it was at the end of each of its last ticks, the newest first (null: not seen for a tick yet). */
    @Nullable
    private Vec3[] been;
    /** Whom it fell out of. */
    @Nullable
    private UUID from;
    /** For tests: how many have been taken up so far, and how much JUICE that was. */
    private static int taken, takenJuice;
    /**
     * What each player has taken up and not yet been shown: {how much JUICE, when the first of it was, when the last (the
     * server's ticks)}. Shown once no more has come for {@link #SHOWN_QUIET} ticks (drops drawn in together get there one
     * after another), {@link #SHOWN_LONGEST} after the first of it at the latest.
     */
    private static final java.util.Map<UUID, long[]> SHOWN_LATER = new java.util.HashMap<>();
    private static final int SHOWN_QUIET = 6, SHOWN_LONGEST = 24;
    /** For tests: how many numbers have been shown so far, and how much JUICE they said in all. */
    private static int shown, shownJuice;

    /** Each tick (juice/JuiceDrops): what each player has taken up in the last moment, shown over it as one number. */
    static void showTaken(net.minecraft.server.MinecraftServer server) {
        if (SHOWN_LATER.isEmpty()) {
            return;
        }
        long now = server.getTickCount();
        for (java.util.Iterator<java.util.Map.Entry<UUID, long[]>> it = SHOWN_LATER.entrySet().iterator(); it.hasNext(); ) {
            java.util.Map.Entry<UUID, long[]> one = it.next();
            long[] had = one.getValue();
            if (now - had[2] >= SHOWN_QUIET || now - had[1] >= SHOWN_LONGEST) {
                ServerPlayer player = server.getPlayerList().getPlayer(one.getKey());
                if (player != null) {
                    Popups.showAround(player, Popup.JUICE_HEAL, (int) had[0]);
                    shown++;
                    shownJuice += (int) had[0];
                }
                it.remove();
            }
        }
    }

    static void forget() {
        SHOWN_LATER.clear();
    }

    public JuiceDropEntity(EntityType<? extends JuiceDropEntity> type, Level level) {
        super(type, level);
    }

    /** A drop of {@code amount} JUICE out of {@code from}, there, thrown that way. */
    public static JuiceDropEntity spawn(ServerLevel level, Vec3 at, Vec3 thrown, int amount, @Nullable UUID from) {
        JuiceDropEntity drop = new JuiceDropEntity(JuiceEntities.JUICE_DROP.get(), level);
        drop.setPos(at.x, at.y, at.z);
        drop.setDeltaMovement(thrown);
        drop.entityData.set(AMOUNT, Mth.clamp(amount, 1, MOST));
        drop.from = from;
        level.addFreshEntity(drop);
        return drop;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AMOUNT, 1);
        builder.define(GOES_TO, 0);
        builder.define(AGE, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (AGE.equals(key) && level().isClientSide) {
            age = entityData.get(AGE);
        }
    }

    public int amount() {
        return entityData.get(AMOUNT);
    }

    /** How old it is (ticks). */
    public int age() {
        return age;
    }

    /** How long it has lain on the ground (ticks). */
    public int lain() {
        return lain;
    }

    /** Whether it is flying to someone now. */
    public boolean drawnIn() {
        return entityData.get(GOES_TO) != 0;
    }

    /**
     * The client's: where it was at the end of each of its last ticks, the newest first ({@link #TRAIL} + 2 of them: this
     * tick's, the one before...), or null before its first tick. Where it lies still, they are all the same place.
     */
    @Nullable
    public Vec3[] been() {
        return been;
    }

    /** The client's: this tick's place put before the others. */
    private void remember() {
        if (been == null) {
            been = new Vec3[TRAIL + 2];
            java.util.Arrays.fill(been, new Vec3(xo, yo, zo));
        }
        System.arraycopy(been, 0, been, 1, been.length - 1);
        been[0] = position();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.045;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        xo = getX();
        yo = getY();
        zo = getZ();
        age++;
        Entity to = entityData.get(GOES_TO) == 0 ? null : level().getEntity(entityData.get(GOES_TO));
        if (!level().isClientSide) {
            to = serverTick(to instanceof ServerPlayer player ? player : null);
            if (isRemoved()) {
                return;
            }
        }
        if (to != null) {
            // Drawn in: straight at its middle, through anything, faster and faster.
            flying++;
            noPhysics = true;
            Vec3 way = to.position().add(0, to.getBbHeight() * 0.5, 0).subtract(position());
            double far = way.length(), fast = Math.min(far, Math.min(1.2, 0.18 + 0.07 * flying));
            setDeltaMovement(far < 1e-4 ? Vec3.ZERO : way.scale(fast / far));
            setPos(getX() + getDeltaMovement().x, getY() + getDeltaMovement().y, getZ() + getDeltaMovement().z);
            lain = 0;
            if (level().isClientSide) {
                remember();
            }
            return;
        }
        flying = 0;
        noPhysics = false;
        applyGravity();
        if (!level().noCollision(getBoundingBox())) {
            moveTowardsClosestSpace(getX(), (getBoundingBox().minY + getBoundingBox().maxY) / 2, getZ());
        }
        move(MoverType.SELF, getDeltaMovement());
        float slows = 0.98F;
        if (onGround()) {
            BlockPos under = getBlockPosBelowThatAffectsMyMovement();
            slows = level().getBlockState(under).getFriction(level(), under, this) * 0.72F;
            lain++;
        } else {
            lain = 0;
        }
        Vec3 goes = getDeltaMovement();
        setDeltaMovement(goes.x * slows, onGround() && goes.y < 0 ? 0 : goes.y * 0.98, goes.z * slows);
        if (level().isClientSide) {
            remember();
        }
    }

    /** The server's tick of it: gone at its time's end; whom it flies to (kept, let go of, found); taken up. Whom it flies to now. */
    @Nullable
    private ServerPlayer serverTick(@Nullable ServerPlayer to) {
        if (age >= LIFE) {
            discard();
            return null;
        }
        if (to != null && !wants(to, NEAR + 2.5)) {
            to = null;
            entityData.set(GOES_TO, 0);
        }
        if (to == null && age >= FALLS && level() instanceof ServerLevel level) {
            double nearest = NEAR * NEAR;
            for (ServerPlayer player : level.players()) {
                double far = player.distanceToSqr(getX(), getY() - player.getBbHeight() * 0.5, getZ());
                if (far <= nearest && wants(player, NEAR)) {
                    nearest = far;
                    to = player;
                }
            }
            if (to != null) {
                entityData.set(GOES_TO, to.getId());
            }
        }
        if (to != null && position().distanceToSqr(to.position().add(0, to.getBbHeight() * 0.5, 0)) <= TAKEN * TAKEN) {
            takenUp(to);
            return null;
        }
        return to;
    }

    /** Whether that player would draw it in: an OMORI, there, with less JUICE than it can hold, not whom it fell out of, within that far of it. */
    private boolean wants(ServerPlayer player, double within) {
        if (!player.isAlive() || player.isSpectator() || player.level() != level() || player.getUUID().equals(from) || !JuiceUtil.isOmori(player)) {
            return false;
        }
        Juice juice = JuiceUtil.get(player);
        return juice.current() < juice.max() && player.distanceToSqr(getX(), getY() - player.getBbHeight() * 0.5, getZ()) <= within * within;
    }

    /** That player has it: so much more JUICE (no more than it can hold), shown over it and heard. */
    private void takenUp(ServerPlayer player) {
        Juice juice = JuiceUtil.get(player);
        // (With another JUICE table, the same share of what it can hold: stats/AsItComes; a part of a point, by chance.)
        int gets = Math.min((int) (amount() * AsItComes.juiceTimes(player) + random.nextFloat() * 0.9999F), juice.max() - juice.current());
        if (gets > 0) {
            JuiceUtil.setAndSync(player, juice.withCurrent(juice.current() + gets), false);
            // (Its number over it: not one for each drop, a column of them; all it takes up in a moment as one: showTaken.)
            long now = player.server.getTickCount();
            long[] had = SHOWN_LATER.computeIfAbsent(player.getUUID(), id -> new long[]{0, now, now});
            had[0] += gets;
            had[2] = now;
        }
        level().playSound(null, player.getX(), player.getY(), player.getZ(), TheAbyss.sound("sad.juice_taken"), SoundSource.PLAYERS, 0.45F,
                0.9F + 0.1F * amount() + random.nextFloat() * 0.1F);
        taken++;
        takenJuice += gets;
        discard();
    }

    @Override
    public BlockPos getBlockPosBelowThatAffectsMyMovement() {
        return getOnPos(0.999999F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        age = tag.getInt("Age");
        entityData.set(AMOUNT, Mth.clamp(tag.getInt("Amount"), 1, MOST));
        entityData.set(AGE, age);
        from = tag.hasUUID("From") ? tag.getUUID("From") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", age);
        tag.putInt("Amount", amount());
        if (from != null) {
            tag.putUUID("From", from);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        // (How old it is by now, for one that comes to see it: what is left of its time is seen in it.)
        entityData.set(AGE, age);
    }

    /** For tests: {how many drops have been taken up so far, how much JUICE that was}. */
    public static int[] takenForTests() {
        return new int[]{taken, takenJuice};
    }

    /** For tests: {how many numbers have been shown over those that took drops up so far, how much JUICE they said in all}. */
    public static int[] shownForTests() {
        return new int[]{shown, shownJuice};
    }

    /** For tests: whom it fell out of. */
    @Nullable
    public UUID fromForTests() {
        return from;
    }

    /** For tests: as old as that. */
    public void ageForTests(int ticks) {
        age = ticks;
        entityData.set(AGE, ticks);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    /** (Nothing of a player's is done to it.) */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
