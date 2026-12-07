package com.greatone.mod.client;

import com.greatone.mod.GreatOneMod;
import com.greatone.mod.entity.GreatSheepEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GreatSheepRenderer extends MobRenderer<GreatSheepEntity, GreatSheepModel> {
    private static final ResourceLocation TEX = new ResourceLocation(GreatOneMod.MODID, "textures/entity/great_sheep.png");

    public GreatSheepRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GreatSheepModel(ctx.bakeLayer(GreatSheepModel.LAYER)), 0.6F);
    }

    @Override
    public ResourceLocation getTextureLocation(GreatSheepEntity e) {
        return TEX;
    }
}
