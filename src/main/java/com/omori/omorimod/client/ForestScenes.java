package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Vast Forest's scenes (SceneScreen plays them): FOREST PLAYGROUND's mirror, and its story's beats
 * (headspace/ForestStory): "Mari?"'s first words and what she says along the way, the RECYCLING MACHINE and the way
 * out coming, the CROPS and the other segments coming back, KITE KID's kite, the FOGGY BRIDGE's pier, WEEPING WILLOW
 * in PYREFLY FOREST's pond, OMORI's fears overcome, and the way up to OTHERWORLD (headspace/LadderStory) until TV
 * GIRL's house comes down on it.
 */
final class ForestScenes extends SceneScreen {

    /** OMORI alone in the mirror (the wiki's Dw_alone.gif: 3 drawings of 640 x 480, half size), and dw_mirror_weird (3 x 1). */
    private static final Art MIRROR_VIEW = new Art(OmoriSprites.rl("textures/headspace/dw_mirror_alone.png"), 960, 240, 320, 240, 3, BLACK);
    private static final Art MIRROR_WEIRD = new Art(OmoriSprites.rl("textures/headspace/dw_mirror_weird.png"), 960, 240, 320, 240, 3, BLACK);

    private ForestScenes(Scene scene, boolean canOpen) {
        super(scene, canOpen);
    }

    /** The scene of one of the Vast Forest's things. */
    static SceneScreen forScene(Scene scene, boolean canOpen) {
        ForestScenes screen = new ForestScenes(scene, canOpen);
        switch (scene) {
            case MIRROR -> screen.mirror();
            default -> throw new IllegalArgumentException("not one of the Vast Forest's: " + scene);
        }
        return screen;
    }

