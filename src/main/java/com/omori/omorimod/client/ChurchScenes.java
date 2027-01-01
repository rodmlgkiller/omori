package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.stranger.HungTalk;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.StrangerHung;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * STRANGER in the CHURCH OF SOMETHING (the user, 2026-12-27; headspace/ChurchStranger): the door heard, OMORI's eyes to
 * it, STRANGER in it; "You are finally here." He walks up to the stairs, "It is time to put an end to this...", up them to
 * stand close; OMORI's knife goes through him (FURIOUS, its slash, its MISS). "What? Did you forget that I don't have a
 * physical body?". Something is heard in BASIL's SOMETHING: his going under played backwards, till he stands out of the
 * wall whole. "This won't end as you had expected." STRANGER walks on through OMORI and up into BASIL; BASIL shakes,
 * harder and harder, comes off and falls; a glitch, and he is a body with STRANGER's skin; another, and OMORI is on the
 * RECITAL STAGE face to face with it.
 */
public final class ChurchScenes extends SceneScreen {

    /** OMORI's sounds of BASIL going under, as its map 456 plays them (volume 90, pitch 50). */
    private static final float SINK_PITCH = 0.5F;

    /** For tests: whether BASIL's figure turned into STRANGER's body with the screen all black. */
    private static boolean swappedInTheDark;

    public static boolean swappedInTheDarkForTests() {
        return swappedInTheDark;
    }

    private ChurchScenes() {
        super(Scene.STORY, false);
    }

    @Nullable
    static SceneScreen forBeat(String beat) {
        if (beat.equals(StrangerHung.SAYS) || beat.equals(StrangerHung.SILENT)) {
            ChurchScenes screen = new ChurchScenes();
            screen.beat = beat;
            screen.boxLow = true;
            if (beat.equals(StrangerHung.SILENT)) {
                screen.silent();
            } else {
                screen.hung();
            }
            return screen;
        }
        if (!ChurchStranger.BEAT.equals(beat)) {
            return null;
        }
        swappedInTheDark = false;
        ChurchScenes screen = new ChurchScenes();
        screen.beat = beat;
        // What is said at the screen's bottom (the user's portrait at its left), clear of him.
        screen.boxLow = true;
        screen.church();
        return screen;
    }

    /** OMORI's portrait stays at the bottom left (the user). */
    @Override
    boolean keepsPortrait() {
        return true;
    }

