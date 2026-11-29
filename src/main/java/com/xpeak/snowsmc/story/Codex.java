package com.xpeak.snowsmc.story;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Codice del Umbral: el libro que hay en los atriles de la Ciudadela y cuenta la historia del final. */
public final class Codex {
    public static final List<String> PAGES = List.of(
            "§l§4Códice del Umbral§r\n\nQuien lea esto ha llegado más lejos que ningún otro.\n\nEl dragón no era el final. Solo era el guardián de la puerta de fuera.",
            "§lEl Umbral§r\n\nMás allá del End hay otro lugar: §5The Outer End§r. Una sola isla flotando en la nada.\n\nAllí duerme §4The Voidborn One§r, el que nació del vacío.",
            "§lLas seis gemas§r\n\nLos antiguos sellaron el portal con seis gemas y las repartieron por el Nether, cada una vigilada por un señor:",
            "§6Ascua§r - Señor de la Brasa\n§4Sangre§r - Reina de Sangre\n§7Ceniza§r - Coloso de Ceniza\n§bAlma§r - Segador de Almas\n§fHueso§r - Rey Osario\n§2Espora§r - Madre Espora",
            "§lEl portal§r\n\nEn esta ciudadela está el marco de ladrillos del Umbral. Cada hueco espera su gema.\n\nCuando las seis brillen y la Llave Umbral gire en su cerradura, el portal se abrirá.",
            "§lLa Llave Umbral§r\n\nLa llave no está aquí. Los antiguos la escondieron lejos del fuego: en la §3Bóveda del Guardián§r, en las cuevas más profundas del mundo normal.\n\nEnciende sus cuatro braseros y el sello se romperá... y el Guardián despertará.",
            "§lAdvertencia§r\n\nEs más grande que el dragón. Domina más de treinta formas de destruirte. Llama a los cristales del End para curarse.\n\nCuando parezca vencido, será cuando más peligroso sea.",
            "§lConsejo§r\n\nLleva armadura fuerte, pociones, comida y bloques. Rompe los cristales en cuanto aparezcan.\n\nY no te quedes quieto.\n\n§8- El último guardián"
    );

    public static ItemStack create() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "Códice del Umbral");
        tag.putString("author", "El último guardián");
        tag.putBoolean("resolved", true);
        ListTag pages = new ListTag();
        for (String p : PAGES) pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(p))));
        tag.put("pages", pages);
        return book;
    }

    private Codex() {}
}
