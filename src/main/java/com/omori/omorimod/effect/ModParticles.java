package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's own particles. */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, OmoriMod.MOD_ID);

    /**
     * Blood (the user's, of BLEEDING: "salgan particulas de sangrado con gravedad de la entidad cayendo al suelo de
     * diferentes angulos"; and of an ANGRY OMORI's stabs and cuts): a small square drop thrown the way it is sent, pulled
     * down, left lying where it lands for a moment (client/BloodParticle).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD = PARTICLES.register("blood", () -> new SimpleParticleType(false));

    /**
     * JUICE (the user's, of JUICE LEAK: "con particulas azules ... soltara particulas de juice al suelo parecido a como
     * funciona el sangrado"): a small square drop in JUICE's own colours, thrown the way it is sent, pulled down, left lying
     * where it lands for a moment (client/JuiceParticle).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> JUICE = PARTICLES.register("juice", () -> new SimpleParticleType(false));

    /**
     * A spark (the user's, of a blow turned aside by a SAD OMORI's knife: "saldran chispas y un sonido de parry metalico"):
     * a small bright square thrown fast the way it is sent, pulled down, gone in a few ticks, from white through yellow to
     * orange (client/SparkParticle).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPARK = PARTICLES.register("spark", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
