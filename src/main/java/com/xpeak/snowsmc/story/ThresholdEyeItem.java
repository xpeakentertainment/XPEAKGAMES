package com.xpeak.snowsmc.story;

import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Ojo del Umbral: lanzado en el End vuela hacia la Ciudadela del Umbral mas cercana (como el ojo de ender con las fortalezas). */
public class ThresholdEyeItem extends Item {
    public static final TagKey<Structure> CITADELS = TagKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, "threshold_citadels"));

    public ThresholdEyeItem(Properties p) {
        super(p);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(stack);
        if (level.dimension() != Level.END) {
            player.displayClientMessage(Component.translatable("item.snowsmc.threshold_eye.only_end").withStyle(ChatFormatting.DARK_PURPLE), true);
            return InteractionResultHolder.fail(stack);
        }
        BlockPos found = sl.findNearestMapStructure(CITADELS, player.blockPosition(), 100, false);
        if (found == null) {
            player.displayClientMessage(Component.translatable("item.snowsmc.threshold_eye.none"), true);
            return InteractionResultHolder.fail(stack);
        }
        EyeOfEnder eye = new EyeOfEnder(level, player.getX(), player.getY(0.5D), player.getZ());
        eye.setItem(stack);
        eye.signalTo(found);
        level.addFreshEntity(eye);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 0.5F, 0.6F);
        player.displayClientMessage(Component.translatable("item.snowsmc.threshold_eye.distance",
                (int) Math.sqrt(found.distSqr(player.blockPosition()))).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.swing(hand, true);
        return InteractionResultHolder.success(stack);
    }
}
