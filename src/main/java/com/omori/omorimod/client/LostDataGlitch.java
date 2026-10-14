package com.omori.omorimod.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;

import java.util.Random;

/**
 * LOST DATA in the inventory (and wherever items are drawn on screen): specks coming off it all the time, drifting away
 * and fading, and now and then a band of it torn sideways in red or cyan.
 */
public class LostDataGlitch implements IItemDecorator {

    private static final int[] COLORS = {0xFF050505, 0xFFF4F4F4, 0xFFFF2B4E, 0xFF2BF6FF};
    private static final int SPECKS = 6;

    @Override
    public boolean render(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        long millis = net.minecraft.Util.getMillis();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        for (int k = 0; k < SPECKS; k++) {
            // Each speck: off the icon's middle one way, then another (a new one each time round).
            double t = millis / 650.0 + k * 0.37;
            long round = (long) Math.floor(t);
            double along = t - round;
            Random r = new Random(round * 131 + k * 17L + x * 3L + y * 5L);
            double angle = r.nextDouble() * Math.PI * 2, reach = 3 + along * (6 + r.nextInt(5));
            int px = (int) Math.round(x + 8 + Math.cos(angle) * reach), py = (int) Math.round(y + 8 + Math.sin(angle) * reach);
            int alpha = (int) (255 * (1 - along));
            int color = COLORS[r.nextInt(COLORS.length)] & 0xFFFFFF | alpha << 24;
            int s = r.nextFloat() < 0.25F ? 2 : 1;
            graphics.fill(px, py, px + s, py + s, color);
        }
        Random r = new Random(millis / 70 + x * 7L + y * 13L);
        if (r.nextFloat() < 0.22F) {
            int by = y + r.nextInt(14), bh = 1 + r.nextInt(2), off = (r.nextBoolean() ? 1 : -1) * (1 + r.nextInt(3));
            graphics.fill(x + off, by, x + 16 + off, by + bh, r.nextBoolean() ? 0x99FF2B4E : 0x992BF6FF);
        }
        graphics.pose().popPose();
        return false;
    }
}
