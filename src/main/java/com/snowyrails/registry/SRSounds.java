package com.snowyrails.registry;

import com.snowyrails.SnowyRails;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.RegistryObject;

public final class SRSounds {
    private SRSounds() {}

    /** Forces class initialisation so every static registry entry exists before the RegisterEvent fires. */
    public static void bootstrap() {}

    private static RegistryObject<SoundEvent> s(String id) {
        return SRRegistry.SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(SnowyRails.MOD_ID, id)));
    }

    public static final RegistryObject<SoundEvent> ENGINE_IDLE = s("engine_idle");
    public static final RegistryObject<SoundEvent> ENGINE_START = s("engine_start");
    public static final RegistryObject<SoundEvent> ENGINE_STALL = s("engine_stall");
    public static final RegistryObject<SoundEvent> TRAIN_MOVE = s("train_move");
    public static final RegistryObject<SoundEvent> WHISTLE = s("whistle");
    public static final RegistryObject<SoundEvent> PISTOL_SHOT = s("pistol_shot");
    public static final RegistryObject<SoundEvent> RIFLE_SHOT = s("rifle_shot");
    public static final RegistryObject<SoundEvent> YETI_ROAR = s("yeti_roar");
    public static final RegistryObject<SoundEvent> YETI_SLAM = s("yeti_slam");
    public static final RegistryObject<SoundEvent> CARGO_PULSE = s("cargo_pulse");
    public static final RegistryObject<SoundEvent> BLIZZARD = s("blizzard");
    public static final RegistryObject<SoundEvent> CUTSCENE_DEATH = s("cutscene_death");
    public static final RegistryObject<SoundEvent> CUTSCENE_WIN = s("cutscene_win");
}
