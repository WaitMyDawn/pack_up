package yagen.waitmydawn.pack_up.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.storage.Pages;

import java.util.ArrayList;
import java.util.List;

public record SearchUpdate(int menuId, boolean reset, boolean complete, List<Page> pages) {
    public static final int BATCH_SIZE = 8;
    public static final int MAX_ID_LENGTH = 256;
    public static final int MAX_NAME_LENGTH = 512;

    public record Entry(String id, String name) {}
    public record Page(int index, List<Entry> entries) {}

    public static SearchUpdate read(FriendlyByteBuf buffer) {
        int menuId = buffer.readVarInt();
        boolean reset = buffer.readBoolean();
        boolean complete = buffer.readBoolean();
        int count = readCount(buffer, BATCH_SIZE);
        List<Page> pages = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int index = buffer.readVarInt();
            int size = readCount(buffer, Pages.SIZE);
            List<Entry> entries = new ArrayList<>(size);
            for (int j = 0; j < size; j++) {
                entries.add(new Entry(buffer.readUtf(MAX_ID_LENGTH), buffer.readUtf(MAX_NAME_LENGTH)));
            }
            pages.add(new Page(index, entries));
        }
        return new SearchUpdate(menuId, reset, complete, pages);
    }

    private static int readCount(FriendlyByteBuf buffer, int limit) {
        int count = buffer.readVarInt();
        if (count < 0 || count > limit) throw new IllegalArgumentException("Invalid loot search update size");
        return count;
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(menuId);
        buffer.writeBoolean(reset);
        buffer.writeBoolean(complete);
        buffer.writeVarInt(pages.size());
        for (Page page : pages) {
            buffer.writeVarInt(page.index());
            buffer.writeVarInt(page.entries().size());
            for (Entry entry : page.entries()) {
                buffer.writeUtf(entry.id(), MAX_ID_LENGTH);
                buffer.writeUtf(entry.name(), MAX_NAME_LENGTH);
            }
        }
    }

    public void deliver(Player player) {
        if (player != null && player.containerMenu instanceof LootMenu menu && menu.containerId == menuId) {
            menu.receiveSearchUpdate(this);
        }
    }
}
