package pl.geesio.patchbay.link;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlockEntity;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorWall;
import pl.geesio.patchbay.device.RelayBlock;

import java.util.List;

/**
 * Połączenia szafa - urządzenie. Oba końce pamiętają się nawzajem, a połączenie jest ważne tylko wtedy,
 * gdy się zgadzają. Drugi koniec bywa w niezaładowanym chunku; nigdy go nie ładujemy, a nieaktualne
 * wpisy usuwa później {@link #prune}.
 */
public final class Links {
    private Links() {}

    /** Zasięg w blokach, liczony w linii prostej. */
    public static final int RANGE = 64;

    public enum Result {
        LINKED("linked"),
        UNLINKED("unlinked"),
        CABINET_FULL("cabinet_full"),
        OUT_OF_RANGE("out_of_range"),
        CABINET_UNAVAILABLE("cabinet_unavailable"),
        NOT_A_DEVICE("not_a_device");

        private final String key;

        Result(String key) {
            this.key = key;
        }

        public String translationKey() {
            return "message.patchbay." + key;
        }
    }

    /** Podłącza urządzenie do szafy albo je odłącza, jeśli już do niej należy. */
    public static Result toggle(Level level, BlockPos cabinetPos, BlockPos devicePos) {
        MonitorBlockEntity monitor = MonitorWall.controller(level, devicePos);
        if (monitor != null) {
            devicePos = monitor.getBlockPos(); // połączone monitory są jednym urządzeniem
        }
        DeviceBlockEntity device = device(level, devicePos);
        if (device == null) {
            return Result.NOT_A_DEVICE;
        }
        if (cabinetPos.distSqr(devicePos) > RANGE * RANGE) {
            return Result.OUT_OF_RANGE;
        }
        CabinetBlockEntity cabinet = cabinet(level, cabinetPos);
        if (cabinet == null) {
            return Result.CABINET_UNAVAILABLE;
        }
        prune(level, cabinet);
        if (cabinet.getDevices().contains(devicePos)) {
            unlinkDevice(level, devicePos);
            return Result.UNLINKED;
        }
        if (cabinet.isFull()) {
            return Result.CABINET_FULL;
        }
        unlinkDevice(level, devicePos); // urządzenie mogło należeć do innej szafy
        cabinet.addDevice(devicePos);
        device.setCabinet(cabinetPos);
        return Result.LINKED;
    }

    /** Odłącza urządzenie od jego szafy. */
    public static void unlinkDevice(Level level, BlockPos devicePos) {
        DeviceBlockEntity device = device(level, devicePos);
        if (device == null || device.getCabinet() == null) {
            return;
        }
        CabinetBlockEntity cabinet = cabinet(level, device.getCabinet());
        if (cabinet != null) {
            cabinet.removeDevice(devicePos);
        }
        release(level, devicePos, device);
    }

    /**
     * Przenosi połączenie na sąsiednie urządzenie, które zastępuje poprzednie. Bez sprawdzania zasięgu,
     * bo łączenie monitorów może przesunąć je najwyżej o kilka bloków.
     */
    public static void move(Level level, DeviceBlockEntity from, DeviceBlockEntity to) {
        CabinetBlockEntity cabinet = cabinetOf(level, from);
        unlinkDevice(level, from.getBlockPos());
        if (cabinet != null) {
            unlinkDevice(level, to.getBlockPos());
            cabinet.addDevice(to.getBlockPos());
            to.setCabinet(cabinet.getBlockPos());
        }
    }

    /** Odłącza wszystkie urządzenia szafy, np. gdy jest rozbijana. */
    public static void unlinkAll(Level level, BlockPos cabinetPos) {
        CabinetBlockEntity cabinet = cabinet(level, cabinetPos);
        if (cabinet == null) {
            return;
        }
        for (BlockPos devicePos : List.copyOf(cabinet.getDevices())) {
            DeviceBlockEntity device = device(level, devicePos);
            if (device != null && cabinetPos.equals(device.getCabinet())) {
                release(level, devicePos, device);
            }
            cabinet.removeDevice(devicePos);
        }
    }

    /** Usuwa z szafy wpisy, które w załadowanych chunkach nie mają już pasującego urządzenia. */
    public static void prune(Level level, CabinetBlockEntity cabinet) {
        for (BlockPos devicePos : List.copyOf(cabinet.getDevices())) {
            if (!level.isLoaded(devicePos)) {
                continue;
            }
            DeviceBlockEntity device = device(level, devicePos);
            if (device == null || !cabinet.getBlockPos().equals(device.getCabinet())) {
                cabinet.removeDevice(devicePos);
            }
        }
    }

    /** Szafa urządzenia, o ile jest załadowana i też o nim wie. */
    @Nullable
    public static CabinetBlockEntity cabinetOf(Level level, DeviceBlockEntity device) {
        CabinetBlockEntity cabinet = device.getCabinet() == null ? null : cabinet(level, device.getCabinet());
        return cabinet != null && cabinet.getDevices().contains(device.getBlockPos()) ? cabinet : null;
    }

    /** Przekaźnik bez szafy zostaje wyłączony, bo nikt już by go nie przełączył. */
    private static void release(Level level, BlockPos devicePos, DeviceBlockEntity device) {
        device.setCabinet(null);
        RelayBlock.setPowered(level, devicePos, false);
    }

    @Nullable
    private static CabinetBlockEntity cabinet(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof CabinetBlockEntity be ? be : null;
    }

    @Nullable
    private static DeviceBlockEntity device(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof DeviceBlockEntity be ? be : null;
    }
}
