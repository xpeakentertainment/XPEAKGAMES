package com.xpeak.snowsmc.village;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.animal.AnimalSpec;
import com.xpeak.snowsmc.animal.AnimalSpecs;
import com.xpeak.snowsmc.animal.ModAnimals;
import com.xpeak.snowsmc.gear.Gem;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.registry.SnowContent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.function.Supplier;

/** Tradeos de las profesiones nuevas y tradeos nuevos para las de siempre. */
@Mod.EventBusSubscriber(modid = SnowsMod.MODID)
public final class SnowTrades {
    // ------------------------------------------------------------------ ayudas

    /** El aldeano te compra {@code n} de {@code item} y te da {@code em} esmeraldas. */
    static VillagerTrades.ItemListing buy(Supplier<Item> item, int n, int em, int uses, int xp) {
        return (t, r) -> new MerchantOffer(new ItemStack(item.get(), n), new ItemStack(Items.EMERALD, em), uses, xp, 0.05F);
    }

    /** Te vende {@code n} de {@code item} por {@code em} esmeraldas. */
    static VillagerTrades.ItemListing sell(int em, Supplier<Item> item, int n, int uses, int xp) {
        return (t, r) -> new MerchantOffer(new ItemStack(Items.EMERALD, em), new ItemStack(item.get(), n), uses, xp, 0.05F);
    }

    /** Cambio de objeto por objeto (sin esmeraldas). */
    static VillagerTrades.ItemListing swap(Supplier<Item> a, int na, Supplier<Item> b, int nb, int uses, int xp) {
        return (t, r) -> new MerchantOffer(new ItemStack(a.get(), na), new ItemStack(b.get(), nb), uses, xp, 0.05F);
    }

    static VillagerTrades.ItemListing swap2(Supplier<Item> a, int na, Supplier<Item> b, int nb, Supplier<Item> res, int nr, int uses, int xp) {
        return (t, r) -> new MerchantOffer(new ItemStack(a.get(), na), new ItemStack(b.get(), nb), new ItemStack(res.get(), nr), uses, xp, 0.05F);
    }

    static VillagerTrades.ItemListing potion(int em, Item bottle, Potion p) {
        return (t, r) -> new MerchantOffer(new ItemStack(Items.EMERALD, em), PotionUtils.setPotion(new ItemStack(bottle), p), 8, 10, 0.05F);
    }

