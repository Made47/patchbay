package pl.geesio.patchbay.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapter;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.cabinet.CabinetView;
import pl.geesio.patchbay.cabinet.LinkedMenu;
import pl.geesio.patchbay.network.ProbeMetricsPayload;
import pl.geesio.patchbay.network.RequestMetricsPayload;
import pl.geesio.patchbay.platform.Network;
import pl.geesio.patchbay.platform.client.BaseScreen;
import pl.geesio.patchbay.platform.client.Canvas;
import pl.geesio.patchbay.registry.ModBlocks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Wspólna część okien szafy i monitora: tło, teksty oraz wybór sondy, wartości i przekaźnika z wyszukiwarką.
 * Okno pokazuje albo swój główny widok (metody main), albo listę wyboru.
 */
public abstract class LinkedScreen<M extends LinkedMenu> extends BaseScreen<M> {
    private record Option(ItemStack icon, Component label, Component detail, Runnable pick) {}

    /**
     * @param onDrop co zrobić z wartością przeciągniętą z JEI, REI lub EMI; null, gdy lista nie wybiera wartości
     * @param back   co zrobić po rezygnacji z wyboru
     */
    private record Picker(Component title, Component empty, Supplier<List<Option>> options,
                          @Nullable Consumer<Metric> onDrop, Runnable back) {}

    private record DropTarget(Rect2i area, Consumer<Metric> onDrop) {}

    protected static final int MARGIN = 8;
    protected static final int TOP = 20;
    protected static final int TEXT = 0xFF303030;
    protected static final int TEXT_LIGHT = 0xFF707070;
    protected static final int TEXT_ERROR = 0xFFB3261E;
    private static final int OPTION_HEIGHT = 18;
    private static final int OPTIONS_SHOWN = 8;
    private static final int MAX_OPTIONS = 200;

    @Nullable
    private Picker picker;
    @Nullable
    private DropTarget dropTarget;
    private String search = "";
    private int optionScroll;
    private List<Option> options = List.of();
    @Nullable
    private EditBox searchBox;
    private CabinetView pickerView = CabinetView.EMPTY;
    @Nullable
    private ProbeMetricsPayload pickerMetrics;

