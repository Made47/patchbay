package pl.geesio.patchbay.compat.ae2;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.compat.NetworkAdapter;

import java.util.function.ObjLongConsumer;

/** Zawartość i energia (AE) sieci ME. */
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

    @Override
    protected void contents(IGrid grid, ObjLongConsumer<Object> output) {
        for (var entry : grid.getStorageService().getCachedInventory()) {
            if (entry.getKey() instanceof AEItemKey item) {
                output.accept(item.getItem(), entry.getLongValue());
            } else if (entry.getKey() instanceof AEFluidKey fluid) {
                output.accept(fluid.getFluid(), entry.getLongValue());
            }
        }
    }
}
