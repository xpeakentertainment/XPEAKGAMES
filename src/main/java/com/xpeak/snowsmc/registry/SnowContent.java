package com.xpeak.snowsmc.registry;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.gear.AmuletItem;
import com.xpeak.snowsmc.gear.Gem;
import com.xpeak.snowsmc.gear.GearMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Contenido nuevo de Snow's MC+: comida, equipo de cobre/amatista/esmeralda, gemas, bloques del End y bloques de trabajo. */
public final class SnowContent {
    private static boolean done;

    // ------------------------------------------------------------------ comida
    public static RegistryObject<Item> BANANA, COCONUT, MANGO, PEANUT, CORN, BLUEBERRIES, RAW_VENISON, COOKED_VENISON, BANANA_BREAD,
            FRUIT_SALAD, VOID_JELLY, GUIDE_BOOK;

    // ------------------------------------------------------------------ equipo: [material] -> herramientas y armaduras
    public static final Map<String, Map<String, RegistryObject<Item>>> GEAR = new LinkedHashMap<>();

    // ------------------------------------------------------------------ gemas
    public static final Map<Gem, RegistryObject<Item>> GEMS = new EnumMap<>(Gem.class);
    public static final Map<Gem, RegistryObject<Item>> AMULETS = new EnumMap<>(Gem.class);
    public static final Map<Gem, RegistryObject<Block>> GEM_BLOCKS = new EnumMap<>(Gem.class);
    public static final Map<Gem, RegistryObject<Block>> ORES = new EnumMap<>(Gem.class);
    public static final Map<Gem, RegistryObject<Block>> DEEP_ORES = new EnumMap<>(Gem.class);

    // ------------------------------------------------------------------ End
    public static RegistryObject<Block> STAR_MOSS, STAR_LOG, STAR_PLANKS, STAR_LEAVES, STAR_SAPLING, VOID_CRYSTAL, VOID_MUD, VOID_REEDS, STAR_FLOWER;

    // ------------------------------------------------------------------ bloques de trabajo de aldeanos
    public static RegistryObject<Block> MINERALOGIST_TABLE, JEWELER_BENCH, ZOOKEEPER_TROUGH, HERBALIST_CAULDRON;

    public static final Map<String, RegistryObject<Item>> BLOCK_ITEMS = new LinkedHashMap<>();

