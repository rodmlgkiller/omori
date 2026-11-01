package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.tvgirl.EntranceFlagBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** A world entrance's flag's name over it (as a name tag is), seen from near enough. */
public class EntranceFlagRenderer implements BlockEntityRenderer<EntranceFlagBlockEntity> {

    /** How near (blocks) its name is seen from. */
    private static final double NAME_RANGE = 24;
    static final int PINK = 0xFFFF6EC7;

    @Override
    public void render(EntranceFlagBlockEntity flag, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (flag.name().isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 at = Vec3.atCenterOf(flag.getBlockPos());
        if (mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(at) > NAME_RANGE * NAME_RANGE) {
            return;
        }
        Font font = mc.font;
        Component name = Component.literal(flag.name());
        pose.pushPose();
        pose.translate(0.5, 1.3, 0.5);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.025F, -0.025F, 0.025F);
        Matrix4f m = pose.last().pose();
        float x = -font.width(name) / 2F;
        int background = (int) (mc.options.getBackgroundOpacity(0.25F) * 255) << 24;
        font.drawInBatch(name, x, 0, 0x20FFFFFF, false, m, buffers, Font.DisplayMode.SEE_THROUGH, background, light);
        font.drawInBatch(name, x, 0, PINK, false, m, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(EntranceFlagBlockEntity flag) {
        return true;
    }
}
