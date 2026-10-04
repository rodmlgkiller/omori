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
 * OMORI's HEADSPACE ENERGY meter (textures/combat.png, "ENERGY METERS - HEADSPACE"), at the top of the screen while
 * the omori player is in combat (see OmoriBattle): the bar turns from pink to deep blue as ENERGY goes up (one bar per
 * 2 ENERGY), the wavy line of the current ENERGY scrolls along it, and the box
 * on the right shows the ENERGY as 00-10. Drawn at the battle portrait's pixel scale.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class EnergyBar {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("energy_bar");
    /** The 5 bars, 45 px apart, from pink (0-1 ENERGY) to deep blue (8-10). */
    private static final int BAR_U = 791, BAR_V = 133, BAR_STRIDE = 45, BAR_COUNT = 5, BAR_W = 354, BAR_H = 40;
    /** The 11 wavy lines (ENERGY 0-10): their tops on the sheet; the line goes in the bar's long box. */
    private static final int[] LINE_V = {133, 162, 188, 217, 242, 269, 298, 325, 356, 386, 414};
    private static final int LINE_U = 1160, LINE_W = 291, LINE_H = 26, LINE_X = 16, LINE_Y = 7;
    /** The line scrolls left by one pixel per frame at 60 fps. */
    private static final double FRAME_MS = 1000 / 60.0;
    /** The ENERGY box on the right of the frame. */
    private static final int BOX_CENTER_X = 334, BOX_CENTER_Y = 20;
    private static final float NUMBER_SCALE = 1.8F;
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

        int bar = Math.min(energy / 2, BAR_COUNT - 1);
        graphics.blit(OmoriSprites.COMBAT, 0, 0, BAR_U, BAR_V + bar * BAR_STRIDE, BAR_W, BAR_H,
                OmoriSprites.COMBAT_W, OmoriSprites.COMBAT_H);

        // The whole wavy line, scrolling left without end: drawn in two pieces that meet at the wrap point.
        int shift = (int) (Util.getMillis() / FRAME_MS % LINE_W);
        graphics.blit(OmoriSprites.COMBAT, LINE_X, LINE_Y, LINE_U + shift, LINE_V[energy], LINE_W - shift, LINE_H,
                OmoriSprites.COMBAT_W, OmoriSprites.COMBAT_H);
        if (shift > 0) {
            graphics.blit(OmoriSprites.COMBAT, LINE_X + LINE_W - shift, LINE_Y, LINE_U, LINE_V[energy], shift, LINE_H,
                    OmoriSprites.COMBAT_W, OmoriSprites.COMBAT_H);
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
