package com.greatone.mod.util;

import com.greatone.mod.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

public class ArmorSets {
    private static boolean wearing(LivingEntity e, Item h, Item c, Item l, Item b) {
        return e.getItemBySlot(EquipmentSlot.HEAD).is(h)
                && e.getItemBySlot(EquipmentSlot.CHEST).is(c)
                && e.getItemBySlot(EquipmentSlot.LEGS).is(l)
                && e.getItemBySlot(EquipmentSlot.FEET).is(b);
    }

    public static boolean hasHero(LivingEntity e) {
        return wearing(e, ModItems.HERO_HELMET.get(), ModItems.HERO_CHESTPLATE.get(),
                ModItems.HERO_LEGGINGS.get(), ModItems.HERO_BOOTS.get());
    }

    public static boolean hasFuture(LivingEntity e) {
        return wearing(e, ModItems.FUTURE_HELMET.get(), ModItems.FUTURE_CHESTPLATE.get(),
                ModItems.FUTURE_LEGGINGS.get(), ModItems.FUTURE_BOOTS.get());
    }
}
