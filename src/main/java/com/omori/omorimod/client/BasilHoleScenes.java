package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.headspace.BasilHole;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

/**
 * At the edge of the hole in BASIL's house (headspace/BasilHole, beat "basil_hole"): OMORI's eyes over it, looking down;
 * "It's a long way down... Do you want to jump?" (OMORI's words, map 434's event HOLE). NO: a step back. YES: the dark,
 * and OMORI falling in it (its own figure, face down and turning slowly, the dark rushing up past it), then BLACK SPACE.
 */
public final class BasilHoleScenes extends SceneScreen {

    /** Frames (60 a second): the eyes going over the edge; the question's pause; the dark coming; the fall. */
    private static final int LOOKING = 80, PAUSE = 30, DARK = 90, FALL = 540;
    /** How long ago the fall's figure began (frames; -1: not falling). */
    private float fallen = -1;
    private static boolean drawing;

    /** Whether its falling figure is being drawn now: nothing of the world's with it (its name, its emotion's aura). */
    static boolean drawing() {
        return drawing;
    }

    private BasilHoleScenes() {
        super(Scene.STORY, false);
    }

    @Nullable
    static SceneScreen forBeat(String beat) {
        if (!BasilHole.BEAT.equals(beat)) {
            return null;
        }
        BasilHoleScenes screen = new BasilHoleScenes();
        screen.beat = beat;
        screen.hole();
        return screen;
    }

