package com.omori.omorimod.deepwell;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.glitch.GlitchMob;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * What the DEEP WELL's glitches leave, beaten there: no OMORI EXP (clams/ClamsUtil gives none down there), but Minecraft's
 * experience orbs (their own: GlitchMob's xpReward) and the loot of the Minecraft mob that is half of each: the FISH
 * BUNNY's pufferfish, the MUSSEL's seagrass (now and then a turtle scute), the SHARK FIN's cod, SNALEY's glow ink, the
 * REVERSE MERMAID's rotten flesh (now and then copper, rarely a nautilus shell).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class DeepWellLoot {

    private DeepWellLoot() {
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof GlitchMob glitch) || !DeepWell.isIn(glitch.level()) && !com.omori.omorimod.abyss.TheAbyss.isIn(glitch.level()) || glitch.givesNothing()) {
            return;
        }
        RandomSource r = glitch.getRandom();
        switch (glitch.kind()) {
            case FISH_BUNNY -> {
                drop(event, Items.PUFFERFISH, 1);
                if (r.nextFloat() < 0.25F) drop(event, Items.TROPICAL_FISH, 1);
                if (r.nextFloat() < 0.05F) drop(event, Items.BONE_MEAL, 1);
            }
            case MUSSEL -> {
                drop(event, Items.SEAGRASS, r.nextInt(3));
                if (r.nextFloat() < 0.15F) drop(event, Items.TURTLE_SCUTE, 1);
            }
            case SHARK_FIN -> {
                drop(event, glitch.isOnFire() ? Items.COOKED_COD : Items.COD, r.nextInt(3));
                if (r.nextFloat() < 0.25F) drop(event, glitch.isOnFire() ? Items.COOKED_SALMON : Items.SALMON, 1);
            }
            case SNALEY -> drop(event, Items.GLOW_INK_SAC, 1 + r.nextInt(3));
            case REVERSE_MERMAID -> {
                drop(event, Items.ROTTEN_FLESH, r.nextInt(3));
                if (r.nextFloat() < 0.11F) drop(event, Items.COPPER_INGOT, 1);
                if (r.nextFloat() < 0.03F) drop(event, Items.NAUTILUS_SHELL, 1);
            }
            default -> {
            }
        }
    }

    private static void drop(LivingDropsEvent event, Item item, int count) {
        if (count <= 0) {
            return;
        }
        var e = event.getEntity();
        ItemEntity drop = new ItemEntity(e.level(), e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), new ItemStack(item, count));
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }
}
