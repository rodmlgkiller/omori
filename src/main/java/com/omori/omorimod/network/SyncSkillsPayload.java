package com.omori.omorimod.network;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.skill.SkillData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client: the receiving player's own skill slots. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SyncSkillsPayload(SkillData skills) implements CustomPacketPayload {

    public static final Type<SyncSkillsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sync_skills"));

    public static final StreamCodec<FriendlyByteBuf, SyncSkillsPayload> STREAM_CODEC =
            SkillData.STREAM_CODEC.<FriendlyByteBuf>cast().map(SyncSkillsPayload::new, SyncSkillsPayload::skills);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, SyncSkillsPayload::handle);
    }

    private static void handle(SyncSkillsPayload payload, IPayloadContext context) {
        context.player().setData(ModAttachments.SKILLS, payload.skills());
    }
}
