package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.HappyFollowUps;
import com.omori.omorimod.network.UseFollowUpPayload;
import com.omori.omorimod.network.UseSkillPayload;
import com.omori.omorimod.network.UseToyPayload;
import com.omori.omorimod.item.ToyItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.toy.Toy;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Picking the target of the skill chosen on the wheel. The living entity closest to the middle of the view (within
 * {@link SkillUtil#RANGE} blocks and in sight) gets OMORI's red hand bobbing over its head; left click casts on it,
 * right click casts on yourself (only for skills where that makes sense), Esc goes back to the wheel. For HACK AWAY
 * every living entity on screen gets a hand, and a left click hits them at random. Attacking and
 * using items are blocked meanwhile, so the clicks only pick targets.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SkillTargeting {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("skill_targeting");
    private static final String KEY = "menu." + OmoriMod.MOD_ID + ".skills.";
    /** Entities farther than this from the middle of the view can't be picked (degrees). */
    private static final double MAX_ANGLE = 35;
    /** HACK AWAY: everything within this angle of the middle of the view counts as on screen (degrees). */
    private static final double ON_SCREEN_ANGLE = 50;

    /** combat.png "SELECTION HANDS": the hand pointing down. */
    private static final int HAND_U = 637, HAND_V = 665, HAND_W = 15, HAND_H = 29;
    /** Hand size over the target (blocks per sprite pixel), gap over the head, bob height and period. */
    private static final float HAND_SCALE = 1 / 48F, HAND_GAP = 0.75F, BOB = 0.12F;
    private static final long BOB_PERIOD_MS = 700;

    /** textures/gui/mouse.png: two 11x15 mice, left button lit then right button lit, 1 pixel apart. */
    private static final ResourceLocation MOUSE = OmoriSprites.rl("textures/gui/mouse.png");
    private static final int MOUSE_W = 11, MOUSE_H = 15, MOUSE_TEX_W = 23;
    /** The hint box: scale and distance below the crosshair (GUI units). */
    private static final float HINTS_SCALE = 0.7F, HINTS_GAP = 14;

    @Nullable
    private static Skill skill;
    /** Or the TOY being used (never both), and whether it comes from the POCKET rather than the hand. */
    @Nullable
    private static Toy toy;
    private static boolean toyFromPocket;
    /**
     * Or the follow-up that is done to someone picked (TRICKSHOT: one {@link HappyFollowUps#TRICKSHOT_NEAREST} to
     * {@link HappyFollowUps#TRICKSHOT_FURTHEST} blocks away, in sight).
     */
    @Nullable
    private static FollowUp followUp;
    /** The target (the entity nearest to the middle of the view), or for HACK AWAY every foe on screen. */
    private static List<LivingEntity> targets = List.of();

    static {
        ToyItem.clientUse = SkillTargeting::useToy;
    }

    private SkillTargeting() {
    }

    public static void start(Skill chosen) {
        skill = chosen;
        toy = null;
        followUp = null;
        targets = List.of();
    }

    /** Picking whom a follow-up is done to (TRICKSHOT), as a skill's target is picked. */
    public static void start(FollowUp chosen) {
        skill = null;
        toy = null;
        followUp = chosen;
        targets = List.of();
    }

    /** Starts using a TOY: picking its target like a skill's, or, for the toys that go to every friend, using it now. */
    public static void useToy(Toy chosen, boolean fromPocket) {
        // 5 s between toys (the JAMS: between snacks); the server says why.
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && PocketUtil.onCooldown(player, chosen.pocketItem().category())) {
            SkillWheelScreen.play(ModSounds.MENU_BUZZER.value());
            return;
        }
        if (chosen.target() == Toy.Target.FRIENDS) {
            PacketDistributor.sendToServer(new UseToyPayload(chosen.id(), fromPocket, List.of()));
            SkillWheelScreen.play(ModSounds.MENU_SELECT.value());
            return;
        }
        Minecraft.getInstance().setScreen(null);
        skill = null;
        followUp = null;
        toy = chosen;
        toyFromPocket = fromPocket;
        targets = List.of();
    }

    public static boolean active() {
        return skill != null || toy != null || followUp != null;
    }

    /** Hits several foes at once: HACK AWAY, FINAL STRIKE..., JACKS, DYNAMITE. */
    private static boolean multiTarget() {
        return skill != null ? skill.multiTarget() : toy != null && toy.target() == Toy.Target.ALL_FOES;
    }

    /** Whether a right click picks the user itself. */
    private static boolean canTargetSelf() {
        return skill != null ? skill.targetsSelf() : toy != null && toy.target() == Toy.Target.ANYONE;
    }

    @Nullable
    public static LivingEntity target() {
        return targets.isEmpty() ? null : targets.get(0);
    }

    /** For tests. */
    public static void stopForTests() {
        stop();
    }

    public static List<LivingEntity> targets() {
        return targets;
    }

    private static void stop() {
        skill = null;
        toy = null;
        followUp = null;
        targets = List.of();
    }

    /** Back to the wheel to choose another skill. */
    public static void back() {
        stop();
        SkillWheelScreen.play(ModSounds.MENU_CANCEL.value());
        Minecraft.getInstance().setScreen(new SkillWheelScreen());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!active()) {
            return;
        }
        if (player == null || !player.isAlive() || !ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            stop();
            return;
        }
        // A reviving snack: only "Mari?" when she is TOAST; anything else: anyone but her.
        boolean toast = toy != null && toy.target() == Toy.Target.TOAST;
        // (TRICKSHOT: someone a way off, not right by.)
        double nearest = followUp == null ? 0 : HappyFollowUps.TRICKSHOT_NEAREST, furthest = followUp == null ? SkillUtil.RANGE : HappyFollowUps.TRICKSHOT_FURTHEST;
        targets = findTargets(player, multiTarget(), e -> toast == (e instanceof com.omori.omorimod.headspace.MariEntity m && m.isToast())
                && (toast || !(e instanceof com.omori.omorimod.headspace.MariEntity)), nearest, furthest);
    }

    /**
     * Living entities in range (from {@code nearest} to {@code furthest} blocks away) and in sight: the one nearest to the
     * middle of the view, or with {@code all} every one on screen (nearest first).
     */
    private static List<LivingEntity> findTargets(LocalPlayer player, boolean all, java.util.function.Predicate<LivingEntity> allowed, double nearest,
                                                  double furthest) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1);
        double minCos = Math.cos(Math.toRadians(all ? ON_SCREEN_ANGLE : MAX_ANGLE));
        List<LivingEntity> found = new ArrayList<>();
        LivingEntity best = null;
        double bestCos = minCos;
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().inflate(furthest))) {
            if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isSpectator()
                    || living.isInvisibleTo(player) || !allowed.test(living)) {
                continue;
            }
            // (Its middle; ABBI, lying across her lair: whatever of her is before one's eyes. Seen: as the server will see it.)
            Vec3 toEntity = SkillUtil.aimedAt(living, eye, look).subtract(eye);
            double distance = toEntity.length();
            if (distance > furthest || distance < 1e-4 || living.distanceTo(player) < nearest) {
                continue;
            }
            double cos = toEntity.scale(1 / distance).dot(look);
            if (cos > (all ? minCos : bestCos) && SkillUtil.sees(player, living)) {
                found.add(living);
                bestCos = cos;
                best = living;
            }
        }
        if (!all) {
            return best == null ? List.of() : List.of(best);
        }
        found.sort(Comparator.comparingDouble(player::distanceToSqr));
        List<LivingEntity> reached = com.omori.omorimod.crawler.KingCrawler.atOnce(found);
        return List.copyOf(reached.subList(0, Math.min(reached.size(), SkillUtil.MAX_TARGETS)));
    }

    /** While targeting, the attack and use buttons pick the target instead. */
    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active() || !(event.isAttack() || event.isUseItem())) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        LocalPlayer player = Minecraft.getInstance().player;
        List<LivingEntity> chosen = event.isAttack() ? targets
                : canTargetSelf() && player != null ? List.of(player) : List.of();
        if (chosen.isEmpty()) {
            SkillWheelScreen.play(ModSounds.MENU_BUZZER.value());
            return;
        }
        List<Integer> ids = chosen.stream().map(Entity::getId).toList();
        PacketDistributor.sendToServer(followUp != null ? new UseFollowUpPayload(followUp.ordinal(), ids.get(0))
                : skill != null ? new UseSkillPayload(skill.id(), ids) : new UseToyPayload(toy.id(), toyFromPocket, ids));
        SkillWheelScreen.play(ModSounds.MENU_SELECT.value());
        stop();
    }

    /**
     * Esc while targeting: a skill goes back to the wheel instead of the pause menu; a toy is just put away. (In single
     * player the game pauses every sound right after asking for its pause menu, the music too, and only plays them again
     * when a menu closes: no pause menu, so they are played again at once, next frame.)
     */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (active() && event.getNewScreen() instanceof PauseScreen) {
            boolean wasSkill = skill != null || followUp != null;
            stop();
            SkillWheelScreen.play(ModSounds.MENU_CANCEL.value());
            if (wasSkill) {
                event.setNewScreen(new SkillWheelScreen());
            } else {
                event.setCanceled(true);
            }
            Minecraft mc = Minecraft.getInstance();
            mc.tell(() -> {
                if (!Freeze.on()) {
                    mc.getSoundManager().resume();
                }
            });
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }

    // ---------------------------------------------------------------- the hand over the target

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!active() || !targets.contains(entity)) {
            return;
        }
        // (One a long way off, a follow-up's: its hand as much bigger, to be seen from here.)
        Minecraft game = Minecraft.getInstance();
        float far = followUp == null || game.player == null ? 1 : Math.max(1, entity.distanceTo(game.player) / 9F);
        float bob = (Mth.sin((Util.getMillis() % BOB_PERIOD_MS) / (float) BOB_PERIOD_MS * Mth.TWO_PI) + 1) / 2 * BOB * far;
        float width = HAND_W * HAND_SCALE * far, height = HAND_H * HAND_SCALE * far;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // (Over ABBI: over what of her is before one's eyes now.)
        DrawnOver.Spot spot = DrawnOver.of(entity, event.getPartialTick(), true);
        // (Over a TOAST "Mari?": over the toast, not where her head would be.)
        float top = entity instanceof com.omori.omorimod.headspace.MariEntity mari && mari.isToast() ? 1.45F : spot.top();
        pose.translate(spot.from().x, spot.from().y + top + HAND_GAP * far + bob, spot.from().z);
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(event.getPartialTick()).add(spot.from()));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        // A bit towards the camera so the entity's own overlays don't cover it.
        pose.translate(0, 0, spot.wide() * 0.6F);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(OmoriSprites.COMBAT));
        float u0 = HAND_U / (float) OmoriSprites.COMBAT_W, u1 = (HAND_U + HAND_W) / (float) OmoriSprites.COMBAT_W;
        float v0 = HAND_V / (float) OmoriSprites.COMBAT_H, v1 = (HAND_V + HAND_H) / (float) OmoriSprites.COMBAT_H;
        int light = SpriteSink.FULL_BRIGHT;
        consumer.addVertex(matrix, -width / 2, height, 0).setColor(0xFFFFFFFF).setUv(u0, v0).setLight(light);
        consumer.addVertex(matrix, -width / 2, 0, 0).setColor(0xFFFFFFFF).setUv(u0, v1).setLight(light);
        consumer.addVertex(matrix, width / 2, 0, 0).setColor(0xFFFFFFFF).setUv(u1, v1).setLight(light);
        consumer.addVertex(matrix, width / 2, height, 0).setColor(0xFFFFFFFF).setUv(u1, v0).setLight(light);
        pose.popPose();
    }

    // ---------------------------------------------------------------- the hints

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, LAYER_ID, SkillTargeting::renderHints);
    }

    /** Under the crosshair: the skill, then "[left mouse] Left click to target", "[right mouse] ... self", "Esc". */
    private static void renderHints(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.options.hideGui) {
            return;
        }
        Component title = SkillWheelScreen.text(followUp != null
                ? Component.translatable(KEY + "following", followUp.displayName(), followUp.energy(mc.player))
                : skill != null ? Component.translatable(KEY + "casting", skill.displayName(), SkillWheelScreen.cost(skill))
                : Component.translatable(KEY + "using", toy.pocketItem().displayName()));
        String leftKey = targets.isEmpty() ? (followUp != null ? "no_target_far" : "no_target")
                : followUp != null ? "target"
                : skill == null ? (multiTarget() ? "target_all" : "target")
                : skill.hitsAll() ? "target_all" : skill.multiTarget() ? "target_random" : "target";
        Component left = SkillWheelScreen.text(Component.translatable(KEY + leftKey));
        Component right = canTargetSelf() ? SkillWheelScreen.text(Component.translatable(KEY + "target_self")) : null;
        Component back = SkillWheelScreen.text(Component.translatable(KEY + "back"));

        int lineH = 16, iconSpace = MOUSE_W + 6;
        int lines = right == null ? 3 : 4;
        int textW = Math.max(mc.font.width(title), Math.max(mc.font.width(left) + iconSpace,
                Math.max(right == null ? 0 : mc.font.width(right) + iconSpace, mc.font.width(back))));
        int w = textW + 16, h = lines * lineH + 6;

        // A bit smaller than the HUD text, centered just under the crosshair, clear of the bars above the hotbar.
        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() / 2F, graphics.guiHeight() / 2F + HINTS_GAP, 0);
        graphics.pose().scale(HINTS_SCALE, HINTS_SCALE, 1);
        int x = -w / 2;
        SkillWheelScreen.box(graphics, x, 0, w, h);
        int lineY = 5;
        SkillWheelScreen.centered(graphics, title, 0, lineY, 0xFFFFFFFF);
        lineY += lineH;
        drawHint(graphics, x + 8, lineY, 0, left, !targets.isEmpty() ? 0xFFFFFFFF : 0xFF6F6F6F);
        lineY += lineH;
        if (right != null) {
            drawHint(graphics, x + 8, lineY, 1, right, 0xFFFFFFFF);
            lineY += lineH;
        }
        SkillWheelScreen.centered(graphics, back, 0, lineY, 0xFF9A9A9A);
        graphics.pose().popPose();
    }

    private static void drawHint(GuiGraphics graphics, int x, int y, int button, Component text, int color) {
        RenderSystem.enableBlend();
        graphics.blit(MOUSE, x, y - 3, button * (MOUSE_W + 1), 0, MOUSE_W, MOUSE_H, MOUSE_TEX_W, MOUSE_H);
        graphics.drawString(Minecraft.getInstance().font, text, x + MOUSE_W + 6, y, color, false);
    }
}
