package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.mixin.client.SoundEngineAccessor;
import com.omori.omorimod.mixin.client.SoundManagerAccessor;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

import javax.annotation.Nullable;

/**
 * "By Your Side." while "Mari?" speaks in the white after the RED HANDS' staircase (client/ByYourSideScenes): coming up
 * little by little from nothing; then going as fast as the scene has it go, as a record does under a hand: slower and so
 * lower, down to a stop, and on from there again. At its end it goes, and the place's own comes. Its name in the corner:
 * client/NowPlaying, over the white.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ByYourSideMusic {

    /** OMORI's file's name; how loud (its volume in sounds.json is 0.2: so 0.8), and the ticks it takes coming up. */
    private static final String SONG = "theme_basil";
    private static final float LOUD = 4, COMES = 200;
    /** Slower than this, it is lost as it stops (a record's last turns are but a rumble). The least speed a sound can be given. */
    private static final float LOST = 0.2F, LEAST = 0.01F;

    @Nullable
    private static Track track;
    /** How fast it goes now (1: as ever). */
    private static float speed = 1;

    private ByYourSideMusic() {
    }

    /** From nothing. */
    static void begin() {
        end();
        Minecraft mc = Minecraft.getInstance();
        mc.getMusicManager().stopPlaying();
        speed = 1;
        track = new Track(ModSounds.HEADSPACE_MUSIC.get(SONG).value());
        mc.getSoundManager().play(track);
    }

    /** So fast from now on (each frame: heard at once, not in the game's steps of a twentieth of a second). */
    static void speed(float fast) {
        speed = fast;
        if (track != null) {
            ChannelAccess.ChannelHandle channel = ((SoundEngineAccessor) ((SoundManagerAccessor) Minecraft.getInstance().getSoundManager())
                    .omori$soundEngine()).omori$channels().get(track);
            if (channel != null) {
                float pitch = Math.max(LEAST, fast);
                channel.execute(ch -> ch.setPitch(pitch));
            }
        }
    }

    /** It goes, in that many ticks. */
    static void leave(int ticks) {
        if (track != null) {
            track.goes = Math.max(1, ticks);
        }
    }

    private static void end() {
        if (track != null) {
            track.end();
            track = null;
        }
    }

    /** How fast that sound is played (SoundEngineMixin: Minecraft's own are never slower than half): this one's as the scene has it. */
    public static float pitch(SoundInstance sound, float pitch) {
        return sound == track ? Math.max(LEAST, speed) : pitch;
    }

    /** (The last word on it: no other song while she speaks, nor till this one is gone.) */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSelectMusic(SelectMusicEvent event) {
        if (track != null || Minecraft.getInstance().screen instanceof ByYourSideScenes) {
            event.setMusic(null);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        end();
    }

    /** For tests: whether it is really sounding, how loud (1: all of it), how fast. */
    public static boolean soundingForTests() {
        return track != null && Minecraft.getInstance().getSoundManager().isActive(track);
    }

    public static float loudForTests() {
        return track == null ? 0 : track.loud() / LOUD;
    }

    public static float speedForTests() {
        return track == null ? 0 : speed;
    }

    private static final class Track extends AbstractTickableSoundInstance {
        /** How far up it has come, how far gone it is (0 to 1), and over how many ticks it goes (0: it does not). */
        private float up, gone;
        private int goes;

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

        private float loud() {
            // (Little by little to the ear: what comes first is the quietest.)
            return LOUD * up * up * (1 - gone) * Mth.clamp(speed / LOST, 0, 1);
        }

        @Override
        public void tick() {
            up = Math.min(1, up + 1 / COMES);
            if (goes > 0) {
                gone = Math.min(1, gone + 1F / goes);
            }
            volume = loud();
            if (gone >= 1) {
                end();
                if (track == this) {
                    track = null;
                }
            }
        }

        void end() {
            stop();
        }
    }
}
