package com.omori.omorimod.stranger;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.network.StrangerStainPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The black left on the floor where STRANGER was taken at the end of its last stand, and its trail (the user, 2026-12-31:
 * "se creara una mancha negra de simulando la sangre de stranger y una trail de esta llevando hacia un sitio cortandose en
 * seco esta se quedara para siempre en esta zona para este jugador"): each player's own (ModAttachments#STRANGER_STAIN),
 * kept with them, seen by them alone (client/stranger/StainRenderer). Where: its middle, on the floor; {@code yaw}: the way
 * its trail leads; {@code length}: how far, before it is cut off; {@code seed}: its shape.
 */
public record StrangerStain(ResourceKey<Level> dimension, double x, double y, double z, float yaw, float length, long seed) {

    public static final StrangerStain NONE = new StrangerStain(Level.OVERWORLD, 0, Double.NaN, 0, 0, 0, 0);

    public static final Codec<StrangerStain> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(StrangerStain::dimension),
            Codec.DOUBLE.fieldOf("x").forGetter(StrangerStain::x),
            Codec.DOUBLE.fieldOf("y").forGetter(StrangerStain::y),
            Codec.DOUBLE.fieldOf("z").forGetter(StrangerStain::z),
            Codec.FLOAT.fieldOf("yaw").forGetter(StrangerStain::yaw),
            Codec.FLOAT.fieldOf("length").forGetter(StrangerStain::length),
            Codec.LONG.fieldOf("seed").forGetter(StrangerStain::seed)
    ).apply(instance, StrangerStain::new));

    public static final StreamCodec<FriendlyByteBuf, StrangerStain> STREAM_CODEC = StreamCodec.of(
            (buffer, s) -> {
                buffer.writeResourceKey(s.dimension);
                buffer.writeDouble(s.x);
                buffer.writeDouble(s.y);
                buffer.writeDouble(s.z);
                buffer.writeFloat(s.yaw);
                buffer.writeFloat(s.length);
                buffer.writeLong(s.seed);
            },
            buffer -> new StrangerStain(buffer.readResourceKey(Registries.DIMENSION), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readFloat(), buffer.readFloat(), buffer.readLong()));

    /** Whether there is one. */
    public boolean there() {
        return !Double.isNaN(y);
    }

    public static StrangerStain of(ServerPlayer player) {
        return player.getData(ModAttachments.STRANGER_STAIN);
    }

    /** That player's, from now on. */
    static void leave(ServerPlayer player, StrangerStain stain) {
        player.setData(ModAttachments.STRANGER_STAIN, stain);
        sync(player);
    }

    /** None any more (its fight to be had again: StrangerFight#reset). */
    static void wipe(ServerPlayer player) {
        if (of(player).there()) {
            leave(player, NONE);
        }
    }

    /** Their client told of theirs (event/SyncEvents). */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new StrangerStainPayload(of(player)));
    }
}
