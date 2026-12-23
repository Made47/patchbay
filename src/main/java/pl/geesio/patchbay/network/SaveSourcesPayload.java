package pl.geesio.patchbay.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.platform.Message;
import pl.geesio.patchbay.probe.Source;

import java.util.List;

/** Klient -> serwer: wartości, które ma pokazywać monitor. */
public record SaveSourcesPayload(int containerId, List<Source> sources) implements Message {
    static SaveSourcesPayload read(FriendlyByteBuf buffer) {
        return new SaveSourcesPayload(buffer.readVarInt(), MonitorMenu.readSources(buffer));
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        MonitorMenu.writeSources(buffer, sources);
    }

    @Override
    public boolean toServer() {
        return true;
    }

    @Override
    public void handle(Player player) {
        ModNetwork.withMenu(player, MonitorMenu.class, containerId, menu -> menu.saveSources(sources));
    }
}
