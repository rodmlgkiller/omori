package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.item.KnifeKind;
import net.minecraft.Util;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The SHINY KNIFE and the RED KNIFE held (the user's: "al estar en la mano los cuchillos shiny o el red tengan pequeñas
 * particulas de brillo animadas con el color del cuchillo, blancas para el primero y rojas para el segundo"): small
 * sparkles about their blade, each one the star of that knife's own picture (white with its black rim, red with its
 * dark one: textures/effect/knife_sparkle_*.png, cut out of the pictures by tools/KnifeArt), coming up, turning a
 * little and going again, somewhere else each time.
 * <p>
 * Drawn with the knife itself, wherever a hand shows one (mixin/client/ItemRendererMixin: after its picture, in its
 * own space): in first person and seen from outside, in either hand, and so also the knife an OMORI is always seen
 * with whatever it has selected (KnifeDisplay), the one of its STAB (StabKnife), another player's. Not in menus, item
 * frames or on the ground: held only. They always face whoever looks (each a small square turned to the camera, a
 * little before the blade), and are as bright in the dark.
 */
public final class KnifeSparkles {

    private static final ResourceLocation WHITE = OmoriSprites.rl("textures/effect/knife_sparkle_shiny_knife.png");
    private static final ResourceLocation RED = OmoriSprites.rl("textures/effect/knife_sparkle_red_knife.png");
    /** A knife's picture's side, and the star's own picture (its box in the knife's, a pixel of nothing round it): pixels of the same size. */
    private static final float PICTURE = 108, STAR_W = 20, STAR_H = 22;
    /** The held picture's handle's middle, and from it to its tip (as client/StabKnife has them): its blade is the last four fifths of that. */
    private static final float HANDLE_X = 22.13F, HANDLE_Y = 86.61F, TIP_X = 90.5F, TIP_Y = 14.5F;
    private static final float BLADE_FROM = 0.26F, BLADE_TO = 0.97F;
    /**
     * Across its blade (pixels of the picture, towards its back: its cutting edge is the other way): the blade's middle
     * and half its width where it leaves the handle, and at its tip.
     */
    private static final float MIDDLE_FROM = -7, MIDDLE_TO = -2, HALF_FROM = 11, HALF_TO = 2.5F;
    /** How far past its blade's sides a sparkle may be (pixels). */
    private static final float ROUND = 3;
    /**
     * How many there are, how long one lasts, and how long till the same one comes again elsewhere (ms): each starts a
     * fifth of that after the one before, so two or three are up at any time.
     */
    private static final int SPARKLES = 5;
    private static final long LIFE = 750, EVERY = 1500;
    /** A sparkle at its biggest, of its star's size in the picture (each its own, between these): small ones. */
    private static final float SMALLEST = 0.3F, BIGGEST = 0.6F;
    /** How much it turns while it is there (degrees), and how far it rises (of its own height). */
    private static final float TURN = 50, RISE = 0.35F;
    /** How far off the blade's face it is drawn at the least (of the picture's side). */
    private static final float BEFORE = 0.01F;

    /** For tests: the time to draw them at (ms; less than 0: the real one), and how many were drawn so far, white and red. */
    public static long timeForTests = -1;
    public static int whiteDrawn, redDrawn;
    /**
     * For tests ({@link #watchHeld} on): the knife last drawn in a right hand seen from outside, where it really is as
     * drawn: its handle's middle, its tip, and which way its cutting edge faces (the world's own ways, from where the
     * camera is); how many such were drawn so far, and when the last one was (Util.getMillis).
     */
    public static boolean watchHeld;
    public static final Vector3f heldHandle = new Vector3f(), heldTip = new Vector3f(), heldEdge = new Vector3f();
    public static int heldDrawn;
    public static long heldAt;
    /** ...and so the GARDEN SHEARS in a left one: from the joint of their blades to halfway between their two points. */
    public static final Vector3f shearsJoint = new Vector3f(), shearsEnds = new Vector3f();

    private KnifeSparkles() {
    }

