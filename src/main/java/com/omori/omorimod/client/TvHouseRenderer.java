package com.omori.omorimod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.headspace.TvHouseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * TV GIRL's house in 3D (headspace/TvHouseEntity): its boxes (tv_house/model.json, tools/TvHouse), an eighth of a
 * block each pixel of its drawing, its front towards where it faces, its faces shaded by which way they look. Also
 * drawn glitching (LadderClient: as it comes down on OMORI): shaken, flickering, its colours split.
 */
public class TvHouseRenderer extends EntityRenderer<TvHouseEntity> {

    private static final ResourceLocation MODEL = OmoriSprites.rl("tv_house/model.json");
    /** How light each face is (south, north, west, east, up, down): as Minecraft shades blocks. */
    private static final float[] SHADE = {1, 0.75F, 0.8F, 0.8F, 1, 0.5F};

    private record Box(float x0, float y0, float z0, float x1, float y1, float z1, float[][] faces, float angle, float ox, float oy) {
    }

    private static List<Box> boxes;
    private static ResourceLocation texture;
    private static float texW = 256, texH = 256;

    public TvHouseRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(TvHouseEntity entity) {
        boxes();
        return texture;
    }

    @Override
    public void render(TvHouseEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        draw(pose, buffers, 1, 0, 0);
        pose.popPose();
    }

    /**
     * Its boxes at the pose's origin (its feet's middle), its front towards +z; {@code alpha} how much of it shows,
     * {@code glitch} (0..1) how much it glitches, {@code seed} which way.
     */
    public static void draw(PoseStack pose, MultiBufferSource buffers, float alpha, float glitch, long seed) {
        List<Box> list = boxes();
        if (list.isEmpty()) {
            return;
        }
        RandomSource random = RandomSource.create(seed);
        if (glitch > 0) {
            // Its colours apart (red one way, blue the other), and itself shaken.
            float split = 0.25F + glitch * 0.6F;
            pose.pushPose();
            pose.translate(split, 0, 0);
            drawBoxes(pose, buffers, list, alpha * 0.45F * glitch, 1, 0.25F, 0.3F);
            pose.translate(-2 * split, 0, 0);
            drawBoxes(pose, buffers, list, alpha * 0.45F * glitch, 0.25F, 0.6F, 1);
            pose.popPose();
            pose.pushPose();
            pose.translate((random.nextFloat() - 0.5F) * glitch * 0.8F, (random.nextFloat() - 0.5F) * glitch * 0.5F, 0);
            drawBoxes(pose, buffers, list, alpha, 1, 1, 1);
            pose.popPose();
            return;
        }
        drawBoxes(pose, buffers, list, alpha, 1, 1, 1);
    }

