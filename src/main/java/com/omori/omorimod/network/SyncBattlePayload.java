package com.omori.omorimod.network;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.BattleState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the receiving player's own battle state (combat, ENERGY, SALES TAG discount). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncBattlePayload(BattleState state) implements CustomPacketPayload {

    public static final Type<SyncBattlePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_battle"));

    public static final StreamCodec<FriendlyByteBuf, SyncBattlePayload> STREAM_CODEC =
            BattleState.STREAM_CODEC.<FriendlyByteBuf>cast().map(SyncBattlePayload::new, SyncBattlePayload::state);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, SyncBattlePayload::handle);
    }

    private static void handle(SyncBattlePayload payload, IPayloadContext context) {
        context.player().setData(ModAttachments.BATTLE, payload.state());
    }
}
