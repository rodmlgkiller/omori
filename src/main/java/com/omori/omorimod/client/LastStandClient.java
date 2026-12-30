package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.mixin.client.CameraAccessor;
import com.omori.omorimod.network.StrangerLastPayload;
import com.omori.omorimod.stranger.StrangerLastStand;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import javax.annotation.Nullable;

/**
 * This client's side of STRANGER's last stand (stranger/StrangerLastStand): when each part of it began (the world's own
 * ticks); the camera of its cutscene (its player's own eyes, turned up to the crack and down on their knees, their keys
 * nothing to them); its line; the red of its light over the screen; the HUD shaking; OMORI's faces in its portrait
 * (EmotionPortraitLayer). What is seen in the world is client/stranger/LastStandRenderer's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LastStandClient {

    private static final ResourceLocation RED_LAYER = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "last_stand_red");
    private static final ResourceLocation LINE_LAYER = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "last_stand_line");
    private static final Component LINE = Component.translatable("headspace.omori.story.stranger.duel.have_you");
    /** Ticks its line stays up. */
    private static final int LINE_FOR = 44;
    /** The faces its portrait changes between as everything shakes (LastStandClient#face), every 2 ticks. */
    private static final int[] FACES = {1, 2, 0, 1, 2, 2, 0, 1, 1, 2, 0, 2};

    /** STRANGER (its entity), and when (the world's tick) its attack, its look up and its cutscene began (-1: not). */
    private static int stranger = -1;
    private static long attackAt = -1, lookAt = -1, cutAt = -1;
    private static Vec3 center = Vec3.ZERO, crack = Vec3.ZERO, min = Vec3.ZERO, max = Vec3.ZERO;
    private static int[] players = {};
    /** This client's player is in the cutscene. */
    private static boolean mine;
    /** Where it looked as the cutscene began; its camera mode before (null: not changed). */
    private static float yaw0, pitch0;
    private static boolean turned;
    @Nullable
    private static CameraType before;
    private static boolean felled, up;
    private static int typed;
    private static boolean shaking;

    static {
        StrangerLastPayload.clientHandler = LastStandClient::receive;
    }

    private LastStandClient() {
    }

    // ---------------------------------------------------------------- where it is

    public static int stranger() {
        return stranger;
    }

    public static Vec3 center() {
        return center;
    }

    public static Vec3 crack() {
        return crack;
    }

    public static Vec3 min() {
        return min;
    }

    public static Vec3 max() {
        return max;
    }

    public static int[] players() {
        return players;
    }

    /** The world's tick its attack began at (-1: none): the seed of what it throws about. */
    public static long attackAt() {
        return attackAt;
    }

    /** Ticks since its attack began (-1: none). */
    public static float attackAge(float partial) {
        return age(attackAt, partial);
    }

    /** Ticks since its cutscene began (-1: none). */
    public static float cutAge(float partial) {
        return age(cutAt, partial);
    }

    private static float age(long since, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (since < 0 || mc.level == null) {
            return -1;
        }
        return Math.max(0, mc.level.getGameTime() - since + partial);
    }

    /** Whether this client's player is held in its cutscene now. */
    public static boolean locked() {
        float t = cutAge(0);
        return mine && t >= 0 && t < StrangerLastStand.CUTSCENE;
    }

    /** OMORI's face in its portrait now: 0 AFRAID, 1 SUNNY's AFRAID, 2 SUNNY's STRESSED OUT, -1 as ever. */
    public static int face() {
        float t = cutAge(0);
        if (!mine || t < StrangerLastStand.AFRAID || t >= StrangerLastStand.CUTSCENE) {
            return -1;
        }
        if (t < StrangerLastStand.SHAKES) {
            return 0;
        }
        return FACES[(int) ((t - StrangerLastStand.SHAKES) / 2) % FACES.length];
    }

    // ---------------------------------------------------------------- told

    private static void receive(StrangerLastPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (p.kind() == StrangerLastPayload.END) {
            over();
            return;
        }
        if (p.kind() == StrangerLastPayload.ATTACK) {
            over();
        }
        stranger = p.stranger();
        center = p.center();
        crack = p.crack();
        min = p.min();
        max = p.max();
        switch (p.kind()) {
            case StrangerLastPayload.ATTACK -> attackAt = p.at();
            case StrangerLastPayload.LOOK -> {
                lookAt = p.at();
                typed = 0;
                StrangerDuelClient.lastLooks(p.stranger(), p.other());
            }
            case StrangerLastPayload.CUTSCENE -> {
                cutAt = p.at();
                players = p.players();
                mine = false;
                felled = up = turned = false;
                for (int id : players) {
                    mine |= mc.player != null && id == mc.player.getId();
                }
                if (mine && mc.screen != null && !(mc.screen instanceof ChatScreen) && !(mc.screen instanceof PauseScreen)) {
                    mc.setScreen(null);
                }
            }
            default -> {
            }
        }
    }

    private static void over() {
        Minecraft mc = Minecraft.getInstance();
        if (stranger >= 0) {
            StrangerDuelClient.lastOver(stranger, players);
            com.omori.omorimod.client.stranger.LashRenderer.clear(stranger);
        }
        stranger = -1;
        attackAt = lookAt = cutAt = -1;
        players = new int[0];
        mine = felled = up = turned = false;
        ownView(mc, false);
        com.omori.omorimod.client.stranger.LastStandRenderer.clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        over();
    }

    // ---------------------------------------------------------------- each tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (locked()) {
            // (Nothing to it now: no inventory, no hotbar.)
            while (mc.options.keyInventory.consumeClick()) {
            }
            for (var key : mc.options.keyHotbarSlots) {
                while (key.consumeClick()) {
                }
            }
            while (mc.options.keyDrop.consumeClick()) {
            }
        }
        float t = cutAge(0);
        if (t >= StrangerLastStand.KNEEL && !felled) {
            felled = true;
            for (int id : players) {
                StrangerDuelClient.felled(id);
            }
        }
        if (t >= StrangerLastStand.UP && !up) {
            up = true;
            for (int id : players) {
                StrangerDuelClient.gotUp(id);
            }
        }
        float a = attackAge(0);
        if (a >= StrangerLastStand.THIRD && a < StrangerLastStand.ENDS && (int) (a - StrangerLastStand.THIRD) % 9 == 0
                && mc.player.position().distanceTo(center) < 34) {
            float on = (a - StrangerLastStand.THIRD) / (StrangerLastStand.ENDS - StrangerLastStand.THIRD);
            CameraShake.shake(620, 80, 1.4F + 1.1F * on, true);
        }
    }

    // ---------------------------------------------------------------- the camera

    /** Its cutscene's eyes: turned up to the crack, down on its knees, then back toward STRANGER. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float t = cutAge(partial);
        if (me == null || !mine || t < 0 || t >= StrangerLastStand.CUTSCENE || mc.getCameraEntity() != me) {
            ownView(mc, false);
            return;
        }
        ownView(mc, true);
        if (!turned) {
            turned = true;
            yaw0 = me.getYRot();
            pitch0 = me.getXRot();
        }
        float eye = me.getEyeHeight() - 0.38F * kneeling(t);
        float thud = (t - StrangerLastStand.KNEEL - 9) / 7;
        if (thud > 0 && thud < 1) {
            eye -= 0.09F * Mth.sin(Mth.PI * thud);
        }
        CameraAccessor camera = (CameraAccessor) mc.gameRenderer.getMainCamera();
        camera.omori$setEyeHeight(eye);
        camera.omori$setEyeHeightOld(eye);

        Vec3 from = me.getPosition(partial).add(0, eye, 0);
        float[] up = looks(crack.subtract(from));
        float k = FollowUpMotion.ease(t / 24F);
        float yaw = yaw0 + Mth.wrapDegrees(up[0] - yaw0) * k, pitch = Mth.lerp(k, pitch0, up[1]);
        // (At the end, back down to STRANGER.)
        float back = FollowUpMotion.ease((t - StrangerLastStand.UP) / 18F);
        if (back > 0) {
            float[] down = looks(center.add(0, 0.6, 0).subtract(me.getPosition(partial).add(0, me.getEyeHeight(), 0)));
            yaw += Mth.wrapDegrees(down[0] - yaw) * back;
            pitch = Mth.lerp(back, pitch, down[1]);
        }
        // (The light on it: trembling.)
        float shake = FollowUpMotion.ease((t - StrangerLastStand.LIGHT - 8) / 10F) * (1 - FollowUpMotion.ease((t - StrangerLastStand.FADE) / 12F));
        yaw += 0.45F * shake * Mth.sin(t * 2.1F);
        pitch += 0.4F * shake * Mth.sin(t * 2.7F + 1);
        pitch = Mth.clamp(pitch, -89, 89);
        me.setYRot(yaw);
        me.setXRot(pitch);
        me.yRotO = yaw;
        me.xRotO = pitch;
        me.yHeadRot = me.yHeadRotO = yaw;
        me.yBodyRot = me.yBodyRotO = yaw;
    }

    /** How far down on its knees it is (0 to 1). */
    private static float kneeling(float t) {
        return FollowUpMotion.ease((t - StrangerLastStand.KNEEL) / 9F) * (1 - FollowUpMotion.ease((t - StrangerLastStand.UP) / 16F));
    }

    /** The game's yaw and pitch looking along {@code way}. */
    private static float[] looks(Vec3 way) {
        return new float[]{(float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)))};
    }

    /** Seen from its own eyes (not third person) while the cutscene holds it. */
    private static void ownView(Minecraft mc, boolean on) {
        if (on && before == null && mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        } else if (!on && before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
    }

    // ---------------------------------------------------------------- its keys and hands

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (locked()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (locked()) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- the screen

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, RED_LAYER, LastStandClient::renderRed);
        event.registerAboveAll(LINE_LAYER, LastStandClient::renderLine);
    }

    /** How red its light makes everything (0 to 1). */
    private static float red(float t) {
        return mine && t >= 0 ? FollowUpMotion.ease((t - StrangerLastStand.LIGHT - 8) / 10F) * (1 - FollowUpMotion.ease((t - StrangerLastStand.FADE) / 16F)) : 0;
    }

    private static void renderRed(GuiGraphics graphics, DeltaTracker delta) {
        float t = cutAge(delta.getGameTimeDeltaPartialTick(false));
        float red = red(t);
        if (red <= 0.01F) {
            return;
        }
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float beat = 1 + 0.12F * Mth.sin(t * 0.55F);
        graphics.fill(0, 0, w, h, (int) (52 * red * beat) << 24 | 0xE00410);
        // (Heavier at the edges.)
        int edge = h / 4;
        graphics.fillGradient(0, 0, w, edge, (int) (110 * red) << 24 | 0x8A0008, 0x008A0008);
        graphics.fillGradient(0, h - edge, w, h, 0x008A0008, (int) (110 * red) << 24 | 0x8A0008);
    }

    private static void renderLine(GuiGraphics graphics, DeltaTracker delta) {
        float since = age(lookAt, delta.getGameTimeDeltaPartialTick(false));
        if (since < 0 || since >= LINE_FOR || Minecraft.getInstance().options.hideGui) {
            return;
        }
        int length = LINE.getString().length();
        int now = Math.min(length, Math.max(typed, (int) ((since - 2) * 0.8F)));
        if (now > typed && now % 2 == 0) {
            OmoriMessageBox.letterSound();
        }
        typed = Math.max(typed, now);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);
        OmoriMessageBox.toBox(graphics, true);
        OmoriMessageBox.draw(graphics, Component.literal("STRANGER"), LINE, typed, Math.min(1, Math.min(since / 4F, (LINE_FOR - since) / 4F)));
        pose.popPose();
    }

    /** How far the HUD is thrown about now (screen pixels of the GUI). */
    private static float shake() {
        float t = cutAge(0);
        if (!mine || t < StrangerLastStand.AFRAID || t >= StrangerLastStand.FLICKER + 76) {
            return 0;
        }
        if (t < StrangerLastStand.SHAKES) {
            return 1.2F;
        }
        if (t < StrangerLastStand.FLICKER) {
            return 1.5F + 4 * (t - StrangerLastStand.SHAKES) / (StrangerLastStand.FLICKER - StrangerLastStand.SHAKES);
        }
        return 3.5F * (1 - Mth.clamp((t - StrangerLastStand.FLICKER - 50) / 26F, 0, 1));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGuiPre(RenderGuiEvent.Pre event) {
        float much = shake();
        shaking = much > 0;
        if (shaking) {
            // (A new jolt every 30 ms or so, not a smooth sway.)
            long beat = net.minecraft.Util.getMillis() / 30;
            float x = much * ((beat * 7919 % 101) / 50F - 1), y = much * ((beat * 6007 % 103) / 51F - 1);
            PoseStack pose = event.getGuiGraphics().pose();
            pose.pushPose();
            pose.translate(x, y, 0);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGuiPost(RenderGuiEvent.Post event) {
        if (shaking) {
            shaking = false;
            event.getGuiGraphics().pose().popPose();
        }
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: how hard the HUD is shaken now; the red over the screen. */
    public static float[] screenForTests() {
        return new float[]{shake(), red(cutAge(0))};
    }
}
