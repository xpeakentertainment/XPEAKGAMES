package com.xpeak.snowsmc.story;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Brasero del Guardian: hay uno en cada una de las 4 salas de la Boveda del Guardian. Se enciende con un mechero, una carga
 * de fuego, una antorcha o polvo de blaze. Con los 4 encendidos se rompe el sello de la camara de la llave.
 */
public class VaultBrazierBlock extends Block {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    private static final VoxelShape SHAPE = Shapes.or(Block.box(4, 0, 4, 12, 6, 12), Block.box(1, 6, 1, 15, 11, 15));

    public VaultBrazierBlock(Properties p) {
        super(p);
        this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LIT);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    public static boolean isFire(ItemStack s) {
        return s.is(Items.FLINT_AND_STEEL) || s.is(Items.FIRE_CHARGE) || s.is(Items.TORCH) || s.is(Items.SOUL_TORCH) || s.is(Items.BLAZE_POWDER)
                || s.is(Items.LAVA_BUCKET);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(LIT)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!isFire(held)) {
            if (!level.isClientSide)
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("block.snowsmc.vault_brazier.needs")
                        .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (held.is(Items.FLINT_AND_STEEL)) held.hurtAndBreak(1, player, pl -> pl.broadcastBreakEvent(hand));
        else if (held.is(Items.FIRE_CHARGE) || held.is(Items.BLAZE_POWDER)) {
            if (!player.getAbilities().instabuild) held.shrink(1);
        }
        light((ServerLevel) level, pos, player);
        return InteractionResult.CONSUME;
    }

    /** Enciende el brasero y comprueba si ya estan los 4. */
    public static void light(ServerLevel level, BlockPos pos, @javax.annotation.Nullable Player by) {
        BlockState st = level.getBlockState(pos);
        if (!(st.getBlock() instanceof VaultBrazierBlock) || st.getValue(LIT)) return;
        level.setBlock(pos, st.setValue(LIT, true), 3);
        level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.6F, 0.6F);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 30, 0.3D, 0.4D, 0.3D, 0.05D);
        KeeperVault.onBrazierLit(level, pos, by);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(LIT)) return;
        for (int i = 0; i < 2; i++)
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.25D + r.nextDouble() * 0.5D, pos.getY() + 0.8D,
                    pos.getZ() + 0.25D + r.nextDouble() * 0.5D, 0, 0.04D, 0);
        if (r.nextInt(6) == 0)
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, 0, 0.05D, 0);
    }
}
