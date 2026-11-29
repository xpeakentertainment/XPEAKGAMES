package com.xpeak.snowsmc.story;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Llave Umbral: la suelta el Guardian de la Llave. Se usa en la Cerradura del Umbral del portal de la Ciudadela.
 * En los marcos antiguos (sin cerradura) tambien funciona usandola sobre el marco cuando ya tiene las 6 gemas.
 */
public class ThresholdKeyItem extends Item {
    public ThresholdKeyItem(Properties p) {
        super(p);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState st = level.getBlockState(pos);
        if (st.getBlock() instanceof ThresholdLockBlock) return InteractionResult.PASS; // lo hace la propia cerradura
        if (!(st.getBlock() instanceof ThresholdSocketBlock) && !st.is(StoryContent.THRESHOLD_BRICKS.get())) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos lock = ThresholdPortal.lockForOldFrame(level, pos);
        if (lock == null) {
            if (ctx.getPlayer() != null)
                ctx.getPlayer().displayClientMessage(Component.translatable("item.snowsmc.threshold_key.need_gems").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return InteractionResult.FAIL;
        }
        if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        ThresholdLockBlock.unlock(level, lock);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("item.snowsmc.threshold_key.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
        tips.add(Component.translatable("item.snowsmc.threshold_key.tip2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
