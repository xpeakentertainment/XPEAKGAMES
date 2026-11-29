package com.xpeak.snowsmc.sky;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.registry.ModBlocks;
import com.xpeak.snowsmc.registry.ModEntities;
import com.xpeak.snowsmc.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** Todo lo del cielo: bloques (nubes, puertas), objetos celestiales y sus habitantes (angelanos, el Iron Godlem y la burbuja). */
public final class SkyContent {
    public static RegistryObject<Block> CLOUD, SKY_FLOWER, SKY_GATE, RETURN_GATE;
    public static RegistryObject<Item> CLOUD_ITEM, SKY_FLOWER_ITEM, ANGEL_FEATHER, CELESTIAL_APPLE, HALO, CLOUD_BOOTS, CELESTIAL_SWORD,
            ANGELANO_EGG, GODLEM_EGG;
    public static RegistryObject<EntityType<Angelano>> ANGELANO;
    public static RegistryObject<EntityType<IronGodlem>> GODLEM;
    public static RegistryObject<EntityType<SkyBubble>> BUBBLE;
    public static RegistryObject<net.minecraft.world.level.levelgen.feature.Feature<net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration>> ISLANDS;
    private static boolean done;

    public static void init() {
        if (done) return;
        done = true;
        // en el cielo se pisa; en el mundo normal se atraviesa (ver CloudBlock)
        CLOUD = ModBlocks.BLOCKS.register("cloud", () -> new CloudBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.4F)
                .sound(SoundType.WOOL).isSuffocating((st, l, p) -> false).isViewBlocking((st, l, p) -> false)));
        SKY_FLOWER = ModBlocks.BLOCKS.register("sky_flower", () -> new SkyFlower(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).noCollission()
                .instabreak().sound(SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY).lightLevel(s -> 6)));
        SKY_GATE = ModBlocks.BLOCKS.register("sky_gate", () -> new SkyGateBlock(gate(), false));
        RETURN_GATE = ModBlocks.BLOCKS.register("sky_return_gate", () -> new SkyGateBlock(gate(), true));
        CLOUD_ITEM = ModItems.ITEMS.register("cloud", () -> new BlockItem(CLOUD.get(), new Item.Properties()));
        SKY_FLOWER_ITEM = ModItems.ITEMS.register("sky_flower", () -> new BlockItem(SKY_FLOWER.get(), new Item.Properties()));
        ModItems.ITEMS.register("sky_gate", () -> new BlockItem(SKY_GATE.get(), new Item.Properties().rarity(Rarity.EPIC)));
        ModItems.ITEMS.register("sky_return_gate", () -> new BlockItem(RETURN_GATE.get(), new Item.Properties().rarity(Rarity.EPIC)));

        ANGEL_FEATHER = ModItems.ITEMS.register("angel_feather", () -> new FeatherItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
        CELESTIAL_APPLE = ModItems.ITEMS.register("celestial_apple", () -> new Item(new Item.Properties().rarity(Rarity.RARE)
                .food(new FoodProperties.Builder().nutrition(4).saturationMod(1.2F).alwaysEat()
                        .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1.0F)
                        .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1), 1.0F)
                        .effect(() -> new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0), 1.0F).build())));
        HALO = ModItems.ITEMS.register("halo", () -> new HaloItem(new Item.Properties().rarity(Rarity.EPIC)));
        CLOUD_BOOTS = ModItems.ITEMS.register("cloud_boots", () -> new DescArmor(CLOUD_MAT, ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.RARE)));
        CELESTIAL_SWORD = ModItems.ITEMS.register("celestial_sword", () -> new CelestialSword(new Item.Properties().rarity(Rarity.EPIC)));

        ANGELANO = ModEntities.ENTITIES.register("angelano", () -> EntityType.Builder.<Angelano>of(Angelano::new, MobCategory.MISC)
                .sized(0.6F, 1.95F).clientTrackingRange(10).build(SnowsMod.MODID + ":angelano"));
        GODLEM = ModEntities.ENTITIES.register("iron_godlem", () -> EntityType.Builder.<IronGodlem>of(IronGodlem::new, MobCategory.MISC)
                .sized(1.6F, 3.5F).clientTrackingRange(12).fireImmune().build(SnowsMod.MODID + ":iron_godlem"));
        BUBBLE = ModEntities.ENTITIES.register("sky_bubble", () -> EntityType.Builder.<SkyBubble>of(SkyBubble::new, MobCategory.MISC)
                .sized(1.4F, 2.2F).clientTrackingRange(10).updateInterval(1).fireImmune().build(SnowsMod.MODID + ":sky_bubble"));
        ISLANDS = com.xpeak.snowsmc.world.SnowFeatures.FEATURES.register("sky_islands", SkyIslands::new);
        ANGELANO_EGG = ModItems.ITEMS.register("angelano_spawn_egg", () -> new ForgeSpawnEggItem(ANGELANO, 0xF4F0E4, 0xF2D46A, new Item.Properties()));
        GODLEM_EGG = ModItems.ITEMS.register("iron_godlem_spawn_egg", () -> new ForgeSpawnEggItem(GODLEM, 0xC8C8CC, 0xF2C040, new Item.Properties()));
    }

    private static BlockBehaviour.Properties gate() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).noCollission().strength(-1.0F, 3600000.0F).noLootTable()
                .lightLevel(s -> 15).sound(SoundType.AMETHYST).pushReaction(PushReaction.BLOCK);
    }

    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ANGELANO.get(), Angelano.createAttributes().build());
        event.put(GODLEM.get(), IronGodlem.createAttributes().build());
    }

    public static boolean isCloud(BlockState s) {
        return CLOUD != null && s.is(CLOUD.get());
    }

    // ------------------------------------------------------------------ objetos

    /** Flor del cielo: crece sobre las nubes (y sobre tierra). */
    public static class SkyFlower extends FlowerBlock {
        public SkyFlower(Properties props) {
            super(() -> MobEffects.SLOW_FALLING, 8, props);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return isCloud(state) || super.mayPlaceOn(state, level, pos);
        }
    }

    /** Pluma de angel: al usarla caes despacio durante 30 segundos. */
    public static class FeatherItem extends Item {
        public FeatherItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack s = player.getItemInHand(hand);
            if (!level.isClientSide) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, player.getSoundSource(), 1.0F, 1.4F);
            }
            if (!player.getAbilities().instabuild) s.shrink(1);
            player.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.translatable("item.snowsmc.angel_feather.desc").withStyle(ChatFormatting.AQUA));
        }
    }

    public static final ArmorMaterial HALO_MAT = material("halo", 18, 2, 25, SoundEvents.ARMOR_EQUIP_GOLD, Items.GOLD_INGOT);
    public static final ArmorMaterial CLOUD_MAT = material("cloud", 20, 2, 18, SoundEvents.ARMOR_EQUIP_LEATHER, Items.FEATHER);

    private static ArmorMaterial material(String name, int durability, int defense, int enchant, SoundEvent sound, Item repair) {
        return new ArmorMaterial() {
            @Override public int getDurabilityForType(ArmorItem.Type type) { return durability * 13; }
            @Override public int getDefenseForType(ArmorItem.Type type) { return defense; }
            @Override public int getEnchantmentValue() { return enchant; }
            @Override public SoundEvent getEquipSound() { return sound; }
            @Override public Ingredient getRepairIngredient() { return Ingredient.of(repair); }
            @Override public String getName() { return SnowsMod.MODID + ":" + name; }
            @Override public float getToughness() { return 0.0F; }
            @Override public float getKnockbackResistance() { return 0.0F; }
        };
    }

    /** Armadura con descripcion (botas de nube: no recibes dano por caida). */
    public static class DescArmor extends ArmorItem {
        public DescArmor(ArmorMaterial mat, Type type, Properties props) {
            super(mat, type, props);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.AQUA));
        }
    }

    /** Aureola dorada: casco que da 2 corazones mas. */
    public static class HaloItem extends DescArmor {
        private static final UUID ID = UUID.fromString("4f2a8c1e-7b3d-4e6a-9c5f-1d2e3f4a5b6c");

        public HaloItem(Properties props) {
            super(HALO_MAT, ArmorItem.Type.HELMET, props);
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
            Multimap<Attribute, AttributeModifier> base = super.getAttributeModifiers(slot, stack);
            if (slot != EquipmentSlot.HEAD) return base;
            ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.putAll(base);
            b.put(Attributes.MAX_HEALTH, new AttributeModifier(ID, "Aureola", 4.0D, AttributeModifier.Operation.ADDITION));
            return b.build();
        }
    }

    /** Espada celestial: lo que golpea sale flotando un momento. */
    public static class CelestialSword extends SwordItem {
        public CelestialSword(Properties props) {
            super(Tiers.DIAMOND, 4, -2.2F, props);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 0));
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.translatable("item.snowsmc.celestial_sword.desc").withStyle(ChatFormatting.AQUA));
        }
    }

    private SkyContent() {}
}
