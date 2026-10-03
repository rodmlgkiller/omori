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
 * Damage dealt by skills (data/omori/damage_type). Both skip the hurt cooldown, so a skill always lands;
 * {@link #SKILL_PIERCING} also ignores armor (STAB while SAD). Both are in the tag {@link #IS_SKILL}.
 */
public final class OmoriDamageTypes {

    public static final ResourceKey<DamageType> SKILL = key("skill");
    public static final ResourceKey<DamageType> SKILL_PIERCING = key("skill_piercing");
    public static final TagKey<DamageType> IS_SKILL =
            TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "skill"));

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
