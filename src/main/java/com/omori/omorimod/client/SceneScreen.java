package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.DialoguePayload;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntConsumer;

/**
 * What plays OMORI's scenes, at its 60 frames a second, over the world: a list of steps (lines typed out that wait for
 * the player, choices, pictures, the screen going white or black, sounds, a word to the server), run one after the
 * other. The scenes themselves are their places' own: WhiteSpaceScenes, NeighborsScenes, MariScenes, ForestScenes,
 * DaddyScenes, AbyssScenes and TvGirlScenes are each this screen with their scenes' steps ({@link #of}, {@link #story});
 * the lines someone says one after the other (BLACK SPACE's sequences: DialoguePayload) are played by this one as it
 * is. Its lines wait for the player as in OMORI (Z / Enter / Space or a click goes on, the arrows pick a choice, X /
 * Esc / Backspace or a right click cancels). What counts of a scene (a door opened, something taken, someone gone)
 * goes to the server (SceneActionPayload), and so does a beat of the story over or closed (StoryActionPayload).
 */
public class SceneScreen extends Screen {

    /** WHITE SPACE's lines' keys: its YES and its NO are every place's. */
    static final String KEY = "whitespace." + OmoriMod.MOD_ID + ".";

    /** OMORI's screen: pictures are drawn on it. */
    private static final int W = 640, H = 480;
    static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF;
    /** Fadeout / Fadein Screen. */
    private static final int FADE = 24;
    static final java.util.Random RANDOM = new java.util.Random();

    /** For tests: how many times faster than OMORI. */
    public static float speed = 1;

    /**
     * A picture: frames of {@code cellW} x {@code cellH} (drawn as big as OMORI's screen), {@code columns} across its
     * texture; around it, its background.
     */
    record Art(ResourceLocation texture, int texW, int texH, int cellW, int cellH, int columns, int background) {
        Art(String name, int texW, int texH, int background) {
            this(OmoriSprites.rl("textures/whitespace/" + name + ".png"), texW, texH, W, H, texW / W, background);
        }
    }

    /** SKETCHBOOKATLAS: its pages (two sheets and the spiral) 404 x 265, 3 across, in a window 424 x 285. */
    private static final ResourceLocation SKETCHBOOK = OmoriSprites.rl("textures/whitespace/sketchbook.png");
    /** BLACK SPACE's (SKETCHBOOKATLAS_BS, map 264's event 3: the same window, its own drawings). */
    private static final ResourceLocation SKETCHBOOK_BS = OmoriSprites.rl("textures/blackspace/sketchbook.png");
    private static final int PAGE_W = 404, PAGE_H = 265, ATLAS_W = 1212, ATLAS_H = 1060, PAGES = 9;
    /** ACSArrows: 32 x 29 frames, right at (32, 0), left at (64, 0). */
    private static final ResourceLocation ARROWS = OmoriSprites.rl("textures/whitespace/arrows.png");

    /** A value going from one number to another over some frames. */
    final class Tween {
        private float from, to, start, frames;

        Tween(float value) {
            from = to = value;
        }

        void to(float target, float over) {
            from = value();
            to = target;
            start = frame();
            frames = over;
        }

        float value() {
            return frames <= 0 ? to : Mth.lerp(Mth.clamp((frame() - start) / frames, 0, 1), from, to);
        }

        boolean done() {
            return frame() - start >= frames;
        }
    }

    final class Picture {
        final Art art;
        final Tween opacity;
        final int[] animation;
        final int delay;
        final float shownAt = frame();
        /** Played once, then its last drawing stays (a video). */
        boolean once;

        Picture(Art art, float opacity, int delay, int... animation) {
            this.art = art;
            this.opacity = new Tween(opacity);
            this.delay = delay;
            this.animation = animation.length == 0 ? new int[]{0} : animation;
        }

        int cell() {
            // Custom Picture Controls: each drawing lasts delay + 1 frames, looping.
            int step = (int) ((frame() - shownAt) / (delay + 1));
            return animation[once ? Math.min(step, animation.length - 1) : step % animation.length];
        }
    }

    /** One command of the scene; true once it is over. */
    @FunctionalInterface
    interface Step {
        boolean update(float frames);
    }

    enum Phase {OPENING, TYPING, WAITING, CLOSING}

