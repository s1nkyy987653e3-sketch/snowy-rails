package com.snowyrails.registry;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.RegistryObject;

public final class SREffects {
    private SREffects() {}

    /** Forces class initialisation so every static registry entry exists before the RegisterEvent fires. */
    public static void bootstrap() {}

    /** Marker effect: the player is inside the warm train / a building (used by the frost overlay). */
    public static final RegistryObject<MobEffect> WARMTH = SRRegistry.EFFECTS.register("warmth", WarmthEffect::new);

    public static class WarmthEffect extends MobEffect {
        public WarmthEffect() {
            super(MobEffectCategory.BENEFICIAL, 0xD9822B);
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return false;
        }
    }
}
