package com.xpeak.snowsmc.story;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Hoja del Vacio: la espada que suelta The Voidborn One (mas fuerte que la de netherite y marchita a quien golpea). */
public class VoidBladeItem extends SwordItem {
    public static final Tier VOID = new Tier() {
        public int getUses() { return 4000; }
        public float getSpeed() { return 10.0F; }
        public float getAttackDamageBonus() { return 7.0F; }
        public int getLevel() { return 5; }
        public int getEnchantmentValue() { return 22; }
        public Ingredient getRepairIngredient() { return Ingredient.of(net.minecraft.world.item.Items.NETHER_STAR); }
    };

    public VoidBladeItem(Properties p) {
        super(VOID, 4, -2.2F, p);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1), attacker);
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("item.snowsmc.void_blade.tip").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
