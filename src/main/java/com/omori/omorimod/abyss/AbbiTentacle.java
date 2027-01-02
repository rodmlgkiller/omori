package com.omori.omorimod.abyss;

import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.AbyssSheets;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * One of ABBI's TENTACLES, in OMORI's own picture of it fought (client/AbbiTentacleRenderer). Three kinds of them come up
 * out of the floor of her lair (AbbiEntity raises them all):
 * <p>
 * Those that fight beside her (OMORI's: up to four, each rooted in its own place, FIGHTER). Each acts on its own turns,
 * as OMORI's AI picks (each tried in turn, its emotion's own chances, GOOP if none), each with OMORI's own animation over
 * its target, landing on its frame (whoever got far enough away from where it was by then, or out of its reach: missed):
 * <ul>
 * <li>ATTACK (animation 123): a hit;</li>
 * <li>WEAKEN (129): its target's guard down: VULNERABLE, the next hit right in the HEART (effect/Vulnerable);</li>
 * <li>GRAB (197, DRAG DOWN): held a moment (a TENTACLE up out of the floor under it, coiled round it meanwhile), a hit
 * whatever its DEFENSE, AFRAID (an OMORI, never AFRAID: slowed);</li>
 * <li>GOOP (291): drenched in dark goo, from further off: its ATTACK, DEFENSE and SPEED down.</li>
 * </ul>
 * Those she guards herself with (the user's: GUARD): hit enough on one part of her body, she crosses two of them in front
 * of that part; what would hit her there hits them instead, till they are broken (hit hard enough: nothing of it reaches
 * her, the user's; that part is only not guarded again for a while), drawn back (her third guard: the oldest goes), or have
 * stood their while. Behind her unseen wall as she is, they are seen and aimed at by OMORI's skills as she is (SkillSight).
 * <p>
 * The one that comes for someone (the user's: GRABBER): up out of the floor in front of whoever she picks, it rears back
 * and grabs; whoever has not got away from it by then is held where it stands, the TENTACLE coiled round its body (the
 * user's: drawn so, client/AbbiTentacleRenderer; what of it is hit is all round whoever it holds too, so that one can
 * strike at it wherever it looks), and squeezed, hurt again and again, till the tentacle is broken or lets go; missed, it
 * stays up a moment, then sinks.
 * <p>
 * ANGRY (ABBI's ATTACK ORDER) they hit harder. Their hits are fairer than OMORI's (they never wait for OMORI's turn here).
 * Beaten they sink back into the floor; they give nothing.
 */
public class AbbiTentacle extends OmoriFoe implements com.omori.omorimod.skill.SkillSight {

    public enum Role {
        FIGHTER, GUARD, GRABBER
    }

    public enum Act {
        IDLE, SLAM, WEAKEN, GRAB, GOOP
    }

    private static final EntityDataAccessor<Integer> SLOT = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT_AT = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> ANGRY = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    /** The world's time it took hold of someone (held at {@link #aim} since), or 0: it holds nobody; and who (its entity's id). */
    private static final EntityDataAccessor<Integer> HELD_AT = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HELD_ID = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    /** How long it rears back before what it does now (ticks: {@link #TELL}, or as set); how long it takes coming up (a guard, the one that grabs). */
    private static final EntityDataAccessor<Integer> REARS = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RISES = SynchedEntityData.defineId(AbbiTentacle.class, EntityDataSerializers.INT);

    /** Rising out of the ground (ticks: those that fight beside her; a guard or the one that grabs, quicker); its turns, each so long give or take. */
    public static final int RISE = 24, QUICK_RISE = 12, TURN = 70, TURN_SPREAD = 20;
    /**
     * Each begins with it rearing back (ticks: whoever steps far enough away from where it was meanwhile is missed, OMORI's
     * animation not even shown); then OMORI's animation over its target, landing on its frame (ticks from its start: 15
     * frames a second: the second, the third, the fourth, the sixth); how long each goes on after; how long its GRAB holds,
     * how long its WEAKEN leaves one VULNERABLE.
     */
    public static final int TELL = 14, SLAM_AT = (int) (2 * 4 / 3F + 0.5F), WEAKEN_AT = (int) (3 * 4 / 3F + 0.5F), GRAB_AT = (int) (4 * 4 / 3F + 0.5F),
            GOOP_AT = (int) (6 * 4 / 3F + 0.5F), LASTS = 24, GRAB_HOLD = 20, WEAKEN_LASTS = 20 * 8;
    /** How far it reaches, how far its GOOP goes (blocks, from its foot); gone this far from where it was aimed, missed. */
    public static final double REACH = 7, GOOP_REACH = 12, DODGE = 2.5;
    /** Its hits' shares of a level 43 OMORI's HEART (its ATTACK; its GRAB, whatever the DEFENSE); ANGRY this much more. */
    public static final float SLAM_SHARE = 0.19F, GRAB_SHARE = 0.22F, ANGRY_HIT = 1.2F;

    /**
     * A guard: how long it stands (ticks), how many of a level 43 OMORI's hits break it, how tall what of it is hit is
     * (blocks), how far in front of her picture it stands and how thick what is hit is.
     */
    public static final int GUARD_LASTS = 20 * 12;
    public static final float GUARD_HITS = 4;
    public static final double GUARD_TALL = 6.6, GUARD_FRONT = 1.1, GUARD_THICK = 0.8;
    /**
     * The one that grabs: how near whoever it is after must still be as it grabs (blocks), how long it holds at most and
     * how often it squeezes (ticks), each squeeze's share of a level 43 OMORI's HEART, how many hits break it, how long it
     * stays up having missed (ticks), how tall it is; holding someone, how far round that one and how high what of it is
     * hit goes (blocks: its coils).
     */
    public static final double GRABBER_REACH = 2.6;
    public static final int HOLD = 80, SQUEEZE_EVERY = 10, MISSED_STAYS = 40;
    public static final float SQUEEZE_SHARE = 0.035F, GRABBER_HITS = 3, GRABBER_TALL = 5.2F;
    public static final double COILS_ROUND = 0.75, COILS_HIGH = 2.1;

    /** How high its HEART bar is over its foot (blocks: it is taller than anyone could see over). */
    public static final double BAR_AT = 3.2;

    @Nullable
    private UUID owner, target;
    private int nextTurn = -1, lands;
    @Nullable
    private UUID held;
    private int heldUntil, grabbedAt, missedAt = -1;
    /** A guard drawn back (not broken). */
    private boolean withdrawn;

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
        builder.define(ROLE, 0);
        builder.define(HELD_AT, 0);
        builder.define(HELD_ID, 0);
        builder.define(REARS, TELL);
        builder.define(RISES, QUICK_RISE);
    }

    @Override
    public FoeKind foeKind() {
        return AbyssFoeKind.TENTACLE;
    }

    @Override
    protected float hits() {
        return switch (role()) {
            case GUARD -> GUARD_HITS;
            case GRABBER -> GRABBER_HITS;
            default -> super.hits();
        };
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

    public Role role() {
        Role[] all = Role.values();
        return all[Math.floorMod(entityData.get(ROLE), all.length)];
    }

    /** Its place among those that fight beside her (0 to 3); a guard: the part of her body it guards. */
    public int slot() {
        return entityData.get(SLOT);
    }

    void setSlot(int slot, UUID abbi) {
        entityData.set(SLOT, slot);
        owner = abbi;
    }

    /** One of the other kinds (a guard of that part of her; the one that grabs: after that one), hers. */
    void setRole(Role role, int slot, UUID abbi, @Nullable UUID after) {
        entityData.set(ROLE, role.ordinal());
        setSlot(slot, abbi);
        target = after;
        refreshDimensions();
        // (Its HEART: its own kind's.)
        applyLevel();
        setHealth(getMaxHealth());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ROLE.equals(key) || SLOT.equals(key) || HELD_AT.equals(key) || AIM.equals(key) && holding()) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return role() == Role.GRABBER ? EntityDimensions.fixed(1.1F, GRABBER_TALL) : super.getDefaultDimensions(pose);
    }

    /**
     * A guard: what of it is hit lies across the part of her body it guards, in front of her (not its kind's square). The
     * one that grabs, holding someone: its coils round that one too (whoever it holds strikes at it wherever it looks).
     */
    @Override
    protected AABB makeBoundingBox() {
        if (role() == Role.GUARD) {
            double[] across = AbbiEntity.partAcross(slot());
            double x = AbbiEntity.FACE_X - GUARD_FRONT;
            return new AABB(x - GUARD_THICK / 2, getY(), across[0] + 0.15, x + GUARD_THICK / 2, getY() + GUARD_TALL, across[1] - 0.15);
        }
        AABB box = super.makeBoundingBox();
        if (role() == Role.GRABBER && holding()) {
            Vec3 at = aim();
            box = box.minmax(new AABB(at.x - COILS_ROUND, at.y, at.z - COILS_ROUND, at.x + COILS_ROUND, at.y + COILS_HIGH, at.z + COILS_ROUND));
        }
        return box;
    }

    /** A guard, behind ABBI's unseen wall as she is: aimed at wherever of it is before one's eyes, seen through that wall. */
    @Override
    public Vec3 aimedAt(Vec3 eye, Vec3 look) {
        AABB box = getBoundingBox();
        return role() == Role.GUARD ? box.clip(eye, eye.add(look.scale(32))).orElseGet(box::getCenter) : box.getCenter();
    }

    @Override
    public boolean seenBy(net.minecraft.world.entity.LivingEntity viewer) {
        return role() == Role.GUARD ? AbbiEntity.seenPastWall(viewer, aimedAt(viewer.getEyePosition(), viewer.getViewVector(1)))
                : viewer.hasLineOfSight(this);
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

    /** ANGRY at her order, or no more (then what it is set to feel, or nothing). */
    void setAngry(boolean angry) {
        entityData.set(ANGRY, angry);
        EmotionUtil.setAndSync(this, angry ? Emotion.ANGRY : rules().emotion() != null ? rules().emotion() : Emotion.NEUTRAL);
    }

    /** Whether it holds someone now (the one that grabs; one of those that fight beside her, its GRAB's moment): {@link #aim} is where. */
    public boolean holding() {
        return entityData.get(HELD_AT) != 0;
    }

    /** How long it has held whoever it holds (ticks, {@code partial} of one on; holding nobody: 0). */
    public float heldTicks(float partial) {
        int at = entityData.get(HELD_AT);
        return at == 0 ? 0 : Math.max(0, (int) level().getGameTime() - at + partial);
    }

    /** Whoever it holds now, as this side knows it (its coils are drawn round where that one is seen: client/AbbiTentacleRenderer), or null. */
    @Nullable
    public Entity heldOne() {
        int id = entityData.get(HELD_ID);
        return holding() && id != 0 ? level().getEntity(id) : null;
    }

    private void setHolding(@Nullable Entity who) {
        entityData.set(HELD_ID, who == null ? 0 : who.getId());
        entityData.set(HELD_AT, who != null ? Math.max(1, (int) level().getGameTime()) : 0);
    }

    /**
     * Whoever it holds doesn't budge: what a hit of its own would shove it (told to whoever plays it, who moves itself) is
     * taken back at once, so it stays in the middle of its coils.
     */
    private static void still(ServerPlayer on) {
        on.setDeltaMovement(Vec3.ZERO);
        on.hurtMarked = true;
    }

    /** How long it takes coming up out of the ground (ticks). */
    public int riseTicks() {
        return role() == Role.FIGHTER ? RISE : entityData.get(RISES);
    }

    /** How long it rears back before what it does now (ticks). */
    public int rearsFor() {
        return entityData.get(REARS);
    }

    /** The one that grabs: seen coming for {@code ticks} altogether, up out of the floor and then reared back, each its part of them. */
    void comesIn(int ticks) {
        int rises = Math.max(1, Math.round(ticks * QUICK_RISE / (float) (QUICK_RISE + TELL)));
        entityData.set(RISES, rises);
        entityData.set(REARS, Math.max(0, ticks - rises));
    }

    /** Still coming up out of the ground (untouchable meanwhile). */
    public boolean rising() {
        return tickCount < riseTicks();
    }

    private void act(Act act, Vec3 aim) {
        entityData.set(ACT, act.ordinal());
        entityData.set(ACT_AT, (int) level().getGameTime());
        entityData.set(AIM, new Vector3f((float) aim.x, (float) aim.y, (float) aim.z));
        FoeSkill skill = skillOf(act);
        if (skill != null && role() == Role.FIGHTER) {
            // (OMORI's animation lands on its frame: seen coming for longer, or for less, it is how long it rears back that is.)
            int warns = rules().warning(skill);
            entityData.set(REARS, Math.max(1, warns - (skill.warning() - TELL)));
            lands = Math.max(rearsFor(), warns);
        }
    }

    /** What that is in the settings (omori-foes.toml), or null: nothing of them. */
    @Nullable
    private static FoeSkill skillOf(Act act) {
        return switch (act) {
            case SLAM -> AbyssSheets.TENTACLE_SLAM;
            case WEAKEN -> AbyssSheets.TENTACLE_WEAKEN;
            case GRAB -> AbyssSheets.TENTACLE_GRAB;
            case GOOP -> AbyssSheets.TENTACLE_GOOP;
            default -> null;
        };
    }

    // (The one that grabs is something she does: whom it is for, and how hard it is on them, as set of her.)

    @Override
    public boolean spares(LivingEntity one) {
        AbbiEntity abbi = role() == Role.GRABBER ? abbi() : null;
        return abbi != null ? abbi.spares(one) : super.spares(one);
    }

    @Override
    public float asSet(Entity target, float damage) {
        AbbiEntity abbi = role() == Role.GRABBER ? abbi() : null;
        return abbi != null ? abbi.asSet(target, damage) : super.asSet(target, damage);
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
                withdraw();
            }
            return;
        }
        switch (role()) {
            case GUARD -> {
                // (Stood its while: drawn back.)
                if (tickCount > abbi.rules().lasts(AbyssSheets.ABBI_GUARD, GUARD_LASTS)) {
                    withdraw();
                }
            }
            case GRABBER -> grabber(abbi);
            default -> fighter(abbi);
        }
    }

    /** One of those that fight beside her: its own turns. */
    private void fighter(AbbiEntity abbi) {
        holdWhoIsHeld();
        if (nextTurn < 0) {
            nextTurn = tickCount + RISE + rules().wait(20 + slot() % AbbiEntity.TENTACLES * 17);
        }
        int t = actTicks();
        Act act = act();
        // What it does: reared back, OMORI's animation over its target, landing on its frame.
        if (act != Act.IDLE && t == rearsFor()) {
            show(act);
        }
        if (act != Act.IDLE && t == lands) {
            switch (act) {
                case SLAM -> slam(abbi);
                case WEAKEN -> weaken();
                case GRAB -> grab(abbi);
                default -> goop();
            }
        }
        if (act != Act.IDLE && t > rearsFor() + LASTS + (act == Act.GRAB ? rules().lasts(AbyssSheets.TENTACLE_GRAB, GRAB_HOLD) : 0)) {
            act(Act.IDLE, aim());
        }
        if (tickCount >= nextTurn && act() == Act.IDLE) {
            int pause = TURN + random.nextInt(TURN_SPREAD);
            nextTurn = tickCount + rules().wait(pause);
            turn(abbi);
            if (act() == Act.SLAM) {
                nextTurn = tickCount + rules().waitBasic(pause);
            }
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
        ServerPlayer on = abbi.targetFor(position(), this::after);
        // (Whoever the one that grabs holds can't step away: left alone meanwhile.)
        if (on == null || abbi.seized(on)) {
            return;
        }
        double far = horizontal(on.position());
        float[] chances = switch (EmotionUtil.get(this).family()) {
            case HAPPY -> new float[]{0.25F, 0.35F, 0.35F};
            case SAD -> new float[]{0.30F, 0.25F, 0.45F};
            case ANGRY -> new float[]{0.45F, 0.20F, 0.35F};
            default -> new float[]{0.40F, 0.30F, 0.30F};
        };
        boolean near = far <= REACH;
        Act pick = near && random.nextFloat() < chances[0] ? Act.SLAM
                : near && random.nextFloat() < chances[1] && !on.hasEffect(ModEffects.VULNERABLE) ? Act.WEAKEN
                : near && random.nextFloat() < chances[2] && held == null ? Act.GRAB
                : far <= GOOP_REACH ? Act.GOOP : Act.IDLE;
        pick = asOften(pick, chances, near, on);
        if (pick != Act.IDLE) {
            start(pick, on);
        }
    }

    /**
     * {@code pick}, each of them as often as set: one that is to come less often, now and then its ATTACK instead (out of its
     * reach: nothing); more often, now and then that one instead of its ATTACK.
     */
    private Act asOften(Act pick, float[] chances, boolean near, ServerPlayer on) {
        FoeRules rules = rules();
        if (pick == Act.IDLE) {
            return pick;
        }
        if (pick != Act.SLAM) {
            float often = rules.often(skillOf(pick));
            return often >= 1 || random.nextFloat() < often ? pick : near ? Act.SLAM : Act.IDLE;
        }
        // (Of a hundred turns, how many more of each: as many as it has as it comes, tried one after another, so many times.)
        float weaken = (1 - chances[0]) * chances[1], grab = (1 - chances[0] - weaken) * chances[2], goop = 1 - chances[0] - weaken - grab;
        weaken *= on.hasEffect(ModEffects.VULNERABLE) ? 0 : Math.max(0, rules.often(AbyssSheets.TENTACLE_WEAKEN) - 1);
        grab *= held != null ? 0 : Math.max(0, rules.often(AbyssSheets.TENTACLE_GRAB) - 1);
        goop *= Math.max(0, rules.often(AbyssSheets.TENTACLE_GOOP) - 1);
        if (weaken + grab + goop <= 0) {
            return pick;
        }
        float at = random.nextFloat() * Math.max(chances[0], weaken + grab + goop);
        return at < weaken ? Act.WEAKEN : at < weaken + grab ? Act.GRAB : at < weaken + grab + goop ? Act.GOOP : pick;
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
        // (Seen coming for less than that takes to its blow: that much faster up to it.)
        FoeSkill its = skillOf(act);
        int strikes = its == null ? 0 : its.warning() - TELL;
        AbbiEntity.animate(this, on, animation, strikes, Math.min(strikes, lands - rearsFor()));
        level().playSound(null, on.getX(), on.getY(), on.getZ(), TheAbyss.sound(sound), SoundSource.HOSTILE, 1.1F, 1);
    }

    private double horizontal(Vec3 to) {
        double dx = to.x - getX(), dz = to.z - getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private float mult() {
        return angry() ? ANGRY_HIT : 1;
    }

    /** Whom it is after now, if still there, or null. */
    @Nullable
    private ServerPlayer after() {
        if (target == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        ServerPlayer on = level.getServer().getPlayerList().getPlayer(target);
        return on == null || on.level() != level || !TheAbyss.there(on) ? null : on;
    }

    /** Whom it aimed at, if still where it was aimed and in its reach (else it missed), or null. */
    @Nullable
    private ServerPlayer landsOn(double reach) {
        ServerPlayer on = after();
        if (on == null) {
            return null;
        }
        Vec3 at = aim();
        double dx = on.getX() - at.x, dz = on.getZ() - at.z;
        return dx * dx + dz * dz <= DODGE * DODGE && horizontal(on.position()) <= reach + 1 ? on : null;
    }

    /** Its ATTACK lands: a hit. */
    private void slam(AbbiEntity abbi) {
        ServerPlayer on = landsOn(REACH);
        if (on != null && on.hurt(damageSources().mobAttack(this), damageTo(on, rules().share(AbyssSheets.TENTACLE_SLAM) * mult()))) {
            abbi.hit(on);
            AbbiEntity.shake(on);
        }
    }

    /** Its WEAKEN lands: its target's guard down, VULNERABLE (its next hit right in the HEART). */
    private void weaken() {
        ServerPlayer on = landsOn(REACH);
        int lasts = rules().lasts(AbyssSheets.TENTACLE_WEAKEN, WEAKEN_LASTS);
        if (on != null && lasts > 0) {
            on.addEffect(new MobEffectInstance(ModEffects.VULNERABLE, lasts, 0));
        }
    }

    /** Its GRAB lands: held a moment where it was, a hit whatever its DEFENSE, AFRAID (an OMORI: slowed instead). */
    private void grab(AbbiEntity abbi) {
        ServerPlayer on = landsOn(REACH);
        if (on == null) {
            return;
        }
        held = on.getUUID();
        int hold = rules().lasts(AbyssSheets.TENTACLE_GRAB, GRAB_HOLD);
        heldUntil = tickCount + hold;
        // (Held where it is now, coiled round meanwhile.)
        entityData.set(AIM, new Vector3f((float) on.getX(), (float) on.getY(), (float) on.getZ()));
        setHolding(on);
        level().playSound(null, on.getX(), on.getY(), on.getZ(), TheAbyss.sound("something.se.se_bs_drowning"), SoundSource.HOSTILE, 1, 0.9F);
        if (on.hurt(damageSources().mobAttack(this), damageTo(on, rules().share(AbyssSheets.TENTACLE_GRAB) * mult(), true))) {
            abbi.hit(on);
            AbbiEntity.shake(on);
        }
        still(on);
        roots(on, hold);
        if (EmotionUtil.get(on).family() != Emotion.AFRAID) {
            EmotionUtil.setAndSync(on, Emotion.AFRAID);
        }
        if (EmotionUtil.get(on).family() != Emotion.AFRAID) {
            StatDowns.lower(on, ModEffects.SPEED_DOWN, 1, this);
        }
    }

    /** That one can't walk nor jump for so long (held). */
    private static void roots(ServerPlayer on, int ticks) {
        if (ticks > 0) {
            on.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, false));
            on.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 250, false, false));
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
            setHolding(null);
            return;
        }
        keep(on);
    }

    /** That one kept where it is held ({@link #aim}). */
    private void keep(ServerPlayer on) {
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
        lowers(on, ModEffects.ATTACK_DOWN);
        lowers(on, ModEffects.DEFENSE_DOWN);
        lowers(on, ModEffects.SPEED_DOWN);
    }

    /** That stat of that one's a tier down (effect/StatDowns), for as long as set. */
    private void lowers(ServerPlayer on, Holder<MobEffect> stat) {
        int lasts = rules().lasts(AbyssSheets.TENTACLE_GOOP, StatDowns.TICKS);
        if (lasts == StatDowns.TICKS) {
            StatDowns.lower(on, stat, 1, this);
        } else if (lasts > 0) {
            on.addEffect(new MobEffectInstance(stat, lasts, Math.min(StatDowns.MAX_TIER, StatDowns.tier(on, stat) + 1) - 1), this);
            com.omori.omorimod.sound.ModSounds.playAt(on, com.omori.omorimod.sound.ModSounds.STAT_DOWN);
        }
    }

    // ---------------------------------------------------------------- the one that grabs

    /**
     * The one that comes for someone: up (QUICK_RISE), reared back (TELL; as set: comesIn), then it grabs: whoever it is after,
     * still within its reach, is held where it stands and squeezed every so often, till this is broken or has held long
     * enough; missed, it stays up a moment (to be hit), then sinks.
     */
    private void grabber(AbbiEntity abbi) {
        ServerPlayer on = after();
        if (held != null) {
            if (on == null || !on.isAlive() || OmoriDefeat.active(on) || tickCount >= heldUntil) {
                letGo();
                withdraw();
                return;
            }
            keep(on);
            if (tickCount > grabbedAt && (tickCount - grabbedAt) % SQUEEZE_EVERY == 0) {
                level().playSound(null, on.getX(), on.getY(), on.getZ(), TheAbyss.sound("blackspace.se.ft_gross"), SoundSource.HOSTILE, 0.8F, 0.7F);
                if (on.hurt(damageSources().mobAttack(this), damageTo(on, abbi.rules().share(AbyssSheets.ABBI_SEIZE) * mult()))) {
                    abbi.hit(on);
                    AbbiEntity.shake(on);
                }
                still(on);
            }
            return;
        }
        if (missedAt >= 0) {
            if (tickCount - missedAt > MISSED_STAYS) {
                withdraw();
            }
            return;
        }
        if (tickCount == riseTicks()) {
            // (Up: it rears back over whoever it is after.)
            act(Act.GRAB, on != null ? on.position() : position());
            level().playSound(null, getX(), getY() + 2, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 0.9F, 1.6F);
        }
        if (tickCount == riseTicks() + rearsFor()) {
            if (on != null && horizontal(on.position()) <= GRABBER_REACH && on.getY() < getY() + 3) {
                seize(abbi, on);
            } else {
                missedAt = tickCount;
                act(Act.IDLE, position());
                level().playSound(null, getX(), getY() + 2, getZ(), TheAbyss.sound("blackspace.se.gen_swish"), SoundSource.HOSTILE, 1, 0.7F);
            }
        }
    }

    /** It has that one: held where it stands (OMORI's GRAB animation over it), squeezed from now on. */
    private void seize(AbbiEntity abbi, ServerPlayer on) {
        held = on.getUUID();
        int hold = abbi.rules().lasts(AbyssSheets.ABBI_SEIZE, HOLD);
        heldUntil = tickCount + hold;
        grabbedAt = tickCount;
        entityData.set(AIM, new Vector3f((float) on.getX(), (float) on.getY(), (float) on.getZ()));
        setHolding(on);
        AbbiEntity.animate(this, on, 197);
        level().playSound(null, on.getX(), on.getY(), on.getZ(), TheAbyss.sound("something.se.ba_grab"), SoundSource.HOSTILE, 1.1F, 1);
        level().playSound(null, on.getX(), on.getY(), on.getZ(), TheAbyss.sound("something.se.se_bs_drowning"), SoundSource.HOSTILE, 1, 0.9F);
        roots(on, hold);
        abbi.hit(on);
        AbbiEntity.shake(on);
    }

    /** Whoever it held is free (to move again at once). */
    private void letGo() {
        if (held != null && level() instanceof ServerLevel level && level.getEntity(held) instanceof ServerPlayer on) {
            on.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            on.removeEffect(MobEffects.JUMP);
        }
        held = null;
        setHolding(null);
    }

    /** Whether it holds that one now (the one that grabs; one of the others, its GRAB's moment). */
    public boolean holds(Entity who) {
        return held != null && held.equals(who.getUUID());
    }

    /** For tests: whether it has grabbed at someone and missed. */
    public boolean missedForTests() {
        return missedAt >= 0;
    }

    // ---------------------------------------------------------------- hit, broken, drawn back

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (rising() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer player) {
            AbbiEntity abbi = abbi();
            if (abbi != null) {
                abbi.hit(player);
                // (Hers: as if it were she who was hit.)
                abbi.provoked(player);
            }
        }
        return hurt;
    }

    /** Back down into the floor without having been broken (its while over, her fight over, another guard in its place). */
    void withdraw() {
        if (!isAlive() || withdrawn) {
            return;
        }
        withdrawn = true;
        letGo();
        kill();
    }

    @Override
    public void die(DamageSource source) {
        boolean broken = !withdrawn;
        withdrawn = true;
        letGo();
        super.die(source);
        // A guard broken (not drawn back): she is hurt by it, that part of her open a while.
        if (broken && role() == Role.GUARD) {
            AbbiEntity abbi = abbi();
            if (abbi != null) {
                abbi.guardBroken(slot());
            }
        }
    }

    /** For tests: that act now on whoever is nearest where it is aimed (OMORI's animation over it); its turns held off a while. */
    public void actForTests(Act act, Vec3 aim) {
        nextTurn = tickCount + 20 * 60 * 10;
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
        tag.putInt("Role", role().ordinal());
        if (owner != null) {
            tag.putUUID("Abbi", owner);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // (Its kind first: its HEART goes by it.)
        entityData.set(ROLE, tag.getInt("Role"));
        entityData.set(SLOT, tag.getInt("Slot"));
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Abbi") ? tag.getUUID("Abbi") : null;
    }
}
