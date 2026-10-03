package com.omori.omorimod.stats;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.mixin.RangedAttributeAccessor;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Lifts vanilla's 30 cap on armor and armor toughness, like the AttributeFix mod, so DEFENSE (up to 77) plus worn
 * armor is not cut down. The damage formula is untouched: the reduction still tops out at 80%, but more armor keeps
 * that 80% against harder hits (vanilla lets big hits pierce armor).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class AttributeCaps {

    private static final double MAX = 1_000_000;

    private AttributeCaps() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            raise(Attributes.ARMOR);
            raise(Attributes.ARMOR_TOUGHNESS);
        });
    }

    private static void raise(Holder<Attribute> attribute) {
        if (attribute.value() instanceof RangedAttribute ranged && ranged.getMaxValue() < MAX) {
            ((RangedAttributeAccessor) ranged).omori$setMaxValue(MAX);
        }
    }
}
