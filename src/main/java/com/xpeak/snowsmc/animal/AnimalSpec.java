package com.xpeak.snowsmc.animal;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/** Datos de un animal o mob nuevo (la lista la genera tools/gen_animals.py en {@link AnimalSpecs}). */
public record AnimalSpec(String id, Kind kind, MobCategory category, float width, float height, float modelScale,
                         double health, double speed, double flySpeed, double attack, Behavior behavior,
                         @Nullable String breedFood, @Nullable String tameFood, float rideSpeed,
                         String ambientSound, String hurtSound, String deathSound, float pitch,
                         boolean fireImmune, boolean glow, String spawnRule, String hitEffect, int eggColor1, int eggColor2) {

    public enum Kind {GROUND, FLYING, HOVER, SWIM}

    public enum Behavior {PASSIVE, SKITTISH, NEUTRAL, HOSTILE, HOSTILE_NIGHT}

    public boolean flying() {
        return kind == Kind.FLYING || kind == Kind.HOVER;
    }

    /** Criaturas que viven en el agua (peces, medusas, mantas, pulpos...). */
    public boolean swims() {
        return kind == Kind.SWIM;
    }

    public boolean rideable() {
        return rideSpeed > 0.0F;
    }

    public boolean tameable() {
        return tameFood != null;
    }

    public boolean breedable() {
        return breedFood != null;
    }

    public boolean fights() {
        return attack > 0.0D && (behavior == Behavior.NEUTRAL || behavior == Behavior.HOSTILE || behavior == Behavior.HOSTILE_NIGHT);
    }

    public boolean isMonster() {
        return category == MobCategory.MONSTER;
    }

    @Nullable
    public Ingredient breedIngredient() {
        return ingredient(breedFood);
    }

    @Nullable
    public Ingredient tameIngredient() {
        return ingredient(tameFood);
    }

    @Nullable
    static Ingredient ingredient(@Nullable String s) {
        if (s == null || s.isEmpty()) return null;
        if (s.startsWith("#")) return Ingredient.of(ItemTags.create(new ResourceLocation(s.substring(1))));
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(s));
        return item == null ? null : Ingredient.of(item);
    }

    @Nullable
    static SoundEvent sound(String id) {
        return ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
    }
}
