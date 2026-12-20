package ua.cpg.loader;

import java.nio.charset.StandardCharsets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record CuiPayload(String text) implements CustomPacketPayload {
    public static final Type<CuiPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("worldedit", "cui"));
    public static final StreamCodec<FriendlyByteBuf, CuiPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> buffer.writeBytes(payload.text().getBytes(StandardCharsets.UTF_8)),
        buffer -> new CuiPayload(buffer.readCharSequence(buffer.readableBytes(), StandardCharsets.UTF_8).toString())
    );

    @Override
    public Type<CuiPayload> type() {
        return TYPE;
    }
}
