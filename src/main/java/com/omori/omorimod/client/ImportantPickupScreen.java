package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ImportantPickupPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;

/**
 * One of the POCKET's IMPORTANT things picked up where it lay as a KEY does (tvgirl/ImportantItemEntity): OMORI's KEY
 * pickup (KeyPickupScreen's frames and sounds), with it out of the dark at twice its size; then, in OMORI's message box,
 * that it was got and is in the POCKET's IMPORTANT things now. The player can't move meanwhile (Esc doesn't close it).
 */
public class ImportantPickupScreen extends Screen {

    private static final String KEY = "message." + OmoriMod.MOD_ID + ".";
    // KeyPickupScreen's frames (1/60 s).
    private static final int BLACK_AT = 24, REVEAL_START = 49, REVEAL_END = 109, HIDE_START = 289, HIDE_END = 349, RETURN_START = 398,
            RETURN_END = 458, MESSAGE_AT = 478;

    private final PocketItem item;
    private final ResourceLocation texture;
    private final long start = Util.getMillis();
    private boolean secondSound;

    private ImportantPickupScreen(PocketItem item) {
        super(item.displayName());
        this.item = item;
        this.texture = ImportantItemRenderer.texture(item);
    }

    static void play(ImportantPickupPayload pickup) {
        PocketItem item = PocketItem.byId(pickup.item());
        if (item == null) {
            return;
        }
        Minecraft.getInstance().setScreen(new ImportantPickupScreen(item));
        sound(ModSounds.HANGMAN_KEY_1.value());
    }

    private static void sound(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1, 0.9F));
    }

    private float frame() {
        return (Util.getMillis() - start) * 60 / 1000F;
    }

    /** For tests: whether it is still on. */
    public static boolean onForTests() {
        return Minecraft.getInstance().screen instanceof ImportantPickupScreen;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void tick() {
        float frame = frame();
        if (!secondSound && frame >= REVEAL_END) {
            secondSound = true;
            sound(ModSounds.HANGMAN_KEY_2.value());
        }
        if (frame >= MESSAGE_AT) {
            onClose();
            OmoriMessageBox.show(Component.translatable(KEY + "pocket.got", item.displayName())
                    .append("\n").append(Component.translatable(KEY + "important.got")));
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float frame = frame();
        if (frame < BLACK_AT) {
            graphics.fill(0, 0, width, height, alpha(frame / BLACK_AT));
        } else if (frame >= RETURN_START) {
            graphics.fill(0, 0, width, height, alpha(1 - (frame - RETURN_START) / (RETURN_END - RETURN_START)));
        } else {
            graphics.fill(0, 0, width, height, 0xFF000000);
            float shown = frame < REVEAL_START || frame >= HIDE_END ? 0 : frame < REVEAL_END ? (frame - REVEAL_START) / (REVEAL_END - REVEAL_START)
                    : frame < HIDE_START ? 1 : 1 - (frame - HIDE_START) / (HIDE_END - HIDE_START);
            if (shown > 0) {
                drawItem(graphics, shown);
            }
        }
    }

    /** It, in the middle of OMORI's 640 x 480 screen: its 32 px picture at twice its size. */
    private void drawItem(GuiGraphics graphics, float alpha) {
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / 640, height * guiScale / 480);
        float unit = (float) ((fit >= 1 ? Math.floor(fit) : fit) / guiScale) * 2;
        int frames = ImportantItemRenderer.frames(texture), frame = ImportantItemRenderer.frame(texture);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, alpha);
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2F - 16 * unit, height / 2F - 16 * unit, 0);
        graphics.pose().scale(unit, unit, 1);
        graphics.blit(texture, 0, 0, 0, frame * 32, 32, 32, 32, 32 * frames);
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
    }

    private static int alpha(float amount) {
        return Math.round(Mth.clamp(amount, 0, 1) * 255) << 24;
    }
}
