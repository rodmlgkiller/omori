package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassData;
import com.omori.omorimod.classes.ClassUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the class of player {@code playerId}, mirrored into that entity's client-side attachment. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncClassPayload(int playerId, String identifier, String subclass) implements CustomPacketPayload {

    public static final Type<SyncClassPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_class"));

    public static final StreamCodec<FriendlyByteBuf, SyncClassPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncClassPayload::playerId,
            ByteBufCodecs.STRING_UTF8, SyncClassPayload::identifier,
            ByteBufCodecs.STRING_UTF8, SyncClassPayload::subclass,
            SyncClassPayload::new);

    public static SyncClassPayload of(Player player) {
        ClassData data = ClassUtil.get(player);
        return new SyncClassPayload(player.getId(), data.getIdentifier(), data.getSubclass());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, SyncClassPayload::handle);
    }

    private static void handle(SyncClassPayload payload, IPayloadContext context) {
        // Runs on the client main thread; context.player() is the local player, so no client-only classes are needed.
        Entity entity = context.player().level().getEntity(payload.playerId());
        if (entity instanceof Player player) {
            ClassData data = ClassUtil.get(player);
            data.setIdentifier(payload.identifier(), false);
            data.setSubclass(payload.subclass());
        }
    }
}
