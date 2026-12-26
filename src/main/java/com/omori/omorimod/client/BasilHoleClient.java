package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.BasilHole;
import com.omori.omorimod.headspace.BasilStage;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.Stranger;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.Music;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/**
 * The hole in BASIL's house on the client (headspace/BasilHole): SOMETHING's fear rising on an OMORI as it nears it
 * (SomethingStalkerClient draws it), its step back from the edge, and, jumping (BasilHoleScenes), its fall: its limbs,
 * its music.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BasilHoleClient {

    /** From how far (blocks) the fear rises, and as much as it does at the edge. */
    private static final double RANGE = 5;
    private static final float MOST = 0.8F;
    /** Ticks of the step back from the edge. */
    private static final int BACK_TICKS = 10;

    private static boolean falling;
    private static Vec3 back = Vec3.ZERO;
    private static int backTicks;

    private BasilHoleClient() {
    }

    /** How afraid the hole makes the local player now (0 to 1). */
    static float fear() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || BasilStage.seen() < 2 || !Headspace.isIn(player.level())
                || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != Stranger.MAP || !BasilHole.open(player)) {
            return 0;
        }
        double d = BasilHole.distance(player.getX(), player.getZ());
        return MOST * (float) Mth.clamp((RANGE - d) / (RANGE - BasilHole.NEAR), 0, 1);
    }

    /** A step back from the edge, away from the hole ({@code away}: across, one long). */
    static void stepBack(Vec3 away) {
        back = away;
        backTicks = BACK_TICKS;
    }

    static void fall(boolean now) {
        falling = now;
    }

    public static boolean falling(LivingEntity entity) {
        return falling && entity == Minecraft.getInstance().player;
    }

    /** Its limbs as it falls face down: loose, its arms out, its knees a little bent, swaying slowly (the user, 2026-12-26). */
    static float[] pose(HumanoidModel<?> model, float ageInTicks) {
        float a = Mth.sin(ageInTicks * 0.09F), b = Mth.sin(ageInTicks * 0.09F + 1.9F);
        float[] v = FollowUpMotion.pose().torso(0, 0, 0).head(-0.35F, 0.85F, 0)
                .rArm(0.35F + 0.1F * a, 0, 1.25F + 0.12F * b, 0.45F + 0.1F * a).lArm(0.3F + 0.1F * b, 0, -1.15F + 0.12F * a, 0.55F + 0.1F * b)
                .rLeg(0.1F + 0.1F * b, 0.05F, 0.2F + 0.05F * a, 0.55F + 0.15F * a)
                .lLeg(0.2F + 0.1F * a, -0.05F, -0.18F - 0.05F * b, 0.8F + 0.15F * b).v;
        model.head.xRot = model.head.yRot = 0;
        return FollowUpClient.posed(model, v, 1, 1);
    }

    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (BasilHoleScenes.drawing()) {
            event.setCanRender(TriState.FALSE);
        }
    }

    /** Its eyes over the hole: nothing of its own body before them (the camera is not in its head, so it would be drawn). */
    @SubscribeEvent
    public static void onRenderSelf(RenderPlayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof BasilHoleScenes && !BasilHoleScenes.drawing() && !falling && event.getEntity() == mc.player) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (backTicks > 0 && player != null) {
            backTicks--;
            player.move(MoverType.SELF, new Vec3(back.x * 0.13, 0, back.z * 0.13));
        }
    }

    /**
     * Its fall's song. OMORI plays it on its DESCENT map (148); that file is not in the mod yet, so THE ABYSS's
     * "Undertow" stands in for it.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSelectMusic(SelectMusicEvent event) {
        if (falling) {
            event.setMusic(new Music(ModSounds.ABYSS_MUSIC.get(0), 0, 0, true));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        falling = false;
        backTicks = 0;
    }
}
