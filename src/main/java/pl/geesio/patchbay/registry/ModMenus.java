package pl.geesio.patchbay.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.cabinet.CabinetMenu;
import pl.geesio.patchbay.device.MonitorMenu;

public final class ModMenus {
    private ModMenus() {}

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Patchbay.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<CabinetMenu>> CABINET =
            MENUS.register("cabinet", () -> new MenuType<>(CabinetMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<MonitorMenu>> MONITOR =
            MENUS.register("monitor", () -> IMenuTypeExtension.create(MonitorMenu::new));
}
