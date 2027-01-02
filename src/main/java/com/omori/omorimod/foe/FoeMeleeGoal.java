package com.omori.omorimod.foe;

import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/** A mob's way of hitting (Minecraft's: up to them, and a hit every second), as often as the settings say (foe/book/FoeRules). */
public class FoeMeleeGoal extends MeleeAttackGoal {

    /** Minecraft's. */
    public static final int EVERY = 20;

    private final OmoriFoe foe;
    private int next;

    public FoeMeleeGoal(OmoriFoe foe, double speed, boolean evenUnseen) {
        super(foe, speed, evenUnseen);
        this.foe = foe;
    }

    private int every() {
        return foe.rules().waitBasic(EVERY);
    }

    @Override
    public void start() {
        super.start();
        // (Minecraft's hits at once whoever it comes up to again; one made slower waits for its own.)
        if (every() <= EVERY) {
            next = 0;
        }
    }

    @Override
    protected void resetAttackCooldown() {
        super.resetAttackCooldown();
        next = foe.tickCount + every();
    }

    // (As often as it comes: as Minecraft counts it, which stops while the mob is held still.)

    @Override
    protected boolean isTimeToAttack() {
        return every() == EVERY ? super.isTimeToAttack() : foe.tickCount >= next;
    }

    @Override
    protected int getTicksUntilNextAttack() {
        return every() == EVERY ? super.getTicksUntilNextAttack() : Math.max(0, next - foe.tickCount);
    }
}
