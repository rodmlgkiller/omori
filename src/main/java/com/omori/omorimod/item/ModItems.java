package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OmoriMod.MOD_ID);

    public static final DeferredItem<ShinyKnifeItem> SHINY_KNIFE = ITEMS.register("shiny_knife", ShinyKnifeItem::new);

    private ModItems() {
    }

    @SubscribeEvent
    public static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(SHINY_KNIFE);
        }
    }
}
