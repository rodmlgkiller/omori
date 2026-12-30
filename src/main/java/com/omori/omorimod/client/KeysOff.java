package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * This client's player while the camera is off it (a scene's own camera: client/ForestStoryClient's, FINAL STRIKE's side
 * shot, WHITE SPACE's, BLACK SPACE's...): its player's keys are nothing to it.
 * <p>
 * The game itself reads its keys into what its body does only while the camera is its own (LocalPlayer#serverAiStep:
 * "isControlledCamera"); off it, what it was doing as the camera left is simply kept: its walking on (to its side, forward),
 * its jumping, tick after tick, for as long as the scene lasts. So a scene begun while its player held a key to move
 * and jumped saw it hop again and again and slide off the way it was going, whatever the scene did to still its keys
 * (those are stilled where the game no longer looks; the user's: "conserva cierta inercia en bucle que hace que se mueva
 * durante esta y se buge, por ejemplo al estar en el aire y moverse a la izquierda al iniciar una animacion el jugador
 * hara como saltos repetidos y se deslizara a la izquierda al mismo tiempo, este problema seguramente este presente en
 * otras animaciones antiguas").
 * <p>
 * Here, every tick the camera is off it, before it moves: what it does of its own is nothing (no walking, no jumping, no
 * running on); and as the camera leaves it, what was carrying it along stops (it comes straight down if it was off the
 * floor). Whatever a scene does with it after that (walks it, drags it: its motion set by the scene) is the scene's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class KeysOff {

    /** Whether the camera was off this client's player on its last tick. */
    private static boolean away;
    /** For tests: how many ticks so far it has been stilled here. */
    private static int stilled;
    /** For tests: none of this done (how it was without it: what it kept doing with the camera off it). */
    public static boolean offForTests;

    private KeysOff() {
    }

    /** For tests: how many ticks this client's player has been stilled with the camera off it. */
    public static int stilledForTests() {
        return stilled;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean off = mc.player == player && mc.getCameraEntity() != null && (mc.getCameraEntity() != player || LastStandClient.locked()) && !offForTests;
        if (off) {
            player.xxa = 0;
            player.yya = 0;
            player.zza = 0;
            player.setJumping(false);
            player.setSprinting(false);
            if (!away) {
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(0, motion.y, 0);
            }
            stilled++;
        }
        away = off;
    }
}
