package com.example.rustak;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Клиент просит перезарядку (клавиша R). */
public record ReloadPayload() implements CustomPayload {
    public static final Id<ReloadPayload> ID = new Id<>(Identifier.of(RustAk.MOD_ID, "reload"));
    public static final PacketCodec<RegistryByteBuf, ReloadPayload> CODEC = PacketCodec.unit(new ReloadPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
