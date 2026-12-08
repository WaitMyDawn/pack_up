package yagen.waitmydawn.pack_up.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public interface TagAccess {
    CompoundTag compound(CompoundTag data, String key);

    ListTag list(CompoundTag data, String key);

    int number(CompoundTag data, String key, int fallback);
}
