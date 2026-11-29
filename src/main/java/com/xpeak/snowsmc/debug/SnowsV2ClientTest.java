package com.xpeak.snowsmc.debug;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.boss.BossDef;
import com.xpeak.snowsmc.boss.ModBosses;
import com.xpeak.snowsmc.boss.SnowBoss;
import com.xpeak.snowsmc.boss.VoidbornEntity;
import com.xpeak.snowsmc.client.EndingScreen;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.robot.RobotArmType;
import com.xpeak.snowsmc.robot.RobotHelper;
import com.xpeak.snowsmc.story.*;
import com.xpeak.snowsmc.world.Builder;
import com.xpeak.snowsmc.world.StructureBuilds;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.xpeak.snowsmc.debug.ClientTest.*;

/** Prueba de Snow's MC+ v2 en el cliente (pasos 200 en adelante): fotos de los jefes, biomas, estructuras, el portal del Umbral,
 * The Outer End con The Voidborn One, el final y los brazos nuevos. */
final class SnowsV2ClientTest {
    private static int bossWait;
    private static BlockPos stage;
    private static int index;
    private static volatile int entityId = -1;
    private static volatile boolean flag;
    private static volatile String info = "";
    private static volatile Vec3 cam;
    private static volatile Vec3 aim;
    private static volatile boolean busy;
    private static volatile BlockPos seen;
    private static volatile float camPitch = 28F;
    private static final List<String> BOSSES = new ArrayList<>();
    private static final String[] BIOMES = {"autumn_forest", "salt_flats", "fungal_grove", "glacier", "volcanic_highlands", "blood_wastes", "ash_plains",
            "spore_jungle"};
    private static final List<String> KINDS = StructureBuilds.KINDS.subList(11, 22);
    private static volatile BlockPos citadel;
    private static int arm;
    private static final List<String> NEW = List.of("alpaca", "red_panda", "platypus", "tapir", "okapi", "warthog", "porcupine", "lynx",
            "snow_leopard", "walrus", "seal", "pelican", "parakeet", "kiwi", "emu", "snail", "hamster", "glow_toad", "scarecrow", "leaf_sprite",
            "salt_mummy", "sporeling", "frost_wraith", "magma_crab", "blood_bat", "blood_golem", "ash_wraith", "ember_walker", "spore_walker", "voidling");

    /** Mira hacia The Voidborn One (en el cliente) antes de una captura. */
    private static void aimAtBoss(Minecraft mc) {
        Entity e = mc.level.getEntity(entityId);
        if (e != null) look(e.position().add(0, e.getBbHeight() * 0.45D, 0));
    }

    private static void fly(ServerPlayer sp) {
        sp.setGameMode(GameType.CREATIVE);
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
    }

    private static void clearBosses(ServerLevel l) {
        for (Entity e : l.getAllEntities()) if (e instanceof SnowBoss || e instanceof IronGolem) e.discard();
    }

    private static void face(Mob m, float yaw) {
        m.setYRot(yaw);
        m.yBodyRot = yaw;
        m.yHeadRot = yaw;
        m.yRotO = yaw;
        m.yBodyRotO = yaw;
        m.yHeadRotO = yaw;
    }

