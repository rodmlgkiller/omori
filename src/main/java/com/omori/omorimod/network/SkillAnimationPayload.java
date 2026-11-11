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
 * Server -> clients around the caster and the target: play this skill's animation (see client SkillAnimations).
 * {@code part} picks one of a skill's animations (HACK AWAY: 0 = all of it on OMORI, 1-3 = the cuts of each hit).
 * {@code knife}: which of OMORI's knives its caster has (KnifeKind's place among them; -1: no OMORI's): STAB shows that
 * knife, and the cuts of the RED KNIFE are red.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record SkillAnimationPayload(int casterId, int targetId, String skillId, int part, int knife) implements CustomPacketPayload {

    /** (Not an OMORI's: no knife in it.) */
    public SkillAnimationPayload(int casterId, int targetId, String skillId, int part) {
        this(casterId, targetId, skillId, part, -1);
    }

    public static final Type<SkillAnimationPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "skill_animation"));

    public static final StreamCodec<FriendlyByteBuf, SkillAnimationPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SkillAnimationPayload::casterId,
            ByteBufCodecs.VAR_INT, SkillAnimationPayload::targetId,
            ByteBufCodecs.STRING_UTF8, SkillAnimationPayload::skillId,
            ByteBufCodecs.VAR_INT, SkillAnimationPayload::part,
            ByteBufCodecs.VAR_INT, SkillAnimationPayload::knife,
            SkillAnimationPayload::new);

    /** Set by the client code (keeps client classes out of this common class). */
    public static Consumer<SkillAnimationPayload> clientHandler = payload -> {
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
