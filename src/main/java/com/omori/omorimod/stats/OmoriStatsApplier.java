package com.omori.omorimod.stats;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SyncStatsPayload;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

/**
 * Turns the omori player's current {@link OmoriStats} (level + emotion) into attribute modifiers (permanent, so
 * they are saved with the player and its health is restored correctly on login) and its max juice. Other players
 * get the modifiers removed.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriStatsApplier {

    private static final Logger LOGGER = LogUtils.getLogger();

    static final ResourceLocation HEART = id("heart"), ATTACK = id("attack"), DEFENSE = id("defense");
    private static final ResourceLocation ATTACK_SPEED = id("speed_attack");
    private static final ResourceLocation MOVEMENT_SPEED = id("speed_movement");
    /**
     * What it feels multiplies how fast its attack comes back by itself, once (EmotionEffects#attackSpeed): its SPEED
     * counts for it as it is feeling nothing. (Both used to count, its SPEED as its emotion has it and this on top.)
     */
    private static final ResourceLocation EMOTION_ATTACK_SPEED = id("emotion_attack_speed");
    /** ...and its whole hit, its knife's part too (ANGRY, ENRAGED, FURIOUS: EmotionEffects#attack), its ATK as it is feeling nothing. */
    private static final ResourceLocation EMOTION_ATTACK = id("emotion_attack");
    /** Movement: +-10% per tier of emotion (happy faster, sad slower), as SPEED/1000 alone is barely noticeable. */
    private static final ResourceLocation EMOTION_MOVEMENT_SPEED = id("emotion_movement_speed");

    private record Modifier(Holder<Attribute> attribute, ResourceLocation id) {
    }

    private static final List<Modifier> MODIFIERS = List.of(new Modifier(Attributes.MAX_HEALTH, HEART),
            new Modifier(Attributes.ATTACK_DAMAGE, ATTACK), new Modifier(Attributes.ATTACK_DAMAGE, EMOTION_ATTACK), new Modifier(Attributes.ARMOR, DEFENSE),
            new Modifier(Attributes.ATTACK_SPEED, ATTACK_SPEED), new Modifier(Attributes.ATTACK_SPEED, EMOTION_ATTACK_SPEED),
            new Modifier(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED), new Modifier(Attributes.MOVEMENT_SPEED, EMOTION_MOVEMENT_SPEED));

    /** Minecraft's base max health; HEART replaces it. */
    static final double BASE_MAX_HEALTH = 20;

    private OmoriStatsApplier() {
    }

    /** How many times as fast its attack comes back with that SPEED (half of it counts: x(1 + SPD/200)). */
    static double swings(OmoriStats stats) {
        return Math.max(0.01, 1 + stats.speed() / 200);
    }

    /**
     * Re-applies the stats of the player's current level.
     *
     * @param refill    fill health and juice up to the (new) maximum, e.g. on becoming omori or after respawning
     */
    public static void apply(ServerPlayer player, boolean refill) {
        if (!ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            remove(player);
            return;
        }
        OmoriStats stats = OmoriStats.current(player), unfelt = OmoriStats.unfelt(player);
        EmotionEffects feels = EmotionEffects.of(EmotionUtil.get(player));
        float maxHealthBefore = player.getMaxHealth();

        set(player, Attributes.MAX_HEALTH, HEART, stats.heart() - BASE_MAX_HEALTH, AttributeModifier.Operation.ADD_VALUE);
        // Its hit: its knife's and a tenth of its ATK (as it is feeling nothing), all of it x what it feels (ANGRY...).
        set(player, Attributes.ATTACK_DAMAGE, ATTACK, unfelt.attack() / 10.0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ATTACK_DAMAGE, EMOTION_ATTACK, feels.attack() - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.ARMOR, DEFENSE, stats.defense(), AttributeModifier.Operation.ADD_VALUE);
        // SPEED counts half towards attack speed: x(1 + SPD/200), its SPEED as it is feeling nothing; x what it feels
        // (HAPPY..., SAD...), once.
        set(player, Attributes.ATTACK_SPEED, ATTACK_SPEED, swings(unfelt) - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.ATTACK_SPEED, EMOTION_ATTACK_SPEED, feels.attackSpeed() - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED, stats.speed() / 1000.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.MOVEMENT_SPEED, EMOTION_MOVEMENT_SPEED,
                EmotionEffects.movementBonus(EmotionUtil.get(player)), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        Juice juice = JuiceUtil.get(player);
        if (refill) {
            player.setHealth(player.getMaxHealth());
            JuiceUtil.setAndSync(player, new Juice(stats.juice(), stats.juice()), false);
        } else {
            // Growing a level gives the extra maximum right away instead of leaving the bars emptier.
            float gained = player.getMaxHealth() - maxHealthBefore;
            if (gained > 0 && player.isAlive()) {
                player.setHealth(player.getHealth() + gained);
            }
            int juiceGained = Math.max(0, stats.juice() - juice.max());
            JuiceUtil.setAndSync(player, new Juice(juice.current() + juiceGained, stats.juice()), false);
        }
    }

    private static void remove(ServerPlayer player) {
        for (Modifier modifier : MODIFIERS) {
            AttributeInstance instance = player.getAttribute(modifier.attribute());
            if (instance != null) {
                instance.removeModifier(modifier.id());
            }
        }
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id, double value,
                            AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addOrReplacePermanentModifier(new AttributeModifier(id, value, operation));
        }
    }

    /** Editing omori-server.toml applies to everyone online (OMORI's enemies are the same whatever it says: AsItComes). */
    @SubscribeEvent
    public static void onConfigReload(ModConfigEvent.Reloading event) {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (event.getConfig().getSpec() == OmoriStatsConfig.SPEC && server != null) {
            SyncStatsPayload tables = tables(event.getConfig());
            server.execute(() -> {
                server.getPlayerList().getPlayers().forEach(OmoriStatsApplier::changed);
                if (tables != null) {
                    PacketDistributor.sendToAllPlayers(tables);
                }
            });
        }
    }

    /** The file as it is, for whoever is in from elsewhere. */
    private static SyncStatsPayload tables(ModConfig config) {
        try {
            return new SyncStatsPayload(config.getFileName(), Files.readAllBytes(config.getFullPath()));
        } catch (IOException e) {
            LOGGER.warn("OMORI's stats could not be sent to the players: {}", config.getFileName(), e);
            return null;
        }
    }

    /** The tables are others now: its knife's hit, and its stats; hurt and short of JUICE as much as it was (the same share of each). */
    private static void changed(ServerPlayer player) {
        if (!ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            return;
        }
        float hurt = player.getHealth() / Math.max(1, player.getMaxHealth());
        Juice had = JuiceUtil.get(player);
        KnifeRules.refreshMainHandModifiers(player);
        apply(player, false);
        if (player.isAlive()) {
            player.setHealth(Math.max(1, Math.min(1, hurt) * player.getMaxHealth()));
        }
        Juice has = JuiceUtil.get(player);
        JuiceUtil.setAndSync(player, has.withCurrent(had.max() <= 0 ? has.max() : Math.round(has.max() * Math.min(1, had.current() / (float) had.max()))), false);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, path);
    }
}
