package com.xpeak.snowsmc.village;

import com.google.common.collect.ImmutableSet;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.registry.SnowContent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** Profesiones nuevas: Minerologo, Joyero, Zoologo y Herbolario (este ultimo vive en las aldeas del pantano). */
public final class ModVillagers {
    public static final DeferredRegister<PoiType> POI = DeferredRegister.create(ForgeRegistries.POI_TYPES, SnowsMod.MODID);
    public static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(ForgeRegistries.VILLAGER_PROFESSIONS, SnowsMod.MODID);

    public static final RegistryObject<PoiType> MINERALOGIST_POI = poi("mineralogist", () -> SnowContent.MINERALOGIST_TABLE.get());
    public static final RegistryObject<PoiType> JEWELER_POI = poi("jeweler", () -> SnowContent.JEWELER_BENCH.get());
    public static final RegistryObject<PoiType> ZOOKEEPER_POI = poi("zookeeper", () -> SnowContent.ZOOKEEPER_TROUGH.get());
    public static final RegistryObject<PoiType> HERBALIST_POI = poi("herbalist", () -> SnowContent.HERBALIST_CAULDRON.get());

    public static final RegistryObject<VillagerProfession> MINERALOGIST = profession("mineralogist", MINERALOGIST_POI, SoundEvents.VILLAGER_WORK_TOOLSMITH);
    public static final RegistryObject<VillagerProfession> JEWELER = profession("jeweler", JEWELER_POI, SoundEvents.VILLAGER_WORK_ARMORER);
    public static final RegistryObject<VillagerProfession> ZOOKEEPER = profession("zookeeper", ZOOKEEPER_POI, SoundEvents.VILLAGER_WORK_SHEPHERD);
    public static final RegistryObject<VillagerProfession> HERBALIST = profession("herbalist", HERBALIST_POI, SoundEvents.VILLAGER_WORK_CLERIC);

    private static RegistryObject<PoiType> poi(String name, Supplier<Block> block) {
        return POI.register(name, () -> new PoiType(ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 1, 1));
    }

    private static RegistryObject<VillagerProfession> profession(String name, RegistryObject<PoiType> poi, SoundEvent sound) {
        return PROFESSIONS.register(name, () -> new VillagerProfession(name, h -> h.is(poi.getKey()), h -> h.is(poi.getKey()),
                ImmutableSet.of(), ImmutableSet.of(), sound));
    }

    private ModVillagers() {}
}
