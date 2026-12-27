package com.omori.omorimod.client.crawler;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.DefeatClient;
import com.omori.omorimod.crawler.CrawlerFight;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import javax.annotation.Nullable;

/**
 * KING CRAWLER's fight music, as whoever is there hears it (the user, 2026-12-27: "ponla como musica de boss para el el king
 * crawler"): "Stasis" (a remix of "Sweet Paralysis", Pedro Silva's theme against OMORI's KINGS), from when its fight begins
 * till it is over, round and round without a gap (a sound looping by itself: Minecraft's Music would start it over after
 * one). Beaten or gone, or OMORI taken, it fades away. The map's own music (Numbers) waits from its coming to its going
 * (client/HeadspaceClient: {@link #ownsMusic}): quiet as it comes and as it goes.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class CrawlerMusic {

    /** Over, it fades away in so long (ticks); OMORI taken (defeated), in so long. */
    private static final int FADE = 60, TAKEN_FADE = 15;

    @Nullable
    private static Track track;

    private CrawlerMusic() {
    }

    /** Whether KING CRAWLER's map has its music now (coming, fought or going): the map's own waits. */
    public static boolean ownsMusic() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.player != null && CrawlerClient.there()
                && Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) == CrawlerFight.MAP;
    }

    /** For tests: "fight" (playing), "fading", "quiet" (there, nothing playing) or "none". */
    public static String stateForTests() {
        if (track != null) {
            return track.level >= 1 ? "fight" : "fading";
        }
        return ownsMusic() ? "quiet" : "none";
    }

    /** For tests: how long this play of it has been on (ticks, not counting the game paused), if the sound is on. */
    public static int playedForTests() {
        return track != null && Minecraft.getInstance().getSoundManager().isActive(track) ? track.age : -1;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            end();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        boolean fought = CrawlerClient.fightNear() && ownsMusic() && !DefeatClient.taken();
        if (fought) {
            // (Cut off by something else, after a while it starts anew.)
            if (track == null || track.age > 20 && !mc.getSoundManager().isActive(track)) {
                mc.getMusicManager().stopPlaying();
                end();
                track = new Track();
                mc.getSoundManager().play(track);
            }
            track.level = 1;
            track.age++;
        } else if (track != null) {
            track.level -= 1F / (DefeatClient.taken() ? TAKEN_FADE : FADE);
            track.age++;
            if (track.level <= 0) {
                end();
            }
        }
    }

    private static void end() {
        if (track != null) {
            track.end();
            track = null;
        }
    }

    /** "Stasis", round and round until ended, at {@link #level} of its volume. */
    private static final class Track extends AbstractTickableSoundInstance {
        float level = 1;
        int age;

        Track() {
            super(ModSounds.STASIS_MUSIC.get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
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
