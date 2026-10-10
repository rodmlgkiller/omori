package com.omori.omorimod.battle;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.PlotArmorPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * OMORI's PLOT ARMOR (OmoriSource state 300, "Second Chance"): the first blow that would defeat an OMORI leaves it at 1
 * HEART instead ("OMORI did not succumb.", its inverted face and grey background in the portrait), and for a few
 * seconds after (DefeatConfig: 3) nothing takes it below 1. Then it is gone until OMORI has been out of combat a while
 * (DefeatConfig: 20 s). Without it, the blow doesn't kill either: OmoriDefeat takes OMORI back to WHITE SPACE. What
 * kills through anything (/kill, the void) still kills.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class PlotArmor {

    private static final String TAG = OmoriMod.MOD_ID + ":plot_armor";
    /** Game time until which each saved OMORI can't go below 1 HEART. */
    private static final Map<UUID, Long> GRACE = new HashMap<>();

    private PlotArmor() {
    }

    // ---------------------------------------------------------------- its state (kept with the player)

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(TAG)) {
            root.put(TAG, new CompoundTag());
        }
        return root.getCompound(TAG);
    }

    public static boolean ready(ServerPlayer player) {
        return !data(player).getBoolean("Used");
    }

    /** Ticks out of combat since it was used. */
    private static int calm(ServerPlayer player) {
        return data(player).getInt("Calm");
    }

    private static void set(ServerPlayer player, boolean used, int calm) {
        CompoundTag tag = data(player);
        tag.putBoolean("Used", used);
        tag.putInt("Calm", calm);
    }

    /** For tests and commands: back, at once. */
    public static void restore(ServerPlayer player) {
        set(player, false, 0);
        sync(player, 0);
    }

    static void sync(ServerPlayer player, int savedTicks) {
        int total = Math.max(1, DefeatConfig.plotArmorRechargeTicks());
        boolean ready = ready(player);
        PacketDistributor.sendToPlayer(player, new PlotArmorPayload(ready, ready ? 1 : Math.min(1, calm(player) / (float) total), savedTicks));
    }

    public static boolean inGrace(ServerPlayer player) {
        Long until = GRACE.get(player.getUUID());
        return until != null && player.level().getGameTime() < until;
    }

    // ---------------------------------------------------------------- the blow

    /** What gets through anything (/kill, the void): no PLOT ARMOR, no WHITE SPACE. */
    private static boolean unstoppable(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** While it is being taken back, nothing touches it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && OmoriDefeat.active(player) && !unstoppable(event.getSource())) {
            event.setCanceled(true);
        }
    }

    /** The HEART it is about to lose (after armor and absorption): never all of it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !JuiceUtil.isOmori(player) || unstoppable(event.getSource())) {
            return;
        }
        if (OmoriDefeat.active(player)) {
            event.setNewDamage(0);
            return;
        }
        float health = player.getHealth(), damage = event.getNewDamage();
        if (health - damage >= 1) {
            return;
        }
        // Down to 1, not below.
        event.setNewDamage(Math.max(0, health - 1));
        if (!inGrace(player)) {
            saveOrDefeat(player);
        }
    }

    /** Whatever else would kill it (not through everything): the same. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !JuiceUtil.isOmori(player) || unstoppable(event.getSource())) {
            return;
        }
        event.setCanceled(true);
        player.setHealth(1);
        if (!OmoriDefeat.active(player) && !inGrace(player)) {
            saveOrDefeat(player);
        }
    }

    private static void saveOrDefeat(ServerPlayer player) {
        if (ready(player)) {
            save(player);
        } else {
            OmoriDefeat.start(player);
        }
    }

    /** "OMORI did not succumb." */
    private static void save(ServerPlayer player) {
        set(player, true, 0);
        int grace = DefeatConfig.plotArmorGraceTicks();
        GRACE.put(player.getUUID(), player.level().getGameTime() + grace);
        OmoriMessages.show(player, Component.translatable("battle." + OmoriMod.MOD_ID + ".did_not_succumb"));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.DEFEAT_HEARTBEAT.get(), SoundSource.PLAYERS, 1, 1);
        sync(player, Math.max(grace, 40));
    }

    // ---------------------------------------------------------------- back after a while out of combat

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || ready(player) || !JuiceUtil.isOmori(player)) {
            return;
        }
        int calm = OmoriBattle.get(player).inCombat() || OmoriDefeat.active(player) ? 0 : calm(player) + 1;
        if (calm >= DefeatConfig.plotArmorRechargeTicks()) {
            set(player, false, 0);
            sync(player, 0);
            return;
        }
        set(player, true, calm);
        if (player.tickCount % 10 == 0) {
            sync(player, 0);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player, 0);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        GRACE.remove(event.getEntity().getUUID());
    }
}