    final class Message {
        @Nullable
        Component speaker;
        final Component text;
        final List<Component> choices;
        final int cancel;
        @Nullable
        final IntConsumer chosen;
        Phase phase = Phase.OPENING;
        float phaseStart = frame();
        int selected, sounded;
        /** After how many letters the typing stops a moment (-1: never), and for how many frames. */
        int pauseAt = -1;
        float pauseFrames;
        /** Frames a letter takes to be typed (OMORI's 1; more: said slowly, each letter heard). */
        float pace = 1;
        /** Said slower and slower from this share of its letters on (-1: never), each letter at last {@code slowTo} frames. */
        float slowFrom = -1, slowTo = 1;
        /** The frames each of its letters takes, one by one (null: by its pace). */
        @Nullable
        float[] paces;
        /** Not to be hurried while it is typed, nor gone on from till so many frames after its last letter (-1: as any other). */
        float locked = -1;
        /** A choice that can't be chosen (-1: none): it glitches into {@code instead} (since glitchStart, -1: not yet). */
        int forbidden = -1, instead;
        float glitchStart = -1;

        Message(Component text, List<Component> choices, int cancel, @Nullable IntConsumer chosen) {
            this.text = text;
            this.choices = choices;
            this.cancel = cancel;
            this.chosen = chosen;
        }

        void phase(Phase phase) {
            this.phase = phase;
            phaseStart = frame();
        }

        int typed() {
            return switch (phase) {
                case OPENING -> -1;
                case TYPING -> slowFrom < 0 && paces == null ? (int) (spent() / pace) : slowing(spent());
                default -> Integer.MAX_VALUE;
            };
        }

        /** Frames of typing so far, its pause not counted. */
        private float spent() {
            float spent = frame() - phaseStart, at = pauseAt * pace;
            return pauseAt < 0 || spent < at ? spent : spent < at + pauseFrames ? at : spent - pauseFrames;
        }

        /** Frames letter {@code i} takes (at its pace, or slowing towards the end). */
        float paceAt(int i) {
            if (paces != null) {
                return paces[Mth.clamp(i, 0, paces.length - 1)];
            }
            if (slowFrom < 0) {
                return pace;
            }
            int n = OmoriMessageBox.length(text), from = Math.round(n * slowFrom);
            if (i < from || n - from <= 1) {
                return pace;
            }
            float t = (i - from) / (float) (n - 1 - from);
            return pace + (slowTo - pace) * t * t;
        }

        private int slowing(float frames) {
            int n = OmoriMessageBox.length(text), i = 0;
            for (float spent = paceAt(0); i < n && spent <= frames; spent += paceAt(++i)) {
            }
            return i;
        }

        float openness() {
            float t = (frame() - phaseStart) / OmoriMessageBox.OPEN_FRAMES;
            return switch (phase) {
                case OPENING -> Mth.clamp(t, 0, 1);
                case CLOSING -> Mth.clamp(1 - t, 0, 1);
                default -> 1;
            };
        }
    }

    private final Scene scene;
    final boolean canOpen;
    private final long start = Freeze.now();
    private final Deque<Step> steps = new ArrayDeque<>();
    @Nullable
    private Step step;
    private float stepStart;
    final Map<Integer, Picture> pictures = new TreeMap<>();
    /** The world under the pictures going white (Tint Screen); everything but the windows going black (Fadeout). */
    final Tween white = new Tween(0), black = new Tween(0);
    @Nullable
    Message message;
    /** The SKETCHBOOK's page shown, or -1. */
    int page = -1;
    private boolean keyPressed;
    /** A skip button (bottom right, as WHITE SPACE's intro has), and what it does: null, none. */
    @Nullable
    private SkipButton skipButton;
    @Nullable
    private Runnable skipped;
    /** A line holding everything still (held), and whether a key or button has let it go. */
    private boolean holding, released;
    /** Over the screen while a line holds everything: red, a fifth of it; how long before a key lets it go (ms). */
    private static final int HELD_TINT = 0x33FF0000;
    private static final long HELD_MIN_MS = 250;

    /** (No steps yet: its place's own class gives it its scene's, or what is said does: see of, story.) */
    SceneScreen(Scene scene, boolean canOpen) {
        super(Component.literal(scene.name()));
        this.scene = scene;
        this.canOpen = canOpen;
    }

