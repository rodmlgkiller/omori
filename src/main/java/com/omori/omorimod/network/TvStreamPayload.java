package com.omori.omorimod.network;

import com.omori.omorimod.OmoriMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Server -> client: TV GIRL's TV (tvgirl/TvStream), as it goes: whether it is on (off: closed); its channels (everyone on
 * the server); whom it shows (their id: none, the player itself) and which entity the camera is on; what is seen of them.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public record TvStreamPayload(boolean on, List<Channel> channels, Optional<UUID> watching, int camera, Optional<Watched> watched)
        implements CustomPacketPayload {

    public static final Type<TvStreamPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "tv_stream"));
    public static final TvStreamPayload OFF = new TvStreamPayload(false, List.of(), Optional.empty(), -1, Optional.empty());
    /** At most so many channels, effects; the slots seen (36 of the inventory, the armor from the feet up, the off hand). */
    public static final int MAX_CHANNELS = 64, MAX_EFFECTS = 24, SLOTS = 41;

    public static final StreamCodec<RegistryFriendlyByteBuf, TvStreamPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, TvStreamPayload::on,
            Channel.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_CHANNELS)), TvStreamPayload::channels,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), TvStreamPayload::watching,
            ByteBufCodecs.VAR_INT, TvStreamPayload::camera,
            ByteBufCodecs.optional(Watched.STREAM_CODEC), TvStreamPayload::watched,
            TvStreamPayload::new);

    /** Set by the client code. */
    public static Consumer<TvStreamPayload> clientHandler = payload -> {
    };

    /** Someone on the server: a channel (their name; whether they are OMORI). */
    public record Channel(UUID id, String name, boolean omori) {
        public static final StreamCodec<ByteBuf, Channel> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Channel::id,
                ByteBufCodecs.STRING_UTF8, Channel::name,
                ByteBufCodecs.BOOL, Channel::omori,
                Channel::new);
    }

    /**
     * What is seen of whoever is watched: its name; whether it is a player, OMORI; its health (an OMORI's HEART), food,
     * saturation, armor, air; its Minecraft EXP; where it is; the hotbar slot it holds, its slots (SLOTS: a player's; none
     * otherwise); its effects; an OMORI's emotion (Emotion's ordinal), JUICE, level, EXP towards the next, CLAMS.
     */
    public record Watched(String name, boolean player, boolean omori, float health, float maxHealth, int food, float saturation,
                          int armor, int air, int maxAir, int xpLevel, float xpProgress, ResourceLocation dimension, BlockPos pos,
                          int selected, List<ItemStack> items, List<MobEffectInstance> effects, int emotion, int juice, int maxJuice,
                          int omoriLevel, float omoriProgress, int clams) {

        public static final StreamCodec<RegistryFriendlyByteBuf, Watched> STREAM_CODEC = StreamCodec.of(Watched::write, Watched::read);

        private static void write(RegistryFriendlyByteBuf buf, Watched w) {
            buf.writeUtf(w.name);
            buf.writeBoolean(w.player);
            buf.writeBoolean(w.omori);
            buf.writeFloat(w.health);
            buf.writeFloat(w.maxHealth);
            buf.writeVarInt(w.food);
            buf.writeFloat(w.saturation);
            buf.writeVarInt(w.armor);
            buf.writeVarInt(w.air);
            buf.writeVarInt(w.maxAir);
            buf.writeVarInt(w.xpLevel);
            buf.writeFloat(w.xpProgress);
            buf.writeResourceLocation(w.dimension);
            buf.writeBlockPos(w.pos);
            buf.writeVarInt(w.selected);
            buf.writeVarInt(Math.min(w.items.size(), SLOTS));
            for (int i = 0; i < Math.min(w.items.size(), SLOTS); i++) {
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, w.items.get(i));
            }
            buf.writeVarInt(Math.min(w.effects.size(), MAX_EFFECTS));
            for (int i = 0; i < Math.min(w.effects.size(), MAX_EFFECTS); i++) {
                MobEffectInstance.STREAM_CODEC.encode(buf, w.effects.get(i));
            }
            buf.writeVarInt(w.emotion);
            buf.writeVarInt(w.juice);
            buf.writeVarInt(w.maxJuice);
            buf.writeVarInt(w.omoriLevel);
            buf.writeFloat(w.omoriProgress);
            buf.writeVarInt(w.clams);
        }

        private static Watched read(RegistryFriendlyByteBuf buf) {
            String name = buf.readUtf();
            boolean player = buf.readBoolean(), omori = buf.readBoolean();
            float health = buf.readFloat(), maxHealth = buf.readFloat();
            int food = buf.readVarInt();
            float saturation = buf.readFloat();
            int armor = buf.readVarInt(), air = buf.readVarInt(), maxAir = buf.readVarInt(), xpLevel = buf.readVarInt();
            float xpProgress = buf.readFloat();
            ResourceLocation dimension = buf.readResourceLocation();
            BlockPos pos = buf.readBlockPos();
            int selected = buf.readVarInt();
            int count = Math.min(buf.readVarInt(), SLOTS);
            List<ItemStack> items = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                items.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
            }
            int effectCount = Math.min(buf.readVarInt(), MAX_EFFECTS);
            List<MobEffectInstance> effects = new ArrayList<>(effectCount);
            for (int i = 0; i < effectCount; i++) {
                effects.add(MobEffectInstance.STREAM_CODEC.decode(buf));
            }
            int emotion = buf.readVarInt(), juice = buf.readVarInt(), maxJuice = buf.readVarInt(), omoriLevel = buf.readVarInt();
            float omoriProgress = buf.readFloat();
            int clams = buf.readVarInt();
            return new Watched(name, player, omori, health, maxHealth, food, saturation, armor, air, maxAir, xpLevel, xpProgress, dimension,
                    pos, selected, items, effects, emotion, juice, maxJuice, omoriLevel, omoriProgress, clams);
        }

        /** What is in that slot (empty: nothing, or none seen). */
        public ItemStack item(int slot) {
            return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> clientHandler.accept(payload));
    }
}
