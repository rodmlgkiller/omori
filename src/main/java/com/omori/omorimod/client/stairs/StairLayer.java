package com.omori.omorimod.client.stairs;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.SkyBox;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

/**
 * One of BLACK SPACE's layers the RED HANDS' staircase goes through (stairs/HandStairs): what is behind it there and how it
 * goes by, and its song: OMORI's own seven, in its order (OmoriSource map 496, NEIGHBORS PATH: each time round, another of
 * BLACK SPACE's parallaxes with another of its songs).
 */
enum StairLayer {
    ORCHARD("bg_basilsomething", 0, -1, "bs_orchard"),
    NAWA("parallax_reflect", -1, 1, "bs_nawa"),
    BLOOM("bg_stumparea", 1, 0, "bs_bloom"),
    DISTANCE("parallax_glitch", 1, 1, "bs_distance"),
    /** Nothing but black there. */
    ENTRANCE(null, 0, 0, null),
    AQUIFER("parallax_dw_2", 0, -1, "bs_aquifer"),
    FOREVER("space_parallax", 1, 0, "playing_forever");

    /**
     * BLOOM's picture is a view (the row its wood stands on, black under it), not something to be laid over and over: once up
     * and down, all round. OMORI's has the same view twice, one by the other, and where they meet it shows: here the first
     * (but its edges, already on their way into the other), and every other one turned round, so that they go on into one another.
     */
    private static final int WOOD_FOOT = 560, WOOD_FROM = 32, WOOD_WIDE = 944, WOOD_ROUND = 4;
    /**
     * ORCHARD's has BASIL's SOMETHING in it, dark in the dark: its mouths, at this column and row. It begins over the way up,
     * so many pixels over what is straight ahead, and comes down before whoever climbs as OMORI's picture goes by. (Its first
     * 40 rows are black, and it is cut there and at its edges: turned round, and gone to nothing where one is over another.)
     */
    private static final int MOUTHS_X = 650, MOUTHS_Y = 470, OVER = 430, BEGINS = 40, SOFT = 110;

    @Nullable
    private final ResourceLocation picture;
    private final float sx, sy;
    @Nullable
    private final String song;

    StairLayer(@Nullable String picture, float sx, float sy, @Nullable String song) {
        this.picture = picture == null ? null
                : ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/blackspace/parallax/" + picture + ".png");
        this.sx = sx;
        this.sy = sy;
        this.song = song;
    }

    /** That layer's (1 to 7), or null: the hall's own dark (0), or none. */
    @Nullable
    static StairLayer of(int layer) {
        return layer >= 1 && layer <= values().length ? values()[layer - 1] : null;
    }

    SoundEvent song() {
        return song == null ? ModSounds.BLACK_SPACE_MUSIC.value() : ModSounds.HEADSPACE_MUSIC.get(song).get();
    }

    /** What is behind it all, gone by as OMORI's parallaxes do (half a pixel a frame: 1.5 a tick) since they came into it. */
    void sky(PoseStack pose, MultiBufferSource.BufferSource buffers, Camera camera, Matrix4f projection, float ticks) {
        if (picture == null) {
            return;
        }
        if (this == BLOOM) {
            pose.mulPose(Axis.YP.rotationDegrees(ticks * 1.5F * sx * 360 / (WOOD_WIDE * WOOD_ROUND) % 360));
            SkyBox.horizonMirrored(pose, buffers, picture, WOOD_ROUND, WOOD_FOOT, WOOD_FROM, WOOD_WIDE);
        } else if (this == ORCHARD) {
            SkyBox.mirrored(pose, buffers, picture, camera, projection, MOUTHS_X, MOUTHS_Y + OVER + ticks * 1.5F * sy, BEGINS, SOFT);
        } else {
            SkyBox.face(pose, buffers, picture, camera, projection, ticks * 1.5F * sx, ticks * 1.5F * sy);
        }
    }
}
