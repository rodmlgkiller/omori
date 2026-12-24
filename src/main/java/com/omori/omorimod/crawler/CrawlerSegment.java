package com.omori.omorimod.crawler;

import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.GlitchingFoe;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A piece of KING CRAWLER's body, where its head has been (KingCrawler puts it there): what hits it, hits the KING, a little
 * less. No HEART of its own to be seen.
 */
public class CrawlerSegment extends GlitchingFoe {

    private static final EntityDataAccessor<Integer> HEAD = SynchedEntityData.defineId(CrawlerSegment.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(CrawlerSegment.class, EntityDataSerializers.INT);
    /** Of a hit on it, so much is the KING's. */
    public static final float THROUGH = 0.75F;

    @Nullable
    private KingCrawler king;

    public CrawlerSegment(EntityType<? extends CrawlerSegment> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        xpReward = 0;
    }

    void of(KingCrawler king, int index) {
        this.king = king;
        entityData.set(HEAD, king.getId());
        entityData.set(INDEX, index);
    }

    @Override
    public FoeKind foeKind() {
        return CrawlerKind.KING;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HEAD, -1);
        builder.define(INDEX, 0);
    }

    /** Whose it is; which of them (0 the one behind the head). */
    @Nullable
    public KingCrawler king() {
        return king != null ? king : level().getEntity(entityData.get(HEAD)) instanceof KingCrawler k ? k : null;
    }

    public int index() {
        return entityData.get(INDEX);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide && (king == null || king.isRemoved())) {
            discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || king == null || !king.hurt(source, amount * THROUGH)) {
            return false;
        }
        // (Seen on it too.)
        level().broadcastDamageEvent(this, source);
        KingCrawler.gore(this, 8, 0.6);
        return true;
    }

    @Override
    protected void gone() {
    }
}
