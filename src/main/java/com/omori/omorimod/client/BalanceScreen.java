package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.BalancePayload;
import com.omori.omorimod.network.BalanceResultPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stalker.BalanceGame;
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
 * SOMETHING's balance game on the screen (the user's, 2026-12-25): the screen darkens, OMORI's window opens, and A and D
 * keep the circle on the board (stalker/BalanceGame, drawn by BalancePicture) for fifteen seconds. Held: a sound, and
 * SOMETHING is gone. Lost: its face all over the screen, and the chase. Neither Escape nor anything else leaves it; it
 * waits while the game's window is not in front.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BalanceScreen extends Screen {

    private enum Phase {
        DARKENS, READY, PLAYS, WON, FELL
    }

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("dynamic/balance"),
            FACE = OmoriSprites.rl("textures/chase/face.png");
    private static final int FACE_W = 472, FACE_H = 1490, FACE_EYE_X = 235, FACE_EYE_Y = 370;
    /** Ticks: the dark coming over, the window and "ready", the outro held, off the end before the face. */
    private static final int DARKENS = 20, READY = 30, OUTRO = 30, FALLS = 9;

    @Nullable
    private static BalanceScreen current;
    /** For tests: the key held in place of the keyboard (-1, 0, 1), or null. */
    @Nullable
    private static Integer keyForTests;

    private final BalanceGame game;
    private Phase phase = Phase.DARKENS;
    private int since, shownKnock;
    private boolean a, d;
    @Nullable
    private BalancePicture picture;
    @Nullable
    private DynamicTexture texture;

    private BalanceScreen(long seed) {
        super(Component.translatable("screen." + OmoriMod.MOD_ID + ".balance.title"));
        game = new BalanceGame(seed);
        shownKnock = game.knockedAt;
    }

    /** (The payload's handler.) */
    public static void told(BalancePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.start()) {
            drop();
            current = new BalanceScreen(payload.seed());
            mc.setScreen(current);
        } else if (current != null && current.phase != Phase.WON) {
            drop();
        }
    }

    private static void drop() {
        BalanceScreen screen = current;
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
        BalanceScreen screen = current;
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
        a = held(mc, mc.options.keyLeft, GLFW.GLFW_KEY_LEFT) || keyForTests != null && keyForTests < 0;
        d = held(mc, mc.options.keyRight, GLFW.GLFW_KEY_RIGHT) || keyForTests != null && keyForTests > 0;
        since++;
        switch (phase) {
            case DARKENS -> next(since >= DARKENS, Phase.READY);
            case READY -> next(since >= READY, Phase.PLAYS);
            case PLAYS -> {
                if (keyForTests == null && !mc.isWindowActive()) {
                    return;
                }
                game.step((d ? 1 : 0) - (a ? 1 : 0));
                if (game.knockedAt != shownKnock) {
                    shownKnock = game.knockedAt;
                    sound("something.se.gen_just_smash", 0.7F, 0.45F);
                    CameraShake.shake(200, 40, 0.8F, true);
                }
                if (game.fell) {
                    PacketDistributor.sendToServer(new BalanceResultPayload(false));
                    next(true, Phase.FELL);
                } else if (game.won()) {
                    PacketDistributor.sendToServer(new BalanceResultPayload(true));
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
        int whole = Math.max(1, Math.min(window.getWidth() / BalancePicture.W, window.getHeight() / BalancePicture.H));
        float scale = (float) (whole / window.getGuiScale());
        graphics.pose().pushPose();
        graphics.pose().translate((width - BalancePicture.W * scale) / 2, (height - BalancePicture.H * scale) / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        graphics.blit(TEXTURE, 0, 0, 0, 0, BalancePicture.W, BalancePicture.H, BalancePicture.W, BalancePicture.H);
        boolean open = phase != Phase.READY || since >= 6;
        if (open) {
            words(graphics);
        }
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    private void words(GuiGraphics graphics) {
        var mc = Minecraft.getInstance();
        centred(graphics, title, BalancePicture.W / 2, 13, 0xFFFFFFFF);
        centred(graphics, mc.options.keyLeft.getTranslatedKeyMessage(), 28, 123, a ? 0xFF000000 : 0xFFFFFFFF);
        centred(graphics, mc.options.keyRight.getTranslatedKeyMessage(), 212, 123, d ? 0xFF000000 : 0xFFFFFFFF);
        if (phase == Phase.READY) {
            centred(graphics, Component.translatable("screen." + OmoriMod.MOD_ID + ".balance.ready"), BalancePicture.W / 2, 105, 0xFFFFFFFF);
        } else if (phase == Phase.WON) {
            centred(graphics, Component.translatable("screen." + OmoriMod.MOD_ID + ".balance.won"), BalancePicture.W / 2, 105, 0xFFFFFFFF);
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
            picture = new BalancePicture(floor(), BalancePicture.eyeOf(read("textures/chase/eye.png"), 26));
        }
        if (texture == null) {
            texture = new DynamicTexture(BalancePicture.W, BalancePicture.H, true);
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
        }
        BalancePicture.Now now = new BalancePicture.Now();
        now.x = game.x;
        now.tilt = game.tilt;
        now.left = 1 - game.t / (float) BalanceGame.TICKS;
        now.falling = phase == Phase.FELL ? since + partial : -1;
        float knock = phase == Phase.PLAYS ? game.t - game.knockedAt : 100;
        now.knocked = knock < 8 ? game.knockWay : 0;
        now.shake = knock < 8 ? 1 - knock / 8 : 0;
        now.eye = phase == Phase.WON ? Math.max(0, 1 - (since + partial) / 14) : 1;
        now.open = phase == Phase.READY ? (since + partial) / 6 : 1;
        now.a = a;
        now.d = d;
        int[] px = picture.draw(now);
        NativeImage image = texture.getPixels();
        for (int y = 0; y < BalancePicture.H; y++) {
            for (int x = 0; x < BalancePicture.W; x++) {
                image.setPixelRGBA(x, y, swapped(px[y * BalancePicture.W + x]));
            }
        }
        texture.upload();
    }

    /** ARGB and ABGR, the one for the other. */
    private static int swapped(int c) {
        return c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF;
    }

    private static BalancePicture.Image floor() {
        int[] strip = new int[64 * 16];
        for (int i = 0; i < 4; i++) {
            BalancePicture.Image tile = read("textures/block/chase_floor_" + i + ".png");
            for (int y = 0; y < 16; y++) {
                System.arraycopy(tile.px(), y * 16, strip, y * 64 + i * 16, 16);
            }
        }
        return new BalancePicture.Image(64, 16, strip);
    }

    private static BalancePicture.Image read(String path) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(OmoriSprites.rl(path));
             NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth(), h = image.getHeight();
            int[] px = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    px[y * w + x] = swapped(image.getPixelRGBA(x, y));
                }
            }
            return new BalancePicture.Image(w, h, px);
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
    public static BalanceGame gameForTests() {
        return current == null ? null : current.game;
    }

    public static void keyForTests(@Nullable Integer key) {
        keyForTests = key;
    }
}
