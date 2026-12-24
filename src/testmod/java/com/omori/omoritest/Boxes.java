package com.omori.omoritest;

import com.omori.omorimod.headspace.HeadspaceBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The unseen blocks of OMORI's places shown round the player: red, what is walked into; green, what is used. */
@EventBusSubscriber(modid = "omoritest", value = Dist.CLIENT)
final class Boxes {

    static boolean shown;

    private Boxes() {
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!shown || mc.level == null || mc.player == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        var buffers = mc.renderBuffers().bufferSource();
        var lines = buffers.getBuffer(RenderType.lines());
        BlockPos middle = mc.player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-26, 0, -26), middle.offset(26, 10, 26))) {
            BlockState state = mc.level.getBlockState(pos);
            if (state.isAir() || state.is(HeadspaceBlocks.FLOOR.get())) {
                continue;
            }
            VoxelShape walls = state.getCollisionShape(mc.level, pos, CollisionContext.of(mc.player)), used = state.getShape(mc.level, pos, CollisionContext.of(mc.player));
            if (!walls.isEmpty()) {
                LevelRenderer.renderVoxelShape(event.getPoseStack(), lines, walls, pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z, 1, 0.2F, 0.2F, 1, true);
            }
            if (!used.isEmpty()) {
                LevelRenderer.renderVoxelShape(event.getPoseStack(), lines, used, pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z, 0.2F, 1, 0.2F, 1, true);
            }
        }
        buffers.endBatch(RenderType.lines());
    }
}
