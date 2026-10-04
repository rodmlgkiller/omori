package com.omori.omorimod.whitespace;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Where a player was before going to WHITE SPACE, to send it back there ({@link #NONE}: nowhere known). */
public record ReturnPoint(ResourceKey<Level> dimension, double x, double y, double z, float yRot, float xRot) {

    public static final ReturnPoint NONE = new ReturnPoint(Level.OVERWORLD, 0, Double.NaN, 0, 0, 0);

    public static final Codec<ReturnPoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(ReturnPoint::dimension),
            Codec.DOUBLE.fieldOf("x").forGetter(ReturnPoint::x),
            Codec.DOUBLE.fieldOf("y").forGetter(ReturnPoint::y),
            Codec.DOUBLE.fieldOf("z").forGetter(ReturnPoint::z),
            Codec.FLOAT.fieldOf("yRot").forGetter(ReturnPoint::yRot),
            Codec.FLOAT.fieldOf("xRot").forGetter(ReturnPoint::xRot)
    ).apply(instance, ReturnPoint::new));

    public boolean known() {
        return !Double.isNaN(y);
    }
}
