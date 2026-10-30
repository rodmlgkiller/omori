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
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TV GIRL's house in 3D (headspace/TvHouseEntity): its boxes (tv_house/model.json, tools/TvHouse), a sixteenth of a
 * block each pixel, its front towards where it faces, its faces shaded by which way they look; its screen sunk in its
 * frame, showing a picture (its frames in turn) under its glass: its colour bars, or TV GIRL in her room (its screens
 * moving; she over it doing one thing after another, tv_house/tv_girl.json; heard, over and over: AMB_tvgirl), static a
 * moment as it changes. Shaken a little when touched. Also drawn glitching (LadderClient: as it comes down on OMORI):
 * shaken, flickering, its colours split.
 */
public class TvHouseRenderer extends EntityRenderer<TvHouseEntity> {

    private static final ResourceLocation MODEL = OmoriSprites.rl("tv_house/model.json");
    /** TV GIRL on its screen: her room, what she does over it (hand-written, not tools/TvHouse's). */
    private static final ResourceLocation GIRL = OmoriSprites.rl("tv_house/tv_girl.json");
    /** How light each face is (south, north, west, east, up, down): as Minecraft shades blocks. */
    private static final float[] SHADE = {1, 0.75F, 0.8F, 0.8F, 1, 0.5F};
    /** The glass this far (pixels) out over the picture; TV GIRL's sprite, between. */
    private static final float GLASS_OUT = 0.1F, ACTION_OUT = 0.05F;
    /** What TV GIRL did last drawn (for tests), or null. */
    @Nullable
    private static String acting;
    /** What its screen shows, by TvHouseEntity's SCREEN. */
    public static final String BARS = "bars", STATIC = "static", TV_GIRL = "tv_girl";

    private record Box(float x0, float y0, float z0, float x1, float y1, float z1, float[][] faces, float angle, float ox, float oy) {
    }

    /**
     * A picture its screen shows: its frames one under the other, each this many ticks; how big one is (its own pixels:
     * where TV GIRL's actions are drawn over it), and those (none but over her room).
     */
    private record Picture(ResourceLocation texture, int frames, int ticks, float width, float height, List<Action> actions) {
    }

    /**
     * Something TV GIRL does over her room (tv_house/tv_girl.json): her sprite's frames (one under the other, each this many
     * ticks, each w x h of the room's pixels), its top left from (x, y) to (toX, toY) over its length (ticks), mirrored or
     * not.
     */
    private record Action(String name, ResourceLocation texture, int frames, int ticks, float w, float h, float x, float y,
                          float toX, float toY, int length, boolean flip) {
    }