    public static void init() {
        if (done) return;
        done = true;
        // comida
        BANANA = food("banana", new FoodProperties.Builder().nutrition(3).saturationMod(0.4F).build());
        COCONUT = food("coconut", new FoodProperties.Builder().nutrition(4).saturationMod(0.6F).build());
        MANGO = food("mango", new FoodProperties.Builder().nutrition(4).saturationMod(0.5F).build());
        PEANUT = food("peanut", new FoodProperties.Builder().nutrition(2).saturationMod(0.3F).fast().build());
        CORN = food("corn", new FoodProperties.Builder().nutrition(3).saturationMod(0.5F).build());
        BLUEBERRIES = food("blueberries", new FoodProperties.Builder().nutrition(2).saturationMod(0.3F).fast().build());
        RAW_VENISON = food("raw_venison", new FoodProperties.Builder().nutrition(3).saturationMod(0.3F).meat().build());
        COOKED_VENISON = food("cooked_venison", new FoodProperties.Builder().nutrition(8).saturationMod(0.8F).meat().build());
        BANANA_BREAD = food("banana_bread", new FoodProperties.Builder().nutrition(7).saturationMod(0.7F).build());
        FRUIT_SALAD = ModItems.ITEMS.register("fruit_salad", () -> new BowlFoodItem(new Item.Properties().stacksTo(1)
                .food(new FoodProperties.Builder().nutrition(9).saturationMod(0.8F)
                        .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 1.0F).build())));
        VOID_JELLY = food("void_jelly", new FoodProperties.Builder().nutrition(4).saturationMod(0.4F).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.LEVITATION, 60, 0), 1.0F)
                .effect(() -> new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0), 1.0F).build());

        GUIDE_BOOK = ModItems.ITEMS.register("guide_book", com.xpeak.snowsmc.content.SnowGuide.GuideItem::new);

        // equipo
        gear("copper", GearMaterials.COPPER, GearMaterials.COPPER_ARMOR, new float[]{3, 1, 7.0F, 1.5F, -1}, new float[]{-2.4F, -2.8F, -3.2F, -3.0F, -2.0F});
        gear("amethyst", GearMaterials.AMETHYST, GearMaterials.AMETHYST_ARMOR, new float[]{3, 1, 6.0F, 1.5F, -2}, new float[]{-2.2F, -2.6F, -3.0F, -2.8F, -0.5F});
        gear("emerald", GearMaterials.EMERALD, GearMaterials.EMERALD_ARMOR, new float[]{3, 1, 5.0F, 1.5F, -3}, new float[]{-2.4F, -2.8F, -3.0F, -3.0F, 0.0F});

        // gemas
        for (Gem g : Gem.values()) {
            GEMS.put(g, ModItems.ITEMS.register(g.id, () -> new Item(new Item.Properties())));
            AMULETS.put(g, ModItems.ITEMS.register(g.id + "_amulet", () -> new AmuletItem(g, new Item.Properties().rarity(Rarity.UNCOMMON))));
            GEM_BLOCKS.put(g, block(g.id + "_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops().strength(5.0F, 6.0F).sound(SoundType.AMETHYST))));
            if (g.overworld()) {
                ORES.put(g, block(g.id + "_ore", () -> new DropExperienceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                        .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(3.0F, 3.0F), UniformInt.of(3, 7))));
                DEEP_ORES.put(g, block("deepslate_" + g.id + "_ore", () -> new DropExperienceBlock(BlockBehaviour.Properties.of()
                        .mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                        .strength(4.5F, 3.0F).sound(SoundType.DEEPSLATE), UniformInt.of(3, 7))));
            } else if (g.dimension.equals("nether")) {
                ORES.put(g, block(g.id + "_ore", () -> new DropExperienceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NETHER)
                        .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(3.0F, 3.0F)
                        .sound(SoundType.NETHER_ORE), UniformInt.of(3, 7))));
            } else {
                ORES.put(g, block(g.id + "_ore", () -> new DropExperienceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                        .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(4.0F, 9.0F), UniformInt.of(4, 8))));
            }
        }

        // End
        STAR_MOSS = block("star_moss", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 9.0F)
                .requiresCorrectToolForDrops().sound(SoundType.MOSS)));
        STAR_LOG = block("star_log", () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD)));
        STAR_PLANKS = block("star_planks", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(SoundType.WOOD)));
        STAR_LEAVES = block("star_leaves", () -> new LeavesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                .strength(0.2F).randomTicks().sound(SoundType.AZALEA_LEAVES).noOcclusion().lightLevel(s -> 9)
                .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
        STAR_SAPLING = block("star_sapling", () -> new EndSapling(new AbstractTreeGrower() {
            @Override
            protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean bees) {
                return ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation(SnowsMod.MODID, "star_tree"));
            }
        }, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.GRASS)));
        VOID_CRYSTAL = block("void_crystal", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5F)
                .sound(SoundType.AMETHYST).lightLevel(s -> 12).requiresCorrectToolForDrops()));
        VOID_MUD = block("void_mud", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.6F)
                .sound(SoundType.MUD)));
        VOID_REEDS = block("void_reeds", () -> new EndPlant(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission()
                .instabreak().sound(SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ)));
        STAR_FLOWER = block("star_flower", () -> new EndPlant(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).noCollission()
                .instabreak().sound(SoundType.GRASS).lightLevel(s -> 6).offsetType(BlockBehaviour.OffsetType.XZ)));

        // bloques de trabajo
        MINERALOGIST_TABLE = block("mineralogist_table", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(2.5F).sound(SoundType.STONE)));
        JEWELER_BENCH = block("jeweler_bench", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F)
                .sound(SoundType.WOOD)));
        ZOOKEEPER_TROUGH = block("zookeeper_trough", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F)
                .sound(SoundType.WOOD)));
        HERBALIST_CAULDRON = block("herbalist_cauldron", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(2.0F).sound(SoundType.METAL).noOcclusion()));
    }

    private static RegistryObject<Item> food(String id, FoodProperties food) {
        return ModItems.ITEMS.register(id, () -> new Item(new Item.Properties().food(food)));
    }

    private static RegistryObject<Block> block(String id, Supplier<Block> b) {
        RegistryObject<Block> ro = ModBlocks.BLOCKS.register(id, b);
        BLOCK_ITEMS.put(id, ModItems.ITEMS.register(id, () -> new BlockItem(ro.get(), new Item.Properties())));
        return ro;
    }

    /** dmg/speed: espada, pico, hacha, pala, azada. */
    private static void gear(String mat, Tier tier, ArmorMaterial armor, float[] dmg, float[] speed) {
        Map<String, RegistryObject<Item>> m = new LinkedHashMap<>();
        m.put("sword", ModItems.ITEMS.register(mat + "_sword", () -> new SwordItem(tier, (int) dmg[0], speed[0], new Item.Properties())));
        m.put("pickaxe", ModItems.ITEMS.register(mat + "_pickaxe", () -> new PickaxeItem(tier, (int) dmg[1], speed[1], new Item.Properties())));
        m.put("axe", ModItems.ITEMS.register(mat + "_axe", () -> new AxeItem(tier, dmg[2], speed[2], new Item.Properties())));
        m.put("shovel", ModItems.ITEMS.register(mat + "_shovel", () -> new ShovelItem(tier, dmg[3], speed[3], new Item.Properties())));
        m.put("hoe", ModItems.ITEMS.register(mat + "_hoe", () -> new HoeItem(tier, (int) dmg[4], speed[4], new Item.Properties())));
        m.put("helmet", ModItems.ITEMS.register(mat + "_helmet", () -> new ArmorItem(armor, ArmorItem.Type.HELMET, new Item.Properties())));
        m.put("chestplate", ModItems.ITEMS.register(mat + "_chestplate", () -> new ArmorItem(armor, ArmorItem.Type.CHESTPLATE, new Item.Properties())));
        m.put("leggings", ModItems.ITEMS.register(mat + "_leggings", () -> new ArmorItem(armor, ArmorItem.Type.LEGGINGS, new Item.Properties())));
        m.put("boots", ModItems.ITEMS.register(mat + "_boots", () -> new ArmorItem(armor, ArmorItem.Type.BOOTS, new Item.Properties())));
        GEAR.put(mat, m);
    }

    /** Plantas del End: crecen sobre musgo estelar, lodo del vacio o piedra del End. */
    public static class EndPlant extends BushBlock {
        public EndPlant(Properties p) {
            super(p);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(STAR_MOSS.get()) || state.is(VOID_MUD.get()) || state.is(Blocks.END_STONE) || super.mayPlaceOn(state, level, pos);
        }
    }

    public static class EndSapling extends SaplingBlock {
        public EndSapling(AbstractTreeGrower grower, Properties p) {
            super(grower, p);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(STAR_MOSS.get()) || state.is(Blocks.END_STONE) || super.mayPlaceOn(state, level, pos);
        }
    }

    private SnowContent() {}
}
