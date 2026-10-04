package com.omori.omorimod.item;

import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.toy.Toy;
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
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * An OMORI toy as a Minecraft item (JACKS, DYNAMITE...): one per stack. Only omori players can use it: use = pick its
 * target like a skill's (the client side, see ToyUtil), sneak + use = put it in the POCKET for good.
 */
public class ToyItem extends Item {

    /** Set by the client code: starts using the toy (fromPocket = false: the one in hand). */
    public static BiConsumer<Toy, Boolean> clientUse = (toy, fromPocket) -> {
    };

    private final Supplier<Toy> toy;

    public ToyItem(Supplier<Toy> toy) {
        super(new Item.Properties().stacksTo(1));
        this.toy = toy;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!JuiceUtil.isOmori(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer) {
                PocketUtil.add(serverPlayer, toy.get().pocketItem(), 1);
                ModSounds.playAt(serverPlayer, ModSounds.MENU_SELECT);
                OmoriMessages.show(serverPlayer, Component.translatable("message." + OmoriMod.MOD_ID + ".pocket.stored",
                        toy.get().pocketItem().displayName()));
                stack.shrink(1);
            }
        } else if (level.isClientSide()) {
            // The server takes it away once it is used (ToyUtil).
            clientUse.accept(toy.get(), false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Component description = toy.get().pocketItem().description();
        // JACKS and BIG RUBBER BAND have no flavor text in OMORI.
        if (!description.getString().isEmpty()) {
            tooltip.add(description.copy().withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(toy.get().pocketItem().effect().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item." + OmoriMod.MOD_ID + ".toy.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
