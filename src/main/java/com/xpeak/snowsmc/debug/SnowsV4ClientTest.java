package com.xpeak.snowsmc.debug;

import com.mojang.datafixers.util.Pair;
import com.xpeak.snowsmc.client.DialogueScreen;
import com.xpeak.snowsmc.client.JetpackClient;
import com.xpeak.snowsmc.client.TempClient;
import com.xpeak.snowsmc.client.anim.AnimModels2;
import com.xpeak.snowsmc.client.anim.AnimSetup;
import com.xpeak.snowsmc.client.scene.SceneController;
import com.xpeak.snowsmc.jetpack.Jetpack;
import com.xpeak.snowsmc.redstone.*;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.scene.Scenes;
import com.xpeak.snowsmc.sky.*;
import com.xpeak.snowsmc.temperature.BodyTemp;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.xpeak.snowsmc.debug.ClientTest.*;

/** Prueba de SnowMCPlus v4 en el cliente (pasos 400 en adelante), con capturas de todo lo nuevo. */
final class SnowsV4ClientTest {
    private static BlockPos stage, lampAnd, display, stairBase, natural;
    private static volatile boolean flag;
    private static volatile String info = "";
    private static volatile int ival;
    private static int dispLevel0, idx, groundY;
    private static double y0;
    private static final List<Integer> spawned = new ArrayList<>();
    private static final String[] SCENES4 = {"first_night", "diamonds", "first_boss", "sky_stairway", "sky_realm", "village"};
    private static final int SX = 17300, SZ = 3000;
    private static int oldFov = -1;

    private static void tp(ServerPlayer sp, ServerLevel l, double x, double y, double z, float yaw, float pitch) {
        if (sp.level() != l) sp.teleportTo(l, x, y, z, yaw, pitch);
        else sp.connection.teleport(x, y, z, yaw, pitch);
    }

