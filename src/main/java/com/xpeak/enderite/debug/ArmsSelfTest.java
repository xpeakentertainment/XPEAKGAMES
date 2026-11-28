package com.xpeak.enderite.debug;

import com.mojang.authlib.GameProfile;
import com.xpeak.enderite.limbo.Limbo;
import com.xpeak.enderite.registry.ModBlocks;
import com.xpeak.enderite.registry.ModItems;
import com.xpeak.enderite.robot.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.List;
import java.util.UUID;

/** Pruebas en el servidor de los 6 brazos nuevos (con jugadores falsos), de su municion y de la mesa. */
final class ArmsSelfTest {
    static final int START = 300;
    private static ServerLevel ow;
    private static int bx = 900, bz = 900, y;
    private static int tc = 2000; // tickCount que se da a los jugadores falsos

    private static FakePlayer fire, harpooner, harpooner2, porter, limboPlayer;
    private static Husk flameNear, flameFar, exoNear, exoBehind, catapultTarget, harpoonTarget;
    private static float flameNearHp, flameFarHp, exoNearHp, exoBehindHp, catapultHp, harpoonHp;
    private static double harpoonStartX, harpoon2StartX;
    private static final UUID[] portals = new UUID[3];
    private static ItemEntity portalItem;

    private static void check(String name, boolean ok, String detail) {
        SelfTest.check(name, ok, detail);
    }

    static void onTick(MinecraftServer server, int tick) {
        int t = tick - START;
        if (t < 0 || t > 200) return;
        if (t == 0) prepare(server);
        if (t == 5) buildPlatform();
        if (t == 8) tableChecks();
        if (t == 10) flamethrowerCheck();
        if (t == 12) exoCheck();
        if (t == 14) illusionCheck();
        if (t == 16) catapultGrabAndThrow();
        if (t == 30) catapultResult();
        if (t == 32) startHarpoon();
        if (t == 70) harpoonResult();
        if (t == 72) portalCheck();
        if (t == 74) portalItemStart();
        if (t == 90) portalItemResult();
        if (t == 92) limboCheck(server);
    }

