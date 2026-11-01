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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TV GIRL's house in 3D (headspace/TvHouseEntity): its boxes (tv_house/model.json, tools/TvHouse), a sixteenth of a
 * block each pixel, its front towards where it faces, its faces shaded by which way they look (its power cord out of its
 * back, unplugged); its screen sunk in its frame, showing a picture (its frames in turn) under its glass: its colour bars,
 * or TV GIRL in her room (its screens moving; she over it, tv_house/tv_girl.json: walking about, hopping, OMORI's bubbles
 * over her head, by herself or as each line of a scene is said; heard, over and over: AMB_tvgirl), static a moment as it
 * changes. Shaken a little when touched. Also drawn glitching (LadderClient: as it comes down on OMORI): shaken,
 * flickering, its colours split.
 */
public class TvHouseRenderer extends EntityRenderer<TvHouseEntity> {

    private static final ResourceLocation MODEL = OmoriSprites.rl("tv_house/model.json");
    /** TV GIRL on its screen: her room, what she does over it (hand-written, not tools/TvHouse's). */
    private static final ResourceLocation GIRL = OmoriSprites.rl("tv_house/tv_girl.json");
    /** How light each face is (south, north, west, east, up, down): as Minecraft shades blocks. */
    private static final float[] SHADE = {1, 0.75F, 0.8F, 0.8F, 1, 0.5F};
    /**
     * The glass this far (pixels) out over the picture; TV GIRL's sprite and the bubble over her, between; what her monitors
     * show over her face's screen (TvGirlFace: its layers up to 0.04 further out), between her and her bubble.
     */
    private static final float GLASS_OUT = 0.1F, ACTION_OUT = 0.05F, BUBBLE_OUT = 0.075F, FACE_OUT = 0.054F;
    /** Her lines' keys start so (tv_girl.json names them without it). */
    private static final String STORY = "headspace." + OmoriMod.MOD_ID + ".story.";
    /**
     * OMORI's bubbles (RPG Maker's Sprite_Balloon, its frames 32 x 24 as OMORI has them): 8 frames, each 8 of its frames
     * (60 a second), the last 12 more; the 7th and 8th bursting.
     */
    private static final int BUBBLE_FRAMES = 8, BUBBLE_SPEED = 8, BUBBLE_WAIT = 12, BUBBLE_BURSTS = 6;
    /** How long (ticks) each of her steps takes while she walks (bobbing up a little each). */
    private static final float STEP = 5, STEP_BOB = 1.5F;
    /** What its screen shows, by TvHouseEntity's SCREEN. */
    public static final String BARS = "bars", STATIC = "static", TV_GIRL = "tv_girl";

    /**
     * A box (pixels), its faces' pixels in the texture; turned {@code angle} degrees about {@code axis} through (ox, oy,
     * oz); which part of its power cord it is ("" none: cable, sleeve, plug, prong).
     */
    private record Box(float x0, float y0, float z0, float x1, float y1, float z1, float[][] faces, char axis, float angle, float ox,
                       float oy, float oz, String part) {
    }

    /**
     * Its power cord off the ground (carried, plugged in): out of its back where it is drawn lying (tools/TvHouse's
     * CABLE_WAY's start, pixels), down to the ground there; how thick (px); its plug: its sleeve, its body (across, high),
     * its prongs (how long, how far apart), each along the way it goes (px). Going off past its side (towards its front),
     * round its back's corner there (CORD_CORNER: on the ground, out of its body's back corner; not through it).
     */
    private static final Vector3f CORD_OUT = new Vector3f(-20, 5, -7), CORD_DOWN = new Vector3f(-20, 1, -14),
            CORD_CORNER = new Vector3f(-35, 1, -10);
    private static final float CORD_HALF = 1, SLEEVE = 3, PLUG_LONG = 7, PLUG_HALF_W = 3, PLUG_HALF_H = 2, PRONG = 3, PRONG_APART = 1.5F,
            CORD_HANG = 4;

    /** A picture its screen shows: its frames one under the other, each this many ticks. */
    private record Picture(ResourceLocation texture, int frames, int ticks) {
    }

    /**
     * TV GIRL's show (tv_house/tv_girl.json): her room (how big: its own pixels, the ones she is placed in), her sprites,
     * OMORI's bubbles, where she is when she comes on, what she does while nobody talks (over and over) and while each
     * line is said (its key's).
     */
    private record Show(Picture room, float width, float height, Map<String, Sprite> sprites, @Nullable String walking,
                        @Nullable Bubbles bubbles, Pose start, List<Move> own, Map<String, List<Move>> lines) {
    }

    /**
     * One of her sprites, each frame w x h of the room's pixels (where her head's top is in it): its frames one under the
     * other, each this many ticks; or, facing ways (its {@code directions}: down, left, right, up), a row for each way, its
     * frames across: walking, {@code steps} of them in turn (as RPG Maker's 0 1 2 1) each {@code ticks} ticks; standing,
     * its {@code still} one. Where her face's own screen is in a frame (x0, y0, x1, y1 of its pixels: what her monitors
     * show is drawn over it, TvGirlFace), or null.
     */
    private record Sprite(ResourceLocation texture, int frames, int ticks, float w, float h, float headX, float headY, List<String> directions,
                          int[] steps, int still, @Nullable float[] screen) {

        /** Its row for that way, or -1 (it faces no ways). */
        int row(String face) {
            return directions.indexOf(face);
        }
    }

    /** OMORI's bubbles (its Balloon.png: one a row, BUBBLE_FRAMES across), each w x h of the room's pixels; their names, row by row. */
    private record Bubbles(ResourceLocation texture, float w, float h, List<String> names) {
    }

