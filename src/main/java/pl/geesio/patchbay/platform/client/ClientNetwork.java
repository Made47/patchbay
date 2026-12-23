//? if fabric {
/*package pl.geesio.patchbay.platform.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import pl.geesio.patchbay.platform.Message;
import pl.geesio.patchbay.platform.Network;

/^* Strona klienta w {@link Network}; na serwerze Fabric nie ma tych klas. ^/
public final class ClientNetwork {
    private ClientNetwork() {}

    public static void attach() {
        //? if >=1.20.5
        /^ClientPlayNetworking.registerGlobalReceiver(Network.Envelope.TYPE, (envelope, context) -> Network.receive(envelope.message(), context.player()));^/
        //? if <1.20.5 {
        /^ClientPlayNetworking.registerGlobalReceiver(Network.CHANNEL, (client, handler, buffer, sender) -> {
            Message message = Network.read(buffer);
            client.execute(() -> Network.receive(message, client.player));
        });
        ^///?}
    }

    public static void send(Message message) {
        //? if >=1.20.5
        /^ClientPlayNetworking.send(new Network.Envelope(message));^/
        //? if <1.20.5
        /^ClientPlayNetworking.send(Network.CHANNEL, Network.encode(message));^/
    }
}
*///?}
