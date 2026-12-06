package com.snowyrails.registry;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;

/**
 * One clothing tier of the run (T1 ushanka + coat, T2 sheepskin + valenki, T3 polar suit).
 *
 * 1.20.1 {@code ArmorMaterial} is an interface with exactly these eight methods; the texture
 * name is what {@code ArmorItem} turns into {@code textures/models/armor/<name>_layer_1.png}.
 */
public final class ClothArmorMaterial implements ArmorMaterial {
    private final String name;
    private final int durabilityFactor;
    private final int enchantment;
    private final EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);

    public ClothArmorMaterial(String name, int durabilityFactor, int[] protection, int enchantment) {
        this.name = name;
        this.durabilityFactor = durabilityFactor;
        this.enchantment = enchantment;
        defense.put(ArmorItem.Type.BOOTS, protection[0]);
        defense.put(ArmorItem.Type.LEGGINGS, protection[1]);
        defense.put(ArmorItem.Type.CHESTPLATE, protection[2]);
        defense.put(ArmorItem.Type.HELMET, protection[3]);
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return durabilityFactor * switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defense.getOrDefault(type, 0);
    }

    @Override
    public int getEnchantmentValue() {
        return enchantment;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(net.minecraft.world.item.Items.LEATHER);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public float getToughness() {
        return 0.0F;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.0F;
    }
}
