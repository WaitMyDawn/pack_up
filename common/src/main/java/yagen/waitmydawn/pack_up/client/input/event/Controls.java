package yagen.waitmydawn.pack_up.client.input.event;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.network.Actions;
import yagen.waitmydawn.pack_up.network.ClientAction;

public final class Controls {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Platform.id("controls"));
    public static final KeyMapping OPEN = new KeyMapping("key.pack_up.open_menu", InputConstants.KEY_P, CATEGORY);
    public static final KeyMapping CAPTURE = new KeyMapping("key.pack_up.pack_up", InputConstants.KEY_X, CATEGORY);

    private Controls() {}

    public static void tick(Minecraft game) {
        while (OPEN.consumeClick()) {
            if (game.player != null && game.player.containerMenu == game.player.inventoryMenu) request(Actions.OPEN);
        }
    }

    public static boolean key(AbstractContainerScreen<?> screen, KeyEvent event) {
        if (screen.getMenu() instanceof LootMenu) return false;
        if (OPEN.matches(event)) return request(Actions.OPEN);
        return CAPTURE.matches(event) && Platform.send(new ClientAction(screen.getMenu().containerId,
                event.hasShiftDown() ? ClientAction.DIRECT_CAPTURE : ClientAction.INPUT));
    }

    private static boolean request(int menu) {
        return Platform.send(new ClientAction(menu, ClientAction.INPUT));
    }
}
