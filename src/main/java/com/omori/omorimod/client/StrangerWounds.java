package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.something.BasilSomethingRound;

import com.omori.omorimod.headspace.StrangerPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * STRANGER low in HEART (the user, 2026-12-28). After OMORI's STAB: "con el lado del ojo derecho completamente
 * destrozado del avatar no solo en sprite si no que tambien en el modelo, ahora ese lado que estara agujereado goteara
 * un liquido negro": its head drawn voxel by voxel, a jagged hole where its right eye and the side of it were, torn and
 * black inside, pieces of it hanging, black strands running out, its left eye still lit. And "saldra el something de
 * basil envuelto en su torso por el resto de la pelea": BASIL's SOMETHING ({@link BasilSomethingRound}), its mouth round
 * STRANGER's hips. Its head in cubes, as the rest of the mod.


 * <p>
 * Also says where its right eye is (for the camera of the fight's end and where OMORI's STAB goes into the black) and
 * where the drops of black blood fall from (client/StrangerDuelClient drops them).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StrangerWounds {

    private static final ResourceLocation WHITE = OmoriSprites.rl("textures/effect/white.png");
    private static final ResourceLocation SKIN = OmoriSprites.rl("textures/entity/stranger_skin_broken.png");
    /** How far down STRANGER's body (its model's pixels) the middle of its hips is. */
    private static final float HIPS = 11.4F;
    private static final RenderType EYE = RenderType.eyes(OmoriSprites.rl("textures/entity/stranger_eyes.png"));
    /**
     * How deep the hole goes into its head (pixels from its front) on its face's front, row by row from its top, column
     * by column from its right (as one facing it sees it, the left): its right eye (column 2, rows 4 and 5) gone.
     */
    private static final int[][] HOLE = {
            {0, 0, 0, 0, 0, 0, 0, 0},
            {1, 0, 0, 0, 0, 0, 0, 0},
            {3, 2, 1, 0, 0, 0, 0, 0},
            {6, 5, 4, 1, 0, 0, 0, 0},
            {7, 6, 5, 2, 0, 0, 0, 0},
            {7, 6, 4, 2, 0, 0, 0, 0},
            {3, 4, 2, 1, 0, 0, 0, 0},
            {1, 2, 0, 0, 0, 0, 0, 0}};
    /** For tests: when its broken head and its SOMETHING were last drawn (ms). */
    private static long headAt, wrapAt;
    private StrangerWounds() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer));
            }
        }
    }

    /** Its head out of the way of its broken one (drawn by the layer, on the same turns). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void hideHead(RenderLivingEvent.Pre<?, ?> event) {
        if (StrangerDuelClient.broken(event.getEntity()) && event.getRenderer().getModel() instanceof HumanoidModel<?> model) {
            model.head.visible = false;
            model.hat.visible = false;
        }
    }

    public static boolean headForTests() {
        return net.minecraft.Util.getMillis() - headAt < 250;
    }

    public static boolean wrapForTests() {
        return net.minecraft.Util.getMillis() - wrapAt < 250;
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!StrangerPlayer.is(player.getUUID()) || player.isInvisible()) {
                return;
            }
            float time = StrangerDuelClient.time(partialTick);
            boolean broken = StrangerDuelClient.broken(player);
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            StrangerDuelClient.eyeAt(world(pose, -1.5F, -3, -4));
            StrangerDuelClient.headAt(world(pose, 0, -4, 0));
            if (broken) {
                headAt = net.minecraft.Util.getMillis();
                StrangerDuelClient.dripAt(world(pose, -1.8F, -1.5F, -4.2F));
                head(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(player, 0), time);
            }
            pose.popPose();
            float wrapped = StrangerDuelClient.wrapped(player, partialTick);
            if (wrapped > 0) {
                wrapAt = net.minecraft.Util.getMillis();
                pose.pushPose();
                getParentModel().body.translateAndRotate(pose);
                // (The creature's frame: x STRANGER's left, y up from its hips, z before it; in the drawing's pixels.)
                pose.translate(0, HIPS / 16, 0);
                // (Bent far over, down on its hands and knees, it does not tip over with its torso: about its hips still.)
                float[] stoop = StrangerDuelClient.stoop(player, partialTick);
                pose.mulPose(Axis.XP.rotation(-Mth.clamp((stoop[0] - 0.6F) * 1.5F, 0, 1.2F)));
                // (Down on its knees, it draws in: smaller, a little back and lower, so STRANGER is seen past it.)
                float low = Mth.clamp((10.5F - stoop[1]) / 4.5F, 0, 1), size = 1 - 0.24F * low;
                pose.translate(0, 1.5F * low / 16, 4 * low / 16);
                pose.mulPose(Axis.XP.rotationDegrees(180));
                float scale = BasilSomethingRound.SCALE * size / 16;
                pose.scale(scale, scale, scale);
                // (Its back: what it leaves stuck in the room in its last stand comes out of there. And in that stand
                // none of its own tendrils before STRANGER's head, for whoever looks.)
                StrangerDuelClient.backAt(place(pose, BasilSomethingRound.BACK_X, BasilSomethingRound.BACK_Y, BasilSomethingRound.BACK_Z));
                Vec3 head = LastStandClient.attackAt() >= 0 && LastStandClient.stranger() == player.getId() ? StrangerDuelClient.headSeen() : null;
                BasilSomethingRound.draw(buffers, pose, time, wrapped, (stoop[1] - 1.5F * low) / size,
                        head == null ? null : head.subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()).toVector3f());

                pose.popPose();
            }
        }
    }

    private static Vec3 world(PoseStack pose, float x, float y, float z) {
        return place(pose, x / 16, y / 16, z / 16);
    }

    /** A point of the pose's own units in the world. */
    private static Vec3 place(PoseStack pose, float x, float y, float z) {
        Vector4f at = pose.last().pose().transform(new Vector4f(x, y, z, 1));
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().add(at.x, at.y, at.z);
    }

    // ---------------------------------------------------------------- its broken head

    private static boolean present(int x, int y, int z) {
        return x >= 0 && x < 8 && y >= 0 && y < 8 && z >= 0 && z < 8 && z >= HOLE[y][x];
    }

    /** Each direction of a cube's face: its way, then its four corners (0 low, 1 high, on each axis). */
    private static final int[][] DIRS = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}};

    private static void head(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float time) {
        VertexConsumer skin = buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN));
        // Its skin where it still has its own outside, its hair (the second layer) over what of it is left.
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                for (int z = 0; z < 8; z++) {
                    if (!present(x, y, z)) {
                        continue;
                    }
                    for (int[] d : DIRS) {
                        int nx = x + d[0], ny = y + d[1], nz = z + d[2];
                        if (nx >= 0 && nx < 8 && ny >= 0 && ny < 8 && nz >= 0 && nz < 8) {
                            continue;
                        }
                        float[] uv = texel(x, y, z, d, 0);
                        face(skin, pose, -4 + x, -8 + y, -4 + z, 1, 1, 1, d, uv[0], uv[1], 0xFFFFFFFF, light, overlay);
                        float[] hair = texel(x, y, z, d, 32);
                        float s = 1.125F;
                        face(skin, pose, -4.5F + x * s, -8.5F + y * s, -4.5F + z * s, s, s, s, d, hair[0], hair[1], 0xFFFFFFFF, light, overlay);
                    }
                }
            }
        }
        // Splinters of its face sticking out at the torn edge.
        shard(skin, pose, 3.6F, 2.2F, -0.7F, 0.7F, 0.9F, 1.0F, 11, 10, light, overlay);
        shard(skin, pose, 1.1F, 1.3F, -0.9F, 0.8F, 0.7F, 1.1F, 9, 9, light, overlay);
        shard(skin, pose, 3.5F, 6.1F, -0.6F, 0.6F, 1.2F, 0.8F, 11, 14, light, overlay);
        shard(skin, pose, -0.7F, 6.5F, 1.8F, 1.0F, 0.8F, 1.2F, 6, 15, light, overlay);

        VertexConsumer dark = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        // Inside the hole: black, torn and grey at its mouth, wet glints.
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                for (int z = 0; z < 8; z++) {
                    if (!present(x, y, z)) {
                        continue;
                    }
                    for (int k = 0; k < DIRS.length; k++) {
                        int[] d = DIRS[k];
                        int nx = x + d[0], ny = y + d[1], nz = z + d[2];
                        if (nx < 0 || nx >= 8 || ny < 0 || ny >= 8 || nz < 0 || nz >= 8 || present(nx, ny, nz)) {
                            continue;
                        }
                        int hash = (x * 73 + y * 151 + z * 283 + k * 37) % 11;
                        int colour = hash == 0 ? 0xFF4E4860 : z <= 1 ? 0xFF2A2433 : z <= 3 ? 0xFF100D16 : 0xFF050408;
                        face(dark, pose, -4 + x, -8 + y, -4 + z, 1, 1, 1, d, 0.5F, 0.5F, colour, light, overlay);
                    }
                }
            }
        }
        // Its torn edge, pale, round the hole on its face (seen in the stage's dark).
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                if (HOLE[y][x] != 0) {
                    continue;
                }
                int colour = (x * 7 + y * 3) % 4 == 0 ? 0xFF5C5272 : 0xFF8B819E;
                if (x > 0 && HOLE[y][x - 1] > 0) {
                    box(dark, pose, -4 + x - 0.05F, -8 + y, -4.56F, 0.3F, 1, 0.06F, colour, LightTexture.FULL_BRIGHT, overlay);
                }
                if (y > 0 && HOLE[y - 1][x] > 0) {
                    box(dark, pose, -4 + x, -8 + y - 0.05F, -4.56F, 1, 0.3F, 0.06F, colour, LightTexture.FULL_BRIGHT, overlay);
                }
                if (y < 7 && HOLE[y + 1][x] > 0) {
                    box(dark, pose, -4 + x, -8 + y + 0.75F, -4.56F, 1, 0.3F, 0.06F, colour, LightTexture.FULL_BRIGHT, overlay);
                }
            }
        }
        // Black running out of it: strands lengthening and letting go, a glint on each.
        strand(dark, pose, 1.3F, 6.6F, 1.6F, 0.022F, 0, time, light, overlay);
        strand(dark, pose, 2.5F, 6.1F, 2.6F, 0.017F, 0.4F, time, light, overlay);
        strand(dark, pose, 3.5F, 5.2F, 1.0F, 0.013F, 0.7F, time, light, overlay);
        strand(dark, pose, 0.3F, 7.2F, 1.2F, 0.019F, 0.55F, time, light, overlay);
        // Pooled at the bottom of the hole.
        box(dark, pose, -3.4F, -1.55F, -3.2F, 1.8F, 0.55F, 2.4F, 0xFF08060C, light, overlay);
        box(dark, pose, -2.9F, -1.75F, -3.3F, 0.4F, 0.25F, 0.3F, 0xFF6A6280, light, overlay);

        // Its left eye, still lit.
        VertexConsumer eye = buffers.getBuffer(EYE);
        face(eye, pose, 1, -4, -4.01F, 1, 1, 1, DIRS[0], 13.5F / 64, 12.5F / 64, 0xFFFFFFFF, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        face(eye, pose, 1, -3, -4.01F, 1, 1, 1, DIRS[0], 13.5F / 64, 13.5F / 64, 0xFFFFFFFF, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    /** The middle of the skin's texel that voxel's face that way shows ({@code second}: 32 for the hair's). */
    private static float[] texel(int x, int y, int z, int[] d, int second) {
        int u, v;
        if (d[2] < 0) {
            u = 8 + x;
            v = 8 + y;
        } else if (d[2] > 0) {
            u = 31 - x;
            v = 8 + y;
        } else if (d[0] < 0) {
            u = 7 - z;
            v = 8 + y;
        } else if (d[0] > 0) {
            u = 16 + z;
            v = 8 + y;
        } else if (d[1] < 0) {
            u = 8 + x;
            v = 7 - z;
        } else {
            u = 16 + x;
            v = 7 - z;
        }
        return new float[]{(u + second + 0.5F) / 64, (v + 0.5F) / 64};
    }

    /** A splinter at voxel place (x, y, z) from the head's low corner, its skin one texel of its face. */
    private static void shard(VertexConsumer out, PoseStack pose, float x, float y, float z, float w, float h, float d, int u, int v, int light,
                              int overlay) {
        float tu = (u + 0.5F) / 64, tv = (v + 0.5F) / 64;
        for (int[] dir : DIRS) {
            face(out, pose, -4 + x, -8 + y, -4 + z, w, h, d, dir, tu, tv, 0xFFFFFFFF, light, overlay);
        }
    }

    /** A strand of black down its face from voxel place (x, y): {@code length} long and growing, then let go. */
    private static void strand(VertexConsumer out, PoseStack pose, float x, float y, float length, float fast, float offset, float time, int light,
                               int overlay) {
        float phase = (time * fast + offset) % 1;
        float grown = length * (0.45F + 0.55F * Math.min(1, phase * 1.25F));
        box(out, pose, -4 + x, -8 + y, -4.35F, 0.45F, grown, 0.35F, 0xFF060509, light, overlay);
        float drop = phase < 0.8F ? 0 : (phase - 0.8F) * 9;
        box(out, pose, -4.12F + x, -8 + y + grown - 0.35F + drop, -4.45F, 0.7F, 0.75F, 0.5F, 0xFF0A080F, light, overlay);
        box(out, pose, -3.95F + x, -8 + y + grown - 0.2F + drop, -4.5F, 0.2F, 0.2F, 0.1F, 0xFF7C748E, light, overlay);
    }

    // ---------------------------------------------------------------- cubes

    /** A box (model pixels): its low corner and size, one colour. */
    private static void box(VertexConsumer out, PoseStack pose, float x, float y, float z, float w, float h, float d, int colour, int light,
                            int overlay) {
        for (int[] dir : DIRS) {
            face(out, pose, x, y, z, w, h, d, dir, 0.5F, 0.5F, colour, light, overlay);
        }
    }

    /** The face that way of the box at (x, y, z) of size (w, h, d), one texel of the texture all over it. */
    private static void face(VertexConsumer out, PoseStack pose, float x, float y, float z, float w, float h, float d, int[] dir, float u, float v,
                             int colour, int light, int overlay) {
        float x1 = x + w, y1 = y + h, z1 = z + d;
        Vector3f a, b, c, e;
        if (dir[2] != 0) {
            float at = dir[2] < 0 ? z : z1;
            a = new Vector3f(x, y, at);
            b = new Vector3f(x1, y, at);
            c = new Vector3f(x1, y1, at);
            e = new Vector3f(x, y1, at);
        } else if (dir[0] != 0) {
            float at = dir[0] < 0 ? x : x1;
            a = new Vector3f(at, y, z);
            b = new Vector3f(at, y, z1);
            c = new Vector3f(at, y1, z1);
            e = new Vector3f(at, y1, z);
        } else {
            float at = dir[1] < 0 ? y : y1;
            a = new Vector3f(x, at, z);
            b = new Vector3f(x1, at, z);
            c = new Vector3f(x1, at, z1);
            e = new Vector3f(x, at, z1);
        }
        // (Wound to be seen from outside: its eyes' render type culls.)
        Vector3f normal = new Vector3f(dir[0], dir[1], dir[2]);
        if (dir[2] < 0 || dir[0] > 0 || dir[1] > 0) {
            quad(out, pose, e, c, b, a, normal, u, v, colour, light, overlay);
        } else {
            quad(out, pose, a, b, c, e, normal, u, v, colour, light, overlay);
        }
    }

    private static void quad(VertexConsumer out, PoseStack pose, Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f normal, float u, float v,
                             int colour, int light, int overlay) {
        vertex(out, pose, a, normal, u, v, colour, light, overlay);
        vertex(out, pose, b, normal, u, v, colour, light, overlay);
        vertex(out, pose, c, normal, u, v, colour, light, overlay);
        vertex(out, pose, d, normal, u, v, colour, light, overlay);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, Vector3f at, Vector3f normal, float u, float v, int colour, int light, int overlay) {
        out.addVertex(pose.last(), at.x / 16, at.y / 16, at.z / 16).setColor(colour).setUv(u, v).setOverlay(overlay).setLight(light)
                .setNormal(pose.last(), normal.x, normal.y, normal.z);
    }
}
