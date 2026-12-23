package pl.geesio.patchbay.device;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Przekaźnik - podaje sygnał redstone maszynie, na której wisi. */
public class RelayBlock extends DeviceBlock {
    public static final MapCodec<RelayBlock> CODEC = simpleCodec(RelayBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public RelayBlock(Properties props) {
        super(props, 4, 2);
        registerDefaultState(defaultBlockState().setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED);
    }

    /** Przełącza przekaźnik. Nic nie robi, jeśli w tym miejscu go nie ma lub stan się nie zmienia. */
    public static void setPowered(Level level, BlockPos pos, boolean powered) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof RelayBlock relay && state.getValue(POWERED) != powered) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
            relay.notifySupport(level, pos, state);
        }
    }

    /** Silny sygnał przechodzi przez maszynę, więc jej sąsiedzi też muszą dostać aktualizację. */
    private void notifySupport(Level level, BlockPos pos, BlockState state) {
        level.updateNeighborsAt(supportPos(pos, state), this);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** Sygnał idzie tylko do maszyny, żeby przekaźnik nie włączał przypadkiem sąsiednich bloków. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(POWERED) && side == state.getValue(FACING) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return getSignal(state, level, pos, side);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        super.onRemove(state, level, pos, newState, moved);
        if (!moved && !state.is(newState.getBlock()) && state.getValue(POWERED)) {
            notifySupport(level, pos, state);
        }
    }
}
