package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.skill.Skill;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * VERTIGO, CRIPPLE and SUFFOCATE, as OMORI's CommonEvents 955-957 show them: the screen darkens while a picture of the
 * fear (hands, spider legs, hair) shrinks in from twice its size and fades in over 1 s, stays, then grows back out
 * and fades away (2.33 s in all). On the screens of the caster and of struck players; over each struck foe for
 * everyone else. (OMORI also waves the picture with a displacement filter; not done here.)
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearEffects {

    private static final long IN_MS = 1000, OUT_START_MS = 1667, END_MS = 2333;
    /** OMORI's dark_overlay at opacity 155 / 255. */
    private static final float OVERLAY_ALPHA = 155 / 255F;
    private static final float SCALE_FROM = 2.0F, SCALE_TO = 0.65F;
    /** The pictures are 1024 px on OMORI's 640 x 480 screen (here, textures halved to 512). */
    private static final int PICTURE_PX = 1024, TEXTURE_PX = 512;
    /** Over a foe: picture width per block of its height, at its smallest. */
    private static final float WORLD_SIZE = 2.5F;
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("fear_effect");

    private record Playing(Skill skill, int casterId, int targetId, long start) {
    }

    /** Only touched on the client main thread. */
    private static final List<Playing> ACTIVE = new ArrayList<>();

    private FearEffects() {
    }

    public static boolean handles(Skill skill) {
        return skill == Skill.VERTIGO || skill == Skill.CRIPPLE || skill == Skill.SUFFOCATE;
    }

    static void start(Skill skill, int casterId, int targetId) {
        ACTIVE.add(new Playing(skill, casterId, targetId, Util.getMillis()));
    }

    /** For tests: whether the local player's screen shows a fear picture now. */
    public static boolean onScreen() {
        return screenEffect(Util.getMillis()) != null;
    }

    private static ResourceLocation texture(Skill skill) {
        return OmoriSprites.rl(switch (skill) {
            case CRIPPLE -> "textures/effect/fear_spiders.png";
            case SUFFOCATE -> "textures/effect/fear_hair.png";
            default -> "textures/effect/fear_hands.png";
        });
    }

    /** How far in (0..1): 0 = not shown / huge and clear, 1 = smallest and fully shown. */
    private static float progress(long elapsed) {
        if (elapsed < 0 || elapsed >= END_MS) {
            return 0;
        }
        if (elapsed < IN_MS) {
            return (float) elapsed / IN_MS;
        }
        if (elapsed < OUT_START_MS) {
            return 1;
        }
        return 1 - (float) (elapsed - OUT_START_MS) / (END_MS - OUT_START_MS);
    }

    private static float scale(float progress) {
        return Mth.lerp(progress, SCALE_FROM, SCALE_TO);
    }

    /** The picture's centre height on OMORI's 480 px screen: hands and spiders move down a little, the hair doesn't. */
    private static float centerY(Skill skill, float progress) {
        return skill == Skill.SUFFOCATE ? 150 : Mth.lerp(progress, 150, 180);
    }

    /** The effect the local player sees on its own screen: it cast it or was struck by it (one at a time). */
    private static Playing screenEffect(long now) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return null;
        }
        int self = mc.player.getId();
        for (Playing playing : ACTIVE) {
            long elapsed = now - playing.start;
            if (elapsed >= 0 && elapsed < END_MS && (playing.casterId == self || playing.targetId == self)) {
                return playing;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, FearEffects::renderOnScreen);
    }

    private static void renderOnScreen(GuiGraphics graphics, DeltaTracker deltaTracker) {
        long now = Util.getMillis();
        Playing playing = screenEffect(now);
        if (playing == null || Minecraft.getInstance().options.hideGui) {
            return;
        }
        float progress = progress(now - playing.start);
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        int overlay = Math.round(OVERLAY_ALPHA * progress * 255);
        graphics.fill(0, 0, width, height, overlay << 24);
        // OMORI's screen is 640 x 480: scaled to cover this one (wider screens: by the width), like OMORI's own screen.
        float unit = Math.max(width / 640F, height / 480F);
        int size = Math.round(PICTURE_PX * scale(progress) * unit);
        int centerX = width / 2, centerY = Math.round(centerY(playing.skill, progress) * unit);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, progress);
        graphics.blit(texture(playing.skill), centerX - size / 2, centerY - size / 2, size, size, 0, 0,
                TEXTURE_PX, TEXTURE_PX, TEXTURE_PX, TEXTURE_PX);
        graphics.setColor(1, 1, 1, 1);
    }

    /** Over each struck foe (not over the local player itself, who sees it on its screen). */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && entity.getId() == mc.player.getId()) {
            return;
        }
        long now = Util.getMillis();
        for (Playing playing : ACTIVE) {
            float progress = progress(now - playing.start);
            if (playing.targetId != entity.getId() || progress <= 0) {
                continue;
            }
            // (Over most: by its hitbox. Over ABBI: in front of what of her was before one's eyes as it began.)
            DrawnOver.Spot spot = DrawnOver.of(entity, event.getPartialTick());
            Vec3 anchor = spot.from().add(0, spot.tall() / 2, 0);
            Vec3 toCamera = mc.gameRenderer.getMainCamera().getPosition()
                    .subtract(entity.getPosition(event.getPartialTick()).add(anchor));
            // (Out of STRANGER's vines while it is wrapped in them, and as big to the eyes as ever.)
            double far = toCamera.length(), out = DrawnOver.before(entity, 0, far);
            float width = Math.max(1, spot.tall()) * WORLD_SIZE * scale(progress) / SCALE_TO * DrawnOver.shrink(0, out, far);
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            Vec3 past = toCamera.normalize().scale(out);
            pose.translate(anchor.x + past.x, anchor.y + past.y, anchor.z + past.z);
            // Upright, turned towards the camera.
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
            Matrix4f matrix = pose.last().pose();
            VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(texture(playing.skill)));
            float half = width / 2;
            // A soft circle opening from the middle rather than a hard-edged square.
            RoundSprite.draw(consumer, matrix, -half, half, -half, half, 0, 1, progress,
                    RoundSprite.reveal(now - playing.start, END_MS), SpriteSink.FULL_BRIGHT);
            pose.popPose();
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        ACTIVE.removeIf(playing -> now - playing.start >= END_MS);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }
}
