package com.omori.omorimod.client.stairs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/**
 * The songs of the RED HANDS' staircase's layers (client/stairs/StairLayer): one at a time, each fading as its layer goes
 * white and the next beginning in the white, as loud as OMORI plays them (90 %; the last, from 10 % up to 45 % as one
 * climbs). Their names in the corner: client/NowPlaying.
 */
final class StairMusic {

    /** Ticks one fades away in as its layer goes white, and in the white at the top; and comes in over. */
    private static final int GOES = 15, LAST_GOES = 33, COMES = 6;
    private static final float LOUD = 0.9F, LAST_FROM = 0.1F, LAST_TO = 0.45F;

    @Nullable
    private static Track track;
    @Nullable
    private static StairLayer playing;

    private StairMusic() {
    }

    /** A tick of it: what is to be heard now (null: nothing), whether it is going (its layer turning white), and how far up the last one is climbed (0 to 1). */
    static void tick(@Nullable StairLayer layer, boolean going, float climbed) {
        Minecraft mc = Minecraft.getInstance();
        if (track != null && (layer != playing || going)) {
            track.level -= 1F / (playing == StairLayer.FOREVER ? LAST_GOES : GOES);
            if (track.level <= 0 || layer != null && layer != playing) {
                end();
            }
            return;
        }
        if (layer == null || going) {
            return;
        }
        if (track == null || track.age > 20 && !mc.getSoundManager().isActive(track)) {
            end();
            mc.getMusicManager().stopPlaying();
            track = new Track(layer.song());
            playing = layer;
            mc.getSoundManager().play(track);
        }
        track.level = Math.min(1, track.level + 1F / COMES);
        track.loud = layer == StairLayer.FOREVER ? Mth.lerp(Mth.clamp(climbed, 0, 1), LAST_FROM, LAST_TO) : LOUD;
        track.age++;
    }

    static void end() {
        if (track != null) {
            track.end();
        }
        track = null;
        playing = null;
    }

    /** For tests: the layer whose song is on and really sounding, how loud it is; or null. */
    @Nullable
    static StairLayer soundingForTests() {
        return track != null && track.level >= 1 && Minecraft.getInstance().getSoundManager().isActive(track) ? playing : null;
    }

    static float loudForTests() {
        return track == null ? 0 : track.level * track.loud;
    }

    private static final class Track extends AbstractTickableSoundInstance {
        float level, loud = LOUD;
        int age;

        Track(SoundEvent sound) {
            super(sound, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            volume = Math.max(0, level) * loud;
        }

        void end() {
            stop();
        }
    }
}
