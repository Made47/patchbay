package pl.geesio.patchbay.probe;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.platform.Storages;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Przedmioty: łącznie ({@link #TOTAL}) albo jednego rodzaju (klucz to id przedmiotu). */
public final class ItemAdapter extends CapabilityAdapter<List<Storages.ItemSlot>> {
    public static final String TOTAL = "total";
    private static final int DEFAULT_STACK = 64;
    private static final int MAX_STACK = 99;
    public static final ItemAdapter INSTANCE = new ItemAdapter();

    private ItemAdapter() {
        super("items");
    }

    @Nullable
    @Override
    protected List<Storages.ItemSlot> find(ProbeContext context, @Nullable Direction side) {
        return Storages.items(context, side);
    }

    @Override
    protected Set<String> keys(List<Storages.ItemSlot> slots) {
        Set<String> keys = new LinkedHashSet<>();
        keys.add(TOTAL);
        for (Storages.ItemSlot slot : slots) {
            if (slot.content() != null) {
                keys.add(BuiltInRegistries.ITEM.getKey(slot.content()).toString());
            }
        }
        return keys;
    }

    @Nullable
    @Override
    public Reading.Value read(List<Storages.ItemSlot> slots, String key) {
        Item wanted = null;
        if (!key.equals(TOTAL)) {
            wanted = item(key);
            if (wanted == null) {
                return null;
            }
        }
        long amount = 0;
        long capacity = 0;
        for (Storages.ItemSlot slot : slots) {
            if (wanted == null || slot.content() == wanted) {
                amount += slot.amount();
            }
            capacity += slotCapacity(slot.limit(), wanted != null ? wanted : slot.content());
        }
        return new Reading.Value(amount, capacity);
    }

    /** Zwykły slot (limit do 99) mieści jeden stos. Większy limit oznacza magazyn zbiorczy, np. szufladę. */
    private static long slotCapacity(long limit, @Nullable Item item) {
        int stackSize = item == null ? DEFAULT_STACK : new ItemStack(item).getMaxStackSize();
        return limit <= MAX_STACK ? Math.min(limit, stackSize) : limit;
    }

    @Nullable
    public static Item item(String key) {
        ResourceLocation id = ResourceLocation.tryParse(key);
        return id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }

    @Override
    public Component name(Metric metric) {
        if (metric.key().equals(TOTAL)) {
            return Component.translatable("metric.patchbay.items_total");
        }
        Item item = item(metric.key());
        return item == null ? super.name(metric) : new ItemStack(item).getHoverName();
    }

    @Override
    public ItemStack icon(Metric metric) {
        Item item = item(metric.key());
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    @Override
    public List<Metric> knownMetrics() {
        return knownItems().map(this::metricFor).toList();
    }

    @Nullable
    @Override
    public Metric metricFor(Object content) {
        return content instanceof Item item ? metric(BuiltInRegistries.ITEM.getKey(item).toString()) : null;
    }

    public static Stream<Item> knownItems() {
        return BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR);
    }
}
