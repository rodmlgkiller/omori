package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.EmotionChart;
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
 * The EMOTION CHART as a Minecraft item (the creative tab, /give): used by an OMORI, it goes in its POCKET's IMPORTANT
 * things, as taking it on the way to BASIL's crops does (headspace/EmotionChart), unless it is there already. Its
 * picture: OMORI's own of it (textures/item/emotion_chart.png, tools/EmotionChartArt.java).
 */
public class EmotionChartItem extends Item {

    /** OMORI's \c[4] in its lines. */
    private static final int YELLOW = 0xFFD966;

    public EmotionChartItem() {
        super(new Item.Properties().stacksTo(1));
    }

    /** Its name as OMORI writes it in its lines: in yellow. */
    public static Component chart() {
        return Component.literal("EMOTION CHART").withColor(YELLOW);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!JuiceUtil.isOmori(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (EmotionChart.has(player)) {
            if (player instanceof ServerPlayer serverPlayer) {
                OmoriMessages.show(serverPlayer, Component.translatable("message." + OmoriMod.MOD_ID + ".emotion_chart.already", chart()));
            }
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PocketUtil.add(serverPlayer, PocketItem.EMOTION_CHART, 1);
            ModSounds.playAt(serverPlayer, ModSounds.EMOTION_CHART_GOT);
            OmoriMessages.show(serverPlayer, Component.translatable("headspace." + OmoriMod.MOD_ID + ".story.emotion_chart.got", chart()));
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(PocketItem.EMOTION_CHART.description().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item." + OmoriMod.MOD_ID + ".emotion_chart.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
