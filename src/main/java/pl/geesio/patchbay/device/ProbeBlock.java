package pl.geesio.patchbay.device;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;

/** Sonda - tylko odczytuje stan maszyny, na której wisi. */
public class ProbeBlock extends DeviceBlock {
    public static final MapCodec<ProbeBlock> CODEC = simpleCodec(ProbeBlock::new);

    public ProbeBlock(Properties props) {
        super(props, 4, 2);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
