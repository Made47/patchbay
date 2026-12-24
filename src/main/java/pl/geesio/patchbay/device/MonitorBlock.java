package pl.geesio.patchbay.device;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.cabinet.CabinetBlockEntity;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.network.MonitorSourcesPayload;
import pl.geesio.patchbay.platform.MachineBlock;
import pl.geesio.patchbay.platform.Network;
import pl.geesio.patchbay.platform.Platform;

/** Monitor - pokazuje wartości i ostrzeżenia z szafy. Sąsiednie monitory łączy {@link MonitorWall}. */
public class MonitorBlock extends DeviceBlock {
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

    /**
     * Ze wciśniętym Shift monitor zostaje osobny, tak jak skrzynia. Nie dotyczy to maszyn: na nich bez Shift
     * otworzyłoby się okno, więc Shift nie znaczy, że gracz chce osobnego ekranu.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            MonitorWall.place(level, pos, placer instanceof Player player && player.isSecondaryUseActive()
                    && !reactsToClick(level, supportPos(pos, state)));
        }
    }

    /** Okna maszyny nie da się wykryć bez kliknięcia, więc liczy się każdy blok z BlockEntity, a do tego np. stół rzemieślniczy. */
    private static boolean reactsToClick(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) != null || level.getBlockState(pos).getMenuProvider(level, pos) != null;
    }

    @Override
    protected MachineBlock create(Properties props) {
        return new MonitorBlock(props);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MonitorBlockEntity(pos, state);
    }

    @Override
    protected boolean hasScreen() {
        return true;
    }

    @Override
    protected void openScreen(BlockState state, Level level, BlockPos pos, Player player) {
        MonitorBlockEntity monitor = MonitorWall.controller(level, pos);
        if (monitor == null) {
            return;
        }
        CabinetBlockEntity cabinet = Links.cabinetOf(level, monitor);
        if (cabinet == null) {
            Platform.showMessage(player, Component.translatable("message.patchbay.monitor_not_linked"));
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                new MonitorMenu(id, inventory, monitor, pos, cabinet), getName()));
        if (player instanceof ServerPlayer serverPlayer && player.containerMenu instanceof MonitorMenu menu) {
            Network.toPlayer(serverPlayer, new MonitorSourcesPayload(menu.containerId, menu.getCapacity(), monitor.getSources()));
        }
    }
}
