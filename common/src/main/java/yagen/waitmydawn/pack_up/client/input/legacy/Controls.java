package yagen.waitmydawn.pack_up.client.input.legacy;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import org.lwjgl.glfw.GLFW;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.network.Actions;
import yagen.waitmydawn.pack_up.network.ClientAction;

public final class Controls {
    
    public static final KeyMapping OPEN = new KeyMapping("key.pack_up.open_menu", GLFW.GLFW_KEY_P, "key.pack_up.group");
    public static final KeyMapping CAPTURE = new KeyMapping("key.pack_up.pack_up", GLFW.GLFW_KEY_X, "key.pack_up.group");

    private Controls() {}

    public static void tick(Minecraft game) {
        while (OPEN.consumeClick()) {
            if (game.player != null && game.screen == null) request(Actions.OPEN);
        }
    }

    public static boolean worldKey(Minecraft game, int key, int scan) {
        return game.player != null && game.screen == null && game.getOverlay() == null
                && OPEN.matches(key, scan) && request(Actions.OPEN);
    }

    public static boolean key(AbstractContainerScreen<?> screen, int key, int scan, int modifiers) {
        if (screen.getMenu() instanceof LootMenu) return false;
        if (OPEN.matches(key, scan)) return request(Actions.OPEN);
        return CAPTURE.matches(key, scan) && Platform.send(new ClientAction(screen.getMenu().containerId,
                (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? ClientAction.DIRECT_CAPTURE : ClientAction.INPUT));
    }

    private static boolean request(int menu) {
        return Platform.send(new ClientAction(menu, ClientAction.INPUT));
    }
}
