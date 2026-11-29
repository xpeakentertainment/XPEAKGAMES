package com.xpeak.snowsmc.aqua;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BaseCoralWallFanBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Excava Aquaria chunk a chunk: las cuevas de las zonas (cupulas inundadas con suelo de arena, algas, coral y luces) y los
 * tuneles de agua que las unen, con bolsas de aire en el techo para respirar. Solo toca su propio chunk.
 */
public class AquaCaves extends Feature<NoneFeatureConfiguration> {
    public static int carvedColumns, pocketsMade;

    private static final Block[] CORAL = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK,
            Blocks.HORN_CORAL_BLOCK};
    private static final Block[] FANS = {Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN,
            Blocks.HORN_CORAL_FAN, Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL};

    public AquaCaves() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static BlockState water() {
        return Blocks.WATER.defaultBlockState();
    }

    private static BlockState wl(BlockState s) {
        return s.hasProperty(BlockStateProperties.WATERLOGGED) ? s.setValue(BlockStateProperties.WATERLOGGED, true) : s;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel l = ctx.level();
        long seed = l.getSeed();
        BlockPos o = ctx.origin();
        int bx = o.getX() & ~15, bz = o.getZ() & ~15;
        int cellX = AquaGeometry.cellOf(bx), cellZ = AquaGeometry.cellOf(bz);
        // zonas y tuneles que pueden tocar este chunk
        List<BlockPos> zones = new ArrayList<>();
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                BlockPos c = AquaGeometry.zoneCenter(seed, cellX + i, cellZ + j);
                if (c.getX() + 50 >= bx && c.getX() - 50 <= bx + 15 && c.getZ() + 50 >= bz && c.getZ() - 50 <= bz + 15) zones.add(c);
            }
        List<AquaGeometry.Tunnel> tunnels = new ArrayList<>();
        for (AquaGeometry.Tunnel t : AquaGeometry.tunnelsNear(seed, cellX, cellZ, 1))
            if (t.touches(bx, bz, bx + 15, bz + 15)) tunnels.add(t);
        if (zones.isEmpty() && tunnels.isEmpty()) return false;

        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double r2 = AquaGeometry.TUNNEL_R * AquaGeometry.TUNNEL_R;
        boolean any = false;
        for (int dx = 0; dx < 16; dx++)
            for (int dz = 0; dz < 16; dz++) {
                int x = bx + dx, z = bz + dz;
                // cueva de zona en esta columna
                int top = Integer.MIN_VALUE;
                BlockPos zone = null;
                for (BlockPos c : zones) {
                    int t = AquaGeometry.caveTop(c, x, z);
                    if (t > top) {
                        top = t;
                        zone = c;
                    }
                }
                if (zone != null) {
                    any = true;
                    carvedColumns++;
                    for (int y = AquaGeometry.FLOOR; y < top; y++) l.setBlock(m.set(x, y, z), water(), 2);
                    decorateFloor(l, m, seed, x, z, top, zone);
                    // luces en el techo
                    if (AquaGeometry.hash(seed + 3, x, z) < 0.006) l.setBlock(m.set(x, top, z), Blocks.SEA_LANTERN.defaultBlockState(), 2);
                }
                // tuneles
                for (AquaGeometry.Tunnel t : tunnels) {
                    if (x < t.minX() || x > t.maxX() || z < t.minZ() || z > t.maxZ()) continue;
                    int low = Integer.MAX_VALUE;
                    for (int y = t.minY(); y <= t.maxY(); y++) {
                        if (t.dist2(x + 0.5, y + 0.5, z + 0.5) <= r2) {
                            l.setBlock(m.set(x, y, z), water(), 2);
                            low = Math.min(low, y);
                            any = true;
                        }
                    }
                    // una luz en el suelo del tunel de vez en cuando
                    if (low != Integer.MAX_VALUE && low > AquaGeometry.FLOOR - 1 && AquaGeometry.hash(seed + 5, x, z) < 0.012
                            && !l.getBlockState(m.set(x, low - 1, z)).is(Blocks.WATER))
                        l.setBlock(m.set(x, low - 1, z), Blocks.SEA_LANTERN.defaultBlockState(), 2);
                }
            }
        // bolsas de aire en el techo de los tuneles (3x3, 2 de alto, con una luz)
        for (AquaGeometry.Tunnel t : tunnels)
            for (BlockPos p : t.pockets()) {
                int ceil = (int) Math.floor(p.getY() + AquaGeometry.TUNNEL_R);
                for (int ax = -1; ax <= 1; ax++)
                    for (int az = -1; az <= 1; az++) {
                        int x = p.getX() + ax, z = p.getZ() + az;
                        if (x < bx || x > bx + 15 || z < bz || z > bz + 15) continue;
                        // el agua del tunel sube hasta el techo; encima, aire (el agua no sube, asi que se queda seco)
                        for (int y = (int) Math.floor(p.getY()); y <= ceil; y++)
                            if (!l.getBlockState(m.set(x, y, z)).is(Blocks.WATER)) l.setBlock(m, water(), 2);
                        l.setBlock(m.set(x, ceil + 1, z), Blocks.AIR.defaultBlockState(), 2);
                        l.setBlock(m.set(x, ceil + 2, z), Blocks.AIR.defaultBlockState(), 2);
                        l.setBlock(m.set(x, ceil + 3, z), ax == 0 && az == 0 ? Blocks.SEA_LANTERN.defaultBlockState()
                                : Blocks.PRISMARINE_BRICKS.defaultBlockState(), 2);
                        if (ax == 0 && az == 0) pocketsMade++;
                    }
            }
        return any;
    }

    /** Suelo de la cueva: arena con grava y arcilla, hierba marina, algas, coral y pepinos de mar que dan luz. */
    private static void decorateFloor(WorldGenLevel l, BlockPos.MutableBlockPos m, long seed, int x, int z, int top, BlockPos zone) {
        double h = AquaGeometry.hash(seed + 11, x, z);
        BlockState floor = h < 0.12 ? Blocks.GRAVEL.defaultBlockState() : h < 0.2 ? Blocks.CLAY.defaultBlockState() : Blocks.SAND.defaultBlockState();
        int y0 = AquaGeometry.FLOOR;
        l.setBlock(m.set(x, y0 - 1, z), floor, 2);
        l.setBlock(m.set(x, y0 - 2, z), Blocks.SANDSTONE.defaultBlockState(), 2);
        double dzx = Math.sqrt(AquaGeometry.sq(x - zone.getX()) + AquaGeometry.sq(z - zone.getZ()));
        double p = AquaGeometry.hash(seed + 17, x, z);
        int room = top - y0;
        if (p < 0.004 && room > 6) {
            // grupito de coral
            Block c = CORAL[(int) (AquaGeometry.hash(seed + 19, x, z) * CORAL.length)];
            int hgt = 1 + (int) (AquaGeometry.hash(seed + 23, x, z) * 3);
            for (int y = 0; y < hgt; y++) l.setBlock(m.set(x, y0 + y, z), c.defaultBlockState(), 2);
        } else if (p < 0.05 && room > 4) {
            Block f = FANS[(int) (AquaGeometry.hash(seed + 29, x, z) * FANS.length)];
            BlockState s = f.defaultBlockState();
            if (f instanceof BaseCoralWallFanBlock) s = Blocks.TUBE_CORAL_FAN.defaultBlockState();
            l.setBlock(m.set(x, y0, z), wl(s), 2);
        } else if (p < 0.07) {
            int n = 1 + (int) (AquaGeometry.hash(seed + 31, x, z) * 4);
            l.setBlock(m.set(x, y0, z), wl(Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, Math.min(4, n))), 2);
        } else if (p < 0.11 && room > 8 && dzx > 6) {
            // alga hasta un poco por debajo del techo
            int hgt = Math.min(room - 3, 4 + (int) (AquaGeometry.hash(seed + 37, x, z) * 14));
            for (int y = 0; y < hgt - 1; y++) l.setBlock(m.set(x, y0 + y, z), Blocks.KELP_PLANT.defaultBlockState(), 2);
            l.setBlock(m.set(x, y0 + hgt - 1, z), Blocks.KELP.defaultBlockState().setValue(KelpBlock.AGE, 20), 2);
        } else if (p < 0.34) {
            l.setBlock(m.set(x, y0, z), Blocks.SEAGRASS.defaultBlockState(), 2);
        }
    }
}
