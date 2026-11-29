package com.xpeak.snowsmc.sky;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Nube: en el cielo se puede pisar como cualquier bloque, pero en el mundo normal (y en las demas dimensiones) se atraviesa,
 * como una nube de verdad. Se puede romper en cualquier sitio.
 */
public class CloudBlock extends Block {
    public CloudBlock(Properties p) {
        super(p);
    }

    /** True si en este sitio la nube es solida (solo en la dimension del cielo). */
    public static boolean solidFor(BlockGetter level, CollisionContext ctx) {
        if (ctx instanceof EntityCollisionContext ec) {
            Object o = ec.getEntity();
            Entity e = o instanceof Entity en ? en : o instanceof java.util.Optional<?> opt && opt.orElse(null) instanceof Entity en2 ? en2 : null;
            if (e != null) return e.level().dimension() == SkyRealm.LEVEL;
        }
        if (level instanceof Level l) return l.dimension() == SkyRealm.LEVEL;
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return solidFor(level, ctx) ? Shapes.block() : Shapes.empty();
    }
}
