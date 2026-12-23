package com.omori.omorimod.client.faceless;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.CameraShake;
import com.omori.omorimod.client.CinematicScreen;
import com.omori.omorimod.client.ForestStoryClient;
import com.omori.omorimod.faceless.MeatRoom;
import com.omori.omorimod.headspace.Headspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * MEAT ROOM's faceless ones begin to come out of its holes, watched (faceless/MeatRoom.OPENS, the same time there): the camera
 * out of OMORI's head to the first one's hole, down at it as it heaves itself up; back and up, the others coming out all
 * round it; the first of them out and walking; back in OMORI's head.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FacelessScene {

    /** (Ticks) At the first one's hole; back from it; all of them seen; back into OMORI's head. */
    private static final int THERE = 16, BACK = 68, WIDE = 90, HOME = MeatRoom.OPENS - 16, OVER = MeatRoom.OPENS - 2;

    private static int age = -1;
    private static Vec3 hole = Vec3.ZERO, toOmori = Vec3.ZERO, aside = Vec3.ZERO, look = Vec3.ZERO;

    private FacelessScene() {
    }

    public static boolean playing() {
        return age >= 0;
    }

    public static void start(Vec3 at) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        hole = at;
        toOmori = player.position().subtract(at).multiply(1, 0, 1).normalize();
        aside = new Vec3(-toOmori.z, 0, toOmori.x);
        age = 0;
        Minecraft.getInstance().setScreen(new CinematicScreen());
        Vec3 eye = player.getEyePosition();
        look = hole.add(0, 0.3, 0);
        ForestStoryClient.cinematic(eye, null, shot(2.9, 0.9, 1.9), eye.add(player.getLookAngle().scale(4)), look, THERE * 50L);
    }

    /** A place for the camera: that far from the hole towards OMORI, to that side, so high (blocks). */
    private static Vec3 shot(double near, double side, double up) {
        return hole.add(toOmori.scale(near)).add(aside.scale(side)).add(0, up, 0);
    }

    private static void move(Vec3 to, Vec3 lookTo, int ticks) {
        Vec3 from = ForestStoryClient.cameraNow();
        ForestStoryClient.cinematic(from == null ? to : from, null, to, look, lookTo, ticks * 50L);
        look = lookTo;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (age < 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !player.isAlive() || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MeatRoom.MAP) {
            stop();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        age++;
        if (age == THERE) {
            // In on it, slowly, all the while it trembles.
            move(shot(2.1, 0.7, 1.75), hole.add(0, 0.45, 0), BACK - THERE);
            CameraShake.shake((BACK - THERE) * 50L, 60, 0.25F, false);
        } else if (age == BACK) {
            move(shot(4.6, 2.4, 3.2), hole.add(toOmori.scale(-1.6)).add(0, 0.3, 0), WIDE - BACK);
        } else if (age == WIDE) {
            move(shot(5.2, 1.2, 3), hole.add(toOmori.scale(-0.4)).add(0, 0.5, 0), HOME - WIDE);
        } else if (age == HOME) {
            Vec3 eye = player.getEyePosition();
            move(eye, eye.add(player.getLookAngle().scale(4)), OVER - HOME);
        } else if (age >= OVER) {
            stop();
        }
    }

    private static void stop() {
        age = -1;
        ForestStoryClient.endCinematic();
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CinematicScreen) {
            mc.setScreen(null);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        if (age >= 0) {
            stop();
        }
    }
}
