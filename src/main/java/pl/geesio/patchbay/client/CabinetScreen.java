package pl.geesio.patchbay.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapters;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.cabinet.CabinetMenu;
import pl.geesio.patchbay.cabinet.CabinetView;
import pl.geesio.patchbay.network.ProbeMetricsPayload;
import pl.geesio.patchbay.network.SaveRulesPayload;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.Rule.Comparison;
import pl.geesio.patchbay.rule.Rule.Unit;
import pl.geesio.patchbay.rule.RuleStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Okno szafy: lista reguł i edycja jednej reguły. */
public class CabinetScreen extends LinkedScreen<CabinetMenu> {
    private static final int RULE_HEIGHT = 40;
    private static final int RULES_SHOWN = 4;
    private static final int BUTTONS_WIDTH = 46;

    /** Reguła w edycji albo null, gdy widać listę. */
    @Nullable
    private RuleDraft draft;
    private int scroll;
    private CabinetView shown = CabinetView.EMPTY;
    @Nullable
    private Button saveButton;

    public CabinetScreen(CabinetMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    // ---------- przełączanie widoków ----------

    private void edit(@Nullable Rule rule) {
        draft = new RuleDraft(rule);
        if (rule == null) {
            draft.probe = onlyDevice(ModBlocks.PROBE.get());
            draft.relay = onlyDevice(ModBlocks.RELAY.get());
        }
        requestMetrics(draft.probe);
        rebuildWidgets();
    }

    private void showList() {
        draft = null;
        rebuildWidgets();
    }

    /** Jedyne urządzenie danego rodzaju, żeby gracz nie musiał wybierać z listy o jednej pozycji. */
    @Nullable
    private BlockPos onlyDevice(Block block) {
        List<CabinetView.Device> found = devices(block);
        return found.size() == 1 ? found.getFirst().pos() : null;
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
        showList();
    }

    // ---------- przyciski ----------

    @Override
    protected void initMain() {
        saveButton = null;
        if (draft == null) {
            initList();
        } else {
            initEdit(draft);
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

    private void initEdit(RuleDraft draft) {
        int x = leftPos + 70;
        int width = imageWidth - 70 - MARGIN;
        CabinetView view = menu.getView();

        button(x, rowY(0), width, 20, draft.probe == null ? Component.translatable("gui.patchbay.choose_probe")
                : deviceLabel(view, draft.probe), () -> pickProbe(pos -> {
            draft.probe = pos;
            requestMetrics(pos);
            closePicker();
        }, this::closePicker));
        Consumer<Metric> setMetric = metric -> {
            draft.metric = metric;
            closePicker();
        };
        if (draft.probe != null) {
            acceptDrops(new Rect2i(x, rowY(1), width, 20), setMetric);
        }
        button(x, rowY(1), width, 20, draft.metric == null ? Component.translatable("gui.patchbay.choose_metric")
                : ProbeAdapters.name(draft.metric), () -> pickMetric(setMetric, this::closePicker)).active = draft.probe != null;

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
                : deviceLabel(view, draft.relay), () -> pickRelay(pos -> {
            draft.relay = pos;
            closePicker();
        }, this::closePicker));
        button(x + width - 50, rowY(4), 50, 20, Component.translatable(draft.turnOn
                ? "gui.patchbay.turn_on" : "gui.patchbay.turn_off"), () -> {
            draft.turnOn = !draft.turnOn;
            rebuildWidgets();
        });

        int half = (imageWidth - 2 * MARGIN - 4) / 2;
        int bottom = topPos + imageHeight - 28;
        saveButton = button(leftPos + MARGIN, bottom, half, 20, Component.translatable("gui.patchbay.save"), this::save);
        saveButton.active = draft.problem() == null;
        button(leftPos + MARGIN + half + 4, bottom, half, 20, CommonComponents.GUI_CANCEL, this::showList);
    }

    private static Component deviceLabel(CabinetView view, BlockPos pos) {
        return Component.empty().append(RuleText.machine(view.device(pos))).append(" (")
                .append(RuleText.position(pos)).append(")");
    }

    private int rowY(int row) {
        return topPos + TOP + 2 + row * 27;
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
            if (saveButton != null && draft != null) {
                saveButton.active = draft.problem() == null;
            }
        });
        return addRenderableWidget(box);
    }

    // ---------- odświeżanie i wejście ----------

    @Override
    protected void mainTick() {
        CabinetView view = menu.getView();
        boolean rebuild = draft == null
                && (!view.rules().equals(shown.rules()) || !view.devices().equals(shown.devices()));
        shown = view;
        if (rebuild) {
            rebuildWidgets();
        }
    }

    @Override
    protected boolean mainBack() {
        if (draft == null) {
            return false;
        }
        showList();
        return true;
    }

    @Override
    protected void mainEnter() {
        if (draft != null) {
            save();
        }
    }

    @Override
    protected void mainClicked(double mouseX, double mouseY) {
        int index = hoveredRule(mouseX, mouseY);
        if (index >= 0) {
            edit(menu.getView().rules().get(index));
        }
    }

    @Override
    protected void mainScrolled(int step) {
        int before = scroll;
        scroll = Mth.clamp(scroll + step, 0, Math.max(0, menu.getView().rules().size() - RULES_SHOWN));
        if (draft == null && scroll != before) {
            rebuildWidgets();
        }
    }

    /** -1, gdy kursor nie wskazuje reguły albo lista nie jest widoczna. */
    private int hoveredRule(double mouseX, double mouseY) {
        return draft != null ? -1 : hoveredRow(mouseX, mouseY, TOP, RULE_HEIGHT, RULES_SHOWN, scroll,
                imageWidth - MARGIN - BUTTONS_WIDTH - 7, menu.getView().rules().size());
    }

    // ---------- rysowanie ----------

    @Override
    protected void renderMainTooltip(GuiGraphics g, int mouseX, int mouseY) {
        int index = hoveredRule(mouseX, mouseY);
        if (index >= 0) {
            renderRuleTooltip(g, index, mouseX, mouseY);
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

    /** Tła wierszy muszą powstać przed przyciskami, które na nich leżą. */
    @Override
    protected void renderMainBg(GuiGraphics g, int mouseX, int mouseY) {
        if (draft != null) {
            return;
        }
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

    @Override
    protected void renderMain(GuiGraphics g) {
        if (draft == null) {
            renderList(g);
        } else {
            renderEdit(g, draft);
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
            centered(g, hint, 90, TEXT_LIGHT);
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
        scrollbar(g, TOP, RULES_SHOWN * RULE_HEIGHT - 2, RULES_SHOWN, scroll, rules.size());
    }

    private void renderEdit(GuiGraphics g, RuleDraft draft) {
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
            currentAmount(draft).ifPresent(amount -> centered(g,
                    Component.translatable("gui.patchbay.now", RuleText.number(amount)), imageHeight - 43, TEXT_LIGHT));
        }
    }

    /** Wartość z chwili wybrania sondy; ułatwia dobranie progu. */
    private Optional<Double> currentAmount(RuleDraft draft) {
        ProbeMetricsPayload metrics = menu.getMetrics();
        return metrics == null || !metrics.probe().equals(draft.probe) ? Optional.empty()
                : metrics.entries().stream().filter(entry -> entry.metric().equals(draft.metric))
                .findFirst().flatMap(ProbeMetricsPayload.Entry::amount);
    }
}
