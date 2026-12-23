package pl.geesio.patchbay.cabinet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.platform.Wire;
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
        static Device read(FriendlyByteBuf buffer) {
            return new Device(buffer.readBlockPos(), Wire.readBlock(buffer), Wire.readBlock(buffer));
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(pos);
            Wire.writeBlock(buffer, block);
            Wire.writeBlock(buffer, machine);
        }

        static Device unloaded(BlockPos pos) {
            return new Device(pos, Blocks.AIR, Blocks.AIR);
        }
    }

    public static CabinetView read(FriendlyByteBuf buffer) {
        return new CabinetView(buffer.readVarInt(), Wire.readList(buffer, CabinetBlockEntity.MAX_DEVICES, Device::read),
                Rule.readList(buffer), Wire.readList(buffer, CabinetBlockEntity.MAX_RULES, RuleStatus::read));
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(revision);
        Wire.writeList(buffer, devices, (b, device) -> device.write(b));
        Rule.writeList(buffer, rules);
        Wire.writeList(buffer, statuses, (b, status) -> status.write(b));
    }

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
