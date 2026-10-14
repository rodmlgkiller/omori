package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.item.LostDataItem;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.network.StoryPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * The Vast Forest's story on the client (headspace/ForestStory, StoryPayload): how far it has come, its beats played
 * (WhiteSpaceSceneScreen#story: "Mari?"'s lines, the camera turned to what comes); the LOST DATA in the playground's
 * mirror until it gives it (glitching back to itself); the way out's glitched loading screen.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ForestStoryClient {

    private static final Random RANDOM = new Random();
    /** How far it has come (ForestStory.Stage's ordinal); whether "Mari?" has appeared. */
    private static int stage;
    private static boolean mari;
    /** The camera turned to something: where, from which way, since when (ms), over how long (ms). */
    @Nullable
    private static Vec3 focus;
    private static float yaw0, pitch0;
    private static long focusStart, focusMs;
    /** The mirror glitching as it gives the LOST DATA (since when, ms). */
    private static long mirrorGlitch = Long.MIN_VALUE / 2;
    private static final long MIRROR_GLITCH_MS = 900;
    /** Its loading screen glitched: since when (ms), and until (ms; reset while it shows). */
    private static long loadingStart = Long.MIN_VALUE / 2, loadingUntil = Long.MIN_VALUE / 2;
    private static final ResourceLocation TRACE = OmoriSprites.rl("textures/headspace/glitch_trace.png");

    static {
        StoryPayload.clientHandler = ForestStoryClient::handle;
    }

    private ForestStoryClient() {
    }

    /** (Loads the class, so its handlers are set.) */
    public static void init0() {
    }

    private static void handle(StoryPayload payload) {
        stage = payload.stage();
        mari = payload.mari();
        Minecraft mc = Minecraft.getInstance();
        switch (payload.beat()) {
            case "" -> {
            }
            case "fx:mirror" -> mirrorGlitch = Util.getMillis();
            case "fx:loading" -> loading();
            default -> mc.setScreen(WhiteSpaceSceneScreen.story(payload.beat()));
        }
    }

    /** How far the story has come. */
    public static ForestStory.Stage stage() {
        ForestStory.Stage[] all = ForestStory.Stage.values();
        return all[Mth.clamp(stage, 0, all.length - 1)];
    }

    /** Whether "Mari?" has appeared (from then on the glitches spread round the forest's missing parts). */
    public static boolean mariAppeared() {
        return mari;
    }

    // ---------------------------------------------------------------- the camera

    /** The camera turned to {@code at}, over {@code frames} (OMORI's, 60 a second), and kept there until unfocused. */
    public static void focus(Vec3 at, int frames) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        focus = at;
        yaw0 = player.getYRot();
        pitch0 = player.getXRot();
        focusStart = Util.getMillis();
        focusMs = Math.max(1, (long) (frames * 1000 / 60F / WhiteSpaceSceneScreen.speed));
    }

    public static void unfocus() {
        focus = null;
    }

    /** For tests: what the camera is turned to, or null. */
    @Nullable
    public static Vec3 focused() {
        return focus;
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (focus == null || player == null) {
            return;
        }
        Vec3 to = focus.subtract(player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        float t = Mth.clamp((Util.getMillis() - focusStart) / (float) focusMs, 0, 1), ease = t * t * (3 - 2 * t);
        float y = yaw0 + Mth.wrapDegrees(yaw - yaw0) * ease, p = Mth.lerp(ease, pitch0, pitch);
        player.setYRot(y);
        player.yRotO = y;
        player.setXRot(p);
        player.xRotO = p;
        player.setYHeadRot(y);
        player.yHeadRotO = y;
    }

    // ---------------------------------------------------------------- the mirror

    /** Whether the playground's mirror is glitching now (giving the LOST DATA). */
    public static boolean mirrorGlitching() {
        return Util.getMillis() - mirrorGlitch < MIRROR_GLITCH_MS;
    }

    /** The mirror's drawing while it glitches: another of its drawings (column, row), pushed aside (blocks); else null. */
    @Nullable
    public static float[] mirrorGlitch() {
        if (!mirrorGlitching()) {
            return null;
        }
        Random r = new Random(Util.getMillis() / 45);
        if (r.nextInt(4) == 0) {
            return null;
        }
        return new float[]{r.nextInt(12), r.nextInt(8), (r.nextFloat() - 0.5F) * 0.5F};
    }

    /** The LOST DATA, as if in the mirror: from when "Mari?" read the RECYCLING MACHINE until the mirror gives it. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            // The way out (see-through: after everything behind it).
            ForestPortalRenderer.drawSeen(event.getPoseStack(), event.getCamera().getPosition(),
                    event.getPartialTick().getGameTimeDeltaPartialTick(false));
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || mc.level.dimension() != Headspace.LEVEL
                || stage() != ForestStory.Stage.HINTED) {
            return;
        }
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        // Its glass's middle (dw_mirror: 31 pixels up from its foot), a little out of it towards the camera.
        Vec3 camera = event.getCamera().getPosition();
        Vec3 glass = new Vec3(at.blockX(Headspace.MIRROR_X) + 1, at.y() + 1 + 31 / 16F, at.blockZ(Headspace.MIRROR_Y) + 1);
        if (glass.distanceToSqr(camera) > 64 * 64) {
            return;
        }
        float toCamera = (float) Math.atan2(camera.x - glass.x, camera.z - glass.z);
        long now = Util.getMillis();
        Random r = new Random(now / 80);
        float jitter = r.nextInt(6) == 0 ? (r.nextFloat() - 0.5F) * 0.12F : 0;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(glass.x - camera.x, glass.y - camera.y + Mth.sin(now / 400F) * 0.06F, glass.z - camera.z);
        pose.mulPose(com.mojang.math.Axis.YP.rotation(toCamera));
        pose.translate(jitter, 0, 0.2F);
        pose.scale(0.55F, 0.55F, 0.55F);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        mc.getItemRenderer().renderStatic(new ItemStack(ModItems.LOST_DATA.get()), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
        buffers.endBatch();
        pose.popPose();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || mc.isPaused() || level.dimension() != Headspace.LEVEL) {
            return;
        }
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        Vec3 glass = new Vec3(at.blockX(Headspace.MIRROR_X) + 1, at.y() + 1 + 31 / 16F, at.blockZ(Headspace.MIRROR_Y) + 1);
        if (stage() == ForestStory.Stage.HINTED && RANDOM.nextInt(6) == 0) {
            LostDataItem.specks(level, glass, 0.35, 1);
        }
        if (mirrorGlitching()) {
            LostDataItem.specks(level, glass, 0.8, 3);
        }
    }

    // ---------------------------------------------------------------- the way out's loading screen

    /** Into the way out: Minecraft's loading screen, glitched, until the Overworld is there. */
    private static void loading() {
        Minecraft mc = Minecraft.getInstance();
        loadingStart = Util.getMillis();
        loadingUntil = loadingStart + 8000;
        Level from = mc.level;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_STATIC.get(), 1, 0.9F));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_GLITCH.get(), 0.7F, 0.9F));
        long opened = loadingStart;
        // (Over when the player is somewhere else; the server's own loading screen takes over meanwhile.)
        mc.setScreen(new ReceivingLevelScreen(() -> mc.level != from && Util.getMillis() - opened > 1500
                || Util.getMillis() - opened > 8000, ReceivingLevelScreen.Reason.OTHER));
    }

    /** Whether the loading screen is glitched now. */
    public static boolean loadingGlitched() {
        return Util.getMillis() < loadingUntil;
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof ReceivingLevelScreen) || !loadingGlitched()) {
            return;
        }
        // (Still glitched a little while after it is gone: whichever loading screen shows.)
        loadingUntil = Math.max(loadingUntil, Util.getMillis() + 600);
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        long now = Util.getMillis();
        Random r = new Random(now / 60);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        // Torn bands: dark, red, cyan, the glitch's own drawings.
        int bands = 3 + r.nextInt(6);
        for (int i = 0; i < bands; i++) {
            int y = r.nextInt(h), bh = 1 + r.nextInt(Math.max(2, h / 14)), shift = r.nextInt(41) - 20;
            int color = switch (r.nextInt(4)) {
                case 0 -> 0xB0000000;
                case 1 -> 0x70FF2B4E;
                case 2 -> 0x702BF6FF;
                default -> 0x50FFFFFF;
            };
            g.fill(Math.max(0, shift), y, Math.min(w, w + shift), y + bh, color);
        }
        if (r.nextInt(3) == 0) {
            RenderSystem.enableBlend();
            int frame = r.nextInt(16), x = r.nextInt(Math.max(1, w - 32));
            g.setColor(1, 1, 1, 0.8F);
            g.blit(TRACE, x, 0, 32 + r.nextInt(64), h, 0, frame * 64, 32, 64, 32, 1024);
            g.setColor(1, 1, 1, 1);
        }
        // Its words, glitched, red and cyan apart.
        String text = Component.translatable("multiplayer.downloadingTerrain").getString();
        Component glitched = LostDataItem.glitched(text, now);
        var font = Minecraft.getInstance().font;
        int tx = w / 2, ty = h / 2 - 50, apart = 1 + r.nextInt(3), half = font.width(text) / 2 + 8;
        // (Over the screen's own words.)
        g.fill(tx - half, ty - 2, tx + half, ty + 11, 0xFF000000);
        g.drawCenteredString(font, Component.literal(text).withColor(0xFF2B4E), tx - apart, ty, 0xFF2B4E);
        g.drawCenteredString(font, Component.literal(text).withColor(0x2BF6FF), tx + apart, ty, 0x2BF6FF);
        g.drawCenteredString(font, glitched, tx, ty, 0xFFFFFF);
        g.pose().popPose();
        if (r.nextInt(12) == 0) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_GLITCH.get(), 0.6F + RANDOM.nextFloat() * 0.9F, 0.5F));
        }
    }

    // ---------------------------------------------------------------- comings and goings

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(HeadspaceBlocks.PORTAL_ENTITY.get(), context -> new ForestPortalRenderer());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stage = 0;
        mari = false;
        focus = null;
        loadingUntil = Long.MIN_VALUE / 2;
    }
}
