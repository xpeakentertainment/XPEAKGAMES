package com.xpeak.snowsmc.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.registry.SnowContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Generacion de los biomas nuevos del End: suelo propio, pinchos de cristal del vacio y agujas de obsidiana. */
public final class SnowFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, SnowsMod.MODID);

    public static final RegistryObject<Feature<SurfaceConfig>> SURFACE_LAYER = FEATURES.register("surface_layer", SurfaceLayer::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CRYSTAL_SPIKE = FEATURES.register("crystal_spike", CrystalSpike::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> OBSIDIAN_SPIRE = FEATURES.register("obsidian_spire", ObsidianSpire::new);

    public static final RegistryObject<Feature<net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration>> SPIKE =
            FEATURES.register("spike", Spike::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> VOLCANIC_VENT = FEATURES.register("volcanic_vent", VolcanicVent::new);
    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> SURFACE_REPLACEABLE =
            net.minecraft.tags.TagKey.create(Registries.BLOCK, new net.minecraft.resources.ResourceLocation(SnowsMod.MODID, "surface_replaceable"));

    /**
     * Cambia la capa de arriba del suelo por otro bloque en las columnas de un bioma (musgo estelar, sal, ceniza...).
     * Con floors=true recorre toda la columna (para el Nether, que tiene techo) y cambia cada suelo que encuentra.
     */
    public record SurfaceConfig(BlockState top, BlockState under, int depth, ResourceKey<Biome> biome, java.util.Optional<BlockState> alt,
                                float altChance, boolean floors) implements FeatureConfiguration {
        public static final Codec<SurfaceConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("top").forGetter(SurfaceConfig::top),
                BlockState.CODEC.fieldOf("under").forGetter(SurfaceConfig::under),
                Codec.intRange(1, 8).fieldOf("depth").forGetter(SurfaceConfig::depth),
                ResourceKey.codec(Registries.BIOME).fieldOf("biome").forGetter(SurfaceConfig::biome),
                BlockState.CODEC.optionalFieldOf("alt").forGetter(SurfaceConfig::alt),
                Codec.FLOAT.optionalFieldOf("alt_chance", 0.0F).forGetter(SurfaceConfig::altChance),
                Codec.BOOL.optionalFieldOf("floors", false).forGetter(SurfaceConfig::floors)
        ).apply(i, SurfaceConfig::new));
    }

    public static class SurfaceLayer extends Feature<SurfaceConfig> {
        public SurfaceLayer() {
            super(SurfaceConfig.CODEC);
        }

        private static boolean replaceable(BlockState s) {
            return s.is(SURFACE_REPLACEABLE);
        }

        @Override
        public boolean place(FeaturePlaceContext<SurfaceConfig> ctx) {
            WorldGenLevel level = ctx.level();
            SurfaceConfig c = ctx.config();
            RandomSource r = ctx.random();
            BlockPos o = ctx.origin();
            int cx = o.getX() & ~15, cz = o.getZ() & ~15;
            boolean any = false;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int dx = 0; dx < 16; dx++)
                for (int dz = 0; dz < 16; dz++) {
                    int x = cx + dx, z = cz + dz;
                    if (c.floors()) {
                        int max = Math.min(level.getMaxBuildHeight() - 2, 126);
                        for (int y = max; y > level.getMinBuildHeight() + 1; y--) {
                            p.set(x, y, z);
                            BlockState s = level.getBlockState(p);
                            if (!replaceable(s) || !level.getBlockState(p.above()).isAir()) continue;
                            if (!level.getBiome(p).is(c.biome())) continue;
                            any |= paint(level, c, r, x, y, z);
                        }
                        continue;
                    }
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                    if (top <= level.getMinBuildHeight()) continue;
                    p.set(x, top, z);
                    if (!level.getBiome(p).is(c.biome())) continue;
                    if (!replaceable(level.getBlockState(p))) continue;
                    any |= paint(level, c, r, x, top, z);
                }
            return any;
        }

        private static boolean paint(WorldGenLevel level, SurfaceConfig c, RandomSource r, int x, int top, int z) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            boolean any = false;
            for (int d = 0; d < c.depth(); d++) {
                p.set(x, top - d, z);
                if (!replaceable(level.getBlockState(p))) break;
                BlockState s = d == 0 ? c.top() : c.under();
                if (c.alt().isPresent() && r.nextFloat() < c.altChance()) s = c.alt().get();
                level.setBlock(p, s, 2);
                any = true;
            }
            return any;
        }
    }

    /** Pincho de un bloque cualquiera (sangre, basalto...). */
    public static class Spike extends Feature<net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration> {
        public Spike() {
            super(net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration> ctx) {
            WorldGenLevel level = ctx.level();
            RandomSource r = ctx.random();
            BlockPos o = ctx.origin();
            if (level.getBlockState(o.below()).isAir() || !level.getBlockState(o).isAir()) return false;
            int h = 3 + r.nextInt(6);
            double base = 0.6 + r.nextDouble();
            double tx = (r.nextDouble() - 0.5) * 0.4, tz = (r.nextDouble() - 0.5) * 0.4;
            for (int y = -1; y < h; y++) {
                double rad = base * (1.0 - Math.max(0, y) / (double) h) + 0.3;
                int ri = (int) Math.ceil(rad);
                for (int dx = -ri - 1; dx <= ri + 1; dx++)
                    for (int dz = -ri - 1; dz <= ri + 1; dz++) {
                        double ddx = dx - tx * y, ddz = dz - tz * y;
                        if (ddx * ddx + ddz * ddz > rad * rad) continue;
                        BlockPos q = o.offset(dx, y, dz);
                        BlockState cur = level.getBlockState(q);
                        if (cur.isAir() || cur.canBeReplaced() || y < 0) level.setBlock(q, ctx.config().state, 2);
                    }
            }
            return true;
        }
    }

    /** Respiradero volcanico: cono de piedra negra y basalto con lava en el crater y magma alrededor. */
    public static class VolcanicVent extends Feature<NoneFeatureConfiguration> {
        public VolcanicVent() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.level();
            RandomSource r = ctx.random();
            BlockPos o = ctx.origin();
            if (level.getBlockState(o.below()).isAir() || !level.getFluidState(o.below()).isEmpty()) return false;
            int h = 2 + r.nextInt(4);
            for (int y = -1; y <= h; y++) {
                int rad = h - y + 1;
                for (int dx = -rad; dx <= rad; dx++)
                    for (int dz = -rad; dz <= rad; dz++) {
                        if (dx * dx + dz * dz > rad * rad + 1) continue;
                        BlockPos q = o.offset(dx, y, dz);
                        BlockState cur = level.getBlockState(q);
                        if (!(cur.isAir() || cur.canBeReplaced() || y < 0)) continue;
                        BlockState s = r.nextInt(5) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState()
                                : (r.nextBoolean() ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.BASALT.defaultBlockState());
                        level.setBlock(q, s, 2);
                    }
            }
            BlockPos crater = o.above(h);
            level.setBlock(crater, Blocks.LAVA.defaultBlockState(), 2);
            level.setBlock(crater.above(), Blocks.AIR.defaultBlockState(), 2);
            level.scheduleTick(crater, net.minecraft.world.level.material.Fluids.LAVA, 0);
            return true;
        }
    }

    private static boolean ground(BlockState s) {
        return s.is(Blocks.END_STONE) || s.is(SnowContent.STAR_MOSS.get()) || s.is(SnowContent.VOID_MUD.get()) || s.is(Blocks.OBSIDIAN);
    }

    /** Pincho de cristal del vacio, un poco inclinado. */
    public static class CrystalSpike extends Feature<NoneFeatureConfiguration> {
        public CrystalSpike() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.level();
            RandomSource r = ctx.random();
            BlockPos o = ctx.origin();
            if (!ground(level.getBlockState(o.below()))) return false;
            int h = 3 + r.nextInt(7);
            double base = 0.8 + r.nextDouble() * 1.2;
            double tx = (r.nextDouble() - 0.5) * 0.5, tz = (r.nextDouble() - 0.5) * 0.5;
            BlockState crystal = SnowContent.VOID_CRYSTAL.get().defaultBlockState();
            for (int y = -1; y < h; y++) {
                double rad = base * (1.0 - Math.max(0, y) / (double) h) + 0.35;
                int ri = (int) Math.ceil(rad);
                double ox = tx * y, oz = tz * y;
                for (int dx = -ri - 1; dx <= ri + 1; dx++)
                    for (int dz = -ri - 1; dz <= ri + 1; dz++) {
                        double ddx = dx - ox, ddz = dz - oz;
                        if (ddx * ddx + ddz * ddz > rad * rad) continue;
                        BlockPos p = o.offset(dx, y, dz);
                        BlockState cur = level.getBlockState(p);
                        if (cur.isAir() || cur.canBeReplaced() || (y < 0 && ground(cur))) level.setBlock(p, crystal, 2);
                    }
            }
            return true;
        }
    }

    /** Aguja de obsidiana con vetas de obsidiana llorosa. */
    public static class ObsidianSpire extends Feature<NoneFeatureConfiguration> {
        public ObsidianSpire() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.level();
            RandomSource r = ctx.random();
            BlockPos o = ctx.origin();
            if (!ground(level.getBlockState(o.below()))) return false;
            int h = 9 + r.nextInt(16);
            double base = 1.6 + r.nextDouble() * 1.8;
            for (int y = -2; y < h; y++) {
                double rad = base * (1.0 - Math.max(0, y) / (double) (h + 2)) + 0.3;
                int ri = (int) Math.ceil(rad);
                for (int dx = -ri; dx <= ri; dx++)
                    for (int dz = -ri; dz <= ri; dz++) {
                        if (dx * dx + dz * dz > rad * rad) continue;
                        BlockPos p = o.offset(dx, y, dz);
                        BlockState cur = level.getBlockState(p);
                        if (cur.isAir() || cur.canBeReplaced() || (y < 0 && ground(cur)))
                            level.setBlock(p, r.nextInt(7) == 0 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState(), 2);
                    }
            }
            return true;
        }
    }

    private SnowFeatures() {}
}
