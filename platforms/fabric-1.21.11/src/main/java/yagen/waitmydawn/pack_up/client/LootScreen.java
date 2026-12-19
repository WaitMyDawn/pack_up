package yagen.waitmydawn.pack_up.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.menu.LootLayout;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.storage.Pages;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class LootScreen extends AbstractContainerScreen<LootMenu> {
    private static final Identifier CHEST_TEXTURE =
            Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private final ItemStack packageIcon = new ItemStack(Platform.packageItem());

    private LootToolbar toolbar;
    private AbstractWidget previous;
    private AbstractWidget page;
    private AbstractWidget next;
    private AbstractWidget packageButton;
    private String packageHint;
    private AbstractWidget sortButton;
    private EditBox jump;
    private PackageTitle packageTitle;
    private final ReturnHighlight returnHighlight = new ReturnHighlight();
    private final LootSearch search;

    public LootScreen(LootMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = LootLayout.WIDTH;
        imageHeight = LootLayout.HEIGHT;
        inventoryLabelY = LootLayout.PLAYER_PANEL_TOP + 2;
        search = new LootSearch(menu);
    }

    @Override
    protected void init() {
        super.init();
        topPos = Math.max(topPos, LootToolbar.CONTROL_SIZE + LootToolbar.PANEL_GAP + 2);
        toolbar = new LootToolbar(leftPos + imageWidth / 2, topPos, leftPos + imageWidth,
                LootToolbar.pageWidth(font, menu.total()));

        int navigationY = toolbar.navigationY(font);
        int navigationHeight = toolbar.navigationHeight(font);
        previous = control("previous", "previous_controls", toolbar.previousX(), navigationY, LootToolbar.CONTROL_SIZE, navigationHeight, true,
                shift -> navigate(shift ? LootMenu.FIRST : LootMenu.PREVIOUS));
        page = control("page", "page", toolbar.pageX(), navigationY, toolbar.pageWidth(), navigationHeight, true, ignored -> beginJump());
        next = control("next", "next_controls", toolbar.nextX(), navigationY, LootToolbar.CONTROL_SIZE, navigationHeight, true,
                shift -> navigate(shift ? LootMenu.LAST : LootMenu.NEXT));
        packageHint = ScreenActions.packageHint(menu);
        packageButton = control("package", packageHint, toolbar.packageX(), toolbar.packageY(),
                LootToolbar.CONTROL_SIZE, LootToolbar.CONTROL_SIZE, false, this::pack);
        sortButton = control("sort", "sort_controls", toolbar.sortX(), toolbar.packageY(),
                LootToolbar.CONTROL_SIZE, LootToolbar.CONTROL_SIZE, true, this::sort);
        updateSortTooltip();

        jump = addRenderableWidget(new EditBox(font, toolbar.pageX(), toolbar.textY(font),
                toolbar.pageWidth() / 2, font.lineHeight + 1, ScreenActions.label("page")));
        jump.setBordered(false);
        jump.setMaxLength(10);
        jump.setFilter(value -> value.chars().allMatch(c -> c >= '0' && c <= '9'));
        jump.setResponder(this::positionJump);
        jump.setVisible(false);
        packageTitle = addRenderableWidget(new PackageTitle(font, leftPos + titleLabelX - 4,
                topPos + titleLabelY - 2, LootSearch.TOGGLE_X - titleLabelX));
        addRenderableWidget(search.createField(font, leftPos, topPos));
        int searchY = topPos + LootSearch.BUTTON_Y;
        int size = LootSearch.BUTTON_SIZE;
        var searchButton = control("search", "search", leftPos + LootSearch.TOGGLE_X, searchY, size, size, true, ignored -> {
            if (jump.isVisible()) endJump(false);
            if (packageTitle.isVisible()) packageTitle.finish(menu, false);
            search.toggle(this::setFocused);
        });
        var previousMatch = control("search_previous", "search_previous", leftPos + LootSearch.PREVIOUS_X, searchY, size, size, true,
                ignored -> search.navigate(false));
        var nextMatch = control("search_next", "search_next", leftPos + LootSearch.NEXT_X, searchY, size, size, true,
                ignored -> search.navigate(true));
        search.bindButtons(searchButton, previousMatch, nextMatch, shown -> {
            previousMatch.visible = nextMatch.visible = shown;
        });
        updateControls();
    }

    private AbstractWidget control(String label, String hint, int x, int y, int width, int height,
                                   boolean playClick, Consumer<Boolean> action) {
        var control = new AbstractWidget(x, y, width, height, ScreenActions.label(label)) {
            @Override
            public void playDownSound(SoundManager soundManager) {
                if (playClick) super.playDownSound(soundManager);
            }

            @Override
            public void onClick(MouseButtonEvent event, boolean doubleClick) {
                action.accept(event.hasShiftDown());
            }

            @Override
            public boolean keyPressed(KeyEvent event) {
                if (isActive() && (event.isSelection())) {
                    playDownSound(Minecraft.getInstance().getSoundManager());
                    action.accept(event.hasShiftDown());
                    return true;
                }
                return false;
            }

            @Override
            protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                // The screen aligns its labels independently of the widget hit areas.
            }

            @Override
            protected void updateWidgetNarration(NarrationElementOutput output) {
                defaultButtonNarrationText(output);
            }
        };
        control.setTooltip(Tooltip.create(ScreenActions.label(hint)));
        return addRenderableWidget(control);
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        var lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        if (hoveredSlot != null && hoveredSlot.index < Pages.SIZE) {
            lines.add(ScreenActions.label("take_all").withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    private void navigate(int command) {
        if (jump.isVisible()) endJump(false);
        ScreenActions.send(menu, command);
    }

    private void pack(boolean all) {
        if (jump.isVisible()) endJump(false);
        ScreenActions.send(menu, all ? LootMenu.PACK_ALL : LootMenu.PACK_PAGE);
    }

    private void sort(boolean all) {
        if (jump.isVisible()) endJump(false);
        ScreenActions.sort(menu, all);
    }

    private void updateSortTooltip() {
        sortButton.setMessage(ScreenActions.sortLabel());
        sortButton.setTooltip(Tooltip.create(ScreenActions.sortLabel().append("\n").append(ScreenActions.label("sort_controls"))));
    }

    private void cycleSort() {
        if (jump.isVisible()) endJump(false);
        ScreenActions.cycleSort();
        updateSortTooltip();
        sortButton.playDownSound(Minecraft.getInstance().getSoundManager());
    }

    private void choosePages() {
        if (jump.isVisible()) endJump(false);
        ScreenActions.send(menu, LootMenu.PACK_SELECTED);
    }

    private void beginJump() {
        jump.setValue(Integer.toString(menu.page() + 1));
        positionJump(jump.getValue());
        jump.setVisible(true);
        page.visible = false;
        setFocused(jump);
        jump.setHighlightPos(0);
    }

    private void positionJump(String value) {
        int right = toolbar.currentPageRight(font);
        int width = Math.min(right - toolbar.pageX(), Math.max(font.width(value) + 1, 8));
        jump.setWidth(width);
        jump.setX(right - width);
    }

    private void endJump(boolean submit) {
        if (submit) ScreenActions.jump(menu, jump.getValue());
        jump.setVisible(false);
        jump.setFocused(false);
        page.visible = true;
        setFocused(page);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        search.tick();
        updateControls();
    }

    private void updateControls() {
        int count = menu.total();
        int width = LootToolbar.pageWidth(font, count);
        if (width != toolbar.pageWidth()) {
            toolbar = new LootToolbar(toolbar.centerX(), toolbar.panelTop(), toolbar.rightEdge(), width);
            previous.setX(toolbar.previousX());
            page.setX(toolbar.pageX());
            page.setWidth(width);
            next.setX(toolbar.nextX());
            packageButton.setX(toolbar.packageX());
            sortButton.setX(toolbar.sortX());
            if (jump.isVisible()) positionJump(jump.getValue());
        }
        page.setMessage(ScreenActions.label("page").append(" " + visiblePage() + " / " + count));
        page.active = count > 0;
        previous.active = menu.page() > 0;
        next.active = menu.page() + 1 < count;
        packageButton.visible = menu.canPack();
        packageButton.active = packageButton.visible && (count > 0 || menu.selectingPages());
        var hint = ScreenActions.packageHint(menu);
        if (!hint.equals(packageHint)) {
            packageHint = hint;
            packageButton.setTooltip(Tooltip.create(ScreenActions.label(hint)));
        }
    }

    private int visiblePage() {
        return menu.total() == 0 ? 0 : menu.page() + 1;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (search.field().isFocused()) {
            int key = event.key();
            if (key == GLFW.GLFW_KEY_ESCAPE) search.toggle(this::setFocused);
            else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) search.navigate(true);
            else search.field().keyPressed(event);
            return true;
        }
        if (packageTitle.isVisible()) {
            if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER || event.key() == GLFW.GLFW_KEY_ESCAPE) {
                packageTitle.finish(menu, event.key() != GLFW.GLFW_KEY_ESCAPE);
                setFocused(null);
            } else packageTitle.keyPressed(event);
            return true;
        }
        if (jump.isVisible()) {
            if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                endJump(true);
                return true;
            }
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                endJump(false);
                return true;
            }
            return jump.keyPressed(event);
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (packageTitle.isVisible() && !packageTitle.isMouseOver(event.x(), event.y())) {
            packageTitle.finish(menu, false);
            setFocused(null);
        } else if (!search.isOpen() && !packageTitle.isVisible() && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && packageTitle.pointsAt(menu, title, event.x(), event.y())) {
            if (jump.isVisible()) endJump(false);
            packageTitle.begin(menu, title);
            setFocused(packageTitle);
            return true;
        }
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT && packageButton.active && menu.canPack() && packageButton.isMouseOver(event.x(), event.y())) {
            choosePages();
            return true;
        }
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT && sortButton.isMouseOver(event.x(), event.y())) {
            cycleSort();
            return true;
        }
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT && event.hasShiftDown()) {
            for (int index = 0; index < Pages.SIZE; index++) {
                var slot = menu.slots.get(index);
                if (slot.hasItem() && isHovering(slot.x, slot.y, 16, 16, event.x(), event.y())) {
                    ScreenActions.send(menu, LootMenu.TAKE_KIND - index);
                    return true;
                }
            }
        }
        boolean wasEditing = jump.isVisible();
        boolean wasSearching = search.isOpen();
        boolean handled = super.mouseClicked(event, doubleClick);
        if (jump.isVisible()) {
            if (!wasEditing) setFocused(jump);
            else if (!jump.isFocused()) endJump(false);
        }
        if (!wasSearching && search.isOpen()) setFocused(search.field());
        return handled;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        renderPanel(graphics);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        search.highlight(graphics::fill, leftPos, topPos, mouseX, mouseY);
        returnHighlight.render(menu, graphics::fill, leftPos, topPos, mouseX, mouseY,
                InputConstants.isKeyDown(minecraft.getWindow(), InputConstants.KEY_LSHIFT)
                        || InputConstants.isKeyDown(minecraft.getWindow(), InputConstants.KEY_RSHIFT));
        renderToolbar(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!search.isOpen() && menu.canPack()) {
            super.renderLabels(graphics, mouseX, mouseY);
            return;
        }
        if (!search.isOpen() && !packageTitle.isVisible()) {
            graphics.drawString(font, packageTitle.caption(menu, title), titleLabelX, titleLabelY, 0xff404040, false);
        }
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xff404040, false);
    }

    private void renderToolbar(GuiGraphics graphics) {
        LootToolbar.TextRenderer draw = (text, x, y, color) -> graphics.drawString(font, text, x, y, color, true);
        search.render(font, (text, x, y, color) -> graphics.drawString(font, text, x, y, color, false), graphics::fill);
        toolbar.drawSort(graphics::fill, sortButton, ScreenActions.sortMode());
        toolbar.drawArrow(font, draw, previous, "<");
        toolbar.drawPage(font, draw, page, visiblePage(), menu.total(), jump.isVisible());
        toolbar.drawArrow(font, draw, next, ">");
        if (packageButton.visible) {
            graphics.renderItem(packageIcon, packageButton.getX(), packageButton.getY());
            toolbar.drawPackageSelection(graphics::fill, packageButton, menu);
        }
    }

    private void renderPanel(GuiGraphics graphics) {
        chestSection(graphics, 0, 0, LootLayout.PLAYER_PANEL_TOP);
        chestSection(graphics, LootLayout.PLAYER_PANEL_TOP, LootLayout.PLAYER_PANEL_TEXTURE_Y, LootLayout.PLAYER_PANEL_HEIGHT);
    }

    private void chestSection(GuiGraphics graphics, int y, int textureY, int height) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST_TEXTURE, leftPos, topPos + y,
                0, textureY, imageWidth, height, 256, 256);
    }
}
