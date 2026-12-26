package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.FearBlackoutPayload;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The fear of drowning's fight going on a stage (fear/FearArena): the screen goes black, quickly, stays so a second
 * (the floor gives way meanwhile, unseen), and comes back. Over everything, the HUD hidden or not.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearBlackout {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("fear_blackout");

    private static long startMs = -1;
    private static int in, hold, out;

    static {
        FearBlackoutPayload.clientHandler = payload -> {
            startMs = Util.getMillis();
            in = Math.max(1, payload.in());
            hold = payload.hold();
            out = Math.max(1, payload.out());
        };
    }

    private FearBlackout() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    /** How black the screen is now (0 to 1). */
    public static float darkness() {
        if (startMs < 0) {
            return 0;
        }
        float t = (Util.getMillis() - startMs) / 50F;
        if (t < in) {
            return t / in;
        } else if (t < in + hold) {
            return 1;
        } else if (t < in + hold + out) {
            return 1 - (t - in - hold) / out;
        }
        startMs = -1;
        return 0;
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, FearBlackout::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        // (And inside the door OMORI comes out of after a fear.)
        float dark = Math.max(darkness(), FearExitClient.black(deltaTracker.getGameTimeDeltaPartialTick(false)));
        if (dark > 0) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Math.round(dark * 255) << 24);
        }
    }
}
