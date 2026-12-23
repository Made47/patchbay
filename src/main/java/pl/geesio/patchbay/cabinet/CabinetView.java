package pl.geesio.patchbay.cabinet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.rule.Rule;
import pl.geesio.patchbay.rule.RuleStatus;

import java.util.List;

/**
 * To, co okno szafy wie o serwerze.
 *
 * @param revision numer wersji reguł; zapis oparty na starszej wersji zostaje odrzucony
 */
public record CabinetView(int revision, List<Device> devices, List<Rule> rules, List<RuleStatus> statuses) {
    public static final CabinetView EMPTY = new CabinetView(-1, List.of(), List.of(), List.of());

    /** @param block sonda, przekaźnik albo monitor; powietrze, gdy chunk nie jest załadowany (tak samo machine) */
    public record Device(BlockPos pos, Block block, Block machine) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Device> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Device::pos,
                ByteBufCodecs.registry(Registries.BLOCK), Device::block,
                ByteBufCodecs.registry(Registries.BLOCK), Device::machine,
                Device::new);

        static Device unloaded(BlockPos pos) {
            return new Device(pos, Blocks.AIR, Blocks.AIR);
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, CabinetView> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CabinetView::revision,
            Device.STREAM_CODEC.apply(ByteBufCodecs.list(CabinetBlockEntity.MAX_DEVICES)), CabinetView::devices,
            Rule.LIST_STREAM_CODEC, CabinetView::rules,
            RuleStatus.STREAM_CODEC.apply(ByteBufCodecs.list(CabinetBlockEntity.MAX_RULES)), CabinetView::statuses,
            CabinetView::new);

    @Nullable
    public Device device(BlockPos pos) {
        for (Device device : devices) {
            if (device.pos().equals(pos)) {
                return device;
            }
        }
        return null;
    }
}
