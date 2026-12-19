package yagen.waitmydawn.pack_up.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.storage.Pages;

import java.util.ArrayList;
import java.util.function.Consumer;

public final class ExtractedLootScreen extends AbstractExtractedLootScreen {
    public ExtractedLootScreen(LootMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected ToolbarControl createControl(int x, int y, int width, int height, Component label,
                                           boolean playClick, Consumer<Boolean> action) {
        return new ToolbarControl(x, y, width, height, label, playClick, action) {
            @Override
            protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
                // The screen draws toolbar labels independently of widget hit areas.
            }
        };
    }

    @Override
    protected void updateSlotWidgets() {
        // Slot widgets use absolute coordinates, so reserve the toolbar space before creating them.
        fitPanelBelowToolbar();
        var widgets = new ArrayList<SlotWidget>(menu.slots.size());
        var defaultTooltip = SlotWidget.defaultTooltip(minecraft);
        SlotWidget.TooltipProvider lootTooltip = (slot, stack) -> {
            var lines = new ArrayList<>(getTooltipFromItem(minecraft, stack));
            lines.add(ScreenActions.label("take_all").withStyle(ChatFormatting.GRAY));
            return Tooltip.createForItem(lines, stack);
        };
        for (var slot : menu.slots) {
            var tooltip = slot.index < Pages.SIZE ? lootTooltip : defaultTooltip;
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, tooltip) {
                @Override
                protected void extractSlotHighlight(GuiGraphicsExtractor graphics, Identifier sprite) {
                    if (!ReturnHighlight.replacesVanilla(menu, slot)) super.extractSlotHighlight(graphics, sprite);
                }
            });
        }
        setSlotWidgets(widgets);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        renderPanel(graphics);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        super.extractContents(graphics);
        var window = minecraft.getWindow();
        renderReturnHighlight(graphics, minecraft.mouseHandler.getScaledXPos(window),
                minecraft.mouseHandler.getScaledYPos(window));
        renderToolbar(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        renderLootLabels(graphics);
    }

    @Override
    protected void chestSection(GuiGraphicsExtractor graphics, int y, int textureY, int height) {
        graphics.blit(GuiPipeline.TEXTURED, CHEST_TEXTURE, leftPos, topPos + y,
                0, textureY, imageWidth, height, 256, 256);
    }
}
