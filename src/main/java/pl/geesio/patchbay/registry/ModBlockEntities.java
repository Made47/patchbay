package pl.geesio.patchbay.registry;

import net.minecraft.world.level.block.entity.BlockEntityType;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlockEntity;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.platform.Registrar;

import java.util.function.Supplier;

public final class ModBlockEntities {
    private ModBlockEntities() {}

    public static final Supplier<BlockEntityType<CabinetBlockEntity>> CABINET =
            Registrar.blockEntity("cabinet", CabinetBlockEntity::new, ModBlocks.CABINET);
    public static final Supplier<BlockEntityType<DeviceBlockEntity>> DEVICE =
            Registrar.blockEntity("device", DeviceBlockEntity::new, ModBlocks.PROBE, ModBlocks.RELAY);
    public static final Supplier<BlockEntityType<MonitorBlockEntity>> MONITOR =
            Registrar.blockEntity("monitor", MonitorBlockEntity::new, ModBlocks.MONITOR);

    public static void init() {}
}
