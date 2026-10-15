package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.something.SomethingKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import javax.annotation.Nullable;

/**
 * The mod's spawn eggs (the glitches, the SOMETHINGS) say what OMORI level they are to be faced at (their FoeKind's
 * levels); not SOMETHING itself, which no OMORI is meant to beat.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SpawnEggLevels {

    private SpawnEggLevels() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof SpawnEggItem egg)) {
            return;
        }
        FoeKind kind = kindOf(BuiltInRegistries.ENTITY_TYPE.getKey(egg.getType(event.getItemStack())));
        if (kind == null) {
            return;
        }
        Component levels = kind.fewestLevel() == kind.mostLevel()
                ? Component.translatable("item." + OmoriMod.MOD_ID + ".spawn_egg.level", kind.fewestLevel())
                : Component.translatable("item." + OmoriMod.MOD_ID + ".spawn_egg.levels", kind.fewestLevel(), kind.mostLevel());
        event.getToolTip().add(1, levels.copy().withStyle(ChatFormatting.GRAY));
    }

    /** The glitch or SOMETHING that entity is (not SOMETHING itself), or null. */
    @Nullable
    public static FoeKind kindOf(ResourceLocation entity) {
        if (entity == null || !entity.getNamespace().equals(OmoriMod.MOD_ID)) {
            return null;
        }
        for (GlitchKind kind : GlitchKind.values()) {
            if (kind.id.equals(entity.getPath())) return kind;
        }
        for (SomethingKind kind : SomethingKind.values()) {
            if (kind != SomethingKind.SOMETHING && kind.id.equals(entity.getPath())) return kind;
        }
        return null;
    }
}
