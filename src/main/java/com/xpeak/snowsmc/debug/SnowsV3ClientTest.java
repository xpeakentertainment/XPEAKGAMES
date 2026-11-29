package com.xpeak.snowsmc.debug;

import com.mojang.datafixers.util.Pair;
import com.xpeak.snowsmc.client.DynamicLights;
import com.xpeak.snowsmc.client.ThirstClient;
import com.xpeak.snowsmc.client.anim.AnimModels;
import com.xpeak.snowsmc.client.anim.AnimSetup;
import com.xpeak.snowsmc.client.scene.SceneController;
import com.xpeak.snowsmc.scene.SceneId;
import com.xpeak.snowsmc.scene.Scenes;
import com.xpeak.snowsmc.story.OuterEnd;
import com.xpeak.snowsmc.thirst.Thirst;
import com.xpeak.snowsmc.thirst.ThirstContent;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import javax.annotation.Nullable;
import java.util.function.Consumer;

import static com.xpeak.snowsmc.debug.ClientTest.*;

/** Prueba de Snow's MC+ v3 en el cliente (pasos 300 en adelante): sed, luz en la mano, animaciones y las 6 escenas. */
final class SnowsV3ClientTest {
    private static BlockPos stage, furnace, dark;
    private static volatile boolean flag;
    private static volatile String info = "";
    private static int sceneIdx;
    private static int waitScene;
    private static SceneId lastBefore;

    private static void tp(ServerPlayer sp, ServerLevel l, double x, double y, double z, float yaw, float pitch) {
        if (sp.level() != l) sp.teleportTo(l, x, y, z, yaw, pitch);
        else sp.connection.teleport(x, y, z, yaw, pitch);
    }

    private static void survival(ServerPlayer sp) {
        sp.setGameMode(GameType.SURVIVAL);
        sp.getAbilities().mayfly = true;
        sp.getAbilities().flying = false;
        sp.onUpdateAbilities();
        sp.setHealth(sp.getMaxHealth());
        sp.getFoodData().setFoodLevel(20);
    }

    private static void creative(ServerPlayer sp) {
        sp.setGameMode(GameType.CREATIVE);
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
    }

