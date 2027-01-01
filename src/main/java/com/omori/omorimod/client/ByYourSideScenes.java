package com.omori.omorimod.client;

import com.omori.omorimod.headspace.ByYourSide;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * What "Mari?" says in the white the RED HANDS' staircase ends in (headspace/ByYourSide, beat "by_your_side"), OMORI sat by
 * her at the playground's picnic, seeing nothing of it: the user's own words and directions (2027-01-01). "By Your Side."
 * comes up little by little; she gives it something to eat (a picnic's sequence, nothing asked); worried for it; then happy,
 * the song slowed to three quarters ("la musica se ralentiza a un 75% su velocidad normal"); happier still, the song slowing
 * on and, at her first "ever", with its very letters, to a stop ("esta se ralentiza hasta parase y se deja de escuchar
 * nada"): the rest of that line in silence, and four seconds more that it can't be gone on from; then the song is on again as
 * ever, she is sorry, and the white goes.
 */
public final class ByYourSideScenes extends SceneScreen {

    private static final String LINE = "by_your_side.";
    /** Frames (60 a second): the place waited for, at most; the song alone before she speaks; before and after the eating. */
    private static final int COMES_AT_MOST = 600, ALONE = 150, BEFORE_EATING = 20, AFTER_EATING = 30;
    /** ...the song to three quarters as she is happy; on again after its stop; the white going. */
    private static final float SLOWED = 0.75F, SLOWS = 45, BACK = 40;
    private static final int WHITE_GOES = 120;
    /** Her line it stops in: the frames a letter takes till the "ever" it stops at, each of that word's own, after it, and then; how fast the song is as that word begins. */
    private static final float SAID = 5, EVER = 22, SILENT = 30, AFTER = 2.5F, BY_THEN = 0.5F;
    /** ...that can't be gone on from for so long: four seconds. */
    private static final int LOCKED = 240;
    /** The song goes, the scene over (ticks); cut short. */
    private static final int SONG_GOES = 80, SONG_CUT = 20;

    /** Whether OMORI has come there (from then on, anywhere else it is over). */
    private boolean came;
    /** Since when (frames) the song is slowed, and on again as ever (-1: not); the line it stops in, where its "ever" begins and ends (letters). */
    private float slowedAt = -1, backAt = -1;
    @Nullable
    private Component stopping;
    private int everFrom, everTo;
    /** Whether it has come to that line; whether all is said. */
    private boolean stopped, done;

    private ByYourSideScenes() {
        super(Scene.STORY, false);
        white.to(1, 0);
    }

    @Nullable
    static SceneScreen forBeat(String beat) {
        if (!ByYourSide.BEAT.equals(beat)) {
            return null;
        }
        ByYourSideScenes screen = new ByYourSideScenes();
        screen.beat = beat;
        screen.said();
        return screen;
    }

    private void said() {
        then(f -> there() && HeadspaceClient.settledIn() || f > COMES_AT_MOST, call(() -> {
            came = true;
            ByYourSideMusic.begin();
        }), wait(ALONE), says(0), says(1), says(2), wait(BEFORE_EATING));
        then(eating());
        then(send(SceneActionPayload.Action.BY_YOUR_SIDE_EAT), wait(AFTER_EATING), says(3), says(4), says(5),
                call(() -> slowedAt = frame()), says(6), stops(), call(() -> backAt = frame()), says(8), says(9),
                call(() -> {
                    done = true;
                    ByYourSideMusic.leave(Math.round(SONG_GOES / speed));
                }), tint(0, WHITE_GOES));
    }

    private Step says(int line) {
        return message(storyLine(LINE + line));
    }

    /** "So even if they aren't coming back ever...": slowly till that word; each of its letters slower still; a moment; the rest. */
    private Step stops() {
        Component line = storyLine(LINE + 7);
        String said = line.getString(), ever = storyLine(LINE + "ever").getString();
        int at = said.indexOf(ever);
        everFrom = at < 0 ? said.length() / 3 : at;
        everTo = Math.min(said.length(), everFrom + (at < 0 ? 4 : ever.length()));
        float[] paces = new float[Math.max(1, said.length())];
        for (int i = 0; i < paces.length; i++) {
            paces[i] = i < everFrom ? SAID : i < everTo ? EVER : i == everTo ? SILENT : AFTER;
        }
        stopping = line;
        return heardOut(null, line, paces, LOCKED);
    }

    /** How fast the song goes now: by where she is in what she says. */
    private float songSpeed() {
        if (backAt >= 0) {
            return Mth.clamp((frame() - backAt) / BACK, 0, 1);
        }
        if (slowedAt < 0) {
            return 1;
        }
        float slowed = Mth.lerp(FollowUpMotion.ease((frame() - slowedAt) / SLOWS), 1, SLOWED);
        Message m = message;
        if (m == null || m.text != stopping || m.phase == Phase.OPENING) {
            // (Before that line, or after it: stopped.)
            return stopped ? 0 : slowed;
        }
        stopped = true;
        if (m.phase != Phase.TYPING) {
            return 0;
        }
        // (As slow as three quarters already: from there on down, and at that word's last letter it is still.)
        float t = frame() - m.phaseStart, ever = everFrom * SAID;
        return t < ever ? Mth.lerp(t / ever, slowed, BY_THEN) : Mth.lerp(Mth.clamp((t - ever) / ((everTo - everFrom) * EVER), 0, 1), BY_THEN, 0);
    }

    private static boolean there() {
        LocalPlayer me = Minecraft.getInstance().player;
        return me != null && ByYourSide.there(me);
    }

    @Override
    public void tick() {
        if (came && !there()) {
            // (Taken somewhere else meanwhile, whatever by: over.)
            onClose();
            return;
        }
        super.tick();
        ByYourSideMusic.speed(songSpeed());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ByYourSideMusic.speed(songSpeed());
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    void putBack() {
        if (!done) {
            ByYourSideMusic.leave(SONG_CUT);
        }
    }

    /** For tests: how white the screen is. */
    public float whiteForTests() {
        return white.value();
    }

    /** For tests: how many letters of the line the song stops in are typed as it stops. */
    public int stopsAtForTests() {
        return everTo;
    }
}
