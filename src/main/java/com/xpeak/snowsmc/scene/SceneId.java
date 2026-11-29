package com.xpeak.snowsmc.scene;

/** Escenas que se ven la primera vez que llegas a un sitio. */
public enum SceneId {
    TRIAL_CHAMBER("trial_chamber"),
    ANCIENT_CITY("ancient_city"),
    NETHER("nether"),
    NETHER_FORTRESS("nether_fortress"),
    END("end"),
    OUTER_END("outer_end"),
    // v4: escenas durante el juego
    VILLAGE("village"),
    FIRST_NIGHT("first_night"),
    DIAMONDS("diamonds"),
    FIRST_BOSS("first_boss"),
    SKY_STAIRWAY("sky_stairway"),
    SKY_REALM("sky_realm"),
    // v5
    KEEPER_VAULT("keeper_vault"),
    AQUARIA("aquaria");

    public final String id;

    SceneId(String id) {
        this.id = id;
    }

    public static SceneId byIndex(int i) {
        SceneId[] v = values();
        return i >= 0 && i < v.length ? v[i] : NETHER;
    }
}
