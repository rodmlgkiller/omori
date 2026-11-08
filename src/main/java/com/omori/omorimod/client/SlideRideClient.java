package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.headspace.SlideRide;
import com.omori.omorimod.headspace.SlideSeatEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * Going up and down the slide (headspace/SlideRide), for its rider: the screen black a moment as it starts (OMORI's
 * fade while it is put at the slide); its eyes eased along the way (to the ladder going up, then down the chute; the
 * mouse still looks round, drawn back gently). Its seat is never drawn.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SlideRideClient {

    /** How fast the eyes come round to the way's (of what is left, each tick). */
    private static final float EASE = 0.3F;

    private SlideRideClient() {
    }

    /** The local player's seat on a slide, if it is on one. */
    private static SlideSeatEntity seat() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() instanceof SlideSeatEntity seat ? seat : null;
    }

    /** How black the screen is t ticks in: going black, black while taken to the ladder, coming back. */
    public static float dark(float t) {
        if (t < SlideRide.DARK - 2) return Math.max(0, t / (SlideRide.DARK - 2));
        if (t < SlideRide.DARK + 2) return 1;
        return Math.max(0, 1 - (t - SlideRide.DARK - 2) / (SlideRide.CLIMB_FROM - SlideRide.DARK - 2));
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        SlideSeatEntity seat = seat();
        if (seat == null) return;
        float t = seat.time(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        float a = dark(t);
        if (a <= 0) return;
        var g = event.getGuiGraphics();
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (Mth.clamp(a, 0, 1) * 255) << 24);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        SlideSeatEntity seat = seat();
        LocalPlayer player = Minecraft.getInstance().player;
        if (seat == null || player == null || Minecraft.getInstance().isPaused()) return;
        float t = seat.time(0);
        if (t < 3) {
            // (Not Minecraft's "Press Shift to Dismount": nobody gets off midway.)
            Minecraft.getInstance().gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false);
        }
        float[] look = SlideRide.look(t, seat.yaw0());
        // (Turned at once while the screen is black: put at the ladder.)
        float ease = t >= SlideRide.DARK && t < SlideRide.DARK + 2 ? 1 : EASE;
        float yaw = player.getYRot() + Mth.wrapDegrees(look[0] - player.getYRot()) * ease;
        float pitch = Mth.lerp(ease, player.getXRot(), look[1]);
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.setYHeadRot(yaw);
        player.setYBodyRot(yaw);
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {

        private Registration() {
        }

        @SubscribeEvent
        public static void register(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.SLIDE_SEAT.get(), NoopRenderer::new);
        }
    }
}
