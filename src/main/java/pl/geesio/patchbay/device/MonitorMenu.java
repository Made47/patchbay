package pl.geesio.patchbay.device;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.cabinet.LinkedMenu;
import pl.geesio.patchbay.platform.Wire;
import pl.geesio.patchbay.probe.Source;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.registry.ModMenus;

import java.util.List;

/** Okno monitora: wybór wartości z sond szafy, do której monitor jest podłączony. */
public class MonitorMenu extends LinkedMenu {
    public static void writeSources(FriendlyByteBuf buffer, List<Source> sources) {
        Wire.writeList(buffer, sources, (b, source) -> source.write(b));
    }

    public static List<Source> readSources(FriendlyByteBuf buffer) {
        return Wire.readList(buffer, MonitorBlockEntity.MAX_LINES, Source::read);
    }

    @Nullable
    private final MonitorBlockEntity monitor;
    private final ContainerLevelAccess access;
    @Nullable
    private List<Source> initialSources;
    private int capacity;

    /** Konstruktor klienta. */
    public MonitorMenu(int id, Inventory inventory) {
        super(ModMenus.MONITOR.get(), id, inventory, null);
        this.monitor = null;
        this.access = ContainerLevelAccess.NULL;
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

    /** Klient dostaje je osobnym pakietem zaraz po otwarciu okna. */
    public void setInitial(List<Source> sources, int capacity) {
        this.initialSources = sources;
        this.capacity = capacity;
    }

    /** Ile wartości mieści ekran. */
    public int getCapacity() {
        return capacity;
    }

    /** Wartości wybrane w chwili otwarcia okna; null, dopóki klient ich nie dostanie. */
    @Nullable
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
