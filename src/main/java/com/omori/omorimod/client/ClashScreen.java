package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The clash of OMORI's knife and STRANGER's shears (stranger/StrangerDuel; the user, 2026-12-27): a bar, its white side
 * OMORI's (its knife) and its black one STRANGER's (the GARDEN SHEARS), the two crossed and trembling where they meet,
 * throwing sparks; under it A, S and D, the one to press next lit, pressed in order again and again. The two fight behind it.
 */
final class ClashScreen extends Screen {

    /** A spark off where the blades meet: where, its way (a second), how long it has left (seconds). */
    private static final class Spark {
        float x, y, vx, vy, left;
        int colour;
    }

    private static final ResourceLocation SHEARS = OmoriSprites.rl("textures/item/garden_shears.png");
    /** Where each picture's point is once turned flat (of its width from its middle; client/ClashScreen's turns). */
    private static final float KNIFE_POINT = 0.49F, SHEARS_POINT = 0.53F, SHEARS_POINT_UP = 0.09F;
    private static final float KNIFE_TURN = 48, SHEARS_TURN = 47;
    private static final String KEYS = "ASD";

    private final List<Spark> sparks = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    private final Set<Integer> held = new HashSet<>();
    private float shown = 0.5F;
    private long last = System.nanoTime();
    private int lastPresses = -1;
    private float flash;

