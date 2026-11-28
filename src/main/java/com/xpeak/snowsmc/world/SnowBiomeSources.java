package com.xpeak.snowsmc.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.*;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Biomas nuevos del mundo normal y del Nether. Se usa el generador de biomas de siempre y, por regiones grandes con bordes
 * ondulados, algunos biomas se cambian por los nuevos (los bosques por el bosque otonal, el desierto por las salinas...).
 * La forma del terreno no cambia: solo el bioma (y con el, la superficie, los arboles y los mobs).
 */
public final class SnowBiomeSources {
    public static final DeferredRegister<Codec<? extends BiomeSource>> SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, SnowsMod.MODID);
    public static final RegistryObject<Codec<? extends BiomeSource>> OVERWORLD = SOURCES.register("overworld_biomes", () -> Overworld.CODEC);
    public static final RegistryObject<Codec<? extends BiomeSource>> NETHER = SOURCES.register("nether_biomes", () -> Nether.CODEC);

    public static final ResourceKey<Biome> AUTUMN_FOREST = key("autumn_forest"), SALT_FLATS = key("salt_flats"), FUNGAL_GROVE = key("fungal_grove"),
            GLACIER = key("glacier"), VOLCANIC_HIGHLANDS = key("volcanic_highlands");
    public static final ResourceKey<Biome> BLOOD_WASTES = key("blood_wastes"), ASH_PLAINS = key("ash_plains"), SPORE_JUNGLE = key("spore_jungle");

    /** Que biomas de siempre cambia cada bioma nuevo del mundo normal (mismo orden que en el codec). */
    static final List<Set<ResourceKey<Biome>>> OW_PARENTS = List.of(
            Set.of(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST),
            Set.of(Biomes.DESERT),
            Set.of(Biomes.DARK_FOREST),
            Set.of(Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES),
            Set.of(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST, Biomes.STONY_PEAKS));

    private static ResourceKey<Biome> key(String id) {
        return ResourceKey.create(Registries.BIOME, new ResourceLocation(SnowsMod.MODID, id));
    }

    /** Region (con bordes ondulados) de tamano cell: devuelve un numero 0..mod-1 que decide que bioma nuevo toca. */
    public static int region(int bx, int bz, int cell, int mod, long salt) {
        double wx = bx + 48.0 * Math.sin(bz / 63.0) + 22.0 * Math.sin(bz / 21.0);
        double wz = bz + 48.0 * Math.sin(bx / 59.0) + 22.0 * Math.sin(bx / 25.0);
        long cx = Math.floorDiv((long) Math.floor(wx), cell), cz = Math.floorDiv((long) Math.floor(wz), cell);
        long h = cx * 0x9E3779B97F4A7C15L ^ cz * 0xC2B2AE3D27D4EB4FL ^ salt;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (int) Math.floorMod(h, (long) mod);
    }

    // ------------------------------------------------------------------ mundo normal

    public static class Overworld extends BiomeSource {
        public static final Codec<Overworld> CODEC = RecordCodecBuilder.create(i -> i.group(
                RegistryOps.retrieveElement(MultiNoiseBiomeSourceParameterLists.OVERWORLD),
                RegistryOps.retrieveElement(AUTUMN_FOREST),
                RegistryOps.retrieveElement(SALT_FLATS),
                RegistryOps.retrieveElement(FUNGAL_GROVE),
                RegistryOps.retrieveElement(GLACIER),
                RegistryOps.retrieveElement(VOLCANIC_HIGHLANDS)
        ).apply(i, i.stable(Overworld::new)));

        private final Holder<MultiNoiseBiomeSourceParameterList> preset;
        private final MultiNoiseBiomeSource base;
        private final List<Holder<Biome>> extra;

        public Overworld(Holder<MultiNoiseBiomeSourceParameterList> preset, Holder<Biome> autumn, Holder<Biome> salt, Holder<Biome> fungal,
                         Holder<Biome> glacier, Holder<Biome> volcanic) {
            this.preset = preset;
            this.base = MultiNoiseBiomeSource.createFromPreset(preset);
            this.extra = List.of(autumn, salt, fungal, glacier, volcanic);
        }

        @Override
        protected Codec<? extends BiomeSource> codec() {
            return CODEC;
        }

        @Override
        protected Stream<Holder<Biome>> collectPossibleBiomes() {
            return Stream.concat(base.possibleBiomes().stream(), extra.stream());
        }

        @Override
        public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
            Holder<Biome> v = base.getNoiseBiome(x, y, z, sampler);
            int r = region(QuartPos.toBlock(x), QuartPos.toBlock(z), 448, 8, 0x5A17L);
            if (r < extra.size()) {
                for (ResourceKey<Biome> parent : OW_PARENTS.get(r))
                    if (v.is(parent)) return extra.get(r);
            }
            return v;
        }
    }

    // ------------------------------------------------------------------ Nether

    public static class Nether extends BiomeSource {
        public static final Codec<Nether> CODEC = RecordCodecBuilder.create(i -> i.group(
                RegistryOps.retrieveElement(MultiNoiseBiomeSourceParameterLists.NETHER),
                RegistryOps.retrieveElement(BLOOD_WASTES),
                RegistryOps.retrieveElement(ASH_PLAINS),
                RegistryOps.retrieveElement(SPORE_JUNGLE)
        ).apply(i, i.stable(Nether::new)));

        private final MultiNoiseBiomeSource base;
        private final List<Holder<Biome>> extra;

        public Nether(Holder<MultiNoiseBiomeSourceParameterList> preset, Holder<Biome> blood, Holder<Biome> ash, Holder<Biome> spore) {
            this.base = MultiNoiseBiomeSource.createFromPreset(preset);
            this.extra = List.of(blood, ash, spore);
        }

        @Override
        protected Codec<? extends BiomeSource> codec() {
            return CODEC;
        }

        @Override
        protected Stream<Holder<Biome>> collectPossibleBiomes() {
            return Stream.concat(base.possibleBiomes().stream(), extra.stream());
        }

        @Override
        public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
            Holder<Biome> v = base.getNoiseBiome(x, y, z, sampler);
            if (!v.is(Biomes.NETHER_WASTES)) return v;
            int r = region(QuartPos.toBlock(x), QuartPos.toBlock(z), 320, 5, 0x0E7L);
            return r < extra.size() ? extra.get(r) : v;
        }
    }

    private SnowBiomeSources() {}
}
