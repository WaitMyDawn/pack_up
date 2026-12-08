package yagen.waitmydawn.pack_up;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.network.ActionPayload;
import yagen.waitmydawn.pack_up.network.ClientAction;
import yagen.waitmydawn.pack_up.network.modern.Ids;
import yagen.waitmydawn.pack_up.storage.TagAccess;
import yagen.waitmydawn.pack_up.storage.valueio.ValueIoTags;
import yagen.waitmydawn.pack_up.storage.valueio.RegisteredItem;

public final class Platform {
    public static final TagAccess TAGS = new ValueIoTags();

    private Platform() {}

    public static Identifier id(String path) {
        return Ids.id(path);
    }

    public static MenuType<LootMenu> menu() {
        return NeoForgePackUp.MENU.get();
    }

    public static Item packageItem() {
        return NeoForgePackUp.BAG.get();
    }

    static Item createPackageItem() {
        return RegisteredItem.create();
    }

    public static DataComponentType<CustomData> pageData() {
        return NeoForgePackUp.DATA.get();
    }

    public static boolean send(ClientAction action) {
        ClientPacketDistributor.sendToServer(new ActionPayload(action));
        return true;
    }
}
