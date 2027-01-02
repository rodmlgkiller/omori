package com.omori.omorimod.foe.book;

import java.util.HashMap;
import java.util.Map;

/**
 * When each of the things one of OMORI's enemies picks from at random is its turn, if the wait of any of them is set by itself:
 * as they come none has a wait of its own (one after another, whichever), so nothing here has a say then. One whose own wait is
 * set longer than it comes is not picked before it is over; one whose own wait is set shorter goes before the rest once it is.
 */
public final class Turns {

    /** When each was last done (ticks of whoever does them). */
    private final Map<String, Integer> since = new HashMap<>();

    /** Done now. */
    public void done(FoeSkill skill, int now) {
        since.put(skill.id(), now);
    }

    /** Whether it may be picked now: it does it at all, and the wait of its own, if it has one, is over. */
    public boolean may(FoeRules rules, FoeSkill skill, int now) {
        return rules.may(skill) && (own(rules, skill) == 1 || over(rules, skill, now));
    }

    /** Whether it goes before the rest now: its own wait set shorter than it comes, and over. */
    public boolean due(FoeRules rules, FoeSkill skill, int now) {
        return rules.may(skill) && own(rules, skill) < 1 && over(rules, skill, now);
    }

    /** How many times its wait its own setting makes of it (those for all it does left out: they count in the wait between any two). */
    private static double own(FoeRules rules, FoeSkill skill) {
        int some = 100000;
        return rules.wait(skill, some) / (double) rules.wait(some);
    }

    private boolean over(FoeRules rules, FoeSkill skill, int now) {
        int wait = rules.wait(skill, (skill.least() + skill.most()) / 2) + (skill.running() ? 0 : skill.busy());
        return !since.containsKey(skill.id()) || now - since.get(skill.id()) >= wait;
    }
}
