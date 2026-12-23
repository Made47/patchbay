package pl.geesio.patchbay.device;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import pl.geesio.patchbay.platform.MachineBlock;

/** Przekaźnik - podaje sygnał redstone maszynie, na której wisi. */
public class RelayBlock extends DeviceBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public RelayBlock(Properties props) {
        super(props, 4, 2);
        registerDefaultState(defaultBlockState().setValue(POWERED, false));
    }

    @Override
    protected MachineBlock create(Properties props) {
        return new RelayBlock(props);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED);
    }

    /** Przełącza przekaźnik. Nic nie robi, jeśli w tym miejscu go nie ma lub stan się nie zmienia. */
    public static void setPowered(Level level, BlockPos pos, boolean powered) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof RelayBlock && state.getValue(POWERED) != powered) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
        }
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    /**
     * Tylko słaby sygnał i tylko w stronę maszyny. Silny przeszedłby przez nią dalej
     * i włączał maszyny stojące obok.
     */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(POWERED) && side == state.getValue(FACING) ? 15 : 0;
    }
}
