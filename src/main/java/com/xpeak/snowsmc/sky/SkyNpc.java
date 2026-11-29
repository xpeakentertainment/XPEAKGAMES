package com.xpeak.snowsmc.sky;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;

/** Los habitantes del cielo no se pueden atacar (solo /kill o el vacio les afectan). */
public final class SkyNpc {
    public static boolean immune(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    private SkyNpc() {}
}
