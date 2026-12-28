package ru.zed1ker.doublelevels;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Small play payloads used by the real client GUI. */
public final class DoubleLevelsPayloads {
    private DoubleLevelsPayloads() {}

    public record Action(String value) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(Identifier.fromNamespaceAndPath(DoubleLevels.MOD_ID, "menu_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of(
                (buf, payload) -> buf.writeUtf(payload.value(), 64),
                buf -> new Action(buf.readUtf(64))
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Progress(int points, int lifetime, int[] levels, String notice) implements CustomPacketPayload {
        public static final Type<Progress> TYPE = new Type<>(Identifier.fromNamespaceAndPath(DoubleLevels.MOD_ID, "menu_progress"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Progress> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    buf.writeVarInt(payload.points());
                    buf.writeVarInt(payload.lifetime());
                    buf.writeVarInt(payload.levels().length);
                    for (int level : payload.levels()) buf.writeVarInt(level);
                    buf.writeUtf(payload.notice(), 160);
                },
                buf -> {
                    int points = buf.readVarInt();
                    int lifetime = buf.readVarInt();
                    int size = Math.min(buf.readVarInt(), UpgradeType.values().length);
                    int[] levels = new int[UpgradeType.values().length];
                    for (int i = 0; i < size; i++) levels[i] = buf.readVarInt();
                    return new Progress(points, lifetime, levels, buf.readUtf(160));
                }
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
