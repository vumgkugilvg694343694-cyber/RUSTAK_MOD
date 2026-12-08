package com.example.rustak;

import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModComponents {
    /** Количество патронов в магазине конкретного автомата (хранится в самом предмете). */
    public static final ComponentType<Integer> AMMO = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(RustAk.MOD_ID, "ammo"),
            ComponentType.<Integer>builder()
                    .codec(Codec.intRange(0, 64))
                    .packetCodec(PacketCodecs.VAR_INT)
                    .build());

    private ModComponents() {}

    public static void init() {}
}
