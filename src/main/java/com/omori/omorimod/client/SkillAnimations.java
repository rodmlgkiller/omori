package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.network.SkillAnimationPayload;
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
import java.util.Arrays;
import java.util.List;

/**
 * Skill animations from OMORI, always upright (they only turn around the vertical axis to face the camera):
 * <ul>
 *     <li>On the caster (SAD POEM's book): above its head, and over the caster's own battle portrait.</li>
 *     <li>On the target (STAB's knife): across its body, and over the whole screen of a player that is the target,
 *     while in first person.</li>
 * </ul>
 * Several animations on the same entity play at the same time instead of restarting each other.
 * <p>
 * With the knife of the OMORI whose skill it is (the user's): STAB shows that knife (its own strip each:
 * tools/StabKnives), and the cuts of the RED KNIFE (the slash, HACK AWAY's, LUCKY SLICE's, FINAL STRIKE's) have red
 * where the others' are white (KnifeKind#slashTint).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SkillAnimations {

    /**
     * A vertical strip of equal-sized frames, each with its own duration (like the GIFs they come from).
     * ({@code anchorX}, {@code anchorY}) is the frame pixel placed on the anchor point: the middle of the target's
     * hitbox (or of the struck player's screen), or the point above the caster's head.
     *
     * @param worldSize    on a target: width per block of the target's height (at least 1 block counted); on the
     *                     caster: width in blocks
     * @param screenShare  on a struck player's own screen: share of the screen width
     * @param atBody       anchored at the middle of the hitbox (always for targets; HACK AWAY on OMORI), with
     *                     {@code worldSize} per block of height; otherwise above the head, {@code worldSize} blocks wide
     * @param order        which frame of the strip each step shows (RED HANDS goes back and forth), or null: one step
     *                     per frame, in order. {@code frameMs} has one duration per step.
     */
    private record Animation(ResourceLocation texture, int frameW, int frameH, long[] frameMs, boolean onTarget,
                             int anchorX, int anchorY, float worldSize, float screenShare, boolean atBody, int[] order) {

        Animation(ResourceLocation texture, int frameW, int frameH, long[] frameMs, boolean onTarget,
                  int anchorX, int anchorY, float worldSize, float screenShare, boolean atBody) {
            this(texture, frameW, frameH, frameMs, onTarget, anchorX, anchorY, worldSize, screenShare, atBody, null);
        }

        /** On the target: at the middle of its hitbox. On the caster: above its head (and over its portrait). */
        Animation(ResourceLocation texture, int frameW, int frameH, long[] frameMs, boolean onTarget,
                  int anchorX, int anchorY, float worldSize, float screenShare) {
            this(texture, frameW, frameH, frameMs, onTarget, anchorX, anchorY, worldSize, screenShare, onTarget);
        }

        /**
         * The same, its blow, that comes at its tick {@code comes}, at {@code set}: what of it is before it so much slower, or faster
         * (an enemy's, seen coming for longer or for less than it comes: foe/book/Pace#age).
         */
        Animation paced(int comes, int set) {
            long[] paced = frameMs.clone();
            long at = 0;
            for (int i = 0; i < paced.length && at + frameMs[i] / 2 < comes * 50L; i++) {
                at += frameMs[i];
                paced[i] = Math.round(frameMs[i] * set / (double) comes);
            }
            return new Animation(texture, frameW, frameH, paced, onTarget, anchorX, anchorY, worldSize, screenShare, atBody, order);
        }

        /** Frames in the strip. */
        int frames() {
            return order == null ? frameMs.length : Arrays.stream(order).max().orElse(0) + 1;
        }

        long durationMs() {
            long total = 0;
            for (long ms : frameMs) {
                total += ms;
            }
            return total;
        }

        /** Strip frame shown {@code elapsed} ms after the start, or -1 before it starts and once it is over. */
        int frameAt(long elapsed) {
            if (elapsed < 0) {
                return -1;
            }
            for (int step = 0; step < frameMs.length; step++) {
                elapsed -= frameMs[step];
                if (elapsed < 0) {
                    return order == null ? step : order[step];
                }
            }
            return -1;
        }
    }

    /** {@code durations} with frame {@code index} lasting {@code ms} instead. */
    private static long[] with(long[] durations, int index, long ms) {
        durations[index] = ms;
        return durations;
    }

    private static long[] repeat(long ms, int frames) {
        long[] durations = new long[frames];
        Arrays.fill(durations, ms);
        return durations;
    }

    /** SAD POEM: OMORI's book (omori.fandom.com, Sad_Poem_(Omori).gif) cropped to the book, 34 frames of 80 ms. */
    private static final Animation SAD_POEM = new Animation(OmoriSprites.rl("textures/effect/sad_poem.png"),
            100, 54, repeat(80, 34), false, 50, 54, 1.0F, 0);
    /**
     * STAB: OMORI's knife thrust (Stab_(Omori).gif) cropped to the knife; it strikes on the 5th frame. Anchored on
     * where the blade sinks in (the middle of the end of the visible blade in the impact frames), so it stabs the middle
     * of the target.
     */
    private static final Animation STAB = new Animation(OmoriSprites.rl("textures/effect/stab.png"),
            257, 96, new long[]{400, 80, 80, 80, 400, 80, 160}, true, 237, 71, 1.3F, 0.5F);
    /**
     * STAB with each of OMORI's knives: the SHINY KNIFE's is OMORI's own strip (above); the others' are the same thrust
     * with their own picture in its knife's place (textures/effect/stab_(id).png, made by tools/StabKnives).
     */
    private static final java.util.Map<KnifeKind, Animation> STABS = new java.util.EnumMap<>(KnifeKind.class);

    static {
        for (KnifeKind kind : KnifeKind.values()) {
            STABS.put(kind, kind == KnifeKind.SHINY ? STAB : new Animation(OmoriSprites.rl("textures/effect/stab_" + kind.id() + ".png"),
                    STAB.frameW, STAB.frameH, STAB.frameMs, true, STAB.anchorX, STAB.anchorY, STAB.worldSize, STAB.screenShare));
        }
    }
    /** OMORI's knife slash (the battle "Attack"), as on a melee hit (see SlashEffects). */
    private static final Animation SLASH = new Animation(OmoriSprites.rl("textures/effect/slash.png"),
            174, 294, repeat(80, 4), true, 87, 147, 0.9F * 174 / 294, 0.2F);
    /** BREAD SLICE's slice of bread (Bread_Slice_(Omori).gif) cropped to the bread. */
    private static final Animation BREAD = new Animation(OmoriSprites.rl("textures/effect/bread_slice.png"),
            115, 112, new long[]{80, 80, 720, 80, 160}, true, 57, 56, 0.6F, 0.25F);
    /** MOCK: OMORI's red hands wiggling around the target (Mock_(Omori).gif), centered on what they point at. */
    private static final Animation MOCK = new Animation(OmoriSprites.rl("textures/effect/mock.png"),
            415, 463, with(repeat(80, 23), 22, 160), true, 207, 256, 1.2F, 0.6F);

    /**
     * HACK AWAY (Hack_Away_(Omori).gif): the whole animation, five cuts, on OMORI while it hacks away. On the foes,
     * the same cuts split by hit (cuts 1-2, cuts 3-4, the big final one), each cut moved to the middle of its frame so
     * it lands on the foe's hitbox wherever it was drawn in the GIF. Same pixel size on every foe: a small cut is
     * about as tall as the foe.
     */
    private static final Animation HACK_AWAY_ALL = new Animation(OmoriSprites.rl("textures/effect/hack_away_full.png"),
            752, 267, with(repeat(80, 20), 15, 160), false, 376, 133, 752 * 0.6F / 246, 0, true);
    private static final Animation HACK_AWAY_CUTS_1 = new Animation(OmoriSprites.rl("textures/effect/hack_away_1.png"),
            207, 250, repeat(80, 8), true, 103, 125, 207 * 0.9F / 246, 0.25F);
    private static final Animation HACK_AWAY_CUTS_2 = new Animation(OmoriSprites.rl("textures/effect/hack_away_2.png"),
            175, 219, with(repeat(80, 8), 7, 160), true, 87, 109, 175 * 0.9F / 246, 0.22F);
    private static final Animation HACK_AWAY_CUT_3 = new Animation(OmoriSprites.rl("textures/effect/hack_away_3.png"),
            690, 56, repeat(80, 4), true, 345, 28, 690 * 0.9F / 246, 0.8F);

    /** OBSERVE: OMORI's eye opening, looking around and closing (Observe_(Omori).gif) over the foe. */
    private static final Animation OBSERVE = new Animation(OmoriSprites.rl("textures/effect/observe.png"),
            140, 127, new long[]{160, 160, 240, 80, 80, 80, 80, 80, 80, 160, 160, 80, 160}, true, 70, 63, 0.7F, 0.3F);

    /** LUCKY SLICE: a quick cross cut (Lucky_Slice_(Omori).gif), anchored on the middle of the GIF's canvas. */
    private static final Animation LUCKY_SLICE = new Animation(OmoriSprites.rl("textures/effect/lucky_slice.png"),
            180, 145, new long[]{80, 80, 80, 160}, true, 95, 82, 0.8F, 0.35F);

    /**
     * TRICK: red hands pointing at the foe from all around, a question mark and a burst (Trick_(Omori).gif, at half
     * size), anchored on where they all point. Same pixel size as MOCK's hands.
     */
    private static final Animation TRICK = new Animation(OmoriSprites.rl("textures/effect/trick.png"),
            417, 326, repeat(80, 29), true, 219, 96, 2.4F, 1.2F);

    /** PAINFUL TRUTH: a sheet of paper written on, torn up and bursting (Painful_Truth_(Omori).gif) over the foe. */
    private static final Animation PAINFUL_TRUTH = new Animation(OmoriSprites.rl("textures/effect/painful_truth.png"),
            166, 141, with(repeat(80, 13), 12, 160), true, 79, 67, 0.75F, 0.3F);

    /** SHUN: a 3 x 3 wall of red hands around the foe (Shun_(Omori).gif), same pixel size as MOCK's hands. */
    private static final Animation SHUN = new Animation(OmoriSprites.rl("textures/effect/shun.png"),
            288, 357, new long[]{80, 80, 80, 80, 80, 1680, 80, 80, 160}, true, 144, 178, 0.83F, 0.42F);

    /** STARE: an eye opening wide over the foe (Stare_(Omori).gif). */
    private static final Animation STARE = new Animation(OmoriSprites.rl("textures/effect/stare.png"),
            138, 60, new long[]{960, 80, 1360}, true, 69, 30, 0.7F, 0.3F);

    /** EXPLOIT on a foe without HAPPY, SAD or ANGRY: a solid burst (Attack_(Solid).gif), on what it hits. */
    private static final Animation SOLID_HIT = new Animation(OmoriSprites.rl("textures/effect/exploit.png"),
            163, 171, with(repeat(80, 5), 4, 160), true, 76, 73, 0.8F, 0.3F);

    /** FINAL STRIKE: a flurry of cuts and one big slash (Final_Strike_(Omori).gif) over each foe it strikes. */
    private static final Animation FINAL_STRIKE = new Animation(OmoriSprites.rl("textures/effect/final_strike.png"),
            774, 286, new long[]{80, 80, 320, 80, 80, 320, 80, 80, 240, 80, 80, 240, 80, 80, 160, 80, 80, 160,
                    80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 80, 240},
            true, 389, 120, 2.2F, 0.9F);

    /**
     * RED HANDS: red hands close in on the foe from all around, writhe and pull back (OmoriSource
     * red_hands_attack[5x2], CommonEvent 950: 9 frames played 0-8, back and forth, then 8-0, 50 ms each). Over the
     * whole screen of a struck player, as in OMORI.
     */
    private static final Animation RED_HANDS = new Animation(OmoriSprites.rl("textures/effect/red_hands.png"),
            640, 480, repeat(50, 25), true, 320, 240, 2.4F, 1.0F, true,
            new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 7, 6, 7, 8, 7, 6, 7, 8, 7, 6, 5, 4, 3, 2, 1, 0});

    /** JACKS: OMORI's "ATTACK SOFT" (OmoriSource e_attacksoft, rendered from animation 122). */
    private static final Animation SOFT_HIT = new Animation(OmoriSprites.rl("textures/effect/soft_hit.png"),
            137, 136, repeat(80, 7), true, 65, 86, 0.6F, 0.25F);
    /** DYNAMITE: blasts popping all over (OmoriSource u_dynamite, animation 172, at half size), over each foe. */
    /** HERO's COOK (OMORI's animations 85 and 212: the cookie made, then eaten), 24 frames of 80 ms, over the head. */
    private static final Animation COOKIES = new Animation(OmoriSprites.rl("textures/effect/cookies.png"),
            127, 125, repeat(80, 24), false, 63, 110, 0.9F, 0);

    private static final Animation DYNAMITE =new Animation(OmoriSprites.rl("textures/effect/dynamite.png"),
            299, 223, repeat(80, 32), true, 141, 114, 2.6F, 0.9F);

    /**
     * OMORI's follow-ups (followup/FollowUps), their own animations in OMORI at their best (the ones it has late in the
     * game: Animations.json 290 "OMORI ATTACK AGAIN": two cuts; 289 "TRIP BIG": the sweep and its blow), rendered by
     * tools/SkillStrips: frames of 67 ms (15 a second, as in OMORI), 200 of OMORI's pixels a block of whom they are on, as
     * the SOMETHINGS' are.
     */
    private static final Animation ATTACK_AGAIN = new Animation(OmoriSprites.rl("textures/effect/followup/attack_again.png"),
            222, 285, repeat(67, 18), true, 118, 191, 222 / 200F, 222 / 816F, true);
    private static final Animation TRIP = new Animation(OmoriSprites.rl("textures/effect/followup/trip.png"),
            505, 273, repeat(67, 10), true, 326, 116, 505 / 200F, 505 / 816F, true);
    /**
     * What OMORI's TRIP at its best (Skills.json 51, TRIP (3)) shows a second after it began, over whom it shoved:
     * Animations.json 219 "Stat Down Enemy" (red hands pointing down, coming down over it), 13 frames, rendered the same.
     */
    private static final Animation STAT_DOWN = new Animation(OmoriSprites.rl("textures/effect/followup/stat_down.png"),
            217, 272, repeat(67, 13), true, 110, 145, 217 / 200F, 217 / 816F, true);

    /**
     * STRANGER's HERBAL REMEDY (the user, 2026-12-27: the DREAMER: PRELUDE's, without its speech bubble, darkened:
     * tools/stranger/HerbalStrip): the leaf down to its mouth and eaten, a moment, the heal hearts.
     */
    private static final Animation HERBAL_REMEDY = new Animation(OmoriSprites.rl("textures/effect/herbal_remedy.png"),
            123, 149, herbalTimes(), true, 61, 65, 0.85F, 0.3F);

    private static long[] herbalTimes() {
        long[] times = repeat(67, 21);
        times[13] = 260;
        for (int i = 14; i < times.length; i++) {
            times[i] = 80;
        }
        return times;
    }

    /** ...the same, as slow as it takes it with its JUICE spent in its second phase (StrangerDuel.SLOW_PACE). */
    private static final Animation HERBAL_REMEDY_SLOW = new Animation(OmoriSprites.rl("textures/effect/herbal_remedy.png"),
            123, 149, Arrays.stream(herbalTimes()).map(ms -> Math.round(ms / com.omori.omorimod.stranger.StrangerDuel.SLOW_PACE)).toArray(),
            true, 61, 65, 0.85F, 0.3F);

    /** STRANGER's HERBAL REMEDY over it (client/StrangerDuelClient), slowly or not. */
    static void herbal(int entityId, boolean slow) {
        ACTIVE.add(new Playing(slow ? HERBAL_REMEDY_SLOW : HERBAL_REMEDY, entityId, Util.getMillis(), 0xFFFFFFFF));
    }

    /** HACK AWAY's animations start this much ahead of the cast (see partsOf). */
    private static final long HACK_AWAY_LEAD_MS = 80;

    /** Gap between a caster animation and the head (clear of the health bar), in blocks. */
    private static final float CASTER_GAP = 0.65F;
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("skill_animation");

    /** One animation of a skill, starting {@code delayMs} after the cast. */
    private record Part(Animation animation, long delayMs) {
    }

    /**
     * An animation playing on an entity (the caster or the target, depending on the animation); {@code tint}: what its
     * white is drawn as (a cut of the RED KNIFE: red).
     */
    private record Playing(Animation animation, int entityId, long start, int tint) {

        int frame(long now) {
            return animation.frameAt(now - start);
        }
    }

    /** Only touched on the client main thread. */
    private static final List<Playing> ACTIVE = new ArrayList<>();

    /** For tests: the last one an animation was drawn over in the world (its id), and when (ms). */
    private static int drawnOn = -1;
    private static long drawnAt;

    /** For tests: whether an animation has just been drawn over that one. */
    public static boolean drawnOverForTests(int entity) {
        return drawnOn == entity && Util.getMillis() - drawnAt < 200;
    }

    /** For tests: how many animations are playing now. */
    public static int playingForTests() {
        return ACTIVE.size();
    }

    /** For tests: each animation playing now, as its strip's name and what its white is drawn as ("stab_red_knife ffffffff"). */
    public static List<String> shownForTests() {
        List<String> shown = new ArrayList<>();
        for (Playing playing : ACTIVE) {
            String path = playing.animation.texture.getPath();
            shown.add(path.substring(path.lastIndexOf("/") + 1).replace(".png", "") + " " + Integer.toHexString(playing.tint));
        }
        return shown;
    }

    /** For tests: the frame of that strip ("something/144") shown now, over whomever; -1: none. */
    public static int frameForTests(String strip) {
        long now = Util.getMillis();
        return ACTIVE.stream().filter(playing -> playing.animation.texture.getPath().endsWith("/" + strip + ".png")).mapToInt(playing -> playing.frame(now)).max().orElse(-1);
    }

    /** Whether that one is a cut of OMORI's knife: its white is red with the RED KNIFE. */
    private static boolean isCut(Animation animation) {
        return animation == SLASH || animation == HACK_AWAY_ALL || animation == HACK_AWAY_CUTS_1 || animation == HACK_AWAY_CUTS_2
                || animation == HACK_AWAY_CUT_3 || animation == LUCKY_SLICE || animation == FINAL_STRIKE || animation == ATTACK_AGAIN;
    }

    /** When the last of them still on that one began (Util.getMillis), or -1: none on it now (begun, not over yet). */
    static long lastOn(int entityId) {
        long now = Util.getMillis(), last = -1;
        for (Playing playing : ACTIVE) {
            if (playing.entityId == entityId && playing.frame(now) >= 0) {
                last = Math.max(last, playing.start);
            }
        }
        return last;
    }

    static {
        SkillAnimationPayload.clientHandler = payload -> {
            Skill skill = Skill.byId(payload.skillId());
            if (skill != null && FearEffects.handles(skill)) {
                FearEffects.start(skill, payload.casterId(), payload.targetId());
                return;
            }
            long now = Util.getMillis();
            // (The knife of the OMORI whose skill it is; none: not an OMORI's.)
            KnifeKind knife = payload.knife() < 0 ? null : KnifeKind.byOrdinal(payload.knife());
            List<Part> parts = skill != null ? partsOf(skill, payload.part(), knife) : partsOfToy(payload.skillId());
            for (Part part : parts) {
                int on = part.animation.onTarget ? payload.targetId() : payload.casterId();
                int tint = knife != null && isCut(part.animation) ? knife.slashTint() : 0xFFFFFFFF;
                ACTIVE.add(new Playing(part.animation, on, now + part.delayMs, tint));
            }
        };
    }

    private SkillAnimations() {
    }

    /** A TOY's animation (id "toy:" + its id): JACKS a soft hit, BIG RUBBER BAND a solid one, DYNAMITE explosions. */
    private static List<Part> partsOfToy(String id) {
        return switch (id) {
            case "toy:jacks" -> List.of(new Part(SOFT_HIT, 0));
            case "toy:big_rubber_band" -> List.of(new Part(SOLID_HIT, 0));
            case "toy:dynamite" -> List.of(new Part(DYNAMITE, 0));
            // "Mari?"'s cookies (MariThrown): HERO's COOK over OMORI.
            case "mari:cookies" -> List.of(new Part(COOKIES, 0));
            // OMORI's follow-ups (followup/FollowUps): its two more cuts; its sweep and its blow.
            case "followup:attack_again" -> List.of(new Part(ATTACK_AGAIN, 0));
            case "followup:trip" -> List.of(new Part(TRIP, 0));
            // ...and its target's SPEED falling, a second after TRIP began (the server says when: only if its shove landed).
            case "followup:stat_down" -> List.of(new Part(STAT_DOWN, 0));
            default -> {
                // A SOMETHING's skill (something/SomethingMob): "something:" + its animation's id; and, its blow seen coming for longer
                // or for less than it comes, ":" + the tick of it its blow is at + ":" + the one it is to be at.
                String[] its = id.split(":");
                Animation something = its[0].equals("something") ? SOMETHING.get(Integer.parseInt(its[1])) : null;
                yield something == null ? List.of() : List.of(new Part(its.length < 4 ? something : something.paced(Integer.parseInt(its[2]), Integer.parseInt(its[3])), 0));
            }
        };
    }

    /**
     * The SOMETHINGS' skills' animations: OMORI's (Animations.json, rendered by tools/SkillStrips into
     * textures/effect/something/(id).png; frames of 67 ms, 15 a second as in OMORI), round the middle of whom they are on:
     * {id, frame width, frame height, frames, anchor x, anchor y, the strip's scale x 1000}. On someone, 200 of OMORI's
     * pixels a block of their height; over the screen of the player they are on, as OMORI's 816 px wide screen.
     */
    private static final int[][] SOMETHING_STRIPS = {
            {140, 192, 174, 8, 96, 83, 1000}, {164, 75, 116, 22, 26, 60, 1000}, {209, 164, 164, 9, 77, 87, 1000},
            {287, 174, 135, 16, 88, 107, 1000}, {127, 146, 184, 4, 91, 96, 1000}, {197, 103, 98, 12, 52, 61, 1000},
            {144, 32, 102, 15, 21, 61, 1000}, {218, 195, 267, 15, 98, 131, 1000}, {149, 45, 149, 21, 38, 11, 1000},
            {123, 164, 164, 7, 77, 107, 1000}, {129, 167, 114, 7, 86, 67, 1000}, {176, 561, 514, 23, 297, 239, 1000},
            // KITE KID's BRAG ("HA!"), KID'S KITE's FLY (kitekid/).
            {162, 290, 139, 21, 150, 185, 1000}, {166, 280, 382, 17, 146, 191, 1000},
            {299, 574, 573, 13, 288, 288, 1000}, {150, 348, 364, 45, 177, 183, 484},
            // THE ABYSS: ANGI's CRUNCH (BITE), ABBI's ATTACK ORDER (GIVE ORDER), her TENTACLES' GOOP (abyss/).
            {157, 150, 93, 9, 77, 57, 1000}, {188, 94, 95, 14, -22, 106, 1000}, {291, 99, 104, 11, 50, 60, 1000}};
    private static final java.util.Map<Integer, Animation> SOMETHING = new java.util.HashMap<>();

    static {
        for (int[] s : SOMETHING_STRIPS) {
            float pixels = s[1] * 1000F / s[6];
            SOMETHING.put(s[0], new Animation(OmoriSprites.rl("textures/effect/something/" + s[0] + ".png"), s[1], s[2],
                    repeat(67, s[3]), true, s[4], s[5], pixels / 200, Math.min(1.2F, pixels / 816), true));
        }
    }

    private static List<Part> partsOf(Skill skill, int part, @javax.annotation.Nullable KnifeKind knife) {
        return switch (skill) {
            case SAD_POEM -> List.of(new Part(SAD_POEM, 0));
            // (The thrust of the knife its OMORI has.)
            case STAB -> List.of(new Part(STABS.get(knife == null ? KnifeKind.SHINY : knife), 0));
            // The slash; the slice of bread (part 1) only shows when the hit defeats the foe, as in OMORI.
            case BREAD_SLICE -> List.of(new Part(part == 1 ? BREAD : SLASH, 0));
            case MOCK -> List.of(new Part(MOCK, 0));
            case OBSERVE -> List.of(new Part(OBSERVE, 0));
            case LUCKY_SLICE -> List.of(new Part(LUCKY_SLICE, 0));
            case TRICK -> List.of(new Part(TRICK, 0));
            // SAD POEM's book over OMORI, and the paper on the foe.
            case PAINFUL_TRUTH -> List.of(new Part(SAD_POEM, 0), new Part(PAINFUL_TRUTH, 0));
            case SHUN -> List.of(new Part(SHUN, 0));
            case STARE -> List.of(new Part(STARE, 0));
            case FINAL_STRIKE -> List.of(new Part(FINAL_STRIKE, 0));
            case RED_HANDS -> List.of(new Part(RED_HANDS, 0));
            // Drawn by FearEffects.
            case VERTIGO, CRIPPLE, SUFFOCATE -> List.of();
            // The skill that exploits the foe's emotion: TRICK (HAPPY), SHUN (SAD), MOCK (ANGRY), else a solid hit.
            case EXPLOIT -> List.of(new Part(switch (part) {
                case 1 -> TRICK;
                case 2 -> SHUN;
                case 3 -> MOCK;
                default -> SOLID_HIT;
            }, 0));
            // One frame early: each cut's first frame is a tiny sliver, so the cuts would look late on the sound.
            case HACK_AWAY -> List.of(new Part(switch (part) {
                case 1 -> HACK_AWAY_CUTS_1;
                case 2 -> HACK_AWAY_CUTS_2;
                case 3 -> HACK_AWAY_CUT_3;
                default -> HACK_AWAY_ALL;
            }, -HACK_AWAY_LEAD_MS));
        };
    }

    private static void blitFrame(GuiGraphics graphics, Animation animation, int frame, int x, int y, int width, int height, int tint) {
        RenderSystem.enableBlend();
        graphics.setColor((tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, 1);
        graphics.blit(animation.texture, x, y, width, height, 0, frame * animation.frameH, animation.frameW, animation.frameH,
                animation.frameW, animation.frameH * animation.frames());
        graphics.setColor(1, 1, 1, 1);
    }

    /**
     * STAB ({@code kind}'s own strip) on the screen, {@code elapsed} ms into it, its blade sinking in at ({@code x},
     * {@code y}), {@code wide} pixels wide; once over, its last frame with the blade in stays (STRANGER's fight's end).
     */
    static void stabAt(GuiGraphics graphics, KnifeKind kind, long elapsed, float x, float y, float wide) {
        Animation stab = STABS.get(kind);
        int frame = stab.frameAt(elapsed);
        if (elapsed < 0) {
            return;
        }
        if (frame < 0) {
            frame = 4;
        }
        float scale = wide / stab.frameW;
        graphics.pose().pushPose();
        graphics.pose().translate(x - stab.anchorX * scale, y - stab.anchorY * scale, 0);
        graphics.pose().scale(scale, scale, 1);
        blitFrame(graphics, stab, frame, 0, 0, stab.frameW, stab.frameH, 0xFFFFFF);
        graphics.pose().popPose();
    }

    /** The caster's animations over the omori player's own portrait, exactly as wide as the face window, at its bottom. */
    static void drawOnPortrait(GuiGraphics graphics, int entityId, int x, int y, int w, int h) {
        long now = Util.getMillis();
        for (Playing playing : ACTIVE) {
            int frame = playing.frame(now);
            if (playing.entityId != entityId || playing.animation.atBody || frame < 0) {
                continue;
            }
            int height = Math.round(w * (float) playing.animation.frameH / playing.animation.frameW);
            blitFrame(graphics, playing.animation, frame, x, y + h - height, w, height, playing.tint);
        }
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        long now = Util.getMillis();
        for (Playing playing : ACTIVE) {
            int frame = playing.frame(now);
            if (playing.entityId == entity.getId() && frame >= 0) {
                drawInWorld(event, entity, playing.animation, frame, now - playing.start, playing.tint);
            }
        }
    }

    private static void drawInWorld(RenderLivingEvent.Post<?, ?> event, LivingEntity entity, Animation animation, int frame,
                                    long elapsed, int tint) {
        // (Over most: by its hitbox. Over ABBI: in front of what of her was before one's eyes as it began.)
        DrawnOver.Spot spot = DrawnOver.of(entity, event.getPartialTick());
        float width, anchorY, towardsCamera;
        if (animation.atBody) {
            // The anchor (STAB: where the blade sinks in) on the middle of the hitbox, a bit towards the camera so the
            // body doesn't hide it.
            width = Math.max(1, spot.tall()) * animation.worldSize;
            anchorY = spot.tall() / 2;
            towardsCamera = spot.wide() * 0.7F;
        } else {
            width = animation.worldSize;
            anchorY = spot.top() + CASTER_GAP;
            towardsCamera = 0;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        Vec3 anchor = spot.from().add(0, anchorY, 0);
        float laid = animation.atBody ? FollowUpClient.laid(entity) : 0;
        if (laid > 0) {
            // A player shoved over by TRIP, on its back: over the middle of its body where it lies (behind its feet, down
            // by the floor), not over where it stood.
            float yaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
            double half = spot.tall() / 2, back = half * Math.sin(laid);
            anchor = spot.from().add(Mth.sin(yaw) * back, half * Math.cos(laid) + 0.2 * Math.sin(laid), -Mth.cos(yaw) * back);
        }
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(event.getPartialTick()).add(anchor));
        // Moved towards the camera along the line of sight, so on screen the anchor stays exactly on its point; out of
        // STRANGER's vines (and as big to the eyes as ever) while it is wrapped in them.
        double far = toCamera.length(), nearer = animation.atBody ? DrawnOver.before(entity, towardsCamera, far) : towardsCamera;
        float scale = width / animation.frameW * DrawnOver.shrink(towardsCamera, nearer, far);
        Vec3 placed = anchor.add(toCamera.normalize().scale(nearer));
        drawnOn = entity.getId();
        drawnAt = Util.getMillis();
        pose.translate(placed.x, placed.y, placed.z);
        // Upright: turns around the vertical axis only, towards the camera.
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.text(animation.texture));
        // Frame pixels: x right, y down from the anchor pixel.
        float x0 = -animation.anchorX * scale, x1 = (animation.frameW - animation.anchorX) * scale;
        float top = animation.anchorY * scale, bottom = -(animation.frameH - animation.anchorY) * scale;
        float v0 = (float) frame / animation.frames(), v1 = (float) (frame + 1) / animation.frames();
        int light = SpriteSink.FULL_BRIGHT;
        if (animation == RED_HANDS) {
            // A full-frame picture: seen over a foe, a soft oval opening from its middle instead of a hard rectangle.
            RoundSprite.draw(consumer, matrix, x0, x1, bottom, top, v0, v1, 1,
                    RoundSprite.reveal(elapsed, animation.durationMs()), light);
            pose.popPose();
            return;
        }
        // Texture row 0 is the top of the frame.
        consumer.addVertex(matrix, x0, top, 0).setColor(tint).setUv(0, v0).setLight(light);
        consumer.addVertex(matrix, x0, bottom, 0).setColor(tint).setUv(0, v1).setLight(light);
        consumer.addVertex(matrix, x1, bottom, 0).setColor(tint).setUv(1, v1).setLight(light);
        consumer.addVertex(matrix, x1, top, 0).setColor(tint).setUv(1, v0).setLight(light);
        pose.popPose();
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, SkillAnimations::renderOnScreen);
    }

    /** The local player is the target of a STAB-like skill: the animation crosses its own screen, in first person. */
    private static void renderOnScreen(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        long now = Util.getMillis();
        for (Playing playing : ACTIVE) {
            int frame = playing.frame(now);
            if (playing.entityId != mc.player.getId() || !playing.animation.onTarget || frame < 0) {
                continue;
            }
            int width = Math.round(graphics.guiWidth() * playing.animation.screenShare);
            int height = Math.round(width * (float) playing.animation.frameH / playing.animation.frameW);
            // The anchor (where the blade sinks in) on the middle of the screen, where the crosshair is.
            float scale = (float) width / playing.animation.frameW;
            blitFrame(graphics, playing.animation, frame, graphics.guiWidth() / 2 - Math.round(playing.animation.anchorX * scale),
                    graphics.guiHeight() / 2 - Math.round(playing.animation.anchorY * scale), width, height, playing.tint);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = Util.getMillis();
        ACTIVE.removeIf(playing -> now - playing.start >= playing.animation.durationMs());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }
}
