package pl.geesio.patchbay.cabinet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.network.CabinetViewPayload;
import pl.geesio.patchbay.network.ProbeMetricsPayload;
import pl.geesio.patchbay.probe.Probes;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.registry.ModMenus;
import pl.geesio.patchbay.rule.Rule;

import java.util.List;
import java.util.Optional;

/** Okno szafy. Nie ma slotów; pilnuje odległości gracza i trzyma dane przysłane z serwera. */
public class CabinetMenu extends AbstractContainerMenu {
    /** Tyle wartości jednej sondy trafia do gracza; resztę znajdzie wyszukiwarką. */
    public static final int MAX_METRICS = 256;
    private static final int SYNC_INTERVAL = 5;

    @Nullable
    private final CabinetBlockEntity cabinet;
    private final Player player;
    private final ContainerLevelAccess access;

    /** Na serwerze: ostatnio wysłany widok. Na kliencie: ostatnio otrzymany. */
    private CabinetView view = CabinetView.EMPTY;
    @Nullable
    private ProbeMetricsPayload metrics;

    /** Konstruktor klienta. */
    public CabinetMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public CabinetMenu(int id, Inventory inventory, @Nullable CabinetBlockEntity cabinet) {
        super(ModMenus.CABINET.get(), id);
        this.cabinet = cabinet;
        this.player = inventory.player;
        this.access = cabinet == null ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(cabinet.getLevel(), cabinet.getBlockPos());
    }

    public CabinetView getView() {
        return view;
    }

    public void setView(CabinetView view) {
        this.view = view;
    }

    /** Wartości ostatnio odpytanej sondy albo null, jeśli odpowiedź jeszcze nie przyszła. */
    @Nullable
    public ProbeMetricsPayload getMetrics() {
        return metrics;
    }

    public void setMetrics(@Nullable ProbeMetricsPayload metrics) {
        this.metrics = metrics;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (view == CabinetView.EMPTY || player.level().getGameTime() % SYNC_INTERVAL == 0) {
            syncView(false, false);
        }
    }

    /** @param reset klient ma przyjąć widok, nawet jeśli pokazuje już nowszą, nieprzyjętą wersję */
    private void syncView(boolean force, boolean reset) {
        if (cabinet == null || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        CabinetView current = cabinet.createView();
        if (force || !current.equals(view)) {
            view = current;
            PacketDistributor.sendToPlayer(serverPlayer, new CabinetViewPayload(containerId, reset, current));
        }
    }

    /**
     * Zapisuje reguły od gracza. Odrzuca je, jeśli gracz nie może budować albo układał je
     * na podstawie nieaktualnej listy (np. ktoś inny edytował szafę w tym samym czasie).
     */
    public boolean saveRules(int baseRevision, List<Rule> rules) {
        boolean accepted = cabinet != null && player.mayBuild() && stillValid(player)
                && baseRevision == cabinet.getRevision()
                && rules.size() <= CabinetBlockEntity.MAX_RULES
                && rules.stream().allMatch(Rule::isValid);
        if (accepted) {
            cabinet.setRules(rules);
            cabinet.evaluate((ServerLevel) player.level());
        }
        syncView(true, !accepted);
        return accepted;
    }

    /** Wysyła graczowi wszystko, co da się teraz odczytać z sondy tej szafy. */
    public void sendMetrics(BlockPos probe) {
        if (cabinet == null || !(player instanceof ServerPlayer serverPlayer) || !stillValid(player)
                || !cabinet.getDevices().contains(probe)) {
            return;
        }
        ServerLevel level = serverPlayer.serverLevel();
        List<ProbeMetricsPayload.Entry> entries = Probes.metrics(level, probe).stream()
                .limit(MAX_METRICS)
                .map(metric -> new ProbeMetricsPayload.Entry(metric, amount(level, probe, metric)))
                .toList();
        PacketDistributor.sendToPlayer(serverPlayer, new ProbeMetricsPayload(containerId, probe, entries));
    }

    private static Optional<Double> amount(ServerLevel level, BlockPos probe, Metric metric) {
        return Probes.read(level, probe, metric) instanceof Reading.Value value
                ? Optional.of(value.amount()) : Optional.empty();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.CABINET.get());
    }
}
