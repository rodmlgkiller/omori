package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.LevelEdits;
import com.omori.omorimod.network.LevelEditPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The LEVEL WAND (creative): the Vast Forest's heights changed in game, a tile (2 x 2 blocks) or a brush of them at a
 * time, on the map at once (laid out again, drawn again: its cliffs' sides, stairs, collisions) and kept
 * (headspace/LevelEdits: omori_level_edits.json, to be put into the maps' files). Right click: the tile looked at (held
 * down and swept: each tile once a stroke); sneak + scroll: its mode (RAISE, LOWER, SET, a cliff's FACE, STAIRS, RESTORE);
 * alt + scroll: its brush (1, 3, 5 tiles across); sneak + right click: the height of the tile looked at picked (SET).
 * Its outline where it points and the tiles changed shown: client/LevelWandClient.
 */
public class LevelWandItem extends Item {

    public enum Mode { RAISE, LOWER, SET, FACE, STAIRS, RESTORE }

    public static final int[] SIZES = {1, 3, 5};
    /** How far it reaches (blocks). */
    public static final double REACH = 64;
    /** Uses this close together (ticks) are one stroke (the button held down). */
    private static final int STROKE = 6;

    /** A tile looked at: its map and place in it. */
    public record Target(int map, int tx, int ty) {
    }

    /** Its settings (kept on it): mode, brush, the height SET paints. */
    public record Settings(Mode mode, int size, int level) {
    }

    /** Each player's stroke: when it last used it, the tiles done in it, the kind FACE or STAIRS gives in it. */
    private static final Map<UUID, Stroke> STROKES = new HashMap<>();

    private static final class Stroke {
        long last = Long.MIN_VALUE / 2;
        final Set<String> done = new HashSet<>();
        char kind;
    }

    public LevelWandItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static Settings settings(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int mode = Math.floorMod(tag.getInt("WandMode"), Mode.values().length);
        int size = tag.contains("WandSize") ? tag.getInt("WandSize") : 1;
        return new Settings(Mode.values()[mode], size, tag.getInt("WandLevel"));
    }

    public static void set(ItemStack stack, Settings s) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putInt("WandMode", s.mode().ordinal());
            tag.putInt("WandSize", s.size());
            tag.putInt("WandLevel", s.level());
        });
    }

    /** What it does now, said (on the action bar). */
    public static Component describe(Settings s) {
        Component mode = s.mode() == Mode.SET ? Component.translatable(key("mode.set"), s.level())
                : Component.translatable(key("mode." + s.mode().name().toLowerCase(java.util.Locale.ROOT)));
        return Component.translatable(key("settings"), mode, s.size()).withStyle(ChatFormatting.YELLOW);
    }

    private static String key(String rest) {
        return "message." + OmoriMod.MOD_ID + ".level_wand." + rest;
    }

    public static boolean allowed(Player player) {
        return player.isCreative() || player.hasPermissions(2);
    }

    /** The Vast Forest's tile looked at (by what can be stood on or bumped into: its blocks are all invisible), or none. */
    @Nullable
    public static Target target(Player player) {
        Level level = player.level();
        if (!Headspace.isIn(level)) return null;
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(REACH)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        int map = Headspace.mapAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (map < 0) return null;
        HsWorld.Placement at = HsWorld.placement(map);
        HsMap m = Headspace.map(map);
        int tx = Math.floorDiv(pos.getX() - at.blockX(0), 2), ty = Math.floorDiv(pos.getZ() - at.blockZ(0), 2);
        return tx < 0 || ty < 0 || tx >= m.width || ty >= m.height ? null : new Target(map, tx, ty);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        // (Before what it is used on: not a sign read, nor a mailbox opened, while it changes the ground.)
        if (context.getPlayer() == null) return InteractionResult.PASS;
        apply(context.getPlayer(), stack);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        apply(player, stack);
        return InteractionResultHolder.success(stack);
    }

    private static void apply(Player player, ItemStack stack) {
        if (!(player instanceof ServerPlayer sp) || !(sp.level() instanceof ServerLevel level)) {
            return;
        }
        if (!allowed(sp)) {
            sp.displayClientMessage(Component.translatable(key("not_allowed")).withStyle(ChatFormatting.RED), true);
            return;
        }
        Target t = target(sp);
        if (t == null) {
            sp.displayClientMessage(Component.translatable(key("none")).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        HsMap map = Headspace.map(t.map());
        Settings s = settings(stack);
        if (sp.isShiftKeyDown()) {
            // Its height picked: painted with SET.
            Settings picked = new Settings(Mode.SET, s.size(), map.level(t.tx(), t.ty()));
            set(stack, picked);
            sp.displayClientMessage(Component.translatable(key("picked"), picked.level()).append(" · ").append(describe(picked)), true);
            return;
        }
        // One stroke: the button held down (each tile once in it).
        long now = level.getGameTime();
        Stroke stroke = STROKES.computeIfAbsent(sp.getUUID(), u -> new Stroke());
        if (now - stroke.last > STROKE) {
            stroke.done.clear();
            char centre = map.kind(t.tx(), t.ty());
            stroke.kind = s.mode() == Mode.FACE ? (centre == 'f' ? '.' : 'f') : s.mode() == Mode.STAIRS ? (centre == 'r' ? '.' : 'r') : centre;
        }
        stroke.last = now;
        List<int[]> changed = new ArrayList<>();
        int r = s.size() / 2, before = map.level(t.tx(), t.ty());
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int tx = t.tx() + dx, ty = t.ty() + dy;
                if (tx < 0 || ty < 0 || tx >= map.width || ty >= map.height || !stroke.done.add(t.map() + ":" + tx + "," + ty)) continue;
                int lv = map.level(tx, ty);
                char kind = map.kind(tx, ty);
                switch (s.mode()) {
                    case RAISE -> lv = Math.min(9, lv + 1);
                    case LOWER -> lv = Math.max(0, lv - 1);
                    case SET -> lv = Math.max(0, Math.min(9, s.level()));
                    case FACE, STAIRS -> kind = stroke.kind;
                    case RESTORE -> {
                        LevelEdits.Edit was = LevelEdits.original(map, tx, ty);
                        lv = was.wasLevel();
                        kind = was.wasKind();
                    }
                }
                if (lv == map.level(tx, ty) && kind == map.kind(tx, ty)) continue;
                LevelEdits.set(map, tx, ty, lv, kind);
                changed.add(new int[]{tx, ty, lv, kind});
            }
        }
        if (!changed.isEmpty()) {
            Headspace.relayOut(level, t.map());
            PacketDistributor.sendToPlayersInDimension(level, new LevelEditPayload(t.map(), changed));
        }
        Component kind = Component.translatable(key("kind." + switch (map.kind(t.tx(), t.ty())) {
            case 'f' -> "face";
            case 'r' -> "stairs";
            case '.' -> "plain";
            default -> "other";
        }), String.valueOf(map.kind(t.tx(), t.ty())));
        sp.displayClientMessage(Component.translatable(key("edited"), t.map(), t.tx(), t.ty(), before, map.level(t.tx(), t.ty()), kind)
                .append(" · ").append(describe(s)), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        for (int i = 0; i < 4; i++) {
            lines.add(Component.translatable("tooltip." + OmoriMod.MOD_ID + ".level_wand." + i).withStyle(ChatFormatting.GRAY));
        }
        lines.add(describe(settings(stack)));
    }
}
