package com.greatone.mod;

import com.greatone.mod.item.*;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GreatOneMod.MODID);

    private static Item.Properties epic() {
        return new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant();
    }

    // ---- Boss drops ----
    public static final RegistryObject<Item> JUDGMENT = ITEMS.register("judgment", () -> new JudgmentSwordItem(epic()));
    public static final RegistryObject<Item> CHOSEN_SWORD = ITEMS.register("chosen_sword", () -> new ChosenSwordItem(epic()));
    public static final RegistryObject<Item> CHOSEN_BOW = ITEMS.register("chosen_bow", () -> new ChosenBowItem(epic().durability(0)));

    // ---- Hero armor (reward after the boss was defeated + Ender Dragon killed) ----
    public static final RegistryObject<Item> HERO_HELMET = ITEMS.register("hero_helmet", () -> new HeroArmorItem(ArmorItem.Type.HELMET, epic()));
    public static final RegistryObject<Item> HERO_CHESTPLATE = ITEMS.register("hero_chestplate", () -> new HeroArmorItem(ArmorItem.Type.CHESTPLATE, epic()));
    public static final RegistryObject<Item> HERO_LEGGINGS = ITEMS.register("hero_leggings", () -> new HeroArmorItem(ArmorItem.Type.LEGGINGS, epic()));
    public static final RegistryObject<Item> HERO_BOOTS = ITEMS.register("hero_boots", () -> new HeroArmorItem(ArmorItem.Type.BOOTS, epic()));

    // ---- Future armor (reward for never betraying the sheep + Ender Dragon killed) ----
    public static final RegistryObject<Item> FUTURE_HELMET = ITEMS.register("future_helmet", () -> new FutureArmorItem(ArmorItem.Type.HELMET, epic()));
    public static final RegistryObject<Item> FUTURE_CHESTPLATE = ITEMS.register("future_chestplate", () -> new FutureArmorItem(ArmorItem.Type.CHESTPLATE, epic()));
    public static final RegistryObject<Item> FUTURE_LEGGINGS = ITEMS.register("future_leggings", () -> new FutureArmorItem(ArmorItem.Type.LEGGINGS, epic()));
    public static final RegistryObject<Item> FUTURE_BOOTS = ITEMS.register("future_boots", () -> new FutureArmorItem(ArmorItem.Type.BOOTS, epic()));

    // ---- Spawn eggs (for testing) ----
    public static final RegistryObject<Item> SHEEP_EGG = ITEMS.register("great_sheep_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.GREAT_SHEEP, 0x9A9AA5, 0xFFC933, new Item.Properties()));
    public static final RegistryObject<Item> GUARDIAN_EGG = ITEMS.register("forgotten_guardian_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.FORGOTTEN_GUARDIAN, 0x111111, 0xC8102E, new Item.Properties()));
}
