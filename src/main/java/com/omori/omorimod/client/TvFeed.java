package com.omori.omorimod.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.mixin.client.CameraAccessor;
import com.omori.omorimod.mixin.client.LevelRendererAccessor;
import com.omori.omorimod.mixin.client.MinecraftAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What one of TV GIRL's monitors sees (TvGirlMonitors: on her house's screen while her monitors are on): the level drawn a
 * second time, small, from a camera of its own (a {@link Shot}: behind a player, in front of it, from its eyes, high over
 * it, somewhere in the VAST FOREST), into a picture of its own drawn on her screen (TEXTURE).
 * <p>
 * Drawn before the frame is (RenderFrameEvent.Pre), every other frame: the game's own picture swapped for its own, the
 * game's camera set where this one is (whatever turns to the camera turns to it), a frustum of its own kept so the
 * sections the player sees aren't worked out again for it (it draws those of them in its own view, near first), Fabulous's
 * targets set aside (drawn as Fancy); all put back as it was after. Its picture is two, one drawn while the other shows
 * (its own screen in what it sees showing the last one).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class TvFeed {

    /** Its picture, as a texture (the last one drawn). */
    public static final ResourceLocation TEXTURE = OmoriSprites.rl("dynamic/tv_feed");
    /** How big its picture is (pixels: her house's screen's proportions, 3:2); how far it sees (blocks); every how many frames. */
    public static final int WIDTH = 336, HEIGHT = 224;
    private static final double FAR = 112;
    private static final int EVERY = 2;

    /** Where a camera is, the way it looks (degrees), how wide (vertical, degrees); whose eyes (not drawn) or none. */
    public record View(Vec3 at, float yaw, float pitch, float fov, @Nullable Entity eyesOf) {
    }

    /** A camera: where it is now ({@code partialTick} into the tick); a name to show over it, or null. */
    public interface Shot {
        @Nullable
        View view(float partialTick);

        @Nullable
        default String label() {
            return null;
        }
    }

    /** What it shows now (null: nothing, not drawn). */
    @Nullable
    private static Shot shot;
    @Nullable
    private static TextureTarget front, back;
    private static boolean registered, broken, drawing;
    private static long frames, drawn;

    private TvFeed() {
    }

    /** It shows that (null: nothing). */
    public static void show(@Nullable Shot what) {
        if (what != null) {
            targets();
        }
        shot = what;
    }

    @Nullable
    public static Shot shot() {
        return shot;
    }

    /** Whether the level is being drawn for it now (not for the player). */
    public static boolean drawing() {
        return drawing;
    }

    /** Whether it can be drawn (not given up on: it failed once). */
    public static boolean works() {
        return !broken;
    }

    /** For tests: how many of its pictures have been drawn. */
    public static long drawnForTests() {
        return drawn;
    }

    /** Its texture there (TEXTURE): the picture last drawn (none yet: an empty one). */
    private static final class Picture extends AbstractTexture {
        @Override
        public void load(ResourceManager manager) {
        }

        @Override
        public int getId() {
            return front != null ? front.getColorTextureId() : super.getId();
        }
    }

    /** Its pictures made, its texture known (not while anything is being drawn: they are bound making them). */
    private static void targets() {
        if (front == null) {
            front = new TextureTarget(WIDTH, HEIGHT, true, Minecraft.ON_OSX);
            back = new TextureTarget(WIDTH, HEIGHT, true, Minecraft.ON_OSX);
            front.setClearColor(0, 0, 0, 1);
            back.setClearColor(0, 0, 0, 1);
            front.clear(Minecraft.ON_OSX);
            back.clear(Minecraft.ON_OSX);
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
        if (!registered) {
            registered = true;
            Minecraft.getInstance().getTextureManager().register(TEXTURE, new Picture());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (shot == null || broken || mc.level == null || mc.player == null || mc.isPaused() || frames++ % EVERY != 0) {
            return;
        }
        View view = shot.view(event.getPartialTick().getGameTimeDeltaPartialTick(true));
        if (view == null) {
            return;
        }
        try {
            draw(mc, view, event.getPartialTick());
            drawn++;
        } catch (Throwable t) {
            // (Not to be drawn this way here: its picture stays as it was, her screen shows static. The game's view as it is
            // between frames again, whatever was left pushed.)
            broken = true;
            RenderSystem.getModelViewStack().clear();
            RenderSystem.applyModelViewMatrix();
            LogUtils.getLogger().warn("TV GIRL's monitors: the level couldn't be drawn from their cameras", t);
        }
    }

    /** The level drawn from there into the picture not showing; that one showing after. */
    private static void draw(Minecraft mc, View view, DeltaTracker delta) {
        targets();
        LevelRenderer levels = mc.levelRenderer;
        LevelRendererAccessor at = (LevelRendererAccessor) levels;
        ViewArea area = at.omori$viewArea();
        if (area == null || back == null) {
            return;
        }
        RenderTarget main = mc.getMainRenderTarget();
        Camera camera = mc.gameRenderer.getMainCamera();
        CameraAccessor cam = (CameraAccessor) camera;
        // As it all is (put back after).
        Vec3 wasAt = camera.getPosition();
        float wasYaw = camera.getYRot(), wasPitch = camera.getXRot(), wasRoll = camera.getRoll();
        Entity wasEntity = camera.getEntity();
        boolean wasDetached = camera.isDetached(), panoramic = mc.gameRenderer.isPanoramicMode();
        Frustum wasCaptured = at.omori$capturedFrustum();
        Vector3d wasFrustumAt = new Vector3d(at.omori$frustumPos());
        double camX = at.omori$prevCamX(), camY = at.omori$prevCamY(), camZ = at.omori$prevCamZ();
        double sortX = at.omori$xTransparentOld(), sortY = at.omori$yTransparentOld(), sortZ = at.omori$zTransparentOld();
        List<SectionRenderDispatcher.RenderSection> wasVisible = new ArrayList<>(at.omori$visibleSections());
        PostChain chain = at.omori$transparencyChain();
        RenderTarget translucent = at.omori$translucentTarget(), items = at.omori$itemEntityTarget(), particles = at.omori$particlesTarget(),
                weather = at.omori$weatherTarget(), clouds = at.omori$cloudsTarget();
        RenderSystem.backupProjectionMatrix();
        drawing = true;
        HeadspaceAnchorRenderer.forgetViewer();
        try {
            ((MinecraftAccessor) mc).omori$setMainRenderTarget(back);
            back.bindWrite(true);
            // The game's camera there, looking that way (whoever's eyes it is in: they aren't drawn; the player is, if they
            // aren't the one).
            Entity eyes = view.eyesOf();
            cam.omori$setEntity(eyes != null ? eyes : mc.player);
            cam.omori$setDetached(eyes == null);
            cam.omori$setRotation(view.yaw(), view.pitch(), 0);
            cam.omori$setPosition(view.at());
            Matrix4f projection = new Matrix4f().perspective(view.fov() * Mth.DEG_TO_RAD, WIDTH / (float) HEIGHT, 0.05F,
                    Math.max(32, mc.gameRenderer.getDepthFar()));
            RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
            Matrix4f look = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
            Vec3 p = view.at();
            Frustum frustum = new Frustum(look, projection);
            frustum.prepare(p.x, p.y, p.z);
            at.omori$setCapturedFrustum(frustum);
            at.omori$frustumPos().set(p.x, p.y, p.z);
            // (Where the camera is, as far as working out the sections seen and sorting see-through ones go: there already,
            // so they aren't, for it.)
            at.omori$setPrevCamX(Math.floor(p.x / 8));
            at.omori$setPrevCamY(Math.floor(p.y / 8));
            at.omori$setPrevCamZ(Math.floor(p.z / 8));
            at.omori$setXTransparentOld(p.x);
            at.omori$setYTransparentOld(p.y);
            at.omori$setZTransparentOld(p.z);
            List<SectionRenderDispatcher.RenderSection> visible = at.omori$visibleSections();
            visible.clear();
            visible.addAll(seen(area, frustum, p));
            if (chain != null) {
                at.omori$setTransparencyChain(null);
                at.omori$setTranslucentTarget(null);
                at.omori$setItemEntityTarget(null);
                at.omori$setParticlesTarget(null);
                at.omori$setWeatherTarget(null);
                at.omori$setCloudsTarget(null);
            }
            // (No outlines, no Fabulous shaders: as for a panorama.)
            mc.gameRenderer.setPanoramicMode(true);
            levels.renderLevel(delta, false, camera, mc.gameRenderer, mc.gameRenderer.lightTexture(), look, projection);
        } finally {
            drawing = false;
            mc.gameRenderer.setPanoramicMode(panoramic);
            if (chain != null) {
                at.omori$setTransparencyChain(chain);
                at.omori$setTranslucentTarget(translucent);
                at.omori$setItemEntityTarget(items);
                at.omori$setParticlesTarget(particles);
                at.omori$setWeatherTarget(weather);
                at.omori$setCloudsTarget(clouds);
            }
            List<SectionRenderDispatcher.RenderSection> visible = at.omori$visibleSections();
            visible.clear();
            visible.addAll(wasVisible);
            at.omori$setCapturedFrustum(wasCaptured);
            at.omori$frustumPos().set(wasFrustumAt);
            at.omori$setPrevCamX(camX);
            at.omori$setPrevCamY(camY);
            at.omori$setPrevCamZ(camZ);
            at.omori$setXTransparentOld(sortX);
            at.omori$setYTransparentOld(sortY);
            at.omori$setZTransparentOld(sortZ);
            cam.omori$setEntity(wasEntity);
            cam.omori$setDetached(wasDetached);
            cam.omori$setRotation(wasYaw, wasPitch, wasRoll);
            cam.omori$setPosition(wasAt);
            RenderSystem.restoreProjectionMatrix();
            ((MinecraftAccessor) mc).omori$setMainRenderTarget(main);
            main.bindWrite(true);
            HeadspaceAnchorRenderer.forgetViewer();
        }
        TextureTarget done = back;
        back = front;
        front = done;
    }

    /** The sections near enough in that frustum, nearest first (as the game's own are drawn). */
    private static List<SectionRenderDispatcher.RenderSection> seen(ViewArea area, Frustum frustum, Vec3 from) {
        List<SectionRenderDispatcher.RenderSection> seen = new ArrayList<>();
        for (SectionRenderDispatcher.RenderSection section : area.sections) {
            AABB box = section.getBoundingBox();
            if (box.getCenter().distanceToSqr(from) < (FAR + 14) * (FAR + 14) && frustum.isVisible(box)) {
                seen.add(section);
            }
        }
        seen.sort(Comparator.comparingDouble(s -> s.getBoundingBox().getCenter().distanceToSqr(from)));
        return seen;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        shot = null;
        broken = false;
    }
}
