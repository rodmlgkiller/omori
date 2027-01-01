package com.omori.omorimod.stats;

import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What OMORI's menus say of points of HEART, JUICE, ATK and DEF ("Heals 60 HEART.", "HEART +30, DEF +5"), told as many as
 * they really are for the OMORI that reads them when the config's tables are not as they come (a SNACK: AsItComes#heartTimes;
 * what its CHARM and its knife give: OmoriStats.Worth). With the tables as they come, OMORI's own words, untouched.
 */
public final class StatWords {

    /** Who reads them: the client's player (client/OmoriModClient sets it; none on a server by itself). */
    public static Supplier<Player> reader = () -> null;

    /** "60 HEART", "60 de HEART" (not "40% of HEART": a share already). */
    private static final Pattern POINTS = Pattern.compile("(?<![\\d.%])(\\d+)( de | )(HEART|JUICE)\\b");
    /** "HEART +30", "DEF -5". */
    private static final Pattern GIVES = Pattern.compile("\\b(HEART|JUICE|ATK|DEF) ([+-])(\\d+)\\b");

    private StatWords() {
    }

    /** What a SNACK does. */
    public static Component snack(Component words) {
        Player reader = omori(StatWords.reader.get());
        if (reader == null) {
            return words;
        }
        Matcher at = POINTS.matcher(words.getString());
        return Component.literal(at.replaceAll(found -> Matcher.quoteReplacement(number(Integer.parseInt(found.group(1))
                * (double) (found.group(3).equals("HEART") ? AsItComes.heartTimes(reader) : AsItComes.juiceTimes(reader)), found.group(3).equals("JUICE"))
                + found.group(2) + found.group(3))));
    }

    /** What a CHARM does (or one of OMORI's knives: {@link KnifeKind#stats}). */
    public static String gives(String words, @Nullable Player who) {
        Player of = omori(who);
        if (of == null) {
            return words;
        }
        OmoriStats.Worth worth = OmoriStats.Worth.of(OmoriExp.getLevel(of), KnifeRules.kind(of));
        return GIVES.matcher(words).replaceAll(found -> {
            DoubleUnaryOperator times = points -> points * switch (found.group(1)) {
                case "HEART" -> worth.heart();
                case "JUICE" -> worth.juice();
                case "ATK" -> worth.attack();
                default -> worth.defense();
            };
            return Matcher.quoteReplacement(found.group(1) + " " + found.group(2) + number(times.applyAsDouble(Integer.parseInt(found.group(3))), false));
        });
    }

    /** An OMORI with other tables than the ones that come: for anyone else the words are right as they are. */
    @Nullable
    private static Player omori(@Nullable Player who) {
        return who != null && OmoriStatsConfig.changed() && JuiceUtil.isOmori(who) ? who : null;
    }

    /** That many points, as a person writes them: whole ones, or under ten with a decimal if it has any. */
    public static String number(double points, boolean whole) {
        return whole || points >= 9.95 || Math.abs(points - Math.rint(points)) < 0.05 ? String.valueOf(Math.round(points))
                : String.format(Locale.ROOT, "%.1f", points);
    }
}
