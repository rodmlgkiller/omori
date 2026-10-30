package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsFear;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import javax.annotation.Nullable;

/**
 * The Vast Forest on the client: its maps' renderer, its sky (NEIGHBOR'S ROOM's space), each map's music (OMORI's: vf_stump, vf_playground,
 * pyrefly_forest; none on NORTH COAST and past the LOST FOREST), the screen fading in from black on each map, and the
 * fears: dark_overlay and the fear's picture closing in, its music, and at its fullest a wall: no further in while
 * afraid.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HeadspaceClient {

    private static final java.util.Map<String, Music> MUSIC = new java.util.HashMap<>();
    /** What plays on maps that keep the music (OMORI's not autoplayed). */
    @Nullable
    private static Music playing;
    private static final Music DROWNING = new Music(ModSounds.FEAR_DROWNING_MUSIC, 0, 0, true);
    private static final Music HEIGHTS = new Music(ModSounds.FEAR_HEIGHTS_MUSIC, 0, 0, true);
    private static final Music SPIDERS = new Music(ModSounds.FEAR_SPIDERS_MUSIC, 0, 0, true);
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("headspace_fear");
    /** OMORI's dark_overlay at its fullest (235) and the picture from 150% to 65% of its 1024 px. */
    private static final float OVERLAY_MAX = 235 / 255F, SCALE_FROM = 1.5F, SCALE_TO = 0.65F;
    private static final int PICTURE_PX = 1024, TEXTURE_PX = 512;
    /** Fade in over 60 frames (OMORI's map teleports). */
    private static final long FADE_MS = 1000;

    /** The parts of the map whose anchors weren't drawn (see HeadspaceAnchorRenderer.drawMissing). */
    @SubscribeEvent
    public static void onRenderLevel(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() == net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            HeadspaceAnchorRenderer.drawMissing(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                    event.getCamera().getPosition());
        }
    }

    private static int lastMap = -1;
    /** The fears the local player has overcome (SyncFearsPayload). */
    private static int overcome;
    @Nullable
    private static Vec3 lastPos;
    private static long fadeStart;
    /**
     * Fading to black, a way to another map taken (ScreenFadePayload): since when (-1: not), over how long; the player
     * still meanwhile. Taken there, it fades back in (fadeStart); not taken after all, it fades back in after a while.
     */
    private static long fadeOutStart = -1, fadeOutMs;
    private static final long FADE_OUT_GIVE_UP_MS = 3000;
    /** How afraid the player is now (eased), and of what. */
    private static float fear;
    @Nullable
    private static HsFear.Kind fearKind;

    private HeadspaceClient() {
    }

    /** On the maps (the Vast Forest's, or BLACK SPACE's sequences'): their music, their fading in, their fears. */
    public static boolean inForest() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && Headspace.hasMaps(mc.level);
    }

    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        ShopScreen.init0();
        RecycleScreen.init0();
        RecycleClient.init0();
        ForestStoryClient.init0();
        FoggyPierClient.init0();
        RiftClient.init0();
        WhiteSpaceSceneScreen.init0();
        JamOverlay.init0();
        PlotArmorClient.init0();
        DefeatClient.init0();
        SitClient.init0();
        WhiteSpaceChaseClient.init0();
        WhiteSpaceFightMusic.init0();
        OverheadLines.init0();
        SomethingAtDoor.init0();
        FearRevealClient.init0();
        FearBlackout.init0();
        FearHands.init0();
        com.omori.omorimod.network.SyncFearsPayload.clientHandler = payload -> overcome = payload.overcome();
        com.omori.omorimod.network.ScreenFadePayload.clientHandler = payload -> {
            fadeOutStart = System.currentTimeMillis();
            fadeOutMs = payload.ticks() * 50L;
        };
        // The same space as NEIGHBOR'S ROOM around it.
        event.register(Headspace.LEVEL.location(), new NeighborsRoomEffects());
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(HeadspaceBlocks.ANCHOR_ENTITY.get(), context -> new HeadspaceAnchorRenderer());
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, HeadspaceClient::renderOnScreen);
    }

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!inForest() || mc.player == null) {
            return;
        }
        if (MariCinematic.silent() || RecycleClient.silent()) {
            // MARI's picture breaking up, or a RECYCLING MACHINE recycling: no music.
            event.setMusic(null);
            return;
        }
        if (fearKind != null && fear > 0.05F) {
            event.setMusic(switch (fearKind) {
                case DROWNING -> DROWNING;
                case HEIGHTS -> HEIGHTS;
                case SPIDERS -> SPIDERS;
            });
            return;
        }
        int id = Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        // Each map's own (OMORI's), none, or what was playing.
        String bgm = id < 0 ? "-" : Headspace.map(id).bgm;
        if (!bgm.equals("-")) {
            playing = bgm.isEmpty() || !ModSounds.HEADSPACE_MUSIC.containsKey(bgm) ? null
                    : MUSIC.computeIfAbsent(bgm, name -> new Music(ModSounds.HEADSPACE_MUSIC.get(name), 0, 0, true));
        }
        event.setMusic(playing);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !inForest()) {
            lastMap = -1;
            lastPos = null;
            fear = 0;
            fearKind = null;
            return;
        }
        int id = Headspace.mapAt(player.getX(), player.getY(), player.getZ());
        // Come in, or teleported (another map not walked into): the screen fades in.
        if (lastPos == null || lastPos.distanceToSqr(player.position()) > 64) {
            fadeStart = System.currentTimeMillis();
            fadeOutStart = -1;
            fear = 0;
            fearKind = null;
        } else if (fadeOutStart >= 0 && System.currentTimeMillis() - fadeOutStart > fadeOutMs + FADE_OUT_GIVE_UP_MS) {
            fadeOutStart = -1;
            fadeStart = System.currentTimeMillis();
        }
        lastPos = player.position();
        lastMap = id;
        if (id < 0) {
            return;
        }
        float x = Headspace.tileX(id, player.getX()), y = Headspace.tileY(id, player.getZ());
        HsFear in = id < 0 ? null : HsFear.in(id, x, y);
        // Overcome (/fear): nothing frightens there any more.
        if (in != null && (overcome & (1 << in.kind().ordinal())) != 0) {
            in = null;
        }
        float target = in == null ? 0 : in.at(x, y);
        if (in != null) {
            fearKind = in.kind();
        }
        fear += (target - fear) * (target > fear ? 0.15F : 0.08F);
        if (fear < 0.01F && in == null) {
            fear = 0;
            fearKind = null;
        }
        // Too afraid to go on: no further than where it is at its fullest, as against a wall (not pushed back).
        if (in != null && in.stops() && target >= 1) {
            double wall = HsWorld.placement(id).blockZ(0) + 2 * in.full();
            Vec3 motion = player.getDeltaMovement();
            if (player.getZ() < wall) {
                player.setPos(player.getX(), player.getY(), wall);
            }
            player.setDeltaMovement(motion.x, motion.y, Math.max(motion.z, 0));
        }
    }

    private static void renderOnScreen(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (!inForest()) {
            return;
        }
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        if (fear > 0 && fearKind != null) {
            graphics.fill(0, 0, width, height, Math.round(OVERLAY_MAX * fear * 255) << 24);
            float unit = Math.max(width / 640F, height / 480F);
            int size = Math.round(PICTURE_PX * Mth.lerp(fear, SCALE_FROM, SCALE_TO) * unit);
            int centerX = width / 2, centerY = Math.round((fearKind == HsFear.Kind.DROWNING ? 150 : 180) * unit);
            RenderSystem.enableBlend();
            graphics.setColor(1, 1, 1, fear);
            graphics.blit(OmoriSprites.rl(switch (fearKind) {
                case DROWNING -> "textures/effect/fear_hair.png";
                case HEIGHTS -> "textures/effect/fear_hands.png";
                case SPIDERS -> "textures/effect/fear_spiders.png";
            }), centerX - size / 2, centerY - size / 2, size, size, 0, 0, TEXTURE_PX, TEXTURE_PX, TEXTURE_PX, TEXTURE_PX);
            graphics.setColor(1, 1, 1, 1);
        }
        long since = System.currentTimeMillis() - fadeStart;
        if (fadeOutStart >= 0) {
            float out = Math.min(1, (System.currentTimeMillis() - fadeOutStart) / (float) Math.max(1, fadeOutMs));
            graphics.fill(0, 0, width, height, Math.round(255 * out) << 24);
        } else if (since < FADE_MS) {
            int alpha = Math.round(255 * (1 - since / (float) FADE_MS));
            graphics.fill(0, 0, width, height, alpha << 24);
        }
    }

    /** Whether the screen is fading to black, a way taken (for tests). */
    public static boolean fadingOut() {
        return fadeOutStart >= 0;
    }

    /** Fading to black, a way taken: the player stands still (as OMORI does). */
    @SubscribeEvent
    public static void onMovementInput(net.neoforged.neoforge.client.event.MovementInputUpdateEvent event) {
        if (fadeOutStart >= 0 && inForest()) {
            event.getInput().forwardImpulse = 0;
            event.getInput().leftImpulse = 0;
            event.getInput().up = event.getInput().down = event.getInput().left = event.getInput().right = false;
            event.getInput().jumping = false;
            event.getInput().shiftKeyDown = false;
        }
    }

    /** For tests: how afraid the local player is (0..1). */
    public static float fear() {
        return fear;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        HeadspaceAnchorRenderer.forget();
        fadeOutStart = -1;
        lastMap = -1;
        fear = 0;
        fearKind = null;
    }
}
