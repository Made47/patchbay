package pl.geesio.patchbay.compat.mekanism;

import mekanism.api.MekanismAPI;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.CapabilityAdapter;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Chemikalia w mB: łącznie albo jednego rodzaju (klucz to id substancji). */
final class ChemicalAdapter extends CapabilityAdapter<IChemicalHandler> {
    private static final String TOTAL = "total";

    ChemicalAdapter() {
        super("chemicals", Capabilities.CHEMICAL.block());
    }

    @Override
    protected Set<String> keys(IChemicalHandler handler) {
        Set<String> keys = new LinkedHashSet<>();
        keys.add(TOTAL);
        for (int tank = 0; tank < handler.getChemicalTanks(); tank++) {
            ChemicalStack stack = handler.getChemicalInTank(tank);
            if (!stack.isEmpty()) {
                keys.add(MekanismAPI.CHEMICAL_REGISTRY.getKey(stack.getChemical()).toString());
            }
        }
        return keys;
    }

    @Nullable
    @Override
    public Reading.Value read(IChemicalHandler handler, String key) {
        Chemical wanted = key.equals(TOTAL) ? null : chemical(key);
        if (wanted == null && !key.equals(TOTAL)) {
            return null;
        }
        // double, bo zbiorniki kreatywne mają pojemność bliską Long.MAX_VALUE
        double amount = 0;
        double capacity = 0;
        for (int tank = 0; tank < handler.getChemicalTanks(); tank++) {
            ChemicalStack stack = handler.getChemicalInTank(tank);
            if (wanted == null || stack.is(wanted)) {
                amount += stack.getAmount();
            }
            capacity += handler.getChemicalTankCapacity(tank);
        }
        return new Reading.Value(amount, capacity);
    }

    @Nullable
    private static Chemical chemical(String key) {
        ResourceLocation id = ResourceLocation.tryParse(key);
        return id == null ? null : MekanismAPI.CHEMICAL_REGISTRY.getOptional(id).orElse(null);
    }

    @Override
    public Component name(Metric metric) {
        if (metric.key().equals(TOTAL)) {
            return Component.translatable("metric.patchbay.chemicals_total");
        }
        Chemical chemical = chemical(metric.key());
        return chemical == null ? super.name(metric) : chemical.getTextComponent();
    }

    @Nullable
    @Override
    public Metric metricFor(Object content) {
        return switch (content) {
            case Chemical chemical -> metric(MekanismAPI.CHEMICAL_REGISTRY.getKey(chemical).toString());
            case ChemicalStack stack when !stack.isEmpty() -> metricFor(stack.getChemical());
            default -> null;
        };
    }

    @Override
    public List<Metric> knownMetrics() {
        return MekanismAPI.CHEMICAL_REGISTRY.keySet().stream()
                .filter(id -> !id.equals(MekanismAPI.EMPTY_CHEMICAL_KEY.location()))
                .map(id -> metric(id.toString()))
                .toList();
    }
}
