package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.KnifeFallPayload;
import com.omori.omorimod.network.WhiteSpaceActionPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * OMORI's knife falling in WHITE SPACE (OmoriSource map 87, event 8), once the line of the fourth thing is gone, at
 * OMORI's 60 frames a second: the player stops, 30 frames later BA_Rumble1 (pitch 50) and the screen shakes for 120
 * frames, 60 more and SE_Knife_Drop (pitch 150): only then is the knife on the floor (the server puts it
 * somewhere out of the player's sight), 60 more and "Something fell nearby.", and the player can move again.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class KnifeFallScene {

    private static final int RUMBLE = 30, SHAKE_FRAMES = 120, KNIFE = RUMBLE + SHAKE_FRAMES + 60, MESSAGE = KNIFE + 60;
    /** Screen shake power 5, speed 5, as a view swing. */
    private static final long SHAKE_PERIOD_MS = 100;
    private static final float SHAKE_DEGREES = 1.2F;

    private static boolean waiting;
    private static long start = -1;
    private static int step;

    static {
        KnifeFallPayload.clientHandler = () -> {
            waiting = true;
            start = -1;
        };
    }

    private KnifeFallScene() {
    }

    /** For tests: whether the scene is on. */
    public static boolean playing() {
        return waiting || start >= 0;
    }

    private static float frame() {
        return (Util.getMillis() - start) * 60 / 1000F;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        // Once the last line is gone and nothing else is on screen (a scene, the arrival).
        if (waiting && OmoriMessageBox.currentText() == null && Minecraft.getInstance().screen == null) {
            waiting = false;
            start = Util.getMillis();
            step = 0;
        }
        if (start < 0) {
            return;
        }
        float frame = frame();
        if (step == 0 && frame >= RUMBLE) {
            step = 1;
            play(ModSounds.WHITE_SPACE_RUMBLE.value(), 0.5F);
            CameraShake.shake(SHAKE_FRAMES * 1000L / 60, SHAKE_PERIOD_MS, SHAKE_DEGREES, false);
        }
        if (step == 1 && frame >= KNIFE) {
            step = 2;
            play(ModSounds.WHITE_SPACE_KNIFE_DROP.value(), 1.5F);
            // Only now is it on the floor (somewhere the player isn't looking).
            PacketDistributor.sendToServer(new WhiteSpaceActionPayload(WhiteSpaceActionPayload.Action.KNIFE_LANDS));
        }
        if (step == 2 && frame >= MESSAGE) {
            start = -1;
            OmoriMessageBox.show(Component.translatable("whitespace." + OmoriMod.MOD_ID + ".fell"));
        }
    }

    private static void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.9F));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        waiting = false;
        start = -1;
    }

    /** StopPlayerMovement: nobody walks off meanwhile. */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (start >= 0) {
            event.getInput().forwardImpulse = 0;
            event.getInput().leftImpulse = 0;
            event.getInput().jumping = false;
            event.getInput().up = event.getInput().down = event.getInput().left = event.getInput().right = false;
        }
    }
}
