package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.friends.FriendsFight;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Client -> server: a sequence's scene (BlackSpaceScene: PLAYGROUND's last) seen to its end: what comes after it there, now (FriendsFight). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SceneOverPayload() implements CustomPacketPayload {

    public static final Type<SceneOverPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "scene_over"));
    public static final StreamCodec<ByteBuf, SceneOverPayload> STREAM_CODEC = StreamCodec.unit(new SceneOverPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                FriendsFight.sceneOver(player);
            }
        });
    }
}
