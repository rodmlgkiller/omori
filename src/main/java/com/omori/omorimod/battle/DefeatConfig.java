package com.omori.omorimod.battle;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * serverconfig/omori-defeat-server.toml (per world): OMORI's PLOT ARMOR and what an OMORI loses when it is defeated
 * without it (OmoriDefeat: the red hands take it back to WHITE SPACE).
 */
public final class DefeatConfig {

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue PLOT_ARMOR_RECHARGE, PLOT_ARMOR_GRACE, DOOR_OPEN, ESCAPE_RECOVERY, STAND_RECOVERY;
    private static final ModConfigSpec.ConfigValue<String> EXP_LOST, ITEMS_LOST;
    private static final ModConfigSpec.BooleanValue KEEP_LEVEL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("OMORI's PLOT ARMOR: the first blow that would defeat an OMORI leaves it at 1 HEART instead.").push("plotArmor");
        PLOT_ARMOR_RECHARGE = builder.comment("Seconds out of combat before it is back.").defineInRange("rechargeSeconds", 20, 0, 3600);
        PLOT_ARMOR_GRACE = builder.comment("Seconds its HEART can't go below 1 after it saves OMORI.").defineInRange("graceSeconds", 3, 0, 60);
        builder.pop();
        builder.comment("Defeated without PLOT ARMOR: no death; the WHITE DOOR comes, red hands drag OMORI back to WHITE SPACE.",
                "Amounts: a whole number (\"30\") or a percentage (\"25%\").").push("defeat");
        EXP_LOST = builder.comment("OMORI EXP lost, dropped as experience orbs: points, or a share of its EXP.")
                .define("expLost", "10%", DefeatConfig::validAmount);
        KEEP_LEVEL = builder.comment("Whether the EXP lost never takes a level away (only the EXP gathered towards the next one).")
                .define("keepLevel", true);
        ITEMS_LOST = builder.comment("Items dropped: how many, or a share of all it carries (not what it wears). Items of other mods and Minecraft's go",
                        "first, then this mod's; the SHINY KNIFE, the REMOTE EXECUTOR equipped and LOST DATA never.")
                .define("itemsLost", "25%", DefeatConfig::validAmount);
        DOOR_OPEN = builder.comment("Seconds the WHITE DOOR (and WHITE SPACE's way back) stays open after it opens; anyone can go through.")
                .defineInRange("doorOpenSeconds", 20, 1, 3600);
        ESCAPE_RECOVERY = builder.comment("% of its max HEART and JUICE OMORI gets back as it reaches WHITE SPACE (dragged in by the red hands,",
                        "or fallen into its door from the void): its HEART comes back to that much, its JUICE gets that much more (100: all).")
                .defineInRange("escapeRecoveryPercent", 50, 0, 100);
        builder.pop();
        builder.comment("Defeated in WHITE SPACE itself (\"OMORI did not succumb.\"): it gets up again where it is.").push("whiteSpace");
        STAND_RECOVERY = builder.comment("% of its max HEART and JUICE OMORI gets back as it gets up: its HEART comes back to that much, its",
                        "JUICE gets that much more (100: all).")
                .defineInRange("notSuccumbRecoveryPercent", 50, 0, 100);
        builder.pop();
        SPEC = builder.build();
    }

    private DefeatConfig() {
    }

    /** "30" or "25%" (0 to 100). */
    static boolean validAmount(Object value) {
        return value instanceof String s && parse(s) != null;
    }

    /** An amount: {@code percent} or a whole count. */
    public record Amount(double value, boolean percent) {

        /** How much of {@code of}: the count itself (at most {@code of}), or that share of it (rounded up). */
        public int of(int of) {
            if (of <= 0 || value <= 0) {
                return 0;
            }
            return percent ? (int) Math.min(of, Math.ceil(of * value / 100)) : (int) Math.min(of, value);
        }
    }

    @javax.annotation.Nullable
    static Amount parse(String text) {
        String s = text.trim();
        boolean percent = s.endsWith("%");
        if (percent) {
            s = s.substring(0, s.length() - 1).trim();
        }
        try {
            double v = Double.parseDouble(s);
            if (v < 0 || percent && v > 100 || !percent && v != Math.floor(v)) {
                return null;
            }
            return new Amount(v, percent);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static int plotArmorRechargeTicks() {
        return get(PLOT_ARMOR_RECHARGE) * 20;
    }

    public static int plotArmorGraceTicks() {
        return get(PLOT_ARMOR_GRACE) * 20;
    }

    public static Amount expLost() {
        Amount amount = parse(get(EXP_LOST));
        return amount != null ? amount : new Amount(0, false);
    }

    public static boolean keepLevel() {
        return get(KEEP_LEVEL);
    }

    public static Amount itemsLost() {
        Amount amount = parse(get(ITEMS_LOST));
        return amount != null ? amount : new Amount(0, false);
    }

    public static int doorOpenTicks() {
        return get(DOOR_OPEN) * 20;
    }

    /** % of its max HEART and JUICE OMORI gets back reaching WHITE SPACE defeated (defeat.escapeRecoveryPercent). */
    public static int escapeRecoveryPercent() {
        return get(ESCAPE_RECOVERY);
    }

    /** % of its max HEART and JUICE OMORI gets back getting up in WHITE SPACE (whiteSpace.notSuccumbRecoveryPercent). */
    public static int notSuccumbRecoveryPercent() {
        return get(STAND_RECOVERY);
    }

    /** For tests: what OMORI gets back, reaching WHITE SPACE defeated and getting up there. */
    public static void setRecoveryForTests(int escapePercent, int notSuccumbPercent) {
        ESCAPE_RECOVERY.set(escapePercent);
        STAND_RECOVERY.set(notSuccumbPercent);
    }

    /** For tests: the config's values set at once. */
    public static void setForTests(int rechargeSeconds, String expLost, String itemsLost, int doorSeconds) {
        PLOT_ARMOR_RECHARGE.set(rechargeSeconds);
        EXP_LOST.set(expLost);
        ITEMS_LOST.set(itemsLost);
        DOOR_OPEN.set(doorSeconds);
    }
}
