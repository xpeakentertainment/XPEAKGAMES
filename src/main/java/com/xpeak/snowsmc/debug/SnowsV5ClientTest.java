package com.xpeak.snowsmc.debug;

import com.xpeak.snowsmc.animal.ModAnimals;
import com.xpeak.snowsmc.aqua.*;
import com.xpeak.snowsmc.boss.ModBosses;
import com.xpeak.snowsmc.boss.SnowBoss;
import com.xpeak.snowsmc.client.DialogueScreen;
import com.xpeak.snowsmc.client.scene.SceneController;
import com.xpeak.snowsmc.scene.Scenes;
import com.xpeak.snowsmc.sky.SkyContent;
import com.xpeak.snowsmc.story.KeeperAltarBlock;
import com.xpeak.snowsmc.story.VaultBrazierBlock;
import com.xpeak.snowsmc.story.VaultContent;
import com.xpeak.snowsmc.world.Builder;
import com.xpeak.snowsmc.world.StructureBuilds;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.xpeak.snowsmc.debug.ClientTest.*;

/** Prueba de SnowMCPlus v5 en el cliente (pasos 500 en adelante): capturas de todo lo nuevo y un viaje de verdad a Aquaria. */
final class SnowsV5ClientTest {
    private static BlockPos zoo, stairTop, shrine, vaultSeal, vaultIn, roomLook, grottoPortal, pocketAt, tunnelAt;
    private static Vec3 tunnelLook;
    private static final List<BlockPos> braziers = new ArrayList<>();
    private static final Map<String, BlockPos> zones = new HashMap<>();
    private static final List<Integer> spawned = new ArrayList<>();
    private static volatile boolean flag;
    private static volatile double dval;
    private static int wait;

    private static void tp(ServerPlayer sp, ServerLevel l, double x, double y, double z, float yaw, float pitch) {
        if (sp.level() != l) sp.teleportTo(l, x, y, z, yaw, pitch);
        else sp.connection.teleport(x, y, z, yaw, pitch);
    }

    private static void creative(ServerPlayer sp) {
        sp.setGameMode(GameType.CREATIVE);
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
    }

    private static void survival(ServerPlayer sp) {
        sp.setGameMode(GameType.SURVIVAL);
        sp.getAbilities().flying = false;
        sp.onUpdateAbilities();
        sp.setHealth(sp.getMaxHealth());
        sp.getFoodData().setFoodLevel(20);
    }

