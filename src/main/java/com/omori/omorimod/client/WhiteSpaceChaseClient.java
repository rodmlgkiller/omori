package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.network.WhiteSpaceChasePayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.WhiteSpaceChase;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * WHITE SPACE's chase (whitespace/WhiteSpaceChase, WhiteSpaceChasePayload) as everyone there sees it. Cut to at once, as
 * BASIL's photo falling cuts OMORI to WHITE SPACE in OMORI (map 98's OLD SHOE): OMORI's arrival cut short, the music
 * gone, SE_horror and mini_sme_move at pitch 150, BLACK SPACE's photo a moment over black, noisy and glitching, then
 * black. Then OMORI's face, close, looking straight ahead, a second; the camera draws back and up beside it and whoever
 * came after it is there in the distance (its own head had hidden them), the door they came out of open behind them,
 * while OMORI turns round to them (its face past the camera), its head first, its knife out, ready to fight (its knees
 * and elbows bending as BentLimbs draws them); held, over. Whoever came looks at OMORI all along. Nothing of the HUD, no
 * names or health bars, nobody moving or using anything meanwhile; whoever comes in meanwhile sees it from where it has
 * got to.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class WhiteSpaceChaseClient {

    private static final ResourceLocation PHOTO = OmoriSprites.rl("textures/whitespace/chase_photo.png");
    private static final int PHOTO_W = 361, PHOTO_H = 437;
    /** OMORI's eyes: this high (blocks); the camera this far before them at first. */
    private static final double HEAD = 1.64, CLOSE = 0.85;
    /** OMORI turning round (from, ticks), its knife coming out (from, ticks). */
    private static final int TURN_FROM = WhiteSpaceChase.FACE + 10, TURN_TICKS = 40, READY_FROM = WhiteSpaceChase.FACE + 16,
            READY_TICKS = 30;

    @Nullable
    private static WhiteSpaceChasePayload chase;
    @Nullable
    private static Marker camera;
    /** Who was drawn turned (and lowered) this frame: put back after. */
    private static final Set<Integer> TURNED = new HashSet<>();
    /** Stand-ins drawn here for whoever came after OMORI that no client has (/whitespace chase's): their entity ids. */
    private static final Set<Integer> STAND_INS = new HashSet<>();

    static {
        WhiteSpaceChasePayload.clientHandler = WhiteSpaceChaseClient::received;
    }

    private WhiteSpaceChaseClient() {
    }

    /** (Loads the class, so its handler is set.) */
    public static void init0() {
    }

    private static void received(WhiteSpaceChasePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.start() < 0) {
            if (chase != null && chase.omori() == payload.omori()) {
                stop(false);
            }
            return;
        }
        boolean fresh = chase == null || chase.start() != payload.start() || chase.omori() != payload.omori();
        if (fresh) {
            removeStandIns();
        }
        chase = payload;
        standIns(payload);
        if (!fresh || mc.level == null) {
            return;
        }
        float t = time(0);
        if (t >= WhiteSpaceChase.END) {
            chase = null;
            return;
        }
        // Cut short: OMORI's arrival, the music.
        if (mc.screen instanceof WhiteSpaceIntroScreen) {
            mc.setScreen(null);
        }
        mc.getMusicManager().stopPlaying();
        if (t < WhiteSpaceChase.FLASH) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.WHITE_SPACE_CHASE_CUT.get(), 1.5F, 1));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.WHITE_SPACE_CHASE_GLITCH.get(), 1.5F, 0.9F));
        }
        camera = new Marker(EntityType.MARKER, mc.level);
        place(0);
        CameraFix.cameraOn(camera);
    }

    /** Ticks since it was cut to (with {@code partialTick}), or -1. */
    private static float time(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        return chase == null || mc.level == null ? -1 : (mc.level.getGameTime() - chase.start()) + partialTick;
    }

    /** Whether it is being played now (WhiteSpaceClient: no music meanwhile). */
    public static boolean running() {
        float t = time(0);
        return t >= 0 && t < WhiteSpaceChase.END && WhiteSpaceClient.inWhiteSpace();
    }

    /** Whether {@code entity} is in it now: the OMORI chased, or someone after it. */
    public static boolean involved(Entity entity) {
        return chase != null && running() && (entity.getId() == chase.omori() || chase.chasers().contains(entity.getId()));
    }

    /** Whether {@code entity} is the OMORI chased with its knife out now (ItemInHandLayerMixin: its knife in its hand). */
    public static boolean knifeOut(Entity entity) {
        return chase != null && running() && entity.getId() == chase.omori() && ready(time(1)) > 0;
    }

    /** Over (or cut off): the camera back in the player's own eyes; OMORI's own, turned round to whoever came. */
    private static void stop(boolean ended) {
        Minecraft mc = Minecraft.getInstance();
        if (camera != null && mc.player != null) {
            if (ended && chase != null && mc.player.getId() == chase.omori()) {
                // (As the server will have it too.)
                float yaw = chase.yaw() + 180;
                mc.player.setYRot(yaw);
                mc.player.yRotO = yaw;
                mc.player.setYHeadRot(yaw);
                mc.player.setXRot(0);
                mc.player.xRotO = 0;
            }
            CameraFix.cameraOn(mc.player);
        }
        camera = null;
        chase = null;
        removeStandIns();
    }

    /** Whoever came that isn't really there (/whitespace chase's): a stand-in where they stand, under their id. */
    private static void standIns(WhiteSpaceChasePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        for (WhiteSpaceChasePayload.StandIn s : payload.standIns()) {
            if (mc.level.getEntity(s.id()) != null) {
                continue;
            }
            net.minecraft.client.player.RemotePlayer standIn = new net.minecraft.client.player.RemotePlayer(mc.level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(("stand-in:" + s.name()).getBytes(java.nio.charset.StandardCharsets.UTF_8)), s.name()));
            standIn.setId(s.id());
            standIn.moveTo(s.at().x, s.at().y, s.at().z, s.yaw(), 0);
            standIn.setYHeadRot(s.yaw());
            standIn.yBodyRot = standIn.yBodyRotO = s.yaw();
            mc.level.addEntity(standIn);
            STAND_INS.add(s.id());
        }
    }

    private static void removeStandIns() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (int id : STAND_INS) {
                mc.level.removeEntity(id, Entity.RemovalReason.DISCARDED);
            }
        }
        STAND_INS.clear();
    }

    private static float ease(float t) {
        return OmoriDefeat.smoother(t);
    }

    /** How far OMORI has turned round (0 to 1) at {@code t}. */
    private static float turn(float t) {
        return ease((t - TURN_FROM) / TURN_TICKS);
    }

    /** How far its knife is out, ready (0 to 1) at {@code t}. */
    private static float ready(float t) {
        return ease((t - READY_FROM) / READY_TICKS);
    }

    /** Its legs ready ({@code k}): right thigh, right knee, left thigh, left knee (as DefeatClient.legs): its left foot forward. */
    private static float[] legs(float k) {
        return new float[]{0.3F * k, 0.45F * k, -0.4F * k, 0.55F * k};
    }

    private static Vec3 ahead(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    private static float yawTo(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
    }

    /**
     * The camera at {@code partialTick}: before OMORI's face at its eyes' height, looking at it (whoever came right behind
     * its head, hidden); then drawing back, up and to its left (its right, once it has turned round to them), looking past
     * it, far behind it (whoever came there); held.
     */
    private static void place(float partialTick) {
        if (camera == null || chase == null) {
            return;
        }
        float t = time(partialTick);
        Vec3 at = chase.at(), ahead = ahead(chase.yaw()), side = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 head = at.add(0, HEAD, 0);
        Vec3 near = head.add(ahead.scale(CLOSE)), far = at.add(ahead.scale(2.6)).add(side.scale(-1.5)).add(0, 2.25, 0);
        Vec3 past = at.subtract(ahead.scale(9)).add(0, 1, 0);
        float back = ease((t - WhiteSpaceChase.FACE) / (WhiteSpaceChase.TURNED - WhiteSpaceChase.FACE));
        float look = ease((t - WhiteSpaceChase.FACE - 6) / (WhiteSpaceChase.TURNED - WhiteSpaceChase.FACE - 6));
        Vec3 from = near.lerp(far, back), to = head.lerp(past, look), d = to.subtract(from);
        float yaw = yawTo(from, to), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        camera.moveTo(from.x, from.y, from.z, yaw, pitch);
        camera.setOldPosAndRot();
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        if (camera != null) {
            place(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (chase != null && !running()) {
            stop(time(0) >= WhiteSpaceChase.END);
        }
    }

    // ---------------------------------------------------------------- OMORI and whoever came

    /** DefeatClient.pose: OMORI turning round, its knife out (what bends: BentLimbs); whoever came, looking at it. */
    @Nullable
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        if (chase == null || ageInTicks == 0) {
            return null;
        }
        float t = time(ageInTicks - entity.tickCount);
        if (entity.getId() != chase.omori()) {
            // Looking straight at OMORI.
            model.head.yRot = 0;
            model.head.xRot = 0;
            model.hat.copyFrom(model.head);
            return null;
        }
        float turn = turn(t), k = ready(t);
        // Its head straight ahead (its face to the camera), then first round.
        model.head.yRot = -0.7F * Mth.sin(Mth.PI * turn);
        model.head.xRot = 0.06F * k;
        if (k <= 0) {
            model.hat.copyFrom(model.head);
            return null;
        }
        float[] legs = legs(k);
        model.rightLeg.xRot = legs[0];
        model.leftLeg.xRot = legs[2];
        model.rightLeg.yRot = model.leftLeg.yRot = 0;
        model.rightLeg.zRot = 0.05F * k;
        model.leftLeg.zRot = -0.05F * k;
        DefeatClient.bend(model, 0.15F * k);
        // Its knife up before it, at them; its other hand up too, a guard.
        model.rightArm.xRot = Mth.lerp(k, model.rightArm.xRot, -1.3F);
        model.rightArm.yRot = Mth.lerp(k, model.rightArm.yRot, -0.15F);
        model.rightArm.zRot = Mth.lerp(k, model.rightArm.zRot, 0.05F);
        model.leftArm.xRot = Mth.lerp(k, model.leftArm.xRot, -0.95F);
        model.leftArm.yRot = Mth.lerp(k, model.leftArm.yRot, 0.45F);
        model.leftArm.zRot = Mth.lerp(k, model.leftArm.zRot, -0.05F);
        model.hat.copyFrom(model.head);
        model.rightLeg.visible = model.leftLeg.visible = model.rightArm.visible = model.leftArm.visible = false;
        if (model instanceof PlayerModel<?> player) {
            player.rightPants.visible = player.leftPants.visible = player.rightSleeve.visible = player.leftSleeve.visible = false;
        }
        return new float[]{legs[1], legs[3], -0.4F * k, -0.75F * k, 1};
    }

    /** Drawn facing the way it is in it: OMORI turning round to whoever came, whoever came at OMORI; OMORI ready, lower. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (event.isCanceled() || !involved(entity) || DefeatClient.of(entity) != null) {
            return;
        }
        float partial = event.getPartialTick(), t = time(partial);
        boolean omori = entity.getId() == chase.omori();
        float yaw = omori ? chase.yaw() - 180 * turn(t) : yawTo(entity.getPosition(partial), chase.at());
        float body = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // (The renderer turns it by its own body's yaw after this.)
        pose.mulPose(Axis.YP.rotationDegrees(body - yaw));
        if (omori) {
            pose.translate(0, -DefeatClient.drop(legs(ready(t))), 0);
        }
        TURNED.add(entity.getId());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (TURNED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (running()) {
            event.setCanRender(TriState.FALSE);
        }
    }

    // ---------------------------------------------------------------- the screen, the player's hands

    /** Nothing of the HUD meanwhile. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (running()) {
            event.setCanceled(true);
        }
    }

    /** The cut: BLACK SPACE's photo a moment over black (noisy, glitching), then black. */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (!running()) {
            return;
        }
        float t = time(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (t >= WhiteSpaceChase.BLACK) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, 0xFF000000);
        if (t < WhiteSpaceChase.FLASH) {
            flash(g, w, h);
        }
    }

    /** OMORI's 640 x 480 screen as big as fits: the photo at (128, 20), as there; its rows slipping now and then; specks all over. */
    private static void flash(GuiGraphics g, int w, int h) {
        float scale = Math.min(w / 640F, h / 480F);
        float x0 = (w - 640 * scale) / 2 + 128 * scale, y0 = (h - 480 * scale) / 2 + 20 * scale;
        // (A new glitch every other frame or so.)
        RandomSource random = RandomSource.create(Util.getMillis() / 33);
        RenderSystem.enableBlend();
        int slices = 24;
        for (int i = 0; i < slices; i++) {
            int v0 = PHOTO_H * i / slices, v1 = PHOTO_H * (i + 1) / slices;
            float shift = random.nextFloat() < 0.35F ? (random.nextFloat() - 0.5F) * 60 : 0;
            g.pose().pushPose();
            g.pose().translate(x0 + shift * scale, y0 + v0 * scale, 0);
            g.pose().scale(scale, scale, 1);
            g.blit(PHOTO, 0, 0, 0, v0, PHOTO_W, v1 - v0, PHOTO_W, PHOTO_H);
            g.pose().popPose();
        }
        for (int i = 0; i < 700; i++) {
            int x = random.nextInt(w), y = random.nextInt(h), grey = 60 + random.nextInt(196), alpha = 60 + random.nextInt(130);
            g.fill(x, y, x + 1 + random.nextInt(2), y + 1, alpha << 24 | grey << 16 | grey << 8 | grey);
        }
    }

    /** Nobody moves meanwhile. */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (running()) {
            net.minecraft.client.player.Input input = event.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        }
    }

    /** Nor hits or uses anything. */
    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (running()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** For tests: who came after OMORI (entity ids), as told. */
    public static java.util.List<Integer> chasersForTests() {
        return chase == null ? java.util.List.of() : chase.chasers();
    }

    /** For tests: the camera now (null: none of its own). */
    @Nullable
    public static Entity cameraForTests() {
        return camera;
    }
}