    /** One of OMORI's scenes (the server's word: ScenePayload), played by its place's own. */
    public static SceneScreen of(Scene scene, boolean canOpen, boolean skippable) {
        SceneScreen screen = of(scene, canOpen);
        if (skippable && canOpen) {
            screen.skippable();
        }
        return screen;
    }

    /** The same with no skip button. */
    public static SceneScreen of(Scene scene, boolean canOpen) {
        return switch (scene) {
            case WHITE_DOOR, LAPTOP, SKETCHBOOK, LIGHTBULB -> WhiteSpaceScenes.forScene(scene, canOpen);
            case TOASTER, EXIT_DOOR, KEYHOLE -> NeighborsScenes.forScene(scene, canOpen);
            case BLACK_DOOR -> new BlackDoorScene();
            case MIRROR -> ForestScenes.forScene(scene, canOpen);
            case MARI_TALK, MARI_TALK_FOLLOWING, MARI_TALK_PICNIC, MARI_SORRY, MARI_BUSY, MARI_TOAST, PICNIC -> MariScenes.forScene(scene, canOpen);
            // (Lines said: the other constructor's. A beat of the story: story's.)
            case DIALOGUE, STORY -> new SceneScreen(scene, canOpen);
        };
    }

    /**
     * Lines said (DialoguePayload: BLACK SPACE's sequences), one after the other, each with its speaker's name; then maybe
     * a question: a choice that doesn't just end it is answered by one of its replies, at random.
     */
    public SceneScreen(List<DialoguePayload.Line> lines, java.util.Optional<DialoguePayload.Ask> ask) {
        this(Scene.DIALOGUE, false);
        for (var line : lines) {
            then(message(speaker(line), Component.translatable(line.text())));
        }
        ask.ifPresent(a -> {
            List<Component> choices = a.choices().stream().<Component>map(Component::translatable).toList();
            int cancel = a.ends().isEmpty() ? -1 : a.ends().get(a.ends().size() - 1);
            then(message(speaker(a.question()), Component.translatable(a.question().text()), choices, cancel, choice -> {
                if (!a.answerTo().isEmpty()) {
                    // (The server answers: MEWO's.)
                    PacketDistributor.sendToServer(new com.omori.omorimod.network.DialogueChoicePayload(a.answerTo(), choice));
                } else if (!a.ends().contains(choice) && !a.replies().isEmpty()) {
                    DialoguePayload.Line reply = a.replies().get(new java.util.Random().nextInt(a.replies().size()));
                    now(message(speaker(reply), Component.translatable(reply.text())));
                }
            }));
        });
    }

    @Nullable
    private static Component speaker(DialoguePayload.Line line) {
        return line.speaker().isEmpty() ? null : Component.translatable(line.speaker());
    }

    // ---------------------------------------------------------------- a beat of the story (headspace/ForestStory)

    static final String STORY = "headspace." + OmoriMod.MOD_ID + ".story.";
    /** How long (frames) a choice that can't be chosen glitches, and how long it shows what it became before it is. */
    private static final int GLITCH_FRAMES = 80, SETTLE_FRAMES = 30;
    /** The beat played (ForestStoryClient), told to the server when it is over or closed: null once it has been. */
    @Nullable
    String beat;
    /** Its message box down at the screen's bottom (TV GIRL's: else it would cover her on her screen). */
    boolean boxLow;

    /** A beat of the Vast Forest's story (ForestStoryClient): its lines, its cinematic, played by whose it is. */
    public static SceneScreen story(String beat) {
        SceneScreen screen = ForestScenes.forBeat(beat);
        if (screen == null) {
            screen = MariScenes.forBeat(beat);
        }
        if (screen == null) {
            screen = TvGirlScenes.forBeat(beat);
        }
        if (screen == null) {
            screen = DaddyScenes.forBeat(beat);
        }
        if (screen == null) {
            screen = AbyssScenes.forBeat(beat);
        }
        if (screen == null) {
            screen = BasilHoleScenes.forBeat(beat);
        }
        if (screen == null) {
            screen = ChurchScenes.forBeat(beat);
        }
        if (screen == null) {
            screen = ByYourSideScenes.forBeat(beat);
        }
        if (screen == null) {
            // (Nobody's: nothing to play, over at once; the server is told so all the same.)
            screen = new SceneScreen(Scene.STORY, false);
            screen.beat = beat;
        }
        return screen;
    }

