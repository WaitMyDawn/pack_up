package yagen.waitmydawn.pack_up.network;


import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import yagen.waitmydawn.pack_up.loot.LootCapture;
import yagen.waitmydawn.pack_up.menu.LootMenu;

public final class Actions {
    public static final int OPEN = -1;

    private Actions() {}

    public static void handle(ServerPlayer player, ClientAction action) {
        int menuId = action.menuId();
        if (player.isSpectator()) return;
        if (action.button() != ClientAction.INPUT) {
            if (player.containerMenu.containerId == menuId && player.containerMenu instanceof LootMenu loot) {
                loot.clickMenuButton(player, action.button(), action.favorites());
            }
        } else if (menuId == OPEN) {
            if (!(player.containerMenu instanceof LootMenu)) {
                player.openMenu(new SimpleMenuProvider(
                        (id, inventory, ignored) -> new LootMenu(id, inventory), Component.translatable("menu.pack_up.title")));
            }
        } else if (player.containerMenu.containerId == menuId && LootCapture.capture(player, player.containerMenu)) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
