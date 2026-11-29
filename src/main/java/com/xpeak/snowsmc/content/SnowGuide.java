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

/** Guia de Snow's MC+: libro escrito que sale en el menu creativo (ya no se da al entrar). */
public final class SnowGuide {
    private static final String FLAG = "snowsmc_guide_given";

    private static final List<String> PAGES = List.of(
            "§l§2SnowMCPlus§r\n\nLa renovación de Minecraft.\n\nEste libro te cuenta todo lo nuevo: animales, gemas, equipo, aldeanos, estructuras y biomas del End.\n\n§8(Pasa la página)",
            "§lAnimales§r\n\nHay más de 70 animales nuevos por todo el mundo: monos, elefantes, rinocerontes, colibríes, cuervos, osos grizzly, hormigas, mosquitos...\n\nAlgunos se domestican con su comida favorita.",
            "§lDomesticar§r\n\nMono, chimpancé, orangután: plátano. Oso grizzly: miel. Elefante: cacahuetes. Cebra y avestruz: maíz. Reno: arándanos.\n\nLos que se montan: clic con la mano vacía. Agachado + clic: sentarse.",
            "§lComida nueva§r\n\nPlátanos, mangos y cocos caen de las hojas de la jungla. Cacahuetes y maíz salen de la hierba. Arándanos de las hojas de abeto.\n\nPan de plátano, ensalada de frutas y carne de venado.",
            "§lGemas§r\n\nRubí, zafiro, topacio, jade y ópalo en el mundo normal; ónice y citrino en el Nether; peridoto en el End.\n\nCon 3 gemas, oro y cuerda se hace un amuleto. Llévalo encima y te da su poder.",
            "§lAmuletos§r\n\nRubí: fuerza\nZafiro: respirar bajo el agua\nTopacio: minar rápido\nJade: suerte y curación\nÓpalo: visión nocturna\nÓnice: resistencia al fuego\nCitrino: velocidad\nPeridoto: caída lenta",
            "§lEquipo nuevo§r\n\nHerramientas y armaduras de cobre, amatista y esmeralda.\n\nSet completo:\n- Cobre: velocidad en tormentas y no te hacen daño los rayos\n- Amatista: prisa\n- Esmeralda: héroe de la aldea",
            "§lAldeanos nuevos§r\n\n- Mineralogista (mesa de mineralogía): cambia minerales y gemas\n- Joyero (banco de joyero): amuletos\n- Cuidador del zoo (comedero): comida y huevos de animales\n- Herborista (caldero de hierbas): pociones",
            "§lEstructuras§r\n\nMundo normal: aldea del pantano, mina de gemas, campamento de safari, torre de los cuervos y templo de los monos.\n\nNether: forja de ónice y altar de ceniza.",
            "§lEl End§r\n\nLas islas exteriores tienen 4 biomas nuevos:\n- Bosque de cristal\n- Pantano del vacío\n- Jardines del End\n- Picos de obsidiana\n\nCada uno con su estructura: observatorio, templo del vacío, ruinas estelares y aguja.",
            "§lBrazos robot§r\n\nEn la mesa de ingeniería puedes fabricar los brazos, incluido el brazo de gas tóxico: suelta una nube verde que envenena a todo lo que toca.",
            "§lBrazos nuevos§r\n\n- Tesla: rayos en cadena\n- Criogénico: congela\n- Taladro: mina 3×3\n- Gravitatorio: agarra y lanza\n- Escudo: barrera de energía",
            "§lBiomas nuevos§r\n\nMundo normal: bosque otoñal, salinas, arboleda fúngica, glaciar y tierras volcánicas.\n\nNether: páramo de sangre, llanuras de ceniza y jungla de esporas.",
            "§lJefes§r\n\nCada bioma nuevo esconde una guarida con un jefe: Titán Glacial, Wyrm de Magma, Guardián del Otoño y Faraón de Sal.\n\nTienen barra de vida y 8 ataques cada uno.",
            "§l§4La historia§r\n\nEn el Nether hay 6 santuarios. En cada uno vive un jefe que guarda una §6Gema del Umbral§r: Ascua, Sangre, Ceniza, Alma, Hueso y Espora.",
            "§l§4El Umbral§r\n\nCon un Ojo del Umbral (ojo de Ender + peridoto + polvo de blaze) busca en el End la §5Ciudadela del Umbral§r.\n\nEn ella está el portal de ladrillos rojos con 6 huecos.",
            "§l§5The Outer End§r\n\nPon las 6 gemas y gira la §dLlave Umbral§r en la cerradura del portal. Al otro lado solo hay una isla... y §4The Voidborn One§r te espera.\n\nPrepárate bien.",
            "§l§9La sed§r\n\nAhora también tienes sed: las gotas encima del hambre. Baja la mitad de rápido que el hambre.\n\nLlena un frasco de agua y bébelo... pero el agua sin purificar puede sentarte mal.",
            "§l§9Agua purificada§r\n\nCocina el frasco de agua en un horno, un ahumador o una hoguera: tendrás agua purificada (6 gotas).\n\n§6Bebida energética§r: agua purificada + azúcar. 10 gotas y velocidad durante un minuto.",
            "§lMás vida§r\n\n- Las antorchas, faroles y lava alumbran si las llevas en la mano.\n- Animaciones nuevas: correr, saltar, comer, mobs y animales.\n- Escenas la primera vez que llegas al Nether, una fortaleza, el End, la Ciudad Antigua, la Cámara de Pruebas y The Outer End.\n\n¡Que lo disfrutes!",
            "§l§cRedstone nueva§r\n\nPuertas lógicas AND, OR, XOR, NAND, NOR, XNOR y NOT: entradas por los lados, salida por delante (la NOT por detrás).\n\nTemporizador, retardo largo, pulsos, interruptor, memoria RS, contador y aleatorio. Clic derecho: configurar.",
            "§l§cMás redstone§r\n\n- Pantalla de señal: muestra el número\n- Emisor y receptor inalámbricos (16 canales)\n- Sensores de jugadores, criaturas y tiempo\n- Rompebloques y colocabloques\n- Cinta transportadora y ventilador",
            "§l§6Temperatura§r\n\nLa barra junto a la armadura. Nublado, lluvia, noche, nieve, agua o altura: frío. Desierto, Nether, fuego o lava: calor.\n\nLa ropa de cuero abriga. El chocolate caliente calienta y el agua fresca refresca.",
            "§l§6Jetpack§r\n\nSe fabrica en la mesa de ingeniería, pero solo no sirve: fusiónalo con un torso robot en la mesa de crafteo.\n\nMantén el salto en el aire para volar. Dura 5 minutos; recárgalo con combustible de jetpack.",
            "§l§bLa Sky Stairway§r\n\nUna escalera enorme que sube hasta el techo del mundo. Arriba está la Puerta del Cielo.\n\nEn el cielo no llueve. Si te caes de las nubes, una burbuja te salva. Solo se vuelve bajando sus escaleras.",
            "§l§bEl cielo§r\n\nAldeas de nubes con §eangelanos§r, que tienen tratos muy buenos, y el §eIron Godlem§r: tráele cosas de abajo y te dará objetos del cielo.\n\nNo se les puede pegar.",
            "§lDiálogos§r\n\nAhora los aldeanos, el vendedor ambulante y la gente del cielo te saludan antes de comerciar: elige Comerciar o Nada, gracias.\n\nAgáchate para ir directo a los tratos.",
            "§l§dLa Llave Umbral§r\n\nEl portal de la Ciudadela tiene ahora una §dCerradura del Umbral§r: hacen falta las 6 gemas y la llave.\n\nLa llave está en la §3Bóveda del Guardián§r, en las cuevas profundas (y=-24 a -38) del mundo normal.",
            "§l§3La Bóveda del Guardián§r\n\nBúscala con la §3Brújula de la Bóveda§r (brújula + pizarra profunda + amatista).\n\nEnciende los 4 braseros (mechero, antorcha o polvo de blaze): el sello cae y despierta el §3Guardián de la Llave§r.",
            "§l§3El Santuario Hundido§r\n\nEn el fondo del mar hay un pozo de 5 bloques de agua con un portal 3x3 al fondo.\n\nTócalo y llegarás a §3Aquaria§r, la dimensión acuática. Para volver, usa el mismo portal por el que llegaste.",
            "§l§3Aquaria§r\n\nCuevas inundadas unidas por túneles. En el techo de los túneles hay bolsas de aire para respirar.\n\n§bAlgas de aire§r: respirar y ver bajo el agua 2 minutos.\n§bCasco burbuja§r: respiras mientras lo llevas puesto.",
            "§l§3Aldeas burbuja§r\n\nCúpulas de membrana: se atraviesan andando, pero el agua no entra. Dentro viven los §bacualdeanos§r (tratos de cosas del mar) y los protege el §dGólem de coral§r.\n\nTambién hay palacios de coral, templos, jardines... y la guarida del §4Kraken§r.",
            "§l§aMobs nuevos§r\n\nNether: polilla de almas, bruto de basalto y diablillo de ceniza.\nEnd: saltacoros, acechador ender y raya del vacío.\nMar: tiburón, medusa, manta raya, caballito de mar y pulpo.\nAquaria: pez linterna, anguila eléctrica y medusa abisal."
    );

    public static ItemStack create() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "Guía de SnowMCPlus");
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

    private SnowGuide() {}
}
