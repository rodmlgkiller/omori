package com.omori.omorimod.headspace;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;

/**
 * What a player rides going up and down the FOREST PLAYGROUND's slide (SlideRide): never seen, never kept; it goes along
 * the slide's way by its own timeline, worked out the same by the client (smoothly, each tick: the server's moves of it
 * are let pass) as by the server, which lets its rider off at the slide's end and is gone.
 */
public class SlideSeatEntity extends Entity {

    /** Which of the slides (SlideRide.slides: its thing's place in the map's), since when (game time), from where (from its base), looking where. */
    private static final EntityDataAccessor<Integer> SLIDE = SynchedEntityData.defineId(SlideSeatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(SlideSeatEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(SlideSeatEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(SlideSeatEntity.class, EntityDataSerializers.FLOAT);

    private boolean lettingOff;

    public SlideSeatEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SLIDE, -1);
        builder.define(START, 0L);
        builder.define(FROM, new Vector3f());
        builder.define(YAW, 0F);
    }

    void start(SlideRide.Slide slide, long now, Vec3 from, float yaw) {
        entityData.set(SLIDE, slide.index());
        entityData.set(START, now);
        entityData.set(FROM, new Vector3f((float) from.x, (float) from.y, (float) from.z));
        entityData.set(YAW, yaw);
    }

    public int slide() {
        return entityData.get(SLIDE);
    }

    /** How far along it is (ticks; partial ones for drawing). */
    public float time(float partialTick) {
        return level().getGameTime() - entityData.get(START) + partialTick;
    }

    /** Which way its rider looked as it started. */
    public float yaw0() {
        return entityData.get(YAW);
    }

    @Nullable
    public SlideRide.Slide which() {
        return SlideRide.slide(Headspace.PLAYGROUND, slide());
    }

    private Vec3 from() {
        Vector3f f = entityData.get(FROM);
        return new Vec3(f.x, f.y, f.z);
    }

    /** Where it is at that time: along the slide's way. */
    @Nullable
    public Vec3 placeAt(float t) {
        SlideRide.Slide slide = which();
        return slide == null ? null : SlideRide.seatAt(slide.base(), from(), t);
    }

    @Override
    public void tick() {
        super.tick();
        float t = time(0);
        Vec3 at = placeAt(t);
        if (at == null) {
            if (!level().isClientSide && tickCount > 5) discard();
            return;
        }
        setPos(at.x, at.y, at.z);
        if (!level().isClientSide) {
            SlideRide.sounds(this, t);
            if (SlideRide.over(t) || getPassengers().isEmpty() && tickCount > 5) {
                letOff(null);
            }
        }
    }

    boolean lettingOff() {
        return lettingOff;
    }

    /** Its rider let off (at the slide's end, on the ground), and it is gone. */
    void letOff(@Nullable ServerPlayer leaving) {
        lettingOff = true;
        for (Entity rider : List.copyOf(getPassengers())) {
            rider.stopRiding();
        }
        discard();
    }

    /** Off it: at the slide's end, on the ground, whenever it is (it is never got off midway but by leaving). */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        SlideRide.Slide slide = which();
        if (slide == null) {
            return super.getDismountLocationForPassenger(passenger);
        }
        return slide.base().add(PlaygroundFrames.OFF.x(), 0, PlaygroundFrames.OFF.z());
    }

    /** Its rider rides right where it is (it is moved to just over the rider's feet). */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        return Vec3.ZERO;
    }

    /** Sitting on the platform and down the chute; standing on the ladder and getting up. */
    @Override
    public boolean shouldRiderSit() {
        return SlideRide.sitting(time(0));
    }

    /** (The client works out its place itself.) */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
