package com.example.rustak;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class RustAk implements ModInitializer {
    public static final String MOD_ID = "rustak";

    @Override
    public void onInitialize() {
        ModComponents.init();
        ModItems.init();

        // Пакеты: клиент -> сервер (огонь, перезарядка), сервер -> клиент (отдача)
        PayloadTypeRegistry.playC2S().register(FirePayload.ID, FirePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ReloadPayload.ID, ReloadPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RecoilPayload.ID, RecoilPayload.CODEC);

        GunHandler.init();
    }
}
