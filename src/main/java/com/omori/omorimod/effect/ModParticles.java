package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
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

    /**
     * A bit of the RECITAL STAGE's boards (the user, 2026-12-27: "que las particulas del suelo del escenario sean oak wood
     * sin saturacion y oscurecidas para tener el tono del suelo"), thrown just the way it is sent, a little bigger or
     * smaller each (client/StageDustParticle): from STRANGER's feet as it is pushed back or lands, and (the user,
     * 2026-12-30) wherever something of its breaks up through the floor (stranger/StrangerDust).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STAGE_DUST = PARTICLES.register("stage_dust", () -> new SimpleParticleType(false));

    /**
     * STRANGER's blood (the user, 2026-12-28: "la sangre de stranger es negra"): as BLOOD, but black, a glint on some of
     * it (client/BloodParticle): wherever it bleeds, and drop by drop from its broken head.
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLACK_BLOOD = PARTICLES.register("black_blood", () -> new SimpleParticleType(false));

    /** The blood {@code entity} bleeds. */
    public static SimpleParticleType blood(Entity entity) {
        return com.omori.omorimod.headspace.StrangerPlayer.is(entity.getUUID()) ? BLACK_BLOOD.get() : BLOOD.get();
    }

    private ModParticles() {
    }
}
