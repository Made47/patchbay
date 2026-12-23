package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.Reading;

/** Rejestruje je ExtremeReactorsCompat. */
public final class ExtremeReactorsTests {
    private ExtremeReactorsTests() {}

    private static final Metric PRODUCTION = CompatTests.metric("extremereactors_energy_production", "rate");

    /** Najmniejszy reaktor, 3x3x3: bez wieka nie ma danych, a złożony i wyłączony wytwarza zero. */
    @ModTest
    public static void readsProductionOfAssembledReactor(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 2, 3);
        BlockPos corner = center.offset(1, 1, 1);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), corner)) {
            helper.setBlock(pos.immutable(), CompatTests.block("bigreactors:basic_reactorcasing"));
        }
        helper.setBlock(center, CompatTests.block("bigreactors:basic_reactorfuelrod"));
        helper.setBlock(center.north(), CompatTests.block("bigreactors:basic_reactorcontroller"));
        helper.setBlock(center.south(), CompatTests.block("bigreactors:basic_reactorpowertapfe_passive"));
        CompatTests.placeWithProbe(helper, corner, "bigreactors:basic_reactorcasing");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(CompatTests.read(helper, corner, PRODUCTION) instanceof Reading.Unavailable,
                    "niezłożony reaktor podaje produkcję");
            helper.setBlock(center.above(), CompatTests.block("bigreactors:basic_reactorcontrolrod"));
        });
        helper.runAfterDelay(60, () -> {
            CompatTests.assertAmount(helper, corner, PRODUCTION, 0);
            helper.succeed();
        });
    }
}
