package pl.geesio.patchbay.client;

import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.cabinet.CabinetView;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.network.SaveSourcesPayload;
import pl.geesio.patchbay.platform.Network;
import pl.geesio.patchbay.platform.client.Canvas;
import pl.geesio.patchbay.probe.Source;

import java.util.ArrayList;
import java.util.List;

/** Okno monitora: wartości w kolejności wyświetlania, tyle, ile mieści ekran. Zmiany zapisują się od razu. */
public class MonitorScreen extends LinkedScreen<MonitorMenu> {
    private static final int ROW_HEIGHT = 26;
    private static final int ROWS_SHOWN = 6;

    private final List<Source> sources = new ArrayList<>();
    /** Wybrane wartości przychodzą z serwera chwilę po otwarciu okna. */
    private boolean loaded;
    private int scroll;
    private CabinetView shown = CabinetView.EMPTY;

    public MonitorScreen(MonitorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void initMain() {
        shown = menu.getView();
        if (!loaded && menu.getInitialSources() != null) {
            loaded = true;
            sources.addAll(menu.getInitialSources());
        }
        scroll = Mth.clamp(scroll, 0, Math.max(0, rows() - ROWS_SHOWN));
        int fullWidth = imageWidth - 2 * MARGIN;
        int width = rows() > ROWS_SHOWN ? fullWidth - 6 : fullWidth; // miejsce na pasek przewijania
        for (int i = scroll; i < Math.min(sources.size(), scroll + ROWS_SHOWN); i++) {
            int index = i;
            Source source = sources.get(i);
            button(leftPos + MARGIN, rowY(i), width - 24, 20, Component.empty()
                    .append(RuleText.machine(shown.device(source.probe()))).append(": ")
                    .append(ProbeAdapters.name(source.metric())), () -> choose(index));
            button(leftPos + MARGIN + width - 20, rowY(i), 20, 20, Component.literal("×"), () -> {
                sources.remove(index);
                save();
                rebuildWidgets();
            }).setTooltip(Tooltip.create(Component.translatable("gui.patchbay.monitor.remove")));
        }
        if (canAdd() && sources.size() < scroll + ROWS_SHOWN) {
            button(leftPos + MARGIN, rowY(sources.size()), width, 20,
                    Component.translatable("gui.patchbay.monitor.add"), () -> choose(sources.size()));
        }
        button(leftPos + MARGIN, topPos + imageHeight - 28, fullWidth, 20, CommonComponents.GUI_DONE, this::onClose);
    }

    private int rowY(int row) {
        return topPos + TOP + 4 + (row - scroll) * ROW_HEIGHT;
    }

    private boolean canAdd() {
        return loaded && sources.size() < menu.getCapacity();
    }

    /** Wartości i przycisk dodawania. */
    private int rows() {
        return sources.size() + (canAdd() ? 1 : 0);
    }

    @Override
    protected void mainScrolled(int step) {
        scroll += step;
        rebuildWidgets();
    }

    /** Najpierw sonda, potem jej wartość. {@code index} równy liczbie wartości dodaje nową. */
    private void choose(int index) {
        pickProbe(probe -> {
            requestMetrics(probe);
            pickMetric(metric -> {
                set(index, new Source(probe, metric));
                closePicker();
            }, () -> choose(index));
        }, this::closePicker);
    }

    private void set(int index, Source source) {
        if (index < sources.size()) {
            sources.set(index, source);
        } else {
            sources.add(source);
            scroll = rows();
        }
        save();
    }

    private void save() {
        Network.toServer(new SaveSourcesPayload(menu.containerId, List.copyOf(sources)));
    }

    @Override
    protected void mainTick() {
        boolean rebuild = !menu.getView().devices().equals(shown.devices()) || !loaded && menu.getInitialSources() != null;
        shown = menu.getView();
        if (rebuild) {
            rebuildWidgets();
        }
    }

    @Override
    protected void renderMain(Canvas g) {
        text(g, title, MARGIN, 7, imageWidth - 2 * MARGIN, TEXT);
        if (sources.isEmpty()) {
            centered(g, Component.translatable("gui.patchbay.monitor.hint"), 90, TEXT_LIGHT);
        }
        scrollbar(g, TOP + 4, ROWS_SHOWN * ROW_HEIGHT - 6, ROWS_SHOWN, scroll, rows());
    }
}
