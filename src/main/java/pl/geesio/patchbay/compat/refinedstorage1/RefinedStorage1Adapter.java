package pl.geesio.patchbay.compat.refinedstorage1;

import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.api.network.node.INetworkNode;
import com.refinedmods.refinedstorage.api.storage.disk.IStorageDisk;
import com.refinedmods.refinedstorage.capability.NetworkNodeProxyCapability;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.compat.NetworkAdapter;
import pl.geesio.patchbay.platform.Storages;

import java.util.function.ObjLongConsumer;

/** Zawartość, zapełnienie dysków i energia sieci Refined Storage 1. */
final class RefinedStorage1Adapter extends NetworkAdapter<INetwork> {
    RefinedStorage1Adapter() {
        super("refinedstorage");
    }

    @Nullable
    @Override
    protected INetwork network(ProbeContext context) {
        var proxy = Storages.find(context, NetworkNodeProxyCapability.NETWORK_NODE_PROXY_CAPABILITY, context.side());
        INetworkNode node = proxy == null ? null : proxy.getNode();
        return node == null ? null : node.getNetwork();
    }

    @Override
    protected boolean isOnline(ProbeContext context) {
        INetwork network = network(context);
        return network != null && network.canRun();
    }

    @Override
    protected Reading.Value energy(INetwork network) {
        var energy = network.getEnergyStorage();
        return new Reading.Value(energy.getEnergyStored(), energy.getMaxEnergyStored());
    }

    @Override
    protected Reading.Value disks(INetwork network, boolean fluids) {
        long stored = 0;
        long capacity = 0;
        for (var storage : (fluids ? network.getFluidStorageCache() : network.getItemStorageCache()).getStorages()) {
            // kreatywny dysk ma pojemność -1
            if (storage instanceof IStorageDisk<?> disk && disk.getCapacity() > 0) {
                stored += disk.getStored();
                capacity += disk.getCapacity();
            }
        }
        return new Reading.Value(stored, capacity);
    }

    @Override
    protected void contents(INetwork network, ObjLongConsumer<Object> output) {
        for (var entry : network.getItemStorageCache().getList().getStacks()) {
            output.accept(entry.getStack().getItem(), entry.getStack().getCount());
        }
        for (var entry : network.getFluidStorageCache().getList().getStacks()) {
            output.accept(entry.getStack().getFluid(), entry.getStack().getAmount());
        }
    }
}
