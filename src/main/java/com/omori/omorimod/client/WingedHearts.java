package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.network.SparedPayload;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The heart with wings and a halo that breaks as a player is kept from dying of an ulti (followup/OneShotGuard, told by
 * network/SparedPayload): over them, for everyone who sees them, where the marks of the effects are (client/BleedingMarkers; the
 * user's: "de manera similar a los demas de efectos que aparecen en el mod cuando un jugador omori ve por ejemplo el effecto de
 * vulnerable sobre otro jugador"), over those where there are any; and, big, in the middle of their own screen ("a los jugadores
 * a los que les salve esta mecanica tambien veran esa animacion en su pantalla"). How it goes, moment by moment:
 * client/WingedHeart. Heard to break as it does, on each client by its own clock (its heartbeat is the server's, as it begins).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class WingedHearts {

    private static final ResourceLocation ART = OmoriSprites.rl("textures/effect/winged_heart.png"), LAYER_ID = OmoriSprites.rl("winged_heart");
    /** Over a row of effects' marks: this much higher than it would be alone (blocks). How high over its own middle it reaches: its halo's top. */
    private static final float OVER_ROW = 0.5F, REACHES = 13 * BleedingMarkers.PIXEL;
    /** Over the head of one thrown down (MEMENTO MORI leaves them lying, TERMINATE flying): this high, nothing else being there. */
    private static final float OVER_LYING = 0.8F;
    /** ...that head being so far from where it is as they stand (blocks). */
    private static final float NOWHERE_NEAR = 0.7F;
    /** From nearer than this (blocks) it looks no bigger than from there: an ulti's camera, and its OMORI after it, are right on them. */
    private static final float NEAREST = 2.6F;
    /**
     * It stays under this much of the way from the middle of the view to its top (over that there is OMORI's ENERGY bar), coming
     * down for it until its point is right on their head (this over it, in blocks, as big as it is).
     */
    private static final float VIEW_TOP = 0.8F, OVER_LEAST = 0.28F;
    /** Each of its pieces is this much nearer the eyes than the one before it (blocks): drawn over it. */
    private static final float NEARER = 0.0006F;
    /** On their own screen: a pixel of it, of the screen's height; its heart's middle, down from its top (of the same). */
    private static final float SCREEN_PIXEL = 0.0195F, SCREEN_DOWN = 0.42F;

    /** Entity id -> when its heart came up (client clock). Only touched on the client main thread. */
    private static final Map<Integer, Long> SPARED = new HashMap<>();
    /** ...those of them that have been heard to break. */
    private static final Set<Integer> HEARD = new HashSet<>();
    /** For tests: so many frames of one drawn over someone, and on this client's own screen. */
    private static int drawnOver, drawnOnScreen;
    /** For tests: all there are kept at that moment of theirs (ms; -1: as they go). */
    public static long heldForTests = -1;

    static {
        SparedPayload.clientHandler = payload -> {
            SPARED.put(payload.entityId(), Util.getMillis());
            HEARD.remove(payload.entityId());
        };
    }

    private WingedHearts() {
    }

    /** Loads this class at startup, so the payload handler above is set before anyone is spared. */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
    }

    /** How long ago that one's came up (ms), or -1: none there now. */
    private static long since(int entityId) {
        Long began = SPARED.get(entityId);
        long since = began == null ? -1 : heldForTests >= 0 ? heldForTests : Util.getMillis() - began;
        return since >= WingedHeart.LASTS ? -1 : since;
    }

    /** Whether it is over that one now, for this client's player: on another; its own is on its screen. */
    private static boolean over(LivingEntity entity) {
        return entity != Minecraft.getInstance().player && !entity.isInvisible() && since(entity.getId()) >= 0;
    }

    /** How much higher than the effects' marks' place its heart is: over them where there are any. */
    private static float up(LivingEntity entity) {
        return BleedingMarkers.row(entity) ? OVER_ROW : 0;
    }

    /** How far from its place as it stands the head of that one is, moved so (DrawnOver#headMoved): from 0 (there) to 1 (nowhere near it). */
    private static float away(Vec3 moved) {
        return Mth.clamp((float) moved.length() / NOWHERE_NEAR, 0, 1);
    }

    /**
     * How high over the marks' place it reaches over that one now (blocks), or -1: it is not there (client/BleedingMarkers#reach),
     * or wherever its head is, out of the way of what is over the place where it stands.
     */
    static float reach(LivingEntity entity) {
        return over(entity) && away(DrawnOver.headMoved(entity, 1)) < 0.5F ? up(entity) + REACHES : -1;
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (SPARED.isEmpty() || !over(entity)) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // (It goes with their head: an ulti seldom leaves them standing.)
        Vec3 moved = DrawnOver.headMoved(entity, event.getPartialTick());
        float above = Mth.lerp(away(moved), BleedingMarkers.middle(entity) + up(entity), OVER_LYING);
        BleedingMarkers.placeAt(pose, entity, event.getPartialTick(), 0, above, moved);
        pose.translate(0, 0, 0.01F);
        float small = Math.min(1, pose.last().pose().getTranslation(new Vector3f()).length() / NEAREST), pixel = BleedingMarkers.PIXEL * small;
        keepInView(pose, REACHES * small, above - OVER_LEAST * small);
        // (Its own way: down is more, as on a screen.)
        pose.scale(pixel, -pixel, pixel);
        VertexConsumer out = event.getMultiBufferSource().getBuffer(RenderType.text(ART));
        int[] pieces = {0};
        WingedHeart.at(since(entity.getId()), piece -> {
            pose.pushPose();
            pose.translate(piece.x(), piece.y(), pieces[0]++ * NEARER / BleedingMarkers.PIXEL);
            pose.mulPose(Axis.ZP.rotation(piece.turn()));
            Matrix4f matrix = pose.last().pose();
            float x = WingedHeart.CELL_W / 2F * piece.size(), y = WingedHeart.CELL_H / 2F * piece.size();
            float u0 = (piece.picture() + (piece.mirrored() ? 1 : 0)) / (float) WingedHeart.PICTURES, u1 = (piece.picture() + (piece.mirrored() ? 0 : 1)) / (float) WingedHeart.PICTURES;
            int colour = Math.round(255 * piece.alpha()) << 24 | 0xFFFFFF, light = SpriteSink.FULL_BRIGHT;
            out.addVertex(matrix, -x, -y, 0).setColor(colour).setUv(u0, 0).setLight(light);
            out.addVertex(matrix, -x, y, 0).setColor(colour).setUv(u0, 1).setLight(light);
            out.addVertex(matrix, x, y, 0).setColor(colour).setUv(u1, 1).setLight(light);
            out.addVertex(matrix, x, -y, 0).setColor(colour).setUv(u1, 0).setLight(light);
            pose.popPose();
        });
        pose.popPose();
        drawnOver++;
    }

    /**
     * What is drawn at {@code pose}, in the world, brought down the view until {@code tall} blocks over it are in it, {@code most}
     * of them at the most: over whom an ulti is done to, who is right before its OMORI as it ends, it would be out of it.
     */
    private static void keepInView(PoseStack pose, float tall, float most) {
        Matrix4f view = RenderSystem.getModelViewMatrix();
        Vector3f at = view.transformPosition(pose.last().pose().getTranslation(new Vector3f()));
        float top = VIEW_TOP * -at.z / RenderSystem.getProjectionMatrix().m11(), down = Math.min(most, at.y + tall - top);
        if (at.z < 0 && down > 0) {
            pose.last().pose().translateLocal(view.positiveY(new Vector3f()).mul(-down));
        }
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, WingedHearts::onScreen);
    }

    /** This client's own player, spared: the same, in the middle of its screen. */
    private static void onScreen(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long since = SPARED.isEmpty() || mc.player == null || mc.options.hideGui ? -1 : since(mc.player.getId());
        if (since < 0) {
            return;
        }
        // (Whole pixels of the screen to each of its own, whatever size its HUD is.)
        float pixel = (float) (Math.max(1, Math.round(mc.getWindow().getHeight() * SCREEN_PIXEL)) / mc.getWindow().getGuiScale());
        PoseStack pose = graphics.pose();
        pose.pushPose();
        // (No nearer than its layer is: the screen ends 200 over the last one, and that is this.)
        pose.translate(graphics.guiWidth() / 2F, graphics.guiHeight() * SCREEN_DOWN, 0);
        pose.scale(pixel, pixel, 1);
        RenderSystem.enableBlend();
        int w = WingedHeart.CELL_W, h = WingedHeart.CELL_H, all = w * WingedHeart.PICTURES;
        WingedHeart.at(since, piece -> {
            pose.pushPose();
            pose.translate(piece.x(), piece.y(), 0);
            pose.mulPose(Axis.ZP.rotation(piece.turn()));
            pose.scale(piece.size(), piece.size(), 1);
            pose.translate(-w / 2F, -h / 2F, 0);
            graphics.setColor(1, 1, 1, piece.alpha());
            graphics.blit(ART, 0, 0, w, h, (piece.picture() + (piece.mirrored() ? 1 : 0)) * w, 0, piece.mirrored() ? -w : w, h, all, h);
            pose.popPose();
        });
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        pose.popPose();
        drawnOnScreen++;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (SPARED.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        for (int id : SPARED.keySet()) {
            if (since(id) >= WingedHeart.BREAKS && HEARD.add(id) && mc.level != null && mc.level.getEntity(id) instanceof Entity entity) {
                mc.level.playLocalSound(entity.getX(), entity.getEyeY(), entity.getZ(), TheAbyss.sound("vulnerable.break"), SoundSource.PLAYERS, 0.9F, 1.1F, false);
            }
        }
        SPARED.keySet().removeIf(id -> since(id) < 0);
        HEARD.retainAll(SPARED.keySet());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SPARED.clear();
        HEARD.clear();
    }

    /** For tests: how long ago that one's came up (ms), or -1: none there now. */
    public static long sinceForTests(int entityId) {
        return since(entityId);
    }

    /** For tests: so many frames of one drawn so far over someone, and on this client's own screen. */
    public static int[] drawnForTests() {
        return new int[]{drawnOver, drawnOnScreen};
    }
}
