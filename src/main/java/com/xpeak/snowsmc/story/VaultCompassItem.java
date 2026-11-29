package com.xpeak.snowsmc.story;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Brujula de la Boveda: en el mundo normal dice hacia donde y a cuantos bloques esta la Boveda del Guardian mas cercana. */
public class VaultCompassItem extends Item {
    public VaultCompassItem(Properties p) {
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
        player.getCooldowns().addCooldown(this, 40);
        if (level.dimension() != Level.OVERWORLD) {
            player.displayClientMessage(Component.translatable("item.snowsmc.vault_compass.only_overworld").withStyle(ChatFormatting.AQUA), true);
            return InteractionResultHolder.fail(stack);
        }
        BlockPos found = sl.findNearestMapStructure(VaultContent.VAULTS, player.blockPosition(), 100, false);
        if (found == null) {
            player.displayClientMessage(Component.translatable("item.snowsmc.vault_compass.none"), true);
            return InteractionResultHolder.fail(stack);
        }
        int dx = found.getX() - player.getBlockX(), dz = found.getZ() - player.getBlockZ();
        int dist = (int) Math.sqrt((double) dx * dx + (double) dz * dz);
        player.displayClientMessage(Component.translatable("item.snowsmc.vault_compass.distance", dist,
                Component.translatable("snowsmc.dir." + direction(dx, dz))).withStyle(ChatFormatting.AQUA), true);
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 1.0F, 0.8F);
        return InteractionResultHolder.success(stack);
    }

    /** Rumbo en 8 direcciones (n, ne, e, se, s, so, o, no). Norte = z negativa. */
    public static String direction(int dx, int dz) {
        if (dx == 0 && dz == 0) return "here";
        double a = Math.toDegrees(Math.atan2(dx, -dz));
        if (a < 0) a += 360;
        String[] d = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
        return d[(int) Math.round(a / 45.0) % 8];
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("item.snowsmc.vault_compass.tip").withStyle(ChatFormatting.AQUA));
    }
}
