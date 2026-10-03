package com.omori.omorimod.juice;

import com.omori.omorimod.OmoriMod;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * Eating gives JUICE back to anyone who isn't omori: as much as the food's hunger points (drumsticks) plus its
 * saturation. Omori players' JUICE follows OMORI's own rules instead.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class JuiceFood {

    private JuiceFood() {
    }

    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || JuiceUtil.isOmori(entity)) {
            return;
        }
        // getItem() is a copy of the stack from before it was eaten.
        FoodProperties food = event.getItem().getFoodProperties(entity);
        if (food == null) {
            return;
        }
        int gain = Math.round(food.nutrition() + food.saturation());
        Juice juice = JuiceUtil.get(entity);
        if (gain > 0 && juice.current() < juice.max()) {
            JuiceUtil.setAndSync(entity, juice.withCurrent(juice.current() + gain));
        }
    }
}
