package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A LITTLE ONE out of one of STRANGER's dried sunflowers (the user, 2026-12-28): "una nueva criatura con el sprite
 * extruido de el juego original que buscara moverse hacia stranger y al tocarlo stranger recuperara 20 de vida y 50 de
 * juice y desaparecera". OMORI's "Lil Basil", the black mound with an eye (drawn by
 * client/stranger/LittleOneRenderer). Any hit finishes it, and nothing is had of it (no CLAMS: clams/ClamsUtil; no
 * experience, no drops); its feet take no falls; it is gone with the fight. Stuck on its way (the user, 2026-12-30: "en
 * caso de que un little one se atasque haz que se entierre y reapareza en otra posicion"), it digs down and comes up
 * where it can get to it from.
 */
public final class StrangerLittleOne extends PathfinderMob {

    /** What it gives STRANGER back (the user's). */
    public static final float HEART = 20;
    public static final int JUICE = 50;
    /** Ticks it lasts at most. */
    private static final int LIVES = 1200;
    /** Ticks between looks at whether it is getting on; to sink into the floor when it is not. */
    private static final int LOOKS_EVERY = 40, SINKS = 20;
    /** Blocks from STRANGER, squared, under which it walks straight at it (a path ends a step short of it). */
    private static final double CLOSE = 6.25;
    /** Blocks it gets on, at least, from one look to the next; how far under the floor it goes. */
    private static final double GETS_ON = 0.8;
    private static final float DEEP = 0.75F;

    @Nullable
    private StrangerPlayer owner;
    /** The game's time a call of StrangerCall brought it (none for one out of a sunflower). */
    long calledAt;
    /** Where it was at its last look (null: none yet) and how far from STRANGER; ticks since. */
    @Nullable
    private Vec3 lookedAt;
    private double lookedFar;
    private int since;
    /** Ticks into its digging down (negative: not); from where; up where (null: not to come up again). */
    private int burrowing = -1;
    private Vec3 down = Vec3.ZERO;
    @Nullable
    private Vec3 up;
    private int burrows;

    public StrangerLittleOne(EntityType<? extends StrangerLittleOne> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 64);
    }

    void owner(StrangerPlayer owner) {
        this.owner = owner;
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide && isAlive()) {
            if (owner == null || owner.isRemoved() || !owner.fights() || tickCount >= LIVES || getY() < owner.getY() - 8) {
                vanish();
                return;
            }
            if (burrowing >= 0) {
                digs();
                if (isRemoved()) {
                    return;
                }
            } else if (getBoundingBox().inflate(0.1).intersects(owner.getBoundingBox())) {
                absorbed();
                return;
            } else {
                // (A moment to land, then after it: its last steps straight at it.)
                if (tickCount > 8 && distanceToSqr(owner) < CLOSE) {
                    getNavigation().stop();
                    getMoveControl().setWantedPosition(owner.getX(), owner.getY(), owner.getZ(), 1.0);
                } else if (tickCount > 8 && onGround() && tickCount % 8 == 0 && !getNavigation().moveTo(owner, 1.0)) {
                    getMoveControl().setWantedPosition(owner.getX(), owner.getY(), owner.getZ(), 1.0);
                }

                if (stuck()) {
                    Vec3 where = StrangerCall.elsewhere(owner, position(), getRandom());
                    if (where != null) {
                        burrows++;
                        burrow(where);
                    }
                }
            }
        }
        super.aiStep();
    }

    /** Not getting on: against something; or, STRANGER still on its knees, no nearer it than a while ago. */
    private boolean stuck() {
        // (Held still, coming up out of the floor or so, is none of its own doing.)
        if (isNoAi() || tickCount <= 8) {
            lookedAt = null;
            return false;
        }
        if (lookedAt != null && ++since < LOOKS_EVERY) {
            return false;
        }
        double far = distanceTo(owner);
        boolean stuck = lookedAt != null && (position().distanceToSqr(lookedAt) < GETS_ON * GETS_ON
                || StrangerFight.duel().sheltered() && far > lookedFar - GETS_ON / 2);
        lookedAt = position();
        lookedFar = far;
        since = 0;
        return stuck;
    }

    /** Down into the floor where it is, to come up at {@code where} (null: not to). */
    private void burrow(@Nullable Vec3 where) {
        burrowing = 0;
        down = position();
        up = where;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        setNoAi(true);
        noPhysics = true;
    }

    /** Given up on (StrangerCall): into the floor, and gone. */
    void leave() {
        if (isAlive()) {
            burrow(null);
        }
    }

    /** A tick of its digging: down where it was; then up where it comes, as it first came (or gone). */
    private void digs() {
        ServerLevel level = (ServerLevel) level();
        int t = ++burrowing;
        if (t <= SINKS) {
            setPos(down.x, down.y - DEEP * t / SINKS, down.z);
            StrangerCall.dust(level, down, t, false);
            if (t == SINKS) {
                if (up == null) {
                    discard();
                    return;
                }
                setPos(up.x, up.y - DEEP, up.z);
                setYRot((float) Math.toDegrees(Math.atan2(-(owner.getX() - up.x), owner.getZ() - up.z)));
                yBodyRot = yHeadRot = getYRot();
            }
            return;
        }
        float k = Math.min(1, (t - SINKS) / (float) StrangerCall.LITTLE_DIGS);
        setPos(up.x, up.y - DEEP * (1 - k), up.z);
        StrangerCall.dust(level, up, t - SINKS, false);
        if (k >= 1) {
            burrowing = -1;
            lookedAt = null;
            noPhysics = false;
            setNoAi(false);
        }
    }

    /** How often it has dug down, stuck, to come up elsewhere (for tests). */
    public int burrows() {
        return burrows;
    }

    /** Into STRANGER: it has of its HEART and JUICE back, and nothing of it is left. */
    private void absorbed() {
        ServerLevel level = (ServerLevel) level();
        float heals = Math.min(StrangerFight.hearts(HEART) * StrangerFight.rules().power(StrangerSheets.LITTLE_ONES),
                owner.getMaxHealth() - owner.getHealth());
        if (heals > 0) {
            // (Its healing is its own: LivingHealEvent is shut for it, StrangerFight#onHeal.)
            owner.setHealth(owner.getHealth() + heals);
            Popups.showAround(owner, Popup.HP_HEAL, Popup.displayAmount(heals * StrangerFight.heartScale()));
        }
        Juice juice = JuiceUtil.get(owner);
        JuiceUtil.setAndSync(owner, juice.withCurrent(juice.current() + JUICE));
        Vec3 into = owner.position().add(0, 1, 0).subtract(position());
        for (int i = 0; i < 10; i++) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX() + into.x * i / 10, getY() + 0.3 + into.y * i / 10,
                    getZ() + into.z * i / 10, 1, 0.05, 0.05, 0.05, 0.01);
        }
        sound(level, "abyss.ft_gloop", 1.0F, 1.5F);
        discard();
    }

    /** Gone in a puff (the fight over, or cleared for the clash). */
    public void vanish() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.15, getZ(), 5, 0.12, 0.08, 0.12, 0.01);
        }
        discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.15, getZ(), 8, 0.15, 0.1, 0.15, 0.04);
        }
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean shouldDropLoot() {
        return false;
    }

    private void sound(ServerLevel level, String id, float volume, float pitch) {
        level.playSound(null, getX(), getY() + 0.3, getZ(), sound(id), SoundSource.HOSTILE, volume, pitch);
    }

    private static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id));
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return sound("abyss.ft_gloop");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return sound("abyss.se_little_basil1");
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
