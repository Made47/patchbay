package pl.geesio.patchbay.compat.ae2;

import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.storage.cells.IBasicCellItem;
import appeng.me.cells.BasicCellInventory;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.compat.NetworkAdapter;
import pl.geesio.patchbay.platform.Storages;

import java.util.function.ObjLongConsumer;

/** Zawartość, zapełnienie dysków (w bajtach) i energia (AE) sieci ME. */
final class MeNetworkAdapter extends NetworkAdapter<IGrid> {
    MeNetworkAdapter() {
        super("ae2");
    }

    @Nullable
    @Override
    protected IGrid network(ProbeContext context) {
        IGridNode node = node(context);
        return node == null ? null : node.getGrid();
    }

    @Override
    protected boolean isOnline(ProbeContext context) {
        IGridNode node = node(context);
        return node != null && node.isActive();
    }

    /** Węzeł od strony sondy, a gdy tam go nie ma, dowolny inny: część bloków łączy się tylko z jednej strony. */
    @Nullable
    private static IGridNode node(ProbeContext context) {
        IInWorldGridNodeHost host = GridHelper.getNodeHost(context.level(), context.pos());
        if (host == null) {
            return null;
        }
        IGridNode node = host.getGridNode(context.side());
        for (Direction side : Direction.values()) {
            if (node != null) {
                break;
            }
            node = host.getGridNode(side);
        }
        return node;
    }

    @Override
    protected Reading.Value energy(IGrid grid) {
        IEnergyService energy = grid.getEnergyService();
        return new Reading.Value(energy.getStoredPower(), energy.getMaxStoredPower());
    }

    /** Szuka po interfejsie, więc liczy też napędy z dodatków do AE2. */
    @Override
    protected Reading.Value disks(IGrid grid, boolean fluids) {
        AEKeyType type = fluids ? AEKeyType.fluids() : AEKeyType.items();
        long used = 0;
        long total = 0;
        for (Class<?> machineClass : grid.getMachineClasses()) {
            if (!IChestOrDrive.class.isAssignableFrom(machineClass)) {
                continue;
            }
            for (Object machine : grid.getActiveMachines(machineClass)) {
                IChestOrDrive drive = (IChestOrDrive) machine;
                for (int slot = 0; slot < drive.getCellCount(); slot++) {
                    if (drive.getCellItem(slot) instanceof IBasicCellItem item && item.getKeyType() == type
                            && drive.getOriginalCellInventory(slot) instanceof BasicCellInventory cell) {
                        used += cell.getUsedBytes();
                        total += cell.getTotalBytes();
                    }
                }
            }
        }
        return new Reading.Value(used, total);
    }

    @Override
    protected void contents(IGrid grid, ObjLongConsumer<Object> output) {
        for (var entry : grid.getStorageService().getCachedInventory()) {
            if (entry.getKey() instanceof AEItemKey item) {
                output.accept(item.getItem(), entry.getLongValue());
            } else if (entry.getKey() instanceof AEFluidKey fluid) {
                output.accept(fluid.getFluid(), Storages.milliBuckets(entry.getLongValue()));
            }
        }
    }
}
