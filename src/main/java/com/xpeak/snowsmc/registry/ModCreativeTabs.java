package com.xpeak.snowsmc.registry;

import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SnowsMod.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.snowsmc"))
            .icon(() -> new ItemStack(ModItems.ENDERITE_INGOT.get()))
            .displayItems((params, out) -> {
                out.accept(ModItems.ENDERITE_ORE.get());
                out.accept(ModItems.ENDERITE_SCRAP.get());
                out.accept(ModItems.ENDERITE_INGOT.get());
                out.accept(ModItems.ENDERITE_UPGRADE_SMITHING_TEMPLATE.get());
                out.accept(ModItems.ENDERITE_BLOCK.get());
                out.accept(ModItems.ENDERITE_BRICKS.get());
                out.accept(ModItems.CHISELED_ENDERITE_BRICKS.get());
                out.accept(ModItems.ENDERITE_BRICK_STAIRS.get());
                out.accept(ModItems.ENDERITE_BRICK_SLAB.get());
                out.accept(ModItems.ENDERITE_SWORD.get());
                out.accept(ModItems.ENDERITE_PICKAXE.get());
                out.accept(ModItems.ENDERITE_AXE.get());
                out.accept(ModItems.ENDERITE_SHOVEL.get());
                out.accept(ModItems.ENDERITE_HOE.get());
                out.accept(ModItems.ENDERITE_HELMET.get());
                out.accept(ModItems.ENDERITE_CHESTPLATE.get());
                out.accept(ModItems.ENDERITE_LEGGINGS.get());
                out.accept(ModItems.ENDERITE_BOOTS.get());
                out.accept(ModItems.CRAWLER_SPAWN_EGG.get());
                out.accept(ModItems.ENGINEERING_TABLE.get());
                out.accept(ModItems.ROBOT_TORSO_BLUE.get());
                out.accept(ModItems.ROBOT_TORSO_RED.get());
                out.accept(ModItems.ROBOT_TORSO_GREEN.get());
                out.accept(ModItems.ROBOT_ARM_CHAINSAW.get());
                ItemStack loaded = new ItemStack(ModItems.ROBOT_ARM_ROCKET.get());
                out.accept(loaded);
                ItemStack full = new ItemStack(ModItems.ROBOT_ARM_ROCKET.get());
                com.xpeak.snowsmc.robot.RobotHelper.setAmmo(full, com.xpeak.snowsmc.robot.RobotHelper.MAX_AMMO);
                out.accept(full);
                out.accept(ModItems.ROBOT_ARM_HARPOON.get());
                out.accept(ModItems.ROBOT_ARM_DRILL.get());
                for (var arm : java.util.List.of(ModItems.ROBOT_ARM_FLAMETHROWER, ModItems.ROBOT_ARM_PORTAL, ModItems.ROBOT_ARM_EXO,
                        ModItems.ROBOT_ARM_ILLUSION, ModItems.ROBOT_ARM_CATAPULT, ModItems.ROBOT_ARM_TOXIC, ModItems.ROBOT_ARM_TESLA, ModItems.ROBOT_ARM_CRYO,
                        ModItems.ROBOT_ARM_GRAVITY, ModItems.ROBOT_ARM_SHIELD, ModItems.ROBOT_ARM_NUCLEAR, ModItems.ROBOT_ARM_MAXIMIZER,
                        ModItems.ROBOT_ARM_MINIMIZER, ModItems.ROBOT_ARM_MINIGUN, ModItems.ROBOT_ARM_SNIPER)) {
                    out.accept(new ItemStack(arm.get()));
                    ItemStack charged = new ItemStack(arm.get());
                    com.xpeak.snowsmc.robot.RobotHelper.setAmmo(charged, Integer.MAX_VALUE);
                    out.accept(charged);
                }
                out.accept(ModItems.FUEL_CANISTER.get());
                out.accept(ModItems.PORTAL_CELL.get());
                out.accept(ModItems.EXO_BATTERY.get());
                out.accept(ModItems.ILLUSION_CARTRIDGE.get());
                out.accept(ModItems.CATAPULT_SPRING.get());
                out.accept(ModItems.TOXIC_CANISTER.get());
                out.accept(ModItems.TESLA_CELL.get());
                out.accept(ModItems.CRYO_CANISTER.get());
                out.accept(ModItems.GRAVITY_CORE.get());
                out.accept(ModItems.ROBOT_ARM_CLAW.get());
                out.accept(ModItems.ROBOT_ARM_REDSTONE.get());
                out.accept(ModItems.SHIELD_CELL.get());
                out.accept(ModItems.NUKE_WARHEAD.get());
                out.accept(ModItems.GROW_CELL.get());
                out.accept(ModItems.SHRINK_CELL.get());
                out.accept(ModItems.BULLET_BELT.get());
                out.accept(ModItems.SNIPER_ROUND.get());
                out.accept(ModItems.QUICKSAND.get());
                out.accept(ModItems.MAGNET.get());
                out.accept(ModItems.PORTABLE_MAGNET.get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> ANIMALS = TABS.register("animals", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.snowsmc.animals"))
            .withTabsBefore(MAIN.getId())
            .icon(() -> new ItemStack(SnowContent.BANANA.get()))
            .displayItems((params, out) -> {
                for (var egg : com.xpeak.snowsmc.animal.ModAnimals.EGGS.values()) out.accept(egg.get());
                for (var food : java.util.List.of(SnowContent.BANANA, SnowContent.COCONUT, SnowContent.MANGO, SnowContent.PEANUT, SnowContent.CORN,
                        SnowContent.BLUEBERRIES, SnowContent.RAW_VENISON, SnowContent.COOKED_VENISON, SnowContent.BANANA_BREAD,
                        SnowContent.FRUIT_SALAD, SnowContent.VOID_JELLY)) out.accept(food.get());
                out.accept(SnowContent.BLOCK_ITEMS.get("zookeeper_trough").get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> GEAR = TABS.register("gear", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.snowsmc.gear"))
            .withTabsBefore(ANIMALS.getId())
            .icon(() -> new ItemStack(SnowContent.GEMS.get(com.xpeak.snowsmc.gear.Gem.RUBY).get()))
            .displayItems((params, out) -> {
                for (var m : SnowContent.GEAR.values()) for (var it : m.values()) out.accept(it.get());
                for (var g : com.xpeak.snowsmc.gear.Gem.values()) {
                    out.accept(SnowContent.GEMS.get(g).get());
                    out.accept(SnowContent.AMULETS.get(g).get());
                }
                out.accept(SnowContent.GUIDE_BOOK.get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> BLOCKS = TABS.register("blocks", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.snowsmc.blocks"))
            .withTabsBefore(GEAR.getId())
            .icon(() -> new ItemStack(SnowContent.BLOCK_ITEMS.get("star_log").get()))
            .displayItems((params, out) -> {
                for (var it : SnowContent.BLOCK_ITEMS.values()) out.accept(it.get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> STORY = TABS.register("story", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.snowsmc.story"))
            .withTabsBefore(BLOCKS.getId())
            .icon(() -> new ItemStack(com.xpeak.snowsmc.story.StoryContent.GEMS.get(com.xpeak.snowsmc.story.ThresholdGem.EMBER).get()))
            .displayItems((params, out) -> {
                for (var g : com.xpeak.snowsmc.story.ThresholdGem.values()) out.accept(com.xpeak.snowsmc.story.StoryContent.GEMS.get(g).get());
                out.accept(com.xpeak.snowsmc.story.StoryContent.THRESHOLD_EYE.get());
                out.accept(com.xpeak.snowsmc.story.StoryContent.VOID_HEART.get());
                out.accept(com.xpeak.snowsmc.story.StoryContent.VOID_BLADE.get());
                out.accept(com.xpeak.snowsmc.story.Codex.create());
                out.accept(com.xpeak.snowsmc.thirst.ThirstContent.PURIFIED_WATER.get());
                out.accept(com.xpeak.snowsmc.thirst.ThirstContent.ENERGY_DRINK.get());
                for (var egg : com.xpeak.snowsmc.boss.ModBosses.EGGS.values()) out.accept(egg.get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> REDSTONE = TABS.register("redstone", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.snowsmc.redstone"))
            .withTabsBefore(STORY.getId())
            .icon(() -> new ItemStack(com.xpeak.snowsmc.redstone.RedstoneContent.ITEMS.get("and_gate").get()))
            .displayItems((params, out) -> {
                for (var it : com.xpeak.snowsmc.redstone.RedstoneContent.ITEMS.values()) out.accept(it.get());
                out.accept(com.xpeak.snowsmc.jetpack.JetpackContent.JETPACK.get());
                out.accept(com.xpeak.snowsmc.jetpack.JetpackContent.JETPACK_FUEL.get());
                for (var torso : java.util.List.of(ModItems.ROBOT_TORSO_BLUE, ModItems.ROBOT_TORSO_RED, ModItems.ROBOT_TORSO_GREEN))
                    out.accept(com.xpeak.snowsmc.jetpack.Jetpack.fuse(new ItemStack(torso.get())));
            })
            .build());

    public static final RegistryObject<CreativeModeTab> SKY = TABS.register("sky", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.snowsmc.sky"))
            .withTabsBefore(REDSTONE.getId())
            .icon(() -> new ItemStack(com.xpeak.snowsmc.sky.SkyContent.ANGEL_FEATHER.get()))
            .displayItems((params, out) -> {
                out.accept(com.xpeak.snowsmc.sky.SkyContent.CLOUD_ITEM.get());
                out.accept(com.xpeak.snowsmc.sky.SkyContent.SKY_FLOWER_ITEM.get());
                out.accept(com.xpeak.snowsmc.sky.SkyContent.ANGEL_FEATHER.get());
                out.accept(com.xpeak.snowsmc.sky.SkyContent.CELESTIAL_APPLE.get());
                out.accept(com.xpeak.snowsmc.sky.SkyContent.HALO.get());
                out.accept(com.xpeak.snowsmc.sky.SkyContent.CLOUD_BOOTS.get());
                out.accept(com.xpeak.snowsmc.sky.SkyContent.CELESTIAL_SWORD.get());
                out.accept(com.xpeak.snowsmc.sky.SkyContent.ANGELANO_EGG.get());
                out.accept(com.xpeak.snowsmc.sky.SkyContent.GODLEM_EGG.get());
                out.accept(com.xpeak.snowsmc.thirst.ThirstContent.HOT_CHOCOLATE.get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> AQUA = TABS.register("aquaria", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.snowsmc.aquaria"))
            .withTabsBefore(SKY.getId())
            .icon(() -> new ItemStack(com.xpeak.snowsmc.aqua.AquaContent.BUBBLE_HELMET.get()))
            .displayItems((params, out) -> {
                for (String id : new String[]{"abyssal_rock", "bubble_membrane", "aqua_portal", "aqua_return_portal"})
                    out.accept(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("snowsmc", id)));
                out.accept(com.xpeak.snowsmc.aqua.AquaContent.AIR_KELP.get());
                out.accept(com.xpeak.snowsmc.aqua.AquaContent.BUBBLE_HELMET.get());
                out.accept(com.xpeak.snowsmc.aqua.AquaContent.ACUALDEANO_EGG.get());
                out.accept(com.xpeak.snowsmc.aqua.AquaContent.CORAL_GOLEM_EGG.get());
                for (String id : new String[]{"shark", "jellyfish", "manta_ray", "seahorse", "octopus", "anglerfish", "electric_eel", "abyssal_jelly"})
                    out.accept(com.xpeak.snowsmc.animal.ModAnimals.EGGS.get(id).get());
                out.accept(com.xpeak.snowsmc.boss.ModBosses.EGGS.get("kraken").get());
                // la Llave Umbral
                out.accept(com.xpeak.snowsmc.story.VaultContent.THRESHOLD_KEY.get());
                out.accept(com.xpeak.snowsmc.story.VaultContent.VAULT_COMPASS.get());
                for (String id : new String[]{"threshold_lock", "vault_brazier", "vault_seal", "keeper_altar"})
                    out.accept(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("snowsmc", id)));
                out.accept(com.xpeak.snowsmc.boss.ModBosses.EGGS.get("key_keeper").get());
            })
            .build());

    public static void addToVanillaTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS)
            for (var it : com.xpeak.snowsmc.redstone.RedstoneContent.ITEMS.values()) event.accept(it);
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(com.xpeak.snowsmc.thirst.ThirstContent.PURIFIED_WATER);
            event.accept(com.xpeak.snowsmc.thirst.ThirstContent.ENERGY_DRINK);
            event.accept(com.xpeak.snowsmc.thirst.ThirstContent.HOT_CHOCOLATE);
            event.accept(com.xpeak.snowsmc.sky.SkyContent.CELESTIAL_APPLE);
        }
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.CRAWLER_SPAWN_EGG);
            for (var egg : com.xpeak.snowsmc.animal.ModAnimals.EGGS.values()) event.accept(egg);
            for (var egg : com.xpeak.snowsmc.boss.ModBosses.EGGS.values()) event.accept(egg);
            event.accept(com.xpeak.snowsmc.sky.SkyContent.ANGELANO_EGG);
            event.accept(com.xpeak.snowsmc.sky.SkyContent.GODLEM_EGG);
            event.accept(com.xpeak.snowsmc.aqua.AquaContent.ACUALDEANO_EGG);
            event.accept(com.xpeak.snowsmc.aqua.AquaContent.CORAL_GOLEM_EGG);
        }
    }

    private ModCreativeTabs() {}
}
