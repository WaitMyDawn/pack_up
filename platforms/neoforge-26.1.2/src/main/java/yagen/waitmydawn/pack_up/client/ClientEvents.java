package yagen.waitmydawn.pack_up.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.client.input.event.Controls;

@EventBusSubscriber(modid = "pack_up", value = Dist.CLIENT)
public final class ClientEvents {
    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(Controls.OPEN);
        event.register(Controls.CAPTURE);
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(Platform.menu(), ExtractedLootScreen::new);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Controls.tick(Minecraft.getInstance());
    }
}
