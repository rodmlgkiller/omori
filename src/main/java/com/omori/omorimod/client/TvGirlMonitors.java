package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * What TV GIRL's monitors show on her house's screen while they are on (her scene after its cord was plugged in:
 * WhiteSpaceSceneScreen.tvGirlMonitors, she come up to her screen first; TvHouseRenderer: all over it, her room and her
 * behind): static when it changes (its sound), then what one of her cameras sees (TvFeed: one after the other, static a
 * moment between them), drawn as an old television does (its lines torn aside now and then, its colours apart, specks, its
 * scan lines, a brighter band rolling down it, darker at its edges); a game's chat over it once she types into it
 * ("/gamemode creative @s", each key heard, then the error anyone gets without the permissions for it). Her room and her
 * again after.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class TvGirlMonitors {

    /** What it shows: nothing (her room and her), static, a camera's picture. */
    public enum Mode {OFF, STATIC, FEED}

    /** A camera's picture for so long (ms; 0: until told otherwise). */
    public record Take(TvFeed.Shot shot, long ms) {
    }

    /** How long (ms) static lasts when she changes what it shows; between her cameras' pictures (quieter). */
    private static final long STATIC_MS = 650, BETWEEN_MS = 170;
    /** What she types; each key (ms); enter after the last one (ms). */
    public static final String COMMAND = "/gamemode creative @s";
    private static final long KEY_MS = 85, ENTER_MS = 420;
    private static final ResourceLocation STATIC = OmoriSprites.rl("textures/entity/tv_house/screen_static.png");
    private static final int STATIC_FRAMES = 4;
    /** Its old television's look (made here): scan lines, darker edges, white. */
    private static final ResourceLocation SCAN = OmoriSprites.rl("dynamic/tv_monitors_scan"), EDGES = OmoriSprites.rl("dynamic/tv_monitors_edges"),
            WHITE = OmoriSprites.rl("dynamic/tv_monitors_white");
    private static boolean made;
    private static final Random RANDOM = new Random();

    private static Mode mode = Mode.OFF;
    /** After the static: a camera's picture (FEED) or nothing (OFF); since when (Freeze ms). */
    private static Mode next = Mode.OFF;
    private static long since;
    private static final List<Take> takes = new ArrayList<>();
    @Nullable
    private static Supplier<Take> more;
    private static int take = -1;
    private static long takeSince;
    /** Where it is heard from (its house's screen). */
    private static Vec3 from = Vec3.ZERO;
    /** When she started typing (Freeze ms; -1: she isn't); how many keys heard so far; whether enter was. */
    private static long typing = -1;
    private static int keysHeard;
    private static boolean entered;

    private TvGirlMonitors() {
    }

    private static long now() {
        return Freeze.now();
    }

    /** How long that is at the scene's pace (tests: faster). */
    private static long paced(long ms) {
        return Math.max(1, (long) (ms / WhiteSpaceSceneScreen.speed));
    }

    /**
     * Static (its sound, from that house's screen), then her cameras' pictures: those takes one after the other (static a
     * moment between them), then those {@code more} gives (none: the last one on).
     */
    public static void tuneIn(Vec3 screen, List<Take> list, @Nullable Supplier<Take> then) {
        make();
        from = screen;
        takes.clear();
        takes.addAll(list);
        more = then;
        take = -1;
        typing = -1;
        entered = false;
        switchTo(Mode.FEED, true);
    }

    /** Static (its sound), then her room and her again. */
    public static void off(Vec3 screen) {
        from = screen;
        typing = -1;
        switchTo(Mode.OFF, true);
    }

    /** Nothing on at once (the scene over). */
    public static void reset() {
        mode = Mode.OFF;
        takes.clear();
        more = null;
        take = -1;
        typing = -1;
        entered = false;
        TvFeed.show(null);
    }

    /** She types into the game's chat over what it shows (that camera kept on): the command, key by key, then enter. */
    public static void type() {
        typing = now();
        keysHeard = 0;
        entered = false;
    }

    /** Whether what she typed has been sent (enter pressed: its error shown). */
    public static boolean sent() {
        return entered;
    }

    public static Mode mode() {
        return mode;
    }

    /** Whether anything is on (her room and her not shown). */
    public static boolean on() {
        return mode != Mode.OFF;
    }

    /** For tests: what she has typed so far ("" none). */
    public static String typedForTests() {
        return typing < 0 ? "" : COMMAND.substring(0, typed());
    }

    /** For tests: which of the takes is on (-1: none yet), how many there are (those given; more after). */
    public static int takeForTests() {
        return take;
    }

    private static void switchTo(Mode after, boolean loud) {
        mode = Mode.STATIC;
        next = after;
        since = now();
        TvFeed.show(null);
        sound(ModSounds.MARI_STATIC.get(), loud ? 0.8F : 0.25F, 0.9F + RANDOM.nextFloat() * 0.3F);
        if (loud) {
            sound(ModSounds.HEADSPACE_TV_BLIP.get(), 0.9F, 1);
        }
    }

    private static void sound(SoundEvent sound, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            mc.level.playLocalSound(from.x, from.y, from.z, sound, SoundSource.NEUTRAL, volume, pitch, false);
        }
    }

    /** Each frame, before the camera's picture is drawn: static over, the next take, her keys. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        if (mode == Mode.OFF && typing < 0) {
            return;
        }
        long now = now();
        if (mode == Mode.STATIC && now - since >= paced(take < 0 && next == Mode.FEED || next == Mode.OFF ? STATIC_MS : BETWEEN_MS)) {
            mode = next;
            if (mode == Mode.FEED) {
                if (take < 0 || typing < 0) {
                    nextTake();
                }
                TvFeed.show(current());
                takeSince = now;
            }
        }
        if (mode == Mode.FEED && typing < 0) {
            Take on = take >= 0 && take < takes.size() ? takes.get(take) : null;
            if (on != null && on.ms() > 0 && now - takeSince >= paced(on.ms()) && (take + 1 < takes.size() || more != null)) {
                // The next camera: static a moment.
                switchTo(Mode.FEED, false);
            }
        }
        if (typing >= 0) {
            int typed = typed();
            while (keysHeard < typed) {
                keysHeard++;
                key(COMMAND.charAt(keysHeard - 1) == ' ');
            }
            if (!entered && typed >= COMMAND.length() && now - typing >= paced(KEY_MS * COMMAND.length() + ENTER_MS)) {
                entered = true;
                sound(SoundEvents.STONE_BUTTON_CLICK_ON, 0.5F, 1.3F);
            }
        }
    }

    /** A key pressed (the space bar's lower). */
    private static void key(boolean space) {
        sound(space ? SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON : SoundEvents.WOODEN_BUTTON_CLICK_ON, 0.35F + RANDOM.nextFloat() * 0.15F,
                space ? 1.1F : 1.55F + RANDOM.nextFloat() * 0.45F);
    }

    private static int typed() {
        return typing < 0 ? 0 : (int) Math.min(COMMAND.length(), (now() - typing) / paced(KEY_MS));
    }

    private static void nextTake() {
        take++;
        if (take >= takes.size()) {
            Take another = more == null ? null : more.get();
            if (another != null) {
                takes.add(another);
            } else {
                take = takes.size() - 1;
            }
        }
    }

    @Nullable
    private static TvFeed.Shot current() {
        return take >= 0 && take < takes.size() ? takes.get(take).shot() : null;
    }

    // ---------------------------------------------------------------- her cameras

    /** Behind someone, as in third person (4 blocks back, not through walls), looking the way they look. */
    public static TvFeed.Shot behind(Entity who) {
        return named(who, pt -> {
            Vec3 eye = who.getEyePosition(pt), look = Vec3.directionFromRotation(who.getViewXRot(pt), who.getViewYRot(pt));
            return new TvFeed.View(clear(who, eye, eye.subtract(look.scale(4))), who.getViewYRot(pt), who.getViewXRot(pt), 70, null);
        });
    }

    /** From their eyes, as they see (they aren't drawn). */
    public static TvFeed.Shot eyes(Entity who) {
        return named(who, pt -> new TvFeed.View(who.getEyePosition(pt), who.getViewYRot(pt), who.getViewXRot(pt), 70, who));
    }

    /** In front of them, turned to them, as in second person (a little nearer than third). */
    public static TvFeed.Shot before(Entity who) {
        return named(who, pt -> {
            Vec3 eye = who.getEyePosition(pt), look = Vec3.directionFromRotation(who.getViewXRot(pt), who.getViewYRot(pt));
            return new TvFeed.View(clear(who, eye, eye.add(look.scale(2.2))), who.getViewYRot(pt) + 180, -who.getViewXRot(pt), 70, null);
        });
    }

    /** Off to their side, a little up, turned to them. */
    public static TvFeed.Shot aside(Entity who) {
        return toward(who, (eye, flat, right) -> eye.add(right.scale(3)).add(0, 0.4, 0), 70);
    }

    /** High over them from behind, as a security camera. */
    public static TvFeed.Shot over(Entity who) {
        return toward(who, (eye, flat, right) -> eye.subtract(flat.scale(2.5)).add(0, 4.5, 0), 70);
    }

    /** Far off behind them, aside, a little up. */
    public static TvFeed.Shot far(Entity who) {
        return toward(who, (eye, flat, right) -> eye.subtract(flat.scale(9)).add(right.scale(3)).add(0, 2.5, 0), 55);
    }

    private interface Place {
        Vec3 at(Vec3 eye, Vec3 flat, Vec3 right);
    }

    /** A camera placed about them (not through walls), turned to their middle. */
    private static TvFeed.Shot toward(Entity who, Place place, float fov) {
        return named(who, pt -> {
            Vec3 eye = who.getEyePosition(pt);
            Vec3 flat = Vec3.directionFromRotation(0, who.getViewYRot(pt)), right = new Vec3(-flat.z, 0, flat.x);
            Vec3 at = clear(who, eye, place.at(eye, flat, right));
            return looking(at, who.getPosition(pt).add(0, who.getBbHeight() * 0.6, 0), fov, null);
        });
    }

    private interface Viewing {
        TvFeed.View view(float pt);
    }

    /** A camera on someone, named after them if they are a player other than this one. */
    private static TvFeed.Shot named(Entity who, Viewing viewing) {
        Minecraft mc = Minecraft.getInstance();
        String name = who instanceof Player p && p != mc.player ? p.getGameProfile().getName() : null;
        return new TvFeed.Shot() {
            @Override
            public TvFeed.View view(float partialTick) {
                return who.isRemoved() ? null : viewing.view(partialTick);
            }

            @Override
            public String label() {
                return name;
            }
        };
    }

    /** Where a camera wanted at {@code to} looking from {@code eye} is: just before what's in between. */
    private static Vec3 clear(Entity who, Vec3 eye, Vec3 to) {
        HitResult hit = who.level().clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, who));
        if (hit.getType() == HitResult.Type.MISS) {
            return to;
        }
        Vec3 back = to.subtract(eye).normalize();
        return hit.getLocation().subtract(back.scale(0.25));
    }

    private static TvFeed.View looking(Vec3 at, Vec3 to, float fov, @Nullable Entity eyesOf) {
        Vec3 d = to.subtract(at);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        return new TvFeed.View(at, yaw, pitch, fov, eyesOf);
    }

    /**
     * Somewhere in the VAST FOREST near enough to be seen (what's there of it: its parts not there yet left out), a few
     * blocks over the ground, looking over more of it, turning slowly; null: nowhere found.
     */
    @Nullable
    public static TvFeed.Shot forest(Random r) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) {
            return null;
        }
        double reach = Math.max(24, Math.min(96, mc.options.getEffectiveRenderDistance() * 16 - 24));
        for (int tries = 0; tries < 60; tries++) {
            double angle = r.nextDouble() * Mth.TWO_PI, distance = 14 + r.nextDouble() * (reach - 14);
            double x = player.getX() + Math.cos(angle) * distance, z = player.getZ() + Math.sin(angle) * distance;
            if (!forestThere(level, x, z)) {
                continue;
            }
            double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) + 2.5 + r.nextDouble() * 4;
            // Looking towards more of it (not off its edge).
            for (int turn = 0; turn < 10; turn++) {
                float yaw = r.nextFloat() * 360;
                Vec3 ahead = Vec3.directionFromRotation(0, yaw).scale(12 + r.nextDouble() * 8);
                if (!forestThere(level, x + ahead.x, z + ahead.z)) {
                    continue;
                }
                float pitch = 10 + r.nextFloat() * 18, pan = (r.nextBoolean() ? 1 : -1) * (2 + r.nextFloat() * 3);
                Vec3 at = new Vec3(x, y, z);
                long start = Freeze.now();
                return pt -> new TvFeed.View(at, yaw + pan * (Freeze.now() - start) / 1000F, pitch, 70, null);
            }
        }
        return null;
    }

    private static boolean forestThere(Level level, double x, double z) {
        int map = Headspace.mapAt(x, z);
        return map >= 0 && ForestSegments.clientOpen(map)
                && level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
    }

    // ---------------------------------------------------------------- drawn on her house's screen

    /** Its old television's look, made once: scan lines (every other row darker), its edges darker, white. */
    private static void make() {
        if (made) {
            return;
        }
        made = true;
        NativeImage scan = new NativeImage(1, 64, false);
        for (int y = 0; y < 64; y++) {
            scan.setPixelRGBA(0, y, (y % 2 == 1 ? 80 : 0) << 24);
        }
        NativeImage edges = new NativeImage(32, 32, false);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                float dx = (x + 0.5F) / 16 - 1, dy = (y + 0.5F) / 16 - 1, d = (float) Math.sqrt(dx * dx * 0.8F + dy * dy);
                float k = Mth.clamp((d - 0.62F) / 0.5F, 0, 1);
                edges.setPixelRGBA(x, y, Math.round(k * k * 175) << 24);
            }
        }
        NativeImage white = new NativeImage(1, 1, false);
        white.setPixelRGBA(0, 0, 0xFFFFFFFF);
        var textures = Minecraft.getInstance().getTextureManager();
        textures.register(SCAN, new DynamicTexture(scan));
        textures.register(EDGES, new DynamicTexture(edges));
        textures.register(WHITE, new DynamicTexture(white));
    }

    /**
     * Drawn over her house's screen (x0..x1 across, y0..y1 up: the house's pixels, at {@code z}), {@code tick} the house's
     * ticks: static, or the camera's picture as an old television shows it, the chat over it.
     */
    static void draw(PoseStack pose, MultiBufferSource buffers, float x0, float y0, float x1, float y1, float z, float alpha, float tick) {
        if (mode == Mode.OFF) {
            return;
        }
        make();
        int t = Mth.floor(tick);
        if (mode == Mode.STATIC || !TvFeed.works()) {
            int frame = Math.floorMod(t * 7 + (t >> 1) * 3, STATIC_FRAMES);
            TvHouseRenderer.quad(buffers.getBuffer(RenderType.entityTranslucent(STATIC)), pose, x0, y0, x1, y1, z, 0, frame / (float) STATIC_FRAMES,
                    1, (frame + 1) / (float) STATIC_FRAMES, alpha, 0xFFFFFF);
            return;
        }
        // The picture: its rows a little torn aside now and then (its tracking), a little greener and dimmer than it was.
        Random r = new Random(t * 31L + (long) (tick * 0.5F));
        boolean torn = r.nextInt(9) == 0;
        int strips = 8;
        VertexConsumer picture = buffers.getBuffer(RenderType.entitySolid(TvFeed.TEXTURE));
        float h = (y1 - y0) / strips;
        for (int s = 0; s < strips; s++) {
            float sy0 = y0 + s * h, shift = torn && r.nextInt(3) == 0 ? (r.nextFloat() - 0.5F) * (x1 - x0) * 0.06F : 0;
            float v0 = s / (float) strips, v1 = (s + 1) / (float) strips;
            // (Its texture upside down, as pictures drawn into are.)
            TvHouseRenderer.quad(picture, pose, x0, sy0, x1, sy0 + h, z, -shift / (x1 - x0), v1, 1 - shift / (x1 - x0), v0, 1, 0xE6F2DC);
        }
        // Its colours apart: red one way, blue the other (the picture moved on the screen, not past its edges).
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(TvFeed.TEXTURE));
        float apart = 0.006F + (torn ? 0.012F : 0);
        TvHouseRenderer.quad(glow, pose, x0, y0, x1, y1, z + 0.006F, -apart, 1, 1 - apart, 0, 1, 0x3A0A0A);
        TvHouseRenderer.quad(glow, pose, x0, y0, x1, y1, z + 0.006F, apart, 1, 1 + apart, 0, 1, 0x0A0A3A);
        // Specks, its scan lines, a band of light rolling down it, its edges darker.
        int frame = Math.floorMod(t * 7 + (t >> 1) * 3, STATIC_FRAMES);
        TvHouseRenderer.quad(buffers.getBuffer(RenderType.entityTranslucent(STATIC)), pose, x0, y0, x1, y1, z + 0.012F, 0, frame / (float) STATIC_FRAMES,
                1, (frame + 1) / (float) STATIC_FRAMES, alpha * 0.13F, 0xFFFFFF);
        TvHouseRenderer.quad(buffers.getBuffer(RenderType.entityTranslucent(SCAN)), pose, x0, y0, x1, y1, z + 0.018F, 0, 0, 1, 1, alpha, 0xFFFFFF);
        float roll = (tick / 70F) % 1, band = (y1 - y0) * 0.16F, top = y1 - roll * (y1 - y0 + band);
        TvHouseRenderer.quad(buffers.getBuffer(RenderType.entityTranslucent(WHITE)), pose, x0, Math.max(y0, top - band), x1, Math.min(y1, top), z + 0.024F,
                0, 0, 1, 1, alpha * 0.07F, 0xFFFFFF);
        TvHouseRenderer.quad(buffers.getBuffer(RenderType.entityTranslucent(EDGES)), pose, x0, y0, x1, y1, z + 0.03F, 0, 0, 1, 1, alpha, 0xFFFFFF);
        // Whose camera it is (another player's), as a television names what it shows.
        TvFeed.Shot shot = current();
        String label = shot == null ? null : shot.label();
        // (The game's font about as big on it as a game's chat on a screen.)
        float k = (x1 - x0 - 2) / 280;
        if (label != null && typing < 0) {
            text(pose, buffers, List.of(Component.literal(label).getVisualOrderText()), x0 + 1, y1 - 1, z + 0.036F, k, x1 - x0 - 2, true);
        }
        if (typing >= 0) {
            chat(pose, buffers, x0 + 1, y0 + 1, x1 - 1, z + 0.036F, k, t);
        }
    }

    /**
     * The game's chat over the picture (its bottom at y0): typing, the line typed in its box with its cursor; sent, the
     * error anyone gets without the permissions for it (as the game words it: in the player's language).
     */
    private static void chat(PoseStack pose, MultiBufferSource buffers, float x0, float y0, float x1, float z, float k, int tick) {
        Font font = Minecraft.getInstance().font;
        int wide = Math.round((x1 - x0) / k);
        if (!entered) {
            String typed = COMMAND.substring(0, typed()) + (tick / 6 % 2 == 0 ? "_" : "");
            List<FormattedCharSequence> line = List.of(Component.literal(typed).getVisualOrderText());
            text(pose, buffers, line, x0, y0 + 12 * k, z, k, x1 - x0, true);
            return;
        }
        // (Commands.finishParsing: the dispatcher's own words, then where in the command it went wrong.)
        String command = COMMAND.substring(1);
        MutableComponent where = Component.empty().withStyle(ChatFormatting.GRAY)
                .append(Component.literal(command).withStyle(ChatFormatting.RED, ChatFormatting.UNDERLINE))
                .append(Component.translatable("command.context.here").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(Component.translatable("command.unknown.command").withStyle(ChatFormatting.RED), wide));
        lines.addAll(font.split(where, wide));
        text(pose, buffers, lines, x0, y0 + 10 * k * lines.size() + 2 * k, z, k, x1 - x0, true);
    }

    /**
     * Lines of text (the game's font, {@code k} of the house's pixels each of its own) from (x, top) down, each over a band
     * of shade as wide as {@code wide} (as the chat's).
     */
    private static void text(PoseStack pose, MultiBufferSource buffers, List<FormattedCharSequence> lines, float x, float top, float z, float k,
                             float wide, boolean shade) {
        Font font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(x, top, z);
        pose.scale(k, -k, k);
        Matrix4f m = pose.last().pose();
        if (shade) {
            VertexConsumer back = buffers.getBuffer(RenderType.textBackground());
            float w = wide / k, h = lines.size() * 10 + 1;
            back.addVertex(m, -1, -1, -0.01F).setColor(0x80000000).setLight(LightTexture.FULL_BRIGHT);
            back.addVertex(m, -1, h, -0.01F).setColor(0x80000000).setLight(LightTexture.FULL_BRIGHT);
            back.addVertex(m, w, h, -0.01F).setColor(0x80000000).setLight(LightTexture.FULL_BRIGHT);
            back.addVertex(m, w, -1, -0.01F).setColor(0x80000000).setLight(LightTexture.FULL_BRIGHT);
        }
        for (int i = 0; i < lines.size(); i++) {
            font.drawInBatch(lines.get(i), 0, i * 10, 0xFFFFFFFF, false, m, buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }
}
