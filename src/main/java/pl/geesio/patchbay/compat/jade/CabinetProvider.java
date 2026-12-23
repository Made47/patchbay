package pl.geesio.patchbay.compat.jade;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.rule.RuleStatus;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Szafa: liczba urządzeń, działających reguł i reguł bez danych. */
enum CabinetProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof CabinetBlockEntity cabinet) {
            data.putInt("devices", cabinet.getDevices().size());
            data.putInt("rules", cabinet.getRules().size());
            data.putInt("active", count(cabinet, RuleStatus.State.ACTIVE));
            data.putInt("errors", count(cabinet, RuleStatus.State.ERROR));
        }
    }

    private static int count(CabinetBlockEntity cabinet, RuleStatus.State state) {
        return (int) cabinet.getStatuses().stream().filter(status -> status.state() == state).count();
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains("devices")) {
            return;
        }
        tooltip.add(Component.translatable("gui.patchbay.devices", data.getInt("devices"), CabinetBlockEntity.MAX_DEVICES));
        tooltip.add(Component.translatable("jade.patchbay.rules", data.getInt("active"), data.getInt("rules")));
        if (data.getInt("errors") > 0) {
            tooltip.add(Component.translatable("monitor.patchbay.errors", data.getInt("errors")).withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return Patchbay.id("cabinet");
    }
}
