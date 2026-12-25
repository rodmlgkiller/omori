package com.omori.omorimod.tvgirl;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.headspace.DaddyLongLegs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * PASSIVE CLEANUP (the user's): the "new thingy" TV GIRL adds to her REMOTE EXECUTOR as she gives OMORI its follow-ups
 * (headspace/LadderStory, beat "tv_girl_followups"), to go with DADDY LONGLEGS. A passive of its menu of hacks
 * (client/RemoteExecutorScreen), turned on and off there, that costs nothing. On: a thing lying about that its OMORI
 * stops seeing (out of its sight's reach, or its OMORI gone to another place), no one else there to see it, does not stay
 * where it is, frozen as all that is not loaded: it goes straight to what DADDY LONGLEGS can be asked for
 * (DaddyLongLegs.lose), marked "(cleanup)" there. Never what an OMORI dropped defeated by damage ({@link #keep}).
 * <p>
 * With it comes the other thing she says then: he finds what is asked of him in a quarter of the time for that OMORI
 * ({@link #has}: whether or not the passive is on; DaddyLongLegs.fast).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class PassiveCleanup {

    /** What marks a thing lying about that never goes to cleanup (its own data). */
    private static final String KEPT = "OmoriNoCleanup";
    /** Who sees each thing lying about now (the server's own tracking, told as it changes). */
    private static final Map<ItemEntity, Set<UUID>> SEEN = new WeakHashMap<>();
    /** Those taken this tick: gone at its end (never while the world is going through what it holds). */
    private static final List<ItemEntity> TAKEN = new ArrayList<>();

    private PassiveCleanup() {
    }

    /** Whether that OMORI's REMOTE EXECUTOR has it (TV GIRL has given it its follow-ups, and talked it through her executor). */
    public static boolean has(Player player) {
        return RemoteExecutor.usable(player) && FollowUps.unlocked(player);
    }

    /** Whether it is on for that OMORI. */
    public static boolean on(Player player) {
        return has(player) && RemoteExecutor.data(player).cleanup();
    }

    /** Turned on or off (her menu of hacks). */
    public static void set(ServerPlayer player, boolean on) {
        if (has(player) && RemoteExecutor.data(player).cleanup() != on) {
            RemoteExecutor.set(player, RemoteExecutor.data(player).withCleanup(on));
        }
    }

    /** Whether that thing lying about never goes to cleanup. */
    public static boolean kept(ItemEntity item) {
        return item.getPersistentData().getBoolean(KEPT);
    }

    /** That thing lying about never goes to cleanup. */
    public static void keep(ItemEntity item) {
        item.getPersistentData().putBoolean(KEPT, true);
    }

    /** What a player drops dying is never cleaned up (an OMORI's defeat's: battle/OmoriDefeat.dropLosses). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer) {
            event.getDrops().forEach(PassiveCleanup::keep);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ItemEntity item && event.getEntity() instanceof ServerPlayer player) {
            SEEN.computeIfAbsent(item, i -> new HashSet<>()).add(player.getUUID());
        }
    }

    /**
     * A thing lying about no longer seen by a player. Still in the world (not picked up, not despawned, not gone with
     * anything else), no one else seeing it, and that player's PASSIVE CLEANUP on: taken. (Not as that player leaves the
     * game, nor dies: only walking away from it, or going elsewhere.)
     */
    @SubscribeEvent
    public static void onStopTracking(PlayerEvent.StopTracking event) {
        if (!(event.getTarget() instanceof ItemEntity item) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Set<UUID> seen = SEEN.get(item);
        if (seen != null) {
            seen.remove(player.getUUID());
        }
        if (seen != null && !seen.isEmpty() || item.isRemoved() || item.getItem().isEmpty() || item.getPersistentData().getBoolean(KEPT)) {
            return;
        }
        Entity.RemovalReason gone = player.getRemovalReason();
        if (gone != null && gone != Entity.RemovalReason.CHANGED_DIMENSION || player.isDeadOrDying() || !on(player)) {
            return;
        }
        ItemStack stack = item.getItem().copy();
        // (Nothing of it left at once: emptied, it is neither saved with where it lies nor there again later. Taken out of
        // the world at the tick's end: this comes while the world goes through what it holds.)
        item.setItem(ItemStack.EMPTY);
        TAKEN.add(item);
        DaddyLongLegs.lose(player.server, stack, true);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (TAKEN.isEmpty()) {
            return;
        }
        for (ItemEntity item : TAKEN) {
            if (!item.isRemoved()) {
                item.discard();
            }
        }
        TAKEN.clear();
    }

    /** For tests: whether anyone sees that thing lying about now. */
    public static boolean seenForTests(ItemEntity item) {
        Set<UUID> seen = SEEN.get(item);
        return seen != null && !seen.isEmpty();
    }
}
