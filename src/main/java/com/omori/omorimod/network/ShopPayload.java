package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: a shop (opened, or after something taken): which ({@code shop}: "mailbox" the playground's
 * MAILBOX, "lemonade" MARI's lemonade stand, "mari" her MAILBOX at her picnics), its name, its things, and what is said
 * ("Mari?"'s, or not).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ShopPayload(String shop, Component title, List<Entry> entries, Component message, boolean mari) implements CustomPacketPayload {

    public static final String MAILBOX = "mailbox", LEMONADE = "lemonade", MARI = "mari";

    /** A thing for sale, its price (CLAMS) now, how many are left. */
    public record Entry(ItemStack item, int price, int stock) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, Entry::item,
                ByteBufCodecs.VAR_INT, Entry::price, ByteBufCodecs.VAR_INT, Entry::stock, Entry::new);
    }

    public static final Type<ShopPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "shop"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShopPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ShopPayload::shop, ComponentSerialization.STREAM_CODEC, ShopPayload::title,
            Entry.CODEC.apply(ByteBufCodecs.list()), ShopPayload::entries, ComponentSerialization.STREAM_CODEC, ShopPayload::message,
            ByteBufCodecs.BOOL, ShopPayload::mari, ShopPayload::new);

    /** Set by the client (ShopScreen); never called on a dedicated server. */
    public static Consumer<ShopPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
    }
}
