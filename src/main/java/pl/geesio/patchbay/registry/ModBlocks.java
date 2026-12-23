package pl.geesio.patchbay.registry;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import pl.geesio.patchbay.cabinet.CabinetBlock;
import pl.geesio.patchbay.device.MonitorBlock;
import pl.geesio.patchbay.device.ProbeBlock;
import pl.geesio.patchbay.device.RelayBlock;
import pl.geesio.patchbay.platform.Registrar;
//? if >=26.4
/*import net.minecraft.world.level.block.sounds.BlockSoundSets;*/
//? if <26.4
import net.minecraft.world.level.block.SoundType;

import java.util.function.Supplier;

public final class ModBlocks {
    private ModBlocks() {}

    public static final Supplier<ProbeBlock> PROBE = Registrar.block("probe", ProbeBlock::new, ModBlocks::plate);
    public static final Supplier<RelayBlock> RELAY = Registrar.block("relay", RelayBlock::new, ModBlocks::plate);
    public static final Supplier<MonitorBlock> MONITOR = Registrar.block("monitor", MonitorBlock::new, ModBlocks::plate);
    public static final Supplier<CabinetBlock> CABINET = Registrar.block("cabinet", CabinetBlock::new,
            () -> metal().strength(2.0f, 6.0f));

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .sound(/*? if >=26.4 {*//*BlockSoundSets.METAL*//*?} else {*/SoundType.METAL/*?}*/);
    }

    /** Płytki na ściankach maszyn: odpadają razem z blokiem, na którym wiszą. */
    private static BlockBehaviour.Properties plate() {
        return metal().strength(0.5f).noOcclusion().pushReaction(PushReaction./*? if >=26.3 {*//*POPPED*//*?} else {*/DESTROY/*?}*/);
    }

    public static void init() {}
}
