package com.omori.omorimod.twoside;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Others;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.stats.OmoriCombat;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import javax.annotation.Nullable;

/**
 * What the settings of OMORI's enemies (omori-foes.toml) make of OMORI? (MirrorOmori): what its blows take, what it feels of
 * others', what it gets back. A player to the game and none of their mobs (foe/OmoriFoe), it is seen to here; how soon it does
 * each thing, by its own (MirrorBrain). With nothing set nothing is done.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class MirrorRules {

    /** Whether what gives it HEART back now is something out of its POCKET. */
    private static boolean eating;

    private MirrorRules() {
    }

    public static FoeRules rules() {
        return FoeRules.of(StrangerSheets.MIRROR);
    }

    /** One of its snacks eaten, and whether it was. */
    static boolean eats(MirrorOmori self, PocketItem item) {
        eating = true;
        try {
            return PocketUtil.eatFromPocket(self, item);
        } finally {
            eating = false;
        }
    }

    private static boolean other(@Nullable Entity entity) {
        return entity instanceof Player player && !JuiceUtil.isOmori(player);
    }

    /** How many times what it takes as it comes a blow of its takes of that one (0: it is none at all). */
    private static float harder(MirrorOmori by, LivingEntity target, DamageSource source) {
        FoeRules rules = rules();
        return other(target) && rules.others() == Others.IGNORES ? 0
                : rules.times(FoeStat.DAMAGE) * rules.power(by.brain().blow(source)) * (other(target) ? rules.times(FoeStat.OTHERS_DAMAGE) : 1);
    }

    /** What is left of a hit of that one's (null: nobody's) once what it does not feel of it is taken off. */
    private static float felt(@Nullable Entity by) {
        return (1 - rules().times(FoeStat.DEFENSE)) * (other(by) ? rules().times(FoeStat.OTHERS_HITS) : 1);
    }

    /**
     * How many times what it takes as it comes a blow of its, or one on it, takes as it is set (1: as it comes, or none of the
     * two is one of it). The least of an OMORI's basic hit is as many times as much (OmoriCombat#onBasicHit).
     */
    public static float times(DamageSource source, LivingEntity target) {
        float times = 1;
        if (source.getEntity() instanceof MirrorOmori by && target != by) {
            times = harder(by, target, source);
        }
        if (target instanceof MirrorOmori mirror && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            times *= felt(source.getEntity()) / mirror.heartScale();
        }
        return times;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onComing(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof MirrorOmori by && event.getEntity() != by && harder(by, event.getEntity(), event.getSource()) <= 0) {
            event.setCanceled(true);
        }
    }

    /** (Past armor and DEFENSE, and before PLOT ARMOR: OmoriCombat.) */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingDamageEvent.Pre event) {
        float times = times(event.getSource(), event.getEntity());
        if (times != 1) {
            event.setNewDamage(event.getNewDamage() * times);
        }
    }

    /** (Of HEART over a player's: told as much as it takes of it.) */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTaken(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof MirrorOmori mirror && mirror.heartScale() > 1 && event.getNewDamage() > 0) {
            OmoriCombat.showAs(mirror, event.getNewDamage() * mirror.heartScale());
        }
    }

    /** HEART given back to it: as much more or less as it has more or less of it; of its snacks', as they are set. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHealed(LivingHealEvent event) {
        if (event.getEntity() instanceof MirrorOmori mirror) {
            float times = rules().times(FoeStat.HEART) * (eating ? rules().power(StrangerSheets.MIRROR_SNACKS) : 1) / mirror.heartScale();
            if (times != 1) {
                event.setAmount(event.getAmount() * times);
            }
        }
    }
}
