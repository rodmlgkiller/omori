package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.followup.AngryFollowUps;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.followup.HappyFollowUps;
import com.omori.omorimod.followup.MementoMori;
import com.omori.omorimod.followup.SadFollowUps;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.StrangerCocoonPayload;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.SkillEffects;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * STRANGER's cocoon of vines (the user, 2026-12-29): as a skill or a follow-up of OMORI's is about to take more than
 * {@link #LEAST} of its HEART, it wraps itself in vines that take every damage for it, at {@link #TIMES} as much of its
 * JUICE (shown so: a JUICE number over it, its bars still there). At 0 JUICE it can still do it, at {@link #HEART_COST}
 * of its HEART. A damage past the JUICE it has left: the
 * vines burst as its dry cacti do (a fuse, then), every follow-up that has it cut short and whatever else was coming of
 * it dropped, its JUICE at 0 (none of it on its HEART), and at once its cacti come up and its knees give way, as after
 * the last of its skills (StrangerFight#collapses). With nothing more of the attack on its way, the vines come undone
 * within a second of the last blow they took. (network/StrangerCocoonPayload, client/stranger/CocoonRenderer.)
 */
public final class StrangerCocoon {

    /** The HEART a skill or a follow-up has to be about to take for it to cover itself. */
    public static final float LEAST = 40;
    /** What of its JUICE each point of damage takes while covered. */
    public static final float TIMES = 2;
    /** What covering itself at 0 JUICE takes of its HEART (it does not, if that would be its last). */
    public static final float HEART_COST = 100;
    /**
     * Ticks: its fuse once past its JUICE; how long after the last blow it took it begins to come undone, nothing more of
     * that on its way (the unravelling takes as long again: gone within a second); covered at most (longer than any
     * follow-up: a FRENZY is eighteen seconds of them).
     */
    public static final int FUSE = 10, AFTER = 10, LONGEST = 600;
    /** Blocks: how far its burst reaches. */
    public static final double BLAST = 2.8;

    /** For tests: it never covers itself. */
    public static boolean offForTests;

    private boolean covered, lit;
    /** Ticks covered; that of the last blow it took, or of the last an attack of OMORI's has still to land; ticks to its burst, of how many. */
    private int t, last, fuse, fuses = FUSE;
    /** Where it covered itself: it stays there. */
    private Vec3 spot = Vec3.ZERO;
    /** What was queued as it last burst (SkillEffects#queued): dropped if it comes for it. */
    private int burstAt;
    private int covers, bursts;

    /** Whether it is wrapped in its vines now. */
    public boolean covered() {
        return covered;
    }

    /** ...and they are about to burst. */
    public boolean lit() {
        return lit;
    }

    /** For tests: how many times it has covered itself; burst. */
    public int covers() {
        return covers;
    }

    public int bursts() {
        return bursts;
    }

    /** Whether it may cover itself now: in its fight, free for it, with JUICE for it (or HEART to pay for it). */
    private boolean may(StrangerPlayer self) {
        if (offForTests || covered || !self.fights() || self.isDeadOrDying() || !StrangerFight.duel().coversNow()
                || !StrangerFight.does(StrangerSheets.COCOON)) {
            return false;
        }
        // (At no JUICE, at its price: not its last HEART, nor, its first phase's, under its floor.)
        float cost = StrangerFight.hearts(HEART_COST);
        return JuiceUtil.get(self).current() > 0
                || self.getHealth() > cost && self.getHealth() - cost >= StrangerFight.floor(self);
    }

    /**
     * An attack of an OMORI's is about to take {@code expected} of its HEART, its last blow due in {@code ticks}: it covers
     * itself if that is too much (and stays covered through it).
     */
    void threatened(StrangerPlayer self, float expected, int ticks) {
        if (!covered) {
            if (expected * StrangerFight.heartScale() <= LEAST || !may(self)) {
                return;
            }
            cover(self);
        }
        last = Math.max(last, t + ticks);
    }

    /**
     * What is left of a hit's damage on it once all else of it is done (LivingDamageEvent.Pre): nothing while it is
     * covered, its JUICE paying twice over; or it covers itself first, if an OMORI's skill or follow-up would take too much.
     */
    float absorbs(StrangerPlayer self, DamageSource source, float damage) {
        if (damage <= 0 || source.is(OmoriDamageTypes.DUEL) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return damage;
        }
        if (!covered) {
            if (StrangerFight.floored(self, damage) * StrangerFight.heartScale() <= LEAST || !omorisAttack(self, source) || !may(self)) {
                return damage;
            }
            cover(self);
        }
        last = Math.max(last, t);
        Juice juice = JuiceUtil.get(self);
        int takes = (int) Math.ceil(damage * StrangerFight.heartScale() * TIMES - 1e-3F);
        // (Its number, as what it has become: of its JUICE, twice over, and whole though less of it is left.)
        Popups.showAround(self, Popup.JUICE_DAMAGE, takes);
        if (!lit) {
            if (takes > juice.current()) {
                lit = true;
                fuse = fuses = StrangerFight.rules().warning(StrangerSheets.COCOON, FUSE);
                send(self, StrangerCocoonPayload.LIGHT, fuse);
                sound(self, "blackspace.se.se_bs_shocking", 0.5F, 1.2F);
            } else {
                send(self, StrangerCocoonPayload.HIT, Math.round(100F * takes / Math.max(1, juice.current())));
                self.level().playSound(null, self.getX(), self.getY() + 1, self.getZ(), SoundEvents.BAMBOO_BREAK, SoundSource.HOSTILE, 1.0F,
                        0.55F + self.getRandom().nextFloat() * 0.15F);
            }
        }
        if (juice.current() > 0) {
            JuiceUtil.setAndSync(self, juice.withCurrent(Math.max(0, juice.current() - takes)), false);
        }
        return 0;
    }

    /** Whether it is a skill or a follow-up of an OMORI's. */
    private static boolean omorisAttack(StrangerPlayer self, DamageSource source) {
        return source.getEntity() instanceof ServerPlayer player && player != self && JuiceUtil.isOmori(player)
                && (source.is(OmoriDamageTypes.IS_SKILL) && !source.is(OmoriDamageTypes.SKILL_FIXED_CERTAIN)
                || source.is(DamageTypes.PLAYER_ATTACK) && SadFollowUps.stabs(player, self));
    }

    private void cover(StrangerPlayer self) {
        covered = true;
        lit = false;
        t = fuse = last = 0;
        covers++;
        StrangerArena arena = StrangerFight.arena();
        double floor = arena.ground(self.getX(), self.getZ(), self.getY());
        spot = new Vec3(self.getX(), Double.isNaN(floor) ? self.getY() : floor, self.getZ());
        // (With no JUICE left, at a price.)
        if (JuiceUtil.get(self).current() <= 0) {
            float cost = StrangerFight.hearts(HEART_COST);
            Popups.showAround(self, Popup.HP_DAMAGE, Popup.displayAmount(cost * StrangerFight.heartScale()));
            self.setHealth(self.getHealth() - cost);
        }
        StrangerFight.duel().covers(self);
        StrangerFight.coversItself();
        self.zza = self.xxa = 0;
        self.setSprinting(false);
        self.setDeltaMovement(Vec3.ZERO);
        self.setPos(spot);
        send(self, StrangerCocoonPayload.CLOSE, 0);
        sound(self, "blackspace.se.se_tree_rustle", 1.1F, 0.6F);
        self.level().playSound(null, self.getX(), self.getY() + 1, self.getZ(), SoundEvents.BAMBOO_BREAK, SoundSource.HOSTILE, 1.0F, 0.45F);
    }

    /** Each tick of the server, after all else of it. */
    void tick(StrangerPlayer self) {
        if (!covered) {
            return;
        }
        if (!self.isAlive() || !self.fights()) {
            stop(self);
            return;
        }
        t++;
        // (Rooted where it covered itself.)
        if (self.position().distanceToSqr(spot) > 1e-4) {
            self.setPos(spot);
        }
        self.setDeltaMovement(Vec3.ZERO);
        if (lit) {
            if (--fuse <= 0) {
                burst(self);
            } else if (fuse % 4 == 2) {
                self.level().playSound(null, self.getX(), self.getY() + 1, self.getZ(), SoundEvents.SKELETON_STEP, SoundSource.HOSTILE, 1.0F,
                        0.8F + 0.6F * (1 - fuse / (float) fuses));
            }
            return;
        }
        // (Undone a moment after the last blow it took, or was to; a follow-up whose blows its player times, through them.)
        if (t >= LONGEST || t >= last + AFTER && !FollowUps.coming(self) && !HappyFollowUps.coming(self)) {
            covered = false;
            send(self, StrangerCocoonPayload.OPEN, 0);
            sound(self, "blackspace.se.ft_sand", 0.9F, 0.8F);
        }
    }

    /**
     * Past its JUICE: its vines burst, as its dry cacti do; every follow-up that has it cut short, whatever else was
     * coming of it dropped; its JUICE at 0; and at once its cacti and its knees giving way (StrangerFight#collapses).
     */
    private void burst(StrangerPlayer self) {
        covered = lit = false;
        bursts++;
        JuiceUtil.setAndSync(self, JuiceUtil.get(self).withCurrent(0));
        burstAt = SkillEffects.queued();
        FollowUps.interrupt(self);
        HappyFollowUps.interrupt(self);
        AngryFollowUps.interrupt(self);
        MementoMori.interrupt(self);
        self.setDeltaMovement(Vec3.ZERO);
        send(self, StrangerCocoonPayload.BURST, 0);
        ServerLevel level = self.serverLevel();
        Vec3 middle = self.position().add(0, 1, 0);
        for (ServerPlayer player : level.players()) {
            if (player == self || player.isFakePlayer() || !player.isAlive() || player.isSpectator() || player.isCreative()
                    || player.getBoundingBox().distanceToSqr(middle) > BLAST * BLAST || !StrangerFight.strikes(player)) {
                continue;
            }
            Vec3 away = player.position().subtract(self.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getRandom().nextInt(360)) : away.normalize();
            if (player.hurt(OmoriDamageTypes.wiltedVines(self), StrangerFight.hitOf(StrangerSheets.COCOON, player, StrangerFight.CACTUS))) {
                player.setDeltaMovement(away.x * 0.55, 0.3, away.z * 0.55);
                player.hurtMarked = true;
                StrangerFight.bleed(player, self);
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEAD_BUSH.defaultBlockState()), middle.x, middle.y,
                middle.z, 90, 0.5, 0.7, 0.5, 0.25);
        level.sendParticles(ParticleTypes.SMOKE, middle.x, middle.y, middle.z, 24, 0.5, 0.6, 0.5, 0.04);
        level.playSound(null, self.getX(), self.getY() + 1, self.getZ(), SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.5F, 0.5F);
        sound(self, "blackspace.se.ba_scatter", 1.1F, 0.8F);
        StrangerFight.collapses();
    }

    /** Whether the queued effect running now ({@code running}: SkillEffects#running) was on its way as it last burst. */
    boolean dropped(int running) {
        return running > 0 && running <= burstAt;
    }

    /** Gone at once (the fight over, or begun again). */
    void stop(StrangerPlayer self) {
        if (covered) {
            send(self, StrangerCocoonPayload.OPEN, 1);
        }
        covered = lit = false;
        burstAt = 0;
    }

    /** One who has just begun to see it, while it is covered. */
    void tell(StrangerPlayer self, ServerPlayer to) {
        if (covered) {
            PacketDistributor.sendToPlayer(to, new StrangerCocoonPayload(self.getId(), StrangerCocoonPayload.CLOSE, 1, StrangerFight.dry()));
            if (lit) {
                PacketDistributor.sendToPlayer(to, new StrangerCocoonPayload(self.getId(), StrangerCocoonPayload.LIGHT, fuse, StrangerFight.dry()));
            }
        }
    }

    private static void send(StrangerPlayer self, int what, int value) {
        PacketDistributor.sendToPlayersTrackingEntity(self, new StrangerCocoonPayload(self.getId(), what, value, StrangerFight.dry()));
    }

    private static void sound(StrangerPlayer at, String id, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY() + 1, at.getZ(),
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id)),
                SoundSource.HOSTILE, volume, pitch);
    }
}
