package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: cast this skill on this entity (the caster's own id = on itself). The server checks everything. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record UseSkillPayload(String skillId, int targetId) implements CustomPacketPayload {

    public static final Type<UseSkillPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "use_skill"));

    public static final StreamCodec<FriendlyByteBuf, UseSkillPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, UseSkillPayload::skillId,
            ByteBufCodecs.VAR_INT, UseSkillPayload::targetId,
            UseSkillPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, UseSkillPayload::handle);
    }

    private static void handle(UseSkillPayload payload, IPayloadContext context) {
        Skill skill = Skill.byId(payload.skillId());
        if (skill != null && context.player() instanceof ServerPlayer caster
                && caster.level().getEntity(payload.targetId()) instanceof LivingEntity target) {
            SkillUtil.cast(caster, skill, target);
        }
    }
}
