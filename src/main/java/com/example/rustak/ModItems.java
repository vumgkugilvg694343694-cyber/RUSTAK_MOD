package com.example.rustak;

import java.util.function.Function;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static final Item AK47 = register("ak47",
            settings -> new AkItem(settings.maxCount(1).component(ModComponents.AMMO, 0)));

    public static final Item RIFLE_AMMO = register("rifle_ammo", Item::new);

    private ModItems() {}

    private static Item register(String name, Function<Item.Settings, Item> factory) {
        // С 1.21.2 у Item.Settings обязательно должен быть registryKey
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(RustAk.MOD_ID, name));
        Item item = factory.apply(new Item.Settings().registryKey(key));
        return Registry.register(Registries.ITEM, key, item);
    }

    public static void init() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(AK47);
            entries.add(RIFLE_AMMO);
        });
    }
}