    /**
     * ItemRendererMixin, a stack just drawn, {@code pose} still in its picture's space (0 to 1 across and up it, its
     * middle at 0.5 deep): its sparkles, if it is one of the two knives and a hand holds it.
     */
    public static void draw(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers) {
        KnifeKind kind = KnifeKind.of(stack);
        if (watchHeld && kind != null && context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
            Matrix4f placed = pose.last().pose();
            float alongX = TIP_X - HANDLE_X, alongY = TIP_Y - HANDLE_Y, length = (float) Math.sqrt(alongX * alongX + alongY * alongY);
            placed.transformPosition(heldHandle.set(HANDLE_X / PICTURE, 1 - HANDLE_Y / PICTURE, 0.5F));
            placed.transformPosition(heldTip.set(TIP_X / PICTURE, 1 - TIP_Y / PICTURE, 0.5F));
            // (Its cutting edge: square to its blade in its picture, away from its back. The picture's rows go down, its
            // space's go up.)
            placed.transformDirection(heldEdge.set(alongY / length, alongX / length, 0)).normalize();
            heldDrawn++;
            heldAt = Util.getMillis();
        }
        if (watchHeld && context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND && stack.is(com.omori.omorimod.item.ModItems.GARDEN_SHEARS.get())) {
            Matrix4f placed = pose.last().pose();
            placed.transformPosition(shearsJoint.set(44 / PICTURE, 1 - 63 / PICTURE, 0.5F));
            placed.transformPosition(shearsEnds.set(88 / PICTURE, 1 - 16 / PICTURE, 0.5F));
        }
        if (kind != KnifeKind.SHINY && kind != KnifeKind.RED) {
            return;
        }
        if (!context.firstPerson() && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            return;
        }
        long now = timeForTests >= 0 ? timeForTests : Util.getMillis();
        Matrix4f toView = pose.last().pose();
        // The camera's right, up and near ways, in the space the vertices are given in (what the view matrix turns to x, y, z).
        Matrix3f fromCamera = new Matrix3f(RenderSystem.getModelViewMatrix()).invert();
        Vector3f right = fromCamera.transform(new Vector3f(1, 0, 0)).normalize();
        Vector3f up = fromCamera.transform(new Vector3f(0, 1, 0)).normalize();
        Vector3f near = fromCamera.transform(new Vector3f(0, 0, 1)).normalize();
        // The picture's side as drawn here (its hand's scale and the model's own).
        float side = toView.transformDirection(new Vector3f(1, 0, 0)).length();
        // Its flat: the way out of its face on the camera's side, how deep a unit of the picture is drawn (its model is
        // thin), and how much it leans from the camera (0: its flat to it; 1: its edge to it).
        Vector3f flat = toView.transformDirection(new Vector3f(0, 0, 1));
        float deep = flat.length();
        flat.normalize();
        float facing = flat.dot(near);
        if (facing < 0) {
            flat.negate();
            facing = -facing;
        }
        float lean = (float) Math.sqrt(Math.max(0, 1 - facing * facing));
        float alongX = TIP_X - HANDLE_X, alongY = TIP_Y - HANDLE_Y, length = (float) Math.sqrt(alongX * alongX + alongY * alongY);
        // (Across: square to it, towards its back.)
        float acrossX = -alongY / length, acrossY = alongX / length;
        VertexConsumer consumer = null;
        for (int i = 0; i < SPARKLES; i++) {
            long t = now + i * EVERY / SPARKLES;
            float life = (t % EVERY) / (float) LIFE;
            if (life >= 1) {
                continue;
            }
            long which = t / EVERY * SPARKLES + i;
            float along = BLADE_FROM + (BLADE_TO - BLADE_FROM) * chance(which, 1), to = (along - 0.2F) / 0.8F;
            float half = HALF_FROM + (HALF_TO - HALF_FROM) * to + ROUND;
            float across = MIDDLE_FROM + (MIDDLE_TO - MIDDLE_FROM) * to + (chance(which, 2) * 2 - 1) * half;
            float px = HANDLE_X + alongX * along + acrossX * across, py = HANDLE_Y + alongY * along + acrossY * across;
            // Up and gone again; turning a little as it does; rising a little.
            float size = (float) Math.sin(Math.PI * life) * (SMALLEST + (BIGGEST - SMALLEST) * chance(which, 3));
            float turn = (float) Math.toRadians((life - 0.5F) * TURN * (chance(which, 4) < 0.5F ? -1 : 1));
            float halfW = STAR_W / PICTURE * size * side / 2, halfH = STAR_H / PICTURE * size * side / 2;
            float cos = (float) Math.cos(turn), sin = (float) Math.sin(turn);
            // Out of the blade's face, all of it: it faces the camera and the blade seldom does, so its farthest corner
            // would sink into the blade; lifted off its face by as much as that corner is behind it (no more than its
            // own size, however the blade leans), and the blade's own thickness.
            float reach = (Math.abs(cos) + Math.abs(sin)) * Math.max(halfW, halfH);
            float before = reach * lean + deep / 32 + BEFORE * side;
            Vector3f middle = toView.transformPosition(new Vector3f(px / PICTURE, 1 - py / PICTURE, 0.5F))
                    .add(new Vector3f(flat).mul(before)).add(new Vector3f(up).mul(RISE * life * 2 * halfH));
            Vector3f across3 = new Vector3f(right).mul(cos).add(new Vector3f(up).mul(sin)).mul(halfW);
            Vector3f up3 = new Vector3f(right).mul(-sin).add(new Vector3f(up).mul(cos)).mul(halfH);
            if (consumer == null) {
                consumer = buffers.getBuffer(RenderType.text(kind == KnifeKind.RED ? RED : WHITE));
            }
            // (Facing the camera whichever way round the hand's space is: both ways round.)
            corner(consumer, middle, across3, up3, -1, -1);
            corner(consumer, middle, across3, up3, 1, -1);
            corner(consumer, middle, across3, up3, 1, 1);
            corner(consumer, middle, across3, up3, -1, 1);
            corner(consumer, middle, across3, up3, -1, 1);
            corner(consumer, middle, across3, up3, 1, 1);
            corner(consumer, middle, across3, up3, 1, -1);
            corner(consumer, middle, across3, up3, -1, -1);
            if (kind == KnifeKind.RED) {
                redDrawn++;
            } else {
                whiteDrawn++;
            }
        }
    }

    private static void corner(VertexConsumer consumer, Vector3f middle, Vector3f across, Vector3f up, int x, int y) {
        consumer.addVertex(middle.x + across.x * x + up.x * y, middle.y + across.y * x + up.y * y, middle.z + across.z * x + up.z * y)
                .setColor(0xFFFFFFFF).setUv((x + 1) / 2F, (1 - y) / 2F).setLight(LightTexture.FULL_BRIGHT);
    }

    /** A number from 0 to 1 for that sparkle (each time it comes), the same every frame: where it is, how big, which way it turns. */
    private static float chance(long which, int what) {
        long h = which * 0x9E3779B97F4A7C15L + what * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }
}
