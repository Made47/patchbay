package pl.geesio.patchbay.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import pl.geesio.patchbay.cabinet.LinkedMenu;
import pl.geesio.patchbay.platform.Message;

/** Klient -> serwer: prośba o wartości widziane przez sondę. */
public record RequestMetricsPayload(int containerId, BlockPos probe) implements Message {
    static RequestMetricsPayload read(FriendlyByteBuf buffer) {
        return new RequestMetricsPayload(buffer.readVarInt(), buffer.readBlockPos());
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeBlockPos(probe);
    }

    @Override
    public boolean toServer() {
        return true;
    }

    @Override
    public void handle(Player player) {
        ModNetwork.withMenu(player, LinkedMenu.class, containerId, menu -> menu.sendMetrics(probe));
    }
}
