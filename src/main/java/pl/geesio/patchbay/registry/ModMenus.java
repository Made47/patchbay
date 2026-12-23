package pl.geesio.patchbay.registry;

import net.minecraft.world.inventory.MenuType;
import pl.geesio.patchbay.cabinet.CabinetMenu;
import pl.geesio.patchbay.device.MonitorMenu;
import pl.geesio.patchbay.platform.Registrar;

import java.util.function.Supplier;

public final class ModMenus {
    private ModMenus() {}

    public static final Supplier<MenuType<CabinetMenu>> CABINET = Registrar.menu("cabinet", CabinetMenu::new);
    public static final Supplier<MenuType<MonitorMenu>> MONITOR = Registrar.menu("monitor", MonitorMenu::new);

    public static void init() {}
}
