package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.Util;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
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

import java.util.Set;

/**
 * For omori players the hearts become an OMORI heart bar, the hunger bar becomes the juice bar (hunger itself is
 * disabled server side, see OmoriClassRules) and the experience bar becomes the OMORI EXP bar and level.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriStatusBars {

    private static final ResourceLocation HEART_LAYER = OmoriSprites.rl("heart_bar");
    private static final ResourceLocation JUICE_LAYER = OmoriSprites.rl("juice_bar");
    private static final ResourceLocation EXP_BAR_LAYER = OmoriSprites.rl("exp_bar");
    private static final ResourceLocation EXP_LEVEL_LAYER = OmoriSprites.rl("exp_level");
    private static final ResourceLocation PLAIN_LAYER = OmoriSprites.rl("plain_hearts");
    /** Vanilla layers omori players don't see: replaced by the ones above, or (armor) just hidden. */
    private static final Set<ResourceLocation> HIDDEN_LAYERS = Set.of(VanillaGuiLayers.PLAYER_HEALTH,
            VanillaGuiLayers.FOOD_LEVEL, VanillaGuiLayers.EXPERIENCE_BAR, VanillaGuiLayers.EXPERIENCE_LEVEL,
            VanillaGuiLayers.ARMOR_LEVEL);
    /** ...and of one seen as of no OMORI class (OmoriUnmask), only those whose values are too big to show so. */
    private static final Set<ResourceLocation> PLAIN_HIDDEN = Set.of(VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL);
    private static final ResourceLocation HEART_BACK = ResourceLocation.withDefaultNamespace("hud/heart/container"),
            HEART_FULL = ResourceLocation.withDefaultNamespace("hud/heart/full"), HEART_HALF = ResourceLocation.withDefaultNamespace("hud/heart/half"),
            ARMOR_EMPTY = ResourceLocation.withDefaultNamespace("hud/armor_empty"),
            ARMOR_FULL = ResourceLocation.withDefaultNamespace("hud/armor_full"), ARMOR_HALF = ResourceLocation.withDefaultNamespace("hud/armor_half");
    /** For tests: how many frames its own hearts were drawn so. */
    private static int plainDrawn;

    private static final int BAR_W = OmoriSprites.BAR_W, BAR_H = OmoriSprites.SLOT_H;
    /** Half the hotbar width: hearts start at center - 91, hunger ends at center + 91. */
    private static final int HOTBAR_HALF_W = 91;
    /** Vanilla status rows are 9 tall; our bar's bottom lines up with theirs. */
    private static final int VANILLA_ROW_H = 9, VANILLA_ROW_STEP = 10;
    /** Sprite pixels are at most this many GUI pixels, so the bar stays about as big as the hearts row. */
    private static final double MAX_GUI_PER_SPRITE_PIXEL = 0.72;

    /** exp.png: 182x5 background on top, 182x5 fill below (same size as the vanilla bar). */
    static final ResourceLocation EXP = OmoriSprites.rl("textures/exp.png");
    static final int EXP_W = 182, EXP_H = 5, EXP_FILL_V = 5;

    private OmoriStatusBars() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        // Right after the layers they replace, so armor / air still stack on top through leftHeight / rightHeight.
        event.registerAbove(VanillaGuiLayers.PLAYER_HEALTH, HEART_LAYER, OmoriStatusBars::renderHeart);
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, JUICE_LAYER, OmoriStatusBars::renderJuice);
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, EXP_BAR_LAYER, OmoriStatusBars::renderExpBar);
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL, EXP_LEVEL_LAYER, OmoriStatusBars::renderExpLevel);
        event.registerAbove(VanillaGuiLayers.PLAYER_HEALTH, PLAIN_LAYER, OmoriStatusBars::renderPlain);
    }

    /**
     * Hides the vanilla hearts, hunger, experience and armor for omori players (their DEFENSE is armor): always, not
     * only while they look through their own eyes (a cinematic's camera would bring them back).
     */
    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && ClassUtil.hasClass(player, OmoriClassRules.OMORI)
                && (OmoriUnmask.plain(player) ? PLAIN_HIDDEN : HIDDEN_LAYERS).contains(event.getName())) {
            event.setCanceled(true);
        }
    }

    /** The local player if it has the omori class, is the one being looked through and the HUD is on (not F1). */
    private static LocalPlayer omoriPlayer() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || mc.getCameraEntity() != player
                || !OmoriUnmask.looksOmori(player)) {
            return null;
        }
        return player;
    }

    /** Same visibility rule as the vanilla hearts/hunger (survival and adventure only). */
    private static LocalPlayer survivalOmoriPlayer() {
        Minecraft mc = Minecraft.getInstance();
        return mc.gameMode != null && mc.gameMode.canHurtPlayer() ? omoriPlayer() : null;
    }

    /** Same visibility rule as the vanilla experience bar (hidden while riding something that jumps, e.g. a horse). */
    private static LocalPlayer expOmoriPlayer() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = omoriPlayer();
        return player != null && player.jumpableVehicle() == null && mc.gameMode != null && mc.gameMode.hasExperience()
                ? player : null;
    }

    /** For tests: how many frames its own hearts were drawn, seen as of no OMORI class. */
    public static int plainDrawnForTests() {
        return plainDrawn;
    }

    /**
     * The hearts and armor of one seen as of no OMORI class: ten hearts by how much of its HEART is left (its HEART
     * itself would be hundreds), its armor by what it wears (its DEFENSE is armor otherwise unworn).
     */
    private static void renderPlain(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer()
                || mc.getCameraEntity() != player || !ClassUtil.hasClass(player, OmoriClassRules.OMORI) || !OmoriUnmask.plain(player)) {
            return;
        }
        plainDrawn++;
        Gui gui = mc.gui;
        int left = graphics.guiWidth() / 2 - HOTBAR_HALF_W, y = graphics.guiHeight() - gui.leftHeight;
        int halves = Mth.ceil(player.getHealth() / Math.max(1, player.getMaxHealth()) * 20);
        for (int i = 0; i < 10; i++) {
            int shake = halves <= 4 ? (int) ((i * 7919L + Util.getMillis() / 100) % 3) - 1 : 0;
            // (STRANGER's last stand: each heart thrown about on its own, "se agiten individualmente lo elementos de la gui
            // como los corazones".)
            LastStandClient.thrown(graphics.pose(), 0x4EA27 + i, 1);
            graphics.blitSprite(HEART_BACK, left + i * 8, y + shake, 9, 9);
            if (halves >= i * 2 + 1) {
                graphics.blitSprite(halves == i * 2 + 1 ? HEART_HALF : HEART_FULL, left + i * 8, y + shake, 9, 9);
            }
            LastStandClient.settled(graphics.pose());
        }
        gui.leftHeight += VANILLA_ROW_STEP;
        int armor = 0;
        for (ItemStack piece : player.getInventory().armor) {
            if (piece.getItem() instanceof ArmorItem item) {
                armor += item.getDefense();
            }
        }
        if (armor > 0) {
            for (int i = 0; i < 10; i++) {
                graphics.blitSprite(armor >= i * 2 + 2 ? ARMOR_FULL : armor == i * 2 + 1 ? ARMOR_HALF : ARMOR_EMPTY,
                        left + i * 8, graphics.guiHeight() - gui.leftHeight, 9, 9);
            }
            gui.leftHeight += VANILLA_ROW_STEP;
        }
    }

    private static void renderHeart(GuiGraphics graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = survivalOmoriPlayer();
        if (player == null) {
            return;
        }
        Gui gui = Minecraft.getInstance().gui;
        int current = Mth.ceil(player.getHealth());
        int max = Mth.ceil(player.getMaxHealth());
        gui.leftHeight += drawBar(graphics, OmoriSprites.Bar.HEART, gui.leftHeight, false,
                player.getHealth() / player.getMaxHealth(), current, max);
    }

    private static void renderJuice(GuiGraphics graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = survivalOmoriPlayer();
        if (player == null) {
            return;
        }
        Gui gui = Minecraft.getInstance().gui;
        Juice juice = JuiceUtil.get(player);
        gui.rightHeight += drawBar(graphics, OmoriSprites.Bar.JUICE, gui.rightHeight, true,
                juice.ratio(), juice.current(), juice.max());
    }

    /** Sprite pixels -> GUI pixels for the heart / juice bars (see {@link OmoriClientConfig#BAR_GUI_SCALE}). */
    private static double guiPerSpritePixel(double realGuiScale) {
        int configured = OmoriClientConfig.BAR_GUI_SCALE.get();
        double guiScale = configured > 0 ? configured : realGuiScale;
        return Math.max(1, Math.floor(guiScale * MAX_GUI_PER_SPRITE_PIXEL)) / guiScale;
    }

    /** Draws one bar on the row given by leftHeight / rightHeight and returns how much that height must grow (also TvStreamHud's). */
    static int drawBar(GuiGraphics graphics, OmoriSprites.Bar bar, int stackHeight, boolean alignRight,
                               float ratio, int current, int max) {
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        double scale = guiPerSpritePixel(guiScale);

        // Position in whole screen pixels so the bar doesn't shimmer between rows / columns.
        double center = graphics.guiWidth() / 2.0;
        double left = alignRight ? center + HOTBAR_HALF_W - BAR_W * scale : center - HOTBAR_HALF_W;
        double top = graphics.guiHeight() - stackHeight + VANILLA_ROW_H - BAR_H * scale;

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(Math.round(left * guiScale) / guiScale, Math.round(top * guiScale) / guiScale, 0);
        pose.scale((float) scale, (float) scale, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        OmoriSprites.drawFullBar(SpriteSink.gui(graphics), bar, 0, 0, ratio, current, max);
        RenderSystem.disableBlend();
        pose.popPose();

        return Math.max(VANILLA_ROW_STEP, Mth.ceil(BAR_H * scale) + 1);
    }

    /** Same place as the vanilla experience bar, with the OMORI sprites, filled by OMORI EXP (see OmoriLevels). */
    private static void renderExpBar(GuiGraphics graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = expOmoriPlayer();
        if (player == null) {
            return;
        }
        int x = graphics.guiWidth() / 2 - HOTBAR_HALF_W;
        int y = graphics.guiHeight() - 32 + 3;
        int filled = (int) (OmoriLevels.progress(OmoriExp.getTotal(player)) * (EXP_W + 1));
        RenderSystem.enableBlend();
        graphics.blit(EXP, x, y, 0, 0, EXP_W, EXP_H, EXP_W, EXP_H * 2);
        if (filled > 0) {
            graphics.blit(EXP, x, y, 0, EXP_FILL_V, Math.min(filled, EXP_W), EXP_H, EXP_W, EXP_H * 2);
        }
        RenderSystem.disableBlend();
    }

    /** The OMORI level where vanilla draws its level number (black outline included), white instead of green. */
    private static void renderExpLevel(GuiGraphics graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = expOmoriPlayer();
        if (player == null) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        String level = String.valueOf(OmoriExp.getLevel(player));
        int x = (graphics.guiWidth() - font.width(level)) / 2;
        int y = graphics.guiHeight() - 31 - 4;
        graphics.drawString(font, level, x + 1, y, 0xFF000000, false);
        graphics.drawString(font, level, x - 1, y, 0xFF000000, false);
        graphics.drawString(font, level, x, y + 1, 0xFF000000, false);
        graphics.drawString(font, level, x, y - 1, 0xFF000000, false);
        graphics.drawString(font, level, x, y, 0xFFFFFFFF, false);
    }
}
