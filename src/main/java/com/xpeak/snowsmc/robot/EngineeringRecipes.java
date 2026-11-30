package com.xpeak.snowsmc.robot;

import com.xpeak.snowsmc.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

/** Piezas que se fabrican en la Mesa de ingenieria y lo que cuestan (se coge del inventario). */
public final class EngineeringRecipes {
    public record Cost(Item item, int count) {}

    public record Part(Supplier<Item> result, int count, List<Cost> costs) {
        public Part(Supplier<Item> result, List<Cost> costs) {
            this(result, 1, costs);
        }
    }

    private static Cost c(Item item, int n) {
        return new Cost(item, n);
    }

    public static final List<Part> PARTS = withV4(List.of(
            new Part(ModItems.ROBOT_TORSO_BLUE, List.of(new Cost(Items.IRON_INGOT, 10), new Cost(Items.REDSTONE, 6),
                    new Cost(Items.DIAMOND, 1), new Cost(Items.LAPIS_LAZULI, 8))),
            new Part(ModItems.ROBOT_TORSO_RED, List.of(new Cost(Items.IRON_INGOT, 10), new Cost(Items.REDSTONE, 6),
                    new Cost(Items.DIAMOND, 1), new Cost(Items.BLAZE_POWDER, 4))),
            new Part(ModItems.ROBOT_TORSO_GREEN, List.of(new Cost(Items.IRON_INGOT, 10), new Cost(Items.REDSTONE, 6),
                    new Cost(Items.DIAMOND, 1), new Cost(Items.EMERALD, 4))),
            new Part(ModItems.ROBOT_ARM_CHAINSAW, List.of(new Cost(Items.IRON_INGOT, 6), new Cost(Items.REDSTONE, 3),
                    new Cost(Items.IRON_AXE, 1))),
            new Part(ModItems.ROBOT_ARM_ROCKET, List.of(new Cost(Items.IRON_INGOT, 6), new Cost(Items.REDSTONE, 3),
                    new Cost(Items.DISPENSER, 1), new Cost(Items.GUNPOWDER, 4))),
            // 5..10: brazos nuevos
            new Part(ModItems.ROBOT_ARM_HARPOON, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 3), c(Items.CROSSBOW, 1), c(Items.STRING, 6))),
            new Part(ModItems.ROBOT_ARM_FLAMETHROWER, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 3), c(Items.BLAZE_ROD, 2),
                    c(Items.FLINT_AND_STEEL, 1))),
            new Part(ModItems.ROBOT_ARM_PORTAL, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 4), c(Items.ENDER_EYE, 1),
                    c(Items.OBSIDIAN, 2), c(Items.DIAMOND, 1))),
            new Part(ModItems.ROBOT_ARM_EXO, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 8), c(Items.DIAMOND, 2),
                    c(Items.LAPIS_LAZULI, 6))),
            new Part(ModItems.ROBOT_ARM_ILLUSION, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 3), c(Items.AMETHYST_SHARD, 4),
                    c(Items.GLASS, 2))),
            new Part(ModItems.ROBOT_ARM_CATAPULT, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 3), c(Items.PISTON, 1),
                    c(Items.SLIME_BALL, 2))),
            // 11..15: municion
            new Part(ModItems.FUEL_CANISTER, 1, List.of(c(Items.IRON_INGOT, 1), c(Items.COAL, 3), c(Items.BLAZE_POWDER, 1))),
            new Part(ModItems.PORTAL_CELL, 2, List.of(c(Items.ENDER_PEARL, 1), c(Items.REDSTONE, 2))),
            new Part(ModItems.EXO_BATTERY, 1, List.of(c(Items.IRON_INGOT, 1), c(Items.REDSTONE, 4), c(Items.LAPIS_LAZULI, 2))),
            new Part(ModItems.ILLUSION_CARTRIDGE, 4, List.of(c(Items.AMETHYST_SHARD, 2), c(Items.GLASS, 1), c(Items.REDSTONE, 1))),
            new Part(ModItems.CATAPULT_SPRING, 4, List.of(c(Items.IRON_INGOT, 2), c(Items.SLIME_BALL, 1))),
            // 16..17: brazo de gas toxico y su municion
            new Part(ModItems.ROBOT_ARM_TOXIC, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 3), c(Items.FERMENTED_SPIDER_EYE, 2),
                    c(Items.CAULDRON, 1))),
            new Part(ModItems.TOXIC_CANISTER, 1, List.of(c(Items.IRON_INGOT, 1), c(Items.SPIDER_EYE, 2), c(Items.SLIME_BALL, 1))),
            // 18..26: brazos de la version 2 y su municion
            new Part(ModItems.ROBOT_ARM_TESLA, List.of(c(Items.IRON_INGOT, 6), c(Items.COPPER_INGOT, 8), c(Items.REDSTONE, 6), c(Items.LIGHTNING_ROD, 2))),
            new Part(ModItems.ROBOT_ARM_CRYO, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 3), c(Items.BLUE_ICE, 4), c(Items.DIAMOND, 1))),
            new Part(ModItems.ROBOT_ARM_DRILL, List.of(c(Items.IRON_INGOT, 8), c(Items.REDSTONE, 4), c(Items.DIAMOND_PICKAXE, 1), c(Items.PISTON, 1))),
            new Part(ModItems.ROBOT_ARM_GRAVITY, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 4), c(Items.ENDER_PEARL, 4), c(Items.AMETHYST_SHARD, 4))),
            new Part(ModItems.ROBOT_ARM_SHIELD, List.of(c(Items.IRON_INGOT, 8), c(Items.REDSTONE, 4), c(Items.SHIELD, 1), c(Items.PRISMARINE_CRYSTALS, 4))),
            new Part(ModItems.TESLA_CELL, 2, List.of(c(Items.COPPER_INGOT, 2), c(Items.REDSTONE, 2))),
            new Part(ModItems.CRYO_CANISTER, 1, List.of(c(Items.IRON_INGOT, 1), c(Items.PACKED_ICE, 2), c(Items.SNOWBALL, 2))),
            new Part(ModItems.GRAVITY_CORE, 2, List.of(c(Items.ENDER_PEARL, 1), c(Items.AMETHYST_SHARD, 1))),
            new Part(ModItems.SHIELD_CELL, 1, List.of(c(Items.IRON_INGOT, 1), c(Items.REDSTONE, 3), c(Items.PRISMARINE_SHARD, 2)))));

    /** 27..28: version 4, el jetpack (se fusiona despues con un torso en la mesa de crafteo) y su combustible. */
    private static List<Part> withV4(List<Part> base) {
        java.util.ArrayList<Part> all = new java.util.ArrayList<>(base);
        all.add(new Part(() -> com.xpeak.snowsmc.jetpack.JetpackContent.JETPACK.get(), 1, List.of(c(Items.IRON_INGOT, 8), c(Items.REDSTONE, 6),
                c(Items.BLAZE_ROD, 2), c(Items.FIREWORK_ROCKET, 4), c(Items.LEATHER, 2))));
        all.add(new Part(() -> com.xpeak.snowsmc.jetpack.JetpackContent.JETPACK_FUEL.get(), 2, List.of(c(Items.COAL, 2), c(Items.BLAZE_POWDER, 1),
                c(Items.IRON_NUGGET, 2))));
        // v6: brazos nuevos y su municion
        all.add(new Part(ModItems.ROBOT_ARM_CLAW, 1, List.of(c(Items.IRON_INGOT, 6), c(Items.PISTON, 2), c(Items.COPPER_INGOT, 4), c(Items.REDSTONE, 4))));
        all.add(new Part(ModItems.ROBOT_ARM_REDSTONE, 1, List.of(c(Items.IRON_INGOT, 4), c(Items.REDSTONE_BLOCK, 2), c(Items.REPEATER, 4), c(Items.COMPARATOR, 2))));
        all.add(new Part(ModItems.ROBOT_ARM_NUCLEAR, 1, List.of(c(Items.IRON_INGOT, 6), c(Items.REDSTONE, 8), c(Items.DIAMOND, 2), c(Items.COMPARATOR, 1))));
        all.add(new Part(ModItems.ROBOT_ARM_MAXIMIZER, 1, List.of(c(Items.IRON_INGOT, 6), c(Items.EMERALD, 4), c(Items.GLOWSTONE_DUST, 4), c(Items.ENDER_PEARL, 2))));
        all.add(new Part(ModItems.ROBOT_ARM_MINIMIZER, 1, List.of(c(Items.IRON_INGOT, 6), c(Items.AMETHYST_SHARD, 6), c(Items.LAPIS_LAZULI, 8), c(Items.ENDER_PEARL, 2))));
        all.add(new Part(ModItems.ROBOT_ARM_MINIGUN, 1, List.of(c(Items.IRON_BLOCK, 3), c(Items.GOLD_INGOT, 4), c(Items.REDSTONE, 6), c(Items.GUNPOWDER, 8))));
        all.add(new Part(ModItems.ROBOT_ARM_SNIPER, 1, List.of(c(Items.IRON_INGOT, 8), c(Items.DIAMOND, 2), c(Items.SPYGLASS, 1), c(Items.GUNPOWDER, 4))));
        all.add(new Part(ModItems.NUKE_WARHEAD, 1, List.of(c(Items.TNT, 16), c(Items.REDSTONE_BLOCK, 2), c(Items.DIAMOND, 1), c(Items.IRON_BLOCK, 1))));
        all.add(new Part(ModItems.GROW_CELL, 2, List.of(c(Items.EMERALD, 1), c(Items.GLOWSTONE_DUST, 4), c(Items.BONE_MEAL, 4))));
        all.add(new Part(ModItems.SHRINK_CELL, 2, List.of(c(Items.AMETHYST_SHARD, 2), c(Items.LAPIS_LAZULI, 4), c(Items.SUGAR, 2))));
        all.add(new Part(ModItems.BULLET_BELT, 2, List.of(c(Items.IRON_INGOT, 2), c(Items.GUNPOWDER, 2), c(Items.COPPER_INGOT, 2))));
        all.add(new Part(ModItems.SNIPER_ROUND, 4, List.of(c(Items.IRON_INGOT, 2), c(Items.GUNPOWDER, 2), c(Items.GOLD_NUGGET, 4))));
        return List.copyOf(all);
    }

    public static int count(Inventory inv, Item item) {
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }

    public static boolean canAfford(Player player, Part part) {
        if (player.getAbilities().instabuild) return true;
        for (Cost c : part.costs()) if (count(player.getInventory(), c.item()) < c.count()) return false;
        return true;
    }

    public static boolean build(Player player, int index) {
        if (index < 0 || index >= PARTS.size()) return false;
        Part part = PARTS.get(index);
        if (!canAfford(player, part)) return false;
        if (!player.getAbilities().instabuild) {
            Inventory inv = player.getInventory();
            for (Cost c : part.costs()) {
                int left = c.count();
                for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
                    ItemStack s = inv.getItem(i);
                    if (s.is(c.item())) {
                        int take = Math.min(left, s.getCount());
                        s.shrink(take);
                        left -= take;
                    }
                }
            }
        }
        ItemStack out = new ItemStack(part.result().get(), part.count());
        if (!player.getInventory().add(out)) player.drop(out, false);
        return true;
    }

    private EngineeringRecipes() {}
}
