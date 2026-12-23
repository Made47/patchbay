package pl.geesio.patchbay.compat.jade;

import pl.geesio.patchbay.cabinet.CabinetBlock;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.device.DeviceBlockEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Podpowiedzi Jade. Klasę ładuje tylko Jade. */
@WailaPlugin
public class PatchbayJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(CabinetProvider.Data.INSTANCE, CabinetBlockEntity.class);
        registration.registerBlockDataProvider(DeviceProvider.Data.INSTANCE, DeviceBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(CabinetProvider.INSTANCE, CabinetBlock.class);
        registration.registerBlockComponent(DeviceProvider.INSTANCE, DeviceBlock.class);
    }
}
