package com.omori.omorimod.client.melon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.omori.omorimod.melon.WatermelonBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * The mod's WATERMELONS (models/block/watermelon.json, green; charm_watermelon.json, blue) kept on the graphics card, their
 * middle at the origin, to be drawn very many times over: the mimic is made of them, and its beginning is more than a hundred.
 */
final class MelonMesh {

    private static final RenderType TYPE = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
    private static final VertexBuffer[] MESH = new VertexBuffer[2];
    private static final BakedModel[] OF = new BakedModel[2];
    private static int bound = -1;

    private MelonMesh() {
    }

    /** From here on melons are drawn; {@link #end} after them. */
    static void begin() {
        for (int kind = 0; kind < 2; kind++) {
            make(kind);
        }
        TYPE.setupRenderState();
        bound = -1;
    }

    private static void make(int kind) {
        BlockState state = (kind == 0 ? WatermelonBlocks.WATERMELON : WatermelonBlocks.CHARM_WATERMELON).get().defaultBlockState();
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        if (MESH[kind] != null && OF[kind] == model) {
            return;
        }
        if (MESH[kind] != null) {
            MESH[kind].close();
        }
        OF[kind] = model;
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(1 << 18)) {
            BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
            PoseStack pose = new PoseStack();
            pose.translate(-0.5, -9 / 16.0, -0.5);
            RandomSource random = RandomSource.create(0);
            for (int i = -1; i < 6; i++) {
                for (BakedQuad quad : model.getQuads(state, i < 0 ? null : Direction.values()[i], random)) {
                    builder.putBulkData(pose.last(), quad, 1, 1, 1, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                }
            }
            MESH[kind] = new VertexBuffer(VertexBuffer.Usage.STATIC);
            MESH[kind].bind();
            MESH[kind].upload(builder.buildOrThrow());
        }
    }

    /** One of them, where the pose is, so coloured. */
    static void draw(PoseStack pose, boolean charm, float r, float g, float b) {
        int kind = charm ? 1 : 0;
        if (bound != kind) {
            MESH[kind].bind();
            bound = kind;
        }
        RenderSystem.setShaderColor(r, g, b, 1);
        MESH[kind].drawWithShader(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose()), RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
    }

    static void end() {
        RenderSystem.setShaderColor(1, 1, 1, 1);
        VertexBuffer.unbind();
        TYPE.clearRenderState();
    }
}
