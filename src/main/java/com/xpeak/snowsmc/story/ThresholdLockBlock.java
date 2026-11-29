package com.xpeak.snowsmc.story;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Cerradura del Umbral: parte del marco del portal de la Ciudadela. Se abre con la Llave Umbral. */
public class ThresholdLockBlock extends Block {
    public static final BooleanProperty UNLOCKED = BooleanProperty.create("unlocked");

    public ThresholdLockBlock(Properties p) {
        super(p);
        this.registerDefaultState(this.stateDefinition.any().setValue(UNLOCKED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(UNLOCKED);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(UNLOCKED)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(VaultContent.THRESHOLD_KEY.get())) {
            if (!level.isClientSide)
                player.displayClientMessage(Component.translatable("block.snowsmc.threshold_lock.needs").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!player.getAbilities().instabuild) held.shrink(1);
        boolean opened = unlock(level, pos);
        if (!opened)
            player.displayClientMessage(Component.translatable("block.snowsmc.threshold_lock.open_wait").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return InteractionResult.CONSUME;
    }

    /** Abre la cerradura (gira la llave) y, si el marco ya tiene las 6 gemas, abre el portal. Devuelve true si se abre el portal. */
    public static boolean unlock(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (!(st.getBlock() instanceof ThresholdLockBlock)) st = VaultContent.THRESHOLD_LOCK.get().defaultBlockState();
        level.setBlock(pos, st.setValue(UNLOCKED, true), 3);
        level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.5F);
        if (level instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 40, 0.4D, 0.4D, 0.4D, 0.5D);
        return ThresholdPortal.tryOpenFromLock(level, pos);
    }
}
