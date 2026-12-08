package yagen.waitmydawn.pack_up.menu;


import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.storage.PackageBatch;
import yagen.waitmydawn.pack_up.storage.Pages;
import yagen.waitmydawn.pack_up.storage.PlayerStorage;

import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class LootMenu extends AbstractContainerMenu {
    public static final int PREVIOUS = -1;
    public static final int NEXT = -2;
    public static final int PACK_PAGE = -3;
    public static final int PACK_ALL = -4;
    public static final int TAKE_KIND = -5;
    public static final int FIRST = TAKE_KIND - Pages.SIZE;
    public static final int LAST = FIRST - 1;

    private final Player owner;
    private final Pages storage;
    private final PageView view = new PageView();
    private int page;
    private int total;

    public LootMenu(int id, Inventory inventory) {
        super(Platform.menu(), id);
        owner = inventory.player;
        storage = owner instanceof PlayerStorage data ? data.packUp$pages() : null;
        for (int slot = 0; slot < Pages.SIZE; slot++) {
            int index = slot;
            addSlot(new Slot(view, index, LootLayout.SLOT_LEFT + (slot % 9) * LootLayout.SLOT_SPACING,
                    LootLayout.LOOT_SLOT_TOP + (slot / 9) * LootLayout.SLOT_SPACING) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int slot = 0; slot < 27; slot++) {
            addSlot(new Slot(inventory, slot + 9, LootLayout.SLOT_LEFT + (slot % 9) * LootLayout.SLOT_SPACING,
                    LootLayout.INVENTORY_SLOT_TOP + (slot / 9) * LootLayout.SLOT_SPACING));
        }
        for (int slot = 0; slot < 9; slot++) {
            addSlot(new Slot(inventory, slot, LootLayout.SLOT_LEFT + slot * LootLayout.SLOT_SPACING,
                    LootLayout.HOTBAR_SLOT_TOP));
        }

        syncInt(() -> page, value -> page = value);
        syncInt(() -> total, value -> total = value);
        refresh();
    }

    private void syncInt(IntSupplier get, IntConsumer set) {
        // Older menu packets transport each DataSlot as a signed short.
        for (int shift = 0; shift <= 16; shift += 16) {
            int offset = shift;
            addDataSlot(new DataSlot() {
                @Override
                public int get() {
                    return (short) (get.getAsInt() >>> offset);
                }

                @Override
                public void set(int value) {
                    int mask = 0xffff << offset;
                    set.accept((get.getAsInt() & ~mask) | ((value & 0xffff) << offset));
                }
            });
        }
    }

    public int page() {
        return page;
    }

    public int total() {
        return total;
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner;
    }

    private void refresh() {
        if (storage == null) return;
        total = storage.entries().size();
        page = Math.max(0, Math.min(page, total - 1));
        view.items = total == 0 ? Pages.emptyPage() : storage.entries().get(page);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        return clickMenuButton(player, button, List.of());
    }

    public boolean clickMenuButton(Player player, int button, List<String> favorites) {
        if (!(player instanceof ServerPlayer server) || player != owner) return false;
        LootSort sort = LootSort.fromCommand(button);
        if (button >= 0 && button < total) page = button;
        else if (button == PREVIOUS) page--;
        else if (button == NEXT) page++;
        else if (button == FIRST) page = 0;
        else if (button == LAST) page = total - 1;
        else if (button == PACK_PAGE || button == PACK_ALL) pack(server, button == PACK_ALL);
        else if (button <= TAKE_KIND && button > TAKE_KIND - Pages.SIZE) takeKind(TAKE_KIND - button);
        else if (sort != null) sort.apply(storage.entries(), page, LootSort.allPages(button),
                sort.favoritesFirst() ? Set.copyOf(favorites) : Set.of(), view.getMaxStackSize());
        else return false;
        refresh();
        broadcastChanges();
        return true;
    }

    private void pack(ServerPlayer player, boolean all) {
        var pages = storage.entries();
        if (pages.isEmpty()) return;
        if (all) pages.removeIf(Pages::isEmpty);
        if (pages.isEmpty()) return;
        int first = all ? 0 : page;
        List<PackageBatch.Bundle> bundles = PackageBatch.prepare(
                all ? pages : List.of(pages.get(first)), player.level().registryAccess());
        boolean packed = false;
        for (var bundle : bundles) {
            ItemStack item = bundle.item();
            if (!give(player, item)) break;
            pages.subList(first, first + bundle.pages()).clear();
            packed = true;
        }
        if (packed) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    private boolean give(ServerPlayer player, ItemStack item) {
        if (player.getInventory().add(item) || item.isEmpty()) return true;
        if (!((net.minecraft.world.level.Level) player.level() instanceof ServerLevel level)) return false;
        ItemEntity entity = new ItemEntity(level, player.getX(), player.getEyeY() - 0.3, player.getZ(), item);
        entity.setDefaultPickUpDelay();
        return level.addFreshEntity(entity);
    }

    private void takeKind(int slot) {
        ItemStack selected = view.getItem(slot);
        if (selected.isEmpty()) return;
        Item item = selected.getItem();
        pages:
        for (var items : storage.entries()) {
            for (ItemStack stack : items) {
                if (!stack.is(item)) continue;
                moveItemStackTo(stack, Pages.SIZE, slots.size(), false);
                if (!hasRoomFor(item)) break pages;
            }
        }
        storage.entries().removeIf(Pages::isEmpty);
    }

    private boolean hasRoomFor(Item item) {
        for (int i = Pages.SIZE; i < slots.size(); i++) {
            ItemStack stack = slots.get(i).getItem();
            if (stack.isEmpty() || stack.is(item) && stack.getCount() < stack.getMaxStackSize()) return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= Pages.SIZE) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        ItemStack source = slot.getItem();
        ItemStack before = source.copy();
        if (before.isEmpty() || !moveItemStackTo(source, Pages.SIZE, slots.size(), false)) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (storage != null) storage.entries().removeIf(Pages::isEmpty);
    }

    private static final class PageView extends SimpleContainer {
        private NonNullList<ItemStack> items = Pages.emptyPage();

        private PageView() {
            super(Pages.SIZE);
        }

        @Override
        public ItemStack getItem(int slot) {
            return items.get(slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            items.set(slot, stack);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            return net.minecraft.world.ContainerHelper.removeItem(items, slot, count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return items.set(slot, ItemStack.EMPTY);
        }
    }
}
