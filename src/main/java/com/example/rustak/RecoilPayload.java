package com.example.rustak;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Сервер -> стрелку: подбросить камеру на pitch градусов вверх и сдвинуть на yaw вбок. */
public record RecoilPayload(float pitch, float yaw) implements CustomPayload {
    public static final Id<RecoilPayload> ID = new Id<>(Identifier.of(RustAk.MOD_ID, "recoil"));
    public static final PacketCodec<RegistryByteBuf, RecoilPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, RecoilPayload::pitch,
            PacketCodecs.FLOAT, RecoilPayload::yaw,
            RecoilPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
