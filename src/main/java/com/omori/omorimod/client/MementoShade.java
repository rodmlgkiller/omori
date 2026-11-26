package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/**
 * What MEMENTO MORI does to its OMORI's face (followup/MementoMori; the user's: "despues de cada minijuego aumentara una
 * sombra que oscurecera los ojos y mas adelante la cara de omori"): with each of its words typed out a shadow grows on it
 * (client/MementoClient#gloom): over its eyes first, darker and darker; then down over the rest of its face, to its chin;
 * all its words typed, its whole face is dark, and stays so until what it ends in is over. A layer of the players'
 * renderers, on its head (as client/AngryEye's shadow is).
 * <p>
 * It is no flat square stuck on its face (it was: a black rectangle from one edge of its face to the other, which ended
 * dead at its face's corners; the user's: "el sombreoado de los ojos de omori no sera un cuadrado perfecto ya que queda
 * extraño al verse por los lados"). It is laid on its head's own pixels, each as dark as it is deep in the shadow
 * ({@link #shade}): under its brow and over its eyes at its darkest, thinning out upwards under its hair and downwards
 * over its cheeks; hanging lower towards the sides of its face than in its middle (an arch, not a bar: its cheeks'
 * outsides are in it before its mouth is); and going on round its head's corners onto its temples and its jaw, fading
 * out towards the back of its head (and, once it is down to its chin, under its chin): seen from one side it is a shadow
 * that goes round its head, not the edge of a flat thing.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class MementoShade {

    /**
     * Its face (pixels down from the top of its head, eight to its chin): where its brow is, and where its eyes end (what
     * is dark of it at first is between the two); how far over the top of its head's own surface it is laid.
     */
    private static final float BROW = 3.5F, UNDER_EYES = 6.1F, CHIN = 8, LIFT = 0.09F;
    /** How far above its brow it comes to, all of it on its face; how far under its chin its darkest then is (all of its face in it). */
    private static final float BROW_UP = 0.6F, PAST_CHIN = 0.6F;
    /** How much lower it hangs at the very sides of its face than in its middle (pixels), and how much higher it stands there. */
    private static final float HANGS = 1.7F, STANDS = 0.35F;
    /** Over how many pixels it thins out to nothing: downwards, and upwards. */
    private static final float THINS_DOWN = 1.6F, THINS_UP = 1.2F;
    /** How far round its head's corners it goes before it is gone (pixels back from its face): at first, and all of it on its face. */
    private static final float ROUND = 3.2F, ROUND_MOST = 5;
    /** Its eyes are at their darkest by this much of its gloom; from this much of it on, it goes down its face. */
    private static final float EYES_BY = 0.45F, FACE_FROM = 1 / 3F;
    /** How dark it is at its darkest. */
    private static final float DARKEST = 0.94F;
    /** For tests: how many times it has been drawn, how dark the last one was and how far down its face's middle it was at its darkest (pixels from its neck: 0 its chin). */
    private static int drawn;
    private static float darkDrawn, downDrawn;

    private MementoShade() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Layer(renderer));
            }
        }
    }

    private static float smooth(float x) {
        float t = Mth.clamp(x, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** How dark its eyes are with that much gloom (0 to 1 of {@link #DARKEST}); and how far down its face its shadow has come (0: under its eyes; 1: all of it). */
    private static float eyes(float gloom) {
        return (0.35F + 0.65F * Mth.clamp(gloom / EYES_BY, 0, 1)) * Math.min(1, gloom / 0.08F);
    }

    private static float face(float gloom) {
        float down = Mth.clamp((gloom - FACE_FROM) / (1 - FACE_FROM), 0, 1);
        return (float) Math.pow(down, 1.5);
    }

    /**
     * How deep in its shadow a point of its head's surface is (0: out of it; 1: at its darkest), its shadow that far down
     * its face ({@code face}: 0 to 1): {@code across} pixels from the middle of its face to its side (0 to 4), {@code down}
     * pixels from the top of its head, {@code back} pixels round its head's corner from its face (0: on its face itself).
     */
    static float shade(float across, float down, float back, float face) {
        // (An arch: hardly lower near its face's middle, more and more so towards its sides.)
        float side = Mth.clamp(across / 4, 0, 1), hang = (float) Math.pow(side, 1.5);
        float low = Mth.lerp(face, UNDER_EYES, CHIN + PAST_CHIN) + HANGS * hang, high = Mth.lerp(face, BROW, BROW - BROW_UP) - STANDS * hang;
        float deep = smooth((low + THINS_DOWN / 2 - down) / THINS_DOWN) * smooth((down - (high - THINS_UP / 2)) / THINS_UP);
        return back <= 0 ? deep : deep * smooth(1 - back / Mth.lerp(face, ROUND, ROUND_MOST));
    }

    /** A flat piece of its head's surface (pixels, its head's own: its four corners in turn), black, that dark. */
    private static void quad(VertexConsumer out, Matrix4f m, float dark, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3) {
        int a = Math.round(255 * Mth.clamp(dark, 0, 1));
        if (a <= 2) {
            return;
        }
        out.addVertex(m, x0 / 16, y0 / 16, z0 / 16).setColor(0, 0, 0, a);
        out.addVertex(m, x1 / 16, y1 / 16, z1 / 16).setColor(0, 0, 0, a);
        out.addVertex(m, x2 / 16, y2 / 16, z2 / 16).setColor(0, 0, 0, a);
        out.addVertex(m, x3 / 16, y3 / 16, z3 / 16).setColor(0, 0, 0, a);
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float gloom = MementoClient.gloom(player, partialTick);
            if (gloom <= 0.01F || player.isInvisible()) {
                return;
            }
            float dark = DARKEST * eyes(gloom), face = face(gloom);
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            Matrix4f m = pose.last().pose();
            VertexConsumer flat = buffers.getBuffer(RenderType.debugQuads());
            // (Its head's own pixels: x from -4 to 4, y from -8, its top, to 0, its chin; its face at z -4. Each a pixel of its
            // skin's, as dark as its middle is deep in the shadow; those at its head's corners out to where the pieces round
            // them are laid.)
            float edge = 4 + LIFT;
            for (int row = 0; row < 8; row++) {
                float y0 = row - 8, y1 = row == 7 ? LIFT : row - 7, down = row + 0.5F;
                // Its face.
                for (int col = 0; col < 8; col++) {
                    float x0 = col == 0 ? -edge : col - 4, x1 = col == 7 ? edge : col - 3;
                    float deep = shade(Math.abs(col - 3.5F), down, 0, face);
                    quad(flat, m, dark * deep, x0, y0, -edge, x0, y1, -edge, x1, y1, -edge, x1, y0, -edge);
                }
                // Round its corners: its temples and its jaw, each side, fading out towards the back of its head.
                for (int back = 0; back < 8; back++) {
                    float deep = shade(4, down, back + 0.5F, face);
                    if (deep <= 0.01F) {
                        break;
                    }
                    float z0 = back == 0 ? -edge : back - 4, z1 = back - 3;
                    quad(flat, m, dark * deep, -edge, y0, z0, -edge, y1, z0, -edge, y1, z1, -edge, y0, z1);
                    quad(flat, m, dark * deep, edge, y0, z0, edge, y1, z0, edge, y1, z1, edge, y0, z1);
                }
            }
            // Under its chin, once it is down to it: fading out towards its neck.
            for (int back = 0; back < 8; back++) {
                float z0 = back == 0 ? -edge : back - 4, z1 = back - 3;
                boolean any = false;
                for (int col = 0; col < 8; col++) {
                    float deep = shade(Math.abs(col - 3.5F), CHIN + 0.2F, back + 0.5F, face);
                    any |= deep > 0.01F;
                    float x0 = col == 0 ? -edge : col - 4, x1 = col == 7 ? edge : col - 3;
                    quad(flat, m, dark * deep, x0, LIFT, z0, x0, LIFT, z1, x1, LIFT, z1, x1, LIFT, z0);
                }
                if (!any) {
                    break;
                }
            }
            pose.popPose();
            drawn++;
            darkDrawn = dark;
            downDrawn = Math.min(0, Mth.lerp(face, UNDER_EYES, CHIN + PAST_CHIN) - CHIN);
        }
    }

    /** For tests: {how many times it has been drawn so far, how dark the last one drawn was, how far down its face's middle that one was at its darkest (pixels from its neck: -1.9 under its eyes, 0 its chin)}. */
    public static float[] drawnForTests() {
        return new float[]{drawn, darkDrawn, downDrawn};
    }

    /**
     * For tests: how dark a pixel of its head is with that much gloom (0 to 1): {@code across} pixels from the middle of its
     * face to its side, {@code down} pixels from the top of its head, {@code back} pixels round its head's corner from its
     * face (0: on its face).
     */
    public static float darkForTests(float gloom, float across, float down, float back) {
        return DARKEST * eyes(gloom) * shade(across, down, back, face(gloom));
    }
}
