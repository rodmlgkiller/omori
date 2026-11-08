package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.DaddyLongLegsEntity;
import com.omori.omorimod.headspace.GlitchBridge;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * DADDY LONGLEGS, as this client knows him (headspace/DaddyLongLegs: "fx:daddy:stage:left"): on the glitched bridge
 * (client/GlitchBridgeClient draws him), or gone from it since then (glitching away there a moment); and what is heard and
 * felt as he glitches away and into being (the playground's, client/DaddyLongLegsRenderer draws him): her glitch's sounds,
 * the screen erroring and shaking for whoever is near.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class DaddyLongLegsClient {

    /** 0: on the bridge; 1: at the playground, since he left the bridge then (game time; -1: never seen). */
    private static int stage;
    private static long bridgeLeft = -1;
    private static boolean bridgeHeard, bridgeFell;
    /** What each of him near was doing a moment ago; whether his going out like an old screen was heard. */
    private static final Map<Integer, DaddyLongLegsEntity.Doing> LAST = new HashMap<>();
    private static final Map<Integer, Boolean> COLLAPSED = new HashMap<>();

    private DaddyLongLegsClient() {
    }

    static void told(int where, long left) {
        if (where != stage || left != bridgeLeft) {
            bridgeHeard = bridgeFell = false;
        }
        stage = where;
        bridgeLeft = left;
    }

    /** Whether he is on the bridge (as he was at first). */
    public static boolean onBridge() {
        return stage == 0;
    }

    /** How far his glitching away from the bridge has gone (0 to 1), or -1 (not now). */
    public static float leavingBridge(long now, float partialTick) {
        if (stage == 0 || bridgeLeft < 0 || now < bridgeLeft || now >= bridgeLeft + DaddyLongLegsEntity.GLITCH_TICKS) {
            return -1;
        }
        return Math.min(1, (now - bridgeLeft + partialTick) / DaddyLongLegsEntity.GLITCH_TICKS);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null
                || mc.level.dimension() != Headspace.LEVEL && !com.omori.omorimod.deepwell.DeepWell.isIn(mc.level)) {
            return;
        }
        long now = mc.level.getGameTime();
        float bridge = leavingBridge(now, 0);
        if (bridge >= 0) {
            Vec3 at = GlitchBridge.daddy().add(0, 2, 0);
            if (!bridgeHeard) {
                bridgeHeard = true;
                gone(at);
            }
            if (!bridgeFell && bridge > 0.72F) {
                bridgeFell = true;
                sound(at, ModSounds.MARI_TV_OFF.get(), 1.3F, 0.75F);
            }
        }
        for (DaddyLongLegsEntity daddy : mc.level.getEntitiesOfClass(DaddyLongLegsEntity.class, mc.player.getBoundingBox().inflate(64))) {
            DaddyLongLegsEntity.Doing doing = daddy.doing(now), was = LAST.put(daddy.getId(), doing);
            Vec3 at = daddy.position().add(0, 2, 0);
            // (One seen coming the moment he is here, down in the DEEP WELL: heard and felt too.)
            if (was != null && was != doing || was == null && daddy.visiting() && doing == DaddyLongLegsEntity.Doing.COMING) {
                switch (doing) {
                    case LEAVING -> {
                        gone(at);
                        COLLAPSED.put(daddy.getId(), false);
                    }
                    case COMING, RETURNING -> {
                        // (Down in the DEEP WELL too: as at the playground.)
                        sound(at, ModSounds.MARI_STATIC.get(), 1, 1);
                        sound(at, ModSounds.MARI_GLITCH.get(), 1.2F, 1.4F);
                        if (mc.player.distanceToSqr(at) < 24 * 24) {
                            burst();
                        }
                    }
                    case THERE -> {
                        if (was == DaddyLongLegsEntity.Doing.COMING || was == DaddyLongLegsEntity.Doing.RETURNING) {
                            sound(at, ModSounds.MARI_DISTORT.get(), 0.8F, 1.6F);
                        }
                    }
                    default -> {
                    }
                }
            }
            if (doing == DaddyLongLegsEntity.Doing.LEAVING && daddy.glitching(now, 0) > 0.72F && !COLLAPSED.getOrDefault(daddy.getId(), true)) {
                COLLAPSED.put(daddy.getId(), true);
                sound(at, ModSounds.MARI_TV_OFF.get(), 1.3F, 0.75F);
            }
        }
    }

    /** Glitching away: her glitch, deep; static; distorted. */
    private static void gone(Vec3 at) {
        sound(at, ModSounds.MARI_GLITCH.get(), 1.4F, 0.55F);
        sound(at, ModSounds.MARI_DISTORT.get(), 1.2F, 0.7F);
        sound(at, ModSounds.MARI_STATIC.get(), 1, 0.8F);
    }

    /** The screen erroring and shaking as long as a glitch's coming lasts. */
    static void burst() {
        long ms = DaddyLongLegsEntity.GLITCH_TICKS * 50L;
        ForestStoryClient.screenErrors(ms);
        CameraShake.shake((long) (ms / WhiteSpaceSceneScreen.speed), 55, 2.2F, true);
    }

    private static void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            mc.level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.NEUTRAL, volume, pitch, false);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stage = 0;
        bridgeLeft = -1;
        LAST.clear();
        COLLAPSED.clear();
    }
}
