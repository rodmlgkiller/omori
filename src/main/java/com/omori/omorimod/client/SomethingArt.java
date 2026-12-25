package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** What SOMETHING's stalking and its chase share on the client: its figure, flat pictures in the world, its sounds. */
final class SomethingArt {

    /** OMORI's SOMETHING (WS_Mari's first character and its forming): 6 frames of 32 x 64 across, 4 rows down. */
    static final ResourceLocation SHEET = OmoriSprites.rl("textures/entity/something_stalker.png");
    private static final float COLUMNS = 6, ROWS = 4;
    /** It taking shape, frame by frame (column, row), as map 213's "Something" does; the last: standing, whole. */
    static final int[][] FORMING = {{4, 3}, {3, 3}, {5, 2}, {4, 2}, {3, 2}, {5, 1}, {4, 1}, {3, 1}, {5, 0}, {4, 0}, {3, 0}, {1, 0}};
    /** Its walk, frame by frame (its columns, facing whoever looks). */
    private static final int[] WALK = {1, 0, 1, 2};

    private SomethingArt() {
    }

    static ResourceLocation sound(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, name);
    }

    static SoundEvent event(String name) {
        return SoundEvent.createVariableRangeEvent(sound(name));
    }

    /** Puts the pose at {@code at} (world), seen from {@code camera}, turned to it about the upright. */
    static void facing(PoseStack pose, Vec3 camera, Vec3 at) {
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
    }

    /**
     * A flat picture standing at the pose, facing +z: from ({@code x0}, {@code y0}) to ({@code x1}, {@code y1}), its
     * texture from ({@code u0}, {@code v0}) at its top left to ({@code u1}, {@code v1}); lit fully.
     */
    static void quad(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int color) {
        vertex(out, pose, x0, y1, u0, v0, color);
        vertex(out, pose, x0, y0, u0, v1, color);
        vertex(out, pose, x1, y0, u1, v1, color);
        vertex(out, pose, x1, y1, u1, v0, color);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, float x, float y, float u, float v, int color) {
        // (Its normal up: lit the same whichever way it is turned.)
        out.addVertex(pose.last().pose(), x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    /** SOMETHING's frame ({@code column}, {@code row}), {@code tall} blocks (half as wide), its foot at the pose. */
    static void figure(VertexConsumer out, PoseStack pose, int column, int row, float tall, float alpha) {
        float half = tall / 4;
        quad(out, pose, -half, 0, half, tall, column / COLUMNS, row / ROWS, (column + 1) / COLUMNS, (row + 1) / ROWS,
                Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24 | 0xFFFFFF);
    }

    /** The frame it walks with {@code ms} in. */
    static int walking(long ms) {
        return WALK[(int) (ms / 170 % WALK.length)];
    }

    /** A sound on a loop in OMORI's head, as loud and as high as asked each tick; gone once asked 0. */
    static final class Loop extends AbstractTickableSoundInstance {
        private final Supplier<Float> loud, high;

        Loop(SoundEvent event, Supplier<Float> loud, Supplier<Float> high) {
            super(event, SoundSource.AMBIENT, RandomSource.create());
            this.loud = loud;
            this.high = high;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = Math.max(0.01F, loud.get());
            this.pitch = high.get();
        }

        @Override
        public void tick() {
            float to = loud.get();
            if (to <= 0) {
                stop();
                return;
            }
            volume = to;
            pitch = high.get();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
