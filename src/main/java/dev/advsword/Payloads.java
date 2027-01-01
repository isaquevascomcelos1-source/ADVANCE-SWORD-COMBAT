package dev.advsword;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Payloads {
    /** Cliente -> servidor: tecla V segurada; jumped = saiu saltando. */
    public record Input(boolean held, boolean jumped) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(AdvSword.id("input"));
        public static final StreamCodec<FriendlyByteBuf, Input> CODEC = StreamCodec.of(
                (b, v) -> { b.writeBoolean(v.held); b.writeBoolean(v.jumped); },
                b -> new Input(b.readBoolean(), b.readBoolean()));
        @Override public Type<Input> type() { return TYPE; }
    }

    /** Servidor -> clientes: quem esta cravado e em qual direcao (yaw da parede). */
    public record State(int entityId, boolean attached, float wallYaw) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(AdvSword.id("state"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.of(
                (b, v) -> { b.writeInt(v.entityId); b.writeBoolean(v.attached); b.writeFloat(v.wallYaw); },
                b -> new State(b.readInt(), b.readBoolean(), b.readFloat()));
        @Override public Type<State> type() { return TYPE; }
    }
}
