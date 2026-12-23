package pl.geesio.patchbay.device;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.cabinet.LinkedMenu;
import pl.geesio.patchbay.probe.Source;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.registry.ModMenus;

import java.util.List;

/** Okno monitora: wybór wartości z sond szafy, do której monitor jest podłączony. */
public class MonitorMenu extends LinkedMenu {
    public static final StreamCodec<ByteBuf, List<Source>> SOURCES_CODEC =
            Source.STREAM_CODEC.apply(ByteBufCodecs.list(MonitorBlockEntity.MAX_LINES));

    @Nullable
    private final MonitorBlockEntity monitor;
    private final ContainerLevelAccess access;
    private final List<Source> initialSources;
    private final int capacity;

    /** Konstruktor klienta. */
    public MonitorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        super(ModMenus.MONITOR.get(), id, inventory, null);
        this.monitor = null;
        this.access = ContainerLevelAccess.NULL;
        this.initialSources = SOURCES_CODEC.decode(buffer);
        this.capacity = buffer.readVarInt();
    }

    /**
     * @param monitor róg ekranu
     * @param clicked monitor kliknięty przez gracza; od niego liczy się odległość, bo róg może być daleko
     */
    public MonitorMenu(int id, Inventory inventory, MonitorBlockEntity monitor, BlockPos clicked, CabinetBlockEntity cabinet) {
        super(ModMenus.MONITOR.get(), id, inventory, cabinet);
        this.monitor = monitor;
        this.access = ContainerLevelAccess.create(monitor.getLevel(), clicked);
        this.initialSources = monitor.getSources();
        this.capacity = monitor.getCapacity();
    }

    static void writeOpening(RegistryFriendlyByteBuf buffer, MonitorBlockEntity monitor) {
        SOURCES_CODEC.encode(buffer, monitor.getSources());
        buffer.writeVarInt(monitor.getCapacity());
    }

    /** Ile wartości mieści ekran. */
    public int getCapacity() {
        return capacity;
    }

    /** Wartości wybrane w chwili otwarcia okna. */
    public List<Source> getInitialSources() {
        return initialSources;
    }

    public boolean saveSources(List<Source> sources) {
        if (monitor == null || cabinet == null || !player.mayBuild() || !stillValid(player)
                || sources.size() > MonitorBlockEntity.MAX_LINES) {
            return false;
        }
        monitor.setSources(sources);
        cabinet.evaluate((ServerLevel) player.level());
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.MONITOR.get())
                && (monitor == null || cabinet != null && !monitor.isRemoved() && !cabinet.isRemoved()
                && cabinet.getBlockPos().equals(monitor.getCabinet()));
    }
}
