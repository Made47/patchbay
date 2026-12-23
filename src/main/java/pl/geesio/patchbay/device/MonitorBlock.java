package pl.geesio.patchbay.device;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.link.Links;

/** Monitor - pokazuje wartości i ostrzeżenia z szafy. */
public class MonitorBlock extends DeviceBlock {
    public static final MapCodec<MonitorBlock> CODEC = simpleCodec(MonitorBlock::new);

    public MonitorBlock(Properties props) {
        super(props, 0, 2);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MonitorBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MonitorBlockEntity monitor) {
            CabinetBlockEntity cabinet = Links.cabinetOf(level, monitor);
            if (cabinet == null) {
                player.displayClientMessage(Component.translatable("message.patchbay.monitor_not_linked"), true);
            } else {
                player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                                new MonitorMenu(id, inventory, monitor, cabinet), getName()),
                        buffer -> MonitorMenu.SOURCES_CODEC.encode(buffer, monitor.getSources()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