    static void run(Minecraft mc) {
        if (step >= 300) {
            SnowsV3ClientTest.run(mc);
            return;
        }
        if (step >= 221 && step <= 227 && mc.level != null) aimAtBoss(mc); // la camara sigue al jefe
        switch (step) {
            // ---------------- jefes en fila (5 y 5)
            case 200 -> {
                if (!after(20)) return;
                stage = base.offset(0, 60, 260);
                BOSSES.clear();
                for (BossDef d : ModBosses.DEFS.values()) if (!d.id().equals("voidborn_one")) BOSSES.add(d.id());
                index = 0;
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    if (sp.level() != l) sp.teleportTo(l, stage.getX() + 0.5, stage.getY() + 6, stage.getZ() - 14.5, 0F, 12F);
                    fly(sp);
                    sp.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    l.setDayTime(6000);
                    l.setWeatherParameters(6000, 0, false, false);
                    for (int dx = -30; dx <= 30; dx++)
                        for (int dz = -12; dz <= 14; dz++) {
                            l.setBlock(stage.offset(dx, -1, dz), (dx + dz & 1) == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                                    : Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
                            for (int dy = 0; dy < 14; dy++) l.setBlock(stage.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                });
                next();
            }
            case 201 -> {
                if (!after(10)) return;
                int from = index;
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    clearBosses(l);
                    for (int i = 0; i < 5 && from + i < BOSSES.size(); i++) {
                        Entity e = ModBosses.type(BOSSES.get(from + i)).create(l);
                        if (!(e instanceof SnowBoss b)) continue;
                        b.moveTo(stage.getX() - 16 + i * 8 + 0.5, stage.getY(), stage.getZ() + 4.5, 180F, 0F);
                        face(b, 180F);
                        b.setNoAi(true);
                        l.addFreshEntity(b);
                    }
                    sp.connection.teleport(stage.getX() + 0.5, stage.getY() + 5, stage.getZ() - 13.5, 0F, 10F);
                });
                next();
            }
            case 202 -> {
                if (!after(70)) return;
                shot("50_jefes_" + (index / 5 + 1));
                index += 5;
                step = index < BOSSES.size() ? 201 : 203;
                waitStart = t;
            }
            // ---------------- jefes atacando
            case 203 -> {
                if (!after(10)) return;
                String[][] show = {{"ember_lord", "fire_ring"}, {"spore_mother", "spore_burst"}, {"glacier_titan", "ice_spikes"}};
                if (index >= 100 + show.length) {
                    server(sp -> clearBosses(sp.serverLevel()));
                    index = 0;
                    step = 206;
                    return;
                }
                if (index < 100) index = 100;
                String[] s = show[index - 100];
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    clearBosses(l);
                    SnowBoss b = (SnowBoss) ModBosses.type(s[0]).create(l);
                    b.moveTo(stage.getX() + 0.5, stage.getY(), stage.getZ() + 4.5, 180F, 0F);
                    face(b, 180F);
                    l.addFreshEntity(b);
                    IronGolem g = EntityType.IRON_GOLEM.create(l);
                    g.moveTo(stage.getX() + 3.5, stage.getY(), stage.getZ() - 4.5, 0F, 0F);
                    g.setNoAi(true);
                    g.setInvulnerable(true);
                    l.addFreshEntity(g);
                    b.setTarget(g);
                    b.startAttack(s[1]);
                    entityId = b.getId();
                    sp.connection.teleport(stage.getX() + 0.5, stage.getY() + 5, stage.getZ() - 11.5, 0F, 14F);
                });
                next();
            }
            case 204 -> {
                if (!after(index == 101 ? 14 : 22)) return;
                String[] names = {"anillo_de_fuego", "estallido_de_esporas", "picos_de_hielo"};
                shot("51_jefe_ataque_" + names[index - 100]);
                index++;
                step = 203;
                waitStart = t;
            }
            // ---------------- biomas nuevos
            case 206 -> {
                if (!after(10)) return;
                if (index >= BIOMES.length) {
                    index = 0;
                    step = 210;
                    return;
                }
                String b = BIOMES[index];
                boolean nether = index >= 5;
                flag = false;
                busy = true;
                seen = null;
                server(sp -> {
                    try {
                        ServerLevel l = sp.server.getLevel(nether ? Level.NETHER : Level.OVERWORLD);
                        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, new ResourceLocation(SnowsMod.MODID, b));
                        var src = l.getChunkSource().getGenerator().getBiomeSource();
                        var sampler = l.getChunkSource().randomState().sampler();
                        int qy = QuartPos.fromBlock(nether ? 64 : 80);
                        BlockPos hit = null;
                        search:
                        for (int r = 0; r <= 8000; r += 48)
                            for (int i = -r; i <= r; i += 48)
                                for (int[] xz : new int[][]{{i, -r}, {i, r}, {-r, i}, {r, i}})
                                    if (src.getNoiseBiome(QuartPos.fromBlock(xz[0]), qy, QuartPos.fromBlock(xz[1]), sampler).is(key)) {
                                        hit = new BlockPos(xz[0], 64, xz[1]);
                                        break search;
                                    }
                        if (hit == null) {
                            info = "no encontrado";
                            return;
                        }
                        // el punto con mas bioma alrededor (rejilla de 7x7 cada 16 bloques)
                        BlockPos best = hit;
                        int bestScore = -1;
                        for (int gx = -3; gx <= 3; gx++)
                            for (int gz = -3; gz <= 3; gz++) {
                                int x0 = hit.getX() + gx * 16, z0 = hit.getZ() + gz * 16, score = 0;
                                for (int k = -2; k <= 2; k++)
                                    for (int m = -2; m <= 2; m++)
                                        if (src.getNoiseBiome(QuartPos.fromBlock(x0 + k * 12), qy, QuartPos.fromBlock(z0 + m * 12), sampler).is(key)) score++;
                                if (score > bestScore) {
                                    bestScore = score;
                                    best = new BlockPos(x0, 64, z0);
                                }
                            }
                        hit = best;
                        for (int cx = (hit.getX() >> 4) - 3; cx <= (hit.getX() >> 4) + 3; cx++)
                            for (int cz = (hit.getZ() >> 4) - 3; cz <= (hit.getZ() >> 4) + 3; cz++) l.getChunk(cx, cz);
                        BlockPos c;
                        float pitch;
                        if (nether) {
                            // un suelo con hueco encima: la camara 5 bloques por encima y 7 hacia atras, mirando al suelo
                            BlockPos pick = null;
                            outer:
                            for (int d = 0; d <= 72; d += 4)
                                for (int ox = -d; ox <= d; ox += 4)
                                    for (int oz : new int[]{-d, d})
                                        for (int yy = 100; yy > 34; yy--) {
                                            BlockPos f = new BlockPos(hit.getX() + ox, yy, hit.getZ() + oz);
                                            if (l.getBlockState(f.below()).isAir() || !l.getFluidState(f.below()).isEmpty()) continue;
                                            if (!l.getBiome(f).is(key)) continue;
                                            boolean open = true;
                                            for (int k = 0; k < 7 && open; k++) {
                                                if (!l.getBlockState(f.above(k)).isAir()) open = false;
                                                if (!l.getBlockState(f.offset(0, k, -6)).isAir()) open = false;
                                            }
                                            if (open) {
                                                pick = f;
                                                break outer;
                                            }
                                        }
                            if (pick == null) pick = new BlockPos(hit.getX(), 70, hit.getZ());
                            c = pick.offset(0, 4, -6);
                            pitch = 32F;
                        } else {
                            c = new BlockPos(hit.getX(), l.getHeight(Heightmap.Types.MOTION_BLOCKING, hit.getX(), hit.getZ() - 14) + 14, hit.getZ() - 18);
                            pitch = 28F;
                        }
                        if (l.getBlockState(c.below()).isAir()) l.setBlock(c.below(), Blocks.BARRIER.defaultBlockState(), 2);
                        fly(sp);
                        if (nether) sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 600, 0, false, false));
                        else sp.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
                        sp.teleportTo(l, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0F, pitch);
                        seen = nether ? c.offset(0, -4, 6) : c.offset(0, 0, 18);
                        cam = new Vec3(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
                        camPitch = pitch;
                        info = hit.toShortString() + " -> " + l.getBiome(hit).unwrapKey().map(k -> k.location().toString()).orElse("?");
                        flag = true;
                    } finally {
                        busy = false;
                    }
                });
                next();
            }
            case 207 -> {
                if (busy || !after(40)) return;
                server(sp -> {
                    fly(sp);
                    if (cam != null) sp.connection.teleport(cam.x, cam.y, cam.z, 0F, camPitch);
                });
                next();
            }
            case 208 -> {
                if (!after(150)) return;
                String b = BIOMES[index];
                BlockPos at = seen != null ? seen : mc.player.blockPosition();
                String seenBiome = mc.level.getBiome(at).unwrapKey().map(k -> k.location().toString()).orElse("?");
                check("bioma " + b + ": se puede visitar", flag && seenBiome.equals(SnowsMod.MODID + ":" + b), info + " / cliente ve " + seenBiome);
                shot("52_bioma_" + b);
                index++;
                step = 206;
                waitStart = t;
            }
            // ---------------- estructuras nuevas (con sus jefes)
            case 210 -> {
                if (!after(10)) return;
                if (index >= KINDS.size()) {
                    step = 213;
                    return;
                }
                String kind = KINDS.get(index);
                int i = index;
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    if (sp.level() != l) sp.teleportTo(l, base.getX(), base.getY() + 60, base.getZ(), 0F, 0F);
                    fly(sp);
                    clearBosses(l);
                    StructureBuilds.Info inf = StructureBuilds.info(kind);
                    int x = base.getX() - 400 - i * 100, z = base.getZ() + 200, y = Math.max(base.getY() + 90, 166);
                    BlockPos o = new BlockPos(x, y, z);
                    int r = inf.radius() + 7;
                    BlockState top = switch (kind) {
                        case "frost_fortress" -> Blocks.SNOW_BLOCK.defaultBlockState();
                        case "volcano_caldera" -> Blocks.BLACKSTONE.defaultBlockState();
                        case "ancient_grove" -> Blocks.GRASS_BLOCK.defaultBlockState();
                        case "salt_pyramid" -> StoryContent.SALT_BLOCK.get().defaultBlockState();
                        case "threshold_citadel" -> Blocks.END_STONE.defaultBlockState();
                        case "blood_sanctum" -> StoryContent.BLOOD_STONE.get().defaultBlockState();
                        case "ash_ruins" -> StoryContent.ASH_BLOCK.get().defaultBlockState();
                        case "spore_hive" -> StoryContent.SPORE_MOSS.get().defaultBlockState();
                        case "soul_cathedral" -> Blocks.SOUL_SOIL.defaultBlockState();
                        default -> Blocks.NETHERRACK.defaultBlockState();
                    };
                    for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) l.getChunk(cx, cz);
                    boolean floating = kind.equals("threshold_citadel");
                    for (int dx = -r; dx <= r; dx++)
                        for (int dz = -r; dz <= r; dz++) {
                            if (!floating) {
                                for (int dy = -4; dy <= -2; dy++) l.setBlock(o.offset(dx, dy, dz), Blocks.NETHERRACK.defaultBlockState(), 2);
                                l.setBlock(o.offset(dx, -1, dz), top, 2);
                            }
                            for (int dy = floating ? -14 : 0; dy <= inf.up() + 3; dy++) l.setBlock(o.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                    StructureBuilds.build(kind, new Builder(l, StructureBuilds.box(kind, o), o, 0, RandomSource.create(77L + i)));
                    if (floating) citadel = o;
                    double back = inf.radius() + 10 + inf.up() * 0.45;
                    BlockPos c = BlockPos.containing(x + 0.5, y + back * 0.55 + 3, z - back);
                    l.setBlock(c.below(), Blocks.BARRIER.defaultBlockState(), 2);
                    sp.connection.teleport(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0F, 27F);
                    cam = new Vec3(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
                });
                next();
            }
            case 211 -> {
                if (!after(index == 0 ? 240 : 110)) return;
                String kind = KINDS.get(index);
                // si el cliente aun no ha cargado la zona (y su jefe), espera un poco mas
                if (bossWait < 15 && kind.matches("ember_citadel|blood_sanctum|ash_ruins|soul_cathedral|bone_ossuary|spore_hive|frost_fortress|volcano_caldera|ancient_grove|salt_pyramid")) {
                    boolean any = false;
                    for (Entity e : mc.level.entitiesForRendering()) if (e instanceof SnowBoss) any = true;
                    if (!any) {
                        bossWait++;
                        waitStart = t - (index == 0 ? 230 : 100);
                        return;
                    }
                }
                bossWait = 0;
                shot("53_estructura_" + kind);
                String boss = switch (kind) {
                    case "ember_citadel" -> "ember_lord";
                    case "blood_sanctum" -> "blood_queen";
                    case "ash_ruins" -> "ash_colossus";
                    case "soul_cathedral" -> "soul_reaper";
                    case "bone_ossuary" -> "bone_king";
                    case "spore_hive" -> "spore_mother";
                    case "frost_fortress" -> "glacier_titan";
                    case "volcano_caldera" -> "magma_wyrm";
                    case "ancient_grove" -> "autumn_guardian";
                    case "salt_pyramid" -> "salt_pharaoh";
                    default -> null;
                };
                if (boss != null) {
                    boolean seen = false;
                    for (Entity e : mc.level.entitiesForRendering())
                        if (e instanceof SnowBoss b && b.def().id().equals(boss)) seen = true;
                    check("estructura " + kind + ": se ve a su jefe", seen, boss);
                }
                index++;
                step = kind.equals("threshold_citadel") ? 212 : 210;
                waitStart = t;
            }
            case 212 -> {
                if (!after(5)) return;
                // primer plano del portal sin gemas
                server(sp -> {
                    BlockPos o = citadel;
                    if (o == null) return;
                    sp.connection.teleport(o.getX() + 0.5, o.getY() + 7, o.getZ() - 8.5, 0F, 38F);
                });
                index += 1000;
                next();
            }
            case 213 -> {
                if (index >= 1000) {
                    if (!after(40)) return;
                    shot("54_portal_umbral_vacio");
                    server(sp -> {
                        BlockPos o = citadel;
                        if (o == null) return;
                        ServerLevel l = sp.serverLevel();
                        for (int i = 0; i < 6; i++) {
                            BlockPos sp2 = o.offset(ThresholdPortal.SOCKETS[i][0], 1, ThresholdPortal.SOCKETS[i][1]);
                            BlockState s = l.getBlockState(sp2);
                            if (s.getBlock() instanceof ThresholdSocketBlock) ThresholdSocketBlock.fill(l, sp2, s);
                        }
                        com.xpeak.snowsmc.story.ThresholdLockBlock.unlock(l, o.offset(ThresholdPortal.LOCK[0], 1, ThresholdPortal.LOCK[1]));
                        flag = l.getBlockState(o.offset(0, 1, 0)).is(StoryContent.THRESHOLD_PORTAL.get());
                    });
                    index -= 1000;
                    waitStart = t;
                    step = 214;
                    return;
                }
                step = 216;
            }
            case 214 -> {
                if (!after(30)) return;
                check("portal del Umbral: se abre en la ciudadela", flag, "");
                shot("55_portal_umbral_abierto");
                step = index < KINDS.size() ? 210 : 216;
                waitStart = t;
            }
            // ---------------- The Outer End
            case 216 -> {
                if (!after(10)) return;
                EndingScreen.opened = 0;
                server(sp -> {
                    // este mundo viene de la prueba del servidor (alli ya se vencio al jefe): se deja como nuevo
                    ServerLevel oe = OuterEnd.level(sp.server);
                    if (oe != null) {
                        OuterEnd.Data d = OuterEnd.data(oe);
                        d.defeated = false;
                        d.arenaBuilt = false;
                        d.spawnIn = -1;
                        d.setDirty();
                        for (Entity e : oe.getAllEntities()) if (e instanceof VoidbornEntity || e instanceof IronGolem) e.discard();
                    }
                    fly(sp);
                    OuterEnd.enter(sp);
                    fly(sp);
                });
                next();
            }
            case 217 -> {
                if (!after(60)) return;
                check("se entra en The Outer End", mc.level.dimension() == OuterEnd.LEVEL, mc.level.dimension().location().toString());
                server(sp -> {
                    fly(sp);
                    sp.connection.teleport(0.5, OuterEnd.Y + 4, OuterEnd.PILLAR_R + 14.5, 180F, 8F);
                });
                next();
            }
            case 218 -> {
                if (!after(40)) return;
                shot("56_outer_end_isla");
                next();
            }
            case 219 -> {
                // el jefe aparece a los 160 ticks y sube durante su presentacion
                if (!after(150)) return;
                shot("57_voidborn_aparece");
                next();
            }
            case 220 -> {
                if (!after(110)) return;
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    VoidbornEntity v = OuterEnd.bossAlive(l);
                    flag = v != null;
                    if (v == null) return;
                    v.intro = 0;
                    v.setCasting(false);
                    IronGolem g = EntityType.IRON_GOLEM.create(l);
                    g.moveTo(0.5, OuterEnd.Y + 1, 6.5, 0F, 0F);
                    g.setNoAi(true);
                    g.setInvulnerable(true);
                    l.addFreshEntity(g);
                    v.setTarget(g);
                    v.moveTo(0.5, OuterEnd.Y + 6, -6.5, 0F, 0F);
                    entityId = v.getId();
                    sp.connection.teleport(0.5, OuterEnd.Y + 12, 34.5, 180F, 10F);
                });
                next();
            }
            case 221 -> {
                if (!after(30)) return;
                check("The Voidborn One aparece en la isla", flag, "");
                aimAtBoss(mc);
                shot("58_voidborn");
                arm = 0;
                next();
            }
            case 222 -> {
                if (!after(10)) return;
                String[] atk = {"void_rain", "beam_sweep", "black_hole", "nova"};
                if (arm >= atk.length) {
                    step = 224;
                    return;
                }
                String a = atk[arm];
                server(sp -> {
                    if (sp.serverLevel().getEntity(entityId) instanceof VoidbornEntity v) {
                        if (v.attack != null) v.endAttack();
                        v.startAttack(a);
                    }
                });
                next();
            }
            case 223 -> {
                if (!after(arm == 3 ? 50 : 24)) return;
                String[] names = {"lluvia_del_vacio", "barrido_de_rayos", "agujero_negro", "nova_del_vacio"};
                aimAtBoss(mc);
                shot("59_voidborn_ataque_" + names[arm]);
                arm++;
                step = 222;
                waitStart = t;
            }
            case 224 -> {
                if (!after(20)) return;
                server(sp -> {
                    if (sp.serverLevel().getEntity(entityId) instanceof VoidbornEntity v) {
                        if (v.attack != null) v.endAttack();
                        v.setHealth(v.getMaxHealth() * 0.6F);
                    }
                    sp.connection.teleport(0.5, OuterEnd.Y + 30, 44.5, 180F, 20F);
                });
                next();
            }
            case 225 -> {
                if (!after(125)) return;
                int crystals = 0;
                for (Entity e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal) crystals++;
                check("The Voidborn One: fase 2 con cristales", crystals >= 6, crystals + " cristales");
                aimAtBoss(mc);
                shot("60_voidborn_fase2_cristales");
                server(sp -> {
                    if (sp.serverLevel().getEntity(entityId) instanceof VoidbornEntity v) {
                        v.crystals().forEach(Entity::discard);
                        v.setHealth(v.getMaxHealth() * 0.3F);
                    }
                });
                next();
            }
            case 226 -> {
                if (!after(125)) return;
                server(sp -> sp.removeEffect(net.minecraft.world.effect.MobEffects.DARKNESS));
                aimAtBoss(mc);
                shot("61_voidborn_fase_final");
                server(sp -> {
                    if (sp.serverLevel().getEntity(entityId) instanceof VoidbornEntity v) {
                        if (v.attack != null) v.endAttack();
                        v.hurt(sp.serverLevel().damageSources().fellOutOfWorld(), 100000F);
                    }
                    sp.connection.teleport(0.5, OuterEnd.Y + 10, 26.5, 180F, 12F);
                });
                next();
            }
            case 227 -> {
                if (!after(60)) return;
                aimAtBoss(mc);
                shot("62_voidborn_muere");
                next();
            }
            case 228 -> {
                if (!after(130)) return;
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    flag = l.getBlockState(new BlockPos(0, OuterEnd.Y, 0)).is(StoryContent.THRESHOLD_PORTAL.get());
                    for (Entity e : l.getAllEntities()) if (e instanceof IronGolem) e.discard();
                    sp.connection.teleport(0.5, OuterEnd.Y + 4, 9.5, 180F, 30F);
                });
                next();
            }
            case 229 -> {
                if (!after(30)) return;
                check("al vencer a The Voidborn One aparece el portal de vuelta", flag, "");
                shot("63_portal_de_vuelta");
                server(sp -> {
                    sp.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
                    OuterEnd.leave(sp, true);
                });
                next();
            }
            case 230 -> {
                if (!after(120)) return;
                check("se ve el final (creditos)", EndingScreen.opened > 0 && mc.screen instanceof EndingScreen, mc.screen == null ? "sin pantalla"
                        : mc.screen.getClass().getSimpleName());
                shot("64_final_creditos");
                next();
            }
            case 231 -> {
                if (!after(160)) return;
                shot("65_final_creditos_2");
                mc.setScreen(null);
                check("vuelves a casa tras el final", mc.level.dimension() == Level.OVERWORLD, mc.level.dimension().location().toString());
                arm = 0;
                next();
            }
            // ---------------- brazos nuevos
            case 232 -> {
                if (!after(20)) return;
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    BlockPos a = base.offset(-60, 40, -60);
                    for (int dx = -8; dx <= 8; dx++)
                        for (int dz = -4; dz <= 16; dz++) {
                            l.setBlock(a.offset(dx, -1, dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                            for (int dy = 0; dy < 8; dy++) l.setBlock(a.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                    // pared para el taladro
                    for (int dx = -8; dx <= 8; dx++) for (int dy = 0; dy < 8; dy++) l.setBlock(a.offset(dx, dy, 16), Blocks.STONE.defaultBlockState(), 2);
                    sp.teleportTo(l, a.getX() + 0.5, a.getY(), a.getZ() + 0.5, 0F, 0F);
                    sp.setGameMode(GameType.SURVIVAL);
                    sp.getAbilities().mayfly = true;
                    sp.getAbilities().flying = false;
                    sp.onUpdateAbilities();
                    sp.setHealth(sp.getMaxHealth());
                    ItemStack torso = new ItemStack(ModItems.ROBOT_TORSO_BLUE.get());
                    ItemStack left = new ItemStack(ModItems.ROBOT_ARM_TESLA.get());
                    ItemStack right = new ItemStack(ModItems.ROBOT_ARM_DRILL.get());
                    RobotHelper.setAmmo(left, RobotArmType.TESLA.maxAmmo);
                    RobotHelper.setArm(torso, HumanoidArm.LEFT, left);
                    RobotHelper.setArm(torso, HumanoidArm.RIGHT, right);
                    sp.setItemSlot(EquipmentSlot.CHEST, torso);
                    for (int i = 0; i < 3; i++) {
                        Zombie z = EntityType.ZOMBIE.create(l);
                        z.moveTo(a.getX() - 3 + i * 3 + 0.5, a.getY(), a.getZ() + 6.5 + i, 180F, 0F);
                        z.setNoAi(true);
                        z.setPersistenceRequired();
                        l.addFreshEntity(z);
                    }
                    stage = a;
                });
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                next();
            }
            case 233 -> {
                if (!after(40)) return;
                mc.player.setYRot(0F);
                mc.player.setXRot(8F);
                mc.options.keyAttack.setDown(true);
                next();
            }
            case 234 -> {
                if (!after(3)) return;
                shot("66_brazo_tesla");
                mc.options.keyAttack.setDown(false);
                next();
            }
            case 235 -> {
                if (!after(10)) return;
                server(sp -> {
                    int hurt = 0;
                    for (Entity e : sp.serverLevel().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(16)))
                        if (e instanceof Zombie z && z.getHealth() < z.getMaxHealth()) hurt++;
                    flag = hurt >= 2;
                    info = hurt + " zombis heridos";
                    for (Entity e : sp.serverLevel().getEntitiesOfClass(Zombie.class, sp.getBoundingBox().inflate(16))) e.discard();
                    sp.connection.teleport(stage.getX() + 0.5, stage.getY(), stage.getZ() + 13.5, 0F, 0F);
                });
                next();
            }
            case 236 -> {
                if (!after(20)) return;
                check("brazo Tesla (clic izquierdo de verdad): rayo en cadena", flag, info);
                mc.player.setYRot(0F);
                mc.player.setXRot(10F);
                mc.options.keyUse.setDown(true);
                next();
            }
            case 237 -> {
                if (!after(40)) return;
                shot("67_brazo_taladro");
                mc.options.keyUse.setDown(false);
                server(sp -> {
                    int air = 0;
                    for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy < 3; dy++) if (sp.serverLevel().getBlockState(stage.offset(dx, dy, 16)).isAir()) air++;
                    flag = air >= 6;
                    info = air + " bloques picados";
                });
                next();
            }
            case 238 -> {
                if (!after(10)) return;
                check("brazo taladro (clic derecho de verdad): pica la pared", flag, info);
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    ItemStack torso = RobotHelper.getTorso(sp);
                    ItemStack left = new ItemStack(ModItems.ROBOT_ARM_CRYO.get());
                    ItemStack right = new ItemStack(ModItems.ROBOT_ARM_SHIELD.get());
                    RobotHelper.setAmmo(left, RobotArmType.CRYO.maxAmmo);
                    RobotHelper.setAmmo(right, RobotArmType.SHIELD.maxAmmo);
                    RobotHelper.setArm(torso, HumanoidArm.LEFT, left);
                    RobotHelper.setArm(torso, HumanoidArm.RIGHT, right);
                    sp.setItemSlot(EquipmentSlot.CHEST, torso);
                    sp.connection.teleport(stage.getX() + 0.5, stage.getY(), stage.getZ() + 0.5, 0F, 0F);
                    Pig pig = EntityType.PIG.create(l);
                    pig.moveTo(stage.getX() + 0.5, stage.getY(), stage.getZ() + 5.5, 180F, 0F);
                    pig.setNoAi(true);
                    l.addFreshEntity(pig);
                    entityId = pig.getId();
                });
                next();
            }
            case 239 -> {
                if (!after(30)) return;
                mc.player.setYRot(0F);
                mc.player.setXRot(6F);
                mc.options.keyAttack.setDown(true);
                next();
            }
            case 240 -> {
                if (!after(20)) return;
                shot("68_brazo_criogenico");
                mc.options.keyAttack.setDown(false);
                server(sp -> {
                    Entity p = sp.serverLevel().getEntity(entityId);
                    flag = p instanceof Pig pig && pig.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
                    if (p != null) p.discard();
                });
                next();
            }
            case 241 -> {
                if (!after(10)) return;
                check("brazo criogenico (clic izquierdo de verdad): congela", flag, "");
                mc.options.keyUse.setDown(true);
                next();
            }
            case 242 -> {
                if (!after(20)) return;
                shot("69_brazo_escudo");
                mc.options.keyUse.setDown(false);
                check("brazo escudo (clic derecho de verdad): resistencia", mc.player.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE), "");
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    ItemStack torso = RobotHelper.getTorso(sp);
                    ItemStack left = new ItemStack(ModItems.ROBOT_ARM_GRAVITY.get());
                    RobotHelper.setAmmo(left, RobotArmType.GRAVITY.maxAmmo);
                    RobotHelper.setArm(torso, HumanoidArm.LEFT, left);
                    sp.setItemSlot(EquipmentSlot.CHEST, torso);
                    Pig pig = EntityType.PIG.create(l);
                    pig.moveTo(stage.getX() + 0.5, stage.getY(), stage.getZ() + 6.5, 180F, 0F);
                    pig.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 2000, 5));
                    l.addFreshEntity(pig);
                    entityId = pig.getId();
                });
                next();
            }
            case 243 -> {
                if (!after(20)) return;
                mc.player.setYRot(0F);
                mc.player.setXRot(8F);
                mc.options.keyAttack.setDown(true);
                next();
            }
            case 244 -> {
                if (!after(3)) return;
                mc.options.keyAttack.setDown(false);
                next();
            }
            case 245 -> {
                if (!after(25)) return;
                mc.player.setXRot(-15F);
                shot("70_brazo_gravitatorio");
                server(sp -> {
                    Entity p = sp.serverLevel().getEntity(entityId);
                    flag = p != null && p.getY() > stage.getY() + 0.5;
                    info = p == null ? "sin cerdo" : String.format("altura %.1f", p.getY() - stage.getY());
                });
                next();
            }
            case 246 -> {
                if (!after(10)) return;
                check("brazo gravitatorio (clic de verdad): levanta al cerdo", flag, info);
                mc.options.keyAttack.setDown(true);
                next();
            }
            case 247 -> {
                if (!after(3)) return;
                mc.options.keyAttack.setDown(false);
                next();
            }
            case 248 -> {
                if (!after(20)) return;
                server(sp -> {
                    Entity p = sp.serverLevel().getEntity(entityId);
                    if (p != null) p.discard();
                    // los 5 brazos nuevos vistos desde delante
                    ItemStack torso = new ItemStack(ModItems.ROBOT_TORSO_RED.get());
                    ItemStack left = new ItemStack(ModItems.ROBOT_ARM_TESLA.get()), right = new ItemStack(ModItems.ROBOT_ARM_DRILL.get());
                    RobotHelper.setArm(torso, HumanoidArm.LEFT, left);
                    RobotHelper.setArm(torso, HumanoidArm.RIGHT, right);
                    sp.setItemSlot(EquipmentSlot.CHEST, torso);
                });
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                mc.player.setXRot(10F);
                next();
            }
            case 249 -> {
                if (!after(20)) return;
                shot("71_brazos_tesla_y_taladro");
                server(sp -> {
                    ItemStack torso = RobotHelper.getTorso(sp);
                    RobotHelper.setArm(torso, HumanoidArm.LEFT, new ItemStack(ModItems.ROBOT_ARM_CRYO.get()));
                    RobotHelper.setArm(torso, HumanoidArm.RIGHT, new ItemStack(ModItems.ROBOT_ARM_SHIELD.get()));
                    sp.setItemSlot(EquipmentSlot.CHEST, torso);
                });
                next();
            }
            case 250 -> {
                if (!after(20)) return;
                shot("72_brazos_criogenico_y_escudo");
                server(sp -> {
                    ItemStack torso = RobotHelper.getTorso(sp);
                    RobotHelper.setArm(torso, HumanoidArm.LEFT, new ItemStack(ModItems.ROBOT_ARM_GRAVITY.get()));
                    RobotHelper.setArm(torso, HumanoidArm.RIGHT, ItemStack.EMPTY);
                    sp.setItemSlot(EquipmentSlot.CHEST, torso);
                });
                next();
            }
            case 251 -> {
                if (!after(20)) return;
                shot("73_brazo_gravitatorio_modelo");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                arm = 0;
                next();
            }
            // ---------------- las 30 criaturas nuevas de cerca (6 por foto)
            case 252 -> {
                if (!after(10)) return;
                if (arm >= NEW.size()) {
                    step = 254;
                    return;
                }
                List<String> part = NEW.subList(arm, Math.min(NEW.size(), arm + 5));
                final boolean first = arm == 0;
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    BlockPos z0 = base.offset(80, 40, -80);
                    if (first) {
                        for (int dx = -12; dx <= 12; dx++)
                            for (int dz = -10; dz <= 8; dz++) {
                                l.setBlock(z0.offset(dx, -1, dz), (dx * 3 + dz) % 5 == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                                for (int dy = 0; dy < 8; dy++) l.setBlock(z0.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                            }
                    }
                    for (Entity e : l.getAllEntities()) if (e instanceof Mob m && com.xpeak.snowsmc.animal.ModAnimals.SPECS.containsKey(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(m.getType()).getPath())
                            && net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(m.getType()).getNamespace().equals(SnowsMod.MODID)) m.discard();
                    for (int i = 0; i < part.size(); i++) {
                        Entity e = com.xpeak.snowsmc.animal.ModAnimals.type(part.get(i)).create(l);
                        if (!(e instanceof Mob m)) continue;
                        m.moveTo(z0.getX() - 5.2 + i * 2.6 + 0.5, z0.getY(), z0.getZ() + 0.5, 180F, 0F);
                        face(m, 180F);
                        m.setNoAi(true);
                        m.setPersistenceRequired();
                        m.setCustomName(Component.translatable(m.getType().getDescriptionId()));
                        m.setCustomNameVisible(true);
                        l.addFreshEntity(m);
                    }
                    if (sp.level() != l) sp.teleportTo(l, z0.getX() + 0.5, z0.getY() + 0.6, z0.getZ() - 5.0, 0F, 12F);
                    fly(sp);
                    sp.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    sp.connection.teleport(z0.getX() + 0.5, z0.getY() + 0.6, z0.getZ() - 5.0, 0F, 12F);
                });
                next();
            }
            case 253 -> {
                if (!after(50)) return;
                shot("74_criaturas_nuevas_" + (arm / 5 + 1));
                arm += 5;
                step = 252;
                waitStart = t;
            }
            case 254 -> {
                if (!after(10)) return;
                step = 300; // Snow's MC+ v3
                waitStart = t;
            }
            default -> {
            }
        }
    }

    private SnowsV2ClientTest() {}
}