    private static void diver(ServerPlayer sp) {
        sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 600, 0, false, false));
        sp.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 20 * 600, 0, false, false));
    }

    private static Mob mob(ServerLevel l, EntityType<?> type, BlockPos at, float yaw) {
        if (type == null || !(type.create(l) instanceof Mob m)) return null;
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
        m.setYHeadRot(yaw);
        m.yBodyRot = yaw;
        m.setNoAi(true);
        m.setPersistenceRequired();
        l.addFreshEntity(m);
        spawned.add(m.getId());
        return m;
    }

    private static void clearSpawned(ServerPlayer sp) {
        for (ServerLevel l : sp.server.getAllLevels())
            for (int id : spawned) {
                Entity e = l.getEntity(id);
                if (e != null) e.discard();
            }
        spawned.clear();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity> T nearest(Minecraft mc, Class<T> c, double r) {
        T best = null;
        double bd = Double.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!c.isInstance(e) || !e.isAlive()) continue;
            double d = e.distanceToSqr(mc.player);
            if (d < bd && d < r * r) {
                bd = d;
                best = (T) e;
            }
        }
        return best;
    }

    private static void lookAt(ServerPlayer sp, ServerLevel l, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        float yaw = (float) (Math.toDegrees(Math.atan2(-d.x, d.z)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
        tp(sp, l, from.x, from.y, from.z, yaw, pitch);
    }

    private static void load(ServerLevel l, BlockPos c, int r) {
        for (int x = (c.getX() - r) >> 4; x <= (c.getX() + r) >> 4; x++) for (int z = (c.getZ() - r) >> 4; z <= (c.getZ() + r) >> 4; z++) l.getChunk(x, z);
    }

    static void run(Minecraft mc) {
        switch (step) {
            // ---------------- zoo: aranas con cabeza y mobs nuevos
            case 500 -> {
                if (!after(20)) return;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    Scenes.testEnabled = false;
                    Scenes.v4Enabled = false;
                    l.setDayTime(6000);
                    l.setWeatherParameters(12000, 0, false, false);
                    zoo = base.offset(-60, 40, 140);
                    for (int dx = -14; dx <= 40; dx++)
                        for (int dz = -12; dz <= 24; dz++) {
                            l.setBlock(zoo.offset(dx, -1, dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                            for (int dy = 0; dy < 9; dy++) l.setBlock(zoo.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                    // piscina de cristal
                    for (int x = 19; x <= 34; x++)
                        for (int z = 3; z <= 14; z++)
                            for (int y = -1; y <= 6; y++) {
                                boolean wall = x == 19 || x == 34 || z == 3 || z == 14 || y == -1;
                                l.setBlock(zoo.offset(x, y, z), wall ? Blocks.GLASS.defaultBlockState() : y == 6 ? Blocks.AIR.defaultBlockState()
                                        : Blocks.WATER.defaultBlockState(), 2);
                            }
                    creative(sp);
                    sp.getInventory().clearContent();
                    for (EquipmentSlot s : EquipmentSlot.values()) sp.setItemSlot(s, ItemStack.EMPTY);
                    mob(l, EntityType.SPIDER, zoo.offset(-8, 0, 4), 150F);
                    mob(l, EntityType.CAVE_SPIDER, zoo.offset(-5, 0, 6), 200F);
                    mob(l, EntityType.SPIDER, zoo.offset(-11, 0, 7), 170F);
                    String[] land = {"soul_moth", "basalt_brute", "cinder_imp", "chorus_hopper", "ender_stalker", "void_ray"};
                    for (int i = 0; i < land.length; i++) mob(l, ModAnimals.type(land[i]), zoo.offset(-1 + i * 3, i == 0 || i == 5 ? 2 : 0, 16), 180F);
                    String[] sea = {"shark", "jellyfish", "manta_ray", "seahorse", "octopus", "anglerfish", "electric_eel", "abyssal_jelly"};
                    for (int i = 0; i < sea.length; i++) mob(l, ModAnimals.type(sea[i]), zoo.offset(22 + (i % 4) * 3, 1 + (i / 4) * 2, 7 + (i % 2) * 3), 180F);
                    lookAt(sp, l, Vec3.atCenterOf(zoo.offset(-8, 2, -1)), Vec3.atCenterOf(zoo.offset(-8, 0, 5)));
                });
                next();
            }
            case 501 -> {
                if (!after(100)) return;
                Spider s = nearest(mc, Spider.class, 30);
                String det = "sin arana";
                boolean ok = false;
                if (s != null && mc.getEntityRenderDispatcher().getRenderer(s) instanceof LivingEntityRenderer<?, ?> lr && lr.getModel() instanceof SpiderModel<?> m) {
                    ModelPart head = m.root().getChild("head");
                    double dy = Math.abs(head.y - head.getInitialPose().y), dz = Math.abs(head.z - head.getInitialPose().z);
                    ok = dy < 3 && dz < 3 && Math.abs(head.zRot) < 1.0F;
                    det = String.format("cabeza desplazada y=%.2f z=%.2f giro=%.2f", dy, dz, head.zRot);
                }
                check("las aranas tienen la cabeza en su sitio (animacion arreglada)", ok, det);
                shot("150_aranas_con_cabeza");
                server(sp -> lookAt(sp, sp.server.overworld(), Vec3.atCenterOf(zoo.offset(6, 3, 8)), Vec3.atCenterOf(zoo.offset(6, 1, 16))));
                next();
            }
            case 502 -> {
                if (!after(40)) return;
                shot("151_mobs_nuevos_nether_end");
                server(sp -> {
                    diver(sp);
                    lookAt(sp, sp.server.overworld(), new Vec3(zoo.getX() + 21.5, zoo.getY() + 3.0, zoo.getZ() + 4.6), Vec3.atCenterOf(zoo.offset(28, 2, 9)));
                });
                next();
            }
            case 503 -> {
                if (!after(40)) return;
                shot("152_mobs_nuevos_del_mar");
                // ---- la Sky Stairway arreglada
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    sp.removeAllEffects();
                    int x = 17640, z = 3000;
                    for (int cx = (x - 20) >> 4; cx <= (x + 20) >> 4; cx++) for (int cz = (z - 20) >> 4; cz <= (z + 20) >> 4; cz++) l.getChunk(cx, cz);
                    int y = l.getHeight(Heightmap.Types.WORLD_SURFACE, x + 26, z) + 1;
                    BlockPos o = new BlockPos(x, y, z);
                    StructureBuilds.build("sky_stairway", new Builder(l, StructureBuilds.box("sky_stairway", o), o, 0, RandomSource.create(9)));
                    BlockPos hp = null;
                    for (BlockPos p : BlockPos.betweenClosed(x - 6, 292, z - 6, x + 6, 306, z + 6))
                        if (l.getBlockState(p).is(Blocks.QUARTZ_STAIRS) && (hp == null || p.getY() > hp.getY())) hp = p.immutable();
                    stairTop = hp;
                    if (hp != null) lookAt(sp, l, new Vec3(x + 0.5 + (hp.getX() - x) * 2.2, 310.5, z + 0.5 + (hp.getZ() - z) * 2.2),
                            Vec3.atCenterOf(hp.below(2)));
                });
                next();
            }
            case 504 -> {
                if (!after(120)) return;
                shot("153_escalera_sale_a_la_plataforma");
                server(sp -> {
                    if (stairTop == null) return;
                    ServerLevel l = sp.server.overworld();
                    lookAt(sp, l, Vec3.atCenterOf(stairTop.below(4)).add(0, 1.1, 0), new Vec3(17640.5, 309, 3000.5));
                });
                next();
            }
            case 505 -> {
                if (!after(40)) return;
                shot("154_subiendo_el_ultimo_tramo");
                // ---- las nubes se atraviesan en el mundo normal
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    BlockPos c = zoo.offset(-10, 10, -8);
                    for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) l.setBlock(c.offset(dx, 0, dz), SkyContent.CLOUD.get().defaultBlockState(), 3);
                    survival(sp);
                    tp(sp, l, c.getX() + 0.5, c.getY() + 1.05, c.getZ() + 0.5, 0F, 30F);
                    dval = c.getY();
                });
                next();
            }
            case 506 -> {
                if (!after(40)) return;
                check("en el mundo normal atraviesas las nubes", mc.player.getY() < dval - 0.5, String.format("y=%.2f nube=%.0f", mc.player.getY(), dval));
                // ---- Boveda del Guardian (la generada en el mundo)
                flag = false;
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    creative(sp);
                    BlockPos found = l.findNearestMapStructure(VaultContent.VAULTS, base, 100, false);
                    if (found == null) return;
                    var reg = sp.server.registryAccess().registryOrThrow(Registries.STRUCTURE);
                    Structure s = reg.get(Scenes.KEEPER_VAULT);
                    StructureStart st = l.getChunk(found.getX() >> 4, found.getZ() >> 4).getStartForStructure(s);
                    if (st == null || !st.isValid()) return;
                    BoundingBox box = st.getBoundingBox();
                    for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) l.getChunk(cx, cz);
                    braziers.clear();
                    List<BlockPos> seals = new ArrayList<>();
                    BlockPos altar = null;
                    for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                        BlockState x = l.getBlockState(q);
                        if (x.getBlock() instanceof VaultBrazierBlock) braziers.add(q.immutable());
                        else if (x.is(VaultContent.VAULT_SEAL.get())) seals.add(q.immutable());
                        else if (x.getBlock() instanceof KeeperAltarBlock) altar = q.immutable();
                    }
                    if (seals.isEmpty() || altar == null) return;
                    int sx = 0, sz = 0, sy = Integer.MAX_VALUE;
                    for (BlockPos q : seals) {
                        sx += q.getX();
                        sz += q.getZ();
                        sy = Math.min(sy, q.getY());
                    }
                    vaultSeal = new BlockPos(sx / seals.size(), sy, sz / seals.size());
                    int ox = Integer.signum(vaultSeal.getX() - altar.getX()), oz = Integer.signum(vaultSeal.getZ() - altar.getZ());
                    if (Math.abs(vaultSeal.getX() - altar.getX()) < 3) ox = 0;
                    if (Math.abs(vaultSeal.getZ() - altar.getZ()) < 3) oz = 0;
                    vaultIn = vaultSeal.offset(ox * 4, 0, oz * 4);
                    Scenes.testEnabled = true;
                    Scenes.v4Enabled = true;
                    lookAt(sp, l, Vec3.atBottomCenterOf(vaultIn).add(0, 0.1, 0), Vec3.atCenterOf(vaultSeal.above()));
                    flag = true;
                });
                wait = 0;
                next();
            }
            case 507 -> {
                wait++;
                if (SceneController.active != null) {
                    check("escena de la Boveda del Guardian la primera vez", SceneController.active.scene.id.equals("keeper_vault"),
                            SceneController.active.scene.id);
                    next();
                } else if (wait > 360) {
                    check("escena de la Boveda del Guardian la primera vez", false, "no empezo (boveda encontrada=" + flag + ")");
                    step = 509;
                    waitStart = t;
                }
            }
            case 508 -> {
                if (!after(70)) return;
                shot("155_escena_boveda_del_guardian");
                if (SceneController.active != null) SceneController.active.onClose();
                next();
            }
            case 509 -> {
                if (!after(20)) return;
                server(sp -> {
                    Scenes.testEnabled = false;
                    Scenes.v4Enabled = false;
                    if (braziers.size() < 4) return;
                    ServerLevel l = sp.server.overworld();
                    for (int i = 0; i < 3; i++) VaultBrazierBlock.light(l, braziers.get(i), sp);
                    BlockPos b = braziers.get(0);
                    lookAt(sp, l, Vec3.atCenterOf(b).add(2.5, 1.2, 2.5), Vec3.atCenterOf(b));
                });
                next();
            }
            case 510 -> {
                if (!after(40)) return;
                shot("156_boveda_brasero_encendido");
                server(sp -> {
                    if (braziers.size() < 4 || vaultIn == null) return;
                    ServerLevel l = sp.server.overworld();
                    VaultBrazierBlock.light(l, braziers.get(3), sp);
                    lookAt(sp, l, Vec3.atBottomCenterOf(vaultIn).add(0, 1.6, 0), Vec3.atCenterOf(vaultSeal.above(2)).add(
                            (vaultSeal.getX() - vaultIn.getX()) * 2.0, 0, (vaultSeal.getZ() - vaultIn.getZ()) * 2.0));
                });
                next();
            }
            case 511 -> {
                if (!after(50)) return;
                SnowBoss b = nearest(mc, SnowBoss.class, 30);
                check("al encender los 4 braseros despierta el Guardian de la Llave", b != null && b.getType() == ModBosses.type("key_keeper"),
                        b == null ? "no hay jefe" : b.getType().toString());
                shot("157_guardian_de_la_llave");
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    for (SnowBoss k : l.getEntitiesOfClass(SnowBoss.class, sp.getBoundingBox().inflate(40))) k.discard();
                });
                next();
            }
            // ---------------- Santuario Hundido y viaje a Aquaria
            case 512 -> {
                if (!after(20)) return;
                flag = false;
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    TagKey<Structure> tag = TagKey.create(Registries.STRUCTURE, new ResourceLocation("snowsmc", "sunken_shrines"));
                    BlockPos found = l.findNearestMapStructure(tag, base, 100, false);
                    if (found == null) return;
                    load(l, found, 16);
                    BlockPos best = null;
                    int n = 0, sx = 0, sy = 0, sz = 0;
                    for (BlockPos q : BlockPos.betweenClosed(found.getX() - 12, -40, found.getZ() - 12, found.getX() + 12, 90, found.getZ() + 12))
                        if (l.getBlockState(q).is(AquaContent.AQUA_PORTAL.get())) {
                            n++;
                            sx += q.getX();
                            sy += q.getY();
                            sz += q.getZ();
                        }
                    if (n == 0) return;
                    shrine = new BlockPos(sx / n, sy / n, sz / n);
                    creative(sp);
                    diver(sp);
                    lookAt(sp, l, Vec3.atCenterOf(shrine.offset(0, 8, 6)), Vec3.atCenterOf(shrine));
                    flag = true;
                });
                next();
            }
            case 513 -> {
                if (!after(100)) return;
                check("hay un Santuario Hundido en el mar con su portal", flag && shrine != null, shrine == null ? "no" : shrine.toShortString());
                shot("158_santuario_hundido");
                if (shrine == null) {
                    step = 530;
                    return;
                }
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    survival(sp);
                    diver(sp);
                    Scenes.testEnabled = true;
                    Scenes.v4Enabled = true;
                    tp(sp, l, shrine.getX() + 0.5, shrine.getY() + 2.2, shrine.getZ() + 0.5, 0F, 90F);
                });
                wait = 0;
                next();
            }
            case 514 -> {
                wait++;
                boolean there = mc.level.dimension() == AquaRealm.LEVEL;
                if (there || wait > 400) {
                    check("el portal del Santuario Hundido te lleva a Aquaria", there, "dimension " + mc.level.dimension().location());
                    if (!there) {
                        step = 530;
                        return;
                    }
                    next();
                }
            }
            case 515 -> {
                if (SceneController.active == null && !after(200)) return;
                if (SceneController.active != null) {
                    if (!after(80)) return;
                    check("escena de Aquaria al llegar", SceneController.active.scene.id.equals("aquaria"), SceneController.active.scene.id);
                    shot("159_escena_aquaria");
                    SceneController.active.onClose();
                } else check("escena de Aquaria al llegar", false, "no empezo");
                next();
            }
            case 516 -> {
                if (!after(40)) return;
                boolean dry = !mc.player.isInWater();
                boolean portal = false;
                BlockPos me = mc.player.blockPosition();
                for (BlockPos q : BlockPos.betweenClosed(me.offset(-6, -3, -6), me.offset(6, 1, 6)))
                    if (mc.level.getBlockState(q).is(AquaContent.AQUA_RETURN_PORTAL.get())) portal = true;
                check("llegas a una gruta seca con el portal de vuelta", dry && portal, "seco=" + dry + " portal=" + portal);
                shot("160_gruta_de_llegada");
                server(sp -> {
                    Scenes.testEnabled = false;
                    Scenes.v4Enabled = false;
                    ServerLevel l = (ServerLevel) sp.level();
                    creative(sp);
                    diver(sp);
                    BlockPos at = sp.blockPosition();
                    List<BlockPos> memb = new ArrayList<>();
                    for (BlockPos q : BlockPos.betweenClosed(at.offset(-9, -2, -9), at.offset(9, 4, 9))) {
                        if (l.getBlockState(q).is(AquaContent.BUBBLE_MEMBRANE.get())) memb.add(q.immutable());
                        if (l.getBlockState(q).is(AquaContent.AQUA_RETURN_PORTAL.get()) && grottoPortal == null) grottoPortal = q.immutable().offset(1, 0, 1);
                    }
                    if (memb.isEmpty()) return;
                    int mx = 0, my = 0, mz = 0;
                    for (BlockPos q : memb) {
                        mx += q.getX();
                        my += q.getY();
                        mz += q.getZ();
                    }
                    Vec3 door = new Vec3(mx / (double) memb.size() + 0.5, my / (double) memb.size() + 0.5, mz / (double) memb.size() + 0.5);
                    Vec3 out = door.subtract(Vec3.atCenterOf(at)).multiply(1, 0, 1).normalize();
                    lookAt(sp, l, door.add(out.scale(5)), door.add(out.scale(30)));
                });
                next();
            }
            case 517 -> {
                if (!after(80)) return;
                shot("161_saliendo_de_la_gruta");
                // ---- las zonas de alrededor
                server(sp -> {
                    ServerLevel l = (ServerLevel) sp.level();
                    long seed = l.getSeed();
                    int cx = AquaGeometry.cellOf(sp.getBlockX()), cz = AquaGeometry.cellOf(sp.getBlockZ());
                    zones.clear();
                    for (int r = 0; r <= 4 && zones.size() < 5; r++)
                        for (int i = -r; i <= r; i++)
                            for (int j = -r; j <= r; j++) {
                                if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                                BlockPos z = AquaGeometry.zoneCenter(seed, cx + i, cz + j);
                                zones.putIfAbsent(AquaGeometry.zoneKind(z), z);
                            }
                    BlockPos v = zones.get("village");
                    if (v == null) return;
                    load(l, v, 40);
                    lookAt(sp, l, Vec3.atCenterOf(v.offset(10, 2, 11)), Vec3.atCenterOf(v.offset(0, 3, 0)));
                });
                next();
            }
            case 518 -> {
                if (!after(140)) return;
                boolean dry = !mc.player.isInWater() && !mc.player.isEyeInFluid(FluidTags.WATER);
                int acu = 0;
                for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Acualdeano && e.distanceTo(mc.player) < 40) acu++;
                check("dentro de la aldea burbuja no hay agua y viven acualdeanos", zones.containsKey("village") && dry && acu >= 3, "seco=" + dry + ", " + acu + " acualdeanos");
                shot("162_aldea_burbuja_por_dentro");
                server(sp -> {
                    BlockPos v = zones.get("village");
                    if (v != null) lookAt(sp, (ServerLevel) sp.level(), Vec3.atCenterOf(v.offset(38, 16, 6)), Vec3.atCenterOf(v.offset(0, 8, 0)));
                });
                next();
            }
            case 519 -> {
                if (!after(80)) return;
                shot("163_aldea_burbuja_por_fuera");
                server(sp -> {
                    BlockPos v = zones.get("village");
                    if (v == null) return;
                    ServerLevel l = (ServerLevel) sp.level();
                    Acualdeano a = l.getEntitiesOfClass(Acualdeano.class, new net.minecraft.world.phys.AABB(v).inflate(30)).stream().findFirst().orElse(null);
                    if (a == null) return;
                    a.setNoAi(true);
                    Vec3 from = a.position().add(a.getLookAngle().multiply(1, 0, 1).normalize().scale(2.6));
                    tp(sp, l, from.x, a.getY(), from.z, 0F, 0F);
                    sp.getAbilities().flying = false;
                    sp.onUpdateAbilities();
                });
                next();
            }
            case 520 -> {
                if (!after(40)) return;
                Acualdeano a = nearest(mc, Acualdeano.class, 8);
                if (a != null) {
                    look(a.getEyePosition());
                    mc.gameMode.interact(mc.player, a, InteractionHand.MAIN_HAND);
                }
                next();
            }
            case 521 -> {
                if (!after(70)) return;
                boolean open = mc.screen instanceof DialogueScreen;
                check("acualdeano: dialogo antes de comerciar", open && DialogueScreen.lastNpc.equals("acualdeano"), DialogueScreen.lastNpc + " | " + DialogueScreen.lastText);
                shot("164_dialogo_acualdeano");
                if (DialogueScreen.current != null) {
                    check("acualdeano: los botones no pisan el retrato", DialogueScreen.lastButtonsLeft >= DialogueScreen.lastPortraitRight + 4, "");
                    DialogueScreen.current.testPick(0);
                }
                next();
            }
            case 522 -> {
                if (!after(50)) return;
                check("acualdeano: despues se abren sus tratos", mc.screen instanceof MerchantScreen, mc.screen == null ? "-" : mc.screen.getClass().getSimpleName());
                shot("165_tratos_acualdeano");
                if (mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
                if (mc.screen != null) mc.screen.onClose();
                CoralGolem g = nearest(mc, CoralGolem.class, 40);
                if (g != null) look(g.getEyePosition().add(0, -0.6, 0));
                next();
            }
            case 523 -> {
                if (!after(20)) return;
                check("la aldea tiene su Golem de coral", nearest(mc, CoralGolem.class, 40) != null, "");
                shot("166_golem_de_coral");
                server(sp -> {
                    creative(sp);
                    diver(sp);
                    BlockPos p = zones.get("palace");
                    if (p == null) return;
                    load((ServerLevel) sp.level(), p, 24);
                    lookAt(sp, (ServerLevel) sp.level(), Vec3.atCenterOf(p.offset(22, 12, 22)), Vec3.atCenterOf(p.offset(0, 8, 0)));
                });
                next();
            }
            case 524 -> {
                if (!after(140)) return;
                if (zones.containsKey("palace")) shot("167_palacio_de_coral");
                server(sp -> {
                    BlockPos p = zones.get("temple");
                    if (p == null) return;
                    load((ServerLevel) sp.level(), p, 24);
                    lookAt(sp, (ServerLevel) sp.level(), Vec3.atCenterOf(p.offset(4, 12, -26)), Vec3.atCenterOf(p.offset(0, 6, 0)));
                });
                next();
            }
            case 525 -> {
                if (!after(140)) return;
                if (zones.containsKey("temple")) shot("168_templo_sumergido");
                server(sp -> {
                    BlockPos p = zones.get("kraken_lair");
                    if (p == null) return;
                    load((ServerLevel) sp.level(), p, 30);
                    lookAt(sp, (ServerLevel) sp.level(), Vec3.atCenterOf(p.offset(2, 9, 21)), Vec3.atCenterOf(p.offset(0, 2, 0)));
                });
                next();
            }
            case 526 -> {
                if (!after(140)) return;
                if (zones.containsKey("kraken_lair")) {
                    SnowBoss k = nearest(mc, SnowBoss.class, 50);
                    check("en la guarida esta el Kraken", k != null && k.getType() == ModBosses.type("kraken"), k == null ? "no" : k.getType().toString());
                    shot("169_guarida_del_kraken");
                }
                server(sp -> {
                    BlockPos p = zones.get("reef_garden");
                    if (p == null) return;
                    load((ServerLevel) sp.level(), p, 30);
                    lookAt(sp, (ServerLevel) sp.level(), Vec3.atCenterOf(p.offset(20, 9, 20)), Vec3.atCenterOf(p.offset(0, 3, 0)));
                });
                next();
            }
            case 527 -> {
                if (!after(140)) return;
                if (zones.containsKey("reef_garden")) shot("170_jardin_de_arrecife");
                // ---- tunel y bolsa de aire
                server(sp -> {
                    ServerLevel l = (ServerLevel) sp.level();
                    long seed = l.getSeed();
                    BlockPos v = zones.getOrDefault("village", AquaGeometry.nearestZone(seed, sp.getBlockX(), sp.getBlockZ()));
                    int cx = AquaGeometry.cellOf(v.getX()), cz = AquaGeometry.cellOf(v.getZ());
                    AquaGeometry.Tunnel tn = AquaGeometry.tunnel(v, AquaGeometry.zoneCenter(seed, cx + 1, cz));
                    double[] a = tn.pts()[5], b = tn.pts()[7];
                    tunnelAt = BlockPos.containing(a[0], a[1], a[2]);
                    tunnelLook = new Vec3(b[0], b[1], b[2]);
                    load(l, tunnelAt, 8);
                    List<BlockPos> pk = tn.pockets();
                    if (!pk.isEmpty()) pocketAt = pk.get(pk.size() / 2);
                    lookAt(sp, l, Vec3.atCenterOf(tunnelAt), tunnelLook);
                });
                next();
            }
            case 528 -> {
                if (!after(120)) return;
                check("los tuneles de Aquaria estan llenos de agua", mc.player.isInWater(), String.valueOf(mc.player.blockPosition()));
                shot("171_tunel_de_aquaria");
                server(sp -> {
                    if (pocketAt == null) return;
                    ServerLevel l = (ServerLevel) sp.level();
                    load(l, pocketAt, 8);
                    int ceil = (int) Math.floor(pocketAt.getY() + AquaGeometry.TUNNEL_R);
                    creative(sp);
                    tp(sp, l, pocketAt.getX() + 0.5, ceil + 0.3, pocketAt.getZ() + 0.5, 30F, 35F);
                    sp.removeEffect(MobEffects.WATER_BREATHING);
                });
                next();
            }
            case 529 -> {
                if (!after(100)) return;
                boolean breathe = !mc.player.isEyeInFluid(FluidTags.WATER);
                check("en las bolsas de aire de los tuneles se respira", pocketAt != null && breathe, "ojos en el agua=" + !breathe + " y=" + mc.player.getY());
                shot("172_bolsa_de_aire");
                // ---- volver por el mismo portal
                server(sp -> {
                    if (grottoPortal == null) return;
                    ServerLevel l = (ServerLevel) sp.level();
                    survival(sp);
                    Scenes.testEnabled = false;
                    tp(sp, l, grottoPortal.getX() + 0.5, grottoPortal.getY() + 1.2, grottoPortal.getZ() + 0.5, 0F, 60F);
                });
                wait = 0;
                next();
            }
            case 530 -> {
                wait++;
                boolean back = mc.level.dimension() == Level.OVERWORLD;
                if (!back && wait < 400 && grottoPortal != null) return;
                double d = shrine == null ? 999 : mc.player.position().distanceTo(Vec3.atCenterOf(shrine));
                check("el portal de vuelta te devuelve al Santuario por el que entraste", back && d < 8, String.format("mundo normal=%s distancia=%.1f", back, d));
                next();
            }
            case 531 -> {
                if (!after(60)) return;
                shot("173_de_vuelta_en_el_santuario");
                server(sp -> {
                    clearSpawned(sp);
                    creative(sp);
                    sp.removeAllEffects();
                    Scenes.testEnabled = false;
                    Scenes.v4Enabled = false;
                    if (sp.level().dimension() != Level.OVERWORLD)
                        tp(sp, sp.server.overworld(), base.getX() + 0.5, base.getY() + 60, base.getZ() + 0.5, 0F, 0F);
                });
                next();
            }
            case 532 -> {
                if (!after(30)) return;
                finish(mc);
            }
            default -> {
            }
        }
    }

    private SnowsV5ClientTest() {}
}
