package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbyssEntities;
import com.omori.omorimod.abyss.AbyssFigure;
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
 * THE ABYSS's figures (abyss/AbyssFigure) in OMORI's own pictures of them (its DW_Abyss tiles and BS_Objects' picnic:
 * tools/abyss/AbyssOriginals, textures/entity/abyss/figures.png, 32 pixels a block), a little thick (client/CutOutSprites):
 * a LITTLE ONE, its three frames going round, turned to whoever looks (stepped on too often, fading away); AUBREY?, her
 * head over her bones, turned so too; a head hanging flat against its wall; the dark picnic.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class AbyssFigureRenderer extends EntityRenderer<AbyssFigure> {

    static final ResourceLocation SHEET = OmoriSprites.rl("textures/entity/abyss/figures.png");
    private static final int SHEET_W = 160, SHEET_H = 96, CELL = 32;
    /** How high a head hangs on its wall (its foot, blocks over the floor), how near the wall. */
    private static final float HANG = 1.9F, WALL = 0.45F;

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
        if (who == AbyssFigure.Who.HITCHHIKER) {
            return;
        }
        long ms = net.minecraft.Util.getMillis() + figure.getId() * 137L;
        float fade = figure.fading(partialTick);
        int colour = (int) (255 * (1 - fade)) << 24 | 0xFFFFFF;
        RenderType type = fade > 0 ? RenderType.entityTranslucent(SHEET) : RenderType.entityCutoutNoCull(SHEET);
        pose.pushPose();
        if (who == AbyssFigure.Who.BONES) {
            // Flat against its wall, behind it.
            pose.mulPose(Axis.YP.rotationDegrees(-figure.getYRot()));
            pose.translate(0, HANG, -WALL);
        } else {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 at = figure.getPosition(partialTick);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        }
        float pixel = 1F / CELL;
        if (who == AbyssFigure.Who.PICNIC) {
            pixel *= 1.4F;
        }
        pose.scale(pixel, pixel, pixel);
        var out = buffers.getBuffer(type);
        switch (who) {
            case LITTLE_ONE -> {
                int[] cycle = {0, 1, 2, 1};
                int frame = cycle[(int) (ms / 280 % cycle.length)];
                CutOutSprites.draw(out, pose, SHEET, SHEET_W, SHEET_H, frame * CELL, 0, CELL, CELL, 2, colour);
            }
            case BONES -> CutOutSprites.draw(out, pose, SHEET, SHEET_W, SHEET_H, figure.variant() * CELL, CELL, CELL, CELL, 1, colour);
            case AUBREY -> {
                CutOutSprites.draw(out, pose, SHEET, SHEET_W, SHEET_H, CELL, 2 * CELL, CELL, CELL, 2, colour);
                pose.translate(0, CELL, 0);
                CutOutSprites.draw(out, pose, SHEET, SHEET_W, SHEET_H, 0, 2 * CELL, CELL, CELL, 2, colour);
            }
            default -> CutOutSprites.draw(out, pose, SHEET, SHEET_W, SHEET_H, 4 * CELL, 2 * CELL, CELL, CELL, 2, colour);
        }
        pose.popPose();
        super.render(figure, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected boolean shouldShowName(AbyssFigure figure) {
        return false;
    }
}
