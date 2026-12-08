package yagen.waitmydawn.pack_up.storage;

import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import yagen.waitmydawn.pack_up.Platform;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public final class LootPackage {
    private LootPackage() {}

    public static ItemStack create(CompoundTag contents) {
        ItemStack stack = new ItemStack(Platform.packageItem());
        StackData.writeBag(stack, contents);
        return stack;
    }

    public static Pages contents(ItemStack bag, RegistryAccess registries) {
        return StackData.readPages(StackData.readBag(bag), registries, true);
    }

    public static Component summaryTooltip(ItemStack bag) {
        Summary summary = StackData.summarizeBag(bag);
        return Component.translatable("tooltip.pack_up.page_container.summary", summary.pages(), summary.items())
                .withStyle(ChatFormatting.GRAY);
    }

    static Summary summarize(CompoundTag data, String countKey, int defaultCount) {
        int pageCount = 0;
        long itemCount = 0;
        int[] slots = new int[Pages.SIZE];
        for (var pageTag : Platform.TAGS.list(data, "Pages")) {
            if (!(pageTag instanceof CompoundTag page)) continue;
            Arrays.fill(slots, 0);
            for (var itemTag : Platform.TAGS.list(page, "Items")) {
                if (!(itemTag instanceof CompoundTag item) || !(item.get("id") instanceof StringTag)) continue;
                int slot = Platform.TAGS.number(item, "Slot", -1);
                if (slot >= 0 && slot < slots.length) {
                    slots[slot] = Math.max(0, Platform.TAGS.number(item, countKey, defaultCount));
                }
            }
            long pageItems = 0;
            for (int count : slots) pageItems += count;
            if (pageItems > 0) {
                pageCount++;
                itemCount += pageItems;
            }
        }
        return new Summary(pageCount, itemCount);
    }

    record Summary(int pages, long items) {}

    public static ItemStack open(Level level, Player player, InteractionHand hand) {
        ItemStack bag = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server && restore(server, bag)) {
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return bag;
    }

    public static boolean restore(ServerPlayer player, ItemStack bag) {
        if (bag.getCount() != 1) return false;
        Pages pages = contents(bag, player.level().registryAccess());
        if (pages.entries().isEmpty()) return false;
        ((PlayerStorage) player).packUp$pages().entries().addAll(pages.entries());
        bag.shrink(1);
        return true;
    }

    public static void transferMatching(Pages pages, Predicate<ItemStack> matches, ToIntFunction<ItemStack> insert,
                                        Consumer<ItemStack> onTransfer) {
        for (var page : pages.entries()) {
            for (ItemStack item : page) {
                if (item.isEmpty() || !matches.test(item)) continue;
                while (!item.isEmpty()) {
                    int count = Math.min(item.getCount(), item.getMaxStackSize());
                    if (count <= 0) break;
                    ItemStack offered = item.copyWithCount(count);
                    int accepted = Math.max(0, Math.min(count, insert.applyAsInt(offered.copy())));
                    if (accepted == 0) break;
                    item.shrink(accepted);
                    onTransfer.accept(offered.copyWithCount(accepted));
                    if (accepted < count) break;
                }
            }
        }
    }
}
