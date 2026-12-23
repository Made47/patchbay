package pl.geesio.patchbay.cabinet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.api.RuleChangedEvent;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorContent;
import pl.geesio.patchbay.device.RelayBlock;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.probe.Probes;
import pl.geesio.patchbay.probe.Readings;
import pl.geesio.patchbay.probe.Source;
import pl.geesio.patchbay.registry.ModBlockEntities;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.RuleEngine;
import pl.geesio.patchbay.rule.RuleStatus;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** Urządzenia i reguły szafy. Połączenia zmieniaj przez {@link pl.geesio.patchbay.link.Links}, bo mają dwa końce. */
public class CabinetBlockEntity extends BlockEntity {
    public static final int MAX_DEVICES = 32;
    public static final int MAX_RULES = 16;
    /** Co ile ticków szafa czyta sondy i liczy reguły. */
    public static final int INTERVAL = 20;

    private static final String TAG_DEVICES = "devices";
    private static final String TAG_RULES = "rules";
    private static final String TAG_MET = "met_rules";

    private final Set<BlockPos> devices = new LinkedHashSet<>();
    private List<Rule> rules = List.of();
    /** Reguły spełnione przy ostatnim liczeniu. Zapisywane, bo od tego zależy działanie progu STOP. */
    private Set<Rule> metRules = Set.of();
    private List<RuleStatus> statuses = List.of();
    /** Rośnie przy każdej zmianie reguł. Nie jest zapisywany, bo okna i tak nie przeżywają restartu. */
    private int revision;

