package pl.geesio.patchbay.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.cabinet.LinkedMenu;
import pl.geesio.patchbay.platform.Message;
import pl.geesio.patchbay.platform.Wire;

import java.util.List;
import java.util.Optional;

/** Serwer -> klient: wartości, które sonda teraz widzi. */
public record ProbeMetricsPayload(int containerId, BlockPos probe, List<Entry> entries) implements Message {
    public record Entry(Metric metric, Optional<Double> amount) {
        static Entry read(FriendlyByteBuf buffer) {
            return new Entry(Metric.read(buffer), buffer.readBoolean() ? Optional.of(buffer.readDouble()) : Optional.empty());
        }

        void write(FriendlyByteBuf buffer) {
            metric.write(buffer);
            buffer.writeBoolean(amount.isPresent());
            amount.ifPresent(buffer::writeDouble);
        }
    }

    static ProbeMetricsPayload read(FriendlyByteBuf buffer) {
        return new ProbeMetricsPayload(buffer.readVarInt(), buffer.readBlockPos(),
                Wire.readList(buffer, LinkedMenu.MAX_METRICS, Entry::read));
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeBlockPos(probe);
        Wire.writeList(buffer, entries, (b, entry) -> entry.write(b));
    }

    @Override
    public boolean toServer() {
        return false;
    }

    @Override
    public void handle(Player player) {
        ModNetwork.withMenu(player, LinkedMenu.class, containerId, menu -> menu.setMetrics(this));
    }
}
