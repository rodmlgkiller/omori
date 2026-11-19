package com.omori.omorimod.juice;

import com.omori.omorimod.OmoriMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Drops of JUICE on the ground ({@link JuiceDropEntity}), what of them is every tick's: what each player has taken up in
 * the last moment is shown over it as one number (a dozen drops drawn in at once were a dozen numbers in a column).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class JuiceDrops {

    private JuiceDrops() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        JuiceDropEntity.showTaken(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        JuiceDropEntity.forget();
    }
}
