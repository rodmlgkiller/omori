package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceProgress;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * BLACK SPACE on the client: its room's look (WHITE SPACE's, black: WhiteSpaceEffects with its black biome; the things
 * inverted by WhiteSpaceObjectRenderer and FloorDrawingRenderer), bs_entrance; its sequences black all round, with
 * their BLACK KEY (until found) and, once one is held, their RED HANDS (DW_OBJECTS_WSNB characters 5 and 3, turned to
 * the camera); the door closing behind on coming into one, the screen white when the RED HANDS take OMORI back, and the
 * way in from WHITE SPACE's LAPTOP (BlackSpaceEntryScreen).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BlackSpaceClient {

    public static final Music MUSIC = new Music(ModSounds.BLACK_SPACE_MUSIC, 0, 0, true);
    private static final ResourceLocation SHEET = OmoriSprites.rl("textures/whitespace/dw_objects_wsnb.png");
    private static final float SHEET_W = 384, SHEET_H = 256, FRAME = 32;
    /** OMORI's characters on the Vast Forest's maps: 16 px a block (a tile is 2 blocks). */
    private static final float PIXELS_PER_BLOCK = 16;
    /** The RED HANDS (character 3) and the BLACK KEY (character 5, facing left), stepping through their frames. */
    private static final int HANDS_COLUMN = 9, KEY_COLUMN = 3, KEY_ROW = 5, HANDS_MS = 200, KEY_MS = 250;
    private static final int HANDS_UP = 3;
    /** The RED HANDS' arm this high (pixels of 16 a block: about a player's chest). */
    private static final float HANDS_HEIGHT_PX = 20;
    /** Events stepping through their frames (OMORI's step animation, move speed 3: 300 ms), drawn this near (blocks). */
    private static final int STEP_MS = 300, EVENTS_DISTANCE = 96;

    /** CE 218: open while OMORI comes through (45 frames), then closing (its 7 drawings), then gone (fadeOut 15). */
    private static final long DOOR_OPEN_MS = 750, DOOR_CLOSING_MS = 930, DOOR_FADE_MS = 250;
    /** CE 219: white (30 frames there, 30 back); here white at once, then fading. */
    private static final long FLASH_HOLD_MS = 200, FLASH_FADE_MS = 500;

    private record ClosingDoor(Vec3 at, long since) {
    }

    private static final List<ClosingDoor> DOORS = new ArrayList<>();
    private static long flashSince = -1;

    static {
        BlackSpaceEffectPayload.clientHandler = BlackSpaceClient::effect;
        com.omori.omorimod.network.DialoguePayload.clientHandler = (lines, ask) -> Minecraft.getInstance().setScreen(new WhiteSpaceSceneScreen(lines, ask));
    }

    private BlackSpaceClient() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    public static boolean inBlackSpace() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && BlackSpace.isIn(mc.level);
    }

    /** Whether the player is in one of BLACK SPACE's sequences (their own dimension). */
    public static boolean inSequence() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && BlackSpace.inSequences(mc.level);
    }

    /** The sequence the player is on, or null. */
    @javax.annotation.Nullable
    private static BlackSpaceSequence sequence() {
        Minecraft mc = Minecraft.getInstance();
        if (!inSequence() || mc.player == null) {
            return null;
        }
        return BlackSpaceSequence.onMap(Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
    }

    private static void effect(BlackSpaceEffectPayload.Effect effect, Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        switch (effect) {
            case CLOSING_DOOR -> DOORS.add(new ClosingDoor(at, Util.getMillis()));
            case WHITE_FLASH -> flashSince = Util.getMillis();
            case ENTRY -> mc.setScreen(new BlackSpaceEntryScreen());
        }
    }

    /** bs_entrance in the room; nothing while the way in is shown (after WHITE SPACE's own choice). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSelectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof BlackSpaceEntryScreen) {
            event.setMusic(null);
        } else if (inBlackSpace() && mc.player != null) {
            event.setMusic(MUSIC);
        }
    }

    /** The sequences: black where their parallax doesn't reach (the fog). */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (inSequence()) {
            event.setRed(0);
            event.setGreen(0);
            event.setBlue(0);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (inBlackSpace() || inSequence()) {
            // The weather is shared with the overworld: never seen here.
            mc.level.setRainLevel(0);
            mc.level.setThunderLevel(0);
        }
    }

    // ---------------------------------------------------------------- the sequences' things

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        BlackSpaceSequence sequence = sequence();
        if (!inSequence() || mc.player == null) {
            return;
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            if (sequence != null && sequence.parallax() != null) {
                // Its parallax all round, scrolling as OMORI's does (sx / 2 px a frame).
                BlackSpaceSequence.Parallax p = sequence.parallax();
                float ticks = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
                ResourceLocation texture = OmoriSprites.rl("textures/blackspace/parallax/" + p.name() + ".png");
                SkyBox.draw(pose, buffers, texture, PIXELS_PER_BLOCK, ticks * 1.5F * p.sx() / 512, ticks * 1.5F * p.sy() / 512);
            }
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        if (sequence != null) {
            int map = sequence.map();
            BlackSpaceProgress progress = BlackSpace.clientProgress;
            long now = Util.getMillis();
            drawEvents(pose, buffers, camera, sequence, now);
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET));
            if (BlackSpace.keyThere(progress, sequence)) {
                int step = new int[]{0, 1, 2, 1}[(int) (now / KEY_MS % 4)];
                standing(pose, camera, BlackSpace.tileCentre(map, sequence.key()), () -> CutOutSprites.draw(consumer, pose, SHEET,
                        (int) SHEET_W, (int) SHEET_H, (KEY_COLUMN + step) * (int) FRAME, KEY_ROW * (int) FRAME, (int) FRAME, (int) FRAME, 2, 0xFFFFFFFF));
            }
            if (progress.hasKey()) {
                int step = new int[]{0, 1, 2, 1}[(int) (now / HANDS_MS % 4)];
                for (int[] hand : sequence.hands()) {
                    // Reaching out at whoever looks: the drawing with its hand up (row 3) laid level, its arm at chest
                    // height, its hand forward, towards the camera.
                    standing(pose, camera, BlackSpace.tileCentre(map, hand), () -> {
                        pose.translate(0, HANDS_HEIGHT_PX, -FRAME / 2);
                        pose.mulPose(Axis.XP.rotationDegrees(90));
                        RedHandsModel.draw(consumer, pose, HANDS_COLUMN + step, HANDS_UP);
                    });
                }
            }
            buffers.endBatch(RenderType.entityCutoutNoCull(SHEET));
        }
        drawClosingDoors(pose, buffers, camera);
        buffers.endBatch();
    }

    /**
     * Something standing on the floor at {@code at}: turned to the camera (round its upright), one unit a pixel of a
     * 16 px a block drawing.
     */
    private static void standing(PoseStack pose, Vec3 camera, Vec3 at, Runnable draw) {
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        Vec3 toCamera = camera.subtract(at);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        float pixel = 1 / PIXELS_PER_BLOCK;
        pose.scale(pixel, pixel, pixel);
        draw.run();
        pose.popPose();
    }

    /** Its events' drawings, standing where they are, stepping through their frames if they do. */
    private static void drawEvents(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, BlackSpaceSequence sequence, long now) {
        for (BlackSpaceSequence.Event event : sequence.events()) {
            BlackSpaceSequence.Sprite sprite = event.sprite();
            if (sprite == null) {
                continue;
            }
            Vec3 at = BlackSpace.tileCentre(sequence.map(), new int[]{event.x(), event.y()});
            if (at.distanceToSqr(camera) > EVENTS_DISTANCE * EVENTS_DISTANCE) {
                continue;
            }
            int frame = sprite.step() && sprite.frames().length > 1
                    ? new int[]{0, 1, 2, 1}[(int) (now / STEP_MS % 4)] % sprite.frames().length
                    : Mth.clamp(sprite.pattern(), 0, sprite.frames().length - 1);
            ResourceLocation texture = OmoriSprites.rl("textures/blackspace/characters/" + sprite.sheet() + ".png");
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            int[] uv = sprite.frames()[frame];
            standing(pose, camera, at, () -> CutOutSprites.draw(consumer, pose, texture, sprite.sw(), sprite.sh(), uv[0], uv[1],
                    sprite.fw(), sprite.fh(), 2, 0xFFFFFFFF));
            buffers.endBatch(RenderType.entityCutoutNoCull(texture));
        }
    }
    /** CE 218's door: black (BLACK SPACE's), facing south, open, closing, then gone. */
    private static void drawClosingDoors(PoseStack pose, MultiBufferSource buffers, Vec3 camera) {
        long now = Util.getMillis();
        DOORS.removeIf(door -> now - door.since > DOOR_OPEN_MS + DOOR_CLOSING_MS + DOOR_FADE_MS);
        for (ClosingDoor door : DOORS) {
            long t = now - door.since;
            float angle = t < DOOR_OPEN_MS ? WhiteSpaceObjectRenderer.doorAngle(true, 1000)
                    : WhiteSpaceObjectRenderer.doorAngle(false, (t - DOOR_OPEN_MS) / 50F);
            float alpha = 1 - Mth.clamp((t - DOOR_OPEN_MS - DOOR_CLOSING_MS) / (float) DOOR_FADE_MS, 0, 1);
            pose.pushPose();
            pose.translate(door.at.x - camera.x, door.at.y - camera.y, door.at.z - camera.z);
            WhiteSpaceObjectRenderer.drawWhiteDoor(pose, buffers, angle, alpha, true);
            pose.popPose();
        }
    }

    /** For tests: how many closing doors are being shown. */
    public static int closingDoors() {
        return DOORS.size();
    }

    // ---------------------------------------------------------------- the screen

    private static final ResourceLocation FLASH_LAYER = OmoriSprites.rl("black_space_flash");

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {

        private Setup() {
        }

        @SubscribeEvent
        public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
            init0();
            // WHITE SPACE's: no sky, clouds or rain; the fog (black, from its biome) is all there is.
            event.register(BlackSpace.LEVEL.location(), new WhiteSpaceEffects());
            // Its sequences: the same; their parallax is drawn all round (onRenderLevel).
            event.register(BlackSpace.SEQUENCES.location(), new WhiteSpaceEffects());
        }

        @SubscribeEvent
        public static void registerLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(FLASH_LAYER, BlackSpaceClient::renderFlash);
        }
    }

    /** CE 219's white. */
    private static void renderFlash(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (flashSince < 0) {
            return;
        }
        long t = Util.getMillis() - flashSince;
        if (t > FLASH_HOLD_MS + FLASH_FADE_MS) {
            flashSince = -1;
            return;
        }
        float alpha = 1 - Mth.clamp((t - FLASH_HOLD_MS) / (float) FLASH_FADE_MS, 0, 1);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Math.round(alpha * 255) << 24 | 0xFFFFFF);
    }

    /** For tests: whether the screen is (still) white from the RED HANDS. */
    public static boolean flashing() {
        return flashSince >= 0;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        DOORS.clear();
        flashSince = -1;
        BlackSpace.clientProgress = BlackSpaceProgress.NEW;
    }
}
