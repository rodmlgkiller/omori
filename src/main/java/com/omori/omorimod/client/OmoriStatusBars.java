package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * For omori players the hearts become an OMORI heart bar and the hunger bar becomes the juice bar (hunger itself is
 * disabled server side, see OmoriClassRules). Drawn in sprite pixels, a whole number of screen pixels each.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriStatusBars {

    private static final ResourceLocation HEART_LAYER = OmoriSprites.rl("heart_bar");
    private static final ResourceLocation JUICE_LAYER = OmoriSprites.rl("juice_bar");

    /** Icon, 2-pixel gap, slot. */
    private static final int ICON_SPACE = 16;
    private static final int BAR_W = ICON_SPACE + OmoriSprites.SLOT_W, BAR_H = OmoriSprites.SLOT_H;
    /** Half the hotbar width: hearts start at center - 91, hunger ends at center + 91. */
    private static final int HOTBAR_HALF_W = 91;
    /** Vanilla status rows are 9 tall; our bar's bottom lines up with theirs. */
    private static final int VANILLA_ROW_H = 9, VANILLA_ROW_STEP = 10;
    /** Sprite pixels are at most this many GUI pixels, so the bar stays about as big as the hearts row. */
    private static final double MAX_GUI_PER_SPRITE_PIXEL = 0.72;

    private OmoriStatusBars() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        // Right after the layers they replace, so armor / air still stack on top through leftHeight / rightHeight.
        event.registerAbove(VanillaGuiLayers.PLAYER_HEALTH, HEART_LAYER, OmoriStatusBars::renderHeart);
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, JUICE_LAYER, OmoriStatusBars::renderJuice);
    }

    /** Hides vanilla hearts and hunger for omori players. */
    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if ((event.getName().equals(VanillaGuiLayers.PLAYER_HEALTH) || event.getName().equals(VanillaGuiLayers.FOOD_LEVEL))
                && omoriPlayer() != null) {
            event.setCanceled(true);
        }
    }

    /** The local player if it has the omori class and is the one being looked through, else null. */
    private static LocalPlayer omoriPlayer() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.getCameraEntity() != player || !ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            return null;
        }
        return player;
    }

    /** Same visibility rule as the vanilla hearts/hunger (survival and adventure only). */
    private static LocalPlayer visibleOmoriPlayer() {
        Minecraft mc = Minecraft.getInstance();
        return mc.gameMode != null && mc.gameMode.canHurtPlayer() ? omoriPlayer() : null;
    }

    private static void renderHeart(GuiGraphics graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = visibleOmoriPlayer();
        if (player == null) {
            return;
        }
        Gui gui = Minecraft.getInstance().gui;
        int current = Mth.ceil(player.getHealth());
        int max = Mth.ceil(player.getMaxHealth());
        gui.leftHeight += draw(graphics, OmoriSprites.Bar.HEART, gui.leftHeight, false,
                player.getHealth() / player.getMaxHealth(), current, max);
    }

    private static void renderJuice(GuiGraphics graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = visibleOmoriPlayer();
        if (player == null) {
            return;
        }
        Gui gui = Minecraft.getInstance().gui;
        Juice juice = JuiceUtil.get(player);
        gui.rightHeight += draw(graphics, OmoriSprites.Bar.JUICE, gui.rightHeight, true,
                juice.ratio(), juice.current(), juice.max());
    }

    /** Draws one bar on the row given by leftHeight / rightHeight and returns how much that height must grow. */
    private static int draw(GuiGraphics graphics, OmoriSprites.Bar bar, int stackHeight, boolean alignRight,
                            float ratio, int current, int max) {
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        int pixelScale = Math.max(1, (int) Math.floor(guiScale * MAX_GUI_PER_SPRITE_PIXEL));
        float scale = (float) (pixelScale / guiScale);

        // Work in screen pixels so every sprite pixel lands on whole screen pixels.
        int centerPx = (int) Math.round(graphics.guiWidth() / 2.0 * guiScale);
        int edgePx = (int) Math.round(HOTBAR_HALF_W * guiScale);
        int leftPx = alignRight ? centerPx + edgePx - BAR_W * pixelScale : centerPx - edgePx;
        int bottomPx = (int) Math.round((graphics.guiHeight() - stackHeight + VANILLA_ROW_H) * guiScale);
        int topPx = bottomPx - BAR_H * pixelScale;

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(leftPx / guiScale, topPx / guiScale, 0);
        pose.scale(scale, scale, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        OmoriSprites.drawIcon(graphics, bar, 0, 0);
        OmoriSprites.drawBar(graphics, bar, ICON_SPACE, 0, ratio, current, max, true);
        RenderSystem.disableBlend();
        pose.popPose();

        return Math.max(VANILLA_ROW_STEP, Mth.ceil(BAR_H * scale) + 1);
    }
}
