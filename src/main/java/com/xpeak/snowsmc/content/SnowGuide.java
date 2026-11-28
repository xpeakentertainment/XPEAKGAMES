package com.xpeak.snowsmc.content;

import com.xpeak.snowsmc.debug.SelfTest;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Guia de Snow's MC+: un libro escrito que se da al entrar por primera vez y que tambien sale en el menu creativo. */
@Mod.EventBusSubscriber(modid = com.xpeak.snowsmc.SnowsMod.MODID)
public final class SnowGuide {
    private static final String FLAG = "snowsmc_guide_given";

    private static final List<String> PAGES = List.of(
            "§l§2Snow's MC+§r\n\nLa renovación de Minecraft.\n\nEste libro te cuenta todo lo nuevo: animales, gemas, equipo, aldeanos, estructuras y biomas del End.\n\n§8(Pasa la página)",
            "§lAnimales§r\n\nHay más de 70 animales nuevos por todo el mundo: monos, elefantes, rinocerontes, colibríes, cuervos, osos grizzly, hormigas, mosquitos...\n\nAlgunos se domestican con su comida favorita.",
            "§lDomesticar§r\n\n- Mono, chimpancé, orangután: plátano\n- Oso grizzly: frasco de miel\n- Elefante, cebra, avestruz, reno: se pueden montar (clic con la mano vacía)\n\nClic en tu mascota para que se siente (agachado si se puede montar).",
            "§lComida nueva§r\n\nPlátanos, mangos y cocos caen de las hojas de la jungla. Cacahuetes y maíz salen de la hierba. Arándanos de las hojas de abeto.\n\nPan de plátano, ensalada de frutas y carne de venado.",
            "§lGemas§r\n\nRubí, zafiro, topacio, jade y ópalo en el mundo normal; ónice y citrino en el Nether; peridoto en el End.\n\nCon 3 gemas, oro y cuerda se hace un amuleto. Llévalo encima y te da su poder.",
            "§lAmuletos§r\n\nRubí: fuerza\nZafiro: respirar bajo el agua\nTopacio: minar rápido\nJade: suerte y curación\nÓpalo: visión nocturna\nÓnice: resistencia al fuego\nCitrino: velocidad\nPeridoto: caída lenta",
            "§lEquipo nuevo§r\n\nHerramientas y armaduras de cobre, amatista y esmeralda.\n\nSet completo:\n- Cobre: velocidad en tormentas y no te hacen daño los rayos\n- Amatista: prisa\n- Esmeralda: héroe de la aldea",
            "§lAldeanos nuevos§r\n\n- Mineralogista (mesa de mineralogía): cambia minerales y gemas\n- Joyero (banco de joyero): amuletos\n- Cuidador del zoo (comedero): comida y huevos de animales\n- Herborista (caldero de hierbas): pociones",
            "§lEstructuras§r\n\nMundo normal: aldea del pantano, mina de gemas, campamento de safari, torre de los cuervos y templo de los monos.\n\nNether: forja de ónice y altar de ceniza.",
            "§lEl End§r\n\nLas islas exteriores tienen 4 biomas nuevos:\n- Bosque de cristal\n- Pantano del vacío\n- Jardines del End\n- Picos de obsidiana\n\nCada uno con su estructura: observatorio, templo del vacío, ruinas estelares y aguja.",
            "§lBrazos robot§r\n\nEn la mesa de ingeniería puedes fabricar los brazos, incluido el nuevo brazo de gas tóxico: suelta una nube verde que envenena a todo lo que toca.\n\n¡Que lo disfrutes!"
    );

    public static ItemStack create() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "Guía de Snow's MC+");
        tag.putString("author", "Snow");
        tag.putBoolean("resolved", true);
        ListTag pages = new ListTag();
        for (String p : PAGES) pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(p))));
        tag.put("pages", pages);
        return book;
    }

    public static int pageCount() {
        return PAGES.size();
    }

    /** Objeto del menu creativo: al usarlo se convierte en el libro escrito y se abre. */
    public static class GuideItem extends Item {
        public GuideItem() {
            super(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack book = create();
            if (player instanceof ServerPlayer sp) {
                player.setItemInHand(hand, book);
                sp.openItemGui(book, hand);
            }
            return InteractionResultHolder.sidedSuccess(book, level.isClientSide);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (SelfTest.ENABLED || Boolean.getBoolean("snowsmc.clienttest")) return;
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(FLAG)) return;
        persisted.putBoolean(FLAG, true);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        if (!p.getInventory().add(create())) p.drop(create(), false);
        p.sendSystemMessage(Component.translatable("snowsmc.welcome").withStyle(ChatFormatting.AQUA));
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    private SnowGuide() {}
}
