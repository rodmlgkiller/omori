package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.BattleState;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * OMORI's ENERGY bar (OmoriSource Sprite_StressBar, StressBar_DreamWorld + energy_stress_ekg_line), at the top of the
 * screen while the omori player is in combat (see OmoriBattle): the frame turns from blue to red as ENERGY goes up
 * (one colour per 2 ENERGY), a heartbeat line for the current ENERGY runs across it, and the box on the right shows
 * the ENERGY as 00-10. Drawn at the battle portrait's pixel scale.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class EnergyBar {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("energy_bar");
    private static final ResourceLocation BAR = OmoriSprites.rl("textures/gui/energy_bar.png");
    private static final ResourceLocation LINE = OmoriSprites.rl("textures/gui/energy_line.png");
    private static final int BAR_W = 360, BAR_H = 56, BAR_ROWS = 6, BAR_TEX_H = BAR_H * BAR_ROWS;
    private static final int LINE_W = 289, LINE_H = 28, LINE_TEX_H = 337, LINE_X = 20, LINE_Y = 8;
    /** OMORI draws one more column of the line each frame (60 fps) and wipes the one 40 behind it. */
    private static final int LINE_TRAIL = 40;
    private static final double FRAME_MS = 1000 / 60.0;
    /** The ENERGY box on the right of the frame. */
    private static final int BOX_CENTER_X = 333, BOX_CENTER_Y = 28;
    private static final float NUMBER_SCALE = 2.2F;
    private static final int MARGIN_PX = 4;
    private static final double MAX_WIDTH_SHARE = 0.6;

    private EnergyBar() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, EnergyBar::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || !ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            return;
        }
        BattleState battle = OmoriBattle.get(player);
        if (!battle.inCombat()) {
            return;
        }
        int energy = battle.energy();

        double guiScale = mc.getWindow().getGuiScale();
        double screenWidth = graphics.guiWidth() * guiScale;
        int pixelScale = OmoriClientConfig.PORTRAIT_PIXEL_SCALE.get();
        while (pixelScale > 1 && BAR_W * pixelScale > screenWidth * MAX_WIDTH_SHARE) {
            pixelScale--;
        }
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate((screenWidth - BAR_W * pixelScale) / 2 / guiScale, MARGIN_PX / guiScale, 0);
        pose.scale((float) (pixelScale / guiScale), (float) (pixelScale / guiScale), 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        int row = Math.min(energy / 2, BAR_ROWS - 1);
        graphics.blit(BAR, 0, 0, 0, row * BAR_H, BAR_W, BAR_H, BAR_W, BAR_TEX_H);

        // The heartbeat line: a 40-pixel trace sweeping left to right, then a pause, again and again.
        int head = (int) (Util.getMillis() / FRAME_MS % (LINE_W + LINE_TRAIL));
        int from = Math.max(0, head - LINE_TRAIL), to = Math.min(LINE_W, head);
        if (to > from) {
            graphics.blit(LINE, LINE_X + from, LINE_Y, from, energy * LINE_H, to - from, LINE_H, LINE_W, LINE_TEX_H);
        }

        Component number = Component.literal(String.format("%02d", energy));
        pose.pushPose();
        pose.translate(BOX_CENTER_X, BOX_CENTER_Y, 0);
        pose.scale(NUMBER_SCALE, NUMBER_SCALE, 1);
        graphics.drawString(mc.font, number, -mc.font.width(number) / 2, -mc.font.lineHeight / 2 + 1, 0xFFFFFFFF, false);
        pose.popPose();

        pose.popPose();
    }
}
