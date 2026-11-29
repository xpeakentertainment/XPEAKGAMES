package com.xpeak.snowsmc.jetpack;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;

/** El jetpack (se fabrica en la Mesa de ingenieria y se fusiona con un torso robot) y su combustible. */
public final class JetpackContent {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, SnowsMod.MODID);
    public static RegistryObject<Item> JETPACK, JETPACK_FUEL;
    public static RegistryObject<RecipeSerializer<?>> FUSION;
    private static boolean done;

    public static void init() {
        if (done) return;
        done = true;
        JETPACK = ModItems.ITEMS.register("jetpack", () -> new Info(new Item.Properties().stacksTo(1), "jetpack"));
        JETPACK_FUEL = ModItems.ITEMS.register("jetpack_fuel", () -> new Info(new Item.Properties().stacksTo(16), "jetpack_fuel"));
        FUSION = SERIALIZERS.register("jetpack_fusion", () -> new SimpleCraftingRecipeSerializer<>(JetpackRecipe::new));
    }

    /** Objeto con su descripcion (el jetpack solo no hace nada: hay que fusionarlo con un torso robot). */
    public static class Info extends Item {
        private final String key;

        public Info(Properties props, String key) {
            super(props);
            this.key = key;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.translatable("item.snowsmc." + key + ".desc").withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("item.snowsmc." + key + ".desc2").withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    private JetpackContent() {}
}
