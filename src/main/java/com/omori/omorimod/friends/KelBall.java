package com.omori.omorimod.friends;

import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.FriendSheets;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * One of KEL?'s balls (OMORI's own drawings of them: dw_kel_throw), in an arc to whoever he throws it at. A common one hits
 * once, or misses, and is left on the ground a while. The one he charges bounces ten times: off a surface (or another of
 * the three) it goes for its target again; having hit its target, off to some surface, and from there at it once more (the
 * user, 2026-12-23: "un pelotazo que rebotara en superficies o entidades hasta 10 veces para golpear al jugador, si golpea a
 * la entidad objetivo rebotara hacia otra superficie"). All of it reckoned by the server; the client draws where it is.
 */
public class KelBall extends Projectile {

    /** Which drawing (its cell in dw_kel_throw: column, row; how tall it is there and the row its middle is on, px). */
    public enum Look {
        BASEBALL(9, 0, 6, 16), FOOTBALL(9, 1, 7, 16), BASKETBALL(10, 1, 11, 16), VOLLEYBALL(9, 2, 11, 16), SOCCER(10, 2, 11, 16), BOWLING(11, 2, 11, 16), GLOBE(9, 3, 11, 16);

        public final int column, row, height, middle;

        Look(int column, int row, int height, int middle) {
            this.column = column;
            this.row = row;
            this.height = height;
            this.middle = middle;
        }
    }

    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(KelBall.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CHARGED = SynchedEntityData.defineId(KelBall.class, EntityDataSerializers.BOOLEAN);
    /** Come to rest: on the ground, soon gone (client: fading). */
    private static final EntityDataAccessor<Boolean> RESTS = SynchedEntityData.defineId(KelBall.class, EntityDataSerializers.BOOLEAN);

    /** How many times the charged one bounces; how fast each goes (blocks a tick) and falls. */
    public static final int BOUNCES = 10;
    private static final double SPEED = 1.0, CHARGED_SPEED = 1.35, FALLS = 0.07;
    /** The charged one's hits: the first, and those after it (shares of HEART of an OMORI of its level). */
    public static final float CHARGED_SHARE = 0.10F, AGAIN_SHARE = 0.06F;
    /** Falling slower than this onto something, it bounces no more (a bounce gives it back up to 0.28: under that it would never end). */
    private static final double SETTLES = 0.32;
    /** On the ground so long (ticks), the last of them fading. */
    public static final int RESTS_TICKS = 90, FADES_TICKS = 15;
    private static final int LONGEST = 240;
    private static final Vector3f VIOLET = new Vector3f(0.45F, 0.12F, 1), WHITE = new Vector3f(1, 1, 1);

    @Nullable
    private LivingEntity target;
    private int bouncesLeft, hits, restingSince = -1;
    /** Whoever it hit last, and when: not hit again while it is still getting off them. */
    @Nullable
    private Entity last;
    private int lastAt;
    /** Off its target just now: to a surface first, not at it. */
    private boolean goesToSurface;
    /** Done with hitting: only falling to the ground now. */
    private boolean spent;
    /** Client: where the server has it, and when it came to rest. */
    @Nullable
    private Vec3 told;
    private int restsSince;

    public KelBall(EntityType<? extends KelBall> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static KelBall thrown(KelBoss kel, LivingEntity target) {
        KelBall ball = make(kel, target);
        Look[] looks = Look.values();
        ball.entityData.set(LOOK, looks[kel.getRandom().nextInt(looks.length)].ordinal());
        // (A little ahead of whoever runs, a little off: he is quick, not sure.)
        ball.setDeltaMovement(ball.arc(ball.ahead(0.6).add(off(kel, 0.35), off(kel, 0.25), off(kel, 0.35)), SPEED));
        return ball;
    }

    static KelBall charged(KelBoss kel, LivingEntity target) {
        KelBall ball = make(kel, target);
        ball.entityData.set(LOOK, Look.BOWLING.ordinal());
        ball.entityData.set(CHARGED, true);
        ball.bouncesLeft = BOUNCES;
        ball.setDeltaMovement(ball.arc(ball.ahead(0.85), CHARGED_SPEED));
        return ball;
    }

    private static KelBall make(KelBoss kel, LivingEntity target) {
        KelBall ball = new KelBall(FriendEntities.KEL_BALL.get(), kel.level());
        ball.setOwner(kel);
        ball.target = target;
        Vec3 hand = kel.hand();
        ball.moveTo(hand.x, hand.y, hand.z);
        return ball;
    }

    private static double off(KelBoss kel, double most) {
        return (kel.getRandom().nextDouble() * 2 - 1) * most;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, 0);
        builder.define(CHARGED, false);
        builder.define(RESTS, false);
    }

    public Look look() {
        return Look.values()[Mth.clamp(entityData.get(LOOK), 0, Look.values().length - 1)];
    }

    public boolean charged() {
        return entityData.get(CHARGED);
    }

    public boolean rests() {
        return entityData.get(RESTS);
    }

    /** Client: how much of it is still there on the ground (1, then fading to 0). */
    public float left(float partialTick) {
        return !rests() ? 1 : Mth.clamp((RESTS_TICKS - (tickCount + partialTick - restsSince)) / FADES_TICKS, 0, 1);
    }

    /** For tests: its bounces left, and how many times it has hit its target. */
    public int bouncesLeft() {
        return bouncesLeft;
    }

    public int hits() {
        return hits;
    }

    // ---------------------------------------------------------------- where to

    static Vec3 middle(LivingEntity of) {
        return of.position().add(0, of.getBbHeight() * 0.55, 0);
    }

    /** Whether a ball goes straight from there to there: nothing in its way, nor a little to either side of it. */
    static boolean clear(Entity by, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from), aside = new Vec3(-way.z, 0, way.x).normalize().scale(0.25);
        for (Vec3 off : new Vec3[]{aside, aside.scale(-1)}) {
            if (by.level().clip(new ClipContext(from.add(off), to.add(off), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by)).getType()
                    != HitResult.Type.MISS) {
                return false;
            }
        }
        return true;
    }

    /** Its target's middle, {@code much} of the way to where it will be when the ball gets there. */
    private Vec3 ahead(double much) {
        Vec3 at = middle(target);
        Vec3 goes = target.position().subtract(target.xOld, target.yOld, target.zOld).multiply(1, 0, 1);
        if (target instanceof net.minecraft.server.level.ServerPlayer player) {
            goes = player.getKnownMovement().multiply(1, 0, 1);
        }
        double ticks = at.distanceTo(position()) / (charged() ? CHARGED_SPEED : SPEED);
        return at.add(goes.scale(Math.min(ticks, 12) * much));
    }

    /** The throw that gets it to {@code to} in an arc, so fast. */
    private Vec3 arc(Vec3 to, double speed) {
        Vec3 way = to.subtract(position());
        double ticks = Math.max(3, Math.ceil(way.length() / speed));
        // (Moved, then falling: what it falls by, over so many ticks.)
        return way.scale(1 / ticks).add(0, FALLS * (ticks - 1) / 2, 0);
    }

    /** Some surface about it, off its target, that its target is seen from: the ground, a trunk, a wall. */
    private Vec3 surface() {
        Vec3 best = null;
        for (int i = 0; i < 16; i++) {
            Vec3 way = Vec3.directionFromRotation(random.nextFloat() * 50 - 5, random.nextFloat() * 360);
            BlockHitResult hit = level().clip(new ClipContext(position(), position().add(way.scale(11)), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this));
            double d = hit.getType() == HitResult.Type.MISS ? 0 : hit.getLocation().distanceTo(position());
            if (d > 2.5) {
                // (Into it a little, so that it does get there. A trunk or a wall rather than the ground.)
                Vec3 off = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.3));
                boolean sees = target != null && clear(this, off, middle(target)), wall = hit.getDirection().getAxis().isHorizontal();
                if (best == null || sees) {
                    best = hit.getLocation().add(way.scale(0.4));
                }
                if (sees && (wall || i > 8)) {
                    break;
                }
            }
        }
        return best != null ? best : position().add(random.nextGaussian() * 4, -3, random.nextGaussian() * 4);
    }

    // ---------------------------------------------------------------- every tick

    @Override
    protected double getDefaultGravity() {
        return FALLS;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        told = new Vec3(x, y, z);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (RESTS.equals(key)) {
            restsSince = tickCount;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (told != null) {
                setPos(told);
            }
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (restingSince >= 0) {
            if (tickCount - restingSince > RESTS_TICKS) {
                discard();
            }
            return;
        }
        if (tickCount > LONGEST || getY() < level.getMinBuildHeight()) {
            discard();
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit instanceof EntityHitResult on && on.getEntity() instanceof LivingEntity one) {
            // (Where it gets to them: the game's own hit says only where they stand, their feet.)
            Vec3 at = one.getBoundingBox().inflate(0.3).clip(position(), position().add(getDeltaMovement())).orElse(position());
            setPos(at.x, Math.max(at.y, one.getY() + 0.4), at.z);
            last = one;
            lastAt = tickCount;
            hits(level, one);
        } else if (hit instanceof BlockHitResult on && hit.getType() != HitResult.Type.MISS) {
            if (on.isInside()) {
                // (In the block itself: up onto it.)
                double top = on.getBlockPos().getY() + level.getBlockState(on.getBlockPos()).getCollisionShape(level, on.getBlockPos()).max(net.minecraft.core.Direction.Axis.Y);
                on = new BlockHitResult(new Vec3(getX(), Math.max(getY(), top), getZ()), net.minecraft.core.Direction.UP, on.getBlockPos(), false);
            }
            Vec3 out = Vec3.atLowerCornerOf(on.getDirection().getNormal());
            setPos(on.getLocation().add(out.scale(getBbWidth() / 2 + 0.02)));
            surfaceHit(level, on, out);
        } else {
            setPos(position().add(getDeltaMovement()));
            setDeltaMovement(getDeltaMovement().add(0, -FALLS, 0));
        }
        if (charged()) {
            level.sendParticles(new DustParticleOptions(VIOLET, 1.5F), xo, yo + 0.25, zo, 3, 0.08, 0.08, 0.08, 0);
            level.sendParticles(new DustParticleOptions(WHITE, 0.8F), (xo + getX()) / 2, (yo + getY()) / 2 + 0.25, (zo + getZ()) / 2, 2, 0.05, 0.05, 0.05, 0);
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!(entity instanceof LivingEntity one) || !one.isAlive() || one.isSpectator() || one == last && tickCount - lastAt < 6) {
            return false;
        }
        if (one instanceof OmoriFoe) {
            // (Off the other two, or KEL himself once well out of his hand: only the one that bounces.)
            return charged() && (one != getOwner() ? tickCount > 1 : tickCount > 8) && one instanceof FriendBoss;
        }
        return !spent && one.isPickable() && !(goesToSurface && one == target);
    }

    private void hits(ServerLevel level, LivingEntity one) {
        KelBoss kel = getOwner() instanceof KelBoss k ? k : null;
        boolean prey = OmoriFoe.prey(one);
        if (prey && kel != null) {
            float share = charged() ? (hits == 0 ? CHARGED_SHARE : AGAIN_SHARE) * kel.rules().power(FriendSheets.KEL_CHARGE) : kel.rules().share(FriendSheets.KEL_THROW);
            if (one.hurt(damageSources().mobProjectile(this, kel), kel.damageTo(one, share))) {
                Vec3 way = getDeltaMovement().multiply(1, 0, 1).normalize();
                one.knockback(charged() ? 0.5 : 0.35, -way.x, -way.z);
                one.hurtMarked = true;
                kel.showAnimation(one, "something:123");
            }
            hits++;
        }
        sound("something.se.ba_basic_attack_solid", 1.1F, charged() ? 1.2F : 1.4F);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.2, getZ(), 8, 0.2, 0.2, 0.2, 0.3);
        if (!charged()) {
            // Off whoever it hit, to the ground.
            Vec3 back = getDeltaMovement();
            setDeltaMovement(-back.x * 0.18, 0.22, -back.z * 0.18);
            spent = true;
            setPos(xo, yo, zo);
            return;
        }
        if (--bouncesLeft <= 0 || target == null) {
            spend();
            return;
        }
        if (prey) {
            // (Its target hit: off to some surface first.)
            goesToSurface = true;
            setDeltaMovement(arc(surface(), CHARGED_SPEED));
        } else {
            atTarget();
        }
    }

    private void surfaceHit(ServerLevel level, BlockHitResult on, Vec3 out) {
        goesToSurface = false;
        if (charged() && bouncesLeft > 0) {
            bouncesLeft--;
            sound("something.se.ba_basic_attack_soft", 1.2F, 0.8F + 0.09F * (BOUNCES - bouncesLeft));
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 5, 0.12, 0.05, 0.12, 0.05);
            if (bouncesLeft > 0 && target != null && target.isAlive() && target.level() == level && !target.isSpectator()) {
                atTarget();
                return;
            }
            spend();
            return;
        }
        Vec3 v = getDeltaMovement();
        if (on.getDirection() == net.minecraft.core.Direction.UP) {
            if (Math.abs(v.y) < SETTLES && on.getLocation().y > com.omori.omorimod.headspace.HsWorld.placement(FriendsFight.MAP).y() + 1.1) {
                // On top of something that is not seen to have one (a tree's trunk, the bars): off it, towards the middle
                // of the playground, where the ground is bare; not left up in the air.
                var place = com.omori.omorimod.headspace.HsWorld.placement(FriendsFight.MAP);
                Vec3 to = new Vec3(place.blockX(0) + 21, getY(), place.blockZ(27) + 1).subtract(position()).multiply(1, 0, 1).normalize();
                setDeltaMovement(to.x * 0.4, 0.2, to.z * 0.4);
                spent = true;
                return;
            }
            if (Math.abs(v.y) < SETTLES) {
                // On the ground: there it stays.
                restingSince = tickCount;
                entityData.set(RESTS, true);
                setDeltaMovement(Vec3.ZERO);
                setPos(getX(), on.getLocation().y, getZ());
                return;
            }
            sound("blackspace.se.ba_scatter", 0.5F, 1.3F);
        }
        // Off it, slower.
        Vec3 off = v.subtract(out.scale(2 * v.dot(out)));
        setDeltaMovement(off.x * 0.55, off.y * 0.5, off.z * 0.55);
        spent = true;
    }

    /** At its target again; something in its way, to another surface first, that it is seen from. */
    private void atTarget() {
        setDeltaMovement(arc(target != null && clear(this, position(), middle(target)) ? ahead(0.7) : surface(), CHARGED_SPEED));
    }

    /** Its bounces over: down to the ground. */
    private void spend() {
        entityData.set(CHARGED, false);
        spent = true;
        setDeltaMovement(getDeltaMovement().multiply(-0.15, 0, -0.15).add(0, 0.15, 0));
        sound("blackspace.se.ba_scatter", 0.8F, 0.8F);
    }

    @Override
    protected void onHit(HitResult result) {
    }

    private void sound(String id, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), FriendBoss.sound(id), SoundSource.HOSTILE, volume, pitch);
    }
}
