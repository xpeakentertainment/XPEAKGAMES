package com.xpeak.snowsmc.sky;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Islas de nubes del cielo: grandes, separadas por huecos, con flores del cielo y algun cerezo. */
public class SkyIslands extends Feature<NoneFeatureConfiguration> {
    public static final double THRESHOLD = 0.57;
    public static int placedColumns;

    public SkyIslands() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static double hash(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 33)) * 0xff51afd7ed558ccdL;
        h = (h ^ (h >>> 33)) * 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    private static double noise(long seed, double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        double sx = fx * fx * (3 - 2 * fx), sz = fz * fz * (3 - 2 * fz);
        double a = hash(seed, x0, z0), b = hash(seed, x0 + 1, z0), c = hash(seed, x0, z0 + 1), d = hash(seed, x0 + 1, z0 + 1);
        return (a + (b - a) * sx) * (1 - sz) + (c + (d - c) * sx) * sz;
    }

    /** Cuanto "hay nube" en esa columna (mas de THRESHOLD = isla). */
    public static double density(long seed, int x, int z) {
        return noise(seed, x / 52.0, z / 52.0) * 0.68 + noise(seed + 17, x / 17.0, z / 17.0) * 0.32;
    }

    public static int top(long seed, int x, int z, double d) {
        return 118 + (int) ((d - THRESHOLD) * 16) + (int) (noise(seed + 31, x / 9.0, z / 9.0) * 2.0);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel l = ctx.level();
        BlockPos o = ctx.origin();
        long seed = l.getSeed();
        int bx = o.getX() & ~15, bz = o.getZ() & ~15;
        BlockState cloud = SkyContent.CLOUD.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int dx = 0; dx < 16; dx++)
            for (int dz = 0; dz < 16; dz++) {
                int x = bx + dx, z = bz + dz;
                double d = density(seed, x, z);
                if (d < THRESHOLD) continue;
                any = true;
                placedColumns++;
                int top = top(seed, x, z, d);
                int thick = Math.min(16, 2 + (int) ((d - THRESHOLD) * 45));
                // por debajo cuelgan "gotas" de nube
                if (hash(seed + 7, x, z) < 0.18) thick += 1 + (int) (hash(seed + 9, x, z) * 3);
                for (int y = top - thick; y <= top; y++) l.setBlock(m.set(x, y, z), cloud, 2);
                double h = hash(seed + 5, x, z);
                if (h < 0.05 && d > THRESHOLD + 0.02) l.setBlock(m.set(x, top + 1, z), SkyContent.SKY_FLOWER.get().defaultBlockState(), 2);
                else if (h > 0.997 && d > THRESHOLD + 0.07 && dx >= 2 && dx <= 13 && dz >= 2 && dz <= 13) tree(l, x, top + 1, z, seed);
            }
        return any;
    }

    private static void tree(WorldGenLevel l, int x, int y, int z, long seed) {
        int h = 4 + (int) (hash(seed + 11, x, z) * 2);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < h; i++) l.setBlock(m.set(x, y + i, z), Blocks.BIRCH_LOG.defaultBlockState(), 2);
        BlockState leaves = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                for (int dy = -1; dy <= 1; dy++) {
                    if (dx * dx + dz * dz + dy * dy * 2 > 6) continue;
                    m.set(x + dx, y + h + dy, z + dz);
                    if (l.getBlockState(m).isAir()) l.setBlock(m, leaves, 2);
                }
    }
}
