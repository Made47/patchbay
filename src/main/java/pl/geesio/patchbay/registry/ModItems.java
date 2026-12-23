package pl.geesio.patchbay.registry;

import net.minecraft.world.item.BlockItem;
import pl.geesio.patchbay.link.LinkerItem;
import pl.geesio.patchbay.platform.Registrar;

import java.util.function.Supplier;

public final class ModItems {
    private ModItems() {}

    public static final Supplier<BlockItem> CABINET = Registrar.blockItem("cabinet", ModBlocks.CABINET);
    public static final Supplier<BlockItem> PROBE = Registrar.blockItem("probe", ModBlocks.PROBE);
    public static final Supplier<BlockItem> RELAY = Registrar.blockItem("relay", ModBlocks.RELAY);
    public static final Supplier<BlockItem> MONITOR = Registrar.blockItem("monitor", ModBlocks.MONITOR);
    public static final Supplier<LinkerItem> LINKER = Registrar.item("linker", props -> new LinkerItem(props.stacksTo(1)));

    public static void init() {}
}
