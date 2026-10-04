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
 * Damage dealt by skills (data/omori/damage_type). All skip the hurt cooldown and never miss, so a skill always lands;
 * {@link #SKILL_CRITICAL} is always critical, and {@link #SKILL_PIERCING} is always critical and ignores armor (STAB
 * while SAD). All are in the tag {@link #IS_SKILL}.
 */
public final class OmoriDamageTypes {

    public static final ResourceKey<DamageType> SKILL = key("skill");
    public static final ResourceKey<DamageType> SKILL_CRITICAL = key("skill_critical");
    public static final ResourceKey<DamageType> SKILL_PIERCING = key("skill_piercing");
    /** A skill hit whose armor reduction was already worked out (FINAL STRIKE's cuts share one): armor is skipped. */
    public static final ResourceKey<DamageType> SKILL_ARMOR_APPLIED = key("skill_armor_applied");
    public static final TagKey<DamageType> IS_SKILL =
            TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "skill"));
    /** Skill hits that are always critical ({@link #SKILL_CRITICAL}, {@link #SKILL_PIERCING}: STAB). */
    public static final TagKey<DamageType> ALWAYS_CRITICAL =
            TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "always_critical"));

    private OmoriDamageTypes() {
    }

    private static ResourceKey<DamageType> key(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, path));
    }

    /** A skill hit by {@code caster} (credited to it, like a melee hit). */
    public static DamageSource source(Entity caster, ResourceKey<DamageType> type) {
        return new DamageSource(caster.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), caster);
    }
}
