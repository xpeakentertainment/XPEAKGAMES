package com.xpeak.snowsmc.thirst;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/** Bebida del mod: quita sed (y puede dar efectos). Devuelve el frasco vacio. */
public class DrinkItem extends Item {
    public final int thirst;
    public final float quench;
    @Nullable
    private final Supplier<MobEffectInstance> effect;

    public DrinkItem(Properties props, int thirst, float quench, @Nullable Supplier<MobEffectInstance> effect) {
        super(props);
        this.thirst = thirst;
        this.quench = quench;
        this.effect = effect;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer sp) {
            CriteriaTriggers.CONSUME_ITEM.trigger(sp, stack);
            sp.awardStat(Stats.ITEM_USED.get(this));
        }
        if (!level.isClientSide && entity instanceof Player p) {
            Thirst.drink(p, thirst, quench);
            if (effect != null) p.addEffect(effect.get());
        }
        if (entity instanceof Player p && !p.getAbilities().instabuild) stack.shrink(1);
        if (stack.isEmpty()) return new ItemStack(Items.GLASS_BOTTLE);
        if (entity instanceof Player p && !p.getAbilities().instabuild) {
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!p.getInventory().add(bottle)) p.drop(bottle, false);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.snowsmc.drink.thirst", thirst / 2.0F).withStyle(ChatFormatting.AQUA));
        float temp = com.xpeak.snowsmc.temperature.BodyTemp.drinkTemp(stack);
        if (temp > 0.0F) tip.add(Component.translatable("item.snowsmc.drink.warm").withStyle(ChatFormatting.GOLD));
        else if (temp < 0.0F) tip.add(Component.translatable("item.snowsmc.drink.cool").withStyle(ChatFormatting.DARK_AQUA));
        if (effect != null) {
            MobEffectInstance e = effect.get();
            tip.add(Component.translatable("item.snowsmc.drink.effect", Component.translatable(e.getDescriptionId()), e.getAmplifier() + 1,
                    e.getDuration() / 20).withStyle(ChatFormatting.BLUE));
        }
    }
}
