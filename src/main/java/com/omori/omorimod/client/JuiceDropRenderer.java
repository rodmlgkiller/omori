package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceDropEntity;
import com.omori.omorimod.juice.JuiceEntities;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * A drop of JUICE on the ground (juice/JuiceDropEntity; the user's: "tendra un tamaño variado ligeramente segun cuanto
 * juice represente de 1 a 5 maximo"), as Minecraft would have it: a small cube of JUICE, clear, with a smaller, solid one
 * inside it (as a slime is made), in the colours of OMORI's own drop of JUICE (textures/entity/juice_drop.png:
 * tools/SadArt); the more JUICE it is, the bigger. Thrown, it is a cube; where it lands it settles flat and wide, a small
 * puddle; drawn in by an OMORI it is smaller, on its way; and in its last moments it shrinks away. Lit by itself, as
 * what the game gives back to its players is.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public class JuiceDropRenderer extends EntityRenderer<JuiceDropEntity> {

    /** Two pictures of 8 x 8 side by side: its clear outside, its solid inside. */
    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/entity/juice_drop.png");
    /** How wide one of a single point of JUICE is, and how much wider each point more makes it (blocks). */
    private static final float SMALLEST = 0.12F, PER_POINT = 0.025F;
    /** Its inside: this much of its outside. */
    private static final float CORE = 0.52F;
    private static final int LIT = 0xF000F0;
    /** For tests: how many have been drawn so far, and how wide the last one was (blocks). */
    private static int drawn;
    private static float lastWide;

    public JuiceDropRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.1F;
        shadowStrength = 0.4F;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(JuiceEntities.JUICE_DROP.get(), JuiceDropRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(JuiceDropEntity drop) {
        return TEXTURE;
    }

    /** How wide a drop of that much JUICE is as it falls (blocks). */
    public static float wide(int amount) {
        return SMALLEST + PER_POINT * (Mth.clamp(amount, 1, JuiceDropEntity.MOST) - 1);
    }

    @Override
    public void render(JuiceDropEntity drop, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = drop.age() + partialTick, side = wide(drop.amount());
        // Settled where it landed: flat and wide, over a few ticks; a slow tremble while it lies.
        float flat = drop.drawnIn() ? 0 : FollowUpMotion.ease((drop.lain() + (drop.lain() > 0 ? partialTick : 0)) / 4F);
        float wide = side * (1 + 0.3F * flat), tall = side * (1 - 0.45F * flat);
        tall *= 1 + 0.04F * flat * Mth.sin(age * 0.25F + drop.getId());
        // Drawn in: smaller, on its way. Its last moments: shrinking away.
        float left = JuiceDropEntity.LIFE - age, size = (drop.drawnIn() ? 0.75F : 1) * Mth.clamp(left / JuiceDropEntity.GOES, 0, 1);
        if (size <= 0.01F) {
            return;
        }
        wide *= size;
        tall *= size;
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        // (Its inside first: seen through its outside.)
        box(pose, out, wide * CORE, tall * CORE, (tall - tall * CORE) / 2, 0.5F, 1F, 0xFFFFFFFF);
        box(pose, out, wide, tall, 0, 0, 0.5F, 0xB4FFFFFF);
        drawn++;
        lastWide = wide;
        super.render(drop, yaw, partialTick, pose, buffers, light);
    }

    /** A box {@code wide} by {@code tall} standing {@code up} over where it is, each face that picture ({@code u0} to {@code u1} of the texture's width). */
    private static void box(PoseStack pose, VertexConsumer out, float wide, float tall, float up, float u0, float u1, int colour) {
        float h = wide / 2, y0 = up, y1 = up + tall;
        PoseStack.Pose at = pose.last();
        // Up, down, north, south, west, east.
        face(out, at, -h, y1, -h, -h, y1, h, h, y1, h, h, y1, -h, 0, 1, 0, u0, u1, colour);
        face(out, at, -h, y0, h, -h, y0, -h, h, y0, -h, h, y0, h, 0, -1, 0, u0, u1, colour);
        face(out, at, h, y1, -h, h, y0, -h, -h, y0, -h, -h, y1, -h, 0, 0, -1, u0, u1, colour);
        face(out, at, -h, y1, h, -h, y0, h, h, y0, h, h, y1, h, 0, 0, 1, u0, u1, colour);
        face(out, at, -h, y1, -h, -h, y0, -h, -h, y0, h, -h, y1, h, -1, 0, 0, u0, u1, colour);
        face(out, at, h, y1, h, h, y0, h, h, y0, -h, h, y1, -h, 1, 0, 0, u0, u1, colour);
    }

    private static void face(VertexConsumer out, PoseStack.Pose at, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                             float dx, float dy, float dz, float nx, float ny, float nz, float u0, float u1, int colour) {
        out.addVertex(at, ax, ay, az).setColor(colour).setUv(u0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT).setNormal(at, nx, ny, nz);
        out.addVertex(at, bx, by, bz).setColor(colour).setUv(u0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT).setNormal(at, nx, ny, nz);
        out.addVertex(at, cx, cy, cz).setColor(colour).setUv(u1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT).setNormal(at, nx, ny, nz);
        out.addVertex(at, dx, dy, dz).setColor(colour).setUv(u1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT).setNormal(at, nx, ny, nz);
    }

    /** For tests: {how many have been drawn so far, how wide the last one was (thousandths of a block)}. */
    public static int[] drawnForTests() {
        return new int[]{drawn, Math.round(lastWide * 1000)};
    }
}
