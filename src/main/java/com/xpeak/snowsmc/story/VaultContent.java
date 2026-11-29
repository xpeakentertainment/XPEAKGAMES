package com.xpeak.snowsmc.story;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.registry.ModBlocks;
import com.xpeak.snowsmc.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

/**
 * Version 5: la Llave Umbral. El portal de la Ciudadela del Umbral tiene ahora una Cerradura: hacen falta las 6 gemas y la
 * llave, que guarda el Guardian de la Llave en la Boveda del Guardian (en las cuevas profundas del mundo normal).
 */
public final class VaultContent {
    public static final TagKey<Structure> VAULTS = TagKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, "keeper_vaults"));

    public static RegistryObject<Block> THRESHOLD_LOCK, VAULT_BRAZIER, VAULT_SEAL, KEEPER_ALTAR;
    public static RegistryObject<Item> THRESHOLD_KEY, VAULT_COMPASS;
    private static boolean done;

    public static void init() {
        if (done) return;
        done = true;
        THRESHOLD_LOCK = ModBlocks.BLOCKS.register("threshold_lock", () -> new ThresholdLockBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED).strength(-1.0F, 3600000.0F).sound(SoundType.NETHER_BRICKS).noLootTable()
                .lightLevel(s -> s.getValue(ThresholdLockBlock.UNLOCKED) ? 13 : 5)));
        VAULT_BRAZIER = ModBlocks.BLOCKS.register("vault_brazier", () -> new VaultBrazierBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.DEEPSLATE).strength(-1.0F, 3600000.0F).sound(SoundType.DEEPSLATE_BRICKS).noOcclusion().noLootTable()
                .lightLevel(s -> s.getValue(VaultBrazierBlock.LIT) ? 15 : 2)));
        VAULT_SEAL = ModBlocks.BLOCKS.register("vault_seal", () -> new Block(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_CYAN).strength(-1.0F, 3600000.0F).sound(SoundType.CHAIN).noLootTable().lightLevel(s -> 6)
                .pushReaction(PushReaction.BLOCK)));
        KEEPER_ALTAR = ModBlocks.BLOCKS.register("keeper_altar", () -> new KeeperAltarBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.DEEPSLATE).strength(-1.0F, 3600000.0F).sound(SoundType.DEEPSLATE_TILES).noOcclusion().noLootTable()
                .lightLevel(s -> 9)));
        ModItems.ITEMS.register("threshold_lock", () -> new BlockItem(THRESHOLD_LOCK.get(), new Item.Properties().rarity(Rarity.EPIC)));
        ModItems.ITEMS.register("vault_brazier", () -> new BlockItem(VAULT_BRAZIER.get(), new Item.Properties()));
        ModItems.ITEMS.register("vault_seal", () -> new BlockItem(VAULT_SEAL.get(), new Item.Properties()));
        ModItems.ITEMS.register("keeper_altar", () -> new BlockItem(KEEPER_ALTAR.get(), new Item.Properties()));
        THRESHOLD_KEY = ModItems.ITEMS.register("threshold_key", () -> new ThresholdKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)
                .fireResistant()));
        VAULT_COMPASS = ModItems.ITEMS.register("vault_compass", () -> new VaultCompassItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    }

    private VaultContent() {}
}
