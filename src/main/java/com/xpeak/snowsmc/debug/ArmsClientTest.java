package com.xpeak.snowsmc.debug;

import com.xpeak.snowsmc.client.EngineeringTableScreen;
import com.xpeak.snowsmc.client.IllusionScreen;
import com.xpeak.snowsmc.registry.ModBlocks;
import com.xpeak.snowsmc.registry.ModItems;
import com.xpeak.snowsmc.robot.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static com.xpeak.snowsmc.debug.ClientTest.*;

/** Prueba de los brazos nuevos con clics de verdad (pasos 50 en adelante de la prueba del cliente). */
final class ArmsClientTest {
    private static int illusionRetry;
    private static BlockPos a;
    private static double startX;
    private static volatile float huskHp = -1;
    private static BlockPos illusionAt;

    private static ItemStack arm(Item item, int ammo) {
        ItemStack s = new ItemStack(item);
        if (ammo > 0) RobotHelper.setAmmo(s, ammo);
        return s;
    }

    private static void equip(ItemStack left, ItemStack right) {
        server(sp -> {
            ItemStack t = new ItemStack(ModItems.ROBOT_TORSO_BLUE.get());
            RobotHelper.setArm(t, HumanoidArm.LEFT, left);
            RobotHelper.setArm(t, HumanoidArm.RIGHT, right);
            sp.setItemSlot(EquipmentSlot.CHEST, t);
        });
    }

    private static void husk(double x, double z) {
        server(sp -> {
            ServerLevel ow = sp.serverLevel();
            for (Entity e : ow.getAllEntities()) if (e instanceof Husk) e.discard();
            Husk h = EntityType.HUSK.create(ow);
            h.moveTo(x, a.getY(), z, 90.0F, 0.0F);
            h.setNoAi(true);
            h.setPersistenceRequired();
            ow.addFreshEntity(h);
            huskHp = h.getHealth();
        });
    }

    private static Husk serverHusk(ServerLevel ow) {
        for (Entity e : ow.getAllEntities()) if (e instanceof Husk h) return h;
        return null;
    }

