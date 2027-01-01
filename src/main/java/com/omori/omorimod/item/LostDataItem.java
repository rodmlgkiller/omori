package com.omori.omorimod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Random;

/**
 * LOST DATA: a scrap of something that isn't there any more (what the RECYCLING MACHINE asks for first). Glitching
 * all the time: its picture (textures/item/lost_data.png, tools/LostData), its name (never spelt the same twice, bits
 * of it scrambled), and specks of it coming off wherever it is held or dropped (in the inventory: client/LostDataGlitch).
 */
public class LostDataItem extends Item {

    private static final String GLYPHS = "#$%&@!?/\\|<>*+=~^_0123456789";
    private static final int RED = 0xFF2B4E, CYAN = 0x2BF6FF;
    private static final Vector3f[] SPECKS = {new Vector3f(0.02F, 0.02F, 0.02F), new Vector3f(0.95F, 0.95F, 0.95F),
            new Vector3f(1, 0.17F, 0.3F), new Vector3f(0.17F, 0.96F, 1)};

    public LostDataItem() {
        super(new Properties().rarity(Rarity.EPIC));
    }

    @Override
    public Component getName(ItemStack stack) {
        return glitched(Component.translatable(getDescriptionId(stack)).getString(), net.minecraft.Util.getMillis());
    }

    /** Its name, as it shows at that moment (a new way every 70 ms). */
    public static MutableComponent glitched(String name, long millis) {
        return glitched(name, millis, 1);
    }

    /** Any words so, {@code much} of them broken at once (1: as its name is; less: to be read all the same). */
    public static MutableComponent glitched(String name, long millis, float much) {
        long frame = millis / 70;
        Random r = new Random(frame * 0x9E3779B97F4A7C15L + name.hashCode());
        boolean burst = r.nextFloat() < 0.12F;
        MutableComponent out = Component.empty();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            float roll = r.nextFloat();
            if (roll < 0.05F * much && c != ' ') {
                // (A letter gone.)
                continue;
            }
            String s = roll < (burst ? 0.5F : 0.2F) * much && c != ' ' ? String.valueOf(GLYPHS.charAt(r.nextInt(GLYPHS.length()))) : String.valueOf(c);
            if (r.nextFloat() < 0.06F * much) {
                s = s + s;
            }
            Style style = Style.EMPTY;
            float hue = r.nextFloat();
            style = hue < 0.12F * much ? style.withColor(RED) : hue < 0.24F * much ? style.withColor(CYAN)
                    : hue < 0.3F * much ? style.withColor(ChatFormatting.DARK_GRAY) : style.withColor(ChatFormatting.WHITE);
            if (r.nextFloat() < (burst ? 0.4F : 0.1F) * much) {
                style = style.withObfuscated(true);
            }
            out.append(Component.literal(s).withStyle(style));
        }
        int extra = r.nextFloat() < 0.25F * much ? 1 + r.nextInt(3) : 0;
        for (int i = 0; i < extra; i++) {
            out.append(Component.literal(String.valueOf(GLYPHS.charAt(r.nextInt(GLYPHS.length()))))
                    .withStyle(Style.EMPTY.withObfuscated(r.nextBoolean()).withColor(r.nextBoolean() ? RED : CYAN)));
        }
        return out;
    }

    /** Q / ctrl+Q never throw an OMORI's (item/KeptItems: only the RECYCLING MACHINE takes it). */
    @Override
    public boolean onDroppedByPlayer(ItemStack item, net.minecraft.world.entity.player.Player player) {
        return !KnifeRules.isOmori(player);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide() || !(entity instanceof LivingEntity living)) {
            return;
        }
        boolean held = selected || living.getOffhandItem() == stack;
        if (held && level.random.nextFloat() < 0.6F) {
            // Specks off it, in the hand holding it.
            float yaw = living.yBodyRot * Mth.DEG_TO_RAD;
            float side = living.getOffhandItem() == stack ? -1 : 1;
            Vec3 hand = living.position().add(-Mth.sin(yaw) * 0.45 - Mth.cos(yaw) * 0.35 * side, living.getBbHeight() * 0.45,
                    Mth.cos(yaw) * 0.45 - Mth.sin(yaw) * 0.35 * side);
            specks(level, hand, 0.18, 1);
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity.level().isClientSide() && entity.level().random.nextFloat() < 0.5F) {
            specks(entity.level(), entity.position().add(0, 0.3, 0), 0.25, 1);
        }
        return false;
    }

    /** A few specks of black, white, red and cyan, jittering away from there. */
    public static void specks(Level level, Vec3 at, double spread, int count) {
        for (int i = 0; i < count; i++) {
            Vector3f color = SPECKS[level.random.nextInt(SPECKS.length)];
            level.addParticle(new DustParticleOptions(color, 0.5F + level.random.nextFloat() * 0.5F),
                    at.x + (level.random.nextDouble() - 0.5) * 2 * spread, at.y + (level.random.nextDouble() - 0.5) * 2 * spread,
                    at.z + (level.random.nextDouble() - 0.5) * 2 * spread,
                    (level.random.nextDouble() - 0.5) * 0.2, level.random.nextDouble() * 0.05, (level.random.nextDouble() - 0.5) * 0.2);
        }
    }
}
