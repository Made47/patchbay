package pl.geesio.patchbay.device;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.platform.SavedBlockEntity;
import pl.geesio.patchbay.registry.ModBlockEntities;

import com.mojang.serialization.Codec;

/** Pamięta szafę, do której urządzenie jest podłączone (najwyżej jedną). */
public class DeviceBlockEntity extends SavedBlockEntity {
    private static final String TAG_CABINET = "cabinet";

    @Nullable
    private BlockPos cabinet;

    public DeviceBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.DEVICE.get(), pos, state);
    }

    protected DeviceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    public BlockPos getCabinet() {
        return cabinet;
    }

    public void setCabinet(@Nullable BlockPos cabinet) {
        this.cabinet = cabinet == null ? null : cabinet.immutable();
        setChanged();
    }

    @Override
    public void onBroken(Level level, BlockPos pos, BlockState state) {
        Links.unlinkDevice(level, pos);
    }

    @Override
    protected void save(Writer data, boolean forClient) {
        if (cabinet != null) {
            data.put(TAG_CABINET, Codec.LONG, cabinet.asLong());
        }
    }

    @Override
    protected void load(Reader data) {
        cabinet = data.get(TAG_CABINET, Codec.LONG).map(BlockPos::of).orElse(null);
    }
}
