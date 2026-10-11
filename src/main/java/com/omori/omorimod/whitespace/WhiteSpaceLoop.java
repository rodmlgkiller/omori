package com.omori.omorimod.whitespace;

import com.omori.omorimod.OmoriMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.EnumSet;

/**
 * WHITE SPACE goes round in a loop, as in OMORI: whoever walks more than {@link #RADIUS} blocks away from its middle
 * (0, 0, 0) comes back in from the opposite side, walking towards the room again. The room's things are only drawn
 * within 64 blocks (block entities), so past {@link #RADIUS} there is nothing to see on either side and the jump goes
 * unnoticed: same height, same facing, same speed. It waits while any other player there is looking at them.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class WhiteSpaceLoop {

    /** How far from the middle one can go (horizontally). */
    public static final double RADIUS = 80;
    /** Put back this far in, so the jump doesn't happen twice. */
    private static final double COME_BACK_AT = RADIUS - 1;
    /** Another player farther than this can't see them anyway (render distance in a white void). */
    private static final double SEEN_RANGE = 192;
    /** Within this angle of where another player looks, they are in view (wider than any field of view). */
    private static final double VIEW_COS = Math.cos(Math.toRadians(70));

    private WhiteSpaceLoop() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        // (BLACK SPACE too: its room, round in the same loop.)
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !WhiteSpace.isIn(player.level()) && !com.omori.omorimod.blackspace.BlackSpace.isIn(player.level())
                || player.isPassenger() || player.isVehicle()) {
            return;
        }
        double x = player.getX(), z = player.getZ();
        double distance = Math.sqrt(x * x + z * z);
        if (distance <= RADIUS || isWatched(player)) {
            return;
        }
        // The point on the other side of the circle, by where they went out.
        double scale = -COME_BACK_AT / distance;
        // Sent to the client as a move relative to where it is: their facing and speed carry on, so walking out is
        // walking back in. (The coordinates themselves are absolute.)
        player.connection.teleport(x * scale, player.getY(), z * scale, player.getYRot(), player.getXRot(),
                EnumSet.allOf(RelativeMovement.class));
    }

    /** Whether another player in WHITE SPACE could be looking at {@code player} right now. */
    public static boolean isWatched(ServerPlayer player) {
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other == player) {
                continue;
            }
            Vec3 toPlayer = player.getBoundingBox().getCenter().subtract(other.getEyePosition());
            double distance = toPlayer.length();
            if (distance < 1 || distance <= SEEN_RANGE && other.getLookAngle().dot(toPlayer) / distance >= VIEW_COS) {
                return true;
            }
        }
        return false;
    }
}
