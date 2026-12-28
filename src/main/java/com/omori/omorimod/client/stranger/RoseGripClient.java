package com.omori.omorimod.client.stranger;

import com.omori.omorimod.network.RoseGripPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * STRANGER's roses wrapped about someone (stranger/Roses): who is held and how hard the thorns dig in. Drawn on them as
 * others see them (RoseGripLayer: a thorny stem wound round their body and each arm) and before their own eyes
 * (RoseGripView: stems and roses round the view, their arms wrapped). They fall to petals as they let go.
 */
@EventBusSubscriber(modid = com.omori.omorimod.OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RoseGripClient {

    private static final class Held {
        final long since, until;
        final boolean dry;
        long squeezed = -100;

        Held(long since, long until, boolean dry) {
            this.since = since;
            this.until = until;
            this.dry = dry;
        }
    }

    private static final Map<UUID, Held> HELD = new HashMap<>();
    private static long ticks;
    /** For tests: how many times the thorns have dug in, seen here. */
    private static int squeezes;

    static {
        RoseGripPayload.clientHandler = payload -> {
            if (payload.ticks() <= 0) {
                Held gone = HELD.remove(payload.player());
                if (gone != null) {
                    petals(payload.player(), gone.dry);
                }
            } else if (payload.squeeze()) {
                Held held = HELD.get(payload.player());
                if (held != null) {
                    held.squeezed = ticks;
                    squeezes++;
                }
            } else {
                HELD.put(payload.player(), new Held(ticks, ticks + payload.ticks(), payload.dry()));
                RosesRenderer.taken(payload.from());
            }
        };
    }

    private RoseGripClient() {
    }

    /**
     * Whether someone is held, as to be drawn now: {how far grown about them (0 to 1: it winds up as it takes them and
     * draws back as it lets go), how hard the thorns dig in now (0 to 1), ticks since it took them}; null if not held.
     */
    static float[] state(UUID id, float partial) {
        Held held = HELD.get(id);
        if (held == null) {
            return null;
        }
        float t = ticks - held.since + partial, left = held.until - ticks - partial;
        return new float[]{Mth.clamp(Math.min(t / 10, left / 8), 0, 1), Math.max(0, 1 - (ticks - held.squeezed + partial) / 8), t};
    }

    /** Whether dry ones hold that one (its second phase's). */
    static boolean dry(UUID id) {
        Held held = HELD.get(id);
        return held != null && held.dry;
    }

    /** The stems' colour as they dig in: reddened. */
    static int tint(float digs) {
        int other = 255 - Math.round(115 * digs);
        return 0xFFFF0000 | other << 8 | other;
    }

    public static boolean heldForTests(UUID player) {
        return HELD.containsKey(player);
    }

    public static int squeezesForTests() {
        return squeezes;
    }

    /** Blue petals thrown off the one let go. */
    private static void petals(UUID id, boolean dry) {

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.level == null ? null : mc.level.getPlayerByUUID(id);
        if (player == null) {
            return;
        }
        RandomSource random = mc.level.random;
        for (int i = 0; i < 40; i++) {
            double y = player.getY() + random.nextDouble() * 1.7;
            double angle = random.nextDouble() * Math.PI * 2;
            // (Dry ones crumble to brown.)
            Vector3f colour = dry ? new Vector3f(0.45F + random.nextFloat() * 0.15F, 0.32F, 0.16F)
                    : new Vector3f(0.25F, 0.45F + random.nextFloat() * 0.3F, 0.95F);
            mc.level.addParticle(new DustParticleOptions(colour, 1.2F),
                    player.getX() + Math.cos(angle) * 0.45, y, player.getZ() + Math.sin(angle) * 0.45, Math.cos(angle) * 0.05, -0.02,
                    Math.sin(angle) * 0.05);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null) {
            HELD.clear();
            return;
        }
        if (!Minecraft.getInstance().isPaused()) {
            ticks++;
            HELD.values().removeIf(h -> ticks > h.until + 20);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        HELD.clear();
    }

    /** Red over the view as the thorns dig in (StrangerFightClient's layer). */
    static void renderView(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        float[] held = mc.player == null ? null : state(mc.player.getUUID(), delta.getGameTimeDeltaPartialTick(false));
        if (held == null || held[1] <= 0 || !mc.options.getCameraType().isFirstPerson() || mc.options.hideGui) {
            return;
        }
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (int) (held[1] * 45) << 24 | 0xB00012);
    }
}
