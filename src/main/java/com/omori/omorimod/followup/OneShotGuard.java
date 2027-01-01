package com.omori.omorimod.followup;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SparedPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.OmoriCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * No player brought down at once by an ulti (one of OMORI's four third follow-ups: {@link Ultis}). The user's (2027-01-01): "haz
 * que haya una opcion para evitar anti oneshots, si un jugador esta por encima de 70% de vida se quedara a un 10% al recibir una
 * ulti que lo oneshotease, esto se desactiva durante 10 minutos despues de activarse o despues de que el jugado use un totem,
 * estara activado tambien por defecto". On or off, and each of those numbers: {@link UltisConfig}.
 * <p>
 * An ulti is many blows, and a knife hit before them that sets it off: whoever had more than that much of their health before
 * that hit ({@link #begins}) is not brought down by any of them. They go down to their tenth and stay there, whatever the rest
 * of it would take ({@link #onDamage}); what they are not let take meanwhile is kept, to know whether it would have killed them: if
 * it all comes to less than that, its last blow takes it (under a tenth too: it was not going to kill), and nothing is used
 * up. If it would have: they are spared, it is seen ({@link #spare}), and for ten minutes of the world's time no ulti is kept from
 * killing them again. A totem that saves them, from whatever it is, counts as much.
 * <p>
 * Players who are no OMORI: another OMORI it does not protect (the user's, later: "el plot armor no debe proteger a otros omori"),
 * which has its own PLOT ARMOR (battle/PlotArmor) as it has it from anything. Nor what is between an OMORI and the mod's own
 * (OMORI?, STRANGER): those fights are as they were.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OneShotGuard {

    /**
     * TERMINATE's last cut throws its target up: coming down from that (so many blocks at the most, so many ticks after) is its
     * doing too, and takes nothing more from whom it is not to kill.
     */
    private static final float THROWN_FALLS = 5;
    private static final int THROWN_TICKS = 60;

    /** An ulti going on, on a player who had most of their health as it began. */
    private static final class Guarded {
        final ServerPlayer player;
        /** Whether it kills with its last blow only (TERMINATE, MEMENTO MORI: whom they are done to does not die of them before it). */
        final boolean atLast;
        /** What its blows would have taken by now, and have not been let. */
        float owed;
        /** Whether it would have killed them by now. */
        boolean spared;

        Guarded(ServerPlayer player, boolean atLast) {
            this.player = player;
            this.atLast = atLast;
        }
    }

    /** ...by whose it is. */
    private static final Map<UUID, Guarded> GUARDED = new HashMap<>();
    /** The one that is dealing a blow right now, and whether that is its last. */
    @Nullable
    private static Guarded dealing;
    private static boolean last;
    /** Who has just been through one of these, until when (server ticks) their fall is its doing. */
    private static final Map<UUID, Integer> THROWN = new HashMap<>();

    /** The last hit of a player's that landed on another, and what health that one had before it. */
    private record Hit(UUID by, UUID on, float had, int at) {
    }

    @Nullable
    private static Hit hit;

    private OneShotGuard() {
    }

    // ---------------------------------------------------------------- its time

    /** Whether an ulti would be kept from killing that player now: none has been, nor has a totem saved them, in the last ten minutes. */
    public static boolean ready(ServerPlayer player) {
        long used = player.getData(ModAttachments.ONE_SHOT_GUARD), now = player.level().getGameTime();
        // (Later than now: of another world's time.)
        return used < 0 || used > now || now - used >= UltisConfig.guardTicks();
    }

    private static void used(ServerPlayer player) {
        player.setData(ModAttachments.ONE_SHOT_GUARD, player.level().getGameTime());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTotem(LivingUseTotemEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            used(player);
        }
    }

    // ---------------------------------------------------------------- an ulti

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHit(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof ServerPlayer by && by != player) {
            hit = new Hit(by.getUUID(), player.getUUID(), player.getHealth() + event.getNewDamage(), player.server.getTickCount());
        }
    }

    /**
     * One of {@code caster}'s begins on {@code target}, set off by its knife hit that has just landed or, FRENZY, by catching
     * it. {@code atLast}: it kills with its last blow only.
     */
    static void begins(ServerPlayer caster, LivingEntity target, boolean atLast) {
        GUARDED.remove(caster.getUUID());
        if (!UltisConfig.guard() || !(target instanceof ServerPlayer player) || JuiceUtil.isOmori(player) || !Ultis.player(caster, player) || !ready(player)) {
            return;
        }
        boolean setOff = hit != null && hit.at == player.server.getTickCount() && hit.on.equals(player.getUUID()) && hit.by.equals(caster.getUUID());
        if ((setOff ? hit.had : player.getHealth()) > player.getMaxHealth() * UltisConfig.guardFrom()) {
            GUARDED.put(caster.getUUID(), new Guarded(player, atLast));
        }
    }

    /** A blow of {@code caster}'s ulti on {@code target}, dealt by {@code deals} ({@code isLast}: the last of it). What that says. */
    static boolean blow(ServerPlayer caster, LivingEntity target, boolean isLast, BooleanSupplier deals) {
        Guarded guarded = GUARDED.get(caster.getUUID());
        if (guarded == null || guarded.player != target) {
            return deals.getAsBoolean();
        }
        dealing = guarded;
        last = isLast;
        try {
            return deals.getAsBoolean();
        } finally {
            if ((isLast || guarded.spared) && holds(target)) {
                THROWN.put(target.getUUID(), guarded.player.server.getTickCount() + THROWN_TICKS);
            }
            dealing = null;
            if (isLast) {
                GUARDED.remove(caster.getUUID());
            }
        }
    }

    /** Whether what is hurting that one right now is an ulti that is not to kill them. */
    private static boolean holds(LivingEntity target) {
        return dealing != null && dealing.player == target && (dealing.spared || ready(dealing.player));
    }

    private static float tenth(ServerPlayer player) {
        return player.getMaxHealth() * UltisConfig.guardLeaves();
    }

    /**
     * What a blow is about to take from someone, all that makes it more or less done with (stats/OmoriCombat#onDamagePre, which
     * calls this): one of an ulti's on a player it is not to kill takes them no lower than their tenth. (Shown as what it was all
     * the same.)
     */
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (dealing == null || dealing.player != event.getEntity()) {
            return;
        }
        Guarded guarded = dealing;
        ServerPlayer player = guarded.player;
        boolean holds = holds(player);
        float damage = event.getNewDamage(), due = damage + guarded.owed;
        if (holds && !guarded.spared && (last || !guarded.atLast) && due >= player.getHealth() + player.getAbsorptionAmount()) {
            guarded.spared = true;
            spare(player);
        }
        float takes = due;
        // (Its last, and it does not kill: all of it. Nor is anything kept from one it no longer holds: another ulti, or a totem, came first.)
        if (guarded.spared || holds && !last) {
            takes = Math.min(due, player.getAbsorptionAmount() + Math.max(0, player.getHealth() - tenth(player)));
        }
        guarded.owed = guarded.spared ? 0 : due - takes;
        if (takes != damage) {
            OmoriCombat.showAs(player, damage);
            event.setNewDamage(takes);
        }
    }

    /**
     * It would have killed them: their tenth left. A heart with wings and a halo is seen to break over them by everyone around,
     * and on their own screen (client/WingedHearts), OMORI's heartbeat with it (the user's, in place of a line that said so:
     * "en vez de salir el mensaje de did not succumb saldra un corazon con alas y una aureola rompiendose").
     */
    private static void spare(ServerPlayer player) {
        used(player);
        // (Lower already, by what was not this ulti's: back up to it.)
        player.setHealth(Math.max(player.getHealth(), tenth(player)));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SparedPayload(player.getId()));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.DEFEAT_HEARTBEAT.get(), SoundSource.PLAYERS, 1, 1);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (THROWN.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Integer until = THROWN.get(player.getUUID());
        if (until == null) {
            return;
        }
        if (player.server.getTickCount() > until) {
            THROWN.remove(player.getUUID());
        } else if (event.getDistance() <= THROWN_FALLS) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        GUARDED.remove(event.getEntity().getUUID());
        THROWN.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GUARDED.clear();
        THROWN.clear();
        hit = null;
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: an ulti of {@code caster}'s on {@code player}, its blows taking exactly so much each, one after another (the last of them its last). */
    public static void ultiForTests(ServerPlayer caster, ServerPlayer player, boolean atLast, float... blows) {
        begins(caster, player, atLast);
        for (int i = 0; i < blows.length; i++) {
            float takes = blows[i];
            blow(caster, player, i == blows.length - 1, () -> player.hurt(OmoriDamageTypes.glitch(player.level()), takes));
        }
    }

    /** For tests: that player spared (or saved by a totem) so many ticks ago; less than none: never. */
    public static void usedForTests(ServerPlayer player, long ago) {
        player.setData(ModAttachments.ONE_SHOT_GUARD, ago < 0 ? -1 : player.level().getGameTime() - ago);
    }

    /** For tests: how long ago (ticks) that was, or -1: never. */
    public static long usedForTests(ServerPlayer player) {
        long used = player.getData(ModAttachments.ONE_SHOT_GUARD);
        return used < 0 ? -1 : player.level().getGameTime() - used;
    }
}
