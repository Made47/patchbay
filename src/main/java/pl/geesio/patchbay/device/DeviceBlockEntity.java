package pl.geesio.patchbay.device;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.registry.ModBlockEntities;

/** Pamięta szafę, do której urządzenie jest podłączone (najwyżej jedną). */
public class DeviceBlockEntity extends BlockEntity {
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
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (cabinet != null) {
            tag.putLong(TAG_CABINET, cabinet.asLong());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cabinet = tag.contains(TAG_CABINET, Tag.TAG_LONG) ? BlockPos.of(tag.getLong(TAG_CABINET)) : null;
    }
}
