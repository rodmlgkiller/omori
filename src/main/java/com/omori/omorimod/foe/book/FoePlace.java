package com.omori.omorimod.foe.book;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Where OMORI's enemies are met: each of them is of some levels in each (foe/book/FoeSheet). In the order one gets to them. */
public enum FoePlace {
    /** The first three LOST SPROUT MOLES, by the playground (glitch/TutorialMoles). */
    FIRST_ONES,
    VAST_FOREST, OLD_SHOE, KITE_ISLAND,
    /** The GLITCH RIFTS where the forest itself has nobody: by the long ladder; on the beach (rift/SeaRift). */
    LADDER_RIFTS, SEA_RIFTS,
    PYREFLY_FOREST, LOST_FOREST, DEEP_WELL, THE_ABYSS,
    /** BLACK SPACE's segments. */
    BLACK_SPACE, PLAYGROUND, WATERMELON, MEAT_ROOM, SPIDERS, CRAWLER, MIRRORS, CHURCH,
    /** Each fear's own place (fear/FearArena); wherever a fear comes on, in the worlds one plays in (fear/WorldFears). */
    FEARS, OVERWORLD,
    /** Brought by another of them, wherever that is. */
    CALLED,
    /** From a spawn egg, or /summon. */
    EGG;

    /** In omori-foes.toml and in the texts. */
    public final String id = name().toLowerCase(Locale.ROOT);

    public Component title() {
        return Component.translatable("foes." + OmoriMod.MOD_ID + ".place." + id);
    }
}
