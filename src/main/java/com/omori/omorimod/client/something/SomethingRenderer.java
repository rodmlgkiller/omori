package com.omori.omorimod.client.something;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.something.SomethingEntities;
import com.omori.omorimod.something.SomethingKind;
import com.omori.omorimod.something.SomethingMob;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * A SOMETHING as OMORI draws it: its battle drawing (OmoriSource sv_actors, cut to what is drawn:
 * textures/entity/something), standing upright and turned to the camera, as tall as it is, lit as drawn, its frames
 * going round as in battle (one every 4 ticks). Hurt: red, as anything. Dying: SOMETHING fades as it does in OMORI (its
 * second row), the others fade out; SOMETHING IN THE WATER's water rises as it is hurt (its three drawings).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class SomethingRenderer extends MobRenderer<SomethingMob, EntityModel<SomethingMob>> {

    /** A drawing: its file, one frame's size, and how many frames each row (motion) has. */
    private record Sheet(ResourceLocation texture, int cellW, int cellH, int[] rows) {
        Sheet(String name, int cellW, int cellH, int... rows) {
            this(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/something/" + name + ".png"), cellW, cellH, rows);
        }

        int columns() {
            return java.util.Arrays.stream(rows).max().orElse(1);
        }
    }

    private static final Sheet[] WATER = {new Sheet("in_the_water_1", 580, 430, 4), new Sheet("in_the_water_2", 593, 480, 4),
            new Sheet("in_the_water_3", 601, 480, 4)};

    private static Sheet sheet(SomethingKind kind) {
        return switch (kind) {
            case SOMETHING -> new Sheet("something", 73, 233, 4, 3);
            case SOMETHING_IN_THE_DARK -> new Sheet("in_the_dark", 618, 346, 4);
            case SOMETHING_IN_THE_WALLS -> new Sheet("in_the_walls", 460, 440, 4);
            case BABY_SPIDER -> new Sheet("baby_spider", 82, 69, 3);
            case SOMETHING_IN_THE_WATER -> WATER[0];
            case CINDI -> new Sheet("cindi", 131, 253, 4);
            case DOROTHI -> new Sheet("dorothi", 249, 330, 4);
            case LILLI -> new Sheet("lilli", 182, 175, 4);
            case MERCI -> new Sheet("merci", 244, 389, 4);
            case NANCI -> new Sheet("nanci", 319, 351, 4);
            case SALLI -> new Sheet("salli", 43, 163, 4);
            case ANGI -> new Sheet("angi", 128, 128, 4);
        };
    }

    private final SomethingKind kind;
    private final Sheet sheet;

    public SomethingRenderer(EntityRendererProvider.Context context, SomethingKind kind) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(SomethingMob entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0);
        this.kind = kind;
        this.sheet = sheet(kind);
        shadowRadius = kind == SomethingKind.BABY_SPIDER ? 0.3F : 0.6F;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (SomethingKind kind : SomethingKind.values()) {
            event.registerEntityRenderer(SomethingEntities.type(kind), c -> new SomethingRenderer(c, kind));
        }
    }

    @Override
    protected float getShadowRadius(SomethingMob entity) {
        return entity.inItsWell() ? 0 : super.getShadowRadius(entity);
    }

    @Override
    public ResourceLocation getTextureLocation(SomethingMob entity) {
        return sheet.texture;
    }

    @Override
    public void render(SomethingMob entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        if (kind == SomethingKind.SOMETHING_IN_THE_DARK) {
            // Drawn later, over the dark it brings (client/FearArenaClient: drawOverTheDark): it is the dark.
            OVER_THE_DARK.add(entity);
        } else if (entity.inItsWell()) {
            // Drawn later with less of the deep water's haze on it, or it would be lost in it.
            THROUGH_THE_WATER.add(entity);
        } else {
            draw(entity, partialTick, pose, buffers);
        }
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    /** SOMETHING IN THE DARKs to draw over the dark this frame; SOMETHING IN THE WATER in its well. */
    private static final java.util.List<SomethingMob> OVER_THE_DARK = new java.util.ArrayList<>(), THROUGH_THE_WATER = new java.util.ArrayList<>();
    /** How much further the water's haze reaches on SOMETHING IN THE WATER in its well. */
    private static final float HAZE = 2.5F;

    /** SOMETHING IN THE DARKs, now (at the camera: {@code cam}), after the dark (client/FearArenaClient). */
    public static void drawOverTheDark(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partialTick) {
        drawNow(OVER_THE_DARK, pose, buffers, cam, partialTick);
    }

    /**
     * SOMETHING IN THE WATER in its well, now, with less of the deep water's haze; before the dark at the bottom of its
     * water (client/FearArenaClient), which lies over its foot so it goes into the bottom unseen.
     */
    public static void drawThroughTheWater(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partialTick) {
        if (!THROUGH_THE_WATER.isEmpty()) {
            float fogEnd = com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd();
            com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(fogEnd * HAZE);
            drawNow(THROUGH_THE_WATER, pose, buffers, cam, partialTick);
            com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(fogEnd);
        }
    }

    private static void drawNow(java.util.List<SomethingMob> deferred, PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partialTick) {
        if (deferred.isEmpty()) {
            return;
        }
        for (SomethingMob entity : deferred) {
            if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity) instanceof SomethingRenderer renderer) {
                Vec3 at = entity.getPosition(partialTick);
                pose.pushPose();
                pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
                renderer.draw(entity, partialTick, pose, buffers);
                pose.popPose();
            }
        }
        deferred.clear();
        buffers.endBatch();
    }

    /**
     * Its drawing, at its feet ({@code pose}), turned to the camera. SOMETHING IN THE WATER: its water rising as it is
     * hurt (its three drawings); in its well, facing the way in (not the camera), the drawings of the stages it has been
     * through stacked over the one it is at (SomethingMob.stacked), so many as tall.
     */
    private void draw(SomethingMob entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Sheet[] drawings = {sheet};
        boolean facingIn = false;
        if (kind == SomethingKind.SOMETHING_IN_THE_WATER) {
            float left = entity.getHealth() / entity.getMaxHealth();
            int stage = left > 2 / 3F ? 0 : left > 1 / 3F ? 1 : 2;
            facingIn = entity.inItsWell();
            int stacked = facingIn ? entity.stacked() : 1;
            drawings = new Sheet[stacked];
            for (int i = 0; i < stacked; i++) {
                // (From the bottom up: the stage it is at, then the ones before it.)
                drawings[i] = WATER[facingIn ? stacked - 1 - i : stage];
            }
        }
        int row = 0, frame = entity.tickCount / 4 % drawings[0].rows[0];
        float alpha = 1;
        if (entity.deathTime > 0) {
            float dying = Math.min(1, (entity.deathTime + partialTick) / 20);
            if (kind == SomethingKind.SOMETHING) {
                // SOMETHING going, as in OMORI (its second row).
                row = 1;
                frame = Math.min(drawings[0].rows[1] - 1, (int) (dying * drawings[0].rows[1]));
                alpha = 1 - dying * 0.5F;
            } else {
                alpha = 1 - dying;
            }
        }
        // Stacked, all at the same size a pixel (as tall as its body, the tallest drawing a stage), each over the one under
        // it where its arms go on into the other's (STACKED_SHIFT); alone, as tall as its body.
        float perPixel = entity.getBbHeight() / drawings.length / STACKED_PIXELS;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = entity.getPosition(partialTick);
        pose.pushPose();
        // (Facing the way in: north, the way the well's stairs come down.)
        pose.mulPose(Axis.YP.rotation(facingIn ? Mth.PI : (float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        int colour = (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | 0xFFFFFF;
        float y0 = 0, shift = 0;
        for (int i = 0; i < drawings.length; i++) {
            Sheet drawn = drawings[i];
            if (i > 0) {
                shift += STACKED_SHIFT[java.util.Arrays.asList(WATER).indexOf(drawings[i - 1])] * perPixel;
            }
            float height = facingIn ? drawn.cellH * perPixel : entity.getBbHeight(), y1 = y0 + height;
            float width = height * drawn.cellW / drawn.cellH, left = shift - width / 2, right = shift + width / 2;
            int columns = drawn.columns(), rows = drawn.rows.length;
            float u0 = frame / (float) columns, u1 = (frame + 1) / (float) columns, v0 = row / (float) rows, v1 = (row + 1) / (float) rows;
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(drawn.texture));
            Matrix4f m = pose.last().pose();
            // (Its drawing's left on the camera's left: x goes to the camera's right.)
            vertex(out, pose, m, left, y1, u0, v0, colour, overlay);
            vertex(out, pose, m, left, y0, u0, v1, colour, overlay);
            vertex(out, pose, m, right, y0, u1, v1, colour, overlay);
            vertex(out, pose, m, right, y1, u1, v0, colour, overlay);
            y0 = y1;
        }
        if (entity.onItsCord()) {
            // In its room: its cord on up into the dark (its drawing's, the top of it stretched), out of sight where it
            // ends. (Its egg's, elsewhere, as drawn.)
            Sheet drawn = drawings[0];
            float height = entity.getBbHeight(), width = height * drawn.cellW / drawn.cellH, perCell = width / drawn.cellW;
            float left = -width / 2 + CORD_X[0] * perCell, right = -width / 2 + CORD_X[1] * perCell;
            int columns = drawn.columns();
            float u0 = (frame + CORD_X[0] / (float) drawn.cellW) / columns, u1 = (frame + CORD_X[1] / (float) drawn.cellW) / columns;
            float v1 = CORD_ROWS / (float) drawn.cellH / drawn.rows.length;
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(drawn.texture));
            Matrix4f m = pose.last().pose();
            vertex(out, pose, m, left, height + SomethingMob.CORD_UP, u0, 0, colour, overlay);
            vertex(out, pose, m, left, height, u0, v1, colour, overlay);
            vertex(out, pose, m, right, height, u1, v1, colour, overlay);
            vertex(out, pose, m, right, height + SomethingMob.CORD_UP, u1, 0, colour, overlay);
        }
        pose.popPose();
    }

    /** SOMETHING IN THE WALLS' cord at the top of its drawing (in_the_walls.png, every frame): its columns, the rows stretched up. */
    private static final int[] CORD_X = {226, 230};
    private static final int CORD_ROWS = 3;

    /**
     * SOMETHING IN THE WATER's drawings stacked (in its well): the pixels a stage's room is tall (its tallest drawing's);
     * how far right (pixels) the drawing over each one sits so its arms go on into it (measured: its first over its
     * second, its second over its third).
     */
    private static final float STACKED_PIXELS = 480;
    private static final float[] STACKED_SHIFT = {0, -4, 9};

    private static void vertex(VertexConsumer out, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int colour, int overlay) {
        // Lit as drawn (the Vast Forest's flat drawings: full light, facing up).
        out.addVertex(m, x, y, 0).setColor(colour).setUv(u, v).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0, 1, 0);
    }
}
