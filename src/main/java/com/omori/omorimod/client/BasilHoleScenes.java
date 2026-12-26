package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.headspace.BasilHole;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * At the edge of the hole in BASIL's house (headspace/BasilHole, beat "basil_hole"): OMORI's eyes over it, looking down;
 * "It's a long way down... Do you want to jump?" (OMORI's words, map 434's event HOLE). NO: a step back. YES: the dark,
 * and OMORI falling in it as OMORI's own fall into BLACK SPACE goes (map 148, the user's video of it): the dark and a
 * hum; then OMORI, small in the middle, head first and turning a quarter at a time, its tune; after a while it goes
 * down out of the picture; the splash. Bits of the floor's boards fall with it (the user's). Then BLACK SPACE.
 */
public final class BasilHoleScenes extends SceneScreen {

    /** Frames (60 a second): the eyes going over the edge; the question's pause; the dark coming. */
    private static final int LOOKING = 80, PAUSE = 30, DARK = 60;
    /** The fall's, from the dark: OMORI shows; it starts down the picture; the splash; BLACK SPACE. */
    private static final int APPEAR = 378, DRIFT = APPEAR + 360, SPLASH = 1242, FALL = SPLASH + 240;
    /** Frames each of its four sides is shown (OMORI's spinning step), and how long its hum takes to die. */
    private static final int TURN = 24, HUM_DIES = 300;
    /** How long ago the fall's figure began (frames; -1: not falling). */
    private float fallen = -1;
    private static boolean drawing;
    /** The fall's sounds, in the order they were started. */
    private final List<String> heard = new ArrayList<>();
    private SomethingArt.Loop hum;
    private SimpleSoundInstance tune;
    private float hums;

    /** Whether its falling figure is being drawn now: nothing of the world's with it (its name, its emotion's aura). */
    public static boolean drawing() {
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
        hums = frames >= SPLASH ? 0 : Mth.clamp(1 - (frames - APPEAR) / HUM_DIES, 0, 1);
        if (hum == null && !heard.contains("hum")) {
            heard.add("hum");
            hum = new SomethingArt.Loop(ModSounds.BASIL_FALL_HUM.get(), () -> hums, () -> 1F);
            Minecraft.getInstance().getSoundManager().play(hum);
        }
        if (frames >= APPEAR && !heard.contains("tune")) {
            heard.add("tune");
            tune = SimpleSoundInstance.forUI(ModSounds.BASIL_FALL_TUNE.get(), 1, 1);
            Minecraft.getInstance().getSoundManager().play(tune);
        }
        if (frames >= SPLASH && !heard.contains("splash")) {
            heard.add("splash");
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.BASIL_FALL_SPLASH.get(), 1, 1));
        }
        if (frames >= FALL) {
            fallen = -1;
            BasilHoleClient.fall(false);
            return true;
        }
        return false;
    }

    @Override
    void putBack() {
        hums = 0;
        // (Its tune cut off only if the fall was broken off: at its end it dies away by itself in BLACK SPACE.)
        if (fallen >= 0 && tune != null) {
            Minecraft.getInstance().getSoundManager().stop(tune);
        }
        BasilHoleClient.fall(false);
    }

    /** For tests: how far into its fall (frames), -1 not falling. */
    public float fallingForTests() {
        return fallen;
    }

    /** For tests: which of the fall's sounds have been started. */
    public List<String> heardForTests() {
        return heard;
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
        if (f < SPLASH) {
            boards(graphics, f, Mth.clamp(f / 60, 0, 1));
            if (f >= APPEAR) {
                figure(graphics, f - APPEAR);
            }
        }
        graphics.pose().popPose();
    }

    /** Bits of the floor's boards falling with it, going up past it. */
    private void boards(GuiGraphics graphics, float f, float show) {
        Random r = new Random(7);
        RenderSystem.enableBlend();
        float quicker = 1 + Mth.clamp(f / FALL, 0, 1);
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
     * OMORI, its own figure, as small as in OMORI's picture, head first: its front, its left, its back, its right, one
     * after another; still in the middle, then down the picture till it is gone. {@code f}: frames since it showed.
     */
    private void figure(GuiGraphics graphics, float f) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        float scale = height * 0.052F;
        // (0.04 of the picture a second, as in the video.)
        float x = width / 2F, y = height * (0.42F + 0.0007F * Math.max(0, f - (DRIFT - APPEAR)));
        // (No turn upright: so it is upside down here.)
        Quaternionf turn = new Quaternionf().rotateY(-Mth.HALF_PI * ((int) (f / TURN) % 4));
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
        if (f < TURN) {
            // (Out of the dark: the figure has no see-through of its own.)
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 300);
            int half = Math.round(scale * 2);
            graphics.fill((int) x - half, (int) y - half, (int) x + half, (int) y + half, Math.round((1 - f / TURN) * 255) << 24);
            graphics.pose().popPose();
        }
        player.yBodyRot = body;
        player.yBodyRotO = bodyWas;
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yHeadRot = head;
        player.yHeadRotO = headWas;
    }
}
