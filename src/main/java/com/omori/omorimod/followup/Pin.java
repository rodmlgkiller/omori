package com.omori.omorimod.followup;

import com.omori.omorimod.skill.SkillEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Someone kept where it is, whatever comes at it from outside (the user's, of FINAL STRIKE's target: "aunque omori no se
 * mueve del sitio si que su objetivo puede ser movido por una fuerza externa"; TRICKSHOT's too, its knife in it). Its
 * mind off and no blow knocking it back are not all that moves a thing: a Warden's sonic boom throws whom it hits, an
 * explosion, a piston, a stream, whoever walks into it; and a test player, which the server itself moves, has nothing
 * else holding it at all.
 * <p>
 * {@link #keep} each tick (as it begins and once it is done): put back where it was if anything has moved it along the
 * ground or up (in the air as it was caught, it comes down, and is kept where it has got down to), nothing of what was
 * pushing it left to it, on the floor or off it as it was (a thing shoved along as a piston shoves is taken for off the
 * floor, and one whose mind is off stays so: thrown later, it would go half as far again, with no floor to drag on).
 * <p>
 * A player with a client of its own is moved by that client, which holds it itself from the moment it is told
 * (client/FollowUpClient): where it is {@link #SETTLES} ticks after it is first kept is where it is kept, and it is put
 * back there (its client told so) only once it is {@link #SLACK} blocks from it: what little a client and its server
 * differ by is left alone.
 * <p>
 * {@link #level}: kept at a height that is said, not the one it has or comes down to (MEMENTO MORI's: whom it is done to
 * level with its OMORI): put there, up or down, and not coming down from it, in the air or not.
 */
final class Pin {

    static final int SETTLES = 5;
    private static final double SLACK = 0.3;

    final LivingEntity who;
    /** From which of the server's ticks on it is kept. */
    private final long from;
    @Nullable
    private Vec3 at;
    private boolean onFloor;
    /** The height it is kept at ({@link #level}); none said: where it is, or has come down to. */
    private double height = Double.NaN;

    /** {@code who} kept where it is from the server's tick {@code from} on (one with a client of its own: a little later). */
    Pin(LivingEntity who, long from) {
        this.who = who;
        this.from = from + (ownClient(who) ? SETTLES : 0);
    }

    /** Whether that one is a player moved by a client of its own (not a mob, nor a test player: those the server itself moves). */
    static boolean ownClient(Entity entity) {
        return entity instanceof ServerPlayer player && !player.isFakePlayer();
    }

    /** How a thing kept still goes up and down: as it stands on the floor (what the game's own pull leaves it each tick), or not at all yet (in the air: it begins to come down). */
    private static double rests(Entity entity) {
        return entity.onGround() ? -0.0784 : 0;
    }

    /** Kept at that height from now on, wherever it is and whatever it would come down to (said again: at the new one). */
    void level(double y) {
        height = y;
    }

    void keep(long now) {
        if (now < from || !SkillEffects.stillThere(who)) {
            return;
        }
        Vec3 is = who.position();
        if (at == null) {
            at = is;
            onFloor = who.onGround();
        }
        boolean held = !Double.isNaN(height);
        Vec3 there = at = new Vec3(at.x, held ? height : Math.min(at.y, is.y), at.z);
        double away = Math.max(Math.hypot(is.x - there.x, is.z - there.z), held ? Math.abs(is.y - there.y) : is.y - there.y);
        if (who instanceof ServerPlayer player && ownClient(player)) {
            if (away > SLACK) {
                player.teleportTo(there.x, there.y, there.z);
            }
            return;
        }
        if (away > 1e-6) {
            // (Put at another height than it had: off the floor there, for all that is known of it; and those who see it
            // told at once, not at its next turn to be told of.)
            if (held && Math.abs(is.y - there.y) > 1e-6) {
                onFloor = false;
                who.hasImpulse = true;
            }
            who.setPos(there.x, there.y, there.z);
            who.setOnGround(onFloor);
        } else {
            onFloor = who.onGround();
        }
        Vec3 motion = who.getDeltaMovement();
        if (held) {
            // (At a height that is said: not coming down from it either, in the air as it may be.)
            double rests = rests(who);
            if (motion.x != 0 || motion.z != 0 || motion.y != rests) {
                who.setDeltaMovement(0, rests, 0);
            }
        } else if (motion.x != 0 || motion.z != 0 || motion.y > 0 || motion.y == 0 && who.onGround()) {
            who.setDeltaMovement(0, motion.y >= 0 ? rests(who) : motion.y, 0);
        }
    }
}
