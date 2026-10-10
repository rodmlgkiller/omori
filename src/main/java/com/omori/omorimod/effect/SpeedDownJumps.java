package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * SPEED DOWN and sprint-jumping ("bunny hop"): a sprint jump's push forwards (vanilla: always 0.2, whatever the speed)
 * goes down with it, like walking does; the air speed is slowed too (PlayerMixin). Runs where the jump is worked out
 * (the player's own client, the server for mobs).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SpeedDownJumps {

    /** Vanilla's sprint jump push (LivingEntity.jumpFromGround). */
    private static final double SPRINT_PUSH = 0.2;

    private SpeedDownJumps() {
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.isSprinting()) {
            return;
        }
        double lost = 1 - StatDowns.multiplier(entity, ModEffects.SPEED_DOWN);
        if (lost <= 0) {
            return;
        }
        // Take back that share of the push it was just given.
        float yaw = entity.getYRot() * Mth.DEG_TO_RAD;
        double push = SPRINT_PUSH * lost;
        entity.setDeltaMovement(entity.getDeltaMovement().add(Mth.sin(yaw) * push, 0, -Mth.cos(yaw) * push));
    }
}
