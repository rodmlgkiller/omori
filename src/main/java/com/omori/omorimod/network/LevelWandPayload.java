package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.LevelWandItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: the LEVEL WAND in hand turned to another mode or brush (sneak / alt + scroll: LevelWandClient). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record LevelWandPayload(int mode, int size) implements CustomPacketPayload {

    public static final Type<LevelWandPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "level_wand"));

    public static final StreamCodec<ByteBuf, LevelWandPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LevelWandPayload::mode, ByteBufCodecs.VAR_INT, LevelWandPayload::size, LevelWandPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, LevelWandPayload::handle);
    }

    private static void handle(LevelWandPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof LevelWandItem)) return;
        LevelWandItem.Settings now = LevelWandItem.settings(stack);
        int mode = Math.floorMod(payload.mode(), LevelWandItem.Mode.values().length);
        int size = java.util.Arrays.stream(LevelWandItem.SIZES).anyMatch(s -> s == payload.size()) ? payload.size() : 1;
        LevelWandItem.Settings next = new LevelWandItem.Settings(LevelWandItem.Mode.values()[mode], size, now.level());
        LevelWandItem.set(stack, next);
        player.displayClientMessage(LevelWandItem.describe(next), true);
    }
}
