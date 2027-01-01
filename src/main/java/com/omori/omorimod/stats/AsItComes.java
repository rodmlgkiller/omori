package com.omori.omorimod.stats;

import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.stranger.StrangerLittleOne;
import com.omori.omorimod.twoside.MirrorOmori;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * OMORI's numbers as they come (the tables OmoriStatsConfig has by default, what KnifeKind says each knife hits for),
 * whatever the config makes of them: what every fight of the mod's own is reckoned in.
 * <p>
 * The user's (2027-01-01): "que los bosses enemigos y peleas del mod se mantengan a la misma dificultad sin importar el
 * como esten distribuidas las estadísticas de omori, eso si en referente al nivel para el que estan pensados los bosses no
 * cambia [...] si va a un mayor o menor nivel a un boss eso deberia afectarle de la misma manera y en la misma medida". So
 * between an OMORI and one of the mod's own ({@link #own}):
 * <ul>
 *     <li>what OMORI deals is what it would deal at its level with the tables as they come ({@link #attack}: its ATTACK,
 *     its knife; {@link #against}: its LUCK, its HIT, its SPEED), and its basic hits so much harder or softer as it
 *     swings slower or faster than it would ({@link #swings});</li>
 *     <li>what it takes is worked out of the HEART an OMORI of that one's level has as it comes, through its DEFENSE as
 *     it comes ({@link #defense}), and is that share of the HEART it has ({@link #heartTimes});</li>
 *     <li>what gives it points of HEART or JUICE back (SNACKS, drops of JUICE, a SAD OMORI's JUICE taken for its HEART),
 *     and what its skills cost it there, are the same share of what it can hold ({@link #heartTimes},
 *     {@link #juiceTimes}).</li>
 * </ul>
 * With the tables as they come all of these are 1 and nothing of this changes anything. Anyone else (Minecraft's
 * creatures, other players) meets OMORI as the config has it; there, only what is a fixed amount of OMORI's own
 * (SUFFOCATE, the TOYS, what a critical hit adds) goes with how hard it hits ({@link #attackTimes}).
 * <p>
 * Not evened out: how fast it walks (a tenth faster at the most with the table as it comes).
 */
public final class AsItComes {

    private AsItComes() {
    }

    /** For tests: whom else these count as one of the mod's own (a husk that stands for one); null: nobody. */
    @Nullable
    public static Predicate<Entity> ownForTests;

    /** Whether that is one of the mod's own to fight: OMORI's enemies (foe/OmoriFoe), STRANGER and what it calls, OMORI?. */
    public static boolean own(@Nullable Entity entity) {
        return entity instanceof OmoriFoe || entity instanceof StrangerPlayer || entity instanceof MirrorOmori
                || entity instanceof StrangerLittleOne || ownForTests != null && ownForTests.test(entity);
    }

    /** Whether what is between those two is one of the mod's own fights. */
    public static boolean fight(@Nullable Entity one, @Nullable Entity other) {
        return own(one) || own(other);
    }

    /** Whether that one is an OMORI whose numbers the config has changed. */
    private static boolean changed(@Nullable Entity entity) {
        return entity instanceof Player player && OmoriStatsConfig.changed() && JuiceUtil.isOmori(player);
    }

    /**
     * Whether a blow of {@code from}'s on {@code hurt}, an OMORI, was reckoned as it comes and not yet made the share of the
     * HEART that one has: an OMORI's on OMORI?, OMORI?'s on an OMORI, and anyone else's on OMORI?. (What the mod's other
     * enemies deal to an OMORI is that share already, as they hit: foe/OmoriFoe, stranger/StrangerFight.)
     */
    static boolean reckoned(@Nullable Entity from, LivingEntity hurt) {
        return from != null && from != hurt && changed(hurt) && (from instanceof MirrorOmori || hurt instanceof MirrorOmori && !own(from));
    }

    /** An OMORI's stats in what is between it and {@code other}: as they come in the mod's own fights, as the config has them in any other. */
    public static OmoriStats against(Player player, @Nullable Entity other) {
        return fight(player, other) ? OmoriStats.asItComes(player) : OmoriStats.current(player);
    }

    /** Whether what {@code attacker} deals to {@code target} is to be evened out: an OMORI with other tables, in one of the mod's own fights. */
    public static boolean evened(LivingEntity attacker, @Nullable Entity target) {
        return fight(attacker, target) && changed(attacker);
    }

    /** What {@code attacker}'s hit is worth against {@code target} (its attack damage): as it comes in the mod's own fights. */
    public static double attack(LivingEntity attacker, @Nullable Entity target) {
        return evened(attacker, target) ? attack((Player) attacker) : attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** The same, what skills and follow-ups are reckoned in: one hit of its knife's worth. */
    public static float hit(LivingEntity attacker, @Nullable Entity target) {
        return (float) attack(attacker, target);
    }

    /**
     * What so many points of a stat that counts as ATTACK does (LUCKY SLICE's LUCK, VERTIGO's SPEED) add to an OMORI's hit on
     * {@code target}: a tenth of them, as much more or less as it hits ({@link #attackTimes}).
     */
    public static float points(LivingEntity attacker, @Nullable Entity target, double stat) {
        return (float) (stat / 10) * attackTimes(attacker, target);
    }

    /** An OMORI's attack damage, its ATTACK and its knife's as they come (and whatever else makes it more or less, as it is). */
    private static double attack(Player omori) {
        double stat = OmoriStats.unfeltAsItComes(omori).attack() / 10;
        KnifeKind knife = KnifeRules.kind(omori);
        double more = knife.attack() - OmoriStatsConfig.knife(knife);
        return total(omori, Attributes.ATTACK_DAMAGE, m -> m.is(OmoriStatsApplier.ATTACK) ? stat : m.is(Item.BASE_ATTACK_DAMAGE_ID) ? m.amount() + more : m.amount());
    }

    /** How many times as hard as it comes an OMORI hits (1: as it comes): what is a fixed amount of its own, on anyone but the mod's own. */
    public static float attackTimes(LivingEntity attacker, @Nullable Entity target) {
        return fight(attacker, target) || !changed(attacker) ? 1
                : (float) (attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) / Math.max(1e-3, attack((Player) attacker)));
    }

    /**
     * What each of its basic hits on {@code target} is multiplied by for its swinging slower or faster than it would as it
     * comes (SPEED: OmoriStatsApplier): in the mod's own fights it takes as much away in a while.
     */
    public static float swings(LivingEntity attacker, @Nullable Entity target) {
        return evened(attacker, target)
                ? (float) (OmoriStatsApplier.swings(OmoriStats.unfeltAsItComes((Player) attacker)) / OmoriStatsApplier.swings(OmoriStats.unfelt((Player) attacker))) : 1;
    }

    /** The armor (DEFENSE) of an OMORI as it comes (of anyone else, as it is: OmoriArmor#uncappedArmor). */
    public static double defense(LivingEntity hurt) {
        if (!changed(hurt)) {
            return OmoriArmor.uncappedArmor(hurt);
        }
        double stat = OmoriStats.asItComes((Player) hurt).defense();
        return OmoriArmor.total(hurt.getAttribute(Attributes.ARMOR), m -> m.is(OmoriStatsApplier.DEFENSE) ? stat : m.amount());
    }

    /** How many times the HEART it would have as it comes an OMORI has (1: as it comes, or no OMORI). */
    public static float heartTimes(@Nullable Entity entity) {
        if (!changed(entity)) {
            return 1;
        }
        Player omori = (Player) entity;
        double stat = OmoriStats.asItComes(omori).heart() - OmoriStatsApplier.BASE_MAX_HEALTH;
        return (float) (omori.getMaxHealth() / Math.max(1, total(omori, Attributes.MAX_HEALTH, m -> m.is(OmoriStatsApplier.HEART) ? stat : m.amount())));
    }

    /**
     * The last of its HEART: what PLOT ARMOR (and a LUCKY TOKEN) leaves one with, and under which an OMORI is beaten. 1;
     * with less HEART than it has as it comes, as much less of it (of the 28 it has made for stone and leather, that 1
     * would be a long way off none; of a low level's, half of it). In sixty-fourths: what is taken off any HEART down to one
     * of those leaves exactly that, as with the 1 (a hair under it, and a blow of nothing at all would bring it down).
     */
    public static float last(@Nullable Entity entity) {
        float times = heartTimes(entity);
        return times >= 1 ? 1 : Math.max(1, Math.round(times * 64)) / 64F;
    }

    /** How many times the JUICE it could hold as it comes an OMORI can hold (1: as it comes, or no OMORI). */
    public static float juiceTimes(@Nullable Entity entity) {
        return changed(entity) ? JuiceUtil.get((Player) entity).max() / (float) Math.max(1, OmoriStats.asItComes((Player) entity).juice()) : 1;
    }

    /** How much of an OMORI's HEART a point of its JUICE stands for (a SAD one's taken for its HEART...): one point, as it comes and of anyone else's. */
    public static double heartPerJuice(LivingEntity entity) {
        return changed(entity) ? heartTimes(entity) / (double) juiceTimes(entity) : 1;
    }

    private static boolean healing;

    /** An OMORI given that much HEART back by the mod itself: as it is ({@link OmoriCombat#onHealed}). */
    public static void heal(LivingEntity omori, float amount) {
        healing = true;
        try {
            omori.heal(amount);
        } finally {
            healing = false;
        }
    }

    static boolean healing() {
        return healing;
    }

    private static double total(Player player, Holder<Attribute> attribute, ToDoubleFunction<AttributeModifier> amounts) {
        AttributeInstance instance = player.getAttribute(attribute);
        return instance == null ? 0 : attribute.value().sanitizeValue(OmoriArmor.total(instance, amounts));
    }
}