    /**
     * Where she is (her sprite's top left in her room), mirrored or not, how big (her feet's middle staying put), as which
     * sprite, which way she faces (down: out of the screen; left, right, up: her back to it).
     */
    private record Pose(float x, float y, boolean flip, float scale, String sprite, String face) {
    }

    /**
     * Something she does for {@code length} ticks: walking to (toX, toY) (NaN: staying; turned the way she goes), facing
     * {@code face} (null: as she was, or the way she walks), mirrored (null: as she was), growing or shrinking to
     * {@code scale} (NaN: as she was), as another sprite (null: the same); {@code hops} hops {@code hop} px high; jittering
     * {@code shake} px; a bubble over her head {@code bubbleAt} ticks in (null: none), {@code hold} ticks longer at its
     * fullest.
     */
    private record Move(int length, float toX, float toY, @Nullable String face, @Nullable Boolean flip, float scale, @Nullable String sprite,
                        int hops, float hop, float shake, @Nullable String bubble, int bubbleAt, int hold) {

        /** Where it leaves her, from there. */
        Pose after(Pose from) {
            float x = Float.isNaN(toX) ? from.x : toX, y = Float.isNaN(toY) ? from.y : toY;
            return new Pose(x, y, flip == null ? from.flip : flip, Float.isNaN(scale) ? from.scale : scale, sprite == null ? from.sprite : sprite,
                    face != null ? face : way(x - from.x, y - from.y, from.face));
        }
    }

    /** The way she faces going (dx, dy) across her room (down it: out of the screen); not going, {@code otherwise}. */
    private static String way(float dx, float dy, String otherwise) {
        if (dx == 0 && dy == 0) {
            return otherwise;
        }
        return Math.abs(dx) >= Math.abs(dy) ? dx < 0 ? "left" : "right" : dy > 0 ? "down" : "up";
    }

    /**
     * What TV GIRL is doing on a house's screen: these moves (the line said's: its key; her own, over and over: ""), since
     * then (the house's age), from there; for the picture that came on at switchedAt.
     */
    private static final class Acting {
        int switchedAt = Integer.MIN_VALUE;
        String cue = "";
        float since;
        Pose from;
    }

    /**
     * Her, now: where she is when not hopping, jittering (pose: the way she faces too), where she is drawn (her sprite's top
     * left as if not grown) and how big each way; walking or not, for how long; the bubble over her and its frame (null:
     * none).
     */
    private record Now(Pose pose, float x, float y, float scaleX, float scaleY, boolean walking, float walked, @Nullable String bubble,
                       int bubbleFrame) {
    }

