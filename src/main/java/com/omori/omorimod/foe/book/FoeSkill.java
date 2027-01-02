package com.omori.omorimod.foe.book;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * One thing an enemy does, as it comes: what the settings start from (foe/book/FoeRules), what the screen tells of it, and
 * what a fight with it is reckoned by (foe/book/FoeFight). What does it asks the rules, and not this, for each number. Never
 * changed: each of what makes it otherwise gives another.
 */
public final class FoeSkill {

    /** What can be set of one, besides whether it does it at all. */
    public enum Knob {
        /** What its blows take (or what it gives back). */
        POWER("power", 0, 50),
        /** How many it brings with it, or lets go of. */
        MANY("many", 0, 10),
        /** How long till it does it again. */
        WAIT("wait", 0.05, 50),
        WARNING("warning", 0, 10),
        LASTS("lasts", 0, 50);

        public final String key;
        public final double least, most;

        Knob(String key, double least, double most) {
            this.key = key;
            this.least = least;
            this.most = most;
        }

        public double within(double value) {
            return Math.round(Math.clamp(value, least, most) * 1000) / 1000.0;
        }

        public Component title() {
            return Component.translatable("foes." + OmoriMod.MOD_ID + ".knob." + key);
        }

        public Component about() {
            return Component.translatable("foes." + OmoriMod.MOD_ID + ".knob." + key + ".about");
        }
    }

    /** In the file and in the texts ("foes.omori.skill." + it, and ".about"): two of the same name are the same thing. */
    private final String id;
    /** Whether it is what it does if nothing else: it cannot be taken from it. */
    private final boolean always;
    private float share, heals, chance = 1, reaches = 1, onOthers;
    private int blows = 1, many, least, most, warning, lasts, busy;
    private boolean running, last;
    /** Whose HEART it gives back (its sheet's id), or "": whoever of them needs it most. */
    private String mends = "";
    /** Whose blows they are that it sets on one (its sheet's id), or "": its own. */
    private String by = "";
    /** So many ticks of what it lasts from one blow of its to the next (0: as many blows however long it lasts). */
    private int apart;
    private boolean ofTheirs;
    /** Where it is done, if not wherever it is met. */
    private Set<FoePlace> only = Set.of();
    /** What it comes of, if it is not done by itself. */
    @Nullable
    private FoeSkill of;

    private FoeSkill(String id, boolean always) {
        this.id = id;
        this.always = always;
    }

    public static FoeSkill of(String id) {
        return new FoeSkill(id, false);
    }

    /** The one it always has: with it, {@code damageTo(target)} (foe/OmoriFoe) is its blow. */
    public static FoeSkill basic(String id) {
        return new FoeSkill(id, true);
    }

    private FoeSkill but(Consumer<FoeSkill> change) {
        FoeSkill other = new FoeSkill(id, always);
        other.share = share;
        other.heals = heals;
        other.chance = chance;
        other.reaches = reaches;
        other.onOthers = onOthers;
        other.blows = blows;
        other.many = many;
        other.least = least;
        other.most = most;
        other.warning = warning;
        other.lasts = lasts;
        other.busy = busy;
        other.running = running;
        other.last = last;
        other.mends = mends;
        other.by = by;
        other.apart = apart;
        other.ofTheirs = ofTheirs;
        other.only = only;
        other.of = of;
        change.accept(other);
        return other;
    }

    // ---------------------------------------------------------------- written

    /** A blow of it takes that share of the HEART of an OMORI of its level. */
    public FoeSkill takes(float share) {
        return takes(share, 1);
    }

    /** ...and there are so many each time, if all of them land. */
    public FoeSkill takes(float share, int blows) {
        return but(one -> {
            one.share = share;
            one.blows = blows;
        });
    }

    /**
     * ...and that much of whoever is no OMORI (Minecraft's damage, before their armor), if not as much more or less than its usual
     * blow as that share is.
     */
    public FoeSkill onOthers(float damage) {
        return but(one -> one.onOthers = damage);
    }

    /** ...one blow every so many ticks of all it lasts ({@link #lasts}: to be told before this), none as it begins nor as it ends. */
    public FoeSkill takesEvery(float share, int ticks) {
        return but(one -> {
            one.share = share;
            one.apart = ticks;
            one.blows = (lasts - 1) / ticks;
        });
    }

    /** ...of whoever's own HEART, or health, it lands on: whatever their DEFENSE, or what they wear. */
    public FoeSkill ofTheirs() {
        return but(one -> one.ofTheirs = true);
    }

    /** ...and it is another of OMORI's enemies, that it brings, that lands them (its sheet's id): as hard as that one's blows are set to be. */
    public FoeSkill by(String other) {
        return but(one -> one.by = other);
    }

    /** Only there (a room of its own). */
    public FoeSkill only(FoePlace... there) {
        return but(one -> one.only = Set.of(there));
    }