    /** Sitio con suelo y dos bloques de aire (busca bajando desde arriba). */
    @Nullable
    static BlockPos spot(ServerLevel l, BoundingBox box) {
        for (int y = Math.min(box.maxY(), l.getMaxBuildHeight() - 3); y > Math.max(box.minY(), l.getMinBuildHeight() + 1); y--)
            for (int x = box.minX(); x <= box.maxX(); x++)
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (l.getBlockState(p).isAir() && l.getBlockState(p.above()).isAir() && l.getBlockState(p.above(2)).isAir()
                            && l.getBlockState(p.below()).isSolid() && l.getFluidState(p.below()).isEmpty()) return p;
                }
        return null;
    }

    private static boolean teleportInto(ServerPlayer sp, ServerLevel l, Structure s, BlockPos from) {
        var reg = sp.server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Pair<BlockPos, ?> found = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(reg.wrapAsHolder(s)), from, 80, false);
        if (found == null) {
            info = "no encontrada";
            return false;
        }
        BlockPos pos = found.getFirst();
        StructureStart start = l.getChunk(pos.getX() >> 4, pos.getZ() >> 4).getStartForStructure(s);
        if (start == null || !start.isValid()) {
            info = "sin inicio";
            return false;
        }
        for (StructurePiece piece : start.getPieces()) {
            BoundingBox b = piece.getBoundingBox();
            if (b.getXSpan() * b.getZSpan() > 4000) b = BoundingBox.fromCorners(b.getCenter().offset(-20, -10, -20), b.getCenter().offset(20, 10, 20));
            for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++) for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) l.getChunk(cx, cz);
            BlockPos p = spot(l, b);
            if (p != null && Scenes.structureAt(l, p) != null) {
                creative(sp);
                tp(sp, l, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0F, 0F);
                info = p.toShortString();
                return true;
            }
        }
        info = "sin sitio libre dentro";
        return false;
    }

    private static final String[] SCENES = {"nether", "nether_fortress", "end", "outer_end", "ancient_city", "trial_chamber"};

    private static void setupScene(ServerPlayer sp, String id) {
        var reg = sp.server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        ServerLevel ow = sp.server.overworld(), nether = sp.server.getLevel(Level.NETHER);
        creative(sp);
        switch (id) {
            case "nether" -> {
                BlockPos p = null;
                for (int r = 0; r <= 96 && p == null; r += 16)
                    p = spot(nether, BoundingBox.fromCorners(new BlockPos(-r, 40, -r), new BlockPos(r, 100, r)));
                if (p == null) p = new BlockPos(0, 70, 0);
                tp(sp, nether, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0F, 10F);
                info = p.toShortString();
                flag = true;
            }
            case "nether_fortress" -> flag = teleportInto(sp, nether, reg.get(BuiltinStructures.FORTRESS), sp.blockPosition());
            case "end" -> {
                ServerLevel end = sp.server.getLevel(Level.END);
                int y = end.getHeight(Heightmap.Types.MOTION_BLOCKING, 40, 0);
                tp(sp, end, 40.5, Math.max(y, 50) + 1, 0.5, 90F, 10F);
                flag = true;
            }
            case "outer_end" -> {
                ServerLevel oe = OuterEnd.level(sp.server);
                OuterEnd.Data d = OuterEnd.data(oe);
                d.defeated = false;
                d.arenaBuilt = false;
                d.spawnIn = -1;
                d.setDirty();
                for (Entity e : oe.getAllEntities()) if (e instanceof com.xpeak.snowsmc.boss.VoidbornEntity) e.discard();
                OuterEnd.enter(sp);
                creative(sp);
                flag = true;
            }
            case "ancient_city" -> flag = teleportInto(sp, ow, reg.get(BuiltinStructures.ANCIENT_CITY), new BlockPos(0, -40, 0));
            default -> flag = teleportInto(sp, ow, reg.get(Scenes.TRIAL_CHAMBER), new BlockPos(0, -30, 0));
        }
    }

    static void run(Minecraft mc) {
        if (step >= 400) {
            SnowsV4ClientTest.run(mc);
            return;
        }
        switch (step) {
            // ---------------- sed
            case 300 -> {
                if (!after(10)) return;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    stage = base.offset(-60, 40, -60);
                    for (int dx = -8; dx <= 8; dx++)
                        for (int dz = -4; dz <= 12; dz++) {
                            l.setBlock(stage.offset(dx, -1, dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                            for (int dy = 0; dy < 6; dy++) l.setBlock(stage.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                    tp(sp, l, stage.getX() + 0.5, stage.getY(), stage.getZ() + 0.5, 0F, 10F);
                    survival(sp);
                    sp.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    sp.getInventory().clearContent();
                    sp.removeAllEffects();
                    Thirst.set(sp, 13, 0.0F);
                    l.setDayTime(6000);
                });
                next();
            }
            case 301 -> {
                if (!after(30)) return;
                check("barra de sed: el cliente sabe la sed (13)", ThirstClient.thirst == 13, "sed=" + ThirstClient.thirst);
                check("barra de sed: se dibuja encima del hambre", ThirstClient.drawn > 0, ThirstClient.drawn + " veces");
                shot("75_barra_de_sed");
                server(sp -> sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ThirstContent.PURIFIED_WATER.get())));
                next();
            }
            case 302 -> {
                if (!after(10)) return;
                mc.options.keyUse.setDown(true);
                next();
            }
            case 303 -> {
                if (!after(18)) return;
                shot("76_bebiendo_agua_purificada");
                next();
            }
            case 304 -> {
                if (!after(25)) return;
                mc.options.keyUse.setDown(false);
                check("beber agua purificada de verdad (clic derecho): 13 -> 19", ThirstClient.thirst == 19, "sed=" + ThirstClient.thirst);
                server(sp -> sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ThirstContent.ENERGY_DRINK.get())));
                next();
            }
            case 305 -> {
                if (!after(10)) return;
                mc.options.keyUse.setDown(true);
                next();
            }
            case 306 -> {
                if (!after(42)) return;
                mc.options.keyUse.setDown(false);
                check("bebida energetica: llena la sed y da velocidad", ThirstClient.thirst == 20 && mc.player.hasEffect(MobEffects.MOVEMENT_SPEED),
                        "sed=" + ThirstClient.thirst + " velocidad=" + mc.player.hasEffect(MobEffects.MOVEMENT_SPEED));
                server(sp -> {
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ThirstContent.PURIFIED_WATER.get()));
                    Thirst.set(sp, 10, 0.0F);
                });
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                next();
            }
            case 307 -> {
                if (!after(15)) return;
                mc.player.setXRot(0F);
                mc.options.keyUse.setDown(true);
                next();
            }
            case 308 -> {
                if (!after(16)) return;
                shot("77_bebiendo_tercera_persona");
                mc.options.keyUse.setDown(false);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                // horno con un frasco de agua
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    furnace = stage.offset(0, 0, 3);
                    l.setBlock(furnace, Blocks.FURNACE.defaultBlockState(), 3);
                    if (l.getBlockEntity(furnace) instanceof FurnaceBlockEntity f) {
                        f.setItem(0, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER));
                        f.setItem(1, new ItemStack(Items.COAL));
                        sp.openMenu(f);
                    }
                });
                next();
            }
            case 309 -> {
                if (!after(60)) return;
                shot("78_horno_purificando_agua");
                mc.player.closeContainer();
                next();
            }
            case 310 -> {
                if (!after(170)) return;
                server(sp -> {
                    flag = sp.serverLevel().getBlockEntity(furnace) instanceof FurnaceBlockEntity f && f.getItem(2).is(ThirstContent.PURIFIED_WATER.get());
                    sp.serverLevel().removeBlock(furnace, false);
                });
                next();
            }
            // ---------------- luz en la mano
            case 311 -> {
                if (!after(10)) return;
                check("en el horno el agua se purifica", flag, "");
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    dark = base.offset(-120, 30, -60);
                    for (int dx = -6; dx <= 6; dx++)
                        for (int dy = -1; dy <= 6; dy++)
                            for (int dz = -6; dz <= 6; dz++) {
                                boolean shell = Math.abs(dx) == 6 || Math.abs(dz) == 6 || dy == -1 || dy == 6;
                                l.setBlock(dark.offset(dx, dy, dz), shell ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                            }
                    for (int[] c : new int[][]{{-3, 4}, {3, 4}, {0, 5}}) l.setBlock(dark.offset(c[0], 0, c[1]), Blocks.CHEST.defaultBlockState(), 2);
                    tp(sp, l, dark.getX() + 0.5, dark.getY(), dark.getZ() - 2.5, 0F, 15F);
                    survival(sp);
                    sp.getInventory().clearContent();
                });
                next();
            }
            case 312 -> {
                if (!after(50)) return;
                int light = DynamicLights.blockLight(mc.player.blockPosition().above());
                check("sin antorcha, la cueva esta a oscuras", light == 0, "luz=" + light);
                shot("79_cueva_sin_antorcha");
                server(sp -> sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH)));
                next();
            }
            case 313 -> {
                if (!after(30)) return;
                int light = Math.max(DynamicLights.blockLight(mc.player.blockPosition().above()), DynamicLights.blockLight(mc.player.blockPosition()));
                check("con la antorcha en la mano, alumbras", light >= 12 && DynamicLights.active() >= 1, "luz=" + light + " fuentes=" + DynamicLights.active());
                int far = DynamicLights.blockLight(mc.player.blockPosition().offset(0, 1, 4));
                check("la luz llega a los alrededores", far >= 8, "a 4 bloques: " + far);
                shot("80_antorcha_en_la_mano");
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                next();
            }
            case 314 -> {
                if (!after(20)) return;
                shot("81_antorcha_en_la_mano_tercera_persona");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(sp -> {
                    sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    sp.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.LANTERN));
                });
                next();
            }
            case 315 -> {
                if (!after(25)) return;
                int light = Math.max(DynamicLights.blockLight(mc.player.blockPosition().above()), DynamicLights.blockLight(mc.player.blockPosition()));
                check("un farol en la otra mano tambien alumbra", light >= 13, "luz=" + light);
                shot("82_farol_en_la_otra_mano");
                server(sp -> sp.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY));
                next();
            }
            case 316 -> {
                if (!after(25)) return;
                int light = Math.max(DynamicLights.blockLight(mc.player.blockPosition().above()), DynamicLights.blockLight(mc.player.blockPosition()));
                check("al guardar la luz, vuelve la oscuridad", light == 0 && DynamicLights.active() == 0, "luz=" + light);
                next();
            }
            // ---------------- animaciones
            case 317 -> {
                if (!after(5)) return;
                check("animaciones nuevas en jugadores, monstruos y animales", AnimSetup.SWAPPED.size() >= 13, AnimSetup.SWAPPED.toString());
                Zombie z = EntityType.ZOMBIE.create(mc.level);
                var zr = mc.getEntityRenderDispatcher().getRenderer(z);
                boolean zOk = zr instanceof LivingEntityRenderer<?, ?> lr && lr.getModel() instanceof AnimModels.ZombieAnim<?> zm
                        && setupZombie(zm, z) != 0F;
                check("el zombi anda tambaleandose", zOk, "");
                Chicken c = EntityType.CHICKEN.create(mc.level);
                var cr = mc.getEntityRenderDispatcher().getRenderer(c);
                check("las gallinas tienen animacion nueva", cr instanceof LivingEntityRenderer<?, ?> lr2 && lr2.getModel() instanceof AnimModels.ChickenAnim<?>, "");
                boolean players = true;
                for (var r : mc.getEntityRenderDispatcher().getSkinMap().values())
                    if (!(r instanceof LivingEntityRenderer<?, ?> plr && plr.getModel() instanceof AnimModels.PlayerAnim)) players = false;
                check("el jugador tiene animaciones nuevas", players, "");
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    BlockPos z0 = base.offset(80, 40, -80);
                    stage = z0;
                    for (Entity e : l.getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(z0).inflate(30), e -> !(e instanceof ServerPlayer)))
                        e.discard();
                    for (int dx = -12; dx <= 12; dx++)
                        for (int dz = -10; dz <= 8; dz++) for (int dy = 0; dy < 8; dy++) l.setBlock(z0.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                    EntityType<?>[] types = {EntityType.COW, EntityType.COW, EntityType.PIG, EntityType.CHICKEN, EntityType.CHICKEN, EntityType.CHICKEN,
                            EntityType.VILLAGER, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.CREEPER, EntityType.PIG, EntityType.WANDERING_TRADER};
                    for (int i = 0; i < types.length; i++) {
                        Entity e = types[i].create(l);
                        if (!(e instanceof Mob m)) continue;
                        m.moveTo(z0.getX() - 7.5 + (i % 6) * 3, z0.getY(), z0.getZ() + (i / 6) * 4 - 1.5, 180F, 0F);
                        m.setItemSlot(EquipmentSlot.HEAD, m instanceof Zombie || m instanceof net.minecraft.world.entity.monster.Skeleton
                                ? new ItemStack(Items.LEATHER_HELMET) : ItemStack.EMPTY);
                        m.setPersistenceRequired();
                        l.addFreshEntity(m);
                    }
                    creative(sp);
                    tp(sp, l, z0.getX() + 0.5, z0.getY() + 3, z0.getZ() - 9.5, 0F, 18F);
                    l.setDayTime(6000);
                });
                next();
            }
            case 318 -> {
                if (!after(90)) return;
                shot("83_animaciones_granja");
                next();
            }
            case 319 -> {
                if (!after(70)) return;
                shot("84_animaciones_granja_2");
                server(sp -> {
                    for (Entity e : sp.serverLevel().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(stage).inflate(30))) e.discard();
                    survival(sp);
                    tp(sp, sp.serverLevel(), stage.getX() + 0.5, stage.getY(), stage.getZ() - 8.5, 90F, 0F);
                });
                next();
            }
            case 320 -> {
                if (!after(20)) return;
                mc.player.setYRot(90F);
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                mc.options.keyUp.setDown(true);
                mc.options.keySprint.setDown(true);
                next();
            }
            case 321 -> {
                if (!after(12)) return;
                shot("85_correr_inclinado");
                boolean lean = false;
                for (var r : mc.getEntityRenderDispatcher().getSkinMap().values())
                    if (r instanceof LivingEntityRenderer<?, ?> plr && plr.getModel() instanceof AnimModels.PlayerAnim pa && pa.body.z < -1.0F) lean = true;
                check("al correr el jugador se inclina hacia delante", lean || !mc.player.isSprinting(), "corriendo=" + mc.player.isSprinting());
                mc.options.keyJump.setDown(true);
                next();
            }
            case 322 -> {
                if (!after(4)) return;
                shot("86_saltar");
                mc.options.keyJump.setDown(false);
                mc.options.keyUp.setDown(false);
                mc.options.keySprint.setDown(false);
                next();
            }
            case 323 -> {
                if (!after(20)) return;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(sp -> {
                    for (Entity e : sp.serverLevel().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(stage).inflate(30))) e.discard();
                    Scenes.testEnabled = true;
                    Scenes.reset(sp);
                });
                sceneIdx = 0;
                step = 330;
                waitStart = t;
            }
            // ---------------- escenas
            case 330 -> {
                if (!after(10)) return;
                if (sceneIdx >= SCENES.length) {
                    step = 350;
                    return;
                }
                String id = SCENES[sceneIdx];
                flag = false;
                info = "";
                server(sp -> setupScene(sp, id));
                waitScene = 0;
                next();
            }
            case 331 -> {
                waitScene++;
                if (SceneController.active != null) {
                    check("escena " + SCENES[sceneIdx] + ": empieza sola la primera vez", SceneController.active.scene.id.equals(SCENES[sceneIdx])
                            && mc.getCameraEntity() != mc.player && mc.options.hideGui, info + " camino=" + SceneController.active.pathPoints()
                            + (SceneController.active.isPanOnly() ? " (panoramica)" : ""));
                    next();
                } else if (waitScene > 520) {
                    check("escena " + SCENES[sceneIdx] + ": empieza sola la primera vez", false, "no empezo (" + info + ", preparado=" + flag + ")");
                    sceneIdx++;
                    step = 330;
                    waitStart = t;
                }
            }
            case 332 -> {
                if (!after(48)) return;
                shot("87_escena_" + SCENES[sceneIdx] + "_1");
                next();
            }
            case 333 -> {
                if (!after(SCENES[sceneIdx].equals("outer_end") ? 150 : 80)) return;
                shot("87_escena_" + SCENES[sceneIdx] + "_2");
                if (SceneController.active != null) SceneController.active.onClose();
                next();
            }
            case 334 -> {
                if (!after(12)) return;
                String id = SCENES[sceneIdx];
                server(sp -> flag = Scenes.seen(sp, SceneId.valueOf(id.toUpperCase())) && !Scenes.isWatching(sp));
                next();
            }
            case 335 -> {
                if (!after(4)) return;
                check("escena " + SCENES[sceneIdx] + ": al saltarla vuelve todo a la normalidad", SceneController.active == null && mc.getCameraEntity() == mc.player
                        && !mc.options.hideGui && flag, "camara=" + (mc.getCameraEntity() == mc.player) + " gui=" + !mc.options.hideGui + " vista=" + flag);
                sceneIdx++;
                step = 330;
                waitStart = t;
            }
            // ---------------- solo la primera vez
            case 350 -> {
                if (!after(10)) return;
                lastBefore = SceneController.lastStarted;
                server(sp -> {
                    tp(sp, sp.server.overworld(), base.getX() + 0.5, base.getY() + 60, base.getZ() + 0.5, 0F, 0F);
                    setupScene(sp, "nether");
                });
                next();
            }
            case 351 -> {
                if (!after(200)) return;
                check("las escenas no se repiten (vuelta al Nether)", SceneController.active == null && SceneController.lastStarted == lastBefore,
                        "ultima=" + SceneController.lastStarted);
                server(sp -> {
                    Scenes.testEnabled = false;
                    tp(sp, sp.server.overworld(), base.getX() + 0.5, base.getY() + 60, base.getZ() + 0.5, 0F, 0F);
                });
                next();
            }
            case 352 -> {
                if (!after(30)) return;
                step = 400; // SnowMCPlus v4
                waitStart = t;
            }
            default -> {
            }
        }
    }

    private static float setupZombie(AnimModels.ZombieAnim<?> m, Zombie z) {
        @SuppressWarnings("unchecked")
        AnimModels.ZombieAnim<Zombie> zm = (AnimModels.ZombieAnim<Zombie>) m;
        zm.setupAnim(z, 1.2F, 1.0F, 10F, 0F, 0F);
        return zm.body.zRot;
    }

    private SnowsV3ClientTest() {}
}
