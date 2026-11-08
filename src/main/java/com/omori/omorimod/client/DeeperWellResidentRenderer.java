package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.deepwell.DeeperWellResident;
import com.omori.omorimod.hangman.ModEntities;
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
 * The DEEPER WELL's residents (deepwell/DeeperWellResident) as OMORI draws them: their own row of their character on
 * OMORI's sheet (textures/blackspace/characters: DW_NPC_19, DW_NPC_8, DW_ManOnFire, RPG Maker's 4 x 2 characters of 3 x 4
 * frames), stepping where they stand (frames 0, 1, 2, 1, as their events do), turned to whoever looks, a little thick
 * (client/CutOutSprites), OMORI's pixels 16 a block.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class DeeperWellResidentRenderer extends EntityRenderer<DeeperWellResident> {

    private static final float PIXEL = 1 / 16F;
    /** RPG Maker's stepping: each frame this long (ms). */
    private static final int STEP_MS = 300;

    public DeeperWellResidentRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DEEPER_WELL_RESIDENT.get(), DeeperWellResidentRenderer::new);
    }

    static ResourceLocation sheet(DeeperWellResident.Who who) {
        return OmoriSprites.rl("textures/blackspace/characters/" + who.sheet + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(DeeperWellResident resident) {
        return sheet(resident.who());
    }

    @Override
    public void render(DeeperWellResident resident, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        DeeperWellResident.Who who = resident.who();
        ResourceLocation texture = sheet(who);
        int fw = who.frameW, fh = who.frameH, sheetW = fw * 12, sheetH = fh * 8;
        int pattern = new int[]{0, 1, 2, 1}[(int) ((net.minecraft.Util.getMillis() / STEP_MS + resident.getId()) % 4)];
        int u = (who.character % 4 * 3 + pattern) * fw, v = (who.character / 4 * 4 + who.row) * fh;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = resident.getPosition(partialTick);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        pose.scale(PIXEL, PIXEL, PIXEL);
        CutOutSprites.draw(buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), pose, texture, sheetW, sheetH, u, v, fw, fh, 2, 0xFFFFFFFF);
        pose.popPose();
        super.render(resident, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected boolean shouldShowName(DeeperWellResident resident) {
        return false;
    }
}
