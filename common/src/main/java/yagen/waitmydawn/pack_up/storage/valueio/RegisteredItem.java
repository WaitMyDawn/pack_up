package yagen.waitmydawn.pack_up.storage.valueio;

import net.minecraft.world.item.Item;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import yagen.waitmydawn.pack_up.Platform;

public final class RegisteredItem {
    private RegisteredItem() {}

    public static Item create() {
        var properties = new Item.Properties().stacksTo(1).fireResistant();
        properties.setId(ResourceKey.create(Registries.ITEM, Platform.id("page_container")));
        return new PageContainerItem(properties);
    }
}
