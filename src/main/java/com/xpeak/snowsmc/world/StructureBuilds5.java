package com.xpeak.snowsmc.world;

import com.xpeak.snowsmc.aqua.Acualdeano;
import com.xpeak.snowsmc.aqua.AquaContent;
import com.xpeak.snowsmc.aqua.AquaGeometry;
import com.xpeak.snowsmc.aqua.CoralGolem;
import com.xpeak.snowsmc.story.VaultContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Estructuras de la version 5: la Boveda del Guardian (guarda la Llave Umbral), el Santuario Hundido (portal a Aquaria en el
 * fondo del mar) y las zonas de Aquaria (aldea burbuja, palacio de coral, templo sumergido, guarida del Kraken y jardin de arrecife).
 */
final class StructureBuilds5 {
    private static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    private static BlockState wl(BlockState st) {
        return st.hasProperty(BlockStateProperties.WATERLOGGED) ? st.setValue(BlockStateProperties.WATERLOGGED, true) : st;
    }

    private static BlockState stair(Block b, Direction f) {
        return b.defaultBlockState().setValue(StairBlock.FACING, f).setValue(StairBlock.HALF, Half.BOTTOM);
    }

    private static ResourceLocation loot(String kind) {
        return StructureBuilds.loot(kind);
    }

