package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.RoseGripPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * STRANGER's roses wrapped about someone (stranger/Roses): a thorny stem winding up round them, blue roses along it, on
 * them as others (and they, from behind) see them; before their own eyes, thorns and roses round the edges of their view.
 * They tighten as they dig in, and fall to petals as they let go.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RoseGripClient {

    private static final ResourceLocation VIEW = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/gui/rose_grip.png");

    private static final class Held {
        final long since, until;
        long squeezed = -100;

        Held(long since, long until) {
            this.since = since;
            this.until = until;
        }
    }

    private static final Map<UUID, Held> HELD = new HashMap<>();
    private static long ticks;
    /** For tests: how many times the thorns have dug in, seen here. */
    private static int squeezes;

    static {
        RoseGripPayload.clientHandler = payload -> {
            if (payload.ticks() <= 0) {
                if (HELD.remove(payload.player()) != null) {
                    petals(payload.player());
                }
            } else if (payload.squeeze()) {
                Held held = HELD.get(payload.player());
                if (held != null) {
                    held.squeezed = ticks;
                    squeezes++;
                }
            } else {
                HELD.put(payload.player(), new Held(ticks, ticks + payload.ticks()));
                RosesRenderer.taken(payload.from());
            }
        };
    }

    private RoseGripClient() {
    }

    public static boolean heldForTests(UUID player) {
        return HELD.containsKey(player);
    }

    public static int squeezesForTests() {
        return squeezes;
    }

    /** Blue petals thrown off the one let go. */
    private static void petals(UUID id) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.level == null ? null : mc.level.getPlayerByUUID(id);
        if (player == null) {
            return;
        }
        RandomSource random = mc.level.random;
        for (int i = 0; i < 40; i++) {
            double y = player.getY() + random.nextDouble() * 1.7;
            double angle = random.nextDouble() * Math.PI * 2;
            mc.level.addParticle(new DustParticleOptions(new Vector3f(0.25F, 0.45F + random.nextFloat() * 0.3F, 0.95F), 1.2F),
                    player.getX() + Math.cos(angle) * 0.45, y, player.getZ() + Math.sin(angle) * 0.45, Math.cos(angle) * 0.05, -0.02,
                    Math.sin(angle) * 0.05);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null) {
            HELD.clear();
            return;
        }
        if (!Minecraft.getInstance().isPaused()) {
            ticks++;
            HELD.values().removeIf(h -> ticks > h.until + 20);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        HELD.clear();
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        Held held = HELD.get(player.getUUID());
        if (held == null || player.isInvisible() || player.isSpectator()) {
            return;
        }
        float partial = event.getPartialTick(), t = ticks - held.since + partial;
        float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        float digs = Math.max(0, 1 - (ticks - held.squeezed + partial) / 6);
        coil(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), -yaw, Math.min(1, t / 10), digs, player.getUUID());
    }

    /** The stem winding up round them ({@code grown}: how far up yet; {@code digs}: tightened). */
    private static void coil(PoseStack poseStack, MultiBufferSource buffers, int light, float turned, float grown, float digs, UUID id) {
        final int pieces = 44;
        int shown = Math.round(pieces * grown);
        Vec3[] points = new Vec3[pieces + 1];
        for (int i = 0; i <= pieces; i++) {
            double f = (double) i / pieces;
            double angle = turned + f * Math.PI * 2 * 3.3;
            double radius = (f < 0.4 ? 0.33 : 0.45) - 0.07 * digs + 0.025 * Math.sin(i * 1.7);
            double y = 0.08 + f * 1.38 + 0.03 * Math.sin(i * 2.3);
            points[i] = new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
        }
        PoseStack.Pose pose = poseStack.last();
        int tint = digs > 0 ? 0xFFFF8C8C : 0xFFFFFFFF;
        VertexConsumer stem = buffers.getBuffer(RenderType.entityCutoutNoCull(RosesRenderer.STEM));
        for (int i = 0; i < shown; i++) {
            Shapes.beam(stem, pose, points[i], points[i + 1], 0.032, i * 0.7, tint, light);
        }
        VertexConsumer thorns = buffers.getBuffer(RenderType.entityCutoutNoCull(RosesRenderer.THORN));
        for (int i = 1; i < shown; i += 2) {
            Vec3 on = points[i], along = points[i + 1].subtract(points[i - 1]).normalize();
            Vec3 outward = new Vec3(on.x, 0, on.z).normalize().add(0, i % 4 == 1 ? 0.6 : -0.6, 0).normalize();
            Vec3 base = along.scale(0.045), tip = outward.scale(0.12);
            Shapes.sprite(thorns, pose, on.subtract(base).add(tip), on.add(base).add(tip), on.add(base), on.subtract(base),
                    RosesRenderer.WHOLE, tint, light);
        }
        RandomSource random = RandomSource.create(id.getLeastSignificantBits());
        VertexConsumer leaves = buffers.getBuffer(RenderType.entityCutoutNoCull(RosesRenderer.LEAF));
        for (int i = 3; i < shown; i += 6) {
            Vec3 on = points[i], outward = new Vec3(on.x, 0, on.z).normalize();
            Vec3 along = outward.scale(0.1).add(0, 0.1, 0), half = new Vec3(-outward.z, 0, outward.x).scale(0.06);
            Shapes.sprite(leaves, pose, on.add(along).subtract(half), on.add(along).add(half), on.add(half), on.subtract(half),
                    RosesRenderer.WHOLE, tint, light);
        }
        VertexConsumer roses = buffers.getBuffer(RenderType.entityCutoutNoCull(RosesRenderer.ROSE));
        for (int i = 5; i < shown; i += 8) {
            Vec3 on = points[i], outward = new Vec3(on.x, 0, on.z).normalize().add(0, 0.25, 0).normalize();
            double size = 0.2 + random.nextDouble() * 0.08;
            Vec3[] across = Shapes.across(outward, random.nextDouble() * Math.PI);
            Vec3 a = across[0].scale(size / 2), b = across[1].scale(size / 2), c = on.add(outward.scale(0.06));
            Shapes.sprite(roses, pose, c.subtract(a).subtract(b), c.add(a).subtract(b), c.add(a).add(b), c.subtract(a).add(b),
                    RosesRenderer.WHOLE, tint, light);
        }
    }

    /** Before their own eyes: thorns and roses round the edges of the view (StrangerFightClient's layer). */
    static void renderView(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Held held = mc.player == null ? null : HELD.get(mc.player.getUUID());
        if (held == null || !mc.options.getCameraType().isFirstPerson() || mc.options.hideGui) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float t = ticks - held.since + partial, left = held.until - ticks - partial;
        float alpha = Mth.clamp(Math.min(t / 8, left / 10 + 0.2F), 0, 1);
        float digs = Math.max(0, 1 - (ticks - held.squeezed + partial) / 8);
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        // Drawn in a little as they dig in.
        int in = (int) (digs * Math.max(4, h * 0.04F));
        RenderSystem.enableBlend();
        graphics.setColor(1, 1 - 0.45F * digs, 1 - 0.45F * digs, alpha);
        graphics.blit(VIEW, -in, -in, w + in * 2, h + in * 2, 0, 0, 256, 144, 256, 144);
        graphics.setColor(1, 1, 1, 1);
        if (digs > 0) {
            graphics.fill(0, 0, w, h, (int) (digs * 40) << 24 | 0xB00012);
        }
        RenderSystem.disableBlend();
    }
}
