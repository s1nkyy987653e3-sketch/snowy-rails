package com.snowyrails.registry;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;

/** Three clothing tiers: ushanka + coat, sheepskin + valenki, "polar" worker suit. */
public final class SRArmorMaterials {
    private SRArmorMaterials() {}

    /**
     * 1.20.1 ArmorMaterial is an interface (no plain constructor), so each tier is an
     * anonymous implementation. No registry entry is needed for a modded set.
     */
    public static ArmorMaterial make(String name, int durabilityFactor, int[] protection, int enchantment) {
        EnumMap<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
        map.put(ArmorItem.Type.BOOTS, protection[0]);
        map.put(ArmorItem.Type.LEGGINGS, protection[1]);
        map.put(ArmorItem.Type.CHESTPLATE, protection[2]);
        map.put(ArmorItem.Type.HELMET, protection[3]);
        var layers = List.of(new ArmorMaterial.Layer(new net.minecraft.resources.ResourceLocation("snowyrails", name)));
        return new ArmorMaterial() {
            @Override
            public int getDurabilityForType(ArmorItem.Type type) {
                return durabilityFactor * type.getDurability(protection[0]);
            }

            @Override
            public int getDefenseForType(ArmorItem.Type type) {
                return map.getOrDefault(type, 0);
            }

            @Override
            public int getEnchantmentValue() {
                return enchantment;
            }

            @Override
            public net.minecraft.sounds.SoundEvent getEquipSound() {
                return SoundEvents.ARMOR_EQUIP_LEATHER;
            }

            @Override
            public Ingredient getRepairIngredient() {
                return Ingredient.of(net.minecraft.world.item.Items.LEATHER);
            }

            @Override
            public String getName() {
                return "snowyrails:" + name;
            }

            @Override
            public float getToughness() {
                return 0.0F;
            }

            @Override
            public float getKnockbackResistance() {
                return 0.0F;
            }

            @Override
            public List<ArmorMaterial.Layer> getLayers() {
                return layers;
            }
        };
    }

    /* Plain instances: an ArmorMaterial does not need to live in the registry for a custom
       modded set, and this keeps the item registration order trivial. */
    public static final ArmorMaterial T1 = make("cloth_t1", 5, new int[]{1, 2, 3, 1}, 8);
    public static final ArmorMaterial T2 = make("cloth_t2", 9, new int[]{2, 3, 5, 2}, 12);
    public static final ArmorMaterial T3 = make("cloth_t3", 15, new int[]{3, 5, 7, 3}, 18);
}
