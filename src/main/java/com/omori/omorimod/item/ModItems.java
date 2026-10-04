package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.toy.Toy;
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
    public static final DeferredItem<SnackItem> BREAD = ITEMS.register("bread", () -> new SnackItem(() -> PocketItem.BREAD));

    // TOYS (see Toy).
    public static final DeferredItem<ToyItem> JACKS = toy("jacks", () -> Toy.JACKS);
    public static final DeferredItem<ToyItem> RUBBER_BAND = toy("rubber_band", () -> Toy.RUBBER_BAND);
    public static final DeferredItem<ToyItem> BIG_RUBBER_BAND = toy("big_rubber_band", () -> Toy.BIG_RUBBER_BAND);
    public static final DeferredItem<ToyItem> DYNAMITE = toy("dynamite", () -> Toy.DYNAMITE);
    public static final DeferredItem<ToyItem> SPARKLER = toy("sparkler", () -> Toy.SPARKLER);
    public static final DeferredItem<ToyItem> POETRY_BOOK = toy("poetry_book", () -> Toy.POETRY_BOOK);
    public static final DeferredItem<ToyItem> PRESENT = toy("present", () -> Toy.PRESENT);
    public static final DeferredItem<ToyItem> CONFETTI = toy("confetti", () -> Toy.CONFETTI);
    public static final DeferredItem<ToyItem> RAIN_CLOUD = toy("rain_cloud", () -> Toy.RAIN_CLOUD);
    public static final DeferredItem<ToyItem> AIR_HORN = toy("air_horn", () -> Toy.AIR_HORN);
    public static final DeferredItem<ToyItem> DANDELION = toy("dandelion", () -> Toy.DANDELION);

    private ModItems() {
    }

    private static DeferredItem<ToyItem> toy(String id, java.util.function.Supplier<Toy> toy) {
        return ITEMS.register(id, () -> new ToyItem(toy));
    }

    @SubscribeEvent
    public static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(SHINY_KNIFE);
            event.accept(BREAD);
            for (Toy toy : Toy.values()) {
                event.accept(toy.pocketItem().item());
            }
        }
    }
}