    /** Its beat of the story (headspace/ForestStory), or null: another's. */
    @Nullable
    static SceneScreen forBeat(String beat) {
        ForestScenes screen = new ForestScenes(Scene.STORY, false);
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
            case "kite_look" -> screen.kiteLook();
            case "kite" -> screen.kiteTaken(false);
            case "kite_mari" -> screen.kiteTaken(true);
            case com.omori.omorimod.headspace.EmotionChart.BEAT -> screen.emotionChart();
            case "pier_figure" -> screen.pierFigure();
            case "heights" -> screen.fearOvercome("heights");
            case "spiders" -> screen.fearOvercome("spiders");
            case "drowning" -> screen.fearOvercome("drowning");
            case "sky" -> screen.sky();
            case "rush" -> screen.storyLines("rush", 1);
            case com.omori.omorimod.headspace.WeepingWillow.BEAT -> screen.weepingWillow();
            case com.omori.omorimod.headspace.Stranger.BEAT -> screen.stranger();
            default -> {
                if (beat.startsWith("restore:")) {
                    var segment = com.omori.omorimod.headspace.ForestSegments.Segment.byId(beat.substring("restore:".length()));
                    if (segment != null) screen.segmentComesBack(segment);
                } else if (beat.startsWith("pier.")) {
                    screen.pier(Integer.parseInt(beat.substring("pier.".length())));
                } else {
                    return null;
                }
            }
        }
        return screen;
    }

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

    /** The EMOTION CHART taken (headspace/EmotionChart), as in OMORI: got, and whether to look at it now; YES, looked at. */
    private void emotionChart() {
        Component chart = com.omori.omorimod.item.EmotionChartItem.chart();
        then(wait(5), sound(ModSounds.EMOTION_CHART_GOT, 1), message(Component.translatable(STORY + "emotion_chart.got", chart)),
                message(Component.translatable(STORY + "emotion_chart.look", chart), List.of(line("yes"), line("no")), 1, choice -> {
                    if (choice == 0) {
                        // (Once this scene is over: the last thing in it.)
                        Minecraft mc = Minecraft.getInstance();
                        then(call(() -> mc.tell(() -> EmotionChartScreen.open(null))));
                    }
                }));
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

    // ---------------------------------------------------------------- STRANGER in BASIL's house (headspace/Stranger)

    /** Frames: the camera going in to him; still a while; turned to his left; looking so; turned to OMORI; before he speaks. */
    private static final int STRANGER_IN = 150, STRANGER_STILL = 50, STRANGER_SIDE = 32, STRANGER_HOLD = 45, STRANGER_ROUND = 32,
            STRANGER_BEFORE = 40;
    /** How far before him the camera comes (blocks across), and on, slowly, while he speaks; how high (from his feet), where it looks. */
    private static final double STRANGER_NEAR = 3.4, STRANGER_NEARER = 2.5, STRANGER_EYE = 1.45, STRANGER_LOOK = 1.2;
    /** How many of his lines there can be at most (headspace.omori.story.stranger.0, .1...: as many as there are). */
    private static final int STRANGER_LINES = 200;
    /** His lines said otherwise: "Why..." (slower), "Everything came back twisted..." (slower and slower), "..." (slower still), "You are not capable of restarting, right?" (OMORI FURIOUS). */
    private static final int STRANGER_WHY = 0, STRANGER_TWISTED = 12, STRANGER_DOTS = 13, STRANGER_FURIOUS = 14;
    /** Frames a letter of those: "Why..."; the twisted line's last ones (from a share of it on); "...": each dot a third of a second, as HECTOR's. */
    private static final float STRANGER_WHY_PACE = 6, STRANGER_SLOW_FROM = 0.55F, STRANGER_SLOW_TO = 9, STRANGER_DOTS_PACE = 20;
    /** How far before OMORI's eyes the camera leaves them and comes back to them (blocks). */
    private static final double STRANGER_OFF_EYES = 0.35;

    /**
     * STRANGER the first time in BASIL's house (the user, 2026-12-20): the house come into, him standing with his back to
     * OMORI; the camera out of OMORI's eyes, going in towards him; he turns to his left, waits, turns round to OMORI (as
     * OMORI's figure on the pier does, and as he does in OMORI's own house at its end, map 434); what he says, the camera
     * slowly nearer, some said slower (and OMORI FURIOUS at one); then he fades where he stands and the camera goes back to OMORI's eyes.
     */
    private void stranger() {
        Vec3Box near = new Vec3Box();
        then(call(BasilKeyCounter::hold), call(StrangerClient::begin), f -> HeadspaceClient.settledIn() || f > 360, wait(20), call(() -> {
            var player = Minecraft.getInstance().player;
            if (player == null) return;
            // (From a hair before OMORI's eyes: from its eyes themselves, its own head is seen from inside.)
            net.minecraft.world.phys.Vec3 feet = StrangerClient.feet(), eye = player.getEyePosition().add(player.getLookAngle().scale(STRANGER_OFF_EYES));
            net.minecraft.world.phys.Vec3 toward = eye.subtract(feet).multiply(1, 0, 1).normalize();
            near.eye = eye;
            near.look = feet.add(0, STRANGER_LOOK, 0);
            near.at = feet.add(toward.scale(STRANGER_NEAR)).add(0, STRANGER_EYE, 0);
            near.nearer = feet.add(toward.scale(STRANGER_NEARER)).add(0, STRANGER_EYE - 0.05, 0);
            ForestStoryClient.cinematic(eye, null, near.at, near.look, near.look, STRANGER_IN * 1000L / 60);
        }), wait(STRANGER_IN + STRANGER_STILL), call(() -> StrangerClient.turnTo(90, STRANGER_SIDE, true)), wait(STRANGER_SIDE + STRANGER_HOLD),
                call(() -> StrangerClient.turnToward(near.at, STRANGER_ROUND)), wait(STRANGER_ROUND + STRANGER_BEFORE),
                call(() -> ForestStoryClient.cinematic(near.at, null, near.nearer, near.look, near.look.add(0, 0.1, 0), 20_000)));
        Component name = Component.translatable("blackspace." + OmoriMod.MOD_ID + ".speaker.stranger");
        for (int i = 0; i < STRANGER_LINES && net.minecraft.client.resources.language.I18n.exists(STORY + "stranger." + i); i++) {
            Component said = storyLine("stranger." + i);
            if (i == STRANGER_FURIOUS) {
                // "You are not capable of restarting, right?" (the user: "la emocion de omori cambia a furious").
                then(send(SceneActionPayload.Action.STRANGER_FURIOUS));
            }
            // The user's: "Why..." slower; "Everything came back twisted..." slower and slower at its end; "..." slower.
            then(i == STRANGER_WHY ? slowly(name, said, STRANGER_WHY_PACE) : i == STRANGER_TWISTED
                    ? slowing(name, said, STRANGER_SLOW_FROM, STRANGER_SLOW_TO) : i == STRANGER_DOTS ? slowly(name, said, STRANGER_DOTS_PACE)
                    : message(name, said));
        }
        // (The user: "stranger se transparenta y desaparece": where he stands, facing OMORI.)
        // Gone: the dark, the first KEY's sound, and where he stood, the count of the KEYS found (the user, 2026-12-26).
        then(wait(30), call(StrangerClient::fade), wait(StrangerClient.FADE_FRAMES + 30), fade(1, 50), wait(20),
                sound(ModSounds.HANGMAN_KEY_1, 1), wait(100), call(() -> {
                    net.minecraft.world.phys.Vec3 count = BasilKeyCounter.place();
                    ForestStoryClient.cinematic(near.nearer, null, near.at, count, count, 4000);
                    BasilKeyCounter.reveal();
                }), fade(0, 40), sound(ModSounds.HANGMAN_KEY_2, 1), wait(200), call(() -> {
                    net.minecraft.world.phys.Vec3 from = ForestStoryClient.cameraNow();
                    var player = Minecraft.getInstance().player;
                    if (from != null && player != null) {
                        net.minecraft.world.phys.Vec3 eyes = player.getEyePosition().add(player.getLookAngle().scale(STRANGER_OFF_EYES));
                        ForestStoryClient.cinematic(from, null, eyes, BasilKeyCounter.place(), eyes.add(player.getLookAngle()), 1000);
                    }
                }), wait(60), call(ForestStoryClient::endCinematic), call(StrangerClient::end));
        // Then her phone, as after THE ABYSS's red sphere: TV GIRL calls (the user, 2026-12-26).
        then(wait(35), call(() -> Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance
                        .forUI(com.omori.omorimod.abyss.TheAbyss.sound("headspace.tv_girl_call"), 1, 1))), wait(45),
                message(Component.literal("TV GIRL"), storyLine("tv_girl.vuln_call.0")));
    }

    /** Places worked out as the scene plays. */
    private static final class Vec3Box {
        net.minecraft.world.phys.Vec3 eye = net.minecraft.world.phys.Vec3.ZERO, look = net.minecraft.world.phys.Vec3.ZERO,
                at = net.minecraft.world.phys.Vec3.ZERO, nearer = net.minecraft.world.phys.Vec3.ZERO;
    }

    @Override
    void putBack() {
        if (com.omori.omorimod.headspace.Stranger.BEAT.equals(beat)) {
            StrangerClient.end();
            BasilKeyCounter.release();
        }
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
                call(HeadspaceClient::subside), sound(ModSounds.HEADSPACE_CALM_DOWN, 1), send(SceneActionPayload.Action.FEAR_OVERCOME),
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
                sound(ModSounds.ITEM_GET, 1), send(SceneActionPayload.Action.LADDER_OBSERVE),
                message(storyLine("sky.observe", Component.literal("OBSERVE").withColor(SKILL_COLOUR))),
                wait(30), call(LadderClient::glitch), wait(SKY_GLITCH),
                call(() -> LadderClient.fall(SKY_FALL)), watchOut(),
                send(SceneActionPayload.Action.LADDER_FALLEN), call(LadderClient::stop), wait(SKY_BLACK),
                send(SceneActionPayload.Action.LADDER_COOKIES), fade(0, SKY_LIGHT),
                f -> wellAgain() || f > 1500,
                message(storyLine("sky.wake.0")), message(storyLine("sky.wake.1")), message(storyLine("sky.wake.2")),
                message(storyLine("sky.wake.3")),
                call(ForestScenes::showTv), wait(TV_GLIDE + TV_HOLD), call(ForestStoryClient::endCinematic), wait(10));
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
}
