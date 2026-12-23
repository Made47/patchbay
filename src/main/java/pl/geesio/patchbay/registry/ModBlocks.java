package pl.geesio.patchbay.registry;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.cabinet.CabinetBlock;
import pl.geesio.patchbay.device.MonitorBlock;
import pl.geesio.patchbay.device.ProbeBlock;
import pl.geesio.patchbay.device.RelayBlock;

public final class ModBlocks {
    private ModBlocks() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Patchbay.MODID);

    /** Płytki na ściankach maszyn: odpadają razem z blokiem, na którym wiszą. */
    private static BlockBehaviour.Properties plateProps() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(0.5f)
                .sound(SoundType.METAL)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY);
    }

    public static final DeferredBlock<ProbeBlock> PROBE =
            BLOCKS.register("probe", () -> new ProbeBlock(plateProps()));

    public static final DeferredBlock<RelayBlock> RELAY =
            BLOCKS.register("relay", () -> new RelayBlock(plateProps()));

    public static final DeferredBlock<MonitorBlock> MONITOR =
            BLOCKS.register("monitor", () -> new MonitorBlock(plateProps()));

    public static final DeferredBlock<CabinetBlock> CABINET =
            BLOCKS.register("cabinet", () -> new CabinetBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0f, 6.0f)
                    .sound(SoundType.METAL)));
}
