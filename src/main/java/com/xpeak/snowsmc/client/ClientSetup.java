package com.xpeak.snowsmc.client;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.debug.ClientTest;
import com.xpeak.snowsmc.limbo.Limbo;
import com.xpeak.snowsmc.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = SnowsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (ClientTest.ENABLED) MinecraftForge.EVENT_BUS.register(ClientTest.class);
        event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(com.xpeak.snowsmc.registry.ModMenus.ENGINEERING_TABLE.get(), EngineeringTableScreen::new);
            net.minecraft.client.renderer.item.ItemProperties.register(com.xpeak.snowsmc.registry.ModItems.PORTABLE_MAGNET.get(),
                    new net.minecraft.resources.ResourceLocation(com.xpeak.snowsmc.SnowsMod.MODID, "active"),
                    (stack, level, entity, seed) -> com.xpeak.snowsmc.magnet.PortableMagnetItem.isActive(stack) ? 1.0F : 0.0F);
        });
    }

    /** Arenas movedizas: la textura de la arena normal, un pelin mas oscura. */
    public static final int QUICKSAND_TINT = 0xD9D2C4;

    @SubscribeEvent
    public static void blockColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> QUICKSAND_TINT, com.xpeak.snowsmc.registry.ModBlocks.QUICKSAND.get());
        // redstone inalambrica: la antena tiene el color de su canal
        event.register((state, level, pos, tint) -> tint == 0 ? net.minecraft.world.item.DyeColor.byId(state.getValue(com.xpeak.snowsmc.redstone.WirelessBlock.CHANNEL)).getTextColor() : -1,
                com.xpeak.snowsmc.redstone.RedstoneContent.block("wireless_transmitter"), com.xpeak.snowsmc.redstone.RedstoneContent.block("wireless_receiver"));
        // redstone dirigida (brazo de redstone): el mismo rojo que la redstone normal segun su potencia
        event.register((state, level, pos, tint) -> net.minecraft.world.level.block.RedStoneWireBlock.getColorForPower(state.getValue(com.xpeak.snowsmc.robot.RoutedWireBlock.POWER)),
                com.xpeak.snowsmc.robot.RobotArmsV6.ROUTED_WIRE.get());
    }

    @SubscribeEvent
    public static void itemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> QUICKSAND_TINT, com.xpeak.snowsmc.registry.ModItems.QUICKSAND.get());
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        RobotClient.rightModel = new RobotArmModel(event.getEntityModels().bakeLayer(RobotArmModel.RIGHT),
                event.getEntityModels().bakeLayer(RobotArmModel.EXTRA_RIGHT), event.getEntityModels().bakeLayer(RobotArmModel.V2_RIGHT),
                event.getEntityModels().bakeLayer(RobotArmModel.V6_RIGHT));
        RobotClient.leftModel = new RobotArmModel(event.getEntityModels().bakeLayer(RobotArmModel.LEFT),
                event.getEntityModels().bakeLayer(RobotArmModel.EXTRA_LEFT), event.getEntityModels().bakeLayer(RobotArmModel.V2_LEFT),
                event.getEntityModels().bakeLayer(RobotArmModel.V6_LEFT));
        com.xpeak.snowsmc.client.anim.AnimSetup.onAddLayers(event);
        JetpackClient.model = event.getEntityModels().bakeLayer(JetpackClient.LAYER);
        for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer pr) {
                pr.addLayer(new RobotClient.ArmsLayer(pr));
            }
        }
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CRAWLER.get(), CrawlerRenderer::new);
        event.registerEntityRenderer(ModEntities.STUCK_TOOL.get(), StuckToolRenderer::new);
        event.registerEntityRenderer(ModEntities.ROBOT_ROCKET.get(), RobotRocketRenderer::new);
        event.registerEntityRenderer(ModEntities.HARPOON.get(), HarpoonRenderer::new);
        event.registerEntityRenderer(ModEntities.ROBOT_PORTAL.get(), PortalRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_BLOCK.get(), ThrownBlockRenderer::new);
        event.registerBlockEntityRenderer(com.xpeak.snowsmc.registry.ModBlockEntities.ILLUSION.get(), IllusionBlockRenderer::new);
        // v4: habitantes del cielo y la burbuja
        var ang = com.xpeak.snowsmc.sky.Angelano.SPEC;
        event.registerEntityRenderer(com.xpeak.snowsmc.sky.SkyContent.ANGELANO.get(),
                ctx -> new com.xpeak.snowsmc.client.animal.AnimalRenderer<>(ctx, ang.id(), ang.modelScale(), ang.width(), ang.glow()));
        var god = com.xpeak.snowsmc.sky.IronGodlem.SPEC;
        event.registerEntityRenderer(com.xpeak.snowsmc.sky.SkyContent.GODLEM.get(),
                ctx -> new com.xpeak.snowsmc.client.animal.AnimalRenderer<>(ctx, god.id(), god.modelScale(), god.width(), god.glow()));
        event.registerEntityRenderer(com.xpeak.snowsmc.sky.SkyContent.BUBBLE.get(), SkyClient.BubbleRenderer::new);
        // v5: habitantes de Aquaria
        var acu = com.xpeak.snowsmc.aqua.Acualdeano.SPEC;
        event.registerEntityRenderer(com.xpeak.snowsmc.aqua.AquaContent.ACUALDEANO.get(),
                ctx -> new com.xpeak.snowsmc.client.animal.AnimalRenderer<>(ctx, acu.id(), acu.modelScale(), acu.width(), acu.glow()));
        var cg = com.xpeak.snowsmc.aqua.CoralGolem.SPEC;
        event.registerEntityRenderer(com.xpeak.snowsmc.aqua.AquaContent.CORAL_GOLEM.get(),
                ctx -> new com.xpeak.snowsmc.client.animal.AnimalRenderer<>(ctx, cg.id(), cg.modelScale(), cg.width(), cg.glow()));
        for (var spec : com.xpeak.snowsmc.animal.ModAnimals.SPECS.values()) {
            @SuppressWarnings("unchecked")
            net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob> type =
                    (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) com.xpeak.snowsmc.animal.ModAnimals.type(spec.id());
            event.registerEntityRenderer(type, ctx -> new com.xpeak.snowsmc.client.animal.AnimalRenderer(ctx, spec.id(), spec.modelScale(), spec.width(), spec.glow()));
        }
        for (var def : com.xpeak.snowsmc.boss.ModBosses.DEFS.values()) {
            var spec = def.spec();
            @SuppressWarnings("unchecked")
            net.minecraft.world.entity.EntityType<com.xpeak.snowsmc.boss.SnowBoss> type =
                    (net.minecraft.world.entity.EntityType<com.xpeak.snowsmc.boss.SnowBoss>) com.xpeak.snowsmc.boss.ModBosses.type(spec.id());
            event.registerEntityRenderer(type, ctx -> new com.xpeak.snowsmc.client.animal.AnimalRenderer<>(ctx, spec.id(), spec.modelScale(), spec.width(), spec.glow()));
        }
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CrawlerModel.LAYER, CrawlerModel::createLayer);
        event.registerLayerDefinition(RobotArmModel.RIGHT, () -> RobotArmModel.create(true));
        event.registerLayerDefinition(RobotArmModel.LEFT, () -> RobotArmModel.create(false));
        event.registerLayerDefinition(RobotArmModel.EXTRA_RIGHT, () -> RobotArmModel.createExtra(true));
        event.registerLayerDefinition(RobotArmModel.EXTRA_LEFT, () -> RobotArmModel.createExtra(false));
        event.registerLayerDefinition(RobotArmModel.V2_RIGHT, () -> RobotArmModel.createV2(true));
        event.registerLayerDefinition(RobotArmModel.V2_LEFT, () -> RobotArmModel.createV2(false));
        event.registerLayerDefinition(RobotArmModel.V6_RIGHT, () -> RobotArmModel.createV6(true));
        event.registerLayerDefinition(RobotArmModel.V6_LEFT, () -> RobotArmModel.createV6(false));
        event.registerLayerDefinition(HarpoonRenderer.LAYER, HarpoonRenderer::createLayer);
        event.registerLayerDefinition(JetpackClient.LAYER, JetpackClient::createLayer);
        for (String id : new String[]{"angelano", "iron_godlem", "acualdeano", "coral_golem"})
            event.registerLayerDefinition(com.xpeak.snowsmc.client.animal.AnimalModelLoader.layer(id), () -> com.xpeak.snowsmc.client.animal.AnimalModelLoader.load(id));
        for (String id : com.xpeak.snowsmc.animal.ModAnimals.SPECS.keySet())
            event.registerLayerDefinition(com.xpeak.snowsmc.client.animal.AnimalModelLoader.layer(id), () -> com.xpeak.snowsmc.client.animal.AnimalModelLoader.load(id));
        for (String id : com.xpeak.snowsmc.boss.ModBosses.DEFS.keySet())
            event.registerLayerDefinition(com.xpeak.snowsmc.client.animal.AnimalModelLoader.layer(id), () -> com.xpeak.snowsmc.client.animal.AnimalModelLoader.load(id));
    }

    @SubscribeEvent
    public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(Limbo.ID, new LimboEffects());
        event.register(SkyClient.EFFECTS, new SkyClient.Effects());
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "limbo", LimboOverlay::render);
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "robot_hud", RobotClient::renderHud);
        event.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "thirst", ThirstClient::render);
        event.registerAbove(VanillaGuiOverlay.ARMOR_LEVEL.id(), "temperature", TempClient::render);
        event.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "heat_tint", TempClient::renderTint);
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "jetpack_hud", JetpackClient::renderHud);
    }

    private ClientSetup() {}
}
