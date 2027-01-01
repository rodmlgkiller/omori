package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.client.BrightTypes;
import com.omori.omorimod.client.HeadspaceAnchorRenderer;
import com.omori.omorimod.client.something.BasilSomethingRound;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.StrangerHung;
import com.omori.omorimod.stairs.HandStairs;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.function.IntBinaryOperator;

/**
 * What is left of STRANGER, for whoever has beaten it, where BASIL's body was in the CHURCH OF SOMETHING (the user, 2026-12-31:
 * "ahora en la church of something estara stranger colgado por los tentaculos de something, donde antes estaba el cuerpo de
 * basil con su avatar de jugador con muchos agujeros cortes y daño goteando sangre y debajo de cada una de sus partes un
 * charco negro (la sangre de stranger es negra) con 2 manos rojas tirandole de los brazos"; and on 2027-01-01: "su something
 * estara como estaba en la pelea, y enrolla sus tentaculos en los pilares como en el juego original"): its body
 * ({@link HungBody}) as it hangs, as big as a player and not struggling (the user, 2027-01-01; {@link HungPose}), the
 * SOMETHING of the fight round its hips, its tendrils wound round the two great columns ({@link HungTendrils}), the RED
 * HANDS ({@link HungHands}), its blood and the puddles under it ({@link HungBlood}). In place of the wall's own flat
 * SOMETHING. It can be talked to: {@link HungTalk}.
 * <p>
 * Drawn as the RED HANDS are, once the church's darkness is over all the rest: with its own light, to be seen from its doors.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HungStranger {

    /** One of its pixels (blocks): it is as big as a player. */
    private static final float UNIT = 0.9375F / 16;
    /** Where its neck is at rest, and the floor under it. */
    private static final double X = StrangerHung.X, Y = StrangerHung.Y, Z = StrangerHung.Z, FLOOR = StrangerHung.FLOOR;
    /** The church's own there (its model's: tools/church/Inside): its far wall, its two columns' shafts. */
    private static final double WALL = 28, LEFT = 16.469, RIGHT = 25.469, COLUMN_Z = 29.157, COLUMN_HALF = 0.531;
    /** Seen from as far as the church is long (blocks); heard from this near; a drop heard at most every so long (s). */
    private static final double SEEN = 96, HEARD = 40, DRIPS = 0.55;
    /** How far about it (blocks) the church has to be there to be seen before it is: never it alone, on black. */
    private static final double ABOUT = 10;
    /** All there is of it, from one column to the other, down to its puddles and the KEY it lets fall, about its neck. */
    private static final AABB ALL = new AABB(LEFT - 1.4, FLOOR - 0.1, WALL - 0.1, RIGHT + 1.4, 31.6, 34.2).move(-X, -Y, -Z);

    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/stranger_skin_broken.png"),
            HANDS = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/whitespace/dw_objects_wsnb.png");
    /** The sheet's column their three pictures begin at, the rows of those that reach to the right and to the left, how long each is (ms). */
    private static final int HANDS_COLUMN = 9, TO_RIGHT = 2, TO_LEFT = 1, HANDS_MS = 250;

    private static final HungTendrils.Place PLACE = new HungTendrils.Place(UNIT, (float) ((Z - WALL) / UNIT), (float) ((LEFT - X) / UNIT), (float) ((RIGHT - X) / UNIT),
            (float) ((COLUMN_Z - Z) / UNIT), (float) (COLUMN_HALF / UNIT));

    @Nullable
    private static HungBody body;
    @Nullable
    private static HungBlood blood;
    /** The hand at its right arm, and that at its left; each its three pictures. */
    private static final HungHands.Drawing[][] DRAWINGS = new HungHands.Drawing[2][3];
    /** Since when it is told (ms); until when what is heard of it has been, and the last drop (s). */
    private static final long BEGAN = Util.getMillis();
    private static double heard, dripped = -DRIPS;

    /** For tests: held at that time (s; null: going); how often drawn, how many quads and how long the last took (ms). */
    @Nullable
    private static Double held;
    private static int drawn;
    private static double took;

    private HungStranger() {
    }

    /** Whether it hangs there for this player, in the church now. */
    public static boolean there() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && HandStairs.client.beaten() && BlackSpace.inSequences(mc.level)
                && Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) == ChurchStranger.MAP;
    }

    /** Where its neck is at rest (the world). */
    public static Vec3 at() {
        return StrangerHung.neck();
    }

    private static double now() {
        return held != null ? held : (Util.getMillis() - BEGAN) / 1000.0;
    }

    /** The hole in its chest the KEY it hides comes out by, now ({@code out}: 0 in it, 1 as far out as it is let go of; the world). */
    static Vector3f chest(float out) {
        Vec3 at = at();
        Vector3f there = new HungPose(now()).point(HungBody.TORSO, 0.6F, -3.6F, 0.5F + 6.5F * out).mul(UNIT);
        return there.add((float) at.x, (float) at.y, (float) at.z);
    }

    /** All of it ({@code view}: the camera's turn on it; {@code seen}: what is before the camera). */
    public static void draw(PoseStack view, MultiBufferSource.BufferSource buffers, Vec3 camera, Frustum seen) {
        Vec3 from = camera.subtract(at());
        if (from.lengthSqr() > SEEN * SEEN || !seen.isVisible(ALL.move(at())) || !HeadspaceAnchorRenderer.built(ChurchStranger.MAP, at(), ABOUT)) {
            return;
        }
        long began = System.nanoTime();
        make();
        double t = now();
        HungPose pose = new HungPose(t, HungTalk.roused(), new Vector3f((float) (from.x / UNIT), (float) (from.y / UNIT), (float) (from.z / UNIT)));
        Matrix4f blocks = new Matrix4f(view.last().pose()).translate((float) -from.x, (float) -from.y, (float) -from.z), to = new Matrix4f(blocks).scale(UNIT);
        RenderType solid = BrightTypes.solid();
        VertexConsumer out = buffers.getBuffer(solid);
        for (int piece = 0; piece < HungBody.PIECES; piece++) {
            Vector3f eye = new Matrix4f().scale(UNIT).mul(pose.at[piece]).invert().transformPosition((float) from.x, (float) from.y, (float) from.z, new Vector3f());
            body.draw(out, new Matrix4f(to).mul(pose.at[piece]), pose.turned[piece], piece, eye);
        }
        body.eye(out, new Matrix4f(to).mul(pose.at[HungBody.HEAD]), pose.eye);
        HungTendrils.draw(out, to, pose, PLACE, t);
        int picture = new int[]{0, 1, 2, 1}[(int) Math.floorMod((long) (t * 1000) / HANDS_MS, 4L)];
        HungHands.draw(out, to, pose, -1, DRAWINGS[0][picture], t);
        HungHands.draw(out, to, pose, 1, DRAWINGS[1][picture], t);
        blood.drops(out, to, pose, t);
        blood.puddles(out, blocks, t);
        PoseStack own = new PoseStack();
        own.mulPose(new Matrix4f(to).mul(pose.something()));
        BasilSomethingRound.body(buffers, own, (float) (t * 20), solid, BrightTypes::bright);
        HungTalk.draw(buffers, blocks, camera);
        buffers.endBatch();
        drawn++;
        took = took * 0.9 + (System.nanoTime() - began) / 1.0E6 * 0.1;
    }

    private static void make() {
        if (body != null) {
            return;
        }
        try (NativeImage skin = read(SKIN); NativeImage hands = read(HANDS)) {
            for (int i = 0; i < 3; i++) {
                int x = (HANDS_COLUMN + i) * HungHands.FRAME;
                DRAWINGS[0][i] = new HungHands.Drawing(pixels(hands, x, TO_RIGHT * HungHands.FRAME), false);
                DRAWINGS[1][i] = new HungHands.Drawing(pixels(hands, x, TO_LEFT * HungHands.FRAME), true);
            }
            blood = new HungBlood(UNIT, (float) ((FLOOR - Y) / UNIT));
            body = new HungBody(pixels(skin, 0, 0));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static NativeImage read(ResourceLocation picture) throws IOException {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(picture)) {
            return NativeImage.read(in);
        }
    }

    /** A picture's pixels from there on, as 0xAARRGGBB (its own are the other way round). */
    private static IntBinaryOperator pixels(NativeImage picture, int x0, int y0) {
        return (x, y) -> {
            int abgr = picture.getPixelRGBA(x0 + x, y0 + y);
            return abgr & 0xFF00FF00 | (abgr & 255) << 16 | abgr >> 16 & 255;
        };
    }

    /** What is heard of it: its blood falling into its puddles. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        double t = now(), since = heard;
        heard = t;
        Minecraft mc = Minecraft.getInstance();
        if (blood == null || t <= since || t - since > 0.5 || mc.isPaused() || !there()) {
            return;
        }
        Vec3 at = at();
        if (mc.player.getEyePosition().distanceToSqr(at) > HEARD * HEARD) {
            return;
        }
        Vector3f drop = blood.landed(since, t);
        if (drop != null && (t - dripped >= DRIPS || t < dripped)) {
            dripped = t;
            mc.level.playLocalSound(at.x + drop.x, at.y + drop.y, at.z + drop.z, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.AMBIENT,
                    1.1F, 0.5F + 0.2F * mc.level.random.nextFloat(), false);
        }
    }

    // ---------------------------------------------------------------- for tests

    /** Held at that time (s), or going again (null). */
    public static void holdForTests(@Nullable Double seconds) {
        held = seconds;
    }

    public static int drawnForTests() {
        return drawn;
    }

    /** How deep in its SOMETHING's body the root of each of its tendrils is (its drawing's pixels; under 0: out of it). */
    public static float[] rootsForTests() {
        return HungTendrils.rootsForTests();
    }

    /**
     * At that moment and so roused by someone where its talk's camera is: how hard its two arms are pulled, its eye's light,
     * its face's way (x, y, z), where its hips are (x, y, z: its pixels).
     */
    public static float[] poseForTests(double seconds, float roused) {
        HungPose pose = new HungPose(seconds, roused, new Vector3f(0, -27, 42));
        Vector3f face = pose.way(HungBody.HEAD, 0, 0, 1), hips = pose.point(HungBody.TORSO, 0, HungTendrils.HIPS, 0);
        return new float[]{pose.right, pose.left, pose.eye, face.x, face.y, face.z, hips.x, hips.y, hips.z};
    }

    /** How big one of its pixels is beside one of a player's. */
    public static float sizeForTests() {
        return UNIT / (0.9375F / 16);
    }

    /** How long drawing it takes (ms, over the last ten or so). */
    public static double tookForTests() {
        return took;
    }
}
