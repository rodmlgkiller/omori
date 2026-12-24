package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;

/** What is drawn into it, drawn darker: {@code light} of its colours left (0: all black, its shape alone). See WorldFearClient. */
public record DarkBuffers(MultiBufferSource into, float light) implements MultiBufferSource {

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return new Dark(into.getBuffer(type), light);
    }

    private record Dark(VertexConsumer to, float light) implements VertexConsumer {

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public void addVertex(float x, float y, float z, int argb, float u, float v, int overlay, int packedLight, float nx, float ny, float nz) {
            to.addVertex(x, y, z, FastColor.ARGB32.color(FastColor.ARGB32.alpha(argb), of(FastColor.ARGB32.red(argb)), of(FastColor.ARGB32.green(argb)),
                    of(FastColor.ARGB32.blue(argb))), u, v, overlay, packedLight, nx, ny, nz);
        }

        private int of(int colour) {
            return Math.round(colour * light);
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            to.setColor(of(red), of(green), of(blue), alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
