package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.stranger.StrangerDuel;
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
 * <p>
 * Under half its HEART (2026-12-28), the third is on its back: the screen reddening at its edges and shaking as STRANGER
 * grows stronger, "I hate you" over it; the part of the bar OMORI can never take is not marked (the user's). Held 7
 * seconds: black, only OMORI's STAB into
 * where its eye was, the screen red for a moment, 143 critical; then what it says, read with a key or a click.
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
    private static final String LINES = "headspace." + com.omori.omorimod.OmoriMod.MOD_ID + ".story.stranger.duel.";
    /** What STRANGER says: in the third clash, then after OMORI's STAB (its head broken: its face too). */
    private static final Component[] SAYS = {Component.translatable(LINES + "hate"), Component.translatable(LINES + "broken.stop"),
            Component.translatable(LINES + "broken.tired")};

    private final List<Spark> sparks = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    private final Set<Integer> held = new HashSet<>();
    private float shown = 0.5F;
    private long last = System.nanoTime();
    private int lastPresses = -1;
    private float flash;
    /** Letters of its line typed (the box's), its sound every other one. */
    private int typed;
    private int typedFor = -1;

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
        if (StrangerDuelClient.phase() == StrangerDuelClient.Phase.FINALE) {
            if (code == GLFW.GLFW_KEY_SPACE || code == GLFW.GLFW_KEY_ENTER || code == GLFW.GLFW_KEY_KP_ENTER) {
                read();
            }
            return true;
        }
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (StrangerDuelClient.phase() == StrangerDuelClient.Phase.FINALE) {
            read();
        }
        return true;
    }

    /** Its line after the STAB: typed out at once if still coming; read, the next. */
    private void read() {
        int said = StrangerDuelClient.said();
        if (said <= 0) {
            return;
        }
        int length = SAYS[said].getString().length();
        if (typed < length) {
            typed = length;
        } else {
            StrangerDuelClient.readSaid();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - last) / 1e9F);
        last = now;
        float time = now / 1e9F % 1000;
        switch (StrangerDuelClient.phase()) {
            case CLASH -> clash(graphics, partial, dt, time);
            case LEAP -> {
                if (StrangerDuelClient.round() == 3) {
                    redden(graphics, 0.2F + 0.2F * Mth.clamp(StrangerDuelClient.since(partial) / StrangerDuel.TACKLE, 0, 1));
                }
                shown = 0.5F;
                sparks.clear();
            }
            case PLUNGE -> {
                float t = StrangerDuelClient.since(partial) - StrangerDuel.PLUNGE_AT;
                if (t >= 0) {
                    redden(graphics, Math.max(0, 0.9F - t / 20F));
                }
            }
            case FINALE -> finale(graphics, partial);
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- the clash

    private void clash(GuiGraphics graphics, float partial, float dt, float time) {
        float score = StrangerDuelClient.score();
        shown += (score - shown) * (1 - (float) Math.exp(-dt * 14));
        boolean pinned = StrangerDuelClient.round() == 3;
        float strength = pinned ? StrangerDuelClient.strength() : 0;
        if (pinned) {
            redden(graphics, 0.28F + 0.5F * strength + 0.06F * Mth.sin(time * (4 + 6 * strength)));
        }
        int w = width, h = height;
        int wide = Math.min(280, Math.round(w * 0.6F)), x0 = (w - wide) / 2, x1 = x0 + wide;
        int y = Math.round(h * 0.735F);
        float since = StrangerDuelClient.sinceMark(partial);
        int mark = StrangerDuelClient.mark();
        int presses = StrangerDuelClient.presses();
        if (presses < lastPresses) {
            lastPresses = -1;
        }
        boolean fresh = mark != 0 && presses != lastPresses;
        if (fresh) {
            lastPresses = presses;
            flash = 1;
            sound(mark > 0);
        }
        flash = Math.max(0, flash - dt * 4);
        PoseStack stack = graphics.pose();
        stack.pushPose();
        // (Its strength shaking the whole of it.)
        stack.translate(Mth.sin(time * 71) * 3.2F * strength, Mth.cos(time * 59) * 2.6F * strength, 0);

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
        float size = 46, shake = 1.2F + flash * 1.6F + 2.4F * strength;
        float jx = Mth.sin(time * 61) * shake, jy = Mth.cos(time * 47) * shake, jr = Mth.sin(time * 53) * 3;
        Minecraft mc = Minecraft.getInstance();
        KnifeKind kind = mc.player == null ? KnifeKind.SHINY : KnifeRules.kind(mc.player);
        ResourceLocation knife = OmoriSprites.rl("textures/item/" + kind.id() + "_hand.png");
        float grown = size * (1 + 0.45F * strength);
        icon(graphics, knife, bx + 4 - KNIFE_POINT * size + jx, y + jy, size, KNIFE_TURN + jr);
        icon(graphics, SHEARS, bx - 4 + SHEARS_POINT * grown - jx, y + SHEARS_POINT_UP * grown - jy, grown, SHEARS_TURN - jr);

        sparks(graphics, dt, bx, y, fresh && mark > 0 ? 14 : 0, strength);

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
        stack.popPose();
        if (StrangerDuelClient.said() == 0) {
            line(graphics, partial, true);
        }
    }

    // ---------------------------------------------------------------- after the third, held

    private void finale(GuiGraphics graphics, float partial) {
        float t = StrangerDuelClient.since(partial);
        if (t < StrangerDuel.BLACK_AT) {
            // (Its fury: the edges red, beating faster.)
            redden(graphics, 0.45F + 0.35F * Math.abs(Mth.sin(t * 0.6F)));
            return;
        }
        float leaving = (t - StrangerDuel.CLEAR_AT) / 7F;
        if (leaving < 1) {
            int alpha = Math.round(255 * Mth.clamp(1 - leaving, 0, 1));
            graphics.fill(0, 0, width, height, alpha << 24);
        }
        float x = StrangerDuelClient.stabX() * width, y = StrangerDuelClient.stabY() * height;
        if (t >= StrangerDuel.STAB_FROM && t < StrangerDuel.CLEAR_AT) {
            Minecraft mc = Minecraft.getInstance();
            KnifeKind kind = mc.player == null ? KnifeKind.SHINY : KnifeRules.kind(mc.player);
            RenderSystem.enableBlend();
            SkillAnimations.stabAt(graphics, kind, (long) ((t - StrangerDuel.STAB_FROM) * 50), x, y, Math.min(width * 0.62F, height * 1.5F));
        }
        float since = t - StrangerDuel.STRIKE_AT;
        if (since >= 0 && since < 1.6F) {
            graphics.fill(0, 0, width, height, 0xFFC00000);
        } else if (since >= 1.6F && t < StrangerDuel.CLEAR_AT) {
            // (Its number, popping up over the black, critical.)
            float pop = Math.min(1, (since - 1.6F) / 4F), bounce = 1 + 0.8F * (1 - pop) * (1 - pop);
            PoseStack pose = graphics.pose();
            pose.pushPose();
            float scale = Math.max(1, Math.round(height / 140F)) * 0.75F * bounce;
            pose.translate(x, Math.max(52, y - 26), 300);
            pose.scale(scale, scale, 1);
            RenderSystem.enableBlend();
            OmoriSprites.drawPopup(SpriteSink.gui(graphics), Popup.HP_CRITICAL, StrangerDuel.FINAL_DAMAGE, 0, 0);
            pose.popPose();
        }
        if (StrangerDuelClient.said() > 0) {
            line(graphics, partial, false);
        }
    }

    /** STRANGER's line in OMORI's box, typed out: small at the right over its clash, at the bottom after. */
    private void line(GuiGraphics graphics, float partial, boolean side) {
        int said = StrangerDuelClient.said();
        Component text = SAYS[said];
        if (typedFor != said) {
            typedFor = said;
            typed = 0;
        }
        float since = StrangerDuelClient.saidFor(partial);
        int length = text.getString().length();
        int now = Math.min(length, Math.max(typed, (int) ((since - 3) * (said == 0 ? 0.7F : 0.9F))));
        if (now > typed && now % 2 == 0) {
            OmoriMessageBox.letterSound();
        }
        typed = Math.max(typed, now);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);
        if (side) {
            OmoriMessageBox.toBoxSide(graphics);
        } else {
            OmoriMessageBox.toBox(graphics, true);
        }
        OmoriMessageBox.draw(graphics, Component.literal("STRANGER"), text, typed, Math.min(1, since / 4F));
        // (Its second line read only once it is nearly up: StrangerDuel.SECOND_LINE_LEAST.)
        if (!side && typed >= length && (said != 2 || since >= StrangerDuel.SECOND_LINE_LEAST + 2)) {
            // (Waiting to be read: a small arrow bobbing at its foot.)
            int ax = 580, ay = 84 + Math.round(3 * Mth.sin(since * 0.35F));
            for (int i = 0; i < 7; i++) {
                graphics.fill(ax - 7 + i, ay + i, ax + 7 - i, ay + i + 1, 0xFFFFFFFF);
            }
        }
        pose.popPose();
    }

    /** The screen's edges reddened, {@code much} (0 to 1). */
    private void redden(GuiGraphics graphics, float much) {
        much = Mth.clamp(much, 0, 1);
        int bands = 14;
        for (int i = 0; i < bands; i++) {
            float k = 1 - i / (float) bands;
            int alpha = Math.round(170 * much * k * k);
            int colour = alpha << 24 | 0x500000;
            int tall = Math.round(height * 0.022F), across = Math.round(width * 0.018F);
            int top = i * tall, side = i * across;
            graphics.fill(0, top, width, top + tall, colour);
            graphics.fill(0, height - top - tall, width, height - top, colour);
            graphics.fill(side, top + tall, side + across, height - top - tall, colour);
            graphics.fill(width - side - across, top + tall, width - side, height - top - tall, colour);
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

    /** Sparks off where they meet: a few each moment, a burst as a right key lands, more as its strength grows. */
    private void sparks(GuiGraphics graphics, float dt, int x, int y, int burst, float strength) {
        int many = burst + (random.nextFloat() < dt * (45 + 90 * strength) ? 1 : 0) + (random.nextFloat() < dt * 30 ? 1 : 0);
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
