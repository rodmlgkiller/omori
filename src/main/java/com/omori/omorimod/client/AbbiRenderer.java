package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbyssEntities;
import com.omori.omorimod.abyss.AbyssLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

import java.util.List;

/**
 * ABBI (abyss/AbbiEntity) as OMORI draws her fought (its battler, !battle_abbi: tools/abyss/AbyssOriginals), lying across
 * her lair from wall to wall (the user's: a wall herself, a little into each of its walls), facing west towards whoever
 * comes down her ladder, never turned to who looks; her four frames going round: neutral; a moment hurt when hit; her
 * emotion's own row (ANGRY, her ATTACK ORDER: its red outline; SAD: blue; HAPPY: yellow); beaten, her defeated row. Unseen
 * while she sleeps (the dark of her lair: client/AbyssClient); waking, she comes out of it; her ATTACK's shudder first;
 * not forgiven, she sinks away to nothing. With her:
 * <ul>
 * <li>her wall of TENTACLES behind whoever fights her (the user's), from wall to wall: up as she wakes, swaying while she
 * fights, back down once it is over;</li>
 * <li>her ERUPT: her TENTACLES bursting up all along its row (all but its gap), each turned to who looks, and back
 * down;</li>
 * <li>her LUNGE (the user's): each of its spots of the floor alight (a red glow, growing, brighter as its time comes),
 * then its TENTACLE out of it, slanting at where it was aimed, and back under at once.</li>
 * </ul>
 * A living one's renderer with no model (her picture is drawn by hand), the living's events sent: what is drawn over a
 * living thing (OMORI's hand picking her, a skill's animation, the knife's slash, her damage's props) is drawn over her
 * too, in front of what of her whoever looks has before its eyes ({@link #spot}; DrawnOver); never a HEART bar (hers is
 * over the screen: EntityOverlays) nor an aura (EmotionAuras).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class AbbiRenderer extends LivingEntityRenderer<AbbiEntity, EntityModel<AbbiEntity>> {

    static final ResourceLocation SHEET = OmoriSprites.rl("textures/entity/abyss/abbi.png");
    /** Her sheet: its cells (pixels), how many frames across and rows down (neutral, hurt, defeated, sad, angry, happy). */
    private static final int CELL_W = 365, CELL_H = 208, FRAMES = 4, ROWS = 6;
    /** How wide she lies (blocks: her lair's fourteen and a little into each wall), how far into the ground her picture's foot goes. */
    public static final float WIDE = 14.6F, SUNK = 0.4F;
    /** How tall the TENTACLES of her ERUPT stand (blocks). */
    private static final float ROW_TALL = 5.5F;
    /** Her wall of TENTACLES: how tall they stand, how far apart (blocks), how far they lean (degrees). */
    private static final float CAGE_TALL = 8.6F, CAGE_APART = 1, CAGE_LEAN = 9;
    /** Her LUNGE's TENTACLE: how long all of its picture would be (blocks: what is not out yet is under the floor). */
    private static final float LUNGE_LONG = 6.6F;
    /**
     * What is drawn over her (DrawnOver): as over something this tall standing this far in front of her, its middle at what
     * of her is before one's eyes, its head's top this far over that (a little under it: the hand and her damage's props
     * just over where one looks, in sight from close up too).
     */
    private static final float OVER_TALL = 3.4F, OVER_FRONT = 0.45F, OVER_TOP = -0.45F;

    /** What of her was last before the eyes of whoever looks here, for which of the things shown over her, of which ABBI. */
    private static Vec3 aimed;
    private static long aimedFor = -1;
    private static int aimedOf = -1;

    public AbbiRenderer(EntityRendererProvider.Context context) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(AbbiEntity entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AbyssEntities.ABBI.get(), AbbiRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(AbbiEntity abbi) {
        return SHEET;
    }

    @Override
    public boolean shouldRender(AbbiEntity abbi, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        // (Asleep she is unseen; her wall of TENTACLES may still be going back down.)
        return (abbi.state() != AbbiEntity.State.ASLEEP || abbi.cageUp(0) > 0) && abbi.distanceToSqr(x, y, z) < 128 * 128;
    }

    @Override
    public void render(AbbiEntity abbi, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(abbi, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        AbbiEntity.State state = abbi.state();
        float stateT = abbi.stateTicks() + partialTick;
        float alpha = switch (state) {
            case ASLEEP -> 0;
            case WAKING -> Mth.clamp(stateT / AbbiEntity.WAKE, 0, 1);
            case DYING -> 1 - Mth.clamp(stateT / AbbiEntity.DIE, 0, 1);
            default -> 1;
        };
        float cage = abbi.cageUp(partialTick);
        if (cage > 0) {
            cage(abbi, cage, partialTick, pose, buffers);
        }
        if (alpha <= 0.01F) {
            return;
        }
        int row = state == AbbiEntity.State.BEATEN || state == AbbiEntity.State.DYING ? 2 : abbi.hurtTime > 0 ? 1 : emotionRow(abbi);
        int frame = (int) (net.minecraft.Util.getMillis() / 170 % FRAMES);
        float tall = WIDE * CELL_H / CELL_W;
        // (Her ATTACK's shudder; not forgiven, sinking.)
        float shudder = abbi.act() == AbbiEntity.Act.ATTACK && abbi.actTicks() < AbbiEntity.TELL
                ? Mth.sin((abbi.tickCount + partialTick) * 2.6F) * 0.12F : 0;
        float sink = state == AbbiEntity.State.DYING ? tall * 0.6F * Mth.clamp(stateT / AbbiEntity.DIE, 0, 1) : 0;
        pose.pushPose();
        // Across her lair, facing west: the picture's own plane, whoever looks from wherever.
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.translate(shudder, -SUNK - sink, 0);
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES, v0 = row / (float) ROWS, v1 = (row + 1) / (float) ROWS;
        sprite(buffers.getBuffer(RenderType.entityTranslucent(SHEET)), pose, -WIDE / 2, 0, WIDE / 2, tall, u0, v0, u1, v1, (int) (255 * alpha));
        pose.popPose();
        if (abbi.act() == AbbiEntity.Act.ERUPT) {
            float t = abbi.actTicks() + partialTick;
            eruption(abbi, abbi.aim(), t - AbbiEntity.ERUPT_TELL, partialTick, pose, buffers);
            Vec3 second = abbi.secondRow();
            if (second != null) {
                eruption(abbi, second, t - AbbiEntity.ERUPT_TELL - AbbiEntity.ERUPT_AGAIN, partialTick, pose, buffers);
            }
        }
        lunges(abbi, partialTick, pose, buffers);
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(abbi, this, partialTick, pose, buffers, light));
    }

    /**
     * Where what is drawn over a living thing goes over her (DrawnOver): in front of what of her whoever looks here has
     * before its eyes ({@code now}: now; else as each thing shown over her began, so none slides along her as one looks
     * about: a slash stays where it struck).
     */
    static DrawnOver.Spot spot(AbbiEntity abbi, float partialTick, boolean now) {
        net.minecraft.world.entity.Entity viewer = Minecraft.getInstance().getCameraEntity();
        int id = abbi.getId();
        Vec3 live = viewer == null ? null : abbi.aimedAt(viewer.getEyePosition(partialTick), viewer.getViewVector(partialTick));
        long latest = Math.max(SkillAnimations.lastOn(id), Math.max(SlashEffects.lastOn(id), DamagePopups.lastOn(id)));
        if (live != null && (latest < 0 || latest != aimedFor || aimedOf != id || aimed == null)) {
            aimed = live;
            aimedFor = latest;
            aimedOf = id;
        }
        Vec3 at = abbi.getPosition(partialTick);
        AABB box = abbi.getBoundingBox();
        Vec3 point = now && live != null ? live : aimedOf == id && aimed != null ? aimed : new Vec3(box.minX, box.minY + 2.6, at.z);
        double y = Mth.clamp(point.y, box.minY + OVER_TALL / 2 + 0.1, box.minY + 5.4);
        double z = Mth.clamp(point.z, box.minZ + 0.8, box.maxZ - 0.8);
        return new DrawnOver.Spot(new Vec3(box.minX - OVER_FRONT - at.x, y - OVER_TALL / 2 - at.y, z - at.z), OVER_TALL, 1, OVER_TALL / 2 + OVER_TOP);
    }

    /**
     * Her wall of TENTACLES behind whoever fights her, {@code up} of the way up (0 under the floor .. 1 standing): one every
     * block from wall to wall across her lair, in two rows one behind the other, each leaning its own way and swaying, each
     * up a moment after the one before; facing along her lair (never turned to who looks: a wall).
     */
    private static void cage(AbbiEntity abbi, float up, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Vec3 at = abbi.getPosition(partialTick);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(AbbiTentacleRenderer.SHEET));
        int emotion = emotionRow(abbi);
        float wide = CAGE_TALL * AbbiTentacleRenderer.CELL_W / AbbiTentacleRenderer.CELL_H;
        float time = abbi.tickCount + partialTick;
        double floor = AbyssLayout.Floor.FINAL.y + 1;
        int i = 0;
        for (double z = AbyssLayout.LAIR_Z0 + 0.5; z < AbyssLayout.LAIR_Z1 + 1; z += CAGE_APART, i++) {
            float mine = Mth.clamp(up * 1.7F - (i * 5 % 7) * 0.1F, 0, 1);
            mine = mine * mine * (3 - 2 * mine);
            if (mine <= 0) {
                continue;
            }
            boolean back = i % 2 == 1;
            float lean = (back ? -1 : 1) * (CAGE_LEAN + 4 * Mth.sin(time * 0.07F + i * 1.9F));
            int frame = (int) ((net.minecraft.Util.getMillis() / 210 + i * 3L) % AbbiTentacleRenderer.FRAMES);
            float u0 = frame / (float) AbbiTentacleRenderer.FRAMES, u1 = (frame + 1) / (float) AbbiTentacleRenderer.FRAMES;
            float v0 = emotion / (float) AbbiTentacleRenderer.ROWS, v1 = (emotion + 1) / (float) AbbiTentacleRenderer.ROWS;
            pose.pushPose();
            pose.translate(AbbiEntity.CAGE_X + (back ? 0.2 : 0.8) - at.x, floor - (1 - mine) * CAGE_TALL - at.y, z - at.z);
            pose.mulPose(Axis.YP.rotationDegrees(-90));
            pose.mulPose(Axis.ZP.rotationDegrees(lean));
            sprite(out, pose, -wide / 2, 0, wide / 2, CAGE_TALL, back ? u1 : u0, v0, back ? u0 : u1, v1, 255);
            pose.popPose();
        }
    }

    /**
     * Her LUNGE's TENTACLES now: each one's spot of the floor alight from when it lit (a red glow growing, its rim bright,
     * brighter as its time comes), then its TENTACLE out of it along its slant (its tip first, the rest of it still under
     * the floor), there a moment, and back under; the glow going out with it.
     */
    private static void lunges(AbbiEntity abbi, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        List<AbbiEntity.Lunge> all = abbi.lunges();
        if (all.isEmpty()) {
            return;
        }
        Vec3 at = abbi.getPosition(partialTick);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(at);
        float now = (int) abbi.level().getGameTime() + partialTick;
        int out = AbbiEntity.LUNGE_OUT, stays = AbbiEntity.LUNGE_STAYS, back = AbbiEntity.LUNGE_BACK, tell = AbbiEntity.LUNGE_TELL;
        int emotion = emotionRow(abbi);
        int index = 0;
        for (AbbiEntity.Lunge lunge : all) {
            index++;
            float t = now - lunge.lit();
            if (t < 0 || t > tell + out + stays + back) {
                continue;
            }
            Vec3 from = lunge.from().subtract(at);
            // Its spot alight.
            float grow = Math.min(1, t / (tell * 0.5F));
            float radius = (float) AbbiEntity.LUNGE_SPOT * (0.35F + 0.65F * grow);
            float strength = t < tell ? 0.3F + 0.7F * t / tell : 1 - (t - tell) / (out + stays + back);
            strength *= 0.8F + 0.2F * Mth.sin(t * 1.3F);
            Matrix4f matrix = pose.last().pose();
            VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
            float y = (float) from.y + 0.03F;
            ring(glow, matrix, (float) from.x, y, (float) from.z, 0, radius * 0.85F, 0.55F * strength, 0.3F * strength);
            ring(glow, matrix, (float) from.x, y, (float) from.z, radius * 0.85F, radius, 0.3F * strength, strength);
            ring(glow, matrix, (float) from.x, y, (float) from.z, radius, radius * 1.25F, strength, 0);
            if (t < tell) {
                continue;
            }
            // Its TENTACLE: out fast, there a moment, back under.
            float s = t - tell;
            float far = s < out ? s / out : s < out + stays ? 1 : 1 - (s - out - stays) / back;
            far = Mth.clamp(far, 0, 1);
            Vec3 whole = lunge.end().subtract(lunge.from());
            float length = (float) whole.length() * (1 - (1 - far) * (1 - far));
            if (length < 0.05F) {
                continue;
            }
            Vec3 way = whole.normalize(), tip = from.add(way.scale(length));
            Vec3 side = way.cross(camera.subtract(from.add(tip).scale(0.5))).normalize()
                    .scale(LUNGE_LONG * AbbiTentacleRenderer.CELL_W / AbbiTentacleRenderer.CELL_H / 2);
            int frame = (int) ((net.minecraft.Util.getMillis() / 110 + index) % AbbiTentacleRenderer.FRAMES);
            float u0 = frame / (float) AbbiTentacleRenderer.FRAMES, u1 = (frame + 1) / (float) AbbiTentacleRenderer.FRAMES;
            float v0 = emotion / (float) AbbiTentacleRenderer.ROWS;
            float v1 = v0 + Math.min(1, length / LUNGE_LONG) / AbbiTentacleRenderer.ROWS;
            VertexConsumer sheet = buffers.getBuffer(RenderType.entityTranslucent(AbbiTentacleRenderer.SHEET));
            PoseStack.Pose last = pose.last();
            corner(sheet, last, tip.subtract(side), u0, v0);
            corner(sheet, last, from.subtract(side), u0, v1);
            corner(sheet, last, from.add(side), u1, v1);
            corner(sheet, last, tip.add(side), u1, v0);
        }
    }

    private static void corner(VertexConsumer out, PoseStack.Pose last, Vec3 at, float u, float v) {
        out.addVertex(last, (float) at.x, (float) at.y, (float) at.z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
    }

    /** A ring of red light lying on the floor round (x, y, z), from {@code inner} (that bright there) out to {@code outer} (that bright there): added to what is under it. */
    private static void ring(VertexConsumer out, Matrix4f matrix, float x, float y, float z, float inner, float outer, float innerBright, float outerBright) {
        int steps = 24;
        int a0 = (int) (255 * Mth.clamp(innerBright, 0, 1)), a1 = (int) (255 * Mth.clamp(outerBright, 0, 1));
        for (int i = 0; i < steps; i++) {
            float from = Mth.TWO_PI * i / steps, to = Mth.TWO_PI * (i + 1) / steps;
            float c0 = Mth.cos(from), s0 = Mth.sin(from), c1 = Mth.cos(to), s1 = Mth.sin(to);
            // (Its face up: seen from over the floor.)
            out.addVertex(matrix, x + c0 * inner, y, z + s0 * inner).setColor(255, 46, 74, a0);
            out.addVertex(matrix, x + c1 * inner, y, z + s1 * inner).setColor(255, 46, 74, a0);
            out.addVertex(matrix, x + c1 * outer, y, z + s1 * outer).setColor(255, 46, 74, a1);
            out.addVertex(matrix, x + c0 * outer, y, z + s0 * outer).setColor(255, 46, 74, a1);
        }
    }

    /**
     * Her TENTACLES up along a row of her ERUPT (its x, the floor, its gap's z), {@code since} ticks after they burst (not
     * yet, or over: none): up at once, there a moment, back down; one every two blocks from wall to wall, none in its gap.
     */
    private static void eruption(AbbiEntity abbi, Vec3 row, float since, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (since < 0 || since > AbbiEntity.ERUPT_UP) {
            return;
        }
        float up = since < 3 ? since / 3 : since > AbbiEntity.ERUPT_UP - 8 ? (AbbiEntity.ERUPT_UP - since) / 8 : 1;
        float wide = ROW_TALL * AbbiTentacleRenderer.CELL_W / AbbiTentacleRenderer.CELL_H;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = abbi.getPosition(partialTick);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(AbbiTentacleRenderer.SHEET));
        int emotion = emotionRow(abbi);
        for (double z = AbyssLayout.LAIR_Z0 + 1; z < AbyssLayout.LAIR_Z1 + 1; z += 2) {
            if (Math.abs(z - row.z) <= AbbiEntity.ERUPT_GAP / 2) {
                continue;
            }
            int frame = (int) ((net.minecraft.Util.getMillis() / 110 + (long) z) % AbbiTentacleRenderer.FRAMES);
            float u0 = frame / (float) AbbiTentacleRenderer.FRAMES, u1 = (frame + 1) / (float) AbbiTentacleRenderer.FRAMES;
            float v0 = emotion / (float) AbbiTentacleRenderer.ROWS, v1 = (emotion + 1) / (float) AbbiTentacleRenderer.ROWS;
            pose.pushPose();
            pose.translate(row.x - at.x, row.y - at.y - (1 - up) * ROW_TALL, z - at.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - row.x, camera.z - z)));
            sprite(out, pose, -wide / 2, 0, wide / 2, ROW_TALL, u0, v0, u1, v1, 255);
            pose.popPose();
        }
    }

    /**
     * The row of OMORI's battler that one's emotion is drawn with (its own outline for it: blue SAD, red ANGRY, yellow HAPPY;
     * so no aura of the mod's round it: client/EmotionAuras).
     */
    static int emotionRow(net.minecraft.world.entity.LivingEntity entity) {
        return switch (com.omori.omorimod.emotion.EmotionUtil.get(entity).family()) {
            case SAD -> 3;
            case ANGRY -> 4;
            case HAPPY -> 5;
            default -> 0;
        };
    }

    /** A picture from (x0, y0) to (x1, y1) in the pose's XY plane (facing +z), full bright whichever way it faces, so see-through. */
    static void sprite(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int alpha) {
        PoseStack.Pose last = pose.last();
        out.addVertex(last, x0, y1, 0).setColor(255, 255, 255, alpha).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
        out.addVertex(last, x0, y0, 0).setColor(255, 255, 255, alpha).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
        out.addVertex(last, x1, y0, 0).setColor(255, 255, 255, alpha).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
        out.addVertex(last, x1, y1, 0).setColor(255, 255, 255, alpha).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
    }

    @Override
    protected boolean shouldShowName(AbbiEntity abbi) {
        return false;
    }
}
