package yagen.waitmydawn.pack_up;

import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.storage.legacy.RegisteredItem;

@Mod("pack_up")
public final class PackUp {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "pack_up");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "pack_up");
    static final RegistryObject<Item> BAG = ITEMS.register("page_container", RegisteredItem::create);
    static final RegistryObject<MenuType<LootMenu>> MENU = MENUS.register("loot_menu",
            () -> new MenuType<>(LootMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public PackUp() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        MENUS.register(bus);
        Platform.register();
    }
}
