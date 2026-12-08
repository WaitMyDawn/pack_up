package yagen.waitmydawn.pack_up.storage.valueio;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import yagen.waitmydawn.pack_up.storage.LootPackage;

import java.util.function.Consumer;

public final class PageContainerItem extends Item {
    public PageContainerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        LootPackage.open(level, player, hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flags) {
        super.appendHoverText(stack, context, display, tooltip, flags);
        tooltip.accept(LootPackage.summaryTooltip(stack));
    }
}
