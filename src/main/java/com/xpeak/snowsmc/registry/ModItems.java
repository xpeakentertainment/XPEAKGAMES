package com.xpeak.snowsmc.registry;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.content.EnderiteMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.function.Supplier;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SnowsMod.MODID);

    private static Item.Properties fire() {
        return new Item.Properties().fireResistant();
    }

    // Materiales
    public static final RegistryObject<Item> ENDERITE_SCRAP = ITEMS.register("enderite_scrap", () -> new Item(fire()));
    public static final RegistryObject<Item> ENDERITE_INGOT = ITEMS.register("enderite_ingot", () -> new Item(fire()));
    public static final RegistryObject<Item> ENDERITE_UPGRADE_SMITHING_TEMPLATE = ITEMS.register("enderite_upgrade_smithing_template",
            ModItems::createUpgradeTemplate);

    // Herramientas (dano total x2 respecto a netherite: espada 16, hacha 20, pico 12, pala 13, azada 2)
    public static final RegistryObject<Item> ENDERITE_SWORD = ITEMS.register("enderite_sword",
            () -> new SwordItem(EnderiteMaterials.ENDERITE_TIER, 7, -2.4F, fire()));
    public static final RegistryObject<Item> ENDERITE_PICKAXE = ITEMS.register("enderite_pickaxe",
            () -> new PickaxeItem(EnderiteMaterials.ENDERITE_TIER, 3, -2.8F, fire()));
    public static final RegistryObject<Item> ENDERITE_AXE = ITEMS.register("enderite_axe",
            () -> new AxeItem(EnderiteMaterials.ENDERITE_TIER, 11.0F, -3.0F, fire()));
    public static final RegistryObject<Item> ENDERITE_SHOVEL = ITEMS.register("enderite_shovel",
            () -> new ShovelItem(EnderiteMaterials.ENDERITE_TIER, 4.0F, -3.0F, fire()));
    public static final RegistryObject<Item> ENDERITE_HOE = ITEMS.register("enderite_hoe",
            () -> new HoeItem(EnderiteMaterials.ENDERITE_TIER, -7, 0.0F, fire()));

    // Armadura
    public static final RegistryObject<Item> ENDERITE_HELMET = ITEMS.register("enderite_helmet",
            () -> new ArmorItem(EnderiteMaterials.ENDERITE_ARMOR, ArmorItem.Type.HELMET, fire()));
    public static final RegistryObject<Item> ENDERITE_CHESTPLATE = ITEMS.register("enderite_chestplate",
            () -> new ArmorItem(EnderiteMaterials.ENDERITE_ARMOR, ArmorItem.Type.CHESTPLATE, fire()));
    public static final RegistryObject<Item> ENDERITE_LEGGINGS = ITEMS.register("enderite_leggings",
            () -> new ArmorItem(EnderiteMaterials.ENDERITE_ARMOR, ArmorItem.Type.LEGGINGS, fire()));
    public static final RegistryObject<Item> ENDERITE_BOOTS = ITEMS.register("enderite_boots",
            () -> new ArmorItem(EnderiteMaterials.ENDERITE_ARMOR, ArmorItem.Type.BOOTS, fire()));

    // Bloques
    public static final RegistryObject<Item> ENDERITE_ORE = block(ModBlocks.ENDERITE_ORE, true);
    public static final RegistryObject<Item> ENDERITE_BLOCK = block(ModBlocks.ENDERITE_BLOCK, true);
    public static final RegistryObject<Item> ENDERITE_BRICKS = block(ModBlocks.ENDERITE_BRICKS, false);
    public static final RegistryObject<Item> CHISELED_ENDERITE_BRICKS = block(ModBlocks.CHISELED_ENDERITE_BRICKS, false);
    public static final RegistryObject<Item> ENDERITE_BRICK_STAIRS = block(ModBlocks.ENDERITE_BRICK_STAIRS, false);
    public static final RegistryObject<Item> ENDERITE_BRICK_SLAB = block(ModBlocks.ENDERITE_BRICK_SLAB, false);

    // Armadura robot
    public static final RegistryObject<Item> ROBOT_TORSO_BLUE = ITEMS.register("robot_torso_blue",
            () -> new com.xpeak.snowsmc.robot.RobotTorsoItem(com.xpeak.snowsmc.robot.RobotCore.BLUE, new Item.Properties()));
    public static final RegistryObject<Item> ROBOT_TORSO_RED = ITEMS.register("robot_torso_red",
            () -> new com.xpeak.snowsmc.robot.RobotTorsoItem(com.xpeak.snowsmc.robot.RobotCore.RED, new Item.Properties()));
    public static final RegistryObject<Item> ROBOT_TORSO_GREEN = ITEMS.register("robot_torso_green",
            () -> new com.xpeak.snowsmc.robot.RobotTorsoItem(com.xpeak.snowsmc.robot.RobotCore.GREEN, new Item.Properties()));
    public static final RegistryObject<Item> ROBOT_ARM_CHAINSAW = ITEMS.register("robot_arm_chainsaw",
            () -> new com.xpeak.snowsmc.robot.RobotArmItem(com.xpeak.snowsmc.robot.RobotArmType.CHAINSAW, new Item.Properties()));
    public static final RegistryObject<Item> ROBOT_ARM_ROCKET = ITEMS.register("robot_arm_rocket",
            () -> new com.xpeak.snowsmc.robot.RobotArmItem(com.xpeak.snowsmc.robot.RobotArmType.ROCKET, new Item.Properties()));
    public static final RegistryObject<Item> ROBOT_ARM_HARPOON = arm("robot_arm_harpoon", com.xpeak.snowsmc.robot.RobotArmType.HARPOON);
    public static final RegistryObject<Item> ROBOT_ARM_FLAMETHROWER = arm("robot_arm_flamethrower", com.xpeak.snowsmc.robot.RobotArmType.FLAMETHROWER);
    public static final RegistryObject<Item> ROBOT_ARM_PORTAL = arm("robot_arm_portal", com.xpeak.snowsmc.robot.RobotArmType.PORTAL);
    public static final RegistryObject<Item> ROBOT_ARM_EXO = arm("robot_arm_exo", com.xpeak.snowsmc.robot.RobotArmType.EXO);
    public static final RegistryObject<Item> ROBOT_ARM_ILLUSION = arm("robot_arm_illusion", com.xpeak.snowsmc.robot.RobotArmType.ILLUSION);
    public static final RegistryObject<Item> ROBOT_ARM_CATAPULT = arm("robot_arm_catapult", com.xpeak.snowsmc.robot.RobotArmType.CATAPULT);
    public static final RegistryObject<Item> ROBOT_ARM_TOXIC = arm("robot_arm_toxic", com.xpeak.snowsmc.robot.RobotArmType.TOXIC);
    public static final RegistryObject<Item> ROBOT_ARM_TESLA = arm("robot_arm_tesla", com.xpeak.snowsmc.robot.RobotArmType.TESLA);
    public static final RegistryObject<Item> ROBOT_ARM_CRYO = arm("robot_arm_cryo", com.xpeak.snowsmc.robot.RobotArmType.CRYO);
    public static final RegistryObject<Item> ROBOT_ARM_DRILL = arm("robot_arm_drill", com.xpeak.snowsmc.robot.RobotArmType.DRILL);
    public static final RegistryObject<Item> ROBOT_ARM_GRAVITY = arm("robot_arm_gravity", com.xpeak.snowsmc.robot.RobotArmType.GRAVITY);
    public static final RegistryObject<Item> ROBOT_ARM_SHIELD = arm("robot_arm_shield", com.xpeak.snowsmc.robot.RobotArmType.SHIELD);
    // v6
    public static final RegistryObject<Item> ROBOT_ARM_CLAW = arm("robot_arm_claw", com.xpeak.snowsmc.robot.RobotArmType.CLAW);
    public static final RegistryObject<Item> ROBOT_ARM_REDSTONE = arm("robot_arm_redstone", com.xpeak.snowsmc.robot.RobotArmType.REDSTONE);
    public static final RegistryObject<Item> ROBOT_ARM_NUCLEAR = arm("robot_arm_nuclear", com.xpeak.snowsmc.robot.RobotArmType.NUCLEAR);
    public static final RegistryObject<Item> ROBOT_ARM_MAXIMIZER = arm("robot_arm_maximizer", com.xpeak.snowsmc.robot.RobotArmType.MAXIMIZER);
    public static final RegistryObject<Item> ROBOT_ARM_MINIMIZER = arm("robot_arm_minimizer", com.xpeak.snowsmc.robot.RobotArmType.MINIMIZER);
    public static final RegistryObject<Item> ROBOT_ARM_MINIGUN = arm("robot_arm_minigun", com.xpeak.snowsmc.robot.RobotArmType.MINIGUN);
    public static final RegistryObject<Item> ROBOT_ARM_SNIPER = arm("robot_arm_sniper", com.xpeak.snowsmc.robot.RobotArmType.SNIPER);
    // Municion propia de cada brazo
    public static final RegistryObject<Item> FUEL_CANISTER = ammo("fuel_canister", "flamethrower");
    public static final RegistryObject<Item> PORTAL_CELL = ammo("portal_cell", "portal");
    public static final RegistryObject<Item> EXO_BATTERY = ammo("exo_battery", "exo");
    public static final RegistryObject<Item> ILLUSION_CARTRIDGE = ammo("illusion_cartridge", "illusion");
    public static final RegistryObject<Item> CATAPULT_SPRING = ammo("catapult_spring", "catapult");
    public static final RegistryObject<Item> TOXIC_CANISTER = ammo("toxic_canister", "toxic");
    public static final RegistryObject<Item> TESLA_CELL = ammo("tesla_cell", "tesla");
    public static final RegistryObject<Item> CRYO_CANISTER = ammo("cryo_canister", "cryo");
    public static final RegistryObject<Item> GRAVITY_CORE = ammo("gravity_core", "gravity");
    public static final RegistryObject<Item> SHIELD_CELL = ammo("shield_cell", "shield");
    public static final RegistryObject<Item> NUKE_WARHEAD = ammo("nuke_warhead", "nuclear");
    public static final RegistryObject<Item> GROW_CELL = ammo("grow_cell", "maximizer");
    public static final RegistryObject<Item> SHRINK_CELL = ammo("shrink_cell", "minimizer");
    public static final RegistryObject<Item> BULLET_BELT = ammo("bullet_belt", "minigun");
    public static final RegistryObject<Item> SNIPER_ROUND = ammo("sniper_round", "sniper");
    public static final RegistryObject<Item> ENGINEERING_TABLE = block(ModBlocks.ENGINEERING_TABLE, false);

    // Utilidades
    public static final RegistryObject<Item> QUICKSAND = block(ModBlocks.QUICKSAND, false);
    public static final RegistryObject<Item> MAGNET = block(ModBlocks.MAGNET, false);
    public static final RegistryObject<Item> PORTABLE_MAGNET = ITEMS.register("portable_magnet",
            () -> new com.xpeak.snowsmc.magnet.PortableMagnetItem(new Item.Properties().stacksTo(1)));

    // Huevo del Crawler
    public static final RegistryObject<Item> CRAWLER_SPAWN_EGG = ITEMS.register("crawler_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CRAWLER, 0x0B0B0D, 0x8A0B0B, new Item.Properties()));

    private static RegistryObject<Item> arm(String name, com.xpeak.snowsmc.robot.RobotArmType type) {
        return ITEMS.register(name, () -> new com.xpeak.snowsmc.robot.RobotArmItem(type, new Item.Properties()));
    }

    private static RegistryObject<Item> ammo(String name, String arm) {
        return ITEMS.register(name, () -> new com.xpeak.snowsmc.robot.AmmoItem(arm, new Item.Properties()));
    }

    private static RegistryObject<Item> block(RegistryObject<? extends Block> block, boolean fireResistant) {
        Supplier<Item> s = () -> new BlockItem(block.get(), fireResistant ? fire() : new Item.Properties());
        return ITEMS.register(block.getId().getPath(), s);
    }

    private static SmithingTemplateItem createUpgradeTemplate() {
        ChatFormatting blue = ChatFormatting.BLUE;
        ChatFormatting gray = ChatFormatting.GRAY;
        return new SmithingTemplateItem(
                Component.translatable("item.snowsmc.smithing_template.enderite_upgrade.applies_to").withStyle(blue),
                Component.translatable("item.snowsmc.smithing_template.enderite_upgrade.ingredients").withStyle(blue),
                Component.translatable("upgrade.snowsmc.enderite_upgrade").withStyle(gray),
                Component.translatable("item.snowsmc.smithing_template.enderite_upgrade.base_slot_description"),
                Component.translatable("item.snowsmc.smithing_template.enderite_upgrade.additions_slot_description"),
                List.of(new ResourceLocation("item/empty_armor_slot_helmet"), new ResourceLocation("item/empty_slot_sword"),
                        new ResourceLocation("item/empty_armor_slot_chestplate"), new ResourceLocation("item/empty_slot_pickaxe"),
                        new ResourceLocation("item/empty_armor_slot_leggings"), new ResourceLocation("item/empty_slot_axe"),
                        new ResourceLocation("item/empty_armor_slot_boots"), new ResourceLocation("item/empty_slot_hoe"),
                        new ResourceLocation("item/empty_slot_shovel")),
                List.of(new ResourceLocation("item/empty_slot_ingot")));
    }

    private ModItems() {}
}
