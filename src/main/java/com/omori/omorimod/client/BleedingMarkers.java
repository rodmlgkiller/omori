package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.Bleeding;
import com.omori.omorimod.network.BleedingPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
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
 * BLEEDING's heart over those that bleed, for omori players (the user's: "ahora los jugadores omori podran ver el corazon
 * del effecto de laceration en las entidades que tengan el efecto"), as OBSERVE's eye is over those OBSERVED
 * (client/ObservedMarkers): OMORI's own heart (the one beside its portrait: textures/gui/plot_armor.png's), cut open,
 * blood falling from it drop after drop (textures/effect/bleeding_heart.png: tools/AngryArt), upright over its head,
 * clear of its HEART bar (over OBSERVE's eye, where that is there too), until it bleeds no more. Each time it loses HEART
 * to it (effect/Bleeding: every two seconds, told by how long it has left) its heart jumps and goes white for a moment.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BleedingMarkers {

    /** Its pictures side by side: the heart with its drops falling, {@link #DRIPS} of them; then the heart all white. Each 9 x 16: the heart is its upper half. */
    private static final ResourceLocation HEART = OmoriSprites.rl("textures/effect/bleeding_heart.png");
    private static final int FRAME_W = 9, FRAME_H = 16, DRIPS = 8, FRAMES = DRIPS + 1;
    private static final long DRIP_MS = 95;
    /** Blocks a pixel of it (its heart: 0.36 blocks wide); how high over its head its heart's own middle is, and with OBSERVE's eye there too. */
    static final float PIXEL = 0.04F;
    private static final float OVER_HEAD = 1.0F, OVER_EYE = 1.45F;
    /** ...and how far towards whoever looks it is drawn from there (blocks): before the numbers of what that one loses, which go up through there. */
    private static final float BEFORE = 0.3F;
    /** With VULNERABLE's heart over it too (client/VulnerableMarkers): each this far to its own side of there (blocks), this one to the left. */
    static final float ASIDE = 0.24F;
    /** As it loses HEART: how much bigger it jumps, for how long (ticks); and beating meanwhile, a little. */
    private static final float JUMP = 0.35F, JUMP_TICKS = 5;

    /** Entity id -> when it stops bleeding (client clock). Only touched on the client main thread. */
    private static final Map<Integer, Long> BLEEDS_UNTIL = new HashMap<>();
    /** For tests: how many hearts have been drawn so far. */
    private static int drawn;

    static {
        BleedingPayload.clientHandler = payload -> {
            if (payload.ticks() <= 0) {
                BLEEDS_UNTIL.remove(payload.entityId());
            } else {
                BLEEDS_UNTIL.put(payload.entityId(), Util.getMillis() + payload.ticks() * 50L);
            }
        };
    }

    private BleedingMarkers() {
    }

    /** Loads this class at startup, so the payload handler above is set before anything bleeds. */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
    }

    /** Whether that one is known to bleed now. */
    public static boolean bleeds(int entityId) {
        Long until = BLEEDS_UNTIL.get(entityId);
        return until != null && until > Util.getMillis();
    }

    /** Whether this client's player sees its heart over that one now: an omori player, of another that bleeds. */
    public static boolean shown(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && entity != mc.player && bleeds(entity.getId()) && OmoriUnmask.looksOmori(mc.player);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity entity = event.getEntity();
        if (!shown(entity) || entity.isInvisible()) {
            return;
        }
        long now = Util.getMillis();
        // How long since it last lost HEART to it (ticks): it does when what it has left of it is one over a whole two seconds.
        float left = (BLEEDS_UNTIL.get(entity.getId()) - now) / 50F, since = Mth.positiveModulo(Bleeding.EVERY + 1 - left, Bleeding.EVERY);
        float jump = since < JUMP_TICKS ? (1 - since / JUMP_TICKS) : 0;
        // (Beating meanwhile: two small beats a second, each entity's on its own time.)
        float beat = (float) Math.pow(Math.max(0, Math.sin((now + entity.getId() * 211L) / 1000.0 * Math.PI * 2)), 6);
        float size = 1 + JUMP * jump * jump + 0.06F * beat;
        int frame = (int) (Math.floorMod(now + entity.getId() * 137L, DRIP_MS * DRIPS) / DRIP_MS);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        place(pose, entity, event.getPartialTick(), aside(entity, 0));
        pose.scale(size, size, size);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = event.getMultiBufferSource().getBuffer(RenderType.text(HEART));
        // (Its heart's own middle: four pixels down its picture, of sixteen.)
        float half = FRAME_W * PIXEL / 2, top = 4 * PIXEL, bottom = top - FRAME_H * PIXEL;
        quad(out, matrix, half, top, bottom, frame, 0xFFFFFFFF, 0);
        if (jump > 0) {
            // (Gone white as it loses HEART: its white one just before it.)
            quad(out, matrix, half, top, bottom, DRIPS, (int) (255 * jump) << 24 | 0xFFFFFF, 0.002F);
        }
        pose.popPose();
        drawn++;
    }

    /**
     * Where a heart over that one goes ({@code pose} at its feet, as it is drawn): over its head, clear of its HEART bar
     * (over OBSERVE's eye, where that is there too), turned to whoever looks, a little towards them, {@code aside} blocks
     * to their right of its middle. This one's, VULNERABLE's (client/VulnerableMarkers), and the others'.
     */
    static void place(PoseStack pose, LivingEntity entity, float partialTick, float aside) {
        placeAt(pose, entity, partialTick, aside);
    }

    /**
     * How far to its own side of the middle one of the marks over that one goes (blocks, to the right of whoever looks):
     * {@code which} of them it is (0 BLEEDING's heart, 1 VULNERABLE's, 2 JUICE LEAK's drop, 3 JUICE EXHAUSTION's heart), by
     * which of the four are there: alone, in the middle; more of them, side by side in that order, {@link #ASIDE} to either
     * side of where two would meet.
     */
    static float aside(LivingEntity entity, int which) {
        boolean[] there = {shown(entity), VulnerableMarkers.there(entity), JuiceLeakMarkers.shown(entity), JuiceExhaustionMarkers.shown(entity)};
        int count = 0, place = 0;
        for (int i = 0; i < there.length; i++) {
            if (there[i]) {
                place = i == which ? count : place;
                count++;
            }
        }
        return count <= 1 ? 0 : (place - (count - 1) / 2F) * 2 * ASIDE;
    }

    /** How far over their own middle the tallest of the marks reaches at its biggest (blocks: JUICE LEAK's drop, as it jumps). */
    private static final float ROW_OVER = 0.3F;

    /**
     * How high over the top of that one's head what is drawn over it for this client's player reaches (blocks), or 0
     * (nothing is): OBSERVE's eye (client/ObservedMarkers), and the row of its effects' marks (this one's heart,
     * VULNERABLE's, JUICE LEAK's drop, JUICE EXHAUSTION's heart), which is over that eye where it is there too; and the heart
     * with wings of a player just kept alive, over all that (client/WingedHearts). The numbers
     * of what it loses and gets begin over that (client/EntityOverlays; the user's: "haz que los props numericos (curacion
     * daño juice etc) aparezcan mas arriva si el jugador tiene effectos que se muestren encima de su cabeza como juice leak
     * o observed ya que si no se solapan en esos casos").
     */
    static float reach(LivingEntity entity) {
        boolean eye = ObservedMarkers.shown(entity);
        float winged = WingedHearts.reach(entity);
        if (winged >= 0) {
            return middle(entity) + winged;
        }
        if (row(entity)) {
            return (eye ? OVER_EYE : OVER_HEAD) + ROW_OVER;
        }
        return eye ? ObservedMarkers.TOP : 0;
    }

    /** Whether any of the row of its effects' marks is over that one for this client's player. */
    static boolean row(LivingEntity entity) {
        return shown(entity) || VulnerableMarkers.there(entity) || JuiceLeakMarkers.shown(entity) || JuiceExhaustionMarkers.shown(entity);
    }

    /** How high over its head the middle of the row of marks is (blocks): over OBSERVE's eye, where that is there too. */
    static float middle(LivingEntity entity) {
        return ObservedMarkers.isObserved(entity.getId()) ? OVER_EYE : OVER_HEAD;
    }

    private static void placeAt(PoseStack pose, LivingEntity entity, float partialTick, float aside) {
        placeAt(pose, entity, partialTick, aside, middle(entity), Vec3.ZERO);
    }

    /** The same, {@code over} blocks over its head, and that {@code moved} so far from where it is as it stands (DrawnOver#headMoved). */
    static void placeAt(PoseStack pose, LivingEntity entity, float partialTick, float aside, float over, Vec3 moved) {
        // (Over most: over its head. Over ABBI: over what of her is before one's eyes.)
        DrawnOver.Spot spot = DrawnOver.of(entity, partialTick, true);
        Vec3 from = spot.from().add(moved);
        pose.translate(from.x, from.y + spot.top() + over, from.z);
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(entity.getPosition(partialTick).add(from));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        pose.translate(aside, 0, (float) Math.min(BEFORE, Math.hypot(toCamera.x, toCamera.z) * 0.4));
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
        BLEEDS_UNTIL.values().removeIf(until -> until <= now);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        BLEEDS_UNTIL.clear();
    }

    /** For tests: how many hearts have been drawn so far. */
    public static int drawnForTests() {
        return drawn;
    }

    /** For tests: how long that one is known to bleed for still (ticks), or 0. */
    public static int leftForTests(int entityId) {
        Long until = BLEEDS_UNTIL.get(entityId);
        return until == null ? 0 : (int) Math.max(0, (until - Util.getMillis()) / 50);
    }
}
