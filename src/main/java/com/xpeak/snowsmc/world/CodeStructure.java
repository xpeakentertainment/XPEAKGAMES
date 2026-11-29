package com.xpeak.snowsmc.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.Optional;

/**
 * Estructuras de Snow's MC+ construidas por codigo. Un solo tipo de estructura ("snowsmc:code") con un campo "kind"
 * que dice cual es (aldea del pantano, mina de gemas, templo del vacio...). Las construcciones estan en {@link StructureBuilds}.
 */
public class CodeStructure extends Structure {
    public static final Codec<CodeStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i), Codec.STRING.fieldOf("kind").forGetter(s -> s.kind)).apply(i, CodeStructure::new));

    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, SnowsMod.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, SnowsMod.MODID);
    public static final RegistryObject<StructureType<CodeStructure>> TYPE = TYPES.register("code", () -> () -> CODEC);
    public static final RegistryObject<StructurePieceType> PIECE = PIECES.register("code_piece",
            () -> (StructurePieceType.ContextlessType) Piece::new);

    public final String kind;

    public CodeStructure(StructureSettings settings, String kind) {
        super(settings);
        this.kind = kind;
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX(), z = cp.getMiddleBlockZ();
        ChunkGenerator gen = ctx.chunkGenerator();
        int minY = ctx.heightAccessor().getMinBuildHeight();
        StructureBuilds.Info info = StructureBuilds.info(kind);
        int y;
        switch (info.placement()) {
            case UNDERGROUND -> {
                int top = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
                y = Math.max(minY + 12, Math.min(30, top - 28));
            }
            case NETHER -> {
                NoiseColumn col = gen.getBaseColumn(x, z, ctx.heightAccessor(), ctx.randomState());
                y = Integer.MIN_VALUE;
                for (int yy = 32; yy < 100; yy++) {
                    BlockState below = col.getBlock(yy - 1);
                    boolean free = true;
                    for (int k = 0; k < 8 && free; k++) if (!col.getBlock(yy + k).isAir()) free = false;
                    if (free && !below.isAir() && below.getFluidState().isEmpty()) {
                        y = yy;
                        break;
                    }
                }
                if (y == Integer.MIN_VALUE) return Optional.empty();
            }
            case DEEP -> {
                // bajo tierra, entre y=-38 y y=-24 (como las camaras de prueba de Minecraft)
                y = -38 + Math.floorMod((int) (x * 341873128712L + z * 132897987541L >> 16), 15);
                y = Math.max(minY + 6, y);
            }
            case SKY -> y = 121; // en el cielo: a la altura de las islas de nubes
            case AQUA -> y = com.xpeak.snowsmc.aqua.AquaGeometry.FLOOR; // Aquaria: en el suelo de la cueva de la zona
            case OCEAN_FLOOR -> {
                // fondo del mar: tiene que haber al menos 6 bloques de agua encima
                int floor = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
                int surface = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                if (surface - floor < 6) return Optional.empty();
                y = floor + 1; // y=0 es el primer bloque de agua; y=-1 el fondo
            }
            case END_FLOATING -> {
                int top = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                y = Math.max(72, top + 6);
            }
            default -> {
                y = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState()) + 1;
                if (y <= minY + 8) return Optional.empty(); // en el End: sin isla debajo
            }
        }
        BlockPos origin = new BlockPos(x, y, z);
        int rot = ctx.random().nextInt(4);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(origin, b -> b.addPiece(new Piece(kind, origin, rot, seed))));
    }

    /** Pieza unica que se construye por codigo en cada chunk que toca. */
    public static class Piece extends StructurePiece {
        private final String kind;
        private final BlockPos origin;
        private final int rot;
        private final long seed;

        public Piece(String kind, BlockPos origin, int rot, long seed) {
            super(PIECE.get(), 0, StructureBuilds.box(kind, origin));
            this.kind = kind;
            this.origin = origin;
            this.rot = rot;
            this.seed = seed;
        }

        public Piece(CompoundTag tag) {
            super(PIECE.get(), tag);
            this.kind = tag.getString("Kind");
            this.origin = new BlockPos(tag.getInt("OX"), tag.getInt("OY"), tag.getInt("OZ"));
            this.rot = tag.getInt("Rot");
            this.seed = tag.getLong("Seed");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putString("Kind", kind);
            tag.putInt("OX", origin.getX());
            tag.putInt("OY", origin.getY());
            tag.putInt("OZ", origin.getZ());
            tag.putInt("Rot", rot);
            tag.putLong("Seed", seed);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator gen, RandomSource random, BoundingBox box,
                                ChunkPos chunkPos, BlockPos pivot) {
            StructureBuilds.build(kind, new Builder(level, box, origin, rot, RandomSource.create(seed)));
        }
    }
}
