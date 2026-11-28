package com.xpeak.snowsmc.gear;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Amuleto de piedra preciosa: mientras lo lleves en el inventario te da el efecto de su gema. */
public class AmuletItem extends Item {
    public final Gem gem;

    public AmuletItem(Gem gem, Properties props) {
        super(props.stacksTo(1));
        this.gem = gem;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player p) || level.getGameTime() % 40L != 0L) return;
        apply(p, gem);
    }

    public static void apply(Player p, Gem gem) {
        p.addEffect(new MobEffectInstance(gem.effect(), 300, 0, true, false, true));
        if (gem == Gem.JADE && p.getHealth() < p.getMaxHealth() * 0.4F) {
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, false, true));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.snowsmc.amulet.effect", gem.effect().getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (gem == Gem.JADE) tooltip.add(Component.translatable("item.snowsmc.amulet.jade_extra").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("item.snowsmc.amulet.hint").withStyle(ChatFormatting.GRAY));
    }
}