    private static void wall(ServerLevel ow, int x0, int x1, int z0, int z1, int h) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int dy = 0; dy < h; dy++)
            ow.setBlock(new BlockPos(x, a.getY() + dy, z), Blocks.STONE.defaultBlockState(), 3);
    }

    private static void tp(double dx, double dz, float yaw, float pitch) {
        server(sp -> sp.connection.teleport(a.getX() + dx, a.getY(), a.getZ() + dz, yaw, pitch));
    }

    static void run(Minecraft mc) {
        switch (step) {
            case 50 -> {
                if (!after(30)) return;
                a = base.offset(0, 14, 40);
                server(sp -> {
                    ServerLevel ow = sp.serverLevel();
                    for (int dx = -15; dx <= 15; dx++) for (int dz = -14; dz <= 14; dz++) {
                        ow.setBlock(new BlockPos(a.getX() + dx, a.getY() - 1, a.getZ() + dz), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                        for (int dy = 0; dy < 8; dy++) ow.setBlock(new BlockPos(a.getX() + dx, a.getY() + dy, a.getZ() + dz), Blocks.AIR.defaultBlockState(), 3);
                    }
                    wall(ow, a.getX() + 14, a.getX() + 14, a.getZ() - 3, a.getZ() + 3, 6);
                    sp.getInventory().clearContent();
                });
                equip(arm(ModItems.ROBOT_ARM_EXO.get(), 600), arm(ModItems.ROBOT_ARM_HARPOON.get(), 0));
                tp(-6.5, 0.5, -90.0F, 0.0F);
                next();
            }
            // ---------------- arpon
            case 51 -> {
                if (!after(40)) return;
                startX = mc.player.getX();
                mc.player.setYRot(-90.0F);
                mc.player.setXRot(0.0F);
                mc.options.keyUse.setDown(true);
                next();
            }
            case 52 -> {
                if (!after(2)) return;
                mc.options.keyUse.setDown(false);
                next();
            }
            case 53 -> {
                if (!after(5)) return;
                shot("27_arpon_tirando");
                next();
            }
            case 54 -> {
                if (!after(35)) return;
                check("arpon (clic derecho de verdad): te arrastra hasta donde se clava", mc.player.getX() - startX > 8.0D,
                        String.format("x %.1f -> %.1f", startX, mc.player.getX()));
                // ---------------- exobrazo
                tp(-6.5, 0.5, -90.0F, 0.0F);
                husk(a.getX() + 4.5D, a.getZ() + 0.5D);
                next();
            }
            case 55 -> {
                if (!after(25)) return;
                mc.player.setYRot(-90.0F);
                mc.player.setXRot(2.0F);
                mc.options.keyAttack.setDown(true);
                next();
            }
            case 56 -> {
                if (!after(25)) return;
                shot("28_exobrazo");
                server(sp -> {
                    Husk h = serverHusk(sp.serverLevel());
                    float hp = h == null || !h.isAlive() ? 0.0F : h.getHealth();
                    check("exobrazo (clic izquierdo de verdad): rayo continuo que dana", hp <= huskHp - 5.0F, String.format("vida %.1f -> %.1f", huskHp, hp));
                });
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.player.setYRot(-62.0F); // de lado, para que el rayo no quede tapado por el propio jugador
                mc.player.setXRot(12.0F);
                next();
            }
            case 57 -> {
                if (!after(10)) return;
                shot("29_exobrazo_tercera");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.keyAttack.setDown(false);
                server(sp -> {
                    int energy = RobotHelper.getAmmo(RobotHelper.getArm(RobotHelper.getTorso(sp), HumanoidArm.LEFT));
                    check("exobrazo: gasta energia", energy < 600, "energia=" + energy);
                });
                // ---------------- lanzallamas
                equip(arm(ModItems.ROBOT_ARM_FLAMETHROWER.get(), 400), arm(ModItems.ROBOT_ARM_CATAPULT.get(), 10));
                tp(-6.5, 0.5, -90.0F, 0.0F);
                husk(a.getX() - 3.5D, a.getZ() + 0.5D);
                next();
            }
            case 58 -> {
                if (!after(25)) return;
                mc.player.setYRot(-90.0F);
                mc.player.setXRot(8.0F);
                mc.options.keyAttack.setDown(true);
                next();
            }
            case 59 -> {
                if (!after(15)) return;
                shot("30_lanzallamas");
                next();
            }
            case 60 -> {
                if (!after(10)) return;
                mc.options.keyAttack.setDown(false);
                server(sp -> {
                    ServerLevel ow = sp.serverLevel();
                    Husk h = serverHusk(ow);
                    boolean burning = h == null || !h.isAlive() || h.getRemainingFireTicks() > 0;
                    float hp = h == null || !h.isAlive() ? 0.0F : h.getHealth();
                    check("lanzallamas (clic izquierdo de verdad): quema", burning && hp < huskHp, String.format("vida %.1f -> %.1f", huskHp, hp));
                    if (h != null) h.discard();
                    for (int dx = -12; dx <= 12; dx++) for (int dz = -6; dz <= 6; dz++) for (int dy = 0; dy < 3; dy++) {
                        BlockPos p = new BlockPos(a.getX() + dx, a.getY() + dy, a.getZ() + dz);
                        if (ow.getBlockState(p).is(Blocks.FIRE)) ow.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    }
                    // bloque para la catapulta, a la altura de los ojos
                    ow.setBlock(new BlockPos(a.getX() - 4, a.getY() + 1, a.getZ()), Blocks.OAK_LOG.defaultBlockState(), 3);
                });
                tp(-6.5, 0.5, -90.0F, 3.0F);
                next();
            }
            // ---------------- catapulta
            case 61 -> {
                if (!after(20)) return;
                mc.player.setYRot(-90.0F);
                mc.player.setXRot(3.0F);
                mc.options.keyUse.setDown(true);
                next();
            }
            case 62 -> {
                if (!after(2)) return;
                mc.options.keyUse.setDown(false);
                next();
            }
            case 63 -> {
                if (!after(10)) return;
                BlockState held = RobotHelper.heldBlock(mc.player);
                check("catapulta (clic derecho de verdad): agarras el bloque", held != null && held.is(Blocks.OAK_LOG), "" + held);
                shot("31_catapulta_agarra");
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                next();
            }
            case 64 -> {
                if (!after(12)) return;
                shot("32_catapulta_tercera");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                husk(a.getX() + 3.5D, a.getZ() + 0.5D);
                next();
            }
            case 65 -> {
                if (!after(20)) return;
                mc.player.setYRot(-90.0F);
                mc.player.setXRot(2.0F);
                mc.options.keyUse.setDown(true);
                next();
            }
            case 66 -> {
                if (!after(2)) return;
                mc.options.keyUse.setDown(false);
                next();
            }
            case 67 -> {
                if (!after(25)) return;
                server(sp -> {
                    ServerLevel ow = sp.serverLevel();
                    Husk h = serverHusk(ow);
                    float hp = h == null || !h.isAlive() ? 0.0F : h.getHealth();
                    check("catapulta: lanzas el bloque y hace mucho dano", hp <= huskHp - 12.0F, String.format("vida %.1f -> %.1f", huskHp, hp));
                    int drops = 0;
                    for (Entity e : ow.getAllEntities())
                        if (e instanceof ItemEntity ie && ie.getItem().is(Items.OAK_LOG) && ie.distanceTo(sp) < 20) drops++;
                    check("catapulta: el bloque se convierte en drop", drops > 0, drops + " drop(s)");
                    if (h != null) h.discard();
                    // ---------------- portales
                    wall(ow, a.getX() - 8, a.getX() - 4, a.getZ() - 6, a.getZ() - 6, 4);
                });
                equip(arm(ModItems.ROBOT_ARM_PORTAL.get(), 10), arm(ModItems.ROBOT_ARM_ILLUSION.get(), 10));
                tp(-5.5, 0.5, 180.0F, 0.0F);
                next();
            }
            case 68 -> {
                if (!after(25)) return;
                mc.player.setYRot(180.0F);
                mc.player.setXRot(0.0F);
                mc.options.keyAttack.setDown(true);
                next();
            }
            case 69 -> {
                if (!after(2)) return;
                mc.options.keyAttack.setDown(false);
                next();
            }
            case 70 -> {
                // primero se gira y despues dispara (como haria una persona)
                if (!after(4)) return;
                mc.player.setYRot(-90.0F);
                mc.player.setXRot(0.0F);
                next();
            }
            case 71 -> {
                if (!after(10)) return;
                mc.options.keyAttack.setDown(true);
                next();
            }
            case 72 -> {
                if (!after(2)) return;
                mc.options.keyAttack.setDown(false);
                next();
            }
            case 73 -> {
                if (!after(12)) return;
                server(sp -> {
                    var reg = PortalRegistry.get(sp.server);
                    check("portales (clic de verdad): dos portales emparejados", reg.of(sp.getUUID()).size() == 2,
                            reg.of(sp.getUUID()).size() + " portales");
                });
                mc.player.setYRot(180.0F);
                mc.player.setXRot(10.0F);
                next();
            }
            case 74 -> {
                if (!after(10)) return;
                shot("33_portales");
                startX = mc.player.getX();
                mc.options.keyUp.setDown(true);
                next();
            }
            case 75 -> {
                // camina hacia el portal de la pared norte: tiene que salir por el de la pared este
                if (mc.player.getX() > a.getX() + 7.0D || t - waitStart > 80) {
                    mc.options.keyUp.setDown(false);
                    check("portales: entras por uno y sales por el otro", mc.player.getX() > a.getX() + 7.0D,
                            String.format("x %.1f -> %.1f (portal de salida en x=%d)", startX, mc.player.getX(), a.getX() + 13));
                    next();
                }
            }
            case 76 -> {
                if (!after(8)) return;
                shot("34_portal_cruzado");
                // ---------------- distorsionador de ilusiones
                server(sp -> sp.getInventory().add(new ItemStack(Items.OAK_PLANKS, 4)));
                tp(-6.5, 4.5, -90.0F, 0.0F);
                mc.options.keyShift.setDown(true);
                next();
            }
            case 77 -> {
                if (!after(20)) return;
                mc.options.keyUse.setDown(true);
                next();
            }
            case 78 -> {
                if (!after(2)) return;
                mc.options.keyUse.setDown(false);
                mc.options.keyShift.setDown(false);
                next();
            }
            case 79 -> {
                if (!after(12)) return;
                boolean open = mc.screen instanceof IllusionScreen;
                check("ilusiones (Mayus + clic de verdad): se abre el menu de bloques", open,
                        mc.screen == null ? "ninguna" : mc.screen.getClass().getSimpleName());
                shot("35_menu_ilusiones");
                if (mc.screen instanceof IllusionScreen is) {
                    int i = is.blocks().indexOf(Items.OAK_PLANKS);
                    check("ilusiones: el menu muestra los bloques de tu inventario con su boton Generar", i >= 0 && is.generateButtons.size() >= 1,
                            is.blocks().size() + " bloques");
                    if (i >= 0 && i < is.generateButtons.size()) is.generateButtons.get(i).onPress();
                    else is.generate(Items.OAK_PLANKS);
                }
                next();
            }
            case 80 -> {
                if (!after(10)) return;
                check("ilusiones: el menu se cierra al pulsar Generar", mc.screen == null, "");
                int px = net.minecraft.util.Mth.floor(mc.player.getX());
                illusionAt = new BlockPos(px + 2, a.getY(), net.minecraft.util.Mth.floor(mc.player.getZ()));
                look(new Vec3(illusionAt.getX() + 0.5D, a.getY(), illusionAt.getZ() + 0.5D));
                next();
            }
            case 81 -> {
                if (!after(4)) return;
                mc.options.keyUse.setDown(true);
                next();
            }
            case 82 -> {
                if (!after(2)) return;
                mc.options.keyUse.setDown(false);
                next();
            }
            case 83 -> {
                if (!after(10)) return;
                look(new Vec3(illusionAt.getX() + 0.5D, a.getY() + 1.0D, illusionAt.getZ() + 0.5D));
                next();
            }
            case 84 -> {
                if (!after(4)) return;
                mc.options.keyUse.setDown(true);
                next();
            }
            case 85 -> {
                if (!after(2)) return;
                mc.options.keyUse.setDown(false);
                next();
            }
            case 86 -> {
                if (!after(12)) return;
                BlockPos lo = illusionAt, hi = illusionAt.above();
                // si el clic no ha llegado (va cargado), se repite una vez
                if (illusionRetry == 0 && !mc.level.getBlockState(hi).is(ModBlocks.ILLUSION_BLOCK.get())) {
                    illusionRetry = 1;
                    step = 83;
                    waitStart = t;
                    return;
                }
                server(sp -> {
                    ServerLevel ow = sp.serverLevel();
                    boolean both = ow.getBlockState(lo).is(ModBlocks.ILLUSION_BLOCK.get()) && ow.getBlockState(hi).is(ModBlocks.ILLUSION_BLOCK.get());
                    BlockState m = ow.getBlockEntity(lo) instanceof IllusionBlockEntity be ? be.getMimic() : null;
                    check("ilusiones (clic de verdad): crea el bloque elegido", both && m != null && m.is(Blocks.OAK_PLANKS),
                            ow.getBlockState(lo) + " / " + ow.getBlockState(hi) + " imita " + m);
                });
                mc.player.setYRot(-90.0F);
                mc.player.setXRot(10.0F);
                next();
            }
            case 87 -> {
                if (!after(8)) return;
                shot("36_ilusion");
                startX = mc.player.getX();
                mc.options.keyUp.setDown(true);
                next();
            }
            case 88 -> {
                if (!after(30)) return;
                mc.options.keyUp.setDown(false);
                check("ilusiones: el bloque ilusorio se atraviesa (no-clip)", mc.player.getX() > illusionAt.getX() + 1.2D,
                        String.format("x %.1f -> %.1f (ilusion en x=%d)", startX, mc.player.getX(), illusionAt.getX()));
                // ---------------- la mesa con paginas
                server(sp -> {
                    sp.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    sp.connection.teleport(base.getX() + 2.5, base.getY(), base.getZ() - 3.5, 180.0F, 30.0F);
                });
                next();
            }
            case 89 -> {
                if (!after(25)) return;
                BlockPos table = base.offset(2, 0, -6);
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(table).add(0, 0.5, 0), Direction.UP, table, false));
                next();
            }
            case 90 -> {
                if (!after(20)) return;
                if (mc.screen instanceof EngineeringTableScreen es) es.setPage(1);
                next();
            }
            case 91 -> {
                if (!after(5)) return;
                check("mesa: pagina de los brazos nuevos", mc.screen instanceof EngineeringTableScreen es && es.getPage() == 1, "");
                shot("37_mesa_brazos");
                if (mc.screen instanceof EngineeringTableScreen es) es.setPage(2);
                next();
            }
            case 92 -> {
                if (!after(5)) return;
                shot("38_mesa_municion");
                mc.setScreen(null);
                next();
            }
            case 93 -> {
                if (!after(20)) return;
                // sigue con la prueba de Snow's MC+
                step = 100;
                waitStart = t;
            }
            default -> {
            }
        }
    }

    private ArmsClientTest() {}
}
