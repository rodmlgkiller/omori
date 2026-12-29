package com.omori.omorimod.skill;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

/**
 * Damage dealt by skills (data/omori/damage_type). All skip the hurt cooldown and are in the tag {@link #IS_SKILL}.
 * Like OMORI's "physical" skills, they can MISS (OMORI's HIT, lowered when HAPPY) and be critical (LUCK, raised when
 * HAPPY), see OmoriCombat; except:
 * <ul>
 *     <li>{@link #SKILL_CRITICAL} is always critical, and {@link #SKILL_PIERCING} is always critical and ignores armor
 *     (STAB while SAD);</li>
 *     <li>{@link #SKILL_CERTAIN} never misses (OMORI's "certain hit" skills: TRICK, PAINFUL TRUTH);</li>
 *     <li>{@link #SKILL_ARMOR_APPLIED} skips armor, already worked out (FINAL STRIKE's cuts);</li>
 *     <li>{@link #SKILL_MISTIMED} is that, never critical, and its damage is shown in grey (a cut of the follow-up FINAL
 *     STRIKE its player did not time: followup/StrikeTiming);</li>
 *     <li>{@link #SKILL_FIXED} ignores armor, is never critical and doesn't vary (SUFFOCATE's fixed damage).</li>
 * </ul>
 */
public final class OmoriDamageTypes {

    public static final ResourceKey<DamageType> SKILL = key("skill");
    public static final ResourceKey<DamageType> SKILL_CRITICAL = key("skill_critical");
    public static final ResourceKey<DamageType> SKILL_PIERCING = key("skill_piercing");
    /** A skill hit whose armor reduction was already worked out (FINAL STRIKE's cuts share one). */
    public static final ResourceKey<DamageType> SKILL_ARMOR_APPLIED = key("skill_armor_applied");
    /** A cut of the follow-up FINAL STRIKE its player did not time: its armor worked out too, never critical ({@link #NEVER_CRITICAL}). */
    public static final ResourceKey<DamageType> SKILL_MISTIMED = key("skill_mistimed");
    /**
     * A cut of FRENZY's (followup/HappyFollowUps): its armor worked out too (the whole of its cuts' once, as FINAL STRIKE's),
     * and it never misses ({@link #CERTAIN_HIT}: its player hit its mark for it); critical or not as any hit.
     */
    public static final ResourceKey<DamageType> SKILL_FRENZY = key("skill_frenzy");
    public static final ResourceKey<DamageType> SKILL_CERTAIN = key("skill_certain");
    /**
     * A blow of MEMENTO MORI's (followup/MementoMori): its armor worked out too (the whole of its blows' once), it never
     * misses ({@link #CERTAIN_HIT}), and it is a critical hit's worth already ({@link #CRITICAL_COUNTED}).
     */
    public static final ResourceKey<DamageType> SKILL_MEMENTO = key("skill_memento");
    public static final ResourceKey<DamageType> SKILL_FIXED = key("skill_fixed");
    /** Fixed damage that never misses either (the TOYS JACKS, RUBBER BAND, BIG RUBBER BAND). */
    public static final ResourceKey<DamageType> SKILL_FIXED_CERTAIN = key("skill_fixed_certain");
    /** A glitch's (TV GIRL's STRUCTURE CRACKER failing): exactly what it says, nothing in the way of it ({@link #EXACT}). */
    public static final ResourceKey<DamageType> GLITCH = key("glitch");
    /**
     * One of STRANGER's vines (stranger/WiltedVines): after OMORI's DEFENSE already (stats/OmoriArmor#formulaHit), and
     * struck whatever the hurt cooldown (minecraft:bypasses_cooldown).
     */
    public static final ResourceKey<DamageType> WILTED_VINES = key("wilted_vines");
    /** A prick of STRANGER's cactus (stranger/StrangerCactus): after OMORI's DEFENSE already too. */
    public static final ResourceKey<DamageType> CACTUS = key("cactus");
    /** A petal of STRANGER's sunflowers (stranger/StrangerPetal): after OMORI's DEFENSE already. */
    public static final ResourceKey<DamageType> PETAL = key("petal");
    /** One of STRANGER's gladioli (stranger/Gladius): nothing of armor or DEFENSE takes any of it away. */
    public static final ResourceKey<DamageType> GLADIUS = key("gladius");
    /** A row of STRANGER's tulips coming up under one (stranger/Tulips): after OMORI's DEFENSE already. */
    public static final ResourceKey<DamageType> TULIPS = key("tulips");
    /** STRANGER's roses' thorns digging into one wrapped by them as they attack (stranger/Roses): after DEFENSE already. */
    public static final ResourceKey<DamageType> ROSE_THORNS = key("rose_thorns");
    /** BASIL's SOMETHING's tendril lashing down with STRANGER (its second phase, stranger/StrangerDuel): after DEFENSE. */
    public static final ResourceKey<DamageType> LASH = key("lash");
    /**
     * A blow of the clash with STRANGER (stranger/StrangerDuel): OMORI's slash across it, or its shears' stab. Exactly what
     * it says: no armor nor DEFENSE takes any of it away ({@link #EXACT}).
     */
    public static final ResourceKey<DamageType> DUEL = key("duel");
    public static final TagKey<DamageType> IS_SKILL = tag("skill");
    /** Skill hits that are always critical ({@link #SKILL_CRITICAL}, {@link #SKILL_PIERCING}: STAB). */
    public static final TagKey<DamageType> ALWAYS_CRITICAL = tag("always_critical");
    /** Skill hits that are never critical, whatever their OMORI's LUCK ({@link #SKILL_MISTIMED}). */
    public static final TagKey<DamageType> NEVER_CRITICAL = tag("never_critical");
    /**
     * Skill hits that are a critical hit's worth already: shown and heard as one, made no more of by it, nor by their
     * OMORI's LUCK ({@link #SKILL_MEMENTO}).
     */
    public static final TagKey<DamageType> CRITICAL_COUNTED = tag("critical_counted");
    /** Skill hits that never miss. */
    public static final TagKey<DamageType> CERTAIN_HIT = tag("certain_hit");
    /** Skill hits of a fixed amount: never critical, no variance. */
    public static final TagKey<DamageType> FIXED_DAMAGE = tag("fixed_damage");
    /**
     * Damage of an exact amount: no armor, resistance or hurt cooldown in its way (vanilla's tags), and none of OMORI's
     * combat rules change it (variance, emotions, SNO CONE, the JUICE share when SAD): OmoriCombat.
     */
    public static final TagKey<DamageType> EXACT = tag("exact");

