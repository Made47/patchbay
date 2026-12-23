package pl.geesio.patchbay.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.cabinet.CabinetMenu;
import pl.geesio.patchbay.cabinet.CabinetView;
import pl.geesio.patchbay.network.ProbeMetricsPayload;
import pl.geesio.patchbay.network.RequestMetricsPayload;
import pl.geesio.patchbay.network.SaveRulesPayload;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.Rule.Comparison;
import pl.geesio.patchbay.rule.Rule.Unit;
import pl.geesio.patchbay.rule.RuleStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** Okno szafy: lista reguł, edycja jednej reguły i wybór z listy (sonda, wartość, przekaźnik). */
public class CabinetScreen extends AbstractContainerScreen<CabinetMenu> {
    private enum Mode { LIST, EDIT, PICK_PROBE, PICK_METRIC, PICK_RELAY }

    private record Option(ItemStack icon, Component label, Component detail, Runnable pick) {}

    private static final int MARGIN = 8;
    private static final int TOP = 20;
    private static final int RULE_HEIGHT = 40;
    private static final int RULES_SHOWN = 4;
    private static final int OPTION_HEIGHT = 18;
    private static final int OPTIONS_SHOWN = 8;
    private static final int MAX_OPTIONS = 200;
    private static final int BUTTONS_WIDTH = 46;
    private static final int TEXT = 0xFF303030;
    private static final int TEXT_LIGHT = 0xFF707070;
    private static final int TEXT_ERROR = 0xFFB3261E;

    private Mode mode = Mode.LIST;
    private int scroll;
    private CabinetView shown = CabinetView.EMPTY;
    private RuleDraft draft = new RuleDraft(null);
    private String search = "";
    private List<Option> options = List.of();
    @Nullable
    private ProbeMetricsPayload shownMetrics;
    @Nullable
    private Button saveButton;
    /** Tylko w widokach wyboru, poza nimi null. */
    @Nullable
    private EditBox searchBox;

    public CabinetScreen(CabinetMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 276;
        imageHeight = 214;
    }

    // ---------- przełączanie widoków ----------

    private void show(Mode newMode) {
        mode = newMode;
        scroll = 0;
        search = "";
        rebuildWidgets();
    }

    private void edit(@Nullable Rule rule) {
        draft = new RuleDraft(rule);
        if (rule == null) {
            draft.probe = onlyDevice(ModBlocks.PROBE.get());
            draft.relay = onlyDevice(ModBlocks.RELAY.get());
        }
        requestMetrics();
        show(Mode.EDIT);
    }

    /** Jedyne urządzenie danego rodzaju, żeby gracz nie musiał wybierać z listy o jednej pozycji. */
    @Nullable
    private BlockPos onlyDevice(Block block) {
        List<CabinetView.Device> found = devices(block);
        return found.size() == 1 ? found.getFirst().pos() : null;
    }

    private List<CabinetView.Device> devices(Block block) {
        return menu.getView().devices().stream().filter(device -> device.block() == block).toList();
    }

    private void requestMetrics() {
        menu.setMetrics(null);
        if (draft.probe != null) {
            PacketDistributor.sendToServer(new RequestMetricsPayload(menu.containerId, draft.probe));
        }
    }

    /** Wysyła reguły i od razu je pokazuje. Jeśli serwer je odrzuci, przyśle właściwy stan. */
    private void send(List<Rule> rules) {
        CabinetView view = menu.getView();
        PacketDistributor.sendToServer(new SaveRulesPayload(menu.containerId, view.revision(), List.copyOf(rules)));
        menu.setView(new CabinetView(view.revision() + 1, view.devices(), List.copyOf(rules), List.of()));
    }

    private void changeRules(Consumer<List<Rule>> change) {
        List<Rule> rules = new ArrayList<>(menu.getView().rules());
        change.accept(rules);
        send(rules);
    }

    private void save() {
        if (draft.problem() != null) {
            return;
        }
        Rule rule = draft.toRule();
        List<Rule> rules = new ArrayList<>(menu.getView().rules());
        int index = draft.original == null ? -1 : rules.indexOf(draft.original);
        if (index >= 0) {
            rules.set(index, rule);
        } else if (rules.size() < CabinetBlockEntity.MAX_RULES) {
            rules.add(rule);
        }
        send(rules);
        show(Mode.LIST);
    }

    // ---------- przyciski ----------

    @Override
    protected void init() {
        super.init();
        saveButton = null;
        searchBox = null;
        switch (mode) {
            case LIST -> initList();
            case EDIT -> initEdit();
            default -> initPicker();
        }
    }

