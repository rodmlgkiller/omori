package com.omori.omorimod.client.melon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.CameraShake;
import com.omori.omorimod.client.CinematicScreen;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.client.ForestStoryClient;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.melon.boss.MelonArm;
import com.omori.omorimod.melon.boss.MelonFight;
import com.omori.omorimod.melon.boss.MelonMimic;
import com.omori.omorimod.melon.boss.MelonShot;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * WATERMELON's mimic on the screen of whoever is there: how it comes together, watched (the camera to the one melon, back as they
 * are more and more, before it as it roars, and into OMORI's head again); its blows marked on the ground, red; its red over the
 * screen of whom it hits with it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class MelonClient {

    /** The mimic watched (entity id; -1: none), and how far on that is (ticks). */
    private static int watched = -1, age;
    private static Vec3 at = Vec3.ZERO, toOmori = Vec3.ZERO, aside = Vec3.ZERO, look = Vec3.ZERO;
    /** The last melon's tile (its drawing not there any more), or null. */
    private static int[] taken;
    private static boolean near, fights;

    private MelonClient() {
    }

    public static boolean playing() {
        return watched >= 0;
    }

    /** Whether the melon on that tile is not to be drawn: the one that the mimic is of. */
    public static boolean taken(int map, int tx, int ty) {
        return map == MelonFight.MAP && taken != null && taken[0] == tx && taken[1] == ty;
    }

    /** It begins (told by the server): the entity's id, from how far on. */
    public static void told(Vec3 what) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || what.y > 0) {
            return;
        }
        watched = (int) what.x;
        age = -1;
    }

    /** Whether it fights near (its bar up where the ENERGY's is). */
    public static boolean fightNear() {
        return fights;
    }

    /** Whether that is it, or an arm of its, coming together still. */
    public static boolean forms(Entity entity) {
        MelonMimic of = entity instanceof MelonMimic m ? m : entity instanceof MelonArm arm && arm.level().getEntity(arm.bodyId()) instanceof MelonMimic m ? m : null;
        return of != null && of.act() == MelonMimic.Act.FORM;
    }

    /** Come into the sequence anew: its melons whole. */
    public static void clear() {
        taken = null;
    }

    // ---------------------------------------------------------------- watched

    private static Vec3 shot(double near, double side, double up) {
        return at.add(toOmori.scale(near)).add(aside.scale(side)).add(0, up, 0);
    }

    private static void move(Vec3 to, Vec3 lookTo, int ticks) {
        Vec3 from = ForestStoryClient.cameraNow();
        ForestStoryClient.cinematic(from == null ? to : from, null, to, look, lookTo, ticks * 50L);
        look = lookTo;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        near = fights = false;
        if (mc.level == null || mc.player == null) {
            return;
        }
        for (Entity entity : mc.level.entitiesForRendering()) {
            near |= entity instanceof MelonMimic || entity instanceof MelonShot;
            fights |= entity instanceof MelonMimic m && m.fights();
            if (entity instanceof MelonMimic mimic && !mimic.isDeadOrDying()) {
                float now = mimic.actAge(0);
                if (mimic.act() == MelonMimic.Act.FORM && now == MelonMimic.ROARS + 4) {
                    CameraShake.shake(1900, 45, 1.6F, true);
                } else if (mimic.act() == MelonMimic.Act.FORM && now == MelonMimic.FUSES - 4) {
                    CameraShake.shake(750, 60, 2.2F, true);
                } else if (mimic.act() == MelonMimic.Act.SLAM && mimic.reaches(MelonMimic.DOWN) || mimic.act() == MelonMimic.Act.BOTH && mimic.reaches(MelonMimic.BOTH_DOWN)) {
                    float far = (float) mimic.mark().distanceTo(mc.player.position());
                    CameraShake.shake(300, 45, Mth.clamp(1.6F - far * 0.08F, 0.2F, 1.6F), true);
                }
            }
        }
        if (watched < 0 || mc.isPaused()) {
            return;
        }
        LocalPlayer player = mc.player;
        if (!player.isAlive() || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MelonFight.MAP || age > MelonMimic.FORMED) {
            stop();
            return;
        }
        if (age < 0) {
            if (mc.level.getEntity(watched) instanceof MelonMimic mimic && mc.screen == null) {
                at = mimic.position();
                taken = new int[]{Mth.floor(Headspace.tileX(MelonFight.MAP, at.x)), Mth.floor(Headspace.tileY(MelonFight.MAP, at.z))};
                toOmori = player.position().subtract(at).multiply(1, 0, 1);
                toOmori = toOmori.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : toOmori.normalize();
                aside = new Vec3(-toOmori.z, 0, toOmori.x);
                age = 0;
                mc.setScreen(new CinematicScreen());
                Vec3 eye = player.getEyePosition();
                look = at.add(0, 0.6, 0);
                ForestStoryClient.cinematic(eye, null, shot(2.7, 0.5, 1.3), eye.add(player.getLookAngle().scale(4)), look, 14 * 50L);
            }
            return;
        }
        age++;
        if (age == 15) {
            // In on it as it begins.
            move(shot(2.1, 0.35, 1.0), at.add(0, 0.55, 0), MelonMimic.DOUBLES - 15);
            CameraShake.shake((MelonMimic.DOUBLES - 15) * 50L, 55, 0.3F, false);
        } else if (age == MelonMimic.DOUBLES) {
            // Back and up, more of them all the while.
            move(shot(9.5, 3.2, 4.4), at.add(0, 1.4, 0), MelonMimic.FUSES - MelonMimic.DOUBLES);
        } else if (age == MelonMimic.FUSES - 4) {
            // (The cut: the camera too, at once before it, low; then creeping in.)
            move(shot(8.2, -2.2, 1.2), at.add(0, 2, 0), 1);
        } else if (age == MelonMimic.FUSES + 12) {
            move(shot(7.2, -1.4, 1.5), at.add(0, 2.2, 0), MelonMimic.ROARS - MelonMimic.FUSES - 16);
        } else if (age == MelonMimic.ROARS - 4) {
            move(shot(6.4, -0.6, 1.8), at.add(0, 2.3, 0), 26);
        } else if (age == MelonMimic.FORMED - 16) {
            Vec3 eye = player.getEyePosition();
            move(eye, at.add(0, 1.8, 0), 14);
        } else if (age >= MelonMimic.FORMED - 1) {
            // (OMORI looking at it.)
            Vec3 to = at.add(0, 1.8, 0).subtract(player.getEyePosition());
            player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
            player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
            stop();
        }
    }

    /** (Nobody in the way of it: OMORI stood right by it, and is put before it meanwhile.) */
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (watched >= 0) {
            event.setCanceled(true);
        }
    }

    private static void stop() {
        watched = -1;
        ForestStoryClient.endCinematic();
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CinematicScreen) {
            mc.setScreen(null);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        if (watched >= 0) {
            stop();
        }
        taken = null;
        splats.clear();
    }

    /** How torn the screen is that far into it (0 to 2, as ForestStoryClient's errors). */
    private static float torn(int age) {
        if (age < 0 || age > MelonMimic.FORMED) {
            return 0;
        }
        if (age < MelonMimic.FUSES - 4) {
            return 0.15F + 0.75F * age / MelonMimic.FUSES;
        }
        if (age < MelonMimic.FUSES + 10) {
            return 2;
        }
        if (age < MelonMimic.ROARS) {
            return 0.45F - 0.35F * (age - MelonMimic.FUSES - 10) / (MelonMimic.ROARS - MelonMimic.FUSES - 10);
        }
        return age < MelonMimic.ROARS + 20 ? 0.35F : 0.08F;
    }

    /** Over what is watched: the screen itself torn, black for a moment as it cuts. */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        float strength = torn(age);
        if (watched < 0 || strength <= 0 || !(event.getScreen() instanceof CinematicScreen)) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        Random random = new Random(Util.getMillis() / 50);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        if (age == MelonMimic.FUSES - 4 || age == MelonMimic.FUSES - 1 || age == MelonMimic.FUSES + 4) {
            g.fill(0, 0, w, h, 0xFF000000);
        }
        // (In fits before the cut: not all the while.)
        if (strength >= 1 || random.nextFloat() < 0.25F + strength) {
            ForestStoryClient.drawErrors(g, random, Math.min(1, strength));
            if (strength > 1) {
                ForestStoryClient.drawErrors(g, new Random(random.nextLong()), 1);
            }
        }
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- on the ground

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || !near) {
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        VertexConsumer out = buffers.getBuffer(Cubes.seeThrough());
        for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
            if (entity instanceof MelonShot shot && shot.kind() == MelonShot.Kind.WHOLE && !shot.broken()) {
                Vec3 on = shot.lands();
                pose.pushPose();
                pose.translate(on.x - camera.x, on.y + 0.05 - camera.y, on.z - camera.z);
                Cubes.mark(out, pose, (float) MelonShot.BREAKS * 0.8F, shot.along(partial), shot.along(partial) > 0.7F);
                pose.popPose();
            } else if (entity instanceof MelonMimic mimic && !mimic.isDeadOrDying()) {
                marks(mimic, partial, pose, camera, out);
            }
        }
        buffers.endBatch();
    }

    private static void marks(MelonMimic mimic, float partial, PoseStack pose, Vec3 camera, VertexConsumer out) {
        float now = mimic.actAge(partial);
        boolean both = mimic.act() == MelonMimic.Act.BOTH;
        if (!both && mimic.act() != MelonMimic.Act.SLAM || now < 1) {
            return;
        }
        Vec3 on = mimic.mark();
        int down = both ? MelonMimic.BOTH_DOWN : MelonMimic.DOWN;
        pose.pushPose();
        pose.translate(on.x - camera.x, on.y + 0.06 - camera.y, on.z - camera.z);
        if (now <= down) {
            Cubes.mark(out, pose, both ? 2.4F : (float) MelonMimic.SLAM_HALF, now / down, now >= MelonMimic.SET);
        } else if (both && now < down + MelonMimic.RING) {
            // The ground's ring going out: blocks of it thrown up, red.
            float r = (float) MelonMimic.ring(now - down);
            int many = Math.round(r * 6);
            for (int i = 0; i < many; i++) {
                float a = Mth.TWO_PI * i / many, x = Mth.cos(a) * r, z = Mth.sin(a) * r, h = 0.3F + 0.22F * Mth.sin(i * 2.4F + now);
                Cubes.box(out, pose, x - 0.42F, 0, z - 0.42F, x + 0.42F, h, z + 0.42F, i % 3 == 0 ? 0xFF8A80 : 0xE02838, 0.85F);
            }
        }
        pose.popPose();
    }

    // ---------------------------------------------------------------- over the eyes

    /** Its red over the screen: since when, and how it lies. */
    private record Splat(long since, long seed, long lasts) {
    }

    private static final List<Splat> splats = new ArrayList<>();
    /** The last of it fading (ms). */
    private static final long FADES = 900;

    public static void splat() {
        splat(MelonShot.BLINDS);
    }

    /** For so long (ticks). */
    public static void splat(int ticks) {
        splats.add(new Splat(Util.getMillis(), Util.getNanos(), ticks * 50L));
        if (splats.size() > 3) {
            splats.remove(0);
        }
    }

    /** For tests. */
    public static int splats() {
        return splats.size();
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void layers(RegisterGuiLayersEvent event) {
            event.registerBelow(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CAMERA_OVERLAYS,
                    ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "melon_splat"), (graphics, delta) -> draw(graphics));
        }
    }

    /** Big square drops of it, running down; seeds in it. */
    private static void draw(GuiGraphics graphics) {
        long now = Util.getMillis();
        splats.removeIf(s -> now - s.since > s.lasts);
        int w = graphics.guiWidth(), h = graphics.guiHeight(), px = Math.max(3, h / 54);
        for (Splat splat : splats) {
            RandomSource random = RandomSource.create(splat.seed);
            random.nextInt();
            float gone = (now - splat.since) / (float) splat.lasts, left = Mth.clamp((splat.lasts - (now - splat.since)) / (float) FADES, 0, 1);
            int alpha = Math.round(232 * left) << 24;
            for (int blob = 0; blob < 9; blob++) {
                // (About the middle, where it is looked at.)
                int cx = Math.round(w / 2F / px + (float) random.nextGaussian() * w / 6F / px), cy = Math.round(h / 2F / px + (float) random.nextGaussian() * h / 6F / px);
                int r = 4 + random.nextInt(8);
                int runs = Math.round(gone * (6 + random.nextInt(14)));
                for (int y = -r; y <= r; y++) {
                    int half = (int) Math.round(Math.sqrt(r * r - y * y) + (random.nextFloat() - 0.5F) * 2);
                    if (half > 0) {
                        graphics.fill((cx - half) * px, (cy + y) * px, (cx + half) * px, (cy + y + 1) * px, alpha | (y < -r / 2 ? 0xFF7A6C : y > r / 2 ? 0xC22B30 : 0xF24A44));
                    }
                }
                for (int d = 0; d < 3; d++) {
                    int dx = random.nextInt(2 * r + 1) - r, wide = 1 + random.nextInt(2);
                    graphics.fill((cx + dx) * px, cy * px, (cx + dx + wide) * px, (cy + r + runs - d * 2) * px, alpha | 0xC22B30);
                }
                for (int s = 0; s < 2; s++) {
                    int sx = cx + random.nextInt(r + 1) - r / 2, sy = cy + random.nextInt(r + 1) - r / 2;
                    graphics.fill(sx * px, sy * px, (sx + 1) * px, (sy + 2) * px, alpha | 0x1C1014);
                }
            }
        }
    }
}