    private static void drawBoxes(PoseStack pose, MultiBufferSource buffers, List<Box> list, float alpha, float r, float g, float b) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(texture));
        pose.pushPose();
        pose.scale(TvHouseEntity.SCALE, TvHouseEntity.SCALE, TvHouseEntity.SCALE);
        for (Box box : list) {
            pose.pushPose();
            if (box.angle != 0) {
                pose.translate(box.ox, box.oy, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(box.angle));
                pose.translate(-box.ox, -box.oy, 0);
            }
            face(out, pose, box, 0, alpha, r, g, b);
            face(out, pose, box, 1, alpha, r, g, b);
            face(out, pose, box, 2, alpha, r, g, b);
            face(out, pose, box, 3, alpha, r, g, b);
            face(out, pose, box, 4, alpha, r, g, b);
            face(out, pose, box, 5, alpha, r, g, b);
            pose.popPose();
        }
        pose.popPose();
    }

    /** One face (0 south, 1 north, 2 west, 3 east, 4 up, 5 down), its picture upright as seen from outside. */
    private static void face(VertexConsumer out, PoseStack pose, Box b, int f, float alpha, float r, float g, float bl) {
        float[] uv = b.faces[f];
        if (uv == null) {
            return;
        }
        float u0 = uv[0] / texW, v0 = uv[1] / texH, u1 = uv[2] / texW, v1 = uv[3] / texH;
        Vector3f[] c = switch (f) {
            // (Each from its top left, as seen from outside: top left, bottom left, bottom right, top right.)
            case 0 -> new Vector3f[]{v(b.x0, b.y1, b.z1), v(b.x0, b.y0, b.z1), v(b.x1, b.y0, b.z1), v(b.x1, b.y1, b.z1)};
            case 1 -> new Vector3f[]{v(b.x1, b.y1, b.z0), v(b.x1, b.y0, b.z0), v(b.x0, b.y0, b.z0), v(b.x0, b.y1, b.z0)};
            case 2 -> new Vector3f[]{v(b.x0, b.y1, b.z0), v(b.x0, b.y0, b.z0), v(b.x0, b.y0, b.z1), v(b.x0, b.y1, b.z1)};
            case 3 -> new Vector3f[]{v(b.x1, b.y1, b.z1), v(b.x1, b.y0, b.z1), v(b.x1, b.y0, b.z0), v(b.x1, b.y1, b.z0)};
            case 4 -> new Vector3f[]{v(b.x0, b.y1, b.z0), v(b.x0, b.y1, b.z1), v(b.x1, b.y1, b.z1), v(b.x1, b.y1, b.z0)};
            default -> new Vector3f[]{v(b.x0, b.y0, b.z1), v(b.x0, b.y0, b.z0), v(b.x1, b.y0, b.z0), v(b.x1, b.y0, b.z1)};
        };
        // (Every face lit as if it looked up: shaded only by which way it does look, SHADE, not by Minecraft's lights too.)
        float nx = 0, ny = 1, nz = 0;
        float shade = SHADE[f];
        int colour = Math.round(alpha * 255) << 24 | Math.round(r * shade * 255) << 16 | Math.round(g * shade * 255) << 8 | Math.round(bl * shade * 255);
        PoseStack.Pose at = pose.last();
        Matrix4f m = at.pose();
        float[][] uvs = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
        for (int i = 0; i < 4; i++) {
            out.addVertex(m, c[i].x, c[i].y, c[i].z).setColor(colour).setUv(uvs[i][0], uvs[i][1]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(at, nx, ny, nz);
        }
    }

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /** Its model read again (resources reloaded). */
    static void forget() {
        boxes = null;
    }

    private static List<Box> boxes() {
        if (boxes != null) {
            return boxes;
        }
        boxes = new ArrayList<>();
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(MODEL)) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            texture = ResourceLocation.parse(json.get("texture").getAsString());
            texW = json.getAsJsonArray("size").get(0).getAsFloat();
            texH = json.getAsJsonArray("size").get(1).getAsFloat();
            String[] names = {"south", "north", "west", "east", "up", "down"};
            for (JsonElement e : json.getAsJsonArray("boxes")) {
                JsonObject o = e.getAsJsonObject();
                JsonArray from = o.getAsJsonArray("from"), to = o.getAsJsonArray("to");
                JsonObject faces = o.getAsJsonObject("faces");
                float[][] uv = new float[6][];
                for (int i = 0; i < 6; i++) {
                    if (faces.has(names[i])) {
                        JsonArray a = faces.getAsJsonArray(names[i]);
                        uv[i] = new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()};
                    }
                }
                float angle = 0, ox = 0, oy = 0;
                if (o.has("rotate")) {
                    JsonObject r = o.getAsJsonObject("rotate");
                    angle = r.get("angle").getAsFloat();
                    ox = r.getAsJsonArray("origin").get(0).getAsFloat();
                    oy = r.getAsJsonArray("origin").get(1).getAsFloat();
                }
                boxes.add(new Box(from.get(0).getAsFloat(), from.get(1).getAsFloat(), from.get(2).getAsFloat(),
                        to.get(0).getAsFloat(), to.get(1).getAsFloat(), to.get(2).getAsFloat(), uv, angle, ox, oy));
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("TV GIRL's house's model", e);
            texture = OmoriSprites.rl("textures/entity/tv_house.png");
        }
        return boxes;
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {

        private Registration() {
        }

        @SubscribeEvent
        public static void register(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.TV_HOUSE.get(), TvHouseRenderer::new);
        }
    }
}
