package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.ForestStoryClient;
import com.omori.omorimod.client.Freeze;
import com.omori.omorimod.client.KeyRenderer;
import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.hangman.KeyEntity;
import com.omori.omorimod.headspace.StrangerHung;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * STRANGER hung in the CHURCH OF SOMETHING ({@link HungStranger}), talked to, as this client sees it (the user, 2027-01-01;
 * headspace/StrangerHung): the right click that talks to it, taken from the platform far below it (the mod's mouse beside
 * the crosshair, until it has said all it had to); the camera drawn in on it as it speaks (client/ChurchScenes), its head
 * lifted to whoever looks, its eye lit; and the KEY it was hiding, that comes out of its chest, falls, bounces towards
 * OMORI and stands there, with a light of its own as all of this, until it is picked up.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HungTalk {

    private static final ResourceLocation MOUSE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/gui/mouse.png");
    private static final int MOUSE_W = 11, MOUSE_H = 15;
    /** What is looked at to talk to it: it, and what holds it (blocks about its neck). */
    private static final AABB ABOUT = new AABB(-2.4, -2.4, -0.9, 2.4, 1.4, 1.6);

    /** Its face, from its neck. */
    private static final Vec3 FACE = new Vec3(0, 0.12, 0.25);
    /**
     * Before it as it speaks: how much of what is there is seen from top to bottom (blocks), a little less the longer it
     * speaks; how far under its face the middle of that is (the box of what it says is at the bottom); how far round to
     * the side of whoever looks the camera stays, and how far under it, from least to most (radians).
     */
    private static final double SEEN = 3.9, NEARER = 3.2, UNDER = 0.5, ROUND = 0.6, LEAST = 0.2, MOST = 0.62;
    /** How far before OMORI's eyes the camera leaves them, and comes back to them (from in them its own head is seen from inside). */
    private static final double OFF_EYES = 0.35;

    private HungTalk() {
    }

    // ---------------------------------------------------------------- talked to

    private static int ticks, askedAt = -100;

    /** Whether this client's player's right click would talk to it: near, looking at it, nothing nearer to be used. */
    public static boolean aimed() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || player.isSpectator() || !HungStranger.there() || !StrangerHung.near(player)
                || mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        return ABOUT.move(StrangerHung.neck()).clip(eye, eye.add(player.getViewVector(1).scale(StrangerHung.NEAR + 3))).isPresent();
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isUseItem() && aimed()) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (ticks - askedAt > 10) {
                askedAt = ticks;
                PacketDistributor.sendToServer(new SceneActionPayload(SceneActionPayload.Action.STRANGER_TALK));
            }
        }
    }

    /** The sign that it can be talked to: how much of it is there (0 to 1). */
    private static float sign, signWas;

    /** For tests: whether the sign is up. */
    public static boolean signForTests() {
        return sign > 0.5F;
    }


    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stranger_talk"), HungTalk::renderSign);
    }

    private static void renderSign(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        float in = Mth.lerp(delta.getGameTimeDeltaPartialTick(false), signWas, sign);
        if (in < 0.02F || mc.options.hideGui || mc.screen != null) {
            return;
        }
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(graphics.guiWidth() / 2F + 14, graphics.guiHeight() / 2F - 8 + 3 * (1 - in), 0);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, in);
        graphics.blit(MOUSE, 0, 0, MOUSE_W + 1, 0, MOUSE_W, MOUSE_H, MOUSE_W * 2 + 1, MOUSE_H);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        pose.popPose();
    }

    // ---------------------------------------------------------------- its head, its eye

    private static float from, to;
    private static long since, ms = 1;

    /** How roused it is now (0: left alone, 1: speaking to someone): {@link HungPose}. */
    static float roused() {
        return Mth.lerp(HungPose.smooth((Freeze.now() - since) / (float) ms), from, to);
    }

    /** So roused over so many of OMORI's frames. */
    public static void rouse(float much, int frames) {
        from = roused();
        to = much;
        since = Freeze.now();
        ms = millis(frames);
        Minecraft mc = Minecraft.getInstance();
        if (much > from && mc.level != null) {
            // (Its neck, wet.)
            Vec3 at = StrangerHung.neck();
            mc.level.playLocalSound(at.x, at.y, at.z, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.AMBIENT, 1.6F, 0.5F, false);
        }
    }

    private static long millis(int frames) {
        return Math.max(1, (long) (frames * 1000 / 60F / SceneScreen.speed));
    }

    // ---------------------------------------------------------------- the camera

    public static Vec3 face() {
        return StrangerHung.neck().add(FACE);
    }

    /** Its scene on: whoever talks to it from its ladder stays where they are on it. */
    private static boolean talking;

    /** Before its face, on the side whoever looks is on, a little under it: as far as so much is seen there, whatever their field of view. */
    private static Vec3 before(double seen) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 way = mc.player.getEyePosition().subtract(face());
        double round = Mth.clamp(Math.atan2(way.x, Math.max(0.1, way.z)), -ROUND, ROUND), under = Mth.clamp(Math.atan2(-way.y, Math.hypot(way.x, way.z)), LEAST, MOST);
        double far = seen / 2 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        return face().add(far * Math.sin(round) * Math.cos(under), -far * Math.sin(under), far * Math.cos(round) * Math.cos(under));
    }

    /** OMORI's own eyes, or a hair before them. */
    private static Vec3 eyes() {
        LocalPlayer player = Minecraft.getInstance().player;
        Vec3 eye = player.getEyePosition();
        return eye.add(face().subtract(eye).normalize().scale(OFF_EYES));
    }

    /** The camera to it from wherever it is, over so many of OMORI's frames (OMORI itself looking up at it). */
    public static void closer(int frames) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        talking = true;
        Vec3 was = ForestStoryClient.cameraNow(), eye = player.getEyePosition(), look = player.getLookAngle();
        ForestStoryClient.focus(face(), Math.max(1, frames / 2));
        ForestStoryClient.cinematic(was != null ? was : eye.add(look.scale(OFF_EYES)), null, before(SEEN),
                was != null ? ForestStoryClient.looksNow() : eye.add(look.scale(eye.distanceTo(face()))), face().add(0, -UNDER, 0), frames * 1000L / 60);
    }

    /** On towards it, slowly, as it goes on speaking. */
    public static void nearer(int frames) {
        Vec3 was = ForestStoryClient.cameraNow();
        if (was != null && Minecraft.getInstance().player != null) {
            ForestStoryClient.cinematic(was, null, before(NEARER), ForestStoryClient.looksNow(), face().add(0, -UNDER * NEARER / SEEN, 0), frames * 1000L / 60);
        }
    }

    /** Back to OMORI's eyes, that look up at it. */
    public static void back(int frames) {
        Vec3 was = ForestStoryClient.cameraNow();
        if (was != null && Minecraft.getInstance().player != null) {
            ForestStoryClient.cinematic(was, null, eyes(), ForestStoryClient.looksNow(), face(), frames * 1000L / 60);
        }
    }

    /** Back to them as the KEY falls, on it all the way. */
    public static void down(int frames) {
        back(frames);
        ForestStoryClient.watch(HungTalk::key, 20);
    }

    // ---------------------------------------------------------------- the KEY it was hiding

    /** Since when it comes out (Freeze's clock; 0: there is none); the last of its sounds played. */
    private static long began;
    private static int heard;

    /** So long coming out of its chest (s); falling faster and faster (blocks a second, each second); then, each bounce: how high, and how far it goes on meanwhile (of all its way). */
    private static final double OUT = 0.9, FALLS = 20;
    private static final double[][] BOUNCES = {{1.15, 0.56}, {0.26, 0.24}, {0.05, 0.08}};
    /** How far towards OMORI it has got as it first touches the floor (of all its way), how many times it turns over till then, how big it is as it comes out. */
    private static final double FIRST = 0.12, TURNS = 2;
    private static final float SMALL = 0.34F;

    /** Out of its chest, at that moment, and its way out of it. */
    private static Vec3 chest(double out) {
        Vector3f at = HungStranger.chest((float) out);
        return new Vec3(at.x, at.y, at.z);
    }

    /** It comes out (the scene's). */
    public static void drop() {
        began = Freeze.now();
        heard = 0;
        let = null;
    }

    /** Where it was let go of, once it was. */
    @javax.annotation.Nullable
    private static Vec3 let;

    private static double seconds() {
        return (Freeze.now() - began) * SceneScreen.speed / 1000.0;
    }

    private static double falls() {
        return Math.sqrt(2 * Math.max(0.1, letGo().y - StrangerHung.key().y) / FALLS);
    }

    private static Vec3 letGo() {
        if (let == null) {
            let = chest(1);
        }
        return let;
    }

    private static double lasts(double high) {
        return 2 * Math.sqrt(2 * high / FALLS);
    }

    /** Let go of: falling. */
    public static boolean falling() {
        return began != 0 && seconds() >= OUT;
    }

    /** On the floor the first time. */
    public static boolean landed() {
        return began != 0 && seconds() >= OUT + falls();
    }

    /** Come to rest. */
    public static boolean still() {
        double all = OUT + falls();
        for (double[] bounce : BOUNCES) {
            all += lasts(bounce[0]);
        }
        return began != 0 && seconds() >= all;
    }

    /** Where it is now: the middle of its foot; its turn over (radians), how big it is. */
    private record Way(Vec3 at, double turn, float size) {
    }

    private static Way way() {
        double t = seconds();
        if (t < OUT) {
            float k = HungPose.smooth((float) (t / OUT));
            return new Way(chest(k).add(0, -0.5 * SMALL * k, 0), 0, SMALL * (0.25F + 0.75F * k));
        }
        Vec3 start = letGo().add(0, -0.5 * SMALL, 0), end = StrangerHung.key();
        double fell = t - OUT, all = falls();
        if (fell < all) {
            double k = fell / all;
            return new Way(new Vec3(Mth.lerp(k * FIRST, start.x, end.x), Math.max(end.y, start.y - FALLS * fell * fell / 2), Mth.lerp(k * FIRST, start.z, end.z)),
                    TURNS * 2 * Math.PI * k, (float) Mth.lerp(Math.min(1, k * 1.6), SMALL, 1));
        }
        double gone = FIRST, since = fell - all;
        for (int i = 0; i < BOUNCES.length; i++) {
            double lasts = lasts(BOUNCES[i][0]), k = since / lasts;
            if (k < 1) {
                double at = gone + BOUNCES[i][1] * k;
                return new Way(new Vec3(Mth.lerp(at, start.x, end.x), end.y + 4 * BOUNCES[i][0] * k * (1 - k), Mth.lerp(at, start.z, end.z)),
                        i == 0 ? 2 * Math.PI * HungPose.smooth((float) k) : i == 1 ? 0.35 * Math.sin(Math.PI * k) : -0.1 * Math.sin(Math.PI * k), 1);
            }
            since -= lasts;
            gone += BOUNCES[i][1];
        }
        return new Way(end, 0, 1);
    }

    /** Its middle now (what the camera is on). */
    private static Vec3 key() {
        Way way = way();
        return way.at.add(0, 0.5 * way.size, 0);
    }

    /** What is heard of it: wet as it comes out, ringing on the floor. */
    private static void hear() {
        double[] at = new double[BOUNCES.length + 1];
        at[1] = OUT + falls();
        for (int i = 2; i < at.length; i++) {
            at[i] = at[i - 1] + lasts(BOUNCES[i - 2][0]);
        }
        while (heard < at.length && seconds() >= at[heard]) {
            SoundEvent sound = heard == 0 ? ModSounds.BASIL_GLOOP.get() : heard == 1 ? ModSounds.WHITE_SPACE_KNIFE_DROP.get() : SoundEvents.CHAIN_HIT;
            Vec3 from = heard == 0 ? StrangerHung.neck() : key();
            Minecraft.getInstance().level.playLocalSound(from.x, from.y, from.z, sound, SoundSource.NEUTRAL, heard == 0 ? 2 : heard == 1 ? 1 : 1.2F - 0.3F * heard,
                    heard == 0 ? 0.8F : heard == 1 ? 1.45F : 1.5F + 0.15F * heard, false);
            heard++;
        }
    }

    /** ...in the world, with a light of its own: falling; or what lies there for this player ({@code to}: blocks from its neck at rest, seen). */
    static void draw(MultiBufferSource.BufferSource buffers, Matrix4f to, Vec3 camera) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 neck = StrangerHung.neck();
        PoseStack pose = new PoseStack();
        pose.mulPose(to);
        if (began != 0) {
            Way way = way();
            Vec3 from = way.at.subtract(neck);
            pose.pushPose();
            pose.translate(from.x, from.y, from.z);
            pose.scale(way.size, way.size, way.size);
            KeyRenderer.bright(StrangerHung.LETTER, false, camera.subtract(way.at), (float) way.turn, pose, buffers);
            pose.popPose();
            drips(buffers, to, neck);
            return;
        }
        for (KeyEntity key : mc.level.getEntitiesOfClass(KeyEntity.class, new AABB(StrangerHung.key(), StrangerHung.key()).inflate(0.5), HungTalk::draws)) {
            Vec3 from = key.position().subtract(neck);
            pose.pushPose();
            pose.translate(from.x, from.y, from.z);
            KeyRenderer.bright(key.letter(), mc.player.isCreative() && com.omori.omorimod.hangman.Hangman.get(mc.player).has(key.letter()), camera.subtract(key.position()), 0, pose, buffers);
            pose.popPose();
        }
    }

    /** What comes out with it and falls with it: its blood, a few drops after it. */
    private static void drips(MultiBufferSource.BufferSource buffers, Matrix4f to, Vec3 neck) {
        double t = seconds() - OUT * 0.55;
        Vec3 from = chest(0.6);
        VertexConsumer out = buffers.getBuffer(com.omori.omorimod.client.BrightTypes.solid());
        for (int i = 0; i < 9; i++) {
            double fell = t - 0.05 * i - 0.1 * HungBody.hash(i, 3);
            double y = from.y - 0.3 * Math.max(0, fell) - FALLS * fell * fell / 2;
            if (fell < 0 || y < StrangerHung.key().y) {
                continue;
            }
            float half = 0.02F + 0.022F * HungBody.hash(i, 7);
            double x = from.x + (HungBody.hash(i, 11) - 0.5) * 0.5 * (0.3 + fell), z = from.z + (HungBody.hash(i, 13) - 0.3) * 0.4 * (0.3 + fell);
            HungBlood.box(out, to, (float) (x - neck.x), (float) (y - neck.y), (float) (z - neck.z), half, half * (2 + (float) Math.min(4, fell * 5)), HungBody.BLACK);
        }
    }

    /** For tests: where the KEY it lets fall is (its middle), or null: none falling. */
    @javax.annotation.Nullable
    public static Vec3 keyForTests() {
        return began == 0 ? null : key();
    }

    /** For tests: how roused it is. */
    public static float rousedForTests() {
        return roused();
    }

    /** Whether that KEY is drawn here, not as the others are (KeyRenderer): one that it let fall, seen by this player. */
    public static boolean draws(KeyEntity key) {
        return StrangerHung.its(key) && KeyEntity.clientSees.test(key);
    }

    // ---------------------------------------------------------------- going on

    /** Its scene over, or cut short. */
    public static void over() {
        if (to != 0) {
            rouse(0, 50);
        }
        began = 0;
        talking = false;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ticks++;
        signWas = sign;
        sign = Mth.approach(sign, !StrangerHung.client && aimed() ? 1 : 0, 0.2F);
        LocalPlayer player = Minecraft.getInstance().player;
        if (talking && player != null && player.onClimbable()) {
            player.setDeltaMovement(Vec3.ZERO);
        }
        if (began != 0 && Minecraft.getInstance().level != null) {
            hear();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        StrangerHung.client = false;
        began = 0;
        from = to = 0;
        talking = false;
    }
}
