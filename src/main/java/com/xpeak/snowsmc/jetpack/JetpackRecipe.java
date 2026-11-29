package com.xpeak.snowsmc.jetpack;

import com.xpeak.snowsmc.robot.RobotTorsoItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * En la mesa de crafteo: torso robot + jetpack = torso con jetpack (lleno de combustible).
 * Torso con jetpack + combustible de jetpack (1 a 8) = torso recargado.
 */
public class JetpackRecipe extends CustomRecipe {
    public JetpackRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    /** Devuelve el resultado o vacio si no encaja (publico para las pruebas). */
    public static ItemStack result(java.util.List<ItemStack> items) {
        ItemStack torso = ItemStack.EMPTY;
        int jetpacks = 0, fuel = 0;
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            if (s.getItem() instanceof RobotTorsoItem) {
                if (!torso.isEmpty()) return ItemStack.EMPTY;
                torso = s;
            } else if (s.is(JetpackContent.JETPACK.get())) jetpacks++;
            else if (s.is(JetpackContent.JETPACK_FUEL.get())) fuel++;
            else return ItemStack.EMPTY;
        }
        if (torso.isEmpty()) return ItemStack.EMPTY;
        if (jetpacks == 1 && fuel == 0 && !Jetpack.hasJetpack(torso)) return Jetpack.fuse(torso);
        if (jetpacks == 0 && fuel > 0 && Jetpack.hasJetpack(torso) && Jetpack.fuel(torso) < Jetpack.MAX_FUEL) {
            ItemStack out = torso.copy();
            out.setCount(1);
            Jetpack.setFuel(out, Math.min(Jetpack.MAX_FUEL, Jetpack.fuel(torso) + fuel * Jetpack.FUEL_PER_ITEM));
            return out;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return !result(inv.getItems()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        return result(inv.getItems());
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return JetpackContent.FUSION.get();
    }
}
