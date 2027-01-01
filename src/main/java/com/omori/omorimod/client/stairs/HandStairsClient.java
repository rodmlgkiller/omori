package com.omori.omorimod.client.stairs;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.client.BrightTypes;
import com.omori.omorimod.client.FollowUpMotion;
import com.omori.omorimod.client.glitch.GlitchedKey;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.mixin.client.CameraAccessor;
import com.omori.omorimod.network.HandStairsPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stairs.HandStairs;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What comes after STRANGER (stairs/HandStairs) as this client sees and hears it: the KEY at the hall's far end, broken by
 * glitches (client/glitch/GlitchedKey) till it is had; then a light over the hall's end, as over the stairs OMORI goes up
 * out of the CHURCH OF SOMETHING, and the RED HANDS making a staircase up to it (client/stairs/StairHands); past it one of
 * BLACK SPACE's layers after another (client/stairs/StairLayer), white between them; and at its top white, and "Mari?" in
 * that white (client/ByYourSideScenes).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HandStairsClient {

    private static final ResourceLocation WHITE_LAYER = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "hand_stairs_white");
    /**
     * The light over the hall's end: how white OMORI's own is from its top down, every 20 of its rows (img/pictures/church_light_gradient:
     * white, each row of it all alike); and here, how tall those 20 are (blocks), and how far over the first stretch's top it begins.
     */
    private static final int[] LIGHT = {255, 255, 255, 255, 254, 252, 248, 240, 227, 206, 175, 134, 85, 40, 14, 3, 0};
    private static final float LIGHT_ROW = 2, LIGHT_TOP = 24, LIGHT_HALF = 24;

    /** The white between two layers (ms): OMORI's 45 frames coming, 30 held, 60 going; out of the hall's dark, 120 going. */
    private static final int WHITE_IN = 750, WHITE_HELD = 500, WHITE_OUT = 1000, FIRST_OUT = 2000;
    /**
     * At its top: 100 frames coming; come to where it leads, 80 held (under "Mari?"'s own white by then: client/ByYourSideScenes)
     * and 120 going. Never longer than so, wherever that is.
     */
    private static final int TOP_IN = 1667, TOP_HELD = 1333, TOP_OUT = 2000, TOP_GIVES_UP = 15000;
    /** Back down into the layer below: only once this many steps under this one's first. */
    private static final int BACK = 3;
    /** The light over the first stretch: whiter and whiter over its last so many steps, till there is nothing else. */
    private static final int DAZZLES = 11;

    /** The KEY had: it goes to pieces (ms); then, whatever is said of it over, a moment, and the hands begin: so many at first (whole treads), so many a second. */
    private static final int BURST = 950, THEN = 700, WAVE = 16;
    private static final float WAVE_PACE = 6.5F;
    /** The hands begin for whoever comes back with the KEY this near (blocks). */
    private static final double COMES_NEAR = 34;
    /** The KEY is seen from anywhere in the hall; heard, and the screen broken by it, this near (blocks). */
    private static final double HEARD = 26, BREAKS = 10;

    private static boolean known;
    /** When the KEY was had, seen here (-1: not); when the hands began to come (-1: not yet). */
    private static long hadAt = -1, beganAt = -1;
    private static float wave, light;
    /** The layer seen now (-1: neither on the stage's map nor on the staircase); the white between it and the next, since when (-1: none). */
    private static int shown = -1, before = -1;
    /** The game's time they came into it at. */
    private static long shownSince;
    private static long whiteSince = -1;
    private static int whiteIn, whiteOut;
    /** Up it: since when (-1: not), and since when they are where it leads. */
    private static long upSince = -1, thereSince = -1;
    /** Where this client's player is on it: the step (-1: not on it), and exactly how far along. */
    private static int step = -1;
    private static double along;
    private static long lastFrame;
    private static int lastMood = -1;
    /**
     * From one tread onto the next one goes up its whole block in a tick: their eyes follow over this many, as one's do on
     * stairs, and not as in a lift that jerks. Since which of their ticks, and how high each.
     */
    private static final float EYES_RISE = 4;
    private static final List<double[]> RISES = new ArrayList<>();

    static {
        HandStairsPayload.clientHandler = payload -> {
            boolean had = HandStairs.client.key();
            HandStairs.client = new HandStairs.State(payload.beaten(), payload.key());
            if (known && payload.key() && !had) {
                hadAt = Util.getMillis();
                beganAt = -1;
            } else if (!payload.key()) {
                hadAt = beganAt = -1;
                wave = light = 0;
            }
            known = true;
            if (payload.up()) {
                upSince = Util.getMillis();
                thereSince = -1;
            }
        };
    }

    private HandStairsClient() {
    }

    // ---------------------------------------------------------------- where, each frame

    /** What is where now: the first of a frame (before anything of the world is drawn). */
    private static void frame(float partial) {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        float seconds = mc.isPaused() ? 0 : Math.min(0.1F, (now - lastFrame) / 1000F);
        lastFrame = now;
        LocalPlayer me = mc.player;
        Vec3 at = me == null ? null : me.getPosition(partial);
        boolean hall = at != null && BlackSpace.inSequences(me.level()) && Headspace.mapAt(at.x, at.y, at.z) == HandStairs.MAP;
        int was = step;
        step = at == null || hall || !BlackSpace.inSequences(me.level()) ? -1 : HandStairs.step(at);
        along = at == null ? 0 : at.z - HandStairs.foot();
        if (!hall && step < 0) {
            gone();
            return;
        }
        if (shown < 0) {
            // (Come back into the game on it: as it is there, at once.)
            shown = step < 0 ? 0 : HandStairs.layer(step);
            if (step >= 0) {
                StairHands.there(step - StairHands.BEHIND, step + 3);
                beganAt = now;
                wave = WAVE;
                light = 1;
            }
        }
        layers(now);
        // The hands: the first of them as a wave, the light over them with it.
        boolean key = HandStairs.client.key() || step >= 0;
        if (key && beganAt < 0 && (hadAt < 0 ? along > -COMES_NEAR : now - hadAt > BURST + THEN && mc.screen == null)) {
            beganAt = now;
        }
        if (beganAt >= 0) {
            wave = Math.min(WAVE, wave + seconds * WAVE_PACE);
            light = Math.min(1, light + seconds / 2.5F);
        }
        int[] steps = others(mc, partial);
        StairHands.move(seconds, i -> beganAt >= 0 && step < WAVE && i < wave || near(step, i) || Arrays.stream(steps).anyMatch(s -> near(s, i)),
                i -> step >= 0 && me.onGround() && sameTread(step, i) || Arrays.stream(steps).anyMatch(s -> sameTread(s, i)));
        if (was < 0 && step >= 0) {
            beganAt = beganAt < 0 ? now : beganAt;
        }
    }

    private static boolean sameTread(int a, int b) {
        return a / HandStairs.TREAD == b / HandStairs.TREAD;
    }

    /** Whether the hand of step {@code i} is there for someone on step {@code at}: those of a tread together. */
    private static boolean near(int at, int i) {
        return at >= 0 && i / HandStairs.TREAD >= (at - StairHands.BEHIND) / HandStairs.TREAD && i / HandStairs.TREAD <= (at + StairHands.AHEAD) / HandStairs.TREAD;
    }

    /** The steps the others are on, whom this client sees. */
    private static int[] others(Minecraft mc, float partial) {
        return mc.level == null ? new int[0] : mc.level.players().stream().filter(p -> p != mc.player && !p.isSpectator())
                .map(Player::position).filter(p -> Headspace.mapAt(p.x, p.y, p.z) != HandStairs.MAP).mapToInt(HandStairs::step).filter(s -> s >= 0).toArray();
    }

    /** From one layer into another, in the white between them. */
    private static void layers(long now) {
        int here = step < 0 ? 0 : HandStairs.layer(step);
        if (here < shown && step >= HandStairs.first(shown) - BACK) {
            here = shown;
        }
        if (whiteSince >= 0) {
            long t = now - whiteSince;
            if (t >= whiteIn && t < whiteIn + WHITE_HELD) {
                shown = here;
            }
            if (t < whiteIn + WHITE_HELD + whiteOut) {
                return;
            }
            whiteSince = -1;
        }
        if (here != shown && upSince < 0) {
            // (Out of the hall's dark there is nothing but its light already.)
            boolean light = shown == 0;
            whiteSince = now;
            whiteIn = light ? 0 : WHITE_IN;
            whiteOut = light ? FIRST_OUT : WHITE_OUT;
        }
    }

    /** Neither there nor on it: nothing of it left (but the white it is left in). */
    private static void gone() {
        if (shown >= 0) {
            StairHands.clear();
        }
        shown = step = -1;
        whiteSince = hadAt = beganAt = -1;
        wave = light = 0;
        lastMood = -1;
        RISES.clear();
    }

    /** Whether this client's player is up in one of BLACK SPACE's layers: nothing of the hall is there to be seen. */
    public static boolean aloft() {
        return shown >= 1;
    }

    /** Whether they are being taken to where it leads: the place loads in white. */
    public static boolean arriving() {
        return upSince >= 0 && Util.getMillis() - upSince < TOP_GIVES_UP && thereSince < 0;
    }

    /** Whether they are not up there any more: where it leads, or wherever else they have been taken meanwhile. */
    private static boolean elsewhere(LocalPlayer me) {
        int map = BlackSpace.inSequences(me.level()) ? Headspace.mapAt(me.getX(), me.getY(), me.getZ()) : -2;
        return map != -1 && map != HandStairs.MAP;
    }

    /** How loud the stage's hum is, by how far down its hall one is. */
    public static float hum(double z) {
        double front = HandStairs.foot() - 2 * (Headspace.map(HandStairs.MAP).height - HandStairs.FRONT_ROW);
        return 1 - 0.85F * (float) Mth.clamp((z - front) / (HandStairs.foot() - front), 0, 1);
    }

    // ---------------------------------------------------------------- the white

    /**
     * Up it: since when they are where it leads, and its white gone. (Seen to in the game's ticks too: while "Mari?" speaks
     * in hers, nothing of the HUD is drawn, and this one would but begin to go as hers is over.)
     */
    private static void taken(long now) {
        if (upSince < 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (thereSince < 0 && mc.player != null && mc.level != null && !(mc.screen instanceof ReceivingLevelScreen) && elsewhere(mc.player)) {
            thereSince = now;
        }
        if (now - (thereSince >= 0 ? thereSince + TOP_HELD : upSince + TOP_GIVES_UP) >= TOP_OUT) {
            upSince = thereSince = -1;
        }
    }

    /** How white the screen is now (0 to 1). */
    private static float white() {
        long now = Util.getMillis();
        float white = 0;
        taken(now);
        if (upSince >= 0) {
            long t = now - upSince;
            white = thereSince >= 0 ? 1 - Mth.clamp((now - thereSince - TOP_HELD) / (float) TOP_OUT, 0, 1)
                    : t > TOP_GIVES_UP ? 1 - Mth.clamp((t - TOP_GIVES_UP) / (float) TOP_OUT, 0, 1) : Math.min(1, t / (float) TOP_IN);
        }
        if (whiteSince >= 0) {
            long t = now - whiteSince;
            white = Math.max(white, t < whiteIn ? t / (float) whiteIn : 1 - Mth.clamp((t - whiteIn - WHITE_HELD) / (float) whiteOut, 0, 1));
        }
        if (shown == 0 && step >= 0) {
            white = Math.max(white, light * FollowUpMotion.ease((float) (along - (HandStairs.FIRST - DAZZLES)) / DAZZLES));
        }
        return white;
    }

    /** How broken the screen is by the KEY (0 to 1): the nearer the more, and all of it as it is had (client/stranger/LastGlitch). */
    public static float glitch() {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null || shown != 0) {
            return 0;
        }
        long now = Util.getMillis();
        if (hadAt >= 0) {
            return Mth.clamp(1 - (now - hadAt) / (float) BURST, 0, 1);
        }
        if (!keyThere()) {
            return 0;
        }
        float near = 1 - (float) (me.position().distanceTo(HandStairs.key().subtract(0, HandStairs.KEY_HEIGHT, 0)) / BREAKS);
        return near <= 0 ? 0 : near * GlitchedKey.strength(now) * 0.5F;
    }

    private static boolean keyThere() {
        return HandStairs.client.beaten() && !HandStairs.client.key();
    }

    // ---------------------------------------------------------------- drawn

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            frame(partial);
            if (shown != before) {
                before = shown;
                shownSince = mc.level.getGameTime();
            }
            StairLayer layer = StairLayer.of(shown);
            if (layer != null) {
                PoseStack sky = new PoseStack();
                sky.mulPose(event.getModelViewMatrix());
                layer.sky(sky, buffers, event.getCamera(), event.getProjectionMatrix(), mc.level.getGameTime() - shownSince + partial);
            }
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || shown < 0) {
            return;
        }
        long now = Util.getMillis();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack view = new PoseStack();
        view.mulPose(event.getModelViewMatrix());
        if (shown == 0 && light > 0) {
            light(view, buffers, camera, now);
        }
        StairHands.draw(view, buffers, camera, shown, now);
        if (shown == 0 && (keyThere() || hadAt >= 0 && now - hadAt < BURST)) {
            GlitchedKey.draw(view, buffers, HandStairs.key(), camera, now, hadAt < 0 ? 0 : (now - hadAt) / (float) BURST);
        }
    }

    /**
     * The light over the first stretch's top, what OMORI goes up into out of the church: as white as its own from its top down
     * (nothing a little over half way), as wide as the hall and gone to nothing at its sides, going on up out of sight; one
     * before another, so that it has some depth.
     */
    private static void light(PoseStack view, MultiBufferSource.BufferSource buffers, Vec3 camera, long now) {
        RenderType type = BrightTypes.shine();
        VertexConsumer c = buffers.getBuffer(type);
        Matrix4f m = view.last().pose();
        double top = HandStairs.top(HandStairs.FIRST) + LIGHT_TOP;
        for (int plane = 0; plane < 3; plane++) {
            float z = (float) (HandStairs.foot() + HandStairs.FIRST + 1 + plane * 3.5 - camera.z);
            float strong = light * (0.52F + 0.03F * Mth.sin(now / 900F + plane * 2));
            for (int row = 0; row + 1 < LIGHT.length; row++) {
                light(c, m, camera, z, top - LIGHT_ROW * row, top - LIGHT_ROW * (row + 1), strong * LIGHT[row] / 255, strong * LIGHT[row + 1] / 255);
            }
            light(c, m, camera, z, top + 60, top, strong * 0.6F, strong);
            light(c, m, camera, z, top + 100, top + 60, 0, strong * 0.6F);
        }
        buffers.endBatch(type);
    }

    /** A band of it, from one height down to another: so white at each. */
    private static void light(VertexConsumer c, Matrix4f m, Vec3 camera, float z, double from, double to, float upper, float lower) {
        int across = 32;
        float y0 = (float) (to - camera.y), y1 = (float) (from - camera.y), x = (float) (HandStairs.middle() - camera.x);
        for (int i = 0; i < across; i++) {
            float a0 = -1 + 2F * i / across, a1 = -1 + 2F * (i + 1) / across, s0 = side(a0), s1 = side(a1);
            c.addVertex(m, x + a0 * LIGHT_HALF, y0, z).setColor(white(s0 * lower));
            c.addVertex(m, x + a1 * LIGHT_HALF, y0, z).setColor(white(s1 * lower));
            c.addVertex(m, x + a1 * LIGHT_HALF, y1, z).setColor(white(s1 * upper));
            c.addVertex(m, x + a0 * LIGHT_HALF, y1, z).setColor(white(s0 * upper));
        }
    }

    private static float side(float across) {
        float c = Mth.cos(across * Mth.HALF_PI);
        return c * c;
    }

    private static int white(float seen) {
        return Math.round(255 * Mth.clamp(seen, 0, 1)) << 24 | 0xFFFFFF;
    }

    // ---------------------------------------------------------------- up it, tread by tread

    /** A tick of its player's on it (or coming to its foot): whether they went up a tread in it. */
    private static void climbed(LocalPlayer me) {
        RISES.removeIf(rise -> me.tickCount - rise[0] > EYES_RISE || me.tickCount < rise[0]);
        double up = me.getY() - me.yo;
        if (shown >= 0 && HandStairs.climbing(me.position()) && me.onGround() && up > HandStairs.RISE * 0.45 && up < HandStairs.RISE * 1.2) {
            RISES.add(new double[]{me.tickCount, up});
        }
    }

    /** How far under where they are its player's eyes still are, going up (blocks). */
    private static double behind(LocalPlayer me, float partial) {
        double under = 0;
        for (double[] rise : RISES) {
            float ticks = (float) (me.tickCount - rise[0]) + partial;
            under += rise[1] * (Math.min(1, ticks) - FollowUpMotion.ease(ticks / EYES_RISE));
        }
        return under;
    }

    @SubscribeEvent
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (RISES.isEmpty() || me == null || event.getCamera().getEntity() != me) {
            return;
        }
        ((CameraAccessor) event.getCamera()).omori$setPosition(event.getCamera().getPosition().subtract(0, behind(me, (float) event.getPartialTick()), 0));
    }

    // ---------------------------------------------------------------- heard

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            StairMusic.end();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        taken(Util.getMillis());
        climbed(mc.player);
        StairLayer layer = StairLayer.of(shown);
        // (Its song goes as its layer turns white; in the white the next one's begins.)
        boolean going = upSince >= 0 || whiteSince >= 0 && Util.getMillis() - whiteSince < whiteIn;
        StairMusic.tick(layer, going, step < 0 ? 0 : (step - HandStairs.first(HandStairs.LAYERS - 1)) / (float) (HandStairs.TOP - HandStairs.first(HandStairs.LAYERS - 1)));
        if (shown == 0 && keyThere()) {
            keySounds(mc);
        }
    }

    /** The KEY's glitches heard as they are seen: each time it breaks up another way. */
    private static void keySounds(Minecraft mc) {
        long now = Util.getMillis();
        int mood = GlitchedKey.mood(now);
        if (mood == lastMood) {
            return;
        }
        lastMood = mood;
        Vec3 key = HandStairs.key();
        double far = mc.player.getEyePosition().distanceTo(key);
        float strength = GlitchedKey.strength(now);
        if (far > HEARD || strength < 0.3F) {
            return;
        }
        // (Its own fall-off, further than a sound of that loudness would be heard.)
        float near = 1 - (float) (far / HEARD);
        mc.getSoundManager().play(new SimpleSoundInstance(ModSounds.MARI_GLITCH.get().getLocation(), SoundSource.AMBIENT, 0.5F * near * near * strength,
                0.55F + 1.1F * mc.level.random.nextFloat(), SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    /** (The last word on it: a layer's song is StairMusic's, and there is none on the way to where it leads.) */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSelectMusic(SelectMusicEvent event) {
        if (shown >= 1 || upSince >= 0 && (thereSince < 0 || Util.getMillis() - thereSince < TOP_HELD)) {
            event.setMusic(null);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        gone();
        HandStairs.client = HandStairs.State.NOTHING;
        known = false;
        upSince = thereSince = -1;
        StairMusic.end();
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: the layer seen (-1: none), how white it is, the hands there and those coming, the song on (null: none). */
    public static int shownForTests() {
        return shown;
    }

    public static float whiteForTests() {
        return white();
    }

    public static int[] handsForTests() {
        return StairHands.countForTests();
    }

    public static float handForTests(int step) {
        return StairHands.hereForTests(step);
    }

    /** For tests: how far under what is stood on the hands reach, and how far over it (blocks). */
    public static float[] handBodyForTests() {
        return StairHands.bodyForTests();
    }

    @Nullable
    public static String songForTests() {
        StairLayer layer = StairMusic.soundingForTests();
        return layer == null ? null : layer.song().getLocation().getPath();
    }

    public static float loudForTests() {
        return StairMusic.loudForTests();
    }

    public static float lightForTests() {
        return light;
    }

    /** For tests: how far under where they are its player's eyes are now (blocks). */
    public static double behindForTests(float partial) {
        LocalPlayer me = Minecraft.getInstance().player;
        return me == null ? 0 : behind(me, partial);
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Layers {
        @SubscribeEvent
        public static void register(RegisterGuiLayersEvent event) {
            event.registerAboveAll(WHITE_LAYER, (graphics, delta) -> {
                float white = white();
                if (white > 0) {
                    graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), white(white));
                }
            });
        }
    }
}