    private static FakePlayer fake(ServerLevel level, String name, int n) {
        FakePlayer p = FakePlayerFactory.get(level, new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000001" + String.format("%02d", n)), name));
        p.getInventory().clearContent();
        p.setHealth(20.0F);
        return p;
    }

    private static ItemStack torso(Item core, ItemStack left, ItemStack right) {
        ItemStack t = new ItemStack(core);
        if (!left.isEmpty()) RobotHelper.setArm(t, HumanoidArm.LEFT, left);
        if (!right.isEmpty()) RobotHelper.setArm(t, HumanoidArm.RIGHT, right);
        return t;
    }

    private static ItemStack arm(Item item, int ammo) {
        ItemStack a = new ItemStack(item);
        if (ammo > 0) RobotHelper.setAmmo(a, ammo);
        return a;
    }

    private static void prepare(MinecraftServer server) {
        ow = server.overworld();
        for (int cx = (bx - 40) >> 4; cx <= (bx + 48) >> 4; cx++)
            for (int cz = (bz - 32) >> 4; cz <= (bz + 32) >> 4; cz++) {
                ow.setChunkForced(cx, cz, true);
                ow.getChunk(cx, cz);
            }
    }

    private static void buildPlatform() {
        int maxY = ow.getMinBuildHeight();
        for (int dx = -24; dx <= 44; dx += 4) for (int dz = -24; dz <= 20; dz += 4)
            maxY = Math.max(maxY, ow.getHeight(Heightmap.Types.MOTION_BLOCKING, bx + dx, bz + dz));
        y = maxY + 4;
        for (int dx = -22; dx <= 42; dx++) for (int dz = -20; dz <= 16; dz++) {
            ow.setBlock(new BlockPos(bx + dx, y - 1, bz + dz), Blocks.STONE.defaultBlockState(), 2);
            for (int dy = 0; dy < 7; dy++) ow.setBlock(new BlockPos(bx + dx, y + dy, bz + dz), Blocks.AIR.defaultBlockState(), 2);
        }
        SelfTest.note("brazos: plataforma de pruebas en y=" + y);
    }

    private static Husk husk(double x, double z) {
        Husk h = EntityType.HUSK.create(ow);
        h.moveTo(x, y, z, 90.0F, 0.0F);
        h.setNoAi(true);
        h.setPersistenceRequired();
        ow.addFreshEntity(h);
        return h;
    }

    private static void wall(int x0, int x1, int z0, int z1, int h) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int dy = 0; dy < h; dy++)
            ow.setBlock(new BlockPos(x, y + dy, z), Blocks.STONE.defaultBlockState(), 2);
    }

    /** Un clic (o mantener {@code hold} ticks) con el brazo de ese lado. */
    private static void click(FakePlayer p, boolean left, int hold) {
        RobotServer.setInput(p, left, !left);
        for (int i = 0; i < Math.max(1, hold); i++) {
            p.tickCount = tc++;
            RobotServer.tick(p);
        }
        RobotServer.setInput(p, false, false);
        for (int i = 0; i < 12; i++) { // suelta el boton y espera el enfriamiento
            p.tickCount = tc++;
            RobotServer.tick(p);
        }
    }

    // ------------------------------------------------------------------ mesa

    private static void tableChecks() {
        FakePlayer b = fake(ow, "[EnderiteMesa]", 1);
        b.getInventory().add(new ItemStack(Items.IRON_INGOT, 64));
        b.getInventory().add(new ItemStack(Items.REDSTONE, 64));
        for (Item it : new Item[]{Items.CROSSBOW, Items.FLINT_AND_STEEL, Items.ENDER_EYE, Items.PISTON})
            b.getInventory().add(new ItemStack(it));
        b.getInventory().add(new ItemStack(Items.STRING, 6));
        b.getInventory().add(new ItemStack(Items.BLAZE_ROD, 2));
        b.getInventory().add(new ItemStack(Items.OBSIDIAN, 2));
        b.getInventory().add(new ItemStack(Items.DIAMOND, 3));
        b.getInventory().add(new ItemStack(Items.LAPIS_LAZULI, 8));
        b.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 6));
        b.getInventory().add(new ItemStack(Items.GLASS, 3));
        b.getInventory().add(new ItemStack(Items.SLIME_BALL, 3));
        b.getInventory().add(new ItemStack(Items.COAL, 3));
        b.getInventory().add(new ItemStack(Items.BLAZE_POWDER, 1));
        b.getInventory().add(new ItemStack(Items.ENDER_PEARL, 1));
        var menu = new EngineeringTableMenu(2, b.getInventory(), new net.minecraft.world.SimpleContainer(3),
                net.minecraft.world.inventory.ContainerLevelAccess.NULL);
        int armsBuilt = 0;
        for (int i = 5; i <= 10; i++) if (menu.clickMenuButton(b, i)) armsBuilt++;
        Item[] arms = {ModItems.ROBOT_ARM_HARPOON.get(), ModItems.ROBOT_ARM_FLAMETHROWER.get(), ModItems.ROBOT_ARM_PORTAL.get(),
                ModItems.ROBOT_ARM_EXO.get(), ModItems.ROBOT_ARM_ILLUSION.get(), ModItems.ROBOT_ARM_CATAPULT.get()};
        int have = 0;
        for (Item a : arms) if (EngineeringRecipes.count(b.getInventory(), a) == 1) have++;
        check("mesa: fabrica los 6 brazos nuevos", armsBuilt == 6 && have == 6, armsBuilt + " fabricados, " + have + " en el inventario");
        int ammoBuilt = 0;
        for (int i = 11; i <= 15; i++) if (menu.clickMenuButton(b, i)) ammoBuilt++;
        int cells = EngineeringRecipes.count(b.getInventory(), ModItems.PORTAL_CELL.get());
        int springs = EngineeringRecipes.count(b.getInventory(), ModItems.CATAPULT_SPRING.get());
        int carts = EngineeringRecipes.count(b.getInventory(), ModItems.ILLUSION_CARTRIDGE.get());
        check("mesa: fabrica las 5 municiones", ammoBuilt == 5 && EngineeringRecipes.count(b.getInventory(), ModItems.FUEL_CANISTER.get()) == 1
                && cells == 2 && EngineeringRecipes.count(b.getInventory(), ModItems.EXO_BATTERY.get()) == 1 && carts == 4 && springs == 4,
                ammoBuilt + " fabricadas, celulas=" + cells + " cartuchos=" + carts + " muelles=" + springs);

        // carga de municion: cada brazo solo acepta la suya
        BlockPos tablePos = new BlockPos(bx - 20, y, bz - 18);
        ow.setBlock(tablePos, ModBlocks.ENGINEERING_TABLE.get().defaultBlockState(), 3);
        if (ow.getBlockEntity(tablePos) instanceof EngineeringTableBlockEntity be) {
            ItemStack t = torso(ModItems.ROBOT_TORSO_BLUE.get(), new ItemStack(ModItems.ROBOT_ARM_FLAMETHROWER.get()), new ItemStack(ModItems.ROBOT_ARM_EXO.get()));
            be.getContainer().setItem(0, t);
            be.getContainer().setItem(1, new ItemStack(ModItems.FUEL_CANISTER.get(), 3));
            be.process();
            be.getContainer().setItem(1, new ItemStack(ModItems.EXO_BATTERY.get(), 10));
            be.process();
            ItemStack after = be.getContainer().getItem(0);
            int fuel = RobotHelper.getAmmo(RobotHelper.getArm(after, HumanoidArm.LEFT));
            int energy = RobotHelper.getAmmo(RobotHelper.getArm(after, HumanoidArm.RIGHT));
            int leftOver = be.getContainer().getItem(1).getCount();
            check("mesa: carga la municion propia de cada brazo", fuel == 300 && energy == 600 && leftOver == 4,
                    "combustible=" + fuel + " energia=" + energy + " baterias sobrantes=" + leftOver);
            var slot = new EngineeringTableMenu(3, b.getInventory(), be.getContainer(), net.minecraft.world.inventory.ContainerLevelAccess.NULL).getSlot(3);
            check("mesa: el hueco de municion acepta las municiones nuevas", slot.mayPlace(new ItemStack(ModItems.PORTAL_CELL.get()))
                    && slot.mayPlace(new ItemStack(Items.FIREWORK_ROCKET)) && !slot.mayPlace(new ItemStack(Items.DIRT)), "");
        } else {
            check("mesa: carga la municion propia de cada brazo", false, "sin mesa");
        }
    }

    // ------------------------------------------------------------------ lanzallamas

    private static void flamethrowerCheck() {
        fire = fake(ow, "[EnderiteFuego]", 2);
        fire.setItemSlot(EquipmentSlot.CHEST, torso(ModItems.ROBOT_TORSO_BLUE.get(), arm(ModItems.ROBOT_ARM_FLAMETHROWER.get(), 400),
                arm(ModItems.ROBOT_ARM_EXO.get(), 600)));
        fire.moveTo(bx + 0.5D, y, bz + 0.5D, -90.0F, 0.0F); // mirando al este
        flameNear = husk(bx + 3.5D, bz + 0.5D);
        flameFar = husk(bx + 9.5D, bz + 0.5D);
        flameNearHp = flameNear.getHealth();
        flameFarHp = flameFar.getHealth();
        RobotServer.setInput(fire, true, false);
        for (int i = 0; i < 24; i++) {
            fire.tickCount = tc++;
            RobotServer.tick(fire);
        }
        RobotServer.setInput(fire, false, false);
        fire.tickCount = tc++;
        RobotServer.tick(fire);
        int fuel = RobotHelper.getAmmo(RobotHelper.getArm(RobotHelper.getTorso(fire), HumanoidArm.LEFT));
        check("lanzallamas: quema lo que tiene delante", flameNear.getHealth() < flameNearHp - 4.0F && flameNear.getRemainingFireTicks() > 0,
                String.format("vida %.1f -> %.1f, fuego=%d", flameNearHp, flameNear.getHealth(), flameNear.getRemainingFireTicks()));
        check("lanzallamas: alcance de 5 bloques", flameFar.getHealth() >= flameFarHp && flameFar.getRemainingFireTicks() <= 0,
                String.format("a 9 bloques: vida %.1f, fuego=%d", flameFar.getHealth(), flameFar.getRemainingFireTicks()));
        check("lanzallamas: gasta combustible", fuel < 400 && fuel >= 360, "combustible=" + fuel);
        flameNear.discard();
        flameFar.discard();
        for (int dx = 0; dx <= 10; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 0; dy < 3; dy++) {
            BlockPos p = new BlockPos(bx + dx, y + dy, bz + dz);
            if (ow.getBlockState(p).is(Blocks.FIRE)) ow.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    // ------------------------------------------------------------------ exobrazo

    private static void exoCheck() {
        fire.moveTo(bx + 0.5D, y, bz + 0.5D, -90.0F, 0.0F);
        exoNear = husk(bx + 20.5D, bz + 0.5D);
        wall(bx + 25, bx + 25, bz - 2, bz + 2, 4);
        exoBehind = husk(bx + 30.5D, bz + 0.5D);
        exoNearHp = exoNear.getHealth();
        exoBehindHp = exoBehind.getHealth();
        Vec3 end = ExoBeam.trace(ow, fire.getEyePosition(), fire.getLookAngle(), fire);
        check("exobrazo: el rayo llega hasta chocar con un bloque", Math.abs(end.x - (bx + 25.0D)) < 0.05D,
                String.format("fin del rayo x=%.2f (pared en %d)", end.x, bx + 25));
        // hacia el cielo no choca con nada: sigue (el servidor de pruebas solo tiene cargada esta zona; en una partida, todo lo que ves)
        Vec3 sky = ExoBeam.trace(ow, fire.getEyePosition(), new Vec3(0.1, 1.0, 0.05), fire);
        check("exobrazo: alcance infinito (sigue hasta chocar o salir del mundo cargado)", sky.distanceTo(fire.getEyePosition()) > 300.0D,
                String.format("%.0f bloques", sky.distanceTo(fire.getEyePosition())));
        RobotServer.setInput(fire, false, true);
        for (int i = 0; i < 20; i++) {
            fire.tickCount = tc++;
            RobotServer.tick(fire);
        }
        RobotServer.setInput(fire, false, false);
        fire.tickCount = tc++;
        RobotServer.tick(fire);
        int energy = RobotHelper.getAmmo(RobotHelper.getArm(RobotHelper.getTorso(fire), HumanoidArm.RIGHT));
        check("exobrazo: rayo continuo que dana a 20 bloques", exoNear.getHealth() <= exoNearHp - 5.0F,
                String.format("vida %.1f -> %.1f", exoNearHp, exoNear.getHealth()));
        check("exobrazo: no atraviesa paredes", exoBehind.getHealth() >= exoBehindHp, String.format("detras de la pared: %.1f", exoBehind.getHealth()));
        check("exobrazo: gasta energia", energy < 600 && energy >= 570, "energia=" + energy);
        exoNear.discard();
        exoBehind.discard();
    }

    // ------------------------------------------------------------------ ilusiones

    private static void illusionCheck() {
        fire.setItemSlot(EquipmentSlot.CHEST, torso(ModItems.ROBOT_TORSO_BLUE.get(), arm(ModItems.ROBOT_ARM_ILLUSION.get(), 10),
                arm(ModItems.ROBOT_ARM_CATAPULT.get(), 5)));
        fire.getInventory().add(new ItemStack(Items.OAK_PLANKS, 1));
        fire.moveTo(bx + 0.5D, y, bz + 0.5D, -90.0F, 39.0F); // mirando al suelo, 2 bloques al este
        RobotServer.selectIllusion(fire, true, new ResourceLocation("minecraft:dirt")); // no lo lleva: no vale
        boolean refused = RobotHelper.getIllusion(RobotHelper.getArm(RobotHelper.getTorso(fire), HumanoidArm.LEFT)) == null;
        RobotServer.selectIllusion(fire, true, new ResourceLocation("minecraft:oak_planks"));
        ItemStack arm = RobotHelper.getArm(RobotHelper.getTorso(fire), HumanoidArm.LEFT);
        check("ilusiones: solo puedes elegir bloques de tu inventario", refused && RobotHelper.getIllusion(arm) == Blocks.OAK_PLANKS,
                "elegido=" + RobotHelper.getIllusion(arm));
        click(fire, true, 1);
        BlockPos at = new BlockPos(bx + 2, y, bz);
        BlockState s = ow.getBlockState(at);
        boolean isIllusion = s.is(ModBlocks.ILLUSION_BLOCK.get());
        BlockState mimic = ow.getBlockEntity(at) instanceof IllusionBlockEntity be ? be.getMimic() : null;
        check("ilusiones: crea el bloque elegido donde miras", isIllusion && mimic != null && mimic.is(Blocks.OAK_PLANKS),
                s + " imita " + mimic);
        check("ilusiones: el bloque es no-clip (se atraviesa)", isIllusion && s.getCollisionShape(ow, at).isEmpty()
                && !s.getShape(ow, at).isEmpty(), "");
        int ammo = RobotHelper.getAmmo(RobotHelper.getArm(RobotHelper.getTorso(fire), HumanoidArm.LEFT));
        check("ilusiones: gasta un cartucho", ammo == 9, "cartuchos=" + ammo);
        check("ilusiones: no gasta el bloque del inventario", EngineeringRecipes.count(fire.getInventory(), Items.OAK_PLANKS) == 1, "");
        // Una criatura cae a traves de un suelo ilusorio
        BlockPos hole = new BlockPos(bx + 6, y - 1, bz + 6);
        ow.setBlock(hole, Blocks.AIR.defaultBlockState(), 2);
        ow.setBlock(hole.below(), Blocks.AIR.defaultBlockState(), 2);
        ow.setBlock(hole.below(2), Blocks.STONE.defaultBlockState(), 2);
        ow.setBlock(hole, ModBlocks.ILLUSION_BLOCK.get().defaultBlockState(), 3);
        if (ow.getBlockEntity(hole) instanceof IllusionBlockEntity be) be.setMimic(Blocks.STONE.defaultBlockState());
        fallHusk = EntityType.HUSK.create(ow);
        fallHusk.moveTo(hole.getX() + 0.5D, y, hole.getZ() + 0.5D, 0, 0);
        fallHusk.setPersistenceRequired();
        ow.addFreshEntity(fallHusk);
    }

    private static Husk fallHusk;

    // ------------------------------------------------------------------ catapulta

    private static void catapultGrabAndThrow() {
        fire.moveTo(bx + 0.5D, y, bz + 0.5D, 90.0F, 5.0F); // mirando al oeste
        BlockPos target = new BlockPos(bx - 2, y + 1, bz);
        ow.setBlock(target, Blocks.COBBLESTONE.defaultBlockState(), 3);
        click(fire, false, 1);
        ItemStack arm = RobotHelper.getArm(RobotHelper.getTorso(fire), HumanoidArm.RIGHT);
        BlockState held = RobotHelper.getHeld(arm);
        check("catapulta: agarra el bloque que miras", ow.getBlockState(target).isAir() && held != null && held.is(Blocks.COBBLESTONE),
                "mundo=" + ow.getBlockState(target) + " agarrado=" + held);
        check("catapulta: gasta un muelle", RobotHelper.getAmmo(arm) == 4, "muelles=" + RobotHelper.getAmmo(arm));
        fire.moveTo(bx + 0.5D, y, bz + 0.5D, 90.0F, 2.0F);
        catapultTarget = husk(bx - 9.5D, bz + 0.5D);
        catapultHp = catapultTarget.getHealth();
        click(fire, false, 1);
        arm = RobotHelper.getArm(RobotHelper.getTorso(fire), HumanoidArm.RIGHT);
        int thrown = ow.getEntitiesOfClass(ThrownBlockEntity.class, fire.getBoundingBox().inflate(30)).size();
        check("catapulta: lo lanza con el segundo clic", RobotHelper.getHeld(arm) == null && (thrown > 0 || catapultTarget.getHealth() < catapultHp),
                "bloques volando=" + thrown);
    }

    private static void catapultResult() {
        float hp = catapultTarget.isAlive() ? catapultTarget.getHealth() : 0.0F;
        check("catapulta: mucho dano al chocar con una criatura", hp <= catapultHp - 12.0F, String.format("vida %.1f -> %.1f", catapultHp, hp));
        List<ItemEntity> drops = ow.getEntitiesOfClass(ItemEntity.class, catapultTarget.getBoundingBox().inflate(4.0D),
                e -> e.getItem().is(Items.COBBLESTONE));
        check("catapulta: el bloque se convierte en drop", !drops.isEmpty(), drops.size() + " drop(s)");
        for (ItemEntity e : drops) e.discard();
        catapultTarget.discard();
        // la caida a traves del suelo ilusorio
        check("ilusiones: una criatura cae a traves de un suelo ilusorio", fallHusk.getY() < y - 1.5D,
                String.format("y=%.2f (suelo en %d)", fallHusk.getY(), y));
        fallHusk.discard();
    }

    // ------------------------------------------------------------------ arpon

    private static void startHarpoon() {
        harpooner = fake(ow, "[EnderiteArpon]", 3);
        harpooner.setItemSlot(EquipmentSlot.CHEST, torso(ModItems.ROBOT_TORSO_BLUE.get(), ItemStack.EMPTY, new ItemStack(ModItems.ROBOT_ARM_HARPOON.get())));
        harpooner.moveTo(bx + 5.5D, y, bz + 8.5D, -90.0F, 0.0F);
        wall(bx + 18, bx + 18, bz + 6, bz + 10, 5);
        harpoonStartX = harpooner.getX();
        RobotServer.setInput(harpooner, false, true);
        harpooner.tickCount = tc++;
        RobotServer.tick(harpooner);
        RobotServer.setInput(harpooner, false, false);
        harpooner.tickCount = tc++;
        RobotServer.tick(harpooner);
        check("arpon: se dispara", HarpoonEntity.find(harpooner, HumanoidArm.RIGHT) != null, "");

        harpooner2 = fake(ow, "[EnderiteArpon2]", 4);
        harpooner2.setItemSlot(EquipmentSlot.CHEST, torso(ModItems.ROBOT_TORSO_BLUE.get(), new ItemStack(ModItems.ROBOT_ARM_HARPOON.get()), ItemStack.EMPTY));
        harpooner2.moveTo(bx + 5.5D, y, bz - 8.5D, -90.0F, 6.0F);
        harpoonTarget = husk(bx + 13.5D, bz - 8.5D);
        harpoonHp = harpoonTarget.getHealth();
        harpoon2StartX = harpooner2.getX();
        RobotServer.setInput(harpooner2, true, false);
        harpooner2.tickCount = tc++;
        RobotServer.tick(harpooner2);
        RobotServer.setInput(harpooner2, false, false);
    }

    private static void harpoonResult() {
        check("arpon: te arrastra hasta donde se clava (pared a 12 bloques)", harpooner.getX() - harpoonStartX > 8.0D,
                String.format("x %.1f -> %.1f", harpoonStartX, harpooner.getX()));
        check("arpon: al llegar se recoge", HarpoonEntity.find(harpooner, HumanoidArm.RIGHT) == null, "");
        check("arpon: hace un poco de dano a la criatura", harpoonTarget.getHealth() < harpoonHp && harpoonTarget.getHealth() >= harpoonHp - 6.0F,
                String.format("vida %.1f -> %.1f", harpoonHp, harpoonTarget.getHealth()));
        check("arpon: te arrastra hacia la criatura", harpooner2.getX() - harpoon2StartX > 3.0D,
                String.format("x %.1f -> %.1f", harpoon2StartX, harpooner2.getX()));
        harpoonTarget.discard();
        // alcance maximo: 30 bloques
        ItemStack a = new ItemStack(ModItems.ROBOT_ARM_HARPOON.get());
        harpooner.setItemSlot(EquipmentSlot.CHEST, torso(ModItems.ROBOT_TORSO_BLUE.get(), ItemStack.EMPTY, a));
    }

    // ------------------------------------------------------------------ portales

    private static void portalCheck() {
        porter = fake(ow, "[EnderitePortal]", 5);
        porter.setItemSlot(EquipmentSlot.CHEST, torso(ModItems.ROBOT_TORSO_BLUE.get(), arm(ModItems.ROBOT_ARM_PORTAL.get(), 10), ItemStack.EMPTY));
        double px = bx + 0.5D, pz = bz - 12.5D;
        wall(bx + 6, bx + 6, bz - 14, bz - 11, 4);   // A: al este
        wall(bx - 6, bx - 6, bz - 14, bz - 11, 4);   // B: al oeste
        wall(bx - 1, bx + 1, bz - 18, bz - 18, 4);   // C: al norte
        porter.moveTo(px, y, pz, -90.0F, 0.0F);
        click(porter, true, 1);
        porter.moveTo(px, y, pz, 90.0F, 0.0F);
        click(porter, true, 1);
        PortalRegistry reg = PortalRegistry.get(ow.getServer());
        List<PortalRegistry.Entry> two = reg.of(porter.getUUID());
        check("portales: el primero y el segundo se emparejan", two.size() == 2 && reg.partner(porter.getUUID(), two.get(0).id()) != null
                && two.get(0).color() != two.get(1).color(), two.size() + " portales");
        if (two.size() == 2) {
            portals[0] = two.get(0).id();
            portals[1] = two.get(1).id();
        }
        porter.moveTo(px, y, pz, 180.0F, 0.0F);
        click(porter, true, 1);
        List<PortalRegistry.Entry> now = reg.of(porter.getUUID());
        boolean firstGone = portals[0] != null && ow.getEntity(portals[0]) == null;
        boolean secondWithThird = now.size() == 2 && portals[1] != null && now.get(0).id().equals(portals[1]);
        if (now.size() == 2) portals[2] = now.get(1).id();
        check("portales: al lanzar el tercero desaparece el primero y el segundo se une al tercero", firstGone && secondWithThird,
                "primero borrado=" + firstGone + " pareja=" + secondWithThird);
        int ammo = RobotHelper.getAmmo(RobotHelper.getArm(RobotHelper.getTorso(porter), HumanoidArm.LEFT));
        check("portales: cada portal gasta una celula", ammo == 7, "celulas=" + ammo);
        // disparar al aire no gasta
        porter.moveTo(px, y, pz, 0.0F, -80.0F);
        click(porter, true, 1);
        ammo = RobotHelper.getAmmo(RobotHelper.getArm(RobotHelper.getTorso(porter), HumanoidArm.LEFT));
        check("portales: sin superficie no se gasta", ammo == 7 && reg.of(porter.getUUID()).size() == 2, "celulas=" + ammo);
    }

    private static void portalItemStart() {
        // un objeto que entra por el portal 2 (pared oeste, mira al este) sale por el portal 3 (pared norte, mira al sur)
        Entity p2 = portals[1] == null ? null : ow.getEntity(portals[1]);
        if (p2 == null) {
            check("portales: lo que entra por uno sale por el otro", false, "no hay portal 2");
            return;
        }
        portalItem = new ItemEntity(ow, p2.getX() + 0.35D, p2.getY() - 0.4D, p2.getZ(), new ItemStack(Items.GOLD_INGOT));
        portalItem.setDeltaMovement(-0.15D, 0.0D, 0.0D);
        portalItem.setPickUpDelay(200);
        ow.addFreshEntity(portalItem);
    }

    private static void portalItemResult() {
        if (portalItem == null) return;
        Entity p3 = portals[2] == null ? null : ow.getEntity(portals[2]);
        double d = p3 == null ? -1 : portalItem.position().distanceTo(p3.position());
        Entity p2 = portals[1] == null ? null : ow.getEntity(portals[1]);
        double d2 = p2 == null ? 0 : portalItem.position().distanceTo(p2.position());
        check("portales: lo que entra por uno sale por el otro", p3 != null && d < 4.0D && d2 > 4.0D,
                String.format("objeto en %s, portal 3 en %s", portalItem.position(), p3 == null ? "?" : p3.position()));
        portalItem.discard();
    }

    // ------------------------------------------------------------------ Limbo

    private static void limboCheck(MinecraftServer server) {
        ServerLevel limbo = server.getLevel(Limbo.LIMBO);
        if (limbo == null) return;
        limboPlayer = fake(limbo, "[EnderiteLimboRobot]", 6);
        limboPlayer.setItemSlot(EquipmentSlot.CHEST, torso(ModItems.ROBOT_TORSO_BLUE.get(), arm(ModItems.ROBOT_ARM_FLAMETHROWER.get(), 100),
                arm(ModItems.ROBOT_ARM_PORTAL.get(), 5)));
        limboPlayer.moveTo(0.5D, 200.0D, 0.5D, 0.0F, 0.0F);
        RobotServer.setInput(limboPlayer, true, true);
        for (int i = 0; i < 10; i++) {
            limboPlayer.tickCount = tc++;
            RobotServer.tick(limboPlayer);
        }
        RobotServer.setInput(limboPlayer, false, false);
        ItemStack t = RobotHelper.getTorso(limboPlayer);
        check("en el Limbo los brazos robot no funcionan", RobotHelper.getAmmo(RobotHelper.getArm(t, HumanoidArm.LEFT)) == 100
                && RobotHelper.getAmmo(RobotHelper.getArm(t, HumanoidArm.RIGHT)) == 5, "");
    }

    private ArmsSelfTest() {}
}
