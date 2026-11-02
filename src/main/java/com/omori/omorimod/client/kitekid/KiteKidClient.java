package com.omori.omorimod.client.kitekid;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.kitekid.KiteKidEntity;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import javax.annotation.Nullable;

/**
 * KITE KID's fight heard (kitekid/KiteKidFight): while he turns round, no music, only him; fighting, OMORI's battle theme
 * against the lesser SOMETHINGS ("Fade", bs_fade, as OMORI has it for them); beaten, quiet until he has gone. The Vast
 * Forest's music asks here first (HeadspaceClient).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class KiteKidClient {

    private static final Music FADE = new Music(ModSounds.FADE_MUSIC, 0, 0, true);
    /** How near him (blocks) his fight is heard. */
    private static final double HEARD = 64;
    @Nullable
    private static KiteKidEntity.State near;

    private KiteKidClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        near = null;
        if (mc.player == null || mc.level == null) {
            return;
        }
        double best = HEARD * HEARD;
        for (KiteKidEntity kid : mc.level.getEntitiesOfClass(KiteKidEntity.class, mc.player.getBoundingBox().inflate(HEARD))) {
            double d = kid.distanceToSqr(mc.player);
            if (d < best) {
                best = d;
                near = kid.state();
            }
        }
    }

    /**
     * KITE KID and his kites drawn once the Vast Forest's ground is (it is drawn with the block entities, after the
     * entities): what is see-through of them, and their marks on the ground, over it.
     */
    @SubscribeEvent
    public static void onRenderStage(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        net.minecraft.world.phys.Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        KiteKidRenderer.drawLater(event.getPoseStack(), buffers, camera, partial);
        FlyingKiteRenderer.drawLater(event.getPoseStack(), buffers, camera, partial);
        buffers.endBatch();
    }

    /**
     * Whether his fight is on near the player (from his turning round until he has gone): its music then (null: quiet),
     * and no ENERGY bar over his (client/EnergyBar).
     */
    public static boolean fightNear() {
        return near != null && near != KiteKidEntity.State.IDLE;
    }

    /** What plays while it does: "Fade" fighting, nothing while he turns round or goes. */
    @Nullable
    public static Music music() {
        return near == KiteKidEntity.State.FIGHT ? FADE : null;
    }

    /** For tests: whether "Fade" is what plays now. */
    public static boolean fadePlaying() {
        return Minecraft.getInstance().getMusicManager().isPlayingMusic(FADE);
    }

    /** For tests: his state near the player (null: none near). */
    @Nullable
    public static KiteKidEntity.State nearForTests() {
        return near;
    }
}