    private void initList() {
        shown = menu.getView();
        List<Rule> rules = shown.rules();
        scroll = Mth.clamp(scroll, 0, Math.max(0, rules.size() - RULES_SHOWN));
        int x = leftPos + imageWidth - MARGIN - BUTTONS_WIDTH - 5;
        for (int row = 0; row < RULES_SHOWN && scroll + row < rules.size(); row++) {
            int index = scroll + row;
            Rule rule = rules.get(index);
            int y = topPos + TOP + row * RULE_HEIGHT + 3;
            Button toggle = button(x, y, 28, 16,
                    Component.translatable(rule.enabled() ? "gui.patchbay.enabled" : "gui.patchbay.disabled"),
                    () -> changeRules(list -> list.set(index, rule.withEnabled(!rule.enabled()))));
            toggle.setTooltip(Tooltip.create(Component.translatable("gui.patchbay.toggle.tooltip")));
            button(x + 30, y, 16, 16, Component.literal("×"), () -> changeRules(list -> list.remove(index)))
                    .setTooltip(Tooltip.create(Component.translatable("gui.patchbay.delete.tooltip")));
            Button up = button(x, y + 17, 22, 16, Component.literal("▲"),
                    () -> changeRules(list -> Collections.swap(list, index, index - 1)));
            up.active = index > 0;
            up.setTooltip(Tooltip.create(Component.translatable("gui.patchbay.up.tooltip")));
            button(x + 24, y + 17, 22, 16, Component.literal("▼"),
                    () -> changeRules(list -> Collections.swap(list, index, index + 1))).active = index < rules.size() - 1;
        }
        button(leftPos + MARGIN, topPos + imageHeight - 28, imageWidth - 2 * MARGIN, 20,
                Component.translatable("gui.patchbay.add"), () -> edit(null)).active =
                rules.size() < CabinetBlockEntity.MAX_RULES && !shown.devices().isEmpty();
    }

    private void initEdit() {
        int x = leftPos + 70;
        int width = imageWidth - 70 - MARGIN;
        CabinetView view = menu.getView();

        button(x, rowY(0), width, 20, draft.probe == null ? Component.translatable("gui.patchbay.choose_probe")
                : deviceLabel(view, draft.probe), () -> show(Mode.PICK_PROBE));
        button(x, rowY(1), width, 20, draft.metric == null ? Component.translatable("gui.patchbay.choose_metric")
                : ProbeAdapters.name(draft.metric), () -> show(Mode.PICK_METRIC)).active = draft.probe != null;

        button(x, rowY(2), 60, 20, Component.translatable(draft.comparison == Comparison.LESS
                ? "gui.patchbay.less" : "gui.patchbay.greater"), () -> {
            draft.comparison = draft.comparison == Comparison.LESS ? Comparison.GREATER : Comparison.LESS;
            rebuildWidgets();
        });
        numberBox(x + 64, rowY(2), width - 64 - 54, "gui.patchbay.enter_threshold", null,
                draft.threshold, text -> draft.threshold = text);
        button(x + width - 50, rowY(2), 50, 20, draft.unit == Unit.PERCENT ? Component.literal("%")
                : Component.translatable("gui.patchbay.amount"), () -> {
            draft.unit = draft.unit == Unit.PERCENT ? Unit.AMOUNT : Unit.PERCENT;
            rebuildWidgets();
        });
        numberBox(x + 64, rowY(3), width - 64 - 54, "gui.patchbay.stop",
                Component.translatable("gui.patchbay.stop.hint"), draft.stop, text -> draft.stop = text)
                .setTooltip(Tooltip.create(Component.translatable("gui.patchbay.stop.tooltip")));

        button(x, rowY(4), width - 54, 20, draft.relay == null ? Component.translatable("gui.patchbay.choose_relay")
                : deviceLabel(view, draft.relay), () -> show(Mode.PICK_RELAY));
        button(x + width - 50, rowY(4), 50, 20, Component.translatable(draft.turnOn
                ? "gui.patchbay.turn_on" : "gui.patchbay.turn_off"), () -> {
            draft.turnOn = !draft.turnOn;
            rebuildWidgets();
        });

        int half = (imageWidth - 2 * MARGIN - 4) / 2;
        int bottom = topPos + imageHeight - 28;
        saveButton = button(leftPos + MARGIN, bottom, half, 20, Component.translatable("gui.patchbay.save"), this::save);
        saveButton.active = draft.problem() == null;
        button(leftPos + MARGIN + half + 4, bottom, half, 20, CommonComponents.GUI_CANCEL, () -> show(Mode.LIST));
    }

    private int rowY(int row) {
        return topPos + TOP + 2 + row * 27;
    }

