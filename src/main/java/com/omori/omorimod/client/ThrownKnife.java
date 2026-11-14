package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * TRICKSHOT's knife out of OMORI's hand (followup/HappyFollowUps; client/HappyClient says what happens to it): thrown, it
 * flies point first at whom it was thrown at, a white streak behind it, faster than the eye follows; it is in it then, its
 * hilt out of its chest, wherever that one is knocked to and kept; and it is OMORI's own again as its drop kick lands, or
 * with a glitch about its hand (its target dead of it, or the rest come to nothing): torn squares, black and white, its
 * knife there and not there for a moment. Meanwhile its hand is empty (client/KnifeDisplay), in its own eyes too.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ThrownKnife {

    /** How big it is drawn (as in its hand), how long its streak is at most (blocks) and how far into whom it hits its point goes. */
    private static final float SIZE = 0.85F, STREAK = 4.5F, IN = 0.28F;
    /** Its glitch: how far about its hand its squares come (blocks), and how often they change (ms). */
    private static final float GLITCH_ABOUT = 0.34F;
    private static final long GLITCH_STEP = 45;

    /** One knife out of its hand. */
    private static final class Flight {
        final int who, target;
        /** When it leaves its hand (Util.getMillis), and how long it flies (ticks). */
        final long leaves;
        final int flies;
        /** From where it flew, which way, and where in its target it is (from its target's feet), each once known. */
        @Nullable
        Vec3 from, way, in;
        /** When it is its own again (0: not said yet); its glitch: since when, for how long (0: none). */
        long back, glitch, glitchMs;

        Flight(int who, int target, long leaves, int flies) {
            this.who = who;
            this.target = target;
            this.leaves = leaves;
            this.flies = flies;
        }
    }

    /** By whose it is. The client's main thread only. */
    private static final Map<Integer, Flight> OUT = new HashMap<>();
    /** For tests: how many times one was drawn flying, in its target, and glitching. */
    private static final int[] DRAWN = new int[3];

    private ThrownKnife() {
    }

    /** That one's knife leaves its hand at {@code leaves} (Util.getMillis), thrown at {@code target}, flying for {@code flies} ticks. */
    static void thrown(int who, int target, long leaves, int flies) {
        OUT.put(who, new Flight(who, target, leaves, Math.max(1, flies)));
    }

    /** ...and is its own again at {@code when} (its drop kick landing). */
    static void back(int who, long when) {
        Flight flight = OUT.get(who);
        if (flight != null) {
            flight.back = when;
        }
    }

    /** ...or from now, with a glitch about its hand for {@code ticks}. */
    static void glitch(int who, int ticks) {
        Flight flight = OUT.computeIfAbsent(who, id -> new Flight(id, -1, Util.getMillis(), 1));
        flight.glitch = Util.getMillis();
        flight.glitchMs = ticks * 50L;
    }

    /** ...or at once, and no more of it (cut short). */
    static void gone(int who) {
        OUT.remove(who);
    }

    /** client/KnifeDisplay: whether that one's knife is not in its hand now (thrown; or glitching back: there and not there). */
    static boolean away(Entity entity) {
        Flight flight = OUT.isEmpty() ? null : OUT.get(entity.getId());
        if (flight == null) {
            return false;
        }
        long now = Util.getMillis();
        if (flight.glitch != 0) {
            float through = (now - flight.glitch) / (float) flight.glitchMs;
            // (There more and more often, and for good a little before its glitch is over.)
            float chance = (Mth.murmurHash3Mixer((int) (now / GLITCH_STEP) * 31 + flight.who) >>> 8) / (float) (1 << 24);
            return through < 0.85F && chance > through * 1.1F - 0.15F;
        }
        return now >= flight.leaves && (flight.back == 0 || now < flight.back);
    }

    /** For tests: whether that one's knife is out of its hand in the world now (flying, or in its target). */
    public static boolean outForTests(Entity entity) {
        Flight flight = OUT.get(entity.getId());
        return flight != null && flight.glitch == 0 && Util.getMillis() >= flight.leaves && (flight.back == 0 || Util.getMillis() < flight.back);
    }

    /** For tests: whether that one's knife is glitching back into its hand now. */
    public static boolean glitchingForTests(Entity entity) {
        Flight flight = OUT.get(entity.getId());
        return flight != null && flight.glitch != 0;
    }

    /** For tests: how many times a knife was drawn flying, in its target, glitching. */
    public static int[] drawnForTests() {
        return DRAWN.clone();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (OUT.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        OUT.values().removeIf(flight -> mc.level == null || mc.level.getEntity(flight.who) == null
                || flight.glitch != 0 && now >= flight.glitch + flight.glitchMs
                || flight.glitch == 0 && flight.back != 0 && now >= flight.back
                // (Nothing said of it for far too long: its own again.)
                || now - flight.leaves > 60_000);
    }

    /** About where that one's knife hand is (its right, before it), as its body is turned. */
    private static Vec3 hand(Entity who, float partial) {
        float turn = who instanceof LivingEntity living ? Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot) : who.getYRot();
        Vec3 ahead = Vec3.directionFromRotation(0, turn), right = new Vec3(-ahead.z, 0, ahead.x);
        return who.getPosition(partial).add(0, who.getBbHeight() * 0.68, 0).add(ahead.scale(0.45)).add(right.scale(0.38));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (OUT.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long now = Util.getMillis();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (Flight flight : OUT.values()) {
            Entity who = mc.level.getEntity(flight.who);
            if (who == null || now < flight.leaves) {
                continue;
            }
            if (flight.glitch != 0) {
                // (In its own eyes: by its hand as it sees it, low on its right, and as small as that near is.)
                boolean own = who == mc.player && mc.getCameraEntity() == who && mc.options.getCameraType().isFirstPerson();
                org.joml.Vector3f look = event.getCamera().getLookVector(), left = event.getCamera().getLeftVector(), up = event.getCamera().getUpVector();
                Vec3 at = own ? new Vec3(look.x * 0.9 - left.x * 0.52 - up.x * 0.42, look.y * 0.9 - left.y * 0.52 - up.y * 0.42, look.z * 0.9 - left.z * 0.52 - up.z * 0.42)
                        : hand(who, partial).subtract(camera);
                glitch(pose, buffers, at, event.getCamera().rotation(), flight, now, own ? 0.4F : 1);
                continue;
            }
            if (flight.back != 0 && now >= flight.back) {
                continue;
            }
            Entity target = mc.level.getEntity(flight.target);
            if (flight.from == null) {
                flight.from = hand(who, partial);
            }
            if (target == null) {
                continue;
            }
            float t = (now - flight.leaves) / 50F;
            Vec3 feet = target.getPosition(partial), chest = feet.add(0, target.getBbHeight() * 0.62, 0);
            ItemStack knife = who instanceof Player player ? KnifeRules.knifeOf(player) : ItemStack.EMPTY;
            if (knife.isEmpty()) {
                continue;
            }
            Vec3 at;
            if (t < flight.flies) {
                Vec3 to = chest.subtract(flight.from);
                flight.way = to.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : to.normalize();
                at = flight.from.add(to.scale(t / flight.flies));
                streak(pose, buffers, at.subtract(camera), flight.way, (float) Math.min(STREAK, at.distanceTo(flight.from)), knife);
                DRAWN[0]++;
            } else {
                if (!target.isAlive()) {
                    continue;
                }
                if (flight.way == null) {
                    Vec3 to = chest.subtract(flight.from);
                    flight.way = to.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : to.normalize();
                }
                if (flight.in == null) {
                    // In its chest, on the side it came from: its point that far in.
                    Vec3 flat = flight.way.multiply(1, 0, 1);
                    flat = flat.lengthSqr() < 1e-6 ? Vec3.ZERO : flat.normalize();
                    flight.in = new Vec3(0, target.getBbHeight() * 0.62, 0).subtract(flat.scale(Math.max(0, target.getBbWidth() / 2 - 0.12)));
                }
                // (Its middle: half its length back from its point.)
                at = feet.add(flight.in).subtract(flight.way.scale(SIZE * 0.6 - IN));
                DRAWN[1]++;
            }
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            // (As it is drawn it points up and to its right, across its square: laid along the way it flies, its flat upright.)
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(-flight.way.z, flight.way.x)));
            pose.mulPose(Axis.ZP.rotation((float) Math.asin(Mth.clamp(flight.way.y, -1, 1))));
            pose.mulPose(Axis.ZP.rotationDegrees(-45));
            pose.scale(SIZE, SIZE, SIZE * 0.2F);
            mc.getItemRenderer().renderStatic(knife, ItemDisplayContext.NONE, LevelRenderer.getLightColor(mc.level, BlockPos.containing(at)),
                    OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
            pose.popPose();
        }
        buffers.endBatch();
    }

    /** What a knife that fast leaves in the eye: a streak back along its way from where it is, white (the RED KNIFE's: red), gone at its end. */
    private static void streak(PoseStack pose, MultiBufferSource buffers, Vec3 at, Vec3 way, float length, ItemStack knife) {
        if (length < 0.05F) {
            return;
        }
        KnifeKind kind = KnifeKind.of(knife);
        int colour = kind == null ? 0xFFFFFF : kind.slashTint() & 0xFFFFFF;
        Vec3 side = way.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(way).normalize();
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f m = pose.last().pose();
        Vec3 tail = at.subtract(way.scale(length));
        for (Vec3 across : new Vec3[]{side.scale(0.035), up.scale(0.11)}) {
            point(out, m, at.add(across), colour, 0.85F);
            point(out, m, at.subtract(across), colour, 0.85F);
            point(out, m, tail.subtract(across.scale(0.3)), colour, 0);
            point(out, m, tail.add(across.scale(0.3)), colour, 0);
        }
    }

    /**
     * Its glitch about its hand: a few squares facing the eye, black and white (now and then its knife's own colour), a new
     * lot every few moments, fewer as it goes.
     */
    private static void glitch(PoseStack pose, MultiBufferSource buffers, Vec3 hand, org.joml.Quaternionf facing, Flight flight, long now, float size) {
        float through = (now - flight.glitch) / (float) flight.glitchMs;
        if (through >= 1) {
            return;
        }
        Random r = new Random(Mth.murmurHash3Mixer((int) (now / GLITCH_STEP)) * 131L + flight.who);
        int count = 2 + Math.round(6 * (1 - through));
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(facing);
        pose.scale(size, size, size);
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < count; i++) {
            float x = (r.nextFloat() - 0.5F) * 2 * GLITCH_ABOUT, y = (r.nextFloat() - 0.5F) * 2 * GLITCH_ABOUT;
            // (Torn across: wider than they are high, most of them.)
            float w = 0.04F + r.nextFloat() * 0.16F, h = 0.02F + r.nextFloat() * (r.nextInt(4) == 0 ? 0.14F : 0.05F);
            int pick = r.nextInt(10), colour = pick < 5 ? 0xFFFFFF : pick < 9 ? 0x000000 : 0xB0B0B0;
            float alpha = 0.95F - 0.3F * through;
            float z = i * 0.002F;
            point(out, m, x - w, y - h, z, colour, alpha);
            point(out, m, x + w, y - h, z, colour, alpha);
            point(out, m, x + w, y + h, z, colour, alpha);
            point(out, m, x - w, y + h, z, colour, alpha);
        }
        pose.popPose();
        DRAWN[2]++;
    }

    private static void point(VertexConsumer out, Matrix4f m, Vec3 p, int colour, float alpha) {
        point(out, m, (float) p.x, (float) p.y, (float) p.z, colour, alpha);
    }

    private static void point(VertexConsumer out, Matrix4f m, float x, float y, float z, int colour, float alpha) {
        out.addVertex(m, x, y, z).setColor(colour >> 16 & 255, colour >> 8 & 255, colour & 255, (int) (255 * Mth.clamp(alpha, 0, 1)));
    }
}
