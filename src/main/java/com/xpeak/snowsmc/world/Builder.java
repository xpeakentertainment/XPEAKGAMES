package com.xpeak.snowsmc.world;

import com.xpeak.snowsmc.animal.ModAnimals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.function.Consumer;

/**
 * Ayudante para construir estructuras por codigo: coordenadas locales (x derecha, y arriba, z adelante) giradas alrededor
 * del origen; todo lo que cae fuera de la caja del chunk actual se ignora, asi cada chunk construye solo su parte.
 * Las decisiones aleatorias usan siempre la misma semilla, asi todos los chunks ven la misma estructura.
 */
public class Builder {
    public final WorldGenLevel level;
    private final BoundingBox box;
    private final BlockPos origin;
    private final int rot;
    private final Rotation rotation;
    public final RandomSource rnd;
    /** Cuantos bloques se pusieron de verdad (para las pruebas). */
    public int placed;

    public Builder(WorldGenLevel level, BoundingBox box, BlockPos origin, int rot, RandomSource rnd) {
        this.level = level;
        this.box = box;
        this.origin = origin;
        this.rot = rot & 3;
        this.rotation = switch (this.rot) {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        this.rnd = rnd;
    }

    /** Altura absoluta del origen (para las estructuras que tienen que llegar a una altura concreta). */
    public int originY() {
        return origin.getY();
    }

    public BlockPos pos(int x, int y, int z) {
        return switch (rot) {
            case 1 -> origin.offset(-z, y, x);
            case 2 -> origin.offset(-x, y, -z);
            case 3 -> origin.offset(z, y, -x);
            default -> origin.offset(x, y, z);
        };
    }

    public boolean inside(int x, int y, int z) {
        return box.isInside(pos(x, y, z));
    }

    public void set(int x, int y, int z, BlockState s) {
        BlockPos p = pos(x, y, z);
        if (!box.isInside(p)) return;
        level.setBlock(p, s.rotate(rotation), 2);
        placed++;
    }

    public void set(int x, int y, int z, Block b) {
        set(x, y, z, b.defaultBlockState());
    }

    /** Solo pone el bloque si ahi hay algo solido (para meter minerales en paredes sin dejar bloques flotando). */
    public void setIfSolid(int x, int y, int z, BlockState s) {
        if (inside(x, y, z) && !get(x, y, z).isAir() && get(x, y, z).getFluidState().isEmpty()) set(x, y, z, s);
    }

    public void setIfAir(int x, int y, int z, BlockState s) {
        if (inside(x, y, z) && get(x, y, z).isAir()) set(x, y, z, s);
    }

    public BlockState get(int x, int y, int z) {
        BlockPos p = pos(x, y, z);
        if (!box.isInside(p)) return Blocks.VOID_AIR.defaultBlockState();
        return level.getBlockState(p);
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, s);
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        fill(x1, y1, z1, x2, y2, z2, b.defaultBlockState());
    }

    public void air(int x1, int y1, int z1, int x2, int y2, int z2) {
        fill(x1, y1, z1, x2, y2, z2, Blocks.AIR);
    }

