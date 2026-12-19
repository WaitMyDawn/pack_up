package yagen.waitmydawn.pack_up.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.menu.LootSort;
import yagen.waitmydawn.pack_up.network.ClientAction;
import yagen.waitmydawn.pack_up.network.SearchUpdate;
import yagen.waitmydawn.pack_up.storage.Pages;
import yagen.waitmydawn.pack_up.storage.StackData;

import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

final class LootSearch {
    static final int PREVIOUS_X = 128;
    static final int NEXT_X = 141;
    static final int TOGGLE_X = 155;
    static final int BUTTON_Y = 4;
    static final int BUTTON_SIZE = 12;

    private final LootMenu menu;
    private final Map<Integer, List<SearchUpdate.Entry>> index = new HashMap<>();
    private final BitSet matchingPages = new BitSet();
    private boolean opened;
    private boolean started;
    private boolean complete;
    private String query = "";
    private int debounce;
    private int visibleMask;
    private int visiblePage = -1;
    private int visibleState = -1;
    private EditBox field;
    private AbstractWidget toggle;
    private AbstractWidget previous;
    private AbstractWidget next;
    private Consumer<Boolean> showArrows;

    LootSearch(LootMenu menu) {
        this.menu = menu;
        menu.setSearchReceiver(this::receive);
    }

    EditBox createField(Font font, int left, int top) {
        String oldValue = field == null ? "" : field.getValue();
        field = new EditBox(font, left + 8, top + 4, 117, 12, ScreenActions.label("search"));
        field.setMaxLength(128);
        field.setHint(ScreenActions.label("search_hint"));
        field.setValue(oldValue);
        field.setResponder(this::setQuery);
        return field;
    }

    void bindButtons(AbstractWidget toggle, AbstractWidget previous, AbstractWidget next, Consumer<Boolean> showArrows) {
        this.toggle = toggle;
        this.previous = previous;
        this.next = next;
        this.showArrows = showArrows;
        updateControls();
    }

    boolean isOpen() {
        return opened;
    }

    EditBox field() {
        return field;
    }

    void toggle(Consumer<GuiEventListener> focus) {
        opened = !opened;
        index.clear();
        matchingPages.clear();
        started = complete = false;
        field.setValue("");
        updateControls();
        if (!opened) field.setFocused(false);
        focus.accept(opened ? field : toggle);
        Platform.send(new ClientAction(menu.containerId, opened ? ClientAction.SEARCH_OPEN : ClientAction.SEARCH_CLOSE));
    }

    private void setQuery(String text) {
        String normalized = normalize(text.strip());
        if (query.equals(normalized)) return;
        query = normalized;
        visiblePage = -1;
        debounce = 2;
        updateArrows();
    }

    void tick() {
        if (!opened) return;
        if (debounce > 0 && --debounce == 0) {
            matchingPages.clear();
            if (!query.isEmpty()) index.forEach(this::matchPage);
        }
        updateArrows();
    }

    private void receive(SearchUpdate update) {
        if (!opened || !started && !update.reset()) return;
        if (update.reset()) {
            index.clear();
            matchingPages.clear();
            started = true;
        }
        for (var page : update.pages()) {
            if (page.index() < 0 || page.index() >= menu.total()) continue;
            var entries = page.entries().stream().map(entry -> new SearchUpdate.Entry(
                    normalize(entry.id()), normalize(StackData.decodeSearchName(entry.name())))).toList();
            index.put(page.index(), entries);
            if (debounce == 0) matchPage(page.index(), entries);
        }
        complete = update.complete();
        updateArrows();
    }

    private void matchPage(int page, List<SearchUpdate.Entry> entries) {
        matchingPages.set(page, !query.isEmpty() && entries.stream().anyMatch(entry -> matches(entry.id(), entry.name())));
    }

    private boolean matches(String id, String name) {
        return id.contains(query) || name.contains(query);
    }

    private static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT);
    }

    void navigate(boolean forward) {
        int target = destination(forward);
        if (target >= 0) ScreenActions.send(menu, target);
    }

    private int destination(boolean forward) {
        if (!opened || !complete || debounce > 0 || query.isEmpty()) return -1;
        int target = forward ? matchingPages.nextSetBit(menu.page() + 1) : matchingPages.previousSetBit(menu.page() - 1);
        return target < menu.total() ? target : -1;
    }

    private void updateControls() {
        if (toggle == null) return;
        field.setVisible(opened);
        showArrows.accept(opened);
        updateArrows();
    }

    private void updateArrows() {
        previous.active = destination(false) >= 0;
        next.active = destination(true) >= 0;
    }

    void render(Font font, LootToolbar.TextRenderer text, LootToolbar.RectRenderer draw) {
        int x = toggle.getX() + 2;
        int y = toggle.getY() + 1;
        int color = (toggle.isHovered() || toggle.isFocused()) ? 0xff171717 : 0xff404040;
        draw.fill(x + 1, y, x + 5, y + 1, color);
        draw.fill(x, y + 1, x + 1, y + 5, color);
        draw.fill(x + 5, y + 1, x + 6, y + 5, color);
        draw.fill(x + 1, y + 5, x + 5, y + 6, color);
        draw.fill(x + 5, y + 5, x + 7, y + 7, color);
        draw.fill(x + 7, y + 7, x + 9, y + 9, color);
        if (opened) {
            drawArrow(font, text, previous, "<");
            drawArrow(font, text, next, ">");
        }
    }

    private static void drawArrow(Font font, LootToolbar.TextRenderer draw, AbstractWidget button, String arrow) {
        int color = button.active ? 0xff404040 : 0xff888888;
        if (button.active && (button.isHovered() || button.isFocused())) color = 0xff171717;
        draw.text(arrow, button.getX() + (BUTTON_SIZE - font.width(arrow)) / 2, button.getY() + 1, color);
    }

    void highlight(LootToolbar.RectRenderer draw, int left, int top, double mouseX, double mouseY) {
        if (!opened || query.isEmpty()) return;
        if (visiblePage != menu.page() || visibleState != menu.getStateId()) {
            visiblePage = menu.page();
            visibleState = menu.getStateId();
            visibleMask = 0;
            for (int i = 0; i < Pages.SIZE; i++) {
                var stack = menu.getSlot(i).getItem();
                if (!stack.isEmpty() && (LootSort.itemId(stack).contains(query) || normalize(stack.getHoverName().getString()).contains(query))) {
                    visibleMask |= 1 << i;
                }
            }
        }
        boolean carried = !menu.getCarried().isEmpty();
        for (int pending = visibleMask; pending != 0; pending &= pending - 1) {
            var slot = menu.getSlot(Integer.numberOfTrailingZeros(pending));
            int x = left + slot.x;
            int y = top + slot.y;
            if (carried && mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) continue;
            draw.fill(x, y, x + 16, y + 16, 0x66ffc655);
        }
    }
}
