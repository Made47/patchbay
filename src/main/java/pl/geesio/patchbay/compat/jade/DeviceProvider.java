package pl.geesio.patchbay.compat.jade;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.device.DeviceBlockEntity;
import pl.geesio.patchbay.device.MonitorBlockEntity;
import pl.geesio.patchbay.device.MonitorWall;
import pl.geesio.patchbay.device.RelayBlock;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Sonda, przekaźnik i monitor: szafa, do której są podłączone, a dla przekaźnika także jego stan. */
enum DeviceProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        MonitorBlockEntity monitor = MonitorWall.controller(accessor.getLevel(), accessor.getPosition());
        if ((monitor != null ? monitor : accessor.getBlockEntity()) instanceof DeviceBlockEntity device) {
            data.putBoolean("linked", device.getCabinet() != null);
            if (device.getCabinet() != null) {
                data.putLong("cabinet", device.getCabinet().asLong());
            }
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BlockState state = accessor.getBlockState();
        if (state.hasProperty(RelayBlock.POWERED)) {
            boolean on = state.getValue(RelayBlock.POWERED);
            tooltip.add(Component.translatable(on ? "jade.patchbay.relay_on" : "jade.patchbay.relay_off")
                    .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        CompoundTag data = accessor.getServerData();
        if (data.getBoolean("linked")) {
            BlockPos cabinet = BlockPos.of(data.getLong("cabinet"));
            tooltip.add(Component.translatable("jade.patchbay.linked", cabinet.toShortString()));
        } else if (data.contains("linked")) {
            tooltip.add(Component.translatable("monitor.patchbay.not_linked").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return Patchbay.id("device");
    }
}
