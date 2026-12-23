package pl.geesio.patchbay.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
//? if >=1.20.5 <26.3
import com.mojang.serialization.MapCodec;
//? if <1.20.5
/*import net.minecraft.world.InteractionHand;*/

/** Blok z {@link SavedBlockEntity}: usuwanie i klikanie wyglądają inaczej w różnych wersjach gry. */
public abstract class MachineBlock extends BaseEntityBlock {
    protected MachineBlock(Properties props) {
        super(props);
    }

    /** Nowy blok tego samego rodzaju. */
    protected abstract MachineBlock create(Properties props);

    protected boolean hasScreen() {
        return false;
    }

    /** Kliknięcie przez gracza, tylko na serwerze i tylko gdy {@link #hasScreen}. */
    protected void openScreen(BlockState state, Level level, BlockPos pos, Player player) {}

    private InteractionResult click(BlockState state, Level level, BlockPos pos, Player player) {
        if (!hasScreen()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            openScreen(state, level, pos, player);
        }
        return Platform.done(level);
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return click(state, level, pos, player);
    }
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return click(state, level, pos, player);
    }
    *///?}

    //? if >=1.20.5 <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(this::create);
    }
    //?}

    //? if <26.1 {
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SavedBlockEntity entity) {
            entity.onBroken(level, pos, state);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
    //?}

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
