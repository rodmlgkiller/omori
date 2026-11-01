package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.tvgirl.EntranceFlags;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Client -> server: something done with TV GIRL'S REMOTE EXECUTOR: equipped or unequipped (OMORI menu, IMPORTANT); a world
 * entrance's flag set down standing at {@code pos} (WORLD ENTRANCE MANIPULATOR's building), flag {@code index} renamed
 * {@code text} or taken away (her menu of hacks).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record ExecutorActionPayload(Action action, int index, String text, BlockPos pos) implements CustomPacketPayload {

    public enum Action { EQUIP, UNEQUIP, PLACE_FLAG, RENAME_FLAG, DELETE_FLAG }

    public static final Type<ExecutorActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "executor_action"));

    public static final StreamCodec<FriendlyByteBuf, ExecutorActionPayload> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Action.class), ExecutorActionPayload::action,
            ByteBufCodecs.VAR_INT, ExecutorActionPayload::index,
            ByteBufCodecs.stringUtf8(64), ExecutorActionPayload::text,
            BlockPos.STREAM_CODEC, ExecutorActionPayload::pos,
            ExecutorActionPayload::new);

    public static ExecutorActionPayload of(Action action) {
        return new ExecutorActionPayload(action, -1, "", BlockPos.ZERO);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            switch (payload.action()) {
                case EQUIP -> RemoteExecutor.equip(player);
                case UNEQUIP -> RemoteExecutor.unequip(player);
                case PLACE_FLAG -> EntranceFlags.place(player, payload.pos());
                case RENAME_FLAG -> EntranceFlags.rename(player, payload.index(), payload.text());
                case DELETE_FLAG -> EntranceFlags.delete(player, payload.index());
            }
        });
    }
}
