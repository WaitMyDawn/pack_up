package yagen.waitmydawn.pack_up.storage.legacy;


import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import yagen.waitmydawn.pack_up.storage.TagAccess;

public final class LegacyTags implements TagAccess {
    @Override
    public CompoundTag compound(CompoundTag data, String key) {
        return data.getCompound(key);
    }

    @Override
    public ListTag list(CompoundTag data, String key) {
        return data.getList(key, Tag.TAG_COMPOUND);
    }

    @Override
    public int number(CompoundTag data, String key, int fallback) {
        return data.contains(key, Tag.TAG_ANY_NUMERIC) ? data.getInt(key) : fallback;
    }
}
