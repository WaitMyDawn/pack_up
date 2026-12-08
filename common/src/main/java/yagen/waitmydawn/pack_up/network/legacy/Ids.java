package yagen.waitmydawn.pack_up.network.legacy;

import net.minecraft.resources.ResourceLocation;

public final class Ids {
    private Ids() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("pack_up", path);
    }
}
