package yagen.waitmydawn.pack_up.network.modern;

import net.minecraft.resources.Identifier;

public final class Ids {
    private Ids() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("pack_up", path);
    }
}
