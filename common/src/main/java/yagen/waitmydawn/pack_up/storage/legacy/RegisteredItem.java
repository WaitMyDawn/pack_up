package yagen.waitmydawn.pack_up.storage.legacy;

import net.minecraft.world.item.Item;


public final class RegisteredItem {
    private RegisteredItem() {}

    public static Item create() {
        var properties = new Item.Properties().stacksTo(1);
        
        return new PageContainerItem(properties);
    }
}
