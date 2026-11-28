package com.xpeak.snowsmc.registry;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.entity.CrawlerEntity;
import com.xpeak.snowsmc.entity.StuckToolEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SnowsMod.MODID);

    public static final RegistryObject<EntityType<CrawlerEntity>> CRAWLER = ENTITIES.register("crawler",
            () -> EntityType.Builder.of(CrawlerEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 3.0F).fireImmune().clientTrackingRange(16).updateInterval(2)
                    .build(SnowsMod.MODID + ":crawler"));

    public static final RegistryObject<EntityType<StuckToolEntity>> STUCK_TOOL = ENTITIES.register("stuck_tool",
            () -> EntityType.Builder.<StuckToolEntity>of(StuckToolEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).fireImmune().clientTrackingRange(10).updateInterval(20)
                    .build(SnowsMod.MODID + ":stuck_tool"));

    public static final RegistryObject<EntityType<com.xpeak.snowsmc.robot.RobotRocketEntity>> ROBOT_ROCKET = ENTITIES.register("robot_rocket",
            () -> EntityType.Builder.<com.xpeak.snowsmc.robot.RobotRocketEntity>of(com.xpeak.snowsmc.robot.RobotRocketEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(1)
                    .build(SnowsMod.MODID + ":robot_rocket"));

    public static final RegistryObject<EntityType<com.xpeak.snowsmc.robot.HarpoonEntity>> HARPOON = ENTITIES.register("harpoon",
            () -> EntityType.Builder.<com.xpeak.snowsmc.robot.HarpoonEntity>of(com.xpeak.snowsmc.robot.HarpoonEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(10).updateInterval(1)
                    .build(SnowsMod.MODID + ":harpoon"));

    public static final RegistryObject<EntityType<com.xpeak.snowsmc.robot.RobotPortalEntity>> ROBOT_PORTAL = ENTITIES.register("robot_portal",
            () -> EntityType.Builder.<com.xpeak.snowsmc.robot.RobotPortalEntity>of(com.xpeak.snowsmc.robot.RobotPortalEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).fireImmune().clientTrackingRange(10).updateInterval(20)
                    .build(SnowsMod.MODID + ":robot_portal"));

    public static final RegistryObject<EntityType<com.xpeak.snowsmc.robot.ThrownBlockEntity>> THROWN_BLOCK = ENTITIES.register("thrown_block",
            () -> EntityType.Builder.<com.xpeak.snowsmc.robot.ThrownBlockEntity>of(com.xpeak.snowsmc.robot.ThrownBlockEntity::new, MobCategory.MISC)
                    .sized(0.7F, 0.7F).clientTrackingRange(10).updateInterval(1)
                    .build(SnowsMod.MODID + ":thrown_block"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(CRAWLER.get(), CrawlerEntity.createAttributes().build());
    }

    private ModEntities() {}
}
