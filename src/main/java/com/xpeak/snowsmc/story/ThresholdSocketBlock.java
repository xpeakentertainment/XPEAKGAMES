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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Ladrillo del Umbral con hueco: cada uno espera una gema concreta. Cuando los 6 huecos de un marco tienen su gema,
 * se abre el portal (3x3) en el centro del marco.
 */
public class ThresholdSocketBlock extends Block {
    public static final EnumProperty<ThresholdGem> GEM = EnumProperty.create("gem", ThresholdGem.class);
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");

    public ThresholdSocketBlock(Properties p) {
        super(p);
        this.registerDefaultState(this.stateDefinition.any().setValue(GEM, ThresholdGem.EMBER).setValue(FILLED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(GEM, FILLED);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(FILLED)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        ThresholdGem need = state.getValue(GEM);
        if (!(held.getItem() instanceof ThresholdGem.GemItem g) || g.gem != need) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("block.snowsmc.threshold_socket.needs",
                    Component.translatable("item.snowsmc." + need.itemId())).withStyle(need.color), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        fill(level, pos, state);
        if (!player.getAbilities().instabuild) held.shrink(1);
        return InteractionResult.CONSUME;
    }

    /** Pone la gema en su hueco y abre el portal si el marco ya esta completo. Devuelve true si se ha abierto. */
    public static boolean fill(Level level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(FILLED, true), 3);
        level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.7F);
        if (level instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 15, 0.3D, 0.2D, 0.3D, 0.02D);
        return ThresholdPortal.tryOpen(level, pos);
    }
}
