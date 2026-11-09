package com.omori.omorimod.melon;

import com.mojang.serialization.MapCodec;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * One of OMORI's WATERMELONS (3D: tools/Watermelon), of one of OMORI's stages (four of each: placed where they belong):
 * smashed (broken, not in creative), it bursts (OMORI's SE_Watermelon) and gives what it holds, its stage's
 * (WatermelonLoot): the green one a SNACK or a TOY (dropped where it was), the blue one a CHARM its smasher hasn't got
 * yet (straight to its CHARMS; none left of that stage, one of the nearest other; all of them, a SNACK instead). Never
 * itself.
 */
public class WatermelonBlock extends Block {

    public enum Kind { ITEMS, CHARMS }

    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 18, 15), Block.box(7, 18, 7, 9, 21, 8));

    private final Kind kind;
    private final WatermelonLoot.Stage stage;

    public WatermelonBlock(Properties properties, Kind kind, WatermelonLoot.Stage stage) {
        super(properties);
        this.kind = kind;
        this.stage = stage;
    }

    public Kind kind() {
        return kind;
    }

    public WatermelonLoot.Stage stage() {
        return stage;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new WatermelonBlock(p, kind, stage));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // (One set down in the Vast Forest: gone for good.)
        ForestMelons.smashed(level, pos);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer smasher && !smasher.isCreative()) {
            smash(server, pos, smasher);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Smashed: the burst, then what it holds. */
    public void smash(ServerLevel level, BlockPos pos, ServerPlayer player) {
        level.playSound(null, pos, ModSounds.WATERMELON_SMASH.get(), SoundSource.BLOCKS, 1, 1);
        // (One of THE ABYSS's: what OMORI's holds there, always.)
        String holds = com.omori.omorimod.abyss.TheAbyss.melonHolds(level, pos);
        if (holds != null) {
            com.omori.omorimod.abyss.TheAbyss.giveFromMelon(level, pos, player, holds);
            return;
        }
        if (kind == Kind.CHARMS) {
            Charm charm = charmFor(player, stage);
            if (charm != null) {
                CharmData data = CharmUtil.get(player);
                CharmUtil.setAndSync(player, data.with(charm.id()));
                got(level, pos, player, Component.literal(charm.name()));
                return;
            }
            // (Every CHARM got already: a SNACK instead.)
        }
        PocketItem thing = WatermelonLoot.roll(WatermelonLoot.items(stage), level.random);
        ItemStack stack = new ItemStack(thing.item());
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, stack);
        item.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.1, 0.25, (level.random.nextDouble() - 0.5) * 0.1);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        got(level, pos, player, stack.getHoverName());
    }

    /** A CHARM of its stage the player hasn't got; none left there, of the nearest other stage; all got: null. */
    static Charm charmFor(Player player, WatermelonLoot.Stage stage) {
        CharmData data = CharmUtil.get(player);
        List<WatermelonLoot.Stage> order = new ArrayList<>();
        order.add(stage);
        for (int d = 1; d < WatermelonLoot.Stage.values().length; d++) {
            if (stage.ordinal() - d >= 0) order.add(WatermelonLoot.Stage.values()[stage.ordinal() - d]);
            if (stage.ordinal() + d < WatermelonLoot.Stage.values().length) order.add(WatermelonLoot.Stage.values()[stage.ordinal() + d]);
        }
        for (WatermelonLoot.Stage s : order) {
            List<Charm> left = new ArrayList<>();
            for (String id : WatermelonLoot.charms(s)) {
                Charm charm = Charms.get(id);
                if (charm != null && !data.owned().contains(id) && !id.equals(data.equipped())) left.add(charm);
            }
            if (!left.isEmpty()) {
                return left.get(player.getRandom().nextInt(left.size()));
            }
        }
        return null;
    }

    private static void got(ServerLevel level, BlockPos pos, ServerPlayer player, Component what) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.ITEM_GET.get(), SoundSource.PLAYERS, 1, 1);
        OmoriMessages.show(player, Component.translatable("block." + OmoriMod.MOD_ID + ".watermelon.got", what));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = "block." + OmoriMod.MOD_ID + (kind == Kind.CHARMS ? ".charm_watermelon" : ".watermelon");
        tooltip.add(Component.translatable(key + ".hint").withStyle(net.minecraft.ChatFormatting.GRAY));
        tooltip.add(Component.translatable("block." + OmoriMod.MOD_ID + ".watermelon.stage." + (stage.ordinal() + 1))
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }
}
