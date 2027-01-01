package com.omori.omoritest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;

/**
 * Weapons and armors of a mod that is not, each made the way some real mods make theirs (seen in those of 2027-01-01:
 * Farmer's Delight, Create and its ironworks, Hybrid Aquatic, Immersive Armors), for the tests of what OMORI's strength is
 * reckoned for (OtherGearTests). None of them is in any creative tab: nothing else meets them.
 */
final class MakeBelieveGear {

    private static final String MOD = "omoritest";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD);
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MOD);

    /** A knife made as a tool is, told to be a weapon by its tags alone (4.5 a hit, twice a second). */
    static final DeferredItem<Item> CARVER = ITEMS.register("carver", () -> new DiggerItem(Tiers.IRON, BlockTags.MINEABLE_WITH_AXE,
            new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.IRON, 1.5F, -2))));
    /** A hammer: a pickaxe, hard as it hits (9, 0.8 times a second). */
    static final DeferredItem<Item> HAMMER = ITEMS.register("anvil_hammer", () -> new PickaxeItem(Tiers.DIAMOND,
            new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.DIAMOND, 5, -3.2F))));
    /** A sword put together of parts: what it does is written in each one of them (its "edge"), nothing in its kind. */
    static final DeferredItem<Item> MODULAR = ITEMS.register("modular_blade", () -> new Item(new Item.Properties().stacksTo(1)) {
        @Override
        public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
            double edge = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getDouble("edge");
            return edge <= 0 ? ItemAttributeModifiers.EMPTY : ItemAttributeModifiers.builder().add(Attributes.ATTACK_DAMAGE, added(BASE_ATTACK_DAMAGE_ID, edge), EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.ATTACK_SPEED, added(BASE_ATTACK_SPEED_ID, -2.4), EquipmentSlotGroup.MAINHAND).build();
        }
    });
    /** A gun: its mod does all of it. */
    static final DeferredItem<Item> GUN = ITEMS.register("gun", () -> new Item(new Item.Properties().stacksTo(1)));
    /** One that fails at everything it is asked without its own world about it. */
    static final DeferredItem<Item> BROKEN = ITEMS.register("broken_blade", () -> new Item(new Item.Properties().stacksTo(1)) {
        @Override
        public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
            throw new IllegalStateException("its config is not loaded (the test's own)");
        }

        @Override
        public Component getName(ItemStack stack) {
            throw new IllegalStateException("no name of its (the test's own)");
        }
    });

    /** A whole armor that gives health, and speed, besides. */
    static final List<DeferredItem<Item>> STEEL = armor("steel", 1, "steel_helmet", 3, "steel_chestplate", 8, "steel_leggings", 6, "steel_boots", 3);
    /** One of two pieces. */
    static final List<DeferredItem<Item>> DIVER = armor("diver", 0, "diver_helmet", 2, "diver_tank", 5);
    /** Two armors of one material. */
    static final List<DeferredItem<Item>> ROYAL = armor("royal", 2, "red_royal_helmet", 3, "red_royal_chestplate", 7, "blue_royal_helmet", 4, "blue_royal_chestplate", 9);
    /** Worn, and giving armor, and no armor as Minecraft makes it. */
    static final List<DeferredItem<Item>> BONE = List.of(worn("bone_mask", EquipmentSlot.HEAD, 2), worn("bone_ribs", EquipmentSlot.CHEST, 4));

    /** Enchantments of its: each level of the one adds 2 to a hit, of the other counts as two of Protection (data/omoritest/enchantment). */
    static final ResourceKey<Enchantment> KEEN = ResourceKey.create(Registries.ENCHANTMENT, id("keen")), WARD = ResourceKey.create(Registries.ENCHANTMENT, id("ward"));

    private MakeBelieveGear() {
    }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        MATERIALS.register(bus);
        bus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                Minecraft mc = Minecraft.getInstance();
                return new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                    @Override
                    public void renderByItem(ItemStack stack, ItemDisplayContext context, com.mojang.blaze3d.vertex.PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
                        pose.pushPose();
                        throw new IllegalStateException("no picture of its (the test's own)");
                    }
                };
            }
        }, BROKEN.get()));
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD, path);
    }

    private static AttributeModifier added(ResourceLocation id, double much) {
        return new AttributeModifier(id, much, AttributeModifier.Operation.ADD_VALUE);
    }

    /** The one with that edge. */
    static ItemStack modular(double edge) {
        ItemStack blade = new ItemStack(MODULAR.get());
        CompoundTag tag = new CompoundTag();
        tag.putDouble("edge", edge);
        blade.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return blade;
    }

    /** Pieces of one material: each one's name (its last word where it goes) and its armor points. */
    private static List<DeferredItem<Item>> armor(String name, float toughness, Object... pieces) {
        Holder<ArmorMaterial> material = MATERIALS.register(name, () -> new ArmorMaterial(Map.of(), 10, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.EMPTY,
                List.of(new ArmorMaterial.Layer(ResourceLocation.withDefaultNamespace("iron"))), toughness, 0));
        List<DeferredItem<Item>> all = new java.util.ArrayList<>();
        for (int i = 0; i < pieces.length; i += 2) {
            String id = (String) pieces[i];
            int points = (int) pieces[i + 1];
            ArmorItem.Type type = id.endsWith("helmet") ? ArmorItem.Type.HELMET : id.endsWith("leggings") ? ArmorItem.Type.LEGGINGS : id.endsWith("boots") ? ArmorItem.Type.BOOTS : ArmorItem.Type.CHESTPLATE;
            all.add(ITEMS.register(id, () -> new ArmorItem(material, type, new Item.Properties().durability(300)) {
                @Override
                public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
                    EquipmentSlotGroup there = EquipmentSlotGroup.bySlot(type.getSlot());
                    ItemAttributeModifiers gives = super.getDefaultAttributeModifiers(stack).withModifierAdded(Attributes.ARMOR, added(id("armor." + id), points), there);
                    return !name.equals("steel") ? gives : gives.withModifierAdded(Attributes.MAX_HEALTH, added(id("health." + id), 2), there)
                            .withModifierAdded(Attributes.MOVEMENT_SPEED, new AttributeModifier(id("speed." + id), 0.02, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), there);
                }
            }));
        }
        return List.copyOf(all);
    }

    private static DeferredItem<Item> worn(String id, EquipmentSlot slot, double points) {
        final class Worn extends Item implements Equipable {
            Worn() {
                super(new Item.Properties().stacksTo(1).attributes(ItemAttributeModifiers.builder().add((Holder<Attribute>) Attributes.ARMOR, added(id("armor." + id), points),
                        EquipmentSlotGroup.bySlot(slot)).build()));
            }

            @Override
            public EquipmentSlot getEquipmentSlot() {
                return slot;
            }
        }
        return ITEMS.register(id, Worn::new);
    }
}