    /**
     * Something said past reading, for {@code frames}: who says it and what, glitched anew every moment (most of its letters
     * the glitch's, struck out, in its colours), there at once, gone at once.
     */
    Step garbled(String speaker, String plain, int frames) {
        return f -> {
            long now = (long) (Freeze.now() * speed);
            Message m = new Message(garble(plain, now, 0.55F), List.of(), -1, null);
            m.phase(Phase.WAITING);
            m.speaker = garble(speaker, now + 31, 0.35F);
            message = m;
            if (f >= frames) {
                message = null;
                return true;
            }
            return false;
        };
    }

    /** {@code plain}, glitched that moment (a new way every 70 ms): {@code share} of its letters the glitch's, some struck out. */
    private static Component garble(String plain, long millis, float share) {
        java.util.Random r = new java.util.Random(millis / 70 * 0x9E3779B97F4A7C15L + plain.hashCode());
        String glyphs = "#$%&@!?/\\|<>*+=~^_0123456789";
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        for (int i = 0; i < plain.length(); i++) {
            char c = plain.charAt(i);
            if (c == ' ') {
                out.append(" ");
                continue;
            }
            String s = r.nextFloat() < share ? String.valueOf(glyphs.charAt(r.nextInt(glyphs.length()))) : String.valueOf(c);
            float hue = r.nextFloat();
            net.minecraft.network.chat.Style style = net.minecraft.network.chat.Style.EMPTY
                    .withColor(hue < 0.2F ? 0xFF2B4E : hue < 0.4F ? 0x2BF6FF : hue < 0.5F ? 0x6C0EFF : 0xFFFFFF);
            if (r.nextFloat() < 0.3F) {
                style = style.withObfuscated(true);
            }
            out.append(Component.literal(s).withStyle(style));
        }
        return out;
    }

    /**
     * A line cut off: typed out ({@code pace} frames a letter), and a few frames after its last letter the box is gone at
     * once (no key waited for, no closing), as if what said it was.
     */
    Step cutOff(Component text, float pace, int after) {
        Step line = slowly(null, text, pace);
        float[] typed = {-1};
        return f -> {
            line.update(f);
            Message m = message;
            if (m == null || m.text != text) {
                return true;
            }
            if (m.phase == Phase.WAITING || m.phase == Phase.CLOSING) {
                if (typed[0] < 0) {
                    typed[0] = f;
                }
                if (f - typed[0] >= after) {
                    message = null;
                    return true;
                }
            }
            return false;
        };
    }

    static Component storyLine(String key) {
        return Component.translatable(STORY + key);
    }

    static Component storyLine(String key, Object... args) {
        return Component.translatable(STORY + key, args);
    }

    void storyLines(String beat, int count) {
        then(wait(10));
        for (int i = 0; i < count; i++) {
            then(message(storyLine(beat + "." + i)));
        }
    }

    /** A choice that can't be chosen, chosen: it glitches, then it is the other one, and that is chosen. */
    void glitching(Message m) {
        if (m.glitchStart < 0) {
            return;
        }
        float t = frame() - m.glitchStart;
        if (t < GLITCH_FRAMES && RANDOM.nextInt(3) == 0) {
            play(ModSounds.MARI_GLITCH, 0.6F + RANDOM.nextFloat() * 0.9F);
        }
        if (t >= GLITCH_FRAMES + SETTLE_FRAMES && m.phase == Phase.WAITING) {
            play(ModSounds.MENU_SELECT, 1);
            close(m, m.instead);
        }
    }

    private void startGlitch(Message m) {
        m.glitchStart = frame();
        play(ModSounds.MARI_GLITCH, 1);
        play(ModSounds.MARI_STATIC, 1);
        CameraShake.shake((long) (GLITCH_FRAMES * 1000 / 60F / speed), 70, 2.5F, true);
    }

    /** The choices as shown: one that can't be chosen, glitching into the other once chosen. */
    private List<Component> shownChoices(Message m) {
        if (m.glitchStart < 0) {
            return m.choices;
        }
        float t = frame() - m.glitchStart;
        List<Component> shown = new java.util.ArrayList<>(m.choices);
        String from = m.choices.get(m.forbidden).getString(), to = m.choices.get(m.instead).getString();
        shown.set(m.forbidden, t >= GLITCH_FRAMES ? m.choices.get(m.instead)
                : com.omori.omorimod.item.LostDataItem.glitched(t < GLITCH_FRAMES * 0.55F ? from : to, Util.getMillis()));
        return shown;
    }

