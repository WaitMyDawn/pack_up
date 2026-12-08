package yagen.waitmydawn.pack_up;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import yagen.waitmydawn.pack_up.menu.LootMenu;

public final class PackUp implements ModInitializer {
    static Item bag;
    static DataComponentType<CustomData> data;
    static MenuType<LootMenu> menu;

    @Override
    public void onInitialize() {
        data = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Platform.id("page_data"),
                DataComponentType.<CustomData>builder().persistent(CustomData.CODEC)
                        .networkSynchronized(CustomData.STREAM_CODEC).build());
        bag = Registry.register(BuiltInRegistries.ITEM, Platform.id("page_container"), Platform.createPackageItem());
        menu = Registry.register(BuiltInRegistries.MENU, Platform.id("loot_menu"),
                new MenuType<>(LootMenu::new, FeatureFlags.DEFAULT_FLAGS));
        Platform.registerNetwork();
    }
}
