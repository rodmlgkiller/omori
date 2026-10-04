package com.omori.omorimod.hangman;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SyncKeysPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * OMORI's HANGMAN (OmoriSource "Omori BlackLetterMenu" / "Omori BASE"): 26 KEYS (BLACKLETTERS), one per letter, hidden
 * around HEADSPACE; the right ones spell {@link #WORD}, the 14 others hang the man. Here the KEYS are entities placed
 * with their spawn items (see KeyEntity); this class holds the rules and each player's KEYS.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Hangman {

    /** DataManager.hangmanWord(). */
    public static final String WORD = "WELCOME TO BLACK SPACE";
    public static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    /** OMORI's failure: as many wrong KEYS as there are (14). */
    public static final int MAX_WRONG = 14;

    /** DataManager.blackLetterCollectionState. */
    public enum State { COMPLETE, FAILED, INCOMPLETE }

    private Hangman() {
    }

    public static boolean isCorrect(char letter) {
        return WORD.indexOf(letter) >= 0;
    }

    /** The different letters of the word (12). */
    public static long correctLetters() {
        return WORD.chars().filter(Character::isLetter).distinct().count();
    }

    public static KeyData get(Player player) {
        return player.getData(ModAttachments.KEYS);
    }

    public static State state(KeyData data) {
        long right = data.letters().stream().filter(letter -> isCorrect(letter.charAt(0))).count();
        long wrong = data.letters().size() - right;
        if (wrong >= MAX_WRONG) {
            return State.FAILED;
        }
        return right >= correctLetters() ? State.COMPLETE : State.INCOMPLETE;
    }

    /** Right KEYS still to find. */
    public static long correctLeft(KeyData data) {
        return correctLetters() - data.letters().stream().filter(letter -> isCorrect(letter.charAt(0))).count();
    }

    public static void set(ServerPlayer player, KeyData data) {
        player.setData(ModAttachments.KEYS, data);
        sync(player);
    }

    /** The clue OMORI's HANGMAN shows for a KEY ("In the grass near a stump"...). */
    public static Component clue(char letter) {
        return Component.translatable("hangman." + OmoriMod.MOD_ID + ".clue." + Character.toLowerCase(letter));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    /** Only the player itself needs its KEYS (HANGMAN menu, which KEYS it still sees). */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncKeysPayload(get(player)));
    }
}
