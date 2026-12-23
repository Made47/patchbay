package pl.geesio.patchbay.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.platform.Message;
import pl.geesio.patchbay.probe.Source;

import java.util.List;

/** Serwer -> klient: wybrane wartości i pojemność ekranu, zaraz po otwarciu okna monitora. */
public record MonitorSourcesPayload(int containerId, int capacity, List<Source> sources) implements Message {
    static MonitorSourcesPayload read(FriendlyByteBuf buffer) {
        return new MonitorSourcesPayload(buffer.readVarInt(), buffer.readVarInt(), MonitorMenu.readSources(buffer));
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeVarInt(capacity);
        MonitorMenu.writeSources(buffer, sources);
    }

    @Override
    public boolean toServer() {
        return false;
    }

    @Override
    public void handle(Player player) {
        ModNetwork.withMenu(player, MonitorMenu.class, containerId, menu -> menu.setInitial(sources, capacity));
    }
}
