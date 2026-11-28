package com.xpeak.snowsmc.animal;

/** Cualquier animal o mob de Snow's MC+ (el modelo y el renderizador son comunes). */
public interface SnowCreature {
    AnimalSpec spec();

    /** Para la animacion: esta sentado (domesticado y en espera). */
    default boolean sittingPose() {
        return false;
    }
}
