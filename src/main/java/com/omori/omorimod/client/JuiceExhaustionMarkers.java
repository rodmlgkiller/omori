package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.JuiceExhaustionPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * JUICE EXHAUSTION's heart over those that have it, for omori players (the user's: "este effecto similar a los otros se
 * representara como un corazon con diferentes tonos de azul similar al juice que palpitara cada vez que la curacion se
 * redirija a juice"), as BLEEDING's heart is over those that bleed (client/BleedingMarkers) and beside the others where
 * they are there too: OMORI's own heart in JUICE's blues, a lighter band going across it again and again as light does
 * across something wet (textures/effect/juice_exhaustion_heart.png: tools/SadArt), upright over its head, until it has it
 * no more. Each time what was to give it HEART back goes to its JUICE instead (effect/JuiceExhaustion: told) its heart
 * beats: bigger and back, twice, as a heart does, lighter as it does.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class JuiceExhaustionMarkers {

    /** Its pictures side by side: the heart, the lighter band across it further on in each, {@link #GLINTS} of them; then the heart all white. Each 9 x 8. */
    private static final ResourceLocation HEART = OmoriSprites.rl("textures/effect/juice_exhaustion_heart.png");
    private static final int FRAME_W = 9, FRAME_H = 8, GLINTS = 8, FRAMES = GLINTS + 1;
    private static final long GLINT_MS = 130;
    /** A beat: its first and its second (ms after it is told), each this long, the second smaller; how much bigger its heart goes. */
    private static final long BEAT_MS = 150, SECOND_AT = 190, BEATS_MS = SECOND_AT + BEAT_MS;
    private static final float BEAT = 0.5F, SECOND = 0.65F;

    /** Entity id -> until when it has it (client clock); and when what was to give it HEART back last went to its JUICE. Only touched on the client main thread. */
    private static final Map<Integer, Long> UNTIL = new HashMap<>(), BEAT_AT = new HashMap<>();
    /** For tests: how many hearts have been drawn so far, and how many times one was told to beat. */
    private static int drawn, beats;

    static {
        JuiceExhaustionPayload.clientHandler = payload -> {
            if (payload.taken()) {
                // (Its time left is not said with a beat.)
                BEAT_AT.put(payload.entityId(), Util.getMillis());
                beats++;
            } else if (payload.ticks() <= 0) {
                UNTIL.remove(payload.entityId());
                BEAT_AT.remove(payload.entityId());
            } else {
                UNTIL.put(payload.entityId(), Util.getMillis() + payload.ticks() * 50L);
            }
        };
    }

    private JuiceExhaustionMarkers() {
    }

    /** Loads this class at startup, so the payload handler above is set before anyone has it. */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
    }

    /** Whether that one is known to have JUICE EXHAUSTION now. */
    public static boolean has(int entityId) {
        Long until = UNTIL.get(entityId);
        return until != null && until > Util.getMillis();
    }

    /** Whether this client's player sees its heart over that one now: an omori player, of another that has it. */
    public static boolean shown(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && entity != mc.player && has(entity.getId()) && ClassUtil.hasClass(mc.player, OmoriClassRules.OMORI);
    }

    /** How far through a beat its heart is, that long after it was told to (0 to 1 and back, twice: its second smaller), or 0. */
    static float beat(long since) {
        if (since < 0 || since >= BEATS_MS) {
            return 0;
        }
        if (since < BEAT_MS) {
            return (float) Math.sin(Math.PI * since / BEAT_MS);
        }
        return since < SECOND_AT ? 0 : SECOND * (float) Math.sin(Math.PI * (since - SECOND_AT) / BEAT_MS);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!shown(entity) || entity.isInvisible()) {
            return;
        }
        long now = Util.getMillis();
        Long at = BEAT_AT.get(entity.getId());
        float beat = at == null ? 0 : beat(now - at), size = 1 + BEAT * beat;
        int frame = (int) (Math.floorMod(now + entity.getId() * 211L, GLINT_MS * GLINTS) / GLINT_MS);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        BleedingMarkers.place(pose, entity, event.getPartialTick(), BleedingMarkers.aside(entity, 3));
        pose.scale(size, size, size);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = event.getMultiBufferSource().getBuffer(RenderType.text(HEART));
        float half = FRAME_W * BleedingMarkers.PIXEL / 2, top = FRAME_H * BleedingMarkers.PIXEL / 2, bottom = -top;
        quad(out, matrix, half, top, bottom, frame, 0xFFFFFFFF, 0);
        if (beat > 0) {
            // (Lighter as it beats: its white one just before it, as much as it has swollen.)
            quad(out, matrix, half, top, bottom, GLINTS, (int) (200 * beat) << 24 | 0xFFFFFF, 0.002F);
        }
        pose.popPose();
        drawn++;
    }

    private static void quad(VertexConsumer out, Matrix4f matrix, float half, float top, float bottom, int frame, int colour, float before) {
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES;
        int light = SpriteSink.FULL_BRIGHT;
        out.addVertex(matrix, -half, top, before).setColor(colour).setUv(u0, 0).setLight(light);
        out.addVertex(matrix, -half, bottom, before).setColor(colour).setUv(u0, 1).setLight(light);
        out.addVertex(matrix, half, bottom, before).setColor(colour).setUv(u1, 1).setLight(light);
        out.addVertex(matrix, half, top, before).setColor(colour).setUv(u1, 0).setLight(light);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        UNTIL.values().removeIf(until -> until <= now);
        BEAT_AT.keySet().removeIf(id -> !UNTIL.containsKey(id));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        UNTIL.clear();
        BEAT_AT.clear();
    }

    /** For tests: {how many hearts have been drawn so far, how many times one was told to beat}. */
    public static int[] drawnForTests() {
        return new int[]{drawn, beats};
    }

    /** For tests: how long that one is known to have it for still (ticks), or 0. */
    public static int leftForTests(int entityId) {
        Long until = UNTIL.get(entityId);
        return until == null ? 0 : (int) Math.max(0, (until - Util.getMillis()) / 50);
    }

    /** For tests: how much bigger that one's heart is drawn now for its beat (0: at rest). */
    public static float beatForTests(int entityId) {
        Long at = BEAT_AT.get(entityId);
        return at == null ? 0 : beat(Util.getMillis() - at);
    }
}