    /** It gives back that part of its HEART. */
    public FoeSkill heals(float part) {
        return but(one -> one.heals = part);
    }

    /** ...of that one's, and nobody else's (its sheet's id): one it is fought together with. */
    public FoeSkill heals(float part, String whose) {
        return but(one -> {
            one.heals = part;
            one.mends = whose;
        });
    }

    /** It brings so many with it (others of OMORI's enemies; whatever it lets go of). */
    public FoeSkill brings(int many) {
        return but(one -> one.many = many);
    }

    /** Again so long after it is done (ticks). */
    public FoeSkill every(int least, int most) {
        return but(one -> {
            one.least = least;
            one.most = most;
            one.running = false;
        });
    }

    public FoeSkill every(int ticks) {
        return every(ticks, ticks);
    }

    /** Again so long after it began. */
    public FoeSkill fromOne(int least, int most) {
        return but(one -> {
            one.least = least;
            one.most = most;
            one.running = true;
        });
    }

    /** It is this it does that part of the times it could. */
    public FoeSkill chance(float chance) {
        return but(one -> one.chance = chance);
    }

    /** Of its blows, the part that gets to whoever just stands there (it hops short, it goes by): as seen in the game. */
    public FoeSkill reaches(float part) {
        return but(one -> one.reaches = part);
    }

    /** So long seen coming before its first blow. */
    public FoeSkill warns(int ticks) {
        return but(one -> one.warning = ticks);
    }

    /** What it leaves (on whoever it hits, on the ground, on itself) lasts that long. */
    public FoeSkill lasts(int ticks) {
        return but(one -> one.lasts = ticks);
    }

    /** It is at it that long, its warning in it: it does nothing else meanwhile. */
    public FoeSkill busy(int ticks) {
        return but(one -> one.busy = ticks);
    }

    /** It is the last thing it does: it is gone with it. */
    public FoeSkill last() {
        return but(one -> one.last = true);
    }

    /** It comes of that one (shoved off a height, one falls): as often as that is done, and never without it. No wait of its own. */
    public FoeSkill comesOf(FoeSkill other) {
        return but(one -> one.of = other);
    }

    // ---------------------------------------------------------------- read

    public String id() {
        return id;
    }

    public boolean always() {
        return always;
    }

    public float share() {
        return share;
    }

    public int blows() {
        return blows;
    }

    public float heals() {
        return heals;
    }

    /** Whose ("": whoever of those fought together needs it most). */
    public String mends() {
        return mends;
    }

    /** Whose blows they are ("": its own). */
    public String by() {
        return by;
    }

    /** (0: as many blows however long it lasts.) */
    public int apart() {
        return apart;
    }

    /** Whether it takes that share of whoever's own HEART, or health, it is that it lands on. */
    public boolean isOfTheirs() {
        return ofTheirs;
    }

    /** Whether it is done there. */
    public boolean isAt(FoePlace place) {
        return only.isEmpty() || only.contains(place);
    }

    /** (0: it brings none.) */
    public int brings() {
        return many;
    }

    /** How long it waits to do it again, at least (0: it is not waited for) and at most. */
    public int least() {
        return least;
    }

    public int most() {
        return most;
    }

    public float chance() {
        return chance;
    }

    public float reaches() {
        return reaches;
    }

    /** What a blow of it does to whoever is no OMORI, or 0: as its share says. */
    public float onOthers() {
        return onOthers;
    }

    /** (0: nothing that can be set.) */
    public int warning() {
        return warning;
    }

    /** (0: nothing that can be set.) */
    public int lasts() {
        return lasts;
    }

    public int busy() {
        return Math.max(busy, warning);
    }

    /** Whether its wait runs already while it is at it (false: from when it is done). */
    public boolean running() {
        return running;
    }

    public boolean isLast() {
        return last;
    }

    /** What is waited for before it is done again: itself, or what it comes of. */
    public FoeSkill waitedFor() {
        return of == null ? this : of;
    }

    /** What of it can be set. */
    public List<Knob> knobs() {
        List<Knob> knobs = new ArrayList<>();
        if (share > 0 || heals > 0) knobs.add(Knob.POWER);
        if (many > 0) knobs.add(Knob.MANY);
        if (most > 0) knobs.add(Knob.WAIT);
        if (warning > 0) knobs.add(Knob.WARNING);
        if (lasts > 0) knobs.add(Knob.LASTS);
        return knobs;
    }

    public Component title() {
        return Component.translatable("foes." + OmoriMod.MOD_ID + ".skill." + id);
    }

    /** What it does, in a line. */
    public Component about() {
        return Component.translatable("foes." + OmoriMod.MOD_ID + ".skill." + id + ".about");
    }

    @Override
    public String toString() {
        return id;
    }
}
