package com.snowyrails.item;

import com.snowyrails.config.SRConfig;
import com.snowyrails.registry.SRSounds;
import net.minecraft.sounds.SoundEvent;

public class PistolItem extends GunItem {
    public PistolItem() {
        super(new Properties().stacksTo(1).durability(0));
    }

    @Override public SoundEvent shotSound() { return SRSounds.PISTOL_SHOT.get(); }
    @Override public int cooldownTicks() { return SRConfig.pistolCooldownTicks(); }
    @Override public double damage() { return SRConfig.pistolDamage(); }
    @Override public boolean isRifle() { return false; }
}
