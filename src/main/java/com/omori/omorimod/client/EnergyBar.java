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
 * 2 ENERGY), a short trace of the current ENERGY's wavy line sweeps across it as in OMORI, and the box on the
 * right shows the ENERGY as 00-10. Drawn at the battle portrait's pixel scale.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class EnergyBar {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("energy_bar");
    /** The 5 bars, 45 px apart, from pink (0-1 ENERGY) to deep blue (8-10). */
    private static final int BAR_U = 791, BAR_V = 133, BAR_STRIDE = 45, BAR_COUNT = 5, BAR_W = 354, BAR_H = 40;
    /** The 11 wavy lines (ENERGY 0-10): their tops on the sheet; the line goes in the bar's long box. */
    private static final int[] LINE_V = {133, 162, 188, 217, 242, 269, 298, 325, 356, 386, 414};
    private static final int LINE_U = 1160, LINE_W = 291, LINE_H = 26, LINE_X = 16, LINE_Y = 7;
    /** The line's trace moves one pixel per frame at 60 fps, and is 40 pixels long. */
    private static final double FRAME_MS = 1000 / 60.0;
    private static final int LINE_TRAIL = 40;

    /** The sweep: the trace's head (0 .. LINE_W + LINE_TRAIL), when it was last moved, and the line it draws. */
    private static double head;
    private static long lastMs = Util.getMillis();
    private static int lineRow = -1;
    /** The ENERGY box on the right of the frame. */
    private static final int BOX_CENTER_X = 334, BOX_CENTER_Y = 20;
    private static final float NUMBER_SCALE = 1.8F;
    private static final int MARGIN_PX = 4;
    private static final double MAX_WIDTH_SHARE = 0.6;
    /** How solid it is over KEL?'s, AUBREY?'s and HERO?'s bars (the user's: "a un 50% de transparencia en esa pelea"). */
    private static final float OVER_BARS_ALPHA = 0.5F;

    private EnergyBar() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, EnergyBar::render);
    }

    /**
     * Whether its bar could be up where this client's player is: an OMORI, not in the fears' arenas, nor fighting KITE KID
     * or ABBI (the energy goes on, unseen; their bar is up there). Against KEL?, AUBREY? and HERO? it is up too, over
     * their bars ({@link #alpha}): its follow-ups are used on them.
     */
    private static boolean here(LocalPlayer player) {
        return ClassUtil.hasClass(player, OmoriClassRules.OMORI) && !com.omori.omorimod.fear.FearArena.isIn(player.level())
                && !com.omori.omorimod.stalker.SomethingChase.isIn(player.level())
                && !com.omori.omorimod.client.kitekid.KiteKidClient.fightNear() && !AbyssClient.fighting();
    }

    /** How solid it is drawn now (and what is shown under it): half see-through where it lies over their three bars. */
    public static float alpha() {
        return com.omori.omorimod.client.friends.FriendsClient.fightNear() ? OVER_BARS_ALPHA : 1;
    }

    /** Whether this client's player's ENERGY bar is up now (in a fight, where it could be): its follow-ups can be used only then. */
    public static boolean shown() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && here(player) && OmoriBattle.get(player).inCombat();
    }

    /**
     * How far down it is (the screen's pixels): under the bar of the one fought, where there is one (WATERMELON's mimic, OMORI?,
     * KING CRAWLER: the follow-ups are used against those; any of the red bars drawn just now, as STRANGER's). But with
     * KEL?, AUBREY? and HERO? at the top, over their three (see-through: {@link #alpha}).
     */
    private static double top() {
        if (com.omori.omorimod.client.friends.FriendsClient.fightNear()) {
            return MARGIN_PX;
        }
        boolean under = com.omori.omorimod.client.melon.MelonClient.fightNear() || com.omori.omorimod.client.twoside.BrokenMirrors.mirrorThere()
                || com.omori.omorimod.client.crawler.CrawlerClient.fightNear() || Util.getMillis() - FearBossBars.lastDrawn < 200;
        return MARGIN_PX + (under ? 20 * Minecraft.getInstance().getWindow().getGuiScale() : 0);
    }

    /** Its pixels' size on this screen now (the battle portrait's, less if it would be too wide). */
    private static int pixelScale(Minecraft mc, int guiWidth) {
        double screenWidth = guiWidth * mc.getWindow().getGuiScale();
        int pixelScale = OmoriClientConfig.PORTRAIT_PIXEL_SCALE.get();
        while (pixelScale > 1 && BAR_W * pixelScale > screenWidth * MAX_WIDTH_SHARE) {
            pixelScale--;
        }
        return pixelScale;
    }

    /** Where its bottom is on the screen (the screen's own units): what is shown under it (FollowUpClient: the follow-up ready). */
    static float bottom(int guiWidth) {
        Minecraft mc = Minecraft.getInstance();
        return (float) ((top() + BAR_H * pixelScale(mc, guiWidth)) / mc.getWindow().getGuiScale());
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        // (Over STRANGER from OMORI's eyes, its shears raised to the sky where the bar would be: no skills then.)
        if (player == null || mc.options.hideGui || !here(player) || StrangerDuelClient.fromOwnEyes()) {
            return;
        }
        BattleState battle = OmoriBattle.get(player);
        if (!battle.inCombat()) {
            lineRow = -1;
            return;
        }
        int energy = battle.energy();

        double guiScale = mc.getWindow().getGuiScale();
        double screenWidth = graphics.guiWidth() * guiScale;
        int pixelScale = pixelScale(mc, graphics.guiWidth());
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate((screenWidth - BAR_W * pixelScale) / 2 / guiScale, top() / guiScale, 0);
        pose.scale((float) (pixelScale / guiScale), (float) (pixelScale / guiScale), 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1, 1, 1, alpha());

        int bar = Math.min(energy / 2, BAR_COUNT - 1);
        graphics.blit(OmoriSprites.COMBAT, 0, 0, BAR_U, BAR_V + bar * BAR_STRIDE, BAR_W, BAR_H,
                OmoriSprites.COMBAT_W, OmoriSprites.COMBAT_H);

        // OMORI's Sprite_StressBar: every frame one more column of the line is drawn and the one 40 behind it wiped, so
        // a 40-pixel trace sweeps left to right, then the next sweep starts. A new ENERGY's line takes over when a
        // sweep starts (OMORI waits until the old and new lines meet).
        long now = Util.getMillis();
        if (lineRow < 0) {
            lineRow = energy;
        }
        head += (now - lastMs) / FRAME_MS;
        lastMs = now;
        if (head >= LINE_W + LINE_TRAIL) {
            head %= LINE_W + LINE_TRAIL;
            lineRow = energy;
        }
        int to = Math.min(LINE_W, (int) head), from = Math.max(0, (int) head - LINE_TRAIL);
        if (to > from) {
            graphics.blit(OmoriSprites.COMBAT, LINE_X + from, LINE_Y, LINE_U + from, LINE_V[lineRow], to - from, LINE_H,
                    OmoriSprites.COMBAT_W, OmoriSprites.COMBAT_H);
        }

        Component number = Component.literal(String.format("%02d", energy));
        // (Solid, and shadowed, where the bar is see-through: it says which follow-ups there is ENERGY for, and its box lies
        // past their bars.)
        boolean over = alpha() < 1;
        graphics.setColor(1, 1, 1, 1);
        pose.pushPose();
        pose.translate(BOX_CENTER_X, BOX_CENTER_Y, 0);
        pose.scale(NUMBER_SCALE, NUMBER_SCALE, 1);
        graphics.drawString(mc.font, number, -mc.font.width(number) / 2, -mc.font.lineHeight / 2 + 1, 0xFFFFFFFF, over);
        pose.popPose();

        pose.popPose();
        graphics.setColor(1, 1, 1, 1);
    }
}