    ClashScreen() {
        super(Component.translatable("gui.omori.duel.clash"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    /** The two fighting behind it, not blurred nor darkened. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
    }

    @Override
    public boolean keyPressed(int code, int scan, int modifiers) {
        int which = code == GLFW.GLFW_KEY_A ? 0 : code == GLFW.GLFW_KEY_S ? 1 : code == GLFW.GLFW_KEY_D ? 2 : -1;
        // (Held down, a key counts once.)
        if (which >= 0 && held.add(code)) {
            StrangerDuelClient.press(which);
        }
        return true;
    }

    @Override
    public boolean keyReleased(int code, int scan, int modifiers) {
        held.remove(code);
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - last) / 1e9F);
        last = now;
        float time = now / 1e9F % 1000;
        float score = StrangerDuelClient.score();
        shown += (score - shown) * (1 - (float) Math.exp(-dt * 14));
        int w = width, h = height;
        int wide = Math.min(280, Math.round(w * 0.6F)), x0 = (w - wide) / 2, x1 = x0 + wide;
        int y = Math.round(h * 0.735F);
        float since = StrangerDuelClient.sinceMark(partial);
        int mark = StrangerDuelClient.mark();
        int presses = StrangerDuelClient.presses();
        boolean fresh = mark != 0 && presses != lastPresses;
        if (fresh) {
            lastPresses = presses;
            flash = 1;
            sound(mark > 0);
        }
        flash = Math.max(0, flash - dt * 4);

        // The caption over the bar.
        Component caption = OmoriMenuScreen.text(Component.translatable("gui.omori.duel.clash"));
        graphics.drawString(font, caption, (w - font.width(caption)) / 2, y - 24, 0xFFFFFFFF, true);

        // The bar: framed; OMORI's share white, STRANGER's black.
        int bx = x0 + Math.round(wide * shown);
        graphics.fill(x0 - 8, y - 10, x1 + 8, y + 10, 0x9040404C);
        graphics.fill(x0 - 3, y - 8, x1 + 3, y + 8, 0xFF000000);
        graphics.fill(x0 - 2, y - 7, x1 + 2, y + 7, 0xFFFFFFFF);
        graphics.fill(x0, y - 5, x1, y + 5, 0xFF000000);
        graphics.fill(x0, y - 5, bx, y + 5, 0xFFFFFFFF);
        graphics.fill(bx - 1, y - 6, bx + 1, y + 6, 0xFFFFE070);

        // The knife and the shears, crossed where they meet, trembling.
        float size = 46, shake = 1.2F + flash * 1.6F;
        float jx = Mth.sin(time * 61) * shake, jy = Mth.cos(time * 47) * shake, jr = Mth.sin(time * 53) * 3;
        Minecraft mc = Minecraft.getInstance();
        KnifeKind kind = mc.player == null ? KnifeKind.SHINY : KnifeRules.kind(mc.player);
        ResourceLocation knife = OmoriSprites.rl("textures/item/" + kind.id() + "_hand.png");
        icon(graphics, knife, bx + 4 - KNIFE_POINT * size + jx, y + jy, size, KNIFE_TURN + jr);
        icon(graphics, SHEARS, bx - 4 + SHEARS_POINT * size - jx, y + SHEARS_POINT_UP * size - jy, size, SHEARS_TURN - jr);

        sparks(graphics, dt, bx, y, fresh && mark > 0 ? 14 : 0);

        // The keys: the next one lit; a right press green, a wrong one red and shaking.
        int next = StrangerDuelClient.nextKey();
        float wrong = mark < 0 && since < 6 ? 1 - since / 6 : 0;
        int keysY = Math.round(h * 0.845F);
        for (int i = 0; i < 3; i++) {
            boolean lit = i == next;
            boolean done = mark > 0 && since < 4 && i == (next + 2) % 3;
            float cx = w / 2F + (i - 1) * 30 + Mth.sin(since * 4 + i) * 3 * wrong;
            float grow = lit ? 1.18F + 0.05F * Mth.sin(time * 12) : 1;
            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate(cx, keysY, 0);
            pose.scale(grow, grow, 1);
            int edge = lit ? wrong > 0 ? 0xFFFF4040 : 0xFFFFE070 : done ? 0xFF8CE86A : 0xFFFFFFFF;
            int fill = lit ? wrong > 0 ? 0xFF7A0C0C : 0xFFFFFFFF : done ? 0xFF2C7A18 : 0xFF000000;
            graphics.fill(-11, -11, 11, 11, edge);
            graphics.fill(-9, -9, 9, 9, fill);
            Component letter = OmoriMenuScreen.text(Component.literal(String.valueOf(KEYS.charAt(i))));
            pose.scale(1.5F, 1.5F, 1);
            graphics.drawString(font, letter, -font.width(letter) / 2, -4, lit && wrong <= 0 ? 0xFF000000 : lit || done ? 0xFFFFFFFF : 0xFF9A9A9A, false);
            pose.popPose();
        }
    }

    /** A picture of {@code size} about ({@code x}, {@code y}), turned {@code turn} degrees clockwise. */
    private static void icon(GuiGraphics graphics, ResourceLocation picture, float x, float y, float size, float turn) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(turn));
        pose.scale(size / 108F, size / 108F, 1);
        RenderSystem.enableBlend();
        graphics.blit(picture, -54, -54, 0, 0, 108, 108, 108, 108);
        RenderSystem.disableBlend();
        pose.popPose();
    }

    /** Sparks off where they meet: a few each moment, a burst as a right key lands. */
    private void sparks(GuiGraphics graphics, float dt, int x, int y, int burst) {
        int many = burst + (random.nextFloat() < dt * 45 ? 1 : 0) + (random.nextFloat() < dt * 30 ? 1 : 0);
        for (int i = 0; i < many; i++) {
            Spark spark = new Spark();
            double angle = random.nextDouble() * Math.PI * 2;
            float fast = 40 + random.nextFloat() * (burst > 0 ? 130 : 70);
            spark.x = x + random.nextFloat() * 2 - 1;
            spark.y = y + random.nextFloat() * 2 - 1;
            spark.vx = (float) Math.cos(angle) * fast;
            spark.vy = (float) Math.sin(angle) * fast - 30;
            spark.left = 0.18F + random.nextFloat() * 0.25F;
            spark.colour = switch (random.nextInt(3)) {
                case 0 -> 0xFFFFFFFF;
                case 1 -> 0xFFFFE070;
                default -> 0xFFFF9A30;
            };
            sparks.add(spark);
        }
        sparks.removeIf(spark -> (spark.left -= dt) <= 0);
        for (Spark spark : sparks) {
            spark.vy += 220 * dt;
            spark.x += spark.vx * dt;
            spark.y += spark.vy * dt;
            int px = Math.round(spark.x), py = Math.round(spark.y);
            graphics.fill(px, py, px + 2, py + 2, spark.colour);
            graphics.fill(Math.round(spark.x - spark.vx * 0.02F), Math.round(spark.y - spark.vy * 0.02F), px + 1, py + 1, spark.colour & 0x80FFFFFF);
        }
    }

    private static void sound(boolean right) {
        Minecraft.getInstance().getSoundManager().play(right
                ? SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_CRIT, 1.8F, 0.35F)
                : SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F, 0.7F));
    }

    /** For tests: how many sparks fly now. */
    int sparksForTests() {
        return sparks.size();
    }
}
