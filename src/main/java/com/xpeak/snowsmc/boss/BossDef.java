package com.xpeak.snowsmc.boss;

import com.xpeak.snowsmc.animal.AnimalSpec;

import javax.annotation.Nullable;

/** Un jefe: su ficha de criatura (modelo, vida, tamano...), sus ataques, sus esbirros, el color de su barra y la gema que guarda. */
public record BossDef(AnimalSpec spec, String[] attacks, String[] minions, String bar, @Nullable String gem, int xp) {
    public String id() {
        return spec.id();
    }
}
