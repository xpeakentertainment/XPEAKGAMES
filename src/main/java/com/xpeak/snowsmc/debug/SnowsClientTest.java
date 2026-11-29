package com.xpeak.snowsmc.debug;

import com.mojang.datafixers.util.Pair;
import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.animal.AnimalSpec;
import com.xpeak.snowsmc.animal.ModAnimals;
import com.xpeak.snowsmc.animal.SnowAnimal;
import com.xpeak.snowsmc.gear.Gem;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.registry.SnowContent;
import com.xpeak.snowsmc.robot.RobotHelper;
import com.xpeak.snowsmc.village.ModVillagers;
import com.xpeak.snowsmc.world.Builder;
import com.xpeak.snowsmc.world.StructureBuilds;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.xpeak.snowsmc.debug.ClientTest.*;

/** Prueba de Snow's MC+ en el cliente (pasos 100 en adelante): fotos de los animales, equipo, tratos, montar, gas, estructuras y el End. */
final class SnowsClientTest {
    private static int dlgPhase;
    private static BlockPos zoo;
    private static int batch;
    private static final List<List<String>> BATCHES = new ArrayList<>();
    private static final List<Integer> spawned = new ArrayList<>();
    private static volatile int entityId = -1;
    private static volatile boolean flag;
    private static volatile String info = "";
    private static Vec3 rideStart;
    private static int structure;
    private static final String[] SHOW = {"swamp_village", "monkey_temple", "safari_camp", "crow_tower", "onyx_forge", "ash_altar", "void_temple",
            "obsidian_needle"};
    private static volatile Vec3 endTarget;
    private static final String[] END_SHOW = {"star_ruins", "crystal_observatory"};
    private static int endShot;

    private static void tp(Vec3 at, float yaw, float pitch) {
        server(sp -> sp.connection.teleport(at.x, at.y, at.z, yaw, pitch));
    }

    private static void spawnBatch(List<String> ids) {
        server(sp -> {
            ServerLevel l = sp.serverLevel();
            for (Entity e : l.getAllEntities()) if (e instanceof Mob m && ModAnimals.SPECS.containsKey(id(m))) m.discard();
            for (int i = 0; i < ids.size(); i++) {
                int row = i / 6, col = i % 6;
                double x = zoo.getX() - 9.5 + col * 4, z = zoo.getZ() - 3.5 + row * 4.5;
                Entity e = ModAnimals.type(ids.get(i)).create(l);
                if (!(e instanceof Mob m)) continue;
                m.moveTo(x, zoo.getY(), z, 0F, 0F);
                m.setYHeadRot(0F);
                m.yBodyRot = 0F;
                m.setNoAi(true);
                m.setPersistenceRequired();
                m.setCustomName(Component.literal(ids.get(i)));
                m.setCustomNameVisible(true);
                l.addFreshEntity(m);
            }
        });
    }

    private static String id(Entity e) {
        var k = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return k != null && k.getNamespace().equals(SnowsMod.MODID) ? k.getPath() : "";
    }

