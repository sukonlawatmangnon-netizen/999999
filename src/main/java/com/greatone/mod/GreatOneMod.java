package com.greatone.mod;

import com.greatone.mod.entity.ForgottenGuardianEntity;
import com.greatone.mod.entity.GreatSheepEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * The Great One (อยากยิ่งใหญ่) - Forge 1.20.1
 */
@Mod(GreatOneMod.MODID)
public class GreatOneMod {
    public static final String MODID = "greatone";

    public GreatOneMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        bus.addListener(this::onAttributes);
        bus.addListener(this::onCreativeTab);
        MinecraftForge.EVENT_BUS.register(new ModEvents());
    }

    private void onAttributes(EntityAttributeCreationEvent e) {
        e.put(ModEntities.GREAT_SHEEP.get(), GreatSheepEntity.createAttributes().build());
        e.put(ModEntities.FORGOTTEN_GUARDIAN.get(), ForgottenGuardianEntity.createAttributes().build());
    }

    private void onCreativeTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.COMBAT) {
            e.accept(ModItems.JUDGMENT);
            e.accept(ModItems.CHOSEN_SWORD);
            e.accept(ModItems.CHOSEN_BOW);
            e.accept(ModItems.HERO_HELMET);
            e.accept(ModItems.HERO_CHESTPLATE);
            e.accept(ModItems.HERO_LEGGINGS);
            e.accept(ModItems.HERO_BOOTS);
            e.accept(ModItems.FUTURE_HELMET);
            e.accept(ModItems.FUTURE_CHESTPLATE);
            e.accept(ModItems.FUTURE_LEGGINGS);
            e.accept(ModItems.FUTURE_BOOTS);
        }
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            e.accept(ModItems.SHEEP_EGG);
            e.accept(ModItems.GUARDIAN_EGG);
        }
    }
}
