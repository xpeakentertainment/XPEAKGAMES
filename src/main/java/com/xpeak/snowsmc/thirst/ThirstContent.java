package com.xpeak.snowsmc.thirst;

import com.xpeak.snowsmc.registry.ModItems;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

/** Bebidas de la sed: agua purificada (se cocina un frasco de agua) y bebida energetica (agua purificada + azucar). */
public final class ThirstContent {
    public static final int PURIFIED_THIRST = 6, ENERGY_THIRST = 10;
    public static final int ENERGY_SPEED_TICKS = 20 * 60;
    public static RegistryObject<Item> PURIFIED_WATER, ENERGY_DRINK, HOT_CHOCOLATE;
    public static final int HOT_CHOCOLATE_THIRST = 6;

    public static void init() {
        PURIFIED_WATER = ModItems.ITEMS.register("purified_water_bottle",
                () -> new DrinkItem(new Item.Properties().stacksTo(16), PURIFIED_THIRST, 5.0F, null));
        ENERGY_DRINK = ModItems.ITEMS.register("energy_drink",
                () -> new DrinkItem(new Item.Properties().stacksTo(16), ENERGY_THIRST, 8.0F,
                        () -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ENERGY_SPEED_TICKS, 1)));
        // v4: chocolate caliente (agua purificada + cacao + azucar): quita sed y calienta el cuerpo
        HOT_CHOCOLATE = ModItems.ITEMS.register("hot_chocolate",
                () -> new DrinkItem(new Item.Properties().stacksTo(16), HOT_CHOCOLATE_THIRST, 4.0F, null));
    }

    private ThirstContent() {}
}
