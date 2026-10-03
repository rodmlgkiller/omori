package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.Consumer;

/**
 * Server -> caster: a skill was cast. For {@code busyTicks} no skill can be cast, and this one waits
 * {@code cooldownTicks} (counted from now). The skill wheel shows it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SkillTimersPayload(String skillId, int busyTicks, int cooldownTicks) implements CustomPacketPayload {

    public static final Type<SkillTimersPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "skill_timers"));

    public static final StreamCodec<FriendlyByteBuf, SkillTimersPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SkillTimersPayload::skillId,
            ByteBufCodecs.VAR_INT, SkillTimersPayload::busyTicks,
            ByteBufCodecs.VAR_INT, SkillTimersPayload::cooldownTicks,
            SkillTimersPayload::new);

    /** Set by the client code (keeps client classes out of this common class). */
    public static Consumer<SkillTimersPayload> clientHandler = payload -> {
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
    }
}