    private void hole() {
        Vec3[] at = new Vec3[4];
        then(call(() -> {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null) return;
            Vec3 hole = BasilHole.nearest(player.getX(), player.getZ());
            Vec3 into = hole.subtract(player.position()).multiply(1, 0, 1);
            into = into.lengthSqr() < 1e-4 ? new Vec3(0, 0, -1) : into.normalize();
            // (From a hair before OMORI's eyes: from its eyes themselves, its own head is seen from inside.)
            Vec3 eyes = player.getEyePosition().add(player.getLookAngle().scale(0.35));
            // (At the edge: the floor under its feet at the bottom of the picture, the far side's boards at the top.)
            Vec3 over = hole.subtract(into.scale(0.45)).add(0, 1.5, 0), down = hole.add(into.scale(1.4)).add(0, -0.65, 0);
            at[0] = eyes;
            at[1] = over;
            at[2] = down;
            at[3] = into;
            ForestStoryClient.cinematic(eyes, null, over, eyes.add(player.getLookAngle()), down, LOOKING * 1000L / 60);
        }), wait(LOOKING + 20));
        Component question = storyLine("basil_hole.ask");
        int dots = question.getString().indexOf("...");
        then(pausing(question, dots < 0 ? 0 : dots + 3, PAUSE, List.of(line("yes"), line("no")), 1, choice -> {
            if (choice == 0) {
                now(fade(1, DARK), call(() -> BasilHoleClient.fall(true)), this::fall,
                        send(SceneActionPayload.Action.BASIL_FALLEN), wait(60));
            } else {
                now(call(() -> {
                    Vec3 from = ForestStoryClient.cameraNow();
                    LocalPlayer player = Minecraft.getInstance().player;
                    if (from != null && at[0] != null && player != null) {
                        ForestStoryClient.cinematic(from, null, at[0], at[2], at[0].add(player.getLookAngle()), 700);
                    }
                }), wait(44), call(() -> {
                    ForestStoryClient.endCinematic();
                    if (at[3] != null) {
                        BasilHoleClient.stepBack(at[3].scale(-1));
                    }
                }));
            }
        }));
    }

    private boolean fall(float frames) {
        fallen = frames;
        if (frames >= FALL) {
            fallen = -1;
            BasilHoleClient.fall(false);
            return true;
        }
        return false;
    }

    @Override
    void putBack() {
        BasilHoleClient.fall(false);
    }

    /** For tests: how far into its fall (frames), -1 not falling. */
    public float fallingForTests() {
        return fallen;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // (SOMETHING's fear on it still, under the box: its eyes closing in round the hole.)
        if (fallen < 0) {
            SomethingStalkerClient.render(graphics, Minecraft.getInstance().getTimer());
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (fallen >= 0) {
            drawFall(graphics, fallen);
        }
    }

    private void drawFall(GuiGraphics graphics, float f) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.fill(0, 0, width, height, 0xFF000000);
        // How much of it shows: out of the dark, and into it again at its end.
        float show = Math.min(Mth.clamp(f / 60, 0, 1), Mth.clamp((FALL - f) / 80, 0, 1));
        streaks(graphics, f, show, false);
        figure(graphics, f, show);
        graphics.pose().translate(0, 0, 300);
        streaks(graphics, f, show, true);
        // (Over all of it, the dark: the figure has no see-through of its own.)
        if (show < 1) {
            graphics.fill(0, 0, width, height, Math.round((1 - show) * 255) << 24);
        }
        graphics.pose().popPose();
    }

    /** The dark going up past it: thin pale lines and bits of the floor's boards; a few before it, quicker and longer. */
    private void streaks(GuiGraphics graphics, float f, float show, boolean before) {
        Random r = new Random(before ? 91 : 7);
        RenderSystem.enableBlend();
        int lines = before ? 10 : 70;
        float quicker = 1 + Mth.clamp(f / FALL, 0, 1);
        for (int i = 0; i < lines; i++) {
            float x = r.nextFloat() * width, speed = (before ? 9 : 2 + r.nextFloat() * 4) * height / 480F;
            int length = Math.round((before ? 60 : 10 + r.nextInt(30)) * height / 480F * quicker), alpha = Math.round(show * (before ? 70 : 30 + r.nextInt(90)));
            float span = height + length, y = span - (r.nextFloat() * span + f * speed * quicker) % span - length;
            if (alpha > 3) {
                graphics.fill((int) x, (int) y, (int) x + (before ? 2 : 1), (int) y + length, alpha << 24 | 0xD8CCD4);
            }
        }
        if (before) {
            return;
        }
        for (int i = 0; i < 16; i++) {
            float x = r.nextFloat() * width, speed = (0.8F + r.nextFloat()) * height / 480F, turn = r.nextFloat() * 6.28F + f * (r.nextFloat() - 0.5F) * 0.06F;
            float w = (10 + r.nextInt(26)) * height / 480F, h = w * 0.3F, span = height + 80, y = span - (r.nextFloat() * span + f * speed * quicker) % span - 40;
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotation(turn));
            graphics.fill(Math.round(-w / 2), Math.round(-h / 2), Math.round(w / 2), Math.round(h / 2), Math.round(show * 150) << 24 | 0x8A7480);
            graphics.pose().popPose();
        }
    }

    /**
     * OMORI, its own figure, falling face down as one looking down after it sees it: its back, turning slowly about itself,
     * smaller and smaller into the dark.
     */
    private void figure(GuiGraphics graphics, float f, float show) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || show <= 0) {
            return;
        }
        float t = Mth.clamp(f / FALL, 0, 1);
        float scale = height * Mth.lerp(t, 0.27F, 0.09F);
        float x = width / 2F, y = height * 0.5F;
        // (Upside down is the right way up here; the order is the last turn first: its back to us, leaning a little so its
        // bent knees and arms show, and the whole of it turning.)
        Quaternionf turn = new Quaternionf().rotateZ(Mth.PI + 2.4F + f / 55).rotateX(-0.45F).rotateY(Mth.PI);
        Vector3f middle = new Vector3f(0, player.getBbHeight() / 2, 0);
        Vector3f offset = turn.transform(new Vector3f(middle)).negate();
        float body = player.yBodyRot, bodyWas = player.yBodyRotO, yaw = player.getYRot(), pitch = player.getXRot(), head = player.yHeadRot, headWas = player.yHeadRotO;
        player.yBodyRot = player.yBodyRotO = 180;
        player.setYRot(180);
        player.setXRot(0);
        player.yHeadRot = player.yHeadRotO = 180;
        drawing = true;
        InventoryScreen.renderEntityInInventory(graphics, x, y, scale, offset, turn, null, player);
        graphics.flush();
        drawing = false;
        player.yBodyRot = body;
        player.yBodyRotO = bodyWas;
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yHeadRot = head;
        player.yHeadRotO = headWas;
    }
}
