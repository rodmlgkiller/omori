package com.omori.omorimod.balance;

import java.util.SplittableRandom;

/**
 * An OMORI and a player with some weapon and armor, one against one, tick by tick, by the mod's own rules and Minecraft's:
 * what "even" is reckoned by (balance/Balance). Plain numbers: nothing of the game in it.
 * <p>
 * Each gives its blow as soon as its attack is whole again, or up to {@link #LATE} ticks later (a person's). The player's:
 * its weapon's, through OMORI's DEFENSE, a fifth more or less by chance (OmoriCombat); it gets its health back as a player
 * that has eaten well does (FoodData: fast while its food lasts, then slowly, then not). OMORI's: its basic hits (its HIT,
 * its LUCK, the least they take: OmoriCombat) and, if they count, a skill every {@link #SKILL_EVERY} ticks or so while its
 * JUICE lasts (four it has learned by level 50, one after another: {@link #SKILLS}) and ATTACK AGAIN each time it has the
 * ENERGY, on the next hit of its that lands; the first blow that would end it leaves it at 1 HEART and no more for a moment
 * (PLOT ARMOR). Blows that land while the other is still flashing from the last come to nothing, as in the game, but a skill's.
 * <p>
 * A tick of it is one of the game's: each of them in its turn (whoever was there first, first: all through the duel), and
 * then what was on its way lands (skill/SkillEffects, as the tick ends).
 */
final class Duel {

    /** What is counted: OMORI's skills and follow-ups; the player's healing; PLOT ARMOR, so many ticks (0: none); both jumping for their critical hits. */
    record Counts(boolean skills, boolean regeneration, int plotArmor, boolean criticals) {
    }

    /**
     * An OMORI: its HEART, its DEFENSE (armor points, no cap), a whole hit, its hits a second, its LUCK and its HIT (%),
     * what a critical hit adds, the least a basic hit takes, its JUICE, the most its armor takes off (0 to 1); the HEART it
     * has as it comes.
     */
    record Omori(double heart, double defense, double hit, double swings, double luck, double lands, double critical, double least, int juice,
                 double armorMost, double comes) {

        /** The last of its HEART (stats/AsItComes#last): less than that left, it is beaten. */
        double last() {
            return heart >= comes ? 1 : Math.max(1, Math.round(heart / comes * 64)) / 64.0;
        }

        /** What is left of a hit once its DEFENSE has had its say (OmoriArmor, no toughness). */
        double takes(double damage) {
            double most = armorMost * 25;
            return damage * (1 - Math.clamp(defense - damage / 2, Math.min(defense * 0.2, most), most) / 25);
        }

        Omori with(double heart, double defense, double hit, double critical, double least) {
            return new Omori(heart, defense, hit, swings, luck, lands, critical, least, juice, armorMost, comes);
        }
    }

    /** How one ended: after how many ticks, whether OMORI was left standing. */
    record End(int ticks, boolean omori) {
    }

    /** One of OMORI's skills: the level that teaches it, its JUICE, how many times a whole hit each of its cuts is and when each lands. */
    record Cast(int level, int juice, boolean critical, double[] hits, int[] at) {
    }

    /** HACK AWAY, EXPLOIT, STAB, TRICK (skill/Skill, SkillEffects), on one foe that feels nothing. */
    private static final Cast[] SKILLS = {
            new Cast(10, 30, false, new double[]{1, 1, 1, 1, 2}, new int[]{3, 9, 16, 22, 29}),
            new Cast(30, 30, false, new double[]{2.5}, new int[]{3}),
            new Cast(3, 13, true, new double[]{1.5}, new int[]{13}),
            new Cast(15, 20, false, new double[]{3}, new int[]{24})};
    /** From one skill to the next: four seconds or so (as OMORI? paces them, twoside/MirrorBrain). */
    static final int SKILL_EVERY = 72, SKILL_MORE = 16;
    /** ATTACK AGAIN (followup/FollowUps): its ENERGY, what is left of its cuts of two hits and its LUCK, when they land after the hit that sets it off; a point of ENERGY each so many ticks, hurt. */
    private static final int AGAIN_ENERGY = 3, ENERGY_EVERY = 100;
    private static final double AGAIN = 0.7;
    private static final int[] AGAIN_AT = {3, 16};

    private static final double VARIANCE = 0.2, CRITICAL = 1.5;
    private static final int LATE = 3;
    /** Nobody down after so long: whoever has the more of its own left. */
    private static final int LONGEST = 20 * 60 * 10;
    /** What a player that has eaten well has over its food. */
    private static final double FED = 20;

