package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * HECTOR, KEL's pet rock, as a Minecraft item (the creative tab, /give): used by an OMORI, he goes in its POCKET's
 * IMPORTANT things, as "Mari?" giving him on the FOGGY BRIDGE's pier does (headspace/FoggyPier), unless he is there
 * already. His picture: the rock of his face in OMORI (textures/item/hector.png, tools/Hector.java).
 */
public class HectorItem extends Item {

    public HectorItem() {
        super(new Item.Properties().stacksTo(1));
    }

    /** Whether a player has him (in its IMPORTANT things). */
    public static boolean has(Player player) {
        return PocketUtil.get(player).count(PocketItem.HECTOR) > 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!JuiceUtil.isOmori(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (has(player)) {
            if (player instanceof ServerPlayer serverPlayer) {
                OmoriMessages.show(serverPlayer, Component.translatable("message." + OmoriMod.MOD_ID + ".hector.already", hector()));
            }
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PocketUtil.add(serverPlayer, PocketItem.HECTOR, 1);
            ModSounds.playAt(serverPlayer, ModSounds.ITEM_GET);
            OmoriMessages.show(serverPlayer, Component.translatable("headspace." + OmoriMod.MOD_ID + ".story.pier.4.got", hector()));
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** His name as OMORI writes it in its lines: in purple (its window's text colour 13). */
    public static Component hector() {
        return Component.literal("HECTOR").withStyle(style -> style.withColor(0xC263E2));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(PocketItem.HECTOR.description().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(PocketItem.HECTOR.effect().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item." + OmoriMod.MOD_ID + ".hector.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
