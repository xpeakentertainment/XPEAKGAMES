package com.xpeak.snowsmc.aqua;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.registry.ModBlocks;
import com.xpeak.snowsmc.registry.ModEntities;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.sky.SkyContent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Version 5: el Santuario Hundido y Aquaria, la dimension acuatica (cuevas inundadas unidas por tuneles, aldeas burbuja con
 * acualdeanos y el Golem de coral, palacios, templos, la guarida del Kraken y jardines de arrecife).
 */
public final class AquaContent {
    public static RegistryObject<Block> ABYSSAL_ROCK, BUBBLE_MEMBRANE, AQUA_PORTAL, AQUA_RETURN_PORTAL;
    public static RegistryObject<Item> AIR_KELP, BUBBLE_HELMET, ACUALDEANO_EGG, CORAL_GOLEM_EGG;
    public static RegistryObject<EntityType<Acualdeano>> ACUALDEANO;
    public static RegistryObject<EntityType<CoralGolem>> CORAL_GOLEM;
    public static RegistryObject<Feature<NoneFeatureConfiguration>> CAVES;
    private static boolean done;

    public static final ArmorMaterial BUBBLE_MAT = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return 22 * 13; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return 2; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.PRISMARINE_CRYSTALS); }
        @Override public String getName() { return SnowsMod.MODID + ":bubble"; }
        @Override public float getToughness() { return 0.0F; }
        @Override public float getKnockbackResistance() { return 0.0F; }
    };

    public static void init() {
        if (done) return;
        done = true;
        ABYSSAL_ROCK = ModBlocks.BLOCKS.register("abyssal_rock", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                .requiresCorrectToolForDrops().strength(2.0F, 8.0F).sound(SoundType.DEEPSLATE)));
        // membrana de las aldeas burbuja: se atraviesa andando, pero el agua no pasa
        BUBBLE_MEMBRANE = ModBlocks.BLOCKS.register("bubble_membrane", () -> new BubbleMembraneBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_LIGHT_BLUE).noCollission().forceSolidOn().noOcclusion().strength(-1.0F, 3600000.0F).noLootTable()
                .sound(SoundType.GLASS).lightLevel(s -> 4).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)
                .isRedstoneConductor((s, l, p) -> false).pushReaction(PushReaction.BLOCK)));
        AQUA_PORTAL = ModBlocks.BLOCKS.register("aqua_portal", () -> new AquaPortalBlock(portal(), false));
        AQUA_RETURN_PORTAL = ModBlocks.BLOCKS.register("aqua_return_portal", () -> new AquaPortalBlock(portal(), true));
        ModItems.ITEMS.register("abyssal_rock", () -> new BlockItem(ABYSSAL_ROCK.get(), new Item.Properties()));
        ModItems.ITEMS.register("bubble_membrane", () -> new BlockItem(BUBBLE_MEMBRANE.get(), new Item.Properties()));
        ModItems.ITEMS.register("aqua_portal", () -> new BlockItem(AQUA_PORTAL.get(), new Item.Properties().rarity(Rarity.EPIC)));
        ModItems.ITEMS.register("aqua_return_portal", () -> new BlockItem(AQUA_RETURN_PORTAL.get(), new Item.Properties().rarity(Rarity.EPIC)));

        AIR_KELP = ModItems.ITEMS.register("air_kelp", () -> new Desc(new Item.Properties().rarity(Rarity.UNCOMMON)
                .food(new FoodProperties.Builder().nutrition(2).saturationMod(0.4F).alwaysEat().fast()
                        .effect(() -> new MobEffectInstance(MobEffects.WATER_BREATHING, 2400, 0), 1.0F)
                        .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0), 1.0F).build())));
        BUBBLE_HELMET = ModItems.ITEMS.register("bubble_helmet", () -> new BubbleHelmet(new Item.Properties().rarity(Rarity.RARE)));

        ACUALDEANO = ModEntities.ENTITIES.register("acualdeano", () -> EntityType.Builder.<Acualdeano>of(Acualdeano::new, MobCategory.MISC)
                .sized(0.6F, 1.95F).clientTrackingRange(10).build(SnowsMod.MODID + ":acualdeano"));
        CORAL_GOLEM = ModEntities.ENTITIES.register("coral_golem", () -> EntityType.Builder.<CoralGolem>of(CoralGolem::new, MobCategory.MISC)
                .sized(1.4F, 2.7F).clientTrackingRange(10).build(SnowsMod.MODID + ":coral_golem"));
        ACUALDEANO_EGG = ModItems.ITEMS.register("acualdeano_spawn_egg", () -> new ForgeSpawnEggItem(ACUALDEANO, 0x2A8A9A, 0xF0C060, new Item.Properties()));
        CORAL_GOLEM_EGG = ModItems.ITEMS.register("coral_golem_spawn_egg", () -> new ForgeSpawnEggItem(CORAL_GOLEM, 0xE05A7A, 0x3AC0B0, new Item.Properties()));
        CAVES = com.xpeak.snowsmc.world.SnowFeatures.FEATURES.register("aqua_caves", AquaCaves::new);
    }

    private static BlockBehaviour.Properties portal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).noCollission().forceSolidOn().noOcclusion().strength(-1.0F, 3600000.0F)
                .noLootTable().lightLevel(s -> 13).sound(SoundType.GLASS).pushReaction(PushReaction.BLOCK)
                .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false);
    }

    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ACUALDEANO.get(), Acualdeano.createAttributes().build());
        event.put(CORAL_GOLEM.get(), CoralGolem.createAttributes().build());
    }

    /** Objeto con una linea de descripcion. */
    public static class Desc extends Item {
        public Desc(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
            tips.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.AQUA));
        }
    }

    /** Casco burbuja: bajo el agua respiras y ves (la respiracion y la vision se dan desde AquaRealm). */
    public static class BubbleHelmet extends SkyContent.DescArmor {
        public BubbleHelmet(Properties p) {
            super(BUBBLE_MAT, ArmorItem.Type.HELMET, p);
        }
    }

    private AquaContent() {}
}
