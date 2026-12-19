package yagen.waitmydawn.pack_up.menu;


import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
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
import yagen.waitmydawn.pack_up.network.ClientAction;
import yagen.waitmydawn.pack_up.network.ClientAction.ReturnQuery;
import yagen.waitmydawn.pack_up.network.SearchUpdate;
import yagen.waitmydawn.pack_up.storage.PackageBatch;
import yagen.waitmydawn.pack_up.storage.LootPackage;
import yagen.waitmydawn.pack_up.storage.Pages;
import yagen.waitmydawn.pack_up.storage.PlayerStorage;
import yagen.waitmydawn.pack_up.storage.StackData;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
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
    public static final int PACK_SELECTED = LAST - 1;
    private static final int PREVIEW_CODES = 1 + 2 * Pages.SIZE;
    private static final int PREVIEW_DATA = Short.MAX_VALUE;
    private static final int PACKING_DATA = PREVIEW_DATA - 1;
    private static final int SELECTING_PAGES = 1;
    private static final int PAGE_SELECTED = 2;
    private static final int PACKING_FAILED = 4;
    private static final int INVENTORY_FULL = 8;
    public static final int PREVIEW_SEQUENCE_LIMIT = Short.MAX_VALUE / PREVIEW_CODES - 1;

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
    private ReturnQuery returnQuery;
    private int previewResponse;
    private Set<Pages.Page> selectedPages;
    private int packingStatus;
    private boolean selectionFailed;
    private boolean selectionInventoryFull;
    private LootSearchSync searchSync;
    private Consumer<SearchUpdate> searchReceiver;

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

    public Component packageTitle(Component fallback) {
        if (canPack()) return fallback;
        ItemStack item = owner.getInventory().getItem(lockedSlot);
        return item.is(Platform.packageItem()) ? item.getHoverName() : fallback;
    }

    public void renamePackage(ServerPlayer player, String name) {
        if (packageHand == null || !stillValid(player) || name.length() > ClientAction.MAX_NAME_LENGTH) return;
        var clean = new StringBuilder();
        name.codePoints().filter(code -> !Character.isISOControl(code) && code != '§').forEach(clean::appendCodePoint);
        StackData.name(heldPackage, clean.toString().strip());
        player.getInventory().setChanged();
        broadcastChanges();
        player.inventoryMenu.broadcastChanges();
    }

    public void previewReturn(ServerPlayer player, ReturnQuery query) {
        if (!stillValid(player) || query.sequence() < 1 || query.sequence() > PREVIEW_SEQUENCE_LIMIT) return;
        if (query.source() == ReturnQuery.OFF) returnQuery = null;
        else if (query.source() == ReturnQuery.CURSOR && query.target() >= 0 && query.target() < Pages.SIZE
                || query.source() >= Pages.SIZE && query.source() < slots.size() && query.target() == -1) {
            returnQuery = query;
        }
    }

    public int returnHighlight(int sequence) {
        if (previewResponse / PREVIEW_CODES != sequence) return 0;
        int code = previewResponse % PREVIEW_CODES;
        return code <= Pages.SIZE ? code : Pages.SIZE - code;
    }

    @Override
    public void setData(int index, int value) {
        if (index == PREVIEW_DATA) previewResponse = value;
        else if (index == PACKING_DATA) packingStatus = value;
        else super.setData(index, value);
    }

    public boolean selectingPages() {
        return (packingStatus & SELECTING_PAGES) != 0;
    }

    public boolean pageSelected() {
        return (packingStatus & PAGE_SELECTED) != 0;
    }

    public boolean selectionFailed() {
        return (packingStatus & PACKING_FAILED) != 0;
    }

    public boolean selectionInventoryFull() {
        return (packingStatus & INVENTORY_FULL) != 0;
    }

    public void setSearchOpen(ServerPlayer player, boolean open) {
        if (!stillValid(player) || storage == null) return;
        if (!open) searchSync = null;
        else if (searchSync == null) searchSync = new LootSearchSync();
    }

    public void setSearchReceiver(Consumer<SearchUpdate> receiver) {
        searchReceiver = receiver;
    }

    public void receiveSearchUpdate(SearchUpdate update) {
        if (searchReceiver != null) searchReceiver.accept(update);
    }

    private void syncExtraData() {
        if (!(owner instanceof ServerPlayer server)) return;
        int previousPreview = previewResponse;
        int previousPacking = packingStatus;
        updatePreview();
        packingStatus = selectedPages == null ? 0 : SELECTING_PAGES
                | (selectedPages.contains(visiblePage) ? PAGE_SELECTED : 0)
                | (selectionFailed ? PACKING_FAILED : 0)
                | (selectionInventoryFull ? INVENTORY_FULL : 0);
        if (server.containerMenu != this || server.connection == null) return;
        // Reserved properties are sent after the client requests the corresponding interaction.
        if (previewResponse != previousPreview) {
            server.connection.send(new ClientboundContainerSetDataPacket(containerId, PREVIEW_DATA, previewResponse));
        }
        if (packingStatus != previousPacking) {
            server.connection.send(new ClientboundContainerSetDataPacket(containerId, PACKING_DATA, packingStatus));
        }
        if (searchSync != null && stillValid(server)) {
            SearchUpdate update = searchSync.collect(containerId, server.tickCount, storage.entries());
            if (update != null) Platform.sendSearch(server, update);
        }
    }

    private void updatePreview() {
        previewResponse = 0;
        if (returnQuery == null || returnQuery.page() != page || !stillValid(owner)) return;
        int source = returnQuery.source();
        int target = returnQuery.target();
        boolean allowed = false;
        if (source == ReturnQuery.CURSOR) {
            ItemStack carried = getCarried();
            if (carried.isEmpty()) return;
            Slot destination = slots.get(target);
            ItemStack present = destination.getItem();
            int cap = destination.getMaxStackSize(carried);
            if (present.isEmpty()) allowed = cap > 0;
            else if (StackData.sameVariant(present, carried)) allowed = cap > present.getCount();
            else allowed = destination.mayPickup(owner) && cap >= carried.getCount();
        } else {
            Slot origin = slots.get(source);
            ItemStack stack = origin.getItem();
            if (stack.isEmpty()) return;
            boolean canReturn = origin.mayPickup(owner) && visiblePage != null && visiblePage.remaining(stack) > 0;
            int merge = -1;
            for (int slot = 0; slot < Pages.SIZE; slot++) {
                Slot destination = slots.get(slot);
                ItemStack present = destination.getItem();
                if (present.isEmpty() && target < 0) target = slot;
                if (!canReturn) continue;
                if (present.isEmpty()) {
                    allowed = true;
                } else if (merge < 0 && StackData.sameVariant(present, stack)
                        && Math.min(destination.getMaxStackSize(), stack.getMaxStackSize()) > present.getCount()) {
                    merge = slot;
                    allowed = true;
                }
            }
            if (target < 0) target = merge;
        }
        int code = target < 0 ? 0 : target + 1 + (allowed ? 0 : Pages.SIZE);
        previewResponse = returnQuery.sequence() * PREVIEW_CODES + code;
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
        syncExtraData();
    }

    @Override
    public void broadcastFullState() {
        savePackage();
        super.broadcastFullState();
        syncExtraData();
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
        markPageChanged(page);
    }

    private void markPageChanged(int index) {
        if (searchSync != null) searchSync.markChanged(index);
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
            if (selectedPages == null) pack(server, button == PACK_ALL);
            else togglePageSelection();
        } else if (button == PACK_SELECTED) {
            if (!canPack()) return false;
            packSelected(server);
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

    private void togglePageSelection() {
        if (visiblePage == null) return;
        if (!selectedPages.add(visiblePage)) selectedPages.remove(visiblePage);
        selectionFailed = false;
        selectionInventoryFull = false;
    }

    private void packSelected(ServerPlayer player) {
        if (selectedPages == null) {
            if (total > 0) selectedPages = Collections.newSetFromMap(new IdentityHashMap<>());
            return;
        }

        var pages = storage.entries();
        var chosen = pages.stream().filter(selectedPages::contains).filter(page -> !page.isEmpty()).toList();
        if (!chosen.isEmpty()) {
            int free = player.getInventory().getFreeSlot();
            selectionInventoryFull = free < 0;
            if (selectionInventoryFull) {
                selectionFailed = false;
                player.sendSystemMessage(Component.translatable("menu.pack_up.package_inventory_full"), true);
                return;
            }
            ItemStack item = PackageBatch.prepareSingle(chosen, player.level().registryAccess());
            if (item.isEmpty()) {
                selectionFailed = true;
                return;
            }
            giveToInventory(player, free, item);
            pages.removeIf(page -> selectedPages.contains(page) && !page.isEmpty());
            playPackSound(player);
        }
        selectedPages = null;
        selectionFailed = false;
        selectionInventoryFull = false;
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
        if (packed) playPackSound(player);
    }

    private void playPackSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private boolean give(ServerPlayer player, ItemStack item) {
        // Creative inventory insertion can consume the stack even when every slot is occupied.
        int free = player.getInventory().getFreeSlot();
        if (free >= 0) {
            giveToInventory(player, free, item);
            return true;
        }
        if (!((net.minecraft.world.level.Level) player.level() instanceof ServerLevel level)) return false;
        ItemEntity entity = new ItemEntity(level, player.getX(), player.getEyeY() - 0.3, player.getZ(), item);
        entity.setDefaultPickUpDelay();
        return level.addFreshEntity(entity);
    }

    private void giveToInventory(ServerPlayer player, int slot, ItemStack item) {
        player.getInventory().setItem(slot, item);
        player.getInventory().setChanged();
    }

    private void takeKind(int slot) {
        ItemStack selected = view.getItem(slot);
        if (selected.isEmpty()) return;
        Item item = selected.getItem();
        pages:
        for (int index = 0; index < storage.entries().size(); index++) {
            var entry = storage.entries().get(index);
            for (ItemStack stack : entry.items()) {
                if (!stack.is(item)) continue;
                if (moveItemStackTo(stack, Pages.SIZE, slots.size(), false)) markPageChanged(index);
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
