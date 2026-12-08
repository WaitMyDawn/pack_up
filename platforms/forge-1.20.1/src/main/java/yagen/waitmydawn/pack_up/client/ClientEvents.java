package yagen.waitmydawn.pack_up.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.client.input.legacy.Controls;

@Mod.EventBusSubscriber(modid = "pack_up", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientEvents {
    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(Controls.OPEN);
        event.register(Controls.CAPTURE);
    }

    @SubscribeEvent
    public static void screens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(Platform.menu(), LootScreen::new));
    }

    @Mod.EventBusSubscriber(modid = "pack_up", value = Dist.CLIENT)
    public static final class Gameplay {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) Controls.tick(Minecraft.getInstance());
        }
    }
}
