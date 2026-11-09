package com.omori.omorimod.abyss;

import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * One of ABBI's TENTACLES (OMORI's: up to four fight with her, each on its own; AbbiEntity raises them), in OMORI's own
 * picture of it fought (client/AbbiTentacleRenderer): rooted where it rose in her lair, it acts on its own turns, as
 * OMORI's AI picks (each tried in turn, its emotion's own chances, GOOP if none), each with OMORI's own animation over its
 * target, landing on its frame (whoever got far enough away from where it was by then, or out of its reach: missed):
 * <ul>
 * <li>ATTACK (animation 123): a hit;</li>
 * <li>WEAKEN (129): its target's guard down: VULNERABLE, the next hit right in the HEART (ModEffects.VULNERABLE);</li>
 * <li>GRAB (197, DRAG DOWN): held a moment, a hit whatever its DEFENSE, AFRAID (an OMORI, never AFRAID: slowed);</li>
 * <li>GOOP (291): drenched in dark goo, from further off: its ATTACK, DEFENSE and SPEED down.</li>
 * </ul>
 * ANGRY (ABBI's ATTACK ORDER) it hits harder. Its hits are fairer than OMORI's (it never waits for OMORI's turn here).
 * Beaten it sinks back into the ground; it gives nothing.
 */
public class AbbiTentacle extends OmoriFoe {

    public enum Act {
        IDLE, SLAM, WEAKEN, GRAB, GOOP
    }

    private static final EntityDataAccessor<Integer> SLOT = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT_AT = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> ANGRY = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.BOOLEAN);

    /** Rising out of the ground (ticks); its turns, each so long give or take. */
    public static final int RISE = 24, TURN = 70, TURN_SPREAD = 20;
    /**
     * Each begins with it rearing back (ticks: whoever steps far enough away from where it was meanwhile is missed, OMORI's
     * animation not even shown); then OMORI's animation over its target, landing on its frame (ticks from its start: 15
     * frames a second); how long each goes on after.
     */
    public static final int TELL = 14, SLAM_AT = frame(2), WEAKEN_AT = frame(3), GRAB_AT = frame(4), GOOP_AT = frame(6), LASTS = 24, GRAB_HOLD = 20;
    /** How far it reaches, how far its GOOP goes (blocks, from its foot); gone this far from where it was aimed, missed. */
    public static final double REACH = 7, GOOP_REACH = 12, DODGE = 2.5;
    /** Its hits' shares of a level 35 OMORI's HEART (its ATTACK; its GRAB, whatever the DEFENSE); ANGRY this much more. */
    public static final float SLAM_SHARE = 0.19F, GRAB_SHARE = 0.22F, ANGRY_HIT = 1.2F;

    /** How high its HEART bar is over its foot (blocks: it is taller than anyone could see over). */
    public static final double BAR_AT = 3.2;

    @Nullable
    private UUID owner, target;
    private int nextTurn = -1;
    @Nullable
    private UUID held;
    private int heldUntil;

    public AbbiTentacle(EntityType<? extends AbbiTentacle> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
        xpReward = 0;
    }

    /** Ticks from an animation's start to its frame {@code frame} (15 frames a second). */
    static int frame(int frame) {
        return Math.round(frame * 4 / 3F);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SLOT, 0);
        builder.define(ACT, 0);
        builder.define(ACT_AT, 0);
        builder.define(AIM, new Vector3f());
        builder.define(ANGRY, false);
    }

    @Override
    public FoeKind foeKind() {
        return AbyssFoeKind.TENTACLE;
    }

    @Override
    protected void registerGoals() {
        // (Rooted; its turns are its own: tick.)
    }

    @Override
    protected void addAttackGoals() {
    }

    @Override
    protected Emotion spawnEmotion() {
        return Emotion.NEUTRAL;
    }

    @Override
    public boolean givesNothing() {
        return true;
    }

    // ---------------------------------------------------------------- what it is, for its renderer

    public int slot() {
        return entityData.get(SLOT);
    }

    void setSlot(int slot, UUID abbi) {
        entityData.set(SLOT, slot);
        owner = abbi;
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public Act act() {
        Act[] all = Act.values();
        return all[Math.floorMod(entityData.get(ACT), all.length)];
    }

    /** Ticks into what it does now (the world's time: the same on the server and every client). */
    public int actTicks() {
        return (int) level().getGameTime() - entityData.get(ACT_AT);
    }

    public Vec3 aim() {
        Vector3f v = entityData.get(AIM);
        return new Vec3(v.x(), v.y(), v.z());
    }

    public boolean angry() {
        return entityData.get(ANGRY);
    }

    void setAngry(boolean angry) {
        entityData.set(ANGRY, angry);
        EmotionUtil.setAndSync(this, angry ? Emotion.ANGRY : Emotion.NEUTRAL);
    }

    /** Still coming up out of the ground (untouchable meanwhile). */
    public boolean rising() {
        return tickCount < RISE;
    }

    private void act(Act act, Vec3 aim) {
        entityData.set(ACT, act.ordinal());
        entityData.set(ACT_AT, (int) level().getGameTime());
        entityData.set(AIM, new Vector3f((float) aim.x, (float) aim.y, (float) aim.z));
    }

    // ---------------------------------------------------------------- its turns

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide || !isAlive()) {
            return;
        }
        AbbiEntity abbi = abbi();
        if (abbi == null || !abbi.fighting()) {
            // (Hers no longer: she was beaten, or is gone: it sinks.)
            if (tickCount > 5) {
                kill();
            }
            return;
        }
        holdWhoIsHeld();
        if (nextTurn < 0) {
            nextTurn = tickCount + RISE + 20 + slot() * 17;
        }
        int t = actTicks();
        Act act = act();
        // What it does: reared back, OMORI's animation over its target, landing on its frame.
        if (act != Act.IDLE && t == TELL) {
            show(act);
        } else if (act == Act.SLAM && t == TELL + SLAM_AT) {
            slam(abbi);
        } else if (act == Act.WEAKEN && t == TELL + WEAKEN_AT) {
            weaken();
        } else if (act == Act.GRAB && t == TELL + GRAB_AT) {
            grab(abbi);
        } else if (act == Act.GOOP && t == TELL + GOOP_AT) {
            goop();
        }
        if (act != Act.IDLE && t > TELL + LASTS + (act == Act.GRAB ? GRAB_HOLD : 0)) {
            act(Act.IDLE, aim());
        }
        if (tickCount >= nextTurn && act() == Act.IDLE) {
            nextTurn = tickCount + TURN + random.nextInt(TURN_SPREAD);
            turn(abbi);
        }
    }

    @Nullable
    AbbiEntity abbi() {
        if (owner == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        Entity e = level.getEntity(owner);
        return e instanceof AbbiEntity a && a.isAlive() ? a : null;
    }

    /** Its turn: as OMORI's AI tries them, its emotion's chances (ATTACK, WEAKEN, GRAB; GOOP if none), what it can reach. */
    private void turn(AbbiEntity abbi) {
        ServerPlayer on = abbi.targetFor(position());
        if (on == null) {
            return;
        }
        double far = horizontal(on.position());
        float[] chances = switch (EmotionUtil.get(this).family()) {
            case HAPPY -> new float[]{0.25F, 0.35F, 0.35F};
            case SAD -> new float[]{0.30F, 0.25F, 0.45F};
            case ANGRY -> new float[]{0.45F, 0.20F, 0.35F};
            default -> new float[]{0.40F, 0.30F, 0.30F};
        };
        if (far <= REACH && random.nextFloat() < chances[0]) {
            start(Act.SLAM, on);
        } else if (far <= REACH && random.nextFloat() < chances[1] && !on.hasEffect(ModEffects.VULNERABLE)) {
            start(Act.WEAKEN, on);
        } else if (far <= REACH && random.nextFloat() < chances[2] && held == null) {
            start(Act.GRAB, on);
        } else if (far <= GOOP_REACH) {
            start(Act.GOOP, on);
        }
    }

    /** That act begun on {@code on}: it rears back, a low growl. */
    private void start(Act act, ServerPlayer on) {
        act(act, on.position());
        target = on.getUUID();
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 0.7F, 1.5F);
    }

    /** Reared back: OMORI's animation over its target and its sound, unless it got away already (a swish: missed). */
    private void show(Act act) {
        ServerPlayer on = landsOn(act == Act.GOOP ? GOOP_REACH : REACH);
        if (on == null) {
            level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("blackspace.se.gen_swish"), SoundSource.HOSTILE, 0.8F, 0.8F);
            return;
        }
        int animation = switch (act) {
            case SLAM -> 123;
            case WEAKEN -> 129;
            case GRAB -> 197;
            default -> 291;
        };
        String sound = switch (act) {
            case SLAM -> "something.se.ba_basic_attack_solid";
            case WEAKEN -> "something.se.se_bs_scare3";
            case GRAB -> "something.se.ba_grab";
            default -> "something.se.ba_goop";
        };
        AbbiEntity.animate(this, on, animation);
        level().playSound(null, on.getX(), on.getY(), on.getZ(), TheAbyss.sound(sound), SoundSource.HOSTILE, 1.1F, 1);
    }

    private double horizontal(Vec3 to) {
        double dx = to.x - getX(), dz = to.z - getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private float mult() {
        return angry() ? ANGRY_HIT : 1;
    }

    /** Whom it aimed at, if still where it was aimed and in its reach (else it missed), or null. */
    @Nullable
    private ServerPlayer landsOn(double reach) {
        if (target == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        ServerPlayer on = level.getServer().getPlayerList().getPlayer(target);
        if (on == null || on.level() != level || !TheAbyss.there(on) || on.isCreative()) {
            return null;
        }
        Vec3 at = aim();
        double dx = on.getX() - at.x, dz = on.getZ() - at.z;
        return dx * dx + dz * dz <= DODGE * DODGE && horizontal(on.position()) <= reach + 1 ? on : null;
    }

    /** Its ATTACK lands: a hit. */
    private void slam(AbbiEntity abbi) {
        ServerPlayer on = landsOn(REACH);
        if (on != null && on.hurt(damageSources().mobAttack(this), damageTo(on, SLAM_SHARE * mult()))) {
            abbi.hit(on);
            AbbiEntity.shake(on);
        }
    }

    /** Its WEAKEN lands: its target's guard down, VULNERABLE (its next hit right in the HEART). */
    private void weaken() {
        ServerPlayer on = landsOn(REACH);
        if (on != null) {
            on.addEffect(new MobEffectInstance(ModEffects.VULNERABLE, 20 * 8, 0));
        }
    }

    /** Its GRAB lands: held a moment where it was, a hit whatever its DEFENSE, AFRAID (an OMORI: slowed instead). */
    private void grab(AbbiEntity abbi) {
        ServerPlayer on = landsOn(REACH);
        if (on == null) {
            return;
        }
        held = on.getUUID();
        heldUntil = tickCount + GRAB_HOLD;
        // (Held where it is now.)
        entityData.set(AIM, new Vector3f((float) on.getX(), (float) on.getY(), (float) on.getZ()));
        level().playSound(null, on.getX(), on.getY(), on.getZ(), TheAbyss.sound("something.se.se_bs_drowning"), SoundSource.HOSTILE, 1, 0.9F);
        if (on.hurt(damageSources().mobAttack(this), damageTo(on, GRAB_SHARE * mult(), true))) {
            abbi.hit(on);
            AbbiEntity.shake(on);
        }
        on.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, GRAB_HOLD, 9, false, false));
        on.addEffect(new MobEffectInstance(MobEffects.JUMP, GRAB_HOLD, 250, false, false));
        if (EmotionUtil.get(on).family() != Emotion.AFRAID) {
            EmotionUtil.setAndSync(on, Emotion.AFRAID);
        }
        if (EmotionUtil.get(on).family() != Emotion.AFRAID) {
            StatDowns.lower(on, ModEffects.SPEED_DOWN, 1, this);
        }
    }

    /** Whoever it holds, kept where it was grabbed. */
    private void holdWhoIsHeld() {
        if (held == null) {
            return;
        }
        Entity e = ((ServerLevel) level()).getEntity(held);
        if (!(e instanceof ServerPlayer on) || !on.isAlive() || tickCount >= heldUntil) {
            held = null;
            return;
        }
        Vec3 at = aim();
        if (on.position().distanceToSqr(at) > 0.04) {
            on.teleportTo(at.x, at.y, at.z);
        }
        on.setDeltaMovement(Vec3.ZERO);
    }

    /** Its GOOP lands: dark goo all over its target, from further off: its ATTACK, DEFENSE and SPEED down. */
    private void goop() {
        ServerPlayer on = landsOn(GOOP_REACH);
        if (on == null) {
            return;
        }
        AbbiEntity.shake(on);
        StatDowns.lower(on, ModEffects.ATTACK_DOWN, 1, this);
        StatDowns.lower(on, ModEffects.DEFENSE_DOWN, 1, this);
        StatDowns.lower(on, ModEffects.SPEED_DOWN, 1, this);
    }

    // ---------------------------------------------------------------- hit

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (rising()) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer player) {
            AbbiEntity abbi = abbi();
            if (abbi != null) {
                abbi.hit(player);
            }
        }
        return hurt;
    }

    /** For tests: that act now on whoever is nearest where it is aimed (OMORI's animation over it); its turns held off a while. */
    public void actForTests(Act act, Vec3 aim) {
        nextTurn = tickCount + 20 * 30;
        AbbiEntity abbi = abbi();
        ServerPlayer on = abbi == null ? null : abbi.targetFor(aim);
        if (on == null || act == Act.IDLE) {
            act(act, aim);
            return;
        }
        start(act, on);
    }

    /** For tests: its own turns held off a long while (or let go again). */
    public void holdTurnsForTests(boolean hold) {
        nextTurn = hold ? tickCount + 20 * 60 * 10 : tickCount + 10;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Slot", slot());
        if (owner != null) {
            tag.putUUID("Abbi", owner);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SLOT, tag.getInt("Slot"));
        owner = tag.hasUUID("Abbi") ? tag.getUUID("Abbi") : null;
    }
}
