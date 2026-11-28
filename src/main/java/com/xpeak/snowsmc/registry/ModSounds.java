package com.xpeak.snowsmc.registry;

import com.xpeak.snowsmc.SnowsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, SnowsMod.MODID);

    public static final RegistryObject<SoundEvent> CRAWLER_AMBIENT = sound("entity.crawler.ambient");
    public static final RegistryObject<SoundEvent> CRAWLER_SCREAM = sound("entity.crawler.scream");
    public static final RegistryObject<SoundEvent> CRAWLER_ATTACK = sound("entity.crawler.attack");
    public static final RegistryObject<SoundEvent> CRAWLER_STEP = sound("entity.crawler.step");
    public static final RegistryObject<SoundEvent> CRAWLER_HURT = sound("entity.crawler.hurt");
    public static final RegistryObject<SoundEvent> CRAWLER_DEATH = sound("entity.crawler.death");
    public static final RegistryObject<SoundEvent> CRAWLER_SEE = sound("entity.crawler.see");
    public static final RegistryObject<SoundEvent> ROBOT_CHAINSAW = sound("item.robot.chainsaw");
    public static final RegistryObject<SoundEvent> ROBOT_ROCKET_LAUNCH = sound("item.robot.rocket_launch");
    public static final RegistryObject<SoundEvent> ROBOT_ROCKET_EXPLODE = sound("item.robot.rocket_explode");
    public static final RegistryObject<SoundEvent> ROBOT_NO_AMMO = sound("item.robot.no_ammo");
    public static final RegistryObject<SoundEvent> ROBOT_SHORT_CIRCUIT = sound("item.robot.short_circuit");
    public static final RegistryObject<SoundEvent> ROBOT_EQUIP = sound("item.robot.equip");
    public static final RegistryObject<SoundEvent> ENGINEERING_BUILD = sound("block.engineering_table.build");
    public static final RegistryObject<SoundEvent> HARPOON_FIRE = sound("item.robot.harpoon_fire");
    public static final RegistryObject<SoundEvent> HARPOON_HIT = sound("item.robot.harpoon_hit");
    public static final RegistryObject<SoundEvent> FLAMETHROWER = sound("item.robot.flamethrower");
    public static final RegistryObject<SoundEvent> PORTAL_SHOOT = sound("item.robot.portal_shoot");
    public static final RegistryObject<SoundEvent> PORTAL_OPEN = sound("item.robot.portal_open");
    public static final RegistryObject<SoundEvent> PORTAL_FIZZLE = sound("item.robot.portal_fizzle");
    public static final RegistryObject<SoundEvent> PORTAL_ENTER = sound("item.robot.portal_enter");
    public static final RegistryObject<SoundEvent> EXO_BEAM = sound("item.robot.exo_beam");
    public static final RegistryObject<SoundEvent> ILLUSION_CREATE = sound("item.robot.illusion_create");
    public static final RegistryObject<SoundEvent> CATAPULT_GRAB = sound("item.robot.catapult_grab");
    public static final RegistryObject<SoundEvent> CATAPULT_THROW = sound("item.robot.catapult_throw");
    public static final RegistryObject<SoundEvent> CATAPULT_IMPACT = sound("item.robot.catapult_impact");
    public static final RegistryObject<SoundEvent> TOXIC_GAS = sound("item.robot.toxic_gas");
    public static final RegistryObject<SoundEvent> TESLA_ZAP = sound("item.robot.tesla_zap");
    public static final RegistryObject<SoundEvent> CRYO_BEAM = sound("item.robot.cryo_beam");
    public static final RegistryObject<SoundEvent> DRILL = sound("item.robot.drill");
    public static final RegistryObject<SoundEvent> GRAVITY_GRAB = sound("item.robot.gravity_grab");
    public static final RegistryObject<SoundEvent> GRAVITY_THROW = sound("item.robot.gravity_throw");
    public static final RegistryObject<SoundEvent> SHIELD_HUM = sound("item.robot.shield_hum");
    public static final RegistryObject<SoundEvent> MAGNET_HUM = sound("block.magnet.hum");
    public static final RegistryObject<SoundEvent> MAGNET_ON = sound("item.magnet.on");
    public static final RegistryObject<SoundEvent> MAGNET_OFF = sound("item.magnet.off");
    public static final RegistryObject<SoundEvent> LIMBO_AMBIENT = sound("ambient.limbo.loop");
    public static final RegistryObject<SoundEvent> LIMBO_ENTER = sound("ambient.limbo.enter");
    public static final RegistryObject<SoundEvent> LIMBO_HEARTBEAT = sound("ambient.limbo.heartbeat");
    public static final RegistryObject<SoundEvent> LIMBO_ESCAPE = sound("ambient.limbo.escape");
    public static final RegistryObject<SoundEvent> TOOL_STICK = sound("item.tool.stick");
    public static final RegistryObject<SoundEvent> TOOL_PULL = sound("item.tool.pull");

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(SnowsMod.MODID, name)));
    }

    private ModSounds() {}
}
