package yagen.waitmydawn.pack_up.client;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.network.ClientAction;
import yagen.waitmydawn.pack_up.network.ClientAction.ReturnQuery;
import yagen.waitmydawn.pack_up.storage.Pages;

public final class ReturnHighlight {
    public static boolean replacesVanilla(AbstractContainerMenu menu, Slot slot) {
        return menu instanceof LootMenu && slot != null && slot.index < Pages.SIZE && !menu.getCarried().isEmpty();
    }

    private int source = ReturnQuery.OFF;
    private int target = -1;
    private int page = -1;
    private int sequence;
    private ItemStack lastStack = ItemStack.EMPTY;

    void render(LootMenu menu, LootToolbar.RectRenderer draw, int left, int top, double mouseX, double mouseY, boolean shift) {
        int nextSource = ReturnQuery.OFF;
        int nextTarget = -1;
        ItemStack hovered = ItemStack.EMPTY;
        ItemStack cursor = menu.getCarried();
        if (!cursor.isEmpty() || shift) {
            for (var slot : menu.slots) {
                int x = left + slot.x;
                int y = top + slot.y;
                if (mouseX < x || mouseX >= x + 16 || mouseY < y || mouseY >= y + 16) continue;
                if (slot.index < Pages.SIZE && !cursor.isEmpty()) {
                    nextSource = ReturnQuery.CURSOR;
                    nextTarget = slot.index;
                    hovered = cursor;
                } else if (slot.index >= Pages.SIZE && cursor.isEmpty() && slot.hasItem()) {
                    nextSource = slot.index;
                    hovered = slot.getItem();
                }
                break;
            }
        }
        if (source != nextSource || target != nextTarget || source != ReturnQuery.OFF
                && (page != menu.page() || !ItemStack.matches(lastStack, hovered))) {
            source = nextSource;
            target = nextTarget;
            page = menu.page();
            lastStack = hovered.copy();
            sequence = sequence % LootMenu.PREVIEW_SEQUENCE_LIMIT + 1;
            Platform.send(ClientAction.preview(menu.containerId, new ReturnQuery(sequence, page, source, target)));
        }
        if (source == ReturnQuery.OFF) return;
        int result = menu.returnHighlight(sequence);
        if (result == 0) return;
        var slot = menu.getSlot(Math.abs(result) - 1);
        int x = left + slot.x;
        int y = top + slot.y;
        draw.fill(x, y, x + 16, y + 16, result > 0 ? 0x806cffa2 : 0x80ff8792);
    }
}
