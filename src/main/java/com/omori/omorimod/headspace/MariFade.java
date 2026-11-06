package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.message.OmoriMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * "Mari?" never fights at OMORI's side: while the OMORI she follows is in combat (OmoriBattle), she fades away with her
 * glitch (unseen, untouchable, nobody's target, going along with OMORI where it goes); once the combat is over she is
 * back next to it with her glitch (now and then as SOMETHING, as always) and, at most every two minutes, "I'm sorry,
 * OMORI. Everything went... blurry." (not TOAST: she fades and is back, but says nothing). Not at her picnic (she defends it there, see MariPicnic). Faded too while
 * OMORI is defeated and taken back to WHITE SPACE (OmoriDefeat), where she never goes along. Waiting for an OMORI and
 * seeing it hit, she does the same, and follows it from then on ({@link #seenHit}). In the Vast Forest she doesn't fade while
 * OMORI's fight is only with the least of its enemies (OmoriFoe.mariStays): she stays and follows it as ever, as they don't
 * go after her; if it goes on to fight anything else, she fades then.
 */
final class MariFade {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".mari.";
    /** Her line about it, at most this often (game ticks). */
    private static final long LINE_EVERY = 2 * 60 * 20;

    private MariFade() {
    }

    /** How far "Mari?" waiting for an OMORI sees it hit (and must see it: in her line of sight). */
    private static final double SEES_HIT = 32;

    /**
     * An OMORI hit by someone: a "Mari?" waiting for it (told to wait, or at her picnic with none made) who sees it is
     * with it at once, as if she had been following it: she follows it from now on, so she fades with her glitch and
     * goes along with it unseen (see {@link #tick}), back next to it once the fight is over.
     */
    static void seenHit(ServerPlayer omori) {
        for (MariEntity mari : omori.serverLevel().getEntities(com.omori.omorimod.hangman.ModEntities.MARI.get(),
                m -> m.owner() == null && omori.getUUID().equals(m.waitingFor()))) {
            if (!mari.isToast() && !mari.vanished() && MariPicnic.stage(mari) == MariPicnic.Stage.NONE
                    && mari.distanceTo(omori) <= SEES_HIT && mari.hasLineOfSight(omori)) {
                mari.setOwner(omori.getUUID());
            }
        }
    }

    static void tick(MariEntity mari) {
        if (!(mari.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer owner = mari.owner() == null ? null : level.getServer().getPlayerList().getPlayer(mari.owner());
        // (In the Vast Forest she stays through a fight with only the least of them: LOST SPROUT MOLES, the common SOMETHINGS.)
        boolean fighting = owner != null && owner.level() == level && !owner.isSpectator()
                && MariPicnic.stage(mari) == MariPicnic.Stage.NONE
                && (OmoriBattle.get(owner).inCombat() && !(Headspace.isIn(level) && OmoriBattle.onlyMinorFoes(owner))
                || com.omori.omorimod.battle.OmoriDefeat.active(owner));
        if (fighting && !mari.vanished()) {
            MariStory.glitch(level, mari.position(), mari);
            mari.getNavigation().stop();
            mari.setVanished(true);
        } else if (!fighting && mari.vanished()) {
            mari.setVanished(false);
            if (owner != null && owner.level() == level) {
                // Beside it, a little behind (not inside OMORI).
                Vec3 back = owner.getLookAngle().multiply(1, 0, 1);
                back = back.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : back.normalize();
                Vec3 at = MariStory.safeSpot(level, owner.position().subtract(back.scale(1.6)).add(back.z * 0.8, 0, -back.x * 0.8));
                float yaw = (float) Math.toDegrees(Math.atan2(-(owner.getX() - at.x), owner.getZ() - at.z));
                mari.moveTo(at.x, at.y, at.z, yaw, 0);
                mari.setYHeadRot(yaw);
                MariStory.glitch(level, at, mari);
                long now = level.getGameTime();
                // (TOAST says nothing.)
                if (!mari.isToast() && now - mari.saidBlurry >= LINE_EVERY) {
                    mari.saidBlurry = now;
                    OmoriMessages.show(owner, Component.literal("MARI?"), Component.translatable(KEY + "blurry"));
                }
            } else {
                MariStory.glitch(level, mari.position(), mari);
            }
        }
        if (mari.vanished() && owner != null && !com.omori.omorimod.battle.OmoriDefeat.active(owner)) {
            // Along with OMORI, unseen (so she is where it is when the fight is over); not while it is taken back to WHITE
            // SPACE (not into the void after it): she never goes there with it, she waits at her picnic (MariStory).
            mari.setPos(owner.getX(), owner.getY(), owner.getZ());
            mari.setDeltaMovement(Vec3.ZERO);
        }
    }
}
