package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SlashPayload;
import com.omori.omorimod.stats.BasicCut;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * OMORI's knife slash (the battle "Attack" animation, 4 frames of 80 ms): drawn over the entity that was struck, for
 * everyone who sees it, and over the whole screen of a player who is struck while in first person. What is white in it
 * is red when it was the RED KNIFE's (KnifeKind#slashTint). Each basic hit's goes its own way, a little aside and a little
 * bigger or smaller (stats/BasicCut).
 * <p>
 * A HAPPY OMORI's FRENZY's cuts are that same slash, each going its own way ({@link #cut}: turned on the screen to go the
 * way its knife goes as it is seen from there, quicker, and with its emotion's two colours beside it, a frame behind).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SlashEffects {

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/effect/slash.png");
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("slash");
    /** textures/effect/slash.png: 4 frames of 174x294 stacked vertically. */
    private static final int FRAME_W = 174, FRAME_H = 294, FRAMES = 4;
    private static final long FRAME_MS = 80;
    /**
     * The GARDEN SHEARS' cut: BASIL's attack in OMORI on consoles, without its colours and darkened (the user,
     * 2026-12-27; tools/stranger/BasilAttackArt): two streaks coming in from either side, meeting, bursting and
     * scattering; frames of 296 x 94 one under the other, each shown as long as in the original (BASIL_MS),
     * its middle on the middle of whom it cuts.
     */
    private static final ResourceLocation BASIL = OmoriSprites.rl("textures/effect/basil_attack.png");
    private static final int BASIL_W = 296, BASIL_H = 94;
    private static final int[] BASIL_MS = {100, 60, 250, 70, 70, 70, 70, 70, 70, 70, 70};
    /** It is this wide compared with the struck entity's height (at least 1 block); on the struck player's screen, this share of its width. */
    private static final float BASIL_WIDE = 1.8F, BASIL_ON_SCREEN = 0.8F;
    /** The slash is this tall compared with the struck entity (at least 1 block). */
    private static final float HEIGHT_PER_ENTITY_HEIGHT = 0.9F;
    /** On the struck player's screen: this share of the screen height. */
    private static final float SCREEN_HEIGHT_SHARE = 0.6F;
    /**
     * The way the picture's slash goes (from its first frame's corner to its last's: down and to the right), as an angle on
     * the screen (radians, anticlockwise from its right); and drawn the other way round (down and to the left). As the
     * picture has it, it curves round something on its left as it goes; the other way round, on its right.
     */
    private static final float GOES = (float) Math.atan2(-280, 165), GOES_FLIPPED = (float) Math.atan2(-280, -165);
    /** The fainter ones beside a cut: this far to either side of it (the picture's pixels), and this much of them showing. */
    private static final float ECHO_ASIDE = 10;
    private static final int ECHO_ALPHA = 0xD2;
    /**
     * A cut is seen from further off than a slash as ever (its OMORI's camera is well behind the two of them): its line
     * drawn again this far to either side of itself (the picture's pixels: twice as thick), and its frame before left
     * under it, this much of it showing (where it has just been: its whole way lit for a moment).
     */
    private static final float BOLD_ASIDE = 2.2F;
    private static final int BEFORE_ALPHA = 0x8C;
    /**
     * The middle of the picture's slash, all its frames together, from the middle of its frame (the picture's pixels: it
     * bows down and to its left of the line from corner to corner): a cut is put with that on whom it lands on, not
     * with its frame's middle (turned level, and as big as it is, it went by under whom it cut).
     */
    private static final float MIDDLE_X = -27, MIDDLE_Y = 28;
    /**
     * A basic hit's slash, turned about its own middle, has it this far over the middle of whom it is on (of that one's height),
     * a little under it: half way between that and where the slash as ever has it, its picture put there.
     */
    private static final float BASIC_UP = -0.04F;
    /** On the struck player's own screen a cut is no bigger than this (of a slash as ever: it is the whole of what it sees). */
    private static final float MOST_ON_SCREEN = 1.3F;

    /**
     * One slash on one entity. Several can play on the same entity at once (fast hits stack, they don't restart).
     * {@code frameMs}: how long each of its frames lasts; {@code turn}: how far round it is turned on the screen (radians,
     * anticlockwise), {@code flipped}: drawn the other way round; {@code size}: how big, of a slash as ever; {@code aside},
     * {@code up}: where its middle is from the middle of whom it is on (of that one's height: to the screen's right, up);
     * {@code echoA}, {@code echoB}: the colours of the two fainter ones beside it, a frame behind it (0: none);
     * {@code art}: its picture (a knife's slash, or the shears' cut); {@code own}: its slash's own middle is what is put there
     * and turned about, not its picture's; {@code bold}: one of those that are seen from further off ({@link #BOLD_ASIDE});
     * {@code comes}, {@code seen}: the ticks to its burst, as it comes and as it is seen coming now (foe/book/Pace).
     */
    private record Slash(int entityId, long start, int tint, long frameMs, float turn, boolean flipped, float size, float aside, float up, int echoA, int echoB,
                         Art art, float pace, boolean own, boolean bold, int comes, int seen) {

        /** A knife's slash: as it always was, or, a basic hit's, its own way ({@code which}: BasicCut#of). */
        static Slash knife(int entityId, long start, int tint, int which) {
            if (which == BasicCut.AS_EVER) {
                return new Slash(entityId, start, tint, FRAME_MS, 0, false, 1, 0, 0, 0, 0, Art.KNIFE, 1, false, false, 0, 0);
            }
            BasicCut cut = BasicCut.of(which);
            float turn = (float) Math.toRadians(cut.flipped() ? -cut.flatter() : cut.flatter());
            return new Slash(entityId, start, tint, FRAME_MS, turn, cut.flipped(), cut.size(), cut.aside(), cut.up() + BASIC_UP, 0, 0, Art.KNIFE, 1, true, false, 0, 0);
        }

        /** The shears' cut: as it is, level, at its own pace (frameMs is not used), or {@code pace} times as fast. */
        static Slash shears(int entityId, long start, float pace, int comes, int seen) {
            return new Slash(entityId, start, 0xFFFFFFFF, 0, 0, false, 1, 0, 0, 0, 0, Art.SHEARS, pace, false, false, comes, seen);
        }

        /** Current frame, or -1 once it is over. */
        int frame(long now) {
            if (art == Art.SHEARS) {
                long left = (long) ((comes == seen ? now - start : com.omori.omorimod.foe.book.Pace.age((now - start) / 50F, comes, seen) * 50) * pace);
                for (int i = 0; i < BASIL_MS.length; i++) {
                    left -= BASIL_MS[i];
                    if (left < 0) {
                        return i;
                    }
                }
                return -1;
            }
            long frame = (now - start) / frameMs;
            return frame < FRAMES ? (int) frame : -1;
        }

        /** The frame of the fainter ones beside it, or -1 (none; not yet; over). */
        int echoFrame(long now) {
            if (echoA == 0) {
                return -1;
            }
            long frame = (now - start) / frameMs - 1;
            return frame >= 0 && frame < FRAMES ? (int) frame : -1;
        }

        boolean over(long now) {
            return frame(now) < 0 && echoFrame(now) < 0;
        }
    }

    /** A picture: its frames, {@code w} x {@code h}, one under the other. */
    private enum Art {
        KNIFE(TEXTURE, FRAME_W, FRAME_H, FRAMES), SHEARS(BASIL, BASIL_W, BASIL_H, BASIL_MS.length);

        final ResourceLocation texture;
        final int w, h, frames;

        Art(ResourceLocation texture, int w, int h, int frames) {
            this.texture = texture;
            this.w = w;
            this.h = h;
            this.frames = frames;
        }
    }

    /** Only touched on the client main thread. */
    private static final List<Slash> ACTIVE = new ArrayList<>();
    /** For tests: how many cuts that go their own way have been drawn over someone in the world, and over the screen. */
    private static int cutsDrawn, cutsOnScreen;

    static {
        SlashPayload.clientHandler = payload -> ACTIVE.add(payload.knife() == SlashPayload.SHEARS
                ? Slash.shears(payload.entityId(), Util.getMillis(), 1, 0, 0)
                : Slash.knife(payload.entityId(), Util.getMillis(), com.omori.omorimod.item.KnifeKind.byOrdinal(payload.knife()).slashTint(), payload.which()));
    }

    private SlashEffects() {
    }

    /**
     * A cut seen over whom it lands on that goes a way of its own (a HAPPY OMORI's FRENZY, client/HappyClient: the user's
     * "slashes visuales cortando rapidamente al objetivo desde diferentes direcciones"): the slash turned to go the way that
     * knife goes ({@code goes}, in the world) as it is seen from where this client looks now; a way straight at its eyes or
     * away from them (seen edge on): along the way from who cuts to whom. Its curve bows away from who cuts ({@code from}:
     * that one's shoulder, in the world), as a blade swung round a shoulder does. {@code tint}: its knife's colour;
     * {@code echoA}, {@code echoB}: its emotion's two, beside it; {@code which}: its number (each a little off the middle of
     * whom it is on, its own way).
     *
     * @return {how far round the picture is turned on the screen (degrees), 1 if it is drawn the other way round, the way it
     * goes on the screen (degrees, anticlockwise from its right)}
     */
    static float[] cut(LivingEntity on, Vec3 from, Vec3 goes, int tint, int echoA, int echoB, float size, long frameMs, int which) {
        return cut(on, from, goes, tint, echoA, echoB, size, frameMs, which, (which * 53 % 13 / 12F - 0.5F) * 0.22F);
    }

    /**
     * OMORI's cut out of STRANGER's clash (client/StrangerDuelClient): across its belly the way {@code goes}, one stroke
     * alone (no echoes of an emotion), big.
     */
    static float[] across(LivingEntity on, Vec3 from, Vec3 goes, int tint) {
        return cut(on, from, goes, tint, 0, 0, 1.35F, 70, 0, -0.07F);
    }

    /**
     * STRANGER's strike begins: its shears' cut over that one, {@code pace} times as fast as the original's; its burst
     * {@code seen} ticks from now, where as it comes it would be {@code comes}.
     */
    static void shears(int entityId, float pace, int comes, int seen) {
        ACTIVE.add(Slash.shears(entityId, Util.getMillis(), pace, comes, seen));
    }

    /** STRANGER's strike turned aside: its shears' cut over that one gone. */
    static void dropShears(int entityId) {
        ACTIVE.removeIf(slash -> slash.entityId == entityId && slash.art == Art.SHEARS);
    }

    /** The knife turned aside by STRANGER's shears: the cut just shown over it gone (it did not land). */
    static void dropKnife(int entityId) {
        long now = Util.getMillis();
        ACTIVE.removeIf(slash -> slash.entityId == entityId && slash.art == Art.KNIFE && now - slash.start < 250);
    }

    private static float[] cut(LivingEntity on, Vec3 from, Vec3 goes, int tint, int echoA, int echoB, float size, long frameMs, int which, float upBy) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = camera.getLeftVector(), up = camera.getUpVector();
        Vec3 middle = on.position().add(0, on.getBbHeight() * 0.55, 0), back = from.subtract(middle);
        float x = -dot(goes, left), y = dot(goes, up), bx = -dot(back, left), by = dot(back, up);
        if (x * x + y * y < 0.09F * goes.lengthSqr()) {
            x = -bx;
            y = -by;
        }
        if (x * x + y * y < 1e-4F) {
            x = 1;
            y = 0;
        }
        float cross = x * by - y * bx;
        boolean flipped = Math.abs(cross) < 0.05F * Math.sqrt(x * x + y * y) ? (which & 1) == 1 : cross < 0;
        float turn = (float) Math.atan2(y, x) - (flipped ? GOES_FLIPPED : GOES);
        float aside = echoA == 0 ? 0 : (which * 37 % 11 / 10F - 0.5F) * 0.16F;
        ACTIVE.add(new Slash(on.getId(), Util.getMillis(), tint, frameMs, turn, flipped, size, aside, upBy, echoA == 0 ? 0 : echoA | 0xFF000000,
                echoB == 0 ? 0 : echoB | 0xFF000000, Art.KNIFE, 1, true, true, 0, 0));
        return new float[]{(float) Math.toDegrees(turn), flipped ? 1 : 0, (float) Math.toDegrees(Math.atan2(y, x))};
    }

    private static float dot(Vec3 a, Vector3f b) {
        return (float) (a.x * b.x() + a.y * b.y() + a.z * b.z());
    }

    /** For tests: the colours of the knives' slashes on that one now (what their white is drawn as). */
    public static List<Integer> tintsOn(int entityId) {
        long now = Util.getMillis();
        List<Integer> tints = new ArrayList<>();
        for (Slash slash : ACTIVE) {
            if (slash.entityId == entityId && slash.art == Art.KNIFE && slash.frame(now) >= 0) {
                tints.add(slash.tint);
            }
        }
        return tints;
    }

    /** For tests: a basic hit's slash on that one now: {flatter (degrees), 1 if it goes to the left, aside, up, size}; null: none of its own way. */
    public static float[] basicOn(int entityId) {
        long now = Util.getMillis();
        float[] last = null;
        for (Slash slash : ACTIVE) {
            if (slash.entityId == entityId && slash.art == Art.KNIFE && slash.own && !slash.bold && slash.frame(now) >= 0) {
                float turn = (float) Math.toDegrees(slash.turn);
                last = new float[]{slash.flipped ? -turn : turn, slash.flipped ? 1 : 0, slash.aside, slash.up - BASIC_UP, slash.size};
            }
        }
        return last;
    }

    /** For tests: how many of the shears' cuts are on that one now. */
    public static int shearsOn(int entityId) {
        long now = Util.getMillis();
        int cuts = 0;
        for (Slash slash : ACTIVE) {
            if (slash.entityId == entityId && slash.art == Art.SHEARS && slash.frame(now) >= 0) {
                cuts++;
            }
        }
        return cuts;
    }

    /** For tests: how many cuts that go their own way have been drawn so far: over someone in the world, and over this client's own screen. */
    public static int[] cutsDrawnForTests() {
        return new int[]{cutsDrawn, cutsOnScreen};
    }

    /** When the last slash still on that one began (Util.getMillis), or -1: none on it now. */
    static long lastOn(int entityId) {
        long now = Util.getMillis(), last = -1;
        for (Slash slash : ACTIVE) {
            if (slash.entityId == entityId && slash.frame(now) >= 0) {
                last = Math.max(last, slash.start);
            }
        }
        return last;
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        long now = Util.getMillis();
        for (Slash slash : ACTIVE) {
            if (slash.entityId != entity.getId()) {
                continue;
            }
            // (The fainter ones first, a little behind it: it is drawn over them.)
            int frame = slash.frame(now), echo = slash.echoFrame(now);
            if (echo >= 0) {
                drawInWorld(event, entity, slash, echo, slash.echoA & 0xFFFFFF | ECHO_ALPHA << 24, ECHO_ASIDE, -0.02F);
                drawInWorld(event, entity, slash, echo, slash.echoB & 0xFFFFFF | ECHO_ALPHA << 24, -ECHO_ASIDE, -0.01F);
            }
            if (frame >= 0 && slash.bold) {
                if (frame > 0) {
                    drawInWorld(event, entity, slash, frame - 1, slash.tint & 0xFFFFFF | BEFORE_ALPHA << 24, 0, -0.005F);
                }
                drawInWorld(event, entity, slash, frame, slash.tint, BOLD_ASIDE, 0);
                drawInWorld(event, entity, slash, frame, slash.tint, -BOLD_ASIDE, 0);
                cutsDrawn++;
            }
            if (frame >= 0) {
                drawInWorld(event, entity, slash, frame, slash.tint, 0, 0);
            }
        }
    }

    /**
     * That frame of it over that one, in that colour; {@code beside}: this far to one side of where it is (the picture's
     * pixels, across the way it goes); {@code nearer}: this much nearer the eyes than it is (blocks; less than nothing: further).
     */
    private static void drawInWorld(RenderLivingEvent.Post<?, ?> event, LivingEntity entity, Slash slash, int frame, int tint, float beside, float nearer) {
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // (Over most: by its hitbox. Over ABBI: in front of what of her was struck.)
        DrawnOver.Spot spot = DrawnOver.of(entity, event.getPartialTick());
        float tall = Math.max(1, spot.tall());
        Vec3 anchor = spot.from().add(0, spot.tall() * 0.55, 0);
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(event.getPartialTick()).add(anchor));
        // (Out of STRANGER's vines while it is wrapped in them, along the line of sight, and as big to the eyes as ever.)
        double far = toCamera.length(), usual = spot.wide() * 0.7, out = DrawnOver.before(entity, usual, far);
        float shrink = DrawnOver.shrink(usual, out, far);
        Vec3 past = toCamera.normalize().scale(out - usual);
        pose.translate(anchor.x + past.x, anchor.y + past.y, anchor.z + past.z);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        // Slightly in front of the entity, towards the camera, so the body doesn't hide it.
        pose.translate(slash.aside * tall * shrink, slash.up * tall * shrink, usual + nearer);
        pose.mulPose(Axis.ZP.rotation(slash.turn));
        Art art = slash.art;
        float scale = tall * slash.size * (art == Art.SHEARS ? BASIL_WIDE / art.w : HEIGHT_PER_ENTITY_HEIGHT / art.h) * shrink;
        pose.scale(scale, -scale, scale);
        // (Across the way the picture's slash goes: down and to its right, or to its left the other way round. A cut:
        // its slash's own middle where its frame's would be.)
        float side = slash.flipped ? -1 : 1, own = slash.own ? 1 : 0;
        pose.translate((beside * 0.862F - MIDDLE_X * own) * side, -beside * 0.508F - MIDDLE_Y * own, 0);

        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(art.texture));
        float x0 = -art.w / 2F, x1 = art.w / 2F, y0 = -art.h / 2F, y1 = art.h / 2F;
        float v0 = (float) frame / art.frames, v1 = (float) (frame + 1) / art.frames, u0 = slash.flipped ? 1 : 0, u1 = 1 - u0;
        int light = SpriteSink.FULL_BRIGHT;
        consumer.addVertex(matrix, x0, y0, 0).setColor(tint).setUv(u0, v0).setLight(light);
        consumer.addVertex(matrix, x0, y1, 0).setColor(tint).setUv(u0, v1).setLight(light);
        consumer.addVertex(matrix, x1, y1, 0).setColor(tint).setUv(u1, v1).setLight(light);
        consumer.addVertex(matrix, x1, y0, 0).setColor(tint).setUv(u1, v0).setLight(light);
        pose.popPose();
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, SlashEffects::renderOnScreen);
    }

    /** The local player was struck: the slash crosses its own screen, as if seen from its eyes. */
    private static void renderOnScreen(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        long now = Util.getMillis();
        for (Slash slash : ACTIVE) {
            if (slash.entityId != mc.player.getId()) {
                continue;
            }
            int frame = slash.frame(now), echo = slash.echoFrame(now);
            if (echo >= 0) {
                drawOnScreen(graphics, slash, echo, slash.echoA & 0xFFFFFF | ECHO_ALPHA << 24, ECHO_ASIDE);
                drawOnScreen(graphics, slash, echo, slash.echoB & 0xFFFFFF | ECHO_ALPHA << 24, -ECHO_ASIDE);
            }
            if (frame >= 0 && slash.bold) {
                if (frame > 0) {
                    drawOnScreen(graphics, slash, frame - 1, slash.tint & 0xFFFFFF | BEFORE_ALPHA << 24, 0);
                }
                cutsOnScreen++;
            }
            if (frame >= 0) {
                drawOnScreen(graphics, slash, frame, slash.tint, 0);
            }
        }
    }

    private static void drawOnScreen(GuiGraphics graphics, Slash slash, int frame, int tint, float beside) {
        Art art = slash.art;
        float height = graphics.guiHeight() * SCREEN_HEIGHT_SHARE * Math.min(slash.size, MOST_ON_SCREEN);
        float scale = art == Art.SHEARS ? graphics.guiWidth() * BASIL_ON_SCREEN / art.w : height / art.h;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        // (The screen's own way: down is more. Turned the same way round as it is seen over anyone else.)
        pose.translate(graphics.guiWidth() / 2F + slash.aside * height, graphics.guiHeight() / 2F - slash.up * height, 0);
        pose.mulPose(Axis.ZP.rotation(-slash.turn));
        pose.scale(scale, scale, 1);
        float side = slash.flipped ? -1 : 1, own = slash.own ? 1 : 0;
        pose.translate((beside * 0.862F - MIDDLE_X * own) * side - art.w / 2F, -beside * 0.508F - MIDDLE_Y * own - art.h / 2F, 0);
        RenderSystem.enableBlend();
        graphics.setColor((tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, (tint >>> 24) / 255F);
        graphics.blit(art.texture, 0, 0, art.w, art.h, slash.flipped ? art.w : 0, frame * art.h, slash.flipped ? -art.w : art.w, art.h, art.w, art.h * art.frames);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        pose.popPose();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        ACTIVE.removeIf(slash -> slash.over(now));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }
}