    private static List<Box> boxes;
    private static ResourceLocation texture;
    private static float texW = 256, texH = 256;
    /** Its screen (pixels): across, up, how far out; its glass. */
    private static float screenX0, screenY0, screenX1, screenY1, screenZ;
    @Nullable
    private static ResourceLocation glass;
    private static final Map<String, Picture> PICTURES = new HashMap<>();
    /** TV GIRL heard from each house (its entity id) now. */
    private static final Map<Integer, GirlHeard> HEARD = new HashMap<>();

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
        float age = entity.tickCount + partialTick;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        // Touched: rocking on its feet a little, less and less.
        float shaken = age - entity.shakenAt;
        if (shaken >= 0 && shaken < TvHouseEntity.SHAKE_TICKS) {
            float k = 1 - shaken / TvHouseEntity.SHAKE_TICKS;
            pose.translate(Mth.sin(age * 2.9F) * 0.04F * k, Math.abs(Mth.sin(age * 4.1F)) * 0.03F * k, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 2.3F) * 1.8F * k));
        }
        float switching = age - entity.switchedAt;
        String picture = switching >= 0 && switching < TvHouseEntity.SWITCH_TICKS ? STATIC
                : entity.screen() == TvHouseEntity.TV_GIRL ? TV_GIRL : BARS;
        draw(pose, buffers, 1, 0, 0, picture, age, switching - TvHouseEntity.SWITCH_TICKS);
        pose.popPose();
        if (entity.screen() == TvHouseEntity.TV_GIRL) {
            GirlHeard heard = HEARD.get(entity.getId());
            if (heard == null || heard.house != entity || !Minecraft.getInstance().getSoundManager().isActive(heard)) {
                heard = new GirlHeard(entity);
                HEARD.put(entity.getId(), heard);
                Minecraft.getInstance().getSoundManager().play(heard);
            }
        }
    }

    /**
     * Its boxes at the pose's origin (its feet's middle), its front towards +z, its screen showing {@code picture} (BARS,
     * STATIC, TV_GIRL; its frame by {@code ticks}; what TV GIRL does by {@code shownFor}, the ticks since she came on);
     * {@code alpha} how much of it shows, {@code glitch} (0..1) how much it glitches, {@code seed} which way.
     */
    public static void draw(PoseStack pose, MultiBufferSource buffers, float alpha, float glitch, long seed, String picture, float ticks,
                            float shownFor) {
        List<Box> list = boxes();
        if (list.isEmpty()) {
            return;
        }
        RandomSource random = RandomSource.create(seed);
        if (glitch > 0) {
            // Its colours apart (red one way, blue the other), and itself shaken.
            float split = 0.12F + glitch * 0.3F;
            pose.pushPose();
            pose.translate(split, 0, 0);
            drawBoxes(pose, buffers, list, alpha * 0.45F * glitch, 1, 0.25F, 0.3F);
            pose.translate(-2 * split, 0, 0);
            drawBoxes(pose, buffers, list, alpha * 0.45F * glitch, 0.25F, 0.6F, 1);
            pose.popPose();
            pose.pushPose();
            pose.translate((random.nextFloat() - 0.5F) * glitch * 0.4F, (random.nextFloat() - 0.5F) * glitch * 0.25F, 0);
            drawBoxes(pose, buffers, list, alpha, 1, 1, 1);
            drawScreen(pose, buffers, random.nextFloat() < glitch * 0.5F ? STATIC : picture, ticks, shownFor, alpha);
            pose.popPose();
            return;
        }
        drawBoxes(pose, buffers, list, alpha, 1, 1, 1);
        drawScreen(pose, buffers, picture, ticks, shownFor, alpha);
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
            for (int f = 0; f < 6; f++) {
                face(out, pose, box, f, alpha, r, g, b);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * Its screen: the picture's frame for now (static: one at random each tick), what TV GIRL is doing over her room, the
     * glass over it all. (Each drawn when asked for: the picture first, the glass last, in front.)
     */
    private static void drawScreen(PoseStack pose, MultiBufferSource buffers, String name, float ticks, float shownFor, float alpha) {
        Picture picture = PICTURES.get(name);
        if (picture == null) {
            // (Nothing for it: its bars.)
            picture = PICTURES.get(BARS);
            if (picture == null) {
                return;
            }
        }
        int tick = Mth.floor(ticks);
        int frame = STATIC.equals(name) ? Math.floorMod(tick * 7 + (tick >> 1) * 3, picture.frames) : Math.floorMod(tick / picture.ticks, picture.frames);
        pose.pushPose();
        pose.scale(TvHouseEntity.SCALE, TvHouseEntity.SCALE, TvHouseEntity.SCALE);
        quad(buffers.getBuffer(RenderType.entityTranslucent(picture.texture)), pose, screenX0, screenY0, screenX1, screenY1, screenZ,
                0, frame / (float) picture.frames, 1, (frame + 1) / (float) picture.frames, alpha);
        if (!picture.actions.isEmpty()) {
            drawActing(pose, buffers, picture, Math.max(0, shownFor), alpha);
        }
        if (glass != null) {
            quad(buffers.getBuffer(RenderType.entityTranslucent(glass)), pose, screenX0, screenY0, screenX1, screenY1, screenZ + GLASS_OUT, 0, 0, 1, 1, alpha);
        }
        pose.popPose();
    }

    /**
     * TV GIRL over her room: her actions one after the other, over and over, from when she came on ({@code shownFor}
     * ticks ago); the one now, its frame, where it has got to; as much of it as is on the screen.
     */
    private static void drawActing(PoseStack pose, MultiBufferSource buffers, Picture room, float shownFor, float alpha) {
        int total = 0;
        for (Action a : room.actions) {
            total += a.length;
        }
        float t = shownFor % total;
        Action now = room.actions.get(room.actions.size() - 1);
        for (Action a : room.actions) {
            if (t < a.length) {
                now = a;
                break;
            }
            t -= a.length;
        }
        acting = now.name;
        float k = Mth.clamp(t / now.length, 0, 1);
        float x = Mth.lerp(k, now.x, now.toX), y = Mth.lerp(k, now.y, now.toY);
        int frame = Math.floorMod(Mth.floor(t) / now.ticks, now.frames);
        // (Her room's pixels to the screen's.)
        float sx = (screenX1 - screenX0) / room.width, sy = (screenY1 - screenY0) / room.height;
        float x0 = screenX0 + x * sx, x1 = x0 + now.w * sx, y1 = screenY1 - y * sy, y0 = y1 - now.h * sy;
        float u0 = now.flip ? 1 : 0, u1 = now.flip ? 0 : 1, v0 = frame / (float) now.frames, v1 = (frame + 1) / (float) now.frames;
        // Cut to the screen.
        if (x0 < screenX0) {
            u0 += (u1 - u0) * (screenX0 - x0) / (x1 - x0);
            x0 = screenX0;
        }
        if (x1 > screenX1) {
            u1 -= (u1 - u0) * (x1 - screenX1) / (x1 - x0);
            x1 = screenX1;
        }
        if (y1 > screenY1) {
            v0 += (v1 - v0) * (y1 - screenY1) / (y1 - y0);
            y1 = screenY1;
        }
        if (y0 < screenY0) {
            v1 -= (v1 - v0) * (screenY0 - y0) / (y1 - y0);
            y0 = screenY0;
        }
        if (x0 < x1 && y0 < y1) {
            quad(buffers.getBuffer(RenderType.entityTranslucent(now.texture)), pose, x0, y0, x1, y1, screenZ + ACTION_OUT, u0, v0, u1, v1, alpha);
        }
    }

    /** A rectangle on the screen (x0..x1, y0..y1 at z, facing +z), showing that part of a texture (fractions). */
    private static void quad(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, float z, float u0, float v0,
                             float u1, float v1, float alpha) {
        PoseStack.Pose at = pose.last();
        Matrix4f m = at.pose();
        int colour = Math.round(alpha * 255) << 24 | 0xFFFFFF;
        float[][] corners = {{x0, y1, u0, v0}, {x0, y0, u0, v1}, {x1, y0, u1, v1}, {x1, y1, u1, v0}};
        for (float[] c : corners) {
            out.addVertex(m, c[0], c[1], z).setColor(colour).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0, 1, 0);
        }
    }

    /** For tests: what TV GIRL was doing when last drawn (an action's name), or null. */
    @Nullable
    public static String actingForTests() {
        return acting;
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
        PICTURES.clear();
        glass = null;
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
            if (json.has("screen")) {
                JsonObject screen = json.getAsJsonObject("screen");
                JsonArray from = screen.getAsJsonArray("from"), to = screen.getAsJsonArray("to");
                screenX0 = from.get(0).getAsFloat();
                screenY0 = from.get(1).getAsFloat();
                screenX1 = to.get(0).getAsFloat();
                screenY1 = to.get(1).getAsFloat();
                screenZ = to.get(2).getAsFloat();
                glass = screen.has("glass") ? ResourceLocation.parse(screen.get("glass").getAsString()) : null;
                for (Map.Entry<String, JsonElement> p : screen.getAsJsonObject("pictures").entrySet()) {
                    JsonObject o = p.getValue().getAsJsonObject();
                    PICTURES.put(p.getKey(), new Picture(ResourceLocation.parse(o.get("texture").getAsString()),
                            Math.max(1, o.get("frames").getAsInt()), Math.max(1, o.get("ticks").getAsInt()), 1, 1, List.of()));
                }
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("TV GIRL's house's model", e);
            texture = OmoriSprites.rl("textures/entity/tv_house.png");
        }
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(GIRL)) {
            PICTURES.put(TV_GIRL, girl(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()));
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("TV GIRL on her house's screen (tv_house/tv_girl.json)", e);
        }
        return boxes;
    }

    /** TV GIRL's room and what she does over it, as tv_house/tv_girl.json has them. */
    private static Picture girl(JsonObject json) {
        JsonObject room = json.getAsJsonObject("room");
        JsonArray size = room.getAsJsonArray("size");
        List<Action> actions = new ArrayList<>();
        for (JsonElement e : json.getAsJsonArray("actions")) {
            JsonObject a = e.getAsJsonObject();
            JsonArray frame = a.getAsJsonArray("size"), at = a.getAsJsonArray("at"), to = a.has("to") ? a.getAsJsonArray("to") : at;
            actions.add(new Action(a.has("name") ? a.get("name").getAsString() : "?", ResourceLocation.parse(a.get("texture").getAsString()),
                    Math.max(1, a.get("frames").getAsInt()), Math.max(1, a.get("ticks").getAsInt()), frame.get(0).getAsFloat(), frame.get(1).getAsFloat(),
                    at.get(0).getAsFloat(), at.get(1).getAsFloat(), to.get(0).getAsFloat(), to.get(1).getAsFloat(),
                    Math.max(1, a.get("for").getAsInt()), a.has("flip") && a.get("flip").getAsBoolean()));
        }
        return new Picture(ResourceLocation.parse(room.get("texture").getAsString()), Math.max(1, room.get("frames").getAsInt()),
                Math.max(1, room.get("ticks").getAsInt()), size.get(0).getAsFloat(), size.get(1).getAsFloat(), actions);
    }

    /**
     * TV GIRL heard from her house while she is on its screen (AMB_tvgirl, over and over, from its screen), coming in as
     * her picture does; gone, fading, when she is off (or the house is).
     */
    private static final class GirlHeard extends AbstractTickableSoundInstance {
        private final TvHouseEntity house;
        private int fading = -1, age;

        GirlHeard(TvHouseEntity house) {
            super(ModSounds.HEADSPACE_TV_GIRL.get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.house = house;
            looping = true;
            delay = 0;
            volume = 0.01F;
            x = house.getX();
            y = house.getY() + TvHouseEntity.SCREEN_UP;
            z = house.getZ();
        }

        @Override
        public void tick() {
            age++;
            boolean on = !house.isRemoved() && house.screen() == TvHouseEntity.TV_GIRL;
            if (!on && fading < 0) {
                fading = 0;
            }
            if (fading >= 0) {
                fading++;
                volume = Math.max(0.01F, 0.8F * (1 - fading / 10F));
                if (fading >= 10) {
                    HEARD.remove(house.getId(), this);
                    stop();
                }
                return;
            }
            // (Her picture comes after its static: so does she.)
            volume = 0.8F * Mth.clamp((age - TvHouseEntity.SWITCH_TICKS) / 10F, 0.01F, 1);
        }

        /** (Started quiet, coming in.) */
        @Override
        public boolean canStartSilent() {
            return true;
        }
    }

    /** For tests: whether TV GIRL is heard from that house now. */
    public static boolean heardForTests(TvHouseEntity house) {
        GirlHeard heard = HEARD.get(house.getId());
        return heard != null && heard.fading < 0 && Minecraft.getInstance().getSoundManager().isActive(heard);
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
