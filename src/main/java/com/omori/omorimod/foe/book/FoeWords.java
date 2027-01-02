package com.omori.omorimod.foe.book;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.balance.Loadout;
import net.minecraft.network.chat.Component;

/** The figures of OMORI's enemies as they are told (client/FoeCard, /omorifoes): each of them as it is set. */
public final class FoeWords {

    private static final String KEY = "foes." + OmoriMod.MOD_ID + ".screen.card.";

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
        float times = rules.sheet.homes().stream().filter(home -> home.place() == place).map(FoeSheet.Home::times).findFirst().orElse(1F);
        return rules.sheet.heart(level) * times * rules.times(FoeStat.HEART);
    }

    /** What a blow of that takes, of the HEART of an OMORI of its level. */
    public static float blow(FoeRules rules, FoeSkill skill) {
        return rules.share(skill) * rules.times(FoeStat.DAMAGE);
    }

    /** ...and of whoever is no OMORI. */
    public static float blowOnOthers(FoeRules rules, FoeSkill skill) {
        return rules.sheet.kind.minecraftDamage() / rules.sheet.kind.share() * blow(rules, skill) * rules.times(FoeStat.OTHERS_DAMAGE);
    }

    /** What its usual blow is: what it does if nothing else; or, of one that does nothing between one thing and the next, the first that takes anything. */
    @org.jetbrains.annotations.Nullable
    public static FoeSkill usual(FoeSheet sheet) {
        return sheet.basic() != null && sheet.basic().share() > 0 ? sheet.basic() : sheet.skills().stream().filter(skill -> skill.share() > 0).findFirst().orElse(null);
    }
}
