package yagen.waitmydawn.pack_up.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.menu.LootSort;

record LootToolbar(int centerX, int panelTop, int rightEdge, int pageWidth) {
    static final int CONTROL_SIZE = 16;
    static final int PANEL_GAP = 1;
    private static final int PACKAGE_INSET = 6;
    private static final int NUMBER_GAP = 3;
    private static final int CONTROL_GAP = 2;
    private static final int PAGE_PADDING = 2;
    private static final String SEPARATOR = "/";

    static int pageWidth(Font font, int total) {
        int digitWidth = 0;
        for (char digit = '0'; digit <= '9'; digit++) {
            digitWidth = Math.max(digitWidth, font.width(Character.toString(digit)));
        }
        int side = Integer.toString(total).length() * digitWidth;
        // Both hit-area halves fit the widest possible number without moving the separator.
        return 2 * (side + (font.width(SEPARATOR) + 1) / 2 + NUMBER_GAP + PAGE_PADDING);
    }

    int previousX() {
        return pageX() - CONTROL_GAP - CONTROL_SIZE;
    }

    int pageX() {
        return centerX - pageWidth / 2;
    }

    int nextX() {
        return pageX() + pageWidth + CONTROL_GAP;
    }

    int packageX() {
return Math.max(rightEdge - CONTROL_SIZE - PACKAGE_INSET, nextX() + CONTROL_SIZE + CONTROL_GAP);
    }

    int sortX() {
        return Math.min(2 * centerX - rightEdge + PACKAGE_INSET, previousX() - CONTROL_SIZE - CONTROL_GAP);
    }

    int currentPageRight(Font font) {
        return separatorX(font) - NUMBER_GAP;
    }

    void drawPage(Font font, TextRenderer draw, AbstractWidget control, int page, int total, boolean editing) {
        int separatorX = separatorX(font);
        int textY = textY(font);
        int color = color(control);
        if (!editing) {
            String current = Integer.toString(page);
            draw.text(current, currentPageRight(font) - font.width(current), textY, color);
        }
        draw.text(SEPARATOR, separatorX, textY, color);
        draw.text(Integer.toString(total), separatorX + font.width(SEPARATOR) + NUMBER_GAP, textY, color);
    }

    void drawArrow(Font font, TextRenderer draw, AbstractWidget control, String arrow) {
        draw.text(arrow, control.getX() + (CONTROL_SIZE - font.width(arrow)) / 2, textY(font), color(control));
    }

    void drawSort(RectRenderer draw, AbstractWidget control, LootSort mode) {
        int x = control.getX() + 2;
        int y = control.getY() + 3;
        int foreground = color(control);
        for (int row = 0; row < 3; row++) {
            int top = y + row * 4;
            if (mode.byCount()) {
                draw.fill(x, top, x + 8 - row * 2, top + 2, foreground);
            } else {
                draw.fill(x, top, x + 1, top + 2, foreground);
                draw.fill(x + 3, top, x + 8, top + 2, foreground);
            }
        }
        if (mode.favoritesFirst()) {
            int gold = 0xffffc95a;
            draw.fill(x + 9, y, x + 13, y + 5, gold);
            draw.fill(x + 9, y + 5, x + 10, y + 6, gold);
            draw.fill(x + 12, y + 5, x + 13, y + 6, gold);
        } else {
            draw.fill(x + 10, y + 1, x + 11, y + 7, foreground);
            draw.fill(x + 9, y + 6, x + 12, y + 7, foreground);
            draw.fill(x + 10, y + 7, x + 11, y + 8, foreground);
        }
    }

    void drawPackageSelection(RectRenderer draw, AbstractWidget control, LootMenu menu) {
        if (!menu.selectingPages()) return;
        int x = control.getX() + 9;
        int y = control.getY() + 9;
        int border = menu.selectionFailed() || menu.selectionInventoryFull() ? 0xffe58a83 : 0xffdddddd;
        draw.fill(x, y, x + 7, y + 7, border);
        draw.fill(x + 1, y + 1, x + 6, y + 6, 0xff303030);
        if (menu.pageSelected()) {
            int check = 0xff91e6a3;
            draw.fill(x + 1, y + 3, x + 2, y + 4, check);
            draw.fill(x + 2, y + 4, x + 3, y + 5, check);
            draw.fill(x + 3, y + 3, x + 4, y + 4, check);
            draw.fill(x + 4, y + 2, x + 5, y + 3, check);
            draw.fill(x + 5, y + 1, x + 6, y + 2, check);
        }
    }

    private int separatorX(Font font) {
        return centerX - font.width(SEPARATOR) / 2;
    }

    int navigationHeight(Font font) {
        return font.lineHeight + 2;
    }

    int navigationY(Font font) {
        return panelTop - PANEL_GAP - navigationHeight(font);
    }

    int packageY() {
        return panelTop - PANEL_GAP - CONTROL_SIZE;
    }

    int textY(Font font) {
        return navigationY(font) + 1;
    }

    private static int color(AbstractWidget control) {
        if (!control.active) return 0xffaaaaaa;
        return control.isHovered() || control.isFocused() ? 0xffffffff : 0xffe0e0e0;
    }

    @FunctionalInterface
    interface TextRenderer {
        void text(String text, int x, int y, int color);
    }

    @FunctionalInterface
    interface RectRenderer {
        void fill(int left, int top, int right, int bottom, int color);
    }
}
