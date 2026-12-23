package com.omori.omorimod.client.friends;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.client.BlackSpaceClient;
import com.omori.omorimod.friends.FriendBoss;
import com.omori.omorimod.friends.FriendsFight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The fight at PLAYGROUND's end on the client: whether the three are there now. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FriendsClient {

    private static boolean near, fights;

    private FriendsClient() {
    }

    private static boolean had() {
        return BlackSpace.clientProgress.keyFound(BlackSpaceSequence.onMap(FriendsFight.MAP).index());
    }

    /** Whether KEL, AUBREY and HERO of the scene are not to be drawn: they are there themselves now, or have been beaten. */
    public static boolean takenOver() {
        return near || had() || BlackSpaceClient.droppedKey(FriendsFight.MAP) != null;
    }

    /** Whether the three are fought here now (no ENERGY bar over theirs). */
    public static boolean fightNear() {
        return fights;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        near = fights = false;
        if (mc.level == null || mc.player == null) {
            return;
        }
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof FriendBoss boss && boss.distanceToSqr(mc.player) < 96 * 96) {
                near = true;
                fights |= boss.fights();
            }
        }
    }

    /** AUBREY?'s dash marked on the ground, once the ground is drawn. */
    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || !near) {
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        FriendRenderer.drawMarks(event.getPoseStack(), buffers, event.getCamera().getPosition(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        buffers.endBatch();
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        near = fights = false;
    }
}
