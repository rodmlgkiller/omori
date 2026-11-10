package com.omori.omorimod.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbyssBlocks;
import com.omori.omorimod.abyss.AbyssLayout;
import com.omori.omorimod.abyss.AbyssStatePayload;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * THE ABYSS on the client (abyss/TheAbyss): OMORI's own maps of it (abyss/AbyssLayout), each floor a cave, still under the
 * sea as the DEEP WELL over it (its deep blue water all round, darker floor after floor; bubbles rising; light playing on
 * its floors); always seen through OMORI's own eyes (a dungeon walked in the first person: the camera kept so, a cinematic
 * aside). Drawn here, over its blocks, what OMORI draws there:
 * <ul>
 * <li>each floor's ground, block by block (textures/abyss/ground_(floor).png: tools/abyss/AbyssMaps);</li>
 * <li>its ladders, OMORI's pink ladder a little thick (client/CutOutSprites): up, at the back of their niches, up into
 * the dark; down, standing in their holes against one side, down into the dark, their tops out over the floor; LOWER 4's
 * whirlpools turning; its rocks, standing, turned to whoever looks;</li>
 * <li>ABBI'S LAIR's static, on its walls and roof (textures/abyss/lair.png: the wall OMORI walks along);</li>
 * <li>its waterfalls down its caves' walls; its rays of light down through holes in their roofs (TheAbyss: stood under,
 * it asks).</li>
 * </ul>
 * (The KEYS OMORI has no longer float round the ENTRANCE: the user's; only the Z KEY lies there, AbyssSpawns.)
 * OMORI's own sounds there: "Undertow" (dw_abyss) louder floor after floor as OMORI's maps play it, none at its ENTRANCE;
 * under it each map's own sound (its sub bass at the ENTRANCE, the waterfalls' rush, quieter the deeper; ABBI'S LAIR's
 * drone); ABBI fought, her theme (bs_loop9, slowed); she gone, silence. Its name coming up as OMORI arrives; going up or
 * down a ladder, OMORI's eyes go up it or down the hole as the screen goes dark. ABBI'S LAIR in a thick dark till she
 * wakes (none of her to be seen), the dark going as she does.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class AbyssClient {

    static final ResourceLocation WATERFALL = OmoriSprites.rl("textures/abyss/waterfall.png"), LIGHT_BEAM = OmoriSprites.rl("textures/abyss/light_beam.png"),
            LIGHT_SPOT = OmoriSprites.rl("textures/abyss/light_spot.png"), LAIR = OmoriSprites.rl("textures/abyss/lair.png"),
            LADDER = OmoriSprites.rl("textures/block/abyss_ladder.png");
    private static final Map<AbyssLayout.Floor, ResourceLocation> GROUND = new EnumMap<>(AbyssLayout.Floor.class);
    /** "Undertow" as each floor plays it (HUB 20, LOWER 1 30, LOWER 2 70, LOWER 3 and 4 90: ModSounds.ABYSS_MUSIC); ABBI fought. */
    private static final List<Music> FLOOR_MUSIC = new ArrayList<>();
    private static final Music ABBI = new Music(ModSounds.ABBI_MUSIC, 0, 0, true);

    static {
        for (var holder : ModSounds.ABYSS_MUSIC) {
            FLOOR_MUSIC.add(new Music(holder, 0, 0, true));
        }
        for (AbyssLayout.Floor floor : AbyssLayout.Floor.values()) {
            if (floor != AbyssLayout.Floor.FINAL) {
                GROUND.put(floor, OmoriSprites.rl("textures/abyss/ground_" + floor.key + ".png"));
            }
        }
    }

    /** How far one sees on each floor (blocks), top down (the lair's: once its dark is gone). */
    private static final float[] FAR = {38, 44, 40, 36, 32, 30, 64};
    /** Its water's colour on each floor, top down (the DEEP WELL's deep blue, darker and darker); the lair's grey static. */
    private static final float[][] SEA = {{0.16F, 0.12F, 0.46F}, {0.15F, 0.14F, 0.50F}, {0.12F, 0.10F, 0.42F}, {0.10F, 0.08F, 0.36F},
            {0.07F, 0.05F, 0.28F}, {0.05F, 0.04F, 0.20F}, {0.2F, 0.2F, 0.2F}};
    /** How dark the screen is made on each floor (OMORI's own grounds are darker and darker by themselves). */
    private static final float[] DARK = {0, 0, 0.02F, 0.04F, 0.05F, 0.06F, 0};
    /** Its lair's dark (ABBI asleep): how far one sees in it. */
    private static final float LAIR_DARK_FAR = 5;
    /** How far from the camera what OMORI draws there is drawn (blocks: past what its water lets one see). */
    private static final int SEEN = 48;

    private static long arrived = -1, climbed = -1;
    private static boolean climbedUp;
    private static CameraType before;
    @Nullable
    private static Ambience ambience;

    private AbyssClient() {
    }

    static boolean in() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && TheAbyss.isIn(mc.level);
    }

    private static AbyssLayout.Floor floor() {
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        return AbyssLayout.Floor.at(cam.y);
    }

    /** OMORI just came down (fx "abyss_in"): its name comes up. */
    static void arrived() {
        arrived = net.minecraft.Util.getMillis();
    }

    /** OMORI going up a ladder or down one (fx "abyss_climb_up" / "abyss_climb_down"): its eyes go up it or down the hole. */
    static void climbing(boolean up) {
        climbed = net.minecraft.Util.getMillis();
        climbedUp = up;
    }

    // ---------------------------------------------------------------- ABBI

    /** ABBI near this client, or null (not seen yet, or gone). */
    @Nullable
    private static AbbiEntity abbi() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return null;
        }
        List<AbbiEntity> near = mc.level.getEntitiesOfClass(AbbiEntity.class, mc.player.getBoundingBox().inflate(160, 48, 160));
        return near.isEmpty() ? null : near.get(0);
    }

    /** Whether ABBI is fighting near this client (her music; no energy bar: EnergyBar). */
    public static boolean fighting() {
        if (!in() || floor() != AbyssLayout.Floor.FINAL) {
            return false;
        }
        AbbiEntity abbi = abbi();
        return abbi != null && abbi.fighting();
    }

    /** How thick the dark in her lair is (1: she sleeps, unseen; going as she wakes; 0: none), where this client is. */
    static float lairDark(float partial) {
        if (floor() != AbyssLayout.Floor.FINAL || AbyssStatePayload.abbiGone()) {
            return 0;
        }
        AbbiEntity abbi = abbi();
        if (abbi == null) {
            return 1;
        }
        return switch (abbi.state()) {
            case ASLEEP -> 1;
            case WAKING -> 1 - Mth.clamp((abbi.stateTicks() + partial) / AbbiEntity.WAKE, 0, 1);
            default -> 0;
        };
    }

    /** For tests: how thick the dark in ABBI's lair is where this client is (1 thick .. 0 none). */
    public static float lairDarkForTests() {
        return lairDark(0);
    }

    // ---------------------------------------------------------------- its water, its music

    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(TheAbyss.LEVEL.location(), new DimensionSpecialEffects(Float.NaN, false, DimensionSpecialEffects.SkyType.NONE,
                false, false) {
            @Override
            public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
                return new Vec3(SEA[3][0], SEA[3][1], SEA[3][2]);
            }

            @Override
            public boolean isFoggyAt(int x, int z) {
                return false;
            }
        });
    }

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        if (!in()) {
            return;
        }
        event.setMusic(switch (floor()) {
            case ENTRANCE -> null;
            case HUB -> FLOOR_MUSIC.get(0);
            case LOWER_1 -> FLOOR_MUSIC.get(1);
            case LOWER_2 -> FLOOR_MUSIC.get(2);
            case LOWER_3, LOWER_4 -> FLOOR_MUSIC.get(3);
            case FINAL -> fighting() && !AbyssStatePayload.abbiGone() ? ABBI : null;
        });
    }

    /** What sounds under the music where this client is (its map's own: OMORI's BGS), and how loud; or null. */
    @Nullable
    private static String ambience() {
        return switch (floor()) {
            case ENTRANCE -> "abyss.amb_sub_bass";
            case HUB, LOWER_1, LOWER_2, LOWER_3 -> "abyss.bgs_waterfall";
            case LOWER_4 -> null;
            case FINAL -> AbyssStatePayload.abbiGone() || fighting() ? null : "abyss.bs_loop7";
        };
    }

    private static float ambienceVolume() {
        return switch (floor()) {
            case LOWER_1 -> 0.7F;
            case LOWER_2 -> 0.5F;
            case LOWER_3 -> 0.3F;
            default -> 0.9F;
        };
    }

    /** One of its maps' own sounds over and over, everywhere on that floor, till this client is somewhere else. */
    private static final class Ambience extends AbstractTickableSoundInstance {
        final String name;

        Ambience(String name) {
            super(SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, name)), SoundSource.AMBIENT,
                    SoundInstance.createUnseededRandom());
            this.name = name;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = ambienceVolume();
        }

        @Override
        public void tick() {
            if (!in() || !name.equals(ambience())) {
                stop();
            } else {
                volume = ambienceVolume();
            }
        }
    }

    /** For tests: what sounds under the music now (its sound's name), or null. */
    @Nullable
    public static String ambienceForTests() {
        return ambience != null && !ambience.isStopped() ? ambience.name : null;
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!in() || event.getType() != FogType.NONE) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float far = Mth.lerp(lairDark(partial), FAR[floor().ordinal()], LAIR_DARK_FAR);
        far = Math.min(event.getFarPlaneDistance(), far);
        event.setNearPlaneDistance(event.getMode() == FogRenderer.FogMode.FOG_SKY ? 0 : Math.min(3, far * 0.2F));
        event.setFarPlaneDistance(far);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!in()) {
            return;
        }
        float[] c = SEA[floor().ordinal()];
        float keep = 1 - lairDark((float) event.getPartialTick());
        event.setRed(c[0] * keep);
        event.setGreen(c[1] * keep);
        event.setBlue(c[2] * keep);
    }

    /** Going up or down a ladder: OMORI's eyes go up it, or down the hole, as the screen goes dark. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (climbed < 0 || !in()) {
            return;
        }
        long ms = net.minecraft.Util.getMillis() - climbed;
        if (ms > 1000) {
            climbed = -1;
            return;
        }
        float t = Mth.clamp(ms / 500F, 0, 1);
        t = t * t * (3 - 2 * t);
        event.setPitch(Mth.lerp(t, event.getPitch(), climbedUp ? -70 : 70));
    }

    // ---------------------------------------------------------------- first person; its sounds; its bubbles

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!in() || mc.player == null) {
            if (before != null) {
                mc.options.setCameraType(before);
                before = null;
            }
            BUBBLES.clear();
            return;
        }
        if (before == null) {
            before = mc.options.getCameraType();
        }
        if (mc.options.getCameraType() != CameraType.FIRST_PERSON && !CameraFix.cinematic()) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        String want = ambience();
        if (want != null && (ambience == null || ambience.isStopped() || !ambience.name.equals(want))) {
            ambience = new Ambience(want);
            mc.getSoundManager().play(ambience);
        }
        if (!mc.isPaused()) {
            bubbles(mc.player);
        }
    }

    /** A bubble: where, how big, how fast it rises, its own moment, how old (ticks), how old it gets, how high it goes. */
    private static final class Bubble {
        double x, y, z, top;
        float size, rise, phase;
        int age, life;
    }

    private static final List<Bubble> BUBBLES = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private static void bubble(double x, double y, double z, double top, float size, float rise, int life) {
        if (BUBBLES.size() > 500) {
            return;
        }
        Bubble b = new Bubble();
        b.x = x;
        b.y = y;
        b.z = z;
        b.top = top;
        b.size = size;
        b.rise = rise;
        b.phase = RANDOM.nextFloat() * 10;
        b.life = life;
        BUBBLES.add(b);
    }

    /** From its floor round OMORI (up to its roof), at its waterfalls' feet, from OMORI now and then. */
    private static void bubbles(LocalPlayer player) {
        AbyssLayout.Floor floor = AbyssLayout.Floor.at(player.getY());
        if (floor != AbyssLayout.Floor.FINAL) {
            for (int i = 0; i < 2; i++) {
                int x = Mth.floor(player.getX() + (RANDOM.nextDouble() - 0.5) * 32), z = Mth.floor(player.getZ() + (RANDOM.nextDouble() - 0.5) * 32);
                if (AbyssLayout.floorAt(floor, x, z)) {
                    bubble(x + RANDOM.nextDouble(), floor.y + 1.05, z + RANDOM.nextDouble(), floor.y + 1 + AbyssLayout.ceiling(floor, x, z),
                            0.1F + RANDOM.nextFloat() * 0.16F, 0.035F + RANDOM.nextFloat() * 0.04F, 220);
                }
            }
            if (player.tickCount % 3 == 0) {
                for (AbyssLayout.Fall f : AbyssLayout.falls()) {
                    double dx = f.x() - player.getX(), dz = f.z() - player.getZ();
                    if (f.floor() == floor && dx * dx + dz * dz < 24 * 24) {
                        bubble(f.x() + f.nx() * 0.3 + (RANDOM.nextDouble() - 0.5) * 1.6, floor.y + 1.1, f.z() + f.nz() * 0.3 + (RANDOM.nextDouble() - 0.5) * 1.6,
                                floor.y + 1 + f.tall(), 0.08F + RANDOM.nextFloat() * 0.1F, 0.05F + RANDOM.nextFloat() * 0.04F, 120);
                    }
                }
            }
        }
        if (player.tickCount % 50 == 0) {
            // (OMORI's breath: from under its eyes, past the bottom of what it sees, not over the middle of it.)
            Vec3 eye = player.getEyePosition().add(player.getLookAngle().multiply(1, 0, 1).scale(0.7)).add(0, -0.45, 0);
            for (int i = 0; i < 3; i++) {
                bubble(eye.x, eye.y - 0.1 * i, eye.z, eye.y + 2.5, 0.05F + RANDOM.nextFloat() * 0.04F, 0.06F + RANDOM.nextFloat() * 0.03F, 50);
            }
        }
        for (int i = BUBBLES.size() - 1; i >= 0; i--) {
            Bubble b = BUBBLES.get(i);
            b.age++;
            b.y += b.rise;
            b.x += Math.sin(b.age * 0.2 + b.phase) * 0.01;
            if (b.age > b.life || b.y > b.top - 0.1) {
                BUBBLES.remove(i);
            }
        }
    }

    /** For tests: how many bubbles are rising now. */
    public static int bubblesForTests() {
        return BUBBLES.size();
    }

    // ---------------------------------------------------------------- drawn

    private static int groundDrawn, sceneryDrawn;

    /** For tests: how many blocks of ground, and how many other things of OMORI's (ladders, whirlpools, rocks, static), were drawn last frame. */
    public static int[] drawnForTests() {
        return new int[]{groundDrawn, sceneryDrawn};
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!in()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            // What OMORI draws on its floors and walls: before whoever stands there (the camera's turning isn't set yet).
            Matrix4f pose = new Matrix4f(event.getModelViewMatrix());
            AbyssLayout.Floor floor = AbyssLayout.Floor.at(cam.y);
            if (floor == AbyssLayout.Floor.FINAL) {
                groundDrawn = 0;
                sceneryDrawn = lair(pose, buffers, cam, partial);
            } else {
                groundDrawn = ground(pose, buffers, cam, floor);
                sceneryDrawn = scenery(pose, buffers, cam, floor);
            }
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            Matrix4f pose = event.getPoseStack().last().pose();
            caustics(pose, buffers, cam);
            waterfalls(pose, buffers, cam, partial);
            lights(pose, buffers, cam, partial);
            drawBubbles(pose, buffers, cam, event.getCamera().getYRot(), event.getCamera().getXRot(), partial);
        }
    }

    private static void flat(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v) {
        out.addVertex(pose, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }

    /** A floor's ground as OMORI draws it, on its floor blocks round the camera: each block its own bit of the picture. */
    private static int ground(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, AbyssLayout.Floor floor) {
        AbyssLayout.FloorMap map = floor.map();
        RenderType type = RenderType.text(GROUND.get(floor));
        VertexConsumer out = buffers.getBuffer(type);
        float w = map.w * AbyssLayout.SCALE, h = map.h * AbyssLayout.SCALE;
        int cx = Mth.floor(cam.x), cz = Mth.floor(cam.z), drawn = 0;
        float y = (float) (floor.y + 1.01 - cam.y);
        for (int x = Math.max(0, cx - SEEN); x <= Math.min((int) w - 1, cx + SEEN); x++) {
            for (int z = Math.max(0, cz - SEEN); z <= Math.min((int) h - 1, cz + SEEN); z++) {
                if (map.cell(x, z) != AbyssLayout.FLOOR) {
                    continue;
                }
                float px = (float) (x - cam.x), pz = (float) (z - cam.z);
                if (map.hole(x, z)) {
                    // (Round a ladder's hole: only the rim of its tile's picture, along the block's two outer sides.)
                    float r = AbyssBlocks.HoleRim.WIDE / 16F;
                    boolean east = Math.floorMod(x, AbyssLayout.SCALE) == 1, south = Math.floorMod(z, AbyssLayout.SCALE) == 1;
                    float z0 = south ? 1 - r : 0, x0 = east ? 1 - r : 0;
                    patch(out, pose, px, y, pz, x, z, w, h, 0, z0, 1, z0 + r);
                    patch(out, pose, px, y, pz, x, z, w, h, x0, south ? 0 : r, x0 + r, south ? 1 - r : 1);
                    continue;
                }
                patch(out, pose, px, y, pz, x, z, w, h, 0, 0, 1, 1);
                drawn++;
            }
        }
        buffers.endBatch(type);
        return drawn;
    }

    /** A block's bit of a floor's picture (w by h blocks), or part of it: from (ax, az) to (bx, bz) of the block (0 .. 1). */
    private static void patch(VertexConsumer out, Matrix4f pose, float px, float y, float pz, int x, int z, float w, float h,
                              float ax, float az, float bx, float bz) {
        flat(out, pose, px + ax, y, pz + az, (x + ax) / w, (z + az) / h);
        flat(out, pose, px + ax, y, pz + bz, (x + ax) / w, (z + bz) / h);
        flat(out, pose, px + bx, y, pz + bz, (x + bx) / w, (z + bz) / h);
        flat(out, pose, px + bx, y, pz + az, (x + bx) / w, (z + az) / h);
    }

    /** What stands or lies on a floor in OMORI: its ladders up at the back of their niches, LOWER 4's whirlpools turning, its rocks. */
    private static int scenery(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, AbyssLayout.Floor floor) {
        AbyssLayout.FloorMap map = floor.map();
        int drawn = 0;
        // Ladders. Up: against the wall across from where each niche opens, up into the dark of its shaft. Down: in its
        // hole, against the side across from where one comes to it, from its bottom to a little over the floor.
        RenderType ladders = RenderType.entityCutoutNoCull(LADDER);
        VertexConsumer out = buffers.getBuffer(ladders);
        for (AbyssLayout.Transfer t : map.transfers) {
            double cx = t.x() * AbyssLayout.SCALE + 1, cz = t.y() * AbyssLayout.SCALE + 1;
            if (t.kind() == AbyssLayout.Transfer.Kind.POOL || (cx - cam.x) * (cx - cam.x) + (cz - cam.z) * (cz - cam.z) > SEEN * SEEN) {
                continue;
            }
            if (t.kind() == AbyssLayout.Transfer.Kind.LADDER) {
                int[] open = AbyssLayout.opening(t);
                ladder(out, pose, cam, cx - open[0] * LADDER_AT, floor.y + 1, cz - open[1] * LADDER_AT, open[0], open[1], AbyssLayout.SHAFT_TOP - 1, 1);
            } else {
                // (Inside the hole's rim, narrower than the hole.)
                int[] side = AbyssLayout.ladderSide(t);
                float at = 1 - AbyssBlocks.HoleRim.WIDE / 16F - 0.12F;
                ladder(out, pose, cam, cx + side[0] * at, floor.y + 1 - AbyssLayout.HOLE_DEEP, cz + side[1] * at, -side[0], -side[1],
                        AbyssLayout.HOLE_DEEP + LADDER_OUT, HOLE_LADDER);
            }
            drawn++;
        }
        buffers.endBatch(ladders);
        // Whirlpools and rocks: the figures' picture.
        RenderType things = RenderType.text(AbyssFigureRenderer.SHEET);
        out = buffers.getBuffer(things);
        int[] pool = AbyssLayout.SPRITES.get("pool");
        int frame = (int) (net.minecraft.Util.getMillis() / 300 % pool[4]);
        float sw = AbyssFigureRenderer.SHEET_W, sh = AbyssFigureRenderer.SHEET_H;
        float y = (float) (floor.y + 1.02 - cam.y);
        for (AbyssLayout.Transfer t : map.transfers) {
            if (t.kind() != AbyssLayout.Transfer.Kind.POOL) {
                continue;
            }
            float px = (float) (t.x() * AbyssLayout.SCALE - cam.x), pz = (float) (t.y() * AbyssLayout.SCALE - cam.z);
            if (px * px + pz * pz > SEEN * SEEN) {
                continue;
            }
            float u0 = (pool[0] + frame * pool[2]) / sw, u1 = u0 + pool[2] / sw, v0 = pool[1] / sh, v1 = v0 + pool[3] / sh;
            flat(out, pose, px, y, pz, u0, v0);
            flat(out, pose, px, y, pz + 2, u0, v1);
            flat(out, pose, px + 2, y, pz + 2, u1, v1);
            flat(out, pose, px + 2, y, pz, u1, v0);
            drawn++;
        }
        for (AbyssLayout.Rock rock : map.rocks) {
            int[] r = AbyssLayout.SPRITES.get("rock" + rock.sprite());
            double rx = rock.x() * AbyssLayout.SCALE + 1 - cam.x, rz = rock.y() * AbyssLayout.SCALE + 1 - cam.z, far = Math.sqrt(rx * rx + rz * rz);
            if (r == null || far > SEEN) {
                continue;
            }
            // (Turned to the camera, standing on the floor: two blocks wide and tall, a tile of OMORI's.)
            float ax = far < 1e-3 ? 1 : (float) (-rz / far), az = far < 1e-3 ? 0 : (float) (rx / far);
            float y0 = (float) (floor.y + 1 - cam.y), u0 = r[0] / sw, u1 = (r[0] + r[2]) / sw, v0 = r[1] / sh, v1 = (r[1] + r[3]) / sh;
            flat(out, pose, (float) rx - ax, y0 + 2, (float) rz - az, u0, v0);
            flat(out, pose, (float) rx - ax, y0, (float) rz - az, u0, v1);
            flat(out, pose, (float) rx + ax, y0, (float) rz + az, u1, v1);
            flat(out, pose, (float) rx + ax, y0 + 2, (float) rz + az, u1, v0);
            drawn++;
        }
        buffers.endBatch(things);
        return drawn;
    }

    /**
     * How far from its tile's middle a ladder stands (blocks: just off the wall it is against); how thick it is (pixels);
     * how far a ladder down sticks out of its hole, over the floor (blocks).
     */
    private static final float LADDER_AT = 0.88F, LADDER_THICK = 3, LADDER_OUT = 0.6F;
    /** How big a ladder down is drawn, of a ladder up (it stands inside its hole's rim: narrower than the hole). */
    private static final float HOLE_LADDER = 0.9F;

    /**
     * A ladder against a wall, a little thick (not a flat picture): its foot's middle at (mx, y, mz), facing (fx, fz)
     * (away from its wall), so tall (blocks); OMORI's ladder tile over and over up it, two blocks a tile ({@code scale}:
     * that much smaller), its top piece cut where it ends.
     */
    private static void ladder(VertexConsumer out, Matrix4f view, Vec3 cam, double mx, double y, double mz, int fx, int fz, float tall, float scale) {
        PoseStack pose = new PoseStack();
        // (The camera's turn on its places only: its light is worked out as the world's, not turned with the camera.)
        pose.last().pose().mul(view);
        pose.translate(mx - cam.x, y - cam.y, mz - cam.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(fx, fz)));
        pose.scale(scale / 16F, scale / 16F, scale / 16F);
        float pixels = tall * 16 / scale;
        for (float done = 0; done < pixels - 0.5F; done += 32) {
            int h = (int) Math.min(32, Math.round(pixels - done));
            CutOutSprites.draw(out, pose, LADDER, 32, 32, 0, 32 - h, 32, h, LADDER_THICK / scale, 0xFFFFFFFF);
            pose.translate(0, 32, 0);
        }
    }

    /**
     * ABBI'S LAIR: the static OMORI draws its room on (the wall OMORI walks along, 64 tiles by 19), on its walls and roof,
     * a tile of it every two blocks; her ladder up its north wall. Only what its dark lets one see.
     */
    private static int lair(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        float seen = Mth.lerp(lairDark(partial), FAR[AbyssLayout.Floor.FINAL.ordinal()], LAIR_DARK_FAR) + 4;
        int fy = AbyssLayout.Floor.FINAL.y + 1, x0 = AbyssLayout.LAIR_X0, x1 = AbyssLayout.LAIR_X1 + 1, z0 = AbyssLayout.LAIR_Z0, z1 = AbyssLayout.LAIR_Z1 + 1;
        int across = (x1 - x0) / 2, up = AbyssLayout.LAIR_TALL / 2, deep = (z1 - z0) / 2, drawn = 0;
        RenderType type = RenderType.text(LAIR);
        VertexConsumer out = buffers.getBuffer(type);
        float e = 0.02F;
        // Its north and south walls: the picture itself (the south one its mirror, so it reads the same from inside).
        for (int tx = 0; tx < across; tx++) {
            for (int ty = 0; ty < up; ty++) {
                double qx = x0 + tx * 2 + 1, qy = fy + (up - 1 - ty) * 2 + 1;
                float u0 = tx / (float) across, u1 = (tx + 1) / (float) across, v0 = ty / (float) up, v1 = (ty + 1) / (float) up;
                float ax = (float) (qx - 1 - cam.x), bx = (float) (qx + 1 - cam.x), ay = (float) (qy + 1 - cam.y), by = (float) (qy - 1 - cam.y);
                if (near(cam, qx, qy, z0, seen)) {
                    float z = (float) (z0 + e - cam.z);
                    flat(out, pose, ax, ay, z, u0, v0);
                    flat(out, pose, ax, by, z, u0, v1);
                    flat(out, pose, bx, by, z, u1, v1);
                    flat(out, pose, bx, ay, z, u1, v0);
                    drawn++;
                }
                if (near(cam, qx, qy, z1, seen)) {
                    float z = (float) (z1 - e - cam.z);
                    flat(out, pose, bx, ay, z, u0, v0);
                    flat(out, pose, bx, by, z, u0, v1);
                    flat(out, pose, ax, by, z, u1, v1);
                    flat(out, pose, ax, ay, z, u1, v0);
                    drawn++;
                }
            }
            // Its roof: the picture's top rows.
            for (int tz = 0; tz < deep; tz++) {
                double qx = x0 + tx * 2 + 1, qz = z0 + tz * 2 + 1, qy = fy + AbyssLayout.LAIR_TALL;
                if (near(cam, qx, qy, qz, seen)) {
                    float u0 = tx / (float) across, u1 = (tx + 1) / (float) across, v0 = tz / (float) up, v1 = (tz + 1) / (float) up;
                    float ax = (float) (qx - 1 - cam.x), bx = (float) (qx + 1 - cam.x), az = (float) (qz - 1 - cam.z), bz = (float) (qz + 1 - cam.z);
                    float y = (float) (qy - e - cam.y);
                    flat(out, pose, ax, y, bz, u0, v1);
                    flat(out, pose, ax, y, az, u0, v0);
                    flat(out, pose, bx, y, az, u1, v0);
                    flat(out, pose, bx, y, bz, u1, v1);
                    drawn++;
                }
            }
        }
        // Its two ends: the picture's first and last columns.
        for (int tz = 0; tz < deep; tz++) {
            for (int ty = 0; ty < up; ty++) {
                double qz = z0 + tz * 2 + 1, qy = fy + (up - 1 - ty) * 2 + 1;
                float v0 = ty / (float) up, v1 = (ty + 1) / (float) up;
                float az = (float) (qz - 1 - cam.z), bz = (float) (qz + 1 - cam.z), ay = (float) (qy + 1 - cam.y), by = (float) (qy - 1 - cam.y);
                if (near(cam, x0, qy, qz, seen)) {
                    float x = (float) (x0 + e - cam.x), u0 = tz / (float) across, u1 = (tz + 1) / (float) across;
                    flat(out, pose, x, ay, bz, u0, v0);
                    flat(out, pose, x, by, bz, u0, v1);
                    flat(out, pose, x, by, az, u1, v1);
                    flat(out, pose, x, ay, az, u1, v0);
                    drawn++;
                }
                if (near(cam, x1, qy, qz, seen)) {
                    float x = (float) (x1 - e - cam.x), u0 = (across - deep + tz) / (float) across, u1 = (across - deep + tz + 1) / (float) across;
                    flat(out, pose, x, ay, az, u0, v0);
                    flat(out, pose, x, by, az, u0, v1);
                    flat(out, pose, x, by, bz, u1, v1);
                    flat(out, pose, x, ay, bz, u1, v0);
                    drawn++;
                }
            }
        }
        buffers.endBatch(type);
        // Her ladder, up the north wall.
        RenderType ladders = RenderType.entityCutoutNoCull(LADDER);
        out = buffers.getBuffer(ladders);
        ladder(out, pose, cam, AbyssLayout.LAIR_LADDER_X + 1, fy, z0 + 1 - LADDER_AT, 0, 1, AbyssLayout.LAIR_TALL, 1);
        buffers.endBatch(ladders);
        return drawn + 1;
    }

    private static boolean near(Vec3 cam, double x, double y, double z, float within) {
        double dx = x - cam.x, dy = y - cam.y, dz = z - cam.z;
        return dx * dx + dy * dy + dz * dz < (double) within * within;
    }

    /** Light playing on its floors round the camera (the DEEP WELL's, fainter the deeper). */
    private static void caustics(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        AbyssLayout.Floor floor = AbyssLayout.Floor.at(cam.y);
        if (floor == AbyssLayout.Floor.FINAL) {
            return;
        }
        AbyssLayout.FloorMap map = floor.map();
        RenderType type = RenderType.eyes(DeepWellClient.CAUSTICS);
        VertexConsumer out = buffers.getBuffer(type);
        int frame = (int) (net.minecraft.Util.getMillis() / 130 % 6), col = frame % 3, row = frame / 3;
        int cx = Mth.floor(cam.x), cz = Mth.floor(cam.z), reach = 14;
        float strength = 0.34F * (1 - floor.ordinal() * 0.13F);
        float y = floor.y + 1.03F;
        for (int x = cx - reach; x <= cx + reach; x++) {
            for (int z = cz - reach; z <= cz + reach; z++) {
                double d2 = (x + 0.5 - cam.x) * (x + 0.5 - cam.x) + (z + 0.5 - cam.z) * (z + 0.5 - cam.z);
                if (d2 > reach * reach || map.cell(x, z) != AbyssLayout.FLOOR || map.hole(x, z)) {
                    continue;
                }
                int c = (int) (255 * strength * (1 - (float) Math.sqrt(d2) / reach));
                float u0 = (Math.floorMod(x, 4) / 4F + col) / 3F, u1 = u0 + 1 / 12F, v0 = (Math.floorMod(z, 4) / 4F + row) / 2F, v1 = v0 + 1 / 8F;
                float px = (float) (x - cam.x), py = (float) (y - cam.y), pz = (float) (z - cam.z);
                glow(out, pose, px, py, pz, u0, v0, c, 255);
                glow(out, pose, px, py, pz + 1, u0, v1, c, 255);
                glow(out, pose, px + 1, py, pz + 1, u1, v1, c, 255);
                glow(out, pose, px + 1, py, pz, u1, v0, c, 255);
            }
        }
        buffers.endBatch(type);
    }

    /** Its waterfalls: each down a bit of its cave's wall, two blocks wide, from its roof to its floor, its stripes falling. */
    private static void waterfalls(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        Minecraft mc = Minecraft.getInstance();
        float time = (mc.level.getGameTime() % 24000L + partial) / 20F;
        RenderType type = DeepWellRenderTypes.waterfall(WATERFALL);
        VertexConsumer out = buffers.getBuffer(type);
        for (AbyssLayout.Fall f : AbyssLayout.falls()) {
            double cx = f.x() - cam.x, cz = f.z() - cam.z;
            if (cx * cx + cz * cz > 50 * 50 || Math.abs(f.floor().y - cam.y) > 14) {
                continue;
            }
            // (Along the wall: across the way it faces.)
            float ax = -f.nz(), az = f.nx();
            float y0 = (float) (f.floor().y + 1 - cam.y), y1 = y0 + f.tall();
            float v0 = time * 0.8F, v1 = v0 - f.tall() / 4F;
            glow(out, pose, (float) cx - ax, y1, (float) cz - az, 0, v1, 255, 235);
            glow(out, pose, (float) cx - ax, y0, (float) cz - az, 0, v0, 255, 160);
            glow(out, pose, (float) cx + ax, y0, (float) cz + az, 1, v0, 255, 160);
            glow(out, pose, (float) cx + ax, y1, (float) cz + az, 1, v1, 255, 235);
        }
        buffers.endBatch(type);
    }

    /**
     * Its rays of light: down from a hole in a cave's roof onto its floor, turned to the camera, glowing (added to what is
     * behind: bright in their middle, nothing at their edges, brighter up the hole), a round glow where they fall.
     */
    private static void lights(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        Minecraft mc = Minecraft.getInstance();
        float time = (mc.level.getGameTime() % 24000L + partial) / 20F;
        RenderType beams = RenderType.eyes(LIGHT_BEAM), spots = RenderType.eyes(LIGHT_SPOT);
        VertexConsumer out = buffers.getBuffer(beams);
        List<float[]> fallen = new ArrayList<>();
        AbyssLayout.Floor floor = AbyssLayout.Floor.at(cam.y);
        for (AbyssLayout.Light l : floor.map().lights) {
            double cx = l.x() - cam.x, cz = l.z() - cam.z, far = Math.sqrt(cx * cx + cz * cz);
            if (far > 60) {
                continue;
            }
            int x = Mth.floor(l.x());
            float y0 = (float) (floor.y + 1 - cam.y), y1 = y0 + AbyssLayout.SHAFT_TOP - 1;
            float ax = far < 1e-3 ? 1 : (float) (-cz / far), az = far < 1e-3 ? 0 : (float) (cx / far);
            float pulse = 0.85F + 0.15F * Mth.sin(time * 1.7F + x);
            for (float[] beam : new float[][]{{1.0F, 0.35F, 0.75F}, {0.5F, 0.3F, 0.55F}}) {
                float half = beam[0];
                float bottom = beam[1] * pulse, top = beam[2] * pulse;
                // (Both ways round, whichever way it is seen from.)
                for (int side = -1; side <= 1; side += 2) {
                    float sx = ax * half * side, sz = az * half * side;
                    light(out, pose, (float) cx - sx, y1, (float) cz - sz, 0, 0, top);
                    light(out, pose, (float) cx - sx, y0, (float) cz - sz, 0, 1, bottom);
                    light(out, pose, (float) cx + sx, y0, (float) cz + sz, 1, 1, bottom);
                    light(out, pose, (float) cx + sx, y1, (float) cz + sz, 1, 0, top);
                }
            }
            fallen.add(new float[]{(float) cx, y0 + 0.04F, (float) cz, pulse});
        }
        buffers.endBatch(beams);
        out = buffers.getBuffer(spots);
        for (float[] f : fallen) {
            float r = 1.5F, k = 0.55F * f[3];
            for (int side = -1; side <= 1; side += 2) {
                light(out, pose, f[0] - r, f[1], f[2] - r * side, 0, 0, k);
                light(out, pose, f[0] - r, f[1], f[2] + r * side, 0, 1, k);
                light(out, pose, f[0] + r, f[1], f[2] + r * side, 1, 1, k);
                light(out, pose, f[0] + r, f[1], f[2] - r * side, 1, 0, k);
            }
        }
        buffers.endBatch(spots);
    }

    /** A point of a glowing picture: its warm white so bright (0 .. 1; added to what is behind it). */
    private static void light(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v, float bright) {
        int c = (int) (255 * Mth.clamp(bright, 0, 1));
        out.addVertex(pose, x, y, z).setColor(c, c * 245 / 255, c * 215 / 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    private static void glow(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v, int c, int alpha) {
        out.addVertex(pose, x, y, z).setColor(c, c, c, Mth.clamp(alpha, 0, 255)).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** The bubbles, facing the camera. */
    private static void drawBubbles(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float yaw, float pitch, float partial) {
        if (BUBBLES.isEmpty()) {
            return;
        }
        RenderType type = RenderType.entityTranslucent(DeepWellClient.BUBBLE);
        VertexConsumer out = buffers.getBuffer(type);
        float yr = yaw * Mth.DEG_TO_RAD, pr = pitch * Mth.DEG_TO_RAD;
        float rx = -Mth.cos(yr), rz = -Mth.sin(yr);
        float ux = -Mth.sin(yr) * Mth.sin(pr), uy = Mth.cos(pr), uz = Mth.cos(yr) * Mth.sin(pr);
        for (Bubble b : BUBBLES) {
            float px = (float) (b.x - cam.x), py = (float) (b.y + b.rise * partial - cam.y), pz = (float) (b.z - cam.z);
            if (px * px + py * py + pz * pz > 40 * 40) {
                continue;
            }
            float s = b.size / 2;
            glow(out, pose, px - rx * s + ux * s, py + uy * s, pz - rz * s + uz * s, 0, 0, 255, 210);
            glow(out, pose, px - rx * s - ux * s, py - uy * s, pz - rz * s - uz * s, 0, 1, 255, 210);
            glow(out, pose, px + rx * s - ux * s, py - uy * s, pz + rz * s - uz * s, 1, 1, 255, 210);
            glow(out, pose, px + rx * s + ux * s, py + uy * s, pz + rz * s + uz * s, 1, 0, 255, 210);
        }
        buffers.endBatch(type);
    }

    // ---------------------------------------------------------------- over the screen

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void registerLayers(RegisterGuiLayersEvent event) {
            event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "abyss_dark"), (graphics, delta) -> {
                if (!in()) {
                    return;
                }
                Minecraft mc = Minecraft.getInstance();
                int w = graphics.guiWidth(), h = graphics.guiHeight();
                float dark = DARK[floor().ordinal()];
                if (dark > 0) {
                    // (Darker round the edges.)
                    for (int ring = 0; ring < 6; ring++) {
                        int inset = ring * Math.min(w, h) / 14;
                        int alpha = (int) (255 * dark * 0.35F / 2);
                        graphics.fill(0, 0, w, inset, alpha << 24);
                        graphics.fill(0, h - inset, w, h, alpha << 24);
                        graphics.fill(0, inset, inset, h - inset, alpha << 24);
                        graphics.fill(w - inset, inset, w, h - inset, alpha << 24);
                    }
                    graphics.fill(0, 0, w, h, (int) (255 * dark) << 24);
                }
                // Its name as OMORI arrives: up, held, gone.
                if (arrived >= 0) {
                    float t = (net.minecraft.Util.getMillis() - arrived) / 1000F;
                    if (t > 5.5F) {
                        arrived = -1;
                    } else {
                        float a = t < 1.2F ? 0 : t < 2 ? (t - 1.2F) / 0.8F : t < 4.5F ? 1 : (5.5F - t);
                        if (a > 0.02F) {
                            Component name = OmoriMenuScreen.text(Component.translatable("abyss." + OmoriMod.MOD_ID + ".name"));
                            graphics.pose().pushPose();
                            float scale = 3;
                            graphics.pose().translate(w / 2F, h / 3F, 0);
                            graphics.pose().scale(scale, scale, 1);
                            int tw = mc.font.width(name);
                            graphics.drawString(mc.font, name, -tw / 2, -4, ((int) (a * 255) << 24) | 0xFFFFFF, false);
                            graphics.pose().popPose();
                        }
                    }
                }
            });
        }

        /**
         * Its floor blocks (a ladder's hole and a whirlpool too) the colour OMORI's ground is there: what shows of them
         * under its picture, far off or should it not be drawn.
         */
        @SubscribeEvent
        public static void registerBlockColours(RegisterColorHandlersEvent.Block event) {
            event.register((state, level, pos, tint) -> {
                AbyssLayout.Floor floor = pos == null ? null : AbyssLayout.Floor.top(pos.getY());
                return floor == null ? 0xFFFFFF : floor.map().tint(pos.getX(), pos.getZ());
            }, AbyssBlocks.FLOOR.get(), AbyssBlocks.LADDER_HOLE.get(), AbyssBlocks.WHIRLPOOL.get());
            // (The rim of a ladder's hole: the colour of the floor beside it, not of the hole OMORI draws in its tile.)
            event.register((state, level, pos, tint) -> {
                AbyssLayout.Floor floor = pos == null ? null : AbyssLayout.Floor.top(pos.getY());
                if (floor == null) {
                    return 0xFFFFFF;
                }
                AbyssLayout.FloorMap map = floor.map();
                for (int far = 1; far <= 2; far++) {
                    for (int dx = -far; dx <= far; dx++) {
                        for (int dz = -far; dz <= far; dz++) {
                            int x = pos.getX() + dx, z = pos.getZ() + dz;
                            if (map.cell(x, z) == AbyssLayout.FLOOR && !map.hole(x, z)) {
                                return map.tint(x, z);
                            }
                        }
                    }
                }
                return map.tint(pos.getX(), pos.getZ());
            }, AbyssBlocks.HOLE_RIM.get());
        }
    }
}
