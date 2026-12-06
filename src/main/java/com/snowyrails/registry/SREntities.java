package com.snowyrails.registry;

import com.snowyrails.entity.*;
import com.snowyrails.train.TrainContraptionEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.RegistryObject;

public final class SREntities {
    private SREntities() {}

    /** Forces class initialisation so every static registry entry exists before the RegisterEvent fires. */
    public static void bootstrap() {}

    public static final RegistryObject<EntityType<TrainContraptionEntity>> TRAIN_CONTRAPTION =
            SRRegistry.ENTITIES.register("train_contraption", () -> EntityType.Builder
                    .<TrainContraptionEntity>of(TrainContraptionEntity::new, MobCategory.MISC)
                    .sized(58.0F, 5.0F).clientTrackingRange(24).updateInterval(1).noSummon().build("train_contraption"));

    public static final RegistryObject<EntityType<BlackCatEntity>> BLACK_CAT =
            SRRegistry.ENTITIES.register("black_cat", () -> EntityType.Builder
                    .<BlackCatEntity>of(BlackCatEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.6F).clientTrackingRange(10).build("black_cat"));

    public static final RegistryObject<EntityType<RaiderEntity>> RAIDER =
            SRRegistry.ENTITIES.register("raider", () -> EntityType.Builder
                    .<RaiderEntity>of(RaiderEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.9F).clientTrackingRange(12).build("raider"));

    public static final RegistryObject<EntityType<YetiEntity>> YETI =
            SRRegistry.ENTITIES.register("yeti", () -> EntityType.Builder
                    .<YetiEntity>of(YetiEntity::new, MobCategory.MONSTER)
                    .sized(2.6F, 3.6F).clientTrackingRange(16).fireImmune().build("yeti"));

    public static final RegistryObject<EntityType<SurvivorEntity>> SURVIVOR =
            SRRegistry.ENTITIES.register("survivor", () -> EntityType.Builder
                    .<SurvivorEntity>of(SurvivorEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 1.9F).clientTrackingRange(12).build("survivor"));

    public static final RegistryObject<EntityType<BoulderEntity>> BOULDER =
            SRRegistry.ENTITIES.register("boulder", () -> EntityType.Builder
                    .<BoulderEntity>of(BoulderEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(2).build("boulder"));
}
