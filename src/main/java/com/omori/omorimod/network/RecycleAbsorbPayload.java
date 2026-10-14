package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> clients near: the RECYCLING MACHINE (its block at {@code pos}) took one thing ({@code item}): it flies from
 * {@code from} into its chute (client/RecycleClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record RecycleAbsorbPayload(BlockPos pos, ItemStack item, Vec3 from) implements CustomPacketPayload {

    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC3 = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x,
            ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);

    public static final Type<RecycleAbsorbPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "recycle_absorb"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RecycleAbsorbPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RecycleAbsorbPayload::pos, ItemStack.OPTIONAL_STREAM_CODEC, RecycleAbsorbPayload::item,
            VEC3, RecycleAbsorbPayload::from, RecycleAbsorbPayload::new);

    /** Set by the client (RecycleClient); never called on a dedicated server. */
    public static Consumer<RecycleAbsorbPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
