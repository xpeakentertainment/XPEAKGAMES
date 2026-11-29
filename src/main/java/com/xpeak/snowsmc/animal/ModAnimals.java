package com.xpeak.snowsmc.animal;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.registry.ModEntities;
import com.xpeak.snowsmc.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Registro de los animales y mobs nuevos: tipo de entidad, huevo generador, atributos y reglas de aparicion. */
public final class ModAnimals {
    public static final Map<String, AnimalSpec> SPECS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<EntityType<?>>> TYPES = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> EGGS = new LinkedHashMap<>();
    private static final Map<EntityType<?>, AnimalSpec> BY_TYPE = new HashMap<>();
    private static boolean done;

    /** Se llama al principio del constructor del mod (antes de registrar los DeferredRegister). */
    public static void init() {
        if (done) return;
        done = true;
        for (AnimalSpec s : AnimalSpecs.ALL) {
            SPECS.put(s.id(), s);
            RegistryObject<EntityType<?>> type = ModEntities.ENTITIES.register(s.id(), () -> build(s));
            TYPES.put(s.id(), type);
            EGGS.put(s.id(), ModItems.ITEMS.register(s.id() + "_spawn_egg",
                    () -> new ForgeSpawnEggItem(() -> mob(type.get()), s.eggColor1(), s.eggColor2(), new Item.Properties())));
        }
    }

    @SuppressWarnings("unchecked")
    public static EntityType<? extends Mob> mob(EntityType<?> t) {
        return (EntityType<? extends Mob>) t;
    }

    public static EntityType<?> type(String id) {
        return TYPES.get(id).get();
    }

    private static EntityType<?> build(AnimalSpec s) {
        EntityType.Builder<? extends Mob> b;
        if (s.swims()) {
            b = EntityType.Builder.<SnowSwimmer>of(SnowSwimmer::new, s.category());
        } else if (s.isMonster() && s.flying()) {
            b = EntityType.Builder.<SnowFlyingMonster>of(SnowFlyingMonster::new, s.category());
        } else if (s.isMonster()) {
            b = EntityType.Builder.<SnowMonster>of(SnowMonster::new, s.category());
        } else if (s.flying()) {
            b = EntityType.Builder.<SnowFlyingAnimal>of(SnowFlyingAnimal::new, s.category());
        } else {
            b = EntityType.Builder.<SnowAnimal>of(SnowAnimal::new, s.category());
        }
        b.sized(s.width(), s.height()).clientTrackingRange(s.width() > 1.5F ? 10 : 8);
        if (s.fireImmune()) b.fireImmune();
        return b.build(SnowsMod.MODID + ":" + s.id());
    }

    public static AnimalSpec spec(EntityType<?> type) {
        AnimalSpec s = BY_TYPE.get(type);
        if (s == null) {
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
            s = key == null ? null : SPECS.get(key.getPath());
            if (s == null) s = AnimalSpecs.ALL.get(0);
            BY_TYPE.put(type, s);
        }
        return s;
    }

    @SuppressWarnings("unchecked")
    public static void attributes(EntityAttributeCreationEvent event) {
        for (AnimalSpec s : AnimalSpecs.ALL) {
            EntityType<? extends LivingEntity> t = (EntityType<? extends LivingEntity>) type(s.id());
            event.put(t, s.swims() ? SnowSwimmer.attributes(s).build() : s.isMonster() ? SnowMonster.attributes(s).build() : SnowAnimal.attributes(s).build());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void spawnPlacements(SpawnPlacementRegisterEvent event) {
        for (AnimalSpec s : AnimalSpecs.ALL) {
            EntityType t = type(s.id());
            if (s.swims()) {
                event.register(t, SpawnPlacements.Type.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (SpawnPlacements.SpawnPredicate) (et, level, reason, pos, random) -> SnowSwimmer.canSpawn(level, pos),
                        SpawnPlacementRegisterEvent.Operation.REPLACE);
                continue;
            }
            event.register(t, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (SpawnPlacements.SpawnPredicate) (et, level, reason, pos, random) -> canSpawn(s, (ServerLevelAccessor) level, reason, pos, random),
                    SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
    }

    private static boolean canSpawn(AnimalSpec s, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        BlockPos below = pos.below();
        boolean ground = level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)
                || level.getBlockState(below).is(net.minecraft.tags.BlockTags.LEAVES);
        if (!ground) return false;
        if (s.isMonster()) return Monster.isDarkEnoughToSpawn(level, pos, random) || "nether".equals(s.spawnRule());
        return switch (s.spawnRule()) {
            case "night" -> level.getLevel().isNight() || level.getRawBrightness(pos, 0) <= 8;
            case "nether", "end" -> true;
            default -> level.getRawBrightness(pos, 0) > 8;
        };
    }

    private ModAnimals() {}
}