    /** Libro encantado aleatorio a cambio de piedras preciosas. */
    static VillagerTrades.ItemListing bookFor(Supplier<Item> gem, int n) {
        return (t, r) -> {
            List<Enchantment> list = BuiltInRegistries.ENCHANTMENT.stream().filter(Enchantment::isDiscoverable).toList();
            Enchantment e = list.get(r.nextInt(list.size()));
            int lvl = Mth.nextInt(r, e.getMinLevel(), e.getMaxLevel());
            return new MerchantOffer(new ItemStack(gem.get(), n), new ItemStack(Items.BOOK), EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, lvl)),
                    6, 15, 0.05F);
        };
    }

    static Supplier<Item> gem(Gem g) {
        return () -> SnowContent.GEMS.get(g).get();
    }

    static Supplier<Item> amulet(Gem g) {
        return () -> SnowContent.AMULETS.get(g).get();
    }

    static Supplier<Item> gear(String mat, String piece) {
        return () -> SnowContent.GEAR.get(mat).get(piece).get();
    }

    static Supplier<Item> v(Item i) {
        return () -> i;
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void onTrades(VillagerTradesEvent event) {
        VillagerProfession p = event.getType();
        var t = event.getTrades();
        if (p == ModVillagers.MINERALOGIST.get()) {
            // Le das minerales y piedras preciosas a cambio de otras cosas
            t.get(1).add(buy(v(Items.COAL), 15, 1, 16, 2));
            t.get(1).add(swap(v(Items.RAW_COPPER), 6, v(Items.EXPERIENCE_BOTTLE), 4, 12, 2));
            t.get(1).add(swap(gem(Gem.RUBY), 1, v(Items.GOLDEN_APPLE), 1, 8, 5));
            t.get(1).add(sell(3, gem(Gem.RUBY), 1, 8, 2));
            t.get(2).add(buy(v(Items.RAW_IRON), 4, 1, 16, 5));
            t.get(2).add(bookFor(gem(Gem.SAPPHIRE), 2));
            t.get(2).add(buy(gem(Gem.TOPAZ), 1, 2, 12, 10));
            t.get(2).add(sell(4, gem(Gem.SAPPHIRE), 1, 8, 5));
            t.get(3).add(buy(v(Items.RAW_GOLD), 3, 1, 16, 10));
            t.get(3).add(swap(gem(Gem.JADE), 2, v(Items.TOTEM_OF_UNDYING), 1, 2, 20));
            t.get(3).add(swap(gem(Gem.OPAL), 3, gear("amethyst", "pickaxe"), 1, 4, 15));
            t.get(4).add(buy(v(Items.DIAMOND), 1, 6, 12, 15));
            t.get(4).add(swap(gem(Gem.OPAL), 2, v(Items.TURTLE_HELMET), 1, 3, 20));
            t.get(4).add(buy(v(Items.QUARTZ), 4, 1, 16, 10));
            t.get(5).add(swap2(gem(Gem.ONYX), 4, gem(Gem.CITRINE), 4, v(Items.NETHERITE_SCRAP), 1, 3, 30));
            t.get(5).add(swap(gem(Gem.PERIDOT), 1, v(Items.ENDER_PEARL), 4, 8, 30));
            t.get(5).add(swap(v(Items.AMETHYST_SHARD), 16, gear("emerald", "pickaxe"), 1, 2, 30));
        } else if (p == ModVillagers.JEWELER.get()) {
            t.get(1).add(buy(v(Items.GOLD_NUGGET), 10, 1, 16, 2));
            t.get(1).add(sell(3, gem(Gem.RUBY), 1, 12, 2));
            t.get(2).add(swap2(gem(Gem.RUBY), 1, v(Items.EMERALD), 4, amulet(Gem.RUBY), 1, 4, 10));
            t.get(2).add(swap2(gem(Gem.SAPPHIRE), 1, v(Items.EMERALD), 4, amulet(Gem.SAPPHIRE), 1, 4, 10));
            t.get(3).add(swap2(gem(Gem.TOPAZ), 1, v(Items.EMERALD), 5, amulet(Gem.TOPAZ), 1, 4, 15));
            t.get(3).add(swap2(gem(Gem.JADE), 1, v(Items.EMERALD), 5, amulet(Gem.JADE), 1, 4, 15));
            t.get(3).add(buy(v(Items.AMETHYST_SHARD), 8, 1, 16, 10));
            t.get(4).add(swap2(gem(Gem.OPAL), 1, v(Items.EMERALD), 6, amulet(Gem.OPAL), 1, 4, 20));
            t.get(4).add(swap2(gem(Gem.CITRINE), 1, v(Items.EMERALD), 6, amulet(Gem.CITRINE), 1, 4, 20));
            t.get(5).add(swap2(gem(Gem.ONYX), 1, v(Items.EMERALD), 8, amulet(Gem.ONYX), 1, 4, 30));
            t.get(5).add(swap2(gem(Gem.PERIDOT), 1, v(Items.EMERALD), 8, amulet(Gem.PERIDOT), 1, 4, 30));
        } else if (p == ModVillagers.ZOOKEEPER.get()) {
            t.get(1).add(sell(1, () -> SnowContent.BANANA.get(), 6, 16, 2));
            t.get(1).add(sell(1, () -> SnowContent.PEANUT.get(), 6, 16, 2));
            t.get(1).add(buy(v(Items.FEATHER), 12, 1, 16, 2));
            t.get(2).add(sell(1, () -> SnowContent.MANGO.get(), 4, 16, 5));
            t.get(2).add(sell(1, () -> SnowContent.CORN.get(), 8, 16, 5));
            t.get(2).add(sell(1, () -> SnowContent.BLUEBERRIES.get(), 8, 16, 5));
            t.get(2).add(buy(v(Items.LEATHER), 6, 1, 16, 5));
            t.get(3).add(sell(3, v(Items.LEAD), 2, 12, 10));
            t.get(3).add(buy(() -> SnowContent.RAW_VENISON.get(), 4, 1, 16, 10));
            t.get(4).add(sell(6, v(Items.SADDLE), 1, 6, 15));
            t.get(4).add(sell(5, v(Items.NAME_TAG), 1, 6, 15));
            t.get(5).add((tr, r) -> {
                List<AnimalSpec> normal = AnimalSpecs.ALL.stream().filter(s -> "day".equals(s.spawnRule()) || "night".equals(s.spawnRule())).toList();
                AnimalSpec s = normal.get(r.nextInt(normal.size()));
                return new MerchantOffer(new ItemStack(Items.EMERALD, 20), new ItemStack(ModAnimals.EGGS.get(s.id()).get()), 2, 30, 0.05F);
            });
        } else if (p == ModVillagers.HERBALIST.get()) {
            t.get(1).add(buy(v(Items.LILY_PAD), 12, 1, 16, 2));
            t.get(1).add(buy(v(Items.BROWN_MUSHROOM), 10, 1, 16, 2));
            t.get(1).add(sell(1, v(Items.SLIME_BALL), 2, 12, 2));
            t.get(2).add(potion(3, Items.POTION, Potions.HEALING));
            t.get(2).add(buy(v(Items.VINE), 8, 1, 16, 5));
            t.get(3).add(potion(4, Items.POTION, Potions.WATER_BREATHING));
            t.get(3).add(sell(1, v(Items.BONE_MEAL), 6, 16, 10));
            t.get(4).add(potion(5, Items.SPLASH_POTION, Potions.POISON));
            t.get(4).add(buy(v(Items.FERMENTED_SPIDER_EYE), 2, 1, 12, 15));
            t.get(5).add(potion(6, Items.POTION, Potions.REGENERATION));
            t.get(5).add(sell(8, () -> ModItems.TOXIC_CANISTER.get(), 2, 6, 30));
        } else if (p == VillagerProfession.FARMER) {
            t.get(1).add(sell(1, () -> SnowContent.BANANA.get(), 6, 16, 2));
            t.get(2).add(buy(() -> SnowContent.CORN.get(), 15, 1, 16, 10));
            t.get(3).add(sell(1, () -> SnowContent.BANANA_BREAD.get(), 2, 12, 10));
        } else if (p == VillagerProfession.BUTCHER) {
            t.get(2).add(buy(() -> SnowContent.RAW_VENISON.get(), 10, 1, 16, 10));
            t.get(3).add(sell(1, () -> SnowContent.COOKED_VENISON.get(), 5, 16, 10));
        } else if (p == VillagerProfession.ARMORER) {
            t.get(1).add(sell(5, gear("copper", "chestplate"), 1, 12, 2));
            t.get(1).add(sell(3, gear("copper", "helmet"), 1, 12, 2));
            t.get(3).add(sell(12, gear("amethyst", "chestplate"), 1, 6, 15));
            t.get(5).add(sell(30, gear("emerald", "chestplate"), 1, 3, 30));
        } else if (p == VillagerProfession.TOOLSMITH) {
            t.get(1).add(sell(2, gear("copper", "pickaxe"), 1, 12, 2));
            t.get(1).add(sell(2, gear("copper", "axe"), 1, 12, 2));
            t.get(3).add(sell(10, gear("amethyst", "pickaxe"), 1, 6, 15));
            t.get(5).add(sell(26, gear("emerald", "pickaxe"), 1, 3, 30));
        } else if (p == VillagerProfession.WEAPONSMITH) {
            t.get(1).add(sell(2, gear("copper", "sword"), 1, 12, 2));
            t.get(3).add(sell(10, gear("amethyst", "sword"), 1, 6, 15));
            t.get(5).add(sell(26, gear("emerald", "sword"), 1, 3, 30));
        } else if (p == VillagerProfession.CLERIC) {
            t.get(3).add(buy(gem(Gem.OPAL), 1, 3, 12, 15));
            t.get(4).add(buy(gem(Gem.RUBY), 1, 2, 12, 15));
        }
    }

    @SubscribeEvent
    public static void onWanderer(WandererTradesEvent event) {
        event.getGenericTrades().add(sell(1, () -> SnowContent.BANANA.get(), 4, 8, 1));
        event.getGenericTrades().add(sell(1, () -> SnowContent.COCONUT.get(), 2, 8, 1));
        event.getGenericTrades().add(sell(1, () -> SnowContent.MANGO.get(), 3, 8, 1));
        event.getGenericTrades().add(sell(1, () -> SnowContent.PEANUT.get(), 6, 8, 1));
        event.getRareTrades().add((t, r) -> {
            Gem[] over = {Gem.RUBY, Gem.SAPPHIRE, Gem.TOPAZ, Gem.JADE, Gem.OPAL};
            return new MerchantOffer(new ItemStack(Items.EMERALD, 5), new ItemStack(SnowContent.GEMS.get(over[r.nextInt(over.length)]).get()), 4, 1, 0.05F);
        });
        event.getRareTrades().add(sell(8, () -> SnowContent.STAR_SAPLING.get().asItem(), 1, 4, 1));
    }

    private SnowTrades() {}
}
