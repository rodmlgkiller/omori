package com.omori.omorimod.client.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.DefeatClient;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.network.StrangerMusicPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * STRANGER's fight's music as this client hears it, by what the server says of it (stranger/StrangerMusic): "Duelo" in its
 * first phase, "Dominium" from its "I'm so tired" on, each round and round without a gap (a sound looping by itself:
 * Minecraft's Music would start it over after one). Whatever music the place has waits meanwhile; where the fight has none,
 * the stage's own faint hum is heard, as ever. Their names in the corner: client/NowPlaying.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StrangerMusicClient {

    /**
     * Ticks a song fades away in: cut off by what comes (the black its STAB comes in, the ceiling breaking); the fight over,
     * or left; its listener taken. And comes back in, one who had only stepped away from the same fight.
     */
    private static final int CUT = 14, FADE = 60, TAKEN_FADE = 15, BACK = 10;

    private enum Song {
        DUELO(StrangerMusicPayload.DUELO, ModSounds.DUELO_MUSIC), DOMINIUM(StrangerMusicPayload.DOMINIUM, ModSounds.DOMINIUM_MUSIC);

        final int told;
        final Supplier<SoundEvent> sound;
        @Nullable
        Track track;

        Song(int told, Supplier<SoundEvent> sound) {
            this.told = told;
            this.sound = sound;
        }

        void end() {
            if (track != null) {
                track.end();
                track = null;
            }
        }
    }

    private static final StrangerMusicPayload NOTHING = new StrangerMusicPayload(StrangerMusicPayload.NONE, 0);
    private static StrangerMusicPayload told = NOTHING;

    static {
        StrangerMusicPayload.clientHandler = payload -> told = payload;
    }

    private StrangerMusicClient() {
    }

    /** For tests: "duelo" or "dominium" (whole, and really sounding), "fading", "quiet" (the fight's silence) or "none". */
    public static String stateForTests() {
        for (Song song : Song.values()) {
            if (song.track != null) {
                return song.track.level < 1 ? "fading" : Minecraft.getInstance().getSoundManager().isActive(song.track)
                        ? song.name().toLowerCase(java.util.Locale.ROOT) : "not sounding";
            }
        }
        return told.song() == StrangerMusicPayload.QUIET ? "quiet" : "none";
    }

    /** For tests: ticks its song has been on for (-1: none). */
    public static int playedForTests() {
        for (Song song : Song.values()) {
            if (song.track != null) {
                return song.track.age;
            }
        }
        return -1;
    }

    /** (The last word on it, whatever dimension the egg's is fought in: no music of that one's as the fight has none.) */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSelectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (told.song() != StrangerMusicPayload.NONE
                && (told.song() != StrangerMusicPayload.QUIET || mc.level == null || !Headspace.hasMaps(mc.level))) {
            event.setMusic(null);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            told = NOTHING;
            for (Song song : Song.values()) {
                song.end();
            }
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        boolean taken = DefeatClient.taken();
        for (Song song : Song.values()) {
            if (told.song() == song.told && !taken) {
                // (Another fight: from its beginning. Cut off by something else: after a while, anew.)
                if (song.track == null || song.track.fight != told.fight()
                        || song.track.age > 20 && !mc.getSoundManager().isActive(song.track)) {
                    mc.getMusicManager().stopPlaying();
                    song.end();
                    song.track = new Track(song.sound.get(), told.fight());
                    mc.getSoundManager().play(song.track);
                }
                song.track.level = Math.min(1, song.track.level + 1F / BACK);
                song.track.age++;
            } else if (song.track != null) {
                song.track.level -= 1F / (taken ? TAKEN_FADE : told.song() == StrangerMusicPayload.QUIET ? CUT : FADE);
                song.track.age++;
                if (song.track.level <= 0) {
                    song.end();
                }
            }
        }
    }

    /** One of its songs, round and round until ended, at {@link #level} of its volume. */
    private static final class Track extends AbstractTickableSoundInstance {
        final int fight;
        float level = 1;
        int age;

        Track(SoundEvent sound, int fight) {
            super(sound, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.fight = fight;
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            volume = Math.max(0, level);
        }

        void end() {
            stop();
        }
    }
}
