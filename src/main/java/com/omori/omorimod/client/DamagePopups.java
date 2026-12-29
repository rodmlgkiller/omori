package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.InvulnerablePayload;
import com.omori.omorimod.network.PopupPayload;
import com.omori.omorimod.popup.Popup;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * The damage props received from the server: they jump up, stay a moment and fade, OMORI style. Older props over the
 * same entity are pushed up by newer ones. Drawn by {@link EntityOverlays} (over entities) and the portrait (own).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class DamagePopups {

    private static final long BOUNCE_MS = 400, FADE_START_MS = 1000, FADE_MS = 300;
    /** How high the jump goes and how far each newer prop pushes older ones up, in sprite pixels. */
    private static final int BOUNCE_PX = 12, STACK_PX = 34;

    private record Active(int entityId, Popup popup, int amount, long start) {
    }

    /** Only touched on the client main thread (payload handlers, ticks and rendering all run there). */
    private static final List<Active> ACTIVE = new ArrayList<>();
    /** For tests: how many props of each kind have come since they were last forgotten. */
    private static final int[] SEEN = new int[Popup.values().length];

    static {
        PopupPayload.clientHandler = DamagePopups::add;
    }

    private DamagePopups() {
    }

    private static void add(PopupPayload payload) {
        ACTIVE.add(new Active(payload.entityId(), payload.popup(), payload.amount(), Util.getMillis()));
        SEEN[payload.popup().ordinal()]++;
    }

    static boolean hasPopups(int entityId) {
        return hasPopups(entityId, popup -> true);
    }

    /** When the last prop still over that one came up (Util.getMillis), or -1: none over it now. */
    static long lastOn(int entityId) {
        long last = -1;
        for (Active active : ACTIVE) {
            if (active.entityId() == entityId) {
                last = Math.max(last, active.start());
            }
        }
        return last;
    }

    static boolean hasPopups(int entityId, Predicate<Popup> shown) {
        for (Active active : ACTIVE) {
            if (active.entityId() == entityId && shown.test(active.popup())) {
                return true;
            }
        }
        return false;
    }

    /** The local player's own props (drawn over the portrait). */
    static void drawOwn(SpriteSink sink, int centerX, int bottomY) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            drawOn(sink, mc.player.getId(), centerX, bottomY);
        }
    }

    /** All live props of one entity, newest at {@code bottomY}, older ones stacked above. */
    static void drawOn(SpriteSink sink, int entityId, int centerX, int bottomY) {
        drawOn(sink, entityId, centerX, bottomY, popup -> true);
    }

    /** Only the props {@code shown} accepts (e.g. just the MISSes). */
    static void drawOn(SpriteSink sink, int entityId, int centerX, int bottomY, Predicate<Popup> shown) {
        long now = Util.getMillis();
        List<Active> props = ACTIVE.stream()
                .filter(active -> active.entityId() == entityId && shown.test(active.popup()))
                .sorted(Comparator.comparingLong(Active::start).reversed())
                .toList();
        for (int i = 0; i < props.size(); i++) {
            Active prop = props.get(i);
            long age = now - prop.start();
            float alpha = age < FADE_START_MS ? 1 : 1 - (float) (age - FADE_START_MS) / FADE_MS;
            // Font outlines treat a nearly transparent colour as opaque: just stop drawing at the very end.
            if (alpha < 0.05F) {
                continue;
            }
            sink.alpha(alpha);
            OmoriSprites.drawPopup(sink, prop.popup(), prop.amount(), centerX, bottomY - bounce(age) - i * STACK_PX);
        }
        sink.alpha(1);
    }

    /** A quick jump: up to BOUNCE_PX and back down during the first BOUNCE_MS. */
    private static int bounce(long age) {
        if (age >= BOUNCE_MS) {
            return 0;
        }
        float t = (float) age / BOUNCE_MS;
        return Math.round(4 * BOUNCE_PX * t * (1 - t));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        ACTIVE.removeIf(active -> now - active.start() > FADE_START_MS + FADE_MS);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        InvulnerablePayload.CLIENT_INVULNERABLE.clear();
        com.omori.omorimod.network.EntityJuicePayload.CLIENT.clear();
    }

    /** Respawn / dimension change: entity ids from before mean nothing now. */
    @SubscribeEvent
    public static void onClone(ClientPlayerNetworkEvent.Clone event) {
        ACTIVE.clear();
        InvulnerablePayload.CLIENT_INVULNERABLE.clear();
        com.omori.omorimod.network.EntityJuicePayload.CLIENT.clear();
    }

    /** For tests: how many props of that kind have come since {@link #forgetSeenForTests}. */
    public static int seenForTests(Popup popup) {
        return SEEN[popup.ordinal()];
    }

    /** For tests: the amount of the newest prop of that kind still up over that one, or -1: none. */
    public static int newestForTests(int entityId, Popup popup) {
        int amount = -1;
        long newest = Long.MIN_VALUE;
        for (Active active : ACTIVE) {
            if (active.entityId() == entityId && active.popup() == popup && active.start() >= newest) {
                newest = active.start();
                amount = active.amount();
            }
        }
        return amount;
    }

    public static void forgetSeenForTests() {
        java.util.Arrays.fill(SEEN, 0);
    }
}
