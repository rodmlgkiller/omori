package com.omori.omorimod.balance;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.ShinyKnifeItem;
import com.omori.omorimod.mixin.LivingEntityAccessor;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a player holds and wears taken as the loadout (BalanceScreen's "copy mine", /omoribalance copy): its things, and the
 * levels of Sharpness and Protection on them. And, as a weapon or an armor of some mods is not what its kind says of itself
 * (put together of parts, made better one by one, with that mod's own enchantments), what that player really comes to as it
 * is now, as the game itself would reckon a hit of its: whatever of that is not what its things say is written by hand.
 * What it was given to drink does not count, nor what this mod gives.
 */
public final class Worn {

    private static final Logger LOGGER = LogUtils.getLogger();
    /** Less than that from what its things say is the same. */
    private static final double SAME = 0.005;

    private Worn() {
    }

    /** (An OMORI's knife is not a player's weapon: none.) */
    public static Loadout of(Player player) {
        ItemStack held = player.getMainHandItem();
        boolean knife = held.getItem() instanceof ShinyKnifeItem;
        List<Item> armor = new ArrayList<>();
        List<Integer> protection = new ArrayList<>();
        for (EquipmentSlot slot : Loadout.PIECES) {
            ItemStack piece = player.getItemBySlot(slot);
            armor.add(piece.isEmpty() ? Items.AIR : piece.getItem());
            protection.add(level(piece, Enchantments.PROTECTION));
        }
        Loadout things = new Loadout(knife ? Items.AIR : held.getItem(), knife ? 0 : level(held, Enchantments.SHARPNESS), armor, protection);
        if (knife || things.bare()) {
            return things;
        }
        Gear says = things.says(), is = now(player, held, says);
        Map<Gear.Stat, Double> byHand = new EnumMap<>(Gear.Stat.class);
        for (Gear.Stat stat : Gear.Stat.values()) {
            if (Math.abs(is.get(stat) - says.get(stat)) > SAME) {
                byHand.put(stat, stat.within(is.get(stat)));
            }
        }
        return things.with(byHand);
    }

    private static int level(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        return stack.getEnchantments().entrySet().stream().filter(entry -> entry.getKey().is(enchantment)).mapToInt(Map.Entry::getValue).max().orElse(0);
    }

    /** What that player comes to now: its own attributes and, its server asked, its enchantments' say in a hit given and taken. */
    private static Gear now(Player player, ItemStack held, Gear says) {
        Set<ResourceLocation> passing = new HashSet<>();
        player.getActiveEffects().forEach(effect -> effect.getEffect().value().createModifiers(effect.getAmplifier(), (attribute, modifier) -> passing.add(modifier.id())));
        double damage = says.damage(), more = says.sharpness(), protection = says.protection();
        try {
            if (player.level() instanceof ServerLevel level) {
                // (Given to it this very moment, by a command, or with the game paused: not in what it hits with till its next tick.)
                ((LivingEntityAccessor) player).omori$countEquipment();
                // (Player#attack: what its weapon's enchantments add, and what the weapon itself does against who is hit.)
                DamageSource hit = level.damageSources().playerAttack(player);
                float plain = (float) own(player, Attributes.ATTACK_DAMAGE, passing);
                damage = plain;
                more = EnchantmentHelper.modifyDamage(level, held, player, hit, plain) - plain;
                protection = Math.clamp(EnchantmentHelper.getDamageProtection(level, player, hit), 0, 20);
                damage = plain + held.getItem().getAttackDamageBonus(player, plain, hit);
            } else {
                // (A server of someone else's does not say how hard one hits: what each thing, as it is, does.)
                Loadout.Reading reading = new Loadout.Reading();
                reading.add(held, EquipmentSlot.MAINHAND);
                reading.add(player.getOffhandItem(), EquipmentSlot.OFFHAND);
                Loadout.PIECES.forEach(slot -> reading.add(player.getItemBySlot(slot), slot));
                damage = reading.gear(0, 0).damage();
            }
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("What {} does in a hit could not be read", Loadout.id(held.getItem()), e);
        }
        return new Gear(damage, more, own(player, Attributes.ATTACK_SPEED, passing), own(player, Attributes.ARMOR, passing), own(player, Attributes.ARMOR_TOUGHNESS, passing),
                protection, own(player, Attributes.MAX_HEALTH, passing));
    }

    /** That attribute of its, without what passes (its effects) and what is this mod's. */
    private static double own(Player player, Holder<Attribute> attribute, Set<ResourceLocation> passing) {
        AttributeInstance has = player.getAttribute(attribute), own = new AttributeInstance(attribute, changed -> {
        });
        if (has == null) {
            return own.getValue();
        }
        own.setBaseValue(has.getBaseValue());
        for (AttributeModifier modifier : has.getModifiers()) {
            if (!passing.contains(modifier.id()) && !modifier.id().getNamespace().equals(OmoriMod.MOD_ID)) {
                own.addTransientModifier(modifier);
            }
        }
        return own.getValue();
    }
}
