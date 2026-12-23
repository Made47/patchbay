package pl.geesio.patchbay.link;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import pl.geesio.patchbay.cabinet.CabinetBlock;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.platform.Platform;
import pl.geesio.patchbay.platform.ToolItem;
import pl.geesio.patchbay.registry.ModDataComponents;

/** Łącznik: klik w szafę wybiera ją, klik w urządzenie podłącza je lub odłącza. */
public class LinkerItem extends ToolItem {
    public LinkerItem(Properties props) {
        super(props);
    }

    /** Przed blokiem, bo szafa sama reaguje na kliknięcie. */
    @Override
    public InteractionResult useOnBlock(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        Block block = level.getBlockState(pos).getBlock();
        boolean cabinet = block instanceof CabinetBlock;
        if (player == null || !player.mayBuild() || !(cabinet || block instanceof DeviceBlock)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            String message = cabinet ? select(stack, level, pos) : toggle(stack, level, pos);
            Platform.showMessage(player, Component.translatable(message));
        }
        return Platform.done(level);
    }

    private static String select(ItemStack stack, Level level, BlockPos pos) {
        ModDataComponents.setSelectedCabinet(stack, GlobalPos.of(level.dimension(), pos.immutable()));
        return "message.patchbay.cabinet_selected";
    }

    private static String toggle(ItemStack stack, Level level, BlockPos pos) {
        GlobalPos selected = ModDataComponents.getSelectedCabinet(stack);
        if (selected == null) {
            return "message.patchbay.no_cabinet_selected";
        }
        if (!selected.dimension().equals(level.dimension())) {
            return "message.patchbay.other_dimension";
        }
        return Links.toggle(level, selected.pos(), pos).translationKey();
    }

    /** Shift + klik w powietrze czyści wybór. */
    @Override
    protected boolean useInAir(ItemStack stack, Level level, Player player) {
        if (!player.isSecondaryUseActive() || ModDataComponents.getSelectedCabinet(stack) == null) {
            return false;
        }
        if (!level.isClientSide()) {
            ModDataComponents.setSelectedCabinet(stack, null);
            Platform.showMessage(player, Component.translatable("message.patchbay.selection_cleared"));
        }
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return ModDataComponents.getSelectedCabinet(stack) != null || super.isFoil(stack);
    }

    @Override
    protected Component hint(ItemStack stack) {
        GlobalPos selected = ModDataComponents.getSelectedCabinet(stack);
        if (selected == null) {
            return Component.translatable("tooltip.patchbay.linker.empty").withStyle(ChatFormatting.GRAY);
        }
        BlockPos pos = selected.pos();
        return Component.translatable("tooltip.patchbay.linker.selected", pos.getX(), pos.getY(), pos.getZ())
                .withStyle(ChatFormatting.GRAY);
    }
}
