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
        // (As they are set here: on a server of someone else's, as they come.)
        int[] of = (FoeRowsScreen.mine() ? com.omori.omorimod.foe.book.FoeRules.of(kind)
                : new com.omori.omorimod.foe.book.FoeRules(com.omori.omorimod.foe.book.FoeSettings.AS_IT_COMES, com.omori.omorimod.foe.book.FoeBook.of(kind)))
                .levels(com.omori.omorimod.foe.book.FoePlace.EGG);
        Component levels = of[0] == of[1]
                ? Component.translatable("item." + OmoriMod.MOD_ID + ".spawn_egg.level", of[0])
                : Component.translatable("item." + OmoriMod.MOD_ID + ".spawn_egg.levels", of[0], of[1]);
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
