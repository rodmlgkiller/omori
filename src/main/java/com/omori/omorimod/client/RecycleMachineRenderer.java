package com.omori.omorimod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.omori.omorimod.recycle.RecycleMachine;
import com.omori.omorimod.recycle.RecycleMachineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The RECYCLING MACHINE in 3D (recycle/RecycleMachine): its boxes (recycle/machine.json, tools/RecycleMachine),
 * their fronts the frame of OMORI's drawing playing. Idle, its screen dark; lit while things fly in; recycling, OMORI's
 * frames in turn (its screen, and its jiggle: stretched, as it is, squashed), its screen's wave after the ding, shaking
 * with the rumble. Squeezed a moment as each thing goes in. The things flying into its chute, round and round, smaller
 * and smaller.
 */
public class RecycleMachineRenderer implements BlockEntityRenderer<RecycleMachineBlockEntity> {

    private static final ResourceLocation MODEL = OmoriSprites.rl("recycle/machine.json");
    /**
     * OMORI's frames while it recycles (CE 404: (1, 0), (2, 0), (0, 1), (1, 1), 6 frames each, 2 ticks), its jiggle with
     * each (stretched, squashed). Its stretched and squashed frames are drawn so, their pixels elsewhere: those two
     * show the lit one's pixels, the model itself stretched and squashed.
     */
    private static final int[][] TUNE_FRAMES = {{1, 0}, {1, 0}, {0, 1}, {0, 1}};
    private static final float[] TUNE_STRETCH = {0, 1, 0, -1};
    /** After the ding: its screen's wave (3 frames each, a tick). */
    private static final int[][] WAVE_FRAMES = {{2, 3}, {1, 3}, {0, 3}, {2, 2}, {0, 2}, {1, 2}};
    /** How long (ticks) a thing going in squeezes it. */
    private static final float SWALLOW_TICKS = 6;
    /** How long (ticks) it takes to glitch into being (ForestStory: the first time it is there). */
    public static final int APPEAR_TICKS = 100;

    private record Box(float x0, float y0, float z0, float x1, float y1, float z1, float[][] faces) {
    }

