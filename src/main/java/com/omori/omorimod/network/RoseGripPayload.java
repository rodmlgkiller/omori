package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Server -> client: STRANGER's roses wrapped about {@code player} for {@code ticks} more (0: let go), or ({@code squeeze})
 * digging into them now as they attacked; {@code from}: the bush that caught them (stranger/Roses); {@code dry}: of its
 * second phase's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record RoseGripPayload(UUID player, int ticks, boolean squeeze, Vec3 from, boolean dry) implements CustomPacketPayload {

    public static final Type<RoseGripPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "rose_grip"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RoseGripPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.player());
                buf.writeVarInt(payload.ticks());
                buf.writeBoolean(payload.squeeze());
                buf.writeVec3(payload.from());
                buf.writeBoolean(payload.dry());
            },
            buf -> {
                UUID player = buf.readUUID();
                int ticks = buf.readVarInt();
                boolean squeeze = buf.readBoolean();
                Vec3 from = buf.readVec3();
                return new RoseGripPayload(player, ticks, squeeze, from, buf.readBoolean());
            });


    /** Set by the client (client/stranger/RoseGripClient). */
    public static Consumer<RoseGripPayload> clientHandler = payload -> {
    };

    @Override
    public Type<RoseGripPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }
}
