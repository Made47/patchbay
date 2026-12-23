package pl.geesio.patchbay.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import pl.geesio.patchbay.registry.ModBlocks;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static pl.geesio.patchbay.gametest.TestKit.equal;

/** Receptury i łupy mają inny format w różnych wersjach gry, a błąd w nich widać tylko w dzienniku. */
public class ResourceTests {
    @ModTest
    public static void recipesLoad(GameTestHelper helper) {
        String recipes = helper.getLevel().getServer().getRecipeManager().getRecipes().stream()
                .map(recipe -> String.valueOf(recipe./*? if >=1.20.5 {*/id()/*?} else {*//*getId()*//*?}*/)).collect(Collectors.joining(" "));
        for (String name : List.of("cabinet", "probe", "relay", "monitor", "linker")) {
            helper.assertTrue(recipes.contains("patchbay:" + name), "brak receptury " + name);
        }
        helper.succeed();
    }

    @ModTest
    public static void blocksDropThemselves(GameTestHelper helper) {
        for (Supplier<? extends Block> block : List.of(ModBlocks.CABINET, ModBlocks.PROBE, ModBlocks.RELAY, ModBlocks.MONITOR)) {
            var drops = Block.getDrops(block.get().defaultBlockState(), helper.getLevel(), helper.absolutePos(BlockPos.ZERO), null/*? if >=26.4 {*//*, null, net.minecraft.world.item.ItemStack.EMPTY*//*?}*/);
            equal(helper, drops.size(), 1, "liczba łupów");
            helper.assertTrue(drops.get(0).is(block.get().asItem()), "łup: " + drops);
        }
        helper.succeed();
    }
}
