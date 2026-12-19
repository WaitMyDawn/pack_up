package yagen.waitmydawn.pack_up.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.menu.LootLayout;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.storage.Pages;

import java.util.function.Consumer;

abstract class AbstractExtractedLootScreen extends AbstractContainerScreen<LootMenu> {
    protected static final Identifier CHEST_TEXTURE =
            Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private final ItemStack packageIcon = new ItemStack(Platform.packageItem());

    private LootToolbar toolbar;
    private AbstractWidget previous;
    private ToolbarControl page;
    private AbstractWidget next;
    private ToolbarControl packageButton;
    private String packageHint;
    private AbstractWidget sortButton;
    private EditBox jump;
    private PackageTitle packageTitle;
    private final ReturnHighlight returnHighlight = new ReturnHighlight();
    private final LootSearch search;

    AbstractExtractedLootScreen(LootMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, LootLayout.WIDTH, LootLayout.HEIGHT);
        inventoryLabelY = LootLayout.PLAYER_PANEL_TOP + 2;
        search = new LootSearch(menu);
    }

    @Override
    protected void init() {
        super.init();
        fitPanelBelowToolbar();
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
            previousMatch.setControlVisible(shown);
            nextMatch.setControlVisible(shown);
        });
        updateControls();
    }

    protected final void fitPanelBelowToolbar() {
        topPos = Math.max(topPos, LootToolbar.CONTROL_SIZE + LootToolbar.PANEL_GAP + 2);
    }

    private ToolbarControl control(String label, String hint, int x, int y, int width, int height,
                                   boolean playClick, Consumer<Boolean> action) {
        var control = createControl(x, y, width, height, ScreenActions.label(label), playClick, action);
        control.setTooltip(Tooltip.create(ScreenActions.label(hint)));
        return addRenderableWidget(control);
    }

    protected abstract ToolbarControl createControl(int x, int y, int width, int height, Component label,
                                                    boolean playClick, Consumer<Boolean> action);

    protected abstract static class ToolbarControl extends AbstractWidget {
        private final boolean playClick;
        private final Consumer<Boolean> action;

        ToolbarControl(int x, int y, int width, int height, Component label, boolean playClick,
                       Consumer<Boolean> action) {
            super(x, y, width, height, label);
            this.playClick = playClick;
            this.action = action;
        }

        void setControlVisible(boolean shown) {
            this.visible = shown;
        }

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
            if (!isActive() || !event.isSelection()) return false;
            playDownSound(Minecraft.getInstance().getSoundManager());
            action.accept(event.hasShiftDown());
            return true;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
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
        page.setControlVisible(false);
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
        page.setControlVisible(true);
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
        packageButton.setControlVisible(menu.canPack());
        packageButton.active = menu.canPack() && (count > 0 || menu.selectingPages());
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
            if (key == InputConstants.KEY_ESCAPE) search.toggle(this::setFocused);
            else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) search.navigate(true);
            else search.field().keyPressed(event);
            return true;
        }
        if (packageTitle.isVisible()) {
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER || event.key() == InputConstants.KEY_ESCAPE) {
                packageTitle.finish(menu, event.key() != InputConstants.KEY_ESCAPE);
                setFocused(null);
            } else packageTitle.keyPressed(event);
            return true;
        }
        if (jump.isVisible()) {
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
                endJump(true);
                return true;
            }
            if (event.key() == InputConstants.KEY_ESCAPE) {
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
        } else if (!search.isOpen() && !packageTitle.isVisible() && event.button() == InputConstants.MOUSE_BUTTON_LEFT && packageTitle.pointsAt(menu, title, event.x(), event.y())) {
            if (jump.isVisible()) endJump(false);
            packageTitle.begin(menu, title);
            setFocused(packageTitle);
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && packageButton.active && menu.canPack() && packageButton.isMouseOver(event.x(), event.y())) {
            choosePages();
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && sortButton.isMouseOver(event.x(), event.y())) {
            cycleSort();
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && event.hasShiftDown()) {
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

    protected final void renderLootLabels(GuiGraphicsExtractor graphics) {
        if (!search.isOpen() && menu.canPack()) {
            graphics.text(font, title, titleLabelX, titleLabelY, 0xff404040, false);
        } else if (!search.isOpen() && !packageTitle.isVisible()) {
            graphics.text(font, packageTitle.caption(menu, title), titleLabelX, titleLabelY, 0xff404040, false);
        }
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xff404040, false);
    }

    protected final void renderReturnHighlight(GuiGraphicsExtractor graphics, double x, double y) {
        search.highlight(graphics::fill, leftPos, topPos, x, y);
        returnHighlight.render(menu, graphics::fill, leftPos, topPos, x, y,
                Platform.shiftDown());
    }

    protected final void renderToolbar(GuiGraphicsExtractor graphics) {
        LootToolbar.TextRenderer draw = (text, x, y, color) -> graphics.text(font, text, x, y, color, true);
        search.render(font, (text, x, y, color) -> graphics.text(font, text, x, y, color, false), graphics::fill);
        toolbar.drawSort(graphics::fill, sortButton, ScreenActions.sortMode());
        toolbar.drawArrow(font, draw, previous, "<");
        toolbar.drawPage(font, draw, page, visiblePage(), menu.total(), jump.isVisible());
        toolbar.drawArrow(font, draw, next, ">");
        if (menu.canPack()) {
            graphics.item(packageIcon, packageButton.getX(), packageButton.getY());
            toolbar.drawPackageSelection(graphics::fill, packageButton, menu);
        }
    }

    protected final void renderPanel(GuiGraphicsExtractor graphics) {
        chestSection(graphics, 0, 0, LootLayout.PLAYER_PANEL_TOP);
        chestSection(graphics, LootLayout.PLAYER_PANEL_TOP, LootLayout.PLAYER_PANEL_TEXTURE_Y, LootLayout.PLAYER_PANEL_HEIGHT);
    }

    protected abstract void chestSection(GuiGraphicsExtractor graphics, int y, int textureY, int height);
}
