package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * OMORI's arrival in WHITE SPACE, as OmoriSource map 999 plays it, at OMORI's 60 frames a second. Its pictures change
 * drawing like Custom Picture Controls does: each drawing {@code delay + 1} frames.
 * <ul>
 *     <li>The first time (its first page): the slides of the start of the game ("DON'T WORRY...", "EVERYTHING IS GOING
 *     TO BE OKAY...", "NO MATTER WHAT HAPPENS...", "PROMISE ME THAT WE'LL ALWAYS BE THERE FOR EACH OTHER...",
 *     "PROMISE ME...") over AMB_SLIDE, a black fade, "WELCOME TO WHITE SPACE.", OMORI asleep under the lightbulb,
 *     "YOU HAVE BEEN LIVING HERE FOR AS LONG AS YOU CAN REMEMBER.", black, BGS_abstract_echo and a white-out; then WHITE
 *     SPACE from the top of its map, and the camera coming down to OMORI (map 87's event 6: it waits 210 frames, then
 *     goes down to the player 1/32 tile a frame while the camera follows it, GALV_CamControl speed 600, then 450).</li>
 *     <li>After (its second page): "WELCOME TO WHITE SPACE.", "YOU HAVE BEEN...", black, white-out, WHITE SPACE.</li>
 * </ul>
 * The player can't move meanwhile (Esc doesn't close it).
 */
public class WhiteSpaceIntroScreen extends Screen {

    /** For tests: how many times faster than OMORI it goes. */
    public static float speed = 1;

    /** A 640 x 480 slide sheet: {@code cols} x {@code rows} drawings. */
    private record Sheet(ResourceLocation texture, int cols, int rows) {
        int width() {
            return cols * SLIDE_W;
        }

        int height() {
            return rows * SLIDE_H;
        }
    }

    private static final int SLIDE_W = 640, SLIDE_H = 480;
    private static final Sheet INTRO = sheet("00_intro", 3, 3), BEFORE_1 = sheet("before_white_space_1", 3, 3),
            BEFORE_2 = sheet("before_white_space_2", 3, 3), BEFORE_3 = sheet("before_white_space_3", 3, 1),
            ASLEEP = sheet("whitespace_intro", 3, 2);
    /** WHITE SPACE as Minecraft lights it (its lightmap never goes past 252), so the white-out matches the room. */
    private static final int WHITE = 252;

    private static Sheet sheet(String name, int cols, int rows) {
        return new Sheet(OmoriSprites.rl("textures/whitespace/" + name + ".png"), cols, rows);
    }

    // ---------------------------------------------------------------- the timeline

    /** setPictureAnimation: from {@code start}, these drawings each {@code delay + 1} frames, once or looping. */
    private record Animation(int start, int[] drawings, int delay, boolean loop) {
        int drawing(float frame) {
            int index = (int) ((frame - start) / (delay + 1));
            return drawings[loop ? index % drawings.length : Math.min(index, drawings.length - 1)];
        }
    }

    /** A picture (by OMORI's picture id: higher ones on top) shown from {@code shown} until {@code erased}. */
    private static final class Picture {
        final int id;
        final Sheet sheet;
        final int shown;
        int erased = Integer.MAX_VALUE;
        final List<Animation> animations = new ArrayList<>();

        Picture(int id, Sheet sheet, int shown) {
            this.id = id;
            this.sheet = sheet;
            this.shown = shown;
        }

        Picture animate(int start, int delay, boolean loop, int... drawings) {
            animations.add(new Animation(start, drawings, delay, loop));
            return this;
        }

        Picture erase(int frame) {
            erased = frame;
            return this;
        }

        @Nullable
        Integer drawing(float frame) {
            if (frame < shown || frame >= erased) {
                return null;
            }
            Animation current = null;
            for (Animation animation : animations) {
                if (animation.start <= frame) {
                    current = animation;
                }
            }
            return current == null ? 0 : current.drawing(frame);
        }
    }

