package com.xpeak.snowsmc;

import com.mojang.logging.LogUtils;
import com.xpeak.snowsmc.debug.SelfTest;
import com.xpeak.snowsmc.network.ModNetwork;
import com.xpeak.snowsmc.registry.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(SnowsMod.MODID)
public class SnowsMod {
    public static final String MODID = "snowsmc";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SnowsMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        // Snow's MC+: el contenido nuevo se apunta en los registros antes de registrarlos
        SnowContent.init();
        com.xpeak.snowsmc.animal.ModAnimals.init();
        com.xpeak.snowsmc.story.StoryContent.init();
        com.xpeak.snowsmc.boss.ModBosses.init();
        com.xpeak.snowsmc.thirst.ThirstContent.init();
        // v4: redstone, jetpack y el cielo
        com.xpeak.snowsmc.redstone.RedstoneContent.init();
        com.xpeak.snowsmc.jetpack.JetpackContent.init();
        com.xpeak.snowsmc.sky.SkyContent.init();
        // v5: la Llave Umbral y Aquaria (la dimension acuatica)
        com.xpeak.snowsmc.story.VaultContent.init();
        com.xpeak.snowsmc.aqua.AquaContent.init();
        com.xpeak.snowsmc.robot.RobotArmsV6.init();
        ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModBlockEntities.BLOCK_ENTITIES.register(bus);
        ModMenus.MENUS.register(bus);
        ModSounds.SOUNDS.register(bus);
        ModCreativeTabs.TABS.register(bus);
        ModLootModifiers.SERIALIZERS.register(bus);
        com.xpeak.snowsmc.jetpack.JetpackContent.SERIALIZERS.register(bus);
        com.xpeak.snowsmc.village.ModVillagers.POI.register(bus);
        com.xpeak.snowsmc.village.ModVillagers.PROFESSIONS.register(bus);
        com.xpeak.snowsmc.world.CodeStructure.TYPES.register(bus);
        com.xpeak.snowsmc.world.CodeStructure.PIECES.register(bus);
        com.xpeak.snowsmc.world.SnowFeatures.FEATURES.register(bus);
        com.xpeak.snowsmc.world.SnowEndBiomeSource.SOURCES.register(bus);
        com.xpeak.snowsmc.world.SnowBiomeSources.SOURCES.register(bus);
        bus.addListener(com.xpeak.snowsmc.boss.ModBosses::attributes);
        bus.addListener(com.xpeak.snowsmc.animal.ModAnimals::attributes);
        bus.addListener(com.xpeak.snowsmc.sky.SkyContent::attributes);
        bus.addListener(com.xpeak.snowsmc.aqua.AquaContent::attributes);
        bus.addListener(com.xpeak.snowsmc.animal.ModAnimals::spawnPlacements);
        bus.addListener(this::commonSetup);
        bus.addListener(ModEntities::registerAttributes);
        bus.addListener(ModCreativeTabs::addToVanillaTabs);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, EnderiteConfig.SPEC);
        ModNetwork.register();

        if (SelfTest.ENABLED) {
            MinecraftForge.EVENT_BUS.register(SelfTest.class);
        }
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("SnowMCPlus cargado: {} animales, {} jefes, {} estructuras", com.xpeak.snowsmc.animal.ModAnimals.SPECS.size(), com.xpeak.snowsmc.boss.ModBosses.DEFS.size(), com.xpeak.snowsmc.world.StructureBuilds.KINDS.size());
    }
}