    private Duel() {
    }

    /** Those of them an OMORI of that level has learned. */
    static java.util.List<Cast> skills(int level) {
        return java.util.Arrays.stream(SKILLS).filter(cast -> cast.level <= level).toList();
    }

    /** How many ticks from one whole hit to the next (the attack whole as the game reckons it: half a tick before). */
    static int every(double swings) {
        return (int) Math.ceil(20 / Math.max(0.01, swings) - 0.5);
    }

    /**
     * The player that is hit: its health and its food.
     * ({@code strength}: of one worth more or less than a player, how many times its health, and as much its healing.)
     */
    static final class Body {
        private final Gear gear;
        private final boolean heals;
        private final double strength, most;
        private double health, over = FED, tired, last;
        private int food = 20, timer, flashing;

        Body(Gear gear, double strength, boolean heals) {
            this.gear = gear;
            this.heals = heals;
            this.strength = strength;
            this.most = health = gear.health() * strength;
        }

        /** A tick of it: FoodData#tick. */
        void tick() {
            flashing = Math.max(0, flashing - 1);
            if (!heals) {
                return;
            }
            if (tired > 4) {
                tired -= 4;
                if (over > 0) {
                    over = Math.max(over - 1, 0);
                } else {
                    food = Math.max(food - 1, 0);
                }
            }
            if (over > 0 && food >= 20 && health < most) {
                if (++timer >= 10) {
                    double eats = Math.min(over, 6);
                    heal(eats / 6);
                    tired += eats;
                    timer = 0;
                }
            } else if (food >= 18 && health < most) {
                if (++timer >= 80) {
                    heal(1);
                    tired += 6;
                    timer = 0;
                }
            } else {
                timer = 0;
            }
        }

        private void heal(double points) {
            health = Math.min(most, health + points * strength);
        }

        /** The part of its health it has left (0, or under: none). */
        double left() {
            return health / most;
        }

        /** Whether a weapon's blow would come to nothing now: still flashing from the last (an OMORI's basic hit is never the harder one then: OmoriCombat). */
        boolean flashes() {
            return flashing > 10;
        }

        /** Hit for that much (before its armor) as by any mob: flashing still from the last, by no more than this one is harder than that. */
        void hurt(double damage) {
            double more = flashes() ? damage - last : damage;
            if (more <= 0) {
                return;
            }
            flashing = flashes() ? flashing : 20;
            last = damage;
            health -= gear.takes(more);
            tired += 0.1;
        }

        /** That part of all its health gone, whatever it wears (a fall). */
        void loses(double part) {
            if (!flashes()) {
                flashing = 20;
                last = part * most;
                health -= part * most;
            }
        }

        /** Hit for that much (before its armor; {@code least}: no less than that after it), flashing from it for {@code flash} ticks. */
        void hit(double damage, double least, int flash) {
            flashing = 10 + flash;
            health -= Math.max(gear.takes(damage), least);
            tired += 0.1;
        }
    }

