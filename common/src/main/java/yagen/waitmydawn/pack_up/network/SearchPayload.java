package yagen.waitmydawn.pack_up.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import yagen.waitmydawn.pack_up.Platform;

public record SearchPayload(SearchUpdate update) implements CustomPacketPayload {
    public static final Type<SearchPayload> TYPE = new Type<>(Platform.id("search_pages"));
    public static final StreamCodec<ByteBuf, SearchPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> payload.update.write(new FriendlyByteBuf(buffer)),
            buffer -> new SearchPayload(SearchUpdate.read(new FriendlyByteBuf(buffer))));

    @Override
    public Type<SearchPayload> type() {
        return TYPE;
    }
}
