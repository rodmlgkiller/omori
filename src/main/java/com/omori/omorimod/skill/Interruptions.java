package com.omori.omorimod.skill;

import com.omori.omorimod.mixin.CreeperAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * LUCKY SLICE "acts first": what the foe was doing is cut short (bow, crossbow, shield, food..., a creeper's fuse, a
 * player's charged swing) and for {@link #TICKS} its attacks deal no damage (see OmoriCombat). Server side.
 */
public final class Interruptions {

    /** One second. */
    public static final int TICKS = 20;

    /** Entity -> game time until which it can't hurt anyone. Only touched on the server thread. */
    private static final Map<LivingEntity, Long> UNTIL = new WeakHashMap<>();

    private Interruptions() {
    }

    public static void interrupt(LivingEntity target) {
        target.stopUsingItem();
        if (target instanceof Player player) {
            player.resetAttackStrengthTicker();
        }
        if (target instanceof Creeper creeper) {
            CreeperAccessor fuse = (CreeperAccessor) creeper;
            fuse.omori$setSwell(0);
            fuse.omori$setOldSwell(0);
            creeper.setSwellDir(-1);
        }
        UNTIL.put(target, target.level().getGameTime() + TICKS);
    }

    public static boolean isInterrupted(LivingEntity entity) {
        Long until = UNTIL.get(entity);
        return until != null && entity.level().getGameTime() < until;
    }
}