    private OmoriDamageTypes() {
    }

    private static ResourceKey<DamageType> key(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, path));
    }

    private static TagKey<DamageType> tag(String path) {
        return TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, path));
    }

    /** A skill hit by {@code caster} (credited to it, like a melee hit). */
    public static DamageSource source(Entity caster, ResourceKey<DamageType> type) {
        return new DamageSource(caster.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), caster);
    }

    /** A vine of {@code stranger}'s: credited to it, but no blow of its hand's (no GARDEN SHEARS' cut nor sound). */
    public static DamageSource wiltedVines(Entity stranger) {
        return new DamageSource(stranger.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(WILTED_VINES),
                null, stranger);
    }

    /** A prick of {@code cactus}, {@code stranger}'s (null: nobody's any more). */
    public static DamageSource cactus(Entity cactus, Entity stranger) {
        return new DamageSource(cactus.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CACTUS),
                cactus, stranger);
    }

    /** A petal of {@code stranger}'s sunflowers ({@code stranger} null: nobody's any more). */
    public static DamageSource petal(Entity petal, Entity stranger) {
        return new DamageSource(petal.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PETAL),
                petal, stranger);
    }

    /** A gladiolus of {@code stranger}'s: credited to it, but no blow of its hand's. */
    public static DamageSource gladius(Entity stranger) {
        return new DamageSource(stranger.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(GLADIUS),
                null, stranger);
    }

    /** A row of {@code stranger}'s tulips coming up: credited to it, but no blow of its hand's. */
    public static DamageSource tulips(Entity stranger) {
        return new DamageSource(stranger.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TULIPS),
                null, stranger);
    }

    /** The thorns of {@code stranger}'s roses, wrapped round whom they hurt. */
    public static DamageSource roseThorns(Entity stranger) {
        return new DamageSource(stranger.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ROSE_THORNS),
                null, stranger);
    }

    /** The tendril of BASIL's SOMETHING round {@code stranger}: credited to it, but no blow of its hand's. */
    public static DamageSource lash(Entity stranger) {
        return new DamageSource(stranger.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(LASH),
                null, stranger);
    }

    /** A blow of the clash, {@code from}'s (OMORI's slash, STRANGER's stab). */
    public static DamageSource duel(Entity from) {
        return new DamageSource(from.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DUEL), from);
    }

    /** A glitch's damage (nobody's). */
    public static DamageSource glitch(net.minecraft.world.level.Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(GLITCH));
    }
}
