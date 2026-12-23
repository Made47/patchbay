package pl.geesio.patchbay.device;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import pl.geesio.patchbay.platform.MachineBlock;
//? if >=26.1 {
/*import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ScheduledTickAccess;
*///?} else {
import net.minecraft.world.level.LevelAccessor;
//?}

/**
 * Płytka przyczepiona do ścianki maszyny. FACING wskazuje kierunek od maszyny,
 * czyli maszyna stoi po stronie przeciwnej.
 */
public abstract class DeviceBlock extends MachineBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private final VoxelShape[] shapes = new VoxelShape[6];

    /** @param inset odstęp płytki od krawędzi ścianki, @param thickness jej grubość (w pikselach) */
    protected DeviceBlock(Properties props, double inset, double thickness) {
        super(props);
        double a = inset;
        double b = 16 - inset;
        double t = thickness;
        shapes[Direction.UP.ordinal()] = Block.box(a, 0, a, b, t, b);
        shapes[Direction.DOWN.ordinal()] = Block.box(a, 16 - t, a, b, 16, b);
        shapes[Direction.NORTH.ordinal()] = Block.box(a, a, 16 - t, b, b, 16);
        shapes[Direction.SOUTH.ordinal()] = Block.box(a, a, 0, b, b, t);
        shapes[Direction.WEST.ordinal()] = Block.box(16 - t, a, a, 16, b, b);
        shapes[Direction.EAST.ordinal()] = Block.box(0, a, a, t, b, b);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Pozycja bloku, na którym wisi płytka. */
    public static BlockPos supportPos(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING).getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** Maszyny często nie mają pełnych ścianek, więc wystarczy dowolny blok, którego nie da się zastąpić. */
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState support = level.getBlockState(supportPos(pos, state));
        return !support.canBeReplaced() && !(support.getBlock() instanceof DeviceBlock);
    }

    //? if >=26.1 {
    /*@Override
    public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                  BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return isDetached(state, direction, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
    }
    *///?} else {
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return isDetached(state, direction, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }
    //?}

    private static boolean isDetached(BlockState state, Direction direction, LevelReader level, BlockPos pos) {
        return direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(FACING).ordinal()];
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeviceBlockEntity(pos, state);
    }
}
