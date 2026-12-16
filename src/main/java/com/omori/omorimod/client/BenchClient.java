package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Who sits on a bench (Headspace.sit: riding an empty display) has its legs out before the bench, not turning through its
 * back with its head as a rider's do: only its head looks round.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BenchClient {

    /** How far its head turns before its body goes with it (degrees). */
    private static final float NECK = 75;

    private BenchClient() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide && player.getVehicle() instanceof Display.ItemDisplay chair && Headspace.hasMaps(player.level())) {
            float head = Mth.wrapDegrees(player.getYHeadRot() - chair.getYRot());
            player.yBodyRot = chair.getYRot() + head - Mth.clamp(head, -NECK, NECK);
        }
    }
}