    private static List<Box> boxes;
    private static ResourceLocation texture;
    private static float texW = 256, texH = 256;
    /** Its screen (pixels): across, up, how far out; its glass. */
    private static float screenX0, screenY0, screenX1, screenY1, screenZ;
    @Nullable
    private static ResourceLocation glass;
    /** Its plug's middle (pixels: its power cord's end), or null. */
    @Nullable
    private static Vec3 plug;
    /** Its cord's faces in its texture (pixels: u0, v0, u1, v1): its cable's side, its plug's side and top, a prong's; or null. */
    @Nullable
    private static float[] cordUv, plugUv, plugTopUv, prongUv;
    /** Glitching hard a while (its cord just plugged in): since when (Freeze ms), how long. */
    private static long surgeStart = Long.MIN_VALUE / 2, surgeMs = 1;
    private static final Map<String, Picture> PICTURES = new HashMap<>();
    @Nullable
    private static Show show;
    /** What TV GIRL is doing on each house's screen (its entity id). */
    private static final Map<Integer, Acting> ACTING = new HashMap<>();
    /** TV GIRL heard from each house (its entity id) now. */
    private static final Map<Integer, GirlHeard> HEARD = new HashMap<>();
    /**
     * What TV GIRL was last drawn doing (for tests): her sprite, the way she faced, whether walking, the bubble over her (or
     * null), the line she moved to ("" none), where.
     */
    @Nullable
    private static String acting, facing, bubbling;
    private static boolean striding;
    private static String cueing = "";
    private static float girlX = Float.NaN, girlY = Float.NaN, girlScale = 1;
    /** Where her face's own screen was when last drawn (the house's pixels: x0, y0, x1, y1), or null: not showing. */
    @Nullable
    private static float[] faceShown;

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
        boxes();
        float age = entity.tickCount + partialTick;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        // Its cord off the ground (carried, plugged in): to where it goes.
        int cord = entity.cord();
        if (cord != TvHouseEntity.CORD_LYING) {
            drawCord(pose, buffers, entity, partialTick);
        }
        // Touched: rocking on its feet a little, less and less.
        float shaken = age - entity.shakenAt;
        if (shaken >= 0 && shaken < TvHouseEntity.SHAKE_TICKS) {
            float k = 1 - shaken / TvHouseEntity.SHAKE_TICKS;
            pose.translate(Mth.sin(age * 2.9F) * 0.04F * k, Math.abs(Mth.sin(age * 4.1F)) * 0.03F * k, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 2.3F) * 1.8F * k));
        }
        float switching = age - entity.switchedAt;
        boolean girl = entity.screen() == TvHouseEntity.TV_GIRL;
        String picture = switching >= 0 && switching < TvHouseEntity.SWITCH_TICKS ? STATIC : girl ? TV_GIRL : BARS;
        // (Its cord plugged in: glitching hard a while, till it holds.)
        float surge = surge();
        draw(pose, buffers, 1, surge, surge > 0 ? (long) (age * 7) : 0, picture, age, girl ? acting(entity, age) : null, age,
                cord == TvHouseEntity.CORD_LYING);
        pose.popPose();
        if (girl) {
            GirlHeard heard = HEARD.get(entity.getId());
            if (heard == null || heard.house != entity || !Minecraft.getInstance().getSoundManager().isActive(heard)) {
                heard = new GirlHeard(entity);
                HEARD.put(entity.getId(), heard);
                Minecraft.getInstance().getSoundManager().play(heard);
            }
        } else {
            ACTING.remove(entity.getId());
        }
    }

    /**
     * Its boxes at the pose's origin (its feet's middle), its front towards +z, its screen showing {@code picture} (BARS,
     * STATIC, TV_GIRL; its frame by {@code ticks}); {@code alpha} how much of it shows, {@code glitch} (0..1) how much it
     * glitches, {@code seed} which way.
     */
    public static void draw(PoseStack pose, MultiBufferSource buffers, float alpha, float glitch, long seed, String picture, float ticks) {
        draw(pose, buffers, alpha, glitch, seed, picture, ticks, null, ticks, true);
    }

    /**
     * Same, TV GIRL doing what {@code doing} has her do at {@code age} (null: her own moves, from when it started); its cord
     * lying as drawn or not ({@code cord}: else drawn apart, where it goes: drawCord).
     */
    private static void draw(PoseStack pose, MultiBufferSource buffers, float alpha, float glitch, long seed, String picture, float ticks,
                             @Nullable Acting doing, float age, boolean cord) {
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
            drawBoxes(pose, buffers, list, alpha * 0.45F * glitch, 1, 0.25F, 0.3F, cord);
            pose.translate(-2 * split, 0, 0);
            drawBoxes(pose, buffers, list, alpha * 0.45F * glitch, 0.25F, 0.6F, 1, cord);
            pose.popPose();
            pose.pushPose();
            pose.translate((random.nextFloat() - 0.5F) * glitch * 0.4F, (random.nextFloat() - 0.5F) * glitch * 0.25F, 0);
            drawBoxes(pose, buffers, list, alpha, 1, 1, 1, cord);
            drawScreen(pose, buffers, random.nextFloat() < glitch * 0.5F ? STATIC : picture, ticks, doing, age, alpha);
            pose.popPose();
            return;
        }
        drawBoxes(pose, buffers, list, alpha, 1, 1, 1, cord);
        drawScreen(pose, buffers, picture, ticks, doing, age, alpha);
    }

    private static void drawBoxes(PoseStack pose, MultiBufferSource buffers, List<Box> list, float alpha, float r, float g, float b, boolean cord) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(texture));
        pose.pushPose();
        pose.scale(TvHouseEntity.SCALE, TvHouseEntity.SCALE, TvHouseEntity.SCALE);
        for (Box box : list) {
            if (!cord && !box.part.isEmpty()) {
                continue;
            }
            pose.pushPose();
            if (box.angle != 0) {
                pose.translate(box.ox, box.oy, box.oz);
                pose.mulPose(switch (box.axis) {
                    case 'x' -> Axis.XP.rotationDegrees(box.angle);
                    case 'y' -> Axis.YP.rotationDegrees(box.angle);
                    default -> Axis.ZP.rotationDegrees(box.angle);
                });
                pose.translate(-box.ox, -box.oy, -box.oz);
            }
            for (int f = 0; f < 6; f++) {
                face(out, pose, box, f, alpha, r, g, b);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * Its screen: the picture's frame for now (static: one at random each tick); over her room, TV GIRL and the bubble over
     * her; the glass over it all. (Each drawn when asked for: the picture first, the glass last, in front.)
     */
    private static void drawScreen(PoseStack pose, MultiBufferSource buffers, String name, float ticks, @Nullable Acting doing, float age,
                                   float alpha) {
        Show girl = TV_GIRL.equals(name) ? show : null;
        Picture picture = girl != null ? girl.room : PICTURES.get(name);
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
        if (girl != null && !girl.sprites.isEmpty()) {
            boolean known = doing != null && doing.from != null;
            float[] face = drawGirl(pose, buffers, girl, known ? now(girl, doing, age) : now(girl, girl.own, true, girl.start, Math.max(0, ticks)),
                    known ? doing.cue : "", age, alpha);
            // What her monitors show, over her face's screen (her face to us, standing).
            faceShown = face;
            if (face != null) {
                TvGirlFace.draw(pose, buffers, face[0], face[1], face[2], face[3], screenZ + FACE_OUT, alpha, age);
            }
        }
        if (glass != null) {
            quad(buffers.getBuffer(RenderType.entityTranslucent(glass)), pose, screenX0, screenY0, screenX1, screenY1, screenZ + GLASS_OUT, 0, 0, 1, 1, alpha);
        }
        pose.popPose();
    }

    // ---------------------------------------------------------------- TV GIRL in her room

    /**
     * What TV GIRL is doing on that house's screen: from where she starts once she comes on (after its static), her own
     * moves; while a scene's line is said that she has moves for, those (from where she is then); between its lines, the
     * last line's; the scene over, her own again.
     */
    private static Acting acting(TvHouseEntity house, float age) {
        Acting a = ACTING.computeIfAbsent(house.getId(), id -> new Acting());
        Show s = show;
        if (s == null) {
            return a;
        }
        if (a.switchedAt != house.switchedAt || a.from == null) {
            a.switchedAt = house.switchedAt;
            a.cue = "";
            a.since = house.switchedAt + TvHouseEntity.SWITCH_TICKS;
            a.from = s.start;
        }
        String cue = cue(s, a.cue);
        if (!cue.equals(a.cue)) {
            a.from = now(s, a, age).pose;
            a.cue = cue;
            a.since = age;
        }
        return a;
    }

    /**
     * The line being said in a scene now if she has moves for it; else what the scene has her do (its own cue: her moves for
     * it, between its lines too, until it has her do something else); between a scene's lines, the last one; no scene, none
     * ("").
     */
    private static String cue(Show s, String last) {
        if (!(Minecraft.getInstance().screen instanceof WhiteSpaceSceneScreen scene)) {
            return "";
        }
        Component line = scene.line();
        if (line != null && line.getContents() instanceof TranslatableContents t && s.lines.containsKey(t.getKey())) {
            return t.getKey();
        }
        String own = scene.girlCue();
        return own != null && s.lines.containsKey(own) ? own : last;
    }

    /** Her, now: going through her cue's moves since then, from where she was. */
    private static Now now(Show s, Acting a, float age) {
        boolean own = a.cue.isEmpty();
        return now(s, own ? s.own : s.lines.getOrDefault(a.cue, List.of()), own, a.from, Math.max(0, age - a.since));
    }

    /**
     * Her, {@code t} ticks into these moves from that pose: over and over ({@code again}: each time from where the last
     * left her), or once (then standing as they left her); walking (turned the way she goes, unless told which way to
     * face), hopping, jittering; the last bubble that came over her while it lasts.
     */
    private static Now now(Show s, List<Move> moves, boolean again, Pose from, float t) {
        int total = 0;
        for (Move m : moves) {
            total += m.length;
        }
        Pose at = from;
        if (again && total > 0 && t >= total) {
            for (Move m : moves) {
                at = m.after(at);
            }
            t %= total;
        }
        float start = 0, bubbleAt = 0;
        String bubble = null;
        int hold = 0;
        Move doing = null;
        for (Move m : moves) {
            if (m.bubble != null && start + m.bubbleAt <= t) {
                bubble = m.bubble;
                bubbleAt = start + m.bubbleAt;
                hold = m.hold;
            }
            if (t < start + m.length) {
                doing = m;
                break;
            }
            at = m.after(at);
            start += m.length;
        }
        Pose pose = at;
        float x = at.x, y = at.y, scaleX = at.scale, scaleY = at.scale, walked = 0;
        boolean walking = false;
        if (doing != null) {
            float in = t - start, k = in / doing.length, ease = k * k * (3 - 2 * k);
            Pose to = doing.after(at);
            x = Mth.lerp(k, at.x, to.x);
            y = Mth.lerp(k, at.y, to.y);
            float scale = Mth.lerp(ease, at.scale, to.scale);
            walking = to.x != at.x || to.y != at.y;
            walked = in;
            pose = new Pose(x, y, to.flip, scale, to.sprite, to.face);
            scaleX = scaleY = scale;
            if (doing.hops > 0) {
                float each = doing.length / (float) doing.hops;
                float[] hop = hop(in % each / each, doing.hop);
                y -= hop[0];
                scaleX *= hop[1];
                scaleY *= hop[2];
            } else if (walking && (s.walking == null || !s.sprites.containsKey(s.walking))) {
                // (No sprite of her walking: bobbing a little each step.)
                y -= STEP_BOB * Math.abs(Mth.sin(in / STEP * Mth.PI));
            }
            if (doing.shake > 0) {
                int tick = Mth.floor(in);
                x += doing.shake * (Math.floorMod(tick * 7 + (tick >> 1) * 5, 3) - 1);
            }
        }
        int frame = bubble == null ? -1 : bubbleFrame(t - bubbleAt, hold);
        return new Now(pose, x, y, scaleX, scaleY, walking, walked, frame < 0 ? null : bubble, frame);
    }

    /**
     * A hop {@code p} of the way through (0..1), {@code high} px: how high she is, how wide and how tall (squashed before it
     * and as she lands, stretched going up and coming down).
     */
    private static float[] hop(float p, float high) {
        if (p < 0.15F || p > 0.85F) {
            float squash = 0.12F * (p < 0.15F ? p : 1 - p) / 0.15F;
            return new float[]{0, 1 + squash, 1 - squash};
        }
        float q = (p - 0.15F) / 0.7F, up = 4 * q * (1 - q), stretch = 0.08F * (1 - up);
        return new float[]{high * up, 1 - stretch * 0.6F, 1 + stretch};
    }

    /** A bubble's frame {@code t} ticks after it came ({@code hold} ticks longer at its fullest), or -1: gone. */
    private static int bubbleFrame(float t, int hold) {
        // (OMORI's frames, 60 a second.)
        float n = t * 3, full = BUBBLE_BURSTS * BUBBLE_SPEED;
        if (n >= full) {
            n = n < full + hold * 3 ? full - 0.01F : n - hold * 3;
        }
        if (n >= BUBBLE_FRAMES * BUBBLE_SPEED + BUBBLE_WAIT) {
            return -1;
        }
        return Math.min(BUBBLE_FRAMES - 1, (int) (n / BUBBLE_SPEED));
    }

    /**
     * TV GIRL over her room as she is now: walking, her walking sprite's row for the way she goes, its steps in turn;
     * standing, her sprite (its row for the way she faces, standing; one that faces no ways when she faces down, its frames
     * by {@code age}; else her walking one's, standing); the bubble over her head: as much as is on the screen. Where her
     * face's own screen is then (the house's pixels: x0, y0, x1, y1, as much as is on the screen), if it shows: else null.
     */
    @Nullable
    private static float[] drawGirl(PoseStack pose, MultiBufferSource buffers, Show s, Now now, String cue, float age, float alpha) {
        Sprite own = s.sprites.get(now.pose.sprite);
        if (own == null) {
            own = s.sprites.values().iterator().next();
        }
        Sprite walker = s.walking == null ? null : s.sprites.get(s.walking);
        String face = now.pose.face;
        Sprite sprite;
        int column, row;
        if (now.walking && walker != null && walker.row(face) >= 0) {
            sprite = walker;
            row = walker.row(face);
            column = walker.steps[Math.floorMod(Mth.floor(now.walked / walker.ticks), walker.steps.length)];
        } else if (own.row(face) >= 0) {
            sprite = own;
            row = own.row(face);
            column = own.still;
        } else if (!"down".equals(face) && walker != null && walker.row(face) >= 0) {
            sprite = walker;
            row = walker.row(face);
            column = walker.still;
        } else {
            sprite = own;
            row = Math.floorMod(Mth.floor(age) / own.ticks, own.frames);
            column = 0;
        }
        acting = sprite == walker && sprite != own ? s.walking : now.pose.sprite;
        facing = face;
        striding = now.walking;
        bubbling = now.bubble;
        cueing = cue;
        girlX = now.pose.x;
        girlY = now.pose.y;
        girlScale = now.pose.scale;
        // (Its frames: across its rows if it faces ways, else one under the other.)
        int columns = sprite.directions.isEmpty() ? 1 : sprite.frames, rows = sprite.directions.isEmpty() ? sprite.frames : sprite.directions.size();
        // (Grown or squashed about her feet's middle.)
        float w = sprite.w * now.scaleX, h = sprite.h * now.scaleY, feetX = now.x + sprite.w / 2, feetY = now.y + sprite.h;
        float u0 = column / (float) columns, u1 = (column + 1) / (float) columns;
        if (now.pose.flip) {
            float u = u0;
            u0 = u1;
            u1 = u;
        }
        rect(pose, buffers, s, sprite.texture, feetX - w / 2, feetY - h, feetX + w / 2, feetY, ACTION_OUT, u0, row / (float) rows, u1,
                (row + 1) / (float) rows, alpha);
        float[] screenAt = null;
        if (sprite.screen != null && "down".equals(face) && !now.walking) {
            // (Her sprite's pixels to her room's, grown about her feet's middle; mirrored if she is; then the house's.)
            float flip = now.pose.flip ? -1 : 1;
            float ax = feetX + (sprite.screen[0] - sprite.w / 2) * now.scaleX * flip, bx = feetX + (sprite.screen[2] - sprite.w / 2) * now.scaleX * flip;
            float ay = feetY - (sprite.h - sprite.screen[1]) * now.scaleY, by = feetY - (sprite.h - sprite.screen[3]) * now.scaleY;
            float sx = (screenX1 - screenX0) / s.width, sy = (screenY1 - screenY0) / s.height;
            float x0 = Math.max(screenX0, screenX0 + Math.min(ax, bx) * sx), x1 = Math.min(screenX1, screenX0 + Math.max(ax, bx) * sx);
            float y0 = Math.max(screenY0, screenY1 - by * sy), y1 = Math.min(screenY1, screenY1 - ay * sy);
            if (x0 < x1 && y0 < y1) {
                screenAt = new float[]{x0, y0, x1, y1};
            }
        }
        Bubbles bubbles = s.bubbles;
        int kind = bubbles == null || now.bubble == null ? -1 : bubbles.names.indexOf(now.bubble);
        if (kind >= 0) {
            // Its bottom's middle on her head (as RPG Maker puts it on a character's top).
            float headX = feetX + (sprite.headX - sprite.w / 2) * now.scaleX * (now.pose.flip ? -1 : 1);
            float headY = feetY - (sprite.h - sprite.headY) * now.scaleY;
            int kinds = bubbles.names.size();
            rect(pose, buffers, s, bubbles.texture, headX - bubbles.w / 2, headY - bubbles.h, headX + bubbles.w / 2, headY, BUBBLE_OUT,
                    now.bubbleFrame / (float) BUBBLE_FRAMES, kind / (float) kinds, (now.bubbleFrame + 1) / (float) BUBBLE_FRAMES, (kind + 1) / (float) kinds, alpha);
        }
        return screenAt;
    }

    /**
     * A rectangle of her room (its pixels: x0..x1 across, y0..y1 down) on the screen, {@code out} pixels over it, showing
     * that part of a texture (u0, v0 at its top left); cut to the screen.
     */
    private static void rect(PoseStack pose, MultiBufferSource buffers, Show s, ResourceLocation tex, float rx0, float ry0, float rx1, float ry1,
                             float out, float u0, float v0, float u1, float v1, float alpha) {
        float sx = (screenX1 - screenX0) / s.width, sy = (screenY1 - screenY0) / s.height;
        float x0 = screenX0 + rx0 * sx, x1 = screenX0 + rx1 * sx, y1 = screenY1 - ry0 * sy, y0 = screenY1 - ry1 * sy;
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
            quad(buffers.getBuffer(RenderType.entityTranslucent(tex)), pose, x0, y0, x1, y1, screenZ + out, u0, v0, u1, v1, alpha);
        }
    }

    /** A rectangle on the screen (x0..x1, y0..y1 at z, facing +z), showing that part of a texture (fractions). */
    private static void quad(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, float z, float u0, float v0,
                             float u1, float v1, float alpha) {
        quad(out, pose, x0, y0, x1, y1, z, u0, v0, u1, v1, alpha, 0xFFFFFF);
    }

    /** The same, its picture tinted {@code rgb}. */
    static void quad(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, float z, float u0, float v0,
                     float u1, float v1, float alpha, int rgb) {
        PoseStack.Pose at = pose.last();
        Matrix4f m = at.pose();
        int colour = Math.round(Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
        float[][] corners = {{x0, y1, u0, v0}, {x0, y0, u0, v1}, {x1, y0, u1, v1}, {x1, y1, u1, v0}};
        for (float[] c : corners) {
            out.addVertex(m, c[0], c[1], z).setColor(colour).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0, 1, 0);
        }
    }

    /** For tests: what TV GIRL was doing when last drawn (her sprite's name), or null. */
    @Nullable
    public static String actingForTests() {
        return acting;
    }

    /** For tests: the way TV GIRL faced when last drawn (down, left, right, up), or null. */
    @Nullable
    public static String facingForTests() {
        return facing;
    }

    /** For tests: whether TV GIRL was walking when last drawn. */
    public static boolean walkingForTests() {
        return striding;
    }

    /** For tests: the bubble over TV GIRL when last drawn (its name), or null. */
    @Nullable
    public static String bubbleForTests() {
        return bubbling;
    }

    /** For tests: the line TV GIRL was going through the moves of when last drawn (its key), or "" (her own). */
    public static String cueForTests() {
        return cueing;
    }

    /** For tests: where TV GIRL was when last drawn (her sprite's top left in her room, not hopping): x, y. */
    public static float[] girlForTests() {
        return new float[]{girlX, girlY};
    }

    /** For tests: where her face's own screen was when last drawn (the house's pixels: x0, y0, x1, y1), or null. */
    @Nullable
    public static float[] faceForTests() {
        return faceShown;
    }

    /** For tests: how big TV GIRL was when last drawn (1: as drawn). */
    public static float scaleForTests() {
        return girlScale;
    }

    /** Where that house's plug lies (its power cord's end, its middle), or null (no cord). */
    @Nullable
    public static Vec3 plugAt(TvHouseEntity house) {
        boxes();
        return plug == null ? null : world(house, plug);
    }

    /** Where a point of the house's model (its pixels: x across its front, y up, z out of its front) is in the world. */
    public static Vec3 world(TvHouseEntity house, Vec3 px) {
        return house.modelToWorld(px);
    }

    // ---------------------------------------------------------------- its cord off the ground

    /** All of the houses glitching hard for {@code ms} (their cord just plugged in): at once, dying down till they hold. */
    public static void surge(long ms) {
        surgeStart = Freeze.now();
        surgeMs = Math.max(1, ms);
    }

    /** How hard the houses glitch from that now (0..1). */
    public static float surge() {
        float t = (Freeze.now() - surgeStart) / (float) surgeMs;
        if (t < 0 || t >= 1) {
            return 0;
        }
        return t < 0.08F ? t / 0.08F : (float) Math.pow(1 - (t - 0.08F) / 0.92F, 1.4);
    }

    /**
     * Its cord where it goes now (the pose at its feet, turned as it is; its pixels): carried, to its carrier's hand (its
     * prongs on ahead of it); plugged in, into the grass block by it (the side towards the house, its prongs in). Out of
     * its back as drawn lying, down to the ground, along it to under its plug, up to it; its sleeve, its plug, its prongs.
     */
    private static void drawCord(PoseStack pose, MultiBufferSource buffers, TvHouseEntity house, float partialTick) {
        if (cordUv == null || plugUv == null || plugTopUv == null || prongUv == null) {
            return;
        }
        Vec3 block = com.omori.omorimod.headspace.LadderStory.cordBlock();
        Vec3 toHouse = house.position().subtract(block).multiply(1, 0, 1).normalize();
        // (Into the grass block: its side towards the house, going up and down with it as it floats.)
        Vec3 in = block.add(toHouse.scale(com.omori.omorimod.headspace.LadderStory.CORD_BLOCK_FACE))
                .add(0, ForestPortalRenderer.bob(house.level().getGameTime() + partialTick), 0);
        Vec3 to, ahead;
        // (How far back from under its sleeve the cord comes down to the ground, px: in a hand, behind it; plugged in, right under.)
        float hang;
        if (house.cord() == TvHouseEntity.CORD_CARRIED) {
            if (!(house.level().getEntity(house.carrier()) instanceof net.minecraft.world.entity.LivingEntity carrier)) {
                return;
            }
            float yaw = Mth.lerp(partialTick, carrier.yBodyRotO, carrier.yBodyRot) * Mth.DEG_TO_RAD;
            ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
            Vec3 left = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
            // (Its hand: its left one (its right has what it holds), down by its side a little ahead.)
            to = carrier.getPosition(partialTick).add(left.scale(0.38)).add(ahead.scale(0.32)).add(0, 0.72, 0);
            // (Its arm going out to the grass block: the plug from its hand into it.)
            float reached = carrier == Minecraft.getInstance().player ? TvCordClient.reached() : 0;
            if (reached > 0) {
                to = to.lerp(in, reached);
                ahead = ahead.lerp(toHouse.scale(-1), reached).normalize();
            }
            hang = CORD_HANG * (1 - reached);
        } else {
            ahead = toHouse.scale(-1);
            to = in;
            hang = 0;
        }
        // (Into its model: pixels, turned back.)
        Vec3 m = house.worldToModel(to), a = house.worldToModel(house.position().add(ahead)).subtract(house.worldToModel(house.position()));
        Vector3f tip = new Vector3f((float) m.x, (float) m.y, (float) m.z), along = new Vector3f((float) a.x, (float) a.y, (float) a.z).normalize();
        Vector3f front = new Vector3f(along).mul(-PLUG_LONG).add(tip), back = new Vector3f(along).mul(-SLEEVE).add(front);
        Vector3f ground = new Vector3f(back.x, CORD_HALF, back.z).sub(new Vector3f(along.x, 0, along.z).mul(hang));
        Vector3f middle = new Vector3f(CORD_DOWN).lerp(ground, 0.5F);
        middle.y = CORD_HALF;
        if (ground.x < CORD_CORNER.x + 3 && ground.z > CORD_CORNER.z) {
            middle.set(CORD_CORNER);
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(texture));
        pose.pushPose();
        pose.scale(TvHouseEntity.SCALE, TvHouseEntity.SCALE, TvHouseEntity.SCALE);
        Vector3f[] way = {CORD_OUT, CORD_DOWN, middle, ground, back};
        for (int i = 0; i + 1 < way.length; i++) {
            orientedBox(out, pose, way[i], way[i + 1], CORD_HALF, CORD_HALF, cordUv, cordUv);
        }
        orientedBox(out, pose, back, front, 1.5F, 1.5F, cordUv, cordUv);
        orientedBox(out, pose, front, tip, PLUG_HALF_W, PLUG_HALF_H, plugUv, plugTopUv);
        Vector3f side = new Vector3f(along).cross(0, 1, 0);
        if (side.lengthSquared() < 1e-4F) {
            side.set(1, 0, 0);
        }
        side.normalize().mul(PRONG_APART);
        for (int s = -1; s <= 1; s += 2) {
            Vector3f from = new Vector3f(side).mul(s).add(tip);
            orientedBox(out, pose, from, new Vector3f(along).mul(PRONG).add(from), 0.5F, 0.5F, prongUv, prongUv);
        }
        pose.popPose();
    }

    /**
     * A box from {@code a} to {@code b} (its pixels), {@code halfW} each way across and {@code halfH} up and down, its sides
     * and ends that part of its texture, its top {@code topUv}; shaded as its faces look (top lightest, bottom darkest).
     */
    private static void orientedBox(VertexConsumer out, PoseStack pose, Vector3f a, Vector3f b, float halfW, float halfH, float[] sideUv, float[] topUv) {
        Vector3f d = new Vector3f(b).sub(a);
        if (d.lengthSquared() < 1e-6F) {
            return;
        }
        d.normalize();
        Vector3f up0 = Math.abs(d.y) > 0.95F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f s = new Vector3f(d).cross(up0).normalize().mul(halfW), u = new Vector3f(s).normalize().cross(d).normalize().mul(halfH);
        Vector3f[] at = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            Vector3f c = new Vector3f(i < 4 ? a : b);
            c.add(new Vector3f(s).mul((i & 1) == 0 ? -1 : 1)).add(new Vector3f(u).mul((i & 2) == 0 ? -1 : 1));
            at[i] = c;
        }
        // (Corners: bit 1 across, bit 2 up, bit 4 at b.) Top, bottom, its sides, its ends.
        int[][] faces = {{2, 6, 7, 3}, {0, 1, 5, 4}, {0, 4, 6, 2}, {1, 3, 7, 5}, {0, 2, 3, 1}, {4, 5, 7, 6}};
        float[] shades = {1, 0.5F, 0.8F, 0.8F, 0.7F, 0.7F};
        PoseStack.Pose at0 = pose.last();
        for (int f = 0; f < faces.length; f++) {
            float[] uv = f == 0 ? topUv : sideUv;
            float u0 = uv[0] / texW, v0 = uv[1] / texH, u1 = uv[2] / texW, v1 = uv[3] / texH;
            float[][] uvs = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
            int shade = Math.round(shades[f] * 255), colour = 0xFF000000 | shade << 16 | shade << 8 | shade;
            for (int i = 0; i < 4; i++) {
                Vector3f p = at[faces[f][i]];
                out.addVertex(at0.pose(), p.x, p.y, p.z).setColor(colour).setUv(uvs[i][0], uvs[i][1]).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(at0, 0, 1, 0);
            }
        }
    }

    // ---------------------------------------------------------------- its boxes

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
        ACTING.clear();
        glass = null;
        plug = null;
        show = null;
        cordUv = plugUv = plugTopUv = prongUv = null;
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
                char axis = 'z';
                float angle = 0, ox = 0, oy = 0, oz = 0;
                if (o.has("rotate")) {
                    JsonObject r = o.getAsJsonObject("rotate");
                    axis = r.has("axis") ? r.get("axis").getAsString().charAt(0) : 'z';
                    angle = r.get("angle").getAsFloat();
                    JsonArray origin = r.getAsJsonArray("origin");
                    ox = origin.get(0).getAsFloat();
                    oy = origin.get(1).getAsFloat();
                    oz = origin.size() > 2 ? origin.get(2).getAsFloat() : 0;
                }
                String part = o.has("part") ? o.get("part").getAsString() : "";
                boxes.add(new Box(from.get(0).getAsFloat(), from.get(1).getAsFloat(), from.get(2).getAsFloat(),
                        to.get(0).getAsFloat(), to.get(1).getAsFloat(), to.get(2).getAsFloat(), uv, axis, angle, ox, oy, oz, part));
                // (Its cord's faces, for drawing it off the ground: its cable's side, its plug's side and top, a prong's.)
                if (part.equals("cable") && cordUv == null) {
                    cordUv = uv[2];
                } else if (part.equals("plug") && plugUv == null) {
                    plugUv = uv[2];
                    plugTopUv = uv[4];
                } else if (part.equals("prong") && prongUv == null) {
                    prongUv = uv[2];
                }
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
                    PICTURES.put(p.getKey(), picture(p.getValue().getAsJsonObject()));
                }
            }
            if (json.has("cable")) {
                JsonArray at = json.getAsJsonObject("cable").getAsJsonArray("plug");
                plug = new Vec3(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble());
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("TV GIRL's house's model", e);
            texture = OmoriSprites.rl("textures/entity/tv_house.png");
        }
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(GIRL)) {
            show = show(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("TV GIRL on her house's screen (tv_house/tv_girl.json)", e);
        }
        return boxes;
    }

    private static Picture picture(JsonObject o) {
        return new Picture(ResourceLocation.parse(o.get("texture").getAsString()), Math.max(1, o.get("frames").getAsInt()),
                Math.max(1, o.get("ticks").getAsInt()));
    }

    /** TV GIRL's room, sprites, bubbles and moves, as tv_house/tv_girl.json has them. */
    private static Show show(JsonObject json) {
        JsonObject room = json.getAsJsonObject("room");
        JsonArray size = room.getAsJsonArray("size");
        Map<String, Sprite> sprites = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("sprites").entrySet()) {
            JsonObject o = e.getValue().getAsJsonObject();
            JsonArray frame = o.getAsJsonArray("size");
            float w = frame.get(0).getAsFloat(), h = frame.get(1).getAsFloat();
            JsonArray head = o.has("head") ? o.getAsJsonArray("head") : null;
            int frames = Math.max(1, o.get("frames").getAsInt());
            List<String> directions = new ArrayList<>();
            if (o.has("directions")) {
                o.getAsJsonArray("directions").forEach(d -> directions.add(d.getAsString()));
            }
            int[] steps = new int[]{0};
            if (o.has("steps")) {
                JsonArray s = o.getAsJsonArray("steps");
                steps = new int[s.size()];
                for (int i = 0; i < steps.length; i++) {
                    steps[i] = Mth.clamp(s.get(i).getAsInt(), 0, frames - 1);
                }
            }
            float[] screen = null;
            if (o.has("screen")) {
                JsonArray a = o.getAsJsonArray("screen");
                screen = new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()};
            }
            sprites.put(e.getKey(), new Sprite(ResourceLocation.parse(o.get("texture").getAsString()), frames, Math.max(1, o.get("ticks").getAsInt()),
                    w, h, head == null ? w / 2 : head.get(0).getAsFloat(), head == null ? 0 : head.get(1).getAsFloat(), directions, steps,
                    o.has("still") ? Mth.clamp(o.get("still").getAsInt(), 0, frames - 1) : 0, screen));
        }
        Bubbles bubbles = null;
        if (json.has("bubbles")) {
            JsonObject o = json.getAsJsonObject("bubbles");
            JsonArray frame = o.getAsJsonArray("size");
            List<String> names = new ArrayList<>();
            o.getAsJsonArray("names").forEach(n -> names.add(n.getAsString()));
            bubbles = new Bubbles(ResourceLocation.parse(o.get("texture").getAsString()), frame.get(0).getAsFloat(), frame.get(1).getAsFloat(), names);
        }
        JsonArray start = json.getAsJsonArray("start");
        String first = sprites.isEmpty() ? "" : sprites.keySet().iterator().next();
        Map<String, List<Move>> lines = new HashMap<>();
        if (json.has("lines")) {
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("lines").entrySet()) {
                lines.put(STORY + e.getKey(), moves(e.getValue().getAsJsonArray(), bubbles, sprites));
            }
        }
        String walking = json.has("walking") ? json.get("walking").getAsString() : null;
        if (walking != null && !sprites.containsKey(walking)) {
            com.mojang.logging.LogUtils.getLogger().warn("tv_house/tv_girl.json: no sprite {} to walk as", walking);
        }
        return new Show(picture(room), size.get(0).getAsFloat(), size.get(1).getAsFloat(), sprites, walking, bubbles,
                new Pose(start.get(0).getAsFloat(), start.get(1).getAsFloat(), false, 1, first, json.has("face") ? json.get("face").getAsString() : "down"),
                moves(json.getAsJsonArray("own"), bubbles, sprites), lines);
    }

    private static List<Move> moves(JsonArray array, @Nullable Bubbles bubbles, Map<String, Sprite> sprites) {
        List<Move> moves = new ArrayList<>();
        for (JsonElement e : array) {
            JsonObject m = e.getAsJsonObject();
            JsonArray to = m.has("to") ? m.getAsJsonArray("to") : null;
            String sprite = m.has("sprite") ? m.get("sprite").getAsString() : null, bubble = m.has("bubble") ? m.get("bubble").getAsString() : null;
            if (sprite != null && !sprites.containsKey(sprite) || bubble != null && (bubbles == null || !bubbles.names.contains(bubble))) {
                com.mojang.logging.LogUtils.getLogger().warn("tv_house/tv_girl.json: no such sprite or bubble in {}", m);
            }
            moves.add(new Move(Math.max(1, m.get("for").getAsInt()), to == null ? Float.NaN : to.get(0).getAsFloat(), to == null ? Float.NaN : to.get(1).getAsFloat(),
                    m.has("face") ? m.get("face").getAsString() : null, m.has("flip") ? m.get("flip").getAsBoolean() : null,
                    m.has("scale") ? m.get("scale").getAsFloat() : Float.NaN, sprite,
                    m.has("hops") ? m.get("hops").getAsInt() : 0, m.has("hop") ? m.get("hop").getAsFloat() : 8, m.has("shake") ? m.get("shake").getAsFloat() : 0,
                    bubble, m.has("bubbleAt") ? m.get("bubbleAt").getAsInt() : 0, m.has("hold") ? m.get("hold").getAsInt() : 0));
        }
        return moves;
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
