package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.LevelEdits;
import com.omori.omorimod.item.LevelWandItem;
import com.omori.omorimod.network.LevelEditPayload;
import com.omori.omorimod.network.LevelWandPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

/**
 * The LEVEL WAND in hand (item/LevelWandItem): sneak + scroll its mode, alt + scroll its brush; outlined, the tiles it
 * would change (from their height now to what they would be, in its mode's colour), and the tiles changed already
 * (orange); on the action bar, the tile looked at (map, place, height, kind) and what the wand does. A map changed by it:
 * the client's the same, drawn again.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LevelWandClient {

    /** Each mode's colour (RAISE, LOWER, SET, FACE, STAIRS, RESTORE). */
    private static final int[] COLOURS = {0x40FF40, 0xFF4040, 0xFFE040, 0xC070FF, 0x40E0FF, 0xFFFFFF};
    /** How far round the player the tiles changed are shown (blocks). */
    private static final double SHOWN = 48;

    static {
        LevelEditPayload.clientHandler = LevelWandClient::edited;
    }

    private LevelWandClient() {
    }

    private static void edited(LevelEditPayload payload) {
        HsMap map = Headspace.map(payload.map());
        for (int[] t : payload.tiles()) map.edit(t[0], t[1], t[2], (char) t[3]);
        HeadspaceAnchorRenderer.forgetMap(payload.map());
        // (The maps it meets: their cliffs down to it, from them.)
        for (int next : HsWorld.neighbours(payload.map())) HeadspaceAnchorRenderer.forgetMap(next);
    }

    @Nullable
    private static ItemStack wand(@Nullable Player player) {
        if (player == null) return null;
        ItemStack stack = player.getMainHandItem();
        return stack.getItem() instanceof LevelWandItem ? stack : null;
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack stack = wand(mc.player);
        if (stack == null || mc.screen != null || event.getScrollDeltaY() == 0) return;
        long window = mc.getWindow().getWindow();
        boolean alt = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_ALT) || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_ALT);
        boolean sneak = mc.options.keyShift.isDown();
        if (!alt && !sneak) return;
        event.setCanceled(true);
        int step = event.getScrollDeltaY() > 0 ? -1 : 1;
        LevelWandItem.Settings s = LevelWandItem.settings(stack);
        int mode = s.mode().ordinal(), size = s.size();
        if (alt) {
            int at = 0;
            for (int i = 0; i < LevelWandItem.SIZES.length; i++) if (LevelWandItem.SIZES[i] == size) at = i;
            size = LevelWandItem.SIZES[Math.floorMod(at + step, LevelWandItem.SIZES.length)];
        } else {
            mode = Math.floorMod(mode + step, LevelWandItem.Mode.values().length);
        }
        LevelWandItem.Settings next = new LevelWandItem.Settings(LevelWandItem.Mode.values()[mode], size, s.level());
        // (Shown at once; the server keeps it on the wand.)
        LevelWandItem.set(stack, next);
        PacketDistributor.sendToServer(new LevelWandPayload(mode, size));
        mc.gui.setOverlayMessage(LevelWandItem.describe(next), false);
    }

    /** The tile looked at, on the action bar (now and then, while the wand is in hand). */
    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack stack = wand(mc.player);
        if (stack == null || mc.level == null || mc.player.tickCount % 5 != 0) return;
        LevelWandItem.Target t = Headspace.isIn(mc.level) ? LevelWandItem.target(mc.player) : null;
        Component what = LevelWandItem.describe(LevelWandItem.settings(stack));
        if (t != null) {
            HsMap map = Headspace.map(t.map());
            what = Component.translatable("message." + OmoriMod.MOD_ID + ".level_wand.looking", t.map(), t.tx(), t.ty(), map.level(t.tx(), t.ty()),
                    String.valueOf(map.kind(t.tx(), t.ty()))).withStyle(ChatFormatting.WHITE).append(" · ").append(what);
        }
        mc.gui.setOverlayMessage(what, false);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack stack = wand(mc.player);
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || stack == null || mc.level == null
                || !Headspace.isIn(mc.level)) {
            return;
        }
        LevelWandItem.Settings s = LevelWandItem.settings(stack);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        // The tiles changed already, near.
        for (int id : LevelEdits.counts().keySet()) {
            HsMap map = Headspace.map(id);
            HsWorld.Placement at = HsWorld.placement(id);
            for (int[] t : LevelEdits.tiles(id)) {
                double x = at.blockX(t[0]), z = at.blockZ(t[1]), y = at.y() + 1 + 2 * map.level(t[0], t[1]);
                if (Math.abs(x + 1 - mc.player.getX()) > SHOWN || Math.abs(z + 1 - mc.player.getZ()) > SHOWN) continue;
                LevelRenderer.renderLineBox(pose, lines, new AABB(x + 0.15, y, z + 0.15, x + 1.85, y + 0.04, z + 1.85), 1, 0.55F, 0.1F, 0.9F);
            }
        }
        // Where it points: each tile of its brush, from its height now to what it would be.
        LevelWandItem.Target t = LevelWandItem.target(mc.player);
        if (t != null) {
            HsMap map = Headspace.map(t.map());
            HsWorld.Placement at = HsWorld.placement(t.map());
            int colour = COLOURS[s.mode().ordinal()], r = s.size() / 2;
            float red = (colour >> 16 & 255) / 255F, green = (colour >> 8 & 255) / 255F, blue = (colour & 255) / 255F;
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    int tx = t.tx() + dx, ty = t.ty() + dy;
                    if (tx < 0 || ty < 0 || tx >= map.width || ty >= map.height) continue;
                    int now = map.level(tx, ty);
                    int next = switch (s.mode()) {
                        case RAISE -> Math.min(9, now + 1);
                        case LOWER -> Math.max(0, now - 1);
                        case SET -> Math.max(0, Math.min(9, s.level()));
                        case RESTORE -> LevelEdits.original(map, tx, ty).wasLevel();
                        default -> now;
                    };
                    double x = at.blockX(tx), z = at.blockZ(ty);
                    double y0 = at.y() + 1 + 2 * Math.min(now, next), y1 = at.y() + 1 + 2 * Math.max(now, next) + 0.06;
                    LevelRenderer.renderLineBox(pose, lines, new AABB(x + 0.02, y0 + 0.02, z + 0.02, x + 1.98, y1, z + 1.98), red, green, blue, 1);
                }
            }
        }
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }
}
