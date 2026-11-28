package com.xpeak.snowsmc.registry;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.magnet.MagnetBlockEntity;
import com.xpeak.snowsmc.robot.EngineeringTableBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SnowsMod.MODID);

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<MagnetBlockEntity>> MAGNET = BLOCK_ENTITIES.register("magnet",
            () -> BlockEntityType.Builder.of(MagnetBlockEntity::new, ModBlocks.MAGNET.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<EngineeringTableBlockEntity>> ENGINEERING_TABLE = BLOCK_ENTITIES.register("engineering_table",
            () -> BlockEntityType.Builder.of(EngineeringTableBlockEntity::new, ModBlocks.ENGINEERING_TABLE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<com.xpeak.snowsmc.robot.IllusionBlockEntity>> ILLUSION = BLOCK_ENTITIES.register("illusion_block",
            () -> BlockEntityType.Builder.of(com.xpeak.snowsmc.robot.IllusionBlockEntity::new, ModBlocks.ILLUSION_BLOCK.get()).build(null));

    private ModBlockEntities() {}
}
