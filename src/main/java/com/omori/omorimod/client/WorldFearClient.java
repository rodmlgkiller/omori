package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.HsFear;
import com.omori.omorimod.network.FearTakesPayload;
import com.omori.omorimod.network.WorldFearPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Vector3f;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * OMORI's fears in the overworld as it feels them (fear/WorldFears): the Vast Forest's dark and picture closing in as it
 * grows afraid, everything about it gone quiet but the fear's own music (SoundMuffle), the picture trembling at its
 * fullest. Then what takes it, seen by those about it too: the well's black hand up from the water's bottom; SOMETHING
 * IN THE DARK's arm out of the dark; the small spiders all over it (and over its eyes).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class WorldFearClient {

    public static final ResourceLocation LAYER = OmoriSprites.rl("world_fear");
    private static final Map<HsFear.Kind, Music> MUSIC = Map.of(
            HsFear.Kind.DROWNING, new Music(ModSounds.FEAR_DROWNING_MUSIC, 0, 0, true),
            HsFear.Kind.HEIGHTS, new Music(ModSounds.FEAR_HEIGHTS_MUSIC, 0, 0, true),
            HsFear.Kind.SPIDERS, new Music(ModSounds.FEAR_SPIDERS_MUSIC, 0, 0, true));
    /** What is still heard as it is: the fears' own. */
    private static final java.util.Set<String> OWN = java.util.Set.of("skill.vertigo", "skill.cripple", "skill.suffocate", "something.se.ba_grab",
            "something.se.se_bs_drowning", "something.se.se_bs_creature", "something.se.se_bs_scare5", "something.se.se_bs_scare6", "something.se.se_bugs4");
    /** How quiet the rest goes, and how afraid it is by then. */
    private static final float QUIETEST = 0.08F, QUIETEST_AT = 0.75F;
    /** How dark it gets at its fullest (less than in the Vast Forest: there is more to see here); while it is taken. */
    private static final float DARKEST = 0.68F, TAKEN_DARK = 0.38F, IN_WATER_DARK = 0.12F;
    /** Never longer than this without word (ms). */
    private static final long LONGEST_MS = 12000;

    private static final ResourceLocation ARM = OmoriSprites.rl("textures/effect/dark_arm.png"),
            SPIDER = OmoriSprites.rl("textures/entity/something/baby_spider.png");
    private static final int ARM_W = 96, ARM_H = 345, SPIDER_W = 82, SPIDER_H = 69, SPIDER_FRAMES = 3;
    /** The arm in the world: how long all of it is, half its width (blocks). */
    private static final float ARM_LONG = 5.6F, ARM_HALF = ARM_LONG * ARM_W / ARM_H / 2;
    /** The black hand: how far under it is first seen, at the most (blocks); by when of its coming it is up, and when it grabs. */
    private static final double SEEN_DEEP = 13, BEFORE = 3;
    private static final float RISES = 0.72F, GRABS = 0.86F, HAND_BIG = 2.6F, HAND_HOLDS = 1.6F;
    private static final int ON_BODY = 84, ON_SCREEN = 104;

    private static HsFear.Kind kind = HsFear.Kind.DROWNING;
    /** How afraid it is (as last told; as shown). */
    private static float told, fear;
    /** At its fullest, trembling, since when (-1: not). */
    private static long full = -1;
    private static boolean playing;

    /** An OMORI being taken: by which, from where, since when, how long it is reached for and held (ms). */
    private record Taken(HsFear.Kind kind, Vec3 from, long since, float reach, float holds, float pitch, float yaw) {
    }

    private static final Map<Integer, Taken> TAKEN = new HashMap<>();

    private WorldFearClient() {
    }

    /** (Sets the payloads' handlers.) */
    public static void init0() {
        WorldFearPayload.clientHandler = payload -> {
            told = payload.fear();
            if (told > 0) {
                kind = HsFear.Kind.values()[Mth.clamp(payload.kind(), 0, 2)];
            }
            full = payload.full() ? Util.getMillis() : -1;
        };
        FearTakesPayload.clientHandler = payload -> {
            if (payload.reach() < 0) {
                TAKEN.remove(payload.entityId());
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            TAKEN.put(payload.entityId(), new Taken(HsFear.Kind.values()[Mth.clamp(payload.kind(), 0, 2)], new Vec3(payload.x(), payload.y(), payload.z()),
                    Util.getMillis(), payload.reach() * 50F, payload.holds() * 50F, mc.player == null ? 0 : mc.player.getXRot(), mc.player == null ? 0 : mc.player.getYRot()));
        };
    }

    /** For tests: how afraid it shows the local player to be (0 to 1); whether it trembles; whether something takes that one. */
    public static float fear() {
        return fear;
    }

    public static boolean trembling() {
        return full >= 0;
    }

    public static boolean taken(Entity entity) {
        return TAKEN.containsKey(entity.getId());
    }

    /** For tests: whether its fear's music is what plays. */
    public static boolean music() {
        return Minecraft.getInstance().getMusicManager().isPlayingMusic(MUSIC.get(kind));
    }

    // ---------------------------------------------------------------- heard

    /** SoundMuffle: how much of {@code sound} is heard. */
    static float heard(SoundInstance sound) {
        if (fear <= 0 || sound.getSource() == SoundSource.MASTER
                || sound.getLocation().getNamespace().equals(OmoriMod.MOD_ID) && OWN.contains(sound.getLocation().getPath())) {
            return 1;
        }
        if (sound.getSource() == SoundSource.MUSIC) {
            return playing ? Mth.clamp(0.2F + fear, 0, 1) : 1;
        }
        return quiet();
    }

    /** How loud the world is to it now (1: as it is). */
    public static float quiet() {
        float k = Mth.clamp(fear / QUIETEST_AT, 0, 1);
        return Mth.lerp(k * (2 - k), 1, QUIETEST);
    }

    // (After the rest: whatever plays out there, the fear is over it.)
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSelectMusic(SelectMusicEvent event) {
        if (there() && fear > 0.04F) {
            event.setMusic(MUSIC.get(kind));
            playing = true;
        }
    }

    private static boolean there() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && com.omori.omorimod.fear.WorldFears.out(mc.level.dimension());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        Minecraft mc = Minecraft.getInstance();
        TAKEN.entrySet().removeIf(e -> now - e.getValue().since > LONGEST_MS || mc.level == null || mc.level.getEntity(e.getKey()) == null);
        if (!there()) {
            // (In its arena the same music goes on: client/FearArenaClient. Back from it, it stops.)
            told = fear = 0;
            full = -1;
            playing = mc.level != null && com.omori.omorimod.fear.FearArena.isIn(mc.level);
            return;
        }
        // Bubbles off the hand as it comes up, and where it came out.
        for (Map.Entry<Integer, Taken> each : TAKEN.entrySet()) {
            Taken taken = each.getValue();
            Entity omori = mc.level.getEntity(each.getKey());
            if (omori != null) {
                darkAbout(mc, omori);
            }
            if (taken.kind == HsFear.Kind.DROWNING && omori != null) {
                float t = now - taken.since;
                Vec3 at = hand(taken, omori.position().add(0, 0.2, 0), t);
                var random = mc.level.random;
                mc.level.addParticle(ParticleTypes.BUBBLE, at.x + random.nextGaussian() * 0.5, at.y - 1.5 - random.nextDouble() * 1.5, at.z + random.nextGaussian() * 0.5, 0, 0.02, 0);
                if (t < 700) {
                    for (int i = 0; i < 6; i++) {
                        mc.level.addParticle(ParticleTypes.BUBBLE, taken.from.x + random.nextGaussian() * 0.5, taken.from.y + 0.1, taken.from.z + random.nextGaussian() * 0.5, 0, 0.25, 0);
                    }
                }
            }
        }
        if (full >= 0 && now - full > LONGEST_MS) {
            full = -1;
            told = 0;
        }
        fear += (told - fear) * 0.12F;
        if (Math.abs(told - fear) < 0.004F) {
            fear = told;
        }
        if (playing && fear <= 0.04F) {
            playing = false;
            MUSIC.values().forEach(mc.getMusicManager()::stopPlaying);
        }
    }

    // ---------------------------------------------------------------- still, as it is taken

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (full >= 0 && there()) {
            var input = event.getInput();
            input.forwardImpulse = input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (full >= 0 && there()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    /**
     * Where the black hand is, {@code t} ms after it began to come up: out of the bottom (or, very deep, out of the dark down
     * there), up through the water, swaying; before it, open, a moment still; then all at once at its ankle.
     */
    private static Vec3 hand(Taken taken, Vec3 ankle, float t) {
        float k = t / taken.reach;
        if (k >= 1) {
            return ankle;
        }
        // (Before it, a little under its eyes: seen whole, its arm going down into the dark.)
        Vec3 off = new Vec3(taken.from.x - ankle.x, 0, taken.from.z - ankle.z);
        double far = off.length();
        Vec3 before = ankle.add(far < 0.1 ? Vec3.ZERO : off.scale(Math.min(BEFORE, far) / far)).add(0, 0.35, 0);
        Vec3 way = before.subtract(taken.from);
        double begins = Math.max(0, 1 - SEEN_DEEP / Math.max(0.1, way.length()));
        float up = Mth.clamp(k / RISES, 0, 1), grabs = Mth.clamp((k - GRABS) / (1 - GRABS), 0, 1);
        // (Drawing back a little before it grabs.)
        double back = k > RISES && k < GRABS ? 0.35 * Mth.sin((k - RISES) / (GRABS - RISES) * Mth.HALF_PI) : 0.35 * (1 - grabs) * (k >= GRABS ? 1 : 0);
        double sway = (0.3 * Mth.sin(up * Mth.PI) + 0.08) * (1 - grabs);
        return taken.from.add(way.scale(Mth.lerp(up * (2 - up), begins, 1))).add(sway * Mth.sin(t / 260), -back, sway * Mth.cos(t / 330))
                .lerp(ankle, grabs * grabs);
    }

    /** Its eyes go down to the hand coming up from the bottom, and follow it. */
    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        Taken mine = mc.player == null ? null : TAKEN.get(mc.player.getId());
        if (mine == null || mine.kind != HsFear.Kind.DROWNING) {
            return;
        }
        float t = Util.getMillis() - mine.since;
        if (t < mine.reach + 600) {
            float k = Mth.clamp(t / 550, 0, 1), partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
            Vec3 to = hand(mine, mc.player.getPosition(partial).add(0, 0.2, 0), t).subtract(mc.player.getEyePosition(partial));
            float down = Mth.clamp((float) Math.toDegrees(Math.atan2(-to.y, to.horizontalDistance())), -10, 72);
            float pitch = Mth.lerp(k * k * (3 - 2 * k), mine.pitch, down);
            mc.player.setXRot(pitch);
            mc.player.xRotO = pitch;
            if (t < mine.reach && to.horizontalDistance() > 0.8) {
                float yaw = mine.yaw + Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - mine.yaw) * k * k * (3 - 2 * k);
                mc.player.setYRot(yaw);
                mc.player.yRotO = yaw;
            }
        }
    }

    // ---------------------------------------------------------------- seen: from outside, the dark over it

    /** The dark (its particles): nearly black, of more than one size. */
    private static final DustParticleOptions[] DARK = {new DustParticleOptions(new Vector3f(0, 0, 0), 1.5F),
            new DustParticleOptions(new Vector3f(0.03F, 0.02F, 0.06F), 1), new DustParticleOptions(new Vector3f(0, 0, 0), 0.7F)};
    /** Ticks of its holding once the fight has it (WorldFears.HOLD), and all black before it goes. */
    private static final float GONE_MS = 24 * 50, ALL_BLACK_MS = 9 * 50;
    private static boolean darkening;

    /** How covered in dark that one is (0 to 1): from being held on, all of it a little before it goes. */
    public static float covered(Entity entity) {
        float theirs = SomethingPoseClient.covered(entity);
        Taken taken = TAKEN.get(entity.getId());
        if (taken == null) {
            return theirs;
        }
        float k = Mth.clamp((Util.getMillis() - taken.since - taken.reach) / Math.max(1, taken.holds - GONE_MS - ALL_BLACK_MS), 0, 1);
        return Math.max(theirs, k * (2 - k));
    }

    /** Darker and darker, armour and all, till only its shape is left. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (darkening || !(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        float covered = covered(player);
        if (covered > 0) {
            event.setCanceled(true);
            darkening = true;
            try {
                float partial = event.getPartialTick();
                event.getRenderer().render(player, Mth.lerp(partial, player.yRotO, player.getYRot()), partial, event.getPoseStack(),
                        new DarkBuffers(event.getMultiBufferSource(), 1 - covered), event.getPackedLight());
            } finally {
                darkening = false;
            }
        }
    }

    /** The dark gathering on it, coming off it. */
    static void darkAbout(Minecraft mc, Entity omori) {
        float covered = covered(omori);
        if (covered <= 0 || omori == mc.player && mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        var random = mc.level.random;
        double wide = omori.getBbWidth() * 0.75;
        for (int i = 0; i < 3 + Math.round(covered * 11); i++) {
            double x = omori.getX() + (random.nextDouble() * 2 - 1) * wide, z = omori.getZ() + (random.nextDouble() * 2 - 1) * wide;
            double y = omori.getY() + random.nextDouble() * (omori.getBbHeight() + 0.15);
            mc.level.addParticle(DARK[random.nextInt(DARK.length)], x, y, z, 0, 0.03, 0);
        }
        if (random.nextFloat() < covered) {
            mc.level.addParticle(ParticleTypes.SQUID_INK, omori.getX() + random.nextGaussian() * 0.3, omori.getY() + random.nextDouble() * omori.getBbHeight(),
                    omori.getZ() + random.nextGaussian() * 0.3, 0, 0.02, 0);
        }
    }

    // ---------------------------------------------------------------- seen: the water

    /** How much the water is that of SOMETHING IN THE WATER's now (client/FearArenaClient): the black hand seen in it. */
    private static float deepBlue() {
        Minecraft mc = Minecraft.getInstance();
        Taken mine = mc.player == null ? null : TAKEN.get(mc.player.getId());
        return mine == null || mine.kind != HsFear.Kind.DROWNING ? 0 : Mth.clamp((Util.getMillis() - mine.since) / 600F, 0, 1);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFog(ViewportEvent.RenderFog event) {
        float blue = deepBlue();
        if (blue > 0 && event.getType() == FogType.WATER) {
            event.setNearPlaneDistance(Mth.lerp(blue, event.getNearPlaneDistance(), 0));
            event.setFarPlaneDistance(Mth.lerp(blue, event.getFarPlaneDistance(), Math.min(event.getFarPlaneDistance(), 15)));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float blue = deepBlue();
        if (blue > 0 && event.getCamera().getFluidInCamera() == FogType.WATER) {
            event.setRed(Mth.lerp(blue, event.getRed(), 0.08F));
            event.setGreen(Mth.lerp(blue, event.getGreen(), 0.2F));
            event.setBlue(Mth.lerp(blue, event.getBlue(), 0.66F));
        }
    }

    // ---------------------------------------------------------------- seen: on the screen

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER, WorldFearClient::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (fear <= 0 || !there()) {
            return;
        }
        long now = Util.getMillis();
        float h = graphics.guiHeight(), dx = 0, dy = 0, grow = 1;
        if (full >= 0) {
            // Trembling, harder and harder.
            float hard = Mth.clamp((now - full) / 1200F, 0.25F, 1) * h * 0.022F;
            dx = hard * (Mth.sin(now / 11F) + 0.6F * Mth.sin(now / 7.3F));
            dy = hard * (Mth.cos(now / 9.1F) + 0.5F * Mth.sin(now / 5.7F));
            grow = 1 + 0.02F * Mth.sin(now / 23F);
        }
        Minecraft mc = Minecraft.getInstance();
        Taken mine = TAKEN.get(mc.player.getId());
        // (What takes it must be seen: a little lighter as it comes; then the black, FearBlackout.)
        float opens = mine == null ? 0 : Mth.clamp((now - mine.since) / 350F, 0, 1);
        HeadspaceClient.drawWorldFear(graphics, kind, fear, fear * Mth.lerp(opens, DARKEST, mine != null && mine.kind == HsFear.Kind.DROWNING ? IN_WATER_DARK : TAKEN_DARK), dx, dy, grow);
        if (mine != null && mc.options.getCameraType().isFirstPerson()) {
            if (mine.kind == HsFear.Kind.HEIGHTS) {
                armOnScreen(graphics, mine, now - mine.since);
            } else if (mine.kind == HsFear.Kind.SPIDERS) {
                spidersOnScreen(graphics, mine, now - mine.since);
            }
        }
    }

    /** The water's hand taking this player, as GrabView draws it (null: none). */
    @javax.annotation.Nullable
    static GrabView.Hand waterHand() {
        Minecraft mc = Minecraft.getInstance();
        Taken mine = mc.player == null || !there() ? null : TAKEN.get(mc.player.getId());
        return mine == null || mine.kind != HsFear.Kind.DROWNING ? null
                : GrabView.hand(mine.from, Util.getMillis() - mine.since, mine.reach, -1);
    }

    /** SOMETHING IN THE DARK's arm up from under its eyes, its hand open, closing on its face. */
    private static void armOnScreen(GuiGraphics graphics, Taken mine, float t) {
        float w = graphics.guiWidth(), h = graphics.guiHeight();
        float reach = Mth.clamp(t / mine.reach, 0, 1), held = Mth.clamp((t - mine.reach) / 900, 0, 1);
        reach = 1 - (1 - reach) * (1 - reach);
        float scale = h * (1.15F + 0.9F * held * held) / ARM_H, shake = reach >= 1 ? h * 0.012F * (1 - held * 0.5F) : 0;
        // (Where its hand is, from under the screen to its middle; the rest of it hanging under, a little aslant.)
        float x = w * 0.56F + shake * Mth.sin(t / 13), y = Mth.lerp(reach, h * 1.15F, h * 0.4F) + shake * Mth.cos(t / 11);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(-14 + 5 * Mth.sin(t / 210) * (1 - held)));
        graphics.pose().scale(scale * 1.35F, scale * 1.35F, 1);
        graphics.blit(ARM, -ARM_W / 2, -34, 0, 0, ARM_W, ARM_H, ARM_W, ARM_H);
        graphics.pose().popPose();
    }

    /** Small spiders from every side of the screen, one over the other, till nothing else is seen. */
    private static void spidersOnScreen(GuiGraphics graphics, Taken mine, float t) {
        float w = graphics.guiWidth(), h = graphics.guiHeight(), all = mine.reach + mine.holds * 0.27F;
        Random random = new Random(71);
        for (int i = 0; i < ON_SCREEN; i++) {
            // (Each to a place of its own: a jittered grid, taken in no order.)
            int cell = i * 37 % ON_SCREEN;
            float toX = w * (cell % 13 + 0.1F + 0.8F * random.nextFloat()) / 13, toY = h * (cell / 13 + 0.1F + 0.8F * random.nextFloat()) / 8;
            float size = h * (0.27F + 0.17F * random.nextFloat()), begins = all * 0.72F * (float) Math.pow(i / (float) ON_SCREEN, 0.75), takes = 420 + 300 * random.nextFloat();
            float turn = random.nextFloat() * 360, side = random.nextFloat(), k = Mth.clamp((t - begins) / takes, 0, 1);
            if (k <= 0) {
                continue;
            }
            float fromX = random.nextBoolean() ? toX : side < 0.5F ? -size : w + size, fromY = fromX == toX ? side < 0.35F ? -size : h + size : toY;
            float x = Mth.lerp(k, fromX, toX), y = Mth.lerp(k, fromY, toY);
            spider(graphics, x + Mth.sin(t / 37 + i) * h * 0.004F, y, size / SPIDER_H, turn + 9 * Mth.sin(t / 90 + i * 2), (int) (t / (k < 1 ? 45 : 90) + i) % SPIDER_FRAMES);
        }
    }

    private static void spider(GuiGraphics graphics, float x, float y, float scale, float turn, int frame) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        graphics.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        graphics.blit(SPIDER, -SPIDER_W / 2, -SPIDER_H / 2, frame * SPIDER_W, 0, SPIDER_W, SPIDER_H, SPIDER_W * SPIDER_FRAMES, SPIDER_H);
        graphics.pose().popPose();
    }

    // ---------------------------------------------------------------- seen: in the world

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || TAKEN.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        Collection<Map.Entry<Integer, Taken>> all = TAKEN.entrySet();
        for (Map.Entry<Integer, Taken> each : all) {
            Entity omori = mc.level.getEntity(each.getKey());
            Taken taken = each.getValue();
            if (omori == null) {
                continue;
            }
            float t = Util.getMillis() - taken.since, reach = Mth.clamp(t / taken.reach, 0, 1);
            boolean own = omori == mc.player && mc.options.getCameraType().isFirstPerson() && !event.getCamera().isDetached();
            Vec3 at = omori.getPosition(partial);
            switch (taken.kind) {
                case DROWNING -> {
                    FearHands.reaching(pose, buffers, cam, taken.from.add(0, -0.3, 0), hand(taken, at.add(0, 0.2, 0), t),
                            Mth.lerp(Mth.clamp((t / taken.reach - GRABS) / (1 - GRABS), 0, 1), HAND_BIG, HAND_HOLDS), partial);
                }
                case HEIGHTS -> {
                    if (!own) {
                        Vec3 shoulder = at.add(0, omori.getBbHeight() * 0.72, 0), to = taken.from.lerp(shoulder, 1 - (1 - reach) * (1 - reach));
                        Vec3 way = to.subtract(taken.from);
                        float length = (float) way.length();
                        if (length > 0.05F) {
                            // (Its hand there; as much of its arm as there is room for behind it.)
                            Vec3 tip = to.add(way.scale(0.35 / length));
                            FearHands.ribbon(buffers.getBuffer(RenderType.entityCutoutNoCull(ARM)), pose, pose.last().pose(), taken.from.subtract(cam),
                                    tip.subtract(cam), ARM_HALF, 0, Math.min(1, (length + 0.35F) / ARM_LONG));
                            buffers.endBatch(RenderType.entityCutoutNoCull(ARM));
                        }
                    }
                }
                case SPIDERS -> {
                    if (!own) {
                        spidersOn(buffers, pose, omori, at.subtract(cam), t, taken.reach + taken.holds * 0.27F);
                    }
                }
            }
        }
    }

    /** Small spiders over the ground to it and up it, till it is all covered. */
    private static void spidersOn(MultiBufferSource.BufferSource buffers, PoseStack pose, Entity omori, Vec3 at, float t, float all) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(SPIDER));
        Random random = new Random(29);
        float tall = omori.getBbHeight();
        for (int i = 0; i < ON_BODY; i++) {
            float turn = random.nextFloat() * Mth.TWO_PI, up = tall * ((i * 17 % ON_BODY) + random.nextFloat()) / ON_BODY, begins = all * 0.7F * i / ON_BODY;
            float size = 0.36F + 0.2F * random.nextFloat(), runs = 380 + 200 * random.nextFloat(), climbs = 200 + 420 * up / tall;
            float since = t - begins;
            if (since <= 0) {
                continue;
            }
            float run = Mth.clamp(since / runs, 0, 1), climb = Mth.clamp((since - runs) / climbs, 0, 1);
            float far = Mth.lerp(run, 2.6F, 0.36F), y = up * climb, wobble = climb < 1 ? 0.12F * Mth.sin(t / 60 + i) : 0.02F * Mth.sin(t / 120 + i);
            Vec3 where = at.add(Mth.cos(turn + wobble) * far, y, Mth.sin(turn + wobble) * far);
            pose.pushPose();
            pose.translate(where.x, where.y, where.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(-where.x, -where.z)));
            pose.mulPose(Axis.ZP.rotationDegrees(climb <= 0 ? 0 : 40 * Mth.sin(i * 2.3F)));
            int frame = (int) (t / (climb < 1 ? 60 : 130) + i) % SPIDER_FRAMES;
            float half = size * SPIDER_W / SPIDER_H / 2, u0 = frame / (float) SPIDER_FRAMES, u1 = (frame + 1) / (float) SPIDER_FRAMES;
            var m = pose.last().pose();
            FearHands.vertex(out, pose, m, -half, size, 0, u0, 0);
            FearHands.vertex(out, pose, m, -half, 0, 0, u0, 1);
            FearHands.vertex(out, pose, m, half, 0, 0, u1, 1);
            FearHands.vertex(out, pose, m, half, size, 0, u1, 0);
            pose.popPose();
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(SPIDER));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        told = fear = 0;
        full = -1;
        playing = false;
        TAKEN.clear();
    }
}