    private static void survival(ServerPlayer sp) {
        sp.setGameMode(GameType.SURVIVAL);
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

    private static void set(ServerLevel l, BlockPos p, BlockState s) {
        l.setBlock(p, s, 3);
    }

    private static Mob mob(ServerLevel l, EntityType<?> type, BlockPos at, float yaw) {
        if (!(type.create(l) instanceof Mob m)) return null;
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

    // ================================================================== escenario de redstone
    private static void buildShowcase(ServerLevel l) {
        BlockState lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                .setValue(LeverBlock.POWERED, true);
        // puertas con palancas y lamparas: AND(1,1), OR(1,0), XOR(1,1), NOT(0)
        String[] gates = {"and_gate", "or_gate", "xor_gate", "not_gate", "nand_gate", "nor_gate"};
        boolean[][] in = {{true, true}, {true, false}, {true, true}, {false, false}, {true, true}, {false, false}};
        for (int i = 0; i < gates.length; i++) {
            BlockPos g = stage.offset(-10 + i * 4, 0, 6);
            set(l, g, RedstoneContent.block(gates[i]).defaultBlockState().setValue(CircuitBlock.FACING, Direction.SOUTH));
            // facing sur: la salida va al norte (hacia el jugador); izquierda = oeste, derecha = este
            if (gates[i].equals("not_gate")) {
                if (in[i][0]) set(l, g.south(), lever);
            } else {
                if (in[i][0]) set(l, g.west(), lever);
                if (in[i][1]) set(l, g.east(), lever);
            }
            set(l, g.north(), Blocks.REDSTONE_LAMP.defaultBlockState());
            BlockState st = l.getBlockState(g);
            st.getBlock().setPlacedBy(l, g, st, null, ItemStack.EMPTY);
            if (i == 0) lampAnd = g.north();
        }
        // temporizador -> contador -> pantalla
        BlockPos tm = stage.offset(-10, 0, 12);
        set(l, tm, RedstoneContent.block("timer").defaultBlockState().setValue(CircuitBlock.FACING, Direction.WEST).setValue(TimerBlock.PERIOD, 1));
        set(l, tm.east(), RedstoneContent.block("counter").defaultBlockState().setValue(CircuitBlock.FACING, Direction.WEST));
        display = tm.east(2);
        set(l, display, RedstoneContent.block("signal_display").defaultBlockState());
        set(l, tm.east(3), Blocks.REDSTONE_LAMP.defaultBlockState());
        // aleatorio y pulsos, memoria RS e interruptor con un temporizador
        BlockPos t2 = stage.offset(-3, 0, 12);
        set(l, t2, RedstoneContent.block("timer").defaultBlockState().setValue(CircuitBlock.FACING, Direction.WEST).setValue(TimerBlock.PERIOD, 2));
        set(l, t2.east(), RedstoneContent.block("randomizer").defaultBlockState().setValue(CircuitBlock.FACING, Direction.WEST));
        set(l, t2.east(2), Blocks.REDSTONE_LAMP.defaultBlockState());
        BlockPos t3 = stage.offset(2, 0, 12);
        set(l, t3, RedstoneContent.block("timer").defaultBlockState().setValue(CircuitBlock.FACING, Direction.WEST).setValue(TimerBlock.PERIOD, 1));
        set(l, t3.east(), RedstoneContent.block("toggle").defaultBlockState().setValue(CircuitBlock.FACING, Direction.WEST));
        set(l, t3.east(2), Blocks.REDSTONE_LAMP.defaultBlockState());
        set(l, stage.offset(7, 0, 12), RedstoneContent.block("rs_latch").defaultBlockState().setValue(CircuitBlock.FACING, Direction.SOUTH));
        set(l, stage.offset(8, 0, 12), RedstoneContent.block("pulse_generator").defaultBlockState().setValue(CircuitBlock.FACING, Direction.SOUTH));
        set(l, stage.offset(9, 0, 12), RedstoneContent.block("long_delay").defaultBlockState().setValue(CircuitBlock.FACING, Direction.SOUTH));
        // inalambrico: palanca -> emisor ... receptor -> lampara
        BlockPos tx = stage.offset(12, 0, 8);
        set(l, tx, RedstoneContent.block("wireless_transmitter").defaultBlockState().setValue(WirelessBlock.CHANNEL, 5));
        set(l, tx.above(), Blocks.AIR.defaultBlockState());
        set(l, tx.south(), lever);
        BlockPos rx = stage.offset(12, 0, 14);
        set(l, rx, RedstoneContent.block("wireless_receiver").defaultBlockState().setValue(WirelessBlock.CHANNEL, 5));
        set(l, rx.north(), Blocks.REDSTONE_LAMP.defaultBlockState());
        // sensores y maquinas
        set(l, stage.offset(-12, 0, 16), RedstoneContent.block("player_detector").defaultBlockState());
        set(l, stage.offset(-10, 0, 16), RedstoneContent.block("mob_detector").defaultBlockState());
        set(l, stage.offset(-8, 0, 16), RedstoneContent.block("weather_sensor").defaultBlockState());
        set(l, stage.offset(-6, 0, 16), RedstoneContent.block("block_breaker").defaultBlockState().setValue(BreakerBlock.FACING, Direction.NORTH));
        set(l, stage.offset(-4, 0, 16), RedstoneContent.block("block_placer").defaultBlockState().setValue(PlacerBlock.FACING, Direction.NORTH));
        BlockPos fan = stage.offset(-1, 0, 16);
        set(l, fan, RedstoneContent.block("fan").defaultBlockState().setValue(FanBlock.FACING, Direction.UP));
        set(l, fan.south(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        for (int i = 0; i < 3; i++) {
            ItemEntity f = new ItemEntity(l, fan.getX() + 0.5, fan.getY() + 1.2 + i, fan.getZ() + 0.5, new ItemStack(Items.FEATHER));
            f.setPickUpDelay(32767);
            l.addFreshEntity(f);
        }
        for (int i = 0; i < 9; i++)
            set(l, stage.offset(2 + i, 0, 18), RedstoneContent.block("conveyor_belt").defaultBlockState().setValue(ConveyorBlock.FACING, Direction.WEST));
        for (int i = 0; i < 4; i++) {
            ItemEntity it = new ItemEntity(l, stage.getX() + 10.5 - i * 2, stage.getY() + 0.3, stage.getZ() + 18.5,
                    new ItemStack(i % 2 == 0 ? Items.IRON_INGOT : Items.GOLD_INGOT));
            it.setPickUpDelay(32767);
            l.addFreshEntity(it);
        }
    }

    // ================================================================== escenas v4
    private static void setupScene4(ServerPlayer sp, String id) {
        ServerLevel ow = sp.server.overworld();
        creative(sp);
        switch (id) {
            case "first_night" -> {
                tp(sp, ow, stage.getX() + 0.5, stage.getY(), stage.getZ() - 3.5, 0F, -20F);
                ow.setDayTime(14000);
                flag = true;
            }
            case "diamonds" -> {
                ow.setDayTime(6000);
                BlockPos ore = stage.offset(0, 0, -6);
                set(ow, ore, Blocks.DIAMOND_ORE.defaultBlockState());
                tp(sp, ow, stage.getX() + 0.5, stage.getY(), stage.getZ() - 3.5, 180F, 30F);
                survival(sp);
                sp.gameMode.destroyBlock(ore);
                flag = true;
            }
            case "first_boss" -> {
                tp(sp, ow, stage.getX() + 0.5, stage.getY(), stage.getZ() - 4.5, 180F, 0F);
                Mob b = mob(ow, com.xpeak.snowsmc.boss.ModBosses.type("glacier_titan"), stage.offset(0, 0, -14), 0F);
                flag = b != null;
            }
            case "sky_stairway" -> {
                if (natural == null) {
                    info = "sin escalera natural";
                    flag = false;
                    return;
                }
                tp(sp, ow, natural.getX() + 0.5, natural.getY(), natural.getZ() + 0.5, 0F, -10F);
                flag = true;
            }
            case "sky_realm" -> {
                survival(sp);
                sp.getPersistentData().remove(SkyRealm.COOLDOWN);
                tp(sp, ow, SX + 0.5, 307, SZ + 0.5, 180F, 0F);
                flag = true;
            }
            default -> {
                var reg = sp.server.registryAccess().registryOrThrow(Registries.STRUCTURE);
                Structure s = reg.get(BuiltinStructures.VILLAGE_PLAINS);
                Pair<BlockPos, ?> f = ow.getChunkSource().getGenerator().findNearestMapStructure(ow, HolderSet.direct(reg.wrapAsHolder(s)), sp.blockPosition(), 100, false);
                if (f == null) {
                    f = ow.getChunkSource().getGenerator().findNearestMapStructure(ow, HolderSet.direct(reg.wrapAsHolder(reg.get(BuiltinStructures.VILLAGE_TAIGA))),
                            sp.blockPosition(), 100, false);
                    s = reg.get(BuiltinStructures.VILLAGE_TAIGA);
                }
                if (f == null) {
                    info = "sin aldea";
                    flag = false;
                    return;
                }
                StructureStart st = ow.getChunk(f.getFirst().getX() >> 4, f.getFirst().getZ() >> 4).getStartForStructure(s);
                if (st == null || !st.isValid()) {
                    info = "sin inicio";
                    flag = false;
                    return;
                }
                for (var piece : st.getPieces()) {
                    BlockPos c = piece.getBoundingBox().getCenter();
                    int y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
                    BlockPos p = new BlockPos(c.getX(), y, c.getZ());
                    if (Scenes.structureAt(ow, p) != null) {
                        tp(sp, ow, p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 0F, 10F);
                        info = p.toShortString();
                        flag = true;
                        return;
                    }
                }
                info = "sin sitio";
                flag = false;
            }
        }
    }

    static void run(Minecraft mc) {
        if (step >= 500) {
            SnowsV5ClientTest.run(mc);
            return;
        }
        switch (step) {
            // ---------------- escenario: redstone
            case 400 -> {
                if (!after(10)) return;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    stage = base.offset(-60, 40, 40);
                    for (int dx = -16; dx <= 16; dx++)
                        for (int dz = -10; dz <= 22; dz++) {
                            l.setBlock(stage.offset(dx, -1, dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                            for (int dy = 0; dy < 8; dy++) l.setBlock(stage.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                    l.setWeatherParameters(12000, 0, false, false);
                    l.setRainLevel(0.0F);
                    l.setDayTime(6000);
                    Scenes.testEnabled = false;
                    Scenes.v4Enabled = false;
                    buildShowcase(l);
                    creative(sp);
                    sp.getInventory().clearContent();
                    for (EquipmentSlot s : EquipmentSlot.values()) sp.setItemSlot(s, ItemStack.EMPTY);
                    tp(sp, l, stage.getX() + 0.5, stage.getY() + 6, stage.getZ() - 6.5, 0F, 38F);
                });
                next();
            }
            case 401 -> {
                if (!after(60)) return;
                boolean lit = lampAnd != null && mc.level.getBlockState(lampAnd).getValue(RedstoneLampBlock.LIT);
                check("redstone: la puerta AND enciende su lampara (en el cliente)", lit, String.valueOf(lampAnd));
                dispLevel0 = display == null ? -1 : mc.level.getBlockState(display).getValue(SignalDisplayBlock.LEVEL);
                shot("110_redstone_vista");
                server(sp -> tp(sp, sp.server.overworld(), stage.getX() - 4.5, stage.getY() + 3, stage.getZ() + 6.5, 0F, 35F));
                next();
            }
            case 402 -> {
                if (!after(70)) return;
                int lv = mc.level.getBlockState(display).getValue(SignalDisplayBlock.LEVEL);
                check("redstone: temporizador + contador -> la pantalla cambia de numero", lv != dispLevel0, dispLevel0 + " -> " + lv);
                shot("111_redstone_contador_pantalla");
                server(sp -> tp(sp, sp.server.overworld(), stage.getX() + 4.5, stage.getY() + 4, stage.getZ() + 9.5, 0F, 40F));
                next();
            }
            case 403 -> {
                if (!after(40)) return;
                shot("112_redstone_maquinas");
                // ---- temperatura
                server(sp -> {
                    tp(sp, sp.server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() - 6.5, 0F, 0F);
                    survival(sp);
                    BodyTemp.setBody(sp, -13.0F);
                    sp.setTicksFrozen(130);
                });
                next();
            }
            case 404 -> {
                if (!after(30)) return;
                check("temperatura: el cliente sabe que tienes frio", TempClient.body <= -10.0F && TempClient.drawn > 0, "cuerpo=" + TempClient.body + " barra=" + TempClient.drawn);
                shot("113_temperatura_frio");
                server(sp -> {
                    BodyTemp.setBody(sp, 16.0F);
                    sp.setTicksFrozen(0);
                });
                next();
            }
            case 405 -> {
                if (!after(40)) return;
                check("temperatura: con calor la pantalla se tine", TempClient.shown > 12.0F, "mostrado=" + TempClient.shown);
                shot("114_temperatura_calor");
                // ---- jetpack
                server(sp -> {
                    BodyTemp.setBody(sp, 0.0F);
                    ItemStack torso = Jetpack.fuse(new ItemStack(ModItems.ROBOT_TORSO_BLUE.get()));
                    sp.setItemSlot(EquipmentSlot.CHEST, torso);
                    tp(sp, sp.server.overworld(), stage.getX() + 0.5, stage.getY() + 3.0, stage.getZ() - 6.5, 0F, 0F);
                });
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                y0 = stage.getY();
                JetpackClient.testHold = true;
                next();
            }
            case 406 -> {
                if (!after(2)) return;
                next();
            }
            case 407 -> {
                if (!after(40)) return;
                double up = mc.player.getY() - y0;
                check("jetpack: manteniendo el salto en el aire, vuela", up > 4.0 && JetpackClient.thrustTicks > 20, String.format("subio %.1f bloques", up));
                shot("115_jetpack_volando");
                next();
            }
            case 408 -> {
                if (!after(10)) return;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                next();
            }
            case 409 -> {
                if (!after(6)) return;
                shot("116_jetpack_de_frente");
                server(sp -> {
                    ival = Jetpack.fuel(sp.getItemBySlot(EquipmentSlot.CHEST));
                    sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
                });
                JetpackClient.testHold = false;
                next();
            }
            case 410 -> {
                if (!after(10)) return;
                check("jetpack: volar gasta combustible", ival > 0 && ival < Jetpack.MAX_FUEL, ival + " de " + Jetpack.MAX_FUEL);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                // ---- dialogos
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    sp.removeAllEffects();
                    sp.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    survival(sp);
                    Mob v = mob(l, EntityType.VILLAGER, stage.offset(-2, 0, -3), 180F);
                    if (v instanceof Villager vv) vv.setVillagerData(vv.getVillagerData().setProfession(VillagerProfession.LIBRARIAN).setLevel(2));
                    mob(l, EntityType.WANDERING_TRADER, stage.offset(3, 0, -3), 180F);
                    tp(sp, l, stage.getX() - 1.5, stage.getY(), stage.getZ() - 6.5, 0F, 5F);
                });
                next();
            }
            case 411 -> {
                if (!after(30)) return;
                Villager v = nearest(mc, Villager.class, 8);
                if (v != null) {
                    look(v.getEyePosition());
                    mc.gameMode.interact(mc.player, v, InteractionHand.MAIN_HAND);
                }
                next();
            }
            case 412 -> {
                if (!after(70)) return;
                boolean open = mc.screen instanceof DialogueScreen;
                check("dialogos: al hablar con un aldeano sale su dialogo", open && DialogueScreen.lastNpc.equals("villager.librarian"),
                        DialogueScreen.lastNpc + " | " + DialogueScreen.lastText);
                shot("117_dialogo_aldeano");
                if (DialogueScreen.current != null) {
                    check("dialogos: con las opciones Comerciar y Nada, gracias", DialogueScreen.current.optionCount() == 2, "");
                    check("dialogos: los botones no pisan el retrato del npc", DialogueScreen.lastButtonsLeft >= DialogueScreen.lastPortraitRight + 4,
                            "botones x=" + DialogueScreen.lastButtonsLeft + " retrato hasta x=" + DialogueScreen.lastPortraitRight);
                    DialogueScreen.current.testPick(1);
                }
                next();
            }
            case 413 -> {
                if (!after(14)) return;
                shot("118_dialogo_hasta_luego");
                next();
            }
            case 414 -> {
                if (!after(50)) return;
                check("dialogos: con Nada, gracias se despide y no comercia", !(mc.screen instanceof DialogueScreen) && !(mc.screen instanceof MerchantScreen),
                        mc.screen == null ? "-" : mc.screen.getClass().getSimpleName());
                var w = nearest(mc, net.minecraft.world.entity.npc.WanderingTrader.class, 10);
                if (w != null) {
                    look(w.getEyePosition());
                    mc.gameMode.interact(mc.player, w, InteractionHand.MAIN_HAND);
                }
                next();
            }
            case 415 -> {
                if (!after(110)) return;
                String txt = DialogueScreen.lastText;
                check("dialogos: el vendedor ambulante dice su frase", mc.screen instanceof DialogueScreen && txt.contains("dos llamas"), txt);
                shot("119_dialogo_vendedor_ambulante");
                if (DialogueScreen.current != null) DialogueScreen.current.testPick(0);
                next();
            }
            case 416 -> {
                if (!after(40)) return;
                check("dialogos: al elegir Comerciar dice ¡Oh, vaya!", DialogueScreen.lastText.startsWith("¡Oh, vaya!"), DialogueScreen.lastText);
                shot("120_dialogo_oh_vaya");
                next();
            }
            case 417 -> {
                if (!(mc.screen instanceof MerchantScreen) && !after(140)) return;
                check("dialogos: y despues se abren sus tratos", mc.screen instanceof MerchantScreen, mc.screen == null ? "-" : mc.screen.getClass().getSimpleName());
                shot("121_tratos_vendedor");
                if (mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
                if (mc.screen != null) mc.screen.onClose();
                server(SnowsV4ClientTest::clearSpawned);
                next();
            }
            // ---------------- Sky Stairway
            case 418 -> {
                if (!after(20)) return;
                server(sp -> {
                    ServerLevel ow = sp.server.overworld();
                    for (int cx = (SX - 40) >> 4; cx <= (SX + 40) >> 4; cx++) for (int cz = (SZ - 40) >> 4; cz <= (SZ + 40) >> 4; cz++) ow.getChunk(cx, cz);
                    // el suelo se mide fuera del anillo de nubes de arriba (radio 9-15) y de las nubes sueltas (hasta ~20)
                    groundY = ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SX + 26, SZ);
                    creative(sp);
                    tp(sp, ow, SX + 16.5, groundY + 2, SZ - 13.5, 50F, -35F);
                    // y una Sky Stairway natural (para su escena)
                    var reg = sp.server.registryAccess().registryOrThrow(Registries.STRUCTURE);
                    Structure s = reg.get(Scenes.SKY_STAIRWAY);
                    var f = ow.getChunkSource().getGenerator().findNearestMapStructure(ow, HolderSet.direct(reg.wrapAsHolder(s)), new BlockPos(0, 64, 0), 100, false);
                    if (f != null) {
                        BlockPos c = f.getFirst();
                        StructureStart st = ow.getChunk(c.getX() >> 4, c.getZ() >> 4).getStartForStructure(s);
                        if (st != null && st.isValid()) {
                            BoundingBox b = st.getBoundingBox();
                            BlockPos ctr = b.getCenter();
                            int y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ctr.getX() + 4, ctr.getZ());
                            natural = new BlockPos(ctr.getX() + 6, y + 3, ctr.getZ());
                            stairBase = c;
                        }
                    }
                });
                next();
            }
            case 419 -> {
                if (!after(120)) return;
                look(new Vec3(SX + 0.5, groundY + 28, SZ + 0.5));
                next();
            }
            case 420 -> {
                if (!after(4)) return;
                shot("122_sky_stairway_desde_abajo");
                // vista entera: a ~80 bloques (dentro de la distancia de render) y a media altura de la escalera
                server(sp -> tp(sp, sp.server.overworld(), SX + 60.5, (groundY + 306) / 2.0, SZ + 55.5, 0F, 0F));
                step = 451;
                waitStart = t;
            }
            case 451 -> {
                if (!after(140)) return;
                look(new Vec3(SX + 0.5, (groundY + 306) / 2.0 + 4, SZ + 0.5));
                oldFov = mc.options.fov().get();
                mc.options.fov().set(110);
                mc.options.hideGui = true;
                step = 452;
                waitStart = t;
            }
            case 452 -> {
                if (!after(30)) return; // tiempo para que se dibujen los trozos que entran en el campo de vision
                shot("123_sky_stairway_entera");
                if (oldFov > 0) mc.options.fov().set(oldFov);
                mc.options.hideGui = false;
                step = 453;
                waitStart = t;
            }
            case 453 -> {
                server(sp -> tp(sp, sp.server.overworld(), SX + 0.5, 307, SZ + 6.5, 180F, -5F));
                step = 421;
                waitStart = t;
            }
            case 421 -> {
                if (!after(60)) return;
                boolean gate = mc.level.getBlockState(new BlockPos(SX, 307, SZ)).is(SkyContent.SKY_GATE.get());
                check("Sky Stairway: arriba del todo esta la Puerta del Cielo", gate, "y=307");
                shot("124_sky_stairway_cima");
                server(sp -> tp(sp, sp.server.overworld(), SX + 5.5, 307, SZ + 5.5, 0F, 45F));
                next();
            }
            case 422 -> {
                if (!after(50)) return;
                look(new Vec3(SX + 15.5, 300, SZ + 15.5));
                shot("125_sky_stairway_nubes");
                // cruzar la Puerta del Cielo andando
                server(sp -> {
                    survival(sp);
                    sp.getPersistentData().remove(SkyRealm.COOLDOWN);
                    tp(sp, sp.server.overworld(), SX + 0.5, 307, SZ + 1.6, 180F, 0F);
                });
                mc.options.keyUp.setDown(true);
                next();
            }
            case 423 -> {
                if (mc.level.dimension() != SkyRealm.LEVEL && !after(160)) return;
                mc.options.keyUp.setDown(false);
                check("al cruzar la Puerta del Cielo se llega al cielo", mc.level.dimension() == SkyRealm.LEVEL, mc.level.dimension().location().toString());
                waitStart = t;
                next();
            }
            case 424 -> {
                if (!after(100)) return;
                check("en el cielo no llueve", mc.level.getRainLevel(1.0F) == 0.0F, "");
                check("al llegar al cielo estas en la plataforma de nubes", mc.player.onGround() && Math.abs(mc.player.getY() - SkyRealm.FLOOR) < 1.5,
                        String.format("y=%.1f", mc.player.getY()));
                look(mc.player.position().add(21, -6, 0));
                shot("126_cielo_llegada");
                mc.player.setYRot(mc.player.getYRot() + 140F);
                mc.player.setXRot(8F);
                next();
            }
            case 425 -> {
                if (!after(20)) return;
                shot("127_islas_de_nubes");
                // caerse de las nubes: la burbuja
                server(sp -> {
                    survival(sp);
                    BlockPos c = SkyRealm.arrival(sp.serverLevel(), SX, SZ);
                    tp(sp, sp.serverLevel(), c.getX() + 0.5, SkyRealm.FALL_Y - 4, c.getZ() - 14.5, 0F, 0F);
                    ival = SkyRealm.rescued;
                });
                next();
            }
            case 426 -> {
                if (!(mc.player.getVehicle() instanceof SkyBubble) && !after(120)) return;
                check("si te caes por las nubes te recoge una burbuja", mc.player.getVehicle() instanceof SkyBubble, "vehiculo=" + mc.player.getVehicle());
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                waitStart = t;
                next();
            }
            case 427 -> {
                if (!after(25)) return;
                shot("128_burbuja");
                next();
            }
            case 428 -> {
                if (mc.player.isPassenger() && !after(500)) return;
                if (!after(20)) return;
                check("la burbuja te deja en una nube sano y salvo", !mc.player.isPassenger() && mc.player.getY() > SkyRealm.FALL_Y && mc.player.getHealth() >= 19.0F,
                        String.format("y=%.1f vida=%.0f", mc.player.getY(), mc.player.getHealth()));
                shot("129_burbuja_llega");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                // aldea de nubes (la que construyo la prueba del servidor en 6000, 6000)
                server(sp -> {
                    creative(sp);
                    tp(sp, sp.serverLevel(), 6000.5, 121 + 14, 6000 - 20.5, 0F, 32F);
                });
                next();
            }
            case 429 -> {
                if (!after(90)) return;
                int ang = 0;
                for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Angelano) ang++;
                boolean god = nearest(mc, IronGodlem.class, 60) != null;
                check("aldea de nubes con angelanos y el Iron Godlem", ang >= 3 && god, ang + " angelanos, godlem=" + god);
                shot("130_aldea_de_nubes");
                server(sp -> {
                    survival(sp);
                    tp(sp, sp.serverLevel(), 6000.5, 121, 6000 - 6.5, 0F, 10F);
                });
                next();
            }
            case 430 -> {
                if (!after(40)) return;
                Angelano a = nearest(mc, Angelano.class, 30);
                if (a != null) {
                    server(sp -> {
                        Entity e = sp.serverLevel().getEntity(a.getId());
                        if (e instanceof Mob m) {
                            m.setNoAi(true);
                            m.moveTo(sp.getX(), sp.getY(), sp.getZ() + 2.5, 180F, 0F);
                            m.setYHeadRot(180F);
                        }
                    });
                }
                next();
            }
            case 431 -> {
                if (!after(10)) return;
                Angelano a = nearest(mc, Angelano.class, 8);
                if (a != null) {
                    look(a.getEyePosition());
                    mc.gameMode.interact(mc.player, a, InteractionHand.MAIN_HAND);
                }
                next();
            }
            case 432 -> {
                if (!after(90)) return;
                check("los angelanos saludan antes de comerciar", mc.screen instanceof DialogueScreen && DialogueScreen.lastNpc.equals("angelano"), DialogueScreen.lastText);
                shot("131_dialogo_angelano");
                if (DialogueScreen.current != null) DialogueScreen.current.testPick(0);
                next();
            }
            case 433 -> {
                if (!(mc.screen instanceof MerchantScreen) && !after(140)) return;
                int offers = mc.screen instanceof MerchantScreen ms ? ms.getMenu().getOffers().size() : 0;
                check("los angelanos tienen sus tratos celestiales", offers >= 6, offers + " tratos");
                waitStart = t;
                next();
            }
            case 434 -> {
                if (!after(10)) return;
                shot("132_tratos_angelano");
                if (mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
                if (mc.screen != null) mc.screen.onClose();
                Angelano a = nearest(mc, Angelano.class, 8);
                if (a != null) {
                    ival = (int) a.getHealth();
                    mc.gameMode.attack(mc.player, a);
                }
                next();
            }
            case 435 -> {
                if (!after(15)) return;
                Angelano a = nearest(mc, Angelano.class, 8);
                check("a los angelanos no se les puede pegar", a != null && (int) a.getHealth() == ival, a == null ? "-" : a.getHealth() + "");
                // el Iron Godlem
                server(sp -> {
                    sp.getInventory().add(new ItemStack(Items.WHEAT, 16));
                    sp.getPersistentData().remove(GodlemQuests.TAG);
                    IronGodlem g = null;
                    for (IronGodlem e : sp.serverLevel().getEntitiesOfClass(IronGodlem.class, sp.getBoundingBox().inflate(40))) g = e;
                    if (g != null) {
                        g.setNoAi(true);
                        g.moveTo(sp.getX(), sp.getY(), sp.getZ() + 4.5, 180F, 0F);
                        g.setYHeadRot(180F);
                        g.yBodyRot = 180F;
                    }
                });
                next();
            }
            case 436 -> {
                if (!after(15)) return;
                IronGodlem g = nearest(mc, IronGodlem.class, 10);
                if (g != null) {
                    look(g.getEyePosition().add(0, -0.8, 0));
                    mc.gameMode.interact(mc.player, g, InteractionHand.MAIN_HAND);
                }
                next();
            }
            case 437 -> {
                if (!after(150)) return;
                check("el Iron Godlem te pide algo de abajo", mc.screen instanceof DialogueScreen && DialogueScreen.lastNpc.equals("godlem"),
                        DialogueScreen.current == null ? "-" : DialogueScreen.current.text());
                check("el dialogo del Godlem no pisa el retrato con sus botones", DialogueScreen.current == null
                        || DialogueScreen.lastButtonsLeft >= DialogueScreen.lastPortraitRight + 4, "botones x=" + DialogueScreen.lastButtonsLeft);
                shot("133_godlem_encargo");
                if (DialogueScreen.current != null) DialogueScreen.current.testPick(0);
                next();
            }
            case 438 -> {
                if (!after(100)) return;
                int feathers = 0;
                for (ItemStack s : mc.player.getInventory().items) if (s.is(SkyContent.ANGEL_FEATHER.get())) feathers += s.getCount();
                check("el Godlem te da objetos del cielo a cambio", feathers >= 6, feathers + " plumas de angel");
                shot("134_godlem_recompensa");
                if (mc.screen != null) mc.screen.onClose();
                // volver: la Puerta de Bajada de la plataforma de llegada
                server(sp -> {
                    survival(sp);
                    BlockPos c = SkyRealm.arrival(sp.serverLevel(), SX, SZ);
                    sp.getPersistentData().remove(SkyRealm.COOLDOWN);
                    tp(sp, sp.serverLevel(), c.getX() + 17.5, SkyRealm.FLOOR - 9, c.getZ() + 0.5, -90F, 0F);
                });
                next();
            }
            case 439 -> {
                if (!after(40)) return;
                shot("135_escaleras_de_bajada");
                server(sp -> {
                    BlockPos c = SkyRealm.arrival(sp.serverLevel(), SX, SZ);
                    tp(sp, sp.serverLevel(), c.getX() + 20.6, SkyRealm.FLOOR - 9, c.getZ() + 0.5, -90F, 0F);
                });
                mc.options.keyUp.setDown(true);
                next();
            }
            case 440 -> {
                if (mc.level.dimension() != Level.OVERWORLD && !after(160)) return;
                mc.options.keyUp.setDown(false);
                waitStart = t;
                next();
            }
            case 441 -> {
                if (!after(60)) return;
                check("bajando por las escaleras y cruzando la Puerta de Bajada se vuelve a lo alto de la escalera", mc.level.dimension() == Level.OVERWORLD
                        && mc.player.getY() > 290, mc.level.dimension().location() + String.format(" y=%.0f", mc.player.getY()));
                shot("136_vuelta_a_la_escalera");
                // ---- animaciones
                server(sp -> {
                    ServerLevel l = sp.server.overworld();
                    creative(sp);
                    for (Entity e : l.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(stage).inflate(30))) e.discard();
                    tp(sp, l, stage.getX() + 0.5, stage.getY() + 1, stage.getZ() - 9.5, 0F, 12F);
                    EntityType<?>[] types = {EntityType.VILLAGER, EntityType.WITCH, EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.PIGLIN, EntityType.ENDERMAN,
                            EntityType.SPIDER, EntityType.IRON_GOLEM, EntityType.WOLF, EntityType.SHEEP, EntityType.HORSE, EntityType.ZOMBIE_VILLAGER};
                    for (int i = 0; i < types.length; i++) {
                        double a = Math.PI * (0.15 + 0.7 * i / (types.length - 1.0));
                        BlockPos at = stage.offset((int) Math.round(Math.cos(a) * -9), 0, (int) Math.round(Math.sin(a) * 7) - 9);
                        Mob m = mob(l, types[i], at, 180F);
                        if (m != null) m.setNoAi(false);
                    }
                    Mob ang = mob(l, SkyContent.ANGELANO.get(), stage.offset(-3, 0, -2), 180F);
                    Mob god = mob(l, SkyContent.GODLEM.get(), stage.offset(3, 0, -1), 180F);
                });
                next();
            }
            case 442 -> {
                if (!after(60)) return;
                List<String> want = List.of("witch", "pillager", "vindicator", "piglin", "enderman", "spider", "iron_golem", "wolf", "sheep", "sheep_fur", "horse",
                        "zombie_villager", "drowned", "stray", "goat", "polar_bear");
                List<String> miss = want.stream().filter(s -> !AnimSetup.SWAPPED.contains(s)).toList();
                check("animaciones nuevas en personas y animales", miss.isEmpty(), "faltan " + miss + " / " + AnimSetup.SWAPPED.size() + " modelos");
                shot("137_animaciones");
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                server(sp -> survival(sp));
                mc.options.keyUp.setDown(true);
                next();
            }
            case 443 -> {
                if (!after(16)) return;
                shot("138_jugador_andando");
                mc.options.keyUp.setDown(false);
                check("el jugador tiene animaciones nuevas", AnimModels2.frames > 0, AnimModels2.frames + " fotogramas");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(sp -> {
                    clearSpawned(sp);
                    Scenes.reset(sp);
                    Scenes.testEnabled = true;
                    Scenes.v4Enabled = true;
                });
                idx = 0;
                next();
            }
            // ---------------- escenas nuevas
            case 444 -> {
                if (!after(10)) return;
                if (idx >= SCENES4.length) {
                    step = 460;
                    return;
                }
                String id = SCENES4[idx];
                flag = false;
                info = "";
                server(sp -> setupScene4(sp, id));
                ival = 0;
                next();
            }
            case 445 -> {
                ival++;
                if (SceneController.active != null) {
                    check("escena " + SCENES4[idx] + ": empieza sola la primera vez", SceneController.active.scene.id.equals(SCENES4[idx]),
                            info + " -> " + SceneController.active.scene.id);
                    next();
                } else if (ival > 400) {
                    check("escena " + SCENES4[idx] + ": empieza sola la primera vez", false, "no empezo (" + info + ", preparado=" + flag + ")");
                    if (SCENES4[idx].equals("sky_realm") || SCENES4[idx].equals("first_boss")) server(SnowsV4ClientTest::clearSpawned);
                    idx++;
                    step = 444;
                    waitStart = t;
                }
            }
            case 446 -> {
                if (!after(60)) return;
                shot("14" + idx + "_escena_" + SCENES4[idx]);
                if (SceneController.active != null) SceneController.active.onClose();
                next();
            }
            case 447 -> {
                if (!after(10)) return;
                if (SCENES4[idx].equals("first_boss")) server(SnowsV4ClientTest::clearSpawned);
                idx++;
                step = 444;
                waitStart = t;
            }
            case 460 -> {
                if (!after(10)) return;
                server(sp -> {
                    Scenes.testEnabled = false;
                    Scenes.v4Enabled = false;
                    sp.server.overworld().setDayTime(6000);
                    if (sp.level().dimension() != Level.OVERWORLD) tp(sp, sp.server.overworld(), base.getX() + 0.5, base.getY() + 60, base.getZ() + 0.5, 0F, 0F);
                    creative(sp);
                });
                next();
            }
            case 461 -> {
                if (!after(30)) return;
                step = 500; // v5
                waitStart = t;
            }
            default -> {
            }
        }
    }

    private SnowsV4ClientTest() {}
}
