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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Placa de circuito (como un repetidor): la entrada principal va por detras, las entradas de control por los lados
 * (izquierda y derecha mirando hacia la salida) y la salida por delante. FACING apunta hacia la entrada, como en Minecraft.
 */
public abstract class CircuitBlock extends DiodeBlock {
    protected CircuitBlock(Properties props) {
        super(props);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, POWERED);
        for (Property<?> p : extraProperties()) b.add(p);
    }

    /** Propiedades propias de cada placa. */
    protected Property<?>[] extraProperties() {
        return new Property<?>[0];
    }

    @Override
    protected int getDelay(BlockState state) {
        return 2;
    }

    /** Direccion de salida (hacia delante). */
    public static Direction out(BlockState s) {
        return s.getValue(FACING).getOpposite();
    }

    /** Senal que entra por la izquierda (mirando hacia la salida). */
    public static int left(Level level, BlockPos pos, BlockState s) {
        return side(level, pos, out(s).getCounterClockWise());
    }

    public static int right(Level level, BlockPos pos, BlockState s) {
        return side(level, pos, out(s).getClockWise());
    }

    /** Senal que entra por detras. */
    public static int back(Level level, BlockPos pos, BlockState s) {
        return side(level, pos, s.getValue(FACING));
    }

    /** Senal de cualquier cosa de redstone que haya en ese lado (polvo, antorchas, bloques cargados...). */
    public static int side(Level level, BlockPos pos, Direction d) {
        BlockPos p = pos.relative(d);
        BlockState s = level.getBlockState(p);
        int sig = level.getSignal(p, d);
        if (s.is(Blocks.REDSTONE_WIRE)) sig = Math.max(sig, s.getValue(RedStoneWireBlock.POWER));
        return sig;
    }

    /** Solo cambia el estado (y avisa a lo de delante, que es lo que hace DiodeBlock.onPlace). */
    protected static void set(Level level, BlockPos pos, BlockState s) {
        level.setBlock(pos, s, 3);
    }

    /** Las placas normales cambian exactamente a lo que toca (sin alargar pulsos como el repetidor). */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean on = shouldTurnOn(level, pos, state);
        if (on != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, on), 2);
    }

    // ------------------------------------------------------------------ configurar con clic derecho

    /** Si la placa se configura con clic derecho: cambia al siguiente modo y devuelve el texto que se muestra. */
    protected Component configure(Level level, BlockPos pos, BlockState state, Player player) {
        return null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (level.isClientSide) return hasConfig() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        Component msg = configure(level, pos, state, player);
        if (msg == null) return InteractionResult.PASS;
        player.displayClientMessage(msg, true);
        level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.4F, 1.2F);
        return InteractionResult.CONSUME;
    }

    protected boolean hasConfig() {
        return false;
    }

    /** Ticks a segundos para los mensajes ("0,5", "2", "60"). */
    public static String secs(int ticks) {
        return ticks % 20 == 0 ? String.valueOf(ticks / 20) : String.valueOf(ticks / 20.0F).replace('.', ',');
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction != null;
    }
}
