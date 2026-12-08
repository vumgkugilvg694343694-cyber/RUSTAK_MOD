package com.example.rustak;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class RustAkClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBinding reloadKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.rustak.reload",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                KeyBinding.Category.create(Identifier.of(RustAk.MOD_ID, "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            boolean holdingAk = client.player.getMainHandStack().isOf(ModItems.AK47);

            while (reloadKey.wasPressed()) {
                if (holdingAk) ClientPlayNetworking.send(new ReloadPayload());
            }

            // Автоматический огонь: пока зажата ПКМ — шлём серверу запрос каждый тик,
            // а темп стрельбы (450 выстр/мин) ограничивает сервер.
            if (holdingAk && client.currentScreen == null && client.options.useKey.isPressed()) {
                ClientPlayNetworking.send(new FirePayload());
            }
        });

        // Отдача: сервер сообщает, насколько подбросить камеру
        ClientPlayNetworking.registerGlobalReceiver(RecoilPayload.ID, (payload, context) -> {
            ClientPlayerEntity player = context.player();
            player.setPitch(MathHelper.clamp(player.getPitch() - payload.pitch(), -90f, 90f));
            player.setYaw(player.getYaw() + payload.yaw());
        });
    }
}
