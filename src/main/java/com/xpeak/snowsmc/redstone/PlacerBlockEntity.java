package com.xpeak.snowsmc.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PlacerBlockEntity extends DispenserBlockEntity {
    public PlacerBlockEntity(BlockPos pos, BlockState state) {
        super(RedstoneContent.PLACER_BE.get(), pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.snowsmc.block_placer");
    }
}
