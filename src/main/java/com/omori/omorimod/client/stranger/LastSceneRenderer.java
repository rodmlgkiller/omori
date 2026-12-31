package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.client.BrightTypes;
import com.omori.omorimod.client.CutBuffers;
import com.omori.omorimod.client.FollowUpMotion;
import com.omori.omorimod.client.LastStandClient;
import com.omori.omorimod.network.StrangerStainPayload;
import com.omori.omorimod.stranger.LastScene;
import com.omori.omorimod.stranger.StrangerStain;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.util.Random;

/**
 * What is seen in the world of what follows STRANGER's last stand (the user, 2026-12-31; its clock: stranger/LastScene),
 * drawn after the level and after the room's red, with its own colours:
 * <ul>
 * <li>one of BLACK SPACE's RED HANDS (those one is taken away by there: the same drawing, lit of its own and nothing round
 * it) behind each OMORI the cutscene holds: there at once, as those are, and through the air to their back, on it as they
 * are OMORI for the last time, and nothing else of its own ("la mano roja que tocara al personaje por la espalda debe ser
 * una como las que hay en el blackspace que sirven para salir de los segmentos y esta no debe tener otra animacion que
 * aparecer y flotando tocar al personaje", the user, 2026-12-31: before that it came out of the floor on a long arm and
 * bent over them); seen by the others only (those it holds see through their own eyes);</li>
 * <li>for whoever is not in the black: the black square over what is done to STRANGER (LastSceneCensor); RED HANDS round
 * it, there the same way, that take hold of it and haul it along the floor to its door, their arms in through that
 * doorway before it ("las manos rojas aparecen y lo llevan a una sala del blackspace", the user, 2026-12-31;
 * LastSceneExit);</li>
 * <li>the black it leaves on the floor, and its trail, cut off dead ("una mancha negra de simulando la sangre de stranger
 * y una trail de esta llevando hacia un sitio cortandose en seco esta se quedara para siempre en esta zona para este
 * jugador"): this client's player's own (network/StrangerStainPayload), there for good; and, for one who only looks on,
 * the same as it is made, its pool with the stabs and its trail behind it as it is hauled off, until they leave.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LastSceneRenderer {

    /** BLACK SPACE's RED HANDS (client/BlackSpaceClient: the same sheet, the drawing with its hand up, three frames). */
    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/whitespace/dw_objects_wsnb.png");
    private static final float SHEET_W = 384, SHEET_H = 256;
    private static final int FRAME = 32, HANDS_COLUMN = 9, HANDS_UP = 3, HANDS_MS = 200;
    /** That drawing's fingers' ends: this many rows under the top of its cell. */
    private static final int HAND_TOP = 2;
    /** Blocks a pixel of it (as the hands of BLACK SPACE: 16 a block). */
    private static final float PIXEL = 1 / 16F;

    /**
     * Behind an OMORI: its length leans this much up from level (it comes from behind them and over them, its fingers
     * first), and it floats this many blocks along it to their back.
     */
    private static final float SLOPE = 0.5F, FLOATS = 1.7F;
    /** Where on them it touches: this far before their feet, this high (the middle of the back of one on all fours). */
    private static final float BACK_AHEAD = 0.45F, BACK_UP = 0.74F;

    /** Round STRANGER as it is taken: how many, how far each floats to it; the ticks they take to turn to its door with it. */
    private static final int ROUND = 5;
    private static final float ROUND_FLOATS = 1.5F, ROUND_TURNS = 9;

    /** The black on the floor: pixels a block, how big its pool is (blocks), how wide its trail. */
    private static final int STAIN_PIXELS = 16;
    private static final float POOL = 3.2F, TRAIL_WIDE = 1.25F, STAIN_UP = 0.012F;

    /** Its pictures, of two at most: this client's player's own, and that of the last scene seen here. */
    private static final int OWN = 0, SEEN = 1;
    private static final ResourceLocation[] POOLS = new ResourceLocation[2], TRAILS = new ResourceLocation[2];
    private static final StrangerStain[] DRAWN_OF = new StrangerStain[2];
    /** For tests: the RED HANDS drawn in the last frame (behind OMORIs, round STRANGER), and whether the black on the floor was. */
    private static int handsDrawn, roundDrawn;
    private static boolean stainDrawn;
    private static long drawnAt;

    private LastSceneRenderer() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float t = LastStandClient.cutAge(partial);
        int steps = LastStandClient.steps();
        Vec3 camera = event.getCamera().getPosition();
        StrangerStain own = StrangerStainPayload.client(), seen = LastStandClient.leaves();
        // (The same one, of one it holds who sees it from outside of them: as it is made, not whole from the start.)
        boolean seenNow = near(mc, camera, seen) && (t < 0 || t >= LastScene.STABS[0]), ownNow = near(mc, camera, own) && !own.equals(seen);
        boolean hands = t >= LastScene.HAND && t < LastScene.HAND_GONE, round = t >= LastScene.HANDS && t < LastScene.through(steps);
        boolean covered = t >= LastScene.BLACK && LastStandClient.onlooks();
        handsDrawn = roundDrawn = 0;
        stainDrawn = false;
        if (!ownNow && !seenNow && !hands && !round && !covered) {
            return;
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Matrix4f m = new PoseStack().last().pose();
        if (ownNow) {
            stain(buffers, m, camera, own, OWN, 1, 1);
        }
        if (seenNow) {
            // (Its pool more with each stab; its trail as far as it has been hauled.)
            float spread = t < 0 ? 1 : 0.35F + 0.65F * FollowUpMotion.ease((t - LastScene.STABS[0]) / (LastScene.HANDS - LastScene.STABS[0]));
            stain(buffers, m, camera, seen, SEEN, spread, t < 0 ? 1 : LastScene.dragged(t, steps));
        }
        stainDrawn = ownNow || seenNow;
        if (covered) {
            LastSceneCensor.draw(mc, buffers, event.getCamera(), t, partial);
        }
        if (hands || round) {
            RenderType type = BrightTypes.bright(SHEET);
            VertexConsumer out = buffers.getBuffer(type);
            int frame = new int[]{0, 1, 2, 1}[(int) (Util.getMillis() / HANDS_MS % 4)];
            if (hands) {
                for (int id : LastStandClient.players()) {
                    Entity entity = mc.level.getEntity(id);
                    // (Through their own eyes they see nothing of what is behind them.)
                    if (entity instanceof Player player && ClassUtil.hasClass(player, OmoriClassRules.OMORI)
                            && !(player == mc.player && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == player)) {
                        behind(out, m, camera, player, t, partial, frame);
                        handsDrawn++;
                    }
                }
            }
            if (round) {
                // (Cut at that doorway's plane: their arms are in through it, as what they haul is after them.)
                Vec3 exit = LastStandClient.exit(), front = Vec3.directionFromRotation(0, LastStandClient.exitYaw());
                VertexConsumer cut = t < LastScene.DRAGS ? out : new CutBuffers(buffers, exit.subtract(camera), front).getBuffer(type);
                round(cut, m, camera, t, exit, front, frame);
            }
            buffers.endBatch(type);
        }
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        drawnAt = Util.getMillis();
    }

    /** Whether that black is in this world, near enough to be seen. */
    private static boolean near(Minecraft mc, Vec3 camera, StrangerStain stain) {
        return stain.there() && stain.dimension() == mc.level.dimension() && camera.distanceToSqr(stain.x(), stain.y(), stain.z()) < 96 * 96;
    }

    // ---------------------------------------------------------------- the RED HANDS

    /**
     * Those round STRANGER: there all round it at once, and through the air onto it; then, hold of it, the way of its door,
     * the arm of each into that doorway, and with it all the way there.
     */
    private static void round(VertexConsumer out, Matrix4f m, Vec3 camera, float t, Vec3 exit, Vec3 front, int frame) {
        Vec3 at = LastStandClient.taken(t), side = new Vec3(front.z, 0, -front.x);
        float near = LastScene.handsNear(t), turned = FollowUpMotion.ease((t - LastScene.TAKEN) / ROUND_TURNS);
        for (int k = 0; k < ROUND; k++) {
            double angle = Math.PI * 2 * k / ROUND + 0.5 + LastStandClient.cutAt() % 7;
            float lean = 0.3F + 0.22F * (k % 3);
            Vec3 away = new Vec3(Math.cos(angle) * Mth.cos(lean), Mth.sin(lean), Math.sin(angle) * Mth.cos(lean));
            Vec3 on = at.add(Math.cos(angle) * 0.22, 0.55 + 0.12 * (k % 3), Math.sin(angle) * 0.22);
            if (turned > 0) {
                // (To the height of a hand in that doorway, each a little to its own side.)
                Vec3 hold = at.add(front.scale(-0.3)).add(side.scale(0.17 * (k - 2))).add(0, 0.3 + 0.16 * (k % 3), 0);
                Vec3 to = exit.add(side.scale(0.09 * (k - 2))).add(0, 0.55 + 0.3 * (k % 3), 0).subtract(hold);
                // (At the last, into it straight.)
                to = to.normalize().lerp(front.scale(-1), Mth.clamp(1.3 - to.length(), 0, 1));
                on = on.lerp(hold, turned);
                away = away.lerp(to, turned).normalize();
            }
            hand(out, m, camera, on.add(away.scale(ROUND_FLOATS * (1 - near))), away, frame + k);
            roundDrawn++;
        }
    }

    /**
     * The RED HAND behind that OMORI: in the air behind them and over them, and along its own length to their back. Where
     * it touches goes by where they are and face, not by how they are drawn.
     */
    private static void behind(VertexConsumer out, Matrix4f m, Vec3 camera, Player player, float t, float partial, int frame) {
        float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 facing = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 back = player.getPosition(partial).add(facing.scale(BACK_AHEAD)).add(0, BACK_UP, 0);
        Vec3 away = facing.scale(-Mth.cos(SLOPE)).add(0, Mth.sin(SLOPE), 0);
        hand(out, m, camera, back.add(away.scale(FLOATS * (1 - LastScene.handNear(t)))), away, frame);
    }

    /**
     * One of BLACK SPACE's RED HANDS in the air: its drawing as it is there (the same cell, whole, one layer, lit of its
     * own), its fingers' ends at {@code tip} and its arm going {@code away} (a unit way) from there, turned about that
     * length to whoever looks, as those are turned to them.
     */
    private static void hand(VertexConsumer out, Matrix4f m, Vec3 camera, Vec3 tip, Vec3 away, int frame) {
        int cell = Math.floorMod(frame, 3);
        float tall = FRAME * PIXEL;
        Vec3 top = tip.subtract(away.scale(HAND_TOP * PIXEL)), bottom = top.add(away.scale(tall));
        Vec3 across = away.cross(camera.subtract(tip.add(away.scale(tall / 2))));
        across = across.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : across.normalize().scale(tall / 2);
        float u0 = (HANDS_COLUMN + cell) * FRAME / SHEET_W, u1 = (HANDS_COLUMN + cell + 1) * FRAME / SHEET_W;
        float v0 = HANDS_UP * FRAME / SHEET_H, v1 = (HANDS_UP + 1) * FRAME / SHEET_H;
        vertex(out, m, camera, top.add(across), u0, v0);
        vertex(out, m, camera, top.subtract(across), u1, v0);
        vertex(out, m, camera, bottom.subtract(across), u1, v1);
        vertex(out, m, camera, bottom.add(across), u0, v1);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, Vec3 camera, Vec3 p, float u, float v) {
        out.addVertex(m, (float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z)).setUv(u, v).setColor(0xFFFFFFFF);
    }

    // ---------------------------------------------------------------- the black on the floor

    /** One of them: its pool that much of its size, and that much of its trail. */
    private static void stain(MultiBufferSource.BufferSource buffers, Matrix4f m, Vec3 camera, StrangerStain stain, int slot, float spread, float trailed) {
        if (POOLS[slot] == null || !stain.equals(DRAWN_OF[slot])) {
            make(stain, slot);
        }
        float yaw = stain.yaw() * Mth.DEG_TO_RAD;
        Vec3 way = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), side = new Vec3(way.z, 0, -way.x);
        Vec3 middle = new Vec3(stain.x(), stain.y() + STAIN_UP, stain.z());
        // Its trail first (under its pool where they meet), from its middle to where it is cut off.
        if (trailed > 0) {
            RenderType type = BrightTypes.bright(TRAILS[slot]);
            VertexConsumer out = buffers.getBuffer(type);
            Vec3 end = middle.add(way.scale(stain.length() * trailed)), half = side.scale(TRAIL_WIDE / 2);
            vertex(out, m, camera, middle.add(half), 0, 0);
            vertex(out, m, camera, middle.subtract(half), 0, 1);
            vertex(out, m, camera, end.subtract(half), trailed, 1);
            vertex(out, m, camera, end.add(half), trailed, 0);
            buffers.endBatch(type);
        }
        RenderType type = BrightTypes.bright(POOLS[slot]);
        VertexConsumer out = buffers.getBuffer(type);
        Vec3 a = way.scale(POOL / 2 * spread), b = side.scale(POOL / 2 * spread), up = new Vec3(0, 0.002, 0);
        vertex(out, m, camera, middle.add(up).subtract(a).add(b), 0, 0);
        vertex(out, m, camera, middle.add(up).subtract(a).subtract(b), 0, 1);
        vertex(out, m, camera, middle.add(up).add(a).subtract(b), 1, 1);
        vertex(out, m, camera, middle.add(up).add(a).add(b), 1, 0);
        buffers.endBatch(type);
    }

    /**
     * Its pictures, by its seed (the same each time for that one). A pool: round lobes run together into one body (a
     * liquid's smooth edge), what the knife flung out of it in thin lines with a drop at each one's end, drops round it.
     * And a trail of what was dragged through it: one smear of streaks side by side, each breaking off and coming back in
     * longer gaps the further (a brush going dry), still most of its width where it ends, in one straight line across
     * ("cortandose en seco"). Pixels of a block's sixteenth: black, and in the pool a broken line of grey just within its
     * edge on one side, where it is wet.
     */
    private static void make(StrangerStain stain, int slot) {
        Minecraft mc = Minecraft.getInstance();
        long seed = stain.seed();
        Random random = new Random(seed);
        int size = Math.round(POOL * STAIN_PIXELS);
        float[][] lobes = new float[11][];
        for (int i = 0; i < lobes.length; i++) {
            // (One in the middle, the others round it: those of the way it was dragged further out.)
            double angle = random.nextDouble() * Math.PI * 2, far = i == 0 ? 0 : 0.13 + random.nextDouble() * 0.15 + (Math.cos(angle) > 0.5 ? 0.05 : 0);
            lobes[i] = new float[]{(float) (0.5 + Math.cos(angle) * far), (float) (0.5 + Math.sin(angle) * far),
                    i == 0 ? 0.17F : 0.05F + random.nextFloat() * 0.075F};
        }
        boolean[][] body = new boolean[size][size], in = new boolean[size][size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float px = (x + 0.5F) / size, py = (y + 0.5F) / size, field = 0;
                for (float[] lobe : lobes) {
                    float dx = px - lobe[0], dy = py - lobe[1];
                    float near = lobe[2] * lobe[2] / (dx * dx + dy * dy + 1e-5F);
                    // (Falling off fast: each keeps its own roundness, with a neck between two that touch.)
                    field += near * near * near;
                }
                body[x][y] = in[x][y] = field >= 1;
            }
        }
        // What was flung out of it: each a line a pixel wide, broken toward its end, a drop where it ends.
        for (int i = 0; i < 9; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            float from = 0.17F, to = 0.3F + random.nextFloat() * 0.17F;
            for (float far = from; far < to; far += 0.4F / size) {
                float f = (far - from) / (to - from);
                if (f > 0.45F && noise(seed + 71L * i, (int) (far * size / 2), 3) < 0.45F) {
                    continue;
                }
                dot(in, 0.5F + (float) Math.cos(angle) * far, 0.5F + (float) Math.sin(angle) * far, 0.55F);
            }
            dot(in, 0.5F + (float) Math.cos(angle) * to, 0.5F + (float) Math.sin(angle) * to, 0.9F + random.nextFloat() * 0.8F);
        }
        for (int i = 0; i < 14; i++) {
            double angle = random.nextDouble() * Math.PI * 2, far = 0.3 + random.nextDouble() * 0.18;
            dot(in, (float) (0.5 + Math.cos(angle) * far), (float) (0.5 + Math.sin(angle) * far), 0.6F + random.nextFloat() * 0.8F);
        }
        NativeImage poolImage = picture(in, body, seed);

        int length = Math.max(8, Math.round(stain.length() * STAIN_PIXELS)), wide = Math.round(TRAIL_WIDE * STAIN_PIXELS);
        int streaks = 6;
        float across = 0.7F;
        float[] middle = new float[streaks], half = new float[streaks], phase = new float[streaks];
        for (int i = 0; i < streaks; i++) {
            middle[i] = 0.5F - across / 2 + across * (i + 0.5F) / streaks + (random.nextFloat() - 0.5F) * 0.03F;
            half[i] = across / streaks * (0.5F + random.nextFloat() * 0.18F);
            phase[i] = random.nextFloat() * 6.28F;
        }
        boolean[][] dragged = new boolean[length][wide];
        for (int x = 0; x < length; x++) {
            float f = x / (float) length;
            // (All of it wanders a little, and narrows a little.)
            float sway = 0.04F * Mth.sin(f * 4.2F + phase[0]) + 0.02F * Mth.sin(f * 11 + phase[1]), narrow = 1 - 0.34F * f;
            for (int i = 0; i < streaks; i++) {
                boolean outer = i == 0 || i == streaks - 1;
                if (noise(seed + 31L * i, x / (5 + i % 3), 11 + i) < 0.5F * f * f + (outer ? 0.12F : 0)) {
                    continue;
                }
                float at = 0.5F + (middle[i] - 0.5F) * narrow + sway;
                float thick = half[i] * (1.05F + 0.25F * Mth.sin(f * (13 + 3 * i) + phase[i]));
                for (int y = 0; y < wide; y++) {
                    dragged[x][y] |= Math.abs((y + 0.5F) / wide - at) < thick;
                }
            }
        }
        // (Dragged thin, it is dry: no wet line along it.)
        NativeImage trailImage = picture(dragged, new boolean[length][wide], seed + 900);
        POOLS[slot] = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stranger_stain_pool_" + slot);
        TRAILS[slot] = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "stranger_stain_trail_" + slot);
        mc.getTextureManager().register(POOLS[slot], new DynamicTexture(poolImage));
        mc.getTextureManager().register(TRAILS[slot], new DynamicTexture(trailImage));
        DRAWN_OF[slot] = stain;
    }

    /** A round drop into that picture: its middle (of the whole picture's width), how many pixels its radius. */
    private static void dot(boolean[][] in, float x, float y, float radius) {
        int size = in.length;
        float cx = x * size, cy = y * size;
        for (int py = Mth.floor(cy - radius - 1); py <= cy + radius + 1; py++) {
            for (int px = Mth.floor(cx - radius - 1); px <= cx + radius + 1; px++) {
                float dx = px + 0.5F - cx, dy = py + 0.5F - cy;
                if (px >= 0 && py >= 0 && px < size && py < in[0].length && dx * dx + dy * dy <= radius * radius) {
                    in[px][py] = true;
                }
            }
        }
    }

    /**
     * What is in it as a picture: black; and where it is deep (of {@code deep}), a pixel within its edge on one side, a
     * broken line of grey (wet, lit from there), a brighter pixel here and there along it.
     */
    private static NativeImage picture(boolean[][] in, boolean[][] deep, long seed) {
        int w = in.length, h = in[0].length;
        NativeImage image = new NativeImage(w, h, true);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int colour = 0;
                if (in[x][y]) {
                    boolean rim = deep[x][y] && x >= 2 && y >= 2 && deep[x - 1][y - 1] && !deep[x - 2][y - 2]
                            && noise(seed + 5, (x + y) / 5, (x - y + 4096) / 9) > 0.42F;
                    int grey = !rim ? 0 : noise(seed + 9, x, y) > 0.86F ? 0x4A : 0x2A;
                    colour = 0xFF000000 | grey << 16 | grey << 8 | grey;
                }
                image.setPixelRGBA(x, y, colour);
            }
        }
        return image;
    }

    private static float noise(long seed, int x, int y) {
        long h = seed * 0x9E3779B97F4A7C15L + x * 0xC2B2AE3D27D4EB4FL + y * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h & 0xFFFF) / 65535F;
    }

    /**
     * For tests: the RED HANDS drawn in the last frame behind OMORIs, those round STRANGER, and whether the black on the
     * floor was (1) or not (0); nothing drawn for a while: all 0.
     */
    public static int[] drawnForTests() {
        boolean now = Util.getMillis() - drawnAt < 500;
        return new int[]{now ? handsDrawn : 0, now ? roundDrawn : 0, now && stainDrawn ? 1 : 0};
    }
}
