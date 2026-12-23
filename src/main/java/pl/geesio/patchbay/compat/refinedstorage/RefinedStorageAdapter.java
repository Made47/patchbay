package pl.geesio.patchbay.compat.refinedstorage;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.AbstractNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.GraphNetworkComponent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.api.support.network.NetworkNodeContainerProvider;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
//? if neoforge
import com.refinedmods.refinedstorage.neoforge.api.RefinedStorageNeoForgeApi;
//? if fabric
/*import com.refinedmods.refinedstorage.fabric.api.RefinedStorageFabricApi;*/
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;
import pl.geesio.patchbay.compat.NetworkAdapter;
import pl.geesio.patchbay.platform.Storages;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.ObjLongConsumer;

/** Zawartość i energia sieci Refined Storage. */
final class RefinedStorageAdapter extends NetworkAdapter<Network> {
    /** Po powrocie energii magazyny włączają się z opóźnieniem do sekundy; do tego czasu ich zawartości brakuje. */
    private static final int SETTLE_TICKS = 40;

    private final Map<Network, Long> lastOffline = new WeakHashMap<>();

    RefinedStorageAdapter() {
        super("refinedstorage");
    }

    @Nullable
    @Override
    protected Network network(ProbeContext context) {
        NetworkNode node = node(context);
        return node == null ? null : node.getNetwork();
    }

    @Override
    protected boolean isOnline(ProbeContext context) {
        if (!(node(context) instanceof AbstractNetworkNode node) || node.getNetwork() == null) {
            return false;
        }
        long time = context.level().getGameTime();
        if (!node.isActive() || lacksEnergy(node.getNetwork())) {
            lastOffline.put(node.getNetwork(), time);
            return false;
        }
        Long offline = lastOffline.get(node.getNetwork());
        return offline == null || time - offline > SETTLE_TICKS;
    }

    /**
     * Czy któremuś blokowi sieci brakuje energii. Sam blok z sondą nie wystarcza: kabel nie zużywa energii,
     * więc uważa się za działający także wtedy, gdy magazyny są już odłączone i sieć wygląda na pustą.
     */
    private static boolean lacksEnergy(Network network) {
        if (!RefinedStorageApi.INSTANCE.isEnergyRequired()) {
            return false;
        }
        long stored = network.getComponent(EnergyNetworkComponent.class).getStored();
        return stored <= 0 || network.getComponent(GraphNetworkComponent.class).getContainers().stream()
                .anyMatch(container -> container.getNode() instanceof AbstractNetworkNode node && node.getEnergyUsage() > stored);
    }

    @Nullable
    private static NetworkNode node(ProbeContext context) {
        NetworkNodeContainerProvider provider = Storages.find(context,
                //? if neoforge
                RefinedStorageNeoForgeApi.INSTANCE.getNetworkNodeContainerProviderCapability(),
                //? if fabric
                /*RefinedStorageFabricApi.INSTANCE.getNetworkNodeContainerProviderLookup(),*/
                context.side());
        if (provider != null) {
            for (InWorldNetworkNodeContainer container : provider.getContainers()) {
                if (container.getNode().getNetwork() != null) {
                    return container.getNode();
                }
            }
        }
        return null;
    }

    @Override
    protected Reading.Value energy(Network network) {
        EnergyNetworkComponent energy = network.getComponent(EnergyNetworkComponent.class);
        return new Reading.Value(energy.getStored(), energy.getCapacity());
    }

    @Override
    protected void contents(Network network, ObjLongConsumer<Object> output) {
        network.getComponent(StorageNetworkComponent.class).getAll().forEach(entry -> {
            switch (entry.resource()) {
                case ItemResource item -> output.accept(item.item(), entry.amount());
                case FluidResource fluid -> output.accept(fluid.fluid(), entry.amount());
                default -> { }
            }
        });
    }
}
