package pl.geesio.patchbay.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.link.LinkerItem;

public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Patchbay.MODID);

    public static final DeferredItem<BlockItem> CABINET = ITEMS.registerSimpleBlockItem(ModBlocks.CABINET);
    public static final DeferredItem<BlockItem> PROBE = ITEMS.registerSimpleBlockItem(ModBlocks.PROBE);
    public static final DeferredItem<BlockItem> RELAY = ITEMS.registerSimpleBlockItem(ModBlocks.RELAY);
    public static final DeferredItem<BlockItem> MONITOR = ITEMS.registerSimpleBlockItem(ModBlocks.MONITOR);

    public static final DeferredItem<LinkerItem> LINKER =
            ITEMS.register("linker", () -> new LinkerItem(new Item.Properties().stacksTo(1)));
}
