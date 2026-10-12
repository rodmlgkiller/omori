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
    record Sheet(ResourceLocation texture, int cellW, int cellH, int[] rows) {
        Sheet(String name, int cellW, int cellH, int... rows) {
            this(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/something/" + name + ".png"), cellW, cellH, rows);
        }

        int columns() {
            return java.util.Arrays.stream(rows).max().orElse(1);
        }
    }

    static final Sheet[] WATER = {new Sheet("in_the_water_1", 580, 430, 4), new Sheet("in_the_water_2", 593, 480, 4),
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
        return entity.wrapped() ? 0 : super.getShadowRadius(entity);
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
        if (entity.wrapped()) {
            // Round its well it is the walls (InTheWaterWalls): nothing of it here.
        } else if (kind == SomethingKind.SOMETHING_IN_THE_DARK) {
            // Drawn later, over the dark it brings (client/FearArenaClient: drawOverTheDark): it is the dark.
            OVER_THE_DARK.add(entity);
        } else {
            draw(entity, partialTick, pose, buffers);
        }
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    /** SOMETHING IN THE DARKs to draw over the dark this frame. */
    private static final java.util.List<SomethingMob> OVER_THE_DARK = new java.util.ArrayList<>();

    /** Those, now (at the camera: {@code cam}), after the dark (client/FearArenaClient). */
    public static void drawOverTheDark(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partialTick) {
        if (OVER_THE_DARK.isEmpty()) {
            return;
        }
        for (SomethingMob entity : OVER_THE_DARK) {
            if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity) instanceof SomethingRenderer renderer) {
                Vec3 at = entity.getPosition(partialTick);
                pose.pushPose();
                pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
                renderer.draw(entity, partialTick, pose, buffers);
                pose.popPose();
            }
        }
        OVER_THE_DARK.clear();
        buffers.endBatch();
    }

    /** Its drawing, at its feet ({@code pose}). */
    private void draw(SomethingMob entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Sheet drawn = sheet;
        if (kind == SomethingKind.SOMETHING_IN_THE_WATER) {
            // Its water rising as it is hurt.
            float left = entity.getHealth() / entity.getMaxHealth();
            drawn = WATER[left > 2 / 3F ? 0 : left > 1 / 3F ? 1 : 2];
        }
        int row = 0, frame = entity.tickCount / 4 % drawn.rows[0];
        float alpha = 1;
        if (entity.deathTime > 0) {
            float dying = Math.min(1, (entity.deathTime + partialTick) / 20);
            if (kind == SomethingKind.SOMETHING) {
                // SOMETHING going, as in OMORI (its second row).
                row = 1;
                frame = Math.min(drawn.rows[1] - 1, (int) (dying * drawn.rows[1]));
                alpha = 1 - dying * 0.5F;
            } else {
                alpha = 1 - dying;
            }
        }
        float height = entity.getBbHeight(), width = height * drawn.cellW / drawn.cellH;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = entity.getPosition(partialTick);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        int columns = drawn.columns(), rows = drawn.rows.length;
        float u0 = frame / (float) columns, u1 = (frame + 1) / (float) columns, v0 = row / (float) rows, v1 = (row + 1) / (float) rows;
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        int colour = (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | 0xFFFFFF;
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(drawn.texture));
        Matrix4f m = pose.last().pose();
        // (Its drawing's left on the camera's left: x goes to the camera's right.)
        vertex(out, pose, m, -width / 2, height, u0, v0, colour, overlay);
        vertex(out, pose, m, -width / 2, 0, u0, v1, colour, overlay);
        vertex(out, pose, m, width / 2, 0, u1, v1, colour, overlay);
        vertex(out, pose, m, width / 2, height, u1, v0, colour, overlay);
        pose.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int colour, int overlay) {
        // Lit as drawn (the Vast Forest's flat drawings: full light, facing up).
        out.addVertex(m, x, y, 0).setColor(colour).setUv(u, v).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0, 1, 0);
    }
}
