package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.GazePayload;
import com.omori.omorimod.network.GazeResultPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stalker.GazeGame;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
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
 * player so as to be looked at, and W, A, S, D turn away): the screen darkens, OMORI's window opens on what OMORI sees,
 * and the eyes are kept off SOMETHING (stalker/GazeGame, drawn by GazePicture) for fifteen seconds. Held: a sound, and
 * SOMETHING is gone. Looked at too long: it rushes into the eyes, its face all over the screen, and the chase. Neither
 * Escape nor anything else leaves it; it waits while the game's window is not in front.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class GazeScreen extends Screen {

    private enum Phase {
        DARKENS, READY, PLAYS, WON, FELL
    }

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("dynamic/gaze"),
            FACE = OmoriSprites.rl("textures/chase/face.png");
    private static final int FACE_W = 472, FACE_H = 1490, FACE_EYE_X = 235, FACE_EYE_Y = 370;
    /** Ticks: the dark coming over, the window and "ready", the outro held, its rush into the eyes before the face. */
    private static final int DARKENS = 20, READY = 30, OUTRO = 30, FALLS = 9;

    @Nullable
    private static GazeScreen current;
    /** For tests: the keys held in place of the keyboard (across, down: -1, 0, 1 each), or null. */
    @Nullable
    private static int[] keysForTests;

    private final GazeGame game;
    private Phase phase = Phase.DARKENS;
    private int since;
    /** The keys held: up, left, down, right. */
    private final boolean[] keys = new boolean[4];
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
            current = new GazeScreen(payload.seed());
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
    }

    private void step(Minecraft mc) {
        KeyMapping[] bound = {mc.options.keyUp, mc.options.keyLeft, mc.options.keyDown, mc.options.keyRight};
        int[] arrows = {GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_RIGHT};
        for (int k = 0; k < 4; k++) {
            keys[k] = held(mc, bound[k], arrows[k]);
        }
        if (keysForTests != null) {
            keys[0] = keysForTests[1] < 0;
            keys[1] = keysForTests[0] < 0;
            keys[2] = keysForTests[1] > 0;
            keys[3] = keysForTests[0] > 0;
        }
        lastX = game.x;
        lastY = game.y;
        lastSx = game.sx;
        lastSy = game.sy;
        since++;
        switch (phase) {
            case DARKENS -> next(since >= DARKENS, Phase.READY);
            case READY -> next(since >= READY, Phase.PLAYS);
            case PLAYS -> {
                if (keysForTests == null && !mc.isWindowActive()) {
                    return;
                }
                game.step((keys[3] ? 1 : 0) - (keys[1] ? 1 : 0), (keys[2] ? 1 : 0) - (keys[0] ? 1 : 0));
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

    private static boolean held(Minecraft mc, KeyMapping key, int arrow) {
        long window = mc.getWindow().getWindow();
        InputConstants.Key bound = key.getKey();
        return bound.getType() == InputConstants.Type.KEYSYM && bound.getValue() > 0
                && InputConstants.isKeyDown(window, bound.getValue()) || InputConstants.isKeyDown(window, arrow);
    }

    private static void sound(String name, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SomethingArt.event(name), pitch, volume));
    }

    // ---------------------------------------------------------------- its picture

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
        float dark = phase == Phase.DARKENS ? (since + partial) / DARKENS
                : phase == Phase.WON ? 1 - Math.max(0, since + partial - OUTRO + 10) / 10 : 1;
        graphics.fill(0, 0, width, height, Math.round(Mth.clamp(dark, 0, 1) * 0.93F * 255) << 24);
        if (phase == Phase.FELL && since >= FALLS) {
            screamer(graphics, since - FALLS + partial);
            return;
        }
        if (phase == Phase.DARKENS || phase == Phase.WON && since > OUTRO - 6) {
            return;
        }
        upload(partial);
        // (Its pixels square and whole: so many of the window's to one of its own.)
        var window = Minecraft.getInstance().getWindow();
        int whole = Math.max(1, Math.min(window.getWidth() / GazePicture.W, window.getHeight() / GazePicture.H));
        float scale = (float) (whole / window.getGuiScale());
        graphics.pose().pushPose();
        graphics.pose().translate((width - GazePicture.W * scale) / 2, (height - GazePicture.H * scale) / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        graphics.blit(TEXTURE, 0, 0, 0, 0, GazePicture.W, GazePicture.H, GazePicture.W, GazePicture.H);
        boolean open = phase != Phase.READY || since >= 6;
        if (open) {
            words(graphics);
        }
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    private void words(GuiGraphics graphics) {
        var mc = Minecraft.getInstance();
        centred(graphics, title, GazePicture.W / 2, 8, 0xFFFFFFFF);
        KeyMapping[] bound = {mc.options.keyUp, mc.options.keyLeft, mc.options.keyDown, mc.options.keyRight};
        for (int k = 0; k < 4; k++) {
            centred(graphics, bound[k].getTranslatedKeyMessage(), GazePicture.KEYS[k][0] + 6, GazePicture.KEYS[k][1] + 6,
                    keys[k] ? 0xFF000000 : 0xFFFFFFFF);
        }
        if (phase == Phase.READY) {
            centred(graphics, Component.translatable("screen." + OmoriMod.MOD_ID + ".gaze.ready"), GazePicture.W / 2, 97, 0xFFFFFFFF);
        } else if (phase == Phase.WON) {
            centred(graphics, Component.translatable("screen." + OmoriMod.MOD_ID + ".gaze.won"), GazePicture.W / 2, 97, 0xFFFFFFFF);
        }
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

    private void upload(float partial) {
        if (picture == null) {
            picture = new GazePicture(read("textures/entity/something_stalker.png"), SomethingArt.FORMING, strip("chase_floor"),
                    strip("chase_wall"));
        }
        if (texture == null) {
            texture = new DynamicTexture(GazePicture.W, GazePicture.H, true);
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
        }
        GazePicture.Now now = new GazePicture.Now();
        float between = phase == Phase.PLAYS ? partial : 1;
        now.x = Mth.lerp(between, lastX, game.x);
        now.y = Mth.lerp(between, lastY, game.y);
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
        System.arraycopy(keys, 0, now.keys, 0, 4);
        int[] px = picture.draw(now);
        NativeImage image = texture.getPixels();
        for (int y = 0; y < GazePicture.H; y++) {
            for (int x = 0; x < GazePicture.W; x++) {
                image.setPixelRGBA(x, y, swapped(px[y * GazePicture.W + x]));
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

    public static void keysForTests(@Nullable int[] held) {
        keysForTests = held;
    }
}
