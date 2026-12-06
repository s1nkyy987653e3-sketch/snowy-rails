package com.snowyrails.registry;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;

/**
 * One clothing tier of the run (T1 ushanka + coat, T2 sheepskin + valenki, T3 polar suit).
 *
 * In 1.20.1 {@code ArmorMaterial} is abstract: it has no plain constructor, so a custom set
 * is a small subclass. No registry entry is needed - the material is handed straight to the
 * {@link ArmorItem}s.
 */
public final class ClothArmorMaterial extends ArmorMaterial {
    private final String name;
    private final int durabilityFactor;
    private final EnumMap<ArmorItem.Type, Integer> defense;

    public ClothArmorMaterial(String name, int durabilityFactor, int[] protection, int enchantment) {
        super(enchantment, SoundEvents.ARMOR_EQUIP_LEATHER,
                () -> Ingredient.of(net.minecraft.world.item.Items.LEATHER),
                List.of(new ArmorMaterial.Layer(new net.minecraft.resources.ResourceLocation("snowyrails", name))),
                durabilityFactor, 0.0F);
        this.name = name;
        this.durabilityFactor = durabilityFactor;
        this.defense = new EnumMap<>(ArmorItem.Type.class);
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
}
