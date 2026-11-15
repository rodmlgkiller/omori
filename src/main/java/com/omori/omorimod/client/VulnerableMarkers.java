package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.VulnerablePayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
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
 * VULNERABLE's heart over those whose guard is down, for omori players (the user's: "a demas del corazon que has puesto
 * para el sangrado otro que indique que la entidad tiene el efecto vulnerable como el que aplica crippling stab"), beside
 * BLEEDING's (client/BleedingMarkers: where both are there, that one to the left and this one to the right): OMORI's own
 * heart broken in two, as its effect's own picture is (textures/effect/vulnerable_heart.png: tools/AngryArt), its halves
 * a little apart, opening and shut again with a start every second or so. As the hit it was waiting for lands on it
 * (effect/Vulnerable: half as much again, and it is over) its halves are knocked apart, white for a moment, and fall
 * away; worn off or taken off it, it is just gone.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class VulnerableMarkers {

    /** Its pictures side by side, each 9 x 8: its left half, its right half, and those two all white within their outline. */
    private static final ResourceLocation HEART = OmoriSprites.rl("textures/effect/vulnerable_heart.png");
    private static final int FRAME_W = 9, FRAME_H = 8, FRAMES = 4;
    /** Its halves: how far apart each stands from the heart's own middle as it is (pixels), and at the most of each start; how far each leans out then (radians); how often (ms), and for how much of that. */
    private static final float APART = 0.7F, STARTS = 1.1F, LEANS = 0.16F, START_OF = 0.2F;
    private static final long START_MS = 1150;
    /** Broken: how long its halves take to fall away (ms). */
    private static final long BREAK_MS = 480;

    /** Entity id -> when it stops being VULNERABLE (client clock); and when the hit it was waiting for landed on it. Only touched on the client main thread. */
    private static final Map<Integer, Long> UNTIL = new HashMap<>(), BROKEN = new HashMap<>();
    /** For tests: how many hearts have been drawn so far (whole and breaking), and how many have been seen to break. */
    private static int drawn, broke;

    static {
        VulnerablePayload.clientHandler = payload -> {
            if (payload.ticks() > 0) {
                UNTIL.put(payload.entityId(), Util.getMillis() + payload.ticks() * 50L);
                BROKEN.remove(payload.entityId());
            } else {
                if (payload.struck() && UNTIL.containsKey(payload.entityId())) {
                    BROKEN.put(payload.entityId(), Util.getMillis());
                    broke++;
                }
                UNTIL.remove(payload.entityId());
            }
        };
    }

    private VulnerableMarkers() {
    }

    /** Loads this class at startup, so the payload handler above is set before anything is VULNERABLE. */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
    }

    /** Whether that one is known to be VULNERABLE now. */
    public static boolean vulnerable(int entityId) {
        Long until = UNTIL.get(entityId);
        return until != null && until > Util.getMillis();
    }

    /** Whether this client's player sees what is over that one: an omori player, of another. */
    private static boolean sees(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && entity != mc.player && ClassUtil.hasClass(mc.player, OmoriClassRules.OMORI);
    }

    /** Whether this client's player sees its heart over that one now: an omori player, of another whose guard is down. */
    public static boolean shown(LivingEntity entity) {
        return vulnerable(entity.getId()) && sees(entity);
    }

    /** Whether its heart is over that one on this client's screen now, whole or breaking (BLEEDING's keeps to its own side meanwhile). */
    static boolean there(LivingEntity entity) {
        Long hit = BROKEN.get(entity.getId());
        return hit != null && Util.getMillis() - hit < BREAK_MS ? sees(entity) : shown(entity);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        long now = Util.getMillis();
        Long hit = BROKEN.get(entity.getId());
        boolean breaking = hit != null && now - hit < BREAK_MS;
        if (!there(entity) || entity.isInvisible()) {
            return;
        }
        // Its halves: how far apart (pixels each), how far fallen, how far each leans out, how much of them is there, how white.
        float apart, fallen = 0, leans, alpha = 1, white = 0;
        if (breaking) {
            float k = (now - hit) / (float) BREAK_MS;
            apart = APART + 7 * k;
            fallen = -5 * k + 13 * k * k;
            leans = 1.1F * k;
            alpha = 1 - k * k;
            white = Math.max(0, 1 - k * 3.5F);
        } else {
            // (Each entity's on its own time: a start, open and shut again, then still.)
            float through = Math.floorMod(now + entity.getId() * 173L, START_MS) / (float) START_MS;
            float start = through < START_OF ? Mth.sin(through / START_OF * Mth.PI) : 0;
            apart = APART + STARTS * start;
            leans = LEANS * start;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        BleedingMarkers.place(pose, entity, event.getPartialTick(), BleedingMarkers.shown(entity) ? BleedingMarkers.ASIDE : 0);
        VertexConsumer out = event.getMultiBufferSource().getBuffer(RenderType.text(HEART));
        float pixel = BleedingMarkers.PIXEL;
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            // (Each half out to its own side, a little out of step with the other; leaning out about the heart's own point.)
            pose.translate(side * apart * pixel, (side * 0.4F - fallen) * pixel, 0);
            pose.translate(0, -FRAME_H / 2F * pixel, 0);
            pose.mulPose(Axis.ZP.rotation(-side * leans));
            pose.translate(0, FRAME_H / 2F * pixel, 0);
            Matrix4f matrix = pose.last().pose();
            int half = side < 0 ? 0 : 1;
            quad(out, matrix, pixel, half, (int) (255 * alpha) << 24 | 0xFFFFFF, 0);
            if (white > 0) {
                quad(out, matrix, pixel, half + 2, (int) (255 * alpha * white) << 24 | 0xFFFFFF, 0.002F);
            }
            pose.popPose();
        }
        pose.popPose();
        drawn++;
    }

    private static void quad(VertexConsumer out, Matrix4f matrix, float pixel, int frame, int colour, float before) {
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES, half = FRAME_W * pixel / 2, top = FRAME_H * pixel / 2;
        int light = SpriteSink.FULL_BRIGHT;
        out.addVertex(matrix, -half, top, before).setColor(colour).setUv(u0, 0).setLight(light);
        out.addVertex(matrix, -half, -top, before).setColor(colour).setUv(u0, 1).setLight(light);
        out.addVertex(matrix, half, -top, before).setColor(colour).setUv(u1, 1).setLight(light);
        out.addVertex(matrix, half, top, before).setColor(colour).setUv(u1, 0).setLight(light);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        UNTIL.values().removeIf(until -> until <= now);
        BROKEN.values().removeIf(hit -> now - hit >= BREAK_MS);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        UNTIL.clear();
        BROKEN.clear();
    }

    /** For tests: how many hearts have been drawn so far (whole, and breaking). */
    public static int drawnForTests() {
        return drawn;
    }

    /** For tests: how many have been seen to break so far (the hit they were waiting for landed). */
    public static int brokeForTests() {
        return broke;
    }

    /** For tests: how long that one is known to be VULNERABLE for still (ticks), or 0. */
    public static int leftForTests(int entityId) {
        Long until = UNTIL.get(entityId);
        return until == null ? 0 : (int) Math.max(0, (until - Util.getMillis()) / 50);
    }
}