    /** black_screen faded from opaque to clear (Move Picture's opacity). */
    private record BlackFade(int start, int frames) {
    }

    /** Tint Screen: to this colour (r = g = b, 0 black ... WHITE) and opacity over {@code frames}. */
    private record Tint(int start, int frames, int grey, float alpha) {
    }

    /** A sound effect at a frame. */
    private record Cue(int frame, SoundEvent sound, float volume) {
    }

    /** A BGS: played from {@code start}, stopped at {@code stop}, or faded out over {@code fadeFrames} from {@code fade}. */
    private record Bgs(SoundEvent sound, int start, int fade, int fadeFrames, int stop) {
    }

    private final boolean first;
    private final List<Picture> pictures = new ArrayList<>();
    private final List<BlackFade> blackFades = new ArrayList<>();
    private final List<Tint> tints = new ArrayList<>();
    private final List<Cue> cues = new ArrayList<>();
    private final List<Bgs> bgses = new ArrayList<>();
    /** Transfer Player: from here on, WHITE SPACE is behind (no black under the pictures) and its music plays. */
    private int arrival;
    /** The first time: the camera at the top of the map, then coming down (see WhiteSpaceCameraPan). */
    private int panWait;
    private int end;

    private final long start = Util.getMillis();
    private final boolean[] cueDone;
    private final List<Ambience> playing = new ArrayList<>();
    private final boolean[] bgsStarted;
    /** Its skip button (bottom right). */
    private final SkipButton skip = new SkipButton();

    public WhiteSpaceIntroScreen(boolean first) {
        super(Component.translatable("whitespace." + OmoriMod.MOD_ID + ".intro"));
        this.first = first;
        if (first) {
            firstPage();
        } else {
            secondPage();
        }
        cueDone = new boolean[cues.size()];
        bgsStarted = new boolean[bgses.size()];
    }

    /** Map 999, first page (a new game). */
    private void firstPage() {
        SoundEvent slide = ModSounds.WHITE_SPACE_SLIDE.value();
        // Wait 60, AMB_SLIDE; wait 240; black_screen fading away over 720 while the slides start.
        bgses.add(new Bgs(ModSounds.WHITE_SPACE_SLIDE_AMBIENCE.value(), 60, Integer.MAX_VALUE, 0, 2730));
        blackFades.add(new BlackFade(300, 720));
        pictures.add(new Picture(2, BEFORE_1, 300)
                .animate(300, 45, false, 0, 1, 2, 0, 1, 2, 0, 1, 2)
                .animate(714, 45, false, 3, 4, 5, 3, 4, 5)
                .animate(990, 45, false, 6, 7, 8, 6, 7, 8).erase(2730));
        pictures.add(new Picture(3, BEFORE_2, 1266)
                .animate(1266, 60, false, 0, 1, 2, 0, 1)
                .animate(1571, 60, false, 3, 4, 5, 3, 4, 5)
                .animate(1937, 60, false, 6, 7, 8, 6, 7, 8).erase(2730));
        pictures.add(new Picture(4, BEFORE_3, 2303)
                .animate(2303, 60, false, 0, 1, 2, 0, 1, 2, 0).erase(2730));
        // Erase them, BGS off, wait 180. "WELCOME TO WHITE SPACE." out of a black fade.
        blackFades.add(new BlackFade(2910, 240));
        pictures.add(new Picture(2, INTRO, 2910).animate(2910, 25, true, 0, 1, 2).erase(4363));
        cues.add(new Cue(3210, slide, 0.5F));
        pictures.add(new Picture(3, INTRO, 3210)
                .animate(3210, 25, true, 3, 4, 5)
                .animate(3510, 25, true, 0, 1, 2)
                .animate(3942, 25, true, 6, 7, 8).erase(4363));
        // OMORI asleep under the lightbulb: its 3 drawings 4 times, then wait 120.
        pictures.add(new Picture(20, ASLEEP, 3510).animate(3510, 25, false, 0, 1, 2, 0, 1, 2, 0, 1, 2, 0, 1, 2).erase(3822));
        cues.add(new Cue(3942, slide, 0.5F));
        // Wait 300: black (1 frame), wait 120, the pictures go, BGS_abstract_echo, white over 120.
        tints.add(new Tint(4242, 1, 0, 1));
        bgses.add(new Bgs(ModSounds.WHITE_SPACE_ECHO.value(), 4363, 4543, 180, Integer.MAX_VALUE));
        tints.add(new Tint(4363, 120, WHITE, 1));
        // Wait 60, fade the BGS over 3 s, wait 220: to WHITE SPACE (white), wait 45 + 10, back to normal over 120.
        arrival = 4763;
        tints.add(new Tint(4819, 120, WHITE, 0));
        // Map 87, event 6: 210 frames after it starts (with the map), the camera comes down to OMORI.
        panWait = arrival + 210;
        end = Integer.MAX_VALUE;
    }

