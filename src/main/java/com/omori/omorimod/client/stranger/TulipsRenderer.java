package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.StrangerSweepPose;
import com.omori.omorimod.effect.ModParticles;
import com.omori.omorimod.network.TulipsPayload;
import com.omori.omorimod.stranger.StrangerArena;
import com.omori.omorimod.stranger.Tulips;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * STRANGER's TULIPS (stranger/Tulips) drawn from the same times as they do their harm: red marks where a row comes up, as
 * its cacti's; white tulips (ours) bursting out of the ground, their cup of petals opening as they stand, two long leaves,
 * going under again; dirt thrown up, and a trail of it going under the ground to where the next row comes up.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class TulipsRenderer {

    private static final ResourceLocation STEM = texture("tulip_stem"), LEAF = texture("tulip_leaf"), PETAL = texture("tulip_petal"),
            WHITE = texture("white");
    /** A dry one's (its second phase). */
    private static final ResourceLocation DRY_STEM = texture("dry_tulip_stem"), DRY_LEAF = texture("dry_tulip_leaf"),
            DRY_PETAL = texture("dry_tulip_petal");
    private static final float[] LOWER_HALF = {0, 0.5F, 1, 0.5F, 1, 1, 0, 1}, UPPER_HALF = {0, 0, 1, 0, 1, 0.5F, 0, 0.5F};
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.85F, 0.05F, 0.08F), 1.0F);

    private record Shown(Tulips.Cast cast, long start) {
    }

    private static final List<Shown> SHOWN = new ArrayList<>();
    private static long ticks;

    static {
        TulipsPayload.clientHandler = payload -> {
            if (payload.cast().rows().isEmpty()) {
                SHOWN.clear();
            } else {
                SHOWN.add(new Shown(payload.cast(), ticks));
                StrangerSweepPose.sweep();
            }
        };
    }

    private TulipsRenderer() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/" + name + ".png");
    }

    /** For tests: how many calls are shown; how many of their tulips are out; how many are marked. */
    public static int shownForTests() {
        return SHOWN.size();
    }

    public static int outForTests() {
        return SHOWN.stream().mapToInt(s -> s.cast.rows().stream().filter(r -> Tulips.grown(r, ticks - s.start) > 0)
                .mapToInt(r -> r.tulips().size()).sum()).sum();
    }

    public static int markedForTests() {
        int marked = 0;
        for (Shown s : SHOWN) {
            long age = ticks - s.start;
            for (int k = 0; k < s.cast.rows().size(); k++) {
                if (marked(s.cast, k, age)) {
                    marked += s.cast.rows().get(k).tulips().size();
                }
            }
        }
        return marked;
    }

    /** Whether row {@code k}'s red mark shows {@code age} ticks after the call: till it is well out. */
    private static boolean marked(Tulips.Cast cast, int k, float age) {
        return age >= cast.markFrom(k) && age < cast.rows().get(k).at() + Tulips.RISES * 0.6F;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SHOWN.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        ticks++;
        SHOWN.removeIf(s -> ticks - s.start >= s.cast.life());
        for (Shown s : SHOWN) {
            particles(mc.level, s.cast, ticks - s.start);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWN.clear();
    }

    private static void particles(ClientLevel level, Tulips.Cast cast, long age) {
        RandomSource random = level.random;
        List<Tulips.Row> rows = cast.rows();
        for (int k = 0; k < rows.size(); k++) {
            Tulips.Row row = rows.get(k);
            // (Dry ones shed: a withered petal or two while they stand.)
            if (cast.dry() && Tulips.grown(row, age) > 0.5F && !row.tulips().isEmpty() && age % 3 == 0) {
                Vec3 at = row.tulips().get(random.nextInt(row.tulips().size()));
                level.addParticle(new DustParticleOptions(new Vector3f(0.56F, 0.43F, 0.24F), 0.8F), at.x + (random.nextDouble() - 0.5) * 0.3,
                        at.y + 0.7 + random.nextDouble() * 0.2, at.z + (random.nextDouble() - 0.5) * 0.3, 0, -0.05, 0);
            }
            if (marked(cast, k, age)) {
                // Red motes over the marks, a few at a time.
                for (int i = (int) (age % 6); i < row.tulips().size(); i += 6) {
                    Vec3 at = row.tulips().get(i);
                    level.addParticle(RED, at.x + (random.nextDouble() - 0.5) * 0.4, at.y + 0.1, at.z + (random.nextDouble() - 0.5) * 0.4,
                            0, 0.02, 0);
                }
            }
            boolean rising = age == row.at(), sinking = age == row.at() + Tulips.RISES + Tulips.STANDS;
            if (rising || sinking) {
                for (Vec3 at : row.tulips()) {
                    ParticleOptions dirt = dirt(level, at);
                    for (int i = rising ? 3 : 1; i > 0; i--) {
                        double a = random.nextDouble() * Math.PI * 2;
                        level.addParticle(dirt, at.x + Math.cos(a) * 0.2, at.y + 0.05, at.z + Math.sin(a) * 0.2,
                                Math.cos(a) * 0.6, rising ? 1.4 + random.nextDouble() : 0.6, Math.sin(a) * 0.6);
                    }
                }
            }
            // Under the ground to the next row: puffs of it going that way.
            long from = row.at() + Tulips.RISES + Tulips.STANDS - 2;
            if (k + 1 < rows.size() && age >= from && age < rows.get(k + 1).at() && !row.tulips().isEmpty()
                    && !rows.get(k + 1).tulips().isEmpty()) {
                double way = (age - from + 1.0) / (rows.get(k + 1).at() - from);
                List<Vec3> next = rows.get(k + 1).tulips();
                for (int i = 0; i < 5; i++) {
                    int j = random.nextInt(row.tulips().size());
                    Vec3 a = row.tulips().get(j), b = next.get(Math.min(j, next.size() - 1)), at = a.lerp(b, way);
                    level.addParticle(dirt(level, at), at.x + (random.nextDouble() - 0.5) * 0.3, at.y + 0.05,
                            at.z + (random.nextDouble() - 0.5) * 0.3, cast.way().x * 0.4, 0.8, cast.way().z * 0.4);
                }
            }
        }
    }

    /** What comes up with them: splinters of the boards on the stage, else the ground's own crumbs. */
    private static ParticleOptions dirt(ClientLevel level, Vec3 at) {
        if (StrangerArena.onStage(level, at.x, at.y, at.z)) {
            return ModParticles.STAGE_DUST.get();
        }
        BlockState ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.05, at.z));
        return ground.isAir() ? ModParticles.STAGE_DUST.get() : new BlockParticleOption(ParticleTypes.BLOCK, ground);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        // (After the block entities: the stage's boards are drawn by one, and would cover the see-through marks.)
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || SHOWN.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        PoseStack.Pose pose = poseStack.last();
        int light = LightTexture.FULL_BRIGHT;

        VertexConsumer marks = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        for (Shown s : SHOWN) {
            float age = ticks - s.start + partial;
            for (int k = 0; k < s.cast.rows().size(); k++) {
                if (marked(s.cast, k, age)) {
                    for (Vec3 at : s.cast.rows().get(k).tulips()) {
                        Shapes.mark(marks, pose, at, 0.26, Shapes.beating(age));
                    }
                }
            }
        }
        buffers.endBatch(RenderType.entityTranslucentEmissive(WHITE));

        // One texture at a time, every tulip's part of it (their hearts plain white).
        for (boolean dry : new boolean[]{false, true}) {
            for (ResourceLocation part : new ResourceLocation[]{STEM, LEAF, PETAL, WHITE}) {
                ResourceLocation skin = !dry ? part : part == STEM ? DRY_STEM : part == LEAF ? DRY_LEAF : part == PETAL ? DRY_PETAL : WHITE;
                VertexConsumer faces = buffers.getBuffer(RenderType.entityCutoutNoCull(skin));
                for (Shown s : SHOWN) {
                    if (s.cast.dry() != dry) {
                        continue;
                    }
                    float age = ticks - s.start + partial;
                    for (int k = 0; k < s.cast.rows().size(); k++) {
                        Tulips.Row row = s.cast.rows().get(k);
                        float grown = Tulips.grown(row, age);
                        if (grown <= 0) {
                            continue;
                        }
                        // The cup opens as it stands, and shuts as it goes under.
                        float open = Mth.clamp((age - row.at() - 2) / 5, 0, 1) * grown;
                        for (int i = 0; i < row.tulips().size(); i++) {
                            tulip(faces, pose, part, s.cast, k * 101 + i, row.tulips().get(i), grown, open, light);
                        }
                    }
                }
                buffers.endBatch(RenderType.entityCutoutNoCull(skin));
            }
        }
        poseStack.popPose();
    }

    /** That part ({@code part}'s texture) of one tulip, {@code grown} out of the ground (from under it), its cup {@code open}. */
    private static void tulip(VertexConsumer out, PoseStack.Pose pose, ResourceLocation part, Tulips.Cast cast, int number, Vec3 at,
                              float grown, float open, int light) {
        RandomSource random = RandomSource.create(cast.seed() * 31L + number * 7919L);
        double size = 0.9 + random.nextDouble() * 0.25, turn = random.nextDouble() * Math.PI * 2;
        double tall = 0.74 * size + random.nextDouble() * 0.1, lean = 0.05 + random.nextDouble() * 0.12;
        Vec3 axis = new Vec3(cast.way().x * lean + (random.nextDouble() - 0.5) * 0.12, 1,
                cast.way().z * lean + (random.nextDouble() - 0.5) * 0.12).normalize();
        // All of it coming up out of the ground together.
        Vec3 foot = at.add(0, -(1 - grown) * (tall + 0.36 * size), 0), top = foot.add(axis.scale(tall));
        // (A dry one's head hung over, its stem weak under it.)
        Vec3 head = axis;
        if (cast.dry()) {
            double hung = random.nextDouble() * Math.PI * 2;
            head = axis.add(Math.cos(hung) * 1.3, -1.1 - random.nextDouble() * 0.5, Math.sin(hung) * 1.3).normalize();
        }
        if (part == STEM) {
            Shapes.stem(out, pose, foot, top, 0.03 * size, turn, 0.5, 0, 0xFFFFFFFF, light);
        } else if (part == LEAF) {
            // Three round the stem, so never all seen edge-on.
            for (int leaf = 0; leaf < 3; leaf++) {
                double a = turn + leaf * Math.PI * 2 / 3 + (random.nextDouble() - 0.5) * 0.7;
                Vec3 away = new Vec3(Math.cos(a), 0, Math.sin(a)), half = new Vec3(-away.z, 0, away.x).scale(0.085 * size);
                Vec3 root = foot.add(axis.scale(0.02 + 0.05 * leaf));
                Vec3 mid = root.add(away.scale(0.15 * size)).add(0, 0.27 * size, 0);
                Vec3 tip = mid.add(away.scale(0.07 * size)).add(0, (0.2 + random.nextDouble() * 0.16) * size, 0);
                Shapes.sprite(out, pose, mid.subtract(half), mid.add(half), root.add(half), root.subtract(half), LOWER_HALF, 0xFFFFFFFF, light);
                Shapes.sprite(out, pose, tip.subtract(half), tip.add(half), mid.add(half), mid.subtract(half), UPPER_HALF, 0xFFFFFFFF, light);
            }
        } else if (part == PETAL) {
            Vec3[] across = Shapes.across(head, turn);
            for (int petal = 0; petal < 6; petal++) {
                // (Some of a dry one's already dropped.)
                if (cast.dry() && petal % 2 == 1 && random.nextBoolean()) {
                    continue;
                }
                boolean outer = petal % 2 == 0;
                double a = petal * Math.PI / 3, spread = outer ? 1 : 0.78;
                Vec3 dir = across[0].scale(Math.cos(a)).add(across[1].scale(Math.sin(a)));
                Vec3 width = head.cross(dir).normalize().scale((outer ? 0.095 : 0.082) * size * (cast.dry() ? 0.8 : 1));
                Vec3 low = top.add(dir.scale(0.025 * size));
                Vec3 belly = top.add(dir.scale((0.09 + 0.025 * open) * size * spread)).add(head.scale(0.11 * size));
                Vec3 tip = top.add(dir.scale((0.035 + 0.09 * open) * size * spread)).add(head.scale((outer ? 0.29 : 0.25) * size));
                Shapes.sprite(out, pose, belly.subtract(width), belly.add(width), low.add(width.scale(0.55)), low.subtract(width.scale(0.55)),
                        LOWER_HALF, 0xFFFFFFFF, light);
                Shapes.sprite(out, pose, tip.subtract(width), tip.add(width), belly.add(width), belly.subtract(width), UPPER_HALF,
                        0xFFFFFFFF, light);
            }
        } else {
            Shapes.beam(out, pose, top, top.add(axis.scale(0.1 * size)), 0.03 * size, turn, 0xFFEFEDEA, light);

        }
    }
}