    @Override
    public void removed() {
        if (holding) {
            holding = false;
            Freeze.stop();
        }
        if (beat != null) {
            ForestStoryClient.unfocus();
            ForestStoryClient.endCinematic();
            putBack();
            PacketDistributor.sendToServer(new com.omori.omorimod.network.StoryActionPayload(beat));
            beat = null;
        }
        super.removed();
    }

    /** What its place has to put back as a beat of the story is over or closed (TV GIRL's: TvGirlScenes). */
    void putBack() {
    }

    /** Whether OMORI's portrait stays on the screen while it plays (a scene hides the rest: see OmoriKeys). */
    boolean keepsPortrait() {
        return false;
    }

    float frame() {
        return (Freeze.now() - start) * 60 / 1000F * speed;
    }

    static Component line(String key) {
        return Component.translatable(KEY + key);
    }

    // ---------------------------------------------------------------- steps

    void then(Step... more) {
        steps.addAll(List.of(more));
    }

    static Step[] join(Step[] first, Step... then) {
        Step[] all = Arrays.copyOf(first, first.length + then.length);
        System.arraycopy(then, 0, all, first.length, then.length);
        return all;
    }

    /** Right after the step being run. */
    void now(Step... more) {
        for (int i = more.length - 1; i >= 0; i--) {
            steps.addFirst(more[i]);
        }
    }

    Step wait(int frames) {
        return f -> f >= frames;
    }

    Step call(Runnable runnable) {
        return f -> {
            runnable.run();
            return true;
        };
    }

    Step sound(Holder<SoundEvent> sound, float pitch) {
        return call(() -> play(sound, pitch));
    }

    Step send(SceneActionPayload.Action action) {
        return call(() -> PacketDistributor.sendToServer(new SceneActionPayload(action)));
    }

    /** Tint Screen to white (1) or back (0), waiting for it. */
    Step tint(float to, int frames) {
        boolean[] started = {false};
        return f -> {
            if (!started[0]) {
                started[0] = true;
                white.to(to, frames);
            }
            return white.done();
        };
    }

    Step fade(float to) {
        return fade(to, FADE);
    }

    /** To black (1) or back (0) over that many frames. */
    Step fade(float to, float frames) {
        boolean[] started = {false};
        return f -> {
            if (!started[0]) {
                started[0] = true;
                black.to(to, frames);
            }
            return black.done();
        };
    }

    Step fadeOut() {
        return fade(1);
    }

    Step fadeIn() {
        return fade(0);
    }

    /** A picnic's food eaten, the screen white (map 96's event 13): SE_MUNCH three times 20 frames apart, SE_Picnic, then the heals' sounds. */
    Step[] eating() {
        return new Step[]{sound(ModSounds.ITEM_MUNCH, 1), wait(20), sound(ModSounds.ITEM_MUNCH, 1), wait(20),
                sound(ModSounds.ITEM_MUNCH, 1), wait(60), sound(ModSounds.PICNIC, 1), wait(100),
                sound(ModSounds.HEAL_HEART, 1), wait(20), sound(ModSounds.HEAL_JUICE, 1)};
    }

    Step show(int id, Art art) {
        return call(() -> pictures.put(id, new Picture(art, 1, 0)));
    }

    Step erase(int id) {
        return call(() -> pictures.remove(id));
    }

    /** Move Picture (its opacity), waiting for it. */
    Step opacity(int id, float to, int frames) {
        boolean[] started = {false};
        return f -> {
            Picture picture = pictures.get(id);
            if (picture == null) {
                return true;
            }
            if (!started[0]) {
                started[0] = true;
                picture.opacity.to(to, frames);
            }
            return picture.opacity.done();
        };
    }

    Step anyKey() {
        boolean[] started = {false};
        return f -> {
            if (!started[0]) {
                started[0] = true;
                keyPressed = false;
            }
            boolean pressed = keyPressed;
            keyPressed = false;
            return pressed;
        };
    }

    Step message(Component text) {
        return message(text, List.of(), -1, null);
    }

    /**
     * A line that holds everything still: there at once, the game paused (isPauseScreen: in single player, the world
     * stops), every sound paused, the screen a fifth red (HELD_TINT), until any key or button is pressed; then it is gone
     * and everything goes on where it was, the music too (Freeze).
     */
    Step held(Component text) {
        boolean[] started = {false};
        return f -> {
            if (!started[0]) {
                started[0] = true;
                Message m = new Message(text, List.of(), -1, null);
                m.phase(Phase.WAITING);
                message = m;
                released = false;
                holding = true;
                Freeze.start();
            }
            if (!released) {
                return false;
            }
            holding = false;
            Freeze.stop();
            message = null;
            return true;
        };
    }

