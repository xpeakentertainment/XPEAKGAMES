package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Emisor y receptor de redstone inalambrica. Hay 16 canales (uno por color). Lo que le llega a un emisor sale por todos los
 * receptores del mismo canal en la misma dimension, esten donde esten. Clic derecho: cambia de canal.
 */
public class WirelessBlock extends Block {
    public static final IntegerProperty CHANNEL = IntegerProperty.create("channel", 0, 15);
    public static final IntegerProperty POWER = IntegerProperty.create("power", 0, 15);
    public final boolean transmitter;

    public WirelessBlock(Properties props, boolean transmitter) {
        super(props);
        this.transmitter = transmitter;
        registerDefaultState(stateDefinition.any().setValue(CHANNEL, 0).setValue(POWER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CHANNEL, POWER);
    }

    public static Component channelName(int ch) {
        return Component.translatable("color.minecraft." + DyeColor.byId(ch).getName());
    }

    // ------------------------------------------------------------------ emisor

    private void transmit(ServerLevel level, BlockPos pos, BlockState state) {
        int sig = level.getBestNeighborSignal(pos);
        if (sig != state.getValue(POWER)) level.setBlock(pos, state.setValue(POWER, sig), 2);
        int ch = state.getValue(CHANNEL);
        if (WirelessData.get(level).setTx(ch, pos, sig)) refresh(level, ch);
    }

    /** Avisa a todos los receptores cargados del canal. */
    public static void refresh(ServerLevel level, int ch) {
        WirelessData d = WirelessData.get(level);
        int p = d.power(ch);
        for (long l : java.util.List.copyOf(d.receivers(ch))) {
            BlockPos rp = BlockPos.of(l);
            if (!level.isLoaded(rp)) continue;
            BlockState s = level.getBlockState(rp);
            if (s.getBlock() instanceof WirelessBlock w && !w.transmitter) {
                if (s.getValue(CHANNEL) == ch && s.getValue(POWER) != p) level.setBlock(rp, s.setValue(POWER, p), 3);
            } else d.removeRx(ch, rp);
        }
    }

    // ------------------------------------------------------------------ comun

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!(level instanceof ServerLevel sl)) return;
        if (old.is(this) && old.getValue(CHANNEL) == state.getValue(CHANNEL)) return;
        if (old.is(this)) unregister(sl, pos, old.getValue(CHANNEL));
        if (transmitter) transmit(sl, pos, state);
        else {
            WirelessData.get(sl).addRx(state.getValue(CHANNEL), pos);
            int p = WirelessData.get(sl).power(state.getValue(CHANNEL));
            if (p != state.getValue(POWER)) sl.setBlock(pos, state.setValue(POWER, p), 3);
            sl.scheduleTick(pos, this, 10);
        }
    }

    private void unregister(ServerLevel level, BlockPos pos, int ch) {
        if (transmitter) {
            if (WirelessData.get(level).removeTx(ch, pos)) refresh(level, ch);
        } else WirelessData.get(level).removeRx(ch, pos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!now.is(this) && level instanceof ServerLevel sl) unregister(sl, pos, state.getValue(CHANNEL));
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (transmitter && level instanceof ServerLevel sl) transmit(sl, pos, state);
    }

    /** Los receptores se ponen al dia solos cada medio segundo (por si el emisor cambio con su chunk descargado). */
    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (transmitter) return;
        WirelessData d = WirelessData.get(level);
        d.addRx(state.getValue(CHANNEL), pos);
        int p = d.power(state.getValue(CHANNEL));
        if (p != state.getValue(POWER)) level.setBlock(pos, state.setValue(POWER, p), 3);
        level.scheduleTick(pos, this, 10);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isSignalSource(BlockState state) {
        return !transmitter;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction dir) {
        return transmitter ? 0 : state.getValue(POWER);
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction != null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        int ch = Math.floorMod(state.getValue(CHANNEL) + (player.isShiftKeyDown() ? -1 : 1), WirelessData.CHANNELS);
        level.setBlock(pos, state.setValue(CHANNEL, ch), 3);
        level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.4F, 1.4F);
        player.displayClientMessage(Component.translatable("snowsmc.redstone.wireless.channel", channelName(ch)), true);
        return InteractionResult.CONSUME;
    }
}
