package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.toy.Toy;
import com.omori.omorimod.toy.ToyUtil;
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
 * Client -> server: use this TOY, from the POCKET or the hand, on these entities (picked like a skill's targets; none
 * for the toys that go to every friend). The server checks everything.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record UseToyPayload(String toyId, boolean fromPocket, List<Integer> targetIds) implements CustomPacketPayload {

    public static final Type<UseToyPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "use_toy"));

    public static final StreamCodec<FriendlyByteBuf, UseToyPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, UseToyPayload::toyId,
            ByteBufCodecs.BOOL, UseToyPayload::fromPocket,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(SkillUtil.MAX_TARGETS)), UseToyPayload::targetIds,
            UseToyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, UseToyPayload::handle);
    }

    private static void handle(UseToyPayload payload, IPayloadContext context) {
        Toy toy = Toy.byId(payload.toyId());
        // (Not while glitching, cracking a structure: defenceless.)
        if (toy == null || !(context.player() instanceof ServerPlayer user) || com.omori.omorimod.tvgirl.StructureCracker.cracking(user)) {
            return;
        }
        List<LivingEntity> targets = new ArrayList<>();
        for (int id : payload.targetIds()) {
            if (user.level().getEntity(id) instanceof LivingEntity target) {
                targets.add(target);
            }
        }
        if (!ToyUtil.use(user, toy, payload.fromPocket(), targets) && payload.fromPocket()) {
            PocketUtil.sync(user);
        }
    }
}
