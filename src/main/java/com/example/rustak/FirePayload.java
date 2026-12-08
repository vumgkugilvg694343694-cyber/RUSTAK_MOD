package com.example.rustak;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Клиент говорит серверу: "кнопка огня зажата в этом тике". */
public record FirePayload() implements CustomPayload {
    public static final Id<FirePayload> ID = new Id<>(Identifier.of(RustAk.MOD_ID, "fire"));
    public static final PacketCodec<RegistryByteBuf, FirePayload> CODEC = PacketCodec.unit(new FirePayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
