package com.omori.omorimod.client;

import net.minecraft.resources.ResourceLocation;

/**
 * OMORI's KEY sprites: BLACKLETTERS (the KEY on the map: a 384 x 256 character sheet, 3 frames per letter) and
 * Blackletters_menu (the HANGMAN's letters: 32 x 32, 5 per row, A to Z).
 */
final class KeySprites {

    static final ResourceLocation MAP = OmoriSprites.rl("textures/hangman/blackletters.png");
    static final int MAP_W = 384, MAP_H = 256;
    static final ResourceLocation MENU = OmoriSprites.rl("textures/hangman/blackletters_menu.png");
    static final int MENU_W = 160, MENU_H = 192;
    static final int SIZE = 32;

    /**
     * Where each letter is on BLACKLETTERS: the RPG Maker character (column 0-3, row 0-1 of 96 x 128 blocks) and its
     * direction row (0-3) inside it.
     */
    private static final String[] BLOCKS = {"ABCL", "EKPO", "INRV", "JQUX", "MTDG", "SWFH", "Y", "Z"};

    private KeySprites() {
    }

    /** Top-left pixel on BLACKLETTERS of the letter's {@code frame} (0-2). */
    static int[] mapFrame(char letter, int frame) {
        for (int block = 0; block < BLOCKS.length; block++) {
            int row = BLOCKS[block].indexOf(letter);
            if (row >= 0) {
                return new int[]{((block % 4) * 3 + frame) * SIZE, ((block / 4) * 4 + row) * SIZE};
            }
        }
        return new int[]{0, 0};
    }

    /** Top-left pixel on Blackletters_menu of the letter. */
    static int[] menuFrame(char letter) {
        int index = letter - 'A';
        return new int[]{(index % 5) * SIZE, (index / 5) * SIZE};
    }

    /** RPG Maker's stepping: frames 0, 1, 2, 1, each 18 game frames (300 ms) at move speed 3. */
    static int steppingFrame(long millis) {
        return new int[]{0, 1, 2, 1}[(int) (millis / 300 % 4)];
    }
}
