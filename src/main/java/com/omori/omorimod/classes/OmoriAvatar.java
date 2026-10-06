package com.omori.omorimod.classes;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * How an omori player looks, its own choice (OMORI menu, OPTIONS, AVATAR): OMORI's skin, or its own skin in black and
 * white or in grays. Everyone sees the same (AvatarPayload).
 */
public enum OmoriAvatar implements StringRepresentable {
    /** OMORI's skin (textures/entity/omori_skin.png). */
    OMORI,
    /** Its own skin, every pixel black or white. */
    MONOCHROME,
    /** Its own skin in grays. */
    GRAYSCALE;

    public static final Codec<OmoriAvatar> CODEC = StringRepresentable.fromEnum(OmoriAvatar::values);

    public OmoriAvatar next(int direction) {
        OmoriAvatar[] all = values();
        return all[Math.floorMod(ordinal() + direction, all.length)];
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
