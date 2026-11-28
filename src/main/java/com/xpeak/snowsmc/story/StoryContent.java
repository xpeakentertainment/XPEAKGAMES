package com.xpeak.snowsmc.story;

import com.xpeak.snowsmc.registry.ModBlocks;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.registry.SnowContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Contenido de la version 2: bloques de los biomas nuevos, Gemas del Umbral, portal, The Outer End y premios del jefe final. */
public final class StoryContent {
    private static boolean done;

    // biomas nuevos del mundo normal
    public static RegistryObject<Block> RED_MAPLE_LEAVES, GOLDEN_MAPLE_LEAVES, SALT_BLOCK, SALT_CRYSTAL, GLOWSHROOM;
    // biomas nuevos del Nether
    public static RegistryObject<Block> ASH_BLOCK, BLOOD_STONE, BLOOD_CRYSTAL, SPORE_MOSS, SPORE_CAP;
    // The Outer End y el portal del Umbral
    public static RegistryObject<Block> ABYSS_STONE, ABYSS_BRICKS, THRESHOLD_BRICKS, THRESHOLD_SOCKET, THRESHOLD_PORTAL;

    public static final Map<ThresholdGem, RegistryObject<Item>> GEMS = new EnumMap<>(ThresholdGem.class);
    public static RegistryObject<Item> SALT, THRESHOLD_EYE, VOID_HEART, VOID_BLADE;

    public static void init() {
        if (done) return;
        done = true;
        RED_MAPLE_LEAVES = block("red_maple_leaves", () -> new LeavesBlock(BlockBehaviour.Properties.copy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_RED)));
        GOLDEN_MAPLE_LEAVES = block("golden_maple_leaves", () -> new LeavesBlock(BlockBehaviour.Properties.copy(Blocks.OAK_LEAVES).mapColor(MapColor.GOLD)));
        SALT_BLOCK = block("salt_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.8F).sound(SoundType.CALCITE)));
        SALT_CRYSTAL = block("salt_crystal", () -> new GroundPlant(plant(MapColor.SNOW, 3).sound(SoundType.AMETHYST_CLUSTER),
                s -> s.is(SALT_BLOCK.get()) || s.is(Blocks.SAND) || s.is(Blocks.SANDSTONE)));
        GLOWSHROOM = block("glowshroom", () -> new GroundPlant(plant(MapColor.COLOR_CYAN, 10).sound(SoundType.FUNGUS),
                s -> s.is(Blocks.MYCELIUM) || s.is(Blocks.PODZOL) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.MOSS_BLOCK)
                        || s.is(SPORE_MOSS.get())));
        ASH_BLOCK = block("ash_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.6F).sound(SoundType.SAND)));
        BLOOD_STONE = block("blood_stone", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_NYLIUM).requiresCorrectToolForDrops()
                .strength(1.2F).sound(SoundType.NETHERRACK)));
        BLOOD_CRYSTAL = block("blood_crystal", () -> new GroundPlant(plant(MapColor.COLOR_RED, 11).sound(SoundType.AMETHYST_CLUSTER),
                s -> s.is(BLOOD_STONE.get()) || s.is(Blocks.NETHERRACK)));
        SPORE_MOSS = block("spore_moss", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_NYLIUM).requiresCorrectToolForDrops()
                .strength(0.6F).sound(SoundType.NYLIUM)));
        SPORE_CAP = block("spore_cap", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(1.0F)
                .sound(SoundType.SHROOMLIGHT).lightLevel(s -> 12)));
        ABYSS_STONE = block("abyss_stone", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops()
                .strength(3.0F, 1200.0F).sound(SoundType.DEEPSLATE)));
        ABYSS_BRICKS = block("abyss_bricks", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops()
                .strength(3.0F, 1200.0F).sound(SoundType.DEEPSLATE_BRICKS).lightLevel(s -> 3)));
        THRESHOLD_BRICKS = block("threshold_bricks", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                .strength(-1.0F, 3600000.0F).sound(SoundType.NETHER_BRICKS).lightLevel(s -> 4)));
        THRESHOLD_SOCKET = block("threshold_socket", () -> new ThresholdSocketBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                .strength(-1.0F, 3600000.0F).sound(SoundType.NETHER_BRICKS).lightLevel(s -> s.getValue(ThresholdSocketBlock.FILLED) ? 12 : 4)));
        THRESHOLD_PORTAL = ModBlocks.BLOCKS.register("threshold_portal", () -> new ThresholdPortalBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE).noCollission().lightLevel(s -> 15).strength(-1.0F, 3600000.0F).noLootTable()
                .pushReaction(PushReaction.BLOCK)));

        for (ThresholdGem g : ThresholdGem.values())
            GEMS.put(g, ModItems.ITEMS.register(g.itemId(), () -> new ThresholdGem.GemItem(g)));
        SALT = ModItems.ITEMS.register("salt", () -> new Item(new Item.Properties()));
        THRESHOLD_EYE = ModItems.ITEMS.register("threshold_eye", () -> new ThresholdEyeItem(new Item.Properties().rarity(Rarity.RARE)));
        VOID_HEART = ModItems.ITEMS.register("void_heart", () -> new VoidHeartItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
        VOID_BLADE = ModItems.ITEMS.register("void_blade", () -> new VoidBladeItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    }

    private static BlockBehaviour.Properties plant(MapColor c, int light) {
        return BlockBehaviour.Properties.of().mapColor(c).noCollission().instabreak().lightLevel(s -> light).offsetType(BlockBehaviour.OffsetType.XZ)
                .pushReaction(PushReaction.DESTROY);
    }

    private static RegistryObject<Block> block(String id, Supplier<Block> b) {
        RegistryObject<Block> ro = ModBlocks.BLOCKS.register(id, b);
        SnowContent.BLOCK_ITEMS.put(id, ModItems.ITEMS.register(id, () -> new BlockItem(ro.get(), new Item.Properties())));
        return ro;
    }

    /** Planta (cruz) que solo crece sobre ciertos bloques. */
    public static class GroundPlant extends BushBlock {
        private final Predicate<BlockState> ground;

        public GroundPlant(Properties p, Predicate<BlockState> ground) {
            super(p);
            this.ground = ground;
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return ground.test(state);
        }
    }

    private StoryContent() {}
}
