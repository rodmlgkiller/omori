package com.omori.omorimod.headspace;

import net.neoforged.neoforge.common.ModConfigSpec;

/** serverconfig/omori-mari-server.toml (per world): how "Mari?" behaves. */
public final class MariConfig {

    /** Whom "Mari?" (at her picnic) fights when they hurt an OMORI. */
    public enum DefendAgainst {
        /** Only players who aren't OMORI. */
        PLAYERS,
        /** Those players, and any other creature (monsters, animals...). */
        ALL
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<DefendAgainst> DEFEND_AGAINST;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        DEFEND_AGAINST = builder
                .comment("Whom \"Mari?\", sitting at her picnic, fights when they hurt an OMORI where she sees it:",
                        "PLAYERS = only players who aren't OMORI; ALL = those, and any creature (monsters too).")
                .defineEnum("mari.defendAgainst", DefendAgainst.PLAYERS);
        SPEC = builder.build();
    }

    private MariConfig() {
    }

    static DefendAgainst defendAgainst() {
        return SPEC.isLoaded() ? DEFEND_AGAINST.get() : DEFEND_AGAINST.getDefault();
    }
}
