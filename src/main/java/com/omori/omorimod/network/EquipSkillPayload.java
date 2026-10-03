package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.skill.SkillUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: put this learned skill in this slot ("" = empty it), chosen in the SKILLS menu. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record EquipSkillPayload(int slot, String skillId) implements CustomPacketPayload {

    public static final Type<EquipSkillPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "equip_skill"));

    public static final StreamCodec<FriendlyByteBuf, EquipSkillPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EquipSkillPayload::slot,
            ByteBufCodecs.STRING_UTF8, EquipSkillPayload::skillId,
            EquipSkillPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, EquipSkillPayload::handle);
    }

    private static void handle(EquipSkillPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !SkillUtil.equip(player, payload.slot(), payload.skillId())) {
            // Out of date client: send it the real slots back.
            SkillUtil.sync(player);
        }
    }
}
