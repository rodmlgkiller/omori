package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.InvulnerablePayload;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.stats.InvulnerableSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.function.Predicate;

/**
 * Drawn over other living entities, as a camera-facing billboard just above the head (below
 * the name tag): the entity's damage props (for every player) and an OMORI heart bar: over everyone for omori players,
 * over omori players for everyone. Its props begin right over its bar; or, where something else is drawn over its head
 * for whoever looks (OBSERVE's eye, its effects' marks), over that.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class EntityOverlays {

    /** World size of one sprite pixel: the 100-pixel bar is one block wide. */
    private static final float BLOCKS_PER_PIXEL = 0.01F;
    /** Gap between the name tag point (top of the head) and the bottom of the bar, in blocks. */
    private static final double LIFT = 0.3;
    /** Extra lift when the entity shows its name, so the bar sits above the name tag. */
    private static final double NAME_TAG_LIFT = 0.3;
    /** Space between the bar and the props above it, in sprite pixels. */
    private static final int POPUP_GAP = 4;

    private EntityOverlays() {
    }

    /** What was drawn over someone: a HEART bar, what its JUICE bar shows (-1: no JUICE bar), damage props. */
    public record Over(boolean heart, int juice, boolean props) {
        public static final Over NOTHING = new Over(false, -1, false);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        draw(event.getEntity(), event.getPoseStack(), event.getMultiBufferSource(), event.getPartialTick());
    }

    /**
     * Draws what goes over {@code entity} (its damage props and bars), at the pose of its own drawing. Also for one who
     * is not drawn itself (STRANGER inside its cocoon of vines: client/stranger/CocoonRenderer).
     */
    public static Over draw(LivingEntity entity, PoseStack pose, MultiBufferSource buffers, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        // Your own props: an omori sees them over its portrait (and, in third person, its MISSes over itself too);
        // anyone else over itself, in third person.
        boolean omori = me != null && OmoriUnmask.looksOmori(me);
        if (me == null || (entity == me && CameraFix.firstPerson()) || WorldFearClient.covered(entity) > 0.3F) {
            return Over.NOTHING;
        }
        if (com.omori.omorimod.client.stranger.LastSceneCensor.covers(entity)) {
            // (STRANGER under the black square of its last stand: its props are on that.)
            return Over.NOTHING;
        }
        Predicate<Popup> shown = entity == me && omori ? popup -> popup == Popup.MISS : popup -> true;
        // An omori sees health bars over everyone; everyone sees them over omori players. Damage props: everyone.
        boolean overOmori = entity instanceof Player other && OmoriUnmask.looksOmori(other);
        boolean bar = (omori || overOmori) && entity != me && showsHealthBar(entity, me);
        boolean popups = DamagePopups.hasPopups(entity.getId(), shown);
        com.omori.omorimod.juice.Juice juice = juiceShown(entity, me);
        if (!bar && !popups && juice == null) {
            return Over.NOTHING;
        }

        pose.pushPose();
        Vec3 nameTag = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTick));
        boolean showsName = entity instanceof Player || entity.shouldShowName();
        // (Over ABBI, lying across her lair: over what of her was struck.)
        Vec3 from = DrawnOver.of(entity, partialTick).from();
        pose.translate(from.x, from.y + barHeight(entity, nameTag, partialTick) + LIFT + (showsName ? NAME_TAG_LIFT : 0)
                + (bar && juice != null ? JUICE_LIFT : 0), from.z);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        // Like name tags: y down, so sprite rows draw top to bottom. (0, 0) is the bottom centre of the bar.
        pose.scale(BLOCKS_PER_PIXEL, -BLOCKS_PER_PIXEL, BLOCKS_PER_PIXEL);
        SpriteSink sink = SpriteSink.world(pose.last().pose(), buffers);

        int popupBottom = 0;
        if (juice != null) {
            // Its JUICE, under its HEART (alone, where its HEART would be).
            OmoriSprites.drawFullBar(sink, OmoriSprites.Bar.JUICE, -OmoriSprites.BAR_W / 2, bar ? JUICE_GAP : -OmoriSprites.SLOT_H,
                    juice.ratio(), juice.current(), juice.max());
            popupBottom = -OmoriSprites.SLOT_H - POPUP_GAP;
        }
        if (bar) {
            OmoriSprites.drawFullBar(sink, OmoriSprites.Bar.HEART, -OmoriSprites.BAR_W / 2, -OmoriSprites.SLOT_H,
                    entity.getHealth() / entity.getMaxHealth(), Mth.ceil(entity.getHealth()), Mth.ceil(entity.getMaxHealth()));
            popupBottom = -OmoriSprites.SLOT_H - POPUP_GAP;
        }
        // Its props begin over what else is drawn over its head, if anything is (OBSERVE's eye, its effects' marks:
        // BleedingMarkers.reach), not in among it (the user's: "aparezcan mas arriva si el jugador tiene effectos que se
        // muestren encima de su cabeza como juice leak o observed ya que si no se solapan en esos casos").
        float marks = overMarksForTests ? BleedingMarkers.reach(entity) : 0;
        double base = barHeight(entity, nameTag, partialTick) + LIFT + (showsName ? NAME_TAG_LIFT : 0) + (bar && juice != null ? JUICE_LIFT : 0);
        if (marks > 0 && popups) {
            double over = DrawnOver.of(entity, partialTick, true).top() + marks + MARKS_GAP;
            popupBottom = Math.min(popupBottom, -Mth.ceil((over - base) / BLOCKS_PER_PIXEL));
        }
        if (popups) {
            lastProps = new float[]{entity.getId(), (float) (base - popupBottom * BLOCKS_PER_PIXEL), marks};
        }
        DamagePopups.drawOn(sink, entity.getId(), 0, popupBottom, shown);
        pose.popPose();
        return new Over(bar, juice == null ? -1 : juice.current(), popups);
    }

    /** How far over the marks over its head its props begin (blocks). */
    private static final double MARKS_GAP = 0.06;
    /** For tests: off, its props begin where they did whatever is over its head (to see what that was like). */
    public static boolean overMarksForTests = true;
    /** For tests: the props last drawn over someone: {its id, how high over where it stands they begin (blocks), how high over its head's top what else is drawn over it reaches (0: nothing)}. */
    private static float[] lastProps = new float[3];

    public static float[] lastPropsForTests() {
        return lastProps.clone();
    }

    /**
     * How high over its feet what is drawn over {@code entity} ends (its name tag, then the heart bar if {@code me}
     * sees one there): where a line over it (OverheadLines) starts.
     */
    static double overlaysTop(LivingEntity entity, LocalPlayer me, float partialTick) {
        Vec3 nameTag = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTick));
        boolean showsName = entity instanceof Player || entity.shouldShowName();
        double top = barHeight(entity, nameTag, partialTick) + LIFT + (showsName ? NAME_TAG_LIFT : 0);
        boolean omori = OmoriUnmask.looksOmori(me);
        boolean overOmori = entity instanceof Player other && OmoriUnmask.looksOmori(other);
        boolean bar = (omori || overOmori) && entity != me && showsHealthBar(entity, me);
        boolean juice = juiceShown(entity, me) != null;
        return top + (bar || juice ? OmoriSprites.SLOT_H * BLOCKS_PER_PIXEL + 0.06 : 0) + (bar && juice ? JUICE_LIFT : 0);
    }

    /** The JUICE bar under the HEART's: how far under (px), and how much higher the two are together (blocks). */
    private static final int JUICE_GAP = 2;
    private static final double JUICE_LIFT = (OmoriSprites.SLOT_H + JUICE_GAP) * BLOCKS_PER_PIXEL;

    /**
     * The JUICE the local player sees over {@code entity} (juice/JuiceSync: an OMORI, that of anyone who hasn't all of it;
     * everyone, an OMORI's), or null: none. The tests look too.
     */
    @org.jetbrains.annotations.Nullable
    public static com.omori.omorimod.juice.Juice juiceShown(LivingEntity entity, LocalPlayer me) {
        return entity == me || me == null || !showsHealthBar(entity, me) ? null : com.omori.omorimod.network.EntityJuicePayload.CLIENT.get(entity.getId());
    }

    /** Whether the local player sees an OMORI heart bar over {@code entity} (the tests look). */
    public static boolean barOver(LivingEntity entity) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null || entity == me) {
            return false;
        }
        boolean omori = OmoriUnmask.looksOmori(me);
        boolean overOmori = entity instanceof Player other && OmoriUnmask.looksOmori(other);
        return (omori || overOmori) && showsHealthBar(entity, me);
    }

    /** How high over its feet what is drawn over it starts: its name tag's height (ABBI's TENTACLES, taller than anyone sees
     * over: lower down them, where it is seen). */
    private static double barHeight(LivingEntity entity, @org.jetbrains.annotations.Nullable Vec3 nameTag, float partialTick) {
        if (entity instanceof com.omori.omorimod.abyss.AbbiTentacle) {
            return com.omori.omorimod.abyss.AbbiTentacle.BAR_AT;
        }
        if (entity instanceof com.omori.omorimod.abyss.AbbiEntity) {
            // (Over what of her was struck: DrawnOver.)
            return DrawnOver.of(entity, partialTick).top();
        }
        return nameTag != null ? nameTag.y : entity.getBbHeight();
    }

    /** Living, visible to us, close enough and able to take damage (not "Mari?" TOAST: a slice of bread; nothing over anyone in WHITE SPACE's chase). */
    private static boolean showsHealthBar(LivingEntity entity, LocalPlayer me) {
        return entity.isAlive() && !WhiteSpaceChaseClient.running()
                && !(entity instanceof com.omori.omorimod.abyss.AbbiEntity)
                // (MEAT ROOM's faceless ones: none while they are in their holes, a hit sends them down, nor over their film.)
                && !(entity instanceof com.omori.omorimod.faceless.FacelessMob faceless
                        && (faceless.climbs() || com.omori.omorimod.client.faceless.FacelessScene.playing()))
                // (WATERMELON's mimic: none over it nor its arms while it comes together.)
                && !com.omori.omorimod.client.melon.MelonClient.forms(entity)
                // (KING CRAWLER's body: its HEART is its head's.)
                && !com.omori.omorimod.client.crawler.CrawlerClient.bare(entity)
                && !(entity instanceof com.omori.omorimod.headspace.MariEntity mari && mari.isToast())
                && !entity.isInvisibleTo(me)
                && !(entity instanceof ArmorStand)
                && entity.distanceToSqr(me) < InvulnerableSync.RANGE * InvulnerableSync.RANGE
                && !isInvulnerable(entity);
    }

    private static boolean isInvulnerable(LivingEntity entity) {
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return true;
        }
        return InvulnerablePayload.CLIENT_INVULNERABLE.contains(entity.getId());
    }
}
