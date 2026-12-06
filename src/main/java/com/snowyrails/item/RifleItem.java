package com.snowyrails.item;

import com.snowyrails.config.SRConfig;
import com.snowyrails.registry.SRSounds;
import net.minecraft.sounds.SoundEvent;

public class RifleItem extends GunItem {
    public RifleItem() {
        super(new Properties().stacksTo(1));
    }

    @Override public SoundEvent shotSound() { return SRSounds.RIFLE_SHOT.get(); }
    @Override public int cooldownTicks() { return SRConfig.rifleCooldownTicks(); }
    @Override public double damage() { return SRConfig.rifleDamage(); }
    @Override public boolean isRifle() { return true; }
}