    private static List<Box> boxes;
    private static ResourceLocation texture;
    private static float size = 512, frame = 64;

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
            size = json.get("size").getAsFloat();
            frame = json.get("frame").getAsFloat();
            String[] names = {"south", "north", "west", "east", "up", "down"};
            for (JsonElement e : json.getAsJsonArray("boxes")) {
                JsonObject b = e.getAsJsonObject();
                JsonArray from = b.getAsJsonArray("from"), to = b.getAsJsonArray("to");
                JsonObject faces = b.getAsJsonObject("faces");
                float[][] uv = new float[names.length][];
                for (int i = 0; i < names.length; i++) {
                    if (faces.has(names[i])) {
                        JsonArray f = faces.getAsJsonArray(names[i]);
                        uv[i] = new float[]{f.get(0).getAsFloat(), f.get(1).getAsFloat(), f.get(2).getAsFloat(), f.get(3).getAsFloat(), f.get(4).getAsFloat()};
                    }
                }
                boxes.add(new Box(from.get(0).getAsFloat(), from.get(1).getAsFloat(), from.get(2).getAsFloat(),
                        to.get(0).getAsFloat(), to.get(1).getAsFloat(), to.get(2).getAsFloat(), uv));
            }
        } catch (Exception ex) {
            LogUtils.getLogger().error("RECYCLING MACHINE: can't read its model", ex);
        }
        return boxes;
    }

    /** The frame of OMORI's drawing it shows now (column, row), and how it jiggles (+1 stretched, -1 squashed). */
    static float[] look(RecycleMachineBlockEntity machine, float now) {
        long started = machine.recycling();
        boolean lit = !machine.flights.isEmpty() || now - machine.swallowed < 20;
        if (started >= 0) {
            float t = now - started;
            if (t < RecycleMachine.BEEP_AT) {
                return new float[]{lit ? 1 : 0, 0, 0};
            }
            if (t < RecycleMachine.TUNE_AT) {
                return new float[]{1, 0, 0};
            }
            if (t < RecycleMachine.TUNE_AT + RecycleMachine.TUNE_TICKS) {
                int i = (int) ((t - RecycleMachine.TUNE_AT) / 2) % TUNE_FRAMES.length;
                return new float[]{TUNE_FRAMES[i][0], TUNE_FRAMES[i][1], TUNE_STRETCH[i]};
            }
            if (t < RecycleMachine.DING_AT) {
                return new float[]{1, 0, 0};
            }
            if (t < RecycleMachine.WAVE_AT) {
                return new float[]{2, 3, 0};
            }
            if (t < RecycleMachine.WAVE_AT + WAVE_FRAMES.length) {
                int[] f = WAVE_FRAMES[(int) (t - RecycleMachine.WAVE_AT)];
                return new float[]{f[0], f[1], 0};
            }
            return new float[]{0, 0, 0};
        }
        return new float[]{lit ? 1 : 0, 0, 0};
    }

    @Override
    public void render(RecycleMachineBlockEntity machine, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<Box> model = boxes();
        if (model.isEmpty() || machine.getLevel() == null) {
            return;
        }
        float now = machine.getLevel().getGameTime() + partialTick;
        float[] look = look(machine, now);
        BlockPos pos = machine.getBlockPos();
        // Glitching into being: there and not, jumping aside, stretched, its screen any of its frames, red or cyan.
        float appear = machine.appeared() >= 0 ? (now - machine.appeared()) / APPEAR_TICKS : 1;
        int tint = 0xFFFFFF;
        float jumpX = 0, jumpZ = 0, tall = 1;
        boolean shown = true;
        if (appear < 1) {
            float k = Mth.clamp(appear, 0, 1);
            java.util.Random r = new java.util.Random((long) (now / 1.5F) * 0x9E3779B97F4A7C15L);
            shown = r.nextFloat() < 0.25F + 0.75F * k * k;
            jumpX = (r.nextFloat() - 0.5F) * 14 * (1 - k);
            jumpZ = (r.nextFloat() - 0.5F) * 6 * (1 - k);
            tall = 1 + (r.nextFloat() - 0.5F) * 0.6F * (1 - k);
            tint = r.nextFloat() < 0.4F * (1 - k) ? (r.nextBoolean() ? 0xFF2B4E : 0x2BF6FF) : 0xFFFFFF;
            look = new float[]{r.nextInt(3), r.nextInt(4), 0};
        } else if (machine.appeared() >= 0 && appear < 1.6F) {
            // (Settled, still flickering a little.)
            java.util.Random r = new java.util.Random((long) (now / 2) * 0x9E3779B97F4A7C15L);
            jumpX = r.nextInt(5) == 0 ? (r.nextFloat() - 0.5F) * 3 : 0;
        }
        Vec3 front = RecycleMachine.world(RecycleMachine.MIDDLE_PX, 0, 0);
        pose.pushPose();
        pose.translate(front.x - pos.getX(), front.y - pos.getY(), front.z - pos.getZ());
        pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(RecycleMachine.FACING.getStepX(), RecycleMachine.FACING.getStepZ()))));
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        // Its jiggle (OMORI's frames), squeezed as something goes in, shaking with the rumble: about its middle, on the ground.
        float swallow = now - machine.swallowed < SWALLOW_TICKS ? Mth.sin(Mth.PI * (now - machine.swallowed) / SWALLOW_TICKS) : 0;
        float stretch = look[2] * 0.045F - swallow * 0.13F;
        float wide = 1 - stretch * 0.55F;
        pose.translate(0, 0, -14);
        if (machine.recycling() >= 0) {
            float t = now - machine.recycling();
            if (t >= RecycleMachine.RUMBLE_AT && t < RecycleMachine.RUMBLE_AT + 30) {
                long tick = (long) t;
                pose.translate(((tick * 7919) % 5 - 2) * 0.35F, 0, ((tick * 104729) % 5 - 2) * 0.35F);
            }
        }
        pose.scale(wide, 1 + stretch, wide);
        pose.translate(-RecycleMachine.MIDDLE_PX + jumpX, 0, 14 + jumpZ);
        pose.scale(1, tall, 1);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        Matrix4f m = pose.last().pose();
        float du = look[0] * frame, dv = look[1] * frame;
        for (Box b : shown ? model : List.<Box>of()) {
            for (int f = 0; f < b.faces.length; f++) {
                float[] uv = b.faces[f];
                if (uv == null) continue;
                float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
                if (uv[4] > 0) {
                    u0 += du;
                    u1 += du;
                    v0 += dv;
                    v1 += dv;
                }
                face(consumer, pose, m, b, f, u0 / size, v0 / size, u1 / size, v1 / size, tint);
            }
        }
        pose.popPose();
        // What is flying in.
        Vec3 hole = RecycleMachine.hole();
        for (RecycleMachineBlockEntity.Flight flight : machine.flights) {
            float t = Mth.clamp((now - flight.start()) / RecycleMachine.FLIGHT_TICKS, 0, 1);
            Vec3 at = flying(flight.from(), hole, t);
            pose.pushPose();
            pose.translate(at.x - pos.getX(), at.y - pos.getY(), at.z - pos.getZ());
            pose.mulPose(Axis.YP.rotationDegrees(t * 900 + flight.start() * 37 % 360));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 9) * 25));
            float scale = 0.9F * (t < 0.7F ? 1 : 1 - (t - 0.7F) / 0.3F * 0.8F);
            pose.scale(scale, scale, scale);
            Minecraft.getInstance().getItemRenderer().renderStatic(flight.item(), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, pose, buffers, machine.getLevel(), (int) flight.start());
            pose.popPose();
        }
    }

    /**
     * Where something flying in is ({@code t}: 0 setting off, 1 in): up in an arc, slowly at first, drawn in faster
     * and faster.
     */
    static Vec3 flying(Vec3 from, Vec3 to, float t) {
        float s = t * t * (2 - t) * 0.35F + t * t * 0.65F;
        Vec3 mid = from.add(to).scale(0.5).add(0, 1 + from.distanceTo(to) * 0.15, 0);
        Vec3 a = from.lerp(mid, s), b = mid.lerp(to, s);
        return a.lerp(b, s);
    }

    /** Lit as drawn on its front and top; its sides, back and underside darker (the Vast Forest's light). */
    private static final float[] SHADE = {1, 0.62F, 0.84F, 0.72F, 1, 0.55F};

    private static void face(VertexConsumer c, PoseStack pose, Matrix4f m, Box b, int f, float u0, float v0, float u1, float v1, int tint) {
        float x0 = b.x0, y0 = b.y0, z0 = b.z0, x1 = b.x1, y1 = b.y1, z1 = b.z1;
        int color = 0xFF000000 | (int) (SHADE[f] * (tint >> 16 & 255)) << 16 | (int) (SHADE[f] * (tint >> 8 & 255)) << 8 | (int) (SHADE[f] * (tint & 255));
        // Corners as seen from outside: top left, bottom left, bottom right, top right.
        float[][] q = switch (f) {
            case 0 -> new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
            case 1 -> new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}};
            case 2 -> new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}};
            case 3 -> new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}};
            case 4 -> new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
            default -> new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
        };
        float[][] uv = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
        for (int i = 0; i < 4; i++) {
            c.addVertex(m, q[i][0], q[i][1], q[i][2]).setColor(color).setUv(uv[i][0], uv[i][1]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(RecycleMachineBlockEntity machine) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(RecycleMachineBlockEntity machine) {
        return new AABB(RecycleMachine.hole(), RecycleMachine.hole()).inflate(8);
    }
}