    /** Paredes (sin techo ni suelo) de una caja. */
    public void walls(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int y = y1; y <= y2; y++) {
            for (int x = x1; x <= x2; x++) {
                set(x, y, z1, s);
                set(x, y, z2, s);
            }
            for (int z = z1; z <= z2; z++) {
                set(x1, y, z, s);
                set(x2, y, z, s);
            }
        }
    }

    /** Cilindro (relleno o solo borde) de radio r centrado en (cx, cz). */
    public void disc(int cx, int y, int cz, double r, BlockState s, boolean ring) {
        int ri = (int) Math.ceil(r);
        for (int x = -ri; x <= ri; x++)
            for (int z = -ri; z <= ri; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= r + 0.3 && (!ring || d > r - 0.9)) set(cx + x, y, cz + z, s);
            }
    }

    private static boolean soft(BlockState s) {
        return s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)
                || s.is(Blocks.VOID_AIR) || s.is(BlockTags.FLOWERS) || s.is(Blocks.MOSS_CARPET);
    }

    /** Columna hacia abajo desde (x, y, z) hasta tocar suelo firme (pilotes, cimientos). */
    public void pillarDown(int x, int y, int z, BlockState s, int max) {
        for (int i = 0; i < max; i++) {
            if (!inside(x, y - i, z)) return;
            BlockState cur = get(x, y - i, z);
            if (!soft(cur)) return;
            set(x, y - i, z, s);
        }
    }

    public void foundation(int x1, int z1, int x2, int z2, int y, BlockState s, int max) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) pillarDown(x, y, z, s, max);
    }

    public void chest(int x, int y, int z, Direction facing, ResourceLocation loot) {
        set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        long seed = rnd.nextLong();
        BlockPos p = pos(x, y, z);
        if (box.isInside(p) && level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity c) c.setLootTable(loot, seed);
    }

    public void barrel(int x, int y, int z, ResourceLocation loot) {
        set(x, y, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        long seed = rnd.nextLong();
        BlockPos p = pos(x, y, z);
        if (box.isInside(p) && level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity c) c.setLootTable(loot, seed);
    }

    public void spawner(int x, int y, int z, EntityType<?> type) {
        set(x, y, z, Blocks.SPAWNER);
        long seed = rnd.nextLong();
        BlockPos p = pos(x, y, z);
        if (type != null && box.isInside(p) && level.getBlockEntity(p) instanceof SpawnerBlockEntity s) s.setEntityId(type, RandomSource.create(seed));
    }

    public void door(int x, int y, int z, Block door, Direction facing) {
        BlockState s = door.defaultBlockState().setValue(DoorBlock.FACING, facing);
        set(x, y, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, y + 1, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Cama con los pies en (x, z) y la cabeza hacia "facing". */
    public void bed(int x, int y, int z, Block bed, Direction facing) {
        BlockState s = bed.defaultBlockState().setValue(BedBlock.FACING, facing);
        set(x, y, z, s.setValue(BedBlock.PART, BedPart.FOOT));
        set(x + facing.getStepX(), y, z + facing.getStepZ(), s.setValue(BedBlock.PART, BedPart.HEAD));
    }

    public static BlockState persistent(Block leaves) {
        BlockState s = leaves.defaultBlockState();
        return s.hasProperty(LeavesBlock.PERSISTENT) ? s.setValue(LeavesBlock.PERSISTENT, true) : s;
    }

    public void mob(EntityType<?> type, int x, int y, int z, Consumer<Mob> setup) {
        BlockPos p = pos(x, y, z);
        float yaw = rnd.nextFloat() * 360F;
        if (!box.isInside(p) || type == null) return;
        if (!(type.create(level.getLevel()) instanceof Mob m)) return;
        m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0F);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null, null);
        if (setup != null) setup.accept(m);
        m.setPersistenceRequired();
        level.addFreshEntityWithPassengers(m);
    }

    /** Jefe de la estructura: se queda cerca de donde aparece. */
    public void boss(String id, int x, int y, int z) {
        BlockPos home = pos(x, y, z);
        mob(com.xpeak.snowsmc.boss.ModBosses.type(id), x, y, z, m -> {
            if (m instanceof net.minecraft.world.entity.PathfinderMob pm) pm.restrictTo(home, 18);
        });
    }

    public void lecternBook(int x, int y, int z, Direction facing, net.minecraft.world.item.ItemStack book) {
        set(x, y, z, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, facing).setValue(LecternBlock.HAS_BOOK, true));
        BlockPos p = pos(x, y, z);
        if (box.isInside(p) && level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.LecternBlockEntity lb) lb.setBook(book);
    }

    public void animal(String id, int x, int y, int z) {
        mob(ModAnimals.type(id), x, y, z, null);
    }

    public void villager(int x, int y, int z, VillagerProfession prof, VillagerType type) {
        mob(EntityType.VILLAGER, x, y, z, m -> {
            Villager v = (Villager) m;
            v.setVillagerData(v.getVillagerData().setType(type).setProfession(prof).setLevel(1));
            if (prof != VillagerProfession.NONE) v.setVillagerXp(1);
        });
    }

    public int chance(int n) {
        return rnd.nextInt(n);
    }
}
