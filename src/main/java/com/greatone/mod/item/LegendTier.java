package com.greatone.mod.item;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

public class LegendTier implements Tier {
    private final int uses;
    private final float bonus;

    public LegendTier(int uses, float bonus) {
        this.uses = uses;
        this.bonus = bonus;
    }

    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return 12.0F; }
    @Override public float getAttackDamageBonus() { return bonus; }
    @Override public int getLevel() { return 5; }
    @Override public int getEnchantmentValue() { return 50; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.NETHERITE_INGOT); }
}