    /** Map 999, second page. */
    private void secondPage() {
        SoundEvent slide = ModSounds.WHITE_SPACE_SLIDE.value();
        bgses.add(new Bgs(ModSounds.WHITE_SPACE_SLIDE_AMBIENCE.value(), 0, 915, 180, Integer.MAX_VALUE));
        pictures.add(new Picture(2, INTRO, 0).animate(0, 25, true, 0, 1, 2).erase(735));
        cues.add(new Cue(207, slide, 0.5F));
        pictures.add(new Picture(3, INTRO, 207)
                .animate(207, 25, true, 3, 4, 5)
                .animate(307, 25, true, 0, 1, 2)
                .animate(407, 25, true, 6, 7, 8).erase(735));
        cues.add(new Cue(407, slide, 0.5F));
        // Wait 207: black (1 frame), wait 120, pictures erased, white over 120, wait 60, BGS fade 3 s, wait 220.
        tints.add(new Tint(614, 1, 0, 1));
        tints.add(new Tint(735, 120, WHITE, 1));
        arrival = 1135;
        // Wait 10, back to normal over 120.
        tints.add(new Tint(1145, 120, WHITE, 0));
        end = 1265;
    }

    // ---------------------------------------------------------------- state

    /** Frames since it started, at OMORI's 60 a second. */
    public float frame() {
        return (Util.getMillis() - start) * 60 / 1000F * speed;
    }

    /** Whether the intro hasn't reached WHITE SPACE yet (its music waits for it). */
    public static boolean beforeArrival() {
        return Minecraft.getInstance().screen instanceof WhiteSpaceIntroScreen intro && intro.frame() < intro.arrival;
    }

