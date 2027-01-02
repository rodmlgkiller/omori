package com.omori.omorimod.foe.book;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** How one of OMORI's enemies is with a player who is no OMORI. */
public enum Others {
    /** After them as after an OMORI. */
    ATTACKS,
    /** Nothing to do with them until they hurt it. */
    DEFENDS,
    /** Nothing to do with them, whatever they do; none of its blows is for them. */
    IGNORES;

    public Component title() {
        return Component.translatable("foes." + OmoriMod.MOD_ID + ".others." + name().toLowerCase(Locale.ROOT));
    }
}
