package pl.geesio.patchbay.device;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.link.Links;

/** Monitor - pokazuje wartości i ostrzeżenia z szafy. Sąsiednie monitory łączy {@link MonitorWall}. */
public class MonitorBlock extends DeviceBlock {
    public static final MapCodec<MonitorBlock> CODEC = simpleCodec(MonitorBlock::new);

    /** Strony ekranu, z którymi monitor jest połączony; model nie ma tam ramki. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    public static final BooleanProperty BOTTOM = BooleanProperty.create("bottom");

    public MonitorBlock(Properties props) {
        super(props, 0, 2);
        registerDefaultState(joined(defaultBlockState(), ScreenPart.SINGLE));
    }

    static BlockState joined(BlockState state, ScreenPart part) {
        return state.setValue(LEFT, part.column() > 0).setValue(RIGHT, part.column() < part.width() - 1)
                .setValue(TOP, part.row() > 0).setValue(BOTTOM, part.row() < part.height() - 1);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LEFT, RIGHT, TOP, BOTTOM);
    }

    /** Ze wciśniętym Shift monitor zostaje osobny, tak jak skrzynia. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            MonitorWall.place(level, pos, placer instanceof Player player && player.isSecondaryUseActive());
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            MonitorWall.remove(level, pos, state);
        }
        super.onRemove(state, level, pos, newState, moved);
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
        MonitorBlockEntity monitor = level.isClientSide ? null : MonitorWall.controller(level, pos);
        if (monitor != null) {
            CabinetBlockEntity cabinet = Links.cabinetOf(level, monitor);
            if (cabinet == null) {
                player.displayClientMessage(Component.translatable("message.patchbay.monitor_not_linked"), true);
            } else {
                player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                                new MonitorMenu(id, inventory, monitor, pos, cabinet), getName()),
                        buffer -> MonitorMenu.writeOpening(buffer, monitor));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
