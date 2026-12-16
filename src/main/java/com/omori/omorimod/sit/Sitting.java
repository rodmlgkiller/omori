package com.omori.omorimod.sit;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.MariPicnic;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SitPayload;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * OMORI sitting down on the ground, as it does in OMORI when left alone a while: an OMORI standing still for ten seconds
 * in WHITE SPACE or at a picnic ("Mari?"'s, or one of the Vast Forest's) sits down, and stays sat until it moves or does
 * anything (uses or hits something, crouches, is hurt). Looking round doesn't count. Everyone near sees it
 * (SitPayload; client/SitClient poses it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Sitting {

    /** Still this long (ticks) before it sits: ten seconds. */
    public static final int STILL_TICKS = 200;
    /** How near a Vast Forest picnic's sparkles (blocks) is at it. */
    private static final double PICNIC_NEAR = 6;

    /** Where each player was last tick, how long it has been still (ticks), who sits. */
    private static final Map<UUID, Vec3> LAST = new HashMap<>();
    private static final Map<UUID, Integer> STILL = new HashMap<>();
    private static final Set<UUID> SITTING = new HashSet<>();
    /** Kept sitting whatever it does (a scene's: headspace/LadderStory's, at the picnic after its fall), until let go. */
    private static final Set<UUID> HELD = new HashSet<>();

    private Sitting() {
    }

    public static boolean sitting(Player player) {
        return SITTING.contains(player.getUUID());
    }

    /** Sat down at once and kept so (moved, or where it couldn't sit) until {@link #letGo}. */
    public static void holdSitting(ServerPlayer player) {
        HELD.add(player.getUUID());
        LAST.put(player.getUUID(), player.position());
        STILL.put(player.getUUID(), STILL_TICKS);
        set(player, true);
    }

    /** Let go: sitting on as long as it stays still where it may sit (as ever), up as soon as it moves. */
    public static void letGo(ServerPlayer player) {
        HELD.remove(player.getUUID());
        LAST.put(player.getUUID(), player.position());
    }

    /** For tests: how long (ticks) the player has been still where it can sit. */
    public static int stillFor(Player player) {
        return STILL.getOrDefault(player.getUUID(), 0);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        Vec3 at = player.position(), last = LAST.put(id, at);
        if (HELD.contains(id)) {
            STILL.put(id, STILL_TICKS);
            set(player, true);
            return;
        }
        boolean moved = last == null || last.distanceToSqr(at) > 1e-6 || player.swinging || player.isUsingItem() || player.hurtTime > 0
                || player.isShiftKeyDown();
        if (moved || !canSit(player)) {
            STILL.remove(id);
            set(player, false);
            return;
        }
        int still = Math.min(STILL_TICKS, STILL.getOrDefault(id, 0) + 1);
        STILL.put(id, still);
        if (still >= STILL_TICKS) {
            set(player, true);
        }
    }

    /**
     * Whether it may sit where it is: an OMORI on its feet on the ground (not riding, swimming, flying, asleep, being
     * taken, in a fight with a player, being shown its arrival in WHITE SPACE or its chase there), in WHITE SPACE or at a
     * picnic.
     */
    public static boolean canSit(ServerPlayer player) {
        if (!JuiceUtil.isOmori(player) || player.isSpectator() || !player.isAlive() || !player.onGround() || player.isPassenger()
                || player.isInWater() || player.isSleeping() || player.isFallFlying() || player.getAbilities().flying
                || OmoriDefeat.active(player) || OmoriBattle.inPlayerCombat(player) || WhiteSpace.arriving(player)
                || com.omori.omorimod.whitespace.WhiteSpaceChase.playing(player.level())) {
            return false;
        }
        return WhiteSpace.isIn(player.level()) || atPicnic(player);
    }

    /** At a picnic: "Mari?"'s (in it or by it), or one of the Vast Forest's (near its sparkles). */
    public static boolean atPicnic(ServerPlayer player) {
        if (MariPicnic.near(player)) {
            return true;
        }
        if (!Headspace.isIn(player.level())) {
            return false;
        }
        for (int[] p : Headspace.PICNICS) {
            if (com.omori.omorimod.headspace.BasilStage.noPicnic(p[0], com.omori.omorimod.headspace.BasilStage.kept())) {
                continue;
            }
            HsWorld.Placement at = HsWorld.placement(p[0]);
            HsMap map = Headspace.map(p[0]);
            Vec3 sparkle = new Vec3(at.blockX(p[3]) + 1.5, at.y() + 1 + 2 * map.level(p[3], p[4]), at.blockZ(p[4]) + 1.5);
            double dx = sparkle.x - player.getX(), dz = sparkle.z - player.getZ();
            if (dx * dx + dz * dz < PICNIC_NEAR * PICNIC_NEAR && Math.abs(sparkle.y - player.getY()) < 3) {
                return true;
            }
        }
        return false;
    }

    private static void set(ServerPlayer player, boolean sitting) {
        if (sitting ? SITTING.add(player.getUUID()) : SITTING.remove(player.getUUID())) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SitPayload(player.getId(), sitting));
        }
    }

    /** Someone coming into sight already sitting: sitting there for them too. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seated && SITTING.contains(seated.getUUID()) && event.getEntity() instanceof ServerPlayer watcher) {
            PacketDistributor.sendToPlayer(watcher, new SitPayload(seated.getId(), true));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        LAST.remove(id);
        STILL.remove(id);
        SITTING.remove(id);
        HELD.remove(id);
    }
}
