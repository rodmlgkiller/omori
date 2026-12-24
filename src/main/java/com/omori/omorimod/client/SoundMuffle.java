package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Set;

/**
 * While its own OMORI is being taken back to WHITE SPACE (any of its ways, client/DefeatClient) or its PLOT ARMOR has
 * just saved it: the music and the world's sounds muffled (quieter), the moment's own sounds as they are. Once it has
 * stabbed itself, the music stops altogether (as in OMORI) until it is up again. And as it grows afraid in the
 * overworld (client/WorldFearClient). (SoundEngineMixin asks {@link #volume}.)
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SoundMuffle {

    /** How loud the rest is meanwhile. */
    private static final float MUFFLED = 0.3F;
    /** Per tick, towards where it is going. */
    private static final float EASE = 0.15F;

    private static float others = 1, music = 1, afraid;

    private SoundMuffle() {
    }

    /** The moment's own sounds, never muffled. */
    private static Set<ResourceLocation> own;

    private static Set<ResourceLocation> own() {
        if (own != null) {
            return own;
        }
        return own = Set.of(ModSounds.DEFEAT_HEARTBEAT.getId(), ModSounds.LOW_HEALTH_HEARTBEAT.getId(), ModSounds.LOW_HEALTH_BEEP.getId(),
                ModSounds.DEFEAT_RED_HANDS.getId(), ModSounds.DEFEAT_DOOR_OPEN.getId(), ModSounds.DEFEAT_DOOR_CLOSE.getId(),
                ModSounds.DEFEAT_DOOR_ENTER.getId(), ModSounds.DEFEAT_SELF_STAB.getId(), ModSounds.DEFEAT_STAB_SLASH.getId(),
                ModSounds.DEFEAT_STAB_GROSS.getId(), ModSounds.MESSAGE_TEXT.getId(),
                ModSounds.WHITE_SPACE_RUMBLE.getId());
    }

    /** SoundEngineMixin: {@code volume} (as the options make it) for {@code sound}, muffled or not. */
    public static float volume(SoundInstance sound, float volume) {
        volume *= WorldFearClient.heard(sound) * SomethingStalkerClient.heard(sound);
        if (others >= 1 && music >= 1) {
            return volume;
        }
        if (own().contains(sound.getLocation())) {
            return volume;
        }
        float factor = sound.getSource() == SoundSource.MUSIC ? music : others;
        // (At 0 the sound engine stops it: the music cut short.)
        return volume * factor;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        float othersTo = 1, musicTo = 1;
        DefeatClient.Sequence s = mc.player == null ? null : DefeatClient.of(mc.player);
        if (s != null || PlotArmorClient.justSaved()) {
            othersTo = musicTo = MUFFLED;
        }
        if (s != null && (s.rise() || s.stab() && s.time(0) >= OmoriDefeat.STAB_HIT)) {
            musicTo = 0;
        }
        float othersWas = others, musicWas = music;
        others = ease(others, othersTo);
        music = musicTo == 0 ? 0 : ease(music, musicTo);
        float afraidWas = afraid;
        // (Told in steps: the sound engine goes over all it plays each time.)
        afraid = Math.round(Math.max(WorldFearClient.fear(), SomethingStalkerClient.fear()) * 50) / 50F;
        if (others != othersWas || music != musicWas || afraid != afraidWas) {
            for (SoundSource source : SoundSource.values()) {
                if (source != SoundSource.MASTER) {
                    mc.getSoundManager().updateSourceVolume(source, mc.options.getSoundSourceVolume(source));
                }
            }
        }
    }

    /** For tests: whether the music and the world's sounds are muffled now (music: cut off). */
    public static boolean muffled() {
        return others < 1;
    }

    public static boolean musicCut() {
        return music <= 0;
    }

    private static float ease(float from, float to) {
        float next = from + (to - from) * EASE * 3;
        return Math.abs(next - to) < 0.02F ? to : next;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        others = music = 1;
    }
}