    /** A line someone says (their name over the box). */
    Step message(@Nullable Component speaker, Component text) {
        return message(speaker, text, List.of(), -1, null);
    }

    /** A line someone says slowly: each letter {@code pace} frames (each heard). */
    Step slowly(@Nullable Component speaker, Component text, float pace) {
        Step step = message(speaker, text);
        return f -> {
            if (message != null && message.text == text) {
                message.pace = pace;
            }
            return step.update(f);
        };
    }

    /**
     * A line said letter by letter, each {@code paces} frames (one for each of its letters), that is heard out: it can't be
     * hurried, nor gone on from till {@code locked} frames after its last letter.
     */
    Step heardOut(@Nullable Component speaker, Component text, float[] paces, float locked) {
        Step step = message(speaker, text);
        return f -> {
            boolean done = step.update(f);
            if (message != null && message.text == text) {
                message.paces = paces;
                message.locked = locked;
            }
            return done;
        };
    }

    /** A line with a choice, its typing stopping {@code frames} after its first {@code at} letters. */
    Step pausing(Component text, int at, int frames, List<Component> choices, int cancel, IntConsumer chosen) {
        Step step = message(text, choices, cancel, chosen);
        return f -> {
            boolean done = step.update(f);
            if (message != null && message.text == text) {
                message.pauseAt = at;
                message.pauseFrames = frames;
            }
            return done;
        };
    }

    /** A line someone says slower and slower: at OMORI's speed until {@code from} of its letters, then up to {@code to} frames a letter. */
    Step slowing(@Nullable Component speaker, Component text, float from, float to) {
        Step step = message(speaker, text);
        return f -> {
            if (message != null && message.text == text) {
                message.slowFrom = from;
                message.slowTo = to;
            }
            return step.update(f);
        };
    }

    Step message(@Nullable Component speaker, Component text, List<Component> choices, int cancel, @Nullable IntConsumer chosen) {
        Step step = message(text, choices, cancel, chosen);
        return f -> {
            boolean done = step.update(f);
            if (message != null && message.text == text) {
                message.speaker = speaker;
            }
            return done;
        };
    }

    Step message(Component text, List<Component> choices, int cancel, @Nullable IntConsumer chosen) {
        Message[] shown = {null};
        return f -> {
            if (shown[0] == null) {
                shown[0] = new Message(text, choices, cancel, chosen);
                message = shown[0];
            }
            Message m = shown[0];
            if (m.phase == Phase.OPENING && m.openness() >= 1) {
                m.phase(Phase.TYPING);
            }
            if (m.phase == Phase.TYPING) {
                int typed = Math.min(m.typed(), OmoriMessageBox.length(text));
                int perSound = m.paceAt(Math.max(0, typed - 1)) > 1 ? 1 : OmoriMessageBox.LETTERS_PER_SOUND;
                if (typed / perSound > m.sounded / perSound) {
                    OmoriMessageBox.letterSound();
                }
                m.sounded = Math.max(m.sounded, typed);
                if (typed >= OmoriMessageBox.length(text)) {
                    m.phase(Phase.WAITING);
                }
            }
            if (m.phase == Phase.CLOSING && m.openness() <= 0) {
                message = null;
                return true;
            }
            return false;
        };
    }

