package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.GazePayload;
import com.omori.omorimod.network.GazeResultPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stalker.GazeGame;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/**
 * SOMETHING's game on the screen (the user's, 2026-12-25: in place of the balance game, one where it moves before the
 * player so as to be looked at, turned away from with the mouse): the screen darkens, what OMORI sees opens over all of it,
 * and the eyes are kept off SOMETHING (stalker/GazeGame, drawn by GazePicture) for fifteen seconds. Held: a sound, and
 * SOMETHING is gone. Looked at too long: it rushes into the eyes, its face all over the screen, and the chase. Neither
 * Escape nor anything else leaves it; it waits while the game's window is not in front.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class GazeScreen extends Screen {

    private enum Phase {
        COVERS, DARKENS, READY, PLAYS, WON, FELL
    }

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("dynamic/gaze"),
            FACE = OmoriSprites.rl("textures/chase/face.png");
    private static final int FACE_W = 472, FACE_H = 1490, FACE_EYE_X = 235, FACE_EYE_Y = 370;
    /** Ticks: all dark, the window and "ready", the outro held, its rush into the eyes before the face. */
    private static final int DARKENS = 6, READY = 30, OUTRO = 30, FALLS = 9;

    @Nullable
    private static GazeScreen current;
    /** For tests: nothing of it drawn (for OMORI's body to be seen from outside). */
    private static boolean hiddenForTests;
    /** For tests: how the eyes are turned each tick in place of the mouse (across, down), or null. */
    @Nullable
    private static float[] mouseForTests;
    /** For tests: the game it plays (null: the server's), and who plays it (null: the mouse). */
    @Nullable
    private static Long seedForTests;
    @Nullable
    private static java.util.function.Function<GazeGame, float[]> playerForTests;
    /** For tests: where the mouse is said to be (window pixels), or null. */
    @Nullable
    private static double[] cursorForTests;

    private final GazeGame game;
    private Phase phase = Phase.COVERS;
    private int since;
    /** Where the mouse was at the last tick (window pixels), and how many of them make one of the picture's. */
    private double mouseX, mouseY;
    private int whole = 1;
    private GazeGame.Move shown = GazeGame.Move.COMES;
    /** Where the eyes and it were the tick before (drawn between the two). */
    private float lastX, lastY, lastSx, lastSy;
    @Nullable
    private GazePicture picture;
    @Nullable
    private DynamicTexture texture;

    private GazeScreen(long seed) {
        super(Component.translatable("screen." + OmoriMod.MOD_ID + ".gaze.title"));
        game = new GazeGame(seed);
        lastSx = game.sx;
        lastSy = game.sy;
    }

    /** (The payload's handler.) */
    public static void told(GazePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.start()) {
            drop();
            current = new GazeScreen(seedForTests != null ? seedForTests : payload.seed());
            mc.setScreen(current);
        } else if (current != null && current.phase != Phase.WON) {
            drop();
        }
    }

    private static void drop() {
        GazeScreen screen = current;
        current = null;
        if (screen == null) {
            return;
        }
        if (Minecraft.getInstance().screen == screen) {
            Minecraft.getInstance().setScreen(null);
        }
        if (screen.texture != null) {
            Minecraft.getInstance().getTextureManager().release(TEXTURE);
            screen.texture = null;
        }
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        GazeScreen screen = current;
        Minecraft mc = Minecraft.getInstance();
        if (screen == null) {
            return;
        }
        if (mc.level == null || mc.player == null || !mc.player.isAlive() || SomethingChaseClient.active()) {
            drop();
            return;
        }
        if (mc.screen == null) {
            mc.setScreen(screen);
        }
        screen.step(mc);
        screen.mouseSeen(mc);
    }

    private void step(Minecraft mc) {
        lastX = game.x;
        lastY = game.y;
        lastSx = game.sx;
        lastSy = game.sy;
        since++;
        switch (phase) {
            // (OMORI down on the floor, covering its eyes: client/SomethingPoseClient; the game once that is all dark.)
            case COVERS -> next(since >= GazeMotion.COVERED, Phase.DARKENS);
            case DARKENS -> next(since >= DARKENS, Phase.READY);
            case READY -> next(since >= READY, Phase.PLAYS);
            case PLAYS -> {
                if (mouseForTests == null && cursorForTests == null && playerForTests == null && !mc.isWindowActive()) {
                    mouseSeen(mc);
                    return;
                }
                float[] turn = playerForTests != null ? playerForTests.apply(game) : mouseForTests != null ? mouseForTests : turned(mc);
                game.step(turn[0], turn[1]);
                if (game.move != shown) {
                    shown = game.move;
                    moved(mc);
                }
                if (game.lost) {
                    PacketDistributor.sendToServer(new GazeResultPayload(false));
                    next(true, Phase.FELL);
                } else if (game.won()) {
                    PacketDistributor.sendToServer(new GazeResultPayload(true));
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.NEIGHBORS_SOMETHING_DISAPPEARS.get(), 1, 1));
                    next(true, Phase.WON);
                }
            }
            case WON -> {
                if (since >= OUTRO) {
                    drop();
                }
            }
            case FELL -> {
                if (since == FALLS) {
                    // Its scream, right at OMORI.
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.WHITE_SPACE_CHASE_CUT.get(), 1, 1));
                    sound("something.se.ba_something_bite", 1.2F, 1);
                    sound("abyss.se_evil9", 1, 1);
                    CameraShake.shake(900, 80, 3, true);
                }
                // (The chase takes over; this only if it never does.)
                if (since > 100) {
                    drop();
                }
            }
        }
    }

    /** How far the mouse has turned the eyes since the last tick (the picture's pixels). */
    private float[] turned(Minecraft mc) {
        double[] at = cursor(mc);
        float across = (float) (at[0] - mouseX) / whole, down = (float) (at[1] - mouseY) / whole;
        return new float[] {across, mc.options.invertYMouse().get() ? -down : down};
    }

    private void mouseSeen(Minecraft mc) {
        double[] at = cursor(mc);
        mouseX = at[0];
        mouseY = at[1];
    }

    /** Where the mouse is (window pixels; hidden, it goes on for ever). */
    private static double[] cursor(Minecraft mc) {
        if (cursorForTests != null) {
            return cursorForTests.clone();
        }
        double[] x = new double[1], y = new double[1];
        GLFW.glfwGetCursorPos(mc.getWindow().getWindow(), x, y);
        return new double[] {x[0], y[0]};
    }

    private void next(boolean when, Phase to) {
        if (when) {
            phase = to;
            since = 0;
        }
    }

    /** It does something else: the sound of it (the ones it makes out in the world). */
    private void moved(Minecraft mc) {
        switch (game.move) {
            case WINDS -> sound("abyss.se_evil9", 1.4F, 0.35F);
            case LUNGES -> {
                sound("something.se.ba_something_engulf", 1.3F, 0.7F);
                CameraShake.shake(200, 40, 0.8F, true);
            }
            case GOES -> mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.NEIGHBORS_SOMETHING_DISAPPEARS.get(), 1.4F, 0.35F));
            case COMES -> mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.DEFEAT_SOMETHING.get(), 1.3F, 0.4F));
            default -> {
            }
        }
    }

    private static void sound(String name, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SomethingArt.event(name), pitch, volume));
    }

    // ---------------------------------------------------------------- its picture

    /** The mouse, hidden and free to go on for ever, as in the world. */
    @Override
    protected void init() {
        GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
        mouseSeen(minecraft);
    }

    @Override
    public void removed() {
        // (Back in the world the game takes it again by itself; on another screen it must be there.)
        GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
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
    public boolean keyPressed(int key, int scan, int modifiers) {
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        // (Only its own dark: no blur, no menu behind.)
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        if (hiddenForTests) {
            return;
        }
        float dark = phase == Phase.COVERS ? GazeMotion.dark(since + partial)
                : phase == Phase.WON ? 1 - Math.max(0, since + partial - OUTRO + 10) / 10 : 1;
        graphics.fill(0, 0, width, height, Math.round(Mth.clamp(dark, 0, 1) * 255) << 24);
        if (phase == Phase.FELL && since >= FALLS) {
            screamer(graphics, since - FALLS + partial);
            return;
        }
        if (phase == Phase.COVERS || phase == Phase.DARKENS || phase == Phase.WON && since > OUTRO - 6) {
            return;
        }
        // (Its pixels square and whole, the canvas as big as fills the window: so many of the window's to one of its own.)
        var window = Minecraft.getInstance().getWindow();
        whole = Math.max(1, Math.min(Math.round(window.getHeight() / (float) GazePicture.USUAL_H), window.getWidth() / GazePicture.LEAST_W));
        int wide = Mth.positiveCeilDiv(window.getWidth(), whole), high = Mth.positiveCeilDiv(window.getHeight(), whole);
        upload(partial, wide, high);
        float scale = (float) (whole / window.getGuiScale());
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        graphics.blit(TEXTURE, 0, 0, 0, 0, wide, high, wide, high);
        if (phase != Phase.READY || since >= 6) {
            words(graphics, wide, high);
        }
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    private void words(GuiGraphics graphics, int wide, int high) {
        centred(graphics, title, wide / 2, 13, 0xFFFFFFFF);
        Component said = said();
        if (said != null) {
            centred(graphics, said, wide / 2, high - 38, 0xFFFFFFFF);
        }
    }

    /** What is said over the foot now, or null. */
    @Nullable
    private Component said() {
        String what = phase == Phase.READY && since >= 6 ? "ready" : phase == Phase.WON ? "won" : null;
        return what == null ? null : Component.translatable("screen." + OmoriMod.MOD_ID + ".gaze." + what);
    }

    private void centred(GuiGraphics graphics, Component text, int x, int y, int colour) {
        graphics.drawString(font, text, x - font.width(text) / 2, y - 4, colour, false);
    }

    /** Its face all over the screen, coming on. */
    private void screamer(GuiGraphics graphics, float c) {
        if (c < 2) {
            graphics.fill(0, 0, width, height, 0xFFFFFFFF);
            return;
        }
        graphics.fill(0, 0, width, height, 0xFF000000);
        float k = Mth.clamp((c - 2) / 24F, 0, 1);
        float scale = height / (float) FACE_H * Mth.lerp(k * k * k, 2.3F, 10F), shake = height * (0.012F + 0.035F * k);
        long ms = Util.getMillis();
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2F + shake * Mth.sin(ms / 9F), height / 2F + shake * Mth.cos(ms / 7F), 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.blit(FACE, -FACE_EYE_X, -FACE_EYE_Y, 0, 0, FACE_W, FACE_H, FACE_W, FACE_H);
        graphics.pose().popPose();
    }

    private void upload(float partial, int wide, int high) {
        if (picture == null) {
            picture = new GazePicture(read("textures/entity/something_stalker.png"), SomethingArt.FORMING, strip("chase_floor"),
                    strip("chase_wall"));
        }
        if (texture != null && (texture.getPixels().getWidth() != wide || texture.getPixels().getHeight() != high)) {
            // (The window changed size.)
            Minecraft.getInstance().getTextureManager().release(TEXTURE);
            texture = null;
        }
        if (texture == null) {
            texture = new DynamicTexture(wide, high, true);
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
        }
        GazePicture.Now now = new GazePicture.Now();
        now.w = wide;
        now.h = high;
        Component said = said();
        now.message = said == null ? 0 : font.width(said) / 2;
        float between = phase == Phase.PLAYS ? partial : 1;
        now.x = Mth.lerp(between, lastX, game.x);
        now.y = Mth.lerp(between, lastY, game.y);
        if (phase == Phase.PLAYS && mouseForTests == null && playerForTests == null && Minecraft.getInstance().isWindowActive()) {
            // (The eyes follow the mouse at once, every frame, as the next tick will have them.)
            float[] turn = turned(Minecraft.getInstance());
            float share = GazeGame.share(turn[0], turn[1]);
            now.x = Mth.clamp(game.x + turn[0] * share, -GazeGame.RANGE_X, GazeGame.RANGE_X);
            now.y = Mth.clamp(game.y + turn[1] * share, -GazeGame.RANGE_Y, GazeGame.RANGE_Y);
        }
        now.sx = Mth.lerp(between, lastSx, game.sx);
        now.sy = Mth.lerp(between, lastSy, game.sy);
        now.look = game.look;
        now.seen = phase == Phase.PLAYS && game.seen;
        now.left = 1 - game.t / (float) GazeGame.TICKS;
        now.step = (int) (Util.getMillis() / 170);
        now.open = phase == Phase.READY ? (since + partial) / 6 : 1;
        int last = SomethingArt.FORMING.length - 1;
        if (phase == Phase.WON) {
            // Before the eyes (wherever it was): it comes apart.
            float come = Mth.clamp((since + partial) / 6, 0, 1);
            now.sx = Mth.lerp(come, now.sx, now.x + Mth.clamp(now.sx - now.x, -60, 60));
            now.sy = Mth.lerp(come, now.sy, now.y + Mth.clamp(now.sy - now.y, -8, 8));
            if (since > 8) {
                now.forming = Math.max(0, last - (int) (since - 8 + partial));
            }
        } else if (phase == Phase.FELL) {
            now.rush = (since + partial) / FALLS;
        } else if (game.move == GazeGame.Move.GOES) {
            now.forming = Math.max(0, last - Math.round(game.since / (float) GazeGame.GOES * last));
        } else if (game.move == GazeGame.Move.COMES) {
            now.forming = Math.min(last, Math.round(game.since / (float) GazeGame.COMES * last));
        }
        now.winds = phase == Phase.PLAYS && game.move == GazeGame.Move.WINDS;
        if (now.winds) {
            now.step = game.since;
        }
        int[] px = picture.draw(now);
        NativeImage image = texture.getPixels();
        for (int y = 0; y < high; y++) {
            for (int x = 0; x < wide; x++) {
                image.setPixelRGBA(x, y, swapped(px[y * wide + x]));
            }
        }
        texture.upload();
    }

    /** ARGB and ABGR, the one for the other. */
    private static int swapped(int c) {
        return c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF;
    }

    /** The corridor's four tiles of a kind, side by side. */
    private static GazePicture.Image strip(String name) {
        int[] strip = new int[64 * 16];
        for (int i = 0; i < 4; i++) {
            GazePicture.Image tile = read("textures/block/" + name + "_" + i + ".png");
            for (int y = 0; y < 16; y++) {
                System.arraycopy(tile.px(), y * 16, strip, y * 64 + i * 16, 16);
            }
        }
        return new GazePicture.Image(64, 16, strip);
    }

    private static GazePicture.Image read(String path) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(OmoriSprites.rl(path));
             NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth(), h = image.getHeight();
            int[] px = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    px[y * w + x] = swapped(image.getPixelRGBA(x, y));
                }
            }
            return new GazePicture.Image(w, h, px);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---------------------------------------------------------------- for tests

    public static boolean activeForTests() {
        return current != null;
    }

    @Nullable
    public static String phaseForTests() {
        return current == null ? null : current.phase.name();
    }

    @Nullable
    public static GazeGame gameForTests() {
        return current == null ? null : current.game;
    }

    public static void cursorForTests(@Nullable double[] at) {
        cursorForTests = at;
    }

    public static void seedForTests(@Nullable Long seed) {
        seedForTests = seed;
    }

    public static void playerForTests(@Nullable java.util.function.Function<GazeGame, float[]> player) {
        playerForTests = player;
    }

    public static void hiddenForTests(boolean hidden) {
        hiddenForTests = hidden;
    }

    public static void mouseForTests(@Nullable float[] turn) {
        mouseForTests = turn;
    }
}
