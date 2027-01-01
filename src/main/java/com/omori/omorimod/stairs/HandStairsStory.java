package com.omori.omorimod.stairs;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.headspace.ByYourSide;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.network.HandStairsPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the server does of what comes after STRANGER (stairs/HandStairs): tells each what they have (the way down to the
 * hall open once they have beaten it, the way up once they have its KEY; and by both, BLACK SPACE's doors), gives them the
 * KEY as they come to it (in their POCKET's IMPORTANT things from then on: the user, 2026-12-31), lays the staircase's
 * steps as someone comes to them, has them step up a whole tread of it at a time, and takes whoever is up it to the
 * playground's picnic, by "Mari?" (headspace/ByYourSide).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class HandStairsStory {

    /** Up it, they are taken where it leads this many ticks later: the white coming (OMORI's 100 frames) and held (40). */
    public static final int ARRIVES = 47;
    /** The steps are laid so many at a time (a chunk of them), as someone comes this near them (steps). */
    private static final int PIECE = 16, AHEAD = 40;

    private static final ResourceLocation STEPS = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "hand_stairs");
    private static final Map<UUID, HandStairs.State> TOLD = new HashMap<>();
    /** Who is up it, and the game's time they are taken at. */
    private static final Map<UUID, Long> ARRIVING = new HashMap<>();
    private static final BitSet LAID = new BitSet();

    private HandStairsStory() {
    }

    /** What that player has. */
    public static HandStairs.State has(ServerPlayer player) {
        return new HandStairs.State(player.getData(ModAttachments.STRANGER_BEATEN), player.getData(ModAttachments.HALL_KEY));
    }

    /** Whether that player has been up it. */
    public static boolean climbed(ServerPlayer player) {
        return player.getData(ModAttachments.STAIRS_CLIMBED);
    }

    /** Whether that player is up it, the white over it, about to be taken where it leads. */
    public static boolean goingUp(ServerPlayer player) {
        return ARRIVING.containsKey(player.getUUID());
    }

    /** All of it still to come again (STRANGER's fight from nothing: stranger/StrangerFight#reset). */
    public static void reset(ServerPlayer player) {
        player.setData(ModAttachments.HALL_KEY, false);
        player.setData(ModAttachments.STAIRS_CLIMBED, false);
        com.omori.omorimod.headspace.StrangerHung.reset(player);
        ARRIVING.remove(player.getUUID());
        pocket(player);
    }

    /** The KEY is that player's, in its POCKET's IMPORTANT things. Whether it was not yet. */
    public static boolean give(ServerPlayer player) {
        if (player.getData(ModAttachments.HALL_KEY)) {
            return false;
        }
        player.setData(ModAttachments.HALL_KEY, true);
        pocket(player);
        if (BlackSpace.anywhere(player.level())) {
            tell(player);
        }
        return true;
    }

    /** The KEY is not that player's any more (/pocket take hall_key): neither in its POCKET, nor for what it opens. */
    public static void lose(ServerPlayer player) {
        player.setData(ModAttachments.HALL_KEY, false);
        pocket(player);
    }

    /** In its POCKET as many as it has: one, or none. */
    private static void pocket(ServerPlayer player) {
        int there = PocketUtil.get(player).count(PocketItem.HALL_KEY), due = player.getData(ModAttachments.HALL_KEY) ? 1 : 0;
        if (there != due) {
            PocketUtil.add(player, PocketItem.HALL_KEY, due - there);
        }
    }

    /** (Had before it was one of the POCKET's things: there from now on.) */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            pocket(player);
        }
    }

    /** Straight to what comes after STRANGER, it beaten and the KEY still there (/blackspace stairs). */
    public static void toHall(ServerPlayer player) {
        BlackSpace.rememberWayBack(player);
        ChurchStranger.reset(player);
        player.setData(ModAttachments.CHURCH_STRANGER, true);
        player.setData(ModAttachments.STRANGER_BEATEN, true);
        ChurchStranger.back(player);
    }

    /** To the CHURCH OF SOMETHING, STRANGER beaten and hung there (/blackspace church), all it says still to be said; all else as they had it. */
    public static void toChurch(ServerPlayer player) {
        BlackSpace.rememberWayBack(player);
        com.omori.omorimod.headspace.StrangerHung.reset(player);
        player.setData(ModAttachments.CHURCH_STRANGER, true);
        player.setData(ModAttachments.STRANGER_BEATEN, true);
        BlackSpace.goTo(player, BlackSpaceSequence.onMap(ChurchStranger.MAP));
    }

    /** Straight to what it leads to, as from its top (/blackspace picnic). */
    public static void toPicnic(ServerPlayer player) {
        BlackSpace.rememberWayBack(player);
        arrive(player);
    }

    /** From its top to where it leads: the playground's picnic, by "Mari?", all of it white still. */
    private static void arrive(ServerPlayer player) {
        ARRIVING.remove(player.getUUID());
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        BlackSpace.wayBackByWhiteSpace(player);
        // (Where there is no playground to come to, ForestSegments: NEIGHBOR'S ROOM, whose stairs lead to the forest.)
        if (!ByYourSide.begin(player)) {
            NeighborsRoom.arrive(player);
        }
    }

    /** Up a tread of it is a whole block: whoever climbs it steps up one (from right before its foot on), no one anywhere else. */
    private static void steps(ServerPlayer player, boolean climbing) {
        AttributeInstance step = player.getAttribute(Attributes.STEP_HEIGHT);
        if (step == null || climbing == (step.getModifier(STEPS) != null)) {
            return;
        }
        if (climbing) {
            step.addOrUpdateTransientModifier(new AttributeModifier(STEPS, HandStairs.STEPS_HIGHER, AttributeModifier.Operation.ADD_VALUE));
        } else {
            step.removeModifier(STEPS);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        steps(player, BlackSpace.inSequences(player.level()) && HandStairs.climbing(player.position()) && has(player).key());
        if (!BlackSpace.anywhere(player.level())) {
            return;
        }
        HandStairs.State has = tell(player);
        if (!BlackSpace.inSequences(player.level()) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        Vec3 at = player.position();
        ServerLevel level = player.serverLevel();
        if (Headspace.mapAt(at.x, at.y, at.z) == HandStairs.MAP) {
            ARRIVING.remove(player.getUUID());
            if (has.beaten() && !has.key() && near(at)) {
                take(player);
            }
            if (has.key() && at.z > HandStairs.foot() - AHEAD) {
                lay(level, 0);
            }
            return;
        }
        int step = HandStairs.step(at);
        if (step < 0) {
            return;
        }
        lay(level, step);
        if (at.y < HandStairs.top(step) - 6) {
            // (Out of it, however that was: back on it.)
            Vec3 on = HandStairs.on(step);
            player.resetFallDistance();
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(level, on.x, on.y, on.z, player.getYRot(), player.getXRot());
            return;
        }
        // (Up it: taken where it leads, wherever on it they are by then.)
        Long comes = ARRIVING.get(player.getUUID());
        if (comes == null) {
            if (step >= HandStairs.TOP) {
                ARRIVING.put(player.getUUID(), level.getGameTime() + ARRIVES);
                PacketDistributor.sendToPlayer(player, new HandStairsPayload(has.beaten(), has.key(), true));
            }
        } else if (level.getGameTime() >= comes) {
            player.setData(ModAttachments.STAIRS_CLIMBED, true);
            arrive(player);
        }
    }

    /** What that player has, told to its client whenever it is not what it was told last. */
    private static HandStairs.State tell(ServerPlayer player) {
        HandStairs.State has = has(player);
        if (!has.equals(TOLD.put(player.getUUID(), has))) {
            PacketDistributor.sendToPlayer(player, new HandStairsPayload(has.beaten(), has.key(), false));
        }
        return has;
    }

    private static boolean near(Vec3 at) {
        Vec3 key = HandStairs.key();
        double dx = at.x - key.x, dz = at.z - key.z;
        return dx * dx + dz * dz < HandStairs.KEY_REACH * HandStairs.KEY_REACH && Math.abs(at.y - HandStairs.floor()) < 3;
    }

    /** The KEY come to: as BLACK SPACE's own are had; and where it is kept. */
    private static void take(ServerPlayer player) {
        give(player);
        BlackSpace.gotKey(player, "message." + OmoriMod.MOD_ID + ".hall_key.got");
    }

    /** The steps about that one, laid if they have not been since the server started. */
    private static void lay(ServerLevel level, int step) {
        for (int piece = Math.max(0, (step - PIECE) / PIECE); piece <= Math.min(step + AHEAD, HandStairs.STEPS) / PIECE; piece++) {
            if (!LAID.get(piece)) {
                LAID.set(piece);
                HandStairs.lay(level, piece * PIECE, (piece + 1) * PIECE);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TOLD.remove(event.getEntity().getUUID());
        ARRIVING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TOLD.clear();
        ARRIVING.clear();
        LAID.clear();
    }
}
