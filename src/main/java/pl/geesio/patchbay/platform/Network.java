package pl.geesio.patchbay.platform;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import pl.geesio.patchbay.Patchbay;
//? if >=1.20.5 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
//? if neoforge {
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
//?}
//? if forge {
/*import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import pl.geesio.patchbay.platform.client.ClientPlayer;
*///?}
//? if fabric {
/*import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import pl.geesio.patchbay.platform.client.ClientNetwork;
*///?}
//? if fabric && >=1.20.5
/*import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;*/
//? if fabric && <1.20.5 {
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.resources.ResourceLocation;
*///?}

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Wszystkie wiadomości moda idą jednym kanałem, poprzedzone numerem rodzaju. */
public final class Network {
    private Network() {}

    private record Kind<T extends Message>(Class<T> type, Function<FriendlyByteBuf, T> reader) {}

    private static final List<Kind<?>> KINDS = new ArrayList<>();

    /** Kolejność rejestracji musi być taka sama na kliencie i serwerze. */
    public static <T extends Message> void register(Class<T> type, Function<FriendlyByteBuf, T> reader) {
        KINDS.add(new Kind<>(type, reader));
    }

    public static void write(FriendlyByteBuf buffer, Message message) {
        for (int i = 0; i < KINDS.size(); i++) {
            if (KINDS.get(i).type() == message.getClass()) {
                buffer.writeVarInt(i);
                message.write(buffer);
                return;
            }
        }
        throw new IllegalArgumentException("Niezarejestrowana wiadomość: " + message.getClass());
    }

    public static Message read(FriendlyByteBuf buffer) {
        int kind = buffer.readVarInt();
        if (kind < 0 || kind >= KINDS.size()) {
            throw new DecoderException("Nieznany rodzaj wiadomości: " + kind);
        }
        return KINDS.get(kind).reader().apply(buffer);
    }

    /** Wywoływać w głównym wątku. */
    public static void receive(Message message, Player player) {
        if (message.toServer() == player instanceof ServerPlayer) {
            message.handle(player);
        }
    }

    //? if >=1.20.5 {
    public record Envelope(Message message) implements CustomPacketPayload {
        public static final Type<Envelope> TYPE = new Type<>(Patchbay.id("main"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Envelope> CODEC = StreamCodec.of(
                (buffer, envelope) -> Network.write(buffer, envelope.message()),
                buffer -> new Envelope(Network.read(buffer)));

        @Override
        public Type<Envelope> type() {
            return TYPE;
        }
    }
    //?}

    //? if neoforge {
    public static void attach(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playBidirectional(Envelope.TYPE, Envelope.CODEC,
                (envelope, context) -> receive(envelope.message(), context.player())/*? if >=26.1 {*//*, (envelope, context) -> receive(envelope.message(), context.player())*//*?}*/);
    }
    //?}

    //? if forge {
    /*private static final String VERSION = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Patchbay.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private record Envelope(Message message) {}

    public static void attach() {
        CHANNEL.registerMessage(0, Envelope.class, (envelope, buffer) -> write(buffer, envelope.message()),
                buffer -> new Envelope(read(buffer)), (envelope, supplier) -> {
                    var context = supplier.get();
                    context.enqueueWork(() -> receive(envelope.message(),
                            context.getDirection() == NetworkDirection.PLAY_TO_SERVER ? context.getSender() : ClientPlayer.get()));
                    context.setPacketHandled(true);
                });
    }
    *///?}

    //? if fabric && >=1.20.5 {
    /*public static void attach() {
        PayloadTypeRegistry./^? if >=26.1 {^//^serverboundPlay()^//^?} else {^/playC2S()/^?}^/.register(Envelope.TYPE, Envelope.CODEC);
        PayloadTypeRegistry./^? if >=26.1 {^//^clientboundPlay()^//^?} else {^/playS2C()/^?}^/.register(Envelope.TYPE, Envelope.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Envelope.TYPE, (envelope, context) -> receive(envelope.message(), context.player()));
    }
    *///?}

    //? if fabric && <1.20.5 {
    /*public static final ResourceLocation CHANNEL = Patchbay.id("main");

    public static void attach() {
        ServerPlayNetworking.registerGlobalReceiver(CHANNEL, (server, player, handler, buffer, sender) -> {
            Message message = read(buffer);
            server.execute(() -> receive(message, player));
        });
    }

    public static FriendlyByteBuf encode(Message message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        write(buffer, message);
        return buffer;
    }
    *///?}

    public static void toPlayer(ServerPlayer player, Message message) {
        //? if neoforge
        PacketDistributor.sendToPlayer(player, new Envelope(message));
        //? if forge
        /*CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Envelope(message));*/
        //? if fabric && >=1.20.5
        /*ServerPlayNetworking.send(player, new Envelope(message));*/
        //? if fabric && <1.20.5
        /*ServerPlayNetworking.send(player, CHANNEL, encode(message));*/
    }

    public static void toServer(Message message) {
        //? if neoforge && >=26.1
        /*net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Envelope(message));*/
        //? if neoforge && <26.1
        PacketDistributor.sendToServer(new Envelope(message));
        //? if forge
        /*CHANNEL.sendToServer(new Envelope(message));*/
        //? if fabric
        /*ClientNetwork.send(message);*/
    }
}
