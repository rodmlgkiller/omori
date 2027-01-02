package com.omori.omorimod.foe.book;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.Loadout;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The figures of OMORI's enemies as they are told (client/FoeCard, /omorifoes): each of them as it is set. */
public final class FoeWords {

    private static final String KEY = "foes." + OmoriMod.MOD_ID + ".screen.card.";
    /** The health of a player with nothing on them. */
    private static final int MOST = 20;

    private FoeWords() {
    }

    public static Component number(double number) {
        return Component.literal(Loadout.number(number >= 100 ? Math.round(number) : Math.round(number * 10) / 10.0));
    }

    public static Component part(double share) {
        return Component.literal(Loadout.number(Math.round(share * 1000) / 10.0) + "%");
    }

    /** What that damage takes of whoever is no OMORI and wears nothing. */
    public static Component hearts(double damage) {
        String hearts = Loadout.number(Math.round(damage / 2 * 10) / 10.0);
        return Component.translatable(KEY + (hearts.equals("1") ? "heart.one" : "hearts"), hearts);
    }

    /** From so many ticks to so many, in seconds. */
    public static Component seconds(int least, int most) {
        String from = Loadout.number(Math.round(least / 2.0) / 10.0), to = Loadout.number(Math.round(most / 2.0) / 10.0);
        return Component.translatable(KEY + "s", from.equals(to) ? from : from + "-" + to);
    }

    public static Component levels(int[] two) {
        return Component.literal(two[0] == two[1] ? String.valueOf(two[0]) : two[0] + " - " + two[1]);
    }

    /** Its HEART there, at that level. */
    public static float heart(FoeRules rules, FoePlace place, int level) {
        FoeSheet.Home home = rules.sheet.home(place);
        return rules.sheet.heart(level) * (home == null ? 1 : home.times()) * rules.times(FoeStat.HEART);
    }

    /** What a blow of that takes there, of the HEART of an OMORI of its level. */
    public static double blow(FoeRules rules, FoeSkill skill, FoePlace place, int level) {
        return rules.share(skill, place, level) * rules.damage(skill, false);
    }

    /** ...told: that part; no more than that, where nothing of its takes more. */
    public static Component takes(FoeRules rules, FoeSkill skill, FoePlace place, int level) {
        Component part = part(blow(rules, skill, place, level));
        return rules.capped(skill, place, level) ? Component.translatable(KEY + "most", part) : part;
    }

    /** ...and of whoever is no OMORI, with nothing on: in Minecraft's damage. */
    public static double blowOnOthers(FoeRules rules, FoeSkill skill, FoePlace place, int level) {
        return (skill.isOfTheirs() ? MOST : rules.minecraft(skill, level)) * rules.share(skill, place, level) * rules.damage(skill, true);
    }

    /** What its usual blow is there: what it does if nothing else; or, of one that does nothing between one thing and the next, the first that takes anything. */
    @org.jetbrains.annotations.Nullable
    public static FoeSkill usual(FoeSheet sheet, FoePlace place) {
        List<FoeSkill> skills = sheet.skills(place);
        return skills.stream().filter(skill -> skill.always() && skill.share() > 0).findFirst()
                .orElseGet(() -> skills.stream().filter(skill -> skill.share() > 0).findFirst().orElse(null));
    }
}
