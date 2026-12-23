package pl.geesio.patchbay.probe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Przedmioty: łącznie ({@link #TOTAL}) albo jednego rodzaju (klucz to id przedmiotu). */
public final class ItemAdapter extends CapabilityAdapter<IItemHandler> {
    public static final String TOTAL = "total";
    public static final ItemAdapter INSTANCE = new ItemAdapter();

    private ItemAdapter() {
        super("items", Capabilities.ItemHandler.BLOCK);
    }

    @Override
    protected Set<String> keys(IItemHandler handler) {
        Set<String> keys = new LinkedHashSet<>();
        keys.add(TOTAL);
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                keys.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            }
        }
        return keys;
    }

    @Nullable
    @Override
    public Reading.Value read(IItemHandler handler, String key) {
        Item wanted = null;
        if (!key.equals(TOTAL)) {
            wanted = item(key);
            if (wanted == null) {
                return null;
            }
        }
        long amount = 0;
        long capacity = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (wanted == null || stack.is(wanted)) {
                amount += stack.getCount();
            }
            int stackSize = wanted != null ? wanted.getDefaultMaxStackSize()
                    : stack.isEmpty() ? Item.DEFAULT_MAX_STACK_SIZE : stack.getMaxStackSize();
            capacity += slotCapacity(handler.getSlotLimit(slot), stackSize);
        }
        return new Reading.Value(amount, capacity);
    }

    /** Zwykły slot (limit do 99) mieści jeden stos. Większy limit oznacza magazyn zbiorczy, np. szufladę. */
    private static int slotCapacity(int limit, int stackSize) {
        return limit <= Item.ABSOLUTE_MAX_STACK_SIZE ? Math.min(limit, stackSize) : limit;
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
        return item == null ? super.name(metric) : item.getDescription();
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
