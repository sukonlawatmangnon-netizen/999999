package com.greatone.mod.client;

import com.greatone.mod.GreatOneMod;
import com.greatone.mod.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GreatOneMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.GREAT_SHEEP.get(), GreatSheepRenderer::new);
        e.registerEntityRenderer(ModEntities.FORGOTTEN_GUARDIAN.get(), GuardianRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(GreatSheepModel.LAYER, GreatSheepModel::createBodyLayer);
        e.registerLayerDefinition(GuardianModel.LAYER, GuardianModel::createBodyLayer);
    }
}
