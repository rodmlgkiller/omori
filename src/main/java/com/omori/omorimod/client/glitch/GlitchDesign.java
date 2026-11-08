package com.omori.omorimod.client.glitch;

import com.omori.omorimod.glitch.GlitchBugBunny;
import com.omori.omorimod.glitch.GlitchKind;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How one glitch looks, all from its seed (the same on every client):
 * <ul>
 *     <li>which drawing of its OMORI enemy (its own, its "?" one, upside down, the small one off the map), and which
 *     skin of its mob (now and then another mob's, that doesn't fit it);</li>
 *     <li>where it is cut between the two: left and right, top and bottom, front and back, slanted, or in stripes,
 *     and which half is which;</li>
 *     <li>how it is stretched, how thick and round the drawing is made, how coarse;</li>
 *     <li>how it glitches: how often, how torn, how far it jerks, its colour ghosts, the halves swapping, the
 *     missing-texture squares (the pictures' own corruption: GlitchTextures).</li>
 * </ul>
 */
final class GlitchDesign {

    /** The OMORI drawings of a kind (textures/entity/glitch/; "_small": the one walking on the map), the first its own. */
    static String[] sprites(GlitchKind kind) {
        return switch (kind) {
            case SPROUT_MOLE -> new String[]{"sprout_mole", "sprout_mole_question", "sprout_mole_questionmark", "sprout_mole_small"};
            case FOREST_BUNNY -> new String[]{"forest_bunny", "forest_bunny_question", "forest_bunny_upside_down", "forest_bunny_small"};
            case DUST_BUNNY -> new String[]{"dust_bunny", "dust_bunny_small"};
            case GINGERDEAD_MAN -> new String[]{"gingerdead_man"};
            case BUG_BUNNY -> new String[]{"bug_bunny", "bug_bunny_small"};
            case POTTED_PLANT -> new String[]{"potted_plant"};
            case GHOST_BUNNY -> new String[]{"ghost_bunny", "ghost_bunny_small"};
            case REVERSE_MERMAID -> new String[]{"reverse_mermaid"};
            case SQUIZZARD -> new String[]{"squizzard"};
            case WATERMELON_MIMIC -> new String[]{"watermelon_mimic"};
            case SHADY_MOLE -> new String[]{"shady_mole"};
            case RABBIT -> new String[]{"rabbit"};
            case FISH_BUNNY -> new String[]{"fish_bunny"};
            case MUSSEL -> new String[]{"mussel"};
            case SHARK_FIN -> new String[]{"shark_fin"};
            case SNALEY -> new String[]{"snaley"};
        };
    }

    private static final String[] SHULKER_COLOURS = {"", "_white", "_orange", "_magenta", "_light_blue", "_yellow", "_lime", "_pink",
            "_gray", "_light_gray", "_cyan", "_purple", "_blue", "_brown", "_green", "_red", "_black"};

    /** A kind's mob's skins (the vex's second: charging; the spider's: its venomous one). */
    static ResourceLocation[] skins(GlitchKind kind) {
        return switch (kind) {
            case SPROUT_MOLE -> new ResourceLocation[]{mc("creeper/creeper")};
            case FOREST_BUNNY -> new ResourceLocation[]{mc("rabbit/brown"), mc("rabbit/white"), mc("rabbit/black"), mc("rabbit/gold"),
                    mc("rabbit/salt"), mc("rabbit/white_splotched"), mc("rabbit/toast"), mc("rabbit/caerbannog")};
            case DUST_BUNNY -> new ResourceLocation[]{mc("slime/slime")};
            case GINGERDEAD_MAN -> new ResourceLocation[]{mc("zombie/husk")};
            case BUG_BUNNY -> new ResourceLocation[]{mc("spider/spider"), mc("spider/cave_spider")};
            case POTTED_PLANT -> new ResourceLocation[]{mc("skeleton/bogged")};
            case GHOST_BUNNY -> new ResourceLocation[]{mc("illager/vex"), mc("illager/vex_charging")};
            case REVERSE_MERMAID -> new ResourceLocation[]{mc("zombie/drowned")};
            case SQUIZZARD -> new ResourceLocation[]{mc("witch")};
            case WATERMELON_MIMIC -> java.util.Arrays.stream(SHULKER_COLOURS).map(c -> mc("shulker/shulker" + c)).toArray(ResourceLocation[]::new);
            case SHADY_MOLE -> new ResourceLocation[]{mc("illager/pillager")};
            case RABBIT -> new ResourceLocation[]{mc("enderman/enderman")};
            case FISH_BUNNY -> new ResourceLocation[]{mc("fish/pufferfish")};
            case MUSSEL -> new ResourceLocation[]{mc("turtle/big_sea_turtle")};
            case SHARK_FIN -> new ResourceLocation[]{mc("dolphin")};
            case SNALEY -> new ResourceLocation[]{mc("squid/glow_squid"), mc("squid/squid")};
        };
    }

    private static final Map<Long, GlitchDesign> MADE = new ConcurrentHashMap<>();

    final GlitchKind kind;
    final int seed;
    final String sprite;
    final boolean small;
    /** Its skin's index in skins(kind), or -1 for a wrong one ({@link #wrongSkin}). */
    final int skin;
    @Nullable
    final ResourceLocation wrongSkin;
    /** The cut: along this axis, at these shares of the glitch's reach along it; band 0 OMORI's (first 1) or the mob's (0). */
    final Vector3f axis;
    final float[] cuts;
    final int first;
    final float stretchX, stretchY, stretchZ;
    /** The drawing: how deep (share of the mob's depth), how round (share of its half size), how many pixels high at most. */
    final float depth, round;
    final int pixels;
    /** Glitching: chance a moment (3 ticks) glitches; most tears then, how far they go (blocks); its jerks (blocks). */
    final float burst;
    final int tearsMost;
    final float tearReach, jerk;
    /** In a glitch: chance of colour ghosts, of the halves swapping, of one half taking all, of missing-texture squares. */
    final float ghosts, swaps, takeover, missing;
    /** How far the cut wanders in a glitch (share of the reach). */
    final float drift;

    private GlitchDesign(GlitchKind kind, int seed) {
        this.kind = kind;
        this.seed = seed;
        Random random = new Random(seed * 0x9E3779B97F4A7C15L + kind.ordinal());
        String[] all = sprites(kind);
        String[] battle = java.util.Arrays.stream(all).filter(s -> !s.endsWith("_small")).toArray(String[]::new);
        String[] map = java.util.Arrays.stream(all).filter(s -> s.endsWith("_small")).toArray(String[]::new);
        // The small one (off the map) one time in five, if it has one; otherwise the battle drawings, its own the most.
        if (map.length > 0 && random.nextFloat() < 0.2F) {
            sprite = map[random.nextInt(map.length)];
        } else {
            sprite = battle[random.nextFloat() < 0.55F ? 0 : random.nextInt(battle.length)];
        }
        small = sprite.endsWith("_small");
        ResourceLocation[] skins = skins(kind);
        if (random.nextFloat() < 0.08F) {
            // Another mob's skin, not made for this one.
            GlitchKind[] kinds = GlitchKind.values();
            ResourceLocation[] other = skins(kinds[(kind.ordinal() + 1 + random.nextInt(kinds.length - 1)) % kinds.length]);
            wrongSkin = other[random.nextInt(other.length)];
            skin = -1;
        } else {
            wrongSkin = null;
            skin = kind == GlitchKind.BUG_BUNNY ? (GlitchBugBunny.venomous(seed) ? 1 : 0)
                    : kind == GlitchKind.GHOST_BUNNY ? 0 : random.nextInt(skins.length);
        }
        float layout = random.nextFloat();
        if (layout < 0.3F) {
            axis = new Vector3f(1, 0, 0);
            cuts = new float[]{0.5F + (random.nextFloat() - 0.5F) * 0.16F};
        } else if (layout < 0.48F) {
            axis = new Vector3f(0, 1, 0);
            cuts = new float[]{0.35F + random.nextFloat() * 0.35F};
        } else if (layout < 0.58F) {
            axis = new Vector3f(0, 0, 1);
            cuts = new float[]{0.5F + (random.nextFloat() - 0.5F) * 0.2F};
        } else if (layout < 0.78F) {
            float angle = (25 + random.nextFloat() * 40) * (random.nextBoolean() ? 1 : -1) * (float) Math.PI / 180;
            axis = new Vector3f((float) Math.cos(angle), (float) Math.sin(angle), 0);
            cuts = new float[]{0.5F + (random.nextFloat() - 0.5F) * 0.2F};
        } else {
            axis = random.nextBoolean() ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            int n = 2 + random.nextInt(3);
            cuts = new float[n];
            for (int i = 0; i < n; i++) {
                cuts[i] = (i + 1F) / (n + 1) + (random.nextFloat() - 0.5F) * 0.5F / (n + 1);
            }
        }
        first = random.nextInt(2);
        // Stretched its own way, never past its hitbox: its longest way fills it, the others less.
        float sx = 0.8F + random.nextFloat() * 0.2F, sy = 0.8F + random.nextFloat() * 0.2F, sz = 0.8F + random.nextFloat() * 0.2F;
        float most = Math.max(sx, Math.max(sy, sz));
        stretchX = sx / most;
        stretchY = sy / most;
        stretchZ = sz / most;
        // Rounded only towards its outline: its front mostly flat, the drawing whole on it.
        depth = 0.4F + random.nextFloat() * 0.55F;
        round = 0.12F + random.nextFloat() * 0.33F;
        pixels = small ? 64 : new int[]{40, 56, 72}[random.nextInt(3)];
        // Calm ones and wild ones.
        float wild = random.nextFloat();
        burst = 0.04F + wild * wild * 0.3F;
        tearsMost = 1 + random.nextInt(2 + (int) (wild * 4));
        tearReach = 0.06F + random.nextFloat() * 0.25F;
        jerk = random.nextFloat() < 0.5F ? 0 : 0.02F + random.nextFloat() * 0.06F;
        ghosts = random.nextFloat() * 0.8F;
        swaps = random.nextFloat() * 0.4F;
        takeover = random.nextFloat() * 0.15F;
        missing = random.nextFloat() < 0.35F ? 0.1F + random.nextFloat() * 0.3F : 0;
        drift = random.nextFloat() * 0.25F;
    }

    static GlitchDesign of(GlitchKind kind, int seed) {
        return MADE.computeIfAbsent((long) kind.ordinal() << 32 | seed & 0xFFFFFFFFL, k -> new GlitchDesign(kind, seed));
    }

    /** Its mob's skin now (the vex's while charging). */
    ResourceLocation skin(boolean charging) {
        if (wrongSkin != null) {
            return wrongSkin;
        }
        ResourceLocation[] skins = skins(kind);
        return charging && kind == GlitchKind.GHOST_BUNNY ? skins[1] : skins[skin];
    }

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace("textures/entity/" + path + ".png");
    }
}
