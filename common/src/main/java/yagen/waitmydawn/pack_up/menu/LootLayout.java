package yagen.waitmydawn.pack_up.menu;

public final class LootLayout {
    public static final int WIDTH = 176;
    public static final int TOP_BORDER_AND_TITLE = 17;
    public static final int SLOT_SPACING = 18;
    public static final int LOOT_GRID_HEIGHT = 3 * SLOT_SPACING;
    public static final int PLAYER_PANEL_HEIGHT = 96;
    public static final int LOOT_GRID_TOP = TOP_BORDER_AND_TITLE;
    public static final int PLAYER_PANEL_TOP = LOOT_GRID_TOP + LOOT_GRID_HEIGHT;
    public static final int HEIGHT = PLAYER_PANEL_TOP + PLAYER_PANEL_HEIGHT;

    // Draw the bottom of the vanilla six-row texture immediately after the visible loot rows.
    public static final int PLAYER_PANEL_TEXTURE_Y = TOP_BORDER_AND_TITLE + 6 * SLOT_SPACING + 1;

    // Slot origins are the 16-pixel interiors in the vanilla generic_54 texture.
    public static final int SLOT_LEFT = 8;
    public static final int LOOT_SLOT_TOP = LOOT_GRID_TOP + 1;
    public static final int INVENTORY_SLOT_TOP = PLAYER_PANEL_TOP + (140 - PLAYER_PANEL_TEXTURE_Y);
    public static final int HOTBAR_SLOT_TOP = PLAYER_PANEL_TOP + (198 - PLAYER_PANEL_TEXTURE_Y);

    enum SlotArea { CONTAINER, INVENTORY, HOTBAR }

    private LootLayout() {}
}
