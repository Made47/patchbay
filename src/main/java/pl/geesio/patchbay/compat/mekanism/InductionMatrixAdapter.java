package pl.geesio.patchbay.compat.mekanism;

import mekanism.common.Mekanism;
import mekanism.common.content.matrix.MatrixMultiblockData;
import mekanism.common.tile.prefab.TileEntityMultiblock;
import mekanism.common.tile.prefab.TileEntityStructuralMultiblock;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.probe.CapabilityAdapter;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Złożona macierz indukcyjna, z dowolnego bloku jej ścian. Zwykły odczyt energii działa tylko na porcie
 * i kończy się na około 2,1 mld FE, bo standardowe API liczy energię w int.
 */
final class InductionMatrixAdapter extends CapabilityAdapter<MatrixMultiblockData> {
    private static final String STORED = "stored";
    private static final String INPUT = "input";
    private static final String OUTPUT = "output";

    InductionMatrixAdapter() {
        super("induction_matrix");
    }

    @Nullable
    @Override
    protected MatrixMultiblockData find(ProbeContext context, @Nullable Direction side) {
        var part = context.level().getBlockEntity(context.pos());
        Object multiblock = null;
        if (part instanceof TileEntityMultiblock<?> casing) {
            multiblock = casing.getMultiblock();
        } else if (part instanceof TileEntityStructuralMultiblock glass) {
            var structure = glass.getStructure(Mekanism.matrixManager);
            multiblock = structure == null ? null : structure.getMultiblockData();
        }
        return multiblock instanceof MatrixMultiblockData matrix && matrix.isFormed() ? matrix : null;
    }

    @Override
    protected Set<String> keys(MatrixMultiblockData matrix) {
        return new LinkedHashSet<>(List.of(STORED, INPUT, OUTPUT));
    }

    /** Pojemność wejścia i wyjścia to największy przepływ, na jaki pozwalają dostawcy (providers). */
    @Nullable
    @Override
    public Reading.Value read(MatrixMultiblockData matrix, String key) {
        return switch (key) {
            case STORED -> new Reading.Value(forgeEnergy(matrix.getEnergy()), forgeEnergy(matrix.getStorageCap()));
            case INPUT -> new Reading.Value(forgeEnergy(matrix.getLastInput()), forgeEnergy(matrix.getTransferCap()));
            case OUTPUT -> new Reading.Value(forgeEnergy(matrix.getLastOutput()), forgeEnergy(matrix.getTransferCap()));
            default -> null;
        };
    }

    @Override
    public Component name(Metric metric) {
        return Component.translatable("metric.patchbay.induction_matrix." + metric.key());
    }

    /** Mekanism liczy w dżulach; przelicznik na FE można zmienić w jego ustawieniach. */
    //? if >=1.20.5 {
    private static double forgeEnergy(long joules) {
        return EnergyUnit.FORGE_ENERGY.convertToDouble(joules);
    }
    //?} else {
    /*private static double forgeEnergy(mekanism.api.math.FloatingLong joules) {
        return EnergyUnit.FORGE_ENERGY.convertTo(joules).doubleValue();
    }
    *///?}
}
