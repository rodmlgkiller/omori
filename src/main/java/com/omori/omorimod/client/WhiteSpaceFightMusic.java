package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.WhiteSpaceFightPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.WhiteSpaceChase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import javax.annotation.Nullable;

/**
 * OMORI's fight in WHITE SPACE after its chase (whitespace/WhiteSpaceChase, WhiteSpaceFightPayload), as everyone there
 * hears it: OMORI's boss theme ("OMORI", boss_omori) as troop 891 plays it, with its phase's layer under it (its first:
 * amb_white_noise; its next ones, one replacing the other, as OMORI's ERASE attacks come, are for later). Over (none who
 * came left in it): it fades away (5 seconds), quiet (10), then WHITE SPACE's own music comes back up (5) and plays on.
 * WHITE SPACE's music (WhiteSpaceClient) waits meanwhile.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class WhiteSpaceFightMusic {

    /** The fight as last told, or null: none (or nothing more of it: out of WHITE SPACE). */
    @Nullable
    private static WhiteSpaceFightPayload fight;
    @Nullable
    private static Track theme, layer, calm;

    static {
        WhiteSpaceFightPayload.clientHandler = WhiteSpaceFightMusic::received;
    }

    private WhiteSpaceFightMusic() {
    }

    /** (Loads the class, so its handler is set.) */
    public static void init0() {
    }

    private static void received(WhiteSpaceFightPayload payload) {
        if (payload.phase() <= 0) {
            stop();
            return;
        }
        boolean began = fight == null || fight.since() != payload.since();
        fight = payload;
        if (began) {
            // (Its music instead of whatever was playing.)
            Minecraft.getInstance().getMusicManager().stopPlaying();
            end(calm);
            calm = null;
        }
        if (payload.overAt() >= 0) {
            // Whoever came after OMORI and wasn't really there (/whitespace chase): gone with it.
            WhiteSpaceChaseClient.fightOver();
        }
    }

    /** Whether WHITE SPACE's music is this one's to play now (the fight's, or after it): WhiteSpaceClient waits. */
    public static boolean ownsMusic() {
        return fight != null;
    }

    /** For tests: what it plays now: "none", "fight", "fading", "quiet" or "back" (WHITE SPACE's music). */
    public static String stateForTests() {
        if (fight == null) return "none";
        if (fight.overAt() < 0) return theme != null ? "fight" : "none";
        return theme != null ? "fading" : calm != null ? "back" : "quiet";
    }

    /** The fight's phase now (0: none, or over). */
    public static int phase() {
        return fight == null || fight.overAt() >= 0 ? 0 : fight.phase();
    }

    /** OMORI's boss fight's layers under its theme, by phase: its first's white noise (the others to come). */
    private static SoundEvent layerOf(int phase) {
        return ModSounds.BOSS_OMORI_NOISE.get();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (fight == null) {
            return;
        }
        if (mc.level == null || !WhiteSpaceClient.inWhiteSpace()) {
            stop();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (fight.overAt() < 0) {
            if (theme == null) {
                theme = play(ModSounds.BOSS_OMORI_MUSIC.get(), 1);
                layer = play(layerOf(fight.phase()), 1);
            }
            return;
        }
        long t = mc.level.getGameTime() - fight.overAt();
        if (t < WhiteSpaceChase.FIGHT_FADE) {
            float left = 1 - (float) t / WhiteSpaceChase.FIGHT_FADE;
            if (theme != null) theme.level = left;
            if (layer != null) layer.level = left;
        } else {
            end(theme);
            end(layer);
            theme = layer = null;
        }
        long back = t - WhiteSpaceChase.FIGHT_FADE - WhiteSpaceChase.FIGHT_QUIET;
        if (back >= 0) {
            if (calm == null) {
                calm = play(ModSounds.WHITE_SPACE_MUSIC.get(), 0.01F);
            }
            calm.level = Mth.clamp((float) back / WhiteSpaceChase.FIGHT_BACK, 0.01F, 1);
        }
    }

    private static Track play(SoundEvent sound, float level) {
        Track track = new Track(sound, level);
        Minecraft.getInstance().getSoundManager().play(track);
        return track;
    }

    private static void end(@Nullable Track track) {
        if (track != null) {
            track.end();
        }
    }

    /** Nothing more of it (out of WHITE SPACE): all of it stopped, WHITE SPACE's music its own again. */
    private static void stop() {
        end(theme);
        end(layer);
        end(calm);
        theme = layer = calm = null;
        fight = null;
    }

    /** One of its tracks: playing over and over until stopped, at {@link #level} of its volume. */
    private static final class Track extends AbstractTickableSoundInstance {
        float level;

        Track(SoundEvent sound, float level) {
            super(sound, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.level = level;
            volume = level;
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
            volume = level;
        }

        void end() {
            stop();
        }
    }
}
