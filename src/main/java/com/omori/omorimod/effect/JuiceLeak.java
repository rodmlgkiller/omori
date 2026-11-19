package com.omori.omorimod.effect;

import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceDropEntity;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * JUICE LEAK ({@link ModEffects#JUICE_LEAK}; the user's, of a SAD OMORI's DEFENSIVE RECOVERY and STABBING STANCE,
 * followup/SadFollowUps: "un nuevo effecto llamado \"juice leak\" con particulas azules por 20 segundos ... cada 2 segundos
 * el jugador soltara particulas de juice al suelo parecido a como funciona el sangrado y perdera un 10% de su juice
 * maximo, si no tiene juice suficiente se consumira la saturacion de su barra de comida a una conversion de 1 saturacion
 * = 1 de juice, si el jugador tampoco tiene saturacion el efecto no hara nada").
 * <p>
 * Every {@link #EVERY} ticks of it, whoever has it loses {@link #SHARE} of all the JUICE it can hold (a whole point at
 * the least): out of the JUICE it has; what it has not got of that, a player pays out of its food's saturation, a point
 * for a point; with neither, nothing happens. What it loses falls out of it as drops of JUICE (juice/JuiceDropEntity:
 * {@link #DROP_MOST} points each at most, as many as it takes: one with a great deal of HEART holds as much JUICE, so a
 * warden's fifty are ten drops of five), thrown every way, which lie on the ground for omori players to take up. Heard
 * (OMORI's own wet sounds) and seen (its number over it, small drops thrown with them). Between those, a small drop
 * falls from it now and then. One that can't be hurt at all (a player in creative) does not leak.
 */
public final class JuiceLeak {

    /** How often it loses JUICE (ticks), and how much of all it can hold. */
    public static final int EVERY = 40;
    public static final float SHARE = 0.1F;
    /** How long it is given for (ticks: the user's twenty seconds), and the most it can be added up to (forty-five). */
    public static final int TICKS = 20 * 20, MOST = 20 * 45;
    /** How much JUICE a drop of it on the ground is at most; and how many drops fall at once at most (what is over that is lost). */
    public static final int DROP_MOST = 5, DROPS_MOST = 40;
    /** Between those: a small drop from it this often (ticks). */
    private static final int DRIPS_EVERY = 4;
    /** When each that leaks loses JUICE next (its level's time). */
    private static final Map<LivingEntity, Long> NEXT = new WeakHashMap<>();
    /** For tests: how many times each has lost anything to it so far, and the last time: how much JUICE, how much saturation, in how many drops. */
    private static final Map<LivingEntity, float[]> LEAKED = new WeakHashMap<>();

    private JuiceLeak() {
    }

    /** Whether that one can leak at all: not what can't be hurt, nor a thing that only stands there. */
    public static boolean leaks(LivingEntity entity) {
        return !(entity instanceof ArmorStand) && !spared(entity);
    }

    private static boolean spared(LivingEntity entity) {
        return entity.isInvulnerable() || entity instanceof Player player && (player.getAbilities().invulnerable || player.isSpectator());
    }

    /** Whether that one has no JUICE left (a SAD OMORI's STABBING STANCE lands harder on it). */
    public static boolean dry(LivingEntity entity) {
        return JuiceUtil.get(entity).current() <= 0;
    }

    /** JUICE LEAK given to that one for {@code ticks} (it keeps what it has of it, if that is longer). */
    public static void give(LivingEntity to, @Nullable Entity by, int ticks) {
        if (leaks(to)) {
            to.addEffect(new MobEffectInstance(ModEffects.JUICE_LEAK, ticks, 0), by);
        }
    }

    /**
     * JUICE LEAK for {@code ticks} more: added to what that one has of it, {@code most} at most (the user's: "si la entidad
     * ya tiene el effecto le suma 20 segundos al contador, hasta un maximo de 45 segundos"). How long it has it for now.
     */
    public static int add(LivingEntity to, @Nullable Entity by, int ticks, int most) {
        if (!leaks(to)) {
            return 0;
        }
        MobEffectInstance has = to.getEffect(ModEffects.JUICE_LEAK);
        int left = has == null ? 0 : has.getDuration(), now = Math.max(left, Math.min(most, left + ticks));
        to.addEffect(new MobEffectInstance(ModEffects.JUICE_LEAK, now, 0), by);
        return now;
    }

    /** A tick of it for one that has it (the effect's own: the server's). */
    static void tick(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive()) {
            return;
        }
        long now = level.getGameTime();
        Long next = NEXT.get(entity);
        // (Counted from when it was given: the first loss two seconds after, whatever is added to it meanwhile. One that
        // had it before, long ago: from now again.)
        if (next == null || now > next + EVERY) {
            NEXT.put(entity, now + EVERY - 1);
            return;
        }
        if (now >= next) {
            NEXT.put(entity, next + EVERY);
            leak(level, entity);
        } else if (now % DRIPS_EVERY == 0 && !spared(entity) && has(entity)) {
            level.sendParticles(ModParticles.JUICE.get(), entity.getX(), entity.getY() + entity.getBbHeight() * 0.55, entity.getZ(), 1,
                    entity.getBbWidth() * 0.25, entity.getBbHeight() * 0.14, entity.getBbWidth() * 0.25, 0.03);
        }
    }

    /** Whether that one has anything this could take: JUICE, or (a player) its food's saturation. */
    private static boolean has(LivingEntity entity) {
        return JuiceUtil.get(entity).current() > 0 || entity instanceof Player player && player.getFoodData().getSaturationLevel() > 0;
    }

    /** How much JUICE that one loses to it each time: {@link #SHARE} of all it can hold, a whole point at the least. */
    public static int share(LivingEntity entity) {
        return Math.max(1, Math.round(JuiceUtil.get(entity).max() * SHARE));
    }

    /** It loses its share now: out of its JUICE, then (a player) out of its food's saturation; and that falls out of it. */
    private static void leak(ServerLevel level, LivingEntity entity) {
        if (spared(entity)) {
            return;
        }
        Juice juice = JuiceUtil.get(entity);
        int lose = share(entity), fromJuice = Math.min(juice.current(), lose), fromFood = 0;
        if (fromJuice < lose && entity instanceof Player player) {
            FoodData food = player.getFoodData();
            // (A point of saturation for a point of JUICE; what is left of a point at the end of it goes as one.)
            fromFood = Math.min(lose - fromJuice, Mth.ceil(food.getSaturationLevel()));
            if (fromFood > 0) {
                food.setSaturation(Math.max(0, food.getSaturationLevel() - fromFood));
            }
        }
        int all = fromJuice + fromFood;
        if (all <= 0) {
            return;
        }
        if (fromJuice > 0) {
            JuiceUtil.setAndSync(entity, juice.withCurrent(juice.current() - fromJuice));
        }
        // As drops of it on the ground: fives, and what is left over; thrown every way.
        RandomSource random = entity.getRandom();
        Vec3 from = entity.position().add(0, entity.getBbHeight() * 0.55, 0);
        int drops = 0;
        for (int left = all; left > 0 && drops < DROPS_MOST; drops++) {
            int amount = Math.min(DROP_MOST, left);
            left -= amount;
            // (Thrown a little way: to lie round it, a block or two off at the most.)
            double way = random.nextDouble() * Math.PI * 2, fast = 0.04 + random.nextDouble() * 0.09 + entity.getBbWidth() * 0.02;
            JuiceDropEntity.spawn(level, from.add((random.nextDouble() - 0.5) * entity.getBbWidth() * 0.5, (random.nextDouble() - 0.5) * 0.3,
                    (random.nextDouble() - 0.5) * entity.getBbWidth() * 0.5), new Vec3(Math.cos(way) * fast, 0.16 + random.nextDouble() * 0.16, Math.sin(way) * fast),
                    amount, entity.getUUID());
        }
        JuiceLeakSync.leaked(entity);
        float[] leaked = LEAKED.computeIfAbsent(entity, e -> new float[4]);
        leaked[0]++;
        leaked[1] = fromJuice;
        leaked[2] = fromFood;
        leaked[3] = drops;
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), TheAbyss.sound("sad.leak"), SoundSource.NEUTRAL, 0.8F,
                0.9F + random.nextFloat() * 0.25F);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), TheAbyss.sound("something.se.se_droplet"), SoundSource.NEUTRAL, 0.7F,
                1.0F + random.nextFloat() * 0.3F);
        int splash = Math.round(8 + 5 * Math.min(2, entity.getBbWidth() * entity.getBbHeight()));
        level.sendParticles(ModParticles.JUICE.get(), from.x, from.y, from.z, splash, entity.getBbWidth() * 0.3, entity.getBbHeight() * 0.15,
                entity.getBbWidth() * 0.3, 0.13);
    }

    /** For tests: {how many times that one has lost anything to it so far; the last time: how much JUICE, how much saturation, in how many drops}. */
    public static float[] leakedForTests(LivingEntity entity) {
        float[] leaked = LEAKED.get(entity);
        return leaked == null ? new float[4] : leaked.clone();
    }
}
