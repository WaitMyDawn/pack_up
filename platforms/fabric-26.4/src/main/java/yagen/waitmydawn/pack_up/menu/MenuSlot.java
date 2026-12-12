package yagen.waitmydawn.pack_up.menu;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;

class MenuSlot extends Slot {
    MenuSlot(Container container, int index, int x, int y, LootLayout.SlotArea area) {
        super(container, index, x, y, switch (area) {
            case CONTAINER -> Section.CONTAINER;
            case INVENTORY -> Section.INVENTORY;
            case HOTBAR -> Section.HOTBAR;
        });
    }
}
