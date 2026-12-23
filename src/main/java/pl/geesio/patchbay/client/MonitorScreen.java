package pl.geesio.patchbay.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.cabinet.CabinetView;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.network.SaveSourcesPayload;
import pl.geesio.patchbay.probe.Source;

import java.util.ArrayList;
import java.util.List;

/** Okno monitora: do czterech wartości w kolejności wyświetlania. Zmiany zapisują się od razu. */
public class MonitorScreen extends LinkedScreen<MonitorMenu> {
    private final List<Source> sources;
    private CabinetView shown = CabinetView.EMPTY;

    public MonitorScreen(MonitorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        sources = new ArrayList<>(menu.getInitialSources());
    }

    @Override
    protected void initMain() {
        shown = menu.getView();
        int width = imageWidth - 2 * MARGIN;
        for (int i = 0; i < sources.size(); i++) {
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
        if (sources.size() < MonitorBlockEntity.MAX_LINES) {
            button(leftPos + MARGIN, rowY(sources.size()), width, 20,
                    Component.translatable("gui.patchbay.monitor.add"), () -> choose(sources.size()));
        }
        button(leftPos + MARGIN, topPos + imageHeight - 28, width, 20, CommonComponents.GUI_DONE, this::onClose);
    }

    private int rowY(int row) {
        return topPos + TOP + 4 + row * 26;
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
        }
        save();
    }

    private void save() {
        PacketDistributor.sendToServer(new SaveSourcesPayload(menu.containerId, List.copyOf(sources)));
    }

    @Override
    protected void mainTick() {
        boolean rebuild = !menu.getView().devices().equals(shown.devices());
        shown = menu.getView();
        if (rebuild) {
            rebuildWidgets();
        }
    }

    @Override
    protected void renderMain(GuiGraphics g) {
        text(g, title, MARGIN, 7, imageWidth - 2 * MARGIN, TEXT);
        if (sources.isEmpty()) {
            centered(g, Component.translatable("gui.patchbay.monitor.hint"), 90, TEXT_LIGHT);
        }
    }
}
