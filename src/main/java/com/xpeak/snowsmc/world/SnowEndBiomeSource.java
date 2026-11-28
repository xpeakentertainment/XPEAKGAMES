package com.xpeak.snowsmc.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.stream.Stream;

/**
 * El End de Snow's MC+: igual que el del juego (isla central, tierras altas, medias, islas pequenas y yermos) pero las
 * tierras altas y medias de las islas exteriores se reparten por regiones entre los 4 biomas nuevos y los de siempre.
 */
public class SnowEndBiomeSource extends BiomeSource {
    public static final ResourceKey<Biome> CRYSTAL_FOREST = key("crystal_forest");
    public static final ResourceKey<Biome> VOID_SWAMP = key("void_swamp");
    public static final ResourceKey<Biome> END_GARDENS = key("end_gardens");
    public static final ResourceKey<Biome> OBSIDIAN_PEAKS = key("obsidian_peaks");

    public static final Codec<SnowEndBiomeSource> CODEC = RecordCodecBuilder.create(i -> i.group(
            RegistryOps.retrieveElement(Biomes.THE_END),
            RegistryOps.retrieveElement(Biomes.END_HIGHLANDS),
            RegistryOps.retrieveElement(Biomes.END_MIDLANDS),
            RegistryOps.retrieveElement(Biomes.SMALL_END_ISLANDS),
            RegistryOps.retrieveElement(Biomes.END_BARRENS),
            RegistryOps.retrieveElement(CRYSTAL_FOREST),
            RegistryOps.retrieveElement(VOID_SWAMP),
            RegistryOps.retrieveElement(END_GARDENS),
            RegistryOps.retrieveElement(OBSIDIAN_PEAKS)
    ).apply(i, i.stable(SnowEndBiomeSource::new)));

    public static final DeferredRegister<Codec<? extends BiomeSource>> SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, SnowsMod.MODID);
    public static final RegistryObject<Codec<? extends BiomeSource>> END_BIOMES = SOURCES.register("end_biomes", () -> CODEC);

    /** Tamano de cada region de bioma (en bloques). */
    public static final int CELL = 320;

    private final Holder<Biome> end, highlands, midlands, islands, barrens;
    private final Holder<Biome>[] special;

    @SuppressWarnings("unchecked")
    public SnowEndBiomeSource(Holder<Biome> end, Holder<Biome> highlands, Holder<Biome> midlands, Holder<Biome> islands, Holder<Biome> barrens,
                              Holder<Biome> crystal, Holder<Biome> swamp, Holder<Biome> gardens, Holder<Biome> peaks) {
        this.end = end;
        this.highlands = highlands;
        this.midlands = midlands;
        this.islands = islands;
        this.barrens = barrens;
        this.special = new Holder[]{crystal, swamp, gardens, peaks};
    }

    private static ResourceKey<Biome> key(String id) {
        return ResourceKey.create(Registries.BIOME, new ResourceLocation(SnowsMod.MODID, id));
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(end, highlands, midlands, islands, barrens, special[0], special[1], special[2], special[3]);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        int bx = QuartPos.toBlock(qx), by = QuartPos.toBlock(qy), bz = QuartPos.toBlock(qz);
        int sx = SectionPos.blockToSectionCoord(bx), sz = SectionPos.blockToSectionCoord(bz);
        if ((long) sx * sx + (long) sz * sz <= 4096L) return end;
        int cx = (sx * 2 + 1) * 8, cz = (sz * 2 + 1) * 8;
        double erosion = sampler.erosion().compute(new DensityFunction.SinglePointContext(cx, by, cz));
        if (erosion < -0.21875D) return islands;
        if (erosion < -0.0625D) return barrens;
        int region = region(bx, bz);
        if (region >= 0) return special[region];
        return erosion > 0.25D ? highlands : midlands;
    }

    /** Que bioma nuevo toca en esa zona (0-3) o -1 si es End normal. Regiones con bordes ondulados. */
    public static int region(int bx, int bz) {
        double wx = bx + 44.0 * Math.sin(bz / 57.0) + 20.0 * Math.sin(bz / 19.0);
        double wz = bz + 44.0 * Math.sin(bx / 61.0) + 20.0 * Math.sin(bx / 23.0);
        long cx = Math.floorDiv((long) Math.floor(wx), CELL), cz = Math.floorDiv((long) Math.floor(wz), CELL);
        long h = cx * 0x9E3779B97F4A7C15L ^ cz * 0xC2B2AE3D27D4EB4FL ^ 0x5DEECE66DL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        int v = (int) Math.floorMod(h, 7L);
        return v < 4 ? v : -1;
    }
}
