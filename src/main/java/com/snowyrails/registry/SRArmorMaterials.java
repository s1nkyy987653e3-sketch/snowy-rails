package com.snowyrails.registry;

import net.minecraft.world.item.ArmorMaterial;

/** Three clothing tiers: ushanka + coat, sheepskin + valenki, "polar" worker suit. */
public final class SRArmorMaterials {
    private SRArmorMaterials() {}

    /** Forces class initialisation so every static registry entry exists before the RegisterEvent fires. */
    public static void bootstrap() {}

    /** Boots, leggings, chest, helmet protection points. */
    public static ArmorMaterial make(String name, int durabilityFactor, int[] protection, int enchantment) {
        return new ClothArmorMaterial(name, durabilityFactor, protection, enchantment);
    }

    /* Plain instances: an ArmorMaterial does not need to live in the registry for a custom
       modded set, and this keeps the item registration order trivial. */
    public static final ArmorMaterial T1 = make("cloth_t1", 5, new int[]{1, 2, 3, 1}, 8);
    public static final ArmorMaterial T2 = make("cloth_t2", 9, new int[]{2, 3, 5, 2}, 12);
    public static final ArmorMaterial T3 = make("cloth_t3", 15, new int[]{3, 5, 7, 3}, 18);
}
