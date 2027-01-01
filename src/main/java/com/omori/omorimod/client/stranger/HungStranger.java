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
import com.omori.omorimod.headspace.HsWorld;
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
 * ({@link HungBody}) as it hangs and is pulled about ({@link HungPose}), the SOMETHING of the fight round its hips, its
 * tendrils wound round the two great columns ({@link HungTendrils}), the RED HANDS ({@link HungHands}), its blood and the
 * puddles under it ({@link HungBlood}). In place of the wall's own flat SOMETHING.
 * <p>
 * Drawn as the RED HANDS are, once the church's darkness is over all the rest: with its own light, to be seen from its doors.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HungStranger {

    /** How big it is (as many times a player), and one of its pixels (blocks). */
    private static final float SIZE = 1.5F, UNIT = 0.9375F / 16 * SIZE;
    /** Where its neck is at rest: blocks from the church's north-west corner, over its lowest floor. */
    private static final double X = 21, Y = 23.6, Z = 29.3;
    /** The church's own there (its model's: tools/church/Inside): the floor under it, its far wall, its two columns' shafts. */
    private static final double FLOOR = 10, WALL = 28, LEFT = 16.469, RIGHT = 25.469, COLUMN_Z = 29.157, COLUMN_HALF = 0.531;
    /** Seen from as far as the church is long (blocks); heard from this near; a drop heard at most every so long (s). */
    private static final double SEEN = 96, HEARD = 40, DRIPS = 0.55;
    /** How far about it (blocks) the church has to be there to be seen before it is: never it alone, on black. */
    private static final double ABOUT = 10;
    /** All there is of it, from one column to the other and down to its puddles, about its neck. */
    private static final AABB ALL = new AABB(LEFT - 1.4, FLOOR - 0.1, WALL - 0.1, RIGHT + 1.4, 31.6, 33.6).move(-X, -Y, -Z);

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
        HsWorld.Placement place = HsWorld.placement(ChurchStranger.MAP);
        return new Vec3(place.blockX(0) + X, place.y() + 1 + Y, place.blockZ(0) + Z);
    }

    private static double now() {
        return held != null ? held : (Util.getMillis() - BEGAN) / 1000.0;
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
        HungPose pose = new HungPose(t);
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

    /** What is heard of it: its blood falling into its puddles; what holds it, wet, as the hands pull. */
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
        float tug = HungPose.begun(since, t);
        if (tug > 0) {
            // (The hardest ones most, the others low.)
            mc.level.playLocalSound(at.x, at.y, at.z, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.AMBIENT, 0.4F + 3.6F * Math.max(0, tug - 0.7F),
                    0.45F + 0.12F * mc.level.random.nextFloat(), false);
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

    /** How long drawing it takes (ms, over the last ten or so). */
    public static double tookForTests() {
        return took;
    }
}