    private static ItemStack book(String title, String author, String... pages) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", title);
        tag.putString("author", author);
        tag.putBoolean("resolved", true);
        ListTag l = new ListTag();
        for (String p : pages) l.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(p))));
        tag.put("pages", l);
        return book;
    }

    // ================================================================== Boveda del Guardian

    /** Altura del techo de la camara sellada. */
    static final int SANCTUM_H = 10;

    /**
     * Boveda del Guardian (en las cuevas profundas): una camara central sellada con el altar, un pasillo cuadrado alrededor y 4
     * salas (norte, este, sur y oeste), cada una con un Brasero del Guardian y su peligro: huesos, lava, aranas y silencio.
     */
    static void keeperVault(Builder b) {
        BlockState bricks = s(Blocks.DEEPSLATE_BRICKS), tiles = s(Blocks.DEEPSLATE_TILES), pol = s(Blocks.POLISHED_DEEPSLATE);
        BlockState chis = s(Blocks.CHISELED_DEEPSLATE), cracked = s(Blocks.CRACKED_DEEPSLATE_BRICKS), air = s(Blocks.AIR);
        BlockState soul = s(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, true);
        // ---- macizo: todo el bloque de piedra de la boveda (para que las paredes no tengan huecos de cueva)
        for (int x = -23; x <= 23; x++)
            for (int z = -23; z <= 23; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                boolean arm = Math.abs(x) <= 5 && Math.abs(z) <= 23 || Math.abs(z) <= 5 && Math.abs(x) <= 23;
                if (m > 13 && !arm) continue;
                for (int y = -1; y <= 11; y++) b.set(x, y, z, (x * 7 + z * 13 + y * 5 & 7) == 0 ? cracked : bricks);
            }
        // ---- camara central (sellada)
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++) {
                double d = Math.sqrt(x * x + z * z);
                b.set(x, -1, z, d > 4.2 && d < 5.2 ? s(Blocks.CRYING_OBSIDIAN) : ((x + z & 1) == 0 ? tiles : pol));
                for (int y = 0; y < SANCTUM_H; y++) b.set(x, y, z, air);
                b.set(x, SANCTUM_H, z, Math.abs(x) <= 1 && Math.abs(z) <= 1 ? s(Blocks.SCULK) : chis);
            }
        for (int[] c : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
            for (int y = 0; y < SANCTUM_H; y++) b.set(c[0], y, c[1], y % 3 == 1 ? chis : s(Blocks.POLISHED_DEEPSLATE_WALL));
            b.set(c[0] + Integer.signum(-c[0]), SANCTUM_H - 1, c[1], soul);
        }
        b.set(0, 0, -3, s(VaultContent.KEEPER_ALTAR.get()));
        b.fill(-1, -1, -4, 1, -1, -2, s(Blocks.REINFORCED_DEEPSLATE));
        b.chest(-5, 0, -5, Direction.SOUTH, loot("keeper_vault"));
        b.chest(5, 0, -5, Direction.SOUTH, loot("keeper_vault"));
        // el sello: 3x4 en la pared sur
        for (int x = -1; x <= 1; x++) for (int y = 0; y <= 3; y++) b.set(x, y, 7, s(VaultContent.VAULT_SEAL.get()));
        b.set(-2, 2, 7, chis);
        b.set(2, 2, 7, chis);
        b.air(-1, 0, 8, 1, 3, 9);
        b.fill(-1, -1, 8, 1, -1, 9, tiles);
        // ---- pasillo cuadrado alrededor (3 de ancho)
        for (int x = -12; x <= 12; x++)
            for (int z = -12; z <= 12; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                if (m < 10) continue;
                b.set(x, -1, z, (x + z & 1) == 0 ? tiles : pol);
                for (int y = 0; y <= 3; y++) b.set(x, y, z, air);
                if (m == 11 && (x % 6 == 0 && Math.abs(z) == 11 || z % 6 == 0 && Math.abs(x) == 11)) b.set(x, 3, z, soul);
            }
        // atril con la tablilla junto al sello
        b.lecternBook(3, 0, 10, Direction.NORTH, book("Tablilla de la Bóveda", "Los antiguos",
                "§lBóveda del Guardián§r\n\nAquí descansa la §dLlave Umbral§r, la que abre el portal hacia The Outer End.\n\nCuatro braseros guardan el sello.",
                "Enciende el fuego de las cuatro salas: la de los huesos, la de la lava, la de las arañas y la del silencio.\n\nCuando ardan los cuatro, el sello caerá.",
                "Y entonces despertará el §3Guardián de la Llave§r.\n\nQuien lo venza, se llevará la llave.\n\n§8Un mechero, una antorcha o polvo de blaze bastan para encender un brasero."));
        // ---- las 4 salas
        room(b, 0, -18, Direction.NORTH, "bones");
        room(b, 18, 0, Direction.EAST, "lava");
        room(b, 0, 18, Direction.SOUTH, "spiders");
        room(b, -18, 0, Direction.WEST, "silence");
    }

    /** Sala de 9x9 con el brasero en el centro. (cx, cz) = centro; dir = hacia fuera. */
    private static void room(Builder b, int cx, int cz, Direction dir, String theme) {
        BlockState tiles = s(Blocks.DEEPSLATE_TILES), air = s(Blocks.AIR), chis = s(Blocks.CHISELED_DEEPSLATE);
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                b.set(cx + x, -1, cz + z, (x + z & 1) == 0 ? tiles : s(Blocks.POLISHED_DEEPSLATE));
                for (int y = 0; y <= 6; y++) b.set(cx + x, y, cz + z, air);
                b.set(cx + x, 7, cz + z, Math.abs(x) == 4 || Math.abs(z) == 4 ? chis : s(Blocks.DEEPSLATE_BRICKS));
            }
        // puerta desde el pasillo (3 de ancho, 3 de alto)
        int ix = -dir.getStepX(), iz = -dir.getStepZ();
        for (int k = 5; k <= 6; k++)
            for (int a = -1; a <= 1; a++)
                for (int y = 0; y <= 2; y++) {
                    int x = cx + ix * k + (iz != 0 ? a : 0), z = cz + iz * k + (ix != 0 ? a : 0);
                    b.set(x, y, z, air);
                    if (y == 0) b.set(x, -1, z, tiles);
                }
        // tunel hacia fuera (para que se pueda llegar desde las cuevas)
        for (int k = 5; k <= 9; k++)
            for (int a = -1; a <= 1; a++)
                for (int y = 0; y <= 2; y++) {
                    int x = cx + dir.getStepX() * k + (dir.getStepZ() != 0 ? a : 0), z = cz + dir.getStepZ() * k + (dir.getStepX() != 0 ? a : 0);
                    b.set(x, y, z, k == 5 && y < 2 && a == 0 ? s(Blocks.IRON_BARS) : air);
                }
        // pedestal y brasero
        b.fill(cx - 1, 0, cz - 1, cx + 1, 0, cz + 1, s(Blocks.POLISHED_DEEPSLATE));
        b.set(cx, 1, cz, s(VaultContent.VAULT_BRAZIER.get()));
        b.set(cx - 3, 5, cz - 3, s(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, true));
        b.set(cx + 3, 5, cz + 3, s(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, true));
        b.chest(cx + 3, 0, cz - 3, Direction.WEST, loot("keeper_vault"));
        switch (theme) {
            case "bones" -> {
                b.spawner(cx - 3, 0, cz - 3, EntityType.SKELETON);
                for (int[] p : new int[][]{{-3, 2}, {2, 3}, {-2, -1}, {3, 1}}) b.set(cx + p[0], 0, cz + p[1], s(Blocks.BONE_BLOCK));
                b.set(cx - 3, 1, cz + 2, s(Blocks.SKELETON_SKULL));
            }
            case "lava" -> {
                // foso de lava alrededor del pedestal, con dos piedras para saltar
                for (int x = -3; x <= 3; x++)
                    for (int z = -3; z <= 3; z++) {
                        int m = Math.max(Math.abs(x), Math.abs(z));
                        if (m == 2) {
                            b.set(cx + x, -1, cz + z, s(Blocks.LAVA));
                            b.set(cx + x, -2, cz + z, s(Blocks.DEEPSLATE_BRICKS));
                        }
                    }
                b.set(cx + ix * 2, -1, cz + iz * 2, s(Blocks.BASALT));
                b.set(cx - iz * 2, -1, cz + ix * 2, s(Blocks.BASALT));
                b.set(cx + 3, 0, cz + 3, s(Blocks.MAGMA_BLOCK));
            }
            case "spiders" -> {
                b.spawner(cx - 3, 0, cz - 3, EntityType.CAVE_SPIDER);
                for (int[] p : new int[][]{{-2, 3, 2}, {3, 4, -1}, {-3, 3, -2}, {1, 5, 3}, {2, 2, 2}, {-1, 4, -3}})
                    b.set(cx + p[0], p[1], cz + p[2], s(Blocks.COBWEB));
            }
            default -> {
                // la sala del silencio: sculk y piedras infestadas en las paredes
                for (int[] p : new int[][]{{-3, -3}, {-2, 3}, {3, 2}, {2, -2}, {-3, 1}}) b.set(cx + p[0], -1, cz + p[1], s(Blocks.SCULK));
                b.set(cx - 3, 0, cz + 3, s(Blocks.SCULK_SHRIEKER));
                b.set(cx - 3, 0, cz - 3, s(Blocks.SCULK_SENSOR));
                for (int y = 1; y <= 5; y += 2) {
                    b.set(cx + 5 * (dir.getStepZ() != 0 ? 1 : 0) + dir.getStepX() * 5, y, cz + dir.getStepZ() * 5 + 2, s(Blocks.INFESTED_DEEPSLATE));
                    b.set(cx - 5 * (dir.getStepZ() != 0 ? 1 : 0) + dir.getStepX() * 5, y, cz + dir.getStepZ() * 5 - 2, s(Blocks.INFESTED_DEEPSLATE));
                }
            }
        }
    }

    // ================================================================== Santuario Hundido

    /**
     * En el fondo del mar, sobre un 3x3 plano: un pozo de 5 bloques de agua y, en el sexto, el portal 3x3 a Aquaria. Alrededor,
     * un anillo de prismarina con columnas rotas, faroles marinos, coral y pepinos de mar.
     */
    static void sunkenShrine(Builder b) {
        BlockState bricks = s(Blocks.PRISMARINE_BRICKS), dark = s(Blocks.DARK_PRISMARINE), pris = s(Blocks.PRISMARINE);
        BlockState water = s(Blocks.WATER), lamp = s(Blocks.SEA_LANTERN);
        // el fondo alrededor queda plano (9x9) y con agua encima
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                b.set(x, -1, z, m <= 1 ? water : m == 2 ? dark : m == 3 ? bricks : pris);
                for (int y = -3; y <= -2; y++) if (m >= 2) b.set(x, y, z, bricks);
                for (int y = 0; y <= 4; y++) b.set(x, y, z, water);
            }
        // el pozo: 5 bloques de agua (y=-1 a y=-5) con paredes de prismarina y faroles
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                boolean in = Math.abs(x) <= 1 && Math.abs(z) <= 1;
                for (int y = -6; y <= -1; y++) {
                    if (in) b.set(x, y, z, y == -6 ? s(AquaContent.AQUA_PORTAL.get()) : water);
                    else if (y < -1) b.set(x, y, z, Math.abs(x) == 2 && Math.abs(z) == 2 && y == -3 ? lamp : y == -6 ? dark : bricks);
                }
                b.set(x, -7, z, dark);
            }
        // columnas (dos rotas) con faroles marinos encima
        int[][] cols = {{-3, -3, 4}, {3, -3, 2}, {-3, 3, 3}, {3, 3, 4}};
        for (int[] c : cols) {
            for (int y = 0; y < c[2]; y++) b.set(c[0], y, c[1], y == c[2] - 1 && c[2] == 4 ? lamp : bricks);
        }
        // arco sobre el pozo
        for (int x = -3; x <= 3; x++) b.set(x, 4, -3, Math.abs(x) == 3 ? lamp : dark);
        // coral, pepinos de mar y algas alrededor
        Block[] fans = {Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN};
        int i = 0;
        for (int[] p : new int[][]{{-4, 0}, {4, 1}, {0, 4}, {1, -4}, {-4, 3}, {4, -2}, {-2, 4}, {3, 4}}) {
            b.set(p[0], 0, p[1], wl(i % 3 == 0 ? s(Blocks.SEA_PICKLE).setValue(SeaPickleBlock.PICKLES, 3) : s(fans[i % fans.length])));
            i++;
        }
        b.set(-4, 0, -4, s(Blocks.KELP_PLANT));
        b.set(-4, 1, -4, s(Blocks.KELP));
        b.set(4, 0, 4, s(Blocks.SEAGRASS));
    }

    // ================================================================== zonas de Aquaria

    static void aquariaZone(Builder b) {
        BlockPos c = b.pos(0, 0, 0);
        switch (AquaGeometry.zoneKind(c)) {
            case "village" -> bubbleVillage(b);
            case "palace" -> coralPalace(b);
            case "temple" -> sunkenTemple(b);
            case "kraken_lair" -> krakenLair(b);
            default -> reefGarden(b);
        }
    }

    static final int DOME_R = 25;

    /** Aldea burbuja: cupula de membrana (dentro hay aire), casas de prismarina, plaza con fuente, acualdeanos y el Golem de coral. */
    static void bubbleVillage(Builder b) {
        BlockState membrane = s(AquaContent.BUBBLE_MEMBRANE.get()), air = s(Blocks.AIR);
        BlockState sand = s(Blocks.SMOOTH_SANDSTONE), path = s(Blocks.PRISMARINE_BRICKS), lamp = s(Blocks.SEA_LANTERN);
        // suelo firme bajo toda la cupula (y un poco mas, para que el agua no entre por abajo)
        for (int x = -DOME_R - 2; x <= DOME_R + 2; x++)
            for (int z = -DOME_R - 2; z <= DOME_R + 2; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > DOME_R + 2) continue;
                b.set(x, -1, z, d < DOME_R ? ((Math.abs(x) <= 1 || Math.abs(z) <= 1) ? path : sand) : s(Blocks.PRISMARINE));
                b.set(x, -2, z, s(Blocks.SANDSTONE));
            }
        // cupula: aire dentro, membrana en la piel
        for (int x = -DOME_R - 1; x <= DOME_R + 1; x++)
            for (int z = -DOME_R - 1; z <= DOME_R + 1; z++)
                for (int y = 0; y <= DOME_R + 1; y++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d < DOME_R) b.set(x, y, z, air);
                    else if (d < DOME_R + 1.0) b.set(x, y, z, membrane);
                }
        // plaza con fuente de coral (seca: coral muerto y prismarina)
        b.disc(0, -1, 0, 5.0, s(Blocks.DARK_PRISMARINE), false);
        b.disc(0, -1, 0, 5.0, s(Blocks.PRISMARINE_BRICKS), true);
        b.fill(-1, 0, -1, 1, 0, 1, s(Blocks.PRISMARINE_BRICKS));
        b.set(0, 1, 0, s(Blocks.DEAD_BRAIN_CORAL_BLOCK));
        b.set(0, 2, 0, s(Blocks.DEAD_TUBE_CORAL_BLOCK));
        b.set(0, 3, 0, lamp);
        // farolas
        for (int[] p : new int[][]{{6, 6}, {-6, 6}, {6, -6}, {-6, -6}, {0, 12}, {12, 0}, {0, -12}, {-12, 0}}) {
            b.set(p[0], 0, p[1], s(Blocks.PRISMARINE_WALL));
            b.set(p[0], 1, p[1], s(Blocks.PRISMARINE_WALL));
            b.set(p[0], 2, p[1], lamp);
        }
        // casas alrededor de la plaza
        int[][] houses = {{14, 9}, {-14, 9}, {14, -9}, {-14, -9}, {8, 16}, {-8, -16}};
        for (int i = 0; i < houses.length; i++) house(b, houses[i][0], houses[i][1], i);
        // cofre del pueblo y un huerto de algas en la orilla (fuera de la cupula hay bosque de algas)
        b.chest(3, 0, 3, Direction.NORTH, loot("aquaria_village"));
        // habitantes
        BlockPos center = b.pos(0, 0, 0);
        int[][] spots = {{4, -4}, {-4, 4}, {9, 2}, {-9, -2}, {2, 9}, {-2, -9}};
        for (int[] sp : spots) b.mob(AquaContent.ACUALDEANO.get(), sp[0], 0, sp[1], m -> ((Acualdeano) m).setHome(center));
        b.mob(AquaContent.CORAL_GOLEM.get(), 0, 0, 6, m -> ((CoralGolem) m).setHome(center));
    }

    /** Casa de prismarina de 7x7 con tejado de prismarina oscura, puerta mirando a la plaza y ventanas. */
    private static void house(Builder b, int cx, int cz, int n) {
        BlockState wall = s(n % 2 == 0 ? Blocks.PRISMARINE_BRICKS : Blocks.PRISMARINE), roof = s(Blocks.DARK_PRISMARINE);
        BlockState pillar = s(Blocks.DARK_PRISMARINE), glass = s(Blocks.LIGHT_BLUE_STAINED_GLASS_PANE), air = s(Blocks.AIR);
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                b.set(cx + x, -1, cz + z, s(Blocks.DARK_OAK_PLANKS));
                for (int y = 0; y <= 4; y++) {
                    boolean edge = Math.abs(x) == 3 || Math.abs(z) == 3;
                    boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                    BlockState st = !edge ? air : corner ? pillar : y == 2 && (Math.abs(x) == 1 || Math.abs(z) == 1) ? glass : wall;
                    b.set(cx + x, y, cz + z, st);
                }
            }
        // tejado escalonado
        for (int k = 0; k <= 3; k++)
            for (int x = -4 + k; x <= 4 - k; x++)
                for (int z = -4 + k; z <= 4 - k; z++)
                    if (Math.abs(x) == 4 - k || Math.abs(z) == 4 - k || k == 3) b.set(cx + x, 5 + k, cz + z, k == 3 ? s(Blocks.SEA_LANTERN) : roof);
        // puerta hacia el centro
        Direction to = Math.abs(cx) > Math.abs(cz) ? (cx > 0 ? Direction.WEST : Direction.EAST) : (cz > 0 ? Direction.NORTH : Direction.SOUTH);
        int dx = to.getStepX() * 3, dz = to.getStepZ() * 3;
        b.door(cx + dx, 0, cz + dz, Blocks.DARK_OAK_DOOR, to);
        // dentro: cama, mesa y luz
        b.set(cx, 4, cz, s(Blocks.SEA_LANTERN));
        b.set(cx - dx / 3 * 2, 0, cz - dz / 3 * 2, n % 3 == 0 ? s(Blocks.BARREL) : n % 3 == 1 ? s(Blocks.CARTOGRAPHY_TABLE) : s(Blocks.LOOM));
        b.set(cx + (dz != 0 ? 2 : 0), 0, cz + (dx != 0 ? 2 : 0), s(Blocks.DEAD_FIRE_CORAL_BLOCK));
    }

    /** Palacio de coral: plataforma, torre central con cupula, 4 torres de coral de colores, arcos y tesoros. Todo bajo el agua. */
    static void coralPalace(Builder b) {
        BlockState bricks = s(Blocks.PRISMARINE_BRICKS), dark = s(Blocks.DARK_PRISMARINE), lamp = s(Blocks.SEA_LANTERN), water = s(Blocks.WATER);
        Block[] coral = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};
        for (int x = -13; x <= 13; x++)
            for (int z = -13; z <= 13; z++) b.set(x, -1, z, (Math.abs(x) + Math.abs(z)) % 4 == 0 ? lamp : ((x + z & 1) == 0 ? bricks : dark));
        // torre central 11x11 hueca, 14 de alto, con cupula de coral
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++)
                for (int y = 0; y <= 13; y++) {
                    boolean edge = Math.abs(x) == 5 || Math.abs(z) == 5;
                    boolean window = edge && y % 4 == 2 && (Math.abs(x) == 2 || Math.abs(z) == 2);
                    boolean door = edge && Math.abs(x) <= 1 && z == 5 && y <= 3;
                    b.set(x, y, z, !edge || door ? water : window ? lamp : (Math.abs(x) == 5 && Math.abs(z) == 5 ? dark : bricks));
                }
        for (int y = 14; y <= 19; y++) {
            double r = 6.0 * Math.sqrt(Math.max(0, 1 - Math.pow((y - 13) / 6.5, 2)));
            b.disc(0, y, 0, r, s(coral[(y) % coral.length]), true);
        }
        b.set(0, 20, 0, lamp);
        // salon: trono de prismarina y tesoro
        b.fill(-2, 0, -4, 2, 0, -3, dark);
        b.set(0, 1, -4, stair(Blocks.DARK_PRISMARINE_STAIRS, Direction.SOUTH).setValue(StairBlock.WATERLOGGED, true));
        b.chest(-3, 0, -3, Direction.EAST, loot("aquaria_palace"));
        b.chest(3, 0, -3, Direction.WEST, loot("aquaria_palace"));
        b.set(0, 12, 0, lamp);
        // 4 torres de coral
        int i = 0;
        for (int[] t : new int[][]{{-10, -10}, {10, -10}, {-10, 10}, {10, 10}}) {
            Block cb = coral[i++ % coral.length];
            for (int y = 0; y <= 15; y++)
                for (int x = -1; x <= 1; x++)
                    for (int z = -1; z <= 1; z++) {
                        boolean core = x == 0 && z == 0;
                        b.set(t[0] + x, y, t[1] + z, core ? (y % 5 == 4 ? lamp : bricks) : (y > 12 ? s(cb) : (x == 0 || z == 0 ? s(cb) : bricks)));
                    }
            b.set(t[0], 16, t[1], lamp);
            // arco hacia la torre central
            int sx = Integer.signum(t[0]), sz = Integer.signum(t[1]);
            for (int k = 2; k <= 8; k++) b.set(sx * (10 - k), 9 + (k == 2 || k == 8 ? 0 : 1), sz * (10 - k), dark);
        }
        // jardin de coral y pepinos de mar
        for (int k = 0; k < 40; k++) {
            int x = b.rnd.nextInt(27) - 13, z = b.rnd.nextInt(27) - 13;
            if (Math.max(Math.abs(x), Math.abs(z)) <= 6) continue;
            b.set(x, 0, z, wl(k % 3 == 0 ? s(Blocks.SEA_PICKLE).setValue(SeaPickleBlock.PICKLES, 4) : s(k % 2 == 0 ? Blocks.FIRE_CORAL : Blocks.TUBE_CORAL)));
        }
        // guardianes del palacio
        b.mob(EntityType.GUARDIAN, 0, 4, 0, m -> m.setPersistenceRequired());
        b.mob(EntityType.GUARDIAN, 8, 3, 8, m -> m.setPersistenceRequired());
        b.animal("seahorse", -7, 2, 6);
        b.animal("seahorse", 7, 2, -6);
    }

    /** Templo sumergido: piramide escalonada de prismarina con lineas de luz, entrada al norte y camara del tesoro. */
    static void sunkenTemple(Builder b) {
        BlockState bricks = s(Blocks.PRISMARINE_BRICKS), dark = s(Blocks.DARK_PRISMARINE), pris = s(Blocks.PRISMARINE);
        BlockState lamp = s(Blocks.SEA_LANTERN), water = s(Blocks.WATER);
        for (int k = 0; k <= 8; k++) {
            int r = 14 - k;
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++) {
                    boolean edge = Math.abs(x) == r || Math.abs(z) == r;
                    BlockState st = edge ? (k % 2 == 0 ? dark : bricks) : pris;
                    if (edge && (x == 0 || z == 0)) st = lamp;
                    b.set(x, k * 2, z, st);
                    b.set(x, k * 2 + 1, z, edge ? st : pris);
                }
        }
        // camara interior y pasillo de entrada
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = 0; y <= 6; y++) b.set(x, y, z, water);
        for (int z = -14; z <= -4; z++) for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++) b.set(x, y, z, water);
        b.fill(-4, -1, -4, 4, -1, 4, dark);
        b.fill(-1, 0, -1, 1, 0, 1, s(Blocks.GOLD_BLOCK));
        b.set(0, 1, 0, s(Blocks.WET_SPONGE));
        b.chest(-3, 0, 3, Direction.SOUTH, loot("aquaria_temple"));
        b.chest(3, 0, 3, Direction.SOUTH, loot("aquaria_temple"));
        b.set(-4, 6, -4, lamp);
        b.set(4, 6, 4, lamp);
        b.spawner(0, 0, 3, EntityType.DROWNED);
        b.mob(EntityType.GUARDIAN, 0, 3, -2, m -> m.setPersistenceRequired());
    }

    /** Guarida del Kraken: un foso hondo lleno de huesos, restos de barcos hundidos y tesoros... y el Kraken. */
    static void krakenLair(Builder b) {
        BlockState water = s(Blocks.WATER), bone = s(Blocks.BONE_BLOCK);
        // foso de 8 bloques de hondo y 18 de radio
        for (int x = -18; x <= 18; x++)
            for (int z = -18; z <= 18; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 18) continue;
                int depth = (int) (8 * Math.sqrt(1 - (d / 18.5) * (d / 18.5)));
                for (int y = -depth; y < 0; y++) b.set(x, y, z, water);
                b.set(x, -depth - 1, z, (x * 3 + z * 7 & 7) == 0 ? s(Blocks.GRAVEL) : s(Blocks.SAND));
            }
        // costillas gigantes de hueso
        for (int k = -2; k <= 2; k++) {
            int z = k * 4;
            for (int a = 0; a <= 12; a++) {
                double t = a / 12.0 * Math.PI;
                int x = (int) Math.round(Math.cos(t) * 9), y = (int) Math.round(Math.sin(t) * 9) - 6;
                b.set(x, y, z, bone);
            }
        }
        // restos de un barco
        for (int x = -12; x <= -6; x++) {
            b.set(x, -3, 8, s(Blocks.DARK_OAK_PLANKS));
            b.set(x, -2, 7, s(Blocks.DARK_OAK_PLANKS));
            b.set(x, -2, 9, s(Blocks.DARK_OAK_PLANKS));
        }
        b.set(-9, -1, 8, s(Blocks.DARK_OAK_LOG));
        b.set(-9, 0, 8, s(Blocks.DARK_OAK_LOG));
        b.set(-9, 1, 8, s(Blocks.DARK_OAK_LOG));
        // tesoros
        b.chest(-8, -2, 8, Direction.EAST, loot("aquaria_kraken"));
        b.chest(6, -4, -6, Direction.WEST, loot("aquaria_kraken"));
        b.fill(5, -5, -7, 7, -5, -5, s(Blocks.GOLD_BLOCK));
        for (int[] p : new int[][]{{0, -7, 0}, {10, -3, 10}, {-10, -3, -10}, {12, -2, -4}}) b.set(p[0], p[1], p[2], s(Blocks.SEA_LANTERN));
        b.boss("kraken", 0, 2, 0);
    }

    /** Jardin de arrecife: arboles gigantes de coral, bosque de algas, pepinos de mar y un pequeno santuario con cofre. Tranquilo. */
    static void reefGarden(Builder b) {
        Block[] coral = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};
        Block[] fans = {Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN};
        for (int t = 0; t < 9; t++) {
            double a = t / 9.0 * Math.PI * 2 + b.rnd.nextDouble() * 0.4;
            int r = 10 + b.rnd.nextInt(16);
            int x0 = (int) (Math.cos(a) * r), z0 = (int) (Math.sin(a) * r);
            Block cb = coral[t % coral.length];
            int h = 6 + b.rnd.nextInt(7);
            for (int y = 0; y < h; y++) b.set(x0, y, z0, s(cb));
            // ramas
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int len = 2 + b.rnd.nextInt(3), by = h - 3 + b.rnd.nextInt(2);
                for (int k = 1; k <= len; k++) b.set(x0 + d.getStepX() * k, by + k / 2, z0 + d.getStepZ() * k, s(cb));
                b.set(x0 + d.getStepX() * len, by + len / 2 + 1, z0 + d.getStepZ() * len, wl(s(fans[t % fans.length])));
            }
            b.set(x0, h, z0, s(Blocks.SEA_LANTERN));
        }
        for (int k = 0; k < 60; k++) {
            int x = b.rnd.nextInt(61) - 30, z = b.rnd.nextInt(61) - 30;
            if (x * x + z * z > 30 * 30) continue;
            b.set(x, 0, z, wl(k % 4 == 0 ? s(Blocks.SEA_PICKLE).setValue(SeaPickleBlock.PICKLES, 1 + k % 4) : s(fans[k % fans.length])));
        }
        // santuario de prismarina con cofre
        b.fill(-2, -1, -2, 2, -1, 2, s(Blocks.DARK_PRISMARINE));
        for (int[] p : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) for (int y = 0; y <= 3; y++) b.set(p[0], y, p[1], s(Blocks.PRISMARINE_BRICKS));
        b.fill(-2, 4, -2, 2, 4, 2, s(Blocks.DARK_PRISMARINE));
        b.set(0, 4, 0, s(Blocks.SEA_LANTERN));
        b.chest(0, 0, 0, Direction.SOUTH, loot("aquaria_reef"));
        b.animal("manta_ray", 8, 8, 0);
        b.animal("seahorse", -5, 3, 5);
        b.animal("seahorse", 5, 3, -5);
        b.animal("abyssal_jelly", 0, 12, -8);
    }

    private StructureBuilds5() {}
}
