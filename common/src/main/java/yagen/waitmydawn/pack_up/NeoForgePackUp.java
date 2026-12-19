package yagen.waitmydawn.pack_up;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.network.ActionPayload;
import yagen.waitmydawn.pack_up.network.Actions;
import yagen.waitmydawn.pack_up.network.SearchPayload;

import java.util.function.Supplier;

@Mod("pack_up")
public final class NeoForgePackUp {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, "pack_up");
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, "pack_up");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "pack_up");

    static final Supplier<Item> BAG = ITEMS.register("page_container", Platform::createPackageItem);
    static final Supplier<DataComponentType<CustomData>> DATA = COMPONENTS.register("page_data",
            () -> DataComponentType.<CustomData>builder().persistent(CustomData.CODEC)
                    .networkSynchronized(CustomData.STREAM_CODEC).build());
    static final Supplier<MenuType<LootMenu>> MENU = MENUS.register("loot_menu",
            () -> new MenuType<>(LootMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public NeoForgePackUp(IEventBus bus) {
        ITEMS.register(bus);
        COMPONENTS.register(bus);
        MENUS.register(bus);
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) ->
                event.registrar("2").playToServer(ActionPayload.TYPE, ActionPayload.CODEC,
                        (payload, context) -> {
                            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                                Actions.handle(player, payload.action());
                            }
                        }).optional().playToClient(SearchPayload.TYPE, SearchPayload.CODEC,
                        (payload, context) -> payload.update().deliver(context.player())));
    }
}
