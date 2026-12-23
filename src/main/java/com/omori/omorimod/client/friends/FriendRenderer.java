package com.omori.omorimod.client.friends;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.CutOutSprites;
import com.omori.omorimod.client.MariThrownRenderer;
import com.omori.omorimod.friends.AubreyBoss;
import com.omori.omorimod.friends.FriendBoss;
import com.omori.omorimod.friends.FriendEntities;
import com.omori.omorimod.friends.FriendKind;
import com.omori.omorimod.friends.HeroBoss;
import com.omori.omorimod.friends.KelBoss;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * KEL?, AUBREY? and HERO? as they are in their scene: OMORI's map sprites (blackspace/characters: dw_kel, dw_kel_throw,
 * tag_aubrey_hammer, dw_hero), 16 px a block and 2 px thick, turned to the camera, the way each faces shown by its
 * sprite's rows. What they do is OMORI's frames for it: KEL's throw and his ball bounced, AUBREY's bat, HERO's whistle,
 * his jump and his dish held out. Hurt, a flicker of the glitch; beaten, it tears them apart and they are gone.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class FriendRenderer extends MobRenderer<FriendBoss, EntityModel<FriendBoss>> {

    private static final ResourceLocation KEL = sheet("dw_kel"), KEL_THROW = sheet("dw_kel_throw"), AUBREY = sheet("tag_aubrey_hammer"),
            HERO = sheet("dw_hero");
    private static final ResourceLocation MARKS = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/kite_kid/marks.png");
    private static final float WHITE_U0 = 2 / 3F + 0.01F, WHITE_U1 = 1 - 0.01F;
    /** 16 px a block; how thick they are (px); the nothing under their feet in their frames (px). */
    private static final float PX = 1 / 16F, DEPTH = 2;
    private static final int UNDER = 1, AUBREY_UNDER = 7;
    private static final int[] WALK = {0, 1, 2, 1};
    /** The glitch's colours, as the scene's others: pink, cyan, violet, dark. */
    private static final int[] TINTS = {0xFFFF6EC8, 0xFF2CF5FF, 0xFF9A72FF, 0xFF4A2E72};

    /** A frame: its sheet (w x h), column and row, size. */
    private record Frame(ResourceLocation sheet, int w, int h, int column, int row, int size) {
        static Frame kel(int column, int row) {
            return new Frame(KEL, 384, 256, column, row, 32);
        }

        static Frame ball(int column, int row) {
            return new Frame(KEL_THROW, 384, 256, column, row, 32);
        }

        static Frame aubrey(int column, int row) {
            return new Frame(AUBREY, 768, 512, column, row, 64);
        }

        static Frame hero(int column, int row) {
            return new Frame(HERO, 384, 256, column, row, 32);
        }
    }

    public FriendRenderer(EntityRendererProvider.Context context) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(FriendBoss entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0.45F);
    }

    static ResourceLocation sheet(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/blackspace/characters/" + name + ".png");
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FriendEntities.KEL.get(), FriendRenderer::new);
        event.registerEntityRenderer(FriendEntities.AUBREY.get(), FriendRenderer::new);
        event.registerEntityRenderer(FriendEntities.HERO.get(), FriendRenderer::new);
        event.registerEntityRenderer(FriendEntities.KEL_BALL.get(), KelBallRenderer::new);
        event.registerEntityRenderer(FriendEntities.HERO_THROWN.get(), MariThrownRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(FriendBoss entity) {
        return switch (entity.friend) {
            case KEL -> KEL;
            case AUBREY -> AUBREY;
            case HERO -> HERO;
        };
    }

    /** (Its name is its bar's.) */
    @Override
    protected boolean shouldShowName(FriendBoss entity) {
        return false;
    }

    @Override
    public void render(FriendBoss entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        draw(entity, partialTick, pose, buffers);
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    // ---------------------------------------------------------------- which frame

    /** 0 its front seen, 1 facing the picture's left, 2 its right, 3 its back (OMORI's rows). */
    private static int side(FriendBoss entity, float partialTick, Vec3 camera, Vec3 at) {
        float body = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float toCamera = (float) Math.toDegrees(Math.atan2(-(camera.x - at.x), camera.z - at.z));
        float facing = Mth.wrapDegrees(body - toCamera);
        return Math.abs(facing) <= 45 ? 0 : Math.abs(facing) >= 135 ? 3 : facing > 0 ? 1 : 2;
    }

    private static Frame frame(FriendBoss entity, int side, float partialTick) {
        double moved = Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float ticks = entity.tickCount + partialTick, age = entity.actAge() + partialTick;
        int step = moved > 0.02 ? WALK[(int) (ticks / (moved > 0.22 ? 2.6F : 4F)) % 4] : 1;
        return switch (entity.friend) {
            case KEL -> kel(entity, side, step, age, ticks);
            case AUBREY -> aubrey(entity, side, step, age);
            case HERO -> hero(entity, side, step, age, ticks);
        };
    }

    private static Frame kel(FriendBoss entity, int side, int step, float age, float ticks) {
        if (!entity.fights() && entity.isAlive()) {
            // (Before it, as in the scene: bouncing his ball on the spot.)
            return bounced(ticks / 18F % 1);
        }
        return switch (entity.act()) {
            case THROW -> thrown(side, age < KelBoss.WIND_UP ? 0 : age < KelBoss.WIND_UP + 4 ? 1 : 2);
            case CHARGE -> age < KelBoss.CHARGE_TICKS - 5 ? bounced(age / Math.max(4, 11 - age / 6) % 1)
                    : thrown(side, age < KelBoss.CHARGE_TICKS ? 0 : age < KelBoss.CHARGE_TICKS + 5 ? 1 : 2);
            default -> Frame.kel(step, side);
        };
    }

    /** His ball bounced: in his hand, down, on the ground, up again. */
    private static Frame bounced(float k) {
        int[][] frames = {{2, 6}, {1, 4}, {0, 4}, {0, 5}};
        int[] f = frames[Mth.clamp((int) (k * 4), 0, 3)];
        return Frame.ball(f[0], f[1]);
    }

    /** His throw, by the way he faces: wound up, his arm coming down, after it. */
    private static Frame thrown(int side, int part) {
        int[][][] frames = {{{6, 3}, {7, 3}, {8, 3}}, {{5, 1}, {3, 1}, {4, 1}}, {{3, 3}, {5, 3}, {4, 3}}, {{6, 1}, {7, 1}, {8, 1}}};
        int[] f = frames[side][part];
        return Frame.ball(f[0], f[1]);
    }

    private static Frame aubrey(FriendBoss entity, int side, int step, float age) {
        int column = side * 3;
        return switch (entity.act()) {
            case SWING -> {
                if (age < AubreyBoss.RAISES - 1) {
                    yield raised(column, (int) (age / (AubreyBoss.RAISES - 1) * 4));
                }
                float after = age - (AubreyBoss.RAISES - 1);
                yield after < 5 ? Frame.aubrey(column + Math.min(2, (int) (after / 1.7F)), 2)
                        : Frame.aubrey(column + Math.min(2, (int) ((after - 5) / 3)), 3);
            }
            case DASH_AIM -> raised(column, Math.min(3, (int) (age / 2.5F)));
            case DASH -> Frame.aubrey(column + ((int) (age / 2) % 2 == 0 ? 1 : 0), 2);
            case REST -> age < 14 ? Frame.aubrey(column + Math.min(2, (int) (age / 5)), 3) : Frame.aubrey(7, 4 + side);
            default -> Frame.aubrey(6 + step, 4 + side);
        };
    }

    /** Her bat raised, further and further back (0 to 3). */
    private static Frame raised(int column, int k) {
        return k <= 0 ? Frame.aubrey(column + 2, 0) : Frame.aubrey(column + Math.min(2, k - 1), 1);
    }

    private static Frame hero(FriendBoss entity, int side, int step, float age, float ticks) {
        return switch (entity.act()) {
            case WHISTLE -> {
                int row = age < 6 ? 0 : age < HeroBoss.WHISTLES ? 1 : age < HeroBoss.WHISTLES + 9 ? 2 : 3;
                yield Frame.hero(9 + WALK[(int) (ticks / 3) % 4], row);
            }
            case COOKIE -> age < HeroBoss.CROUCHES ? Frame.hero(3, 4) : age < HeroBoss.CROUCHES + 3 ? Frame.hero(4, 4)
                    : !entity.onGround() ? Frame.hero(5, 4) : Frame.hero(3, 5);
            case FOOD -> age < HeroBoss.FOOD_OUT ? Frame.hero(6 + Math.min(2, (int) (age / 3)), 4) : Frame.hero(6 + Math.min(2, (int) ((age - HeroBoss.FOOD_OUT) / 3)), 5);
            default -> Frame.hero(step, side);
        };
    }

    // ---------------------------------------------------------------- drawn

    private void draw(FriendBoss entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = entity.getPosition(partialTick);
        Frame f = frame(entity, side(entity, partialTick, camera, at), partialTick);
        boolean going = entity.deathTime > 0 || entity.isDeadOrDying();
        float gone = going ? Math.min(1, (entity.deathTime + partialTick) / FriendBoss.GOING_TICKS) : 0;
        float hurt = entity.hurtTime > 0 ? 0.45F * entity.hurtTime / Math.max(1, entity.hurtDuration) : 0;
        float glitch = going ? 0.55F + 0.45F * gone : hurt;
        RandomSource random = RandomSource.create((entity.tickCount * 341873128712L) ^ entity.getId() * 132897987541L);
        random.nextInt();
        int plain = 0xFFFFFFFF;
        float shake = 0;
        if (hurt > 0 && !going) {
            plain = 0xFFFF8A8A;
        } else if (entity.act() == FriendBoss.Act.DASH_AIM || entity.act() == FriendBoss.Act.CHARGE && entity.actAge() < KelBoss.CHARGE_TICKS) {
            // (About to: flickering, AUBREY red, KEL violet; steady once it is set.)
            float age = entity.actAge() + partialTick, p = 0.5F + 0.5F * Mth.sin(age * (entity.aimSet() ? 2.4F : 1.1F));
            int low = 120 + (int) (110 * p);
            plain = entity.friend == FriendKind.AUBREY ? 0xFFFF0000 | low << 8 | low : 0xFF0000FF | low + 25 << 16 | low << 8;
            shake = entity.aimSet() ? 0.05F : 0.02F;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        if (shake > 0) {
            pose.translate((random.nextFloat() - 0.5F) * 2 * shake, 0, 0);
        }
        // Going, at the end: as a television's picture, into a line.
        float line = going ? Mth.clamp((gone - 0.65F) / 0.35F, 0, 1) : 0;
        pose.scale(PX * (1 + 0.9F * line), PX, PX);
        if (line > 0) {
            pose.translate(0, 15 * line, 0);
            pose.scale(1, Math.max(0.02F, (1 - line) * (1 - line)), 1);
        }
        pose.translate(0, -(f.size == 64 ? AUBREY_UNDER : UNDER), 0);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(f.sheet));
        int u = f.column * f.size, v = f.row * f.size;
        if (glitch <= 0) {
            CutOutSprites.draw(out, pose, f.sheet, f.w, f.h, u, v, f.size, f.size, DEPTH, plain);
        } else {
            // Torn in bands of its rows of pixels: slid aside, some gone, some in the glitch's colours.
            for (int band = 0; band < f.size; band += 2) {
                float slide = random.nextFloat() < glitch * 0.8F ? (random.nextFloat() - 0.5F) * 26 * glitch : 0;
                boolean missing = random.nextFloat() < glitch * (going ? 0.15F + 0.45F * gone : 0.05F);
                int tint = random.nextFloat() < glitch * 0.6F ? TINTS[random.nextInt(going ? TINTS.length : 2)] : plain;
                if (missing) {
                    continue;
                }
                pose.pushPose();
                pose.translate(Math.round(slide), f.size - band - 2, 0);
                CutOutSprites.draw(out, pose, f.sheet, f.w, f.h, u, v + band, f.size, 2, DEPTH, tint);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    // ---------------------------------------------------------------- a dash's way

    /**
     * The way AUBREY? is about to dash, on the ground before her: red, faint while it turns after OMORI, filling up from her
     * on to where she gets to, bright and still once it is set; its edges brighter, so that what is off it is plain.
     */
    static void drawMarks(PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partialTick) {
        for (var entity : Minecraft.getInstance().level.entitiesForRendering()) {
            if (!(entity instanceof AubreyBoss aubrey) || aubrey.act() != FriendBoss.Act.DASH_AIM && aubrey.act() != FriendBoss.Act.DASH || !aubrey.isAlive()) {
                continue;
            }
            Vec3 at = aubrey.getPosition(partialTick);
            float age = aubrey.actAge() + partialTick, half = (float) AubreyBoss.DASH_HALF, length = (float) AubreyBoss.DASH_LENGTH + half;
            boolean set = aubrey.aimSet(), dashing = aubrey.act() == FriendBoss.Act.DASH;
            if (dashing) {
                // (Her way ends where it did: what is left of it before her.)
                length -= (float) (age * AubreyBoss.DASH_LENGTH / AubreyBoss.DASH_TICKS);
                if (length <= 0.3F) {
                    continue;
                }
            }
            float yaw = aubrey.aim() * Mth.DEG_TO_RAD, wx = -Mth.sin(yaw), wz = Mth.cos(yaw), sx = -wz, sz = wx;
            float full = dashing ? 1 : Math.min(1, age / AubreyBoss.MARKED);
            pose.pushPose();
            pose.translate(at.x - camera.x, Math.floor(at.y + 0.01) + 0.045 - camera.y, at.z - camera.z);
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(MARKS));
            float beat = set ? 0.12F * Mth.sin(age * 2.2F) : 0.05F * Mth.sin(age * 0.8F);
            strip(out, pose, sx, sz, wx, wz, -half, half, 0, length, 0, colour(1, 0.12F, 0.2F, (set ? 0.42F : 0.2F) + beat));
            strip(out, pose, sx, sz, wx, wz, -half, half, 0, length * full, 0.004F, colour(1, 0.1F, 0.18F, set ? 0.35F : 0.25F));
            float edge = 0.1F;
            int bright = colour(1, 0.75F, 0.8F, set ? 0.95F : 0.5F);
            strip(out, pose, sx, sz, wx, wz, -half, -half + edge, 0, length, 0.008F, bright);
            strip(out, pose, sx, sz, wx, wz, half - edge, half, 0, length, 0.008F, bright);
            strip(out, pose, sx, sz, wx, wz, -half + edge, half - edge, length - edge, length, 0.008F, bright);
            pose.popPose();
        }
    }

    /** A strip of the ground: from a0 to a1 aside, from l0 to l1 along. */
    private static void strip(VertexConsumer out, PoseStack pose, float sx, float sz, float wx, float wz, float a0, float a1, float l0, float l1,
                              float y, int colour) {
        Matrix4f m = pose.last().pose();
        float[][] corners = {{a1, l0, WHITE_U0, 0}, {a1, l1, WHITE_U0, 1}, {a0, l1, WHITE_U1, 1}, {a0, l0, WHITE_U1, 0}};
        for (float[] c : corners) {
            out.addVertex(m, sx * c[0] + wx * c[1], y, sz * c[0] + wz * c[1]).setColor(colour).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        }
    }

    private static int colour(float r, float g, float b, float a) {
        return (int) (Mth.clamp(a, 0, 1) * 255) << 24 | (int) (r * 255) << 16 | (int) (g * 255) << 8 | (int) (b * 255);
    }
}
