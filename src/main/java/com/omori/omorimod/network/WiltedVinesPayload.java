package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.WiltedVines;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Server -> client: STRANGER's vines called up now (stranger/WiltedVines), to be drawn from the same times; empty: all of
 * them gone. The client registers itself in {@link #clientHandler}.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record WiltedVinesPayload(List<WiltedVines.Vine> vines) implements CustomPacketPayload {

    public static final Type<WiltedVinesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "wilted_vines"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WiltedVinesPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.vines().size());
                for (WiltedVines.Vine vine : payload.vines()) {
                    buf.writeVec3(vine.from());
                    buf.writeVec3(vine.to());
                    buf.writeVarInt(vine.delay());
                    buf.writeInt(vine.seed());
                    buf.writeBoolean(vine.dry());
                    buf.writeVarInt(vine.telegraph());
                }
            },
            buf -> {
                int count = Math.min(buf.readVarInt(), 256);
                List<WiltedVines.Vine> vines = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    Vec3 from = buf.readVec3(), to = buf.readVec3();
                    int delay = buf.readVarInt(), seed = buf.readInt();
                    boolean dry = buf.readBoolean();
                    vines.add(new WiltedVines.Vine(from, to, delay, seed, dry, buf.readVarInt()));
                }
                return new WiltedVinesPayload(vines);
            });

    /** Set by the client (VinesRenderer); never called on a dedicated server. */
    public static Consumer<WiltedVinesPayload> clientHandler = payload -> {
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
