package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.sit.Sitting;
import com.omori.omorimod.stairs.HandStairsStory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * At the top of the RED HANDS' staircase (stairs/HandStairs), in its white (the user, 2027-01-01: "despues de la ultima
 * transicion en blanco el jugador seguira con la pantalla en blanco pero estara sentado en el picnic del playground con mari
 * ambos sentados que le hablara con la musica de "by your side""): OMORI sat at the playground's picnic and "Mari?" by it,
 * sat too, each turned to the other, while she says what the user wrote for her (beat "by_your_side": client/ByYourSideScenes)
 * and gives it something to eat; then the white goes, and it is there, free to go; she gets up as it does, and waits at her
 * picnic for it as ever.
 *
 * <p>Nothing hurts it while it sees nothing. However that is cut short (it leaves the game, dies, is taken somewhere else, its
 * screen closed by anything), it is over, and nothing of it is left: no one is held by it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ByYourSide {

    public static final String BEAT = "by_your_side";
    /** Further than this from its place there (blocks), it is not by her any more. */
    private static final double NEAR = 6;

    /** Who is with her in the white now. */
    private static final Set<UUID> WITH_HER = new HashSet<>();
    /** Who sits by her there still, the white gone. */
    private static final Set<UUID> SITS = new HashSet<>();

    private ByYourSide() {
    }

    /** Whether that player is where it sits by her (either side's). */
    public static boolean there(Player player) {
        return Headspace.isIn(player.level()) && player.position().distanceToSqr(LadderStory.omoriSeat()) < NEAR * NEAR;
    }

    /** Whether that player is with her in the white now. */
    public static boolean with(Player player) {
        return WITH_HER.contains(player.getUUID());
    }

    /** From wherever it is to the playground's picnic, both sat there, and she begins. Whether there is such a place. */
    public static boolean begin(ServerPlayer player) {
        ServerLevel forest = player.server.getLevel(Headspace.LEVEL);
        if (forest == null || !ForestSegments.open(player.server, Headspace.PLAYGROUND)) {
            return false;
        }
        if (with(player) && there(player)) {
            // (She is speaking to it already.)
            return true;
        }
        Vec3 seat = LadderStory.omoriSeat(), hers = MariStory.picnic();
        Headspace.ensureSoon(forest, Headspace.PLAYGROUND, seat.x, seat.z);
        forest.getChunk(BlockPos.containing(seat));
        player.stopRiding();
        player.setDeltaMovement(Vec3.ZERO);
        player.teleportTo(forest, seat.x, seat.y, seat.z, (float) Math.toDegrees(Math.atan2(seat.x - hers.x, hers.z - seat.z)), 10);
        player.resetFallDistance();
        Sitting.holdSitting(player);
        MariEntity mari = MariStory.atPicnicFor(player, forest);
        if (mari != null) {
            LadderStory.sitWith(player, mari);
        }
        // (Only now: taken there, it has changed places itself.)
        SITS.remove(player.getUUID());
        WITH_HER.add(player.getUUID());
        ForestStory.beat(player, BEAT);
        return true;
    }

    /** What she gave it, eaten: as a picnic's. */
    public static void eaten(ServerPlayer player) {
        if (!with(player)) {
            return;
        }
        player.setHealth(player.getMaxHealth());
        if (JuiceUtil.isOmori(player)) {
            Juice juice = JuiceUtil.get(player);
            JuiceUtil.setAndSync(player, juice.withCurrent(juice.max()));
        }
        MariEntity mari = MariStory.find(player.server);
        if (mari != null && player.getUUID().equals(mari.tiedTo())) {
            mari.setHealth(mari.getMaxHealth());
            mari.fullJuice();
        }
    }

    /** The client says a beat is over: whether it was this one. */
    static boolean finished(ServerPlayer player, String beat) {
        if (!BEAT.equals(beat)) {
            return false;
        }
        over(player);
        return true;
    }

    /** Over, to its end or cut short: it is free; sitting on by her as long as it stays still there. */
    private static void over(ServerPlayer player) {
        if (WITH_HER.remove(player.getUUID())) {
            Sitting.letGo(player);
            SITS.add(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (with(player) && (!player.isAlive() || !there(player) || !BEAT.equals(ForestStory.playing(player)))) {
            over(player);
        }
        if (SITS.contains(player.getUUID()) && (!player.isAlive() || !there(player) || !Sitting.sitting(player))) {
            SITS.remove(player.getUUID());
            LadderStory.upFrom(player);
        }
    }

    /** (Nor on its way there, all of it white already.) */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && (with(player) || HandStairsStory.goingUp(player))
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    /** (It leaves the game: her seat is LadderStory's to put away, its own Sitting's.) */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WITH_HER.remove(event.getEntity().getUUID());
        SITS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WITH_HER.clear();
        SITS.clear();
    }
}
