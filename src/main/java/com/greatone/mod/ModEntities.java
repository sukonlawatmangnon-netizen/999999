package com.greatone.mod;

import com.greatone.mod.entity.ForgottenGuardianEntity;
import com.greatone.mod.entity.GreatSheepEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GreatOneMod.MODID);

    public static final RegistryObject<EntityType<GreatSheepEntity>> GREAT_SHEEP = ENTITIES.register("great_sheep",
            () -> EntityType.Builder.of(GreatSheepEntity::new, MobCategory.CREATURE)
                    .sized(0.9f, 1.3f).clientTrackingRange(10).build("great_sheep"));

    public static final RegistryObject<EntityType<ForgottenGuardianEntity>> FORGOTTEN_GUARDIAN = ENTITIES.register("forgotten_guardian",
            () -> EntityType.Builder.of(ForgottenGuardianEntity::new, MobCategory.MONSTER)
                    .sized(1.6f, 3.0f).fireImmune().clientTrackingRange(64).updateInterval(2)
                    .build("forgotten_guardian"));
}
