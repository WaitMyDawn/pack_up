package yagen.waitmydawn.pack_up.loot;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.mixin.CompoundContainerAccess;
import yagen.waitmydawn.pack_up.storage.PackageBatch;
import yagen.waitmydawn.pack_up.storage.Pages;
import yagen.waitmydawn.pack_up.storage.PlayerStorage;

import java.util.BitSet;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public final class LootCapture {
    private LootCapture() {}

    public static List<ItemStack> contents(Container source) {
        return IntStream.range(0, source.getContainerSize()).mapToObj(source::getItem).toList();
    }

    public static boolean capture(ServerPlayer player, AbstractContainerMenu menu) {
        return capture(player, menu, false);
    }

    public static boolean capture(ServerPlayer player, AbstractContainerMenu menu, boolean directly) {
        if (menu == player.inventoryMenu || !menu.stillValid(player)) return false;
        Map<Container, BitSet> permitted = new IdentityHashMap<>();
        Map<Container, Slot> firstSlots = new IdentityHashMap<>();
        List<Container> sourceOrder = new ArrayList<>();
        for (Slot slot : menu.slots) {
            if (slot.container != player.getInventory() && slot.mayPickup(player)) {
                Container source = slot.container;
                int index = slot.getContainerSlot();
                if (index >= 0 && index < source.getContainerSize()
                        && (source instanceof LootOrigin || source instanceof CompoundContainer)) {
                    permitted.computeIfAbsent(source, ignored -> {
                        sourceOrder.add(source);
                        return new BitSet();
                    }).set(index);
                    if (directly && index == 0) firstSlots.put(source, slot);
                }
            }
        }

        Pages storage = ((PlayerStorage) player).packUp$pages();
        boolean captured = false;
        for (Container source : sourceOrder) {
            captured |= capture(player, source, permitted.get(source), firstSlots.get(source), storage, directly);
        }
        if (!captured) return false;
        menu.broadcastChanges();
        return true;
    }

    private static void collectOrigins(Container source, List<Provenance> origins) {
        if (source instanceof CompoundContainer compound) {
            CompoundContainerAccess parts = (CompoundContainerAccess) compound;
            collectOrigins(parts.packUp$first(), origins);
            collectOrigins(parts.packUp$second(), origins);
        } else if (source instanceof LootOrigin owner) {
            Provenance origin = owner.packUp$origin();
            if (origin.active()) origins.add(origin);
        }
    }

    private static boolean capture(ServerPlayer player, Container source, BitSet slots, Slot firstSlot,
                                   Pages storage, boolean directly) {
        List<Provenance> origins = new ArrayList<>();
        collectOrigins(source, origins);
        if (origins.isEmpty() || !Provenance.contains(origins, contents(source))) return false;
        Pages captured = new Pages();
        for (int start = 0; start < source.getContainerSize(); start += Pages.SIZE) {
            var page = Pages.emptyPage();
            for (int slot = slots.nextSetBit(start); slot >= 0 && slot < start + Pages.SIZE;
                 slot = slots.nextSetBit(slot + 1)) {
                page.set(slot - start, source.getItem(slot));
            }
            captured.add(page);
        }
        if (captured.entries().isEmpty()) return false;

        ItemStack packageItem = ItemStack.EMPTY;
        int inventorySlot = -1;
        if (directly) {
            packageItem = PackageBatch.prepareSingle(captured.entries(), player.level().registryAccess());
            if (packageItem.isEmpty()) return false;
            inventorySlot = player.getInventory().getFreeSlot();
            if (inventorySlot < 0 && (firstSlot == null || !firstSlot.mayPlace(packageItem))) return false;
        }

        for (int slot = slots.nextSetBit(0); slot >= 0; slot = slots.nextSetBit(slot + 1)) {
            ItemStack stack = source.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) Provenance.packed(origins, stack);
        }
        if (!directly) storage.entries().addAll(captured.entries());
        else if (inventorySlot >= 0) {
            player.getInventory().setItem(inventorySlot, packageItem);
            player.getInventory().setChanged();
        } else source.setItem(0, packageItem);
        source.setChanged();
        return true;
    }
}