    static void run(Minecraft mc) {
        if (step >= 200) {
            SnowsV2ClientTest.run(mc);
            return;
        }
        switch (step) {
            case 100 -> {
                if (!after(20)) return;
                zoo = base.offset(0, 30, -40);
                // tallest at the back
                List<AnimalSpec> specs = new ArrayList<>(ModAnimals.SPECS.values());
                for (int i = 0; i < specs.size(); i += 12) {
                    List<AnimalSpec> part = new ArrayList<>(specs.subList(i, Math.min(specs.size(), i + 12)));
                    part.sort(Comparator.comparingDouble(s -> -s.height() * s.modelScale()));
                    List<String> ids = new ArrayList<>();
                    for (AnimalSpec s : part) ids.add(s.id());
                    BATCHES.add(ids);
                }
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    l.setDayTime(6000);
                    l.setWeatherParameters(6000, 0, false, false);
                    sp.setGameMode(GameType.CREATIVE);
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    sp.getInventory().clearContent();
                    sp.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    for (int dx = -17; dx <= 17; dx++)
                        for (int dz = -12; dz <= 18; dz++) {
                            l.setBlock(zoo.offset(dx, -1, dz), (dx + dz) % 7 == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                            for (int dy = 0; dy < 10; dy++) l.setBlock(zoo.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                        }
                });
                batch = 0;
                next();
            }
            case 101 -> {
                if (!after(10)) return;
                if (batch >= BATCHES.size()) {
                    server(sp -> {
                        for (Entity e : sp.serverLevel().getAllEntities()) if (e instanceof Mob m && !id(m).isEmpty()) m.discard();
                    });
                    step = 103;
                    waitStart = t;
                    return;
                }
                spawnBatch(BATCHES.get(batch));
                tp(new Vec3(zoo.getX() + 0.5, zoo.getY() + 2.5, zoo.getZ() + 10.5), 180F, 8F);
                next();
            }
            case 102 -> {
                if (!after(60)) return;
                int shown = 0;
                for (Entity e : mc.level.entitiesForRendering()) if (!id(e).isEmpty()) shown++;
                check("animales (lote " + (batch + 1) + "): el cliente los ve", shown >= BATCHES.get(batch).size(), shown + "/" + BATCHES.get(batch).size());
                shot(String.format("40_animales_%d", batch + 1));
                batch++;
                step = 101;
                waitStart = t;
            }
            // ---------------- inventario con lo nuevo
            case 103 -> {
                if (!after(10)) return;
                server(sp -> {
                    sp.setGameMode(GameType.SURVIVAL);
                    sp.getAbilities().mayfly = true;
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    sp.getInventory().clearContent();
                    int slot = 0;
                    for (var m : SnowContent.GEAR.values()) for (var it : m.values()) sp.getInventory().setItem(slot++, new ItemStack(it.get()));
                    for (Gem g : Gem.values()) sp.getInventory().setItem(slot++, new ItemStack(SnowContent.GEMS.get(g).get(), 1 + g.ordinal()));
                });
                next();
            }
            case 104 -> {
                if (!after(10)) return;
                mc.setScreen(new InventoryScreen(mc.player));
                next();
            }
            case 105 -> {
                if (!after(10)) return;
                check("inventario: equipo y gemas nuevos", mc.player.getInventory().countItem(SnowContent.GEMS.get(Gem.RUBY).get()) == 1
                        && mc.player.getInventory().countItem(SnowContent.GEAR.get("emerald").get("sword").get()) == 1, "");
                shot("41_inventario_equipo");
                mc.player.closeContainer();
                server(sp -> {
                    sp.getInventory().clearContent();
                    int slot = 0;
                    for (Gem g : Gem.values()) sp.getInventory().setItem(slot++, new ItemStack(SnowContent.AMULETS.get(g).get()));
                    for (var f : List.of(SnowContent.BANANA, SnowContent.COCONUT, SnowContent.MANGO, SnowContent.PEANUT, SnowContent.CORN, SnowContent.BLUEBERRIES,
                            SnowContent.RAW_VENISON, SnowContent.COOKED_VENISON, SnowContent.BANANA_BREAD, SnowContent.FRUIT_SALAD, SnowContent.VOID_JELLY,
                            SnowContent.GUIDE_BOOK)) sp.getInventory().setItem(slot++, new ItemStack(f.get()));
                    for (String b : List.of("star_moss", "star_log", "star_planks", "star_leaves", "star_sapling", "void_crystal", "void_mud", "void_reeds",
                            "star_flower", "ruby_ore", "deepslate_sapphire_ore", "onyx_ore", "peridot_ore", "mineralogist_table", "jeweler_bench", "herbalist_cauldron"))
                        if (slot < 36) sp.getInventory().setItem(slot++, new ItemStack(SnowContent.BLOCK_ITEMS.get(b).get()));
                });
                next();
            }
            case 106 -> {
                if (!after(10)) return;
                mc.setScreen(new InventoryScreen(mc.player));
                next();
            }
            case 107 -> {
                if (!after(10)) return;
                shot("42_inventario_amuletos_comida_bloques");
                mc.player.closeContainer();
                next();
            }
            // ---------------- armaduras puestas (tercera persona)
            case 108 -> {
                if (!after(5)) return;
                String mat = new String[]{"copper", "amethyst", "emerald"}[structure];
                server(sp -> {
                    sp.getInventory().clearContent();
                    sp.setItemSlot(EquipmentSlot.HEAD, new ItemStack(SnowContent.GEAR.get(mat).get("helmet").get()));
                    sp.setItemSlot(EquipmentSlot.CHEST, new ItemStack(SnowContent.GEAR.get(mat).get("chestplate").get()));
                    sp.setItemSlot(EquipmentSlot.LEGS, new ItemStack(SnowContent.GEAR.get(mat).get("leggings").get()));
                    sp.setItemSlot(EquipmentSlot.FEET, new ItemStack(SnowContent.GEAR.get(mat).get("boots").get()));
                    sp.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(SnowContent.GEAR.get(mat).get("sword").get()));
                    sp.connection.teleport(zoo.getX() + 0.5, zoo.getY(), zoo.getZ() + 4.5, 0F, 10F);
                });
                if (structure == 0) server(sp -> {
                    sp.setGameMode(GameType.CREATIVE);
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                });
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                next();
            }
            case 109 -> {
                if (!after(25)) return;
                String mat = new String[]{"copper", "amethyst", "emerald"}[structure];
                check("armadura de " + mat + " puesta", mc.player.getItemBySlot(EquipmentSlot.CHEST).is(SnowContent.GEAR.get(mat).get("chestplate").get()), "");
                shot("43_armadura_" + mat);
                structure++;
                if (structure < 3) {
                    step = 108;
                    waitStart = t;
                    return;
                }
                structure = 0;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(sp -> {
                    for (EquipmentSlot s : EquipmentSlot.values()) sp.setItemSlot(s, ItemStack.EMPTY);
                    ServerLevel l = sp.serverLevel();
                    Villager v = EntityType.VILLAGER.create(l);
                    v.moveTo(zoo.getX() + 0.5, zoo.getY(), zoo.getZ() + 2.5, 180F, 0F);
                    v.setVillagerData(v.getVillagerData().setType(VillagerType.SWAMP).setProfession(ModVillagers.MINERALOGIST.get()).setLevel(5));
                    v.setNoAi(true);
                    v.setPersistenceRequired();
                    l.addFreshEntity(v);
                    entityId = v.getId();
                    sp.connection.teleport(zoo.getX() + 0.5, zoo.getY(), zoo.getZ() + 5.0, 180F, 15F);
                });
                next();
            }
            // ---------------- tratos con el mineralogo
            case 110 -> {
                if (!after(30)) return;
                Entity v = mc.level.getEntity(entityId);
                if (v != null) mc.gameMode.interact(mc.player, v, InteractionHand.MAIN_HAND);
                next();
            }
            case 111 -> {
                // v4: primero saluda (dialogo) y al elegir "Comerciar" se abren sus tratos
                if (dlgPhase == 0) {
                    if (!after(60)) return;
                    if (mc.screen instanceof com.xpeak.snowsmc.client.DialogueScreen d) {
                        shot("44a_dialogo_mineralogo");
                        d.testPick(0);
                        dlgPhase = 1;
                        return;
                    }
                    dlgPhase = 2;
                }
                if (dlgPhase == 1) {
                    if (!(mc.screen instanceof MerchantScreen) && !after(140)) return;
                    dlgPhase = 2;
                }
                boolean open = mc.screen instanceof MerchantScreen;
                int offers = open ? ((MerchantScreen) mc.screen).getMenu().getOffers().size() : 0;
                check("mineralogo: se abre su ventana de tratos", open && offers >= 2, "tratos=" + offers);
                shot("44_tratos_mineralogo");
                mc.player.closeContainer();
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    Entity v = l.getEntity(entityId);
                    if (v != null) v.discard();
                    Entity e = ModAnimals.type("elephant").create(l);
                    if (e instanceof SnowAnimal el) {
                        el.moveTo(zoo.getX() + 0.5, zoo.getY(), zoo.getZ() + 1.5, 0F, 0F);
                        el.setYHeadRot(0F);
                        el.yBodyRot = 0F;
                        el.tame(sp);
                        el.setPersistenceRequired();
                        l.addFreshEntity(el);
                        entityId = el.getId();
                    }
                });
                next();
            }
            // ---------------- montar en el elefante
            case 112 -> {
                if (!after(30)) return;
                Entity el = mc.level.getEntity(entityId);
                if (el != null) mc.gameMode.interact(mc.player, el, InteractionHand.MAIN_HAND);
                next();
            }
            case 113 -> {
                if (!after(20)) return;
                Entity veh = mc.player.getVehicle();
                check("elefante: montas al hacer clic con la mano vacia", veh != null && "elephant".equals(id(veh)), "vehiculo=" + veh);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.player.setYRot(0F);
                rideStart = veh != null ? veh.position() : mc.player.position();
                mc.options.keyUp.setDown(true);
                next();
            }
            case 114 -> {
                if (!after(12)) return;
                shot("45_montando_elefante");
                next();
            }
            case 115 -> {
                if (!after(10)) return;
                mc.options.keyUp.setDown(false);
                Entity veh = mc.player.getVehicle();
                double moved = veh != null ? veh.position().distanceTo(rideStart) : 0;
                check("elefante: se maneja hacia delante", moved > 3.0, String.format("%.1f bloques", moved));
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(sp -> {
                    sp.stopRiding();
                    sp.setGameMode(GameType.SURVIVAL);
                    sp.getAbilities().mayfly = true;
                    sp.onUpdateAbilities();
                    Entity el = sp.serverLevel().getEntity(entityId);
                    if (el != null) el.discard();
                    // brazo de gas
                    ItemStack torso = new ItemStack(ModItems.ROBOT_TORSO_GREEN.get());
                    ItemStack arm = new ItemStack(ModItems.ROBOT_ARM_TOXIC.get());
                    RobotHelper.setAmmo(arm, 400);
                    RobotHelper.setArm(torso, HumanoidArm.LEFT, arm);
                    sp.setItemSlot(EquipmentSlot.CHEST, torso);
                    sp.connection.teleport(zoo.getX() + 0.5, zoo.getY(), zoo.getZ() + 8.5, 180F, 5F);
                    Pig pig = EntityType.PIG.create(sp.serverLevel());
                    pig.moveTo(zoo.getX() + 0.5, zoo.getY(), zoo.getZ() + 5.5, 0F, 0F);
                    pig.setNoAi(true);
                    sp.serverLevel().addFreshEntity(pig);
                    entityId = pig.getId();
                });
                next();
            }
            // ---------------- brazo de gas toxico
            case 116 -> {
                if (!after(30)) return;
                mc.player.setYRot(180F);
                mc.player.setXRot(5F);
                mc.options.keyAttack.setDown(true);
                next();
            }
            case 117 -> {
                if (!after(15)) return;
                shot("46_gas_toxico");
                next();
            }
            case 118 -> {
                if (!after(15)) return;
                mc.options.keyAttack.setDown(false);
                server(sp -> {
                    Entity p = sp.serverLevel().getEntity(entityId);
                    flag = p instanceof Pig pig && pig.hasEffect(MobEffects.POISON);
                    info = p instanceof Pig pig ? String.format("vida %.1f", pig.getHealth()) : "sin cerdo";
                });
                next();
            }
            case 119 -> {
                if (!after(10)) return;
                check("gas toxico (clic izquierdo de verdad): envenena", flag, info);
                server(sp -> {
                    Entity p = sp.serverLevel().getEntity(entityId);
                    if (p != null) p.discard();
                    sp.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    sp.setGameMode(GameType.CREATIVE);
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                });
                structure = 0;
                next();
            }
            // ---------------- estructuras
            case 120 -> {
                if (!after(10)) return;
                String kind = SHOW[structure];
                int i = structure;
                server(sp -> {
                    ServerLevel l = sp.serverLevel();
                    StructureBuilds.Info inf = StructureBuilds.info(kind);
                    int x = base.getX() + 160 + i * 90, z = base.getZ() + 160, y = base.getY() + 45;
                    BlockPos o = new BlockPos(x, y, z);
                    int r = inf.radius() + 7;
                    boolean end = kind.contains("void") || kind.contains("obsidian") || kind.contains("star") || kind.contains("crystal");
                    boolean nether = kind.equals("onyx_forge") || kind.equals("ash_altar");
                    var top = end ? Blocks.END_STONE.defaultBlockState() : nether ? Blocks.NETHERRACK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                    var under = end ? Blocks.END_STONE.defaultBlockState() : nether ? Blocks.NETHERRACK.defaultBlockState() : Blocks.DIRT.defaultBlockState();
                    RandomSource rnd = RandomSource.create(5L + i);
                    for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) l.getChunk(cx, cz);
                    for (int dx = -r; dx <= r; dx++)
                        for (int dz = -r; dz <= r; dz++) {
                            for (int dy = -5; dy <= -2; dy++) l.setBlock(o.offset(dx, dy, dz), under, 2);
                            boolean pond = kind.equals("swamp_village") && (Math.abs(dx) > 5 || Math.abs(dz) > 5) && rnd.nextInt(3) > 0;
                            l.setBlock(o.offset(dx, -1, dz), pond ? Blocks.WATER.defaultBlockState() : top, 2);
                            for (int dy = 0; dy <= inf.up() + 3; dy++) l.setBlock(o.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                    StructureBuilds.build(kind, new Builder(l, StructureBuilds.box(kind, o), o, 0, RandomSource.create(99L + i)));
                    double back = inf.radius() + 9 + inf.up() * 0.45;
                    BlockPos cam = BlockPos.containing(x + 0.5, y + back * 0.55 + 2, z - back);
                    l.setBlock(cam.below(), Blocks.BARRIER.defaultBlockState(), 2);
                    sp.connection.teleport(cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, 0F, 27F);
                    info = o.toShortString();
                });
                next();
            }
            case 121 -> {
                if (!after(100)) return;
                shot("47_estructura_" + SHOW[structure]);
                note("estructura " + SHOW[structure] + " en " + info);
                structure++;
                step = structure < SHOW.length ? 120 : 122;
                waitStart = t;
            }
            // ---------------- el End
            case 122 -> {
                if (!after(10)) return;
                String kind = END_SHOW[endShot];
                flag = false;
                server(sp -> {
                    ServerLevel end = sp.server.getLevel(Level.END);
                    if (end == null) return;
                    Holder<Structure> h = sp.server.registryAccess().registryOrThrow(Registries.STRUCTURE)
                            .getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(SnowsMod.MODID, kind)));
                    Pair<BlockPos, Holder<Structure>> p = end.getChunkSource().getGenerator().findNearestMapStructure(end, HolderSet.direct(h),
                            new BlockPos(1600 + endShot * 900, 64, 1600), 40, false);
                    if (p == null) {
                        info = "no encontrada";
                        return;
                    }
                    BlockPos at = p.getFirst();
                    for (int cx = (at.getX() >> 4) - 2; cx <= (at.getX() >> 4) + 2; cx++)
                        for (int cz = (at.getZ() >> 4) - 2; cz <= (at.getZ() >> 4) + 2; cz++) end.getChunk(cx, cz);
                    var start = end.getChunk(at.getX() >> 4, at.getZ() >> 4).getStartForStructure(h.value());
                    BlockPos c = start != null && start.isValid() ? start.getBoundingBox().getCenter() : at;
                    int y = end.getHeight(Heightmap.Types.WORLD_SURFACE, c.getX(), c.getZ());
                    sp.setGameMode(GameType.CREATIVE);
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    BlockPos cam = new BlockPos(c.getX(), y + 12, c.getZ() - 23);
                    end.setBlock(cam.below(), Blocks.BARRIER.defaultBlockState(), 2);
                    sp.teleportTo(end, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, 0F, 25F);
                    endTarget = new Vec3(cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5);
                    info = c.toShortString() + " bioma " + end.getBiome(c).unwrapKey().map(k -> k.location().toString()).orElse("?");
                    flag = true;
                });
                next();
            }
            case 123 -> {
                if (!after(30)) return;
                server(sp -> {
                    sp.setGameMode(GameType.CREATIVE);
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    if (endTarget != null) sp.connection.teleport(endTarget.x, endTarget.y, endTarget.z, 0F, 25F);
                });
                next();
            }
            case 124 -> {
                if (!after(170)) return;
                String kind = END_SHOW[endShot];
                boolean inEnd = mc.level.dimension() == Level.END;
                String biome = mc.level.getBiome(mc.player.blockPosition().offset(0, 0, 22)).unwrapKey().map(k -> k.location().toString()).orElse("?");
                check("End: " + kind + " en su bioma nuevo", flag && inEnd && biome.startsWith("snowsmc:"), info + " / cliente ve " + biome);
                shot("48_end_" + kind);
                endShot++;
                step = endShot < END_SHOW.length ? 122 : 125;
                waitStart = t;
            }
            case 125 -> {
                if (!after(20)) return;
                step = 200; // Snow's MC+ v2
                waitStart = t;
            }
            default -> {
            }
        }
    }

    private SnowsClientTest() {}
}
