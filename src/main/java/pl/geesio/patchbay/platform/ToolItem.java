package pl.geesio.patchbay.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
//? if <26.1
import net.minecraft.world.InteractionResultHolder;
//? if >=26.1 {
/*import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
*///?} else {
import java.util.List;
//?}
//? if fabric
/*import net.fabricmc.fabric.api.event.player.UseBlockCallback;*/

/** Narzędzie, które reaguje na kliknięcie przed blokiem. */
public abstract class ToolItem extends Item {
    protected ToolItem(Properties props) {
        super(props);
    }

    /** Klik w blok, zanim zareaguje sam blok. */
    public abstract InteractionResult useOnBlock(ItemStack stack, UseOnContext context);

    /** Klik w powietrze; true, jeśli coś zrobił. */
    protected abstract boolean useInAir(ItemStack stack, Level level, Player player);

    protected abstract Component hint(ItemStack stack);

    //? if !fabric {
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return useOnBlock(stack, context);
    }
    //?}

    //? if fabric {
    /*public static void attach() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            return !player.isSpectator() && stack.getItem() instanceof ToolItem tool
                    ? tool.useOnBlock(stack, new UseOnContext(player, hand, hit)) : InteractionResult.PASS;
        });
    }
    *///?}

    //? if >=26.1 {
    /*@Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return useInAir(player.getItemInHand(hand), level, player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(hint(stack));
    }
    *///?} else {
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return useInAir(stack, level, player) ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide())
                : InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, /*? if >=1.20.5 {*/TooltipContext context/*?} else {*//*Level context*//*?}*/, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(hint(stack));
    }
    //?}
}
