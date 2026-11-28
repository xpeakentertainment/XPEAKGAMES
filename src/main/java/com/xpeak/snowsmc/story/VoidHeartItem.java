package com.xpeak.snowsmc.story;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** Corazon del Vacio (premio de The Voidborn One): al usarlo ganas 4 corazones de vida maxima para siempre. */
public class VoidHeartItem extends Item {
    public static final UUID MODIFIER = UUID.fromString("5c9c2a6e-7d3e-4f1a-9a1d-0b0d1e2f3a4b");

    public VoidHeartItem(Properties p) {
        super(p);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        AttributeInstance hp = player.getAttribute(Attributes.MAX_HEALTH);
        if (hp == null) return InteractionResultHolder.pass(stack);
        if (hp.getModifier(MODIFIER) != null) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("item.snowsmc.void_heart.used"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            hp.addPermanentModifier(new AttributeModifier(MODIFIER, "Corazon del Vacio", 8.0D, AttributeModifier.Operation.ADDITION));
            player.setHealth(player.getMaxHealth());
            level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 0.6F);
            if (level instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 80, 0.5, 1, 0.5, 0.2);
            player.displayClientMessage(Component.translatable("item.snowsmc.void_heart.done").withStyle(ChatFormatting.LIGHT_PURPLE), false);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("item.snowsmc.void_heart.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
