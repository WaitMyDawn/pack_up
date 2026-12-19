package yagen.waitmydawn.pack_up.setup;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.client.ExtractedLootScreen;
import yagen.waitmydawn.pack_up.client.input.event.Controls;
import yagen.waitmydawn.pack_up.network.ActionPayload;
import yagen.waitmydawn.pack_up.network.ClientAction;
import yagen.waitmydawn.pack_up.network.SearchPayload;

public final class ClientSetup implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SearchPayload.TYPE,
                (payload, context) -> payload.update().deliver(context.player()));
        KeyMappingHelper.registerKeyMapping(Controls.OPEN);
        KeyMappingHelper.registerKeyMapping(Controls.CAPTURE);
        MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN,
                Platform.menu(), ExtractedLootScreen::new);
        ClientTickEvents.END_CLIENT_TICK.register(Controls::tick);
    }

    public static boolean send(ClientAction action) {
        if (!ClientPlayNetworking.canSend(ActionPayload.TYPE)) return false;
        ClientPlayNetworking.send(new ActionPayload(action));
        return true;
    }
}
