package com.snowyrails.combat;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** The three custom damage types of the run (data/snowyrails/damage_type/*.json). */
public final class DamageSources {
    private DamageSources() {}

    public static final ResourceKey<DamageType> FREEZING = key("freezing");
    public static final ResourceKey<DamageType> YETI_SLAM = key("yeti_slam");
    public static final ResourceKey<DamageType> VANDAL = key("vandal");

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("snowyrails", name));
    }

    public static net.minecraft.world.damagesource.DamageSource freezing(Level level) {
        return new net.minecraft.world.damagesource.DamageSource(holder(level, FREEZING));
    }

    public static net.minecraft.world.damagesource.DamageSource yeti(Level level, Entity attacker) {
        return new net.minecraft.world.damagesource.DamageSource(holder(level, YETI_SLAM), attacker);
    }

    public static net.minecraft.world.damagesource.DamageSource vandal(Level level, Entity attacker) {
        return new net.minecraft.world.damagesource.DamageSource(holder(level, VANDAL), attacker);
    }

    private static Holder<DamageType> holder(Level level, ResourceKey<DamageType> key) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
    }
}
