package com.omori.omorimod.toy;

import com.omori.omorimod.pocket.PocketItem;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * OMORI's TOYS (OmoriSource Items.json, "is Toy"): one-use battle items, used from the hand or the POCKET with the same
 * targeting as skills (see ToyUtil). What each does is in ToyEffects.
 *
 * @param effectDelayTicks ticks from use to effect, as the toy's animation gets there
 */
public enum Toy {
    // Small damage to every foe in sight and SPEED down (animation "ATTACK SOFT", hit on its 3rd frame).
    JACKS(PocketItem.JACKS, Target.ALL_FOES, 3),
    // Damage to a foe and DEFENSE down (no animation in OMORI: just the snap).
    RUBBER_BAND(PocketItem.RUBBER_BAND, Target.FOE, 0),
    // Big damage to a foe and DEFENSE down ("ATTACK SOLID").
    BIG_RUBBER_BAND(PocketItem.BIG_RUBBER_BAND, Target.FOE, 3),
    // Heavy damage to every foe in sight (u_dynamite explosions; hits at the first big blast, frame 13).
    DYNAMITE(PocketItem.DYNAMITE, Target.ALL_FOES, 21),
    // HAPPY / SAD / ANGRY on a friend or foe, one stage more if it already feels it.
    SPARKLER(PocketItem.SPARKLER, Target.ANYONE, 0),
    POETRY_BOOK(PocketItem.POETRY_BOOK, Target.ANYONE, 0),
    PRESENT(PocketItem.PRESENT, Target.ANYONE, 0),
    // The same on every friend (the user and every living entity around).
    CONFETTI(PocketItem.CONFETTI, Target.FRIENDS, 0),
    RAIN_CLOUD(PocketItem.RAIN_CLOUD, Target.FRIENDS, 0),
    AIR_HORN(PocketItem.AIR_HORN, Target.FRIENDS, 0),
    // Back to NEUTRAL, a friend or foe.
    DANDELION(PocketItem.DANDELION, Target.ANYONE, 0),
    // SNACKS that revive a TOAST friend: picked like toys; nobody is ever TOAST yet, so there is no one to pick.
    LIFE_JAM(PocketItem.LIFE_JAM, Target.TOAST, 0),
    DINO_JAM(PocketItem.DINO_JAM, Target.TOAST, 0),
    JAM_PACKETS(PocketItem.JAM_PACKETS, Target.TOAST, 0);

    /**
     * Who a toy is used on: one foe (picked like a skill target); every foe in sight; one foe or (right click) the user;
     * or, with no picking at all, the user and every living entity within {@link ToyUtil#FRIENDS_RANGE} blocks; or a
     * TOAST friend (none yet).
     */
    public enum Target { FOE, ALL_FOES, ANYONE, FRIENDS, TOAST }

    private final PocketItem pocketItem;
    private final Target target;
    private final int effectDelayTicks;

    Toy(PocketItem pocketItem, Target target, int effectDelayTicks) {
        this.pocketItem = pocketItem;
        this.target = target;
        this.effectDelayTicks = effectDelayTicks;
    }

    public PocketItem pocketItem() {
        return pocketItem;
    }

    public String id() {
        return pocketItem.id();
    }

    public Target target() {
        return target;
    }

    public int effectDelayTicks() {
        return effectDelayTicks;
    }

    @Nullable
    public static Toy byId(String id) {
        return Arrays.stream(values()).filter(toy -> toy.id().equals(id)).findFirst().orElse(null);
    }

    @Nullable
    public static Toy of(PocketItem item) {
        return Arrays.stream(values()).filter(toy -> toy.pocketItem == item).findFirst().orElse(null);
    }
}
