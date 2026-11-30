package com.xpeak.snowsmc.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Paquetes de la version 4: temperatura, jetpack y dialogos con los NPC. */
public final class V4Network {
    private static SimpleChannel channel;

    static void register(SimpleChannel ch) {
        channel = ch;
        ch.messageBuilder(TempPacket.class, 12, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TempPacket::encode).decoder(TempPacket::decode).consumerMainThread(TempPacket::handle).add();
        ch.messageBuilder(JetThrustPacket.class, 13, NetworkDirection.PLAY_TO_SERVER)
                .encoder(JetThrustPacket::encode).decoder(JetThrustPacket::decode).consumerMainThread(JetThrustPacket::handle).add();
        ch.messageBuilder(DialoguePacket.class, 14, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DialoguePacket::encode).decoder(DialoguePacket::decode).consumerMainThread(DialoguePacket::handle).add();
        ch.messageBuilder(DialogueChoicePacket.class, 15, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DialogueChoicePacket::encode).decoder(DialogueChoicePacket::decode).consumerMainThread(DialogueChoicePacket::handle).add();
        // v6: tamano de las criaturas (brazo maximizador / minimizador)
        ch.messageBuilder(ScalePacket.class, 16, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ScalePacket::encode).decoder(ScalePacket::decode).consumerMainThread(ScalePacket::handle).add();
    }

    private static boolean real(ServerPlayer p) {
        return p != null && !(p instanceof FakePlayer) && p.connection != null;
    }

    // ------------------------------------------------------------------ temperatura

    public static void sendTemp(ServerPlayer p, float body, float target) {
        if (!real(p)) return;
        channel.send(PacketDistributor.PLAYER.with(() -> p), new TempPacket(body, target));
    }

    // ------------------------------------------------------------------ tamano (v6)

    public static void sendScale(net.minecraft.world.entity.Entity e, float scale) {
        if (channel != null) channel.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> e), new ScalePacket(e.getId(), scale));
    }

    public static void sendScaleTo(net.minecraft.server.level.ServerPlayer to, net.minecraft.world.entity.Entity e, float scale) {
        if (channel != null && !(to instanceof net.minecraftforge.common.util.FakePlayer))
            channel.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> to), new ScalePacket(e.getId(), scale));
    }

    public record ScalePacket(int id, float scale) {
        static void encode(ScalePacket p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.id);
            buf.writeFloat(p.scale);
        }

        static ScalePacket decode(FriendlyByteBuf buf) {
            return new ScalePacket(buf.readVarInt(), buf.readFloat());
        }

        static void handle(ScalePacket p, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xpeak.snowsmc.client.V6Client.scale(p.id, p.scale));
            ctx.get().setPacketHandled(true);
        }
    }

    public record TempPacket(float body, float target) {
        static void encode(TempPacket p, FriendlyByteBuf buf) {
            buf.writeFloat(p.body);
            buf.writeFloat(p.target);
        }

        static TempPacket decode(FriendlyByteBuf buf) {
            return new TempPacket(buf.readFloat(), buf.readFloat());
        }

        static void handle(TempPacket p, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xpeak.snowsmc.client.TempClient.set(p.body, p.target));
            ctx.get().setPacketHandled(true);
        }
    }

    // ------------------------------------------------------------------ jetpack

    public static void sendThrust(boolean on) {
        channel.sendToServer(new JetThrustPacket(on));
    }

    public record JetThrustPacket(boolean on) {
        static void encode(JetThrustPacket p, FriendlyByteBuf buf) {
            buf.writeBoolean(p.on);
        }

        static JetThrustPacket decode(FriendlyByteBuf buf) {
            return new JetThrustPacket(buf.readBoolean());
        }

        static void handle(JetThrustPacket p, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) com.xpeak.snowsmc.jetpack.Jetpack.setThrusting(sp, p.on);
            ctx.get().setPacketHandled(true);
        }
    }

    // ------------------------------------------------------------------ dialogos

    /**
     * Abre el dialogo de un NPC en el cliente. npc = clave de los textos (villager.farmer, wandering_trader, angelano, godlem...),
     * variant = saludo elegido, flags: 1 = puede comerciar; para el Godlem quest/count/stage describen su encargo.
     */
    public static void sendDialogue(ServerPlayer p, int entityId, String npc, int variant, int flags, String questItem, int questCount, int quest, int stage) {
        if (!real(p)) return;
        channel.send(PacketDistributor.PLAYER.with(() -> p), new DialoguePacket(entityId, npc, variant, flags, questItem, questCount, quest, stage));
    }

    public record DialoguePacket(int entityId, String npc, int variant, int flags, String questItem, int questCount, int quest, int stage) {
        static void encode(DialoguePacket p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.entityId);
            buf.writeUtf(p.npc, 64);
            buf.writeVarInt(p.variant);
            buf.writeVarInt(p.flags);
            buf.writeUtf(p.questItem, 128);
            buf.writeVarInt(p.questCount);
            buf.writeVarInt(p.quest);
            buf.writeVarInt(p.stage);
        }

        static DialoguePacket decode(FriendlyByteBuf buf) {
            return new DialoguePacket(buf.readVarInt(), buf.readUtf(64), buf.readVarInt(), buf.readVarInt(), buf.readUtf(128), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt());
        }

        static void handle(DialoguePacket p, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xpeak.snowsmc.client.DialogueScreen.open(p.entityId, p.npc, p.variant, p.flags,
                    p.questItem, p.questCount, p.quest, p.stage));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Opciones: 0 = comerciar, 1 = nada gracias / adios, 2 = entregar el encargo del Godlem. */
    public static void sendChoice(int entityId, int choice) {
        channel.sendToServer(new DialogueChoicePacket(entityId, choice));
    }

    public record DialogueChoicePacket(int entityId, int choice) {
        static void encode(DialogueChoicePacket p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.entityId);
            buf.writeVarInt(p.choice);
        }

        static DialogueChoicePacket decode(FriendlyByteBuf buf) {
            return new DialogueChoicePacket(buf.readVarInt(), buf.readVarInt());
        }

        static void handle(DialogueChoicePacket p, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) com.xpeak.snowsmc.dialogue.Dialogues.choose(sp, p.entityId, p.choice);
            ctx.get().setPacketHandled(true);
        }
    }

    private V4Network() {}
}
