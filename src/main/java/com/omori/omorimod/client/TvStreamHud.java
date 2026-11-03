package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.network.TvStreamPayload;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Whoever TV GIRL's TV shows, their HUD as they see it, on her screen (TvStreamScreen: its own pixels, {@code width} x
 * {@code height}): their hotbar (the slot they hold, their off hand); their status: an OMORI's portrait, HEART and JUICE
 * bars and OMORI EXP (EmotionPortraitLayer, OmoriStatusBars' sprites), or anyone else's hearts, armor, food, air and EXP,
 * as Minecraft draws them.
 */
final class TvStreamHud {

    private static final ResourceLocation HOTBAR = sprite("hotbar"), SELECTION = sprite("hotbar_selection"),
            OFFHAND = sprite("hotbar_offhand_left"), HEART = sprite("heart/full"), HEART_HALF = sprite("heart/half"),
            HEART_EMPTY = sprite("heart/container"), ARMOR = sprite("armor_full"), ARMOR_HALF = sprite("armor_half"),
            ARMOR_EMPTY = sprite("armor_empty"), FOOD = sprite("food_full"), FOOD_HALF = sprite("food_half"), FOOD_EMPTY = sprite("food_empty"),
            AIR = sprite("air"), AIR_BURSTING = sprite("air_bursting"), EXP = sprite("experience_bar_background"),
            EXP_FILL = sprite("experience_bar_progress");
    /** Minecraft's EXP level's green. */
    private static final int LEVEL_GREEN = 0xFF80FF20;
    /** OMORI's HEART and JUICE bars' size against the hotbar (as OmoriStatusBars has them); its portrait's. */
    private static final float BAR_SCALE = 0.72F, PORTRAIT_SCALE = 0.55F;

    private TvStreamHud() {
    }

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.withDefaultNamespace("hud/" + name);
    }

    static void draw(GuiGraphics graphics, Font font, TvStreamPayload.Watched watched, int entityId, boolean hotbar, boolean status, int width,
                     int height) {
        RenderSystem.enableBlend();
        if (hotbar && watched.player()) {
            int x = width / 2 - 91, y = height - 22;
            graphics.blitSprite(HOTBAR, x, y, 182, 22);
            graphics.blitSprite(SELECTION, x - 1 + Mth.clamp(watched.selected(), 0, 8) * 20, y - 1, 24, 23);
            ItemStack offhand = watched.item(40);
            if (!offhand.isEmpty()) {
                graphics.blitSprite(OFFHAND, x - 29, y - 1, 29, 24);
            }
            for (int i = 0; i < 9; i++) {
                item(graphics, font, watched.item(i), x + 3 + i * 20, y + 3);
            }
            item(graphics, font, offhand, x - 26, y + 3);
        }
        if (status) {
            if (watched.omori()) {
                omori(graphics, font, watched, entityId, width, height);
            } else {
                minecraft(graphics, font, watched, width, height);
            }
        }
        RenderSystem.disableBlend();
    }

    private static void item(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        if (!stack.isEmpty()) {
            graphics.renderItem(stack, x, y);
            graphics.renderItemDecorations(font, stack, x, y);
        }
    }

    /** Which of its hotbar's things is under the mouse there (empty: none). */
    static ItemStack hotbarAt(TvStreamPayload.Watched watched, int width, int height, double mouseX, double mouseY) {
        int x = width / 2 - 91, y = height - 22;
        if (!watched.player() || mouseY < y + 3 || mouseY >= y + 19) {
            return ItemStack.EMPTY;
        }
        for (int i = 0; i < 9; i++) {
            if (mouseX >= x + 3 + i * 20 && mouseX < x + 19 + i * 20) {
                return watched.item(i);
            }
        }
        return mouseX >= x - 26 && mouseX < x - 10 ? watched.item(40) : ItemStack.EMPTY;
    }

    /** An OMORI's: its portrait (bottom left), its HEART and JUICE bars over its hotbar, its OMORI EXP and level. */
    private static void omori(GuiGraphics graphics, Font font, TvStreamPayload.Watched watched, int entityId, int width, int height) {
        Emotion[] emotions = Emotion.values();
        Juice juice = new Juice(watched.juice(), watched.maxJuice());
        graphics.pose().pushPose();
        graphics.pose().translate(4, height - 4 - EmotionPortraitLayer.FRAME_H * PORTRAIT_SCALE, 0);
        graphics.pose().scale(PORTRAIT_SCALE, PORTRAIT_SCALE, 1);
        EmotionPortraitLayer.drawAt(graphics, emotions[Mth.clamp(watched.emotion(), 0, emotions.length - 1)], false, -1, watched.health(),
                watched.maxHealth(), juice, entityId, false);
        graphics.pose().popPose();
        float max = Math.max(1, watched.maxHealth()), top = height - 30 - OmoriSprites.SLOT_H * BAR_SCALE;
        bar(graphics, OmoriSprites.Bar.HEART, width / 2F - 91, top, watched.health() / max, Mth.ceil(watched.health()), Mth.ceil(watched.maxHealth()));
        bar(graphics, OmoriSprites.Bar.JUICE, width / 2F + 91 - OmoriSprites.BAR_W * BAR_SCALE, top, juice.ratio(), juice.current(), juice.max());
        int x = width / 2 - 91, y = height - 29;
        int filled = (int) (watched.omoriProgress() * (OmoriStatusBars.EXP_W + 1));
        graphics.blit(OmoriStatusBars.EXP, x, y, 0, 0, OmoriStatusBars.EXP_W, OmoriStatusBars.EXP_H, OmoriStatusBars.EXP_W, OmoriStatusBars.EXP_H * 2);
        if (filled > 0) {
            graphics.blit(OmoriStatusBars.EXP, x, y, 0, OmoriStatusBars.EXP_FILL_V, Math.min(filled, OmoriStatusBars.EXP_W), OmoriStatusBars.EXP_H,
                    OmoriStatusBars.EXP_W, OmoriStatusBars.EXP_H * 2);
        }
        level(graphics, font, String.valueOf(watched.omoriLevel()), width, height, 0xFFFFFFFF);
    }

    /** One of OMORI's bars there (its sprites, as big against the hotbar as on OMORI's own HUD). */
    private static void bar(GuiGraphics graphics, OmoriSprites.Bar bar, float x, float y, float ratio, int current, int max) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(BAR_SCALE, BAR_SCALE, 1);
        OmoriSprites.drawFullBar(SpriteSink.gui(graphics), bar, 0, 0, ratio, current, max);
        graphics.pose().popPose();
    }

    /** Anyone else's, as Minecraft draws its own: hearts, armor over them, food, air over it, EXP. */
    private static void minecraft(GuiGraphics graphics, Font font, TvStreamPayload.Watched watched, int width, int height) {
        int left = width / 2 - 91, right = width / 2 + 91, y = height - 39;
        int hearts = Math.max(1, Mth.ceil(watched.maxHealth() / 2)), rows = Mth.ceil(hearts / 10F), step = Math.max(10 - (rows - 2), 3);
        int halves = Mth.ceil(watched.health());
        for (int i = hearts - 1; i >= 0; i--) {
            int hx = left + i % 10 * 8, hy = y - i / 10 * step;
            graphics.blitSprite(HEART_EMPTY, hx, hy, 9, 9);
            if (i * 2 + 1 < halves) {
                graphics.blitSprite(HEART, hx, hy, 9, 9);
            } else if (i * 2 + 1 == halves) {
                graphics.blitSprite(HEART_HALF, hx, hy, 9, 9);
            }
        }
        if (!watched.player()) {
            return;
        }
        int above = y - (rows - 1) * step - 10;
        if (watched.armor() > 0) {
            for (int i = 0; i < 10; i++) {
                graphics.blitSprite(i * 2 + 1 < watched.armor() ? ARMOR : i * 2 + 1 == watched.armor() ? ARMOR_HALF : ARMOR_EMPTY, left + i * 8, above, 9, 9);
            }
        }
        for (int i = 0; i < 10; i++) {
            int fx = right - i * 8 - 9;
            graphics.blitSprite(FOOD_EMPTY, fx, y, 9, 9);
            if (i * 2 + 1 < watched.food()) {
                graphics.blitSprite(FOOD, fx, y, 9, 9);
            } else if (i * 2 + 1 == watched.food()) {
                graphics.blitSprite(FOOD_HALF, fx, y, 9, 9);
            }
        }
        if (watched.air() < watched.maxAir() && watched.maxAir() > 0) {
            int full = Mth.ceil((watched.air() - 2) * 10.0 / watched.maxAir()), bursting = Mth.ceil(watched.air() * 10.0 / watched.maxAir()) - full;
            for (int i = 0; i < full + bursting; i++) {
                graphics.blitSprite(i < full ? AIR : AIR_BURSTING, right - i * 8 - 9, y - 10, 9, 9);
            }
        }
        int x = width / 2 - 91;
        graphics.blitSprite(EXP, x, height - 29, 182, 5);
        int filled = (int) (watched.xpProgress() * 183);
        if (filled > 0) {
            graphics.blitSprite(EXP_FILL, 182, 5, 0, 0, x, height - 29, Math.min(filled, 182), 5);
        }
        if (watched.xpLevel() > 0) {
            level(graphics, font, String.valueOf(watched.xpLevel()), width, height, LEVEL_GREEN);
        }
    }

    /** A level's number over the EXP bar, outlined in black. */
    private static void level(GuiGraphics graphics, Font font, String level, int width, int height, int colour) {
        int x = (width - font.width(level)) / 2, y = height - 35;
        graphics.drawString(font, level, x + 1, y, 0xFF000000, false);
        graphics.drawString(font, level, x - 1, y, 0xFF000000, false);
        graphics.drawString(font, level, x, y + 1, 0xFF000000, false);
        graphics.drawString(font, level, x, y - 1, 0xFF000000, false);
        graphics.drawString(font, level, x, y, colour, false);
    }
}
