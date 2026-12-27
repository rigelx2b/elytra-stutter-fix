package dev.rigelx2b.stutterfix.client;

import dev.rigelx2b.stutterfix.Protocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** One message of PROTOCOL.md in either direction; the common code reads and writes the bytes. */
public record BoostPayload(byte[] bytes) implements CustomPacketPayload {

    public static final Type<BoostPayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath(Protocol.NAMESPACE, Protocol.PATH));

    public static final StreamCodec<FriendlyByteBuf, BoostPayload> CODEC =
        CustomPacketPayload.codec(BoostPayload::write, BoostPayload::read);

    /** A server may send up to a megabyte; only the first bytes can mean anything. */
    private static BoostPayload read(FriendlyByteBuf buf) {
        byte[] bytes = new byte[Math.min(buf.readableBytes(), Protocol.MAX_BYTES)];
        buf.readBytes(bytes);
        buf.skipBytes(buf.readableBytes());
        return new BoostPayload(bytes);
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBytes(bytes);
    }

    @Override
    public Type<BoostPayload> type() {
        return TYPE;
    }
}
