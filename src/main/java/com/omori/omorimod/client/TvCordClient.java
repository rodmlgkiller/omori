package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * TV GIRL's house's cord's scene on the client (headspace/LadderStory, WhiteSpaceSceneScreen's "tv_cord"): what it asks
 * to connect to (the world being played's name, as the file it is, as glitched as can be); OMORI walking with its plug to
 * the grass block (its keys doing nothing: walked, turned the way it goes); then everything glitching, the house and the
 * grass block hardest (TvHouseRenderer, ForestPortalRenderer: surge), the screen's errors, the camera shaking, glitch
 * noises, dying down till they hold.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class TvCordClient {

    /** OMORI's walk with the plug: blocks a tick (a walk). */
    private static final double PACE = 0.12;
    /** Glyphs the world's name is glitched with (stray ones), its glitch colours. */
    private static final String GLYPHS = "#%&@$?!/\\|<>=~^*{}[]0123456789";
    private static final int[] COLOURS = {0xFF2B4E, 0x2BF6FF, 0xFFFFFF, 0xC779FF};

    /** Where OMORI walks to now (null: not walked), whether it got there, what to turn to then. */
    @Nullable
    private static Vec3 walkTo, faceTo;
    private static boolean arrived;
    /** Everything glitching: since when (Freeze ms; -1 not), how long; the next noise. */
    private static long surgeStart = -1, surgeMs = 1, nextNoise;
    /** OMORI's arm out with the plug to the grass block: since when (Freeze ms; -1 not), how long. */
    private static long reachStart = -1, reachMs = 1;
    private static final Random RANDOM = new Random();

    private TvCordClient() {
    }

    /**
     * What the cord asks to connect to: the world being played's name (its save's; a server's name over there), as the file
     * it is (.dat), as glitched as can be: most of its letters never still (scrambled as they're drawn), some doubled,
     * stray glyphs between, in glitch colours.
     */
    public static Component worldName() {
        Minecraft mc = Minecraft.getInstance();
        String name = mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null ? mc.getSingleplayerServer().getWorldData().getLevelName()
                : mc.getCurrentServer() != null ? mc.getCurrentServer().name : "world";
        name = name + ".dat";
        Random r = new Random(name.hashCode());
        MutableComponent out = Component.empty();
        for (char c : name.toCharArray()) {
            Style style = Style.EMPTY.withColor(COLOURS[r.nextInt(COLOURS.length)]);
            if (c != ' ' && r.nextFloat() < 0.6F) {
                style = style.withObfuscated(true);
            }
            String s = String.valueOf(c);
            if (r.nextFloat() < 0.18F) {
                s = s + s;
            }
            out.append(Component.literal(s).withStyle(style));
            if (r.nextFloat() < 0.14F) {
                out.append(Component.literal(String.valueOf(GLYPHS.charAt(r.nextInt(GLYPHS.length()))))
                        .withStyle(Style.EMPTY.withColor(COLOURS[r.nextInt(COLOURS.length)]).withObfuscated(true)));
            }
        }
        return out;
    }

    /** OMORI walking to {@code to} (on the ground), then turned to {@code face}. */
    public static void walk(Vec3 to, Vec3 face) {
        walkTo = to;
        faceTo = face;
        arrived = false;
        reachStart = -1;
    }

    /** Whether OMORI got where it walked to. */
    public static boolean arrived() {
        return arrived;
    }

    /** OMORI's arm going out to the grass block over {@code ms}: the plug from its hand into the block (TvHouseRenderer). */
    public static void reach(long ms) {
        reachStart = Freeze.now();
        reachMs = Math.max(1, ms);
    }

    /** How far the plug has gone from OMORI's hand into the grass block (0..1, eased; 0 not reaching). */
    public static float reached() {
        if (reachStart < 0) {
            return 0;
        }
        float k = Math.min(1, (Freeze.now() - reachStart) / (float) reachMs);
        return k * k * (3 - 2 * k);
    }

    /** Everything glitching for {@code ms}, the house and the grass block hardest, dying down till they hold. */
    public static void surge(long ms) {
        surgeStart = Freeze.now();
        surgeMs = Math.max(1, ms);
        nextNoise = surgeStart;
        TvHouseRenderer.surge(ms);
        ForestPortalRenderer.surge(ms);
        ForestStoryClient.screenErrors((long) (ms * 0.6F));
        CameraShake.shake((long) (ms * 0.55F), 55, 3.5F, true);
        sound(ModSounds.HEADSPACE_TV_BLIP.get(), 0.7F);
        sound(ModSounds.MARI_STATIC.get(), 1);
        sound(ModSounds.MARI_DISTORT.get(), 0.6F);
    }

    /** How hard everything glitches now (0..1). */
    public static float surging() {
        return TvHouseRenderer.surge();
    }

    /** All of it over (the scene closed). */
    public static void stop() {
        walkTo = null;
        faceTo = null;
        surgeStart = -1;
        reachStart = -1;
    }

    private static void sound(net.minecraft.sounds.SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.8F));
    }

    /** Walked: its keys do nothing, its motion along to where it goes, turned that way; there, turned to the block. */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (walkTo == null) {
            return;
        }
        net.minecraft.client.player.Input input = event.getInput();
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        LocalPlayer player = (LocalPlayer) event.getEntity();
        Vec3 to = walkTo.subtract(player.position()).multiply(1, 0, 1);
        double left = to.length();
        Vec3 look = left < 0.1 && faceTo != null ? faceTo.subtract(player.position()) : to;
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        player.setYRot(yaw);
        player.yBodyRot = yaw;
        player.setYHeadRot(yaw);
        if (left < 0.1) {
            player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
            arrived = true;
            walkTo = null;
            return;
        }
        Vec3 step = to.scale(Math.min(PACE, left) / left);
        player.setDeltaMovement(step.x, player.getDeltaMovement().y, step.z);
    }

    /** Glitch noises while everything glitches, fewer as it holds. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        if (surgeStart < 0) {
            return;
        }
        long now = Freeze.now();
        float g = TvHouseRenderer.surge();
        if (g <= 0 && now - surgeStart > surgeMs) {
            surgeStart = -1;
            return;
        }
        if (now >= nextNoise && g > 0.05F) {
            sound(ModSounds.MARI_GLITCH.get(), 0.5F + RANDOM.nextFloat() * (0.5F + g));
            if (RANDOM.nextFloat() < 0.3F * g) {
                sound(ModSounds.MARI_STATIC.get(), 0.6F + RANDOM.nextFloat() * 0.6F);
            }
            nextNoise = now + (long) Mth.lerp(g, 700, 110) + RANDOM.nextInt(120);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }
}
