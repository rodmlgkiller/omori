package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.ExecutorActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.tvgirl.EntranceFlags;
import com.omori.omorimod.tvgirl.ExecutorData;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import com.omori.omorimod.tvgirl.TvGirlBlocks;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * WORLD ENTRANCE MANIPULATOR turned on (TV GIRL'S REMOTE EXECUTOR's menu of hacks): building, a world entrance's flag to
 * set down. Where it would stand (on the ground where the player looks, as far as it sees: EntranceFlags.REACH) shows as
 * the flag itself, see-through (red, with why not, where it can't: EntranceFlags.problem); a bar of hers up top says so.
 * Right click sets it down there (the server sees to it) and it is over; left click or Esc, over without.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class EntranceBuildMode {

    private static final String KEY = "executor." + OmoriMod.MOD_ID + ".";
    private static boolean active;
    private static long since;
    /** Where the flag would stand now (null: nowhere looked at), and why it can't (null: it can). */
    @Nullable
    private static BlockPos target;
    @Nullable
    private static String problem;

    private EntranceBuildMode() {
    }

    public static void start() {
        active = true;
        since = Util.getMillis();
        target = null;
        problem = null;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HEADSPACE_TV_BLIP.get(), 1.4F, 0.6F));
    }

    public static void stop() {
        active = false;
        target = null;
        problem = null;
    }

    public static boolean active() {
        return active;
    }

    /** For tests: where the flag would stand now, and why not ("" if it can). */
    @Nullable
    public static BlockPos targetForTests() {
        return target;
    }

    public static String problemForTests() {
        return problem == null ? "" : problem;
    }

    /** Where the player looks: the ground there, the flag standing on it. */
    private static void aim(Minecraft mc, float partialTick) {
        LocalPlayer player = mc.player;
        Vec3 eye = player.getEyePosition(partialTick), look = player.getViewVector(partialTick);
        BlockHitResult hit = mc.level.clip(new ClipContext(eye, eye.add(look.scale(EntranceFlags.REACH)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, player));
        if (hit.getType() == HitResult.Type.MISS) {
            target = null;
            problem = "far";
            return;
        }
        target = hit.getBlockPos().relative(hit.getDirection());
        problem = EntranceFlags.problem(mc.level, player, target);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !player.isAlive() || !JuiceUtil.isOmori(player)) {
            stop();
            return;
        }
        aim(mc, 1);
    }

    /** The flag where it would stand, see-through, its block's outline round it (pink; red where it can't). */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!active || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        aim(mc, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (target == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        pose.pushPose();
        pose.translate(target.getX() - camera.x, target.getY() - camera.y, target.getZ() - camera.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean can = problem == null;
        float pulse = 0.55F + 0.15F * Mth.sin((Util.getMillis() - since) / 260F);
        BlockState state = TvGirlBlocks.ENTRANCE_FLAG.get().defaultBlockState();
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        VertexConsumer flag = buffers.getBuffer(Sheets.translucentItemSheet());
        RandomSource random = RandomSource.create();
        for (Direction side : new Direction[]{Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null}) {
            random.setSeed(42);
            for (BakedQuad quad : model.getQuads(state, side, random, ModelData.EMPTY, null)) {
                flag.putBulkData(pose.last(), quad, 1, can ? 1 : 0.35F, can ? 1 : 0.4F, can ? pulse : 0.5F, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }
        buffers.endBatch(Sheets.translucentItemSheet());
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(pose, lines, 0, 0, 0, 1, 1, 1, 1, can ? 0.43F : 0.25F, can ? 0.78F : 0.3F, 0.9F);
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    /** Her bar up top: what it is, where (or why not), how to stop. */
    @SubscribeEvent
    public static void onGuiRender(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!active || mc.screen != null || mc.player == null) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        var font = mc.font;
        ExecutorData data = RemoteExecutor.data(mc.player);
        Component title = Component.translatable(KEY + "manipulator").withStyle(RemoteExecutorScreen.MONO);
        Component status = (problem == null ? Component.translatable(KEY + "build.place", data.flags().size() + 1, ExecutorData.MAX_FLAGS)
                : Component.translatable("message." + OmoriMod.MOD_ID + ".flag." + problem)).copy().withStyle(RemoteExecutorScreen.MONO);
        Component stop = Component.translatable(KEY + "build.stop").withStyle(RemoteExecutorScreen.MONO);
        int w = Math.max(font.width(title), Math.max(font.width(status), font.width(stop))) + 24, cx = g.guiWidth() / 2, x0 = cx - w / 2;
        g.fill(x0, 6, x0 + w, 46, RemoteExecutorScreen.PANEL);
        g.fill(x0, 6, x0 + w, 18, RemoteExecutorScreen.HEADER);
        g.renderOutline(x0 - 1, 5, w + 2, 42, RemoteExecutorScreen.PINK_DARK);
        g.drawCenteredString(font, title, cx, 8, 0xFFFFFFFF);
        g.drawCenteredString(font, status, cx, 22, problem == null ? RemoteExecutorScreen.TEXT : RemoteExecutorScreen.RED);
        g.drawCenteredString(font, stop, cx, 34, RemoteExecutorScreen.GREY);
    }

    /** Right click: set down there; left click: over (nothing else done meanwhile). */
    @SubscribeEvent
    public static void onInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.isUseItem()) {
            place();
        } else if (event.isAttack()) {
            stop();
            play(ModSounds.MENU_CANCEL.get());
        }
    }

    private static void place() {
        if (target == null || problem != null) {
            play(ModSounds.MENU_BUZZER.get());
            return;
        }
        PacketDistributor.sendToServer(new ExecutorActionPayload(ExecutorActionPayload.Action.PLACE_FLAG, -1, "", target));
        stop();
    }

    private static void play(net.minecraft.sounds.SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1));
    }

    /** Esc: over, not paused (the sounds vanilla pauses for it going on). */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (active && event.getNewScreen() instanceof PauseScreen) {
            event.setCanceled(true);
            stop();
            play(ModSounds.MENU_CANCEL.get());
            Minecraft mc = Minecraft.getInstance();
            mc.tell(() -> {
                if (!Freeze.on()) {
                    mc.getSoundManager().resume();
                }
            });
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }
}
