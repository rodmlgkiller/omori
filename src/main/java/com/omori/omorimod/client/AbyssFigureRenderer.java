package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbyssEntities;
import com.omori.omorimod.abyss.AbyssFigure;
import com.omori.omorimod.abyss.AbyssLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * THE ABYSS's figures (abyss/AbyssFigure) in OMORI's own pictures of them (tools/abyss/AbyssMaps:
 * textures/entity/abyss/figures.png, each one's place in it in abyss/AbyssLayout.SPRITES; 16 pixels a block, as its
 * grounds), a little thick (client/CutOutSprites): a skeleton chained flat against its wall (AUBREY?'s with its bow); a
 * LITTLE ONE, its three frames going round, turned to whoever looks, less of it to see the more it is stepped on; the
 * dark picnic; ABBI'S EYE. (The skeletons lying on the floor are part of the ground's picture.)
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class AbyssFigureRenderer extends EntityRenderer<AbyssFigure> {

    static final ResourceLocation SHEET = OmoriSprites.rl("textures/entity/abyss/figures.png");
    static final int SHEET_W = 256, SHEET_H = 96;
    /** How much of a chained skeleton's cell is drawn (pixels down from its top: under that, nothing), and how far over the floor its feet hang. */
    private static final int CHAINED_TALL = 46;
    private static final float CHAINED_UP = 0.2F;

    public AbyssFigureRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AbyssEntities.FIGURE.get(), AbyssFigureRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(AbyssFigure figure) {
        return SHEET;
    }

    @Override
    public void render(AbyssFigure figure, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        AbyssFigure.Who who = figure.who();
        String name = switch (who) {
            case AUBREY -> "bow";
            case BONES -> "chained";
            case LITTLE_ONE -> "little";
            case PICNIC -> "picnic";
            case EYE -> "eye";
            default -> null;
        };
        int[] rect = name == null ? null : AbyssLayout.SPRITES.get(name);
        float seen = figure.opacity();
        if (rect == null || seen <= 0.01F) {
            return;
        }
        long ms = net.minecraft.Util.getMillis() + figure.getId() * 137L;
        int colour = (int) (255 * seen) << 24 | 0xFFFFFF;
        RenderType type = seen < 1 ? RenderType.entityTranslucent(SHEET) : RenderType.entityCutoutNoCull(SHEET);
        boolean chained = who == AbyssFigure.Who.BONES || who == AbyssFigure.Who.AUBREY;
        pose.pushPose();
        if (chained) {
            // Flat against its wall, behind where it stands.
            pose.mulPose(Axis.YP.rotationDegrees(-figure.getYRot()));
            pose.translate(0, CHAINED_UP, -(AbyssFigure.OFF_WALL - 0.06));
        } else {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 at = figure.getPosition(partialTick);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        }
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        int u = rect[0], h = rect[3];
        if (who == AbyssFigure.Who.LITTLE_ONE) {
            // (As OMORI steps its characters: its frames there and back.)
            int[] cycle = {0, 1, 2, 1};
            u += cycle[(int) (ms / 250 % cycle.length)] * rect[2];
        }
        if (chained) {
            h = CHAINED_TALL;
        }
        CutOutSprites.draw(buffers.getBuffer(type), pose, SHEET, SHEET_W, SHEET_H, u, rect[1], rect[2], h, chained ? 1 : 2, colour);
        pose.popPose();
        super.render(figure, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected boolean shouldShowName(AbyssFigure figure) {
        return false;
    }
}
