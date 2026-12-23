package pl.geesio.patchbay.compat.generatorgalore;

import cy.jdkdigital.generatorgalore.common.block.entity.GeneratorBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.probe.EnergyProductionAdapter;

/** Produkcja energii w generatorach Generator Galore. */
final class GeneratorGaloreProductionAdapter extends EnergyProductionAdapter {
    GeneratorGaloreProductionAdapter() {
        super("generatorgalore_energy_production");
    }

    /** Generator na płyny nie ma czasu spalania, ale każdy zapala swój blok, gdy wytwarza energię. */
    @Nullable
    @Override
    protected Double production(ProbeContext context, @Nullable BlockEntity machine) {
        if (!(machine instanceof GeneratorBlockEntity generator)) {
            return null;
        }
        double rate = generator./*? if <1.20.5 {*//*generator.*//*?}*/getGenerationRate();
        return generator.getBlockState().getValue(BlockStateProperties.LIT) ? rate : 0.0;
    }
}
