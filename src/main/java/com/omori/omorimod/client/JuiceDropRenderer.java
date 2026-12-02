package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceDropEntity;
import com.omori.omorimod.juice.JuiceEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A drop of JUICE on the ground (juice/JuiceDropEntity; the user's: "tendra un tamaño variado ligeramente segun cuanto
 * juice represente de 1 a 5 maximo"), as Minecraft would have it: a small cube of JUICE, clear, with a smaller, solid one
 * inside it (as a slime is made), in the colours of OMORI's own drop of JUICE (textures/entity/juice_drop.png:
 * tools/SadArt); the more JUICE it is, the bigger. Thrown, it is a cube; where it lands it settles flat and wide, a small
 * puddle; drawn in by an OMORI it is smaller, on its way; and in its last moments it shrinks away.
 * <p>
 * It glows (the user's: "haz que brillen para que no se oscurezcan solas"): drawn with its own light, whatever the light
 * where it is and whichever way its faces look (as an entity is drawn, its sides and its underside were shaded by the
 * place's light, and its shadow lay dark under it and showed through it once it had landed: it has none now). The game
 * shades what is drawn so by the way each face looks all the same, light or no light (a side at about six tenths of a
 * top): every face of it is said to look up, so none is, and each is a little apart in brightness by itself instead
 * ({@link #TOP} and the others: as a block's are, for it to be seen as a cube); and a faint halo of its colour about it,
 * slowly brighter and fainter.
 * <p>
 * Its trail (the user's: "que tengan una trail de su mismo color al caer y al recogerse"): where it has been over its last
 * ticks ({@link JuiceDropEntity#been}), a square beam of its own colour from it back along its way, narrower and fainter
 * towards its end; only where it went fast enough (as it falls, as it is drawn in), nothing where it lies.
 * <p>
 * Drawn after the level's block entities, not with its creatures ({@link #onRenderLevel}): over the ground it lies on
 * where that ground is drawn then, as the Vast Forest's is.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public class JuiceDropRenderer extends EntityRenderer<JuiceDropEntity> {

    /** Two pictures of 8 x 8 side by side: its clear outside, its solid inside. */
    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/entity/juice_drop.png");
    /** How wide one of a single point of JUICE is, and how much wider each point more makes it (blocks). */
    private static final float SMALLEST = 0.12F, PER_POINT = 0.025F;
    /** Its inside: this much of its outside. Its halo: this much of it, this clear at its brightest (of 255), fainter and brighter this often (a tick's part). */
    private static final float CORE = 0.52F, HALO = 1.55F, HALO_SWELLS = 0.12F;
    private static final int HALO_ALPHA = 0x30;
    private static final int LIT = 0xF000F0;
    /** How bright each of its faces is of itself (of 1): its top, its underside, its north and south sides, its west and east ones. */
    private static final float TOP = 1, UNDER = 0.74F, NORTH_SOUTH = 0.9F, WEST_EAST = 0.82F;
    /**
     * Its trail: this wide at the drop (of its own width), this clear there (of 1); what of it went slower than
     * {@code TRAIL_SLOW} blocks a tick is not seen at all, what went {@code TRAIL_FAST} or more, all of it.
     */
    private static final float TRAIL_WIDE = 0.55F, TRAIL_ALPHA = 0.85F, TRAIL_SLOW = 0.03F, TRAIL_FAST = 0.14F;
    /** (Where in its picture its trail and its halo take their colour: the middle of its solid inside.) */
    private static final float SOLID_U = 0.75F, SOLID_V = 0.5F;
    /** For tests: how many have been drawn so far, how wide the last one was (blocks), and how many pieces of trail have been drawn. */
    private static int drawn, trailed;
    private static float lastWide;
    /** How many are kept to be drawn in a frame at the most (juice/JuiceDrops lets forty lie at a time). */
    private static final int MOST_LATER = 256;

    public JuiceDropRenderer(EntityRendererProvider.Context context) {
        super(context);
        // (What glows has no shadow under it.)
        shadowRadius = 0;
        shadowStrength = 0;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(JuiceEntities.JUICE_DROP.get(), JuiceDropRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(JuiceDropEntity drop) {
        return TEXTURE;
    }

    /** (Its trail reaches back from it: seen as long as where it has just been may be.) */
    @Override
    public boolean shouldRender(JuiceDropEntity drop, Frustum frustum, double x, double y, double z) {
        return drop.shouldRender(x, y, z) && frustum.isVisible(drop.getBoundingBoxForCulling().inflate(4));
    }

    /** How wide a drop of that much JUICE is as it falls (blocks). */
    public static float wide(int amount) {
        return SMALLEST + PER_POINT * (Mth.clamp(amount, 1, JuiceDropEntity.MOST) - 1);
    }

    /**
     * A drop as the game gave it to be drawn, kept until the rest of the level's things are (see {@link #onRenderLevel}):
     * where ({@code at}: its own place before the camera, as the game had it then), which, at what moment of its tick, how
     * wide and tall, how old, how long it still has; in which frame.
     */
    private record Later(PoseStack.Pose at, JuiceDropEntity drop, float partialTick, float wide, float tall, float age, float left, long frame) {
    }

    private static final List<Later> LATER = new ArrayList<>();
    /** For tests: drawn at once, with the level's creatures, as they were (to see what that did: under the Vast Forest's ground). */
    public static boolean atOnceForTests;
    /**
     * For tests: one that lies on the ground drawn with its underside in the ground's own plane, as it was ({@link #UNDER_AS_WAS}:
     * to see what that did: a flicker), or with none ({@link #UNDER_NONE}: to see, beside it, what is seen of its underside as
     * it is drawn now); 0: as it is.
     */
    public static int underForTests;
    public static final int UNDER_AS_WAS = 1, UNDER_NONE = 2;
    /**
     * How far over the ground the underside of one lying on it is drawn (blocks): a quarter of one of the ground's own
     * pixels: nothing to the eye, its sides standing on the ground all the same, and thousands of times what the game needs
     * between two faces to tell which is the nearer from as far as a drop is seen at all.
     */
    private static final float UNDER_UP = 1 / 256F;

    @Override
    public void render(JuiceDropEntity drop, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = drop.age() + partialTick, side = wide(drop.amount());
        // Settled where it landed: flat and wide, over a few ticks; a slow tremble while it lies.
        float flat = drop.drawnIn() ? 0 : FollowUpMotion.ease((drop.lain() + (drop.lain() > 0 ? partialTick : 0)) / 4F);
        float wide = side * (1 + 0.3F * flat), tall = side * (1 - 0.45F * flat);
        tall *= 1 + 0.04F * flat * Mth.sin(age * 0.25F + drop.getId());
        // Drawn in: smaller, on its way. Its last moments: shrinking away.
        float left = JuiceDropEntity.LIFE - age, size = (drop.drawnIn() ? 0.75F : 1) * Mth.clamp(left / JuiceDropEntity.GOES, 0, 1);
        if (size <= 0.01F) {
            return;
        }
        // Not drawn now, with the level's creatures, but after what is drawn after them (the user's: "las gotas de juice
        // del suelo se renderizan por debajo de cosas como el suelo del vast forest"): what glows as it does is drawn
        // without a word to the game of how near it is (RenderType.entityTranslucentEmissive writes no depth), so whatever
        // is drawn later where it is goes over it, be it nearer or further; and the Vast Forest's ground, BLACK SPACE's
        // floors and the like are drawn later: with the level's block entities (client/HeadspaceAnchorRenderer), which come
        // after its creatures. A drop lying on such ground was painted over by the ground under it.
        Later later = new Later(pose.last().copy(), drop, partialTick, wide * size, tall * size, age, left, Minecraft.getInstance().getFrameTimeNs());
        if (atOnceForTests) {
            draw(later, buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)));
        } else if (LATER.size() < MOST_LATER) {
            LATER.add(later);
        }
        super.render(drop, yaw, partialTick, pose, buffers, light);
    }

    /**
     * The drops this frame gave to be drawn, drawn: after the level's block entities (and after what else of the mod's is
     * drawn then: last of all that is), before its water and its glass, which still go over a drop behind them as they
     * should. (One kept from another frame is of a camera that is not this one any more: let go.)
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || LATER.isEmpty()) {
            return;
        }
        long frame = Minecraft.getInstance().getFrameTimeNs();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        // (Its own light: nothing of the place's, nor of which way a face looks. Asking for it here also has what was
        // being drawn until now drawn first.)
        RenderType type = RenderType.entityTranslucentEmissive(TEXTURE);
        VertexConsumer out = buffers.getBuffer(type);
        for (Later later : LATER) {
            if (later.frame == frame && !later.drop.isRemoved()) {
                draw(later, out);
            }
        }
        buffers.endBatch(type);
        LATER.clear();
    }

    private static void draw(Later later, VertexConsumer out) {
        JuiceDropEntity drop = later.drop;
        float wide = later.wide, tall = later.tall;
        PoseStack.Pose at = later.at;
        trail(drop, later.partialTick, at, out, wide, tall);
        // Lying on the ground, its underside is drawn a hair over it, not on it (the user's: "el juice dropeado al suelo
        // parece estar haciendo z fighting con el propio suelo"): it lay in the very plane of the ground's own top, and of
        // two faces in one plane the game shows now the one, now the other, in stripes, differently with every step of the
        // camera: from within a block of it the game still tells them apart, from where one who plays stands it does not
        // (its underside, seen through the rest of it, over the ground here and under it there: a flicker all over where
        // it lay). A hair over the ground it is the nearer of the two from everywhere: a drop is seen with its floor, as it
        // was meant, always. (Falling, and drawn in, it is a whole cube where it is.)
        // (Never over its own top: going out, it is next to nothing.)
        float under = !lies(drop) || underForTests == UNDER_AS_WAS ? 0 : underForTests == UNDER_NONE ? Float.NaN : Math.min(UNDER_UP, tall / 4);
        // (Its inside first: seen through its outside.)
        box(at, out, wide * CORE, tall * CORE, (tall - tall * CORE) / 2, 0.5F, 1F, 0, 1, 0xFFFFFFFF, 0);
        box(at, out, wide, tall, 0, 0, 0.5F, 0, 1, 0xB4FFFFFF, under);
        // Its halo: about it, of its solid colour, hardly there, breathing. (Lying, what of it is lower than the ground is
        // under it, not in its plane: not seen, and no flicker of it.)
        float swell = 0.5F + 0.5F * Mth.sin(later.age * HALO_SWELLS + drop.getId() * 1.7F);
        int haze = Math.round(HALO_ALPHA * (0.6F + 0.4F * swell) * Mth.clamp(later.left / JuiceDropEntity.GOES, 0, 1));
        float haloWide = wide * (HALO + 0.12F * swell), haloTall = tall * (HALO + 0.12F * swell);
        box(at, out, haloWide, haloTall, (tall - haloTall) / 2, SOLID_U, SOLID_U, SOLID_V, SOLID_V, haze << 24 | 0xFFFFFF, 0);
        drawn++;
        lastWide = wide;
    }

    /**
     * Its trail: from its middle back along where it has been (the end of each of its last ticks, and where it was between
     * the last two of them at this moment: as long whatever the moment), a square beam, each piece of it only as clear as
     * it went fast there.
     */
    private static void trail(JuiceDropEntity drop, float partialTick, PoseStack.Pose at, VertexConsumer out, float wide, float tall) {
        Vec3[] been = drop.been();
        if (been == null) {
            return;
        }
        Vec3 here = drop.getPosition(partialTick);
        int n = JuiceDropEntity.TRAIL;
        Vector3f[] points = new Vector3f[n + 1];
        float[] fast = new float[n + 1];
        points[0] = new Vector3f(0, tall / 2, 0);
        for (int k = 1; k <= n; k++) {
            Vec3 was = k < n ? been[k] : been[n + 1].lerp(been[n], partialTick);
            points[k] = new Vector3f((float) (was.x - here.x), (float) (was.y - here.y) + tall / 2, (float) (was.z - here.z));
            // (How fast it went there: over the tick that ended there.)
            fast[k] = Mth.clamp(((float) been[k - 1].distanceTo(been[k]) - TRAIL_SLOW) / (TRAIL_FAST - TRAIL_SLOW), 0, 1);
        }
        fast[0] = fast[1];
        for (int k = 0; k < n; k++) {
            float near = 1 - (float) k / n, far = 1 - (float) (k + 1) / n;
            float a0 = TRAIL_ALPHA * near * fast[k], a1 = TRAIL_ALPHA * far * fast[k + 1];
            if (a0 <= 0.01F && a1 <= 0.01F) {
                continue;
            }
            Vector3f from = points[k], to = points[k + 1], along = new Vector3f(to).sub(from);
            if (along.lengthSquared() < 1e-8F) {
                continue;
            }
            along.normalize();
            Vector3f aside = Math.abs(along.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            Vector3f across = new Vector3f(along).cross(aside).normalize(), over = new Vector3f(across).cross(along).normalize();
            float r0 = wide * TRAIL_WIDE / 2 * (0.25F + 0.75F * near), r1 = wide * TRAIL_WIDE / 2 * (0.25F + 0.75F * far);
            // Its four sides: each a strip from one end's edge to the other's.
            for (int s = 0; s < 4; s++) {
                Vector3f u = s % 2 == 0 ? across : over, w = s % 2 == 0 ? over : across;
                float us = s < 2 ? 1 : -1;
                Vector3f normal = new Vector3f(u).mul(us);
                trailPoint(out, at, from, u, w, us * r0, -r0, a0, normal);
                trailPoint(out, at, from, u, w, us * r0, r0, a0, normal);
                trailPoint(out, at, to, u, w, us * r1, r1, a1, normal);
                trailPoint(out, at, to, u, w, us * r1, -r1, a1, normal);
            }
            trailed++;
        }
    }

    /** (Its way of looking, {@code normal}, is not told to the game: up, as all of it, for none of it to be shaded.) */
    private static void trailPoint(VertexConsumer out, PoseStack.Pose at, Vector3f middle, Vector3f u, Vector3f w, float byU, float byW, float alpha, Vector3f normal) {
        out.addVertex(at, middle.x + u.x * byU + w.x * byW, middle.y + u.y * byU + w.y * byW, middle.z + u.z * byU + w.z * byW)
                .setColor(1, 1, 1, Mth.clamp(alpha, 0, 1)).setUv(SOLID_U, SOLID_V).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT)
                .setNormal(at, 0, 1, 0);
    }

    /** Whether it lies on the ground now: landed, not on its way to anyone. */
    private static boolean lies(JuiceDropEntity drop) {
        return drop.lain() > 0 && !drop.drawnIn();
    }

    /**
     * A box {@code wide} by {@code tall} standing {@code up} over where it is, each face that picture ({@code u0} to
     * {@code u1} of the texture's width, {@code v0} to {@code v1} of its height), each as bright as a face that looks that
     * way is of itself; its underside {@code under} over the foot of its sides (not a number: no underside).
     */
    private static void box(PoseStack.Pose at, VertexConsumer out, float wide, float tall, float up, float u0, float u1, float v0, float v1, int colour, float under) {
        float h = wide / 2, y0 = up, y1 = up + tall;
        // Up, down (if it has an underside), north, south, west, east.
        face(out, at, -h, y1, -h, -h, y1, h, h, y1, h, h, y1, -h, 0, 1, 0, u0, u1, v0, v1, shade(colour, TOP));
        if (!Float.isNaN(under)) {
            float yu = y0 + under;
            face(out, at, -h, yu, h, -h, yu, -h, h, yu, -h, h, yu, h, 0, -1, 0, u0, u1, v0, v1, shade(colour, UNDER));
        }
        face(out, at, h, y1, -h, h, y0, -h, -h, y0, -h, -h, y1, -h, 0, 0, -1, u0, u1, v0, v1, shade(colour, NORTH_SOUTH));
        face(out, at, -h, y1, h, -h, y0, h, h, y0, h, h, y1, h, 0, 0, 1, u0, u1, v0, v1, shade(colour, NORTH_SOUTH));
        face(out, at, -h, y1, -h, -h, y0, -h, -h, y0, h, -h, y1, h, -1, 0, 0, u0, u1, v0, v1, shade(colour, WEST_EAST));
        face(out, at, h, y1, h, h, y0, h, h, y0, -h, h, y1, -h, 1, 0, 0, u0, u1, v0, v1, shade(colour, WEST_EAST));
    }

    /** That colour, its red, green and blue that much of what they were (its clearness as it was). */
    private static int shade(int colour, float by) {
        int r = Math.round((colour >> 16 & 255) * by), g = Math.round((colour >> 8 & 255) * by), b = Math.round((colour & 255) * by);
        return colour & 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void face(VertexConsumer out, PoseStack.Pose at, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                             float dx, float dy, float dz, float nx, float ny, float nz, float u0, float u1, float v0, float v1, int colour) {
        out.addVertex(at, ax, ay, az).setColor(colour).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT).setNormal(at, 0, 1, 0);
        out.addVertex(at, bx, by, bz).setColor(colour).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT).setNormal(at, 0, 1, 0);
        out.addVertex(at, cx, cy, cz).setColor(colour).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT).setNormal(at, 0, 1, 0);
        out.addVertex(at, dx, dy, dz).setColor(colour).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIT).setNormal(at, 0, 1, 0);
    }

    /** For tests: {how many have been drawn so far, how wide the last one was (thousandths of a block)}. */
    public static int[] drawnForTests() {
        return new int[]{drawn, Math.round(lastWide * 1000)};
    }

    /** For tests: how many pieces of trail have been drawn so far. */
    public static int trailedForTests() {
        return trailed;
    }
}