    protected LinkedScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 276, 214);
    }

    // ---------- główny widok ----------

    protected abstract void initMain();

    /** Współrzędne względem rogu okna. */
    protected abstract void renderMain(Canvas g);

    protected void renderMainBg(Canvas g, int mouseX, int mouseY) {}

    protected void renderMainTooltip(Canvas g, int mouseX, int mouseY) {}

    protected void mainTick() {}

    /** Esc: true, jeśli widok sam się cofnął i okno ma zostać otwarte. */
    protected boolean mainBack() {
        return false;
    }

    /** Enter w polu tekstowym. */
    protected void mainEnter() {}

    /** Lewy klik poza przyciskami. */
    protected void mainClicked(double mouseX, double mouseY) {}

    protected void mainScrolled(int step) {}

    // ---------- wybór z listy ----------

    protected final void pickProbe(Consumer<BlockPos> onPick, Runnable back) {
        pick("gui.patchbay.choose_probe", "gui.patchbay.no_probes", () -> deviceOptions(ModBlocks.PROBE.get(), onPick), null, back);
    }

    protected final void pickRelay(Consumer<BlockPos> onPick, Runnable back) {
        pick("gui.patchbay.choose_relay", "gui.patchbay.no_relays", () -> deviceOptions(ModBlocks.RELAY.get(), onPick), null, back);
    }

    /** Wartości sondy, o którą wcześniej zapytało {@link #requestMetrics}. */
    protected final void pickMetric(Consumer<Metric> onPick, Runnable back) {
        pick("gui.patchbay.choose_metric", "gui.patchbay.nothing_found", () -> metricOptions(onPick), onPick, back);
    }

    private void pick(String title, String empty, Supplier<List<Option>> source,
                      @Nullable Consumer<Metric> onDrop, Runnable back) {
        picker = new Picker(Component.translatable(title), Component.translatable(empty), source, onDrop, back);
        search = "";
        optionScroll = 0;
        rebuildWidgets();
    }

    protected final void closePicker() {
        picker = null;
        rebuildWidgets();
    }

    protected final void requestMetrics(@Nullable BlockPos probe) {
        menu.setMetrics(null);
        if (probe != null) {
            Network.toServer(new RequestMetricsPayload(menu.containerId, probe));
        }
    }

    protected final List<CabinetView.Device> devices(Block block) {
        return menu.getView().devices().stream().filter(device -> device.block() == block).toList();
    }

    private void updateOptions(Picker picker) {
        pickerView = menu.getView();
        pickerMetrics = menu.getMetrics();
        options = picker.options().get().stream()
                .filter(option -> matches(option.label().getString() + " " + option.detail().getString()))
                .limit(MAX_OPTIONS).toList();
        optionScroll = Mth.clamp(optionScroll, 0, Math.max(0, options.size() - OPTIONS_SHOWN));
    }

    private boolean matches(String text) {
        return text.toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT));
    }

    private List<Option> deviceOptions(Block block, Consumer<BlockPos> onPick) {
        return devices(block).stream()
                .map(device -> new Option(RuleText.machineIcon(device), RuleText.machine(device),
                        RuleText.position(device.pos()), () -> onPick.accept(device.pos())))
                .toList();
    }

    /** Najpierw to, co sonda widzi, a przy szukaniu także reszta wartości z tych samych adapterów. */
    private List<Option> metricOptions(Consumer<Metric> onPick) {
        ProbeMetricsPayload metrics = menu.getMetrics();
        if (metrics == null) {
            return List.of();
        }
        Map<Metric, Component> found = new LinkedHashMap<>();
        for (ProbeMetricsPayload.Entry entry : metrics.entries()) {
            found.put(entry.metric(), Component.literal(entry.amount().map(RuleText::number).orElse("")));
        }
        if (!search.isBlank()) {
            List<ResourceLocation> adapters = found.keySet().stream().map(Metric::adapter).distinct().toList();
            for (ResourceLocation adapter : adapters) {
                ProbeAdapters.knownMetrics(adapter).forEach(metric -> found.putIfAbsent(metric, Component.empty()));
            }
        }
        List<Option> result = new ArrayList<>(found.size());
        found.forEach((metric, amount) -> result.add(new Option(ProbeAdapters.icon(metric), ProbeAdapters.name(metric),
                amount, () -> onPick.accept(metric))));
        return result;
    }

    // ---------- przeciąganie z JEI, REI i EMI ----------

    /** Wywoływać przy budowaniu widoku. Wartość pochodzi z sondy, o którą zapytało {@link #requestMetrics}. */
    protected final void acceptDrops(Rect2i area, Consumer<Metric> onDrop) {
        dropTarget = new DropTarget(area, onDrop);
    }

    /** Miejsce, na które można teraz upuścić składnik, albo null. Rodzaje: {@link ProbeAdapter#metricFor}. */
    @Nullable
    public final Rect2i dropArea(Object content) {
        return dropTarget != null && droppedMetric(content) != null ? dropTarget.area() : null;
    }

    public final boolean drop(Object content) {
        Metric metric = droppedMetric(content);
        if (dropTarget == null || metric == null) {
            return false;
        }
        dropTarget.onDrop().accept(metric);
        return true;
    }

    /** Najpierw wartość, którą sonda teraz widzi, potem pierwszy jej adapter, który zna ten składnik. */
    @Nullable
    private Metric droppedMetric(Object content) {
        ProbeMetricsPayload metrics = menu.getMetrics();
        if (metrics == null) {
            return null;
        }
        List<Metric> visible = metrics.entries().stream().map(ProbeMetricsPayload.Entry::metric).toList();
        List<Metric> candidates = visible.stream().map(Metric::adapter).distinct()
                .map(adapter -> ProbeAdapters.metricFor(adapter, content)).filter(Objects::nonNull).toList();
        return candidates.stream().filter(visible::contains).findFirst()
                .orElse(candidates.isEmpty() ? null : candidates.get(0));
    }

    // ---------- przyciski ----------

    @Override
    protected final void init() {
        super.init();
        searchBox = null;
        dropTarget = null;
        if (picker == null) {
            initMain();
        } else {
            initPicker(picker);
        }
    }

    private void initPicker(Picker picker) {
        if (picker.onDrop() != null) {
            acceptDrops(new Rect2i(leftPos, topPos, imageWidth, imageHeight), picker.onDrop());
        }
        Component hint = Component.translatable("gui.patchbay.search");
        searchBox = editBox(leftPos + MARGIN, topPos + TOP, imageWidth - 2 * MARGIN, 16, hint, hint, search, text -> true, text -> {
            search = text;
            optionScroll = 0;
            updateOptions(picker);
        });
        setInitialFocus(searchBox);
        button(leftPos + MARGIN, topPos + imageHeight - 24, imageWidth - 2 * MARGIN, 18,
                CommonComponents.GUI_BACK, picker.back());
        updateOptions(picker);
    }

    protected final Button button(int x, int y, int width, int height, Component label, Runnable action) {
        return addRenderableWidget(Button.builder(label, b -> action.run()).bounds(x, y, width, height).build());
    }

    // ---------- odświeżanie i wejście ----------

    @Override
    protected final void containerTick() {
        super.containerTick();
        if (picker == null) {
            mainTick();
        } else if (menu.getView() != pickerView || menu.getMetrics() != pickerMetrics) {
            updateOptions(picker);
        }
    }

    @Override
    protected final Key onKey(int key) {
        if (key == InputConstants.KEY_ESCAPE) {
            if (picker != null) {
                picker.back().run();
                return Key.HANDLED;
            }
            return mainBack() ? Key.HANDLED : Key.DEFAULT;
        }
        if (!(getFocused() instanceof EditBox box) || !box.canConsumeInput() || key == InputConstants.KEY_TAB) {
            return Key.DEFAULT;
        }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            if (picker == null) {
                mainEnter();
            } else if (!options.isEmpty()) {
                options.get(0).pick().run();
            }
            return Key.HANDLED;
        }
        return Key.TYPED;
    }

    @Nullable
    @Override
    protected final GuiEventListener defaultFocus() {
        return searchBox;
    }

    @Override
    protected final void onClick(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return;
        }
        if (picker == null) {
            mainClicked(mouseX, mouseY);
            return;
        }
        int index = hoveredOption(mouseX, mouseY);
        if (index >= 0) {
            options.get(index).pick().run();
        }
    }

    @Override
    protected final void onScroll(int step) {
        if (picker == null) {
            mainScrolled(step);
        } else {
            optionScroll = Mth.clamp(optionScroll + step, 0, Math.max(0, options.size() - OPTIONS_SHOWN));
        }
    }

    private int hoveredOption(double mouseX, double mouseY) {
        return hoveredRow(mouseX, mouseY, TOP + 20, OPTION_HEIGHT, OPTIONS_SHOWN, optionScroll,
                imageWidth - MARGIN, options.size());
    }

    protected final int hoveredRow(double mouseX, double mouseY, int top, int height, int rows, int scroll,
                                   int right, int size) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos - top;
        if (x < MARGIN || x >= right || y < 0 || y >= rows * height) {
            return -1;
        }
        int index = scroll + (int) y / height;
        return index < size ? index : -1;
    }

    // ---------- rysowanie ----------

    @Override
    protected final void drawTooltip(Canvas g, int mouseX, int mouseY) {
        if (picker == null) {
            renderMainTooltip(g, mouseX, mouseY);
        }
    }

    @Override
    protected final void drawBackground(Canvas g, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF1B1E24);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFFFFFFF);
        g.fill(x + 2, y + 2, x + imageWidth - 1, y + imageHeight - 1, 0xFF8B8B8B);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFC6C6C6);
        if (picker == null) {
            renderMainBg(g, mouseX, mouseY);
        }
    }

    @Override
    protected final void drawContent(Canvas g, int mouseX, int mouseY) {
        if (picker == null) {
            renderMain(g);
        } else {
            renderPicker(g, picker, mouseX, mouseY);
        }
    }

    private void renderPicker(Canvas g, Picker picker, int mouseX, int mouseY) {
        text(g, picker.title(), MARGIN, 7, imageWidth - 2 * MARGIN, TEXT);
        if (options.isEmpty()) {
            centered(g, search.isBlank() ? picker.empty() : Component.translatable("gui.patchbay.nothing_found"),
                    100, TEXT_LIGHT);
            return;
        }
        int hovered = hoveredOption(mouseX, mouseY);
        int right = imageWidth - MARGIN - 3;
        for (int row = 0; row < OPTIONS_SHOWN && optionScroll + row < options.size(); row++) {
            int index = optionScroll + row;
            Option option = options.get(index);
            int y = TOP + 20 + row * OPTION_HEIGHT;
            g.fill(MARGIN, y, right, y + OPTION_HEIGHT - 1, index == hovered ? 0xFFE4E4E4 : 0xFFD6D6D6);
            g.item(option.icon(), MARGIN + 2, y);
            int detailWidth = font.width(option.detail());
            text(g, option.label(), MARGIN + 22, y + 5, right - MARGIN - 32 - detailWidth, TEXT);
            g.text(option.detail(), right - 4 - detailWidth, y + 5, TEXT_LIGHT);
        }
        scrollbar(g, TOP + 20, OPTIONS_SHOWN * OPTION_HEIGHT - 1, OPTIONS_SHOWN, optionScroll, options.size());
    }

    protected final void scrollbar(Canvas g, int top, int height, int shownRows, int scroll, int size) {
        if (size <= shownRows) {
            return;
        }
        int x = imageWidth - MARGIN - 1;
        int thumb = Math.max(8, height * shownRows / size);
        int y = top + (height - thumb) * scroll / (size - shownRows);
        g.fill(x, top, x + 3, top + height, 0xFF9A9A9A);
        g.fill(x, y, x + 3, y + thumb, 0xFF4A505C);
    }

    /** Tekst przycięty wielokropkiem do podanej szerokości. */
    protected final void text(Canvas g, Component text, int x, int y, int width, int color) {
        g.text(RuleText.fit(font, text, width), x, y, color);
    }

    protected final void centered(Canvas g, Component text, int y, int color) {
        var lines = font.split(text, imageWidth - 4 * MARGIN);
        for (int i = 0; i < lines.size(); i++) {
            g.text(lines.get(i), (imageWidth - font.width(lines.get(i))) / 2, y + i * 10, color);
        }
    }
}
