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

import java.util.ArrayList;
import java.util.List;

/**
 * Client -> server: cast this skill on these entities (one target, the caster's own id = on itself, or every foe on
 * screen for HACK AWAY). The server checks everything.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record UseSkillPayload(String skillId, List<Integer> targetIds) implements CustomPacketPayload {

    public static final Type<UseSkillPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "use_skill"));

    public static final StreamCodec<FriendlyByteBuf, UseSkillPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, UseSkillPayload::skillId,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(SkillUtil.MAX_TARGETS)), UseSkillPayload::targetIds,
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
        // (Not while glitching, cracking a structure: defenceless.)
        if (skill == null || !(context.player() instanceof ServerPlayer caster) || com.omori.omorimod.tvgirl.StructureCracker.cracking(caster)) {
            return;
        }
        List<LivingEntity> targets = new ArrayList<>();
        for (int id : payload.targetIds()) {
            if (caster.level().getEntity(id) instanceof LivingEntity target) {
                targets.add(target);
            }
        }
        SkillUtil.cast(caster, skill, targets);
    }
}
