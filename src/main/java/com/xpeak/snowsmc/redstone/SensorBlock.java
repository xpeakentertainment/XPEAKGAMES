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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Sensores: de jugadores (15 si hay alguien cerca), de criaturas (tanta senal como criaturas haya, hasta 15; agachado y
 * clic derecho: solo monstruos) y del tiempo (0 despejado, 8 lloviendo, 15 tormenta). Clic derecho: cambia el alcance.
 */
public class SensorBlock extends Block {
    public enum Kind {PLAYER, MOB, WEATHER}

    public static final IntegerProperty POWER = IntegerProperty.create("power", 0, 15);
    public static final IntegerProperty RANGE = IntegerProperty.create("range", 0, 3);
    public static final BooleanProperty HOSTILE = BooleanProperty.create("hostile");
    public static final int[] RANGES = {4, 8, 16, 32};
    public final Kind kind;

    public SensorBlock(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(POWER, 0).setValue(RANGE, 1).setValue(HOSTILE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(POWER, RANGE, HOSTILE);
    }

    /** Lo que mide ahora mismo (publico para las pruebas). */
    public int measure(Level level, BlockPos pos, BlockState state) {
        AABB box = new AABB(pos).inflate(RANGES[state.getValue(RANGE)]);
        return switch (kind) {
            case PLAYER -> level.getEntitiesOfClass(Player.class, box, p -> !p.isSpectator() && p.isAlive()).isEmpty() ? 0 : 15;
            case MOB -> Math.min(15, level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && (!state.getValue(HOSTILE) || m instanceof Enemy)).size());
            case WEATHER -> !level.dimensionType().hasSkyLight() || !level.isRaining() ? 0 : level.isThundering() ? 15 : 8;
        };
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!old.is(this) && !level.isClientSide) level.scheduleTick(pos, this, 2);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int p = measure(level, pos, state);
        if (p != state.getValue(POWER)) level.setBlock(pos, state.setValue(POWER, p), 3);
        level.scheduleTick(pos, this, kind == Kind.WEATHER ? 20 : 10);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction dir) {
        return state.getValue(POWER);
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return direction != null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.mayBuild() || kind == Kind.WEATHER) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        Component msg;
        if (kind == Kind.MOB && player.isShiftKeyDown()) {
            boolean h = !state.getValue(HOSTILE);
            level.setBlock(pos, state.setValue(HOSTILE, h), 3);
            msg = Component.translatable("snowsmc.redstone.mob_detector." + (h ? "hostile" : "all"));
        } else {
            int r = (state.getValue(RANGE) + 1) % RANGES.length;
            level.setBlock(pos, state.setValue(RANGE, r), 3);
            msg = Component.translatable("snowsmc.redstone.detector.range", RANGES[r]);
        }
        level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.4F, 1.1F);
        player.displayClientMessage(msg, true);
        return InteractionResult.CONSUME;
    }
}
