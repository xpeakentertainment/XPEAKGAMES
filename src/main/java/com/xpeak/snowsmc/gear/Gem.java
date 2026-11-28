package com.xpeak.snowsmc.gear;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

/** Piedras preciosas nuevas. Cada una tiene su amuleto con su propio efecto. */
public enum Gem {
    RUBY("ruby", "overworld", 0xE0203A),
    SAPPHIRE("sapphire", "overworld", 0x2050E0),
    TOPAZ("topaz", "overworld", 0xF0A020),
    JADE("jade", "overworld", 0x20B060),
    OPAL("opal", "overworld", 0xD8E8F0),
    ONYX("onyx", "nether", 0x202028),
    CITRINE("citrine", "nether", 0xF0D040),
    PERIDOT("peridot", "end", 0x90D030);

    public final String id;
    public final String dimension;
    public final int color;

    Gem(String id, String dimension, int color) {
        this.id = id;
        this.dimension = dimension;
        this.color = color;
    }

    /** Efecto que da su amuleto mientras lo llevas encima. */
    public MobEffect effect() {
        return switch (this) {
            case RUBY -> MobEffects.DAMAGE_BOOST;
            case SAPPHIRE -> MobEffects.CONDUIT_POWER;
            case TOPAZ -> MobEffects.DIG_SPEED;
            case JADE -> MobEffects.LUCK;
            case OPAL -> MobEffects.NIGHT_VISION;
            case ONYX -> MobEffects.FIRE_RESISTANCE;
            case CITRINE -> MobEffects.MOVEMENT_SPEED;
            case PERIDOT -> MobEffects.SLOW_FALLING;
        };
    }

    public boolean overworld() {
        return dimension.equals("overworld");
    }
}
