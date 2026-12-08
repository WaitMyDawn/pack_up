package yagen.waitmydawn.pack_up.storage.valueio;


import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import yagen.waitmydawn.pack_up.storage.TagAccess;

public final class ValueIoTags implements TagAccess {
    @Override
    public CompoundTag compound(CompoundTag data, String key) {
        return data.getCompoundOrEmpty(key);
    }

    @Override
    public ListTag list(CompoundTag data, String key) {
        return data.getListOrEmpty(key);
    }

    @Override
    public int number(CompoundTag data, String key, int fallback) {
        return data.getIntOr(key, fallback);
    }
}