    private void church() {
        Component name = Component.translatable("blackspace." + OmoriMod.MOD_ID + ".speaker.stranger");
        // The door, and him in it: OMORI's eyes drawn in on him.
        then(wait(20), call(ChurchStrangerClient::begin), sound(ModSounds.DEFEAT_DOOR_OPEN, 1), wait(25), call(() -> {
            ChurchStrangerClient.appear(45);
            ForestStoryClient.follow(ChurchStrangerClient::eye, 60);
            ChurchStrangerClient.zoom(0.36F, 80);
        }), wait(100), message(name, storyLine("stranger.church.0")));
        // Up the nave, to the foot of the stairs.
        then(call(() -> {
            ChurchStrangerClient.walkToStairs();
            ChurchStrangerClient.zoom(0.7F, 420);
        }), arrived(), wait(20), message(name, storyLine("stranger.church.1")));
        // Up the stairs, close; OMORI's knife through him: FURIOUS.
        then(call(() -> {
            ChurchStrangerClient.walkUp();
            ChurchStrangerClient.zoom(1, 170);
        }), arrived(), wait(30), send(SceneActionPayload.Action.CHURCH_FURIOUS), call(() -> {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                player.swing(InteractionHand.MAIN_HAND);
            }
            ChurchStrangerClient.slash();
            heard(ModSounds.DEFEAT_STAB_SLASH.get(), 1, 1);
            CameraShake.shake((long) (260 / speed), 45, 1.6F, true);
        }), wait(12), call(() -> {
            ChurchStrangerClient.miss();
            heard(ModSounds.MISS.get(), 1, 1);
        }), wait(75), message(name, storyLine("stranger.church.2")));
        // Something in BASIL's SOMETHING: OMORI's eyes round to it; BASIL comes up out of it, his going under backwards.
        then(wait(10), call(() -> {
            heard(ModSounds.BASIL_GLOOP.get(), 0.6F, 1);
            heard(ModSounds.WHITE_SPACE_RUMBLE.get(), 0.6F, 0.35F);
        }), wait(35), call(() -> {
            ForestStoryClient.focus(basil(), 30);
            ChurchStrangerClient.zoom(0.45F, 45);
        }), wait(60));
        // (OMORI's steps of him going under, the last first: his head; more of him; most of him; all of him.)
        int[][] up = {{1, 2}, {0, 2}, {2, 0}, {1, 0}};
        for (int[] cell : up) {
            then(call(() -> {
                BasilSomethingWall.show(cell[0], cell[1]);
                heard(ModSounds.BASIL_REVERB.get(), SINK_PITCH, 0.9F);
                heard(ModSounds.BASIL_GLOOP.get(), SINK_PITCH, 0.9F);
                heard(ModSounds.BASIL_SAND.get(), SINK_PITCH, 0.9F);
            }), wait(55));
        }
        // All of him: a figure standing out of the wall.
        then(call(() -> {
            BasilSomethingWall.show(0, 0);
            ChurchStrangerClient.showBody();
            heard(ModSounds.BASIL_REVERB.get(), 0.7F, 1);
            heard(ModSounds.BASIL_THUD.get(), 0.6F, 0.7F);
        }), wait(170), call(() -> {
            ForestStoryClient.follow(ChurchStrangerClient::eye, 30);
            ChurchStrangerClient.zoom(1, 30);
        }), wait(55), message(name, storyLine("stranger.church.3")));
        // On, through OMORI (OMORI's eyes held where they are as he comes into them, then round after him), up to BASIL,
        // on whom he fades.
        then(call(() -> {
            ForestStoryClient.unfocus();
            ChurchStrangerClient.walkThrough();
        }), f -> ChurchStrangerClient.atPlayer() || ChurchStrangerClient.arrived(), call(() -> {
            heard(ModSounds.THROUGH_YOU.get(), 1, 0.8F);
            ForestStoryClient.screenErrors(450);
            CameraShake.shake((long) (400 / speed), 40, 2, true);
        }), f -> ChurchStrangerClient.passed() || ChurchStrangerClient.arrived(),
                call(() -> ForestStoryClient.follow(ChurchStrangerClient::eye, 45)), arrived(), wait(10), call(() -> {
                    ChurchStrangerClient.fade(100);
                    ForestStoryClient.focus(basil(), 40);
                    ChurchStrangerClient.zoom(0.55F, 60);
                }), wait(110));
        // BASIL shakes, harder and harder, till he comes off and falls.
        then(call(() -> {
            ForestStoryClient.follow(ChurchScenes::basil, 10);
            ChurchStrangerClient.zoom(0.45F, 180);
        }), call(ChurchStrangerClient::shake), f -> ChurchStrangerClient.shaken() >= 1, call(() -> {
                    ChurchStrangerClient.fall();
                    heard(ModSounds.BASIL_GLOOP.get(), 0.6F, 1);
                }), f -> ChurchStrangerClient.landed() || f > 300, call(() -> {
                    heard(ModSounds.BASIL_THUD.get(), 1, 1);
                    CameraShake.shake((long) (500 / speed), 60, 2.4F, true);
                }), wait(90));
        // A glitch, all black at that instant: there where he fell, a body with STRANGER's skin, named STRANGER (the user:
        // "se oscurezca la pantalla completamente en ese instante para que no se vea el cambio").
        then(call(() -> {
            heard(ModSounds.MARI_GLITCH.get(), 1, 1);
            ForestStoryClient.screenErrors(650);
        }), wait(8), fade(1, 2), send(SceneActionPayload.Action.CHURCH_BODY), f -> ChurchStrangerClient.strangerThere() || f > 90,
                call(() -> {
                    swappedInTheDark = black.value() >= 1;
                    ChurchStrangerClient.hideBody();
                    ForestStoryClient.follow(ChurchScenes::stranger, 1);
                }), wait(24), call(() -> heard(ModSounds.MARI_GLITCH.get(), 1.3F, 0.6F)), fade(0, 6), wait(140));
        // Another glitch: the RECITAL STAGE, face to face with him.
        then(call(() -> {
            heard(ModSounds.MARI_GLITCH.get(), 0.8F, 1);
            ForestStoryClient.screenErrors(1600);
        }), fade(1, 25), call(() -> {
            ForestStoryClient.unfocus();
            ChurchStrangerClient.clear();
        }), send(SceneActionPayload.Action.CHURCH_STAGE), wait(30), f -> onStage() && HeadspaceClient.settledIn() || f > 300, wait(10),
                fade(0, 45), wait(20));
    }

    // ---------------------------------------------------------------- hung there, after its fight (headspace/StrangerHung)

    /** How many lines it says before its KEY falls (the one after them as it has), which one is "...": each dot of it a third of a second, as its others. */
    private static final int HUNG_LINES = 15, HUNG_DOTS = 8;
    private static final float HUNG_DOTS_PACE = 20;
    /** Frames: the camera to it, and back; on towards it as it speaks. */
    private static final int HUNG_IN = 110, HUNG_BACK = 70, HUNG_ON = 2400;
    private static final Component HUNG_SILENT = storyLine("stranger.duel.broken.hung");

    /**
     * STRANGER hung in the church, talked to the first time (the user, 2027-01-01: "la camara se te enfocara a el al iniciar
     * el dialogo"): the camera to it, its head lifted, its eye lit; what it has to say, its head sinking at its "...";
     * the KEY it was hiding out of its chest, the camera down with it to OMORI's own eyes; once more to it, "Now take it
     * and leave me alone", and its head hangs again.
     */
    private void hung() {
        Component name = Component.translatable("blackspace." + OmoriMod.MOD_ID + ".speaker.stranger");
        then(call(() -> HungTalk.closer(HUNG_IN)), wait(HUNG_IN / 2), call(() -> HungTalk.rouse(1, 80)), wait(HUNG_IN / 2 + 30), call(() -> HungTalk.nearer(HUNG_ON)));
        for (int i = 0; i < HUNG_LINES; i++) {
            Component said = storyLine("stranger.hung." + i);
            if (i == HUNG_DOTS) {
                then(wait(10), call(() -> HungTalk.rouse(0.2F, 70)), wait(50), slowly(name, said, HUNG_DOTS_PACE), wait(25), call(() -> HungTalk.rouse(1, 60)), wait(50));
            } else {
                then(message(name, said));
            }
        }
        then(wait(20), call(HungTalk::drop), f -> HungTalk.falling(), call(() -> HungTalk.down(75)), f -> HungTalk.landed(),
                send(SceneActionPayload.Action.STRANGER_KEY), f -> HungTalk.still(), wait(60), call(() -> HungTalk.closer(HUNG_BACK)), wait(HUNG_BACK + 15),
                message(name, storyLine("stranger.hung." + HUNG_LINES)), wait(15), call(() -> HungTalk.rouse(0, 90)), wait(75));
        backToOmori();
    }

    /** ...and from then on: "..." ("ahora stranger solo dira "..." al intentar hablar con el"): its head does not rise any more. */
    private void silent() {
        then(call(() -> HungTalk.closer(HUNG_BACK)), wait(HUNG_BACK + 10), slowly(Component.translatable("blackspace." + OmoriMod.MOD_ID + ".speaker.stranger"), HUNG_SILENT, HUNG_DOTS_PACE), wait(10));
        backToOmori();
    }

    private void backToOmori() {
        then(call(() -> HungTalk.back(HUNG_BACK)), wait(HUNG_BACK), call(ForestStoryClient::endCinematic), wait(5));
    }

    private Step arrived() {
        return f -> ChurchStrangerClient.arrived();
    }

    private void heard(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    /** Where BASIL's figure is (its middle), or where he hangs. */
    private static Vec3 basil() {
        Vec3 body = ChurchStrangerClient.bodyForTests();
        if (body != null) {
            return body.add(0, 0.9, 0);
        }
        Vec3 wall = BasilSomethingWall.at();
        return wall != null ? wall.add(0, 5.8, 0.2) : Minecraft.getInstance().player.getEyePosition().add(0, 4, -8);
    }

    /** Where STRANGER, the server's body of him, looks from. */
    private static Vec3 stranger() {
        Minecraft mc = Minecraft.getInstance();
        var seen = mc.level == null ? null : mc.level.getPlayerByUUID(StrangerPlayer.ID);
        return seen != null ? seen.getEyePosition() : basil();
    }

    private static boolean onStage() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ())
                == com.omori.omorimod.headspace.Headspace.RECITAL_STAGE;
    }

    @Override
    void putBack() {
        ChurchStrangerClient.clear();
        HungTalk.over();
    }
}