    private Component deviceLabel(CabinetView view, BlockPos pos) {
        return Component.empty().append(RuleText.machine(view.device(pos))).append(" (")
                .append(RuleText.position(pos)).append(")");
    }

    private void initPicker() {
        EditBox box = new EditBox(font, leftPos + MARGIN, topPos + TOP, imageWidth - 2 * MARGIN, 16,
                Component.translatable("gui.patchbay.search"));
        box.setHint(Component.translatable("gui.patchbay.search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            scroll = 0;
            updateOptions();
        });
        searchBox = addRenderableWidget(box);
        setInitialFocus(box);
        button(leftPos + MARGIN, topPos + imageHeight - 24, imageWidth - 2 * MARGIN, 18,
                CommonComponents.GUI_BACK, () -> show(Mode.EDIT));
        updateOptions();
    }

    private Button button(int x, int y, int width, int height, Component label, Runnable action) {
        return addRenderableWidget(Button.builder(label, b -> action.run()).bounds(x, y, width, height).build());
    }

    private EditBox numberBox(int x, int y, int width, String nameKey, @Nullable Component hint,
                              String value, Consumer<String> onChange) {
        EditBox box = new EditBox(font, x + 1, y + 1, width - 2, 18, Component.translatable(nameKey));
        box.setFilter(RuleDraft::isNumberInput);
        box.setValue(value);
        if (hint != null) {
            box.setHint(hint);
        }
        box.setResponder(text -> {
            onChange.accept(text);
            if (saveButton != null) {
                saveButton.active = draft.problem() == null;
            }
        });
        return addRenderableWidget(box);
    }

    // ---------- lista wyboru ----------

