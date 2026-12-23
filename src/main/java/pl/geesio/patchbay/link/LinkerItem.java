package pl.geesio.patchbay.link;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import pl.geesio.patchbay.cabinet.CabinetBlock;
import pl.geesio.patchbay.device.DeviceBlock;
import pl.geesio.patchbay.registry.ModDataComponents;

import java.util.List;

/** Łącznik: klik w szafę wybiera ją, klik w urządzenie podłącza je lub odłącza. */
public class LinkerItem extends Item {
    public LinkerItem(Properties props) {
        super(props);
    }

    /** Przed blokiem, bo szafa sama reaguje na kliknięcie. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        Block block = level.getBlockState(pos).getBlock();
        boolean cabinet = block instanceof CabinetBlock;
        if (player == null || !player.mayBuild() || !(cabinet || block instanceof DeviceBlock)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            String message = cabinet ? select(stack, level, pos) : toggle(stack, level, pos);
            player.displayClientMessage(Component.translatable(message), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static String select(ItemStack stack, Level level, BlockPos pos) {
        stack.set(ModDataComponents.SELECTED_CABINET, GlobalPos.of(level.dimension(), pos.immutable()));
        return "message.patchbay.cabinet_selected";
    }

    private static String toggle(ItemStack stack, Level level, BlockPos pos) {
        GlobalPos selected = stack.get(ModDataComponents.SELECTED_CABINET);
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || !stack.has(ModDataComponents.SELECTED_CABINET)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            stack.remove(ModDataComponents.SELECTED_CABINET);
            player.displayClientMessage(Component.translatable("message.patchbay.selection_cleared"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.SELECTED_CABINET) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GlobalPos selected = stack.get(ModDataComponents.SELECTED_CABINET);
        if (selected == null) {
            tooltip.add(Component.translatable("tooltip.patchbay.linker.empty").withStyle(ChatFormatting.GRAY));
        } else {
            BlockPos pos = selected.pos();
            tooltip.add(Component.translatable("tooltip.patchbay.linker.selected", pos.getX(), pos.getY(), pos.getZ())
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
