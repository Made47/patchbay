package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import pl.geesio.patchbay.platform.SavedBlockEntity;
//? if >=26.1 {
/*import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
*///?}

import java.util.Objects;

/** Metody pomocnicze, które w różnych wersjach gry wyglądają inaczej. */
final class TestKit {
    private TestKit() {}

    static <T extends BlockEntity> T entity(GameTestHelper helper, BlockPos pos, Class<T> type) {
        return type.cast(helper.getLevel().getBlockEntity(helper.absolutePos(pos)));
    }

    static void equal(GameTestHelper helper, Object actual, Object expected, String name) {
        helper.assertTrue(Objects.equals(actual, expected), name + ": oczekiwano " + expected + ", jest " + actual);
    }

    static Player player(GameTestHelper helper) {
        //? if >=1.20.5
        return helper.makeMockPlayer(GameType.SURVIVAL);
        //? if <1.20.5
        /*return helper.makeMockPlayer();*/
    }

    /** Zapisuje jeden blok i wczytuje jego dane do drugiego, tak jak przy wysyłaniu do gracza. */
    static void copy(GameTestHelper helper, SavedBlockEntity from, SavedBlockEntity to) {
        var registries = helper.getLevel().registryAccess();
        //? if >=26.1
        /*to.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, from.getUpdateTag(registries)));*/
        //? if >=1.20.5 <26.1
        to.loadWithComponents(from.getUpdateTag(registries), registries);
        //? if <1.20.5
        /*to.load(from.getUpdateTag());*/
    }
}
