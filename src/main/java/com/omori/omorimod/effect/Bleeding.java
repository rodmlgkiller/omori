package com.omori.omorimod.effect;

import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * BLEEDING ({@link ModEffects#BLEEDING}; the user's, of LACERATION, followup/AngryFollowUps: "las entidades golpeadas por
 * el ataque recibiran el efecto bleeding por 30 segundos que hara con sonidos custon a tu eleccion que cada 2 segundos
 * pierda un 15% de su vida actual ignorando encantamientos de proteccion y cualquier otra resistencia y salgan particulas
 * de sangrado con gravedad de la entidad cayendo al suelo de diferentes angulos"; and later, with what LACERATION's took
 * of a husk measured, 913 of its 1000 HEART in its thirty seconds: "El efecto de bleeding debe hacer un 10%de la vida
 * actual como daño": a tenth each time, which is 79 hundredths of it in thirty seconds;
 * and, 2026-12-24, "limita el daño del efecto sangrado a 15 de daño [...] que se pueda configurar en la config":
 * OmoriStatsConfig#bleedingMost).
 * <p>
 * Every {@link #EVERY} ticks of it, whoever has it loses {@link #SHARE} of the HEART it has left, and nothing stands in
 * the way of that: it is taken from it as it is (no armor, no enchantment, no effect, none of OMORI's own rules of what
 * a hit is: it is no hit), heard (OMORI's own wet sounds) and seen (its number over it, drops of blood thrown out of it
 * every way, falling to the ground). Never all it has: it does not die of this alone. Between those, drops fall from it.
 * One that can't be hurt at all (a player in creative) does not bleed.
 */
public final class Bleeding {

    /** How often it loses HEART (ticks), and how much of what it has left. */
    public static final int EVERY = 40;
    public static final float SHARE = 0.1F;
    /** Between those: a drop from it this often (ticks). */
    private static final int DRIPS_EVERY = 5;
    /** For tests: how many times each has lost HEART to it so far, and how much the last time. */
    private static final Map<LivingEntity, float[]> BLED = new WeakHashMap<>();

    private Bleeding() {
    }

    /** A tick of it for one that has it (the effect's own: the server's). */
    static void tick(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive()) {
            return;
        }
        MobEffectInstance has = entity.getEffect(ModEffects.BLEEDING);
        if (has == null) {
            return;
        }
        // (Counted by what is left of it: the first loss two seconds after it is given, the last as it ends.)
        int left = has.isInfiniteDuration() ? entity.tickCount : has.getDuration();
        if (Math.floorMod(left, EVERY) == 1) {
            bleed(level, entity);
        } else if (left % DRIPS_EVERY == 0 && !spared(entity)) {
            level.sendParticles(ModParticles.blood(entity), entity.getX(), entity.getY() + entity.getBbHeight() * 0.55, entity.getZ(), 1,
                    entity.getBbWidth() * 0.25, entity.getBbHeight() * 0.12, entity.getBbWidth() * 0.25, 0.035);
        }
    }

    private static boolean spared(LivingEntity entity) {
        return entity.isInvulnerable() || entity instanceof Player player && (player.getAbilities().invulnerable || player.isSpectator());
    }

    /**
     * What it loses with {@code has} HEART left: {@link #SHARE} of it, never more than the config says (of the HEART it is said
     * to have: one with more than Minecraft lets it have loses as much less of what it has there, OmoriFoe#heartScale; of an
     * OMORI's with other tables, the share of it that is of the HEART it would have: stats/AsItComes).
     */
    public static float loses(LivingEntity entity, float has) {
        return Math.min(has * SHARE, com.omori.omorimod.stats.OmoriStatsConfig.bleedingMost() * com.omori.omorimod.stats.AsItComes.heartTimes(entity)
                / heartScale(entity));
    }

    private static float heartScale(LivingEntity entity) {
        return entity instanceof OmoriFoe foe ? foe.heartScale()
                : entity instanceof com.omori.omorimod.twoside.MirrorOmori mirror ? mirror.heartScale()
                : com.omori.omorimod.stranger.StrangerFight.fought(entity) ? com.omori.omorimod.stranger.StrangerFight.heartScale() : 1;
    }

    /** It loses {@link #loses} of the HEART it has left, now. */
    private static void bleed(ServerLevel level, LivingEntity entity) {
        if (spared(entity)) {
            return;
        }
        float has = entity.getHealth(), lost = loses(entity, has);
        // (STRANGER's first phase: not under its floor.)
        if (entity instanceof com.omori.omorimod.headspace.StrangerPlayer stranger) {
            lost = com.omori.omorimod.stranger.StrangerFight.floored(stranger, lost);
        }
        if (lost <= 0) {
            return;
        }
        entity.setHealth(has - lost);
        float[] bled = BLED.computeIfAbsent(entity, e -> new float[2]);
        bled[0]++;
        bled[1] = lost;
        // Seen to be hurt (red for a moment, its own cry), its number over it, heard, and its blood thrown out of it.
        level.broadcastDamageEvent(entity, entity.damageSources().generic());
        Popups.showAround(entity, Popup.HP_DAMAGE, Popup.displayAmount(lost * heartScale(entity)));
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), TheAbyss.sound("angry.bleed"), SoundSource.NEUTRAL, 0.85F,
                0.9F + entity.getRandom().nextFloat() * 0.25F);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), TheAbyss.sound("something.se.se_droplet"), SoundSource.NEUTRAL, 0.6F,
                0.8F + entity.getRandom().nextFloat() * 0.3F);
        int drops = Math.round(10 + 6 * Math.min(2, entity.getBbWidth() * entity.getBbHeight()));
        level.sendParticles(ModParticles.blood(entity), entity.getX(), entity.getY() + entity.getBbHeight() * 0.55, entity.getZ(), drops,
                entity.getBbWidth() * 0.3, entity.getBbHeight() * 0.15, entity.getBbWidth() * 0.3, 0.14);
    }

    /** For tests: {how many times that one has lost HEART to it so far, how much the last time}. */
    public static float[] bledForTests(LivingEntity entity) {
        float[] bled = BLED.get(entity);
        return bled == null ? new float[2] : bled.clone();
    }
}
