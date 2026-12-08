package com.example.rustak;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public class AkItem extends Item {
    public AkItem(Settings settings) {
        super(settings);
    }

    /**
     * Хук Fabric API: не проигрывать анимацию "достали предмет заново"
     * каждый раз, когда меняется число патронов. (Без @Override намеренно:
     * если сигнатура в твоей версии Fabric API другая, мод всё равно соберётся.)
     */
    public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }
}