    private void updateOptions() {
        shownMetrics = menu.getMetrics();
        options = (switch (mode) {
            case PICK_PROBE -> deviceOptions(ModBlocks.PROBE.get(), pos -> {
                draft.probe = pos;
                requestMetrics();
            });
            case PICK_RELAY -> deviceOptions(ModBlocks.RELAY.get(), pos -> draft.relay = pos);
            case PICK_METRIC -> metricOptions();
            default -> List.<Option>of();
        }).stream().filter(option -> matches(option.label().getString() + " " + option.detail().getString()))
                .limit(MAX_OPTIONS).toList();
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
    private List<Option> metricOptions() {
        if (shownMetrics == null) {
            return List.of();
        }
        Map<Metric, Component> found = new LinkedHashMap<>();
        for (ProbeMetricsPayload.Entry entry : shownMetrics.entries()) {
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
                amount, () -> draft.metric = metric)));
        return result;
    }

    // ---------- odświeżanie i wejście ----------

    @Override
    protected void containerTick() {
        super.containerTick();
        CabinetView view = menu.getView();
        if (view != shown) {
            boolean rebuild = mode == Mode.LIST
                    && (!view.rules().equals(shown.rules()) || !view.devices().equals(shown.devices()));
            shown = view;
            if (rebuild) {
                rebuildWidgets();
            } else if (mode == Mode.PICK_PROBE || mode == Mode.PICK_RELAY) {
                updateOptions();
            }
        }
        if (mode == Mode.PICK_METRIC && menu.getMetrics() != shownMetrics) {
            updateOptions();
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == InputConstants.KEY_ESCAPE && mode != Mode.LIST) {
            show(mode == Mode.EDIT ? Mode.LIST : Mode.EDIT);
            return true;
        }
        if (getFocused() instanceof EditBox box && box.canConsumeInput() && key != InputConstants.KEY_TAB
                && key != InputConstants.KEY_ESCAPE) {
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                if (mode == Mode.EDIT) {
                    save();
                } else if (!options.isEmpty()) {
                    pick(options.getFirst());
                }
                return true;
            }
            box.keyPressed(key, scanCode, modifiers);
            return true; // inaczej klawisz ekwipunku zamknąłby okno w trakcie pisania
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    private void pick(Option option) {
        option.pick().run();
        show(Mode.EDIT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // sprawdzane przed kliknięciem, bo przycisk może przełączyć widok na listę leżącą pod kursorem
        boolean onWidget = getChildAt(mouseX, mouseY).isPresent();
        super.mouseClicked(mouseX, mouseY, button);
        if (getFocused() != null && !children().contains(getFocused())) {
            setFocused(searchBox); // kliknięty przycisk zniknął razem z poprzednim widokiem
        }
        if (onWidget) {
            return true;
        }
        if (button == 0) {
            if (mode == Mode.LIST) {
                int index = hoveredRule(mouseX, mouseY);
                if (index >= 0) {
                    edit(menu.getView().rules().get(index));
                    return true;
                }
            } else if (mode != Mode.EDIT) {
                int index = hoveredOption(mouseX, mouseY);
                if (index >= 0) {
                    pick(options.get(index));
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = (int) -Math.signum(scrollY);
        if (mode == Mode.LIST) {
            int before = scroll;
            scroll = Mth.clamp(scroll + step, 0, Math.max(0, menu.getView().rules().size() - RULES_SHOWN));
            if (scroll != before) {
                rebuildWidgets();
            }
            return true;
        }
        if (mode != Mode.EDIT) {
            scroll = Mth.clamp(scroll + step, 0, Math.max(0, options.size() - OPTIONS_SHOWN));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private int hoveredRule(double mouseX, double mouseY) {
        return hoveredRow(mouseX, mouseY, TOP, RULE_HEIGHT, RULES_SHOWN,
                imageWidth - MARGIN - BUTTONS_WIDTH - 7, menu.getView().rules().size());
    }

    private int hoveredOption(double mouseX, double mouseY) {
        return hoveredRow(mouseX, mouseY, TOP + 20, OPTION_HEIGHT, OPTIONS_SHOWN, imageWidth - MARGIN, options.size());
    }

    private int hoveredRow(double mouseX, double mouseY, int top, int height, int rows, int right, int size) {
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
        if (mode == Mode.LIST) {
            int index = hoveredRule(mouseX, mouseY);
            if (index >= 0) {
                renderRuleTooltip(g, index, mouseX, mouseY);
            }
        }
    }

    /** Pełna treść, bo w wierszu długie nazwy są przycinane. */
    private void renderRuleTooltip(GuiGraphics g, int index, int mouseX, int mouseY) {
        CabinetView view = menu.getView();
        Rule rule = view.rules().get(index);
        g.renderComponentTooltip(font, List.of(RuleText.condition(rule, view), RuleText.action(rule, view),
                RuleText.status(rule, statusOf(view, index))), mouseX, mouseY);
    }

    @Nullable
    private static RuleStatus statusOf(CabinetView view, int index) {
        return index < view.statuses().size() ? view.statuses().get(index) : null;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF1B1E24);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFFFFFFF);
        g.fill(x + 2, y + 2, x + imageWidth - 1, y + imageHeight - 1, 0xFF8B8B8B);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFC6C6C6);
        if (mode == Mode.LIST) {
            renderRuleRows(g, mouseX, mouseY);
        }
    }

    /** Tła wierszy muszą powstać przed przyciskami, które na nich leżą. */
    private void renderRuleRows(GuiGraphics g, int mouseX, int mouseY) {
        CabinetView view = menu.getView();
        int hovered = hoveredRule(mouseX, mouseY);
        int left = leftPos + MARGIN;
        int right = leftPos + imageWidth - MARGIN - 3;
        for (int row = 0; row < RULES_SHOWN && scroll + row < view.rules().size(); row++) {
            int index = scroll + row;
            int top = topPos + TOP + row * RULE_HEIGHT;
            int bottom = top + RULE_HEIGHT - 2;
            g.fill(left, top, right, bottom, index == hovered ? 0xFFE4E4E4 : 0xFFD6D6D6);
            g.fill(left, top, left + 2, bottom, RuleText.statusColor(statusOf(view, index)));
        }
    }

    /** Współrzędne względem rogu okna. */
    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        switch (mode) {
            case LIST -> renderList(g);
            case EDIT -> renderEdit(g);
            default -> renderPicker(g, mouseX, mouseY);
        }
    }

    private void renderList(GuiGraphics g) {
        CabinetView view = menu.getView();
        text(g, title, MARGIN, 7, 130, TEXT);
        Component devices = Component.translatable("gui.patchbay.devices",
                view.devices().size(), CabinetBlockEntity.MAX_DEVICES);
        g.drawString(font, devices, imageWidth - MARGIN - font.width(devices), 7, TEXT_LIGHT, false);

        List<Rule> rules = view.rules();
        if (rules.isEmpty()) {
            Component hint = Component.translatable(view.devices().isEmpty()
                    ? "gui.patchbay.no_devices" : "gui.patchbay.no_rules");
            centered(g, hint, 90);
            return;
        }
        int right = imageWidth - MARGIN - 3;
        for (int row = 0; row < RULES_SHOWN && scroll + row < rules.size(); row++) {
            int index = scroll + row;
            Rule rule = rules.get(index);
            RuleStatus status = statusOf(view, index);
            int y = TOP + row * RULE_HEIGHT;
            g.renderItem(RuleText.machineIcon(view.device(rule.probe())), MARGIN + 5, y + 2);
            g.renderItem(RuleText.machineIcon(view.device(rule.relay())), MARGIN + 5, y + 20);
            int textX = MARGIN + 25;
            int width = right - BUTTONS_WIDTH - 6 - textX;
            text(g, RuleText.condition(rule, view), textX, y + 4, width, TEXT);
            text(g, RuleText.action(rule, view), textX, y + 15, width, TEXT);
            text(g, RuleText.status(rule, status), textX, y + 26, width, RuleText.statusColor(status));
        }
        scrollbar(g, TOP, RULES_SHOWN * RULE_HEIGHT - 2, RULES_SHOWN, rules.size());
    }

    private void renderEdit(GuiGraphics g) {
        text(g, Component.translatable(draft.original == null ? "gui.patchbay.new_rule" : "gui.patchbay.edit_rule"),
                MARGIN, 7, imageWidth - 2 * MARGIN, TEXT);
        String[] labels = {"when", "", "is", "stop", "then"};
        for (int row = 0; row < labels.length; row++) {
            if (!labels[row].isEmpty()) {
                text(g, Component.translatable("gui.patchbay." + labels[row]), MARGIN, rowY(row) - topPos + 6, 60, TEXT);
            }
        }
        Component problem = draft.problem();
        if (problem != null) {
            centered(g, problem, imageHeight - 43, TEXT_ERROR);
        } else {
            currentAmount().ifPresent(amount -> centered(g,
                    Component.translatable("gui.patchbay.now", RuleText.number(amount)), imageHeight - 43, TEXT_LIGHT));
        }
    }

    /** Wartość z chwili wybrania sondy; ułatwia dobranie progu. */
    private Optional<Double> currentAmount() {
        ProbeMetricsPayload metrics = menu.getMetrics();
        return metrics == null || !metrics.probe().equals(draft.probe) ? Optional.empty()
                : metrics.entries().stream().filter(entry -> entry.metric().equals(draft.metric))
                .findFirst().flatMap(ProbeMetricsPayload.Entry::amount);
    }

    private void renderPicker(GuiGraphics g, int mouseX, int mouseY) {
        text(g, Component.translatable(switch (mode) {
            case PICK_PROBE -> "gui.patchbay.choose_probe";
            case PICK_RELAY -> "gui.patchbay.choose_relay";
            default -> "gui.patchbay.choose_metric";
        }), MARGIN, 7, imageWidth - 2 * MARGIN, TEXT);
        if (options.isEmpty()) {
            boolean waiting = mode == Mode.PICK_METRIC && shownMetrics == null;
            centered(g, waiting ? Component.literal("...") : Component.translatable(!search.isBlank()
                    || mode == Mode.PICK_METRIC ? "gui.patchbay.nothing_found"
                    : mode == Mode.PICK_PROBE ? "gui.patchbay.no_probes" : "gui.patchbay.no_relays"), 100);
            return;
        }
        int hovered = hoveredOption(mouseX, mouseY);
        int right = imageWidth - MARGIN - 3;
        for (int row = 0; row < OPTIONS_SHOWN && scroll + row < options.size(); row++) {
            Option option = options.get(scroll + row);
            int y = TOP + 20 + row * OPTION_HEIGHT;
            g.fill(MARGIN, y, right, y + OPTION_HEIGHT - 1, scroll + row == hovered ? 0xFFE4E4E4 : 0xFFD6D6D6);
            g.renderItem(option.icon(), MARGIN + 2, y);
            int detailWidth = font.width(option.detail());
            text(g, option.label(), MARGIN + 22, y + 5, right - MARGIN - 32 - detailWidth, TEXT);
            g.drawString(font, option.detail(), right - 4 - detailWidth, y + 5, TEXT_LIGHT, false);
        }
        scrollbar(g, TOP + 20, OPTIONS_SHOWN * OPTION_HEIGHT - 1, OPTIONS_SHOWN, options.size());
    }

    private void scrollbar(GuiGraphics g, int top, int height, int shownRows, int size) {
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
    private void text(GuiGraphics g, Component text, int x, int y, int width, int color) {
        String full = text.getString();
        String fitted = font.width(full) <= width ? full
                : font.plainSubstrByWidth(full, width - font.width("...")) + "...";
        g.drawString(font, fitted, x, y, color, false);
    }

    private void centered(GuiGraphics g, Component text, int y) {
        centered(g, text, y, TEXT_LIGHT);
    }

    private void centered(GuiGraphics g, Component text, int y, int color) {
        var lines = font.split(text, imageWidth - 4 * MARGIN);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), (imageWidth - font.width(lines.get(i))) / 2, y + i * 10, color, false);
        }
    }
}
