package com.omori.omorimod.client.glitch;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.glitch.GlitchDustBunny;
import com.omori.omorimod.glitch.GlitchEntities;
import com.omori.omorimod.glitch.GlitchGhostBunny;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchMob;
import com.omori.omorimod.glitch.GlitchSproutMole;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * A glitch drawn (see GlitchDesign): its mob's model and its OMORI drawing made solid, both as high as it is, each cut
 * down to its own bands of it (CutConsumer), so that together they make one thing. Each moment (3 ticks) it may
 * glitch: torn in slices slid sideways, the cut wandering, its halves swapping or one taking all of it, its colour
 * ghosts, the missing texture; more when hurt, when it skips, swelling; coming into the world it comes together
 * out of bits, dying it comes apart (its bands drifting off, its bits falling away).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class GlitchRenderer<T extends GlitchMob> extends MobRenderer<T, EntityModel<T>> {

    private static final ResourceLocation SPIDER_EYES = ResourceLocation.withDefaultNamespace("textures/entity/spider_eyes.png");
    private static final ResourceLocation ENDERMAN_EYES = ResourceLocation.withDefaultNamespace("textures/entity/enderman/enderman_eyes.png");
    private static final ResourceLocation BOGGED_OVERLAY = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/bogged_overlay.png");
    private static final ResourceLocation DROWNED_OUTER = ResourceLocation.withDefaultNamespace("textures/entity/zombie/drowned_outer_layer.png");
    private static final ResourceLocation CREEPER_POWER = ResourceLocation.withDefaultNamespace("textures/entity/creeper/creeper_armor.png");
    private static final int COMING_TICKS = 12;
    /** How far over its hitbox's width its model may reach (as a vanilla spider's legs). */
    private static final float OVERHANG = 1.15F;
    @Nullable
    private static ResourceLocation missing;

    private final GlitchKind kind;
    private final GlitchRigs.Rig rig;
    /** The slime's outer cube, the creeper's charge: drawn over the model. */
    @Nullable
    private final GlitchRigs.Rig over;
    private final CutConsumer cut = new CutConsumer();
    private final float shadow;
    /** The model at rest, in the glitch's space (blocks): its lowest and highest, its widest, its depth's middle and half. */
    private float minY, maxY, halfWidth, midZ, halfDepth;
    private boolean measured;

    public GlitchRenderer(EntityRendererProvider.Context context, GlitchKind kind, float shadow) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(T entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, shadow);
        this.kind = kind;
        this.shadow = shadow;
        rig = GlitchRigs.of(kind, context);
        over = switch (kind) {
            case DUST_BUNNY -> new GlitchRigs.Rig(context.bakeLayer(ModelLayers.SLIME_OUTER), "cube");
            case SPROUT_MOLE -> new GlitchRigs.Rig(context.bakeLayer(ModelLayers.CREEPER_ARMOR), "head", "body", "right_hind_leg",
                    "left_hind_leg", "right_front_leg", "left_front_leg");
            case POTTED_PLANT -> new GlitchRigs.Humanoid(context.bakeLayer(ModelLayers.BOGGED_OUTER_LAYER), GlitchRigs.Humanoid.Arms.BOW);
            case REVERSE_MERMAID -> new GlitchRigs.Humanoid(context.bakeLayer(ModelLayers.DROWNED_OUTER_LAYER), GlitchRigs.Humanoid.Arms.ZOMBIE);
            default -> null;
        };
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GlitchEntities.SPROUT_MOLE.get(), c -> new GlitchRenderer<>(c, GlitchKind.SPROUT_MOLE, 0.5F));
        event.registerEntityRenderer(GlitchEntities.FOREST_BUNNY.get(), c -> new GlitchRenderer<>(c, GlitchKind.FOREST_BUNNY, 0.45F));
        event.registerEntityRenderer(GlitchEntities.DUST_BUNNY.get(), c -> new GlitchRenderer<>(c, GlitchKind.DUST_BUNNY, 0.3F));
        event.registerEntityRenderer(GlitchEntities.BUG_BUNNY.get(), c -> new GlitchRenderer<>(c, GlitchKind.BUG_BUNNY, 0.7F));
        event.registerEntityRenderer(GlitchEntities.GHOST_BUNNY.get(), c -> new GlitchRenderer<>(c, GlitchKind.GHOST_BUNNY, 0.35F));
        event.registerEntityRenderer(GlitchEntities.GINGERDEAD_MAN.get(), c -> new GlitchRenderer<>(c, GlitchKind.GINGERDEAD_MAN, 0.45F));
        event.registerEntityRenderer(GlitchEntities.POTTED_PLANT.get(), c -> new GlitchRenderer<>(c, GlitchKind.POTTED_PLANT, 0.45F));
        event.registerEntityRenderer(GlitchEntities.REVERSE_MERMAID.get(), c -> new GlitchRenderer<>(c, GlitchKind.REVERSE_MERMAID, 0.45F));
        event.registerEntityRenderer(GlitchEntities.SQUIZZARD.get(), c -> new GlitchRenderer<>(c, GlitchKind.SQUIZZARD, 0.45F));
        event.registerEntityRenderer(GlitchEntities.WATERMELON_MIMIC.get(), c -> new GlitchRenderer<>(c, GlitchKind.WATERMELON_MIMIC, 0.5F));
        event.registerEntityRenderer(GlitchEntities.SHADY_MOLE.get(), c -> new GlitchRenderer<>(c, GlitchKind.SHADY_MOLE, 0.45F));
        event.registerEntityRenderer(GlitchEntities.RABBIT.get(), c -> new GlitchRenderer<>(c, GlitchKind.RABBIT, 0.45F));
        event.registerEntityRenderer(GlitchEntities.FISH_BUNNY.get(), c -> new GlitchRenderer<>(c, GlitchKind.FISH_BUNNY, 0.4F));
        event.registerEntityRenderer(GlitchEntities.MUSSEL.get(), c -> new GlitchRenderer<>(c, GlitchKind.MUSSEL, 0.55F));
        event.registerEntityRenderer(GlitchEntities.SHARK_FIN.get(), c -> new GlitchRenderer<>(c, GlitchKind.SHARK_FIN, 0.45F));
        event.registerEntityRenderer(GlitchEntities.SNALEY.get(), c -> new GlitchRenderer<>(c, GlitchKind.SNALEY, 0.7F));
    }

    @SubscribeEvent
    public static void reloads(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) resources -> {
            GlitchTextures.clear();
            missing = null;
        });
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return GlitchTextures.sprite(GlitchDesign.sprites(kind)[0]);
    }

    @Override
    protected float getShadowRadius(T entity) {
        return shadow * entity.getScale() * size(entity);
    }

    private static float size(GlitchMob entity) {
        return entity instanceof GlitchDustBunny dust ? dust.size() : 1;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        if (entity.seed() != 0) {
            draw(entity, partialTick, pose, buffers, light);
        }
        if (shouldShowName(entity)) {
            renderNameTag(entity, entity.getDisplayName(), pose, buffers, light, partialTick);
        }
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    private void draw(T entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        measure();
        GlitchDesign design = GlitchDesign.of(kind, entity.seed());
        // Its model as tall as its hitbox, but no wider nor longer than it (a little over: a spider's legs' tips); its
        // drawing as tall as the model then is.
        net.minecraft.world.entity.EntityDimensions box = entity.getType().getDimensions();
        float rigScale = Math.min(box.height() / (maxY - minY), box.width() * OVERHANG / (2 * Math.max(halfWidth, halfDepth)));
        float height = rigScale * (maxY - minY);
        float mobHalfDepth = halfDepth * rigScale;
        GlitchTextures.Drawing drawing = GlitchTextures.drawing(design, mobHalfDepth * design.depth / height);
        float pixel = height / drawing.height();
        float reachX = Math.max(halfWidth * rigScale, drawing.width() * pixel / 2), reachZ = Math.max(mobHalfDepth, drawing.mesh().halfDepth * pixel);
        Moment now = new Moment(entity, design, partialTick, height, reachX, reachZ);

        float age = entity.tickCount + partialTick;
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot) - bodyYaw);
        float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        boolean alive = entity.isAlive();
        float walk = alive ? entity.walkAnimation.position(partialTick) : 0, walkSpeed = alive ? Math.min(1, entity.walkAnimation.speed(partialTick)) : 0;
        if (now.stutter) {
            // (Its moves skipping: held where they were a moment ago.)
            walk -= walkSpeed * 2;
            age = (entity.tickCount / 3) * 3;
        }
        float white = 0, swellXZ = 1, swellY = 1, squishXZ = 1, squishY = 1;
        if (entity instanceof GlitchSproutMole mole) {
            // (A creeper's swelling.)
            float s = mole.swelling(partialTick), wobble = 1 + Mth.sin(s * 100) * s * 0.01F, f = (float) Math.pow(Mth.clamp(s, 0, 1), 3);
            swellXZ = (1 + f * 0.4F) * wobble;
            swellY = (1 + f * 0.1F) / wobble;
            white = (int) (s * 10) % 2 == 0 ? 0 : Mth.clamp(s, 0.5F, 1);
        } else if (entity instanceof GlitchDustBunny dust) {
            float squish = Mth.lerp(partialTick, dust.oSquish, dust.squish) / (dust.size() * 0.5F + 1), f = 1 / (squish + 1);
            squishXZ = f;
            squishY = 1 / f;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, white);
        boolean charging = entity instanceof GlitchGhostBunny ghost && ghost.charging();

        pose.pushPose();
        pose.translate(now.jerkX, now.jerkY, now.jerkZ);
        pose.mulPose(Axis.YP.rotationDegrees(180 - bodyYaw));
        float scale = entity.getScale() * size(entity);
        pose.scale(scale * design.stretchX * swellXZ * squishXZ, scale * design.stretchY * swellY * squishY, scale * design.stretchZ * swellXZ * squishXZ);
        cut.begin(pose.last().pose());
        cut.tears(now.tears);
        cut.drop(now.drop, entity.getId() * 31 + entity.tickCount);
        cut.spread(now.spread);
        cut.light(-1);
        ResourceLocation skin = now.missingMob ? missing() : GlitchTextures.skin(design, design.skin(charging));
        ResourceLocation drawn = now.missingDrawing ? missing() : drawing.texture();
        int passes = now.ghosts ? 3 : 1;
        for (int pass = 0; pass < passes; pass++) {
            boolean ghost = pass > 0;
            float side = pass == 1 ? now.ghostShift : -now.ghostShift;
            cut.shift(ghost ? side : 0, 0, 0);
            if (ghost) {
                cut.tint(pass == 1 ? 1 : 0.15F, pass == 1 ? 0.15F : 1, pass == 1 ? 0.2F : 1, 0.45F);
            } else {
                cut.tint(1, 1, 1, 1);
            }
            // Its mob's half.
            cut.bands(design.axis, now.cuts, now.first, 0);
            cut.to(buffers.getBuffer(ghost ? RenderType.entityTranslucent(skin) : RenderType.entityCutoutNoCull(skin)));
            pose.pushPose();
            pose.translate(0, -minY * rigScale, -midZ * rigScale);
            pose.scale(rigScale, rigScale, rigScale);
            // (As LivingEntityRenderer turns a model.)
            pose.scale(-1, -1, 1);
            pose.translate(0, -1.501F, 0);
            rig.animate(entity, walk, walkSpeed, age, headYaw, headPitch, partialTick);
            rig.render(pose, cut, light, overlay, -1);
            cut.finish();
            if (!ghost) {
                drawOver(entity, design, partialTick, age, pose, buffers, light, overlay, skin);
            }
            pose.popPose();
            // Its OMORI half.
            cut.bands(design.axis, now.cuts, now.first, 1);
            cut.to(buffers.getBuffer(ghost ? RenderType.entityTranslucent(drawn) : RenderType.entityCutoutNoCull(drawn)));
            pose.pushPose();
            pose.scale(pixel, pixel, pixel);
            drawing.mesh().render(pose, cut, light, overlay, -1);
            pose.popPose();
            cut.finish();
        }
        cut.shift(0, 0, 0);
        cut.tint(1, 1, 1, 1);
        pose.popPose();
    }

    /**
     * What its mob has over its model: the slime's see-through outside, the spider's and the enderman's eyes, the bogged's
     * mushrooms and the drowned's seaweed (corrupted as its skin), the creeper's charge as it swells.
     */
    private void drawOver(T entity, GlitchDesign design, float partialTick, float age, PoseStack pose, MultiBufferSource buffers, int light,
                          int overlay, ResourceLocation skin) {
        if (kind == GlitchKind.DUST_BUNNY && over != null) {
            cut.to(buffers.getBuffer(RenderType.entityTranslucent(skin)));
            over.render(pose, cut, light, overlay, -1);
            cut.finish();
        } else if (kind == GlitchKind.BUG_BUNNY || kind == GlitchKind.RABBIT) {
            cut.light(LightTexture.FULL_BRIGHT);
            cut.to(buffers.getBuffer(RenderType.eyes(kind == GlitchKind.BUG_BUNNY ? SPIDER_EYES : ENDERMAN_EYES)));
            rig.render(pose, cut, LightTexture.FULL_BRIGHT, overlay, -1);
            cut.finish();
            cut.light(-1);
        } else if ((kind == GlitchKind.POTTED_PLANT || kind == GlitchKind.REVERSE_MERMAID) && over != null) {
            over.copyPose(rig);
            ResourceLocation outer = GlitchTextures.skin(design, kind == GlitchKind.POTTED_PLANT ? BOGGED_OVERLAY : DROWNED_OUTER);
            cut.to(buffers.getBuffer(RenderType.entityCutoutNoCull(outer)));
            over.render(pose, cut, light, overlay, -1);
            cut.finish();
        } else if (entity instanceof GlitchSproutMole mole && over != null && mole.swelling(partialTick) > 0.3F) {
            float shift = age * 0.01F % 1;
            cut.to(buffers.getBuffer(RenderType.energySwirl(CREEPER_POWER, shift, shift)));
            over.copyPose(rig);
            over.render(pose, cut, light, overlay, 0xFF808080);
            cut.finish();
        }
    }

    /** Where its model reaches at rest, in the glitch's space (once). */
    private void measure() {
        if (measured) {
            return;
        }
        measured = true;
        Bounds bounds = new Bounds();
        PoseStack pose = new PoseStack();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501F, 0);
        // (Posed as it stands: a spider's legs bent down to the ground, not straight out.)
        rig.reset();
        rig.animate(null, 0, 0, 0, 0, 0, 0);
        rig.render(pose, bounds, 0, 0, -1);
        if (over != null && kind == GlitchKind.DUST_BUNNY) {
            over.render(pose, bounds, 0, 0, -1);
        }
        minY = bounds.min.y;
        maxY = Math.max(bounds.max.y, minY + 0.1F);
        halfWidth = Math.max(-bounds.min.x, bounds.max.x);
        midZ = (bounds.min.z + bounds.max.z) / 2;
        halfDepth = (bounds.max.z - bounds.min.z) / 2;
        com.mojang.logging.LogUtils.getLogger().debug("Glitch {} model: {} wide, {} high, {} long", kind, 2 * halfWidth, maxY - minY, 2 * halfDepth);
    }

    /** Minecraft's missing texture (magenta and black squares). */
    private static ResourceLocation missing() {
        if (missing == null) {
            NativeImage image = new NativeImage(64, 64, true);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    image.setPixelRGBA(x, y, ((x / 4 + y / 4) & 1) == 0 ? 0xFFF800F8 : 0xFF000000);
                }
            }
            missing = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "glitch/missing");
            Minecraft.getInstance().getTextureManager().register(missing, new DynamicTexture(image));
        }
        return missing;
    }

    /** How a glitch is this moment (the same on every client, from its seed and the moment). */
    private static final class Moment {
        float[] cuts;
        int first;
        float[][] tears = new float[0][];
        float drop, spread, ghostShift;
        float jerkX, jerkY, jerkZ;
        boolean ghosts, missingMob, missingDrawing, stutter;

        Moment(GlitchMob entity, GlitchDesign d, float partialTick, float height, float reachX, float reachZ) {
            int tick = entity.tickCount, moment = tick / 3, seed = d.seed;
            float dying = entity.deathTime > 0 ? Math.min(1, (entity.deathTime + partialTick) / 20) : 0;
            float coming = tick < COMING_TICKS ? 1 - (tick + partialTick) / COMING_TICKS : 0;
            boolean hurt = entity.hurtTime > 4, skipped = tick - entity.skippedAt < 8;
            float swell = entity instanceof GlitchSproutMole mole ? mole.swelling(partialTick) : 0;
            boolean glitching = CutConsumer.hash(moment, seed) < d.burst + swell * 0.6F || hurt || skipped || dying > 0 || coming > 0;
            // The cut, along its axis over the glitch's reach that way.
            float[] corners = {d.axis.x * -reachX, d.axis.x * reachX};
            float sLo = Math.min(corners[0], corners[1]) + Math.min(0, d.axis.y * height) + Math.min(d.axis.z * -reachZ, d.axis.z * reachZ);
            float sHi = Math.max(corners[0], corners[1]) + Math.max(0, d.axis.y * height) + Math.max(d.axis.z * -reachZ, d.axis.z * reachZ);
            float drift = glitching ? (CutConsumer.hash(moment, seed + 1) - 0.5F) * 2 * d.drift : 0;
            cuts = new float[d.cuts.length];
            for (int i = 0; i < cuts.length; i++) {
                cuts[i] = sLo + (d.cuts[i] + drift) * (sHi - sLo);
            }
            first = d.first;
            if (glitching && CutConsumer.hash(moment, seed + 2) < d.swaps) {
                first ^= 1;
            }
            if (glitching && CutConsumer.hash(moment, seed + 3) < d.takeover) {
                // One half takes all of it.
                cuts = new float[0];
                first = CutConsumer.hash(moment, seed + 4) < 0.5F ? 0 : 1;
            }
            if (glitching) {
                int n = 1 + (int) (CutConsumer.hash(moment, seed + 5) * d.tearsMost) + (dying > 0 ? 3 : 0);
                // Each tear in its own slot of height (so none overlap).
                int slots = n * 2;
                tears = new float[n][];
                int used = 0;
                for (int i = 0; i < slots && used < n; i++) {
                    if (CutConsumer.hash(moment * 7 + i, seed + 6) < (float) (n - used) / (slots - i)) {
                        float lo = height * i / slots, hi = height * (i + 0.4F + 0.6F * CutConsumer.hash(moment + i, seed + 8)) / slots;
                        float reach = d.tearReach * (1 + dying * 2 + swell);
                        tears[used++] = new float[]{lo, hi, (CutConsumer.hash(moment + i, seed + 9) - 0.5F) * 2 * reach,
                                (CutConsumer.hash(moment + i, seed + 10) - 0.5F) * reach * 0.5F};
                    }
                }
                tears = java.util.Arrays.copyOf(tears, used);
                ghosts = CutConsumer.hash(moment, seed + 11) < d.ghosts || dying > 0;
                ghostShift = 0.03F + 0.05F * CutConsumer.hash(moment, seed + 12);
                missingMob = CutConsumer.hash(moment, seed + 13) < d.missing;
                missingDrawing = CutConsumer.hash(moment, seed + 14) < d.missing * 0.5F;
                stutter = CutConsumer.hash(moment, seed + 15) < 0.5F;
            }
            float jerk = d.jerk * (glitching ? 3 : 1);
            if (jerk > 0) {
                jerkX = (CutConsumer.hash(tick, seed + 16) - 0.5F) * 2 * jerk;
                jerkY = (CutConsumer.hash(tick, seed + 17) - 0.5F) * jerk;
                jerkZ = (CutConsumer.hash(tick, seed + 18) - 0.5F) * 2 * jerk;
            }
            drop = Math.max(dying * 0.9F, coming);
            spread = dying * 0.5F;
        }
    }

    /** Where what is drawn into it reaches (the vertices as they come). */
    private static final class Bounds implements VertexConsumer {
        final Vector3f min = new Vector3f(Float.MAX_VALUE), max = new Vector3f(-Float.MAX_VALUE);

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            min.min(new Vector3f(x, y, z));
            max.max(new Vector3f(x, y, z));
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
