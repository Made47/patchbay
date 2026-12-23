package pl.geesio.patchbay.cabinet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import pl.geesio.patchbay.registry.ModBlockEntities;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Lista urządzeń szafy. Połączenia zmieniaj przez {@link pl.geesio.patchbay.link.Links}, bo mają dwa końce. */
public class CabinetBlockEntity extends BlockEntity {
    public static final int MAX_DEVICES = 32;

    private static final String TAG_DEVICES = "devices";

    private final Set<BlockPos> devices = new LinkedHashSet<>();

    public CabinetBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CABINET.get(), pos, state);
    }

    /** Podgląd w kolejności podłączania. */
    public Set<BlockPos> getDevices() {
        return Collections.unmodifiableSet(devices);
    }

    public boolean isFull() {
        return devices.size() >= MAX_DEVICES;
    }

    public void addDevice(BlockPos pos) {
        if (devices.add(pos.immutable())) {
            setChanged();
        }
    }

    public void removeDevice(BlockPos pos) {
        if (devices.remove(pos)) {
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLongArray(TAG_DEVICES, devices.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        devices.clear();
        for (long packed : tag.getLongArray(TAG_DEVICES)) {
            devices.add(BlockPos.of(packed));
        }
    }
}
