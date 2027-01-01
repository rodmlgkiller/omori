package com.omori.omorimod.followup;

import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.stats.AsItComes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * What OMORI's four third follow-ups (the user's "ultis": FINAL STRIKE, FRENZY, TERMINATE, MEMENTO MORI) are worth on
 * another player: as much as each other, each played as well (the user's, 2027-01-01: "podrias hacer un repaso de balanceo a
 * las ultis de omori por ejemplo normalmente lo que consigo con el followup 3 de angry es un multiplier de x5 de daño y uno
 * de x2 que se consigue un segundo despues de iniciar el minijuego es suficiente para oneshotear un jugador full
 * equipamiento maxeado, sin embargo la skill 3 de happy no llega a matar a un jugador ni siquiera al acertar el minijuego
 * al maximo, lo mismo con la skill neutral, y la skill de sad tambien oneshotea").
 * <p>
 * By their own rules they are far from it: of G, a hit of OMORI's knife's, FRENZY with every key hit is 10; FINAL STRIKE
 * with every cut timed 12.2; MEMENTO MORI 15 (ten critical hits); TERMINATE 9 times its wrath (five hits, FURIOUS, ×1.8),
 * which has no ceiling: 18 at ×2, 45 at ×5. And Minecraft's armor makes more of that: netherite takes half of what FRENZY
 * and FINAL STRIKE deal, and a sixth of what the other two do (the heavier a blow, the less of it armor takes). On a player
 * in netherite with Protection IV, by an OMORI as strong as one (balance/): 14, 15, 27, and 28 (×2) to 77 (×5) of their 20
 * of health.
 * <p>
 * So, on a player, each is worth what MEMENTO MORI is, near enough, played well: its keys hit, its cuts timed, a wrath of ×5
 * (ten lines through the heart's middle, or so). That brings down a player in netherite who has all their health; played
 * badly, none of them does much. FRENZY a little more than the others: it takes its fifteen seconds, in which a player
 * heals. On anyone else (Minecraft's creatures, the mod's own) they are what they were.
 * <p>
 * As it comes; switched off ({@link UltisConfig}), on a player too they are what they are by their own rules. And however
 * hard, none of them kills at once a player (no OMORI) who had most of their health: {@link OneShotGuard}.
 * <p>
 * Checked by the test "ultis" (src/testmod, UltiTests).
 */
public final class Ultis {

    /** FINAL STRIKE's cuts, this many times as hard as the skill's (on anyone else: {@link FollowUps#FINAL_STRIKE_TIMES}). */
    public static final float FINAL_STRIKE_TIMES = 4;
    /** TERMINATE, so many knife hits' worth for each point of its wrath (on anyone else: {@link AngryFollowUps#TERMINATE_HARD}). */
    public static final float TERMINATE_HARD = 1.7F;
    /** FRENZY, every key hit: so many knife hits' worth, three tenths of them its last cut's (on anyone else: {@link HappyFollowUps#CUTS_WORTH} and {@link HappyFollowUps#FINISH_WORTH}). */
    public static final float FRENZY_WORTH = 14;

    private Ultis() {
    }

    /** Whether {@code target} is another player, nobody of the mod's own (OMORI?, STRANGER: their fights are as they were). */
    static boolean player(ServerPlayer caster, LivingEntity target) {
        return target instanceof Player && !AsItComes.fight(caster, target);
    }

    /** ...and one on whom the four are worth as much as each other. */
    private static boolean even(ServerPlayer caster, LivingEntity target) {
        return UltisConfig.even() && player(caster, target);
    }

    public static float finalStrikeTimes(ServerPlayer caster, LivingEntity target) {
        return even(caster, target) ? FINAL_STRIKE_TIMES : FollowUps.FINAL_STRIKE_TIMES;
    }

    public static float terminateHard(ServerPlayer caster, LivingEntity target) {
        return even(caster, target) ? TERMINATE_HARD : AngryFollowUps.TERMINATE_HARD;
    }

    /**
     * What is left of FRENZY past {@code target}'s armor: all its cuts together ({@code finish}: its last cut). On a player its
     * armor has its say once on the whole of it, as it does on the other three's.
     */
    public static float frenzy(ServerPlayer caster, LivingEntity target, boolean finish) {
        float hit = AsItComes.hit(caster, target), cuts = HappyFollowUps.CUTS_WORTH, last = HappyFollowUps.FINISH_WORTH;
        return even(caster, target)
                ? SkillEffects.afterArmorOf(caster, target, hit * FRENZY_WORTH) * (finish ? last : cuts) / (cuts + last)
                : SkillEffects.afterArmorOf(caster, target, hit * (finish ? last : cuts));
    }
}
