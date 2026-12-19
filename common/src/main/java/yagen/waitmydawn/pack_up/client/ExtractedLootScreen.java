package yagen.waitmydawn.pack_up.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.storage.Pages;

import java.util.ArrayList;
import java.util.List;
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
            protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
                // The screen draws toolbar labels independently of widget hit areas.
            }
        };
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        var lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        if (hoveredSlot != null && hoveredSlot.index < Pages.SIZE) {
            lines.add(ScreenActions.label("take_all").withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        renderPanel(graphics);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        renderReturnHighlight(graphics, mouseX, mouseY);
        renderToolbar(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        renderLootLabels(graphics);
    }

    @Override
    protected void chestSection(GuiGraphicsExtractor graphics, int y, int textureY, int height) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST_TEXTURE, leftPos, topPos + y,
                0, textureY, imageWidth, height, 256, 256);
    }
}
