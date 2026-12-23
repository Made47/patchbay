package pl.geesio.patchbay.device;

import pl.geesio.patchbay.platform.MachineBlock;

/** Sonda - tylko odczytuje stan maszyny, na której wisi. */
public class ProbeBlock extends DeviceBlock {
    public ProbeBlock(Properties props) {
        super(props, 4, 2);
    }

    @Override
    protected MachineBlock create(Properties props) {
        return new ProbeBlock(props);
    }
}
