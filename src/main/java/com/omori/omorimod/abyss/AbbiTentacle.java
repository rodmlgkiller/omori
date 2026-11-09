package com.omori.omorimod.abyss;

import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * One of ABBI's TENTACLES (OMORI's: up to four fight with her, each on its own; AbbiEntity raises them): rooted where it
 * rose in her lair, it acts on its own turns (faster than her: its SPEED 110 to her 90), as OMORI's AI picks (each tried in
 * turn, the last sure; its emotion's own chances):
 * <ul>
 * <li>ATTACK: rears back and slams down where its target stood (dodged by moving off: AbyssFoeKind's four tenths of
 * HEART);</li>
 * <li>WEAKEN: lets its target's guard down: VULNERABLE, the next hit right in the HEART (ModEffects.VULNERABLE);</li>
 * <li>GRAB: wraps round it: held a while, 100 of HEART whatever its DEFENSE, AFRAID (an OMORI, never AFRAID: slowed);</li>
 * <li>GOOP: drenches it in dark liquid, from further off: its ATTACK, DEFENSE and SPEED down.</li>
 * </ul>
 * ANGRY (ABBI's ATTACK ORDER) it hits harder. Beaten it sinks back into the ground; it gives nothing.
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

    /** Rising out of the ground, its turns (ticks); how far it reaches, how far its GOOP goes (blocks, from its foot). */
    public static final int RISE = 24, TURN = 46, WINDUP = 14, STRIKE_SHOWN = 10, GRAB_AT = 10, GRAB_HOLD = 40, GOOP_AT = 10, WEAKEN_AT = 8;
    public static final double REACH = 9, GOOP_REACH = 16, SLAM_RADIUS = 1.7;
    /** ANGRY (ABBI's ATTACK ORDER): its hits this much harder. */
    public static final float ANGRY_HIT = 1.35F;

    @Nullable
    private UUID owner;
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
            nextTurn = tickCount + RISE + 10 + slot() * 11;
        }
        int t = actTicks();
        Act act = act();
        // What it does, as it does it.
        if (act == Act.SLAM && t == WINDUP) {
            slam(abbi);
        } else if (act == Act.WEAKEN && t == WEAKEN_AT) {
            weaken();
        } else if (act == Act.GRAB && t == GRAB_AT) {
            grab(abbi);
        } else if (act == Act.GOOP && t == GOOP_AT) {
            goop();
        }
        if (act != Act.IDLE && t > WINDUP + STRIKE_SHOWN + (act == Act.GRAB ? GRAB_HOLD : 0)) {
            act(Act.IDLE, aim());
        }
        if (tickCount >= nextTurn && act() == Act.IDLE) {
            nextTurn = tickCount + TURN + random.nextInt(10);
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

    /** Its turn: as OMORI's AI tries them (ATTACK, WEAKEN, GRAB; GOOP sure), what it can reach. */
    private void turn(AbbiEntity abbi) {
        ServerPlayer target = abbi.targetFor(position());
        if (target == null) {
            return;
        }
        double far = horizontal(target.position());
        boolean angry = angry();
        float attack = angry ? 0.45F : 0.40F, weaken = angry ? 0.20F : 0.30F, grab = angry ? 0.35F : 0.30F;
        if (far <= REACH && random.nextFloat() < attack) {
            act(Act.SLAM, target.position());
            level().playSound(null, getX(), getY() + 4, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 0.6F, 1.4F);
        } else if (far <= REACH && random.nextFloat() < weaken) {
            act(Act.WEAKEN, target.getEyePosition());
        } else if (far <= REACH && random.nextFloat() < grab && !target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            act(Act.GRAB, target.position());
        } else if (far <= GOOP_REACH) {
            act(Act.GOOP, target.getEyePosition());
        }
    }

    private double horizontal(Vec3 to) {
        double dx = to.x - getX(), dz = to.z - getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private float mult() {
        return angry() ? ANGRY_HIT : 1;
    }

    /** Down where it aimed: whoever is still there is hit. */
    private void slam(AbbiEntity abbi) {
        Vec3 at = aim();
        ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 0.2, at.z, 24, 0.8, 0.1, 0.8, 0.05);
        level.playSound(null, at.x, at.y, at.z, TheAbyss.sound("blackspace.se.se_impact2"), SoundSource.HOSTILE, 1, 0.8F);
        for (Player player : level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(at, at).inflate(SLAM_RADIUS, 2.5, SLAM_RADIUS))) {
            double dx = player.getX() - at.x, dz = player.getZ() - at.z;
            if (dx * dx + dz * dz <= SLAM_RADIUS * SLAM_RADIUS && TheAbyss.there(player) && !player.isCreative()) {
                if (player.hurt(damageSources().mobAttack(this), damageTo(player, share() * mult())) && player instanceof ServerPlayer hitOne) {
                    abbi.hit(hitOne);
                }
            }
        }
    }

    /** Its target's guard down: VULNERABLE (its next hit right in the HEART). */
    private void weaken() {
        LivingEntity target = nearestAt(aim(), 3);
        if (target == null) {
            return;
        }
        target.addEffect(new MobEffectInstance(ModEffects.VULNERABLE, 20 * 8, 0));
        ((ServerLevel) level()).sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 1, target.getZ(), 16, 0.3, 0.5, 0.3, 0.02);
        level().playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("something.se.se_bs_scare3"), SoundSource.HOSTILE, 0.8F, 1.2F);
    }

    /** Wrapped round its target (if still there): held, 100 of HEART, AFRAID (an OMORI: slowed instead). */
    private void grab(AbbiEntity abbi) {
        LivingEntity target = nearestAt(aim(), 2.2);
        if (target == null) {
            return;
        }
        held = target.getUUID();
        heldUntil = tickCount + GRAB_HOLD;
        act(Act.GRAB, target.position());
        entityData.set(ACT_AT, (int) level().getGameTime() - GRAB_AT);
        level().playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("something.se.ba_grab"), SoundSource.HOSTILE, 1, 0.9F);
        if (target.hurt(damageSources().mobAttack(this), damageTo(target, AbyssFoeKind.GRAB_SHARE * mult(), true)) && target instanceof ServerPlayer player) {
            abbi.hit(player);
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, GRAB_HOLD, 9, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.JUMP, GRAB_HOLD, 250, false, false));
        if (EmotionUtil.get(target).family() != Emotion.AFRAID) {
            EmotionUtil.setAndSync(target, Emotion.AFRAID);
        }
        if (EmotionUtil.get(target).family() != Emotion.AFRAID) {
            StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, this);
        }
    }

    /** Whoever it holds, kept where it was grabbed. */
    private void holdWhoIsHeld() {
        if (held == null) {
            return;
        }
        Entity e = ((ServerLevel) level()).getEntity(held);
        if (!(e instanceof LivingEntity target) || !target.isAlive() || tickCount >= heldUntil) {
            held = null;
            return;
        }
        Vec3 at = aim();
        if (target.position().distanceToSqr(at) > 0.04) {
            if (target instanceof ServerPlayer player) {
                player.teleportTo(at.x, at.y, at.z);
            } else {
                target.setPos(at);
            }
        }
        target.setDeltaMovement(Vec3.ZERO);
    }

    /** Dark liquid at its target, from further off: its ATTACK, DEFENSE and SPEED down. */
    private void goop() {
        LivingEntity target = nearestAt(aim(), 3);
        if (target == null) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        Vec3 from = position().add(0, 5, 0), to = target.getEyePosition();
        for (int i = 0; i <= 12; i++) {
            Vec3 p = from.lerp(to, i / 12.0);
            level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
        level.sendParticles(ParticleTypes.SQUID_INK, to.x, to.y, to.z, 20, 0.3, 0.4, 0.3, 0.05);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("blackspace.se.ft_gross"), SoundSource.HOSTILE, 1, 1);
        StatDowns.lower(target, ModEffects.ATTACK_DOWN, 1, this);
        StatDowns.lower(target, ModEffects.DEFENSE_DOWN, 1, this);
        StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, this);
    }

    @Nullable
    private LivingEntity nearestAt(Vec3 at, double within) {
        Player best = null;
        double bestFar = within * within;
        for (Player player : level().getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(at, at).inflate(within + 2))) {
            // (Its middle or its eyes, whichever is nearer what it aimed at.)
            double d = Math.min(player.getBoundingBox().getCenter().distanceToSqr(at), player.getEyePosition().distanceToSqr(at));
            if (d <= bestFar && TheAbyss.there(player) && !player.isCreative() && horizontal(player.position()) <= GOOP_REACH + 2) {
                bestFar = d;
                best = player;
            }
        }
        return best;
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

    /** For tests: that act now, aimed there; its own turns held off a while. */
    public void actForTests(Act act, Vec3 aim) {
        nextTurn = tickCount + 20 * 30;
        act(act, aim);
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