    public CabinetBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CABINET.get(), pos, state);
    }

    /** Podgląd w kolejności podłączania. */
    public Set<BlockPos> getDevices() {
        return Collections.unmodifiableSet(devices);
    }

    public boolean isFull() {
        return devices.size() >= MAX_DEVICES;
    }

    public void addDevice(BlockPos pos) {
        if (devices.add(pos.immutable())) {
            setChanged();
        }
    }

    public void removeDevice(BlockPos pos) {
        if (devices.remove(pos)) {
            setChanged();
        }
    }

    /** Reguły od najważniejszej. */
    public List<Rule> getRules() {
        return rules;
    }

    public void setRules(List<Rule> newRules) {
        if (newRules.size() > MAX_RULES) {
            throw new IllegalArgumentException("Za dużo reguł: " + newRules.size());
        }
        rules = List.copyOf(newRules);
        Set<Rule> stillMet = new HashSet<>(metRules);
        stillMet.retainAll(rules);
        metRules = Set.copyOf(stillMet);
        statuses = List.of();
        revision++;
        setChanged();
    }

    /** Stan reguł z ostatniego liczenia, w kolejności reguł. Pusty, dopóki szafa ich nie policzy. */
    public List<RuleStatus> getStatuses() {
        return statuses;
    }

    public int getRevision() {
        return revision;
    }

    CabinetView createView() {
        return new CabinetView(revision, devices.stream().map(this::viewDevice).toList(), rules, statuses);
    }

    private CabinetView.Device viewDevice(BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return CabinetView.Device.unloaded(pos);
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DeviceBlock)) {
            return CabinetView.Device.unloaded(pos);
        }
        BlockPos machine = DeviceBlock.supportPos(pos, state);
        return new CabinetView.Device(pos, state.getBlock(),
                level.isLoaded(machine) ? level.getBlockState(machine).getBlock() : Blocks.AIR);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, CabinetBlockEntity cabinet) {
        // przesunięcie zależne od pozycji, żeby szafy nie liczyły wszystkie w tym samym ticku
        if (Math.floorMod(level.getGameTime() + pos.hashCode(), INTERVAL) == 0) {
            cabinet.evaluate((ServerLevel) level);
        }
    }

    /** Czyta sondy, liczy reguły, ustawia przekaźniki i odświeża monitory. */
    public void evaluate(ServerLevel level) {
        Links.prune(level, this);
        Set<BlockPos> relays = new LinkedHashSet<>();
        for (BlockPos pos : devices) {
            if (level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof RelayBlock) {
                relays.add(pos);
            }
        }
        Readings readings = new Readings(source -> read(level, source));
        RuleEngine.Outcome outcome = RuleEngine.evaluate(rules, metRules, relays, readings);
        List<RuleStatus> previous = statuses;
        statuses = outcome.statuses();
        if (!metRules.equals(outcome.met())) {
            metRules = outcome.met();
            setChanged();
        }
        for (BlockPos relay : relays) {
            RelayBlock.setPowered(level, relay, outcome.powered().contains(relay));
        }
        for (BlockPos pos : List.copyOf(devices)) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof MonitorBlockEntity monitor) {
                monitor.setContent(createContent(monitor, readings));
            }
        }
        postChanges(level, rules, previous, statuses);
    }

    /** Na końcu i na kopiach, bo odbiorca zdarzenia może zmienić szafę. */
    private void postChanges(ServerLevel level, List<Rule> rules, List<RuleStatus> previous, List<RuleStatus> current) {
        if (previous.size() != current.size()) {
            return; // pierwsze liczenie po wczytaniu lub zmianie reguł
        }
        for (int i = 0; i < current.size(); i++) {
            if (previous.get(i).state() != current.get(i).state()) {
                NeoForge.EVENT_BUS.post(new RuleChangedEvent(level, worldPosition, i, rules.get(i),
                        previous.get(i).state(), current.get(i)));
            }
        }
    }

    /** Wartości wybrane w monitorze, a gdy żadnych nie wybrano, wartości z reguł od najważniejszej. */
    private MonitorContent createContent(MonitorBlockEntity monitor, Readings readings) {
        List<Source> chosen = monitor.getSources();
        Stream<Source> sources = !chosen.isEmpty() ? chosen.stream()
                : rules.stream().filter(Rule::enabled).map(Rule::source).distinct();
        int errors = (int) statuses.stream().filter(status -> status.state() == RuleStatus.State.ERROR).count();
        return new MonitorContent(sources.limit(monitor.getCapacity())
                .map(source -> createLine(source, readings)).toList(), errors);
    }

    private MonitorContent.Line createLine(Source source, Readings readings) {
        boolean active = false;
        for (int i = 0; i < rules.size(); i++) {
            active |= statuses.get(i).state() == RuleStatus.State.ACTIVE && rules.get(i).source().equals(source);
        }
        Block machine = viewDevice(source.probe()).machine();
        return readings.get(source) instanceof Reading.Value value
                ? new MonitorContent.Line(source.metric(), machine, Optional.of(value.amount()), value.capacity(), active)
                : new MonitorContent.Line(source.metric(), machine, Optional.empty(), 0, active);
    }

    private Reading read(ServerLevel level, Source source) {
        return devices.contains(source.probe()) ? Probes.read(level, source.probe(), source.metric())
                : new Reading.Unavailable(Component.translatable("status.patchbay.probe_missing"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLongArray(TAG_DEVICES, devices.stream().mapToLong(BlockPos::asLong).toArray());
        saveRules(tag, TAG_RULES, rules);
        saveRules(tag, TAG_MET, metRules);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        devices.clear();
        for (long packed : tag.getLongArray(TAG_DEVICES)) {
            devices.add(BlockPos.of(packed));
        }
        rules = loadRules(tag, TAG_RULES);
        metRules = Set.copyOf(loadRules(tag, TAG_MET));
        statuses = List.of();
    }

    private static void saveRules(CompoundTag tag, String key, Collection<Rule> rules) {
        if (!rules.isEmpty()) {
            tag.put(key, Rule.CODEC.listOf().encodeStart(NbtOps.INSTANCE, List.copyOf(rules)).getOrThrow());
        }
    }

    /** Uszkodzona reguła zostaje pominięta, a pozostałe wczytują się normalnie. */
    private static List<Rule> loadRules(CompoundTag tag, String key) {
        return tag.getList(key, Tag.TAG_COMPOUND).stream()
                .limit(MAX_RULES)
                .flatMap(entry -> Rule.CODEC.parse(NbtOps.INSTANCE, entry)
                        .resultOrPartial(error -> Patchbay.LOGGER.warn("Pominięto uszkodzoną regułę: {}", error))
                        .stream())
                .toList();
    }
}
