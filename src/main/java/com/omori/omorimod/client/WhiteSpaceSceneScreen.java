package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.DialoguePayload;
import com.omori.omorimod.network.WhiteSpaceActionPayload;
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
 * OMORI's scenes for WHITE SPACE's things (OmoriSource map 87), at its 60 frames a second, over the world: the WHITE
 * DOOR (event 2: its picture out of a white screen, OPEN THE DOOR with the knife, DO NOTHING), the LAPTOP (event 3:
 * STARE AT THE SCREEN, OPEN YOUR JOURNAL, LOG OFF), the SKETCHBOOK (event 28 and TDS' Scene_Sketchbook: its pages) and
 * the LIGHTBULB (event 24: "pitch black inside"). Its lines wait for the player as in OMORI (Z / Enter / Space or a
 * click goes on, the arrows pick a choice, X / Esc / Backspace or a right click cancels). What counts (the LAPTOP
 * logged off, the SKETCHBOOK opened, the door opened) goes to the server (WhiteSpaceActionPayload).
 */
public class WhiteSpaceSceneScreen extends Screen {

    private static final String KEY = "whitespace." + OmoriMod.MOD_ID + ".";
    private static final String NEIGHBORS = "neighbors." + OmoriMod.MOD_ID + ".";
    /** OMORI's screen: pictures are drawn on it. */
    private static final int W = 640, H = 480;
    private static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF;
    /** Fadeout / Fadein Screen. */
    private static final int FADE = 24;
    private static final java.util.Random RANDOM = new java.util.Random();

    /** For tests: how many times faster than OMORI. */
    public static float speed = 1;

    /**
     * A picture: frames of {@code cellW} x {@code cellH} (drawn as big as OMORI's screen), {@code columns} across its
     * texture; around it, its background.
     */
    private record Art(ResourceLocation texture, int texW, int texH, int cellW, int cellH, int columns, int background) {
        Art(String name, int texW, int texH, int background) {
            this(OmoriSprites.rl("textures/whitespace/" + name + ".png"), texW, texH, W, H, texW / W, background);
        }
    }

    /** OMORI's whitespace_something.webm (what is behind the keyhole): its 34 frames at 30 a second, half size. */
    private static final Art KEYHOLE = new Art(OmoriSprites.rl("textures/neighbors/keyhole.png"), 1920, 1440, 320, 240, 6, BLACK);
    private static final int KEYHOLE_FRAMES = 34;

    private static final Art DOOR = new Art("ws_door", 640, 480, WHITE);
    private static final Art LAPTOP = new Art("ws_laptop", 640, 480, BLACK);
    private static final Art JOURNAL = new Art("ws_laptop_journal", 640, 480, BLACK);
    private static final Art LIGHTBULBS = new Art("lightbulbs", 1920, 1440, WHITE);

    /** SKETCHBOOKATLAS: its pages (two sheets and the spiral) 404 x 265, 3 across, in a window 424 x 285. */
    private static final ResourceLocation SKETCHBOOK = OmoriSprites.rl("textures/whitespace/sketchbook.png");
    /** BLACK SPACE's (SKETCHBOOKATLAS_BS, map 264's event 3: the same window, its own drawings). */
    private static final ResourceLocation SKETCHBOOK_BS = OmoriSprites.rl("textures/blackspace/sketchbook.png");
    private static final int PAGE_W = 404, PAGE_H = 265, ATLAS_W = 1212, ATLAS_H = 1060, PAGES = 9;
    /** ACSArrows: 32 x 29 frames, right at (32, 0), left at (64, 0). */
    private static final ResourceLocation ARROWS = OmoriSprites.rl("textures/whitespace/arrows.png");

    /** A value going from one number to another over some frames. */
    private final class Tween {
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

    private final class Picture {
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
    private interface Step {
        boolean update(float frames);
    }

    private enum Phase {OPENING, TYPING, WAITING, CLOSING}

    private final class Message {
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
        /** Frames a letter takes to be typed (OMORI's 1; more: said slowly, each letter heard). */
        float pace = 1;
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
                case TYPING -> (int) ((frame() - phaseStart) / pace);
                default -> Integer.MAX_VALUE;
            };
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
    private final boolean canOpen;
    private final long start = Freeze.now();
    private final Deque<Step> steps = new ArrayDeque<>();
    @Nullable
    private Step step;
    private float stepStart;
    private final Map<Integer, Picture> pictures = new TreeMap<>();
    /** The world under the pictures going white (Tint Screen); everything but the windows going black (Fadeout). */
    private final Tween white = new Tween(0), black = new Tween(0);
    @Nullable
    private Message message;
    /** The SKETCHBOOK's page shown, or -1. */
    private int page = -1;
    private boolean keyPressed;
    /** A line holding everything still (held), and whether a key or button has let it go. */
    private boolean holding, released;
    /** Over the screen while a line holds everything: red, a fifth of it; how long before a key lets it go (ms). */
    private static final int HELD_TINT = 0x33FF0000;
    private static final long HELD_MIN_MS = 250;

    public WhiteSpaceSceneScreen(Scene scene, boolean canOpen) {
        super(Component.literal(scene.name()));
        this.scene = scene;
        this.canOpen = canOpen;
        switch (scene) {
            case WHITE_DOOR -> door();
            case LAPTOP -> laptop();
            case SKETCHBOOK -> sketchbook();
            case LIGHTBULB -> lightbulb();
            case TOASTER -> toaster();
            case EXIT_DOOR -> exitDoor();
            case KEYHOLE -> keyhole();
            case LOCKED -> locked();
            case MIRROR -> mirror();
            case DIALOGUE -> {
                // (Its lines: see the other constructor.)
            }
            case MARI_TALK -> mari(MariPlace.WAITING);
            case MARI_TALK_FOLLOWING -> mari(MariPlace.FOLLOWING);
            case MARI_TALK_PICNIC -> mari(MariPlace.PICNIC);
            case MARI_SORRY -> {
                // Come to the picnic instead of waiting: sorry, then what she can do.
                then(message(mariLine("sorry")));
                mari(MariPlace.WAITING);
            }
            // Setting up a picnic: she looks at OMORI ("don't rush me"), then back at it.
            case MARI_BUSY -> then(message(mariLine("busy")), send(WhiteSpaceActionPayload.Action.MARI_TALK_END));
            case MARI_TOAST -> then(message(mariLine("toast")));
            case PICNIC -> picnic();
            case STORY -> {
                // (Its beat: see story.)
            }
        }
    }

    /**
     * A picnic (map 96's event 13, "Recover All"): "Would you like to eat some?" YES: the screen goes white over 30
     * frames, SE_MUNCH three times 20 frames apart, SE_Picnic, then the heals' sounds; everyone well again, the
     * screen back.
     */
    private void picnic() {
        List<Component> choices = List.of(Component.translatable(KEY + "yes"), Component.translatable(KEY + "no"));
        then(message(Component.translatable("headspace." + OmoriMod.MOD_ID + ".picnic"), choices, 1, choice -> {
            if (choice == 0) {
                now(tint(1, 30), sound(ModSounds.ITEM_MUNCH, 1), wait(20), sound(ModSounds.ITEM_MUNCH, 1), wait(20),
                        sound(ModSounds.ITEM_MUNCH, 1), wait(60), sound(ModSounds.PICNIC, 1), wait(100),
                        sound(ModSounds.HEAL_HEART, 1), wait(20), sound(ModSounds.HEAL_JUICE, 1),
                        send(WhiteSpaceActionPayload.Action.PICNIC_EAT), tint(0, 30));
            }
        }));
    }

    /**
     * Lines said (DialoguePayload: BLACK SPACE's sequences), one after the other, each with its speaker's name; then maybe
     * a question: a choice that doesn't just end it is answered by one of its replies, at random.
     */
    public WhiteSpaceSceneScreen(List<DialoguePayload.Line> lines, java.util.Optional<DialoguePayload.Ask> ask) {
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

    // ---------------------------------------------------------------- "Mari?" (the playground's picnic)

    private static final String MARI = "headspace." + OmoriMod.MOD_ID + ".mari.";
    /** What she says (one of them, then what she asks). */
    private static final int MARI_LINES = 6;

    private static Component mariLine(String key) {
        return Component.translatable(MARI + key);
    }

    /** Where she is when talked to: waiting for OMORI, following it, or at her picnic. */
    private enum MariPlace { WAITING, FOLLOWING, PICNIC }

    /**
     * "What is it, OMORI?": HAVE A PICNIC (not at one), FOLLOW ME / WAIT HERE, TALK (one of her lines), ADVICE, NOTHING.
     */
    private void mari(MariPlace place) {
        List<String> options = new java.util.ArrayList<>();
        if (place != MariPlace.PICNIC) options.add("picnic");
        options.add(place == MariPlace.FOLLOWING ? "wait" : "follow_me");
        options.add("talk");
        options.add("advice");
        options.add("nothing");
        List<Component> choices = options.stream().map(o -> mariLine("option." + o)).toList();
        then(message(mariLine("ask"), choices, options.size() - 1, choice -> {
            switch (options.get(choice)) {
                case "picnic" -> now(send(WhiteSpaceActionPayload.Action.MARI_PICNIC));
                case "follow_me" -> now(send(WhiteSpaceActionPayload.Action.MARI_FOLLOW), message(mariLine("follows")));
                case "wait" -> now(send(WhiteSpaceActionPayload.Action.MARI_STAY), message(mariLine("stays")));
                // (Over: she looks back at what she was doing.)
                case "talk" -> now(message(mariLine(shopOpen && new java.util.Random().nextBoolean() ? "shop.talk." + new java.util.Random().nextInt(3)
                                : "line." + new java.util.Random().nextInt(MARI_LINES))),
                        send(WhiteSpaceActionPayload.Action.MARI_TALK_END));
                case "advice" -> {
                    // What to do next (MariAdvicePayload, sent as she was talked to): each of its lines in turn.
                    List<Step> steps = new java.util.ArrayList<>();
                    for (Component line : advice.isEmpty() ? List.of(mariLine(advice())) : advice) {
                        steps.add(message(line));
                    }
                    steps.add(send(WhiteSpaceActionPayload.Action.MARI_TALK_END));
                    now(steps.toArray(Step[]::new));
                }
                default -> now(send(WhiteSpaceActionPayload.Action.MARI_TALK_END));
            }
        }));
    }

    /** Her ADVICE for where the story is (MariAdvicePayload, headspace/MariAdvice), the last she was talked to. */
    private static List<Component> advice = List.of();
    /** Whether her shop is open (MariShop): she talks about it now and then. */
    private static boolean shopOpen;

    static {
        com.omori.omorimod.network.MariAdvicePayload.clientHandler = payload -> {
            advice = payload.lines();
            shopOpen = payload.shop();
        };
    }

    /** (Loads the class, so its handlers are set.) */
    public static void init0() {
    }

    /** For tests: this scene's beat, and how many steps it has left. */
    public String stateForTests() {
        return beat + " (" + steps.size() + " steps left, now " + (step == null ? null : "running") + ")";
    }

    /** For tests: her ADVICE as told. */
    public static List<Component> adviceForTests() {
        return advice;
    }

    /** (Before the server tells her: about OMORI being hurt if it is, else one of her tips.) */
    private static final int MARI_ADVICE = 7;

    private static String advice() {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getHealth() < player.getMaxHealth() / 2) {
            return "advice.hurt";
        }
        return "advice." + new java.util.Random().nextInt(MARI_ADVICE);
    }

    // ---------------------------------------------------------------- the Vast Forest

    /** OMORI alone in the mirror (the wiki's Dw_alone.gif: 3 drawings of 640 x 480, half size), and dw_mirror_weird (3 x 1). */
    private static final Art MIRROR_VIEW = new Art(OmoriSprites.rl("textures/headspace/dw_mirror_alone.png"), 960, 240, 320, 240, 3, BLACK);
    private static final Art MIRROR_WEIRD = new Art(OmoriSprites.rl("textures/headspace/dw_mirror_weird.png"), 960, 240, 320, 240, 3, BLACK);

    /**
     * FOREST PLAYGROUND's mirror (event 51, CE 403): the screen goes black, OMORI alone in the mirror (drawings 0, 1, 2, 18
     * frames each), the screen comes back; wait 90. Once in a while (OMORI: 1 in 20) something else looks back
     * (SE_bs_ghost_moving, dw_mirror_weird) and it all goes black; otherwise "A floating mirror.", then back.
     */
    private void mirror() {
        then(fadeOut(), call(() -> pictures.put(20, new Picture(MIRROR_VIEW, 1, 18, 0, 1, 2))), wait(10), fadeIn(), wait(90));
        if (new java.util.Random().nextInt(20) == 0) {
            then(sound(ModSounds.MIRROR_GHOST, 1), call(() -> pictures.put(21, new Picture(MIRROR_WEIRD, 1, 6, 0, 1, 2))),
                    wait(30), fade(1), erase(21), erase(20), wait(30), fadeIn());
        } else {
            then(message(Component.translatable("headspace." + OmoriMod.MOD_ID + ".mirror")), wait(5), fadeOut(), erase(20),
                    wait(10), fadeIn());
        }
    }

    // ---------------------------------------------------------------- the Vast Forest's story (headspace/ForestStory)

    private static final String STORY = "headspace." + OmoriMod.MOD_ID + ".story.";
    /** How long (frames) a choice that can't be chosen glitches, and how long it shows what it became before it is. */
    private static final int GLITCH_FRAMES = 80, SETTLE_FRAMES = 30;
    /** The beat played (ForestStoryClient), told to the server when it is over or closed: null once it has been. */
    @Nullable
    private String beat;
    /** Its message box down at the screen's bottom (TV GIRL's: else it would cover her on her screen). */
    private boolean boxLow;
    /** What it has TV GIRL do on her screen besides its lines' moves (a key of her moves, tv_house/tv_girl.json), or null. */
    @Nullable
    private String girlCue;

    /** A beat of the Vast Forest's story: "Mari?"'s lines, its cinematic. */
    public static WhiteSpaceSceneScreen story(String beat) {
        WhiteSpaceSceneScreen screen = new WhiteSpaceSceneScreen(Scene.STORY, false);
        screen.beat = beat;
        switch (beat) {
            case "meet" -> screen.meet();
            case "warn" -> screen.storyLines("warn", 3);
            case "machine" -> screen.comes("machine", com.omori.omorimod.recycle.RecycleMachine.world(com.omori.omorimod.recycle.RecycleMachine.MIDDLE_PX, 28, -12),
                    RecycleMachineRenderer.APPEAR_TICKS, 2, false);
            case "mirror" -> screen.storyLines("mirror", 1);
            case "underwhelming" -> screen.storyLines("underwhelming", 1);
            case "portal" -> screen.comes("portal", com.omori.omorimod.headspace.ForestStory.portal(), ForestPortalRenderer.APPEAR_TICKS, 1, true);
            case "overworld" -> screen.storyLines("overworld", 4);
            case "crops" -> screen.cropsComeBack();
            case "lemonade" -> screen.lemonade();
            case "lemonade_back" -> screen.storyLines("lemonade_back", 1);
            case "lemonade_after" -> screen.lemonadeAfter();
            case "mailbox_taken" -> screen.mailboxTaken();
            case "kite_look" -> screen.kiteLook();
            case "kite" -> screen.kiteTaken(false);
            case "kite_mari" -> screen.kiteTaken(true);
            case "pier_figure" -> screen.pierFigure();
            case "heights" -> screen.fearOvercome("heights");
            case "spiders" -> screen.fearOvercome("spiders");
            case "drowning" -> screen.fearOvercome("drowning");
            case "sky" -> screen.sky();
            case "rush" -> screen.storyLines("rush", 1);
            case "tv_girl" -> screen.tvGirl(false);
            case "tv_girl_mari" -> screen.tvGirl(true);
            case "tv_cord" -> screen.tvCord();
            case "tv_girl_monitors" -> screen.tvGirlMonitors();
            case "tv_girl_remind" -> screen.tvGirlRemind();
            case "tv_girl_executor" -> screen.tvGirlExecutor(false);
            case "tv_girl_executor_again" -> screen.tvGirlExecutor(true);
            case "tv_girl_cool" -> screen.tvGirlCool();
            case "tv_girl_gameplay" -> screen.tvGirlGameplay();
            case "tv_girl_followups" -> screen.tvGirlFollowUps();
            case com.omori.omorimod.abyss.RedOrb.BEAT -> screen.abyssOrb();
            case com.omori.omorimod.headspace.WeepingWillow.BEAT -> screen.weepingWillow();
            case com.omori.omorimod.headspace.DaddyLongLegs.BRIDGE -> screen.daddyBridge();
            case com.omori.omorimod.headspace.DaddyLongLegs.ASK -> screen.daddyLine("ask");
            case com.omori.omorimod.headspace.DaddyLongLegs.GOODBYE -> screen.daddyGoodbye();
            case com.omori.omorimod.headspace.DaddyLongLegs.BACK -> screen.daddyLine("back");
            case com.omori.omorimod.headspace.DaddyLongLegs.BUSY -> screen.daddyLine("busy");
            case com.omori.omorimod.headspace.DaddyLongLegs.NOTHING -> screen.daddyLine("nothing");
            case com.omori.omorimod.abyss.TheAbyss.LIGHT_BEAT -> screen.abyssLight();
            default -> {
                if (beat.startsWith("restore:")) {
                    var segment = com.omori.omorimod.headspace.ForestSegments.Segment.byId(beat.substring("restore:".length()));
                    if (segment != null) screen.segmentComesBack(segment);
                } else if (beat.startsWith("pier.")) {
                    screen.pier(Integer.parseInt(beat.substring("pier.".length())));
                } else if (beat.startsWith(com.omori.omorimod.headspace.MariPyrefly.BEAT)) {
                    screen.mariDeleted(Integer.parseInt(beat.substring(com.omori.omorimod.headspace.MariPyrefly.BEAT.length())));
                } else if (beat.startsWith(com.omori.omorimod.deepwell.DeepWellDaddy.BEAT)) {
                    screen.daddyDeepWell(Integer.parseInt(beat.substring(com.omori.omorimod.deepwell.DeepWellDaddy.BEAT.length())));
                } else if (beat.startsWith(com.omori.omorimod.abyss.AbbiEntity.BEAT)) {
                    screen.abbiBeaten(Integer.parseInt(beat.substring(com.omori.omorimod.abyss.AbbiEntity.BEAT.length())));
                }
            }
        }
        return screen;
    }

    /**
     * The CROPS come back (ForestStory.restoreCrops): a camera of its own high over where the playground goes on into
     * them, gliding down towards them, shaking a little, while they glitch into being until they hold; then back.
     */
    private void cropsComeBack() {
        int ticks = com.omori.omorimod.headspace.ForestStory.RESTORE_TICKS;
        com.omori.omorimod.headspace.HsWorld.Placement at = com.omori.omorimod.headspace.HsWorld.placement(com.omori.omorimod.headspace.Headspace.PLAYGROUND);
        double x = at.blockX(0) + 2 * 23.5;
        net.minecraft.world.phys.Vec3 from = new net.minecraft.world.phys.Vec3(x, at.y() + 16, at.blockZ(0) + 2 * 37);
        net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(x, at.y() + 10, at.blockZ(0) + 2 * 41);
        net.minecraft.world.phys.Vec3 look = new net.minecraft.world.phys.Vec3(x, at.y() + 1, at.blockZ(0) + 2 * 57);
        then(call(() -> {
            ForestStoryClient.cinematic(from, to, look, ticks * 50L + 1000);
            CameraShake.shake((long) (ticks * 50 * 0.75F / speed), 70, 2, true);
            ForestStoryClient.screenErrors(900);
        }), wait(ticks * 3 + 50), call(ForestStoryClient::endCinematic));
    }

    /**
     * Another segment comes back (ForestStory.restore): a camera of its own coming from the playground's side, high over it,
     * gliding down towards its middle while it glitches into being until it holds; then back. PYREFLY FOREST didn't come
     * back whole (its glitch foci, client/GlitchFoci): TV GIRL, who sees it all on her monitors, says so.
     */
    private void segmentComesBack(com.omori.omorimod.headspace.ForestSegments.Segment segment) {
        int ticks = com.omori.omorimod.headspace.ForestStory.RESTORE_TICKS;
        net.minecraft.world.phys.Vec3 look = com.omori.omorimod.headspace.ForestStory.middle(segment);
        net.minecraft.world.phys.Vec3 playground = com.omori.omorimod.headspace.ForestStory.middle(null);
        net.minecraft.world.phys.Vec3 side = playground.subtract(look).multiply(1, 0, 1).normalize();
        net.minecraft.world.phys.Vec3 from = look.add(side.scale(46)).add(0, 30, 0), to = look.add(side.scale(30)).add(0, 18, 0);
        if (segment == com.omori.omorimod.headspace.ForestSegments.Segment.BEACH) {
            // NORTH COAST (its middle out in its sea; its place shared with PYREFLY FOREST's, only one of them drawn: the one
            // the camera is over): from over its own sea, looking back at its beach where its pier starts.
            look = com.omori.omorimod.deepwell.DeepWell.shore();
            from = com.omori.omorimod.deepwell.DeepWell.overSea(1.5, 24);
            to = com.omori.omorimod.deepwell.DeepWell.overSea(5, 14);
        }
        net.minecraft.world.phys.Vec3 lookAt = look, camFrom = from, camTo = to;
        then(call(() -> {
            ForestStoryClient.cinematic(camFrom, camTo, lookAt, ticks * 50L + 1000);
            CameraShake.shake((long) (ticks * 50 * 0.75F / speed), 70, 2, true);
            ForestStoryClient.screenErrors(900);
        }), wait(ticks * 3 + 50), call(ForestStoryClient::endCinematic));
        if (segment == com.omori.omorimod.headspace.ForestSegments.Segment.PYREFLY) {
            then(wait(20), message(Component.literal("TV GIRL"), storyLine("pyrefly_back.0")),
                    message(Component.literal("TV GIRL"), storyLine("pyrefly_back.1")));
        }
    }

    /**
     * MARI's lemonade stand (headspace/MariShop): "OMORI, check this out!" from nowhere, OMORI turned away from the stand
     * (its back to it, still); her glitch at the stand (MARI_LEMONADE_SHOW), OMORI turns to it: there she is behind its
     * counter: her famous lemonade, the first one free; half price for her great brother.
     */
    private void lemonade() {
        net.minecraft.world.phys.Vec3 counter = com.omori.omorimod.headspace.MariShop.counter();
        net.minecraft.client.player.LocalPlayer p = Minecraft.getInstance().player;
        float toward = p == null ? 0 : (float) Math.toDegrees(Math.atan2(-(counter.x - p.getX()), counter.z - p.getZ()));
        then(wait(10), call(() -> ForestStoryClient.lookAbout(toward + 180, 0)), wait(40),
                message(storyLine("lemonade.0")), wait(80),
                send(WhiteSpaceActionPayload.Action.MARI_LEMONADE_SHOW),
                call(() -> {
                    ForestStoryClient.focus(counter, 35);
                    CameraShake.shake((long) (300 / speed), 60, 1.5F, true);
                }), wait(70),
                message(storyLine("lemonade.1")), message(storyLine("lemonade.2")), call(ForestStoryClient::unfocus));
    }

    /** The stand left after a lemonade: did OMORI like it? She'll open her own shop! A blink of black: she is with OMORI again. */
    private void lemonadeAfter() {
        then(wait(10), message(storyLine("lemonade_after.0")), message(storyLine("lemonade_after.1")),
                fade(1, 3), send(WhiteSpaceActionPayload.Action.MARI_LEMONADE_BACK), wait(8), fade(0, 6));
    }

    /** Near KITE KID's kite with "Mari?" (headspace/Kite): she points it out, OMORI turns to it. */
    private void kiteLook() {
        net.minecraft.world.phys.Vec3 kite = net.minecraft.world.phys.Vec3.atBottomCenterOf(com.omori.omorimod.headspace.Kite.spot());
        then(wait(5), call(() -> ForestStoryClient.focus(kite, 25)), message(storyLine("kite_look.0")), call(ForestStoryClient::unfocus));
    }

    /** KITE KID's kite taken (headspace/Kite): afraid of something; in OMORI's IMPORTANT things; "Mari?"'s word if she is there. */
    private void kiteTaken(boolean mari) {
        then(wait(5), message(storyLine("kite.0")), message(storyLine("kite.1")));
        if (mari) {
            then(message(storyLine("kite.mari")));
        }
    }

    /**
     * Frames (OMORI's, 60 a second): the camera turning to her, then on her before she speaks; her line's last letter shown
     * (then cut off). Her line typed a little slower than OMORI's (each letter heard), to be read before it is cut off.
     */
    private static final int DELETED_TURN = 30, DELETED_BEFORE = 40, DELETED_CUT = 9;
    private static final float DELETED_PACE = 2;

    /** DADDY LONGLEGS's lines (headspace/DaddyLongLegs): on the glitched bridge, ten of them. */
    private static final String DADDY = "headspace." + OmoriMod.MOD_ID + ".daddy.";
    private static final int DADDY_BRIDGE_LINES = 10;

    private static Component daddyName() {
        return Component.translatable(DADDY + "name");
    }

    /**
     * Up to the glitched bridge's break: OMORI's eyes on DADDY LONGLEGS past it, his back to it; what he says; he glitches
     * away (as "Mari?" is deleted: client/DaddyLongLegsClient, GlitchBridgeClient), to the playground; then back.
     */
    private void daddyBridge() {
        boxLow = true;
        net.minecraft.world.phys.Vec3 head = com.omori.omorimod.headspace.GlitchBridge.daddy().add(0, 4.4, 0);
        then(call(() -> ForestStoryClient.focus(head, 50)), wait(60));
        for (int i = 0; i < DADDY_BRIDGE_LINES; i++) {
            then(message(daddyName(), Component.translatable(DADDY + "bridge." + i)));
        }
        then(send(WhiteSpaceActionPayload.Action.DADDY_LEAVE_BRIDGE), wait(com.omori.omorimod.headspace.DaddyLongLegsEntity.GLITCH_TICKS * 3 + 40),
                call(ForestStoryClient::unfocus), wait(10));
    }

    /**
     * DADDY LONGLEGS down in the DEEP WELL (deepwell/DeepWellDaddy): glitching into being as at the playground, OMORI's eyes
     * snapping round to him as he comes; what he says about this place, its holes, the two realms; glitching away as there.
     */
    private void daddyDeepWell(int id) {
        boxLow = true;
        // (A moment for him to be here on this client too: his scene's word can come before he does. Then OMORI's eyes on
        // him, and nothing of the sea's between them and him meanwhile: DeepWellDecor.)
        then(wait(8), call(() -> {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.world.entity.Entity daddy = mc.level == null ? null : mc.level.getEntity(id);
            net.minecraft.world.phys.Vec3 head = daddy != null ? daddy.position().add(0, 4.0, 0)
                    : mc.player == null ? net.minecraft.world.phys.Vec3.ZERO : mc.player.getEyePosition().add(mc.player.getLookAngle().scale(6));
            ForestStoryClient.focus(head, 12);
            DeepWellDecor.clearFor(id);
        }), wait(com.omori.omorimod.headspace.DaddyLongLegsEntity.GLITCH_TICKS * 3 + 20));
        for (int i = 0; i < com.omori.omorimod.deepwell.DeepWellDaddy.LINES; i++) {
            then(message(daddyName(), Component.translatable(DADDY + "deep_well." + i)));
        }
        then(send(WhiteSpaceActionPayload.Action.DADDY_DEEP_WELL_LEAVE), wait(com.omori.omorimod.headspace.DaddyLongLegsEntity.GLITCH_TICKS * 3 + 30),
                call(() -> {
                    ForestStoryClient.unfocus();
                    DeepWellDecor.clearFor(-1);
                }), wait(10));
    }

    private static final String ABYSS = "abyss." + OmoriMod.MOD_ID + ".";

    /** A ray of light down in THE ABYSS (abyss/TheAbyss, where OMORI's HITCHHIKER waits): leave it? (yes: abyss/TheAbyss.up). */
    private void abyssLight() {
        boxLow = true;
        then(message(Component.translatable(ABYSS + "light.0")));
        then(message(Component.translatable(ABYSS + "light.1"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice == 0) {
                now(send(WhiteSpaceActionPayload.Action.ABYSS_LEAVE));
            }
        }));
    }

    /**
     * The red sphere's scene (frames, 60 a second): the camera's glide out to one side; held on it; after it is gone;
     * back in OMORI's head before TV GIRL's ring; her ring before she speaks.
     */
    private static final int ORB_GLIDE = 75, ORB_HOLD = 50, ORB_AFTER = 75, ORB_BACK = 35, ORB_RING = 45;
    /** TV GIRL's lines when she calls after it, and at her TV about what she made of it (LadderStory, "tv_girl_followups"). */
    public static final int ORB_CALL_LINES = 2, FOLLOW_UPS_LINES = 5;

    /**
     * THE ABYSS's red sphere come up to (abyss/RedOrb; the user's): the camera out of OMORI's head to one side of the two
     * of them, OMORI's eyes on it; it gathers itself, shaking, and bursts (glass breaking, the cave shaken hard), its
     * pieces thrown about where it hung; then they are drawn into OMORI, quickly (client/RedOrbRenderer.absorb,
     * client/OrbBurst; OMORI itself seen shrinking from it, then thrown open as they pour into it:
     * client/FollowUpClient.absorbing); a red flash where the last of them went in, errors across the screen; back in
     * OMORI's head. TV GIRL's call: a very short ring; what did OMORI do? Her computer's screen is flooded with errors;
     * come back when there is time (her sign over her TV until then: client/TvGirlQuest; LadderStory.touchTv).
     */
    private void abyssOrb() {
        boxLow = true;
        net.minecraft.world.phys.Vec3 orb = com.omori.omorimod.abyss.RedOrb.middle();
        // (Frames: until it bursts; from then until its pieces begin to be drawn in; from then until the last of them is in.)
        int gathers = OrbBurst.CHARGE_MS * 60 / 1000, hangs = OrbBurst.HANG_MS * 60 / 1000;
        int drawn = (int) (RedOrbRenderer.ABSORB_MS * 60 / 1000) - gathers - hangs;
        then(call(() -> {
            var player = Minecraft.getInstance().player;
            if (player == null) {
                return;
            }
            net.minecraft.world.phys.Vec3 chest = player.position().add(0, player.getBbHeight() * 0.65, 0);
            ForestStoryClient.focus(orb, 25);
            ForestStoryClient.cinematic(player.getEyePosition(), null, orbShot(player, orb), orb, chest.lerp(orb, 0.45), ORB_GLIDE * 1000L / 60);
            play(ModSounds.MARI_DISTORT, 0.6F);
        }), wait(ORB_GLIDE + ORB_HOLD), call(() -> {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                RedOrbRenderer.absorb(player.position().add(0, player.getBbHeight() * 0.65, 0));
                FollowUpClient.absorbing(player);
            }
            // It gathers itself: the cave shaking more and more.
            CameraShake.shake((long) (OrbBurst.CHARGE_MS / speed), 45, 0.9F, false);
            play(ModSounds.WHITE_SPACE_RUMBLE, 0.5F);
        }), wait(gathers), call(() -> {
            // It bursts: white over everything for a moment, glass breaking, the cave shaken hard.
            white.to(0.45F, 1);
            CameraShake.shake((long) (340 / speed), 40, 3.2F, true);
            named("blackspace.se.se_glass_break", 0.8F, 1);
            named("blackspace.se.ba_scatter", 1, 0.9F);
        }), wait(3), call(() -> white.to(0, 10)), wait(hangs - 3), call(() -> {
            // Its pieces drawn into OMORI.
            CameraShake.shake((long) ((RedOrbRenderer.ABSORB_MS - OrbBurst.CHARGE_MS - OrbBurst.HANG_MS) / speed), 60, 1.3F, false);
            named("something.se.ba_something_engulf", 1.1F, 1);
        }), wait(drawn), call(() -> {
            ForestStoryClient.screenErrors(900);
            CameraShake.shake((long) (400 / speed), 50, 2.6F, true);
            named("blackspace.se.se_impact2", 1, 1);
        }), wait(ORB_AFTER), call(ForestStoryClient::endCinematic), call(ForestStoryClient::unfocus), wait(ORB_BACK),
                call(() -> named("headspace.tv_girl_call", 1, 1)), wait(ORB_RING));
        for (int i = 0; i < ORB_CALL_LINES; i++) {
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl.orb_call." + i)));
        }
    }

    /**
     * Where the camera goes to see OMORI and the sphere from one side (client/SideShot): a little up, a little behind OMORI
     * too (the sphere beyond it, three quarters on), as far out as the cave lets it.
     */
    private static net.minecraft.world.phys.Vec3 orbShot(net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.Vec3 orb) {
        return SideShot.of(player, player.position().add(0, player.getBbHeight() * 0.65, 0), orb, com.omori.omorimod.abyss.RedOrb.FLOOR.y + 3.3,
                0.35, 6.5, 5.5, 4.5, 3.5, 2.6);
    }

    /**
     * TV GIRL's house touched with the red sphere absorbed (LadderStory.touchTv; the user's): finally, she waited for
     * ages; she analysed all the code OMORI recovered; that ENERGY bar that charges when it gets hit was supposed to be
     * for strong follow-ups; their format was corrupted, so she remade them with what she had; they are used as its other
     * skills are, with no conventional outcome. Over: OMORI has its follow-ups (LadderStory.finished), her sign gone.
     */
    private void tvGirlFollowUps() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30)));
        }
        girlComes();
        for (int i = 0; i < FOLLOW_UPS_LINES; i++) {
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl.followups." + i)));
        }
        then(sound(ModSounds.ITEM_GET, 1), message(storyLine("tv_girl.followups.got")), call(ForestStoryClient::unfocus));
    }

    /**
     * ABBI beaten (abyss/AbbiEntity), as in OMORI (sidequest_dreamworld_tentacle): OMORI's eyes on her; she is sorry, she is
     * eight small pools across HEADSPACE, she brings offerings there; she begs to be forgiven: YES or NO (no way out of it).
     * Forgiven, she thanks it ("Thank you... DREAMER..." in OMORI; here she calls it OMORI: the user's); not, she fades away
     * (ABBI'S EYE left: abyss/AbbiEntity).
     */
    private void abbiBeaten(int id) {
        boxLow = true;
        Component name = Component.translatable(ABYSS + "abbi.name");
        then(wait(6), call(() -> {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.world.entity.Entity abbi = mc.level == null ? null : mc.level.getEntity(id);
            net.minecraft.world.phys.Vec3 face = abbi != null ? abbi.position().add(0, com.omori.omorimod.abyss.AbbiEntity.EYE, 0)
                    : mc.player == null ? net.minecraft.world.phys.Vec3.ZERO : mc.player.getEyePosition().add(mc.player.getLookAngle().scale(6));
            ForestStoryClient.focus(face, 12);
        }), wait(16));
        then(message(name, Component.translatable(ABYSS + "abbi.sorry")));
        then(message(name, Component.translatable(ABYSS + "abbi.pools")));
        then(message(name, Component.translatable(ABYSS + "abbi.offerings")));
        then(message(name, Component.translatable(ABYSS + "abbi.beg"), List.of(line("yes"), line("no")), -1, choice -> {
            if (choice == 0) {
                now(send(WhiteSpaceActionPayload.Action.ABBI_FORGIVE), message(name, Component.translatable(ABYSS + "abbi.thanks")),
                        call(ForestStoryClient::unfocus), wait(6));
            } else {
                now(send(WhiteSpaceActionPayload.Action.ABBI_KILL), wait(com.omori.omorimod.abyss.AbbiEntity.DIE * 3 - 30),
                        call(ForestStoryClient::unfocus), wait(6));
            }
        }));
    }

    /** One of his lines at the playground (his question; what he found; that he is keeping it for someone; nothing lost). */
    private void daddyLine(String key) {
        boxLow = true;
        net.minecraft.world.phys.Vec3 head = com.omori.omorimod.headspace.DaddyLongLegs.spot().add(0, 4.2, 0);
        then(call(() -> ForestStoryClient.focus(head, 25)), wait(10), message(daddyName(), Component.translatable(DADDY + key)),
                call(ForestStoryClient::unfocus));
    }

    /** Asked for something: his goodbye; he glitches away, OMORI's eyes on him; the countdown left where he stood. */
    private void daddyGoodbye() {
        boxLow = true;
        net.minecraft.world.phys.Vec3 head = com.omori.omorimod.headspace.DaddyLongLegs.spot().add(0, 4.2, 0);
        then(call(() -> ForestStoryClient.focus(head, 25)), wait(10), message(daddyName(), Component.translatable(DADDY + "goodbye")),
                send(WhiteSpaceActionPayload.Action.DADDY_LEAVE), wait(com.omori.omorimod.headspace.DaddyLongLegsEntity.GLITCH_TICKS * 3 + 30),
                call(ForestStoryClient::unfocus), wait(10));
    }

    /** WEEPING WILLOW's lines (her name and what she says, glitched past reading: {@link #garbled}), and how long each shows (frames). */
    private static final String WILLOW = "headspace." + OmoriMod.MOD_ID + ".willow.";
    private static final int[] WILLOW_LINES = {140, 150, 100};

    /**
     * Up to PYREFLY FOREST's pond's sparkle (headspace/WeepingWillow): OMORI's eyes on the water as it stirs, then on her as
     * she rises out of it, glitched past knowing (client/WeepingWillowClient); what she says, glitched past reading; its
     * eyes following her back down; then back.
     */
    private void weepingWillow() {
        boxLow = true;
        net.minecraft.world.phys.Vec3 pond = com.omori.omorimod.headspace.WeepingWillow.pond();
        int stirring = (int) (WeepingWillowClient.STIRRING * 60 / 1000), risen = (int) (WeepingWillowClient.RISEN * 60 / 1000),
                sinks = (int) (WeepingWillowClient.SINKS * 60 / 1000), over = (int) (WeepingWillowClient.OVER * 60 / 1000);
        int talk = 0;
        for (int frames : WILLOW_LINES) talk += frames + 10;
        then(call(() -> ForestStoryClient.focus(pond.add(0, 0.2, 0), 40)), wait(stirring),
                call(() -> ForestStoryClient.focus(pond.add(0, 3.2, 0), risen - stirring)), wait(risen - stirring + 10));
        for (int i = 0; i < WILLOW_LINES.length; i++) {
            then(garbled(Component.translatable(WILLOW + "name").getString(), Component.translatable(WILLOW + i).getString(), WILLOW_LINES[i]), wait(10));
        }
        then(wait(Math.max(0, sinks - risen - 10 - talk)), call(() -> ForestStoryClient.focus(pond.add(0, 0.4, 0), 40)),
                wait(over - sinks + 10), call(ForestStoryClient::unfocus), wait(10));
    }

    /**
     * Something said past reading, for {@code frames}: who says it and what, glitched anew every moment (most of its letters
     * the glitch's, struck out, in its colours), there at once, gone at once.
     */
    private Step garbled(String speaker, String plain, int frames) {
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
     * Past PYREFLY FOREST's web with "Mari?" the first time (headspace/MariPyrefly): OMORI's eyes turned to her; "OMORI,
     * I don't fe-", cut off, the box gone at once; she is deleted (client/glitch/MariDeletion) while the camera stays on
     * her; then back.
     */
    private void mariDeleted(int id) {
        // (Its box down low: all of her seen over it.)
        boxLow = true;
        then(wait(5), call(() -> {
            var level = Minecraft.getInstance().level;
            var mari = level == null ? null : level.getEntity(id);
            if (mari != null) {
                ForestStoryClient.focus(mari.getEyePosition(), DELETED_TURN);
            }
        }), wait(DELETED_TURN + DELETED_BEFORE), cutOff(storyLine("mari_deleted.0"), DELETED_PACE, DELETED_CUT),
                send(WhiteSpaceActionPayload.Action.MARI_DELETE),
                wait(com.omori.omorimod.headspace.MariPyrefly.EFFECT_TICKS * 3 + 45), call(ForestStoryClient::unfocus), wait(15));
    }

    /**
     * A line cut off: typed out ({@code pace} frames a letter), and a few frames after its last letter the box is gone at
     * once (no key waited for, no closing), as if what said it was.
     */
    private Step cutOff(Component text, float pace, int after) {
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

    /** Past the playground's MAILBOX with her: the screen black, what she does (OMORI only hears it). */
    private void mailboxTaken() {
        then(fadeOut(), send(WhiteSpaceActionPayload.Action.MARI_MAILBOX_TAKE), wait(20), message(storyLine("mailbox_taken.0")), wait(10), fadeIn());
    }

    // ---------------------------------------------------------------- the way up to OTHERWORLD (headspace/LadderStory)

    /** Frames (OMORI's, 60 a second): its eyes going up, the sky glitching before the house, its fall, black, the light back. */
    private static final int SKY_LOOK = 120, SKY_GLITCH = 300, SKY_FALL = 150, SKY_BLACK = 600, SKY_LIGHT = 240;
    /** The camera gliding to TV GIRL's house by the way out, and on it a while. */
    private static final int TV_GLIDE = 240, TV_HOLD = 120;
    /** A skill learned's name, as OMORI writes it (\c[1]). */
    private static final int SKILL_COLOUR = 0x5CC8FF;

    /**
     * Afraid of heights at the ladder up to OTHERWORLD, or of spiders before the web into PYREFLY FOREST, "Mari?" by OMORI:
     * what she says; the fear holding on, then bursting away (OMORI's own Ladder Scene: its picture gone big, BA_calmdown,
     * the screen white): overcome, "You are no longer afraid of heights."
     */
    private void fearOvercome(String fear) {
        then(wait(20), message(storyLine(fear + ".0")), wait(90),
                call(HeadspaceClient::subside), sound(ModSounds.HEADSPACE_CALM_DOWN, 1), send(WhiteSpaceActionPayload.Action.FEAR_OVERCOME),
                tint(1, 1), tint(0, 140), wait(120), message(storyLine(fear + ".1")));
    }

    /**
     * Near the ladder's top: OMORI holding on, its eyes up to the sky; it remembers; OBSERVE learned; the sky glitching
     * harder and harder; "Mari?" from below: "OMORI, watch out!" as TV GIRL's house glitches into being over it and
     * comes down on it: black. Ten seconds; the light coming back at the playground's picnic, "Mari?" by it: her cookies
     * until it is well, what happened; the camera on the house by the way out. OMORI still sat.
     */
    private void sky() {
        then(call(LadderClient::hold), call(() -> LadderClient.lookUp(SKY_LOOK)), wait(SKY_LOOK + 30),
                message(storyLine("sky.0")),
                sound(ModSounds.ITEM_GET, 1), send(WhiteSpaceActionPayload.Action.LADDER_OBSERVE),
                message(storyLine("sky.observe", Component.literal("OBSERVE").withColor(SKILL_COLOUR))),
                wait(30), call(LadderClient::glitch), wait(SKY_GLITCH),
                call(() -> LadderClient.fall(SKY_FALL)), watchOut(),
                send(WhiteSpaceActionPayload.Action.LADDER_FALLEN), call(LadderClient::stop), wait(SKY_BLACK),
                send(WhiteSpaceActionPayload.Action.LADDER_COOKIES), fade(0, SKY_LIGHT),
                f -> wellAgain() || f > 1500,
                message(storyLine("sky.wake.0")), message(storyLine("sky.wake.1")), message(storyLine("sky.wake.2")),
                message(storyLine("sky.wake.3")),
                call(WhiteSpaceSceneScreen::showTv), wait(TV_GLIDE + TV_HOLD), call(ForestStoryClient::endCinematic), wait(10));
    }

    /** "OMORI, watch out!" from below while the house comes down on it; black as it lands, the line gone with it. */
    private Step watchOut() {
        Step line = message(storyLine("sky.watch_out"));
        return f -> {
            if (!LadderClient.landing()) {
                line.update(f);
                return false;
            }
            message = null;
            black.to(1, 1);
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(ModSounds.MARI_TV_OFF.get(), 0.8F, 1));
            return true;
        };
    }

    /** Whether OMORI is well again (its HEART full). */
    private static boolean wellAgain() {
        var player = Minecraft.getInstance().player;
        return player != null && player.getHealth() >= player.getMaxHealth() - 0.01F;
    }

    /** The camera from OMORI's eyes to TV GIRL's house, by the playground's way out (its portal beside it). */
    private static void showTv() {
        net.minecraft.world.phys.Vec3 tv = com.omori.omorimod.headspace.LadderStory.tvSpot()
                .add(0, com.omori.omorimod.headspace.TvHouseEntity.TALL * 0.55, 0);
        net.minecraft.world.phys.Vec3 look = tv.lerp(com.omori.omorimod.headspace.ForestStory.portal(), 0.25);
        net.minecraft.world.phys.Vec3 seat = com.omori.omorimod.headspace.LadderStory.omoriSeat().add(0, 1.2, 0);
        net.minecraft.world.phys.Vec3 toTv = look.subtract(seat).multiply(1, 0, 1).normalize();
        ForestStoryClient.cinematic(seat, look.subtract(toTv.scale(9)).add(0, 2, 0), look, TV_GLIDE * 1000L / 60);
    }

    /** TV GIRL's lines when her house is touched; how long her picture takes to come (its static, then her). */
    private static final int TV_GIRL_LINES = 4, TV_GIRL_COMES = 45;
    /** With "Mari?" there, what they say after (who says each: hers, or TV GIRL's). */
    private static final boolean[] TV_GIRL_MARI_SAYS = {true, false, true, false, false, true, false, false};
    /** The camera out of OMORI's head round the house to its cord at the end (frames, 60 a second), and on it. */
    private static final int TV_CABLE_GLIDE = 150, TV_CABLE_HOLD = 120;
    /**
     * The way round (the house's pixels: across its front, up, out of its front): over its left (seen from the front), to
     * behind it, its eyes going from its screen to the cord.
     */
    private static final net.minecraft.world.phys.Vec3 TV_SCREEN = new net.minecraft.world.phys.Vec3(0, 30, 17),
            TV_CABLE_VIA = new net.minecraft.world.phys.Vec3(-76, 100, 10),
            TV_CABLE_SHOT = new net.minecraft.world.phys.Vec3(-12, 52, -86), TV_CABLE_LOOK = new net.minecraft.world.phys.Vec3(-26, 2, -32);

    /**
     * TV GIRL's house touched (LadderStory.touchTv): shaking, static, then TV GIRL on its screen; OMORI, startled, hops
     * back from it to before its screen's middle (LadderStory.hopBack: as far as one sees it all from), its eyes on the
     * screen; she looks out at OMORI, asking where she is (her name over each line). With "Mari?" there ({@code mari}),
     * their talk after (TV GIRL can't see them: glitches, screens, computers; a giant television fallen on the VAST FOREST;
     * too much coffee; how does she get out; "I'm Mari, and he's my little bro-" "OMORI?": a "players" tab on a screen,
     * stuck on "waiting for server"; what does it all mean?); the camera out of OMORI's head round the house to its cord,
     * unplugged behind it: over. (TV GIRL moving as each line is said: TvHouseRenderer, tv_house/tv_girl.json.)
     */
    private void tvGirl(boolean mari) {
        // (Its message box down low: where it usually is, it would cover her.)
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> {
                var player = Minecraft.getInstance().player;
                ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30);
                if (player != null) {
                    net.minecraft.world.phys.Vec3 hop = com.omori.omorimod.headspace.LadderStory.hopBack(tv, player.position());
                    if (hop.lengthSqr() > 0) {
                        player.setDeltaMovement(hop);
                    }
                }
            }));
        }
        girlComes();
        for (int i = 0; i < TV_GIRL_LINES; i++) {
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl." + i)));
        }
        if (mari) {
            for (int i = 0; i < TV_GIRL_MARI_SAYS.length; i++) {
                then(message(TV_GIRL_MARI_SAYS[i] ? null : Component.literal("TV GIRL"), storyLine("tv_girl.with_mari." + i)));
            }
            if (tv != null) {
                then(call(() -> {
                    var player = Minecraft.getInstance().player;
                    if (player != null) {
                        ForestStoryClient.cinematic(player.getEyePosition(), TvHouseRenderer.world(tv, TV_CABLE_VIA), TvHouseRenderer.world(tv, TV_CABLE_SHOT),
                                TvHouseRenderer.world(tv, TV_SCREEN), TvHouseRenderer.world(tv, TV_CABLE_LOOK), TV_CABLE_GLIDE * 1000L / 60);
                    }
                }), wait(TV_CABLE_GLIDE + TV_CABLE_HOLD));
            }
        }
        then(call(ForestStoryClient::endCinematic), call(ForestStoryClient::unfocus));
    }

    /**
     * TV GIRL's house's cord's scene (frames, 60 a second): the screen going black and back; OMORI's walk with the plug (at
     * most); its arm reaching out; everything glitching till it holds; after.
     */
    private static final int TV_CORD_FADE = 20, TV_CORD_WALK_MOST = 420, TV_CORD_REACH = 20, TV_CORD_SURGE = 300, TV_CORD_AFTER = 80;
    /** How long the camera's eyes take to go from where OMORI takes the plug to where it plugs it in (ms: the walk's). */
    private static final long TV_CORD_PAN_MS = 1800;
    /**
     * The camera on it (the house's pixels): before the house, off to its left a little, up (its screen on the right, the
     * grass block on the left, OMORI coming along between them from behind its left side); its eyes from where OMORI takes
     * the plug (behind the house's left side) to between the house and the block, where it plugs it in.
     */
    private static final net.minecraft.world.phys.Vec3 TV_CORD_CAMERA = new net.minecraft.world.phys.Vec3(-58, 42, 104),
            TV_CORD_LOOK_FROM = new net.minecraft.world.phys.Vec3(-40, 14, -40), TV_CORD_LOOK = new net.minecraft.world.phys.Vec3(-46, 14, 6);

    /**
     * The red hand's plug touched (LadderStory.touchPlug): "Connect to" the world being played (its name as the file it is,
     * glitched as can be: TvCordClient.worldName)? YES, or NO, which can't be (it glitches into YES, as when "Mari?" asks
     * OMORI to join her). Black; OMORI behind the house, its plug in hand (TV_CORD_TAKE); the camera before the house's
     * left side as OMORI walks with it to the grass block by it, the cord after it; its arm out: plugged in (TV_CORD_PLUG).
     * Everything glitching, the house and the block hardest, dying down till they hold (TvCordClient.surge); calm.
     */
    private void tvCord() {
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        Component where = storyLine("tv_cord.ask", TvCordClient.worldName());
        Step ask = message(where, List.of(line("yes"), line("no")), -1, null);
        then(f -> {
            boolean done = ask.update(f);
            Message m = message;
            if (m != null && m.text == where) {
                m.forbidden = 1;
                m.instead = 0;
                glitching(m);
            }
            return done;
        });
        if (tv == null) {
            return;
        }
        then(fade(1, TV_CORD_FADE), send(WhiteSpaceActionPayload.Action.TV_CORD_TAKE), wait(TV_CORD_FADE),
                call(() -> {
                    net.minecraft.world.phys.Vec3 camera = TvHouseRenderer.world(tv, TV_CORD_CAMERA);
                    ForestStoryClient.cinematic(camera, null, camera, TvHouseRenderer.world(tv, TV_CORD_LOOK_FROM), TvHouseRenderer.world(tv, TV_CORD_LOOK),
                            TV_CORD_PAN_MS);
                    TvCordClient.walk(com.omori.omorimod.headspace.LadderStory.cordStand(tv), com.omori.omorimod.headspace.LadderStory.cordBlock());
                }),
                fade(0, TV_CORD_FADE),
                // (Its own pace, as the walk's: not the scene's.)
                f -> TvCordClient.arrived() || f > TV_CORD_WALK_MOST * speed,
                call(() -> {
                    var player = Minecraft.getInstance().player;
                    if (player != null) {
                        // (Its left hand, the plug's: TvHouseRenderer.)
                        player.swing(net.minecraft.world.InteractionHand.OFF_HAND);
                    }
                    TvCordClient.reach((long) (TV_CORD_REACH * 1000 / 60F / speed));
                }), wait(TV_CORD_REACH), send(WhiteSpaceActionPayload.Action.TV_CORD_PLUG),
                call(() -> TvCordClient.surge((long) (TV_CORD_SURGE * 1000 / 60F / speed))), wait(TV_CORD_SURGE),
                sound(ModSounds.HEADSPACE_CALM_DOWN, 1), wait(TV_CORD_AFTER), call(ForestStoryClient::endCinematic));
    }

    /**
     * Her monitors' scene (frames, 60 a second): her coming up to her screen; static, then her camera's picture; her
     * cameras going round (at most: they go on); her typing (at most), its error read; the camera gliding to the RECYCLING
     * MACHINE; her request typed over it (at most), read.
     */
    private static final int MONITORS_CLOSE = 130, MONITORS_TUNE = 50, MONITORS_ROUND = 90, MONITORS_TYPE_MOST = 420, MONITORS_ERROR = 110,
            MONITORS_GLIDE = 150, MONITORS_EDIT_MOST = 900, MONITORS_EDIT_HOLD = 70;
    /**
     * The camera on the RECYCLING MACHINE (its pixels: across, up, out of its front): before it, a little up; its eyes on
     * its top, under her window over it.
     */
    private static final net.minecraft.world.phys.Vec3 MACHINE_SHOT = new net.minecraft.world.phys.Vec3(com.omori.omorimod.recycle.RecycleMachine.MIDDLE_PX, 44, 104),
            MACHINE_LOOK = new net.minecraft.world.phys.Vec3(com.omori.omorimod.recycle.RecycleMachine.MIDDLE_PX, 58, -6);

    /**
     * TV GIRL's house touched once its cord is plugged into the grass block (LadderStory.touchTv): she doesn't know what
     * happened, all her monitors came on; let her try to... she comes up to her screen till only her head shows: static all
     * over it, its sound, then OMORI from behind on it, as in third person, an old television's picture (TvGirlMonitors,
     * TvFeed): it's working, is that OMORI? Static again: other players' cameras (from their eyes,
     * behind them, before them) if there are others about, else OMORI's from all round; then anywhere in the VAST FOREST.
     * She can see everything, better than old re-runs; she can read all the data, as in video games; she wonders if she
     * can... her keys: "/gamemode creative @s" typed into the game's chat on her screen, sent: the error anyone gets without
     * the permissions. She needs perms; OMORI's work is useless unless things are edited from the root; she knows how to
     * restore things, but OMORI will have to do some; for now, it does its thing, she helps meanwhile. Perfect... the camera
     * glides to the RECYCLING MACHINE: over it, she types her REMOTE EXECUTOR's request into its class (TvGirlEdit); there
     * it goes: find the materials, drop them on the machine (most aren't needed, but it will be extra fancy). Over: the
     * machine asks for it (LadderStory.finished: RecycleMachine.typeIn).
     */
    private void tvGirlMonitors() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        net.minecraft.world.phys.Vec3 screen = tv == null ? null : TvHouseRenderer.world(tv, TV_SCREEN);
        if (tv != null) {
            then(call(() -> {
                var player = Minecraft.getInstance().player;
                ForestStoryClient.focus(screen, 30);
                if (player != null) {
                    net.minecraft.world.phys.Vec3 hop = com.omori.omorimod.headspace.LadderStory.hopBack(tv, player.position());
                    if (hop.lengthSqr() > 0) {
                        player.setDeltaMovement(hop);
                    }
                }
            }));
        }
        girlComes();
        then(girlSays(0));
        if (tv != null) {
            then(cue("tv_girl.monitors.close"), wait(MONITORS_CLOSE), call(() -> {
                var player = Minecraft.getInstance().player;
                if (player != null) {
                    TvGirlMonitors.tuneIn(screen, List.of(new TvGirlMonitors.Take(TvGirlMonitors.behind(player), 0)), null);
                }
            }), wait(MONITORS_TUNE));
        }
        then(girlSays(1));
        if (tv != null) {
            then(call(() -> TvGirlMonitors.tuneIn(screen, monitorTakes(), WhiteSpaceSceneScreen::forestTake)), wait(MONITORS_ROUND));
        }
        then(girlSays(2), girlSays(3));
        if (tv != null) {
            then(wait(10), call(TvGirlMonitors::type), f -> TvGirlMonitors.sent() || f > MONITORS_TYPE_MOST * speed, wait(MONITORS_ERROR),
                    cue(null), call(() -> TvGirlMonitors.off(screen)));
        }
        then(girlSays(4), girlSays(5), girlSays(6));
        if (tv != null) {
            then(call(() -> {
                var player = Minecraft.getInstance().player;
                if (player != null) {
                    net.minecraft.world.phys.Vec3 shot = machine(MACHINE_SHOT), eyes = player.getEyePosition();
                    ForestStoryClient.cinematic(eyes, eyes.lerp(shot, 0.5).add(0, 5, 0), shot, screen, machine(MACHINE_LOOK),
                            MONITORS_GLIDE * 1000L / 60);
                }
            }), wait(MONITORS_GLIDE), call(TvGirlEdit::start), f -> TvGirlEdit.done() || f > MONITORS_EDIT_MOST * speed, wait(MONITORS_EDIT_HOLD));
        }
        then(girlSays(7), call(TvGirlEdit::fade));
        if (tv != null) {
            // (Its window gone first.)
            then(wait(60));
        }
        then(call(ForestStoryClient::endCinematic), call(ForestStoryClient::unfocus));
    }

    /** After her monitors' scene, touched again: TV GIRL looks out and reminds OMORI of the machine. */
    private void tvGirlRemind() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30)));
        }
        girlComes();
        then(message(Component.literal("TV GIRL"), storyLine("tv_girl.remind.0")), call(ForestStoryClient::unfocus));
    }

    /** TV GIRL's lines in her REMOTE EXECUTOR's talk (for now: the user writes them later). */
    private static final int EXECUTOR_LINES = 3;

    /**
     * OMORI has her REMOTE EXECUTOR, touched again: TV GIRL talks it through (the first time: only then can it be used,
     * LadderStory.finished); after that, a word of hers ({@code again}).
     */
    private void tvGirlExecutor(boolean again) {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30)));
        }
        girlComes();
        if (again) {
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl.executor_again.0")));
        } else {
            for (int i = 0; i < EXECUTOR_LINES; i++) {
                then(message(Component.literal("TV GIRL"), storyLine("tv_girl.executor." + i)));
            }
        }
        then(call(ForestStoryClient::unfocus));
    }

    /**
     * Her REMOTE EXECUTOR used once, touched again: TV GIRL asks if OMORI saw how cool it is; more to come as she learns
     * how this world works; meanwhile, come to her to see others' gameplay (LadderStory.finished: her offer from now on).
     */
    private void tvGirlCool() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30)));
        }
        girlComes();
        then(message(Component.literal("TV GIRL"), storyLine("tv_girl.cool.0")),
                message(Component.literal("TV GIRL"), storyLine("tv_girl.cool.1")), call(ForestStoryClient::unfocus));
    }

    /** YES to some gameplay: the camera's glide up to her screen (frames), and where it ends (the house's pixels: before it, filling the view). */
    private static final int TV_ZOOM = 50;
    private static final net.minecraft.world.phys.Vec3 TV_ZOOM_TO = new net.minecraft.world.phys.Vec3(0, 30, 17 + 12);

    /**
     * After her word on it, touched again: nothing new yet; does OMORI want to see some sick gameplay? NO: "Boring...".
     * YES: the camera glides up to her screen, into it: her TV's channels (TvStreamClient: once this is over).
     */
    private void tvGirlGameplay() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        net.minecraft.world.phys.Vec3 screen = tv == null ? null : TvHouseRenderer.world(tv, TV_SCREEN);
        if (screen != null) {
            then(call(() -> ForestStoryClient.focus(screen, 30)));
        }
        girlComes();
        then(message(Component.literal("TV GIRL"), storyLine("tv_girl.gameplay.0"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice != 0 || tv == null) {
                now(message(Component.literal("TV GIRL"), storyLine("tv_girl.gameplay.no")), call(ForestStoryClient::unfocus));
                return;
            }
            now(call(() -> {
                var player = Minecraft.getInstance().player;
                if (player != null) {
                    TvStreamClient.zoom();
                    ForestStoryClient.cinematic(player.getEyePosition(), TvHouseRenderer.world(tv, TV_ZOOM_TO), screen, TV_ZOOM * 1000L / 60);
                }
            }), wait(TV_ZOOM), call(() -> TvStreamClient.lookInto(tv.getId())));
        }));
    }

    /**
     * Her word on DADDY LONGLEGS due (ForestStoryClient: "fx:tv_girl_daddy", the server's, just before her scene: the first
     * time this player talks to her since he came to the playground, headspace/DaddyLongLegs.tvGirlAsks).
     */
    private static boolean girlOnDaddy;

    public static void girlOnDaddy() {
        girlOnDaddy = true;
    }

    /** TV GIRL coming to her screen; if her word on DADDY LONGLEGS is due, it first (then what she says as ever). */
    private void girlComes() {
        then(wait(TV_GIRL_COMES));
        if (girlOnDaddy) {
            girlOnDaddy = false;
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl.daddy")));
        }
    }

    /** TV GIRL's line {@code n} in her monitors' scene (her name over it). */
    private Step girlSays(int n) {
        return message(Component.literal("TV GIRL"), storyLine("tv_girl.monitors." + n));
    }

    /** A point of the RECYCLING MACHINE's model in the world. */
    private static net.minecraft.world.phys.Vec3 machine(net.minecraft.world.phys.Vec3 px) {
        return com.omori.omorimod.recycle.RecycleMachine.world(px.x, px.y, px.z);
    }

    /**
     * Her cameras going round: other players' about (each from their eyes, behind them, before them), else OMORI's from
     * all round (before it, beside it, high over it, its own eyes, far off).
     */
    private static List<TvGirlMonitors.Take> monitorTakes() {
        Minecraft mc = Minecraft.getInstance();
        var me = mc.player;
        List<TvGirlMonitors.Take> takes = new java.util.ArrayList<>();
        if (me == null || mc.level == null) {
            return takes;
        }
        List<? extends net.minecraft.world.entity.player.Player> others = mc.level.players().stream()
                .filter(p -> p != me && !p.isSpectator()).limit(4).toList();
        if (!others.isEmpty()) {
            for (var other : others) {
                takes.add(new TvGirlMonitors.Take(TvGirlMonitors.eyes(other), 2000));
                takes.add(new TvGirlMonitors.Take(TvGirlMonitors.behind(other), 2000));
                takes.add(new TvGirlMonitors.Take(TvGirlMonitors.before(other), 2000));
            }
        } else {
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.before(me), 2200));
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.aside(me), 2000));
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.over(me), 2000));
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.eyes(me), 1600));
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.far(me), 2200));
        }
        return takes;
    }

    /** Somewhere in the VAST FOREST (nowhere found: far off behind OMORI). */
    private static TvGirlMonitors.Take forestTake() {
        TvFeed.Shot shot = TvGirlMonitors.forest(RANDOM);
        var me = Minecraft.getInstance().player;
        return new TvGirlMonitors.Take(shot != null || me == null ? shot : TvGirlMonitors.far(me), 2400);
    }

    /** It has TV GIRL do her moves for that (a key of tv_house/tv_girl.json's lines, after story's; null: none). */
    private Step cue(@Nullable String key) {
        return call(() -> girlCue = key == null ? null : STORY + key);
    }

    /** What it has TV GIRL do besides its lines' moves (a key of her moves), or null. */
    @Nullable
    public String girlCue() {
        return girlCue;
    }

    /** The house nearest OMORI, or null (none near). */
    @Nullable
    private static com.omori.omorimod.headspace.TvHouseEntity nearestTv() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return null;
        }
        com.omori.omorimod.headspace.TvHouseEntity nearest = null;
        for (var tv : player.level().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, player.getBoundingBox().inflate(24))) {
            if (nearest == null || tv.distanceToSqr(player) < nearest.distanceToSqr(player)) {
                nearest = tv;
            }
        }
        return nearest;
    }

    /** HECTOR's "..." said slowly: each dot a third of a second. */
    private static final float HECTOR_PACE = 20;

    /**
     * Lost on the FOGGY BRIDGE's pier with "Mari?" (headspace/FoggyPier), her line n as OMORI walks: OMORI...; worried
     * about their friends?; ...; scary, but they'll all be together again; KEL wouldn't leave HECTOR for long: out of her
     * pocket, HECTOR's own "..." (slowly, with his face), "Here, OMORI.": in its IMPORTANT things; last, she can see
     * something (OMORI turned to the pier's end and the platform past it, its walkways coming back).
     */
    private void pier(int n) {
        then(wait(10));
        switch (n) {
            case 3 -> then(message(storyLine("pier.3.0")), message(storyLine("pier.3.1")));
            case 4 -> then(message(storyLine("pier.4.0", com.omori.omorimod.item.HectorItem.hector())), sound(ModSounds.MARI_POCKET, 1), wait(40),
                    slowly(Component.literal("HECTOR"), storyLine("pier.4.hector"), HECTOR_PACE), message(storyLine("pier.4.1")),
                    sound(ModSounds.ITEM_GET, 1), message(storyLine("pier.4.got", com.omori.omorimod.item.HectorItem.hector())));
            case 5 -> then(call(() -> ForestStoryClient.focus(FoggyPierClient.reachEnd(), 30)), wait(25), message(storyLine("pier.5")),
                    call(ForestStoryClient::unfocus));
            default -> then(message(storyLine("pier." + n)));
        }
    }

    /**
     * At the pier's end: the dark figure on the platform past it (map 326's event 5), OMORI's eyes on it: 20 frames, it
     * turns left; 40, it turns to OMORI; 50, it fades away (50 frames).
     */
    private void pierFigure() {
        net.minecraft.world.phys.Vec3 at = FoggyPierClient.figure().add(0, 1.2, 0);
        then(call(() -> ForestStoryClient.focus(at, 25)), wait(20), call(() -> FoggyPierClient.figureTurn(4)), wait(40),
                call(() -> FoggyPierClient.figureTurn(2)), wait(50), call(FoggyPierClient::figureFade), wait(FoggyPierClient.FIGURE_FADE_FRAMES + 10),
                call(ForestStoryClient::unfocus));
    }

    private static Component storyLine(String key) {
        return Component.translatable(STORY + key);
    }

    private static Component storyLine(String key, Object... args) {
        return Component.translatable(STORY + key, args);
    }

    private void storyLines(String beat, int count) {
        then(wait(10));
        for (int i = 0; i < count; i++) {
            then(message(storyLine(beat + "." + i)));
        }
    }

    /**
     * "Mari?"'s first words: hello, every-; where is everyone? They were here a moment ago; "let's find them together.
     * Do you want to join me?" YES / NO: NO can't be: it glitches (the camera shaking) into YES. Then she's glad, she'll
     * keep OMORI company.
     */
    private void meet() {
        storyLines("meet", 3);
        Step ask = message(storyLine("meet.3"), List.of(line("yes"), line("no")), -1, null);
        then(f -> {
            boolean done = ask.update(f);
            Message m = message;
            if (m != null && m.text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                    && t.getKey().equals(STORY + "meet.3")) {
                m.forbidden = 1;
                m.instead = 0;
                glitching(m);
            }
            return done;
        });
        for (int i = 4; i < 7; i++) {
            then(message(storyLine("meet." + i)));
        }
    }

    /** A choice that can't be chosen, chosen: it glitches, then it is the other one, and that is chosen. */
    private void glitching(Message m) {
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

    /**
     * Something comes (the RECYCLING MACHINE, the way out): the camera turns to it while it glitches into being (the way
     * out {@code abruptly}: snapped to at once, the camera shaking hard, errors all over the screen); then what "Mari?"
     * says.
     */
    private void comes(String beat, net.minecraft.world.phys.Vec3 at, int appearTicks, int lines, boolean abruptly) {
        int turn = abruptly ? 6 : 45;
        if (abruptly) {
            then(call(ForestStoryClient::portalShock));
        }
        then(call(() -> ForestStoryClient.focus(at, turn)), wait(turn + appearTicks * 3 + (abruptly ? 30 : 0)));
        for (int i = 0; i < lines; i++) {
            // (The way out's: everything held still while she says it.)
            then(abruptly ? held(storyLine(beat + "." + i)) : message(storyLine(beat + "." + i)));
        }
        then(call(ForestStoryClient::unfocus));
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
            TvCordClient.stop();
            TvGirlMonitors.reset();
            TvGirlEdit.stop();
            girlCue = null;
            PacketDistributor.sendToServer(new com.omori.omorimod.network.StoryActionPayload(beat));
            beat = null;
        }
        super.removed();
    }

    // ---------------------------------------------------------------- NEIGHBOR'S ROOM (map 88)

    /** Event 13: "Would you like to make toast?" YES / NO (the toaster's drawings are in the world). */
    private void toaster() {
        then(message(Component.translatable(NEIGHBORS + "toast"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice == 0) {
                now(send(WhiteSpaceActionPayload.Action.TOAST));
            }
        }));
    }

    /**
     * WHITE SPACE's door at the bottom of the room (event 6): "Do you want to go back to WHITE SPACE?" (YES: white over
     * 60 frames, then there), or "You feel the presence of SOMETHING behind the door. Look into the keyhole?".
     */
    private void exitDoor() {
        List<Component> choices = List.of(Component.translatable(NEIGHBORS + "exit.back"), Component.translatable(NEIGHBORS + "exit.keyhole"),
                line("white_door.nothing"));
        then(message(line("laptop.ask"), choices, 2, choice -> {
            if (!canOpen && choice < 2) {
                // Looked through the keyhole less than 5 minutes ago: the door is locked (the server says so).
                now(send(choice == 0 ? WhiteSpaceActionPayload.Action.BACK_TO_WHITE_SPACE : WhiteSpaceActionPayload.Action.KEYHOLE));
            } else if (choice == 0) {
                now(message(Component.translatable(NEIGHBORS + "back_to_white_space"), List.of(line("yes"), line("no")), 1, yes -> {
                    if (yes == 0) {
                        now(tint(1, 60), send(WhiteSpaceActionPayload.Action.BACK_TO_WHITE_SPACE), wait(40));
                    }
                }));
            } else if (choice == 1) {
                // LOOK INTO THE KEYHOLE: straight to it, nothing more asked.
                now(send(WhiteSpaceActionPayload.Action.KEYHOLE));
            }
        }));
    }

    /**
     * Through the keyhole (event 6, page 5): wait 20, SE_something_disappears and the video (its own sound), the screen
     * goes black, wait 60, SE_Door_Unlock, wait 60, the room again.
     */
    private void keyhole() {
        int[] frames = new int[KEYHOLE_FRAMES];
        for (int i = 0; i < KEYHOLE_FRAMES; i++) {
            frames[i] = i;
        }
        then(wait(20), sound(ModSounds.NEIGHBORS_SOMETHING_DISAPPEARS, 1), sound(ModSounds.NEIGHBORS_KEYHOLE, 1), call(() -> {
            Picture video = new Picture(KEYHOLE, 1, 1, frames);
            video.once = true;
            pictures.put(2, video);
        }), wait(KEYHOLE_FRAMES * 2), fadeOut(), erase(2), wait(60), sound(ModSounds.NEIGHBORS_DOOR_UNLOCK, 1), wait(60), fadeIn());
    }

    /** Looking again: SE_locked_door, "The door is locked.". */
    private void locked() {
        then(wait(20), sound(ModSounds.NEIGHBORS_LOCKED_DOOR, 1), wait(80), message(Component.translatable(NEIGHBORS + "locked")));
    }

    private float frame() {
        return (Freeze.now() - start) * 60 / 1000F * speed;
    }

    // ---------------------------------------------------------------- the scenes

    /** Event 2. */
    private void door() {
        // Tint white 30; the picture, wait 60, it shows over 60; tint back over 30; wait 20.
        then(f -> {
            white.to(1, 30);
            pictures.put(2, new Picture(DOOR, 0, 0));
            return true;
        });
        then(wait(60), opacity(2, 1, 60), tint(0, 30), wait(20));
        // Without the knife there is only DO NOTHING.
        List<Component> choices = canOpen ? List.of(line("white_door.open"), line("white_door.nothing"))
                : List.of(line("white_door.nothing"));
        then(message(line("white_door"), choices, choices.size() - 1, choice -> {
            if (canOpen && choice == 0) {
                // The picture goes; wait 50, the door opens (in the world, for everyone near), wait 120; OMORI walks in
                // (here: the screen goes white over 120, wait 100, and the player is through), and it closes behind.
                now(join(erasePicture(2), wait(50), send(WhiteSpaceActionPayload.Action.OPEN_DOOR), wait(120), tint(1, 120),
                        wait(100), send(WhiteSpaceActionPayload.Action.WALK_IN), wait(40)));
            } else {
                now(join(new Step[]{wait(20), message(line("white_door.stared"))}, erasePicture(2)));
            }
        }));
    }

    /** Tint white 30, the picture fades over 30 and goes, tint back over 30. */
    private Step[] erasePicture(int id) {
        return new Step[]{f -> {
            white.to(1, 30);
            return true;
        }, opacity(id, 0, 30), erase(id), tint(0, 30)};
    }

    /** Event 3. */
    private void laptop() {
        then(sound(ModSounds.WHITE_SPACE_LAPTOP, 1), message(line("laptop.boot")), fadeOut(), wait(20),
                show(2, LAPTOP), wait(1), fadeIn(), call(this::laptopMenu));
    }

    /** START: STARE AT THE SCREEN, OPEN YOUR JOURNAL or LOG OFF (also on cancel). */
    private void laptopMenu() {
        List<Component> choices = List.of(line("laptop.stare"), line("laptop.journal"), line("laptop.log_off"));
        now(wait(20), message(line("laptop.ask"), choices, 2, choice -> {
            switch (choice) {
                case 0 -> now(wait(100), message(line("laptop.stared")), call(this::laptopMenu));
                // The journal (CommonEvent 1 opens OMORI's save menu there): it stays until a key.
                case 1 -> now(fadeOut(), wait(20), show(3, JOURNAL), wait(1), fadeIn(), wait(15), anyKey(), wait(15),
                        fadeOut(), wait(20), erase(3), wait(1), fadeIn(), wait(15), call(this::laptopMenu));
                default -> now(fadeOut(), erase(2), sound(ModSounds.STAT_DOWN, 1.5F), fadeIn(), wait(15),
                        message(line("laptop")), send(WhiteSpaceActionPayload.Action.LOOKED));
            }
        }));
    }

    /** Event 28. */
    private void sketchbook() {
        then(message(line("sketchbook"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice == 0) {
                now(wait(25), sound(ModSounds.WHITE_SPACE_MESS_PAPER, 1), send(WhiteSpaceActionPayload.Action.LOOKED), f -> {
                    if (page < 0) {
                        page = 0;
                    }
                    return false;
                });
            }
        }));
    }

    /** Event 24. */
    private void lightbulb() {
        then(message(line("lightbulb"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice == 0) {
                // Its drawings [0, 1, 2], 18 frames between them, over and over.
                now(wait(10), fadeOut(), f -> {
                    pictures.put(2, new Picture(LIGHTBULBS, 0, 18, 0, 1, 2));
                    return true;
                }, opacity(2, 1, 30), wait(40), fadeIn(), wait(120), message(line("lightbulb.inside")), wait(45),
                        fadeOut(), erase(2), wait(30), fadeIn());
            }
        }));
    }

    private static Component line(String key) {
        return Component.translatable(KEY + key);
    }

    // ---------------------------------------------------------------- steps

    private void then(Step... more) {
        steps.addAll(List.of(more));
    }

    private static Step[] join(Step[] first, Step... then) {
        Step[] all = Arrays.copyOf(first, first.length + then.length);
        System.arraycopy(then, 0, all, first.length, then.length);
        return all;
    }

    /** Right after the step being run. */
    private void now(Step... more) {
        for (int i = more.length - 1; i >= 0; i--) {
            steps.addFirst(more[i]);
        }
    }

    private Step wait(int frames) {
        return f -> f >= frames;
    }

    private Step call(Runnable runnable) {
        return f -> {
            runnable.run();
            return true;
        };
    }

    private Step sound(Holder<SoundEvent> sound, float pitch) {
        return call(() -> play(sound, pitch));
    }

    private Step send(WhiteSpaceActionPayload.Action action) {
        return call(() -> PacketDistributor.sendToServer(new WhiteSpaceActionPayload(action)));
    }

    /** Tint Screen to white (1) or back (0), waiting for it. */
    private Step tint(float to, int frames) {
        boolean[] started = {false};
        return f -> {
            if (!started[0]) {
                started[0] = true;
                white.to(to, frames);
            }
            return white.done();
        };
    }

    private Step fade(float to) {
        return fade(to, FADE);
    }

    /** To black (1) or back (0) over that many frames. */
    private Step fade(float to, float frames) {
        boolean[] started = {false};
        return f -> {
            if (!started[0]) {
                started[0] = true;
                black.to(to, frames);
            }
            return black.done();
        };
    }

    private Step fadeOut() {
        return fade(1);
    }

    private Step fadeIn() {
        return fade(0);
    }

    private Step show(int id, Art art) {
        return call(() -> pictures.put(id, new Picture(art, 1, 0)));
    }

    private Step erase(int id) {
        return call(() -> pictures.remove(id));
    }

    /** Move Picture (its opacity), waiting for it. */
    private Step opacity(int id, float to, int frames) {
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

    private Step anyKey() {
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

    private Step message(Component text) {
        return message(text, List.of(), -1, null);
    }

    /**
     * A line that holds everything still: there at once, the game paused (isPauseScreen: in single player, the world
     * stops), every sound paused, the screen a fifth red (HELD_TINT), until any key or button is pressed; then it is gone
     * and everything goes on where it was, the music too (Freeze).
     */
    private Step held(Component text) {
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
    private Step message(@Nullable Component speaker, Component text) {
        return message(speaker, text, List.of(), -1, null);
    }

    /** A line someone says slowly: each letter {@code pace} frames (each heard). */
    private Step slowly(@Nullable Component speaker, Component text, float pace) {
        Step step = message(speaker, text);
        return f -> {
            if (message != null && message.text == text) {
                message.pace = pace;
            }
            return step.update(f);
        };
    }

    private Step message(@Nullable Component speaker, Component text, List<Component> choices, int cancel, @Nullable IntConsumer chosen) {
        Step step = message(text, choices, cancel, chosen);
        return f -> {
            boolean done = step.update(f);
            if (message != null && message.text == text) {
                message.speaker = speaker;
            }
            return done;
        };
    }

    private Step message(Component text, List<Component> choices, int cancel, @Nullable IntConsumer chosen) {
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
                int perSound = m.pace > 1 ? 1 : OmoriMessageBox.LETTERS_PER_SOUND;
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
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            cancel();
        } else if (page >= 0) {
            turn(mouseX < width / 2.0 ? -1 : 1);
        } else {
            confirm();
        }
        return true;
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
            m.phase(Phase.WAITING);
        } else if (m.phase == Phase.WAITING) {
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

    private static void play(Holder<SoundEvent> sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), pitch, 0.9F));
    }

    /** One of the mod's sounds by its name (sounds.json: most of OMORI's own are only there, not registered). */
    private static void named(String name, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(com.omori.omorimod.abyss.TheAbyss.sound(name), pitch, volume));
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
