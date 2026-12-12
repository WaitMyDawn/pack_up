package yagen.waitmydawn.pack_up.menu;


import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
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
import yagen.waitmydawn.pack_up.storage.LootPackage;
import yagen.waitmydawn.pack_up.storage.Pages;
import yagen.waitmydawn.pack_up.storage.PlayerStorage;
import yagen.waitmydawn.pack_up.storage.StackData;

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
    private final InteractionHand packageHand;
    private final ItemStack heldPackage;
    private final PageView view = new PageView();
    private Pages.Page visiblePage;
    private int lockedSlot;
    private boolean packageDirty;
    private int page;
    private int total;

    public LootMenu(int id, Inventory inventory) {
        this(id, inventory, null, -1, ItemStack.EMPTY);
    }

    public LootMenu(int id, Inventory inventory, InteractionHand hand, int packageSlot, ItemStack bag) {
        super(Platform.menu(), id);
        owner = inventory.player;
        packageHand = hand;
        heldPackage = bag;
        lockedSlot = packageSlot;
        if (hand != null) {
            storage = LootPackage.editableContents(bag, owner.level().registryAccess());
        } else {
            storage = owner instanceof PlayerStorage data ? data.packUp$pages() : null;
        }
        for (int slot = 0; slot < Pages.SIZE; slot++) {
            int index = slot;
            addSlot(new MenuSlot(view, index, LootLayout.SLOT_LEFT + (slot % 9) * LootLayout.SLOT_SPACING,
                    LootLayout.LOOT_SLOT_TOP + (slot / 9) * LootLayout.SLOT_SPACING, LootLayout.SlotArea.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return getMaxStackSize(stack) > 0;
                }

                @Override
                public int getMaxStackSize(ItemStack stack) {
                    if (stack.isEmpty()) return 0;
                    int limit = super.getMaxStackSize(stack);
                    ItemStack present = getItem();
                    int sameVariantCount = !present.isEmpty() && StackData.sameVariant(present, stack)
                            ? present.getCount() : 0;
                    if (sameVariantCount > limit || total == 0) return 0;
                    // The visual menu predicts ordinary inventory clicks; only the server owns the allowance.
                    if (storage == null) return limit;
                    return (int) Math.min(limit, (long) sameVariantCount + visiblePage.remaining(stack));
                }
            });
        }
        for (int slot = 0; slot < 27; slot++) {
            addSlot(new MenuSlot(inventory, slot + 9, LootLayout.SLOT_LEFT + (slot % 9) * LootLayout.SLOT_SPACING,
                    LootLayout.INVENTORY_SLOT_TOP + (slot / 9) * LootLayout.SLOT_SPACING, LootLayout.SlotArea.INVENTORY));
        }
        for (int slot = 0; slot < 9; slot++) {
            addSlot(new MenuSlot(inventory, slot, LootLayout.SLOT_LEFT + slot * LootLayout.SLOT_SPACING,
                    LootLayout.HOTBAR_SLOT_TOP, LootLayout.SlotArea.HOTBAR) {
                @Override
                public boolean mayPickup(Player player) {
                    return getContainerSlot() != lockedSlot;
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return getContainerSlot() != lockedSlot;
                }
            });
        }

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return lockedSlot;
            }

            @Override
            public void set(int value) {
                lockedSlot = value;
            }
        });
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

    public boolean canPack() {
        return lockedSlot < 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && (packageHand == null
                || ownsPackage() && player.getItemInHand(packageHand) == heldPackage);
    }

    private boolean ownsPackage() {
        return heldPackage.getCount() == 1 && owner.getInventory().getItem(lockedSlot) == heldPackage;
    }

    public boolean blocksClick(Player player, int menuSlot, int swapSlot) {
        if (!stillValid(player)) return true;
        if (canPack()) return false;
        // Number-key and offhand swaps can access the player inventory without going through its menu slot.
        return swapSlot == lockedSlot || (lockedSlot < Inventory.getSelectionSize()
                && menuSlot == Pages.SIZE + 27 + lockedSlot);
    }

    @Override
    public void broadcastChanges() {
        savePackage();
        super.broadcastChanges();
    }

    @Override
    public void broadcastFullState() {
        savePackage();
        super.broadcastFullState();
    }

    @Override
    public void removed(Player player) {
        if (player instanceof ServerPlayer && player == owner && storage != null) {
            cleanUpPages();
        }
        super.removed(player);
    }

    private void cleanUpPages() {
        if (packageHand != null && !ownsPackage()) return;
        boolean pruned = storage.entries().removeIf(Pages.Page::isEmpty);
        if (packageHand != null && storage.entries().isEmpty()) {
            // Item data from an unavailable mod can make a package unreadable without making it empty.
            if (!pruned && LootPackage.hasStoredItems(heldPackage)) return;
            owner.getInventory().setItem(lockedSlot, ItemStack.EMPTY);
            owner.getInventory().setChanged();
        } else {
            if (pruned) markPageChanged();
            savePackage();
        }
    }

    private void markPageChanged() {
        if (packageHand != null && total > 0) packageDirty = true;
    }

    private void savePackage() {
        if (!packageDirty || !ownsPackage()) return;
        StackData.writeBag(heldPackage, StackData.writeStorage(storage, owner.level().registryAccess()));
        owner.getInventory().setChanged();
        packageDirty = false;
    }

    private void refresh() {
        if (storage == null) return;
        total = storage.entries().size();
        page = Math.max(0, Math.min(page, total - 1));
        visiblePage = total == 0 ? null : storage.entries().get(page);
        view.items = visiblePage == null ? Pages.emptyPage() : visiblePage.items();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        return clickMenuButton(player, button, List.of());
    }

    public boolean clickMenuButton(Player player, int button, List<String> favorites) {
        if (!(player instanceof ServerPlayer server) || !stillValid(player) || storage == null) return false;
        LootSort sort = LootSort.fromCommand(button);
        if (button >= 0 && button < total) page = button;
        else if (button == PREVIOUS) page--;
        else if (button == NEXT) page++;
        else if (button == FIRST) page = 0;
        else if (button == LAST) page = total - 1;
        else if (button == PACK_PAGE || button == PACK_ALL) {
            if (!canPack()) return false;
            pack(server, button == PACK_ALL);
        }
        else if (button <= TAKE_KIND && button > TAKE_KIND - Pages.SIZE) takeKind(TAKE_KIND - button);
        else if (sort != null) {
            sort.apply(storage.entries(), page, LootSort.allPages(button),
                    sort.favoritesFirst() ? Set.copyOf(favorites) : Set.of(), view.getMaxStackSize());
            if (total > 0) markPageChanged();
        }
        else return false;
        refresh();
        broadcastChanges();
        return true;
    }

    private void pack(ServerPlayer player, boolean all) {
        var pages = storage.entries();
        if (pages.isEmpty()) return;
        if (all) pages.removeIf(Pages.Page::isEmpty);
        else if (pages.get(page).isEmpty()) {
            pages.remove(page);
            return;
        }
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
        for (var entry : storage.entries()) {
            for (ItemStack stack : entry.items()) {
                if (!stack.is(item)) continue;
                if (moveItemStackTo(stack, Pages.SIZE, slots.size(), false)) markPageChanged();
                if (!hasRoomFor(item)) break pages;
            }
        }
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
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        if (source.isEmpty()) return ItemStack.EMPTY;
        ItemStack before = source.copy();
        boolean moved = index < Pages.SIZE
                ? moveItemStackTo(source, Pages.SIZE, slots.size(), false)
                : returnToPage(source);
        if (!moved) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return before;
    }

    private boolean returnToPage(ItemStack source) {
        if (total == 0 || storage != null && visiblePage.remaining(source) == 0) return false;
        int before = source.getCount();
        // Use Slot's item-aware cap on every insertion, including merges on older game versions.
        for (int pass = 0; pass < 2; pass++) {
            for (int index = 0; index < Pages.SIZE && !source.isEmpty(); index++) {
                Slot destination = slots.get(index);
                if (pass == 0 ? StackData.sameVariant(destination.getItem(), source) : !destination.hasItem()) {
                    destination.safeInsert(source);
                }
            }
        }
        return source.getCount() < before;
    }

    private final class PageView extends SimpleContainer {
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
            markPageChanged();
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            ItemStack removed = net.minecraft.world.ContainerHelper.removeItem(items, slot, count);
            if (!removed.isEmpty()) markPageChanged();
            return removed;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack removed = items.set(slot, ItemStack.EMPTY);
            if (!removed.isEmpty()) markPageChanged();
            return removed;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            markPageChanged();
        }
    }
}
