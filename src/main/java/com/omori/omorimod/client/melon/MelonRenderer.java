package com.omori.omorimod.client.melon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.melon.boss.MelonArm;
import com.omori.omorimod.melon.boss.MelonEntities;
import com.omori.omorimod.melon.boss.MelonMimic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;

/**
 * The melon mimic: very many watermelons grown into one thing, both kinds (green and the CHARMS' blue), both ways the mod
 * and OMORI have them (the block's cubes; OMORI's flat drawing made solid), some whole, some burst, some split into mouths
 * of their own, about a big one cracked open that is its mouth (MelonHeadShape), with fangs, an eye down its throat, vines
 * that crawl, and an arm of them out to each of its hands (MelonArm), clawed. Coming to be, it is all glitch: one, two,
 * four... a hundred and twenty eight, and cut, all at once, it is there (the user, 2026-12-26: "haz muchisimos gliches y
 * elimina el momento en el que las sandias se ponen a girar y a juntarse"; "mas horror y menos cartoon").
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class MelonRenderer<T extends Mob> extends MobRenderer<T, EntityModel<T>> {

    /** What a melon of it is: the block's cubes; OMORI's drawing made solid, whole or burst; split into a mouth. */
    private static final int CUBE = 0, SPRITE = 1, BROKEN = 2, MAW = 3;
    private static final boolean GREEN = false, BLUE = true;
    /** All of it darkened, rotting, both kinds alike. */
    private static final float[] DIM = {0.6F, 0.6F, 0.64F};

    /** One melon of it, where it is (blocks, turned with it: x its left, z before it). */
    private record Piece(int type, boolean charm, double x, double y, double z, float size, float turn, float tip, float[] colour) {
        Piece at(double nx, double ny, double nz) {
            return new Piece(type, charm, nx, ny, nz, size, turn, tip, colour);
        }

        Piece as(int newType, boolean newCharm) {
            return new Piece(newType, newCharm, x, y, z, size, turn, tip, colour);
        }

        Piece coloured(float[] c) {
            return new Piece(type, charm, x, y, z, size, turn, tip, c);
        }
    }

    private record Laid(float across, float up, float ahead, float size, float turn, int type, boolean charm) {
    }

    private static Laid set(float across, float up, float ahead, float size, float turn, int type, boolean charm) {
        return new Laid(across, up, ahead, size, turn, type, charm);
    }

    /** Its melons but for its head. */
    private static final Laid[] PILE = {
            set(-1.45F, 0.6F, 0.25F, 1.25F, 20, CUBE, GREEN), set(1.45F, 0.6F, 0.25F, 1.25F, -35, CUBE, BLUE),
            set(-1.1F, 0.55F, -1.0F, 1.2F, 70, CUBE, BLUE), set(1.1F, 0.55F, -1.0F, 1.2F, 140, CUBE, GREEN),
            set(0, 0.6F, -1.45F, 1.25F, 10, SPRITE, GREEN), set(-1.35F, 0.6F, 1.2F, 1.0F, 50, SPRITE, BLUE),
            set(1.35F, 0.55F, 1.2F, 1.15F, 28, MAW, GREEN), set(0, 0.6F, 0, 1.4F, 0, CUBE, GREEN),
            set(-1.85F, 1.7F, 0.15F, 1.3F, -55, MAW, BLUE), set(1.75F, 1.75F, 0.05F, 1.25F, -100, SPRITE, GREEN),
            set(-1.05F, 1.65F, -1.25F, 1.15F, 30, CUBE, GREEN), set(1.05F, 1.65F, -1.25F, 1.15F, 200, SPRITE, BLUE),
            set(0, 1.7F, -1.65F, 1.15F, 95, CUBE, BLUE), set(-0.95F, 2.7F, -1.0F, 1.05F, 15, SPRITE, GREEN),
            set(0.95F, 2.7F, -1.0F, 1.05F, 130, CUBE, BLUE), set(0, 2.75F, -1.4F, 1.1F, 60, CUBE, GREEN),
            set(-0.5F, 2.35F, -1.95F, 0.8F, 5, SPRITE, BLUE), set(0.55F, 2.3F, -1.95F, 0.9F, 150, MAW, GREEN),
            set(0, 1.6F, -0.75F, 1.4F, 40, CUBE, GREEN), set(0.05F, 3.45F, -1.7F, 0.75F, 25, SPRITE, GREEN),
            set(-0.75F, 0.42F, 1.5F, 0.75F, 12, SPRITE, GREEN), set(0.65F, 0.35F, 1.65F, 0.65F, 190, CUBE, BLUE),
            set(0, 0.25F, 2.05F, 0.65F, 45, BROKEN, BLUE), set(-2.3F, 0.3F, 1.1F, 0.85F, 0, BROKEN, GREEN),
            set(2.3F, 0.45F, 0.75F, 0.8F, 80, CUBE, GREEN), set(-2.15F, 0.55F, -0.6F, 0.9F, 220, CUBE, BLUE),
            set(2.15F, 0.6F, -0.55F, 0.95F, 0, SPRITE, BLUE), set(-1.65F, 2.8F, -0.25F, 0.95F, -30, MAW, GREEN),
            set(1.7F, 2.75F, -0.35F, 0.85F, 75, SPRITE, BLUE), set(-0.6F, 3.45F, -1.25F, 0.75F, 300, CUBE, BLUE),
            set(1.0F, 3.35F, -1.3F, 0.7F, 0, BROKEN, GREEN)};

    private static final int MOST = 128;
    /** Where its head's hinge is (blocks up; before it): its mouth (MelonMimic.mouth) before that. */
    private static final float HEAD_UP = 2.8F, HEAD_AHEAD = -0.05F;
    /** Where each of them is when there are very many (blocks), how it is turned. */
    private static final float[][] HEAP = new float[MOST][];

    static {
        RandomSource random = RandomSource.create(458);
        HEAP[0] = new float[]{0, 0.55F, 0, 0};
        for (int i = 1; i < MOST; i++) {
            float[] of = HEAP[i - Integer.highestOneBit(i)];
            double turn = random.nextDouble() * Math.PI * 2, far = 0.9 + random.nextDouble() * 0.9;
            HEAP[i] = new float[]{Mth.clamp(of[0] + (float) (Math.cos(turn) * far), -4.2F, 4.2F), Math.max(0.55F, of[1] + (random.nextFloat() - 0.35F) * 1.5F),
                    Mth.clamp(of[2] + (float) (Math.sin(turn) * far), -4.2F, 4.2F), random.nextFloat() * 360};
        }
    }

    /** For tests: how many of each type and kind were drawn last (type * 2 + kind), and how torn (0: not at all). */
    public static final int[] drawnForTests = new int[8];
    public static float forceForTests;

    public MelonRenderer(EntityRendererProvider.Context context, float shadow) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(T entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, shadow);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MelonEntities.MIMIC.get(), c -> new MelonRenderer<MelonMimic>(c, 0));
        event.registerEntityRenderer(MelonEntities.ARM.get(), c -> new MelonRenderer<MelonArm>(c, 0));
        event.registerEntityRenderer(MelonEntities.SHOT.get(), MelonShotRenderer::new);
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> MelonSprite.clear());
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    protected boolean shouldShowName(T entity) {
        return false;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        if (entity instanceof MelonMimic mimic) {
            draw(mimic, partialTick, pose, buffers);
        }
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    private static float ease(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** A melon's colour: hurt, red; angry, redder. */
    private static float[] colour(Mob of, float angry) {
        if (of.hurtTime > 0) {
            float k = 0.6F * of.hurtTime / Math.max(1, of.hurtDuration);
            return new float[]{1.3F, 1 - k, 1 - k};
        }
        return new float[]{1, 1 - 0.22F * angry, 1 - 0.3F * angry};
    }

    // ---------------------------------------------------------------- what it is now

    /** The cut: from so long before {@link MelonMimic#FUSES} to so long after, the scattered and the whole by turns. */
    private static final int CUT_BEFORE = 4, CUT_AFTER = 10;
    /** What is seen at each tick of it: H the melons scattered, F it, whole; N nothing. */
    private static final String CUT = "HFHNFHHFNFHFFF";

    /** How torn it is, that far into its coming to be (0: not at all; over 1 in the cut). */
    static float force(float age) {
        if (age < MelonMimic.DOUBLES) {
            return 0.3F + 0.45F * age / MelonMimic.DOUBLES;
        }
        if (age < MelonMimic.FUSES - CUT_BEFORE) {
            return 0.55F + 0.4F * (age - MelonMimic.DOUBLES) / (MelonMimic.FUSES - MelonMimic.DOUBLES);
        }
        if (age < MelonMimic.FUSES + CUT_AFTER) {
            return 1.6F;
        }
        if (age < MelonMimic.ROARS) {
            return 0.65F - 0.5F * (age - MelonMimic.FUSES - CUT_AFTER) / (MelonMimic.ROARS - MelonMimic.FUSES - CUT_AFTER);
        }
        return age < MelonMimic.ROARS + 14 ? 0.35F : 0.08F;
    }

    private static void draw(MelonMimic mimic, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        MelonMimic.Act act = mimic.act();
        float age = mimic.actAge(partialTick), ticks = mimic.tickCount + partialTick;
        long moment = mimic.tickCount;
        float yaw = Mth.rotLerp(partialTick, mimic.yBodyRotO, mimic.yBodyRot);
        float dying = mimic.deathTime > 0 ? Math.min(1, (mimic.deathTime + partialTick) / MelonMimic.DIES) : 0;
        java.util.Arrays.fill(drawnForTests, 0);
        boolean forming = act == MelonMimic.Act.FORM;
        float force = forming ? force(age) : dying > 0 ? 0.3F + 0.7F * dying : MelonGlitch.chance(moment / 3, 7, 7) < 0.035F ? 0.45F : 0;
        forceForTests = force;
        char seen = 'F';
        if (forming && age < MelonMimic.FUSES - CUT_BEFORE) {
            seen = 'H';
        } else if (forming && age < MelonMimic.FUSES + CUT_AFTER) {
            seen = CUT.charAt(Mth.clamp((int) age - (MelonMimic.FUSES - CUT_BEFORE), 0, CUT.length() - 1));
        }
        pose.pushPose();
        if (seen == 'H') {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            torn(heap(mimic, Math.min(age, MelonMimic.FUSES)), pose, buffers, moment, force);
            pose.popPose();
        } else if (seen == 'F') {
            whole(mimic, partialTick, yaw, pose, buffers, age, ticks, dying, force, moment);
        }
        if (forming || dying > 0) {
            MelonGlitch.air(pose, buffers, moment, force * (age > MelonMimic.ROARS && forming ? 0.5F : 1), 4.5F, 5.5F);
        }
        pose.popPose();
    }

    /** What it is made of coming to be: each out of the one it is of, ten ticks a doubling; their kinds jumping as they do. */
    private static List<Piece> heap(MelonMimic mimic, float age) {
        List<Piece> pieces = new ArrayList<>();
        long moment = mimic.tickCount;
        float force = force(age);
        for (int i = 0; i < MOST; i++) {
            float born = i == 0 ? 0 : MelonMimic.DOUBLES + 10 * (31 - Integer.numberOfLeadingZeros(i));
            float is = i == 0 ? 1 : ease((age - born) / 7);
            if (is <= 0) {
                break;
            }
            float[] at = HEAP[i], of = i == 0 ? at : HEAP[i - Integer.highestOneBit(i)];
            double x = Mth.lerp(is, of[0], at[0]), y = Mth.lerp(is, of[1], at[1]), z = Mth.lerp(is, of[2], at[2]);
            int pick = (int) (MelonGlitch.chance(0, i, 1) * 20);
            int type = i == 0 ? CUBE : pick < 10 ? CUBE : pick < 18 ? SPRITE : BROKEN;
            boolean charm = i != 0 && MelonGlitch.chance(0, i, 2) < 0.45F;
            // (Now and then it is another one for a tick or two.)
            if (MelonGlitch.chance(moment / 2, i, 3) < force * (i == 0 ? 0.5F : 0.16F)) {
                type = (int) (MelonGlitch.chance(moment / 2, i, 4) * 4);
                charm = MelonGlitch.chance(moment / 2, i, 5) < 0.5F;
            }
            float size = (0.45F + 0.55F * is) * (i == 0 ? 1.15F : 1);
            pieces.add(new Piece(type, charm, x, y, z, size, at[3], 0, colour(mimic, 0)));
        }
        return pieces;
    }

    /** Them, torn: slices slid aside, some gone, some where they are not, red and cyan. */
    private static void torn(List<Piece> pieces, PoseStack pose, MultiBufferSource buffers, long moment, float force) {
        if (force <= 0) {
            drawPieces(pieces, pose, buffers, moment);
            return;
        }
        List<Piece> now = new ArrayList<>(pieces.size());
        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            int band = (int) Math.floor(p.y * 1.6);
            double slide = MelonGlitch.chance(moment, band + 50, 11) < force * 0.4F ? (MelonGlitch.chance(moment, band + 50, 12) - 0.5) * 2.2 * force : 0;
            double slideZ = slide == 0 ? 0 : (MelonGlitch.chance(moment, band + 50, 13) - 0.5) * force;
            if (MelonGlitch.chance(moment, i, 14) < force * 0.09F) {
                continue;
            }
            double jump = MelonGlitch.chance(moment, i, 15) < force * 0.12F ? force : 0;
            float[] c = p.colour;
            float flash = MelonGlitch.chance(moment, i, 16);
            if (flash < force * 0.14F) {
                c = flash < force * 0.07F ? new float[]{1.7F, 0.25F, 0.4F} : new float[]{0.25F, 1.6F, 1.7F};
            }
            now.add(p.at(p.x + slide + (MelonGlitch.chance(moment, i, 17) - 0.5) * jump, p.y + (MelonGlitch.chance(moment, i, 18) - 0.5) * jump,
                    p.z + slideZ + (MelonGlitch.chance(moment, i, 19) - 0.5) * jump).coloured(c));
        }
        drawPieces(now, pose, buffers, moment);
        // (Copies of some, a moment behind where nothing was.)
        List<Piece> ghosts = new ArrayList<>();
        double off = 0.2 + 0.55 * force;
        for (int i = 0; i < now.size(); i++) {
            Piece p = now.get(i);
            float roll = MelonGlitch.chance(moment / 2, i, 20);
            if (roll < force * 0.13F) {
                boolean red = roll < force * 0.065F;
                ghosts.add(p.as(p.type == MAW ? CUBE : p.type, p.charm).at(p.x + (red ? -off : off), p.y, p.z)
                        .coloured(red ? new float[]{1.6F, 0.1F, 0.25F} : new float[]{0.1F, 1.5F, 1.6F}));
            }
        }
        drawPieces(ghosts, pose, buffers, moment);
    }

    /** It, whole. */
    private static void whole(MelonMimic mimic, float partialTick, float yaw, PoseStack pose, MultiBufferSource buffers, float age, float ticks, float dying,
                              float force, long moment) {
        MelonMimic.Act act = mimic.act();
        float angry = 1 - mimic.getHealth() / mimic.getMaxHealth();
        boolean forming = act == MelonMimic.Act.FORM, roars = forming && age > MelonMimic.ROARS + 3;
        float shake = 0.05F * angry * angry + 0.28F * dying + (roars ? 0.07F : 0);
        // (The same for a tick: torn, not a blur.)
        RandomSource random = RandomSource.create(moment * 341873128712L);
        random.nextInt();
        pose.pushPose();
        pose.translate((random.nextFloat() - 0.5F) * 2 * shake, 0, (random.nextFloat() - 0.5F) * 2 * shake);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        float swell = 1 + 0.18F * dying * (0.5F + 0.5F * Mth.sin(ticks * 1.7F));
        float open = open(act, age, ticks, angry, dying), up = up(act, age);
        float hurt = mimic.hurtTime > 0 ? 0.5F * mimic.hurtTime / Math.max(1, mimic.hurtDuration) : 0.14F * angry;
        VertexConsumer solid = buffers.getBuffer(Cubes.type());
        pool(solid, pose);
        List<Piece> pieces = new ArrayList<>();
        for (int side = 0; side < 2; side++) {
            arm(mimic, side, partialTick, yaw, pose, buffers, ticks, pieces);
        }
        pose.scale(swell, swell, swell);
        for (int i = 0; i < PILE.length; i++) {
            Laid p = PILE[i];
            float breath = 1 + 0.035F * Mth.sin(ticks * 0.11F + i * 1.7F), off = shake * 0.9F;
            // (Each jerks now and then, on its own.)
            float jerk = MelonGlitch.chance(moment / 4, i, 30) < 0.05F ? (MelonGlitch.chance(moment / 4, i, 31) - 0.5F) * 34 : 0;
            pieces.add(new Piece(p.type, p.charm, p.across * breath + (random.nextFloat() - 0.5F) * off, p.up * breath, p.ahead + (random.nextFloat() - 0.5F) * off,
                    p.size * breath, p.turn + 4 * Mth.sin(ticks * 0.09F + i * 2) + jerk, 6 * Mth.sin(ticks * 0.07F + i) + jerk * 0.5F, colour(mimic, angry)));
        }
        torn(pieces, pose, buffers, moment, force);
        solid = buffers.getBuffer(Cubes.type());
        vines(solid, pose, ticks, hurt, angry);
        head(mimic, pose, buffers, open, up, hurt, ticks, moment);
        pose.popPose();
    }

    /** How open its mouth is (0 to 1), and how far up it looks (degrees). */
    private static float open(MelonMimic.Act act, float age, float ticks, float angry, float dying) {
        // (Gaping as it breathes: its teeth, its red, its eye seen; snapping now and then.)
        float chatter = ticks % 71 < 9 ? 0.22F * Math.abs(Mth.sin(ticks * 2.6F)) : 0;
        float idle = 0.44F + 0.08F * Mth.sin(ticks * 0.11F) + 0.12F * angry - chatter;
        if (dying > 0) {
            return 0.5F + 0.4F * Mth.sin(ticks * 1.3F);
        }
        return switch (act) {
            case FORM -> {
                float k = ease((age - MelonMimic.ROARS) / 6) * ease((MelonMimic.FORMED - age) / 8);
                yield Mth.lerp(k, 0.2F, 0.92F + 0.08F * Mth.sin(ticks * 2.4F));
            }
            case SLAM -> age < MelonMimic.DOWN ? 0.45F : 0.14F;
            case BOTH -> age < MelonMimic.BOTH_DOWN ? 0.75F : 0.18F;
            case SPIT -> {
                float since = age - MelonMimic.SPITS;
                yield since < 0 ? 0.14F + 0.45F * ease(age / MelonMimic.SPITS) : 0.6F + 0.4F * Math.max(0, 1 - since % MelonMimic.SPITS_EVERY / 3);
            }
            case SEEDS -> age < MelonMimic.SEEDS_FROM ? 0.12F : age < MelonMimic.SEEDS_TO ? 0.45F + 0.12F * Mth.sin(age * 3) : 0.22F;
            case GUARD -> 0.06F + 0.03F * Mth.sin(ticks * 1.1F);
            default -> idle;
        };
    }

    private static float up(MelonMimic.Act act, float age) {
        return switch (act) {
            case FORM -> 22 * ease((age - MelonMimic.ROARS) / 10) * ease((MelonMimic.FORMED - age) / 10);
            case SPIT -> 48 * ease(age / MelonMimic.SPITS) * ease((MelonMimic.SPITS + 46 - age) / 12);
            case BOTH -> age < MelonMimic.BOTH_DOWN ? 18 * ease(age / 10) : -10 * ease((MelonMimic.BOTH_OVER - age) / 20);
            case GUARD -> -16;
            // (Its head hung towards whoever is before it.)
            default -> -9;
        };
    }

    // ---------------------------------------------------------------- the melons themselves

    private static int argb(float[] c, int rgb) {
        int argb = 0xFF000000;
        for (int k = 0; k < 3; k++) {
            int shift = 16 - 8 * k;
            argb |= Mth.clamp((int) ((rgb >> shift & 255) * c[k] * DIM[k]), 0, 255) << shift;
        }
        return argb;
    }

    private static void drawPieces(List<Piece> pieces, PoseStack pose, MultiBufferSource buffers, long moment) {
        if (pieces.isEmpty()) {
            return;
        }
        MelonMesh.begin();
        for (Piece p : pieces) {
            drawnForTests[p.type * 2 + (p.charm ? 1 : 0)]++;
            if (p.type != CUBE || p.size <= 0.02F) {
                continue;
            }
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            pose.mulPose(Axis.YP.rotationDegrees(p.turn));
            pose.mulPose(Axis.XP.rotationDegrees(p.tip));
            pose.scale(p.size, p.size, p.size);
            MelonMesh.draw(pose, p.charm, p.colour[0] * DIM[0], p.colour[1] * DIM[1], p.colour[2] * DIM[2]);
            pose.popPose();
        }
        MelonMesh.end();
        for (int i = 0; i < pieces.size(); i++) {
            Piece p = pieces.get(i);
            if (p.size <= 0.02F) {
                continue;
            }
            if (p.type == SPRITE || p.type == BROKEN) {
                pose.pushPose();
                pose.translate(p.x, p.y, p.z);
                MelonSprite.draw(pose, buffers, p.charm, p.type == BROKEN, p.size, p.tip, argb(p.colour, 0xFFFFFF));
                pose.popPose();
            } else if (p.type == MAW) {
                // A small mouth of its own, chattering.
                float bite = Math.max(0, Mth.sin((moment + i * 37) * 0.45F));
                maw(pose, buffers.getBuffer(Cubes.type()), p, 0.28F + 0.55F * bite * bite * bite);
            }
        }
    }

    private static void maw(PoseStack pose, VertexConsumer out, Piece p, float open) {
        pose.pushPose();
        pose.translate(p.x, p.y, p.z);
        pose.mulPose(Axis.YP.rotationDegrees(p.turn));
        pose.mulPose(Axis.XP.rotationDegrees(p.tip));
        float s = p.size * 0.44F / 16;
        pose.scale(s, s, s);
        pose.translate(0, 0, -MelonHeadShape.MIDDLE);
        half(out, pose, false, p.charm, 30 * open, p.colour, false);
        half(out, pose, true, p.charm, -48 * open, p.colour, false);
        pose.popPose();
    }

    /** One half of a head, hinged so far (degrees), its fangs with it. */
    private static void half(VertexConsumer out, PoseStack pose, boolean upper, boolean charm, float hinge, float[] tint, boolean great) {
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(hinge));
        for (MelonHeadShape.Face face : MelonHeadShape.half(upper, charm)) {
            int side = face.side();
            Cubes.face(out, pose, argb(tint, face.rgb()), side == 4 ? -1 : side == 5 ? 1 : 0, side == 0 ? -1 : side == 1 ? 1 : 0,
                    side == 2 ? -1 : side == 3 ? 1 : 0, face.at());
        }
        fangs(out, pose, upper, great);
        pose.popPose();
    }

    /** Long teeth round its rim, bloody at their roots, hooking in: more and finer on its own head. */
    private static void fangs(VertexConsumer out, PoseStack pose, boolean upper, boolean great) {
        // (None right before its eye; a long one to each side of it.)
        float[] at = great ? new float[]{-2.15F, -1.7F, -1.25F, -0.85F, -0.46F, 0.44F, 0.86F, 1.3F, 1.75F, 2.2F}
                : new float[]{-1.6F, -0.85F, -0.35F, 0.4F, 0.95F, 1.65F};
        for (int i = 0; i < at.length; i++) {
            float round = at[i] + (upper ? 0 : 0.17F), chance = MelonGlitch.chance(upper ? 1 : 2, i, 40);
            boolean long_ = great && (i == 4 || i == 5);
            float length = (long_ ? 12 : 3.5F + 4 * chance) * (upper ? 1 : 0.75F), way = upper ? -1 : 1;
            float[] root = MelonHeadShape.rim(round, 0.92F);
            float y = root[1] - way * 1.2F;
            for (int k = 0; k < 3; k++) {
                float thick = (long_ ? 1.3F : 0.95F) - (long_ ? 0.4F : 0.3F) * k, step = length / 3, in = 1 - 0.035F * k;
                float x = root[0] * in, z = MelonHeadShape.MIDDLE + (root[2] - MelonHeadShape.MIDDLE) * in;
                Cubes.lit(out, pose, x - thick, Math.min(y, y + way * step), z - thick, x + thick, Math.max(y, y + way * step), z + thick,
                        k == 0 ? 0xB0A076 : k == 1 ? 0xDDD4AC : 0xF4EED2);
                y += way * step;
            }
        }
    }

    // ---------------------------------------------------------------- its head

    /**
     * Its head, {@code open} so much, looking {@code up} (degrees): twitching; its eye down its throat on whoever looks; its
     * juice strung from jaw to jaw and dripping; a dry stalk.
     */
    private static void head(MelonMimic mimic, PoseStack pose, MultiBufferSource buffers, float open, float up, float hurt, float ticks, long moment) {
        VertexConsumer out = buffers.getBuffer(Cubes.type());
        long spell = moment / 43;
        boolean twitches = moment % 43 < 4 && MelonGlitch.chance(spell, 1, 50) < 0.6F;
        float roll = twitches ? (MelonGlitch.chance(spell, moment % 2 == 0 ? 2 : 3, 51) - 0.5F) * 34 : 3 * Mth.sin(ticks * 0.047F);
        float aside = twitches ? (MelonGlitch.chance(spell, 4, 52) - 0.5F) * 26 : 0;
        float[] tint = {1 + 0.3F * hurt, 1 - hurt, 1 - hurt};
        // (The neck it is held up on.)
        for (int side = -1; side <= 1; side++) {
            Vec3 root = new Vec3(side * 0.55, 1.7, -0.95), bend = new Vec3(side * 0.32, 2.45 + 0.04 * Mth.sin(ticks * 0.13F + side), -0.7),
                    end = new Vec3(side * 0.18, HEAD_UP, HEAD_AHEAD + 0.1);
            limb(out, pose, root, bend, side == 0 ? 0.2F : 0.12F, bruised(0x1B2412, hurt));
            limb(out, pose, bend, end, side == 0 ? 0.17F : 0.1F, bruised(0x26331A, hurt));
        }
        pose.pushPose();
        pose.translate(0, HEAD_UP, HEAD_AHEAD);
        pose.mulPose(Axis.YP.rotationDegrees(aside));
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.mulPose(Axis.XP.rotationDegrees(-up));
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        float lower = 34 * open, upper = -52 * open;
        half(out, pose, false, false, lower, tint, true);
        half(out, pose, true, false, upper, tint, true);
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(upper));
        stalk(out, pose, ticks);
        pose.popPose();
        eye(mimic, out, pose, moment);
        strings(out, pose, open, lower, upper);
        drips(out, pose, ticks, lower);
        pose.popPose();
    }

    /** A dry, broken stalk, crooked. */
    private static void stalk(VertexConsumer out, PoseStack pose, float ticks) {
        Vec3 at = new Vec3(0, MelonHeadShape.HIGH - 1, MelonHeadShape.MIDDLE);
        double[][] on = {{1, 4, -1}, {-3, 3, -2}, {-2.5, 0.5, -4}, {1.5, 3.5, -1}, {2, -1.5, -2.5}};
        for (int i = 0; i < on.length; i++) {
            Vec3 to = at.add(on[i][0] + 0.25 * Mth.sin(ticks * 0.11F + i), on[i][1], on[i][2]);
            limb(out, pose, at, to, 1.7F - 0.28F * i, i % 2 == 0 ? 0x4A3A22 : 0x362A18);
            at = to;
        }
    }

    /** One eye, far down its throat, that does not leave whoever looks. */
    private static void eye(MelonMimic mimic, VertexConsumer out, PoseStack pose, long moment) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(mimic.position());
        Vec3 way = Vec3.directionFromRotation(0, mimic.yBodyRot), left = new Vec3(way.z, 0, -way.x);
        double far = Math.max(1, camera.horizontalDistance());
        float px = (float) Mth.clamp(camera.dot(left) / far * 3.5, -2.2, 2.2), py = (float) Mth.clamp((camera.y - HEAD_UP) / far * 3, -1.4, 1.4);
        float m = MelonHeadShape.MIDDLE + 4;
        boolean blinks = moment % 97 < 3;
        float tall = blinks ? 0.7F : 6;
        pose.pushPose();
        pose.translate(0, 2.5F, 0);
        Cubes.lit(out, pose, -8, -tall + 1.5F, m + 1, 8, tall - 1.5F, m + 6, 0xD9D0AA);
        Cubes.lit(out, pose, -6, -tall, m + 1.5F, 6, tall, m + 5.5F, 0xF0E9C6);
        if (blinks) {
            pose.popPose();
            return;
        }
        // (Its veins, and what holds it to the dark behind it.)
        float[][] veins = {{-8, 0.8F, -4.2F, -0.2F}, {4, 1.8F, 8, 2.8F}, {3.4F, -3.4F, 5.8F, -2.4F}, {-5.8F, -3.2F, -3.4F, -2.4F}};
        for (float[] v : veins) {
            Cubes.lit(out, pose, v[0], v[1], m + 6, v[2], v[3] + 0.5F, m + 6.25F, 0xB01C1C);
        }
        Cubes.lit(out, pose, px - 3.3F, py - 3.3F, m + 6, px + 3.3F, py + 3.3F, m + 6.7F, 0xB0101A);
        Cubes.lit(out, pose, px - 0.9F, py - 3, m + 6.7F, px + 0.9F, py + 3, m + 7.1F, 0x080406);
        Cubes.lit(out, pose, px - 2.4F, py + 1.4F, m + 6.7F, px - 1.2F, py + 2.5F, m + 7.2F, 0xFFFDF0);
        pose.popPose();
        double[][] holds = {{-11, 7}, {11, 6}, {-9, -8}, {10, -7}};
        for (double[] h : holds) {
            limb(out, pose, new Vec3(h[0] > 0 ? 4 : -4, h[1] > 0 ? 2 : -2, m + 2), new Vec3(h[0], h[1], m - 4), 0.7F, 0x5A080E);
        }
    }

    /** Where a place of a half is when it is hinged so (degrees, about x). */
    private static Vec3 hinged(float[] at, float degrees) {
        double a = Math.toRadians(degrees), cos = Math.cos(a), sin = Math.sin(a);
        return new Vec3(at[0], at[1] * cos - at[2] * sin, at[1] * sin + at[2] * cos);
    }

    /** Its juice strung from jaw to jaw as they part, breaking. */
    private static void strings(VertexConsumer out, PoseStack pose, float open, float lower, float upper) {
        if (open < 0.08F) {
            return;
        }
        float[] rounds = {-1.35F, -0.62F, 0.34F, 1.05F, 1.5F};
        for (int i = 0; i < rounds.length; i++) {
            Vec3 top = hinged(MelonHeadShape.rim(rounds[i], 0.9F), upper), bottom = hinged(MelonHeadShape.rim(rounds[i] + 0.1F, 0.9F), lower);
            double length = top.distanceTo(bottom);
            float thick = (float) Mth.clamp(7 / Math.max(1, length), 0.25, 0.9);
            if (length < 24 + 6 * (i % 3)) {
                limb(out, pose, top, bottom, thick, 0x8E1018);
                Vec3 drop = top.lerp(bottom, 0.62);
                Cubes.lit(out, pose, (float) drop.x - 1, (float) drop.y - 1.4F, (float) drop.z - 1, (float) drop.x + 1, (float) drop.y + 1.4F, (float) drop.z + 1, 0xA0141C);
            } else {
                limb(out, pose, top, top.lerp(bottom, 0.22), 0.5F, 0x8E1018);
                limb(out, pose, bottom, bottom.lerp(top, 0.16), 0.6F, 0x8E1018);
            }
        }
    }

    private static void drips(VertexConsumer out, PoseStack pose, float ticks, float lower) {
        float[] rounds = {-1.0F, -0.28F, 0.12F, 0.75F};
        for (int i = 0; i < rounds.length; i++) {
            Vec3 from = hinged(MelonHeadShape.rim(rounds[i], 1), lower);
            float k = Mth.frac(ticks / (26 + 3 * i) + i * 0.37F), y = (float) from.y - 34 * k * k, long_ = 1.2F + 2.6F * k;
            Cubes.lit(out, pose, (float) from.x - 0.55F, y - long_, (float) from.z - 0.55F, (float) from.x + 0.55F, y, (float) from.z + 0.55F, 0x7E0C16);
        }
    }

    // ---------------------------------------------------------------- vines, arms, what it has bled

    /** A square piece of vine (or sinew, or claw) from one place to another, in whatever units the pose is. */
    private static void limb(VertexConsumer out, PoseStack pose, Vec3 from, Vec3 to, float thick, int rgb) {
        Vec3 d = to.subtract(from);
        double length = d.length();
        if (length < 1e-4) {
            return;
        }
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.atan2(d.y, Math.hypot(d.x, d.z))));
        Cubes.lit(out, pose, -thick, -thick, -thick * 0.5F, thick, thick, (float) length + thick * 0.5F, rgb);
        pose.popPose();
    }

    private static int bruised(int rgb, float hurt) {
        return hurt > 0 ? Cubes.mix(rgb, 0xFF2020, hurt) : rgb;
    }

    /** Vines crawling out of it along the ground, and others hooking up over it, thorned, writhing. */
    private static void vines(VertexConsumer out, PoseStack pose, float ticks, float hurt, float angry) {
        float fast = 0.07F + 0.1F * angry;
        // Root (across, up, ahead), which way (across, up, ahead) each piece of it goes on.
        float[][] from = {{-1.7F, 0.25F, 1.0F, -0.7F, 0, 0.55F}, {1.75F, 0.25F, 0.9F, 0.75F, 0, 0.5F}, {-1.9F, 0.2F, -0.6F, -0.8F, 0, -0.25F},
                {1.9F, 0.2F, -0.8F, 0.75F, 0, -0.4F}, {-0.6F, 0.2F, -1.9F, -0.25F, 0, -0.8F}, {0.8F, 0.2F, -1.85F, 0.35F, 0, -0.75F},
                {-0.9F, 0.15F, 1.7F, -0.2F, 0, 0.8F}, {0.45F, 3.0F, -1.7F, 0.15F, 0.85F, -0.15F}, {-1.3F, 2.9F, -1.1F, -0.45F, 0.72F, -0.1F},
                {1.45F, 2.6F, -1.2F, 0.6F, 0.65F, -0.05F}};
        for (int v = 0; v < from.length; v++) {
            float[] f = from[v];
            boolean up = f[4] > 0;
            Vec3 at = new Vec3(f[0], f[1], f[2]);
            int pieces = 8;
            for (int i = 0; i < pieces; i++) {
                float wave = Mth.sin(ticks * fast + i * 0.85F + v * 1.9F), other = Mth.cos(ticks * fast * 0.8F + i * 0.7F + v);
                // (Those going up bend over forwards as they go; those on the ground keep to it.)
                Vec3 step = new Vec3(f[3] * 0.3 + 0.09 * wave * (i + 1) / 4, up ? f[4] * 0.34 - 0.055 * i : 0.04 * other, f[5] * 0.3 + (up ? 0.035 * i : 0.09 * other));
                Vec3 to = at.add(step);
                if (!up) {
                    to = new Vec3(to.x, i == pieces - 1 ? 0.25 + 0.2 * Math.max(0, wave) : Math.max(0.07, to.y), to.z);
                }
                float thick = 0.12F - 0.011F * i;
                limb(out, pose, at, to, thick, bruised(i % 2 == 0 ? 0x26331A : 0x1B2412, hurt));
                if (i % 3 == 1) {
                    limb(out, pose, to, to.add(0.16 * other, 0.2, 0.16 * wave), 0.03F, bruised(0xA8A07C, hurt));
                }
                at = to;
            }
        }
    }

    /** What it has bled under it: the ground's own squares. */
    private static void pool(VertexConsumer out, PoseStack pose) {
        for (int i = 0; i < 70; i++) {
            float round = MelonGlitch.chance(3, i, 60) * Mth.TWO_PI, far = 3.1F * Mth.sqrt(MelonGlitch.chance(3, i, 61));
            float half = (1 + (int) (MelonGlitch.chance(3, i, 62) * 5)) / 16F;
            float x = Math.round(Mth.cos(round) * far * 16) / 16F, z = Math.round(Mth.sin(round) * far * 16) / 16F;
            Cubes.ground(out, pose, x - half, z - half, x + half, z + half, 0.012F + i * 0.00015F, i % 3 == 0 ? 0xFF4A0810 : 0xFF2C0408);
        }
    }

    /**
     * An arm: from its shoulder up and out and down to its hand, a sinew with melons strung on it, the hand a mouth with
     * claws. Its melons into {@code pieces}.
     */
    private static void arm(MelonMimic mimic, int side, float partialTick, float yaw, PoseStack pose, MultiBufferSource buffers, float ticks, List<Piece> pieces) {
        Vec3 way = Vec3.directionFromRotation(0, yaw), left = new Vec3(way.z, 0, -way.x);
        int s = side == 0 ? 1 : -1;
        MelonArm arm = mimic.armId(side) >= 0 && mimic.level().getEntity(mimic.armId(side)) instanceof MelonArm a ? a : null;
        float grown = arm != null ? 1 : mimic.grown(side);
        if (grown <= 0 || mimic.deathTime > 0) {
            return;
        }
        Vec3 shoulder = new Vec3(s * 1.9, 2.05, 0.2), hand = new Vec3(s * 2.7, 0.62, 1.5);
        if (arm != null) {
            Vec3 world = arm.getPosition(partialTick).subtract(mimic.getPosition(partialTick));
            hand = new Vec3(world.dot(left), world.y + 0.62, world.dot(way));
        }
        float angry = arm == null ? 0 : 1 - arm.getHealth() / arm.getMaxHealth(), shake = 0.09F * angry + (arm == null ? 0.05F : 0);
        Vec3 elbow = shoulder.lerp(hand, 0.5).add(s * 1.15, Math.max(0.9, 3.0 - 0.32 * shoulder.distanceTo(hand)), -0.35);
        float[] c = colour(arm == null ? mimic : arm, angry);
        VertexConsumer out = buffers.getBuffer(Cubes.type());
        float hurt = arm != null && arm.hurtTime > 0 ? 0.5F : 0;
        // The sinew.
        Vec3 last = shoulder;
        int joints = 14;
        for (int i = 1; i <= joints; i++) {
            float k = i / (float) joints;
            if (k > grown + 1e-3F) {
                break;
            }
            Vec3 at = shoulder.lerp(elbow, k).lerp(elbow.lerp(hand, k), k).add(0.07 * Mth.sin(ticks * 0.17F + i * 1.3F + side),
                    0.07 * Mth.cos(ticks * 0.14F + i), 0);
            limb(out, pose, last, at, 0.17F - 0.004F * i, bruised(i % 2 == 0 ? 0x26331A : 0x1B2412, hurt));
            if (i % 4 == 2) {
                limb(out, pose, at, at.add(s * 0.28, 0.24, -0.1), 0.035F, bruised(0xA8A07C, hurt));
            }
            last = at;
        }
        // Its melons on it, of each way and each kind.
        int[][] each = {{CUBE, 0}, {SPRITE, 1}, {CUBE, 1}, {SPRITE, 0}};
        int many = 7;
        for (int i = 1; i < many; i++) {
            float k = i / (float) many, is = Mth.clamp(grown * many - i + 1, 0, 1);
            Vec3 at = shoulder.lerp(elbow, k).lerp(elbow.lerp(hand, k), k);
            int[] what = each[(i + side * 2) % 4];
            float size = (0.86F - 0.05F * i) * (i % 2 == 0 ? 0.82F : 1) * is * (is < 1 ? 1 + 0.25F * Mth.sin(ticks * 1.4F) : 1);
            pieces.add(new Piece(what[0], what[1] == 1, at.x + (MelonGlitch.chance((long) ticks, i, 70 + side) - 0.5F) * 2 * shake,
                    at.y + (MelonGlitch.chance((long) ticks, i, 72 + side) - 0.5F) * shake, at.z, size, i * 67, 10 * Mth.sin(ticks * 0.1F + i), c));
        }
        if (grown < 0.99F) {
            return;
        }
        // Its hand: a mouth, open as it comes down, and claws hooked round before it.
        MelonMimic.Act act = mimic.act();
        boolean raised = (act == MelonMimic.Act.SLAM || act == MelonMimic.Act.BOTH) && hand.y > 1.6;
        float open = raised ? 0.85F : 0.18F + 0.22F * Math.abs(Mth.sin(ticks * 0.21F + side * 2));
        pose.pushPose();
        maw(pose, out, new Piece(MAW, side == 1, hand.x, hand.y + 0.08, hand.z - 0.05, 1.3F, s * 8, 0, c), open);
        pose.popPose();
        drawnForTests[MAW * 2 + side]++;
        for (int claw = 0; claw < 4; claw++) {
            double spread = (claw - 1.5) * 0.36, curl = 0.07 * Mth.sin(ticks * 0.16F + claw + side * 3);
            Vec3 root = hand.add(spread, -0.12, 0.38), knuckle = root.add(spread * 0.5, 0.28 + curl, 0.36), bend = knuckle.add(spread * 0.2, -0.18 - curl, 0.3),
                    tip = bend.add(-spread * 0.1, -0.34, 0.03);
            limb(out, pose, root, knuckle, 0.08F, bruised(0x1B2412, hurt));
            limb(out, pose, knuckle, bend, 0.058F, bruised(0x26331A, hurt));
            limb(out, pose, bend, bend.lerp(tip, 0.45), 0.042F, bruised(0x4A140C, hurt));
            limb(out, pose, bend.lerp(tip, 0.45), tip, 0.024F, bruised(0xCFC6A0, hurt));
        }
    }
}
