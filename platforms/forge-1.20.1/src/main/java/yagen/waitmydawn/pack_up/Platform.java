package yagen.waitmydawn.pack_up;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.network.Actions;
import yagen.waitmydawn.pack_up.network.ClientAction;
import yagen.waitmydawn.pack_up.storage.TagAccess;
import yagen.waitmydawn.pack_up.storage.legacy.LegacyTags;

public final class Platform {
    public static final TagAccess TAGS = new LegacyTags();

    private static final String PROTOCOL = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation("pack_up", "action"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private Platform() {}

    public static MenuType<LootMenu> menu() {
        return PackUp.MENU.get();
    }

    public static Item packageItem() {
        return PackUp.BAG.get();
    }

    static void register() {
        CHANNEL.messageBuilder(ClientAction.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ClientAction::write)
                .decoder(ClientAction::read)
                .consumerMainThread((action, context) -> {
                    var sender = context.get().getSender();
                    if (sender != null) Actions.handle(sender, action);
                }).add();
    }

    public static boolean send(ClientAction action) {
        CHANNEL.sendToServer(action);
        return true;
    }
}
