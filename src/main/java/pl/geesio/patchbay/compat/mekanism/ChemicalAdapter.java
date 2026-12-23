package pl.geesio.patchbay.compat.mekanism;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.CapabilityAdapter;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Chemikalia w mB: łącznie albo jednego rodzaju (klucz to id substancji). */
final class ChemicalAdapter extends CapabilityAdapter<List<Chemicals.Tank>> {
    private static final String TOTAL = "total";

    ChemicalAdapter() {
        super("chemicals");
    }

    @Nullable
    @Override
    protected List<Chemicals.Tank> find(ProbeContext context, @Nullable Direction side) {
        return Chemicals.tanks(context, side);
    }

    @Override
    protected Set<String> keys(List<Chemicals.Tank> tanks) {
        Set<String> keys = new LinkedHashSet<>();
        keys.add(TOTAL);
        for (Chemicals.Tank tank : tanks) {
            if (tank.content() != null) {
                keys.add(tank.content().toString());
            }
        }
        return keys;
    }

    @Nullable
    @Override
    public Reading.Value read(List<Chemicals.Tank> tanks, String key) {
        boolean total = key.equals(TOTAL);
        ResourceLocation wanted = total ? null : ResourceLocation.tryParse(key);
        if (!total && (wanted == null || Chemicals.name(wanted) == null)) {
            return null;
        }
        // double, bo zbiorniki kreatywne mają pojemność bliską Long.MAX_VALUE
        double amount = 0;
        double capacity = 0;
        for (Chemicals.Tank tank : tanks) {
            if (total || wanted.equals(tank.content())) {
                amount += tank.amount();
            }
            capacity += tank.capacity();
        }
        return new Reading.Value(amount, capacity);
    }

    @Override
    public Component name(Metric metric) {
        if (metric.key().equals(TOTAL)) {
            return Component.translatable("metric.patchbay.chemicals_total");
        }
        ResourceLocation id = ResourceLocation.tryParse(metric.key());
        Component name = id == null ? null : Chemicals.name(id);
        return name == null ? super.name(metric) : name;
    }

    @Nullable
    @Override
    public Metric metricFor(Object content) {
        ResourceLocation id = Chemicals.id(content);
        return id == null ? null : metric(id.toString());
    }

    @Override
    public List<Metric> knownMetrics() {
        return Chemicals.all().map(id -> metric(id.toString())).toList();
    }
}
