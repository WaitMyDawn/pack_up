package yagen.waitmydawn.pack_up;

import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.network.ActionPayload;
import yagen.waitmydawn.pack_up.network.Actions;
import yagen.waitmydawn.pack_up.network.ClientAction;
import yagen.waitmydawn.pack_up.network.SearchUpdate;
import yagen.waitmydawn.pack_up.network.SearchPayload;
import yagen.waitmydawn.pack_up.network.legacy.Ids;
import yagen.waitmydawn.pack_up.storage.TagAccess;
import yagen.waitmydawn.pack_up.storage.legacy.LegacyTags;
import yagen.waitmydawn.pack_up.storage.legacy.RegisteredItem;
import yagen.waitmydawn.pack_up.setup.ClientSetup;

public final class Platform {
    public static final TagAccess TAGS = new LegacyTags();

    private Platform() {}

    public static ResourceLocation id(String path) {
        return Ids.id(path);
    }

    public static MenuType<LootMenu> menu() {
        return PackUp.menu;
    }

    public static Item packageItem() {
        return PackUp.bag;
    }

    static Item createPackageItem() {
        return RegisteredItem.create();
    }

    public static DataComponentType<CustomData> pageData() {
        return PackUp.data;
    }

    static void registerNetwork() {
        PayloadTypeRegistry.playS2C().register(SearchPayload.TYPE, SearchPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
                (payload, context) -> Actions.handle(context.player(), payload.action()));
    }

    public static void sendSearch(ServerPlayer player, SearchUpdate update) {
        ServerPlayNetworking.send(player, new SearchPayload(update));
    }

    public static boolean send(ClientAction action) {
        return ClientSetup.send(action);
    }
}
