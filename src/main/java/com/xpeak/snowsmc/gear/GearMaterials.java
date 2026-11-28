package com.xpeak.snowsmc.gear;

import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.TierSortingRegistry;

import java.util.List;
import java.util.function.Supplier;

/** Materiales de cobre, amatista y esmeralda (en la 1.20.1 no hay herramientas ni armaduras de cobre). */
public final class GearMaterials {
    private static TagKey<Block> tag(String name) {
        return BlockTags.create(new ResourceLocation(SnowsMod.MODID, name));
    }

    /** Cobre: entre piedra y hierro. Pica hierro, no diamante. */
    public static final Tier COPPER = TierSortingRegistry.registerTier(
            new ForgeTier(1, 190, 5.0F, 1.5F, 13, tag("needs_copper_tool"), () -> Ingredient.of(Items.COPPER_INGOT)),
            new ResourceLocation(SnowsMod.MODID, "copper"), List.of(Tiers.STONE), List.of(Tiers.IRON));

    /** Amatista: entre hierro y diamante. Muy rapida y muy encantable. */
    public static final Tier AMETHYST = TierSortingRegistry.registerTier(
            new ForgeTier(2, 420, 10.0F, 2.0F, 30, tag("needs_amethyst_tool"), () -> Ingredient.of(Items.AMETHYST_SHARD)),
            new ResourceLocation(SnowsMod.MODID, "amethyst"), List.of(Tiers.IRON), List.of(Tiers.DIAMOND));

    /** Esmeralda: entre diamante y netherite. */
    public static final Tier EMERALD = TierSortingRegistry.registerTier(
            new ForgeTier(3, 1800, 8.5F, 3.0F, 22, tag("needs_emerald_tool"), () -> Ingredient.of(Items.EMERALD)),
            new ResourceLocation(SnowsMod.MODID, "emerald"), List.of(Tiers.DIAMOND), List.of(Tiers.NETHERITE));

    public static final ArmorMaterial COPPER_ARMOR = armor("copper", 11, new int[]{2, 4, 5, 2}, 12, SoundEvents.ARMOR_EQUIP_IRON, 0.0F,
            () -> Ingredient.of(Items.COPPER_INGOT));
    public static final ArmorMaterial AMETHYST_ARMOR = armor("amethyst", 20, new int[]{2, 5, 7, 2}, 30, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F,
            () -> Ingredient.of(Items.AMETHYST_SHARD));
    public static final ArmorMaterial EMERALD_ARMOR = armor("emerald", 35, new int[]{3, 6, 8, 3}, 22, SoundEvents.ARMOR_EQUIP_DIAMOND, 1.5F,
            () -> Ingredient.of(Items.EMERALD));

    /** defensa: botas, grebas, peto, casco. */
    private static ArmorMaterial armor(String name, int durMult, int[] defense, int enchant, SoundEvent sound, float toughness, Supplier<Ingredient> repair) {
        return new ArmorMaterial() {
            @Override
            public int getDurabilityForType(ArmorItem.Type type) {
                int base = switch (type) {
                    case HELMET -> 11;
                    case CHESTPLATE -> 16;
                    case LEGGINGS -> 15;
                    case BOOTS -> 13;
                };
                return base * durMult;
            }

            @Override
            public int getDefenseForType(ArmorItem.Type type) {
                return switch (type) {
                    case BOOTS -> defense[0];
                    case LEGGINGS -> defense[1];
                    case CHESTPLATE -> defense[2];
                    case HELMET -> defense[3];
                };
            }

            @Override
            public int getEnchantmentValue() {
                return enchant;
            }

            @Override
            public SoundEvent getEquipSound() {
                return sound;
            }

            @Override
            public Ingredient getRepairIngredient() {
                return repair.get();
            }

            @Override
            public String getName() {
                return SnowsMod.MODID + ":" + name;
            }

            @Override
            public float getToughness() {
                return toughness;
            }

            @Override
            public float getKnockbackResistance() {
                return 0.0F;
            }
        };
    }

    private GearMaterials() {}
}
