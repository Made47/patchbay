package pl.geesio.patchbay.compat.industrialforegoing;

import com.hrznstudio.titanium.block.tile.GeneratorTile;
import com.hrznstudio.titanium.component.progress.ProgressBarComponent;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.probe.EnergyProductionAdapter;

/** Produkcja energii w generatorach Industrial Foregoing (i innych opartych na bibliotece Titanium). */
final class IndustrialProductionAdapter extends EnergyProductionAdapter {
    IndustrialProductionAdapter() {
        super("industrialforegoing_energy_production");
    }

    @Nullable
    @Override
    protected Double production(ProbeContext context, @Nullable BlockEntity machine) {
        return machine instanceof GeneratorTile<?> generator ? production(generator) : null;
    }

    /** Pasek postępu maleje do zera razem z paliwem i stoi, gdy w buforze nie ma już miejsca. */
    private static <T extends GeneratorTile<T>> double production(GeneratorTile<T> generator) {
        var progress = progressBar(generator);
        boolean running = progress.getProgress() > 0 && progress.getCanIncrease().test(generator.getSelf());
        return running ? generator.getEnergyProducedEveryTick() : 0;
    }

    /**
     * Czyta prywatne pole, bo getProgressBar() za każdym razem tworzy nowy pasek, a w generatorze grzybniowym
     * podmienia nim ten, z którego korzysta maszyna.
     */
    @SuppressWarnings("unchecked")
    private static <T extends GeneratorTile<T>> ProgressBarComponent<T> progressBar(GeneratorTile<T> generator) {
        try {
            var field = GeneratorTile.class.getDeclaredField("progressBar");
            field.setAccessible(true);
            return (ProgressBarComponent<T>) field.get(generator);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Nieznana wersja biblioteki Titanium", e);
        }
    }
}
