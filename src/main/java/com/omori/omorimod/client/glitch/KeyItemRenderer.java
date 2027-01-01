package com.omori.omorimod.client.glitch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.ModItems;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The KEY of the RECITAL STAGE's hall as one of Minecraft's items (held, dropped, in a slot): no picture that keeps still,
 * the same error as in the hall ({@link GlitchedKey}). Its model (models/item/hall_key.json) is built in, placed as a flat
 * item's.
 */
public final class KeyItemRenderer extends BlockEntityWithoutLevelRenderer {

    private KeyItemRenderer(Minecraft mc) {
        super(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        // (A little less than its slot: it doesn't keep to it.)
        float size = (context == ItemDisplayContext.GUI ? 0.9F : 1) / GlitchedKey.TALL;
        pose.scale(size, size, size);
        GlitchedKey.draw(pose, buffers instanceof MultiBufferSource.BufferSource its ? its : Minecraft.getInstance().renderBuffers().bufferSource(),
                0, Util.getMillis(), 0);
        pose.popPose();
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {

        private Setup() {
        }

        @SubscribeEvent
        public static void register(RegisterClientExtensionsEvent event) {
            event.registerItem(new IClientItemExtensions() {
                private KeyItemRenderer renderer;

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    if (renderer == null) {
                        renderer = new KeyItemRenderer(Minecraft.getInstance());
                    }
                    return renderer;
                }
            }, ModItems.HALL_KEY.get());
        }
    }
}