    /** For tests: whether it is the long first arrival. */
    public boolean first() {
        return first;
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
        for (int i = 0; i < cues.size(); i++) {
            Cue cue = cues.get(i);
            if (!cueDone[i] && frame >= cue.frame) {
                cueDone[i] = true;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(cue.sound, 1, cue.volume));
            }
        }
        for (int i = 0; i < bgses.size(); i++) {
            if (!bgsStarted[i] && frame >= bgses.get(i).start) {
                bgsStarted[i] = true;
                Ambience ambience = new Ambience(bgses.get(i));
                playing.add(ambience);
                Minecraft.getInstance().getSoundManager().play(ambience);
            }
        }
        if (first && frame >= arrival) {
            WhiteSpaceCameraPan.update(frame, arrival, panWait);
            if (WhiteSpaceCameraPan.done()) {
                onClose();
                return;
            }
        }
        if (frame >= end) {
            onClose();
        }
    }

    @Override
    public void removed() {
        // Over (played or skipped): the server may open its way back now (battle/OmoriDefeat).
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.omori.omorimod.network.WhiteSpaceActionPayload(
                com.omori.omorimod.network.WhiteSpaceActionPayload.Action.INTRO_DONE));
        playing.forEach(ambience -> Minecraft.getInstance().getSoundManager().stop(ambience));
        WhiteSpaceCameraPan.stop();
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float frame = frame();
        if (first && frame >= arrival) {
            WhiteSpaceCameraPan.update(frame, arrival, panWait);
        }
        if (frame < arrival) {
            // Map 999 is black.
            graphics.fill(0, 0, width, height, 0xFF000000);
        }
        pictures.stream().filter(picture -> picture.id < 5).forEach(picture -> drawPicture(graphics, picture, frame));
        float black = blackAlpha(frame);
        if (black > 0) {
            graphics.fill(0, 0, width, height, Math.round(black * 255) << 24);
        }
        pictures.stream().filter(picture -> picture.id > 5).forEach(picture -> drawPicture(graphics, picture, frame));
        int[] tint = tint(frame);
        if (tint[1] > 0) {
            graphics.fill(0, 0, width, height, tint[1] << 24 | tint[0] << 16 | tint[0] << 8 | tint[0]);
        }
        skip.render(graphics, mouseX, mouseY, width, height);
    }

    /** The skip button: straight to WHITE SPACE (the camera back on OMORI). */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (skip.clicked(mouseX, mouseY, width, height)) {
            skip();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** For tests too: as if its skip button were clicked. */
    public void skip() {
        onClose();
    }

    private float blackAlpha(float frame) {
        float alpha = 0;
        for (BlackFade fade : blackFades) {
            if (frame >= fade.start) {
                alpha = 1 - Mth.clamp((frame - fade.start) / fade.frames, 0, 1);
            }
        }
        return alpha;
    }

    /** The screen's tint now: {grey, alpha 0-255}, moving from one Tint Screen to the next. */
    private int[] tint(float frame) {
        float grey = 0, alpha = 0;
        for (Tint tint : tints) {
            if (frame < tint.start) {
                break;
            }
            float t = Mth.clamp((frame - tint.start) / tint.frames, 0, 1);
            grey = Mth.lerp(t, alpha > 0 ? grey : tint.grey, tint.grey);
            alpha = Mth.lerp(t, alpha, tint.alpha);
        }
        return new int[]{Math.round(grey), Math.round(alpha * 255)};
    }

    /** OMORI's 640 x 480 picture, as big as fits (the slides are black paper, like the bars beside them). */
    private void drawPicture(GuiGraphics graphics, Picture picture, float frame) {
        Integer drawing = picture.drawing(frame);
        if (drawing == null) {
            return;
        }
        Sheet sheet = picture.sheet;
        float scale = Math.min(width / (float) SLIDE_W, height / (float) SLIDE_H);
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate((width - SLIDE_W * scale) / 2, (height - SLIDE_H * scale) / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.blit(sheet.texture, 0, 0, (drawing % sheet.cols) * SLIDE_W, (drawing / sheet.cols) * SLIDE_H,
                SLIDE_W, SLIDE_H, sheet.width(), sheet.height());
        graphics.pose().popPose();
    }

    /** A BGS of the intro (looping in OMORI: here its files are long enough), at 90%, stopped or faded as OMORI does. */
    private class Ambience extends AbstractTickableSoundInstance {

        private final Bgs bgs;

        Ambience(Bgs bgs) {
            super(bgs.sound, SoundSource.MASTER, SoundInstance.createUnseededRandom());
            this.bgs = bgs;
            looping = false;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0.9F;
        }

        @Override
        public void tick() {
            float frame = frame();
            if (frame >= bgs.stop || frame >= bgs.fade + bgs.fadeFrames) {
                stop();
            } else if (frame >= bgs.fade) {
                volume = 0.9F * (1 - (frame - bgs.fade) / bgs.fadeFrames);
            }
        }
    }
}