    /** One of them: an OMORI and a player with that gear, worth {@code strength} times one (its health, its hits). */
    static End fight(Omori omori, Gear gear, double strength, Counts counts, SplittableRandom chance) {
        Body player = new Body(gear, strength, counts.regeneration);
        double heart = omori.heart, last = omori.last();
        int juice = omori.juice, energy = 0, charged = -ENERGY_EVERY, safe = -1, flashing = 0;
        boolean armor = counts.plotArmor > 0, ready = false, first = chance.nextBoolean();
        int theirs = Math.max(10, every(gear.swings())), mine = every(omori.swings);
        int nextTheirs = chance.nextInt(LATE + 1), nextMine = chance.nextInt(LATE + 1), nextSkill = mine / 2 + chance.nextInt(SKILL_MORE), skill = chance.nextInt(SKILLS.length);
        int flash = Math.min(10, (int) (20 / omori.swings * 0.8));
        double again = (2 * omori.hit + omori.luck / 10 * omori.critical / 2) * AGAIN;
        // (What is on its way: each blow of a skill, when it lands.)
        double[] coming = new double[64];
        boolean[] sure = new boolean[64];
        for (int tick = 0; tick < LONGEST; tick++) {
            for (int turn = 0; turn < 2; turn++) {
                if (first == (turn == 0)) {
                    // The player's blow.
                    player.tick();
                    if (tick >= nextTheirs) {
                        nextTheirs = tick + theirs + chance.nextInt(LATE + 1);
                        player.tired += 0.1;
                        if (flashing <= 10) {
                            flashing = 20;
                            double blow = (gear.damage() * (counts.criticals ? CRITICAL : 1) + gear.sharpness()) * varies(chance);
                            heart -= omori.takes(blow) * strength;
                            if (tick - charged >= ENERGY_EVERY) {
                                charged = tick;
                                energy = Math.min(10, energy + 1);
                            }
                            if (tick < safe) {
                                heart = Math.max(last, heart);
                            } else if (heart < last) {
                                if (!armor) {
                                    return new End(tick, false);
                                }
                                armor = false;
                                heart = last;
                                safe = tick + counts.plotArmor;
                            }
                        }
                    }
                    continue;
                }
                // OMORI's: its basic hit, ATTACK AGAIN after it if that was ready...
                flashing = Math.max(0, flashing - 1);
                if (tick >= nextMine) {
                    nextMine = tick + mine + chance.nextInt(LATE + 1);
                    if (!player.flashes() && chance.nextDouble() * 100 < omori.lands) {
                        boolean critical = chance.nextDouble() * 100 < omori.luck;
                        player.hit(omori.hit * (critical ? CRITICAL : 1) * (counts.criticals ? CRITICAL : 1) * varies(chance)
                                + (critical ? omori.critical : 0), omori.least, flash);
                        if (ready) {
                            energy -= AGAIN_ENERGY;
                            for (int at : AGAIN_AT) {
                                coming[tick + at & 63] += again;
                            }
                        }
                    }
                }
                // ...and its skills (and its follow-up, made ready).
                if (counts.skills) {
                    Cast cast = SKILLS[skill];
                    if (tick >= nextSkill && juice >= cast.juice) {
                        juice -= cast.juice;
                        for (int i = 0; i < cast.at.length; i++) {
                            int at = tick + cast.at[i] & 63;
                            coming[at] += cast.hits[i] * omori.hit;
                            sure[at] |= cast.critical;
                        }
                        skill = (skill + 1) % SKILLS.length;
                        nextSkill = tick + SKILL_EVERY + chance.nextInt(SKILL_MORE + 1);
                    }
                    ready = energy >= AGAIN_ENERGY;
                }
                if (player.health <= 0) {
                    return new End(tick, true);
                }
            }
            // What was on its way for the tick after this one: as this one ends.
            int next = tick + 1 & 63;
            if (coming[next] > 0) {
                boolean critical = sure[next] || chance.nextDouble() * 100 < omori.luck;
                if (chance.nextDouble() * 100 < omori.lands) {
                    player.hit(coming[next] * (critical ? CRITICAL : 1) * varies(chance) + (critical ? omori.critical : 0), 0, 10);
                }
                coming[next] = 0;
                sure[next] = false;
                if (player.health <= 0) {
                    return new End(tick, true);
                }
            }
        }
        return new End(LONGEST, heart / omori.heart >= player.health / player.most);
    }

    /** How long that player's blows take to bring an OMORI down, no PLOT ARMOR (ticks). */
    static int falls(Omori omori, Gear gear, double strength, Counts counts, SplittableRandom chance) {
        int every = Math.max(10, every(gear.swings())), tick = chance.nextInt(LATE + 1);
        for (double heart = omori.heart; tick < LONGEST; tick += every + chance.nextInt(LATE + 1)) {
            heart -= omori.takes((gear.damage() * (counts.criticals ? CRITICAL : 1) + gear.sharpness()) * varies(chance)) * strength;
            if (heart <= 0) {
                return tick;
            }
        }
        return LONGEST;
    }

    /** ...and one like it (ticks). */
    static int falls(Gear gear, Counts counts, SplittableRandom chance) {
        Body other = new Body(gear, 1, counts.regeneration);
        int every = Math.max(10, every(gear.swings())), next = chance.nextInt(LATE + 1);
        for (int tick = 0; tick < LONGEST; tick++) {
            other.tick();
            if (tick >= next) {
                next = tick + every + chance.nextInt(LATE + 1);
                other.hit(gear.damage() * (counts.criticals ? CRITICAL : 1) + gear.sharpness(), 0, 10);
                // (It hits back: a little more tired.)
                other.tired += 0.1;
                if (other.health <= 0) {
                    return tick;
                }
            }
        }
        return LONGEST;
    }

    private static double varies(SplittableRandom chance) {
        return 1 + (chance.nextDouble() * 2 - 1) * VARIANCE;
    }
}
