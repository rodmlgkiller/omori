package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.JuiceLeakPayload;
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
 * JUICE LEAK's drop over those whose JUICE leaks, for omori players (the user's: "se representara con una gota de juice
 * encima del jugador visible para los jugadores omori"), as BLEEDING's heart is over those that bleed
 * (client/BleedingMarkers) and beside it where both are there: a drop of JUICE drawn as those hearts are (the user's,
 * later: "rehacer el visual del effecto de juiceleak que ahora mismo es una gota de juice generica para que tenga el
 * estilo similar a los sprites de los corazones de los demas effectos": on their grid, a pixel of it as big as one of
 * theirs, as wide as they are, their outline, their rim and their glint, in JUICE's blues), small drops falling from under
 * it one after another as the blood does off BLEEDING's heart (textures/effect/juice_leak_drop.png: tools/SadArt), upright
 * over its head, until it leaks no more. Each time it loses JUICE to it (effect/JuiceLeak: every two seconds; told) its
 * drop jumps and goes white for a moment.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class JuiceLeakMarkers {

    /**
     * Its pictures side by side: the drop with its small ones falling, {@link #DRIPS} of them; then the drop all white.
     * Each 9 x 20: the drop is its upper {@link #DROP_H} rows, what falls from it the rest.
     */
    private static final ResourceLocation DROP = OmoriSprites.rl("textures/effect/juice_leak_drop.png");
    private static final int FRAME_W = 9, FRAME_H = 20, DROP_H = 11, DRIPS = 8, FRAMES = DRIPS + 1;
    private static final long DRIP_MS = 100;
    /** Blocks a pixel of it: as one of the hearts' beside it. */
    private static final float PIXEL = BleedingMarkers.PIXEL;
    /** Which of its rows is level with the hearts' middle (its bulb's own: its point stands higher than they do). */
    private static final float MIDDLE_ROW = 6;
    /** As it loses JUICE: how much bigger it jumps, for how long (ms). */
    private static final float JUMP = 0.4F;
    private static final long JUMP_MS = 260;

    /** Entity id -> when it stops leaking (client clock); and when it last lost JUICE to it. Only touched on the client main thread. */
    private static final Map<Integer, Long> LEAKS_UNTIL = new HashMap<>(), LEAKED_AT = new HashMap<>();
    /** For tests: how many drops have been drawn so far, and how many times one was told to have just leaked. */
    private static int drawn, leaked;

    static {
        JuiceLeakPayload.clientHandler = payload -> {
            if (payload.ticks() <= 0) {
                LEAKS_UNTIL.remove(payload.entityId());
                LEAKED_AT.remove(payload.entityId());
            } else {
                LEAKS_UNTIL.put(payload.entityId(), Util.getMillis() + payload.ticks() * 50L);
                if (payload.leaked()) {
                    LEAKED_AT.put(payload.entityId(), Util.getMillis());
                    leaked++;
                }
            }
        };
    }

    private JuiceLeakMarkers() {
    }

    /** Loads this class at startup, so the payload handler above is set before anything leaks. */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
    }

    /** Whether that one's JUICE is known to leak now. */
    public static boolean leaks(int entityId) {
        Long until = LEAKS_UNTIL.get(entityId);
        return until != null && until > Util.getMillis();
    }

    /** Whether this client's player sees its drop over that one now: an omori player, of another that leaks. */
    public static boolean shown(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && entity != mc.player && leaks(entity.getId()) && ClassUtil.hasClass(mc.player, OmoriClassRules.OMORI);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!shown(entity) || entity.isInvisible()) {
            return;
        }
        long now = Util.getMillis();
        Long at = LEAKED_AT.get(entity.getId());
        float jump = at == null || now - at >= JUMP_MS ? 0 : 1 - (now - at) / (float) JUMP_MS;
        float size = 1 + JUMP * jump * jump;
        int frame = (int) (Math.floorMod(now + entity.getId() * 173L, DRIP_MS * DRIPS) / DRIP_MS);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        BleedingMarkers.place(pose, entity, event.getPartialTick(), BleedingMarkers.aside(entity, 2));
        pose.scale(size, size, size);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = event.getMultiBufferSource().getBuffer(RenderType.text(DROP));
        // (Its bulb's middle level with the hearts' own: six pixels down its picture, of twenty.)
        float half = FRAME_W * PIXEL / 2, top = MIDDLE_ROW * PIXEL, bottom = top - FRAME_H * PIXEL;
        quad(out, matrix, half, top, bottom, frame, 0xFFFFFFFF, 0);
        if (jump > 0) {
            // (Gone white as it loses JUICE: its white one just before it.)
            quad(out, matrix, half, top, bottom, DRIPS, (int) (255 * jump) << 24 | 0xFFFFFF, 0.002F);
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
        LEAKS_UNTIL.values().removeIf(until -> until <= now);
        LEAKED_AT.keySet().removeIf(id -> !LEAKS_UNTIL.containsKey(id));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        LEAKS_UNTIL.clear();
        LEAKED_AT.clear();
    }

    /** For tests: {how many drops have been drawn so far, how many times one was told to have just lost JUICE}. */
    public static int[] drawnForTests() {
        return new int[]{drawn, leaked};
    }

    /** For tests: how long that one's JUICE is known to leak for still (ticks), or 0. */
    public static int leftForTests(int entityId) {
        Long until = LEAKS_UNTIL.get(entityId);
        return until == null ? 0 : (int) Math.max(0, (until - Util.getMillis()) / 50);
    }

    /**
     * For tests: its picture as it is drawn: {how wide one of its pictures is and how tall (pixels), how many of them
     * side by side, how many of its rows are the drop itself, how big a pixel of it is over BLEEDING's heart's own (1: the
     * same)}.
     */
    public static float[] pictureForTests() {
        return new float[]{FRAME_W, FRAME_H, FRAMES, DROP_H, PIXEL / BleedingMarkers.PIXEL};
    }

    /** For tests: where its pictures are. */
    public static ResourceLocation textureForTests() {
        return DROP;
    }
}
