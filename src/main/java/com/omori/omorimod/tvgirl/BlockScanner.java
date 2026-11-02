package com.omori.omorimod.tvgirl;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * BLOCK SCANNER (TV GIRL'S REMOTE EXECUTOR's menu of hacks): on, every block of the kind chosen within {@link #RANGE}
 * blocks of OMORI shows to it through anything, outlined in her pink, a line from its eyes to it (client/BlockScannerClient).
 * It costs JUICE: one when turned on, one more every {@link #JUICE_EVERY} ticks while on; out of JUICE (or the REMOTE
 * EXECUTOR no longer equipped, or no longer OMORI) it goes off.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class BlockScanner {

    /** How far round OMORI it finds them (blocks, from the middle of its body to theirs). */
    public static final double RANGE = 12;
    /** One JUICE every 5 seconds. */
    public static final int JUICE_EVERY = 100;
    /** When each player on pays next (game time). */
    private static final Map<UUID, Long> NEXT_JUICE = new HashMap<>();

    private BlockScanner() {
    }

    /** Whether a block can be looked for: one there is, anything but air. */
    public static boolean scannable(ResourceLocation id) {
        Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(id);
        return block.isPresent() && !block.get().defaultBlockState().isAir();
    }

    /** Turned on (its menu): looking for that block, a JUICE paid now. */
    public static void start(ServerPlayer player, ResourceLocation block) {
        ExecutorData data = RemoteExecutor.data(player);
        if (!RemoteExecutor.usable(player) || !scannable(block)) {
            return;
        }
        Juice juice = JuiceUtil.get(player);
        if (juice.current() < 1) {
            ModSounds.playAt(player, ModSounds.MENU_BUZZER);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".scanner.no_juice"));
            return;
        }
        JuiceUtil.setAndSync(player, juice.withCurrent(juice.current() - 1));
        NEXT_JUICE.put(player.getUUID(), player.level().getGameTime() + JUICE_EVERY);
        RemoteExecutor.set(player, data.withScan(Optional.of(block)));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.HEADSPACE_TV_BLIP, net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.5F);
    }

    /** Turned off (its menu, or out of JUICE...). */
    public static void stop(ServerPlayer player) {
        NEXT_JUICE.remove(player.getUUID());
        ExecutorData data = RemoteExecutor.data(player);
        if (data.scan().isPresent()) {
            RemoteExecutor.set(player, data.withScan(Optional.empty()));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || RemoteExecutor.data(player).scan().isEmpty()) {
            return;
        }
        if (!RemoteExecutor.usable(player) || !RemoteExecutor.data(player).equipped()) {
            stop(player);
            return;
        }
        long now = player.level().getGameTime(), next = NEXT_JUICE.computeIfAbsent(player.getUUID(), uuid -> now + JUICE_EVERY);
        if (now < next) {
            return;
        }
        Juice juice = JuiceUtil.get(player);
        if (juice.current() < 1) {
            stop(player);
            ModSounds.playAt(player, ModSounds.MENU_BUZZER);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".scanner.out_of_juice"));
            return;
        }
        JuiceUtil.setAndSync(player, juice.withCurrent(juice.current() - 1));
        NEXT_JUICE.put(player.getUUID(), next + JUICE_EVERY);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NEXT_JUICE.remove(event.getEntity().getUUID());
    }
}
