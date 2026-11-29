package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Colocabloques: como un dispensador, pero con cada pulso pone delante el primer bloque que tenga dentro. */
public class PlacerBlock extends DispenserBlock {
    public PlacerBlock(Properties props) {
        super(props);
    }

    @Override
    protected void dispenseFrom(ServerLevel level, BlockPos pos) {
        if (!placeFrom(level, pos)) level.levelEvent(1001, pos, 0);
    }

    /** Pone el primer bloque del inventario delante. Publico para las pruebas. */
    public static boolean placeFrom(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof PlacerBlockEntity pbe)) return false;
        Direction facing = level.getBlockState(pos).getValue(FACING);
        BlockPos t = pos.relative(facing);
        if (!level.getBlockState(t).canBeReplaced()) return false;
        for (int i = 0; i < pbe.getContainerSize(); i++) {
            ItemStack s = pbe.getItem(i);
            if (s.getItem() instanceof BlockItem bi) {
                InteractionResult r = bi.place(new DirectionalPlaceContext(level, t, facing, s, facing.getOpposite()));
                if (r.consumesAction()) {
                    pbe.setChanged();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlacerBlockEntity(pos, state);
    }
}