    // ---------------------------------------------------------------- running

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !scene.anywhere() && !WhiteSpaceClient.inOmoriPlace() || !mc.player.isAlive()) {
            onClose();
            return;
        }
        // As many steps as are over by now (most take no time).
        for (int i = 0; i < 100; i++) {
            if (step == null) {
                step = steps.pollFirst();
                stepStart = frame();
                if (step == null) {
                    onClose();
                    return;
                }
            }
            if (!step.update(frame() - stepStart)) {
                return;
            }
            step = null;
        }
    }

    /** Any key or button lets a held line go (not one already down as it came: a moment first). */
    private boolean release() {
        if (holding && Freeze.heldFor() >= HELD_MIN_MS) {
            released = true;
        }
        return holding;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (release()) {
            return true;
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> confirm();
            case GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_BACKSPACE -> cancel();
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> move(-1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> move(1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> turn(-1);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> turn(1);
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (release()) {
            return true;
        }
        if (skipButton != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && skipButton.clicked(mouseX, mouseY, width, height)) {
            skip();
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            cancel();
        } else if (page >= 0) {
            turn(mouseX < width / 2.0 ? -1 : 1);
        } else {
            confirm();
        }
        return true;
    }

    /** The skip button the server says its scene has (ScenePayload): what it does is its place's own (skipTo); none here. */
    void skippable() {
    }

    /** A skip button from now on (a door's): that to the server, and the scene over at once. */
    final void skipTo(SceneActionPayload.Action... actions) {
        skipWith(() -> {
            for (SceneActionPayload.Action action : actions) {
                PacketDistributor.sendToServer(new SceneActionPayload(action));
            }
            onClose();
        });
    }

    /** A skip button from now on, doing that; null: no more. */
    void skipWith(@Nullable Runnable action) {
        skipped = action;
        skipButton = action == null ? null : new SkipButton();
    }

    /** Its skip button clicked (for tests too): nothing, without one. */
    public void skip() {
        Runnable action = skipped;
        if (action != null) {
            skipWith(null);
            action.run();
        }
    }

    /** Whether it has a skip button. */
    public boolean skippableNow() {
        return skipped != null;
    }

    /** Z: a line typed out at once, or over (with the choice the hand is on). */
    public void confirm() {
        if (release()) {
            return;
        }
        keyPressed = true;
        Message m = message;
        if (m == null || page >= 0) {
            return;
        }
        if (m.glitchStart >= 0) {
            // (Glitching: nothing to do but watch.)
            return;
        }
        if (m.phase == Phase.TYPING) {
            if (m.locked < 0) {
                m.phase(Phase.WAITING);
            }
        } else if (m.phase == Phase.WAITING) {
            if (frame() - m.phaseStart < m.locked) {
                return;
            }
            if (m.selected == m.forbidden) {
                startGlitch(m);
                return;
            }
            if (!m.choices.isEmpty()) {
                play(ModSounds.MENU_SELECT, 1);
            }
            close(m, m.selected);
        }
    }

    /** X: the cancel choice, or the SKETCHBOOK closed (its "menu" key). */
    public void cancel() {
        if (release()) {
            return;
        }
        keyPressed = true;
        if (page >= 0) {
            page = -1;
            step = null;
            return;
        }
        Message m = message;
        if (m != null && m.phase == Phase.WAITING && m.cancel >= 0) {
            play(ModSounds.MENU_CANCEL, 1);
            close(m, m.cancel);
        }
    }

    private void close(Message m, int choice) {
        m.phase(Phase.CLOSING);
        if (m.chosen != null) {
            m.chosen.accept(choice);
        }
    }

    private void move(int direction) {
        Message m = message;
        if (m != null && m.phase == Phase.WAITING && m.choices.size() > 1 && m.glitchStart < 0) {
            m.selected = Math.floorMod(m.selected + direction, m.choices.size());
            play(ModSounds.MENU_CURSOR, 1);
        }
    }

    /** The SKETCHBOOK's pages (left / right). */
    public void turn(int direction) {
        if (page >= 0 && page + direction >= 0 && page + direction < PAGES) {
            page += direction;
            play(ModSounds.MENU_CURSOR, 1);
        }
    }

    static void play(Holder<SoundEvent> sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), pitch, 0.9F));
    }

    /** Paused while a line holds everything still. */
    @Override
    public boolean isPauseScreen() {
        return holding;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    // ---------------------------------------------------------------- for tests

    public Scene scene() {
        return scene;
    }

    /** Whether a line holds everything still now (held). */
    public boolean holding() {
        return holding;
    }

    /** The line being shown, or null. */
    @Nullable
    public Component line() {
        return message == null ? null : message.text;
    }

    /** Who says the line being shown, or null. */
    @Nullable
    public Component speaker() {
        return message == null ? null : message.speaker;
    }

    /** How many letters of the line being shown are typed (-1: none, or the box still opening). */
    public int typedForTests() {
        return message == null ? -1 : Math.min(message.typed(), OmoriMessageBox.length(message.text));
    }

    /** The choices, once the line is typed out (else none). */
    public List<Component> choices() {
        return message != null && message.phase == Phase.WAITING ? message.choices : List.of();
    }

    /** Picks a choice (the hand on it, then Z). */
    public void choose(int choice) {
        if (message != null && message.phase == Phase.WAITING) {
            message.selected = choice;
            confirm();
        }
    }

    /** The SKETCHBOOK's page shown, or -1. */
    public int page() {
        return page;
    }

    /** Whether a picture is on screen. */
    public boolean showsPicture() {
        return !pictures.isEmpty();
    }

    /** For tests: this scene's beat, and how many steps it has left. */
    public String stateForTests() {
        return beat + " (" + steps.size() + " steps left, now " + (step == null ? null : "running") + ")";
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RenderSystem.enableBlend();
        fill(graphics, WHITE, white.value());
        float fit = Math.min(width / (float) W, height / (float) H);
        for (Picture picture : pictures.values()) {
            float alpha = picture.opacity.value();
            if (alpha <= 0) {
                continue;
            }
            fill(graphics, picture.art.background(), alpha);
            int cell = picture.cell();
            graphics.setColor(1, 1, 1, alpha);
            graphics.pose().pushPose();
            graphics.pose().translate((width - W * fit) / 2, (height - H * fit) / 2, 0);
            graphics.pose().scale(fit, fit, 1);
            Art art = picture.art;
            graphics.pose().scale(W / (float) art.cellW(), H / (float) art.cellH(), 1);
            graphics.blit(art.texture(), 0, 0, cell % art.columns() * art.cellW(), cell / art.columns() * art.cellH(),
                    art.cellW(), art.cellH(), art.texW(), art.texH());
            graphics.pose().popPose();
            graphics.setColor(1, 1, 1, 1);
        }
        fill(graphics, BLACK, black.value());
        if (page >= 0) {
            drawSketchbook(graphics);
        }
        if (message != null) {
            graphics.pose().pushPose();
            OmoriMessageBox.toBox(graphics, boxLow);
            OmoriMessageBox.draw(graphics, message.speaker, message.text, message.typed(), message.openness());
            if (message.phase == Phase.WAITING && !message.choices.isEmpty()) {
                OmoriMessageBox.drawChoices(graphics, shownChoices(message), message.selected, message.text);
            }
            graphics.pose().popPose();
        }
        if (skipButton != null) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 400);
            skipButton.render(graphics, mouseX, mouseY, width, height);
            graphics.pose().popPose();
        }
        if (holding) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 500);
            graphics.fill(0, 0, width, height, HELD_TINT);
            graphics.pose().popPose();
        }
    }

    private void fill(GuiGraphics graphics, int color, float alpha) {
        if (alpha > 0) {
            graphics.fill(0, 0, width, height, Math.round(Mth.clamp(alpha, 0, 1) * 255) << 24 | color & 0xFFFFFF);
        }
    }

    /** Scene_Sketchbook: the window in the middle of OMORI's screen, the page in it, an arrow each side that can turn. */
    private void drawSketchbook(GuiGraphics graphics) {
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / W, height * guiScale / H);
        float unit = (float) ((fit >= 1 ? Math.floor(fit) : fit) / guiScale);
        int windowW = PAGE_W + 20, windowH = PAGE_H + 20;
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2F, height / 2F, 0);
        graphics.pose().scale(unit, unit, 1);
        graphics.pose().translate(-windowW / 2F, -windowH / 2F, 0);
        OmoriMenuScreen.box(graphics, 0, 0, windowW, windowH);
        graphics.blit(BlackSpaceClient.inBlackSpace() ? SKETCHBOOK_BS : SKETCHBOOK, 10, 10, page % 3 * PAGE_W, page / 3 * PAGE_H, PAGE_W, PAGE_H, ATLAS_W, ATLAS_H);
        // The arrows sway out and back (anchor x 0.5 -+ sin(frame * 0.2) * 0.1).
        float sway = Mth.sin(frame() * 0.2F) * 0.1F * 32;
        RenderSystem.enableBlend();
        if (page > 0) {
            graphics.blit(ARROWS, Math.round(-10 - 16 + sway), windowH / 2 - 14, 64, 0, 32, 29, 128, 29);
        }
        if (page < PAGES - 1) {
            graphics.blit(ARROWS, Math.round(windowW + 10 - 16 - sway), windowH / 2 - 14, 32, 0, 32, 29, 128, 29);
        }
        graphics.pose().popPose();
    }
}
