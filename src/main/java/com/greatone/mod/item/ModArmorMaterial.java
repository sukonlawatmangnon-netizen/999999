package com.greatone.mod.item;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

public enum ModArmorMaterial implements ArmorMaterial {
    // defense order: HELMET, CHESTPLATE, LEGGINGS, BOOTS
    HERO("greatone:hero", 90, new int[]{8, 14, 12, 8}, 30, 14.0F, 0.6F),
    FUTURE("greatone:future", 140, new int[]{10, 16, 14, 10}, 40, 18.0F, 1.0F);

    private static final int[] BASE_DURABILITY = {11, 16, 15, 13};
    private final String name;
    private final int durabilityMultiplier;
    private final int[] defense;
    private final int enchantability;
    private final float toughness;
    private final float knockbackResistance;

    ModArmorMaterial(String name, int mult, int[] defense, int ench, float toughness, float kb) {
        this.name = name;
        this.durabilityMultiplier = mult;
        this.defense = defense;
        this.enchantability = ench;
        this.toughness = toughness;
        this.knockbackResistance = kb;
    }

    @Override public int getDurabilityForType(ArmorItem.Type type) { return BASE_DURABILITY[type.ordinal()] * durabilityMultiplier; }
    @Override public int getDefenseForType(ArmorItem.Type type) { return defense[type.ordinal()]; }
    @Override public int getEnchantmentValue() { return enchantability; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    @Override public String getName() { return name; }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return knockbackResistance; }
}
