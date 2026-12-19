package yagen.waitmydawn.pack_up;

import net.minecraft.server.level.ServerPlayer;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.PacketDistributor;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.network.ActionPayload;
import yagen.waitmydawn.pack_up.network.ClientAction;
import yagen.waitmydawn.pack_up.network.SearchUpdate;
import yagen.waitmydawn.pack_up.network.SearchPayload;
import yagen.waitmydawn.pack_up.network.legacy.Ids;
import yagen.waitmydawn.pack_up.storage.TagAccess;
import yagen.waitmydawn.pack_up.storage.legacy.LegacyTags;
import yagen.waitmydawn.pack_up.storage.legacy.RegisteredItem;

public final class Platform {
    public static final TagAccess TAGS = new LegacyTags();

    private Platform() {}

    public static ResourceLocation id(String path) {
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

    public static void sendSearch(ServerPlayer player, SearchUpdate update) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new SearchPayload(update));
    }

    public static boolean send(ClientAction action) {
        PacketDistributor.sendToServer(new ActionPayload(action));
        return true;
    }
}
