package com.xpeak.snowsmc.boss;

import com.xpeak.snowsmc.SnowsMod;
import com.xpeak.snowsmc.registry.ModEntities;
import com.xpeak.snowsmc.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

/** Registro de los jefes (entidad + huevo para el modo creativo). */
public final class ModBosses {
    public static final Map<String, BossDef> DEFS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<EntityType<?>>> TYPES = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> EGGS = new LinkedHashMap<>();
    private static boolean done;

    public static void init() {
        if (done) return;
        done = true;
        for (BossDef d : BossDefs.ALL) {
            DEFS.put(d.id(), d);
            RegistryObject<EntityType<?>> type = ModEntities.ENTITIES.register(d.id(), () -> build(d));
            TYPES.put(d.id(), type);
            EGGS.put(d.id(), ModItems.ITEMS.register(d.id() + "_spawn_egg",
                    () -> new ForgeSpawnEggItem(() -> mob(type.get()), d.spec().eggColor1(), d.spec().eggColor2(), new Item.Properties())));
        }
    }

    @SuppressWarnings("unchecked")
    static EntityType<? extends Mob> mob(EntityType<?> t) {
        return (EntityType<? extends Mob>) t;
    }

    public static EntityType<?> type(String id) {
        return TYPES.get(id).get();
    }

    private static EntityType<?> build(BossDef d) {
        EntityType.Builder<? extends Mob> b = d.id().equals("voidborn_one")
                ? EntityType.Builder.<VoidbornEntity>of(VoidbornEntity::new, MobCategory.MONSTER)
                : EntityType.Builder.<SnowBoss>of(SnowBoss::new, MobCategory.MONSTER);
        b.sized(d.spec().width(), d.spec().height()).clientTrackingRange(d.id().equals("voidborn_one") ? 16 : 10).fireImmune();
        return b.build(SnowsMod.MODID + ":" + d.id());
    }

    @SuppressWarnings("unchecked")
    public static void attributes(EntityAttributeCreationEvent event) {
        for (BossDef d : BossDefs.ALL)
            event.put((EntityType<? extends LivingEntity>) type(d.id()), SnowBoss.attributes(d).build());
    }

    private ModBosses() {}
}
