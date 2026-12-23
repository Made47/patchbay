package pl.geesio.patchbay.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapter;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.cabinet.CabinetView;
import pl.geesio.patchbay.cabinet.LinkedMenu;
import pl.geesio.patchbay.network.ProbeMetricsPayload;
import pl.geesio.patchbay.network.RequestMetricsPayload;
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
public abstract class LinkedScreen<M extends LinkedMenu> extends AbstractContainerScreen<M> {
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
        super(menu, inventory, title);
        imageWidth = 276;
        imageHeight = 214;
    }

    // ---------- główny widok ----------

    protected abstract void initMain();

    /** Współrzędne względem rogu okna. */
    protected abstract void renderMain(GuiGraphics g);

    protected void renderMainBg(GuiGraphics g, int mouseX, int mouseY) {}

    protected void renderMainTooltip(GuiGraphics g, int mouseX, int mouseY) {}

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
            PacketDistributor.sendToServer(new RequestMetricsPayload(menu.containerId, probe));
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
                .orElse(candidates.isEmpty() ? null : candidates.getFirst());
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
        EditBox box = new EditBox(font, leftPos + MARGIN, topPos + TOP, imageWidth - 2 * MARGIN, 16,
                Component.translatable("gui.patchbay.search"));
        box.setHint(Component.translatable("gui.patchbay.search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            optionScroll = 0;
            updateOptions(picker);
        });
        searchBox = addRenderableWidget(box);
        setInitialFocus(box);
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
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == InputConstants.KEY_ESCAPE) {
            if (picker != null) {
                picker.back().run();
                return true;
            }
            return mainBack() || super.keyPressed(key, scanCode, modifiers);
        }
        if (getFocused() instanceof EditBox box && box.canConsumeInput() && key != InputConstants.KEY_TAB) {
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                if (picker == null) {
                    mainEnter();
                } else if (!options.isEmpty()) {
                    options.getFirst().pick().run();
                }
                return true;
            }
            box.keyPressed(key, scanCode, modifiers);
            return true; // inaczej klawisz ekwipunku zamknąłby okno w trakcie pisania
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // sprawdzane przed kliknięciem, bo przycisk może przełączyć widok na listę leżącą pod kursorem
        boolean onWidget = getChildAt(mouseX, mouseY).isPresent();
        super.mouseClicked(mouseX, mouseY, button);
        if (getFocused() != null && !children().contains(getFocused())) {
            setFocused(searchBox); // kliknięty przycisk zniknął razem z poprzednim widokiem
        }
        if (!onWidget && button == 0) {
            if (picker == null) {
                mainClicked(mouseX, mouseY);
            } else {
                int index = hoveredOption(mouseX, mouseY);
                if (index >= 0) {
                    options.get(index).pick().run();
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = (int) -Math.signum(scrollY);
        if (picker == null) {
            mainScrolled(step);
        } else {
            optionScroll = Mth.clamp(optionScroll + step, 0, Math.max(0, options.size() - OPTIONS_SHOWN));
        }
        return true;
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (picker == null) {
            renderMainTooltip(g, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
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
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        if (picker == null) {
            renderMain(g);
        } else {
            renderPicker(g, picker, mouseX, mouseY);
        }
    }

    private void renderPicker(GuiGraphics g, Picker picker, int mouseX, int mouseY) {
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
            g.renderItem(option.icon(), MARGIN + 2, y);
            int detailWidth = font.width(option.detail());
            text(g, option.label(), MARGIN + 22, y + 5, right - MARGIN - 32 - detailWidth, TEXT);
            g.drawString(font, option.detail(), right - 4 - detailWidth, y + 5, TEXT_LIGHT, false);
        }
        scrollbar(g, TOP + 20, OPTIONS_SHOWN * OPTION_HEIGHT - 1, OPTIONS_SHOWN, optionScroll, options.size());
    }

    protected final void scrollbar(GuiGraphics g, int top, int height, int shownRows, int scroll, int size) {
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
    protected final void text(GuiGraphics g, Component text, int x, int y, int width, int color) {
        g.drawString(font, RuleText.fit(font, text, width), x, y, color, false);
    }

    protected final void centered(GuiGraphics g, Component text, int y, int color) {
        var lines = font.split(text, imageWidth - 4 * MARGIN);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), (imageWidth - font.width(lines.get(i))) / 2, y + i * 10, color, false);
        }
    }
}
