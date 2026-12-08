package yagen.waitmydawn.pack_up.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import yagen.waitmydawn.pack_up.Platform;

public record ActionPayload(ClientAction action) implements CustomPacketPayload {
    public static final Type<ActionPayload> TYPE = new Type<>(Platform.id("action"));
    public static final StreamCodec<ByteBuf, ActionPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> payload.action.write(new FriendlyByteBuf(buffer)),
            buffer -> new ActionPayload(ClientAction.read(new FriendlyByteBuf(buffer))));

    @Override
    public Type<ActionPayload> type() {
        return TYPE;
    }
}
