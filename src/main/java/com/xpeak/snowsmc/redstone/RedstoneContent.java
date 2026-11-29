package com.xpeak.snowsmc.redstone;

import com.xpeak.snowsmc.registry.ModBlockEntities;
import com.xpeak.snowsmc.registry.ModBlocks;
import com.xpeak.snowsmc.registry.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Todo lo nuevo de redstone: puertas logicas, temporizadores, memorias, contador, inalambrico, sensores y maquinas. */
public final class RedstoneContent {
    public static final Map<String, RegistryObject<Block>> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> ITEMS = new LinkedHashMap<>();
    public static RegistryObject<BlockEntityType<PlacerBlockEntity>> PLACER_BE;
    public static RegistryObject<BlockEntityType<FanBlockEntity>> FAN_BE;
    private static boolean done;

    private static BlockBehaviour.Properties plate() {
        return BlockBehaviour.Properties.of().instabreak().sound(SoundType.STONE).pushReaction(PushReaction.DESTROY)
                .lightLevel(s -> s.hasProperty(BlockStateProperties.POWERED) && s.getValue(BlockStateProperties.POWERED) ? 3 : 0);
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static void reg(String id, Supplier<Block> block) {
        RegistryObject<Block> b = ModBlocks.BLOCKS.register(id, block);
        BLOCKS.put(id, b);
        ITEMS.put(id, ModItems.ITEMS.register(id, () -> new BlockItem(b.get(), new Item.Properties())));
    }

    public static Block block(String id) {
        return BLOCKS.get(id).get();
    }

    public static void init() {
        if (done) return;
        done = true;
        for (LogicGateBlock.Kind k : LogicGateBlock.Kind.values()) reg(k.id + "_gate", () -> new LogicGateBlock(plate(), k));
        reg("timer", () -> new TimerBlock(plate()));
        reg("long_delay", () -> new DelayBlock(plate()));
        reg("pulse_generator", () -> new PulseBlock(plate()));
        reg("toggle", () -> new ToggleBlock(plate()));
        reg("rs_latch", () -> new LatchBlock(plate()));
        reg("counter", () -> new CounterBlock(plate()));
        reg("randomizer", () -> new RandomizerBlock(plate()));
        reg("signal_display", () -> new SignalDisplayBlock(machine().lightLevel(s -> s.getValue(SignalDisplayBlock.LEVEL) > 0 ? 7 : 3)));
        reg("wireless_transmitter", () -> new WirelessBlock(metal().lightLevel(s -> s.getValue(WirelessBlock.POWER) > 0 ? 5 : 0), true));
        reg("wireless_receiver", () -> new WirelessBlock(metal().lightLevel(s -> s.getValue(WirelessBlock.POWER) > 0 ? 5 : 0), false));
        reg("player_detector", () -> new SensorBlock(machine(), SensorBlock.Kind.PLAYER));
        reg("mob_detector", () -> new SensorBlock(machine(), SensorBlock.Kind.MOB));
        reg("weather_sensor", () -> new SensorBlock(machine(), SensorBlock.Kind.WEATHER));
        reg("block_breaker", () -> new BreakerBlock(machine().strength(3.5F)));
        reg("block_placer", () -> new PlacerBlock(machine().strength(3.5F)));
        reg("conveyor_belt", () -> new ConveyorBlock(metal().strength(1.5F).noOcclusion()));
        reg("fan", () -> new FanBlock(metal()));
        PLACER_BE = ModBlockEntities.BLOCK_ENTITIES.register("block_placer",
                () -> BlockEntityType.Builder.of(PlacerBlockEntity::new, block("block_placer")).build(null));
        FAN_BE = ModBlockEntities.BLOCK_ENTITIES.register("fan", () -> BlockEntityType.Builder.of(FanBlockEntity::new, block("fan")).build(null));
    }

    private RedstoneContent() {}
}
